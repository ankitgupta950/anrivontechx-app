package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.BackendStatusResponse
import com.example.data.LeadItem
import com.example.data.MetaCloudConfigStatus
import com.example.data.UiState
import com.example.data.WhatsAppAnalyticsSummary
import com.example.data.WhatsAppAutomationLogic
import com.example.data.WhatsAppBotSettings
import com.example.data.WhatsAppConversation
import com.example.data.WhatsAppConversationStatus
import com.example.data.WhatsAppKnowledgeEntry
import com.example.data.WhatsAppMessage
import com.example.ui.components.AnalyticsBarChartCard
import com.example.ui.components.BackendErrorCard
import com.example.ui.components.BarChartEntry
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SaasGlassCard
import com.example.ui.components.SaasGlassPill
import com.example.ui.components.SaasGradientButton
import com.example.ui.components.SaasListLoadingSkeleton
import com.example.ui.components.SaasSubTabBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SaasCyan
import com.example.ui.theme.SaasGradients
import com.example.ui.theme.SaasPurple
import com.example.ui.theme.SaasRoyalBlue
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose
import com.example.viewmodel.WhatsAppAutomationViewModel

enum class WhatsAppHubSubTab(val label: String) {
    OVERVIEW("Overview"),
    CONVERSATIONS("Live Chats"),
    AI_SETTINGS("AI & FAQs"),
    META_CLOUD("Meta Cloud & Webhook")
}

@Composable
fun WhatsAppHubScreen(
    viewModel: WhatsAppAutomationViewModel,
    allLeads: List<LeadItem>,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val selectedConversationId by viewModel.selectedConversationId.collectAsStateWithLifecycle()
    val selectedMessagesState by viewModel.selectedMessagesState.collectAsStateWithLifecycle()
    val botSettings by viewModel.botSettings.collectAsStateWithLifecycle()
    val knowledgeBaseState by viewModel.knowledgeBaseState.collectAsStateWithLifecycle()
    val gatewayConfigStatus by viewModel.gatewayConfigStatus.collectAsStateWithLifecycle()
    val backendStatusState by viewModel.backendStatusState.collectAsStateWithLifecycle()
    val handshakeCheckState by viewModel.handshakeCheckState.collectAsStateWithLifecycle()
    val signatureCheckState by viewModel.signatureCheckState.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val isAiGenerating by viewModel.isAiGenerating.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.feedbackEvents.collect { msg -> onFeedback(msg) }
    }

    var activeSubTab by rememberSaveable { mutableStateOf(WhatsAppHubSubTab.OVERVIEW) }
    var showNewOutboundDialog by remember { mutableStateOf(false) }
    var showWebhookIngestDialog by remember { mutableStateOf(false) }
    var leadDialogConversation by remember { mutableStateOf<WhatsAppConversation?>(null) }
    var editingKnowledgeEntry by remember { mutableStateOf<WhatsAppKnowledgeEntry?>(null) }
    var showAddKnowledgeDialog by remember { mutableStateOf(false) }

    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val whatsappLeads = remember(allLeads) { allLeads.filter { it.source == "WHATSAPP_AI" } }
    val analytics = remember(conversations, whatsappLeads) {
        WhatsAppAutomationLogic.computeAnalytics(conversations, whatsappLeads)
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Sub-navigation inside the WhatsApp AI Automation Hub
        SaasSubTabBar(
            tabs = WhatsAppHubSubTab.entries,
            selectedTab = activeSubTab,
            labelOf = { it.label },
            testTagOf = { tab -> "wa_hub_tab_${tab.name.lowercase()}" },
            onSelect = { activeSubTab = it }
        )

        AnimatedContent(
            targetState = activeSubTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(200)) togetherWith fadeOut(animationSpec = tween(150))
            },
            label = "whatsappHubSubTab",
            modifier = Modifier.weight(1f)
        ) { tab ->
            when (tab) {
                WhatsAppHubSubTab.OVERVIEW -> WhatsAppOverviewPane(
                    analytics = analytics,
                    botSettings = botSettings,
                    gatewayConfigStatus = gatewayConfigStatus,
                    backendStatusState = backendStatusState,
                    conversationsState = conversationsState,
                    onTestMetaConnection = { viewModel.testBackendMetaConnection() },
                    onOpenChats = { activeSubTab = WhatsAppHubSubTab.CONVERSATIONS },
                    onOpenNewOutbound = { showNewOutboundDialog = true },
                    onOpenWebhookIngest = { showWebhookIngestDialog = true },
                    onOpenMetaSetup = { activeSubTab = WhatsAppHubSubTab.META_CLOUD },
                )

                WhatsAppHubSubTab.CONVERSATIONS -> WhatsAppConversationsPane(
                    conversationsState = conversationsState,
                    selectedConversationId = selectedConversationId,
                    selectedMessagesState = selectedMessagesState,
                    isBusy = isBusy,
                    isAiGenerating = isAiGenerating,
                    onSelectConversation = viewModel::selectConversation,
                    onOpenNewOutbound = { showNewOutboundDialog = true },
                    onOpenWebhookIngest = { showWebhookIngestDialog = true },
                    onToggleHumanTakeover = viewModel::toggleHumanTakeover,
                    onMarkResolved = viewModel::markConversationResolved,
                    onDeleteConversation = viewModel::deleteConversation,
                    onSendHumanReply = viewModel::sendHumanAgentMessage,
                    onTriggerAiReply = viewModel::triggerAiReplyForConversation,
                    onOpenCaptureLead = { conv -> leadDialogConversation = conv },
                )

                WhatsAppHubSubTab.AI_SETTINGS -> WhatsAppAiSettingsPane(
                    settings = botSettings,
                    knowledgeState = knowledgeBaseState,
                    isBusy = isBusy,
                    onSaveSettings = viewModel::saveBotSettings,
                    onAddKnowledge = {
                        editingKnowledgeEntry = null
                        showAddKnowledgeDialog = true
                    },
                    onEditKnowledge = { entry ->
                        editingKnowledgeEntry = entry
                        showAddKnowledgeDialog = true
                    },
                    onDeleteKnowledge = viewModel::deleteKnowledgeEntry,
                )

                WhatsAppHubSubTab.META_CLOUD -> {
                    val hubContext = androidx.compose.ui.platform.LocalContext.current
                    WhatsAppMetaCloudPane(
                        configStatus = gatewayConfigStatus,
                        savedGatewayUrl = botSettings.backendGatewayUrl,
                        backendStatusState = backendStatusState,
                        handshakeCheckState = handshakeCheckState,
                        signatureCheckState = signatureCheckState,
                        isBusy = isBusy,
                        onSaveGatewayUrl = { url -> viewModel.saveBackendGatewayUrl(url, hubContext) },
                        onTestConnection = { typedUrl -> viewModel.testBackendMetaConnection(typedUrl) },
                        onVerifyHandshake = { mode, token, challenge, typedUrl ->
                            viewModel.verifyWebhookHandshakeOnBackend(mode, token, challenge, typedUrl)
                        },
                        onVerifySignature = { payload, sig, typedUrl ->
                            viewModel.verifyWebhookSignatureOnBackend(payload, sig, typedUrl)
                        },
                        onOpenWebhookIngest = { showWebhookIngestDialog = true },
                    )
                }
            }
        }
    }

    if (showNewOutboundDialog) {
        NewOutboundChatDialog(
            isBusy = isBusy,
            onDismiss = { showNewOutboundDialog = false },
            onSend = { phone, name, body ->
                viewModel.startNewOutboundConversation(phone, name, body)
                showNewOutboundDialog = false
                activeSubTab = WhatsAppHubSubTab.CONVERSATIONS
            }
        )
    }

    if (showWebhookIngestDialog) {
        IngestWebhookPayloadDialog(
            isBusy = isBusy || isAiGenerating,
            isGatewayConfigured = gatewayConfigStatus.isGatewayConfigured,
            onDismiss = { showWebhookIngestDialog = false },
            onIngest = { rawJson, signature, verifySig ->
                viewModel.ingestWebhookPayload(rawJson, signature, verifySig)
                showWebhookIngestDialog = false
                activeSubTab = WhatsAppHubSubTab.CONVERSATIONS
            }
        )
    }

    leadDialogConversation?.let { conv ->
        CaptureWhatsAppLeadDialog(
            conversation = conv,
            isBusy = isBusy,
            onDismiss = { leadDialogConversation = null },
            onSave = { name, req, email ->
                viewModel.captureLeadManually(conv, name, req, email)
                leadDialogConversation = null
            }
        )
    }

    if (showAddKnowledgeDialog) {
        KnowledgeEntryDialog(
            existing = editingKnowledgeEntry,
            isBusy = isBusy,
            onDismiss = {
                showAddKnowledgeDialog = false
                editingKnowledgeEntry = null
            },
            onSave = { entry ->
                viewModel.saveKnowledgeEntry(entry)
                showAddKnowledgeDialog = false
                editingKnowledgeEntry = null
            }
        )
    }
}

@Composable
private fun WhatsAppOverviewPane(
    analytics: WhatsAppAnalyticsSummary,
    botSettings: WhatsAppBotSettings,
    gatewayConfigStatus: MetaCloudConfigStatus,
    backendStatusState: UiState<BackendStatusResponse>?,
    conversationsState: UiState<List<WhatsAppConversation>>,
    onTestMetaConnection: () -> Unit,
    onOpenChats: () -> Unit,
    onOpenNewOutbound: () -> Unit,
    onOpenWebhookIngest: () -> Unit,
    onOpenMetaSetup: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(SaasRoyalBlue, SaasPurple, Color(0xFF059669))
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val isLiveVerified = (backendStatusState as? UiState.Success)?.data?.isProductionLive == true
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SaasGlassPill(
                            text = if (botSettings.autoReplyEnabled) "24/7 AI AUTO-REPLY ON" else "AUTO-REPLY PAUSED"
                        )
                        SaasGlassPill(
                            text = when {
                                isLiveVerified -> "META CLOUD LIVE"
                                gatewayConfigStatus.isGatewayConfigured -> "URL SET — VERIFY LIVE"
                                else -> "DEPLOYMENT PENDING"
                            }
                        )
                    }
                    Text(
                        text = "AnrivonTechX AI WhatsApp Command Center",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Official Meta WhatsApp Business Cloud API v21.0 + Gemini AI Logic supporting English, Hindi & Hinglish with INR (₹) pricing, automated CRM lead capture, and instant Human Takeover.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Button(
                            onClick = onOpenNewOutbound,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = SaasRoyalBlue
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wa_overview_new_chat_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("New WhatsApp Chat", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onOpenWebhookIngest,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wa_overview_ingest_webhook_btn")
                        ) {
                            Icon(Icons.Filled.Webhook, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Ingest Webhook")
                        }
                    }
                }
            }
        }

        if (conversationsState is UiState.Error) {
            item {
                BackendErrorCard(
                    title = "Firestore Sync Notice",
                    message = conversationsState.message
                )
            }
        }

        // Live KPI Grid (Zero Demo Data — purely from Firestore)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KpiMetricCard(
                        title = "Total Chats",
                        value = analytics.totalConversations.toString(),
                        subtitle = "${analytics.activeChats} AI Active",
                        icon = Icons.AutoMirrored.Filled.Chat,
                        accentColor = SaasRoyalBlue,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "Customers",
                        value = analytics.totalCustomers.toString(),
                        subtitle = "Unique WhatsApp IDs",
                        icon = Icons.Filled.Group,
                        accentColor = SaasCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KpiMetricCard(
                        title = "WhatsApp Leads",
                        value = analytics.whatsappLeadsCaptured.toString(),
                        subtitle = "Saved to CRM (₹)",
                        icon = Icons.Filled.PersonAdd,
                        accentColor = StatusEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "Human Takeover",
                        value = analytics.humanTakeoverChats.toString(),
                        subtitle = "${analytics.totalHumanReplies} human replies",
                        icon = Icons.Filled.SupportAgent,
                        accentColor = StatusAmber,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    KpiMetricCard(
                        title = "AI Auto-Replies",
                        value = analytics.totalAiReplies.toString(),
                        subtitle = "Gemini Firebase AI",
                        icon = Icons.Filled.SmartToy,
                        accentColor = SaasPurple,
                        modifier = Modifier.weight(1f)
                    )
                    KpiMetricCard(
                        title = "Avg AI Latency",
                        value = if (analytics.avgAiLatencyMs > 0L) "${analytics.avgAiLatencyMs} ms" else "0 ms",
                        subtitle = "Real response time",
                        icon = Icons.Filled.Schedule,
                        accentColor = SaasRoyalBlue,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Secure Backend Gateway + Meta Cloud API Live Connection Card
        item {
            val verifiedResp = (backendStatusState as? UiState.Success)?.data
            val isLiveVerified = verifiedResp?.isProductionLive == true
            SaasGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (isLiveVerified) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                            contentDescription = "Backend Gateway status",
                            tint = if (isLiveVerified) StatusEmerald else StatusAmber,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "Secure WhatsApp Backend Gateway",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (gatewayConfigStatus.isGatewayConfigured) {
                                    "HTTPS Gateway: ${gatewayConfigStatus.gatewayBaseUrl}"
                                } else {
                                    "Deploy backend/whatsapp-webhook/index.js & enter your HTTPS Gateway URL (0 secrets in APK)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    StatusPill(
                        status = when {
                            isLiveVerified -> "LIVE"
                            gatewayConfigStatus.isGatewayConfigured -> "UNVERIFIED"
                            else -> "PENDING"
                        }
                    )
                }

                when (backendStatusState) {
                    is UiState.Loading -> {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text("Running live /health & Meta Cloud API v21.0 verification…", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    is UiState.Success -> {
                        val resp = backendStatusState.data
                        val p = resp.metaProfile
                        Spacer(Modifier.height(10.dp))
                        val isLive = resp.isProductionLive
                        val bannerColor = if (isLive) StatusEmerald else StatusAmber
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = bannerColor.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when {
                                    isLive && p != null ->
                                        "LIVE (${resp.healthLatencyMs}ms): ${p.verifiedName} • ${p.displayPhoneNumber} • Quality: ${p.qualityRating}"
                                    resp.missingSecrets.isNotEmpty() ->
                                        "Backend reachable (${resp.healthLatencyMs}ms), missing server secrets: ${resp.missingSecrets.joinToString(", ")}"
                                    resp.metaError.isNotBlank() ->
                                        "Backend reachable (${resp.healthLatencyMs}ms), Meta Cloud API error: ${resp.metaError}"
                                    else ->
                                        "Backend reachable (${resp.healthLatencyMs}ms). Complete Meta verification in Gateway & Webhook tab."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = bannerColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    is UiState.Error -> {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = backendStatusState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    null -> Unit
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onTestMetaConnection,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("wa_test_meta_connection_btn")
                    ) {
                        Text("Test Backend")
                    }
                    OutlinedButton(
                        onClick = onOpenMetaSetup,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("wa_open_webhook_setup_btn")
                    ) {
                        Text("Gateway & Webhook")
                    }
                    OutlinedButton(
                        onClick = onOpenChats,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("wa_open_chats_btn")
                    ) {
                        Text("Open Inbox")
                    }
                }
            }
        }

        // Language Distribution Chart (real Firestore data only)
        item {
            AnalyticsBarChartCard(
                title = "WhatsApp Customer Languages",
                subtitle = "Live Hindi, English & Hinglish distribution from Cloud Firestore",
                entries = listOf(
                    BarChartEntry("English", analytics.englishCount.toFloat(), analytics.englishCount.toString()),
                    BarChartEntry("Hinglish", analytics.hinglishCount.toFloat(), analytics.hinglishCount.toString()),
                    BarChartEntry("Hindi", analytics.hindiCount.toFloat(), analytics.hindiCount.toString()),
                )
            )
        }
    }
}

@Composable
private fun WhatsAppConversationsPane(
    conversationsState: UiState<List<WhatsAppConversation>>,
    selectedConversationId: String?,
    selectedMessagesState: UiState<List<WhatsAppMessage>>,
    isBusy: Boolean,
    isAiGenerating: Boolean,
    onSelectConversation: (String?) -> Unit,
    onOpenNewOutbound: () -> Unit,
    onOpenWebhookIngest: () -> Unit,
    onToggleHumanTakeover: (WhatsAppConversation, Boolean) -> Unit,
    onMarkResolved: (WhatsAppConversation) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onSendHumanReply: (WhatsAppConversation, String) -> Unit,
    onTriggerAiReply: (WhatsAppConversation) -> Unit,
    onOpenCaptureLead: (WhatsAppConversation) -> Unit,
) {
    var statusFilter by rememberSaveable { mutableStateOf("ALL") }

    when (conversationsState) {
        is UiState.Loading -> {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                SaasListLoadingSkeleton(count = 4)
            }
            return
        }
        is UiState.Error -> {
            Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                BackendErrorCard(
                    title = "Unable to load WhatsApp conversations",
                    message = conversationsState.message
                )
            }
            return
        }
        is UiState.Success -> Unit
    }

    val allConversations = conversationsState.data
    val filteredConversations = remember(allConversations, statusFilter) {
        if (statusFilter == "ALL") allConversations else allConversations.filter { it.status == statusFilter }
    }
    val selectedConversation = remember(allConversations, selectedConversationId) {
        allConversations.firstOrNull { it.id == selectedConversationId }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 840.dp
        if (isWide) {
            Row(modifier = Modifier.fillMaxSize()) {
                ConversationListColumn(
                    conversations = filteredConversations,
                    selectedId = selectedConversationId,
                    statusFilter = statusFilter,
                    onFilterChange = { statusFilter = it },
                    onSelect = onSelectConversation,
                    onNewOutbound = onOpenNewOutbound,
                    onIngestWebhook = onOpenWebhookIngest,
                    modifier = Modifier
                        .weight(0.4f)
                        .fillMaxHeight()
                )
                VerticalDivider()
                if (selectedConversation != null) {
                    ConversationThreadDetail(
                        conversation = selectedConversation,
                        messagesState = selectedMessagesState,
                        showBackButton = false,
                        isBusy = isBusy,
                        isAiGenerating = isAiGenerating,
                        onBack = { onSelectConversation(null) },
                        onToggleHumanTakeover = { takeOver -> onToggleHumanTakeover(selectedConversation, takeOver) },
                        onMarkResolved = { onMarkResolved(selectedConversation) },
                        onDelete = { onDeleteConversation(selectedConversation.id) },
                        onSendHumanReply = { text -> onSendHumanReply(selectedConversation, text) },
                        onTriggerAiReply = { onTriggerAiReply(selectedConversation) },
                        onOpenCaptureLead = { onOpenCaptureLead(selectedConversation) },
                        modifier = Modifier
                            .weight(0.6f)
                            .fillMaxHeight()
                    )
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(0.6f)
                            .fillMaxHeight()
                            .padding(24.dp)
                    ) {
                        EmptyStateCard(
                            title = "Select a WhatsApp Conversation",
                            description = "Choose a live thread on the left, start a new outbound WhatsApp chat, or ingest an official Meta webhook payload.",
                            icon = Icons.AutoMirrored.Filled.Chat
                        )
                    }
                }
            }
        } else {
            if (selectedConversation != null) {
                BackHandler { onSelectConversation(null) }
                ConversationThreadDetail(
                    conversation = selectedConversation,
                    messagesState = selectedMessagesState,
                    showBackButton = true,
                    isBusy = isBusy,
                    isAiGenerating = isAiGenerating,
                    onBack = { onSelectConversation(null) },
                    onToggleHumanTakeover = { takeOver -> onToggleHumanTakeover(selectedConversation, takeOver) },
                    onMarkResolved = { onMarkResolved(selectedConversation) },
                    onDelete = { onDeleteConversation(selectedConversation.id) },
                    onSendHumanReply = { text -> onSendHumanReply(selectedConversation, text) },
                    onTriggerAiReply = { onTriggerAiReply(selectedConversation) },
                    onOpenCaptureLead = { onOpenCaptureLead(selectedConversation) },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                ConversationListColumn(
                    conversations = filteredConversations,
                    selectedId = selectedConversationId,
                    statusFilter = statusFilter,
                    onFilterChange = { statusFilter = it },
                    onSelect = onSelectConversation,
                    onNewOutbound = onOpenNewOutbound,
                    onIngestWebhook = onOpenWebhookIngest,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun ConversationListColumn(
    conversations: List<WhatsAppConversation>,
    selectedId: String?,
    statusFilter: String,
    onFilterChange: (String) -> Unit,
    onSelect: (String) -> Unit,
    onNewOutbound: () -> Unit,
    onIngestWebhook: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            SaasGradientButton(
                text = "New Chat",
                icon = Icons.Filled.Add,
                onClick = onNewOutbound,
                modifier = Modifier
                    .weight(1f)
                    .testTag("wa_list_new_chat_btn")
            )
            OutlinedButton(
                onClick = onIngestWebhook,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("wa_list_ingest_webhook_btn")
            ) {
                Icon(Icons.Filled.Webhook, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Webhook")
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val filters = listOf(
                "ALL" to "All",
                WhatsAppConversationStatus.ACTIVE.name to "AI Active",
                WhatsAppConversationStatus.HUMAN_TAKEOVER.name to "Human Takeover",
                WhatsAppConversationStatus.RESOLVED.name to "Resolved",
            )
            items(filters) { (key, label) ->
                FilterChip(
                    selected = statusFilter == key,
                    onClick = { onFilterChange(key) },
                    label = { Text(label) },
                    modifier = Modifier.testTag("wa_filter_${key.lowercase()}")
                )
            }
        }

        if (conversations.isEmpty()) {
            EmptyStateCard(
                title = "No WhatsApp Conversations Yet",
                description = "Real conversations from your Meta WhatsApp Business webhook or outbound messages will appear here automatically.",
                icon = Icons.AutoMirrored.Filled.Chat,
                action = {
                    Button(
                        onClick = onNewOutbound,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Start Outbound WhatsApp Chat")
                    }
                }
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(conversations, key = { it.id }) { conv ->
                    val isSelected = conv.id == selectedId
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            }
                        ),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) SaasRoyalBlue else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelect(conv.id) }
                            .testTag("wa_conv_card_${conv.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = conv.customerName.ifBlank { "WhatsApp Customer" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusPill(
                                    status = conv.status
                                )
                            }
                            Text(
                                text = "+${conv.phoneNumber} • ${conv.detectedLanguage}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = conv.lastMessagePreview.ifBlank { "No messages yet" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (conv.leadCaptured) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = StatusEmerald.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "CRM LEAD SAVED",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusEmerald,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "AI: ${conv.aiRepliesCount} • Human: ${conv.humanRepliesCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationThreadDetail(
    conversation: WhatsAppConversation,
    messagesState: UiState<List<WhatsAppMessage>>,
    showBackButton: Boolean,
    isBusy: Boolean,
    isAiGenerating: Boolean,
    onBack: () -> Unit,
    onToggleHumanTakeover: (Boolean) -> Unit,
    onMarkResolved: () -> Unit,
    onDelete: () -> Unit,
    onSendHumanReply: (String) -> Unit,
    onTriggerAiReply: () -> Unit,
    onOpenCaptureLead: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draftText by rememberSaveable(conversation.id) { mutableStateOf("") }
    val isTakeover = conversation.status == WhatsAppConversationStatus.HUMAN_TAKEOVER.name

    Column(modifier = modifier.fillMaxSize()) {
        // Thread Header with Human Takeover Toggle & Lead Action
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (showBackButton) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("wa_thread_back_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to conversations")
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = conversation.customerName.ifBlank { "WhatsApp Customer" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "+${conversation.phoneNumber} • ${conversation.detectedLanguage}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onMarkResolved,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("wa_thread_resolve_btn")
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "Mark Resolved", tint = StatusEmerald)
                    }
                    IconButton(
                        onClick = onDelete,
                        enabled = !isBusy,
                        modifier = Modifier.testTag("wa_thread_delete_btn")
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Conversation", tint = StatusRose)
                    }
                }

                // Human Takeover Switch + AI Reply + Capture Lead Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Switch(
                            checked = isTakeover,
                            onCheckedChange = onToggleHumanTakeover,
                            enabled = !isBusy,
                            modifier = Modifier.testTag("wa_human_takeover_switch")
                        )
                        Text(
                            text = if (isTakeover) "Human Takeover ON" else "24/7 AI Active",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isTakeover) StatusAmber else StatusEmerald
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onTriggerAiReply,
                            enabled = !isAiGenerating && !isBusy,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wa_trigger_ai_reply_btn")
                        ) {
                            if (isAiGenerating) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("AI Reply")
                        }
                        OutlinedButton(
                            onClick = onOpenCaptureLead,
                            enabled = !isBusy,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wa_capture_lead_btn")
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (conversation.leadCaptured) "Lead Saved" else "Save Lead")
                        }
                    }
                }

                if (conversation.projectRequirements.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Requirements: ${conversation.projectRequirements}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
        HorizontalDivider()

        // Messages History
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (messagesState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> Box(Modifier.padding(16.dp)) {
                    BackendErrorCard(title = "Message Sync Error", message = messagesState.message)
                }
                is UiState.Success -> {
                    val msgs = messagesState.data
                    if (msgs.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            EmptyStateCard(
                                title = "No Messages in Thread",
                                description = "Send a human reply below or ingest an incoming Meta WhatsApp webhook message.",
                                icon = Icons.AutoMirrored.Filled.Chat
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(msgs, key = { it.id.ifBlank { "${it.sender}_${it.body.hashCode()}" } }) { msg ->
                                WhatsAppMessageBubble(msg)
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider()

        // Human Agent Reply Composer
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(12.dp)
        ) {
            OutlinedTextField(
                value = draftText,
                onValueChange = { draftText = it },
                placeholder = { Text("Write a WhatsApp reply (English, Hindi, or Hinglish)…") },
                singleLine = false,
                maxLines = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("wa_reply_composer_input")
            )
            IconButton(
                onClick = {
                    val toSend = draftText.trim()
                    if (toSend.isNotEmpty()) {
                        onSendHumanReply(toSend)
                        draftText = ""
                    }
                },
                enabled = draftText.isNotBlank() && !isBusy,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(if (draftText.isNotBlank()) SaasRoyalBlue else MaterialTheme.colorScheme.surfaceVariant)
                    .testTag("wa_send_human_reply_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send WhatsApp Reply",
                    tint = if (draftText.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WhatsAppMessageBubble(message: WhatsAppMessage) {
    val isCustomer = message.sender == "CUSTOMER"
    val isAi = message.sender == "AI_BOT"
    val alignment = if (isCustomer) Alignment.Start else Alignment.End
    val bubbleColor = when {
        isCustomer -> MaterialTheme.colorScheme.surfaceVariant
        isAi -> SaasRoyalBlue.copy(alpha = 0.14f)
        else -> StatusEmerald.copy(alpha = 0.16f)
    }
    val borderColor = when {
        isCustomer -> MaterialTheme.colorScheme.outlineVariant
        isAi -> SaasRoyalBlue.copy(alpha = 0.45f)
        else -> StatusEmerald.copy(alpha = 0.45f)
    }
    val senderLabel = when (message.sender) {
        "CUSTOMER" -> "Customer"
        "AI_BOT" -> "AnrivonTechX Gemini AI"
        else -> "Human Agent"
    }

    Column(
        horizontalAlignment = alignment,
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isCustomer) 4.dp else 16.dp,
                bottomEnd = if (isCustomer) 16.dp else 4.dp
            ),
            color = bubbleColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = senderLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isAi -> SaasRoyalBlue
                            !isCustomer -> StatusEmerald
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                    Text(
                        text = message.detectedLanguage,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = message.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!isCustomer) {
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = null,
                            tint = if (message.deliveryStatus == "SENT_META_CLOUD") StatusEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    val metaInfo = buildList {
                        add(message.deliveryStatus.replace("_", " "))
                        if (message.responseLatencyMs > 0L) add("${message.responseLatencyMs}ms")
                        if (message.aiModelUsed.isNotBlank()) add(message.aiModelUsed)
                    }.joinToString(" • ")
                    Text(
                        text = metaInfo,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
