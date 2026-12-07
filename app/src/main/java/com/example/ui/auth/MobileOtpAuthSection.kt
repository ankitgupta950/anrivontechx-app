package com.example.ui.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GatewayDiagnosticReport
import com.example.data.IndianMobileValidator
import com.example.data.MobileOtpAuthClient
import com.example.data.OtpAuthException
import com.example.data.OtpSendResponse
import com.example.data.OtpSessionPreferences
import com.example.data.OtpVerifyResponse
import com.example.data.WhatsAppCloudApiClient
import com.example.ui.theme.SaasCyan
import com.example.ui.theme.SaasCyanGlow
import com.example.ui.theme.SaasGradients
import com.example.ui.theme.SaasIndigo
import com.example.ui.theme.SaasMagenta
import com.example.ui.theme.SaasPink
import com.example.ui.theme.SaasPurple
import com.example.ui.theme.SaasRoyalBlue
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class MobileOtpStep {
    PHONE_ENTRY,
    OTP_VERIFICATION
}

/**
 * Production Indian (+91) Mobile Number OTP Registration & Login UI.
 *
 * Features:
 * - Strict 10-digit Indian mobile number validation (`+91`, starts with 6–9)
 * - Real 6-digit SMS OTP dispatch & verification through the secure HTTPS backend gateway
 * - Zero demo OTPs or fake authentication
 * - Live 60-second resend countdown timer, Resend OTP button, and Edit Number flow
 * - Remaining verification attempt feedback, expiry handling, and rate-limit error messages
 */
@Composable
fun MobileOtpAuthSection(
    onVerifiedSuccess: (verifyResult: OtpVerifyResponse, optionalFullName: String) -> Unit,
    isExternalAuthBusy: Boolean = false,
    initialGatewayUrlOverride: String = "",
    onSendOtpRequest: suspend (gatewayUrl: String, phoneNumber: String) -> Result<OtpSendResponse> =
        { url, phone -> MobileOtpAuthClient.sendOtp(url, phone) },
    onVerifyOtpRequest: suspend (gatewayUrl: String, challengeId: String, phoneNumber: String, otp: String) -> Result<OtpVerifyResponse> =
        { url, challengeId, phone, otp -> MobileOtpAuthClient.verifyOtp(url, challengeId, phone, otp) },
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by rememberSaveable { mutableStateOf(MobileOtpStep.PHONE_ENTRY) }
    var phoneDigits by rememberSaveable { mutableStateOf("") }
    var optionalFullName by rememberSaveable { mutableStateOf("") }
    var otpCode by rememberSaveable { mutableStateOf("") }
    var challengeId by rememberSaveable { mutableStateOf("") }
    var formattedPhone by rememberSaveable { mutableStateOf("") }
    var activeProviderLabel by rememberSaveable { mutableStateOf("") }

    var resendSecondsRemaining by rememberSaveable { mutableIntStateOf(0) }
    var remainingAttempts by rememberSaveable { mutableStateOf<Int?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    var configuredGatewayUrl by remember {
        mutableStateOf(
            MobileOtpAuthClient.resolveEffectiveOtpBackendUrl(
                context = context,
                manualOverride = initialGatewayUrlOverride,
            )
        )
    }
    var gatewayUrlDraft by rememberSaveable { mutableStateOf(configuredGatewayUrl) }
    var showGatewayConfig by rememberSaveable { mutableStateOf(false) }
    var isTestingGateway by remember { mutableStateOf(false) }
    var gatewayDiagnostic by remember { mutableStateOf<GatewayDiagnosticReport?>(null) }
    var gatewayTestError by remember { mutableStateOf<String?>(null) }

    // Live 60-second resend timer countdown
    LaunchedEffect(step, resendSecondsRemaining) {
        if (step == MobileOtpStep.OTP_VERIFICATION && resendSecondsRemaining > 0) {
            delay(1_000L)
            resendSecondsRemaining = (resendSecondsRemaining - 1).coerceAtLeast(0)
        }
    }

    val isPhoneValid = IndianMobileValidator.isValidIndianMobile(phoneDigits)
    val isOtpComplete = IndianMobileValidator.isValidSixDigitOtp(otpCode)
    val actionsEnabled = !isBusy && !isExternalAuthBusy

    fun dispatchSendOtp(isResend: Boolean) {
        if (!actionsEnabled) return
        if (!isPhoneValid) {
            errorMessage = "Enter a valid 10-digit Indian mobile number starting with 6, 7, 8, or 9."
            return
        }
        val activeUrl = MobileOtpAuthClient.resolveEffectiveOtpBackendUrl(
            context = context,
            manualOverride = configuredGatewayUrl,
        )
        if (activeUrl.isBlank()) {
            showGatewayConfig = true
            errorMessage = "Configure your deployed HTTPS OTP Auth Backend URL below before sending real SMS OTPs."
            return
        }

        scope.launch {
            isBusy = true
            errorMessage = null
            infoMessage = null
            val result = onSendOtpRequest(activeUrl, "+91$phoneDigits")
            result.fold(
                onSuccess = { response ->
                    challengeId = response.challengeId
                    formattedPhone = IndianMobileValidator.formatDisplay(response.phoneNumber)
                    activeProviderLabel = response.provider
                    resendSecondsRemaining = response.resendCooldownSeconds.coerceIn(1, 300)
                    remainingAttempts = response.maxAttempts
                    otpCode = ""
                    step = MobileOtpStep.OTP_VERIFICATION
                    infoMessage = if (isResend) {
                        "A fresh 6-digit OTP has been sent via SMS to $formattedPhone."
                    } else {
                        "6-digit OTP sent via SMS to $formattedPhone. Valid for ${response.expiresInSeconds / 60} minutes."
                    }
                },
                onFailure = { err ->
                    val otpErr = err as? OtpAuthException
                    if (otpErr?.retryAfterSeconds != null && otpErr.code == "OTP_COOLDOWN_ACTIVE") {
                        resendSecondsRemaining = otpErr.retryAfterSeconds
                    }
                    errorMessage = err.localizedMessage
                        ?: "Unable to send OTP via SMS right now. Please try again."
                }
            )
            isBusy = false
        }
    }

    fun dispatchVerifyOtp() {
        if (!actionsEnabled) return
        if (!isOtpComplete) {
            errorMessage = "Please enter the complete 6-digit OTP sent to your mobile number."
            return
        }
        val activeUrl = MobileOtpAuthClient.resolveEffectiveOtpBackendUrl(
            context = context,
            manualOverride = configuredGatewayUrl,
        )
        if (activeUrl.isBlank()) {
            errorMessage = "OTP Auth HTTPS backend URL is not configured."
            return
        }

        scope.launch {
            isBusy = true
            errorMessage = null
            val result = onVerifyOtpRequest(activeUrl, challengeId, "+91$phoneDigits", otpCode)
            result.fold(
                onSuccess = { verified ->
                    infoMessage = if (verified.isNewUser) {
                        "Mobile verified! Creating your AnrivonTechX account…"
                    } else {
                        "Mobile verified! Signing in to your AnrivonTechX account…"
                    }
                    onVerifiedSuccess(verified, optionalFullName.trim())
                },
                onFailure = { err ->
                    val otpErr = err as? OtpAuthException
                    if (otpErr?.remainingAttempts != null) {
                        remainingAttempts = otpErr.remainingAttempts
                    }
                    if (otpErr?.code == "OTP_MAX_ATTEMPTS_EXCEEDED" || otpErr?.code == "OTP_EXPIRED") {
                        otpCode = ""
                    }
                    errorMessage = err.localizedMessage
                        ?: "OTP verification failed. Please check the 6-digit code and try again."
                }
            )
            isBusy = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("mobile_otp_auth_section"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Section header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SaasGradients.pinkMagenta)
                ) {
                    Icon(
                        imageVector = if (step == MobileOtpStep.PHONE_ENTRY) Icons.Filled.PhoneAndroid else Icons.Filled.Sms,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = if (step == MobileOtpStep.PHONE_ENTRY) {
                            stringResource(R.string.auth_mobile_otp_title)
                        } else {
                            stringResource(R.string.auth_mobile_otp_verify_title)
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (step == MobileOtpStep.PHONE_ENTRY) {
                            "Instant registration & login with Indian mobile (+91)"
                        } else {
                            "Enter the 6-digit SMS verification code"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            TextButton(
                onClick = { showGatewayConfig = !showGatewayConfig },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("otp_gateway_toggle_btn")
            ) {
                Icon(
                    imageVector = Icons.Filled.Cloud,
                    contentDescription = "Configure OTP Server URL",
                    tint = if (configuredGatewayUrl.isNotBlank()) StatusEmerald else SaasRoyalBlue,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (configuredGatewayUrl.isNotBlank()) "Server Ready" else "Set Server",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (configuredGatewayUrl.isNotBlank()) StatusEmerald else SaasRoyalBlue
                )
            }
        }

        // Optional HTTPS Backend Gateway URL configuration panel (strictly public HTTPS URL — zero secrets!)
        AnimatedVisibility(visible = showGatewayConfig) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("otp_gateway_config_panel")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "HTTPS OTP Auth Backend URL",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Enter your deployed Cloud Run / Firebase Functions HTTPS URL. SMS gateway keys (MSG91 / Twilio / Fast2SMS) stay strictly on the server.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = gatewayUrlDraft,
                        onValueChange = { gatewayUrlDraft = it },
                        placeholder = { Text("https://anrivontechx-gateway-xxxx.run.app") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("otp_gateway_url_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (isTestingGateway) return@OutlinedButton
                                scope.launch {
                                    isTestingGateway = true
                                    gatewayDiagnostic = null
                                    gatewayTestError = null
                                    MobileOtpAuthClient.runGatewayConnectivityCheck(gatewayUrlDraft).fold(
                                        onSuccess = { report ->
                                            gatewayDiagnostic = report
                                            OtpSessionPreferences.saveGatewayBaseUrl(context, report.gatewayBaseUrl)
                                            configuredGatewayUrl = report.gatewayBaseUrl
                                            gatewayUrlDraft = report.gatewayBaseUrl
                                        },
                                        onFailure = { err ->
                                            gatewayTestError = err.localizedMessage
                                                ?: "Unable to connect to the backend gateway."
                                        }
                                    )
                                    isTestingGateway = false
                                }
                            },
                            enabled = !isTestingGateway && gatewayUrlDraft.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("otp_gateway_test_btn")
                        ) {
                            if (isTestingGateway) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text("Test Live", fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        TextButton(onClick = { showGatewayConfig = false }) {
                            Text("Close")
                        }
                        Button(
                            onClick = {
                                WhatsAppCloudApiClient.validateGatewayBaseUrl(gatewayUrlDraft).fold(
                                    onSuccess = { cleanUrl ->
                                        OtpSessionPreferences.saveGatewayBaseUrl(context, cleanUrl)
                                        configuredGatewayUrl = cleanUrl
                                        gatewayUrlDraft = cleanUrl
                                        gatewayTestError = null
                                        errorMessage = null
                                        infoMessage = "HTTPS OTP backend gateway saved."
                                    },
                                    onFailure = { err ->
                                        errorMessage = err.localizedMessage
                                            ?: "Enter a valid public HTTPS backend URL."
                                    }
                                )
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SaasPurple,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("otp_gateway_save_btn")
                        ) {
                            Text("Save URL", fontWeight = FontWeight.SemiBold)
                        }
                    }

                    val report = gatewayDiagnostic
                    if (report != null) {
                        val ready = report.isOtpFullyReady
                        val tone = if (ready) StatusEmerald else StatusAmber
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = tone.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, tone.copy(alpha = 0.40f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_gateway_diag_result")
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = if (ready) {
                                        "CONNECTED (${report.latencyMs}ms) • SMS: ${report.otpStatus?.activeProvider}"
                                    } else {
                                        "REACHABLE (${report.latencyMs}ms) • SERVER CONFIG NEEDED"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tone,
                                    fontWeight = FontWeight.Bold
                                )
                                if (report.missingServerVars.isNotEmpty()) {
                                    Text(
                                        text = "Missing on backend server: ${report.missingServerVars.joinToString("; ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    if (!gatewayTestError.isNullOrBlank()) {
                        Text(
                            text = gatewayTestError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.testTag("otp_gateway_diag_error")
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = step,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
            label = "mobile_otp_step_transition"
        ) { activeStep ->
            when (activeStep) {
                MobileOtpStep.PHONE_ENTRY -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // +91 Prefix + 10-digit Indian Mobile Number Field
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, SaasRoyalBlue.copy(alpha = 0.30f)),
                                modifier = Modifier.height(56.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = "IN",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = SaasRoyalBlue
                                    )
                                    Text(
                                        text = "+91",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = phoneDigits,
                                onValueChange = { raw ->
                                    val normalized = IndianMobileValidator.normalizeDigits10(raw).take(10)
                                    phoneDigits = normalized
                                    if (errorMessage != null) errorMessage = null
                                },
                                label = { Text(stringResource(R.string.auth_mobile_number_label)) },
                                placeholder = { Text("98765 43210") },
                                singleLine = true,
                                enabled = actionsEnabled,
                                isError = phoneDigits.isNotEmpty() && !isPhoneValid && phoneDigits.length == 10,
                                supportingText = {
                                    Text(
                                        text = when {
                                            phoneDigits.isEmpty() -> "10-digit Indian mobile (starts with 6, 7, 8, or 9)"
                                            isPhoneValid -> "Valid Indian mobile: ${IndianMobileValidator.formatDisplay(phoneDigits)}"
                                            phoneDigits.length == 10 -> "Must start with 6, 7, 8, or 9"
                                            else -> "${phoneDigits.length}/10 digits entered"
                                        },
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                trailingIcon = {
                                    if (isPhoneValid) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Valid Indian mobile number",
                                            tint = StatusEmerald,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Phone,
                                    imeAction = ImeAction.Next
                                ),
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = SaasRoyalBlue,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("otp_phone_input")
                            )
                        }

                        // Optional Full Name for automatic new user registration
                        OutlinedTextField(
                            value = optionalFullName,
                            onValueChange = { optionalFullName = it.take(80) },
                            label = { Text("Full Name (optional for new account)") },
                            placeholder = { Text("e.g., Priya Sharma") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            singleLine = true,
                            enabled = actionsEnabled,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { if (isPhoneValid) dispatchSendOtp(isResend = false) }
                            ),
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SaasRoyalBlue,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("otp_name_input")
                        )

                        // Send 6-Digit OTP Vibrant Gradient Button
                        val sendEnabled = actionsEnabled && isPhoneValid
                        Button(
                            onClick = { dispatchSendOtp(isResend = false) },
                            enabled = sendEnabled,
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White,
                                disabledContainerColor = Color.Transparent,
                                disabledContentColor = Color.White.copy(alpha = 0.72f)
                            ),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("otp_send_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(
                                        brush = SaasGradients.primaryButton,
                                        alpha = if (sendEnabled) 1f else 0.42f
                                    )
                                    .padding(horizontal = 20.dp, vertical = 14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = Color.White,
                                            strokeWidth = 2.4.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = stringResource(R.string.auth_mobile_otp_sending),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Sms,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.auth_mobile_otp_send),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                MobileOtpStep.OTP_VERIFICATION -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Target phone display + Edit Number action
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, SaasRoyalBlue.copy(alpha = 0.22f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "OTP sent to",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = formattedPhone.ifBlank { IndianMobileValidator.formatDisplay(phoneDigits) },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.testTag("otp_target_phone_text")
                                    )
                                    if (activeProviderLabel.isNotBlank()) {
                                        Text(
                                            text = "SMS Gateway: $activeProviderLabel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusEmerald
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        if (actionsEnabled) {
                                            step = MobileOtpStep.PHONE_ENTRY
                                            otpCode = ""
                                            errorMessage = null
                                            infoMessage = null
                                        }
                                    },
                                    enabled = actionsEnabled,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("otp_edit_number_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.auth_mobile_otp_edit_number),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        // 6-Digit Visual OTP Boxes backed by a paste-friendly BasicTextField
                        SixDigitOtpInputBoxes(
                            otpValue = otpCode,
                            enabled = actionsEnabled,
                            onOtpChange = { next ->
                                val clean = next.filter { it.isDigit() }.take(6)
                                otpCode = clean
                                if (errorMessage != null) errorMessage = null
                            },
                            onDone = {
                                if (isOtpComplete) dispatchVerifyOtp()
                            }
                        )

                        // Remaining attempts pill + 60-second Resend Timer / Resend OTP button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = null,
                                    tint = if (resendSecondsRemaining > 0) SaasRoyalBlue else StatusEmerald,
                                    modifier = Modifier.size(16.dp)
                                )
                                if (resendSecondsRemaining > 0) {
                                    val mins = resendSecondsRemaining / 60
                                    val secs = resendSecondsRemaining % 60
                                    val formattedTimer = String.format("%02d:%02d", mins, secs)
                                    Text(
                                        text = "Resend OTP in $formattedTimer",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.testTag("otp_resend_timer_text")
                                    )
                                } else {
                                    OutlinedButton(
                                        onClick = { dispatchSendOtp(isResend = true) },
                                        enabled = actionsEnabled,
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("otp_resend_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = stringResource(R.string.auth_mobile_otp_resend),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            val attempts = remainingAttempts
                            if (attempts != null) {
                                Text(
                                    text = "$attempts attempt${if (attempts == 1) "" else "s"} left",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (attempts <= 2) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.testTag("otp_attempts_text")
                                )
                            }
                        }

                        // Verify & Continue Vibrant Pink-Magenta Gradient Button
                        val verifyEnabled = actionsEnabled && isOtpComplete
                        Button(
                            onClick = { dispatchVerifyOtp() },
                            enabled = verifyEnabled,
                            shape = RoundedCornerShape(15.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = Color.White,
                                disabledContainerColor = Color.Transparent,
                                disabledContentColor = Color.White.copy(alpha = 0.72f)
                            ),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("otp_verify_button")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 54.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .background(
                                        brush = SaasGradients.pinkMagenta,
                                        alpha = if (verifyEnabled) 1f else 0.42f
                                    )
                                    .padding(horizontal = 20.dp, vertical = 14.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            color = Color.White,
                                            strokeWidth = 2.4.dp
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = stringResource(R.string.auth_mobile_otp_verifying),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.Security,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.auth_mobile_otp_verify),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Info feedback banner (e.g., OTP sent confirmation)
        AnimatedVisibility(visible = infoMessage != null && errorMessage == null) {
            Surface(
                color = StatusEmerald.copy(alpha = 0.12f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("otp_info_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(11.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = StatusEmerald,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = infoMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Error feedback banner (rate limits, invalid OTP, expiry, server/SMS errors)
        AnimatedVisibility(visible = errorMessage != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("otp_error_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.padding(11.dp)
                ) {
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
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }

        Text(
            text = "Real 6-digit SMS OTP • Expires in 5 min • Rate-limited & encrypted",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SixDigitOtpInputBoxes(
    otpValue: String,
    enabled: Boolean,
    onOtpChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    BasicTextField(
        value = otpValue,
        onValueChange = onOtpChange,
        enabled = enabled,
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        cursorBrush = SolidColor(SaasRoyalBlue),
        textStyle = TextStyle(color = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("otp_code_input"),
        decorationBox = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(6) { index ->
                    val char = otpValue.getOrNull(index)?.toString() ?: ""
                    val isFocusedCell = index == otpValue.length.coerceAtMost(5)
                    val borderColor = when {
                        char.isNotEmpty() -> SaasMagenta
                        isFocusedCell -> SaasCyanGlow
                        else -> MaterialTheme.colorScheme.outlineVariant
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                if (char.isNotEmpty()) {
                                    SaasPurple.copy(alpha = 0.24f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f)
                                }
                            )
                            .border(
                                width = if (char.isNotEmpty() || isFocusedCell) 1.8.dp else 1.dp,
                                color = borderColor,
                                shape = RoundedCornerShape(13.dp)
                            )
                            .testTag("otp_digit_box_$index")
                    ) {
                        Text(
                            text = char,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    )
}
