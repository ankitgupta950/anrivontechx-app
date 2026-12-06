package com.example.data

import org.json.JSONObject
import java.security.MessageDigest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class IncomingWhatsAppEvent(
    val metaMessageId: String,
    val fromPhoneNumber: String,
    val customerName: String,
    val bodyText: String,
    val timestampSeconds: Long,
)

data class WebhookVerificationResult(
    val verified: Boolean,
    val challenge: String = "",
    val reason: String = "",
)

/**
 * Official Meta WhatsApp Business Cloud API webhook security verifier and JSON payload parser.
 *
 * Implements:
 * 1. Constant-time GET handshake verification (`hub.mode == "subscribe"` + `hub.verify_token`).
 * 2. Constant-time HMAC-SHA256 `X-Hub-Signature-256` payload verification.
 * 3. Standard Meta WhatsApp Business Account (`whatsapp_business_account`) webhook JSON parsing.
 */
object WhatsAppWebhookProcessor {

    fun verifyWebhookHandshake(
        mode: String?,
        providedToken: String?,
        challenge: String?,
        expectedToken: String,
    ): WebhookVerificationResult {
        if (expectedToken.isBlank() || expectedToken.startsWith("YOUR_")) {
            return WebhookVerificationResult(
                verified = false,
                reason = "WHATSAPP_WEBHOOK_VERIFY_TOKEN is not configured in Secrets."
            )
        }
        if (mode != "subscribe") {
            return WebhookVerificationResult(
                verified = false,
                reason = "Invalid hub.mode (expected 'subscribe')."
            )
        }
        val cleanProvided = providedToken.orEmpty()
        val matched = MessageDigest.isEqual(
            cleanProvided.toByteArray(Charsets.UTF_8),
            expectedToken.toByteArray(Charsets.UTF_8)
        )
        return if (matched) {
            WebhookVerificationResult(
                verified = true,
                challenge = challenge.orEmpty(),
                reason = "Webhook verification handshake succeeded."
            )
        } else {
            WebhookVerificationResult(
                verified = false,
                reason = "Webhook verify_token mismatch."
            )
        }
    }

    fun computeHmacSha256Signature(rawPayload: String, appSecret: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(appSecret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val digest = mac.doFinal(rawPayload.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { byte -> "%02x".format(byte) }
        return "sha256=$hex"
    }

    fun verifyHmacSignature(
        rawPayload: String,
        signatureHeader: String?,
        appSecret: String,
    ): Boolean {
        if (signatureHeader.isNullOrBlank() || appSecret.isBlank() || appSecret.startsWith("YOUR_")) {
            return false
        }
        if (!signatureHeader.startsWith("sha256=")) return false
        val expected = computeHmacSha256Signature(rawPayload, appSecret)
        return MessageDigest.isEqual(
            signatureHeader.trim().toByteArray(Charsets.UTF_8),
            expected.toByteArray(Charsets.UTF_8)
        )
    }

    /**
     * Parses official Meta WhatsApp Business Cloud API webhook JSON into incoming customer text events.
     */
    fun parseMetaWebhookPayload(rawJson: String): Result<List<IncomingWhatsAppEvent>> {
        return try {
            val root = JSONObject(rawJson)
            val entries = root.optJSONArray("entry")
                ?: return Result.failure(IllegalArgumentException("Webhook JSON missing 'entry' array."))

            val events = mutableListOf<IncomingWhatsAppEvent>()
            for (i in 0 until entries.length()) {
                val entry = entries.optJSONObject(i) ?: continue
                val changes = entry.optJSONArray("changes") ?: continue
                for (j in 0 until changes.length()) {
                    val change = changes.optJSONObject(j) ?: continue
                    val value = change.optJSONObject("value") ?: continue

                    val contactNames = mutableMapOf<String, String>()
                    val contacts = value.optJSONArray("contacts")
                    if (contacts != null) {
                        for (c in 0 until contacts.length()) {
                            val contactObj = contacts.optJSONObject(c) ?: continue
                            val waId = contactObj.optString("wa_id", "").trim()
                            val profileName = contactObj.optJSONObject("profile")
                                ?.optString("name", "")
                                ?.trim()
                                .orEmpty()
                            if (waId.isNotBlank() && profileName.isNotBlank()) {
                                contactNames[waId] = profileName
                            }
                        }
                    }

                    val messages = value.optJSONArray("messages") ?: continue
                    for (m in 0 until messages.length()) {
                        val msgObj = messages.optJSONObject(m) ?: continue
                        val from = msgObj.optString("from", "").trim()
                        val msgId = msgObj.optString("id", "").trim()
                        val tsSec = msgObj.optString("timestamp", "0").toLongOrNull() ?: 0L
                        val type = msgObj.optString("type", "")
                        val body = when (type) {
                            "text" -> msgObj.optJSONObject("text")?.optString("body", "").orEmpty().trim()
                            "button" -> msgObj.optJSONObject("button")?.optString("text", "").orEmpty().trim()
                            "interactive" -> {
                                val interactive = msgObj.optJSONObject("interactive")
                                interactive?.optJSONObject("button_reply")?.optString("title", "")
                                    ?.ifBlank {
                                        interactive.optJSONObject("list_reply")?.optString("title", "")
                                    }.orEmpty().trim()
                            }
                            else -> ""
                        }
                        if (from.isNotBlank() && body.isNotBlank()) {
                            events.add(
                                IncomingWhatsAppEvent(
                                    metaMessageId = msgId,
                                    fromPhoneNumber = WhatsAppAutomationLogic.normalizePhoneNumber(from),
                                    customerName = contactNames[from].orEmpty().ifBlank { "WhatsApp Customer" },
                                    bodyText = body.take(4096),
                                    timestampSeconds = tsSec,
                                )
                            )
                        }
                    }
                }
            }
            Result.success(events)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Invalid Meta WhatsApp webhook JSON: ${e.localizedMessage}"))
        }
    }
}
