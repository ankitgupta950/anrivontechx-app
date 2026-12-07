package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CompanyStaticContent
import com.example.data.SocialMediaConfig
import com.example.ui.theme.SaasCyan
import com.example.ui.theme.SaasCyanLight
import com.example.ui.theme.SaasGradients
import com.example.ui.theme.SaasPurple
import com.example.ui.theme.SaasRoyalBlue
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusEmeraldBg

// Brand-accurate social platform accents
private val InstagramStart = Color(0xFFE1306C)
private val InstagramEnd = Color(0xFFF77737)
private val TwitterBrand = Color(0xFF0F1419)
private val LinkedInBrand = Color(0xFF0A66C2)
private val YouTubeBrand = Color(0xFFFF0000)
private val FacebookBrand = Color(0xFF1877F2)
val WhatsAppBrand = Color(0xFF25D366)

data class SocialChannelItem(
    val id: String,
    val platformName: String,
    val shortBadge: String,
    val handleLabel: String,
    val launchUrl: String,
    val verified: Boolean,
    val accentColor: Color,
    val secondaryColor: Color = accentColor,
    val icon: ImageVector,
)

fun SocialMediaConfig.toChannelItems(): List<SocialChannelItem> = listOf(
    SocialChannelItem(
        id = "instagram",
        platformName = "Instagram",
        shortBadge = "IG",
        handleLabel = "@${instagramUsername.ifBlank { "anrivontechx" }}",
        launchUrl = instagramUrl,
        verified = instagramVerified,
        accentColor = InstagramStart,
        secondaryColor = InstagramEnd,
        icon = Icons.Filled.CameraAlt
    ),
    SocialChannelItem(
        id = "twitter",
        platformName = "X (Twitter)",
        shortBadge = "X",
        handleLabel = "@${twitterUsername.ifBlank { "anrivontechx" }}",
        launchUrl = twitterUrl,
        verified = twitterVerified,
        accentColor = TwitterBrand,
        icon = Icons.Filled.Tag
    ),
    SocialChannelItem(
        id = "linkedin",
        platformName = "LinkedIn",
        shortBadge = "in",
        handleLabel = "company/${linkedinUsername.ifBlank { "anrivontechx" }}",
        launchUrl = linkedinUrl,
        verified = linkedinVerified,
        accentColor = LinkedInBrand,
        icon = Icons.Filled.Work
    ),
    SocialChannelItem(
        id = "youtube",
        platformName = "YouTube",
        shortBadge = "YT",
        handleLabel = "@${youtubeUsername.ifBlank { "anrivontechx" }}",
        launchUrl = youtubeUrl,
        verified = youtubeVerified,
        accentColor = YouTubeBrand,
        icon = Icons.Filled.PlayArrow
    ),
    SocialChannelItem(
        id = "facebook",
        platformName = "Facebook",
        shortBadge = "f",
        handleLabel = "/${facebookUsername.ifBlank { "anrivontechx" }}",
        launchUrl = facebookUrl,
        verified = facebookVerified,
        accentColor = FacebookBrand,
        icon = Icons.Filled.Public
    ),
    SocialChannelItem(
        id = "whatsapp",
        platformName = "WhatsApp",
        shortBadge = "WA",
        handleLabel = "+${whatsappCountryCode.ifBlank { "91" }} ${whatsappPhone.ifBlank { "9532466506" }}",
        launchUrl = buildWhatsAppLaunchUrl(),
        verified = whatsappVerified,
        accentColor = WhatsAppBrand,
        icon = Icons.AutoMirrored.Filled.Chat
    ),
)

private val SAFE_MAILTO_REGEX = Regex(
    "^mailto:[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}(\\?.*)?$",
    RegexOption.IGNORE_CASE
)

fun isAllowedExternalLaunchUrl(url: String): Boolean {
    val trimmed = url.trim()
    return trimmed.startsWith("https://", ignoreCase = true) || SAFE_MAILTO_REGEX.matches(trimmed)
}

fun openExternalSocialUrl(
    context: Context,
    url: String,
    onError: (String) -> Unit
) {
    val trimmed = url.trim()
    if (SAFE_MAILTO_REGEX.matches(trimmed)) {
        try {
            val emailIntent = Intent(Intent.ACTION_SENDTO, Uri.parse(trimmed)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(emailIntent)
        } catch (_: Exception) {
            try {
                val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallbackIntent)
            } catch (_: Exception) {
                onError("No email application found on this device to compose mail to ${trimmed.removePrefix("mailto:")}")
            }
        }
        return
    }
    if (!trimmed.startsWith("https://", ignoreCase = true)) {
        onError("Link is not configured with a valid HTTPS or email URL.")
        return
    }
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        onError("No browser or app available to open $trimmed")
    }
}

@Composable
fun FloatingWhatsAppButton(
    socialConfig: SocialMediaConfig,
    onLaunchUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    FloatingActionButton(
        onClick = { onLaunchUrl(socialConfig.buildWhatsAppLaunchUrl()) },
        interactionSource = interactionSource,
        containerColor = WhatsAppBrand,
        contentColor = Color.White,
        shape = CircleShape,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
        modifier = modifier
            .size(56.dp)
            .saasInteractive(interactionSource, hoverScale = 1.06f, pressScale = 0.94f)
            .testTag("floating_whatsapp_fab")
            .semantics {
                contentDescription = "Chat with ANRIVONTECHX on WhatsApp"
            }
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Filled.Chat,
            contentDescription = "Chat on WhatsApp",
            modifier = Modifier.size(26.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CompanyFooterSection(
    socialConfig: SocialMediaConfig,
    onLaunchUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val channels = socialConfig.toChannelItems()
    val hasUnverified = channels.any { !it.verified }
    val shape = RoundedCornerShape(24.dp)

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, SaasPurple.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SaasGradients.footerCard)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SaasRoyalBlue.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.12f),
                        radius = size.maxDimension * 0.50f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SaasPurple.copy(alpha = 0.22f), Color.Transparent),
                        center = Offset(size.width * 0.08f, size.height * 0.88f),
                        radius = size.maxDimension * 0.45f
                    )
                )
            }
            .testTag("company_footer_section")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(SaasGradients.brandTri)
            )
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(SaasGradients.brandTri)
                            .padding(2.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_ar_app_icon_clean),
                            contentDescription = stringResource(R.string.cd_brand_logo),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.brand_wordmark),
                            style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 0.6.sp),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Innovate • Build • Grow · Web & AI",
                            style = MaterialTheme.typography.bodySmall,
                            color = SaasCyanLight
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Transforming ideas into powerful digital experiences through modern website development, AI-powered solutions, and intelligent automation.",
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                    color = Color.White.copy(alpha = 0.84f)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Authentic Founder attribution & Core Values summary strip (zero fabricated claims)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, SaasCyanLight.copy(alpha = 0.32f))
                    ) {
                        Text(
                            text = "${CompanyStaticContent.FOUNDER_DESIGNATION}: ${CompanyStaticContent.FOUNDER_NAME}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                    ) {
                        Text(
                            text = "Innovation · Quality · Transparency · Reliability",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.88f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "CONNECT WITH ANRIVONTECHX",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                    color = Color.White.copy(alpha = 0.72f)
                )
                Spacer(modifier = Modifier.height(10.dp))

                // All 6 clickable social media icons in responsive FlowRow
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    channels.forEach { ch ->
                        FooterSocialIconPill(
                            channel = ch,
                            onClick = { onLaunchUrl(ch.launchUrl) }
                        )
                    }
                }

                if (hasUnverified) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = SaasCyanLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Links without a Verified checkmark are unverified handles pending admin confirmation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                Spacer(modifier = Modifier.height(12.dp))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(
                                    onClickLabel = "Email ${CompanyStaticContent.OFFICIAL_EMAIL}",
                                    onClick = { onLaunchUrl(CompanyStaticContent.OFFICIAL_EMAIL_MAILTO) }
                                )
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 4.dp)
                                .testTag("footer_email_link")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MailOutline,
                                contentDescription = "Email AnrivonTechX",
                                tint = SaasCyanLight,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = CompanyStaticContent.OFFICIAL_EMAIL,
                                style = MaterialTheme.typography.labelSmall,
                                color = SaasCyanLight,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.5f)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(
                                    onClickLabel = "Open anrivontechx.com",
                                    onClick = { onLaunchUrl(CompanyStaticContent.OFFICIAL_WEBSITE) }
                                )
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 4.dp)
                        ) {
                            Text(
                                text = "anrivontechx.com",
                                style = MaterialTheme.typography.labelSmall,
                                color = SaasCyanLight
                            )
                        }
                    }
                    Text(
                        text = "© 2026 ${CompanyStaticContent.COMPANY_NAME}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
        }
    }
}

@Composable
private fun FooterSocialIconPill(
    channel: SocialChannelItem,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.1f),
        border = BorderStroke(
            1.dp,
            if (channel.verified) SaasCyanLight.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.18f)
        ),
        modifier = Modifier
            .saasInteractive(interactionSource, hoverScale = 1.04f, pressScale = 0.96f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = Color.White),
                onClick = onClick
            )
            .testTag("footer_social_${channel.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(channel.accentColor, channel.secondaryColor)
                        )
                    )
            ) {
                Icon(
                    imageVector = channel.icon,
                    contentDescription = "Open ${channel.platformName}",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = channel.platformName.substringBefore(" "),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            if (channel.verified) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Filled.Verified,
                    contentDescription = "Verified account",
                    tint = SaasCyanLight,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
fun ContactSocialMediaSection(
    socialConfig: SocialMediaConfig,
    onLaunchUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val channels = socialConfig.toChannelItems()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeader(
            eyebrow = "Social & Messaging Channels",
            title = "Connect Externally",
            subtitle = "Tap any channel to open in your browser or messaging app. Only verified accounts display a confirmed badge."
        )

        channels.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { channel ->
                    ContactSocialCard(
                        channel = channel,
                        onClick = { onLaunchUrl(channel.launchUrl) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ContactSocialCard(
    channel: SocialChannelItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val borderColor by animateColorAsState(
        targetValue = if (isHovered) SaasRoyalBlue.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant,
        label = "socialCardBorder"
    )

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isHovered) 5.dp else 1.5.dp),
        modifier = modifier
            .saasInteractive(interactionSource)
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = SaasRoyalBlue),
                onClick = onClick
            )
            .testTag("contact_social_${channel.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(channel.accentColor, channel.secondaryColor)
                            )
                        )
                ) {
                    Icon(
                        imageVector = channel.icon,
                        contentDescription = channel.platformName,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open externally",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = channel.platformName,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = channel.handleLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (channel.verified) StatusEmeraldBg else StatusAmberBg
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    if (channel.verified) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            tint = StatusEmerald,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = if (channel.verified) "Verified" else "Unverified",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (channel.verified) StatusEmerald else StatusAmber,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
