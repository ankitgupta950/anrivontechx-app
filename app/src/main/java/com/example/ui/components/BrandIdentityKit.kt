package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.BrandAssetExporter
import com.example.data.BrandAssetVariant
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SaasCyan
import com.example.ui.theme.SaasCyanLight
import com.example.ui.theme.SaasRoyalBlue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val BrandObsidian = Color(0xFF040A18)
private val BrandMidnight = Color(0xFF020617)
private val BrandNeonCyan = Color(0xFF00F0FF)
private val BrandElectricBlue = Color(0xFF2563EB)
private val BrandMetallicWhite = Color(0xFFF8FAFC)

/**
 * Futuristic dark-navy mobile app splash screen featuring the glowing AR monogram,
 * AnrivonTechX metallic wordmark, and "Innovate • Build • Grow" tagline.
 */
@Composable
fun AnrivonSplashScreen(
    onFinished: () -> Unit,
    isPreviewMode: Boolean = false,
    onExportSplash: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var revealed by remember { mutableStateOf(false) }
    var progressTarget by remember { mutableStateOf(0f) }

    val scale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.90f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "splashEmblemScale"
    )
    val progress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
        label = "splashProgress"
    )
    val infiniteTransition = rememberInfiniteTransition(label = "splashAura")
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.24f,
        targetValue = 0.52f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splashGlowPulse"
    )

    LaunchedEffect(isPreviewMode) {
        revealed = true
        progressTarget = 1f
        if (!isPreviewMode) {
            delay(1650L)
            onFinished()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(BrandObsidian, BrandMidnight)
                )
            )
            .clickable(enabled = !isPreviewMode) { onFinished() }
            .testTag("anrivon_splash_screen")
    ) {
        // Full-bleed vertical AR orbital emblem splash canvas
        Image(
            painter = painterResource(id = R.drawable.img_ar_splash_bg_1796495858600),
            contentDescription = "AnrivonTechX futuristic AR monogram splash screen",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
        )

        // Subtle ambient neon blue radial halo over emblem center
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                BrandNeonCyan.copy(alpha = glowPulse * 0.32f),
                                BrandElectricBlue.copy(alpha = glowPulse * 0.22f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.36f),
                            radius = size.minDimension * 0.55f
                        )
                    )
                }
        )

        // Dark bottom vignette for razor-sharp typography legibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.45f)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, BrandMidnight.copy(alpha = 0.94f), BrandMidnight)
                    )
                )
        )

        if (isPreviewMode) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = BrandObsidian.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, BrandNeonCyan.copy(alpha = 0.45f))
                ) {
                    Text(
                        text = "SPLASH PREVIEW · 9:16",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                        color = BrandNeonCyan,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                IconButton(
                    onClick = onFinished,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(BrandObsidian.copy(alpha = 0.85f))
                        .testTag("splash_preview_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close splash preview",
                        tint = Color.White
                    )
                }
            }
        }

        // Brand Wordmark + Tagline + Luminous Loading Track
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 44.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = revealed,
                enter = fadeIn(tween(520)) + slideInVertically(tween(520)) { it / 3 }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "AnrivonTechX",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = DisplayFontFamily,
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = BrandMetallicWhite,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "INNOVATE  •  BUILD  •  GROW",
                        style = MaterialTheme.typography.labelLarge.copy(
                            letterSpacing = 3.2.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = BrandNeonCyan,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Sleek Neon Progress Sweep Bar
            Box(
                modifier = Modifier
                    .width(168.dp)
                    .height(3.5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(BrandElectricBlue, BrandNeonCyan, BrandMetallicWhite)
                            )
                        )
                )
            }

            if (isPreviewMode && onExportSplash != null) {
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onExportSplash,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandElectricBlue),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("splash_preview_export_btn")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export 1080×1920 Splash PNG", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

private enum class TransparencyBackdrop(val label: String) {
    CHECKER("Checker"),
    DARK("Dark Navy"),
    LIGHT("White")
}

/**
 * Complete AnrivonTechX AR Monogram Brand Identity Kit displaying all 5 required deliverables
 * with live transparency verification, full-screen splash preview, and real PNG export.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrandIdentityShowcaseSection(
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var exportingId by remember { mutableStateOf<String?>(null) }
    var showFullSplashPreview by remember { mutableStateOf(false) }
    var transparentBackdrop by remember { mutableStateOf(TransparencyBackdrop.CHECKER) }

    fun triggerExport(variant: BrandAssetVariant) {
        if (exportingId != null) return
        scope.launch {
            exportingId = variant.id
            val res = BrandAssetExporter.exportAndShare(context, variant)
            exportingId = null
            onFeedback(
                res.getOrElse { it.localizedMessage ?: "Unable to export ${variant.fileName}" }
            )
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("brand_identity_kit_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(
            eyebrow = "AR MONOGRAM BRAND SYSTEM",
            title = "AnrivonTechX Brand Identity Kit",
            subtitle = "Innovate • Build • Grow — All 5 futuristic brand deliverables ready to preview and export in high-resolution PNG."
        )

        // Official Color & Typography Spec Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = BrandObsidian),
            border = BorderStroke(1.dp, BrandNeonCyan.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "AnrivonTechX",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayFontFamily),
                            color = BrandMetallicWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "INNOVATE  •  BUILD  •  GROW",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 2.sp),
                            color = BrandNeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = BrandElectricBlue.copy(alpha = 0.24f),
                        border = BorderStroke(1.dp, BrandNeonCyan.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "AR ORBITAL",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrandMetallicWhite,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BrandColorSwatchChip("Obsidian", "#040A18", BrandObsidian)
                    BrandColorSwatchChip("Electric Blue", "#2563EB", BrandElectricBlue)
                    BrandColorSwatchChip("Neon Cyan", "#00F0FF", BrandNeonCyan)
                    BrandColorSwatchChip("Metallic White", "#F8FAFC", BrandMetallicWhite)
                }
            }
        }

        // 1. Main AR Monogram Logo (16:9)
        BrandDeliverableCard(
            variant = BrandAssetVariant.MAIN_LOGO,
            isExporting = exportingId == BrandAssetVariant.MAIN_LOGO.id,
            onExport = { triggerExport(BrandAssetVariant.MAIN_LOGO) }
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_ar_main_logo_1796495856439),
                contentDescription = "Main AR Monogram Logo for AnrivonTechX",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, BrandNeonCyan.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
            )
        }

        // 2. App Icon (AR Symbol Only — Squircle + Circle Adaptive Previews)
        BrandDeliverableCard(
            variant = BrandAssetVariant.APP_ICON,
            isExporting = exportingId == BrandAssetVariant.APP_ICON.id,
            onExport = { triggerExport(BrandAssetVariant.APP_ICON) }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(BrandObsidian)
                    .padding(vertical = 20.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ar_app_icon_clean),
                        contentDescription = "AnrivonTechX adaptive squircle app icon",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(1.5.dp, BrandNeonCyan.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Adaptive Squircle", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ar_app_icon_clean),
                        contentDescription = "AnrivonTechX circular launcher icon",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, BrandElectricBlue.copy(alpha = 0.7f), CircleShape)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Round Launcher", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                }
            }
        }

        // 3. Professional Mobile App Splash Screen (9:16 Card + Fullscreen Preview)
        BrandDeliverableCard(
            variant = BrandAssetVariant.SPLASH_SCREEN,
            isExporting = exportingId == BrandAssetVariant.SPLASH_SCREEN.id,
            onExport = { triggerExport(BrandAssetVariant.SPLASH_SCREEN) },
            extraAction = {
                OutlinedButton(
                    onClick = { showFullSplashPreview = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("brand_kit_preview_splash_btn")
                ) {
                    Icon(Icons.Filled.Fullscreen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Full Preview")
                }
            }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(BrandMidnight)
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(172.dp)
                        .aspectRatio(9f / 16f)
                        .clip(RoundedCornerShape(24.dp))
                        .border(2.dp, BrandNeonCyan.copy(alpha = 0.42f), RoundedCornerShape(24.dp))
                        .clickable { showFullSplashPreview = true }
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ar_splash_bg_1796495858600),
                        contentDescription = "Mobile app splash screen preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(listOf(Color.Transparent, BrandMidnight.copy(alpha = 0.96f)))
                            )
                            .padding(horizontal = 10.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "AnrivonTechX",
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = DisplayFontFamily),
                            color = BrandMetallicWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "INNOVATE • BUILD • GROW",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 1.2.sp),
                            color = BrandNeonCyan,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 4. Transparent-Background Logo (True Alpha Vector + Backdrop Switcher)
        BrandDeliverableCard(
            variant = BrandAssetVariant.TRANSPARENT_LOGO,
            isExporting = exportingId == BrandAssetVariant.TRANSPARENT_LOGO.id,
            onExport = { triggerExport(BrandAssetVariant.TRANSPARENT_LOGO) }
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TransparencyBackdrop.entries.forEach { mode ->
                        FilterChip(
                            selected = transparentBackdrop == mode,
                            onClick = { transparentBackdrop = mode },
                            label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                ) {
                    when (transparentBackdrop) {
                        TransparencyBackdrop.CHECKER -> CheckerboardCanvas(modifier = Modifier.fillMaxSize())
                        TransparencyBackdrop.DARK -> Box(modifier = Modifier.fillMaxSize().background(BrandObsidian))
                        TransparencyBackdrop.LIGHT -> Box(modifier = Modifier.fillMaxSize().background(Color.White))
                    }
                    Image(
                        painter = painterResource(id = R.drawable.ic_anrivon_ar_transparent),
                        contentDescription = "Transparent-background AnrivonTechX AR monogram vector logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(164.dp)
                    )
                }
            }
        }

        // 5. Social Media Profile Logo (1:1 Circular & Square Previews)
        BrandDeliverableCard(
            variant = BrandAssetVariant.SOCIAL_PROFILE,
            isExporting = exportingId == BrandAssetVariant.SOCIAL_PROFILE.id,
            onExport = { triggerExport(BrandAssetVariant.SOCIAL_PROFILE) }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(BrandObsidian)
                    .padding(vertical = 20.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ar_social_profile_1796495858302),
                        contentDescription = "Circular social media avatar logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .border(2.dp, BrandNeonCyan.copy(alpha = 0.65f), CircleShape)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("IG / X / WA Circle", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        painter = painterResource(id = R.drawable.img_ar_social_profile_1796495858302),
                        contentDescription = "Square LinkedIn and YouTube profile logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(1.5.dp, BrandElectricBlue.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("LinkedIn / YT Square", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                }
            }
        }
    }

    if (showFullSplashPreview) {
        Dialog(
            onDismissRequest = { showFullSplashPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            AnrivonSplashScreen(
                onFinished = { showFullSplashPreview = false },
                isPreviewMode = true,
                onExportSplash = { triggerExport(BrandAssetVariant.SPLASH_SCREEN) }
            )
        }
    }
}

@Composable
private fun BrandDeliverableCard(
    variant: BrandAssetVariant,
    isExporting: Boolean,
    onExport: () -> Unit,
    extraAction: (@Composable () -> Unit)? = null,
    previewContent: @Composable () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("brand_asset_card_${variant.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = variant.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = variant.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            previewContent()

            Text(
                text = variant.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onExport,
                    enabled = !isExporting,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SaasRoyalBlue),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("export_brand_${variant.id}_btn")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isExporting) "Rendering..." else "Export ${variant.dimensionsLabel}",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                if (extraAction != null) {
                    extraAction()
                }
            }
        }
    }
}

@Composable
private fun BrandColorSwatchChip(
    name: String,
    hex: String,
    swatchColor: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
            )
            Text(
                text = "$name $hex",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                color = Color.White.copy(alpha = 0.9f)
            )
        }
    }
}

@Composable
private fun CheckerboardCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val tile = 14.dp.toPx()
        val cols = (size.width / tile).toInt() + 1
        val rows = (size.height / tile).toInt() + 1
        val light = Color(0xFFCBD5E1)
        val dark = Color(0xFF94A3B8)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                drawRect(
                    color = if ((r + c) % 2 == 0) light else dark,
                    topLeft = Offset(c * tile, r * tile),
                    size = Size(tile, tile)
                )
            }
        }
    }
}
