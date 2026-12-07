package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackendStatusResponse
import com.example.data.MetaCloudConfigStatus
import com.example.data.MetaSendResult
import com.example.data.OtpSessionPreferences
import com.example.data.PricingPlanItem
import com.example.data.ProductItem
import com.example.data.ServerSecretsStatus
import com.example.data.SocialMediaConfig
import com.example.data.UiState
import com.example.data.WebhookVerificationResult
import com.example.data.WhatsAppAiEngine
import com.example.data.WhatsAppAutomationLogic
import com.example.data.WhatsAppBotSettings
import com.example.data.WhatsAppCloudApiClient
import com.example.data.WhatsAppConversation
import com.example.data.WhatsAppConversationStatus
import com.example.data.WhatsAppKnowledgeEntry
import com.example.data.WhatsAppMessage
import com.example.data.WhatsAppRepository
import com.example.data.WhatsAppWebhookProcessor
import com.example.data.toUserFriendlyMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for the AnrivonTechX AI WhatsApp Business Chatbot & Automation Platform.
 *
 * Production Security Architecture:
 * - Zero permanent Meta credentials exist in Android code or BuildConfig.
 * - All Meta Graph API operations (connection test, outbound send, webhook signature/handshake
 *   verification, and webhook ingestion) route through the secure HTTPS backend gateway
 *   (`backend/whatsapp-webhook/index.js`) authenticated via Firebase Auth ID Tokens.
 * - Gemini AI runs keyless via Firebase AI Logic (`Firebase.ai`) + App Check.
 * - Admin-only Firestore snapshot listeners are strictly gated on `isAdminAuthorized == true`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WhatsAppAutomationViewModel(
    private val repository: WhatsAppRepository,
    private val aiEngine: WhatsAppAiEngine = WhatsAppAiEngine(),
) : ViewModel() {

    private val _isAdminAuthorized = MutableStateFlow(false)

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    val selectedConversationId: StateFlow<String?> = _selectedConversationId.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _isAiGenerating = MutableStateFlow(false)
    val isAiGenerating: StateFlow<Boolean> = _isAiGenerating.asStateFlow()

    private val _backendStatusState = MutableStateFlow<UiState<BackendStatusResponse>?>(null)
    val backendStatusState: StateFlow<UiState<BackendStatusResponse>?> = _backendStatusState.asStateFlow()

    private val _serverSecretsStatus = MutableStateFlow<ServerSecretsStatus?>(null)

    private val _handshakeCheckState = MutableStateFlow<UiState<WebhookVerificationResult>?>(null)
    val handshakeCheckState: StateFlow<UiState<WebhookVerificationResult>?> = _handshakeCheckState.asStateFlow()

    private val _signatureCheckState = MutableStateFlow<UiState<WebhookVerificationResult>?>(null)
    val signatureCheckState: StateFlow<UiState<WebhookVerificationResult>?> = _signatureCheckState.asStateFlow()

    private val _feedbackEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val feedbackEvents = _feedbackEvents.asSharedFlow()

    @Volatile
    private var livePricingPlans: List<PricingPlanItem> = emptyList()

    @Volatile
    private var liveProducts: List<ProductItem> = emptyList()

    @Volatile
    private var liveSocialConfig: SocialMediaConfig = SocialMediaConfig()

    fun setAdminAuthorized(isAdmin: Boolean) {
        if (_isAdminAuthorized.value != isAdmin) {
            _isAdminAuthorized.value = isAdmin
            if (!isAdmin) {
                _selectedConversationId.value = null
            }
        }
    }

    fun syncCompanyCatalog(
        plans: List<PricingPlanItem>,
        products: List<ProductItem>,
        social: SocialMediaConfig,
    ) {
        livePricingPlans = plans
        liveProducts = products
        liveSocialConfig = social
    }

    private fun <T> Flow<T>.toUiStateFlow(): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error((firestoreError ?: error).toUserFriendlyMessage("WhatsApp operation failed.")))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000L),
                initialValue = UiState.Loading
            )

    val botSettings: StateFlow<WhatsAppBotSettings> = _isAdminAuthorized
        .flatMapLatest { authorized ->
            if (!authorized) {
                flowOf(WhatsAppBotSettings.defaultConfig())
            } else {
                repository.observeBotSettings()
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        emit(WhatsAppBotSettings.defaultConfig())
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = WhatsAppBotSettings.defaultConfig()
        )

    val gatewayConfigStatus: StateFlow<MetaCloudConfigStatus> = combine(
        botSettings,
        _serverSecretsStatus
    ) { settings, serverStatus ->
        WhatsAppCloudApiClient.inspectConfig(
            savedSettingsUrl = settings.backendGatewayUrl,
            cachedServerStatus = serverStatus
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = WhatsAppCloudApiClient.inspectConfig()
    )

    val conversationsState: StateFlow<UiState<List<WhatsAppConversation>>> = _isAdminAuthorized
        .flatMapLatest { authorized ->
            if (!authorized) flowOf(emptyList()) else repository.observeConversations()
        }
        .toUiStateFlow()

    val selectedMessagesState: StateFlow<UiState<List<WhatsAppMessage>>> = combine(
        _isAdminAuthorized,
        _selectedConversationId
    ) { authorized, convId ->
        authorized to convId
    }.flatMapLatest { (authorized, convId) ->
        if (!authorized || convId.isNullOrBlank()) {
            flowOf(emptyList())
        } else {
            repository.observeMessages(convId)
        }
    }.toUiStateFlow()

    val knowledgeBaseState: StateFlow<UiState<List<WhatsAppKnowledgeEntry>>> = _isAdminAuthorized
        .flatMapLatest { authorized ->
            if (!authorized) flowOf(emptyList()) else repository.observeKnowledgeBase()
        }
        .toUiStateFlow()

    private fun effectiveGatewayUrl(): String =
        WhatsAppCloudApiClient.resolveEffectiveGatewayUrl(botSettings.value.backendGatewayUrl)

    fun selectConversation(conversationId: String?) {
        _selectedConversationId.value = conversationId
    }

    fun saveBackendGatewayUrl(rawUrl: String, context: android.content.Context? = null) {
        val clean = rawUrl.trim().trimEnd('/')
        if (clean.isNotBlank()) {
            WhatsAppCloudApiClient.validateGatewayBaseUrl(clean).onFailure { err ->
                _feedbackEvents.tryEmit(err.localizedMessage ?: "Enter a valid public HTTPS backend URL.")
                return
            }
        }
        if (context != null) {
            OtpSessionPreferences.saveGatewayBaseUrl(context, clean)
        }
        saveBotSettings(botSettings.value.copy(backendGatewayUrl = clean))
    }

    fun testBackendMetaConnection(overrideGatewayUrl: String? = null) {
        viewModelScope.launch {
            _backendStatusState.value = UiState.Loading
            val targetUrl = overrideGatewayUrl?.trim()?.takeIf { it.isNotBlank() } ?: effectiveGatewayUrl()
            WhatsAppCloudApiClient.verifyConnection(targetUrl)
                .onSuccess { status ->
                    _serverSecretsStatus.value = status.secretsStatus
                    _backendStatusState.value = UiState.Success(status)
                    val profile = status.metaProfile
                    when {
                        status.isProductionLive && profile != null -> {
                            _feedbackEvents.tryEmit(
                                "LIVE: Backend (${status.healthLatencyMs}ms) & Meta Cloud API verified (${profile.verifiedName} / ${profile.displayPhoneNumber})."
                            )
                        }
                        status.missingSecrets.isNotEmpty() -> {
                            _feedbackEvents.tryEmit(
                                "Backend reachable (${status.healthLatencyMs}ms), but missing server secrets: ${status.missingSecrets.joinToString(", ")}."
                            )
                        }
                        status.metaError.isNotBlank() -> {
                            _feedbackEvents.tryEmit(
                                "Backend reachable (${status.healthLatencyMs}ms), but Meta Cloud API check failed: ${status.metaError}"
                            )
                        }
                        else -> {
                            _feedbackEvents.tryEmit(
                                "Backend reachable (${status.healthLatencyMs}ms). Complete Meta Cloud API verification to go live."
                            )
                        }
                    }
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "Backend gateway connection test failed."
                    _backendStatusState.value = UiState.Error(msg)
                    _feedbackEvents.tryEmit(msg)
                }
        }
    }

    fun saveBotSettings(settings: WhatsAppBotSettings) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveBotSettings(settings)
                .onSuccess { _feedbackEvents.tryEmit("WhatsApp AI settings saved to Cloud Firestore.") }
                .onFailure { _feedbackEvents.tryEmit(it.toUserFriendlyMessage("WhatsApp operation failed.")) }
            _isBusy.value = false
        }
    }

    fun saveKnowledgeEntry(entry: WhatsAppKnowledgeEntry) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveKnowledgeEntry(entry)
                .onSuccess {
                    _feedbackEvents.tryEmit(
                        if (entry.id.isBlank()) "Knowledge base FAQ added." else "Knowledge base FAQ updated."
                    )
                }
                .onFailure { _feedbackEvents.tryEmit(it.toUserFriendlyMessage("WhatsApp operation failed.")) }
            _isBusy.value = false
        }
    }

    fun deleteKnowledgeEntry(entryId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteKnowledgeEntry(entryId)
                .onSuccess { _feedbackEvents.tryEmit("Knowledge base entry removed.") }
                .onFailure { _feedbackEvents.tryEmit(it.toUserFriendlyMessage("WhatsApp operation failed.")) }
            _isBusy.value = false
        }
    }

    fun toggleHumanTakeover(conversation: WhatsAppConversation, takeOver: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.setConversationTakeoverMode(
                conversationId = conversation.id,
                humanTakeover = takeOver,
                resolved = false
            ).onSuccess {
                _feedbackEvents.tryEmit(
                    if (takeOver) {
                        "Human Takeover enabled for ${conversation.customerName}. AI auto-reply paused."
                    } else {
                        "24/7 AI Auto-Reply resumed for ${conversation.customerName}."
                    }
                )
            }.onFailure { _feedbackEvents.tryEmit(it.toUserFriendlyMessage("WhatsApp operation failed.")) }
            _isBusy.value = false
        }
    }

    fun markConversationResolved(conversation: WhatsAppConversation) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.setConversationTakeoverMode(
                conversationId = conversation.id,
                humanTakeover = false,
                resolved = true
            ).onSuccess {
                _feedbackEvents.tryEmit("Conversation marked as Resolved.")
            }.onFailure { _feedbackEvents.tryEmit(it.toUserFriendlyMessage("WhatsApp operation failed.")) }
            _isBusy.value = false
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.deleteConversation(conversationId)
                .onSuccess {
                    if (_selectedConversationId.value == conversationId) {
                        _selectedConversationId.value = null
                    }
                    _feedbackEvents.tryEmit("Conversation deleted from Cloud Firestore.")
                }
                .onFailure { _feedbackEvents.tryEmit(it.toUserFriendlyMessage("WhatsApp operation failed.")) }
            _isBusy.value = false
        }
    }

    fun sendHumanAgentMessage(conversation: WhatsAppConversation, messageText: String) {
        val cleanText = messageText.trim()
        if (cleanText.isBlank()) return
        viewModelScope.launch {
            _isBusy.value = true
            val detectedLang = WhatsAppAutomationLogic.detectLanguage(cleanText)
            val dispatch = WhatsAppCloudApiClient.sendTextMessage(
                gatewayBaseUrl = effectiveGatewayUrl(),
                toPhoneNumber = conversation.phoneNumber,
                bodyText = cleanText
            )
            val (deliveryStatus, metaMsgId, notice) = when (dispatch) {
                is MetaSendResult.Sent -> Triple(
                    "SENT_META_CLOUD",
                    dispatch.metaMessageId,
                    "Reply dispatched via secure backend to Meta WhatsApp Cloud API."
                )
                is MetaSendResult.NotConfigured -> Triple(
                    "SAVED_CONFIG_PENDING",
                    "",
                    dispatch.reason
                )
                is MetaSendResult.Failed -> Triple(
                    "FAILED",
                    "",
                    "Saved in chat history, but backend delivery failed: ${dispatch.errorMessage}"
                )
            }
            repository.appendMessageAndUpdateThread(
                conversationId = conversation.id,
                sender = "HUMAN_AGENT",
                body = cleanText,
                detectedLanguage = detectedLang,
                deliveryStatus = deliveryStatus,
                metaMessageId = metaMsgId,
            ).onSuccess {
                _feedbackEvents.tryEmit(notice)
            }.onFailure {
                _feedbackEvents.tryEmit(it.toUserFriendlyMessage("WhatsApp operation failed."))
            }
            _isBusy.value = false
        }
    }

    fun startNewOutboundConversation(
        phoneNumber: String,
        customerName: String,
        initialMessage: String,
    ) {
        val cleanMessage = initialMessage.trim()
        val normalizedPhone = WhatsAppAutomationLogic.normalizePhoneNumber(phoneNumber)
        if (normalizedPhone.length < 10) {
            _feedbackEvents.tryEmit("Enter a valid WhatsApp phone number with country code (e.g., 919876543210).")
            return
        }
        if (cleanMessage.isBlank()) {
            _feedbackEvents.tryEmit("Enter an initial WhatsApp message to send.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val detectedLang = WhatsAppAutomationLogic.detectLanguage(cleanMessage)
            val convResult = repository.getOrCreateConversation(
                phoneNumber = normalizedPhone,
                customerName = customerName,
                detectedLanguage = detectedLang,
                initialPreview = cleanMessage,
                initialRole = "HUMAN_AGENT"
            )
            val conversation = convResult.getOrElse { err ->
                _feedbackEvents.tryEmit(err.toUserFriendlyMessage("WhatsApp operation failed."))
                _isBusy.value = false
                return@launch
            }
            _selectedConversationId.value = conversation.id

            val dispatch = WhatsAppCloudApiClient.sendTextMessage(
                gatewayBaseUrl = effectiveGatewayUrl(),
                toPhoneNumber = normalizedPhone,
                bodyText = cleanMessage
            )
            val (deliveryStatus, metaMsgId, notice) = when (dispatch) {
                is MetaSendResult.Sent -> Triple(
                    "SENT_META_CLOUD",
                    dispatch.metaMessageId,
                    "WhatsApp message delivered via secure backend to Meta Cloud API."
                )
                is MetaSendResult.NotConfigured -> Triple(
                    "SAVED_CONFIG_PENDING",
                    "",
                    dispatch.reason
                )
                is MetaSendResult.Failed -> Triple(
                    "FAILED",
                    "",
                    "Conversation created, but backend delivery failed: ${dispatch.errorMessage}"
                )
            }
            repository.appendMessageAndUpdateThread(
                conversationId = conversation.id,
                sender = "HUMAN_AGENT",
                body = cleanMessage,
                detectedLanguage = detectedLang,
                deliveryStatus = deliveryStatus,
                metaMessageId = metaMsgId
            ).onSuccess {
                _feedbackEvents.tryEmit(notice)
            }.onFailure {
                _feedbackEvents.tryEmit(it.toUserFriendlyMessage("WhatsApp operation failed."))
            }
            _isBusy.value = false
        }
    }

    /**
     * Ingests an official Meta WhatsApp webhook JSON payload.
     * - When `verifySignature == true` or a backend gateway URL is configured, signature validation
     *   (`X-Hub-Signature-256`) and JSON parsing execute strictly on the backend server using
     *   server-only `WHATSAPP_APP_SECRET`.
     * - Incoming customer messages are saved to Firestore and trigger 24/7 Gemini AI auto-replies
     *   and CRM lead capture.
     */
    fun ingestWebhookPayload(
        rawJson: String,
        signatureHeader: String? = null,
        verifySignature: Boolean = true,
    ) {
        if (rawJson.isBlank()) {
            _feedbackEvents.tryEmit("Paste an official Meta WhatsApp webhook JSON payload first.")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val gatewayUrl = effectiveGatewayUrl()
                val parsedEvents = if (verifySignature || gatewayUrl.isNotBlank()) {
                    if (gatewayUrl.isBlank()) {
                        _feedbackEvents.tryEmit(
                            "Configure your HTTPS Backend Gateway URL in Meta Cloud & Webhook to verify X-Hub-Signature-256 on the server."
                        )
                        return@launch
                    }
                    WhatsAppCloudApiClient.ingestWebhookViaBackend(
                        gatewayBaseUrl = gatewayUrl,
                        rawPayload = rawJson,
                        signatureHeader = signatureHeader,
                        verifySignature = verifySignature,
                    ).getOrElse { err ->
                        _feedbackEvents.tryEmit(err.localizedMessage ?: "Backend webhook ingestion failed.")
                        return@launch
                    }
                } else {
                    WhatsAppWebhookProcessor.parseMetaWebhookPayload(rawJson)
                        .getOrElse { err ->
                            _feedbackEvents.tryEmit(err.localizedMessage ?: "Invalid Meta webhook JSON payload.")
                            return@launch
                        }
                }

                if (parsedEvents.isEmpty()) {
                    _feedbackEvents.tryEmit("Webhook payload contained no incoming customer text messages.")
                    return@launch
                }

                val settings = botSettings.value
                val knowledge = (knowledgeBaseState.value as? UiState.Success)?.data.orEmpty()

                var processedCount = 0
                for (event in parsedEvents) {
                    val lang = WhatsAppAutomationLogic.detectLanguage(event.bodyText)
                    val conv = repository.getOrCreateConversation(
                        phoneNumber = event.fromPhoneNumber,
                        customerName = event.customerName,
                        detectedLanguage = lang,
                        initialPreview = event.bodyText,
                        initialRole = "CUSTOMER"
                    ).getOrElse { err ->
                        _feedbackEvents.tryEmit(err.toUserFriendlyMessage("WhatsApp operation failed."))
                        continue
                    }
                    _selectedConversationId.value = conv.id

                    val triggerHandoffByKeyword = WhatsAppAutomationLogic.shouldTriggerHumanHandoff(
                        event.bodyText,
                        settings.handoffKeywords
                    )
                    repository.appendMessageAndUpdateThread(
                        conversationId = conv.id,
                        sender = "CUSTOMER",
                        body = event.bodyText,
                        detectedLanguage = lang,
                        deliveryStatus = "RECEIVED",
                        metaMessageId = event.metaMessageId,
                        switchToHumanTakeover = triggerHandoffByKeyword
                    ).onFailure {
                        _feedbackEvents.tryEmit(it.toUserFriendlyMessage("WhatsApp operation failed."))
                        continue
                    }
                    processedCount++

                    val shouldAutoReply = settings.autoReplyEnabled &&
                        conv.aiAutoReplyEnabled &&
                        conv.status != WhatsAppConversationStatus.HUMAN_TAKEOVER.name &&
                        conv.status != WhatsAppConversationStatus.RESOLVED.name

                    if (!shouldAutoReply) continue

                    if (!WhatsAppAutomationLogic.isWithinBusinessHours(settings) &&
                        settings.afterHoursMessage.isNotBlank()
                    ) {
                        val afterHoursText = settings.afterHoursMessage.trim()
                        val dispatch = WhatsAppCloudApiClient.sendTextMessage(
                            gatewayBaseUrl = gatewayUrl,
                            toPhoneNumber = conv.phoneNumber,
                            bodyText = afterHoursText
                        )
                        val (delStatus, metaId) = mapDispatchStatus(dispatch)
                        repository.appendMessageAndUpdateThread(
                            conversationId = conv.id,
                            sender = "AI_BOT",
                            body = afterHoursText,
                            detectedLanguage = lang,
                            deliveryStatus = delStatus,
                            metaMessageId = metaId,
                            aiModelUsed = "business-hours-auto-notice"
                        )
                        continue
                    }

                    val history = (selectedMessagesState.value as? UiState.Success)?.data
                        ?.filter { it.conversationId == conv.id }
                        .orEmpty()
                    runGeminiAutoReply(
                        conversation = conv,
                        incomingMessage = event.bodyText,
                        history = history,
                        settings = settings,
                        knowledge = knowledge,
                    )
                }

                if (processedCount > 0) {
                    _feedbackEvents.tryEmit(
                        "Processed $processedCount incoming Meta WhatsApp webhook message(s)."
                    )
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun triggerAiReplyForConversation(conversation: WhatsAppConversation) {
        val messages = (selectedMessagesState.value as? UiState.Success)?.data
            ?.filter { it.conversationId == conversation.id }
            .orEmpty()
        val latestCustomerMsg = messages.lastOrNull { it.sender == "CUSTOMER" }?.body
            ?: conversation.lastMessagePreview
        if (latestCustomerMsg.isBlank()) {
            _feedbackEvents.tryEmit("No customer message found in this thread to reply to.")
            return
        }
        viewModelScope.launch {
            val settings = botSettings.value
            val knowledge = (knowledgeBaseState.value as? UiState.Success)?.data.orEmpty()
            runGeminiAutoReply(
                conversation = conversation,
                incomingMessage = latestCustomerMsg,
                history = messages,
                settings = settings,
                knowledge = knowledge,
            )
        }
    }

    private suspend fun runGeminiAutoReply(
        conversation: WhatsAppConversation,
        incomingMessage: String,
        history: List<WhatsAppMessage>,
        settings: WhatsAppBotSettings,
        knowledge: List<WhatsAppKnowledgeEntry>,
    ) {
        _isAiGenerating.value = true
        try {
            val aiResult = aiEngine.generateWhatsAppReply(
                customerName = conversation.customerName,
                customerPhone = conversation.phoneNumber,
                incomingMessage = incomingMessage,
                recentMessages = history,
                settings = settings,
                knowledgeBase = knowledge,
                pricingPlans = livePricingPlans,
                products = liveProducts,
                socialConfig = liveSocialConfig,
            ).getOrElse { err ->
                _feedbackEvents.tryEmit(
                    "Gemini WhatsApp AI error: ${err.localizedMessage ?: "Unable to generate reply."}"
                )
                return
            }

            val dispatch = WhatsAppCloudApiClient.sendTextMessage(
                gatewayBaseUrl = effectiveGatewayUrl(),
                toPhoneNumber = conversation.phoneNumber,
                bodyText = aiResult.replyText
            )
            val (deliveryStatus, metaMsgId) = mapDispatchStatus(dispatch)

            val resolvedName = aiResult.extractedCustomerName.takeIf { it.length >= 2 }
            val resolvedReq = aiResult.extractedRequirements.takeIf { it.isNotBlank() }

            repository.appendMessageAndUpdateThread(
                conversationId = conversation.id,
                sender = "AI_BOT",
                body = aiResult.replyText,
                detectedLanguage = aiResult.detectedLanguage,
                deliveryStatus = deliveryStatus,
                metaMessageId = metaMsgId,
                responseLatencyMs = aiResult.latencyMs,
                aiModelUsed = aiResult.modelUsed,
                updatedCustomerName = resolvedName,
                updatedRequirements = resolvedReq,
                switchToHumanTakeover = aiResult.needsHumanTakeover,
            ).onFailure {
                _feedbackEvents.tryEmit(it.toUserFriendlyMessage("WhatsApp operation failed."))
                return
            }

            if (settings.autoLeadCapture && aiResult.shouldCaptureLead && !conversation.leadCaptured) {
                val leadName = resolvedName ?: conversation.customerName
                val leadReq = resolvedReq ?: incomingMessage
                repository.captureLeadFromConversation(
                    conversation = conversation.copy(detectedLanguage = aiResult.detectedLanguage.name),
                    customerName = leadName,
                    requirements = leadReq
                ).onSuccess {
                    _feedbackEvents.tryEmit("AI replied (${aiResult.latencyMs}ms) & auto-captured WhatsApp lead in CRM.")
                }
            } else if (aiResult.needsHumanTakeover) {
                _feedbackEvents.tryEmit("AI replied and escalated thread to Human Takeover.")
            } else {
                val suffix = when (dispatch) {
                    is MetaSendResult.Sent -> "Delivered via secure backend to Meta Cloud API."
                    is MetaSendResult.NotConfigured -> "Saved in Firestore (configure Backend Gateway URL to deliver live)."
                    is MetaSendResult.Failed -> "Backend delivery error: ${dispatch.errorMessage}"
                }
                _feedbackEvents.tryEmit("Gemini AI replied in ${aiResult.latencyMs}ms. $suffix")
            }
        } finally {
            _isAiGenerating.value = false
        }
    }

    fun captureLeadManually(
        conversation: WhatsAppConversation,
        customerName: String,
        requirements: String,
        email: String = "",
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.captureLeadFromConversation(
                conversation = conversation,
                customerName = customerName,
                requirements = requirements,
                customerEmail = email,
            ).onSuccess {
                _feedbackEvents.tryEmit("WhatsApp lead saved into CRM Leads (source: WHATSAPP_AI).")
            }.onFailure {
                _feedbackEvents.tryEmit(it.toUserFriendlyMessage("WhatsApp operation failed."))
            }
            _isBusy.value = false
        }
    }

    fun verifyWebhookHandshakeOnBackend(
        mode: String,
        token: String,
        challenge: String,
        overrideGatewayUrl: String? = null,
    ) {
        viewModelScope.launch {
            _handshakeCheckState.value = UiState.Loading
            val targetUrl = overrideGatewayUrl?.trim()?.takeIf { it.isNotBlank() } ?: effectiveGatewayUrl()
            WhatsAppCloudApiClient.verifyWebhookHandshakeViaBackend(
                gatewayBaseUrl = targetUrl,
                mode = mode,
                token = token,
                challenge = challenge,
            ).onSuccess { result ->
                _handshakeCheckState.value = UiState.Success(result)
            }.onFailure { err ->
                _handshakeCheckState.value = UiState.Error(
                    err.localizedMessage ?: "Backend handshake verification failed."
                )
            }
        }
    }

    fun verifyWebhookSignatureOnBackend(
        rawPayload: String,
        signatureHeader: String,
        overrideGatewayUrl: String? = null,
    ) {
        viewModelScope.launch {
            _signatureCheckState.value = UiState.Loading
            val targetUrl = overrideGatewayUrl?.trim()?.takeIf { it.isNotBlank() } ?: effectiveGatewayUrl()
            WhatsAppCloudApiClient.verifyWebhookSignatureViaBackend(
                gatewayBaseUrl = targetUrl,
                rawPayload = rawPayload,
                signatureHeader = signatureHeader,
            ).onSuccess { result ->
                _signatureCheckState.value = UiState.Success(result)
            }.onFailure { err ->
                _signatureCheckState.value = UiState.Error(
                    err.localizedMessage ?: "Backend signature verification failed."
                )
            }
        }
    }

    private fun mapDispatchStatus(result: MetaSendResult): Pair<String, String> = when (result) {
        is MetaSendResult.Sent -> "SENT_META_CLOUD" to result.metaMessageId
        is MetaSendResult.NotConfigured -> "SAVED_CONFIG_PENDING" to ""
        is MetaSendResult.Failed -> "FAILED" to ""
    }
}
