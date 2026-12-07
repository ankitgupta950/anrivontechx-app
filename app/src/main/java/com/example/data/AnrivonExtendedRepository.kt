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

/**
 * Modular repository extension for ANRIVONTECHX enterprise SaaS workflows:
 * - Project Management (milestones, tasks, deliverables, comments, delivery confirmation)
 * - Employee Directory & RBAC staff role management
 * - Notifications & Admin Broadcast Announcements
 * - Append-Only Security & Activity Audit Logs
 * - Site Content CMS & GST Billing/Payments/Refunds
 * - CRM Lead Assignment & Follow-Up Reminders
 * - Privacy Consent, Data Deletion Requests & Self-Service Account Deletion
 */
class AnrivonExtendedRepository(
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

    // --- PROJECTS ---

    fun observeProjects(userId: String, isAdmin: Boolean): Flow<List<ProjectItem>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("projects").limit(100)
        } else {
            db.collection("projects").whereEqualTo("userId", userId).limit(50)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ProjectItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "projects")
        )
    }

    suspend fun saveProjectAdmin(project: ProjectItem): Result<String> {
        var path = "projects"
        return try {
            requireUserId()
            require(project.userId.isNotBlank()) { "Select a registered client for this project." }
            require(project.title.trim().length in 2..120) { "Project title must be 2–120 characters." }
            require(project.serviceType.trim().length in 2..100) { "Service type is required." }
            require(project.startDate.trim().length >= 4 && project.estimatedDeliveryDate.trim().length >= 4) {
                "Start date and estimated delivery date are required."
            }

            val safeStatus = project.status.uppercase().takeIf {
                it in setOf("PLANNING", "IN_PROGRESS", "REVIEW", "DELIVERED", "COMPLETED", "ON_HOLD")
            } ?: "PLANNING"

            val milestonesPayload = project.milestones.take(25).map { m ->
                mapOf(
                    "title" to m.title.trim().take(120),
                    "dueDate" to m.dueDate.trim().take(40),
                    "status" to m.status.uppercase().takeIf { it in setOf("PENDING", "IN_PROGRESS", "COMPLETED") }.orEmpty().ifBlank { "PENDING" },
                    "weight" to m.weight.coerceIn(0, 100)
                )
            }
            val tasksPayload = project.tasks.take(50).map { t ->
                mapOf(
                    "title" to t.title.trim().take(140),
                    "assignee" to t.assignee.trim().take(100),
                    "status" to t.status.uppercase().takeIf { it in setOf("TODO", "IN_PROGRESS", "DONE") }.orEmpty().ifBlank { "TODO" },
                    "priority" to t.priority.uppercase().takeIf { it in setOf("LOW", "MEDIUM", "HIGH", "URGENT") }.orEmpty().ifBlank { "MEDIUM" }
                )
            }
            val deliverablesPayload = project.deliverables.take(30).map { d ->
                val cleanUrl = d.url.trim().takeIf { it.isEmpty() || it.startsWith("https://") } ?: ""
                mapOf(
                    "name" to d.name.trim().take(140),
                    "url" to cleanUrl.take(300),
                    "uploadedBy" to d.uploadedBy.trim().take(100),
                    "uploadedAt" to d.uploadedAt.trim().take(40)
                )
            }
            val commentsPayload = project.comments.take(100).map { c ->
                mapOf(
                    "authorName" to c.authorName.trim().take(100),
                    "authorRole" to c.authorRole.trim().take(30),
                    "message" to c.message.trim().take(600),
                    "createdAtStr" to c.createdAtStr.trim().take(40)
                )
            }

            val isNew = project.id.isBlank()
            val docRef = if (isNew) db.collection("projects").document() else db.collection("projects").document(project.id)
            path = docRef.path

            val base = mapOf(
                "userId" to project.userId.trim(),
                "clientName" to project.clientName.trim().ifBlank { "Client" }.take(100),
                "title" to project.title.trim(),
                "serviceType" to project.serviceType.trim(),
                "description" to project.description.trim().take(2000),
                "status" to safeStatus,
                "progressPercent" to project.progressPercent.coerceIn(0, 100),
                "assignedTeam" to project.assignedTeam.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(20),
                "leadAssignee" to project.leadAssignee.trim().take(100),
                "startDate" to project.startDate.trim().take(40),
                "estimatedDeliveryDate" to project.estimatedDeliveryDate.trim().take(40),
                "budgetInr" to project.budgetInr.coerceIn(0L, 50_000_000L),
                "currency" to CURRENCY_CODE_INR,
                "deliveryConfirmedByClient" to project.deliveryConfirmedByClient,
                "milestones" to milestonesPayload,
                "tasks" to tasksPayload,
                "deliverables" to deliverablesPayload,
                "comments" to commentsPayload,
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            if (isNew) {
                docRef.set(base + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(base).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (project.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addProjectComment(
        project: ProjectItem,
        authorName: String,
        authorRole: String,
        message: String,
        createdAtStr: String
    ): Result<Unit> {
        val path = "projects/${project.id}"
        return try {
            requireUserId()
            require(project.id.isNotBlank()) { "Project ID missing." }
            val cleanMsg = message.trim()
            require(cleanMsg.length in 2..600) { "Comment must be between 2 and 600 characters." }
            val updatedList = (project.comments + ProjectComment(
                authorName = authorName.trim().ifBlank { "User" }.take(100),
                authorRole = authorRole.trim().take(30),
                message = cleanMsg,
                createdAtStr = createdAtStr.trim().take(40)
            )).take(100).map { c ->
                mapOf(
                    "authorName" to c.authorName,
                    "authorRole" to c.authorRole,
                    "message" to c.message,
                    "createdAtStr" to c.createdAtStr
                )
            }
            db.collection("projects").document(project.id).update(
                mapOf(
                    "comments" to updatedList,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun confirmProjectDeliveryClient(projectId: String): Result<Unit> {
        val path = "projects/$projectId"
        return try {
            requireUserId()
            require(projectId.isNotBlank()) { "Project ID missing." }
            db.collection("projects").document(projectId).update(
                mapOf(
                    "deliveryConfirmedByClient" to true,
                    "status" to "COMPLETED",
                    "progressPercent" to 100,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- EMPLOYEES & RBAC ---

    fun observeEmployees(isAdmin: Boolean): Flow<List<EmployeeItem>> = flow {
        val uid = requireUserId()
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("employees").limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(EmployeeItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.fullName.lowercase() }
                }
                .logAndRethrow(uid, OperationType.LIST, "employees")
        )
    }

    suspend fun saveEmployeeAdmin(employee: EmployeeItem): Result<String> {
        var path = "employees"
        return try {
            requireUserId()
            require(employee.fullName.trim().length in 2..100) { "Employee name must be 2–100 chars." }
            require(employee.email.trim().length in 3..150) { "Employee email is required." }
            require(employee.roleTitle.trim().length in 2..80) { "Role title is required." }

            val safeDept = employee.department.uppercase().takeIf {
                it in setOf("ENGINEERING", "DESIGN", "AI_ML", "SALES", "SUPPORT", "MANAGEMENT")
            } ?: "ENGINEERING"
            val safeAccess = employee.accessLevel.uppercase().takeIf {
                it in setOf("SUPER_ADMIN", "STAFF", "MEMBER")
            } ?: "MEMBER"

            val isNew = employee.id.isBlank()
            val docRef = if (isNew) db.collection("employees").document() else db.collection("employees").document(employee.id)
            path = docRef.path

            val base = mapOf(
                "fullName" to employee.fullName.trim(),
                "email" to employee.email.trim(),
                "phone" to employee.phone.trim().take(30),
                "roleTitle" to employee.roleTitle.trim(),
                "department" to safeDept,
                "accessLevel" to safeAccess,
                "linkedUid" to employee.linkedUid.trim().take(128),
                "active" to employee.active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                docRef.set(base + ("createdAt" to FieldValue.serverTimestamp())).await()
            } else {
                docRef.update(base).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (employee.id.isBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEmployeeAdmin(employeeId: String): Result<Unit> {
        val path = "employees/$employeeId"
        return try {
            requireUserId()
            require(employeeId.isNotBlank()) { "Employee ID missing." }
            db.collection("employees").document(employeeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun setUserRbacRoleAdmin(
        targetUid: String,
        targetEmail: String,
        newRole: String,
        grantedByEmail: String
    ): Result<Unit> {
        val path = "admins/$targetUid"
        return try {
            requireUserId()
            require(targetUid.isNotBlank()) { "Target user UID is required." }
            val safeRole = newRole.uppercase().takeIf { it in setOf("CLIENT", "STAFF", "SUPER_ADMIN") } ?: "CLIENT"
            val adminRef = db.collection("admins").document(targetUid)
            if (safeRole == "CLIENT") {
                adminRef.delete().await()
            } else {
                adminRef.set(
                    mapOf(
                        "email" to targetEmail.trim().take(150),
                        "role" to safeRole,
                        "grantedBy" to grantedByEmail.trim().ifBlank { "super_admin" }.take(150),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val userRef = db.collection("users").document(targetUid)
            if (userRef.get().await().exists()) {
                userRef.update(
                    mapOf(
                        "role" to safeRole,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- CRM ENHANCEMENTS ---

    suspend fun updateLeadCrmAdmin(
        leadId: String,
        status: String,
        assignedTo: String,
        followUpDate: String,
        adminNotes: String
    ): Result<Unit> {
        val path = "leads/$leadId"
        return try {
            requireUserId()
            require(leadId.isNotBlank()) { "Lead ID missing." }
            val safeStatus = status.uppercase().takeIf {
                it in setOf("NEW", "INTERESTED", "PENDING", "CONTACTED", "QUALIFIED", "CONVERTED", "WON", "REJECTED", "LOST")
            } ?: "NEW"
            db.collection("leads").document(leadId).update(
                mapOf(
                    "status" to safeStatus,
                    "assignedTo" to assignedTo.trim().take(120),
                    "followUpDate" to followUpDate.trim().take(40),
                    "adminNotes" to adminNotes.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- GST INVOICES, PAYMENTS & REFUNDS ---

    suspend fun createGstInvoiceAdmin(invoice: InvoiceItem): Result<String> {
        var path = "invoices"
        return try {
            requireUserId()
            require(invoice.userId.isNotBlank()) { "Select a client for this invoice." }
            require(invoice.invoiceNumber.trim().length in 3..40) { "Invoice number must be 3–40 characters." }
            require(invoice.productName.trim().length in 2..100) { "Product / service description required." }
            val breakdown = GstInvoicePdfGenerator.calculateGst(
                subtotalInr = invoice.subtotalInr.takeIf { it > 0L } ?: invoice.amountInr,
                gstRatePercent = invoice.gstRatePercent.coerceIn(0, 28)
            )
            val docRef = db.collection("invoices").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to invoice.userId.trim(),
                    "invoiceNumber" to invoice.invoiceNumber.trim(),
                    "clientName" to invoice.clientName.trim().ifBlank { "Client" }.take(100),
                    "productName" to invoice.productName.trim(),
                    "amountInr" to breakdown.grandTotalInr.coerceIn(0L, 50_000_000L),
                    "currency" to CURRENCY_CODE_INR,
                    "status" to invoice.status.uppercase().takeIf { it in setOf("PAID", "DUE", "OVERDUE", "REFUNDED") }.orEmpty().ifBlank { "DUE" },
                    "issuedDate" to invoice.issuedDate.trim().take(40),
                    "dueDate" to invoice.dueDate.trim().take(40),
                    "subtotalInr" to breakdown.subtotalInr.coerceIn(0L, 50_000_000L),
                    "gstRatePercent" to breakdown.gstRatePercent,
                    "gstAmountInr" to breakdown.gstAmountInr.coerceIn(0L, 50_000_000L),
                    "sacCode" to invoice.sacCode.trim().ifBlank { "998314" }.take(20),
                    "clientGstin" to invoice.clientGstin.trim().take(20),
                    "paymentMethod" to invoice.paymentMethod.trim().take(40),
                    "paymentReference" to invoice.paymentReference.trim().take(120),
                    "paidAtDate" to invoice.paidAtDate.trim().take(40),
                    "receiptNumber" to invoice.receiptNumber.trim().take(40),
                    "refundStatus" to "NONE",
                    "demoTag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateInvoicePaymentAdmin(
        invoiceId: String,
        status: String,
        paymentMethod: String,
        paymentReference: String,
        paidAtDate: String,
        receiptNumber: String,
        refundStatus: String
    ): Result<Unit> {
        val path = "invoices/$invoiceId"
        return try {
            requireUserId()
            require(invoiceId.isNotBlank()) { "Invoice ID missing." }
            val safeStatus = status.uppercase().takeIf { it in setOf("PAID", "DUE", "OVERDUE", "REFUNDED") } ?: "DUE"
            val safeRefund = refundStatus.uppercase().takeIf { it in setOf("NONE", "REQUESTED", "PROCESSED", "REJECTED") } ?: "NONE"
            db.collection("invoices").document(invoiceId).update(
                mapOf(
                    "status" to safeStatus,
                    "paymentMethod" to paymentMethod.trim().take(40),
                    "paymentReference" to paymentReference.trim().take(120),
                    "paidAtDate" to paidAtDate.trim().take(40),
                    "receiptNumber" to receiptNumber.trim().take(40),
                    "refundStatus" to safeRefund,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- SUPPORT TICKET WITH OPTIONAL ATTACHMENT ---

    suspend fun createSupportTicketWithAttachment(
        clientName: String,
        clientEmail: String,
        productName: String,
        subject: String,
        description: String,
        priority: String,
        attachmentName: String,
        attachmentUrl: String
    ): Result<String> {
        var path = "support_tickets"
        return try {
            val uid = requireUserId()
            require(subject.trim().length in 3..140) { "Subject must be 3–140 characters." }
            require(description.trim().length in 5..2000) { "Description must be 5–2000 characters." }
            val safePriority = priority.uppercase().takeIf { it in setOf("LOW", "MEDIUM", "HIGH", "URGENT") } ?: "MEDIUM"
            val cleanUrl = attachmentUrl.trim()
            require(cleanUrl.isEmpty() || cleanUrl.startsWith("https://")) {
                "Attachment URL must use https://."
            }
            val docRef = db.collection("support_tickets").document()
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "clientName" to clientName.trim().ifBlank { "Client" }.take(100),
                "clientEmail" to clientEmail.trim().take(150),
                "productName" to productName.trim().ifBlank { "General Support" }.take(100),
                "subject" to subject.trim(),
                "description" to description.trim(),
                "priority" to safePriority,
                "status" to "OPEN",
                "adminReply" to "",
                "demoTag" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (attachmentName.trim().isNotEmpty()) {
                payload["attachmentName"] = attachmentName.trim().take(140)
            }
            if (cleanUrl.isNotEmpty()) {
                payload["attachmentUrl"] = cleanUrl.take(300)
            }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- NOTIFICATIONS & ANNOUNCEMENTS ---

    fun observeNotifications(userId: String, isAdmin: Boolean): Flow<List<NotificationItem>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("notifications").limit(100)
        } else {
            db.collection("notifications")
                .whereIn("userId", listOf(userId, BROADCAST_ALL_CLIENTS))
                .limit(60)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "notifications")
        )
    }

    suspend fun createNotificationAdmin(
        targetUserId: String,
        title: String,
        body: String,
        category: String,
        actionTarget: String = ""
    ): Result<Unit> {
        var path = "notifications"
        return try {
            requireUserId()
            require(title.trim().length in 2..140) { "Notification title must be 2–140 chars." }
            require(body.trim().length in 2..1000) { "Notification message must be 2–1000 chars." }
            val safeCategory = category.uppercase().takeIf {
                it in setOf("LEAD", "PROJECT", "INVOICE", "PAYMENT", "SUPPORT", "ANNOUNCEMENT", "QUOTATION")
            } ?: "ANNOUNCEMENT"
            val docRef = db.collection("notifications").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to targetUserId.trim().ifBlank { BROADCAST_ALL_CLIENTS },
                    "title" to title.trim(),
                    "body" to body.trim(),
                    "category" to safeCategory,
                    "read" to false,
                    "actionTarget" to actionTarget.trim().take(60),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        setNotificationReadState(notificationId, read = true)

    suspend fun setNotificationReadState(notificationId: String, read: Boolean): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            require(notificationId.isNotBlank()) { "Notification ID missing." }
            db.collection("notifications").document(notificationId).update("read", read).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- APPEND-ONLY ACTIVITY LOGS ---

    fun observeActivityLogs(isAdmin: Boolean): Flow<List<ActivityLogItem>> = flow {
        val uid = requireUserId()
        if (!isAdmin) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("activity_logs").limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ActivityLogItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "activity_logs")
        )
    }

    suspend fun appendActivityLog(
        actorEmail: String,
        actorRole: String,
        action: String,
        targetCollection: String,
        targetId: String,
        summary: String
    ) {
        runCatching {
            val uid = auth.currentUser?.uid ?: return
            val safeRole = actorRole.uppercase().takeIf { it in setOf("CLIENT", "STAFF", "SUPER_ADMIN") } ?: "CLIENT"
            db.collection("activity_logs").document().set(
                mapOf(
                    "actorUid" to uid,
                    "actorEmail" to actorEmail.trim().take(150),
                    "actorRole" to safeRole,
                    "action" to action.trim().take(80),
                    "targetCollection" to targetCollection.trim().take(60),
                    "targetId" to targetId.trim().take(128),
                    "summary" to summary.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // --- SITE CONTENT CMS ---

    fun observeSiteContent(): Flow<SiteContentConfig?> = flow {
        val uid = requireUserId()
        val path = "company_settings/${SiteContentConfig.DOC_ID}"
        emitAll(
            db.collection("company_settings").document(SiteContentConfig.DOC_ID)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        val loaded = snap.toObject(SiteContentConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        if (loaded != null && (loaded.supportEmail.isBlank() || loaded.supportEmail.equals("contact@anrivontechx.com", ignoreCase = true))) {
                            loaded.copy(supportEmail = CompanyStaticContent.OFFICIAL_EMAIL)
                        } else {
                            loaded
                        }
                    } else null
                }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    suspend fun saveSiteContentAdmin(config: SiteContentConfig): Result<Unit> {
        val path = "company_settings/${SiteContentConfig.DOC_ID}"
        return try {
            requireUserId()
            require(config.heroHeadline.trim().length in 3..160) { "Hero headline must be 3–160 chars." }
            require(config.companyLegalName.trim().length in 2..120) { "Company legal name is required." }
            require(config.supportEmail.trim().length in 3..150) { "Support email is required." }
            val docRef = db.collection("company_settings").document(SiteContentConfig.DOC_ID)
            val existing = docRef.get().await()
            val payload = mapOf(
                "heroHeadline" to config.heroHeadline.trim(),
                "heroSubtitle" to config.heroSubtitle.trim().take(400),
                "announcementBanner" to config.announcementBanner.trim().take(260),
                "companyLegalName" to config.companyLegalName.trim(),
                "companyGstin" to config.companyGstin.trim().take(25),
                "companyAddress" to config.companyAddress.trim().take(300),
                "supportEmail" to config.supportEmail.trim(),
                "supportHours" to config.supportHours.trim().take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(payload).await()
            } else {
                docRef.set(payload + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- PRIVACY, CONSENT & DATA / ACCOUNT DELETION ---

    suspend fun saveUserConsent(userId: String, accepted: Boolean): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user consent update." }
            db.collection("users").document(userId).update(
                mapOf(
                    "consentAccepted" to accepted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeDeletionRequests(userId: String, isAdmin: Boolean): Flow<List<DeletionRequestItem>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("deletion_requests").limit(100)
        } else {
            db.collection("deletion_requests").whereEqualTo("userId", userId).limit(20)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(DeletionRequestItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "deletion_requests")
        )
    }

    suspend fun submitDeletionRequest(
        email: String,
        requestType: String,
        reason: String
    ): Result<Unit> {
        var path = "deletion_requests"
        return try {
            val uid = requireUserId()
            val safeType = requestType.uppercase().takeIf { it in setOf("DATA_DELETION", "ACCOUNT_DELETION") }
                ?: "DATA_DELETION"
            val docRef = db.collection("deletion_requests").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "email" to email.trim().take(150),
                    "requestType" to safeType,
                    "reason" to reason.trim().take(1000),
                    "status" to "SUBMITTED",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDeletionRequestAdmin(requestId: String, status: String): Result<Unit> {
        val path = "deletion_requests/$requestId"
        return try {
            requireUserId()
            val safeStatus = status.uppercase().takeIf { it in setOf("SUBMITTED", "IN_REVIEW", "COMPLETED") }
                ?: "IN_REVIEW"
            db.collection("deletion_requests").document(requestId).update(
                mapOf(
                    "status" to safeStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOwnAccountAndProfile(reason: String): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
        val uid = user.uid
        val email = user.email.orEmpty()
        return try {
            // 1. Log compliance erasure request so remaining billing/legal records can be processed
            submitDeletionRequest(email = email.ifBlank { CompanyStaticContent.OFFICIAL_EMAIL }, requestType = "ACCOUNT_DELETION", reason = reason)
            // 2. Delete client profile document in Firestore
            runCatching { db.collection("users").document(uid).delete().await() }
            // 3. Delete Firebase Authentication user
            user.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
