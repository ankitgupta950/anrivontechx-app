package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.example.ui.components.BrandIdentityShowcaseSection
import com.example.ui.components.CompanyFooterSection
import com.example.ui.components.FeatureBulletRow
import com.example.ui.components.SaasGlassCard
import com.example.ui.components.SaasGlassPill
import com.example.ui.components.SaasGradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.TeamMembersSection
import com.example.ui.components.saasInteractive
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.SaasCyan
import com.example.ui.theme.SaasCyanLight
import com.example.ui.theme.SaasGradients
import com.example.ui.theme.SaasPurple
import com.example.ui.theme.SaasRoyalBlue
import com.example.ui.theme.StatusEmerald
import kotlinx.coroutines.delay

/**
 * Premium About Us page for ANRIVONTECHX showcasing the official startup identity,
 * Founder Profile (Ankit Gupta, Founder — initials-based avatar), Vision, Mission,
 * five Core Values, transparent engineering principles, and official company footer.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutUsSection(
    socialConfig: SocialMediaConfig,
    onRequestQuote: () -> Unit,
    onInquireStartup: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onFeedback: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var heroRevealed by remember { mutableStateOf(false) }
    var founderRevealed by remember { mutableStateOf(false) }
    var teamRevealed by remember { mutableStateOf(false) }
    var visionRevealed by remember { mutableStateOf(false) }
    var valuesRevealed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        heroRevealed = true
        delay(80L)
        founderRevealed = true
        delay(80L)
        teamRevealed = true
        delay(80L)
        visionRevealed = true
        delay(80L)
        valuesRevealed = true
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 640.dp

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("about_us_screen")
        ) {
            // 1. Luminous Startup Brand Identity Hero
            item {
                AnimatedVisibility(
                    visible = heroRevealed,
                    enter = fadeIn(tween(320)) + slideInVertically(
                        animationSpec = spring(
                            dampingRatio = 0.85f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { it / 12 }
                ) {
                    AboutBrandHeroCard(
                        onRequestQuote = onRequestQuote,
                        onInquireStartup = onInquireStartup,
                        onOpenExternalUrl = onOpenExternalUrl
                    )
                }
            }

            // 2. Premium Founder Profile Section (Ankit Gupta — Founder, Initials Avatar)
            item {
                AnimatedVisibility(
                    visible = founderRevealed,
                    enter = fadeIn(tween(340)) + slideInVertically(
                        animationSpec = spring(
                            dampingRatio = 0.85f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { it / 10 }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(
                            eyebrow = "Leadership",
                            title = "Meet the Founder",
                            subtitle = "Guiding ANRIVONTECHX with clarity, craftsmanship, and a commitment to making modern technology accessible."
                        )
                        FounderProfileCard(
                            isWide = isWide,
                            onConnectClick = onInquireStartup
                        )
                    }
                }
            }

            // 2.2 Official Team Members Section (Arvind Kumar Verma — Frontend Developer)
            item {
                AnimatedVisibility(
                    visible = teamRevealed,
                    enter = fadeIn(tween(350)) + slideInVertically(
                        animationSpec = spring(
                            dampingRatio = 0.85f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { it / 10 }
                ) {
                    TeamMembersSection(isWide = isWide)
                }
            }

            // 2.5 Futuristic AR Monogram Brand Identity Kit (All 5 Deliverables + High-Res PNG Export)
            item {
                BrandIdentityShowcaseSection(onFeedback = onFeedback)
            }

            // 3. Vision & Mission Cards (Side-by-side on tablet/desktop, stacked on mobile)
            item {
                AnimatedVisibility(
                    visible = visionRevealed,
                    enter = fadeIn(tween(360)) + slideInVertically(
                        animationSpec = spring(
                            dampingRatio = 0.85f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { it / 10 }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(
                            eyebrow = "Purpose & Direction",
                            title = "Our Vision & Mission",
                            subtitle = "Why we build and the impact we strive to deliver for every business and individual."
                        )
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                VisionMissionCard(
                                    eyebrow = "OUR VISION",
                                    title = "Empowering Every Business",
                                    body = CompanyStaticContent.COMPANY_VISION,
                                    icon = Icons.Filled.Visibility,
                                    accentBrush = Brush.horizontalGradient(listOf(SaasRoyalBlue, SaasCyan)),
                                    iconBrush = Brush.linearGradient(listOf(SaasRoyalBlue, SaasCyan)),
                                    testTagName = "about_vision_card",
                                    modifier = Modifier.weight(1f)
                                )
                                VisionMissionCard(
                                    eyebrow = "OUR MISSION",
                                    title = "Smart, Impactful Solutions",
                                    body = CompanyStaticContent.COMPANY_MISSION,
                                    icon = Icons.Filled.RocketLaunch,
                                    accentBrush = Brush.horizontalGradient(listOf(SaasPurple, SaasRoyalBlue)),
                                    iconBrush = Brush.linearGradient(listOf(SaasPurple, SaasRoyalBlue)),
                                    testTagName = "about_mission_card",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                VisionMissionCard(
                                    eyebrow = "OUR VISION",
                                    title = "Empowering Every Business",
                                    body = CompanyStaticContent.COMPANY_VISION,
                                    icon = Icons.Filled.Visibility,
                                    accentBrush = Brush.horizontalGradient(listOf(SaasRoyalBlue, SaasCyan)),
                                    iconBrush = Brush.linearGradient(listOf(SaasRoyalBlue, SaasCyan)),
                                    testTagName = "about_vision_card",
                                    modifier = Modifier.fillMaxWidth()
                                )
                                VisionMissionCard(
                                    eyebrow = "OUR MISSION",
                                    title = "Smart, Impactful Solutions",
                                    body = CompanyStaticContent.COMPANY_MISSION,
                                    icon = Icons.Filled.RocketLaunch,
                                    accentBrush = Brush.horizontalGradient(listOf(SaasPurple, SaasRoyalBlue)),
                                    iconBrush = Brush.linearGradient(listOf(SaasPurple, SaasRoyalBlue)),
                                    testTagName = "about_mission_card",
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // 4. Five Core Values Grid
            item {
                AnimatedVisibility(
                    visible = valuesRevealed,
                    enter = fadeIn(tween(380)) + slideInVertically(
                        animationSpec = spring(
                            dampingRatio = 0.85f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ) { it / 10 }
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeader(
                            eyebrow = "Brand Principles",
                            title = "Our Core Values",
                            subtitle = "The five pillars that guide every website, AI solution, and client collaboration."
                        )
                        val columns = if (isWide) 2 else 1
                        CompanyStaticContent.coreValues.chunked(columns).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                rowItems.forEach { valueItem ->
                                    CoreValueCard(
                                        item = valueItem,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (columns == 2 && rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // 5. Trust Through Transparency & Security Pillars (Preserved Existing Content)
            item {
                SectionHeader(
                    eyebrow = "Trust Through Transparency",
                    title = "How We Build & Protect Your Project",
                    subtitle = "Zero inflated claims. Clear INR estimates, verified security rules, and direct accountability."
                )
            }

            items(CompanyStaticContent.securityPillars, key = { it.title }) { pillar ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = SaasRoyalBlue,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = pillar.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = pillar.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 6. Transparent Engagement Process (Preserved Existing Content)
            item {
                SaasGlassCard(
                    cornerRadius = 18.dp,
                    contentPadding = PaddingValues(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Our Transparent Engagement Process",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FeatureBulletRow("Indicative starting prices in Indian Rupees (₹)")
                    FeatureBulletRow("Written custom quotation confirmed before kickoff")
                    FeatureBulletRow("Clear upfront disclosure of domain, hosting, maintenance & AI API costs")
                    FeatureBulletRow("Direct engineering communication & milestone tracking in Client Portal")
                }
            }

            // 7. Premium Company Footer
            item {
                CompanyFooterSection(
                    socialConfig = socialConfig,
                    onLaunchUrl = onOpenExternalUrl
                )
            }

            item { Spacer(modifier = Modifier.height(84.dp)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutBrandHeroCard(
    onRequestQuote: () -> Unit,
    onInquireStartup: () -> Unit,
    onOpenExternalUrl: (String) -> Unit
) {
    val focusAreas = listOf(
        "Website Development",
        "AI-Powered Solutions",
        "Intelligent Automation",
        "Creative Digital Tech"
    )
    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(SaasGradients.heroCard)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SaasCyan.copy(alpha = 0.36f), Color.Transparent),
                        center = Offset(size.width * 0.90f, size.height * 0.14f),
                        radius = size.maxDimension * 0.50f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SaasPurple.copy(alpha = 0.48f), Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.92f),
                        radius = size.maxDimension * 0.45f
                    )
                )
            }
            .testTag("about_hero_card")
    ) {
        Column(modifier = Modifier.padding(24.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.20f))
                        .padding(2.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ar_app_icon_clean),
                        contentDescription = stringResource(R.string.cd_brand_logo),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    SaasGlassPill(text = CompanyStaticContent.COMPANY_TAGLINE.uppercase())
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = CompanyStaticContent.COMPANY_DISPLAY_NAME,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = DisplayFontFamily,
                            letterSpacing = 0.8.sp
                        ),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Transforming Ideas Into Powerful Digital Experiences",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = DisplayFontFamily,
                    lineHeight = 30.sp
                ),
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = CompanyStaticContent.ABOUT_COMPANY_SUMMARY,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = Color.White.copy(alpha = 0.92f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                focusAreas.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
            Spacer(modifier = Modifier.height(14.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(
                            onClickLabel = "Email ${CompanyStaticContent.OFFICIAL_EMAIL}",
                            onClick = { onOpenExternalUrl(CompanyStaticContent.OFFICIAL_EMAIL_MAILTO) }
                        )
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 4.dp)
                        .testTag("about_email_link")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MailOutline,
                        contentDescription = "Email AnrivonTechX",
                        tint = SaasCyanLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = CompanyStaticContent.OFFICIAL_EMAIL,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(
                            onClickLabel = "Open AnrivonTechX website",
                            onClick = { onOpenExternalUrl(CompanyStaticContent.OFFICIAL_WEBSITE) }
                        )
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Language,
                        contentDescription = "Open website",
                        tint = SaasCyanLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = CompanyStaticContent.OFFICIAL_WEBSITE,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SaasGradientButton(
                    text = "Get INR Quote",
                    icon = Icons.Filled.RequestQuote,
                    onClick = onRequestQuote,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("about_get_quote_btn")
                )
                OutlinedButton(
                    onClick = onInquireStartup,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("about_contact_btn")
                ) {
                    Text(
                        text = "Contact Us",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Executive Founder Profile Card for Ankit Gupta (Founder).
 * Strictly uses a bespoke initials-based monogram avatar ("AG") with zero fabricated photos,
 * awards, or additional team member names.
 */
@Composable
private fun FounderProfileCard(
    isWide: Boolean,
    onConnectClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "founderRingGlow")
    val ringAlpha by infiniteTransition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.58f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "founderRingAlpha"
    )

    SaasGlassCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("founder_profile_card")
    ) {
        // Signature Royal Blue -> Purple -> Cyan crown stripe
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .background(SaasGradients.brandTri)
        )

        Column(modifier = Modifier.padding(22.dp)) {
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    FounderInitialsAvatar(ringAlpha = ringAlpha)
                    FounderIdentityDetails(
                        onConnectClick = onConnectClick,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        FounderInitialsAvatar(ringAlpha = ringAlpha)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "FOUNDER PROFILE",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = CompanyStaticContent.FOUNDER_NAME,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = DisplayFontFamily,
                                    letterSpacing = (-0.3).sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            FounderDesignationPill()
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    FounderStatementBlock(onConnectClick = onConnectClick)
                }
            }
        }
    }
}

@Composable
private fun FounderInitialsAvatar(ringAlpha: Float) {
    val avatarGradient = Brush.linearGradient(
        colors = listOf(SaasRoyalBlue, SaasPurple),
        start = Offset.Zero,
        end = Offset(220f, 220f)
    )
    val haloGradient = Brush.sweepGradient(
        colors = listOf(
            SaasRoyalBlue.copy(alpha = ringAlpha),
            SaasPurple.copy(alpha = ringAlpha + 0.18f),
            SaasCyan.copy(alpha = ringAlpha),
            SaasRoyalBlue.copy(alpha = ringAlpha)
        )
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(86.dp)
            .clip(CircleShape)
            .background(haloGradient)
            .padding(3.dp)
            .semantics {
                contentDescription = "${CompanyStaticContent.FOUNDER_NAME}, ${CompanyStaticContent.FOUNDER_DESIGNATION} initials avatar"
            }
            .testTag("founder_initials_avatar")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .padding(3.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(avatarGradient)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                                center = Offset(size.width * 0.28f, size.height * 0.22f),
                                radius = size.minDimension * 0.6f
                            )
                        )
                    }
            ) {
                Text(
                    text = CompanyStaticContent.FOUNDER_INITIALS,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = DisplayFontFamily,
                        letterSpacing = 1.5.sp
                    ),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun FounderDesignationPill() {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(SaasGradients.primaryButton)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = "${CompanyStaticContent.FOUNDER_DESIGNATION} · ${CompanyStaticContent.COMPANY_NAME}",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp),
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FounderIdentityDetails(
    onConnectClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "FOUNDER PROFILE",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
            color = MaterialTheme.colorScheme.tertiary,
            fontWeight = FontWeight.Bold
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = CompanyStaticContent.FOUNDER_NAME,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = DisplayFontFamily,
                    letterSpacing = (-0.3).sp
                ),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            FounderDesignationPill()
        }
        Spacer(modifier = Modifier.height(2.dp))
        FounderStatementBlock(onConnectClick = onConnectClick)
    }
}

@Composable
private fun FounderStatementBlock(onConnectClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(64.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(SaasGradients.primaryButton)
            )
            Text(
                text = "Building reliable, scalable, and affordable digital solutions that make modern web development, AI, and intelligent automation simpler and more accessible for every business.",
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = SaasPurple,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Web · AI · Automation",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
            OutlinedButton(
                onClick = onConnectClick,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, SaasRoyalBlue.copy(alpha = 0.45f)),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("founder_connect_btn")
            ) {
                Text(
                    text = "Discuss Your Idea",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun VisionMissionCard(
    eyebrow: String,
    title: String,
    body: String,
    icon: ImageVector,
    accentBrush: Brush,
    iconBrush: Brush,
    testTagName: String,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    SaasGlassCard(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .saasInteractive(interactionSource, hoverScale = 1.015f, pressScale = 0.99f)
            .testTag(testTagName)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(accentBrush)
        )
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBrush)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column {
                    Text(
                        text = eyebrow,
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CoreValueCard(
    item: CompanyStaticContent.CoreValueItem,
    modifier: Modifier = Modifier
) {
    val (icon, badgeBrush) = when (item.id) {
        "val_innovation" -> Icons.Filled.Lightbulb to Brush.linearGradient(listOf(SaasRoyalBlue, SaasCyan))
        "val_quality" -> Icons.Filled.WorkspacePremium to Brush.linearGradient(listOf(SaasPurple, SaasRoyalBlue))
        "val_transparency" -> Icons.Filled.VerifiedUser to Brush.linearGradient(listOf(SaasRoyalBlue, SaasPurple))
        "val_customer_satisfaction" -> Icons.Filled.Favorite to Brush.linearGradient(listOf(SaasPurple, SaasCyan))
        else -> Icons.Filled.Shield to Brush.linearGradient(listOf(StatusEmerald, SaasRoyalBlue))
    }
    val interactionSource = remember { MutableInteractionSource() }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp),
        modifier = modifier
            .saasInteractive(interactionSource, hoverScale = 1.015f, pressScale = 0.99f)
            .testTag("core_value_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(badgeBrush)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = item.title,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = DisplayFontFamily),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.description,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
