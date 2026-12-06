package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.TimeZone

enum class WhatsAppLanguage(val label: String) {
    ENGLISH("English"),
    HINDI("Hindi"),
    HINGLISH("Hinglish");

    companion object {
        fun fromRaw(raw: String): WhatsAppLanguage =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ENGLISH
    }
}

enum class WhatsAppAiPersonality(val label: String, val guidance: String) {
    PROFESSIONAL_CONSULTANT(
        label = "Professional Consultant",
        guidance = "Warm, consultative, clear and structured like a senior digital agency strategist."
    ),
    FRIENDLY_HINGLISH(
        label = "Friendly Hinglish Startup",
        guidance = "Approachable, modern Indian startup tone — effortlessly blending natural Hindi, Hinglish, and English."
    ),
    DIRECT_SALES(
        label = "Direct Sales & Lead Qualifier",
        guidance = "Focused on swiftly understanding project scope, budget in INR (₹), timeline, and capturing verified contact details."
    ),
    TECHNICAL_ARCHITECT(
        label = "Technical Architect",
        guidance = "Precise and solution-oriented, explaining websites, web apps, cloud databases, and AI chatbots clearly."
    );

    companion object {
        fun fromRaw(raw: String): WhatsAppAiPersonality =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PROFESSIONAL_CONSULTANT
    }
}

enum class WhatsAppConversationStatus(val label: String) {
    ACTIVE("AI Active"),
    HUMAN_TAKEOVER("Human Takeover"),
    RESOLVED("Resolved");

    companion object {
        fun fromRaw(raw: String): WhatsAppConversationStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

@Keep
@IgnoreExtraProperties
data class WhatsAppBotSettings(
    val autoReplyEnabled: Boolean = true,
    val autoLeadCapture: Boolean = true,
    val aiPersonality: String = WhatsAppAiPersonality.PROFESSIONAL_CONSULTANT.name,
    val systemInstructions: String =
        "Represent AnrivonTechX (founded by Ankit Gupta). Help visitors with websites, custom web apps, e-commerce, and AI chatbots. Always quote INR (₹) only, disclose extra costs transparently, and collect customer name, WhatsApp number, and project requirements.",
    val supportedLanguages: List<String> = listOf("ENGLISH", "HINDI", "HINGLISH"),
    val businessHoursEnabled: Boolean = false,
    val businessHoursStart: String = "09:30",
    val businessHoursEnd: String = "20:00",
    val businessTimezone: String = "Asia/Kolkata",
    val afterHoursMessage: String =
        "Namaste! Thank you for messaging AnrivonTechX. Our team is currently outside business hours, but our 24/7 AI assistant has logged your enquiry and our founder Ankit Gupta's team will follow up shortly.",
    val handoffKeywords: List<String> = listOf("human", "agent", "call me", "ankit", "manager", "owner", "baat karni"),
    val backendGatewayUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    companion object {
        fun defaultConfig(): WhatsAppBotSettings = WhatsAppBotSettings()
    }
}

@Keep
@IgnoreExtraProperties
data class WhatsAppConversation(
    @DocumentId val id: String = "",
    val phoneNumber: String = "",
    val customerName: String = "",
    val detectedLanguage: String = WhatsAppLanguage.ENGLISH.name,
    val status: String = WhatsAppConversationStatus.ACTIVE.name,
    val aiAutoReplyEnabled: Boolean = true,
    val unreadCount: Int = 0,
    val lastMessagePreview: String = "",
    val lastMessageRole: String = "CUSTOMER",
    val projectRequirements: String = "",
    val leadCaptured: Boolean = false,
    val linkedLeadId: String = "",
    val aiRepliesCount: Int = 0,
    val humanRepliesCount: Int = 0,
    val totalResponseLatencyMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val averageResponseMs: Long
        get() = if (aiRepliesCount > 0) totalResponseLatencyMs / aiRepliesCount else 0L
}

@Keep
@IgnoreExtraProperties
data class WhatsAppMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val sender: String = "CUSTOMER", // CUSTOMER | AI_BOT | HUMAN_AGENT
    val body: String = "",
    val detectedLanguage: String = WhatsAppLanguage.ENGLISH.name,
    val deliveryStatus: String = "RECEIVED", // RECEIVED | SENT_META_CLOUD | SAVED_CONFIG_PENDING | FAILED
    val metaMessageId: String = "",
    val responseLatencyMs: Long = 0L,
    val aiModelUsed: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WhatsAppKnowledgeEntry(
    @DocumentId val id: String = "",
    val category: String = "FAQ", // SERVICES | PRICING_INR | AI_CHATBOTS | SUPPORT | COMPANY_INFO | FAQ
    val question: String = "",
    val answer: String = "",
    val keywords: List<String> = emptyList(),
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class WhatsAppAnalyticsSummary(
    val totalConversations: Int = 0,
    val totalCustomers: Int = 0,
    val activeChats: Int = 0,
    val humanTakeoverChats: Int = 0,
    val resolvedChats: Int = 0,
    val whatsappLeadsCaptured: Int = 0,
    val totalAiReplies: Int = 0,
    val totalHumanReplies: Int = 0,
    val avgAiLatencyMs: Long = 0L,
    val englishCount: Int = 0,
    val hindiCount: Int = 0,
    val hinglishCount: Int = 0,
)

/**
 * Pure deterministic helpers for Hindi/English/Hinglish detection, business hours evaluation,
 * handoff detection, and real WhatsApp dashboard analytics — zero mock data.
 */
object WhatsAppAutomationLogic {
    private val HINGLISH_MARKERS = setOf(
        "kya", "hai", "hain", "chahiye", "kitna", "kaise", "bhai", "namaste",
        "banwana", "banwani", "paisa", "rupaye", "batao", "bataiye", "karna",
        "karni", "mera", "meri", "humara", "aapka", "website banwana", "price kitna",
        "baat", "jaldi", "samajh", "thik", "theek", "dhanyawad", "shukriya", "ji"
    )

    fun detectLanguage(message: String): WhatsAppLanguage {
        val text = message.trim()
        if (text.isEmpty()) return WhatsAppLanguage.ENGLISH
        // Devanagari Unicode block: U+0900..U+097F
        val hasDevanagari = text.any { ch -> ch in '\u0900'..'\u097F' }
        if (hasDevanagari) return WhatsAppLanguage.HINDI

        val lower = text.lowercase()
        val tokens = lower.split(Regex("[^a-z]+")).filter { it.isNotBlank() }
        val markerHits = tokens.count { it in HINGLISH_MARKERS }
        if (markerHits >= 2 || (markerHits == 1 && tokens.size <= 5)) {
            return WhatsAppLanguage.HINGLISH
        }
        return WhatsAppLanguage.ENGLISH
    }

    fun normalizePhoneNumber(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        return when {
            digits.length == 10 -> "91$digits"
            else -> digits
        }
    }

    fun shouldTriggerHumanHandoff(message: String, handoffKeywords: List<String>): Boolean {
        val lower = message.lowercase()
        return handoffKeywords
            .map { it.trim().lowercase() }
            .filter { it.length >= 2 }
            .any { kw -> kw in lower }
    }

    fun isWithinBusinessHours(
        settings: WhatsAppBotSettings,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (!settings.businessHoursEnabled) return true
        val startMins = parseTimeMinutes(settings.businessHoursStart) ?: return true
        val endMins = parseTimeMinutes(settings.businessHoursEnd) ?: return true
        val tz = TimeZone.getTimeZone(settings.businessTimezone.ifBlank { "Asia/Kolkata" })
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val currentMins = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return if (startMins <= endMins) {
            currentMins in startMins..endMins
        } else {
            currentMins >= startMins || currentMins <= endMins
        }
    }

    private fun parseTimeMinutes(hhMm: String): Int? {
        val parts = hhMm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun computeAnalytics(
        conversations: List<WhatsAppConversation>,
        whatsappLeads: List<LeadItem>,
    ): WhatsAppAnalyticsSummary {
        val distinctCustomers = conversations
            .map { normalizePhoneNumber(it.phoneNumber) }
            .filter { it.isNotBlank() }
            .toSet()
            .size
        val totalAiReplies = conversations.sumOf { it.aiRepliesCount }
        val totalHumanReplies = conversations.sumOf { it.humanRepliesCount }
        val totalLatency = conversations.sumOf { it.totalResponseLatencyMs }
        val avgLatency = if (totalAiReplies > 0) totalLatency / totalAiReplies else 0L
        val capturedLeads = maxOf(
            conversations.count { it.leadCaptured },
            whatsappLeads.count { it.source == "WHATSAPP_AI" }
        )

        return WhatsAppAnalyticsSummary(
            totalConversations = conversations.size,
            totalCustomers = distinctCustomers,
            activeChats = conversations.count { it.status == WhatsAppConversationStatus.ACTIVE.name },
            humanTakeoverChats = conversations.count { it.status == WhatsAppConversationStatus.HUMAN_TAKEOVER.name },
            resolvedChats = conversations.count { it.status == WhatsAppConversationStatus.RESOLVED.name },
            whatsappLeadsCaptured = capturedLeads,
            totalAiReplies = totalAiReplies,
            totalHumanReplies = totalHumanReplies,
            avgAiLatencyMs = avgLatency,
            englishCount = conversations.count { it.detectedLanguage == WhatsAppLanguage.ENGLISH.name },
            hindiCount = conversations.count { it.detectedLanguage == WhatsAppLanguage.HINDI.name },
            hinglishCount = conversations.count { it.detectedLanguage == WhatsAppLanguage.HINGLISH.name },
        )
    }
}
