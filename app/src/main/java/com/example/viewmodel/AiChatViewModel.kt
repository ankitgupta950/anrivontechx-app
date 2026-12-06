package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.CompanyStaticContent
import com.example.data.PricingPlanItem
import com.example.data.ProductItem
import com.example.data.SocialMediaConfig
import com.example.data.formatInr
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val AI_TAG = "AnrivonAiChatVM"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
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

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
)

sealed interface AiChatStatus {
    data object Idle : AiChatStatus
    data object Waiting : AiChatStatus
    data class Streaming(val partialText: String) : AiChatStatus
    data class Error(val message: String, val failedPrompt: String) : AiChatStatus
}

data class QuotationHandoffDraft(
    val matchedServices: List<String>,
    val requirementsSummary: String,
)

class AiChatViewModel : ViewModel() {

    private val _messages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val messages: StateFlow<List<AiChatMessage>> = _messages.asStateFlow()

    private val _status = MutableStateFlow<AiChatStatus>(AiChatStatus.Idle)
    val status: StateFlow<AiChatStatus> = _status.asStateFlow()

    private val chatHistory = mutableListOf<Content>()
    private var livePricingPlans: List<PricingPlanItem> = emptyList()
    private var liveProducts: List<ProductItem> = emptyList()
    private var socialConfig: SocialMediaConfig = SocialMediaConfig.defaultAnrivon()
    private var preferredLanguage: AppLanguage = AppLanguage.ENGLISH

    private var cachedPromptKey: String? = null
    private var cachedPrimaryModel: GenerativeModel? = null
    private var cachedFallbackModel: GenerativeModel? = null
    private var messageCounter = 0L

    fun syncCompanyContext(
        plans: List<PricingPlanItem>,
        products: List<ProductItem>,
        social: SocialMediaConfig,
        language: AppLanguage = AppLanguage.ENGLISH
    ) {
        livePricingPlans = plans.filter { it.published }
        liveProducts = products.filter { it.published }
        socialConfig = social
        preferredLanguage = language
    }

    private fun buildSystemPrompt(): String {
        val sb = StringBuilder()
        sb.appendLine("You are the official Sales & Support AI Assistant for ANRIVONTECHX.")
        val teamSummary = CompanyStaticContent.teamMembers.joinToString("; ") {
            "${it.fullName} — ${it.designation} (${it.department})"
        }
        sb.appendLine("Founder: ${CompanyStaticContent.FOUNDER_NAME} (${CompanyStaticContent.FOUNDER_DESIGNATION}).")
        if (teamSummary.isNotBlank()) {
            sb.appendLine("Current Pre-Launch Team Members: $teamSummary.")
        }
        sb.appendLine("Do NOT invent any other founder, co-founder, team member names, qualifications, certifications, experience, social links, or claim that the company has officially launched.")
        sb.appendLine("About Company: ${CompanyStaticContent.ABOUT_COMPANY_SUMMARY}")
        sb.appendLine("Vision: ${CompanyStaticContent.COMPANY_VISION}")
        sb.appendLine("Mission: ${CompanyStaticContent.COMPANY_MISSION}")
        sb.appendLine("Core Values: ${CompanyStaticContent.coreValues.joinToString(", ") { it.title }}.")
        sb.appendLine()
        sb.appendLine("STRICT RULES:")
        sb.appendLine("1. Currency: Always quote prices ONLY in Indian Rupees (INR, symbol ₹) using Indian number formatting (e.g., ₹25,000 or ₹1,25,000). NEVER quote USD ($) or any other currency.")
        sb.appendLine("2. Honesty: NEVER invent or claim company registration numbers, client counts, completed project numbers, testimonials, reviews, ratings, awards, revenue, other team members, unconfigured prices, or industry leadership. Present ANRIVONTECHX honestly as an ambitious technology startup earning trust through transparency and reliable execution.")
        sb.appendLine("3. Live Pricing Only: Quote ONLY published prices listed in the live database section below. Always clarify that listed starting prices are indicative, NOT guaranteed final quotations. If no fixed plans are published yet, do NOT guess or invent prices—guide the user to request a custom INR quotation.")
        sb.appendLine("4. Extra Costs Disclosure: Whenever discussing pricing or quotes, clearly mention that extra costs such as domain registration/renewal, hosting, ongoing maintenance, AI/LLM API usage, and third-party services (payment gateways, WhatsApp Business API, SMS/email) are billed separately as applicable.")
        sb.appendLine("5. Sales & Requirement Gathering: Help users choose the right services, ask clarifying questions about pages/features/timeline/integrations, and encourage them to submit a custom quotation request using the app's Get Quote tab (or tap 'Request Quotation from Chat').")
        sb.appendLine()
        sb.appendLine("OFFICIAL SERVICES (8):")
        CompanyStaticContent.services.forEach { svc ->
            sb.appendLine("- ${svc.title} (${svc.billingLabel}): ${svc.summary}")
        }
        sb.appendLine()
        sb.appendLine("PUBLISHED LIVE INR PRICING PLANS:")
        if (livePricingPlans.isNotEmpty()) {
            livePricingPlans.forEach { plan ->
                val priceStr = if (plan.effectivePriceInr > 0L) formatInr(plan.effectivePriceInr) else "Custom INR Quote"
                sb.appendLine("- ${plan.name}: $priceStr (${plan.billingCycle}) — ${plan.subtitle}")
            }
        } else {
            sb.appendLine("- No fixed INR pricing plans are published in the live catalog yet. Do NOT invent or assume prices; invite the user to request a custom INR quotation tailored to their project scope.")
        }
        if (liveProducts.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("PUBLISHED SOFTWARE SOLUTIONS (INR):")
            liveProducts.forEach { prod ->
                val parts = buildList {
                    if (prod.oneTimePrice > 0L) add("One-time ${formatInr(prod.oneTimePrice)}")
                    if (prod.monthlyPrice > 0L) add("Monthly ${formatInr(prod.monthlyPrice)}/mo")
                    if (prod.annualPrice > 0L) add("Annual ${formatInr(prod.annualPrice)}/yr")
                }.joinToString(" | ").ifBlank { "Custom INR Quotation" }
                sb.appendLine("- ${prod.name} (${prod.category}): ${prod.tagline}. $parts")
            }
        }
        sb.appendLine()
        sb.appendLine("EXTRA COSTS NOT INCLUDED IN BASE STARTING PRICES:")
        CompanyStaticContent.extraCostDisclosures.forEach { disclosure ->
            sb.appendLine("- $disclosure")
        }
        sb.appendLine()
        sb.appendLine("OFFICIAL CONTACT:")
        sb.appendLine("- Email: ${CompanyStaticContent.OFFICIAL_EMAIL}")
        sb.appendLine("- WhatsApp: +${socialConfig.whatsappCountryCode} ${socialConfig.whatsappPhone}")
        if (preferredLanguage == AppLanguage.HINDI) {
            sb.appendLine("- LANGUAGE: The user's app language is set to Hindi (हिंदी). Reply primarily in clear, polite, natural Hindi (Devanagari script) using standard tech terms where helpful, unless the user explicitly asks for English.")
        } else {
            sb.appendLine("- LANGUAGE: Reply in clear, professional English (or match Hindi if the user writes in Hindi).")
        }
        sb.appendLine("- Keep answers concise, structured, polite, and easy to read on a mobile phone.")
        return sb.toString()
    }

    private fun createModel(modelName: String, level: ThinkingLevel, systemPrompt: String): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content { text(systemPrompt) }
        )

    private fun resolveModels(): Pair<GenerativeModel, GenerativeModel> {
        val systemPrompt = buildSystemPrompt()
        if (cachedPromptKey == systemPrompt && cachedPrimaryModel != null && cachedFallbackModel != null) {
            return cachedPrimaryModel!! to cachedFallbackModel!!
        }
        // Lazily created only on first inference (after MainActivity.onCreate -> configureAppCheck)
        val primary = createModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemPrompt)
        val fallback = createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemPrompt)
        cachedPromptKey = systemPrompt
        cachedPrimaryModel = primary
        cachedFallbackModel = fallback
        return primary to fallback
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(AI_TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun sendMessage(rawInput: String) {
        val prompt = rawInput.trim()
        if (prompt.isEmpty()) return
        if (_status.value is AiChatStatus.Waiting || _status.value is AiChatStatus.Streaming) return

        val userMsg = AiChatMessage(
            id = "u_${++messageCounter}",
            isUser = true,
            text = prompt
        )
        _messages.value = _messages.value + userMsg
        _status.value = AiChatStatus.Waiting

        viewModelScope.launch {
            try {
                val (primary, fallback) = resolveModels()
                val historySnapshot = chatHistory.toList()

                val replyText = runWithFallback(primary, fallback) { model ->
                    _status.value = AiChatStatus.Waiting
                    val chat = model.startChat(history = historySnapshot)
                    val accumulated = StringBuilder()
                    chat.sendMessageStream(prompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            _status.value = AiChatStatus.Streaming(accumulated.toString())
                        }
                    }
                    accumulated.toString()
                }

                if (replyText.isNotBlank()) {
                    chatHistory.add(content("user") { text(prompt) })
                    chatHistory.add(content("model") { text(replyText) })
                    _messages.value = _messages.value + AiChatMessage(
                        id = "a_${++messageCounter}",
                        isUser = false,
                        text = replyText.trim()
                    )
                    _status.value = AiChatStatus.Idle
                } else {
                    _status.value = AiChatStatus.Error(
                        message = "The AI assistant returned an empty response. Please try again.",
                        failedPrompt = prompt
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(AI_TAG, "AI chat timed out after fallback attempt", e)
                _status.value = AiChatStatus.Error(
                    message = "The AI request timed out. Please check your internet connection and retry.",
                    failedPrompt = prompt
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(AI_TAG, "Firebase AI Logic chat failed", e)
                val friendly = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Unable to reach ANRIVONTECHX AI service. Verify network and Firebase AI Logic configuration."
                _status.value = AiChatStatus.Error(
                    message = friendly,
                    failedPrompt = prompt
                )
            }
        }
    }

    fun retryLastError() {
        val err = _status.value as? AiChatStatus.Error ?: return
        // Avoid duplicating the user message on retry: drop trailing identical user bubble before re-sending
        val current = _messages.value
        if (current.lastOrNull()?.isUser == true && current.last().text == err.failedPrompt) {
            _messages.value = current.dropLast(1)
        }
        _status.value = AiChatStatus.Idle
        sendMessage(err.failedPrompt)
    }

    fun dismissError() {
        if (_status.value is AiChatStatus.Error) {
            _status.value = AiChatStatus.Idle
        }
    }

    fun clearConversation() {
        chatHistory.clear()
        _messages.value = emptyList()
        _status.value = AiChatStatus.Idle
    }

    fun buildQuotationDraftFromChat(): QuotationHandoffDraft {
        val userTurns = _messages.value.filter { it.isUser }.map { it.text }
        val combinedLower = _messages.value.joinToString(" ") { it.text }.lowercase()
        val matched = mutableListOf<String>()

        if ("landing page" in combinedLower || "website development" in combinedLower) {
            matched.add("Website Development")
        }
        if ("business website" in combinedLower || "company website" in combinedLower) {
            matched.add("Business Websites")
        }
        if ("portfolio" in combinedLower) {
            matched.add("Portfolio Websites")
        }
        if ("e-commerce" in combinedLower || "ecommerce" in combinedLower || "online store" in combinedLower || "shop" in combinedLower) {
            matched.add("E-commerce")
        }
        if ("custom web" in combinedLower || "web app" in combinedLower || "dashboard" in combinedLower || "portal" in combinedLower || "dynamic" in combinedLower) {
            matched.add("Custom Web Applications")
        }
        if ("chatbot" in combinedLower || "ai bot" in combinedLower || "chat assistant" in combinedLower) {
            matched.add("AI Chatbots")
        }
        if ("automation" in combinedLower || "ai integration" in combinedLower || "workflow" in combinedLower) {
            matched.add("AI Integration and Automation")
        }
        if ("maintenance" in combinedLower || "support plan" in combinedLower) {
            matched.add("Website Maintenance")
        }

        val summary = if (userTurns.isEmpty()) {
            ""
        } else {
            "Requirements discussed with ANRIVONTECHX AI Assistant:\n" +
                userTurns.takeLast(5).joinToString("\n• ", prefix = "• ")
        }.take(1800)

        return QuotationHandoffDraft(
            matchedServices = matched.distinct().ifEmpty { listOf("Business Websites") },
            requirementsSummary = summary
        )
    }
}
