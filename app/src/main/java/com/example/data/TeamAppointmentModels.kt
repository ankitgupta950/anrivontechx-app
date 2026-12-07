package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest

/**
 * Admin-approved official team appointment record stored in `team_appointments/{appointmentId}`.
 *
 * PRIVACY GUARANTEE:
 * This model intentionally contains NO phone number, NO mobile number, and NO private contact
 * details so Founder and team member personal contact information can never be exposed in
 * announcements, notifications, or public team profiles.
 */
@Keep
@IgnoreExtraProperties
data class TeamAppointmentItem(
    @DocumentId val id: String = "",
    val fullName: String = "",
    val initials: String = "",
    val designation: String = "",
    val department: String = "",
    val company: String = CompanyStaticContent.COMPANY_DISPLAY_NAME,
    val status: String = "APPROVED", // APPROVED, PENDING, INACTIVE
    val displayOrder: Int = 10,
    val appointedDate: String = "",
    val approvedByBrand: String = TeamAppointmentFormatter.OFFICIAL_SENDER,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

/**
 * Privacy-safe snapshot of an appointed member embedded inside an Official Announcement record.
 */
@Keep
@IgnoreExtraProperties
data class AnnouncementMemberSnapshot(
    val fullName: String = "",
    val initials: String = "",
    val designation: String = "",
    val department: String = "",
    val company: String = CompanyStaticContent.COMPANY_DISPLAY_NAME,
)

/**
 * Official company announcement record stored in `official_announcements/{announcementId}`.
 */
@Keep
@IgnoreExtraProperties
data class OfficialAnnouncementItem(
    @DocumentId val id: String = "",
    val title: String = TeamAppointmentFormatter.OFFICIAL_TITLE,
    val introMessage: String = TeamAppointmentFormatter.OFFICIAL_INTRO,
    val formattedBody: String = "",
    val announcementType: String = "AUTO_APPOINTMENT", // AUTO_APPOINTMENT, MANUAL_ANNOUNCEMENT
    val senderIdentity: String = TeamAppointmentFormatter.OFFICIAL_SENDER,
    val featuredMemberName: String = "",
    val featuredDesignation: String = "",
    val featuredDepartment: String = "",
    val appointedMembers: List<AnnouncementMemberSnapshot> = emptyList(),
    val announcementDate: String = "",
    val published: Boolean = true,
    val dedupKey: String = "",
    val recipientCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

/**
 * Pure, deterministic formatting, privacy-enforcement, and deduplication logic for the
 * Official Team Appointment Announcement & Notifications system.
 */
object TeamAppointmentFormatter {

    const val OFFICIAL_TITLE = "🎉 Official Team Appointment Announcement"
    const val OFFICIAL_INTRO =
        "We are pleased to announce the official team appointments at AnrivonTechX."
    const val OFFICIAL_SENDER = "AnrivonTechX"
    const val ACTION_OPEN_ANNOUNCEMENTS = "OFFICIAL_ANNOUNCEMENTS"

    val DESIGNATION_PRESETS: List<String> = listOf(
        "Founder & CEO",
        "CTO & Cybersecurity",
        "Frontend Developer",
        "Software Developer",
        "Business Development Associate",
        "Healthcare Business Development Associate",
        "Biotechnology Research Associate"
    )

    val DEPARTMENT_PRESETS: List<String> = listOf(
        "Executive Leadership",
        "Technology & Cyber Security",
        "Technology & Development",
        "Software Development",
        "Business & Operations",
        "Healthcare Business Development",
        "Biotechnology & Research"
    )

    // Matches international/Indian mobile numbers (e.g., +91 95324 66506, 9532466506, +1-555-123-4567)
    private val PHONE_NUMBER_REGEX = Regex(
        """(?<!\w)(?:\+?\d{1,3}[\s.\-]?)?(?:\(?\d{2,5}\)?[\s.\-]?)?\d{3,5}[\s.\-]?\d{4,6}(?!\w)"""
    )
    private val PERSONAL_PHONE_LABEL_REGEX = Regex(
        """(?i)\b(?:mobile|phone|cell|whatsapp|tel|call|contact\s*no\.?)\s*[:\-]?\s*\[?redacted]?"""
    )

    /**
     * Strips any personal mobile/phone numbers from announcement or notification copy so the
     * Founder's personal mobile number or any private phone number is never exposed.
     */
    fun sanitizeNoPersonalPhone(raw: String): String {
        if (raw.isBlank()) return ""
        val withoutNumbers = PHONE_NUMBER_REGEX.replace(raw) { match ->
            val digitsOnly = match.value.count { it.isDigit() }
            if (digitsOnly >= 8) "[Private Contact Removed]" else match.value
        }
        return PERSONAL_PHONE_LABEL_REGEX.replace(withoutNumbers, "")
            .replace("  ", " ")
            .trim()
    }

    /**
     * Computes clean 2-letter monogram initials from a member's full name.
     * Example: "Ankit Gupta" -> "AG", "Arvind Kumar Verma" -> "AV", "Niraj Gupta" -> "NG".
     */
    fun computeInitials(fullName: String): String {
        val parts = fullName.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "AT"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts.first().first()}${parts.last().first()}".uppercase()
        }
    }

    /**
     * Dynamically constructs the official announcement message from the Admin-approved
     * `team_appointments` database records.
     */
    fun buildOfficialAnnouncementBody(
        approvedAppointments: List<TeamAppointmentItem>,
        introMessage: String = OFFICIAL_INTRO,
        additionalNote: String = ""
    ): String {
        val cleanIntro = sanitizeNoPersonalPhone(introMessage).ifBlank { OFFICIAL_INTRO }
        val sortedApproved = approvedAppointments
            .filter { it.status.equals("APPROVED", ignoreCase = true) && it.fullName.isNotBlank() && it.designation.isNotBlank() }
            .sortedWith(compareBy<TeamAppointmentItem> { it.displayOrder }.thenBy { it.fullName.lowercase() })

        val sb = StringBuilder()
        sb.appendLine(cleanIntro)
        if (sortedApproved.isNotEmpty()) {
            sb.appendLine()
            sortedApproved.forEach { member ->
                val safeDesignation = sanitizeNoPersonalPhone(member.designation)
                val safeName = sanitizeNoPersonalPhone(member.fullName)
                sb.appendLine("- $safeDesignation – $safeName")
            }
        }
        val safeNote = sanitizeNoPersonalPhone(additionalNote)
        if (safeNote.isNotBlank()) {
            sb.appendLine()
            sb.appendLine(safeNote)
        }
        sb.appendLine()
        sb.append("— Official Announcement by $OFFICIAL_SENDER (${CompanyStaticContent.OFFICIAL_EMAIL})")
        return sb.toString().trim().take(3900)
    }

    /**
     * Builds a concise, privacy-safe notification body highlighting member name, designation,
     * and department with AnrivonTechX as the official sender.
     */
    fun buildNotificationBody(
        featuredMember: TeamAppointmentItem?,
        approvedCount: Int
    ): String {
        val raw = if (featuredMember != null && featuredMember.fullName.isNotBlank()) {
            "${featuredMember.fullName} has been officially appointed as ${featuredMember.designation} " +
                "(${featuredMember.department}) at $OFFICIAL_SENDER. " +
                "Tap to view the full Official Team Appointment Announcement ($approvedCount approved roles)."
        } else {
            "$OFFICIAL_INTRO Tap to view all $approvedCount Admin-approved team appointments at $OFFICIAL_SENDER."
        }
        return sanitizeNoPersonalPhone(raw).take(980)
    }

    /**
     * Determines whether saving an appointment represents a new or changed Admin-approved
     * designation that should trigger an automatic announcement (preventing duplicate broadcasts
     * on unchanged re-saves).
     */
    fun shouldAutoAnnounce(
        previous: TeamAppointmentItem?,
        updated: TeamAppointmentItem
    ): Boolean {
        if (!updated.status.equals("APPROVED", ignoreCase = true)) return false
        if (previous == null) return true
        if (!previous.status.equals("APPROVED", ignoreCase = true)) return true
        return !previous.designation.trim().equals(updated.designation.trim(), ignoreCase = true) ||
            !previous.department.trim().equals(updated.department.trim(), ignoreCase = true) ||
            !previous.fullName.trim().equals(updated.fullName.trim(), ignoreCase = true)
    }

    /**
     * Deterministic idempotency key for an auto-generated appointment announcement.
     */
    fun computeAppointmentDedupKey(
        appointmentId: String,
        fullName: String,
        designation: String,
        department: String
    ): String {
        val canonical = "${appointmentId.trim().lowercase()}|${fullName.trim().lowercase()}|" +
            "${designation.trim().lowercase()}|${department.trim().lowercase()}"
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(canonical.toByteArray(Charsets.UTF_8))
            .take(12)
            .joinToString("") { "%02x".format(it) }
        return "auto_appt_$digest"
    }

    /**
     * Deterministic Firestore document ID for a per-user announcement notification.
     * Guarantees that dispatching the same announcement to the same recipient can NEVER create
     * duplicate notification documents.
     */
    fun computeNotificationDocId(announcementId: String, recipientUid: String): String {
        val safeAnn = announcementId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(48)
        val safeUid = recipientUid.replace(Regex("[^a-zA-Z0-9_-]"), "").take(56)
        return "ta_${safeAnn}_${safeUid}".take(120)
    }

    /**
     * Authentic current AnrivonTechX team roster used only when Admin explicitly taps
     * "Initialize Official AnrivonTechX Roster" in the Admin Appointments dashboard.
     * Zero invented people or private phone numbers.
     */
    fun defaultOfficialRoster(todayIso: String): List<TeamAppointmentItem> = listOf(
        TeamAppointmentItem(
            id = "appt_ankit_gupta",
            fullName = CompanyStaticContent.FOUNDER_NAME,
            initials = CompanyStaticContent.FOUNDER_INITIALS,
            designation = "Founder & CEO",
            department = "Executive Leadership",
            company = CompanyStaticContent.COMPANY_DISPLAY_NAME,
            status = "APPROVED",
            displayOrder = 1,
            appointedDate = todayIso,
            approvedByBrand = OFFICIAL_SENDER
        ),
        TeamAppointmentItem(
            id = "appt_rudra_roy",
            fullName = "Rudra Roy",
            initials = "RR",
            designation = "CTO & Cybersecurity",
            department = "Technology & Cyber Security",
            company = CompanyStaticContent.COMPANY_DISPLAY_NAME,
            status = "APPROVED",
            displayOrder = 2,
            appointedDate = todayIso,
            approvedByBrand = OFFICIAL_SENDER
        ),
        TeamAppointmentItem(
            id = "appt_arvind_kumar_verma",
            fullName = "Arvind Kumar Verma",
            initials = "AV",
            designation = "Frontend Developer",
            department = "Technology & Development",
            company = CompanyStaticContent.COMPANY_DISPLAY_NAME,
            status = "APPROVED",
            displayOrder = 3,
            appointedDate = todayIso,
            approvedByBrand = OFFICIAL_SENDER
        ),
        TeamAppointmentItem(
            id = "appt_akhilesh_goswami",
            fullName = "Akhilesh Goswami",
            initials = "AG",
            designation = "Software Developer",
            department = "Software Development",
            company = CompanyStaticContent.COMPANY_DISPLAY_NAME,
            status = "APPROVED",
            displayOrder = 4,
            appointedDate = todayIso,
            approvedByBrand = OFFICIAL_SENDER
        ),
        TeamAppointmentItem(
            id = "appt_rishav_raj",
            fullName = "Rishav Raj",
            initials = "RR",
            designation = "Business Development Associate",
            department = "Business & Operations",
            company = CompanyStaticContent.COMPANY_DISPLAY_NAME,
            status = "APPROVED",
            displayOrder = 5,
            appointedDate = todayIso,
            approvedByBrand = OFFICIAL_SENDER
        ),
        TeamAppointmentItem(
            id = "appt_niraj_gupta",
            fullName = "Niraj Gupta",
            initials = "NG",
            designation = "Healthcare Business Development Associate",
            department = "Healthcare Business Development",
            company = CompanyStaticContent.COMPANY_DISPLAY_NAME,
            status = "APPROVED",
            displayOrder = 6,
            appointedDate = todayIso,
            approvedByBrand = OFFICIAL_SENDER
        )
    )
}
