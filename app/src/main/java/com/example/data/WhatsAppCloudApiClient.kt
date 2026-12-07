package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

data class ServerSecretsStatus(
    val hasAccessToken: Boolean = false,
    val hasPhoneNumberId: Boolean = false,
    val hasWebhookVerifyToken: Boolean = false,
    val hasAppSecret: Boolean = false,
    val maskedPhoneNumberId: String = "Not Configured",
) {
    val isReadyToSend: Boolean
        get() = hasAccessToken && hasPhoneNumberId

    val isWebhookSecurityConfigured: Boolean
        get() = hasWebhookVerifyToken && hasAppSecret
}

data class MetaCloudConfigStatus(
    val gatewayBaseUrl: String,
    val isGatewayConfigured: Boolean,
    val serverSecretsStatus: ServerSecretsStatus? = null,
) {
    val isReadyToSend: Boolean
        get() = isGatewayConfigured && (serverSecretsStatus?.isReadyToSend != false)
}

sealed interface MetaSendResult {
    data class Sent(val metaMessageId: String) : MetaSendResult
    data class NotConfigured(val reason: String) : MetaSendResult
    data class Failed(val errorMessage: String, val httpCode: Int = 0) : MetaSendResult
}

data class MetaPhoneProfile(
    val maskedPhoneNumberId: String,
    val verifiedName: String,
    val displayPhoneNumber: String,
    val qualityRating: String,
)

data class BackendStatusResponse(
    val healthOk: Boolean = true,
    val healthLatencyMs: Long = 0L,
    val serviceName: String = "",
    val graphApiVersion: String = "v21.0",
    val authenticatedAdmin: String = "",
    val secretsStatus: ServerSecretsStatus,
    val missingSecrets: List<String> = emptyList(),
    val metaConnected: Boolean = false,
    val metaProfile: MetaPhoneProfile?,
    val metaError: String = "",
) {
    /**
     * Strictly true ONLY when every real production check passed:
     * 1. Public HTTPS backend `/health` responded OK
     * 2. All 4 server-side Meta secrets are present (0 missing)
     * 3. Live Meta Graph API v21.0 phone verification succeeded and returned a real profile
     */
    val isProductionLive: Boolean
        get() = healthOk &&
            secretsStatus.isReadyToSend &&
            secretsStatus.isWebhookSecurityConfigured &&
            missingSecrets.isEmpty() &&
            metaConnected &&
            metaProfile != null
}

/**
 * Production Android Client for the AnrivonTechX Secure WhatsApp Backend Gateway (`backend/whatsapp-webhook/index.js`).
 *
 * Security Architecture:
 * - Zero permanent Meta credentials (Access Token, Phone Number ID, App Secret, Verify Token)
 *   exist in the Android APK or client BuildConfig.
 * - Zero direct calls from Android to `graph.facebook.com`.
 * - Every request authenticates with a short-lived Firebase Auth ID Token (`Authorization: Bearer <token>`)
 *   which the backend verifies cryptographically against Google's X.509 certificates + Admin RBAC.
 * - Enforces strict HTTPS-only gateway URL validation (rejecting HTTP, loopback, and private network hosts).
 */
object WhatsAppCloudApiClient {
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 18_000

    private val PRIVATE_HOST_REGEX = Regex(
        "^(localhost|127\\..*|10\\..*|192\\.168\\..*|169\\.254\\..*|172\\.(1[6-9]|2[0-9]|3[0-1])\\..*|0\\.0\\.0\\.0|\\[::1])$",
        RegexOption.IGNORE_CASE
    )

    /**
     * Validates that a configured backend gateway base URL uses strict HTTPS and does not target
     * unsafe schemes, embedded credentials, or private/loopback addresses.
     */
    fun validateGatewayBaseUrl(rawUrl: String): Result<String> {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isBlank()) {
            return Result.failure(
                IllegalArgumentException(
                    "Backend Gateway URL is not configured yet. Set OTP_AUTH_BACKEND_URL or WHATSAPP_BACKEND_BASE_URL in AI Studio Secrets, or save your deployed Cloud Run / Firebase Functions HTTPS URL."
                )
            )
        }
        val lower = trimmed.lowercase()
        if (lower.contains("your-region-your-project") || lower.contains("placeholder")) {
            return Result.failure(
                IllegalArgumentException(
                    "Replace the placeholder URL with your deployed Cloud Run / Firebase Functions HTTPS URL (e.g. https://anrivontechx-gateway-xxxx.run.app)."
                )
            )
        }
        val uri = runCatching { URI(trimmed) }.getOrElse {
            return Result.failure(IllegalArgumentException("Invalid Backend Gateway URL format."))
        }
        if (!uri.scheme.equals("https", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Backend Gateway URL must use HTTPS (https://)."))
        }
        if (!uri.userInfo.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("Backend Gateway URL must not embed credentials."))
        }
        val host = uri.host.orEmpty().trim()
        if (host.isBlank() || !host.contains(".") || PRIVATE_HOST_REGEX.matches(host)) {
            return Result.failure(IllegalArgumentException("Backend Gateway URL must point to a public HTTPS host."))
        }
        return Result.success(trimmed)
    }

    fun resolveEffectiveGatewayUrl(
        savedSettingsUrl: String,
        context: android.content.Context? = null,
    ): String {
        val candidates = listOf(
            savedSettingsUrl.trim(),
            BuildConfig.WHATSAPP_BACKEND_BASE_URL.trim(),
            BuildConfig.OTP_AUTH_BACKEND_URL.trim(),
            context?.let { OtpSessionPreferences.loadGatewayBaseUrl(it) }.orEmpty().trim(),
        )
        for (candidate in candidates) {
            if (candidate.isBlank()) continue
            val valid = validateGatewayBaseUrl(candidate).getOrNull()
            if (!valid.isNullOrBlank()) return valid
        }
        return ""
    }

    fun inspectConfig(
        savedSettingsUrl: String = "",
        cachedServerStatus: ServerSecretsStatus? = null,
        context: android.content.Context? = null,
    ): MetaCloudConfigStatus {
        val resolved = resolveEffectiveGatewayUrl(savedSettingsUrl, context)
        return MetaCloudConfigStatus(
            gatewayBaseUrl = resolved,
            isGatewayConfigured = resolved.isNotBlank(),
            serverSecretsStatus = cachedServerStatus,
        )
    }

    private suspend fun requireAdminIdToken(): Result<String> {
        val user = FirebaseService.currentUserOrNull()
            ?: return Result.failure(IllegalStateException("Admin must be signed in with Google."))
        return runCatching {
            val token = user.getIdToken(false).await().token.orEmpty().trim()
            require(token.isNotBlank()) { "Unable to acquire Firebase Auth ID token." }
            token
        }
    }

    /**
     * Stage 1 diagnostic: Calls unauthenticated `GET {gatewayBaseUrl}/health` to verify real
     * DNS/TLS/Cloud Run reachability and measures actual round-trip latency in milliseconds.
     */
    suspend fun checkBackendHealth(gatewayBaseUrl: String): Result<Pair<Long, String>> =
        withContext(Dispatchers.IO) {
            val baseUrl = validateGatewayBaseUrl(gatewayBaseUrl).getOrElse { return@withContext Result.failure(it) }
            val startMs = System.currentTimeMillis()
            executeJsonRequest(
                method = "GET",
                endpoint = "$baseUrl/health",
                bearerToken = null,
                bodyJson = null
            ).mapCatching { json ->
                val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
                if (!json.optBoolean("ok", false)) {
                    throw IllegalStateException("Backend /health returned ok=false. Verify the deployed Cloud Run / Firebase Functions URL.")
                }
                val serviceName = json.optString("service", "").trim()
                elapsedMs to serviceName
            }.recoverCatching { err ->
                throw IllegalStateException(
                    "Backend /health unreachable at $baseUrl/health: ${err.localizedMessage ?: "Network or TLS failure"}"
                )
            }
        }

    /**
     * Runs a real two-stage production verification against the deployed backend gateway:
     * 1. `GET {gatewayBaseUrl}/health` (reachability + round-trip latency)
     * 2. Authenticated `GET {gatewayBaseUrl}/api/whatsapp/status` (Firebase Admin JWT + server secret readiness + live Meta Graph API v21.0 phone verification)
     */
    suspend fun verifyConnection(gatewayBaseUrl: String): Result<BackendStatusResponse> =
        withContext(Dispatchers.IO) {
            val baseUrl = validateGatewayBaseUrl(gatewayBaseUrl).getOrElse { return@withContext Result.failure(it) }
            val (healthLatencyMs, healthServiceName) = checkBackendHealth(baseUrl).getOrElse {
                return@withContext Result.failure(it)
            }
            val idToken = requireAdminIdToken().getOrElse { return@withContext Result.failure(it) }

            executeJsonRequest(
                method = "GET",
                endpoint = "$baseUrl/api/whatsapp/status",
                bearerToken = idToken,
                bodyJson = null
            ).mapCatching { json ->
                val secretsObj = json.optJSONObject("secretsStatus") ?: JSONObject()
                val secretsStatus = ServerSecretsStatus(
                    hasAccessToken = secretsObj.optBoolean("hasAccessToken", false),
                    hasPhoneNumberId = secretsObj.optBoolean("hasPhoneNumberId", false),
                    hasWebhookVerifyToken = secretsObj.optBoolean("hasWebhookVerifyToken", false),
                    hasAppSecret = secretsObj.optBoolean("hasAppSecret", false),
                    maskedPhoneNumberId = secretsObj.optString("maskedPhoneNumberId", "Not Configured"),
                )
                val missingArr = json.optJSONArray("missingSecrets")
                val missingSecrets = if (missingArr != null) {
                    buildList {
                        for (i in 0 until missingArr.length()) {
                            val item = missingArr.optString(i, "").trim()
                            if (item.isNotBlank()) add(item)
                        }
                    }
                } else {
                    buildList {
                        if (!secretsStatus.hasAccessToken) add("WHATSAPP_CLOUD_ACCESS_TOKEN")
                        if (!secretsStatus.hasPhoneNumberId) add("WHATSAPP_PHONE_NUMBER_ID")
                        if (!secretsStatus.hasWebhookVerifyToken) add("WHATSAPP_WEBHOOK_VERIFY_TOKEN")
                        if (!secretsStatus.hasAppSecret) add("WHATSAPP_APP_SECRET")
                    }
                }
                val profileObj = json.optJSONObject("metaProfile")
                val profile = if (profileObj != null) {
                    MetaPhoneProfile(
                        maskedPhoneNumberId = profileObj.optString("maskedPhoneNumberId", secretsStatus.maskedPhoneNumberId),
                        verifiedName = profileObj.optString("verifiedName", "AnrivonTechX"),
                        displayPhoneNumber = profileObj.optString("displayPhoneNumber", ""),
                        qualityRating = profileObj.optString("qualityRating", "UNKNOWN"),
                    )
                } else {
                    null
                }
                val metaConnected = json.optBoolean("metaConnected", profile != null)
                val metaError = json.optString("metaError", "").trim()

                BackendStatusResponse(
                    healthOk = true,
                    healthLatencyMs = healthLatencyMs,
                    serviceName = json.optString("service", healthServiceName).trim(),
                    graphApiVersion = json.optString("graphApiVersion", "v21.0").trim(),
                    authenticatedAdmin = json.optString("authenticatedAdmin", "").trim(),
                    secretsStatus = secretsStatus,
                    missingSecrets = missingSecrets,
                    metaConnected = metaConnected,
                    metaProfile = profile,
                    metaError = metaError,
                )
            }
        }

    /**
     * Dispatches an outbound WhatsApp text message via `POST {gatewayBaseUrl}/api/whatsapp/messages`.
     * The backend signs and sends the request to Meta Graph API v21.0 using server-only secrets.
     */
    suspend fun sendTextMessage(
        gatewayBaseUrl: String,
        toPhoneNumber: String,
        bodyText: String,
    ): MetaSendResult = withContext(Dispatchers.IO) {
        val baseUrl = validateGatewayBaseUrl(gatewayBaseUrl).getOrElse {
            return@withContext MetaSendResult.NotConfigured(
                "WhatsApp Backend Gateway URL is not configured yet. Message saved in Cloud Firestore pending backend deployment."
            )
        }
        val cleanRecipient = WhatsAppAutomationLogic.normalizePhoneNumber(toPhoneNumber)
        if (cleanRecipient.length !in 10..15) {
            return@withContext MetaSendResult.Failed("Invalid recipient WhatsApp number.")
        }
        val cleanBody = bodyText.trim().take(4096)
        if (cleanBody.isBlank()) {
            return@withContext MetaSendResult.Failed("Message body cannot be empty.")
        }
        val idToken = requireAdminIdToken().getOrElse { err ->
            return@withContext MetaSendResult.Failed(err.localizedMessage ?: "Admin authentication required.")
        }

        val requestPayload = JSONObject().apply {
            put("toPhoneNumber", cleanRecipient)
            put("bodyText", cleanBody)
        }

        executeJsonRequest(
            method = "POST",
            endpoint = "$baseUrl/api/whatsapp/messages",
            bearerToken = idToken,
            bodyJson = requestPayload
        ).fold(
            onSuccess = { json ->
                val msgId = json.optString("metaMessageId", "")
                MetaSendResult.Sent(metaMessageId = msgId)
            },
            onFailure = { err ->
                val msg = err.localizedMessage ?: "Backend gateway dispatch failed."
                if (msg.contains("META_NOT_CONFIGURED", ignoreCase = true) ||
                    msg.contains("not configured", ignoreCase = true)
                ) {
                    MetaSendResult.NotConfigured(msg)
                } else {
                    MetaSendResult.Failed(msg)
                }
            }
        )
    }

    /**
     * Runs Meta Webhook GET handshake validation on the backend using server-side `WHATSAPP_WEBHOOK_VERIFY_TOKEN`.
     */
    suspend fun verifyWebhookHandshakeViaBackend(
        gatewayBaseUrl: String,
        mode: String,
        token: String,
        challenge: String,
    ): Result<WebhookVerificationResult> = withContext(Dispatchers.IO) {
        val baseUrl = validateGatewayBaseUrl(gatewayBaseUrl).getOrElse { return@withContext Result.failure(it) }
        val idToken = requireAdminIdToken().getOrElse { return@withContext Result.failure(it) }
        val body = JSONObject().apply {
            put("type", "handshake")
            put("mode", mode)
            put("token", token)
            put("challenge", challenge)
        }
        executeJsonRequest(
            method = "POST",
            endpoint = "$baseUrl/api/whatsapp/webhook/verify-test",
            bearerToken = idToken,
            bodyJson = body
        ).map { json ->
            WebhookVerificationResult(
                verified = json.optBoolean("verified", false),
                challenge = json.optString("challenge", ""),
                reason = json.optString("reason", ""),
            )
        }
    }

    /**
     * Runs Meta Webhook `X-Hub-Signature-256` HMAC-SHA256 verification on the backend using server-side `WHATSAPP_APP_SECRET`.
     */
    suspend fun verifyWebhookSignatureViaBackend(
        gatewayBaseUrl: String,
        rawPayload: String,
        signatureHeader: String,
    ): Result<WebhookVerificationResult> = withContext(Dispatchers.IO) {
        val baseUrl = validateGatewayBaseUrl(gatewayBaseUrl).getOrElse { return@withContext Result.failure(it) }
        val idToken = requireAdminIdToken().getOrElse { return@withContext Result.failure(it) }
        val body = JSONObject().apply {
            put("type", "signature")
            put("rawPayload", rawPayload)
            put("signatureHeader", signatureHeader)
        }
        executeJsonRequest(
            method = "POST",
            endpoint = "$baseUrl/api/whatsapp/webhook/verify-test",
            bearerToken = idToken,
            bodyJson = body
        ).map { json ->
            WebhookVerificationResult(
                verified = json.optBoolean("verified", false),
                challenge = "",
                reason = json.optString("reason", ""),
            )
        }
    }

    /**
     * Validates and parses an official Meta webhook JSON payload on the backend server
     * (enforcing server-side `X-Hub-Signature-256` verification when requested).
     */
    suspend fun ingestWebhookViaBackend(
        gatewayBaseUrl: String,
        rawPayload: String,
        signatureHeader: String?,
        verifySignature: Boolean,
    ): Result<List<IncomingWhatsAppEvent>> = withContext(Dispatchers.IO) {
        val baseUrl = validateGatewayBaseUrl(gatewayBaseUrl).getOrElse { return@withContext Result.failure(it) }
        val idToken = requireAdminIdToken().getOrElse { return@withContext Result.failure(it) }
        val body = JSONObject().apply {
            put("rawPayload", rawPayload)
            if (!signatureHeader.isNullOrBlank()) {
                put("signatureHeader", signatureHeader)
            }
            put("verifySignature", verifySignature)
        }
        executeJsonRequest(
            method = "POST",
            endpoint = "$baseUrl/api/whatsapp/webhook/ingest",
            bearerToken = idToken,
            bodyJson = body
        ).mapCatching { json ->
            val arr = json.optJSONArray("events") ?: return@mapCatching emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val from = obj.optString("fromPhoneNumber", "").trim()
                    val text = obj.optString("bodyText", "").trim()
                    if (from.isNotBlank() && text.isNotBlank()) {
                        add(
                            IncomingWhatsAppEvent(
                                metaMessageId = obj.optString("metaMessageId", ""),
                                fromPhoneNumber = from,
                                customerName = obj.optString("customerName", "WhatsApp Customer"),
                                bodyText = text,
                                timestampSeconds = obj.optLong("timestampSeconds", 0L),
                            )
                        )
                    }
                }
            }
        }
    }

    private fun executeJsonRequest(
        method: String,
        endpoint: String,
        bearerToken: String?,
        bodyJson: JSONObject?,
    ): Result<JSONObject> {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = false
                if (!bearerToken.isNullOrBlank()) {
                    setRequestProperty("Authorization", "Bearer $bearerToken")
                }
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
                val safeMessage = extractBackendError(rawBody, code)
                Result.failure(IllegalStateException(safeMessage))
            }
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    e.localizedMessage ?: "Failed to reach the AnrivonTechX WhatsApp Backend Gateway."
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

    private fun extractBackendError(rawBody: String, httpCode: Int): String {
        return runCatching {
            val json = JSONObject(rawBody)
            val code = json.optString("code", "").trim()
            val msg = json.optString("message", "").trim()
            when {
                code.isNotBlank() && msg.isNotBlank() -> "$code (HTTP $httpCode): $msg"
                msg.isNotBlank() -> "Backend error (HTTP $httpCode): $msg"
                else -> "WhatsApp Backend Gateway returned HTTP $httpCode"
            }
        }.getOrDefault("WhatsApp Backend Gateway returned HTTP $httpCode")
    }
}
