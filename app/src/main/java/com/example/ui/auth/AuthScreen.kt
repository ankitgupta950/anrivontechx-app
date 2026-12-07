package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.SaasCyan
import com.example.ui.theme.SaasCyanGlow
import com.example.ui.theme.SaasCyanLight
import com.example.ui.theme.SaasGradients
import com.example.ui.theme.SaasIndigo
import com.example.ui.theme.SaasMagenta
import com.example.ui.theme.SaasPink
import com.example.ui.theme.SaasPurple
import com.example.ui.theme.SaasRoyalBlue
import kotlinx.coroutines.delay

private val AuthObsidianTop = Color(0xFF070620)
private val AuthObsidianMid = Color(0xFF140D42)
private val AuthObsidianBottom = Color(0xFF1E093E)
private val GoogleButtonSurface = Color(0xFFF5F3FF)
private val GoogleButtonLabel = Color(0xFF130F3A)
private val GoogleButtonBorder = Color(0xFFC4B5FD)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var authUiState by remember { mutableStateOf<GoogleAuthUiState>(GoogleAuthUiState.CheckingSession) }
    var contentRevealed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        contentRevealed = true
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                authUiState = GoogleAuthUiState.Idle
                onAuthSuccess()
            },
            onUnauthenticated = {
                authUiState = GoogleAuthUiState.Idle
            },
            scope = scope
        )
    }

    val triggerGoogleSignIn: () -> Unit = {
        authUiState = GoogleAuthUiState.Loading
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                authUiState = GoogleAuthUiState.Idle
                onAuthSuccess()
            },
            onAuthError = { msg ->
                authUiState = GoogleAuthUiState.Error(msg)
            },
            scope = scope,
            onAuthCancelled = {
                authUiState = GoogleAuthUiState.Cancelled
            }
        )
    }

    val handleMobileOtpVerified: (com.example.data.OtpVerifyResponse, String) -> Unit = { verifyResult, fullName ->
        authUiState = GoogleAuthUiState.Loading
        signInWithMobileOtpCustomToken(
            context = context,
            verifyResult = verifyResult,
            optionalFullName = fullName,
            onAuthSuccess = {
                authUiState = GoogleAuthUiState.Idle
                onAuthSuccess()
            },
            onAuthError = { msg ->
                authUiState = GoogleAuthUiState.Error(msg)
            },
            scope = scope,
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(AuthObsidianTop, AuthObsidianMid, AuthObsidianBottom)
                )
            )
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SaasIndigo.copy(alpha = 0.50f), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.10f),
                        radius = size.maxDimension * 0.50f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SaasMagenta.copy(alpha = 0.38f), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.22f),
                        radius = size.maxDimension * 0.45f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SaasPink.copy(alpha = 0.30f), Color.Transparent),
                        center = Offset(size.width * 0.16f, size.height * 0.78f),
                        radius = size.maxDimension * 0.44f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SaasCyan.copy(alpha = 0.32f), Color.Transparent),
                        center = Offset(size.width * 0.82f, size.height * 0.86f),
                        radius = size.maxDimension * 0.48f
                    )
                )
            }
            .testTag("firebase_auth_screen")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            val isWide = maxWidth >= 820.dp

            AnimatedVisibility(
                visible = contentRevealed,
                enter = fadeIn(tween(340)) + slideInVertically(
                    animationSpec = spring(
                        dampingRatio = 0.85f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) { it / 14 }
            ) {
                if (isWide) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 1040.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(40.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AuthBrandStoryColumn(
                            centered = false,
                            modifier = Modifier.weight(1.1f)
                        )
                        AuthSignInCard(
                            authUiState = authUiState,
                            onSignInClick = triggerGoogleSignIn,
                            onMobileOtpVerified = handleMobileOtpVerified,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 500.dp)
                            .fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Spacer(modifier = Modifier.height(8.dp))
                        AuthBrandStoryColumn(centered = true)
                        Spacer(modifier = Modifier.height(26.dp))
                        AuthSignInCard(
                            authUiState = authUiState,
                            onSignInClick = triggerGoogleSignIn,
                            onMobileOtpVerified = handleMobileOtpVerified
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AuthMiniCard(
                                icon = Icons.Outlined.Language,
                                title = "Websites & Web Apps",
                                subtitle = "Business, Portfolio, E-commerce & Custom INR quotes",
                                modifier = Modifier.weight(1f)
                            )
                            AuthMiniCard(
                                icon = Icons.Outlined.AutoAwesome,
                                title = "AI Chatbots & Automation",
                                subtitle = "Sales & support AI grounded in your live catalog",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(
                                        onClickLabel = "Email ${com.example.data.CompanyStaticContent.OFFICIAL_EMAIL}",
                                        onClick = {
                                            com.example.ui.components.openExternalSocialUrl(
                                                context = context,
                                                url = com.example.data.CompanyStaticContent.OFFICIAL_EMAIL_MAILTO,
                                                onError = {}
                                            )
                                        }
                                    )
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 4.dp)
                                    .testTag("auth_email_link")
                            ) {
                                Text(
                                    text = com.example.data.CompanyStaticContent.OFFICIAL_EMAIL,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.80f),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.45f)
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(
                                        onClickLabel = "Open anrivontechx.com",
                                        onClick = {
                                            com.example.ui.components.openExternalSocialUrl(
                                                context = context,
                                                url = com.example.data.CompanyStaticContent.OFFICIAL_WEBSITE,
                                                onError = {}
                                            )
                                        }
                                    )
                                    .heightIn(min = 48.dp)
                                    .padding(horizontal = 4.dp)
                            ) {
                                Text(
                                    text = "anrivontechx.com",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.62f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable interactive Google Sign-In button backed by Jetpack Credential Manager
 * (`GetSignInWithGoogleOption`) with the official 4-color Google "G" emblem.
 */
@Composable
fun GoogleSignInButton(
    isLoading: Boolean,
    isCheckingSession: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val busy = isLoading || isCheckingSession
    val label = when {
        isCheckingSession -> stringResource(R.string.auth_checking_session)
        isLoading -> stringResource(R.string.auth_signing_in)
        else -> stringResource(R.string.sign_in_google)
    }

    Button(
        onClick = onClick,
        enabled = !busy,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = GoogleButtonSurface,
            contentColor = GoogleButtonLabel,
            disabledContainerColor = GoogleButtonSurface.copy(alpha = 0.78f),
            disabledContentColor = GoogleButtonLabel.copy(alpha = 0.72f)
        ),
        border = BorderStroke(1.dp, GoogleButtonBorder),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 3.dp,
            pressedElevation = 1.dp,
            disabledElevation = 0.dp
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .testTag("google_sign_in_button")
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = SaasRoyalBlue,
                strokeWidth = 2.4.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
        } else {
            Image(
                painter = painterResource(id = R.drawable.ic_google_g_logo),
                contentDescription = stringResource(R.string.cd_google_logo),
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.15.sp
            ),
            color = GoogleButtonLabel
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AuthBrandStoryColumn(
    centered: Boolean,
    modifier: Modifier = Modifier
) {
    val alignment = if (centered) Alignment.CenterHorizontally else Alignment.Start
    val textAlign = if (centered) TextAlign.Center else TextAlign.Start

    Column(
        modifier = modifier,
        horizontalAlignment = alignment
    ) {
        // Futuristic AR Monogram Emblem with electric-blue/cyan glowing frame
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(SaasGradients.brandTri)
                .padding(2.5.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_ar_app_icon_clean),
                contentDescription = stringResource(R.string.cd_brand_logo),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(21.5.dp))
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.White.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, SaasCyan.copy(alpha = 0.45f))
        ) {
            Text(
                text = "WEB DEVELOPMENT & AI AGENCY • INDIA",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                color = SaasCyanLight,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(R.string.brand_wordmark),
            style = MaterialTheme.typography.displaySmall.copy(
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = Color.White,
            textAlign = textAlign
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.brand_tagline),
            style = MaterialTheme.typography.titleMedium.copy(letterSpacing = 1.2.sp),
            color = SaasCyanLight,
            textAlign = textAlign
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "A newly established Indian digital startup crafting modern websites, e-commerce stores, custom web apps, and AI chatbots — with transparent INR (₹) quotations.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.82f),
            textAlign = textAlign
        )

        Spacer(modifier = Modifier.height(18.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(
                8.dp,
                if (centered) Alignment.CenterHorizontally else Alignment.Start
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            listOf(
                "Business Websites",
                "E-commerce",
                "Custom Web Apps",
                "AI Chatbots",
                "AI Automation",
                "INR Quotations"
            ).forEach { label ->
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.94f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthSignInCard(
    authUiState: GoogleAuthUiState,
    onSignInClick: () -> Unit,
    onMobileOtpVerified: (com.example.data.OtpVerifyResponse, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isCheckingSession = authUiState is GoogleAuthUiState.CheckingSession
    val isLoading = authUiState is GoogleAuthUiState.Loading
    val errorMessage = (authUiState as? GoogleAuthUiState.Error)?.message
    val isCancelled = authUiState is GoogleAuthUiState.Cancelled

    val cardShape = RoundedCornerShape(26.dp)
    Surface(
        shape = cardShape,
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    SaasCyanGlow.copy(alpha = 0.55f),
                    SaasPurple.copy(alpha = 0.48f),
                    SaasPink.copy(alpha = 0.55f)
                )
            )
        ),
        shadowElevation = 18.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f),
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                    )
                )
            )
            .testTag("auth_sign_in_card")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Signature Cyan -> Royal Blue -> Electric Purple -> Magenta top glow bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .background(SaasGradients.brandTri)
            )
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(SaasGradients.primaryButton)
                        .padding(horizontal = 13.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.auth_provider_badge),
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(R.string.auth_welcome_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.auth_welcome_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                // 1. Indian (+91) Mobile Number OTP Registration & Login
                MobileOtpAuthSection(
                    onVerifiedSuccess = onMobileOtpVerified,
                    isExternalAuthBusy = isLoading || isCheckingSession,
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Divider between Mobile OTP (+91) and Google Sign-In
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Text(
                        text = stringResource(R.string.auth_or_divider),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 2. Interactive Google Sign-In (Credential Manager — always 1-tap visible)
                GoogleSignInButton(
                    isLoading = isLoading,
                    isCheckingSession = isCheckingSession,
                    onClick = onSignInClick
                )

                // Subtle cancelled feedback
                AnimatedVisibility(
                    visible = isCancelled,
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(150))
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .testTag("auth_cancelled_banner")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = null,
                                tint = SaasRoyalBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.auth_cancelled_notice),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                // Explicit error banner with one-tap Retry
                AnimatedVisibility(
                    visible = errorMessage != null,
                    enter = fadeIn(tween(220)),
                    exit = fadeOut(tween(150))
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp)
                            .testTag("auth_error_banner")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = onSignInClick,
                                    modifier = Modifier.testTag("auth_retry_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.auth_retry),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AuthTrustBadge(Icons.Filled.Lock, "Zero-Trust RBAC")
                    AuthTrustBadge(Icons.Filled.CloudDone, "Cloud Firestore")
                    AuthTrustBadge(Icons.Filled.CurrencyRupee, "Transparent INR")
                }
            }
        }
    }
}

@Composable
private fun AuthTrustBadge(icon: ImageVector, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = SaasCyanGlow,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AuthMiniCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White.copy(alpha = 0.09f),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(listOf(SaasCyanGlow.copy(alpha = 0.42f), SaasPink.copy(alpha = 0.38f)))
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(SaasGradients.pinkMagenta)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.80f)
            )
        }
    }
}
