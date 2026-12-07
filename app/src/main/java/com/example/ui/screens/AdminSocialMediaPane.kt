package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.SocialMediaConfig
import com.example.ui.components.SaasGradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.WhatsAppBrand
import com.example.ui.theme.AnrivonCyan
import com.example.ui.theme.AnrivonNavy
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SaasCyanLight
import com.example.ui.theme.SaasGradients
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldBg

@Composable
internal fun AdminSocialMediaPane(
    socialConfig: SocialMediaConfig,
    isBusy: Boolean,
    onSave: (SocialMediaConfig) -> Unit,
    onOpenExternalUrl: (String) -> Unit
) {
    var instagramUsername by remember { mutableStateOf(socialConfig.instagramUsername) }
    var instagramUrl by remember { mutableStateOf(socialConfig.instagramUrl) }
    var instagramVerified by remember { mutableStateOf(socialConfig.instagramVerified) }

    var twitterUsername by remember { mutableStateOf(socialConfig.twitterUsername) }
    var twitterUrl by remember { mutableStateOf(socialConfig.twitterUrl) }
    var twitterVerified by remember { mutableStateOf(socialConfig.twitterVerified) }

    var linkedinUsername by remember { mutableStateOf(socialConfig.linkedinUsername) }
    var linkedinUrl by remember { mutableStateOf(socialConfig.linkedinUrl) }
    var linkedinVerified by remember { mutableStateOf(socialConfig.linkedinVerified) }

    var youtubeUsername by remember { mutableStateOf(socialConfig.youtubeUsername) }
    var youtubeUrl by remember { mutableStateOf(socialConfig.youtubeUrl) }
    var youtubeVerified by remember { mutableStateOf(socialConfig.youtubeVerified) }

    var facebookUsername by remember { mutableStateOf(socialConfig.facebookUsername) }
    var facebookUrl by remember { mutableStateOf(socialConfig.facebookUrl) }
    var facebookVerified by remember { mutableStateOf(socialConfig.facebookVerified) }

    var whatsappCountryCode by remember { mutableStateOf(socialConfig.whatsappCountryCode) }
    var whatsappPhone by remember { mutableStateOf(socialConfig.whatsappPhone) }
    var whatsappUrl by remember { mutableStateOf(socialConfig.whatsappUrl) }
    var whatsappMessage by remember { mutableStateOf(socialConfig.whatsappMessage) }
    var whatsappVerified by remember { mutableStateOf(socialConfig.whatsappVerified) }

    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(socialConfig) {
        instagramUsername = socialConfig.instagramUsername
        instagramUrl = socialConfig.instagramUrl
        instagramVerified = socialConfig.instagramVerified
        twitterUsername = socialConfig.twitterUsername
        twitterUrl = socialConfig.twitterUrl
        twitterVerified = socialConfig.twitterVerified
        linkedinUsername = socialConfig.linkedinUsername
        linkedinUrl = socialConfig.linkedinUrl
        linkedinVerified = socialConfig.linkedinVerified
        youtubeUsername = socialConfig.youtubeUsername
        youtubeUrl = socialConfig.youtubeUrl
        youtubeVerified = socialConfig.youtubeVerified
        facebookUsername = socialConfig.facebookUsername
        facebookUrl = socialConfig.facebookUrl
        facebookVerified = socialConfig.facebookVerified
        whatsappCountryCode = socialConfig.whatsappCountryCode
        whatsappPhone = socialConfig.whatsappPhone
        whatsappUrl = socialConfig.whatsappUrl
        whatsappMessage = socialConfig.whatsappMessage
        whatsappVerified = socialConfig.whatsappVerified
    }

    fun currentDraft(): SocialMediaConfig = SocialMediaConfig(
        id = socialConfig.id.ifBlank { "social_media" },
        instagramUsername = instagramUsername.trim(),
        instagramUrl = instagramUrl.trim(),
        instagramVerified = instagramVerified,
        twitterUsername = twitterUsername.trim(),
        twitterUrl = twitterUrl.trim(),
        twitterVerified = twitterVerified,
        linkedinUsername = linkedinUsername.trim(),
        linkedinUrl = linkedinUrl.trim(),
        linkedinVerified = linkedinVerified,
        youtubeUsername = youtubeUsername.trim(),
        youtubeUrl = youtubeUrl.trim(),
        youtubeVerified = youtubeVerified,
        facebookUsername = facebookUsername.trim(),
        facebookUrl = facebookUrl.trim(),
        facebookVerified = facebookVerified,
        whatsappCountryCode = whatsappCountryCode.filter { it.isDigit() },
        whatsappPhone = whatsappPhone.filter { it.isDigit() },
        whatsappUrl = whatsappUrl.trim(),
        whatsappMessage = whatsappMessage.trim(),
        whatsappVerified = whatsappVerified,
        createdAt = socialConfig.createdAt,
        updatedAt = socialConfig.updatedAt
    )

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                eyebrow = "Brand Presence & Messaging",
                title = "Social Media Links",
                subtitle = "Edit all 6 official ANRIVONTECHX channels and the prefilled WhatsApp enquiry message. Changes sync live via Firestore."
            )
        }

        // Verification Policy Notice
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SaasGradients.heroCard)
                        .padding(18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = SaasCyanLight,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Account Verification Transparency",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Unverified social profiles are explicitly labeled as Unverified in the footer and Contact page. Toggle Verified only after confirming ownership of each handle.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        item {
            SocialPlatformEditorCard(
                platformTitle = "Instagram",
                username = instagramUsername,
                onUsernameChange = { instagramUsername = it },
                url = instagramUrl,
                onUrlChange = { instagramUrl = it },
                verified = instagramVerified,
                onVerifiedChange = { instagramVerified = it },
                testTagPrefix = "admin_social_instagram",
                onTestUrl = { onOpenExternalUrl(instagramUrl) }
            )
        }

        item {
            SocialPlatformEditorCard(
                platformTitle = "X (Twitter)",
                username = twitterUsername,
                onUsernameChange = { twitterUsername = it },
                url = twitterUrl,
                onUrlChange = { twitterUrl = it },
                verified = twitterVerified,
                onVerifiedChange = { twitterVerified = it },
                testTagPrefix = "admin_social_twitter",
                onTestUrl = { onOpenExternalUrl(twitterUrl) }
            )
        }

        item {
            SocialPlatformEditorCard(
                platformTitle = "LinkedIn",
                username = linkedinUsername,
                onUsernameChange = { linkedinUsername = it },
                url = linkedinUrl,
                onUrlChange = { linkedinUrl = it },
                verified = linkedinVerified,
                onVerifiedChange = { linkedinVerified = it },
                testTagPrefix = "admin_social_linkedin",
                onTestUrl = { onOpenExternalUrl(linkedinUrl) }
            )
        }

        item {
            SocialPlatformEditorCard(
                platformTitle = "YouTube",
                username = youtubeUsername,
                onUsernameChange = { youtubeUsername = it },
                url = youtubeUrl,
                onUrlChange = { youtubeUrl = it },
                verified = youtubeVerified,
                onVerifiedChange = { youtubeVerified = it },
                testTagPrefix = "admin_social_youtube",
                onTestUrl = { onOpenExternalUrl(youtubeUrl) }
            )
        }

        item {
            SocialPlatformEditorCard(
                platformTitle = "Facebook",
                username = facebookUsername,
                onUsernameChange = { facebookUsername = it },
                url = facebookUrl,
                onUrlChange = { facebookUrl = it },
                verified = facebookVerified,
                onVerifiedChange = { facebookVerified = it },
                testTagPrefix = "admin_social_facebook",
                onTestUrl = { onOpenExternalUrl(facebookUrl) }
            )
        }

        // WhatsApp Business Configuration Card
        item {
            val draftWhatsAppLaunch = currentDraft().buildWhatsAppLaunchUrl()
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = null,
                                tint = WhatsAppBrand,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "WhatsApp Business",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        VerificationStatusChip(verified = whatsappVerified)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = whatsappCountryCode,
                            onValueChange = { whatsappCountryCode = it.filter { ch -> ch.isDigit() }.take(4) },
                            label = { Text("Code *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.32f)
                                .testTag("admin_social_whatsapp_cc")
                        )
                        OutlinedTextField(
                            value = whatsappPhone,
                            onValueChange = { whatsappPhone = it.filter { ch -> ch.isDigit() }.take(15) },
                            label = { Text("Phone Number *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(0.68f)
                                .testTag("admin_social_whatsapp_phone")
                        )
                    }

                    OutlinedTextField(
                        value = whatsappUrl,
                        onValueChange = { whatsappUrl = it },
                        label = { Text("WhatsApp Base URL (https://wa.me/...) *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_social_whatsapp_url")
                    )

                    OutlinedTextField(
                        value = whatsappMessage,
                        onValueChange = { whatsappMessage = it },
                        label = { Text("Prefilled Enquiry Message *") },
                        minLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_social_whatsapp_message")
                    )

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                text = "LIVE LAUNCH PREVIEW",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = draftWhatsAppLaunch,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Mark WhatsApp as Verified",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Switch(
                            checked = whatsappVerified,
                            onCheckedChange = { whatsappVerified = it },
                            modifier = Modifier.testTag("admin_social_whatsapp_verified")
                        )
                    }

                    OutlinedButton(
                        onClick = { onOpenExternalUrl(draftWhatsAppLaunch) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test Prefilled WhatsApp Link")
                    }
                }
            }
        }

        // Validation + Save / Reset Controls
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                SaasGradientButton(
                    text = "Save Social Media Settings",
                    icon = Icons.Filled.Save,
                    onClick = {
                        val draft = currentDraft()
                        val urls = listOf(
                            "Instagram" to draft.instagramUrl,
                            "X (Twitter)" to draft.twitterUrl,
                            "LinkedIn" to draft.linkedinUrl,
                            "YouTube" to draft.youtubeUrl,
                            "Facebook" to draft.facebookUrl,
                            "WhatsApp" to draft.whatsappUrl
                        )
                        val badUrl = urls.firstOrNull { (_, u) -> u.isNotBlank() && !u.startsWith("https://") }
                        val err = when {
                            badUrl != null -> "${badUrl.first} URL must start with https://"
                            draft.whatsappCountryCode.isBlank() -> "WhatsApp country code is required (e.g. 91)."
                            draft.whatsappPhone.length < 6 -> "WhatsApp phone number must contain at least 6 digits."
                            draft.whatsappMessage.length < 2 -> "Please enter a prefilled WhatsApp enquiry message."
                            else -> null
                        }
                        validationError = err
                        if (err == null) {
                            onSave(draft)
                        }
                    },
                    enabled = !isBusy,
                    loading = isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_save_social_btn")
                )

                OutlinedButton(
                    onClick = {
                        val defaults = SocialMediaConfig.defaultAnrivon()
                        instagramUsername = defaults.instagramUsername
                        instagramUrl = defaults.instagramUrl
                        instagramVerified = defaults.instagramVerified
                        twitterUsername = defaults.twitterUsername
                        twitterUrl = defaults.twitterUrl
                        twitterVerified = defaults.twitterVerified
                        linkedinUsername = defaults.linkedinUsername
                        linkedinUrl = defaults.linkedinUrl
                        linkedinVerified = defaults.linkedinVerified
                        youtubeUsername = defaults.youtubeUsername
                        youtubeUrl = defaults.youtubeUrl
                        youtubeVerified = defaults.youtubeVerified
                        facebookUsername = defaults.facebookUsername
                        facebookUrl = defaults.facebookUrl
                        facebookVerified = defaults.facebookVerified
                        whatsappCountryCode = defaults.whatsappCountryCode
                        whatsappPhone = defaults.whatsappPhone
                        whatsappUrl = defaults.whatsappUrl
                        whatsappMessage = defaults.whatsappMessage
                        whatsappVerified = defaults.whatsappVerified
                        validationError = null
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_reset_social_btn")
                ) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reset Form to ANRIVONTECHX Defaults")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(28.dp)) }
    }
}

@Composable
private fun SocialPlatformEditorCard(
    platformTitle: String,
    username: String,
    onUsernameChange: (String) -> Unit,
    url: String,
    onUrlChange: (String) -> Unit,
    verified: Boolean,
    onVerifiedChange: (Boolean) -> Unit,
    testTagPrefix: String,
    onTestUrl: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = platformTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                VerificationStatusChip(verified = verified)
            }

            OutlinedTextField(
                value = username,
                onValueChange = onUsernameChange,
                label = { Text("Username / Handle") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_username")
            )

            OutlinedTextField(
                value = url,
                onValueChange = onUrlChange,
                label = { Text("Profile HTTPS URL") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_url")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Verified Account",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Switch(
                        checked = verified,
                        onCheckedChange = onVerifiedChange,
                        modifier = Modifier.testTag("${testTagPrefix}_verified")
                    )
                }

                OutlinedButton(
                    onClick = onTestUrl,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Test")
                }
            }
        }
    }
}

@Composable
private fun VerificationStatusChip(verified: Boolean) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (verified) StatusEmeraldBg else StatusAmberBg
    ) {
        Text(
            text = if (verified) "VERIFIED" else "UNVERIFIED",
            style = MaterialTheme.typography.labelSmall,
            color = if (verified) StatusEmerald else StatusAmber,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
