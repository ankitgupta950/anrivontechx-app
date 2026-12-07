package com.example.data

import android.content.Context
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

class AnrivonRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseService.auth,
) {
    constructor(context: Context) : this(
        db = run {
            val status = FirebaseService.initialize(context)
            check(status is FirebaseConfigStatus.Ready) {
                (status as? FirebaseConfigStatus.Error)?.message
                    ?: "FirebaseService failed to initialize."
            }
            FirebaseService.firestore
        },
        auth = FirebaseService.auth
    )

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

    // --- ROLE & PROFILE ---

    suspend fun resolveIsAdmin(uid: String, email: String?, emailVerified: Boolean): Result<Boolean> {
        val path = "admins/$uid"
        return try {
            if (emailVerified && email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
                return Result.success(true)
            }
            val doc = db.collection("admins").document(uid).get().await()
            Result.success(doc.exists())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun ensureUserProfile(
        uid: String,
        displayName: String,
        email: String,
        isAdmin: Boolean,
        phone: String = "",
        authMethod: String = "GOOGLE",
        phoneVerified: Boolean = false,
    ): Result<Unit> {
        val path = "users/$uid"
        return try {
            val currentUid = requireUserId()
            check(currentUid == uid) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val cleanPhone = phone.trim().take(30)
                val safeAuthMethod = if (authMethod == "MOBILE_OTP") "MOBILE_OTP" else "GOOGLE"
                val safeName = displayName.trim()
                    .ifBlank { email.substringBefore('@') }
                    .ifBlank { if (cleanPhone.isNotBlank()) "AnrivonTechX Member" else "User" }
                    .take(100)
                val safeEmail = email.trim().take(150)
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to safeName,
                    "email" to safeEmail,
                    "companyName" to "",
                    "phone" to cleanPhone,
                    "industry" to "",
                    "role" to if (isAdmin) "SUPER_ADMIN" else "CLIENT",
                    "accountStatus" to "ACTIVE",
                    "authMethod" to safeAuthMethod,
                    "phoneVerified" to (phoneVerified && safeAuthMethod == "MOBILE_OTP" && cleanPhone.isNotBlank()),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    suspend fun updateOwnProfile(
        userId: String,
        fullName: String,
        companyName: String,
        phone: String,
        industry: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user profile update." }
            val cleanName = fullName.trim()
            require(cleanName.length in 1..100) { "Full name must be between 1 and 100 characters." }
            db.collection("users").document(userId).update(
                mapOf(
                    "fullName" to cleanName,
                    "companyName" to companyName.trim().take(120),
                    "phone" to phone.trim().take(30),
                    "industry" to industry.trim().take(80),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    // --- CATALOG STREAMS ---

    fun observeProducts(isAdmin: Boolean): Flow<List<ProductItem>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("products")
        } else {
            db.collection("products").whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(ProductItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.demoTag }
                        .sortedBy { it.code }
                }
                .logAndRethrow(uid, OperationType.LIST, "products")
        )
    }

    fun observePricingPlans(isAdmin: Boolean): Flow<List<PricingPlanItem>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("pricing_plans")
        } else {
            db.collection("pricing_plans").whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(PricingPlanItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.demoTag }
                        .sortedBy { it.effectivePriceInr }
                }
                .logAndRethrow(uid, OperationType.LIST, "pricing_plans")
        )
    }

    fun observeSocialMediaConfig(): Flow<SocialMediaConfig?> = flow {
        val uid = requireUserId()
        val path = "company_settings/${SocialMediaConfig.DOC_ID}"
        emitAll(
            db.collection("company_settings").document(SocialMediaConfig.DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            SocialMediaConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    // --- CLIENT & ADMIN DATA STREAMS ---

    fun observeDemoRequests(userId: String, isAdmin: Boolean): Flow<List<DemoRequestItem>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("demo_requests")
        } else {
            db.collection("demo_requests").whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(DemoRequestItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.demoTag }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "demo_requests")
        )
    }

    fun observeLeads(userId: String, isAdmin: Boolean): Flow<List<LeadItem>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("leads")
        } else {
            db.collection("leads").whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(LeadItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.demoTag }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "leads")
        )
    }

    fun observeSubscriptions(userId: String, isAdmin: Boolean): Flow<List<SubscriptionItem>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("subscriptions")
        } else {
            db.collection("subscriptions").whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(SubscriptionItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.demoTag }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "subscriptions")
        )
    }

    fun observeInvoices(userId: String, isAdmin: Boolean): Flow<List<InvoiceItem>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("invoices")
        } else {
            db.collection("invoices").whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(InvoiceItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.demoTag }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "invoices")
        )
    }

    fun observeSupportTickets(userId: String, isAdmin: Boolean): Flow<List<SupportTicketItem>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("support_tickets")
        } else {
            db.collection("support_tickets").whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicketItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { !it.demoTag }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "support_tickets")
        )
    }

    fun observeQuotations(userId: String, isAdmin: Boolean): Flow<List<QuotationItem>> = flow {
        val uid = requireUserId()
        val query = if (isAdmin) {
            db.collection("quotations")
        } else {
            db.collection("quotations").whereEqualTo("userId", userId)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(QuotationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "quotations")
        )
    }

    fun observeAllClients(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "users")
        )
    }

    // --- CLIENT MUTATIONS ---

    suspend fun createDemoRequest(
        fullName: String,
        email: String,
        companyName: String,
        phone: String,
        productName: String,
        preferredDate: String,
        notes: String
    ): Result<Unit> {
        var path = "demo_requests"
        return try {
            val uid = requireUserId()
            require(fullName.trim().length in 2..100) { "Please enter your full name (2–100 chars)." }
            require(email.trim().length in 3..150) { "Please enter a valid work email." }
            require(companyName.trim().length in 2..120) { "Please enter your organization name." }
            require(phone.trim().length in 5..30) { "Please enter a valid phone number." }
            require(productName.trim().length in 2..100) { "Please select a product." }
            require(preferredDate.trim().length in 4..40) { "Please specify a preferred demo date." }

            val docRef = db.collection("demo_requests").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "fullName" to fullName.trim(),
                    "email" to email.trim(),
                    "companyName" to companyName.trim(),
                    "phone" to phone.trim(),
                    "productName" to productName.trim(),
                    "preferredDate" to preferredDate.trim(),
                    "notes" to notes.trim().take(1000),
                    "status" to "PENDING",
                    "adminNotes" to "",
                    "demoTag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun cancelDemoRequest(requestId: String): Result<Unit> {
        val path = "demo_requests/$requestId"
        return try {
            requireUserId()
            require(requestId.isNotBlank()) { "Demo request ID missing." }
            db.collection("demo_requests").document(requestId).update(
                mapOf(
                    "status" to "CANCELLED",
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun createLead(
        name: String,
        email: String,
        phone: String,
        company: String,
        subject: String,
        message: String,
        source: String
    ): Result<Unit> {
        var path = "leads"
        return try {
            val uid = requireUserId()
            require(name.trim().length in 2..100) { "Please enter your name." }
            require(email.trim().length in 3..150) { "Please enter your email." }
            require(subject.trim().length in 2..120) { "Please enter an inquiry subject." }
            require(message.trim().length in 5..1500) { "Message must be at least 5 characters." }
            val safeSource = if (source in listOf("CONTACT_FORM", "PRICING_INQUIRY", "SERVICE_INQUIRY", "QUOTATION_INQUIRY", "AI_CHATBOT")) {
                source
            } else "CONTACT_FORM"

            val docRef = db.collection("leads").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "name" to name.trim(),
                    "email" to email.trim(),
                    "phone" to phone.trim().take(30),
                    "company" to company.trim().take(120),
                    "subject" to subject.trim(),
                    "message" to message.trim(),
                    "source" to safeSource,
                    "status" to "NEW",
                    "demoTag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun createSupportTicket(
        clientName: String,
        clientEmail: String,
        productName: String,
        subject: String,
        description: String,
        priority: String
    ): Result<Unit> {
        var path = "support_tickets"
        return try {
            val uid = requireUserId()
            require(subject.trim().length in 3..140) { "Subject must be 3–140 characters." }
            require(description.trim().length in 5..2000) { "Description must be at least 5 characters." }
            val safePriority = if (priority in listOf("LOW", "MEDIUM", "HIGH", "URGENT")) {
                priority
            } else "MEDIUM"

            val docRef = db.collection("support_tickets").document()
            path = docRef.path
            docRef.set(
                mapOf(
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
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun closeSupportTicket(ticketId: String): Result<Unit> {
        val path = "support_tickets/$ticketId"
        return try {
            requireUserId()
            require(ticketId.isNotBlank()) { "Ticket ID missing." }
            db.collection("support_tickets").document(ticketId).update(
                mapOf(
                    "status" to "CLOSED",
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun createQuotationRequest(
        clientName: String,
        clientEmail: String,
        clientPhone: String,
        companyName: String,
        selectedServices: List<String>,
        requirements: String,
        timeline: String,
        estimatedAmountInr: Long,
        includesExclusionsAck: Boolean
    ): Result<Unit> {
        var path = "quotations"
        return try {
            val uid = requireUserId()
            val cleanServices = selectedServices.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(10)
            require(cleanServices.isNotEmpty()) { "Select at least one service for your quotation." }
            require(clientName.trim().length in 2..100) { "Please enter your full name (2–100 chars)." }
            require(clientEmail.trim().length in 3..150) { "Please enter a valid email address." }
            require(clientPhone.trim().length in 5..30) { "Please enter a valid phone / WhatsApp number." }
            require(requirements.trim().length in 5..2000) { "Please describe your project requirements (min 5 chars)." }
            require(includesExclusionsAck) { "Please acknowledge extra cost exclusions (domain, hosting, maintenance, API usage)." }

            val docRef = db.collection("quotations").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "clientName" to clientName.trim(),
                    "clientEmail" to clientEmail.trim(),
                    "clientPhone" to clientPhone.trim(),
                    "companyName" to companyName.trim().take(120),
                    "selectedServices" to cleanServices,
                    "requirements" to requirements.trim(),
                    "timeline" to timeline.trim().take(80),
                    "estimatedAmountInr" to estimatedAmountInr.coerceIn(0L, 50_000_000L),
                    "quotedAmountInr" to 0L,
                    "currency" to CURRENCY_CODE_INR,
                    "status" to "ESTIMATE_REQUESTED",
                    "adminNotes" to "",
                    "includesExclusionsAck" to includesExclusionsAck,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun declineQuotationClient(quotationId: String): Result<Unit> {
        val path = "quotations/$quotationId"
        return try {
            requireUserId()
            require(quotationId.isNotBlank()) { "Quotation ID missing." }
            db.collection("quotations").document(quotationId).update(
                mapOf(
                    "status" to "DECLINED",
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    // --- ADMIN MUTATIONS ---

    suspend fun saveProduct(product: ProductItem): Result<Unit> {
        var path = "products"
        return try {
            requireUserId()
            val cleanFeatures = product.features.map { it.trim() }.filter { it.isNotEmpty() }.take(15)
            require(cleanFeatures.isNotEmpty()) { "Include at least one feature." }
            require(product.code.trim().length in 2..20) { "Product code must be 2–20 chars." }
            require(product.name.trim().length in 2..100) { "Product name must be 2–100 chars." }
            require(product.description.trim().length in 5..1000) { "Description must be 5–1000 chars." }

            val isNew = product.id.isBlank()
            val docRef = if (isNew) {
                db.collection("products").document()
            } else {
                db.collection("products").document(product.id)
            }
            path = docRef.path

            if (isNew) {
                docRef.set(
                    mapOf(
                        "code" to product.code.trim(),
                        "name" to product.name.trim(),
                        "category" to product.category.trim().ifBlank { "Web & AI" }.take(50),
                        "tagline" to product.tagline.trim().ifBlank { product.name.trim() }.take(160),
                        "description" to product.description.trim(),
                        "features" to cleanFeatures,
                        "monthlyPrice" to product.monthlyPrice.coerceIn(0L, 50_000_000L),
                        "annualPrice" to product.annualPrice.coerceIn(0L, 50_000_000L),
                        "oneTimePrice" to product.oneTimePrice.coerceIn(0L, 50_000_000L),
                        "currency" to CURRENCY_CODE_INR,
                        "published" to product.published,
                        "featured" to product.featured,
                        "demoTag" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "code" to product.code.trim(),
                        "name" to product.name.trim(),
                        "category" to product.category.trim().ifBlank { "Web & AI" }.take(50),
                        "tagline" to product.tagline.trim().ifBlank { product.name.trim() }.take(160),
                        "description" to product.description.trim(),
                        "features" to cleanFeatures,
                        "monthlyPrice" to product.monthlyPrice.coerceIn(0L, 50_000_000L),
                        "annualPrice" to product.annualPrice.coerceIn(0L, 50_000_000L),
                        "oneTimePrice" to product.oneTimePrice.coerceIn(0L, 50_000_000L),
                        "currency" to CURRENCY_CODE_INR,
                        "published" to product.published,
                        "featured" to product.featured,
                        "demoTag" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun savePricingPlan(plan: PricingPlanItem): Result<Unit> {
        var path = "pricing_plans"
        return try {
            requireUserId()
            val cleanHighlights = plan.highlights.map { it.trim() }.filter { it.isNotEmpty() }.take(12)
            require(cleanHighlights.isNotEmpty()) { "Include at least one plan highlight." }
            require(plan.name.trim().length in 2..80) { "Plan name must be 2–80 chars." }
            val cleanSubtitle = plan.subtitle.trim().ifBlank { "Indicative starting INR package" }.take(180)
            require(cleanSubtitle.length >= 2) { "Plan subtitle must be at least 2 characters." }
            val safeCycle = if (plan.billingCycle in listOf("STARTING_FROM", "ONE_TIME", "MONTHLY", "ANNUAL", "CUSTOM")) {
                plan.billingCycle
            } else "STARTING_FROM"

            val isNew = plan.id.isBlank()
            val docRef = if (isNew) {
                db.collection("pricing_plans").document()
            } else {
                db.collection("pricing_plans").document(plan.id)
            }
            path = docRef.path

            val resolvedInr = plan.effectivePriceInr.coerceIn(0L, 50_000_000L)

            if (isNew) {
                docRef.set(
                    mapOf(
                        "name" to plan.name.trim(),
                        "billingCycle" to safeCycle,
                        "priceInr" to resolvedInr,
                        "currency" to CURRENCY_CODE_INR,
                        "subtitle" to cleanSubtitle,
                        "highlights" to cleanHighlights,
                        "popular" to plan.popular,
                        "published" to plan.published,
                        "indicative" to plan.indicative,
                        "demoTag" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to plan.name.trim(),
                        "billingCycle" to safeCycle,
                        "priceInr" to resolvedInr,
                        "priceUsd" to FieldValue.delete(),
                        "currency" to CURRENCY_CODE_INR,
                        "subtitle" to cleanSubtitle,
                        "highlights" to cleanHighlights,
                        "popular" to plan.popular,
                        "published" to plan.published,
                        "indicative" to plan.indicative,
                        "demoTag" to false,
                        "updatedAt" to FieldValue.serverTimestamp(),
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

    /**
     * Scans ONLY demo-taggable collections for confirmed legacy demo/test records (`demoTag == true`).
     * Never inspects or modifies `admins`, `users`, `employees`, `projects`, `quotations`, `company_settings`, or genuine documents.
     */
    suspend fun scanConfirmedDemoRecords(): Result<List<DemoAuditRecord>> {
        var currentCollection = "products"
        return try {
            requireUserId()
            val auditableCollections = listOf(
                "products" to "name",
                "pricing_plans" to "name",
                "demo_requests" to "fullName",
                "leads" to "subject",
                "subscriptions" to "productName",
                "invoices" to "invoiceNumber",
                "support_tickets" to "subject",
            )
            val found = mutableListOf<DemoAuditRecord>()
            for ((col, labelField) in auditableCollections) {
                currentCollection = col
                val snap = db.collection(col)
                    .whereEqualTo("demoTag", true)
                    .get()
                    .await()
                snap.documents.forEach { doc ->
                    if (doc.getBoolean("demoTag") == true) {
                        val label = doc.getString(labelField)?.takeIf { it.isNotBlank() } ?: doc.id
                        found.add(
                            DemoAuditRecord(
                                collection = col,
                                documentId = doc.id,
                                label = label
                            )
                        )
                    }
                }
            }
            Result.success(found)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, currentCollection)
            Result.failure(e)
        }
    }

    /**
     * Safely deletes ONLY explicitly scanned records after re-verifying `demoTag == true` on each document.
     * Genuine user data, real business records, and admin accounts can never be deleted by this operation.
     */
    suspend fun purgeConfirmedDemoRecords(records: List<DemoAuditRecord>): Result<Int> {
        val allowedCollections = setOf(
            "products",
            "pricing_plans",
            "demo_requests",
            "leads",
            "subscriptions",
            "invoices",
            "support_tickets",
        )
        var currentPath = "demo_cleanup"
        return try {
            requireUserId()
            var deletedCount = 0
            for (record in records) {
                if (record.collection !in allowedCollections || record.documentId.isBlank()) continue
                val docRef = db.collection(record.collection).document(record.documentId)
                currentPath = docRef.path
                val snap = docRef.get().await()
                if (snap.exists() && snap.getBoolean("demoTag") == true) {
                    docRef.delete().await()
                    deletedCount++
                }
            }
            Result.success(deletedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun updateQuotationAdmin(
        quotationId: String,
        status: String,
        quotedAmountInr: Long,
        adminNotes: String
    ): Result<Unit> {
        val path = "quotations/$quotationId"
        return try {
            requireUserId()
            require(quotationId.isNotBlank()) { "Quotation ID missing." }
            require(status in listOf("ESTIMATE_REQUESTED", "UNDER_REVIEW", "CONFIRMED_QUOTATION", "REVISED", "DECLINED"))
            db.collection("quotations").document(quotationId).update(
                mapOf(
                    "status" to status,
                    "quotedAmountInr" to quotedAmountInr.coerceIn(0L, 50_000_000L),
                    "currency" to CURRENCY_CODE_INR,
                    "adminNotes" to adminNotes.trim().take(1500),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deletePricingPlan(planId: String): Result<Unit> {
        val path = "pricing_plans/$planId"
        return try {
            requireUserId()
            db.collection("pricing_plans").document(planId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDemoRequestAdmin(
        requestId: String,
        status: String,
        adminNotes: String
    ): Result<Unit> {
        val path = "demo_requests/$requestId"
        return try {
            requireUserId()
            require(status in listOf("PENDING", "SCHEDULED", "COMPLETED", "CANCELLED"))
            db.collection("demo_requests").document(requestId).update(
                mapOf(
                    "status" to status,
                    "adminNotes" to adminNotes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateLeadStatusAdmin(leadId: String, status: String): Result<Unit> {
        val path = "leads/$leadId"
        return try {
            requireUserId()
            require(status in listOf("NEW", "CONTACTED", "QUALIFIED", "WON", "LOST"))
            db.collection("leads").document(leadId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateSupportTicketAdmin(
        ticketId: String,
        status: String,
        adminReply: String
    ): Result<Unit> {
        val path = "support_tickets/$ticketId"
        return try {
            requireUserId()
            require(status in listOf("OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED"))
            db.collection("support_tickets").document(ticketId).update(
                mapOf(
                    "status" to status,
                    "adminReply" to adminReply.trim().take(1500),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateClientAccountStatus(targetUid: String, accountStatus: String): Result<Unit> {
        val path = "users/$targetUid"
        return try {
            requireUserId()
            require(accountStatus in listOf("ACTIVE", "SUSPENDED"))
            db.collection("users").document(targetUid).update(
                mapOf(
                    "accountStatus" to accountStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun createSubscriptionAdmin(sub: SubscriptionItem): Result<Unit> {
        var path = "subscriptions"
        return try {
            requireUserId()
            require(sub.userId.trim().isNotBlank()) { "Select a registered client." }
            require(sub.clientName.trim().length in 2..100) { "Client name is required." }
            require(sub.productCode.trim().length in 2..20) { "Product code is required (2–20 chars)." }
            require(sub.productName.trim().length in 2..100) { "Product name is required." }
            require(sub.planName.trim().length in 2..80) { "Plan name is required." }
            require(sub.renewalDate.trim().length in 4..40) { "Renewal date is required." }

            val docRef = db.collection("subscriptions").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to sub.userId.trim(),
                    "clientName" to sub.clientName.trim().take(100),
                    "productCode" to sub.productCode.trim().take(20),
                    "productName" to sub.productName.trim().take(100),
                    "planName" to sub.planName.trim().take(80),
                    "billingCycle" to if (sub.billingCycle in listOf("MONTHLY", "ANNUAL", "ONE_TIME", "PROJECT")) sub.billingCycle else "PROJECT",
                    "amountInr" to sub.effectiveAmountInr.coerceIn(0L, 50_000_000L),
                    "currency" to CURRENCY_CODE_INR,
                    "status" to if (sub.status in listOf("ACTIVE", "TRIAL", "EXPIRED", "CANCELLED")) sub.status else "ACTIVE",
                    "renewalDate" to sub.renewalDate.trim().take(40),
                    "seatsCount" to sub.seatsCount.coerceIn(1L, 100_000L),
                    "demoTag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateSubscriptionStatusAdmin(subscriptionId: String, status: String): Result<Unit> {
        val path = "subscriptions/$subscriptionId"
        return try {
            requireUserId()
            require(status in listOf("ACTIVE", "TRIAL", "EXPIRED", "CANCELLED"))
            db.collection("subscriptions").document(subscriptionId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun createInvoiceAdmin(invoice: InvoiceItem): Result<Unit> {
        var path = "invoices"
        return try {
            requireUserId()
            require(invoice.userId.trim().isNotBlank()) { "Select a registered client." }
            require(invoice.invoiceNumber.trim().length in 3..40) { "Invoice number is required (3–40 chars)." }
            require(invoice.clientName.trim().length in 2..100) { "Client name is required." }
            require(invoice.productName.trim().length in 2..100) { "Product or service name is required." }
            require(invoice.issuedDate.trim().length in 4..40) { "Issued date is required." }
            require(invoice.dueDate.trim().length in 4..40) { "Due date is required." }

            val docRef = db.collection("invoices").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to invoice.userId.trim(),
                    "invoiceNumber" to invoice.invoiceNumber.trim().take(40),
                    "clientName" to invoice.clientName.trim().take(100),
                    "productName" to invoice.productName.trim().take(100),
                    "amountInr" to invoice.effectiveAmountInr.coerceIn(0L, 50_000_000L),
                    "currency" to CURRENCY_CODE_INR,
                    "status" to if (invoice.status in listOf("PAID", "DUE", "OVERDUE", "REFUNDED")) invoice.status else "DUE",
                    "issuedDate" to invoice.issuedDate.trim().take(40),
                    "dueDate" to invoice.dueDate.trim().take(40),
                    "demoTag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun updateInvoiceStatusAdmin(invoiceId: String, status: String): Result<Unit> {
        val path = "invoices/$invoiceId"
        return try {
            requireUserId()
            require(status in listOf("PAID", "DUE", "OVERDUE", "REFUNDED"))
            db.collection("invoices").document(invoiceId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun saveSocialMediaConfig(config: SocialMediaConfig): Result<Unit> {
        val path = "company_settings/${SocialMediaConfig.DOC_ID}"
        return try {
            requireUserId()
            fun validateHttps(url: String, label: String): String {
                val trimmed = url.trim().take(300)
                require(trimmed.isEmpty() || trimmed.startsWith("https://")) {
                    "$label URL must start with https://"
                }
                return trimmed
            }

            val cleanCode = config.whatsappCountryCode.filter { it.isDigit() }.take(6)
            val cleanPhone = config.whatsappPhone.filter { it.isDigit() }.take(20)
            require(cleanCode.length in 1..6) { "WhatsApp country code must be 1–6 digits." }
            require(cleanPhone.length in 5..20) { "WhatsApp phone must be 5–20 digits." }

            val cleanWaUrl = config.whatsappUrl.trim().ifBlank { "https://wa.me/$cleanCode$cleanPhone" }
            val validatedWaUrl = validateHttps(cleanWaUrl, "WhatsApp")

            val baseFields = mapOf(
                "instagramUsername" to config.instagramUsername.trim().take(80),
                "instagramUrl" to validateHttps(config.instagramUrl, "Instagram"),
                "instagramVerified" to config.instagramVerified,
                "twitterUsername" to config.twitterUsername.trim().take(80),
                "twitterUrl" to validateHttps(config.twitterUrl, "X / Twitter"),
                "twitterVerified" to config.twitterVerified,
                "linkedinUsername" to config.linkedinUsername.trim().take(80),
                "linkedinUrl" to validateHttps(config.linkedinUrl, "LinkedIn"),
                "linkedinVerified" to config.linkedinVerified,
                "youtubeUsername" to config.youtubeUsername.trim().take(80),
                "youtubeUrl" to validateHttps(config.youtubeUrl, "YouTube"),
                "youtubeVerified" to config.youtubeVerified,
                "facebookUsername" to config.facebookUsername.trim().take(80),
                "facebookUrl" to validateHttps(config.facebookUrl, "Facebook"),
                "facebookVerified" to config.facebookVerified,
                "whatsappCountryCode" to cleanCode,
                "whatsappPhone" to cleanPhone,
                "whatsappUrl" to validatedWaUrl,
                "whatsappMessage" to config.whatsappMessage.trim().take(500),
                "whatsappVerified" to config.whatsappVerified,
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            val docRef = db.collection("company_settings").document(SocialMediaConfig.DOC_ID)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(baseFields).await()
            } else {
                docRef.set(baseFields + ("createdAt" to FieldValue.serverTimestamp())).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
