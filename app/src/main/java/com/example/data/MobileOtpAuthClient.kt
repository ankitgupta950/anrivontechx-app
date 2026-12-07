package com.example.data

import android.content.Context
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Strict Indian (+91) mobile number and 6-digit OTP validator/formatter.
 */
object IndianMobileValidator {
    private val INDIAN_10_DIGIT_REGEX = Regex("^[6-9]\\d{9}$")
    private val SIX_DIGIT_OTP_REGEX = Regex("^\\d{6}$")

    /**
     * Strips formatting characters and leading +91 / 91 / 0 prefix to return up to 10 local Indian digits.
     */
    fun normalizeDigits10(rawInput: String): String {
        val stripped = rawInput.replace(Regex("[\\s\\-().]+"), "").trim().removePrefix("+")
        val digitsOnly = stripped.filter { it.isDigit() }
        return when {
            digitsOnly.startsWith("91") && digitsOnly.length == 12 -> digitsOnly.substring(2)
            digitsOnly.startsWith("0") && digitsOnly.length == 11 -> digitsOnly.substring(1)
            else -> digitsOnly
        }
    }

    fun isValidIndianMobile(rawInput: String): Boolean {
        val digits = normalizeDigits10(rawInput)
        return INDIAN_10_DIGIT_REGEX.matches(digits)
    }

    fun toE164(rawInput: String): String? {
        val digits = normalizeDigits10(rawInput)
        return if (INDIAN_10_DIGIT_REGEX.matches(digits)) "+91$digits" else null
    }

    fun formatDisplay(rawInput: String): String {
        val digits = normalizeDigits10(rawInput)
        return if (digits.length == 10) {
            "+91 ${digits.substring(0, 5)} ${digits.substring(5)}"
        } else {
            "+91 $digits"
        }
    }

    fun maskDisplay(rawInput: String): String {
        val digits = normalizeDigits10(rawInput)
        return if (digits.length == 10) {
            "+91 ••••• •${digits.takeLast(4)}"
        } else {
            "+91 ••••••••••"
        }
    }

    fun isValidSixDigitOtp(rawOtp: String): Boolean {
        val clean = rawOtp.filter { it.isDigit() }
        return SIX_DIGIT_OTP_REGEX.matches(clean) && rawOtp.trim().length == 6
    }
}

/**
 * Stores strictly non-secret session metadata and public HTTPS gateway URL in SharedPreferences.
 * NEVER persists OTPs, Firebase tokens, or SMS credentials.
 */
object OtpSessionPreferences {
    private const val PREFS_NAME = "anrivon_otp_session_prefs"
    private const val KEY_GATEWAY_URL = "otp_gateway_base_url"
    private const val KEY_VERIFIED_PHONE_E164 = "verified_phone_e164"
    private const val KEY_PENDING_DISPLAY_NAME = "pending_display_name"
    private const val KEY_AUTH_METHOD = "active_auth_method"

    fun saveGatewayBaseUrl(context: Context, rawUrl: String) {
        val validated = WhatsAppCloudApiClient.validateGatewayBaseUrl(rawUrl).getOrDefault("")
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_GATEWAY_URL, validated).apply()
    }

    fun loadGatewayBaseUrl(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_GATEWAY_URL, "").orEmpty()
        return WhatsAppCloudApiClient.validateGatewayBaseUrl(raw).getOrDefault("")
    }

    fun saveMobileOtpSession(
        context: Context,
        verifiedPhoneE164: String,
        optionalDisplayName: String = "",
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_VERIFIED_PHONE_E164, verifiedPhoneE164.trim().take(20))
            .putString(KEY_PENDING_DISPLAY_NAME, optionalDisplayName.trim().take(100))
            .putString(KEY_AUTH_METHOD, "MOBILE_OTP")
            .apply()
    }

    fun saveGoogleSession(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove(KEY_VERIFIED_PHONE_E164)
            .remove(KEY_PENDING_DISPLAY_NAME)
            .putString(KEY_AUTH_METHOD, "GOOGLE")
            .apply()
    }

    fun loadVerifiedPhoneE164(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_VERIFIED_PHONE_E164, "").orEmpty().trim()
    }

    fun loadPendingDisplayName(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_PENDING_DISPLAY_NAME, "").orEmpty().trim()
    }

    fun loadAuthMethod(context: Context, uid: String): String {
        if (uid.startsWith("in91_")) return "MOBILE_OTP"
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_AUTH_METHOD, "GOOGLE").orEmpty().ifBlank { "GOOGLE" }
    }

    fun derivePhoneFromUidIfMobileOtp(uid: String): String {
        if (uid.startsWith("in91_") && uid.length == 15) {
            val digits = uid.removePrefix("in91_")
            if (IndianMobileValidator.isValidIndianMobile(digits)) {
                return "+91$digits"
            }
        }
        return ""
    }

    fun clearSession(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .remove(KEY_VERIFIED_PHONE_E164)
            .remove(KEY_PENDING_DISPLAY_NAME)
            .remove(KEY_AUTH_METHOD)
            .apply()
    }
}

data class OtpBackendStatus(
    val readyForProductionOtp: Boolean,
    val activeProvider: String?,
    val firebaseSignerConfigured: Boolean,
    val otpExpirySeconds: Int = 300,
    val resendCooldownSeconds: Int = 60,
    val maxVerifyAttempts: Int = 5,
)

data class GatewayDiagnosticReport(
    val gatewayBaseUrl: String,
    val healthOk: Boolean,
    val latencyMs: Long,
    val serviceName: String,
    val otpStatus: OtpBackendStatus?,
    val missingServerVars: List<String>,
) {
    val isOtpFullyReady: Boolean
        get() = healthOk && otpStatus?.readyForProductionOtp == true
}

data class OtpSendResponse(
    val challengeId: String,
    val phoneNumber: String,
    val maskedPhone: String,
    val expiresInSeconds: Int = 300,
    val resendCooldownSeconds: Int = 60,
    val maxAttempts: Int = 5,
    val provider: String = "",
)

data class OtpVerifyResponse(
    val uid: String,
    val phoneNumber: String,
    val formattedPhone: String,
    val customToken: String,
    val isNewUser: Boolean,
    val authMethod: String = "MOBILE_OTP",
    val sessionExpiresInSeconds: Int = 3600,
)

class OtpAuthException(
    val code: String,
    override val message: String,
    val httpStatus: Int = 0,
    val retryAfterSeconds: Int? = null,
    val remainingAttempts: Int? = null,
) : Exception(message)

/**
 * Production Android HTTP client for AnrivonTechX Indian (+91) Mobile Number OTP Authentication.
 *
 * Security Guarantees:
 * - Zero demo OTPs, zero local OTP generation, zero SMS gateway credentials in the Android APK.
 * - Strict public HTTPS backend URL enforcement via `WhatsAppCloudApiClient.validateGatewayBaseUrl`.
 * - Communicates exclusively with `/health`, `/api/auth/otp/status`, `/api/auth/otp/send`, and `/api/auth/otp/verify`.
 */
object MobileOtpAuthClient {
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 18_000

    fun resolveEffectiveOtpBackendUrl(
        context: Context? = null,
        manualOverride: String = "",
    ): String {
        val candidates = listOf(
            manualOverride.trim(),
            BuildConfig.OTP_AUTH_BACKEND_URL.trim(),
            BuildConfig.WHATSAPP_BACKEND_BASE_URL.trim(),
            context?.let { OtpSessionPreferences.loadGatewayBaseUrl(it) }.orEmpty().trim(),
        )
        for (candidate in candidates) {
            if (candidate.isBlank()) continue
            val valid = WhatsAppCloudApiClient.validateGatewayBaseUrl(candidate).getOrNull()
            if (!valid.isNullOrBlank()) return valid
        }
        return ""
    }

    fun parseErrorPayload(rawBody: String, httpCode: Int): OtpAuthException {
        return runCatching {
            val json = JSONObject(rawBody)
            val code = json.optString("code", "OTP_REQUEST_FAILED").trim().ifBlank { "OTP_REQUEST_FAILED" }
            val message = json.optString("message", "").trim()
                .ifBlank { "OTP Authentication server returned HTTP $httpCode." }
            val retryAfter = if (json.has("retryAfterSeconds") && !json.isNull("retryAfterSeconds")) {
                json.optInt("retryAfterSeconds").takeIf { it > 0 }
            } else null
            val remainingAttempts = if (json.has("remainingAttempts") && !json.isNull("remainingAttempts")) {
                json.optInt("remainingAttempts").takeIf { it >= 0 }
            } else null
            OtpAuthException(
                code = code,
                message = message,
                httpStatus = httpCode,
                retryAfterSeconds = retryAfter,
                remainingAttempts = remainingAttempts,
            )
        }.getOrElse {
            OtpAuthException(
                code = "HTTP_$httpCode",
                message = "OTP Authentication server returned HTTP $httpCode.",
                httpStatus = httpCode,
            )
        }
    }

    suspend fun checkOtpBackendStatus(gatewayBaseUrl: String): Result<OtpBackendStatus> =
        withContext(Dispatchers.IO) {
            val baseUrl = WhatsAppCloudApiClient.validateGatewayBaseUrl(gatewayBaseUrl).getOrElse { err ->
                return@withContext Result.failure(
                    OtpAuthException("BACKEND_URL_NOT_CONFIGURED", err.localizedMessage ?: "Configure HTTPS OTP backend URL.")
                )
            }
            executeJsonRequest(
                method = "GET",
                endpoint = "$baseUrl/api/auth/otp/status",
                bodyJson = null
            ).mapCatching { json ->
                OtpBackendStatus(
                    readyForProductionOtp = json.optBoolean("readyForProductionOtp", false),
                    activeProvider = json.optString("activeProvider", "").takeIf { it.isNotBlank() && it != "null" },
                    firebaseSignerConfigured = json.optBoolean("firebaseSignerConfigured", false),
                    otpExpirySeconds = json.optInt("otpExpirySeconds", 300),
                    resendCooldownSeconds = json.optInt("resendCooldownSeconds", 60),
                    maxVerifyAttempts = json.optInt("maxVerifyAttempts", 5),
                )
            }
        }

    /**
     * Runs a real two-step connectivity check against the deployed backend gateway:
     * 1. `GET {baseUrl}/health` (live TLS/HTTP reachability + round-trip latency)
     * 2. `GET {baseUrl}/api/auth/otp/status` (SMS provider & Firebase custom-token signer readiness)
     * Never simulates or fakes success.
     */
    suspend fun runGatewayConnectivityCheck(gatewayBaseUrl: String): Result<GatewayDiagnosticReport> =
        withContext(Dispatchers.IO) {
            val baseUrl = WhatsAppCloudApiClient.validateGatewayBaseUrl(gatewayBaseUrl).getOrElse { err ->
                return@withContext Result.failure(
                    OtpAuthException(
                        "BACKEND_URL_NOT_CONFIGURED",
                        err.localizedMessage ?: "Configure your deployed HTTPS Backend Gateway URL."
                    )
                )
            }
            val (latencyMs, serviceName) = WhatsAppCloudApiClient.checkBackendHealth(baseUrl).getOrElse { err ->
                return@withContext Result.failure(
                    OtpAuthException(
                        "HEALTH_CHECK_FAILED",
                        err.localizedMessage ?: "Unable to reach $baseUrl/health."
                    )
                )
            }
            val otpStatus = checkOtpBackendStatus(baseUrl).getOrNull()
            val missingVars = buildList {
                if (otpStatus == null) {
                    add("/api/auth/otp/status endpoint not reachable on this server")
                } else {
                    if (otpStatus.activeProvider.isNullOrBlank()) {
                        add("SMS Provider (MSG91_AUTH_KEY + MSG91_TEMPLATE_ID, or TWILIO_ACCOUNT_SID + TWILIO_AUTH_TOKEN + TWILIO_FROM_NUMBER, or FAST2SMS_API_KEY)")
                    }
                    if (!otpStatus.firebaseSignerConfigured) {
                        add("FIREBASE_SERVICE_ACCOUNT_JSON (or FIREBASE_CLIENT_EMAIL + FIREBASE_PRIVATE_KEY)")
                    }
                }
            }
            Result.success(
                GatewayDiagnosticReport(
                    gatewayBaseUrl = baseUrl,
                    healthOk = true,
                    latencyMs = latencyMs,
                    serviceName = serviceName.ifBlank { "anrivontechx-gateway" },
                    otpStatus = otpStatus,
                    missingServerVars = missingVars,
                )
            )
        }

    suspend fun sendOtp(
        gatewayBaseUrl: String,
        rawPhoneNumber: String,
    ): Result<OtpSendResponse> = withContext(Dispatchers.IO) {
        val e164 = IndianMobileValidator.toE164(rawPhoneNumber)
            ?: return@withContext Result.failure(
                OtpAuthException(
                    code = "INVALID_INDIAN_MOBILE",
                    message = "Enter a valid 10-digit Indian mobile number starting with 6, 7, 8, or 9."
                )
            )
        val baseUrl = WhatsAppCloudApiClient.validateGatewayBaseUrl(gatewayBaseUrl).getOrElse {
            return@withContext Result.failure(
                OtpAuthException(
                    code = "BACKEND_URL_NOT_CONFIGURED",
                    message = "OTP Auth HTTPS backend URL is not configured yet. Set OTP_AUTH_BACKEND_URL in Secrets or configure the deployed HTTPS server URL below."
                )
            )
        }

        val payload = JSONObject().apply {
            put("phoneNumber", e164)
        }
        executeJsonRequest(
            method = "POST",
            endpoint = "$baseUrl/api/auth/otp/send",
            bodyJson = payload
        ).mapCatching { json ->
            val challengeId = json.optString("challengeId", "").trim()
            if (challengeId.isBlank()) {
                throw OtpAuthException("INVALID_SERVER_RESPONSE", "Server did not return a valid OTP challenge session.")
            }
            OtpSendResponse(
                challengeId = challengeId,
                phoneNumber = json.optString("phoneNumber", e164),
                maskedPhone = json.optString("maskedPhone", IndianMobileValidator.maskDisplay(e164)),
                expiresInSeconds = json.optInt("expiresInSeconds", 300),
                resendCooldownSeconds = json.optInt("resendCooldownSeconds", 60),
                maxAttempts = json.optInt("maxAttempts", 5),
                provider = json.optString("provider", ""),
            )
        }
    }

    suspend fun verifyOtp(
        gatewayBaseUrl: String,
        challengeId: String,
        rawPhoneNumber: String,
        otpCode: String,
    ): Result<OtpVerifyResponse> = withContext(Dispatchers.IO) {
        val e164 = IndianMobileValidator.toE164(rawPhoneNumber)
            ?: return@withContext Result.failure(
                OtpAuthException(
                    code = "INVALID_INDIAN_MOBILE",
                    message = "Enter a valid 10-digit Indian mobile number."
                )
            )
        if (!IndianMobileValidator.isValidSixDigitOtp(otpCode)) {
            return@withContext Result.failure(
                OtpAuthException(
                    code = "INVALID_OTP_FORMAT",
                    message = "Please enter the complete 6-digit OTP sent to your mobile number."
                )
            )
        }
        val cleanChallengeId = challengeId.trim()
        if (cleanChallengeId.isBlank()) {
            return@withContext Result.failure(
                OtpAuthException(
                    code = "MISSING_CHALLENGE_ID",
                    message = "OTP session expired. Please request a fresh OTP."
                )
            )
        }
        val baseUrl = WhatsAppCloudApiClient.validateGatewayBaseUrl(gatewayBaseUrl).getOrElse {
            return@withContext Result.failure(
                OtpAuthException(
                    code = "BACKEND_URL_NOT_CONFIGURED",
                    message = "OTP Auth HTTPS backend URL is not configured."
                )
            )
        }

        val payload = JSONObject().apply {
            put("challengeId", cleanChallengeId)
            put("phoneNumber", e164)
            put("otp", otpCode.trim())
        }
        executeJsonRequest(
            method = "POST",
            endpoint = "$baseUrl/api/auth/otp/verify",
            bodyJson = payload
        ).mapCatching { json ->
            val customToken = json.optString("customToken", "").trim()
            val uid = json.optString("uid", "").trim()
            if (customToken.isBlank() || uid.isBlank()) {
                throw OtpAuthException(
                    code = "INVALID_AUTH_TOKEN",
                    message = "Backend verification succeeded without returning a valid Firebase auth session token."
                )
            }
            OtpVerifyResponse(
                uid = uid,
                phoneNumber = json.optString("phoneNumber", e164),
                formattedPhone = json.optString("formattedPhone", IndianMobileValidator.formatDisplay(e164)),
                customToken = customToken,
                isNewUser = json.optBoolean("isNewUser", false),
                authMethod = json.optString("authMethod", "MOBILE_OTP"),
                sessionExpiresInSeconds = json.optInt("sessionExpiresInSeconds", 3600),
            )
        }
    }

    private fun executeJsonRequest(
        method: String,
        endpoint: String,
        bodyJson: JSONObject?,
    ): Result<JSONObject> {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                setRequestProperty("Accept", "application/json")
                if (bodyJson != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                }
            }
            if (bodyJson != null) {
                OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                    writer.write(bodyJson.toString())
                    writer.flush()
                }
            }
            val code = conn.responseCode
            val rawBody = readStream(if (code in 200..299) conn.inputStream else conn.errorStream)
            if (code in 200..299) {
                Result.success(JSONObject(rawBody.ifBlank { "{}" }))
            } else {
                Result.failure(parseErrorPayload(rawBody, code))
            }
        } catch (e: OtpAuthException) {
            Result.failure(e)
        } catch (e: Exception) {
            Result.failure(
                OtpAuthException(
                    code = "NETWORK_ERROR",
                    message = e.localizedMessage
                        ?: "Unable to reach the AnrivonTechX OTP Authentication server. Check your internet connection or server URL."
                )
            )
        } finally {
            conn?.disconnect()
        }
    }

    private fun readStream(stream: InputStream?): String {
        if (stream == null) return ""
        return BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { it.readText() }
    }
}
