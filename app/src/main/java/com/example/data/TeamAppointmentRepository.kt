package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class AnnouncementDispatchOutcome(
    val announcementId: String,
    val recipientCount: Int,
    val skippedAsDuplicate: Boolean = false,
)

/**
 * Cloud Firestore repository for the Official Team Appointment Announcement & Notifications System.
 *
 * Enforces:
 * - Zero personal phone / Founder mobile exposure across appointments, announcements, and notifications
 * - Dynamic fetching of all Admin-approved team designations directly from `team_appointments`
 * - Deterministic per-user notification document IDs to guarantee zero duplicate notifications
 * - Strict query alignment with `firestore.rules` (non-admins query only APPROVED / published docs)
 */
class TeamAppointmentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseService.auth,
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> Flow<T>.logAndRethrow(
        expectedUid: String,
        operationType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }

    // --- REAL-TIME STREAMS ---

    fun observeTeamAppointments(isAdmin: Boolean): Flow<List<TeamAppointmentItem>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("team_appointments").limit(100)
        } else {
            db.collection("team_appointments")
                .whereEqualTo("status", "APPROVED")
                .limit(100)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(
                        TeamAppointmentItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<TeamAppointmentItem> { it.displayOrder }
                            .thenBy { it.fullName.lowercase() }
                    )
                }
                .logAndRethrow(uid, OperationType.LIST, "team_appointments")
        )
    }

    fun observeOfficialAnnouncements(isAdmin: Boolean): Flow<List<OfficialAnnouncementItem>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("official_announcements").limit(100)
        } else {
            db.collection("official_announcements")
                .whereEqualTo("published", true)
                .limit(100)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(
                        OfficialAnnouncementItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: it.updatedAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "official_announcements")
        )
    }

    // --- ADMIN TEAM APPOINTMENT MANAGEMENT ---

    suspend fun initializeOfficialRosterAdmin(todayIso: String = currentIsoDate()): Result<Int> {
        val path = "team_appointments"
        return try {
            requireUserId()
            val roster = TeamAppointmentFormatter.defaultOfficialRoster(todayIso)
            var created = 0
            val batch = db.batch()
            for (member in roster) {
                val docRef = db.collection("team_appointments").document(member.id)
                val existing = docRef.get().await()
                if (!existing.exists()) {
                    batch.set(
                        docRef,
                        mapOf(
                            "fullName" to member.fullName,
                            "initials" to member.initials,
                            "designation" to member.designation,
                            "department" to member.department,
                            "company" to member.company,
                            "status" to member.status,
                            "displayOrder" to member.displayOrder,
                            "appointedDate" to member.appointedDate,
                            "approvedByBrand" to TeamAppointmentFormatter.OFFICIAL_SENDER,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    created++
                }
            }
            if (created > 0) {
                batch.commit().await()
            }
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveTeamAppointmentAdmin(appointment: TeamAppointmentItem): Result<TeamAppointmentItem> {
        var path = "team_appointments"
        return try {
            requireUserId()
            val cleanName = TeamAppointmentFormatter.sanitizeNoPersonalPhone(appointment.fullName).trim()
            val cleanDesignation = TeamAppointmentFormatter.sanitizeNoPersonalPhone(appointment.designation).trim()
            val cleanDepartment = TeamAppointmentFormatter.sanitizeNoPersonalPhone(appointment.department).trim()
            require(cleanName.length in 2..100) { "Member full name must be 2–100 characters." }
            require(cleanDesignation.length in 2..100) { "Designation must be 2–100 characters." }
            require(cleanDepartment.length in 2..80) { "Department must be 2–80 characters." }

            val safeStatus = appointment.status.uppercase().takeIf {
                it in setOf("APPROVED", "PENDING", "INACTIVE")
            } ?: "APPROVED"
            val cleanInitials = appointment.initials.trim()
                .filter { it.isLetterOrDigit() }
                .uppercase()
                .take(4)
                .ifBlank { TeamAppointmentFormatter.computeInitials(cleanName) }
            val cleanDate = appointment.appointedDate.trim().take(40).ifBlank { currentIsoDate() }
            val safeOrder = appointment.displayOrder.coerceIn(0, 1000)

            val isNew = appointment.id.isBlank()
            val docRef = if (isNew) {
                db.collection("team_appointments").document()
            } else {
                db.collection("team_appointments").document(appointment.id)
            }
            path = docRef.path

            val base = mapOf(
                "fullName" to cleanName,
                "initials" to cleanInitials,
                "designation" to cleanDesignation,
                "department" to cleanDepartment,
                "company" to CompanyStaticContent.COMPANY_DISPLAY_NAME,
                "status" to safeStatus,
                "displayOrder" to safeOrder,
                "appointedDate" to cleanDate,
                "approvedByBrand" to TeamAppointmentFormatter.OFFICIAL_SENDER,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                docRef.set(base + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(base).await()
            }

            Result.success(
                appointment.copy(
                    id = docRef.id,
                    fullName = cleanName,
                    initials = cleanInitials,
                    designation = cleanDesignation,
                    department = cleanDepartment,
                    company = CompanyStaticContent.COMPANY_DISPLAY_NAME,
                    status = safeStatus,
                    displayOrder = safeOrder,
                    appointedDate = cleanDate,
                    approvedByBrand = TeamAppointmentFormatter.OFFICIAL_SENDER
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (appointment.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTeamAppointmentAdmin(appointmentId: String): Result<Unit> {
        val path = "team_appointments/$appointmentId"
        return try {
            requireUserId()
            require(appointmentId.isNotBlank()) { "Appointment ID missing." }
            db.collection("team_appointments").document(appointmentId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- OFFICIAL ANNOUNCEMENT GENERATION & ZERO-DUPLICATE NOTIFICATION DISPATCH ---

    /**
     * Dynamically fetches all Admin-approved team members from `team_appointments`, builds
     * the official AnrivonTechX announcement, stores it in `official_announcements`, and sends
     * deterministic, deduplicated in-app notifications to every registered team member / account.
     */
    suspend fun publishOfficialAnnouncementAdmin(
        announcementType: String,
        featuredMember: TeamAppointmentItem? = null,
        customTitle: String = TeamAppointmentFormatter.OFFICIAL_TITLE,
        customIntro: String = TeamAppointmentFormatter.OFFICIAL_INTRO,
        additionalNote: String = "",
        dedupKeyOverride: String? = null
    ): Result<AnnouncementDispatchOutcome> {
        var path = "official_announcements"
        return try {
            val actorUid = requireUserId()
            val safeType = announcementType.uppercase().takeIf {
                it in setOf("AUTO_APPOINTMENT", "MANUAL_ANNOUNCEMENT")
            } ?: "MANUAL_ANNOUNCEMENT"

            // 1. Dynamically load all Admin-approved team appointments directly from Firestore
            val approvedSnap = db.collection("team_appointments")
                .whereEqualTo("status", "APPROVED")
                .limit(100)
                .get()
                .await()
            val approvedMembers = approvedSnap.toObjects(
                TeamAppointmentItem::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedWith(
                compareBy<TeamAppointmentItem> { it.displayOrder }
                    .thenBy { it.fullName.lowercase() }
            )

            require(approvedMembers.isNotEmpty()) {
                "No Admin-approved team appointments exist yet. Approve at least one member first."
            }

            // 2. Deduplication check for automatic appointment triggers
            val dedupKey = dedupKeyOverride?.trim()?.take(120)?.takeIf { it.isNotBlank() }
                ?: if (safeType == "AUTO_APPOINTMENT" && featuredMember != null) {
                    TeamAppointmentFormatter.computeAppointmentDedupKey(
                        appointmentId = featuredMember.id,
                        fullName = featuredMember.fullName,
                        designation = featuredMember.designation,
                        department = featuredMember.department
                    )
                } else {
                    "manual_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                }

            if (safeType == "AUTO_APPOINTMENT") {
                val existingDup = db.collection("official_announcements")
                    .whereEqualTo("dedupKey", dedupKey)
                    .limit(1)
                    .get()
                    .await()
                if (!existingDup.isEmpty) {
                    val existingDoc = existingDup.documents.first()
                    return Result.success(
                        AnnouncementDispatchOutcome(
                            announcementId = existingDoc.id,
                            recipientCount = (existingDoc.get("recipientCount") as? Number)?.toInt() ?: 0,
                            skippedAsDuplicate = true
                        )
                    )
                }
            }

            // 3. Sanitize all copy against personal phone exposure & build official message
            val cleanTitle = TeamAppointmentFormatter.sanitizeNoPersonalPhone(customTitle)
                .ifBlank { TeamAppointmentFormatter.OFFICIAL_TITLE }
                .take(160)
            val cleanIntro = TeamAppointmentFormatter.sanitizeNoPersonalPhone(customIntro)
                .ifBlank { TeamAppointmentFormatter.OFFICIAL_INTRO }
                .take(500)
            val formattedBody = TeamAppointmentFormatter.buildOfficialAnnouncementBody(
                approvedAppointments = approvedMembers,
                introMessage = cleanIntro,
                additionalNote = additionalNote
            )
            val displayDate = SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date())

            val memberSnapshotsPayload = approvedMembers.take(40).map { m ->
                mapOf(
                    "fullName" to TeamAppointmentFormatter.sanitizeNoPersonalPhone(m.fullName).take(100),
                    "initials" to m.initials.ifBlank { TeamAppointmentFormatter.computeInitials(m.fullName) }.take(4),
                    "designation" to TeamAppointmentFormatter.sanitizeNoPersonalPhone(m.designation).take(100),
                    "department" to TeamAppointmentFormatter.sanitizeNoPersonalPhone(m.department).take(80),
                    "company" to CompanyStaticContent.COMPANY_DISPLAY_NAME
                )
            }

            // 4. Resolve all registered team member / account UIDs (deduplicated)
            val recipientUids = resolveRegisteredTeamRecipientUids(actorUid)

            // 5. Persist official announcement record
            val announcementRef = if (safeType == "AUTO_APPOINTMENT") {
                db.collection("official_announcements").document(dedupKey)
            } else {
                db.collection("official_announcements").document()
            }
            path = announcementRef.path
            val announcementId = announcementRef.id

            val featuredName = featuredMember?.fullName?.let {
                TeamAppointmentFormatter.sanitizeNoPersonalPhone(it).take(100)
            }.orEmpty()
            val featuredDesig = featuredMember?.designation?.let {
                TeamAppointmentFormatter.sanitizeNoPersonalPhone(it).take(100)
            }.orEmpty()
            val featuredDept = featuredMember?.department?.let {
                TeamAppointmentFormatter.sanitizeNoPersonalPhone(it).take(80)
            }.orEmpty()

            announcementRef.set(
                mapOf(
                    "title" to cleanTitle,
                    "introMessage" to cleanIntro,
                    "formattedBody" to formattedBody,
                    "announcementType" to safeType,
                    "senderIdentity" to TeamAppointmentFormatter.OFFICIAL_SENDER,
                    "featuredMemberName" to featuredName,
                    "featuredDesignation" to featuredDesig,
                    "featuredDepartment" to featuredDept,
                    "appointedMembers" to memberSnapshotsPayload,
                    "announcementDate" to displayDate,
                    "published" to true,
                    "dedupKey" to dedupKey,
                    "recipientCount" to recipientUids.size,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 6. Dispatch instant, deterministic per-user notifications (zero duplicates!)
            val notifTitle = cleanTitle.take(140)
            val notifBody = TeamAppointmentFormatter.buildNotificationBody(
                featuredMember = featuredMember,
                approvedCount = approvedMembers.size
            )
            val validIdRegex = Regex("^[a-zA-Z0-9_\\-]+$")
            val chunks = recipientUids.filter { it.matches(validIdRegex) }.chunked(400)
            for (chunk in chunks) {
                val batch = db.batch()
                for (uid in chunk) {
                    val notifId = TeamAppointmentFormatter.computeNotificationDocId(announcementId, uid)
                    val notifRef = db.collection("notifications").document(notifId)
                    val payload = mutableMapOf<String, Any>(
                        "userId" to uid,
                        "title" to notifTitle,
                        "body" to notifBody,
                        "category" to "TEAM_APPOINTMENT",
                        "read" to false,
                        "actionTarget" to TeamAppointmentFormatter.ACTION_OPEN_ANNOUNCEMENTS,
                        "announcementId" to announcementId,
                        "senderName" to TeamAppointmentFormatter.OFFICIAL_SENDER,
                        "dedupKey" to dedupKey,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                    if (featuredName.isNotBlank()) payload["memberName"] = featuredName
                    if (featuredDept.isNotBlank()) payload["memberDepartment"] = featuredDept
                    if (featuredDesig.isNotBlank()) payload["memberDesignation"] = featuredDesig
                    batch.set(notifRef, payload)
                }
                batch.commit().await()
            }

            Result.success(
                AnnouncementDispatchOutcome(
                    announcementId = announcementId,
                    recipientCount = recipientUids.size,
                    skippedAsDuplicate = false
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Collects all registered active AnrivonTechX account UIDs (from `users`, `employees.linkedUid`,
     * and `admins`) so every registered team member receives their own personal notification with
     * independent Read/Unread tracking and zero duplicate documents.
     */
    private suspend fun resolveRegisteredTeamRecipientUids(fallbackActorUid: String): List<String> {
        val uids = LinkedHashSet<String>()
        runCatching {
            val usersSnap = db.collection("users").limit(200).get().await()
            usersSnap.documents.forEach { doc ->
                val status = (doc.getString("accountStatus") ?: "ACTIVE").uppercase()
                val uid = doc.getString("userId").orEmpty().ifBlank { doc.id }.trim()
                if (status != "SUSPENDED" && uid.isNotBlank()) {
                    uids.add(uid)
                }
            }
        }
        runCatching {
            val empSnap = db.collection("employees").limit(150).get().await()
            empSnap.documents.forEach { doc ->
                val active = doc.getBoolean("active") ?: true
                val linkedUid = doc.getString("linkedUid").orEmpty().trim()
                if (active && linkedUid.isNotBlank()) {
                    uids.add(linkedUid)
                }
            }
        }
        runCatching {
            val adminSnap = db.collection("admins").limit(50).get().await()
            adminSnap.documents.forEach { doc ->
                if (doc.id.isNotBlank()) uids.add(doc.id.trim())
            }
        }
        if (fallbackActorUid.isNotBlank()) {
            uids.add(fallbackActorUid)
        }
        return uids.toList()
    }

    private fun currentIsoDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
