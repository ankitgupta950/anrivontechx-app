package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val WA_AI_TAG = "WhatsAppAiEngine"
private const val WA_PRIMARY_TIMEOUT_MS = 25_000L
private const val WA_FALLBACK_TIMEOUT_MS = 35_000L

private val WA_TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val WA_NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val WA_TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class WhatsAppAiReplyResult(
    val replyText: String,
    val detectedLanguage: WhatsAppLanguage,
    val intent: String,
    val extractedCustomerName: String,
    val extractedRequirements: String,
    val shouldCaptureLead: Boolean,
    val needsHumanTakeover: Boolean,
    val modelUsed: String,
    val latencyMs: Long,
)

/**
 * Real Gemini-powered WhatsApp AI Chatbot Engine via Firebase AI Logic (`Firebase.ai`).
 *
 * - Supports natural Hindi, English, and Hinglish replies with multi-turn context.
 * - Grounded dynamically in live Firestore `WhatsAppBotSettings`, `WhatsAppKnowledgeEntry` FAQs,
 *   live INR `PricingPlanItem` plans, live `ProductItem` solutions, and Founder Ankit Gupta info.
 * - Uses structured JSON output (`Schema.obj`) via streaming (`generateContentStream`) with
 *   automatic split-timeout failover (`gemini-4-hydrogen` LOW -> `gemini-3.5-flash-lite` MINIMAL).
 * - Zero hardcoded mock fallback answers: failures propagate authentically as `Result.failure`.
 */
class WhatsAppAiEngine {

    private val replySchema = Schema.obj(
        properties = mapOf(
            "replyText" to Schema.string(
                description = "Natural, helpful WhatsApp reply matching the customer's language (English, Hindi Devanagari, or Hinglish). Quote INR (₹) only."
            ),
            "detectedLanguage" to Schema.enumeration(
                values = listOf("ENGLISH", "HINDI", "HINGLISH"),
                description = "Language used by the customer."
            ),
            "intent" to Schema.enumeration(
                values = listOf("SALES_LEAD", "PRICING", "SUPPORT", "FAQ", "HUMAN_HANDOFF", "GENERAL"),
                description = "Primary customer intent."
            ),
            "extractedCustomerName" to Schema.string(
                description = "Customer's real name if mentioned in the conversation, else empty string."
            ),
            "extractedRequirements" to Schema.string(
                description = "Concise summary of customer's project requirements (website type, AI chatbot, features, timeline, budget in INR) if mentioned, else empty string."
            ),
            "shouldCaptureLead" to Schema.boolean(
                description = "True if the customer expressed genuine interest in hiring AnrivonTechX, requesting a website/app/AI chatbot, or asking for a quote."
            ),
            "needsHumanTakeover" to Schema.boolean(
                description = "True if the customer explicitly asks to speak with a human agent, founder Ankit Gupta, or requests a live phone call."
            ),
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = replySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel, systemPrompt: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = buildConfig(level),
            systemInstruction = content { text(systemPrompt) }
        )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || WA_NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return WA_TRANSIENT_HTTP_REGEX.containsMatchIn(msg) ||
                WA_TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    fun buildWhatsAppSystemPrompt(
        settings: WhatsAppBotSettings,
        knowledgeBase: List<WhatsAppKnowledgeEntry>,
        pricingPlans: List<PricingPlanItem>,
        products: List<ProductItem>,
        socialConfig: SocialMediaConfig,
    ): String {
        val personality = WhatsAppAiPersonality.fromRaw(settings.aiPersonality)
        val sb = StringBuilder()
        sb.appendLine("You are the official 24/7 AI WhatsApp Business Assistant for AnrivonTechX.")
        val teamSummary = CompanyStaticContent.teamMembers.joinToString("; ") {
            "${it.fullName} — ${it.designation} (${it.department})"
        }
        sb.appendLine("Founder: ${CompanyStaticContent.FOUNDER_NAME} (${CompanyStaticContent.FOUNDER_DESIGNATION}).")
        if (teamSummary.isNotBlank()) {
            sb.appendLine("Current Pre-Launch Team Members: $teamSummary.")
        }
        sb.appendLine("Never invent other founders, team member names, qualifications, certifications, experience, social links, or claim that the company has officially launched.")
        sb.appendLine("Industry: Technology, Web Development, Custom Software & AI Solutions.")
        sb.appendLine("Tagline: ${CompanyStaticContent.COMPANY_TAGLINE}")
        sb.appendLine("Personality: ${personality.label} — ${personality.guidance}")
        sb.appendLine()
        sb.appendLine("ADMIN CUSTOM INSTRUCTIONS:")
        sb.appendLine(settings.systemInstructions.ifBlank { "Assist customers politely and qualify project leads in INR (₹)." })
        sb.appendLine()
        sb.appendLine("MANDATORY WHATSAPP RULES:")
        sb.appendLine("1. Language Fluency: Understand and reply naturally in the customer's exact language — English, Hindi (Devanagari), or Hinglish (Romanized Hindi + English). Keep WhatsApp messages crisp, scannable, human-like, and warm.")
        sb.appendLine("2. Currency: Quote ALL amounts strictly in Indian Rupees (INR, ₹) using Indian formatting (e.g. ₹4,999 or ₹1,25,000). Never use USD ($).")
        sb.appendLine("3. Honesty & Transparency: Never fabricate client counts, completed project stats, testimonials, ratings, or unconfigured prices. Always note that extra costs (domain, hosting, maintenance, AI API usage, third-party services) are billed separately as applicable.")
        sb.appendLine("4. Lead Qualification: Politely ask for the customer's name and project requirements (service type, features, timeline) if not already shared so AnrivonTechX can prepare an accurate INR quotation.")
        sb.appendLine("5. Human Takeover: If the customer asks for a human agent, a call, or founder Ankit Gupta, acknowledge warmly and set needsHumanTakeover=true.")
        sb.appendLine()
        sb.appendLine("OFFICIAL SERVICES:")
        CompanyStaticContent.services.forEach { svc ->
            sb.appendLine("- ${svc.title}: ${svc.summary}")
        }
        sb.appendLine()
        sb.appendLine("LIVE PUBLISHED INR PRICING PLANS:")
        val publishedPlans = pricingPlans.filter { it.published }
        if (publishedPlans.isEmpty()) {
            sb.appendLine("- No fixed starting plans published yet. Do NOT invent prices; invite the customer to share requirements for a custom INR quotation.")
        } else {
            publishedPlans.forEach { plan ->
                val priceLabel = if (plan.effectivePriceInr > 0L) formatInr(plan.effectivePriceInr) else "Custom INR Quote"
                sb.appendLine("- ${plan.name}: $priceLabel (${plan.billingCycle}) — ${plan.subtitle}")
            }
        }
        val publishedProducts = products.filter { it.published }
        if (publishedProducts.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("LIVE SOFTWARE SOLUTIONS (INR):")
            publishedProducts.forEach { prod ->
                val parts = buildList {
                    if (prod.oneTimePrice > 0L) add("One-time ${formatInr(prod.oneTimePrice)}")
                    if (prod.monthlyPrice > 0L) add("Monthly ${formatInr(prod.monthlyPrice)}/mo")
                    if (prod.annualPrice > 0L) add("Annual ${formatInr(prod.annualPrice)}/yr")
                }.joinToString(" | ").ifBlank { "Custom INR Quote" }
                sb.appendLine("- ${prod.name}: ${prod.tagline} ($parts)")
            }
        }
        val activeKnowledge = knowledgeBase.filter { it.active }
        if (activeKnowledge.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("COMPANY KNOWLEDGE BASE & FAQS (AUTHORITATIVE):")
            activeKnowledge.take(30).forEach { entry ->
                sb.appendLine("Q [${entry.category}]: ${entry.question}")
                sb.appendLine("A: ${entry.answer}")
            }
        }
        sb.appendLine()
        sb.appendLine("OFFICIAL CONTACT: ${CompanyStaticContent.OFFICIAL_EMAIL} | WhatsApp +${socialConfig.whatsappCountryCode} ${socialConfig.whatsappPhone}")
        return sb.toString()
    }

    /**
     * Generates a structured, real Gemini WhatsApp reply grounded in live Firestore history & company data.
     */
    suspend fun generateWhatsAppReply(
        customerName: String,
        customerPhone: String,
        incomingMessage: String,
        recentMessages: List<WhatsAppMessage>,
        settings: WhatsAppBotSettings,
        knowledgeBase: List<WhatsAppKnowledgeEntry>,
        pricingPlans: List<PricingPlanItem>,
        products: List<ProductItem>,
        socialConfig: SocialMediaConfig,
    ): Result<WhatsAppAiReplyResult> {
        val startedAt = System.currentTimeMillis()
        val systemPrompt = buildWhatsAppSystemPrompt(
            settings = settings,
            knowledgeBase = knowledgeBase,
            pricingPlans = pricingPlans,
            products = products,
            socialConfig = socialConfig
        )

        val promptBuilder = StringBuilder()
        promptBuilder.appendLine("CUSTOMER PROFILE:")
        promptBuilder.appendLine("- Name: ${customerName.ifBlank { "Unknown" }}")
        promptBuilder.appendLine("- WhatsApp Number: +$customerPhone")
        if (recentMessages.isNotEmpty()) {
            promptBuilder.appendLine()
            promptBuilder.appendLine("RECENT CONVERSATION HISTORY (oldest to newest):")
            recentMessages.takeLast(12).forEach { msg ->
                val roleLabel = when (msg.sender) {
                    "CUSTOMER" -> "Customer"
                    "AI_BOT" -> "AnrivonTechX AI"
                    else -> "Human Agent"
                }
                promptBuilder.appendLine("$roleLabel: ${msg.body}")
            }
        }
        promptBuilder.appendLine()
        promptBuilder.appendLine("LATEST CUSTOMER WHATSAPP MESSAGE:")
        promptBuilder.appendLine(incomingMessage.trim())
        val finalPrompt = promptBuilder.toString()

        val primaryModel = createModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt)
        val fallbackModel = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)

        return try {
            val (rawJson, usedModel) = try {
                val jsonStr = withTimeout(WA_PRIMARY_TIMEOUT_MS) {
                    streamText(primaryModel, finalPrompt)
                }
                jsonStr to "gemini-4-hydrogen"
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                Log.w(WA_AI_TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
                val jsonStr = withTimeout(WA_FALLBACK_TIMEOUT_MS) {
                    streamText(fallbackModel, finalPrompt)
                }
                jsonStr to "gemini-3.5-flash-lite"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientFailure(e)) throw e
                Log.w(WA_AI_TAG, "Primary model transient failure; failing over to gemini-3.5-flash-lite", e)
                val jsonStr = withTimeout(WA_FALLBACK_TIMEOUT_MS) {
                    streamText(fallbackModel, finalPrompt)
                }
                jsonStr to "gemini-3.5-flash-lite"
            }

            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty WhatsApp response."))
            }
            val parsed = JSONObject(rawJson)
            val replyText = parsed.optString("replyText", "").trim()
            if (replyText.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned blank replyText."))
            }
            val lang = WhatsAppLanguage.fromRaw(
                parsed.optString("detectedLanguage", WhatsAppAutomationLogic.detectLanguage(incomingMessage).name)
            )
            val latencyMs = (System.currentTimeMillis() - startedAt).coerceAtLeast(1L)

            Result.success(
                WhatsAppAiReplyResult(
                    replyText = replyText.take(4096),
                    detectedLanguage = lang,
                    intent = parsed.optString("intent", "GENERAL"),
                    extractedCustomerName = parsed.optString("extractedCustomerName", "").trim().take(100),
                    extractedRequirements = parsed.optString("extractedRequirements", "").trim().take(1500),
                    shouldCaptureLead = parsed.optBoolean("shouldCaptureLead", false),
                    needsHumanTakeover = parsed.optBoolean("needsHumanTakeover", false) ||
                        WhatsAppAutomationLogic.shouldTriggerHumanHandoff(incomingMessage, settings.handoffKeywords),
                    modelUsed = usedModel,
                    latencyMs = latencyMs,
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(WA_AI_TAG, "WhatsApp AI generation timed out", e)
            Result.failure(IllegalStateException("AI response timed out. Please retry."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(WA_AI_TAG, "WhatsApp AI generation failed", e)
            Result.failure(
                IllegalStateException(e.localizedMessage ?: "Failed to generate Gemini WhatsApp reply.")
            )
        }
    }

    private suspend fun streamText(model: GenerativeModel, prompt: String): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
            }
        }
        return buffer.toString()
    }
}
