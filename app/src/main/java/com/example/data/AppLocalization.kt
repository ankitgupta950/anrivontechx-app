package com.example.data

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Supported application UI and AI Assistant languages.
 */
enum class AppLanguage(
    val code: String,
    val shortBadge: String,
    val nativeName: String
) {
    ENGLISH("en", "EN", "English"),
    HINDI("hi", "हिं", "हिंदी (Hindi)");

    fun toggle(): AppLanguage = if (this == ENGLISH) HINDI else ENGLISH
}

object LanguagePreferences {
    private const val PREF_NAME = "anrivon_ui_prefs"
    private const val KEY_LANGUAGE = "app_language"

    fun load(context: Context): AppLanguage {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_LANGUAGE, AppLanguage.ENGLISH.code)
        return AppLanguage.entries.firstOrNull { it.code == saved } ?: AppLanguage.ENGLISH
    }

    fun save(context: Context, language: AppLanguage) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, language.code)
            .apply()
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.ENGLISH }

/**
 * Bilingual English & Hindi UI copy for ANRIVONTECHX.
 * Provides consistent, natural Hindi and English strings without breaking any existing business logic.
 */
data class LocalizedCopy(
    val navHome: String,
    val navServices: String,
    val navPricing: String,
    val navAiChat: String,
    val navPortal: String,
    val navAdmin: String,
    val brandTagline: String,
    val searchPlaceholder: String,
    val globalSearchTitle: String,
    val globalSearchSubtitle: String,
    val searchEmptyTitle: String,
    val searchEmptyDesc: String,
    val clearSearch: String,
    val close: String,
    val welcomePrefix: String,
    val viewInrPricing: String,
    val askAiAssistant: String,
    val getCustomQuote: String,
    val quickActionsTitle: String,
    val quickActionsEyebrow: String,
    val livePackagesTitle: String,
    val livePackagesEyebrow: String,
    val exportPdf: String,
    val exportExcel: String,
    val markAllRead: String,
    val filterAll: String,
    val filterUnread: String,
    val languageSettingTitle: String,
    val languageSettingSubtitle: String,
    val appearanceTitle: String,
    val analyticsTitle: String,
    val analyticsEyebrow: String,
    val analyticsSubtitle: String,
    val timeframeAll: String,
    val timeframe30d: String,
    val timeframe90d: String,
    val timeframeYear: String,
    val collectionRateLabel: String,
    val quoteApprovalLabel: String,
    val avgInvoiceLabel: String,
    val revenueSplitTitle: String,
    val leadSourceTitle: String,
    val aiEmptyTitle: String,
    val aiEmptySubtitle: String,
    val aiInputPlaceholder: String,
    val aiQuoteHandoff: String,
    val noResultsFilter: String,
    val resetFilters: String,
    val sortNewest: String,
    val sortAmountHigh: String
)

object AppStrings {
    private val english = LocalizedCopy(
        navHome = "Home",
        navServices = "Services",
        navPricing = "Pricing ₹",
        navAiChat = "AI Chat",
        navPortal = "Portal",
        navAdmin = "Admin",
        brandTagline = "Innovate • Build • Grow",
        searchPlaceholder = "Search projects, invoices, services, leads...",
        globalSearchTitle = "Global Search",
        globalSearchSubtitle = "Instant live search across your ANRIVONTECHX workspace",
        searchEmptyTitle = "No Matching Records Found",
        searchEmptyDesc = "Try another keyword, invoice number, service name, or switch category filters.",
        clearSearch = "Clear",
        close = "Close",
        welcomePrefix = "Welcome,",
        viewInrPricing = "View INR Pricing",
        askAiAssistant = "Ask AI Assistant",
        getCustomQuote = "Get Quote ₹",
        quickActionsTitle = "Quick Navigation",
        quickActionsEyebrow = "Platform Shortcuts",
        livePackagesTitle = "Published INR Pricing Plans",
        livePackagesEyebrow = "Live Cloud Rate Card",
        exportPdf = "Export PDF",
        exportExcel = "Export Excel",
        markAllRead = "Mark All Read",
        filterAll = "All",
        filterUnread = "Unread",
        languageSettingTitle = "App & AI Language (भाषा)",
        languageSettingSubtitle = "Switch between English and Hindi across UI navigation and AI Assistant replies.",
        appearanceTitle = "App Appearance (Dark / Light Mode)",
        analyticsTitle = "Advanced Business Analytics",
        analyticsEyebrow = "SUPER ADMIN COMMAND CENTER (INR)",
        analyticsSubtitle = "100% genuine Cloud Firestore telemetry in INR (₹) with live timeframe filtering & exports.",
        timeframeAll = "All Time",
        timeframe30d = "30 Days",
        timeframe90d = "90 Days",
        timeframeYear = "This Year",
        collectionRateLabel = "Collection Rate",
        quoteApprovalLabel = "Quote Approval",
        avgInvoiceLabel = "Avg Invoice",
        revenueSplitTitle = "Revenue Composition (Paid vs Due ₹)",
        leadSourceTitle = "CRM Lead Sources",
        aiEmptyTitle = "Start a New Conversation",
        aiEmptySubtitle = "Ask about Website Development, AI Chatbots, live INR pricing plans, timelines, or custom quotations.",
        aiInputPlaceholder = "Ask about services, ₹ pricing, or project scope...",
        aiQuoteHandoff = "Request Custom INR Quotation from Chat",
        noResultsFilter = "No records match your current search or filter.",
        resetFilters = "Reset Filters",
        sortNewest = "Newest",
        sortAmountHigh = "Highest ₹"
    )

    private val hindi = LocalizedCopy(
        navHome = "होम",
        navServices = "सेवाएं",
        navPricing = "कीमतें ₹",
        navAiChat = "AI चैट",
        navPortal = "पोर्टल",
        navAdmin = "एडमिन",
        brandTagline = "नवाचार • निर्माण • विकास",
        searchPlaceholder = "प्रोजेक्ट, इनवॉइस, सेवाएं या लीड खोजें...",
        globalSearchTitle = "ग्लोबल सर्च",
        globalSearchSubtitle = "अपने पूरे ANRIVONTECHX वर्कस्पेस में तुरंत खोजें",
        searchEmptyTitle = "कोई रिकॉर्ड नहीं मिला",
        searchEmptyDesc = "कृपया दूसरा शब्द, इनवॉइस नंबर या सेवा का नाम खोजें या फ़िल्टर बदलें।",
        clearSearch = "साफ़ करें",
        close = "बंद करें",
        welcomePrefix = "नमस्ते,",
        viewInrPricing = "INR कीमतें देखें",
        askAiAssistant = "AI असिस्टेंट से पूछें",
        getCustomQuote = "कोटेशन पाएं ₹",
        quickActionsTitle = "त्वरित नेविगेशन",
        quickActionsEyebrow = "प्लेटफ़ॉर्म शॉर्टकट",
        livePackagesTitle = "प्रकाशित INR मूल्य योजनाएं",
        livePackagesEyebrow = "लाइव क्लाउड रेट कार्ड",
        exportPdf = "PDF एक्सपोर्ट",
        exportExcel = "Excel एक्सपोर्ट",
        markAllRead = "सभी पढ़ा चिह्नित करें",
        filterAll = "सभी",
        filterUnread = "अपठित",
        languageSettingTitle = "ऐप और AI भाषा (Language)",
        languageSettingSubtitle = "पूरे ऐप और AI असिस्टेंट के उत्तरों के लिए हिंदी या अंग्रेज़ी चुनें।",
        appearanceTitle = "ऐप थीम (डार्क / लाइट मोड)",
        analyticsTitle = "एडवांस्ड बिज़नेस एनालिटिक्स",
        analyticsEyebrow = "सुपर एडमिन कमांड सेंटर (INR)",
        analyticsSubtitle = "Cloud Firestore से 100% वास्तविक INR (₹) डेटा, टाइमफ्रेम फ़िल्टर और रिपोर्ट एक्सपोर्ट।",
        timeframeAll = "सभी समय",
        timeframe30d = "30 दिन",
        timeframe90d = "90 दिन",
        timeframeYear = "इस वर्ष",
        collectionRateLabel = "कलेक्शन दर",
        quoteApprovalLabel = "कोटेशन स्वीकृति",
        avgInvoiceLabel = "औसत इनवॉइस",
        revenueSplitTitle = "राजस्व विभाजन (प्राप्त बनाम बकाया ₹)",
        leadSourceTitle = "CRM लीड स्रोत",
        aiEmptyTitle = "नई बातचीत शुरू करें",
        aiEmptySubtitle = "वेबसाइट डेवलपमेंट, AI चैटबॉट, लाइव INR योजनाओं, समय-सीमा या कस्टम कोटेशन के बारे में पूछें।",
        aiInputPlaceholder = "सेवाओं, ₹ कीमतों या प्रोजेक्ट के बारे में पूछें...",
        aiQuoteHandoff = "चैट से कस्टम INR कोटेशन भेजें",
        noResultsFilter = "आपकी खोज या फ़िल्टर से कोई रिकॉर्ड मेल नहीं खाता।",
        resetFilters = "फ़िल्टर रीसेट करें",
        sortNewest = "नवीनतम",
        sortAmountHigh = "अधिकतम ₹"
    )

    fun forLanguage(language: AppLanguage): LocalizedCopy =
        if (language == AppLanguage.HINDI) hindi else english

    @Composable
    fun current(): LocalizedCopy = forLanguage(LocalAppLanguage.current)
}
