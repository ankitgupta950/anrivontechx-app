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
 * Cloud Firestore repository for the AnrivonTechX AI WhatsApp Business Automation Platform.
 *
 * Manages:
 * - `whatsapp_conversations/{conversationId}`
 * - `whatsapp_conversations/{conversationId}/messages/{messageId}`
 * - `whatsapp_knowledge_base/{entryId}`
 * - `company_settings/whatsapp_bot`
 * - Automatic CRM lead capture into `leads` with `source = "WHATSAPP_AI"`
 */
class WhatsAppRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseService.auth,
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Admin must be signed in with Google before accessing WhatsApp data.")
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

    // --- BOT SETTINGS ---

    fun observeBotSettings(): Flow<WhatsAppBotSettings> = flow {
        val uid = requireUserId()
        val path = "company_settings/whatsapp_bot"
        emitAll(
            db.collection("company_settings").document("whatsapp_bot")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(WhatsAppBotSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: WhatsAppBotSettings.defaultConfig()
                    } else {
                        WhatsAppBotSettings.defaultConfig()
                    }
                }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    suspend fun saveBotSettings(settings: WhatsAppBotSettings): Result<Unit> {
        val path = "company_settings/whatsapp_bot"
        return try {
            requireUserId()
            val safePersonality = WhatsAppAiPersonality.fromRaw(settings.aiPersonality).name
            val safeLanguages = settings.supportedLanguages
                .map { WhatsAppLanguage.fromRaw(it).name }
                .distinct()
                .ifEmpty { listOf("ENGLISH", "HINDI", "HINGLISH") }
                .take(5)
            val safeKeywords = settings.handoffKeywords
                .map { it.trim().take(40) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(20)

            val cleanGatewayUrl = settings.backendGatewayUrl.trim().trimEnd('/')
            if (cleanGatewayUrl.isNotBlank()) {
                WhatsAppCloudApiClient.validateGatewayBaseUrl(cleanGatewayUrl).getOrThrow()
            }

            val docRef = db.collection("company_settings").document("whatsapp_bot")
            val existing = docRef.get().await()
            val baseMap = mutableMapOf<String, Any>(
                "autoReplyEnabled" to settings.autoReplyEnabled,
                "autoLeadCapture" to settings.autoLeadCapture,
                "aiPersonality" to safePersonality,
                "systemInstructions" to settings.systemInstructions.trim().take(3000),
                "supportedLanguages" to safeLanguages,
                "businessHoursEnabled" to settings.businessHoursEnabled,
                "businessHoursStart" to settings.businessHoursStart.trim().ifBlank { "09:30" }.take(10),
                "businessHoursEnd" to settings.businessHoursEnd.trim().ifBlank { "20:00" }.take(10),
                "businessTimezone" to settings.businessTimezone.trim().ifBlank { "Asia/Kolkata" }.take(60),
                "afterHoursMessage" to settings.afterHoursMessage.trim().take(1000),
                "handoffKeywords" to safeKeywords,
                "backendGatewayUrl" to cleanGatewayUrl.take(300),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (existing.exists()) {
                docRef.update(baseMap).await()
            } else {
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- CONVERSATIONS ---

    fun observeConversations(): Flow<List<WhatsAppConversation>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("whatsapp_conversations")
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WhatsAppConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "whatsapp_conversations")
        )
    }

    fun observeMessages(conversationId: String): Flow<List<WhatsAppMessage>> = flow {
        val uid = requireUserId()
        val cleanId = conversationId.trim()
        if (cleanId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "whatsapp_conversations/$cleanId/messages"
        emitAll(
            db.collection("whatsapp_conversations")
                .document(cleanId)
                .collection("messages")
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WhatsAppMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    suspend fun getOrCreateConversation(
        phoneNumber: String,
        customerName: String,
        detectedLanguage: WhatsAppLanguage,
        initialPreview: String,
        initialRole: String,
    ): Result<WhatsAppConversation> {
        val normalizedPhone = WhatsAppAutomationLogic.normalizePhoneNumber(phoneNumber)
        val docId = "wa_$normalizedPhone"
        val path = "whatsapp_conversations/$docId"
        return try {
            requireUserId()
            require(normalizedPhone.length in 7..25) { "Valid WhatsApp phone number (with country code) is required." }
            val safeName = customerName.trim().ifBlank { "WhatsApp Customer" }.take(100)
            val docRef = db.collection("whatsapp_conversations").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val conv = existing.toObject(WhatsAppConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: WhatsAppConversation(id = docId, phoneNumber = normalizedPhone, customerName = safeName)
                val updatedName = if (conv.customerName == "WhatsApp Customer" && safeName != "WhatsApp Customer") {
                    safeName
                } else {
                    conv.customerName.ifBlank { safeName }
                }
                docRef.update(
                    mapOf(
                        "customerName" to updatedName,
                        "detectedLanguage" to detectedLanguage.name,
                        "lastMessagePreview" to initialPreview.trim().take(500),
                        "lastMessageRole" to initialRole,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                Result.success(conv.copy(id = docId, customerName = updatedName, detectedLanguage = detectedLanguage.name))
            } else {
                val payload = mapOf(
                    "phoneNumber" to normalizedPhone,
                    "customerName" to safeName,
                    "detectedLanguage" to detectedLanguage.name,
                    "status" to WhatsAppConversationStatus.ACTIVE.name,
                    "aiAutoReplyEnabled" to true,
                    "unreadCount" to if (initialRole == "CUSTOMER") 1 else 0,
                    "lastMessagePreview" to initialPreview.trim().take(500),
                    "lastMessageRole" to initialRole,
                    "projectRequirements" to "",
                    "leadCaptured" to false,
                    "linkedLeadId" to "",
                    "aiRepliesCount" to 0,
                    "humanRepliesCount" to 0,
                    "totalResponseLatencyMs" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                Result.success(
                    WhatsAppConversation(
                        id = docId,
                        phoneNumber = normalizedPhone,
                        customerName = safeName,
                        detectedLanguage = detectedLanguage.name,
                        status = WhatsAppConversationStatus.ACTIVE.name,
                        aiAutoReplyEnabled = true,
                        unreadCount = if (initialRole == "CUSTOMER") 1 else 0,
                        lastMessagePreview = initialPreview.trim().take(500),
                        lastMessageRole = initialRole,
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun appendMessageAndUpdateThread(
        conversationId: String,
        sender: String,
        body: String,
        detectedLanguage: WhatsAppLanguage,
        deliveryStatus: String,
        metaMessageId: String = "",
        responseLatencyMs: Long = 0L,
        aiModelUsed: String = "",
        updatedCustomerName: String? = null,
        updatedRequirements: String? = null,
        switchToHumanTakeover: Boolean = false,
    ): Result<String> {
        val convRef = db.collection("whatsapp_conversations").document(conversationId)
        val msgRef = convRef.collection("messages").document()
        val path = msgRef.path
        return try {
            requireUserId()
            val cleanBody = body.trim().take(4096)
            require(cleanBody.isNotEmpty()) { "Message body cannot be empty." }
            val safeSender = sender.takeIf { it in setOf("CUSTOMER", "AI_BOT", "HUMAN_AGENT") } ?: "CUSTOMER"
            val safeDelivery = deliveryStatus.takeIf {
                it in setOf("RECEIVED", "SENT_META_CLOUD", "SAVED_CONFIG_PENDING", "FAILED")
            } ?: "RECEIVED"

            val msgPayload = mapOf(
                "conversationId" to conversationId,
                "sender" to safeSender,
                "body" to cleanBody,
                "detectedLanguage" to detectedLanguage.name,
                "deliveryStatus" to safeDelivery,
                "metaMessageId" to metaMessageId.trim().take(200),
                "responseLatencyMs" to responseLatencyMs.coerceIn(0L, 120_000L),
                "aiModelUsed" to aiModelUsed.trim().take(80),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            msgRef.set(msgPayload).await()

            val updateMap = mutableMapOf<String, Any>(
                "detectedLanguage" to detectedLanguage.name,
                "lastMessagePreview" to cleanBody.take(500),
                "lastMessageRole" to safeSender,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            when (safeSender) {
                "CUSTOMER" -> updateMap["unreadCount"] = FieldValue.increment(1L)
                "AI_BOT" -> {
                    updateMap["aiRepliesCount"] = FieldValue.increment(1L)
                    if (responseLatencyMs > 0L) {
                        updateMap["totalResponseLatencyMs"] = FieldValue.increment(responseLatencyMs)
                    }
                    updateMap["unreadCount"] = 0
                }
                "HUMAN_AGENT" -> {
                    updateMap["humanRepliesCount"] = FieldValue.increment(1L)
                    updateMap["unreadCount"] = 0
                }
            }
            if (!updatedCustomerName.isNullOrBlank()) {
                updateMap["customerName"] = updatedCustomerName.trim().take(100)
            }
            if (!updatedRequirements.isNullOrBlank()) {
                updateMap["projectRequirements"] = updatedRequirements.trim().take(2000)
            }
            if (switchToHumanTakeover) {
                updateMap["status"] = WhatsAppConversationStatus.HUMAN_TAKEOVER.name
                updateMap["aiAutoReplyEnabled"] = false
            }
            convRef.update(updateMap).await()
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setConversationTakeoverMode(
        conversationId: String,
        humanTakeover: Boolean,
        resolved: Boolean = false,
    ): Result<Unit> {
        val path = "whatsapp_conversations/$conversationId"
        return try {
            requireUserId()
            val status = when {
                resolved -> WhatsAppConversationStatus.RESOLVED.name
                humanTakeover -> WhatsAppConversationStatus.HUMAN_TAKEOVER.name
                else -> WhatsAppConversationStatus.ACTIVE.name
            }
            db.collection("whatsapp_conversations").document(conversationId).update(
                mapOf(
                    "status" to status,
                    "aiAutoReplyEnabled" to (!humanTakeover && !resolved),
                    "unreadCount" to 0,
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

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        val path = "whatsapp_conversations/$conversationId"
        return try {
            requireUserId()
            val convRef = db.collection("whatsapp_conversations").document(conversationId)
            val msgs = convRef.collection("messages").limit(200).get().await()
            msgs.documents.forEach { it.reference.delete().await() }
            convRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    /**
     * Saves a qualified WhatsApp customer directly into the main `leads` CRM collection
     * with `source = "WHATSAPP_AI"` and links the lead ID back onto the conversation.
     */
    suspend fun captureLeadFromConversation(
        conversation: WhatsAppConversation,
        customerName: String,
        requirements: String,
        customerEmail: String = "",
    ): Result<String> {
        val uid = requireUserId()
        val leadRef = db.collection("leads").document()
        val path = leadRef.path
        return try {
            val cleanName = customerName.trim().ifBlank { conversation.customerName }.ifBlank { "WhatsApp Lead" }.take(100)
            require(cleanName.length >= 2) { "Customer name must be at least 2 characters." }
            val cleanPhone = "+${WhatsAppAutomationLogic.normalizePhoneNumber(conversation.phoneNumber)}".take(30)
            val cleanReq = requirements.trim()
                .ifBlank { conversation.projectRequirements }
                .ifBlank { conversation.lastMessagePreview }
                .ifBlank { "WhatsApp enquiry from $cleanPhone" }
                .let { if (it.length < 5) "WhatsApp enquiry: $it" else it }
                .take(1500)
            val cleanEmail = customerEmail.trim().ifBlank { CompanyStaticContent.OFFICIAL_EMAIL }.take(150)

            val leadPayload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "email" to cleanEmail,
                "phone" to cleanPhone,
                "company" to "WhatsApp Business Lead",
                "subject" to "WhatsApp AI Lead (${conversation.detectedLanguage})".take(120),
                "message" to cleanReq,
                "source" to "WHATSAPP_AI",
                "status" to "NEW",
                "adminNotes" to "Captured via AnrivonTechX AI WhatsApp Chatbot (${conversation.id})",
                "demoTag" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            leadRef.set(leadPayload).await()

            db.collection("whatsapp_conversations").document(conversation.id).update(
                mapOf(
                    "customerName" to cleanName,
                    "projectRequirements" to cleanReq,
                    "leadCaptured" to true,
                    "linkedLeadId" to leadRef.id,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(leadRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- KNOWLEDGE BASE & FAQS ---

    fun observeKnowledgeBase(): Flow<List<WhatsAppKnowledgeEntry>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("whatsapp_knowledge_base")
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WhatsAppKnowledgeEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(uid, OperationType.LIST, "whatsapp_knowledge_base")
        )
    }

    suspend fun saveKnowledgeEntry(entry: WhatsAppKnowledgeEntry): Result<String> {
        var path = "whatsapp_knowledge_base"
        return try {
            requireUserId()
            val q = entry.question.trim()
            val a = entry.answer.trim()
            require(q.length in 3..300) { "Question / topic must be 3–300 characters." }
            require(a.length in 5..2500) { "Answer / knowledge content must be 5–2500 characters." }
            val safeCategory = entry.category.uppercase().takeIf {
                it in setOf("SERVICES", "PRICING_INR", "AI_CHATBOTS", "SUPPORT", "COMPANY_INFO", "FAQ")
            } ?: "FAQ"
            val safeKeywords = entry.keywords
                .map { it.trim().take(40) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(15)

            val docRef = if (entry.id.isBlank()) {
                db.collection("whatsapp_knowledge_base").document()
            } else {
                db.collection("whatsapp_knowledge_base").document(entry.id)
            }
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "category" to safeCategory,
                "question" to q,
                "answer" to a,
                "keywords" to safeKeywords,
                "active" to entry.active,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (entry.id.isBlank()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload).await()
            } else {
                docRef.update(payload).await()
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteKnowledgeEntry(entryId: String): Result<Unit> {
        val path = "whatsapp_knowledge_base/$entryId"
        return try {
            requireUserId()
            require(entryId.isNotBlank()) { "Knowledge entry ID is required." }
            db.collection("whatsapp_knowledge_base").document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
