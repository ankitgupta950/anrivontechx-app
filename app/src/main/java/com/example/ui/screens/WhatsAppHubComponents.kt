package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BackendStatusResponse
import com.example.data.MetaCloudConfigStatus
import com.example.data.UiState
import com.example.data.WebhookVerificationResult
import com.example.data.WhatsAppAiPersonality
import com.example.data.WhatsAppBotSettings
import com.example.data.WhatsAppCloudApiClient
import com.example.data.WhatsAppConversation
import com.example.data.WhatsAppKnowledgeEntry
import com.example.ui.components.BackendErrorCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SaasGlassCard
import com.example.ui.components.SaasGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SaasRoyalBlue
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose

@Composable
fun WhatsAppAiSettingsPane(
    settings: WhatsAppBotSettings,
    knowledgeState: UiState<List<WhatsAppKnowledgeEntry>>,
    isBusy: Boolean,
    onSaveSettings: (WhatsAppBotSettings) -> Unit,
    onAddKnowledge: () -> Unit,
    onEditKnowledge: (WhatsAppKnowledgeEntry) -> Unit,
    onDeleteKnowledge: (String) -> Unit,
) {
    var autoReply by remember { mutableStateOf(settings.autoReplyEnabled) }
    var autoLead by remember { mutableStateOf(settings.autoLeadCapture) }
    var personality by remember { mutableStateOf(settings.aiPersonality) }
    var instructions by remember { mutableStateOf(settings.systemInstructions) }
    var businessHoursEnabled by remember { mutableStateOf(settings.businessHoursEnabled) }
    var hoursStart by remember { mutableStateOf(settings.businessHoursStart) }
    var hoursEnd by remember { mutableStateOf(settings.businessHoursEnd) }
    var timezone by remember { mutableStateOf(settings.businessTimezone) }
    var afterHoursMsg by remember { mutableStateOf(settings.afterHoursMessage) }
    var handoffKeywordsCsv by remember { mutableStateOf(settings.handoffKeywords.joinToString(", ")) }

    LaunchedEffect(settings) {
        autoReply = settings.autoReplyEnabled
        autoLead = settings.autoLeadCapture
        personality = settings.aiPersonality
        instructions = settings.systemInstructions
        businessHoursEnabled = settings.businessHoursEnabled
        hoursStart = settings.businessHoursStart
        hoursEnd = settings.businessHoursEnd
        timezone = settings.businessTimezone
        afterHoursMsg = settings.afterHoursMessage
        handoffKeywordsCsv = settings.handoffKeywords.joinToString(", ")
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // AI Bot Configuration Card
        item {
            SaasGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "24/7 Gemini WhatsApp AI Settings",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Configure automatic replies, AI persona, business hours, and human takeover triggers. All prices are automatically grounded in your live Firestore INR (₹) catalog.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("24/7 Automatic AI Replies", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("Automatically reply in English, Hindi & Hinglish", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = autoReply,
                        onCheckedChange = { autoReply = it },
                        modifier = Modifier.testTag("wa_settings_autoreply_switch")
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Automatic CRM Lead Capture", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("Save qualified WhatsApp prospects into CRM Leads automatically", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = autoLead,
                        onCheckedChange = { autoLead = it },
                        modifier = Modifier.testTag("wa_settings_autolead_switch")
                    )
                }

                Spacer(Modifier.height(14.dp))
                Text("AI Personality", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WhatsAppAiPersonality.entries) { persona ->
                        FilterChip(
                            selected = personality == persona.name,
                            onClick = { personality = persona.name },
                            label = { Text(persona.label) },
                            modifier = Modifier.testTag("wa_persona_${persona.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Custom AI System Instructions") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wa_settings_instructions_input")
                )

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = handoffKeywordsCsv,
                    onValueChange = { handoffKeywordsCsv = it },
                    label = { Text("Human Takeover Keywords (comma-separated)") },
                    supportingText = { Text("E.g. human, agent, call me, ankit, owner, baat karni") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wa_settings_handoff_keywords_input")
                )

                Spacer(Modifier.height(14.dp))
                HorizontalDivider()
                Spacer(Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Business Hours Enforcement", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("Send your after-hours notice outside configured IST hours", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = businessHoursEnabled,
                        onCheckedChange = { businessHoursEnabled = it },
                        modifier = Modifier.testTag("wa_settings_business_hours_switch")
                    )
                }

                if (businessHoursEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = hoursStart,
                            onValueChange = { hoursStart = it },
                            label = { Text("Start (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = hoursEnd,
                            onValueChange = { hoursEnd = it },
                            label = { Text("End (HH:mm)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = timezone,
                        onValueChange = { timezone = it },
                        label = { Text("Timezone") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = afterHoursMsg,
                        onValueChange = { afterHoursMsg = it },
                        label = { Text("After-Hours Auto Message") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(16.dp))
                SaasGradientButton(
                    text = "Save WhatsApp AI Settings",
                    loading = isBusy,
                    onClick = {
                        onSaveSettings(
                            settings.copy(
                                autoReplyEnabled = autoReply,
                                autoLeadCapture = autoLead,
                                aiPersonality = personality,
                                systemInstructions = instructions,
                                businessHoursEnabled = businessHoursEnabled,
                                businessHoursStart = hoursStart,
                                businessHoursEnd = hoursEnd,
                                businessTimezone = timezone,
                                afterHoursMessage = afterHoursMsg,
                                handoffKeywords = handoffKeywordsCsv
                                    .split(",")
                                    .map { it.trim() }
                                    .filter { it.isNotBlank() }
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wa_save_settings_btn")
                )
            }
        }

        // Company Knowledge Base & FAQs Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Company Knowledge Base & FAQs",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Gemini reads active entries automatically when answering WhatsApp customers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onAddKnowledge,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("wa_add_faq_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add FAQ")
                }
            }
        }

        when (knowledgeState) {
            is UiState.Loading -> item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text("Loading company knowledge base…", style = MaterialTheme.typography.bodySmall)
                }
            }
            is UiState.Error -> item {
                BackendErrorCard(title = "Knowledge Base Error", message = knowledgeState.message)
            }
            is UiState.Success -> {
                val entries = knowledgeState.data
                if (entries.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Custom FAQs Added Yet",
                            description = "Add authoritative answers about AnrivonTechX websites, AI chatbots, INR pricing policies, delivery timelines, and support hours so Gemini gives exact answers.",
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            action = {
                                Button(
                                    onClick = onAddKnowledge,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Add First Company FAQ")
                                }
                            }
                        )
                    }
                } else {
                    items(entries, key = { it.id }) { entry ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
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
                                    StatusPill(
                                        status = if (entry.active) entry.category else "PAUSED"
                                    )
                                    Row {
                                        IconButton(
                                            onClick = { onEditKnowledge(entry) },
                                            modifier = Modifier.testTag("wa_edit_faq_${entry.id}")
                                        ) {
                                            Icon(Icons.Filled.Edit, contentDescription = "Edit FAQ")
                                        }
                                        IconButton(
                                            onClick = { onDeleteKnowledge(entry.id) },
                                            modifier = Modifier.testTag("wa_delete_faq_${entry.id}")
                                        ) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete FAQ", tint = StatusRose)
                                        }
                                    }
                                }
                                Text(
                                    text = entry.question,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = entry.answer,
                                    style = MaterialTheme.typography.bodySmall,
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
fun WhatsAppMetaCloudPane(
    configStatus: MetaCloudConfigStatus,
    savedGatewayUrl: String,
    backendStatusState: UiState<BackendStatusResponse>?,
    handshakeCheckState: UiState<WebhookVerificationResult>?,
    signatureCheckState: UiState<WebhookVerificationResult>?,
    isBusy: Boolean,
    onSaveGatewayUrl: (String) -> Unit,
    onTestConnection: (String) -> Unit,
    onVerifyHandshake: (String, String, String, String) -> Unit,
    onVerifySignature: (String, String, String) -> Unit,
    onOpenWebhookIngest: () -> Unit,
) {
    var gatewayUrlInput by remember(savedGatewayUrl) {
        mutableStateOf(savedGatewayUrl.ifBlank { configStatus.gatewayBaseUrl })
    }
    var verifyMode by rememberSaveable { mutableStateOf("subscribe") }
    var verifyTokenInput by rememberSaveable { mutableStateOf("") }
    var verifyChallengeInput by rememberSaveable { mutableStateOf("anrivon_challenge_12345") }

    var sigPayloadInput by rememberSaveable { mutableStateOf("") }
    var sigHeaderInput by rememberSaveable { mutableStateOf("") }

    val validatedGatewayResult = remember(gatewayUrlInput) {
        WhatsAppCloudApiClient.validateGatewayBaseUrl(gatewayUrlInput)
    }
    val validGatewayUrl = validatedGatewayResult.getOrNull()
    val derivedWebhookCallbackUrl = validGatewayUrl?.let { "$it/webhook" }

    val liveResponse = (backendStatusState as? UiState.Success)?.data
    val serverSecrets = liveResponse?.secretsStatus ?: configStatus.serverSecretsStatus
    val isProductionLive = liveResponse?.isProductionLive == true

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Production Security Architecture & Public HTTPS Gateway URL Card
        item {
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
                        Icon(Icons.Filled.Security, contentDescription = null, tint = SaasRoyalBlue)
                        Column {
                            Text(
                                text = "Production Backend Gateway & Meta Cloud",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Permanent Meta Access Token & App Secret stay strictly on your backend server — never inside the Android APK.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    StatusPill(
                        status = when {
                            isProductionLive -> "LIVE"
                            backendStatusState is UiState.Error -> "ERROR"
                            else -> "NOT LIVE"
                        }
                    )
                }

                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = gatewayUrlInput,
                    onValueChange = { gatewayUrlInput = it },
                    label = { Text("Deployed HTTPS Backend Gateway URL") },
                    placeholder = { Text("https://anrivontechx-whatsapp-gateway-xxxx.run.app") },
                    isError = gatewayUrlInput.isNotBlank() && validGatewayUrl == null,
                    supportingText = {
                        val errMsg = validatedGatewayResult.exceptionOrNull()?.localizedMessage
                        Text(
                            text = if (gatewayUrlInput.isNotBlank() && errMsg != null) {
                                errMsg
                            } else {
                                "Paste your Cloud Run or Firebase Functions HTTPS URL (see backend/whatsapp-webhook/DEPLOY.md)."
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wa_gateway_url_input")
                )

                if (derivedWebhookCallbackUrl != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SaasRoyalBlue.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, SaasRoyalBlue.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Meta Developer Portal → Webhook Callback URL",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = SaasRoyalBlue
                            )
                            Text(
                                text = derivedWebhookCallbackUrl,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                modifier = Modifier.testTag("wa_derived_webhook_url")
                            )
                            Text(
                                text = "Subscribe to the 'messages' webhook field using the exact WHATSAPP_WEBHOOK_VERIFY_TOKEN stored on your server.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onSaveGatewayUrl(gatewayUrlInput) },
                        enabled = !isBusy,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("wa_save_gateway_url_btn")
                    ) {
                        Text("Save Gateway URL")
                    }
                    SaasGradientButton(
                        text = "Test Backend & Meta API",
                        loading = backendStatusState is UiState.Loading,
                        onClick = { onTestConnection(gatewayUrlInput) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wa_meta_pane_test_btn")
                    )
                }

                // Live Production Verification Diagnostic Result Banner
                when (backendStatusState) {
                    is UiState.Loading -> {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Text(
                                text = "Checking GET /health, Firebase Admin JWT, server secrets, and live Meta Graph API v21.0…",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    is UiState.Success -> {
                        val resp = backendStatusState.data
                        val p = resp.metaProfile
                        val bannerColor = if (resp.isProductionLive) StatusEmerald else StatusAmber
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = bannerColor.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, bannerColor.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wa_live_verification_banner")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (resp.isProductionLive) {
                                        "LIVE — PRODUCTION READY"
                                    } else {
                                        "NOT LIVE YET — ACTION REQUIRED"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = bannerColor,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = when {
                                        resp.isProductionLive && p != null ->
                                            "Backend (${resp.healthLatencyMs}ms) & Meta Graph API ${resp.graphApiVersion} verified: ${p.verifiedName} (${p.displayPhoneNumber}) • Quality: ${p.qualityRating}"
                                        resp.missingSecrets.isNotEmpty() ->
                                            "Backend reachable (${resp.healthLatencyMs}ms), but missing server environment secrets: ${resp.missingSecrets.joinToString(", ")}"
                                        resp.metaError.isNotBlank() ->
                                            "Backend reachable (${resp.healthLatencyMs}ms), but Meta Graph API failed: ${resp.metaError}"
                                        else ->
                                            "Backend reachable (${resp.healthLatencyMs}ms). Complete all 4 checks below to go live."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (resp.isProductionLive) StatusEmerald else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    is UiState.Error -> {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StatusRose.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, StatusRose.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wa_live_verification_error")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "LIVE CHECK FAILED",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = StatusRose,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = backendStatusState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                    null -> Unit
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Live Production Readiness Checklist",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                DiagnosticCheckRow(
                    title = "1. Public HTTPS Gateway URL",
                    detail = validGatewayUrl ?: "Enter your deployed Cloud Run / Firebase Functions HTTPS URL",
                    passed = validGatewayUrl != null
                )
                DiagnosticCheckRow(
                    title = "2. Backend /health & Firebase Admin Auth",
                    detail = when {
                        liveResponse != null -> "HTTP 200 (${liveResponse.healthLatencyMs}ms) • Admin: ${liveResponse.authenticatedAdmin.ifBlank { "Verified" }}"
                        backendStatusState is UiState.Error -> backendStatusState.message
                        else -> "Tap 'Test Backend & Meta API' to run live check"
                    },
                    passed = liveResponse?.healthOk == true
                )
                DiagnosticCheckRow(
                    title = "3. Server-Side Meta Secrets (4/4)",
                    detail = when {
                        liveResponse != null && liveResponse.missingSecrets.isEmpty() ->
                            "All 4 secrets configured on server • Phone ID: ${liveResponse.secretsStatus.maskedPhoneNumberId}"
                        liveResponse != null ->
                            "Missing on server: ${liveResponse.missingSecrets.joinToString(", ")}"
                        else -> "Verified strictly on backend server (0 secrets in APK)"
                    },
                    passed = liveResponse != null &&
                        liveResponse.secretsStatus.isReadyToSend &&
                        liveResponse.secretsStatus.isWebhookSecurityConfigured &&
                        liveResponse.missingSecrets.isEmpty()
                )
                DiagnosticCheckRow(
                    title = "4. Live Meta Graph API v21.0 Phone Check",
                    detail = when {
                        liveResponse?.metaConnected == true && liveResponse.metaProfile != null ->
                            "${liveResponse.metaProfile.verifiedName} • ${liveResponse.metaProfile.displayPhoneNumber} • Quality: ${liveResponse.metaProfile.qualityRating}"
                        !liveResponse?.metaError.isNullOrBlank() ->
                            liveResponse.metaError
                        else -> "Pending live Meta Graph API verification"
                    },
                    passed = liveResponse?.metaConnected == true && liveResponse.metaProfile != null
                )

                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Server-Side Secret Readiness Breakdown",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(6.dp))
                SecretStatusRow(
                    label = "WHATSAPP_CLOUD_ACCESS_TOKEN",
                    configured = serverSecrets?.hasAccessToken == true
                )
                SecretStatusRow(
                    label = "WHATSAPP_PHONE_NUMBER_ID (${serverSecrets?.maskedPhoneNumberId ?: "Run Test"})",
                    configured = serverSecrets?.hasPhoneNumberId == true
                )
                SecretStatusRow(
                    label = "WHATSAPP_WEBHOOK_VERIFY_TOKEN",
                    configured = serverSecrets?.hasWebhookVerifyToken == true
                )
                SecretStatusRow(
                    label = "WHATSAPP_APP_SECRET (HMAC-SHA256)",
                    configured = serverSecrets?.hasAppSecret == true
                )

                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onOpenWebhookIngest,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("wa_meta_pane_ingest_btn")
                ) {
                    Text("Ingest & Verify Webhook Payload")
                }
            }
        }

        // Server-Side Meta Webhook GET Handshake Verifier
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = StatusEmerald)
                        Text(
                            text = "Server-Side Webhook GET Verification Tester",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Sends hub.mode, hub.verify_token, and hub.challenge to your backend gateway for constant-time comparison against server-side WHATSAPP_WEBHOOK_VERIFY_TOKEN.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = verifyMode,
                        onValueChange = { verifyMode = it },
                        label = { Text("hub.mode") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = verifyTokenInput,
                        onValueChange = { verifyTokenInput = it },
                        label = { Text("hub.verify_token (test input)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("wa_handshake_token_input")
                    )
                    OutlinedTextField(
                        value = verifyChallengeInput,
                        onValueChange = { verifyChallengeInput = it },
                        label = { Text("hub.challenge") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = { onVerifyHandshake(verifyMode, verifyTokenInput, verifyChallengeInput, gatewayUrlInput) },
                        enabled = handshakeCheckState !is UiState.Loading,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("wa_verify_handshake_btn")
                    ) {
                        if (handshakeCheckState is UiState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                        }
                        Text("Run Server Handshake Check")
                    }
                    when (handshakeCheckState) {
                        is UiState.Success -> {
                            val res = handshakeCheckState.data
                            Text(
                                text = if (res.verified) {
                                    "VERIFIED (HTTP 200) — Echo challenge: ${res.challenge}"
                                } else {
                                    "REJECTED (HTTP 403) — ${res.reason}"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                color = if (res.verified) StatusEmerald else MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        is UiState.Error -> Text(
                            text = handshakeCheckState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        else -> Unit
                    }
                }
            }
        }

        // Server-Side HMAC-SHA256 X-Hub-Signature-256 Verifier
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Server-Side HMAC-SHA256 Verifier (X-Hub-Signature-256)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = sigPayloadInput,
                        onValueChange = { sigPayloadInput = it },
                        label = { Text("Raw Webhook Request Body") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = sigHeaderInput,
                        onValueChange = { sigHeaderInput = it },
                        label = { Text("X-Hub-Signature-256 Header (sha256=…)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(
                        onClick = { onVerifySignature(sigPayloadInput, sigHeaderInput, gatewayUrlInput) },
                        enabled = signatureCheckState !is UiState.Loading,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("wa_verify_hmac_btn")
                    ) {
                        Text("Verify HMAC-SHA256 on Server")
                    }
                    when (signatureCheckState) {
                        is UiState.Success -> {
                            val res = signatureCheckState.data
                            Text(
                                text = if (res.verified) {
                                    "VALID SIGNATURE — ${res.reason}"
                                } else {
                                    "INVALID SIGNATURE — ${res.reason}"
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                color = if (res.verified) StatusEmerald else MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        is UiState.Error -> Text(
                            text = signatureCheckState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun DiagnosticCheckRow(
    title: String,
    detail: String,
    passed: Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = if (passed) Icons.Filled.CheckCircle else Icons.Filled.Warning,
            contentDescription = if (passed) "Passed" else "Pending or failed",
            tint = if (passed) StatusEmerald else StatusAmber,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SecretStatusRow(label: String, configured: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (configured) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = null,
                tint = if (configured) StatusEmerald else StatusAmber,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily)
            )
        }
        StatusPill(
            status = if (configured) "ACTIVE" else "PENDING"
        )
    }
}

@Composable
fun NewOutboundChatDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSend: (phone: String, customerName: String, initialMessage: String) -> Unit,
) {
    var phone by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start WhatsApp Business Chat", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("WhatsApp Number (with country code)") },
                    placeholder = { Text("919876543210") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wa_outbound_phone_input")
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Customer Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wa_outbound_name_input")
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text("Message (English / Hindi / Hinglish)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("wa_outbound_message_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(phone, name, message) },
                enabled = !isBusy && phone.isNotBlank() && message.isNotBlank(),
                modifier = Modifier.testTag("wa_outbound_send_btn")
            ) {
                Text("Send via Meta API")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun IngestWebhookPayloadDialog(
    isBusy: Boolean,
    isGatewayConfigured: Boolean,
    onDismiss: () -> Unit,
    onIngest: (rawJson: String, signatureHeader: String?, verifySignature: Boolean) -> Unit,
) {
    var rawJson by remember { mutableStateOf("") }
    var signatureHeader by remember { mutableStateOf("") }
    var enforceSignature by remember { mutableStateOf(isGatewayConfigured) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ingest Official Meta Webhook JSON", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Paste an official Meta WhatsApp Business webhook JSON payload (object: whatsapp_business_account). When signature verification is enabled, the backend server verifies X-Hub-Signature-256 against server-side WHATSAPP_APP_SECRET.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = rawJson,
                    onValueChange = { rawJson = it },
                    label = { Text("Meta Webhook JSON Payload") },
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier.fillMaxWidth().testTag("wa_webhook_json_input")
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = enforceSignature,
                        onCheckedChange = { enforceSignature = it }
                    )
                    Text(
                        text = "Verify X-Hub-Signature-256 on Backend Server",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (enforceSignature) {
                    OutlinedTextField(
                        value = signatureHeader,
                        onValueChange = { signatureHeader = it },
                        label = { Text("X-Hub-Signature-256 Header") },
                        placeholder = { Text("sha256=...") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onIngest(rawJson, signatureHeader.takeIf { it.isNotBlank() }, enforceSignature) },
                enabled = !isBusy && rawJson.isNotBlank(),
                modifier = Modifier.testTag("wa_webhook_ingest_confirm_btn")
            ) {
                Text("Process & Run AI")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CaptureWhatsAppLeadDialog(
    conversation: WhatsAppConversation,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, requirements: String, email: String) -> Unit,
) {
    var name by remember { mutableStateOf(conversation.customerName) }
    var requirements by remember { mutableStateOf(conversation.projectRequirements.ifBlank { conversation.lastMessagePreview }) }
    var email by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save WhatsApp Customer as CRM Lead", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "WhatsApp Number: +${conversation.phoneNumber}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = SaasRoyalBlue
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Customer Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wa_lead_name_input")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = requirements,
                    onValueChange = { requirements = it },
                    label = { Text("Project Requirements (INR scope)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("wa_lead_req_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, requirements, email) },
                enabled = !isBusy && name.trim().length >= 2,
                modifier = Modifier.testTag("wa_lead_save_confirm_btn")
            ) {
                Text("Save to CRM Leads")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun KnowledgeEntryDialog(
    existing: WhatsAppKnowledgeEntry?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (WhatsAppKnowledgeEntry) -> Unit,
) {
    val categories = listOf("SERVICES", "PRICING_INR", "AI_CHATBOTS", "SUPPORT", "COMPANY_INFO", "FAQ")
    var category by remember { mutableStateOf(existing?.category ?: "FAQ") }
    var question by remember { mutableStateOf(existing?.question.orEmpty()) }
    var answer by remember { mutableStateOf(existing?.answer.orEmpty()) }
    var keywordsCsv by remember { mutableStateOf(existing?.keywords?.joinToString(", ").orEmpty()) }
    var active by remember { mutableStateOf(existing?.active ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Add Company Knowledge / FAQ" else "Edit Company Knowledge",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.replace("_", " ")) }
                        )
                    }
                }
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Customer Question / Topic") },
                    singleLine = false,
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("wa_faq_question_input")
                )
                OutlinedTextField(
                    value = answer,
                    onValueChange = { answer = it },
                    label = { Text("Authoritative Answer (INR ₹ only)") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth().testTag("wa_faq_answer_input")
                )
                OutlinedTextField(
                    value = keywordsCsv,
                    onValueChange = { keywordsCsv = it },
                    label = { Text("Keywords (comma-separated, optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Active for Gemini AI replies", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        WhatsAppKnowledgeEntry(
                            id = existing?.id.orEmpty(),
                            category = category,
                            question = question,
                            answer = answer,
                            keywords = keywordsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() },
                            active = active,
                        )
                    )
                },
                enabled = !isBusy && question.trim().length >= 3 && answer.trim().length >= 5,
                modifier = Modifier.testTag("wa_faq_save_confirm_btn")
            ) {
                Text("Save FAQ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
