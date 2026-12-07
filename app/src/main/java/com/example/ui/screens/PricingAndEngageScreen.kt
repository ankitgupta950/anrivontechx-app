package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CompanyStaticContent
import com.example.data.PricingPlanItem
import com.example.data.ProductItem
import com.example.data.SocialMediaConfig
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.data.formatInrStarting
import com.example.ui.components.BackendErrorCard
import com.example.ui.components.CompanyFooterSection
import com.example.ui.components.ContactSocialMediaSection
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FeatureBulletRow
import com.example.ui.components.SaasGradientButton
import com.example.ui.components.SaasListLoadingSkeleton
import com.example.ui.components.SaasSubTabBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.WhatsAppBrand
import com.example.ui.theme.AnrivonCyan
import com.example.ui.theme.AnrivonNavy
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SaasCyanLight
import com.example.ui.theme.SaasGradients
import com.example.ui.theme.SaasRoyalBlue
import com.example.ui.theme.SaasRoyalBlueDeep
import com.example.ui.theme.SaasTextPrimary
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusAmberBg

enum class EngageSubTab(val label: String) {
    PRICING("INR Pricing"),
    QUOTATION("Get Quote"),
    DEMO("Request Demo"),
    CONTACT("Contact Us")
}

@Composable
fun PricingAndEngageScreen(
    selectedSubTab: EngageSubTab,
    onSelectSubTab: (EngageSubTab) -> Unit,
    preselectedProduct: String?,
    preselectedInquirySubject: String?,
    preselectedQuoteServices: List<String>,
    preselectedQuoteNotes: String?,
    pricingPlans: List<PricingPlanItem>,
    pricingLoading: Boolean = false,
    pricingError: String?,
    products: List<ProductItem>,
    socialConfig: SocialMediaConfig,
    userProfile: UserProfile?,
    fallbackName: String,
    fallbackEmail: String,
    isBusy: Boolean,
    onSubmitQuotation: (
        clientName: String,
        clientEmail: String,
        clientPhone: String,
        companyName: String,
        selectedServices: List<String>,
        requirements: String,
        timeline: String,
        estimatedAmountInr: Long,
        includesExclusionsAck: Boolean
    ) -> Unit,
    onSubmitDemo: (String, String, String, String, String, String, String) -> Unit,
    onSubmitLead: (String, String, String, String, String, String, String) -> Unit,
    onSelectPackageForQuote: (String) -> Unit,
    onOpenAiAssistant: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        SaasSubTabBar(
            tabs = EngageSubTab.entries,
            selectedTab = selectedSubTab,
            labelOf = { it.label },
            testTagOf = { "engage_tab_${it.name.lowercase()}" },
            onSelect = onSelectSubTab
        )

        AnimatedContent(
            targetState = selectedSubTab,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) },
            label = "engageSubTab"
        ) { activeSubTab ->
            when (activeSubTab) {
                EngageSubTab.PRICING -> PricingPlansPane(
                    plans = pricingPlans,
                    pricingLoading = pricingLoading,
                    pricingError = pricingError,
                    onRequestQuoteForPackage = { pkgName ->
                        onSelectPackageForQuote(pkgName)
                        onSelectSubTab(EngageSubTab.QUOTATION)
                    },
                    onOpenCustomQuote = { onSelectSubTab(EngageSubTab.QUOTATION) },
                    onOpenAiAssistant = onOpenAiAssistant
                )

                EngageSubTab.QUOTATION -> QuotationEstimatorPane(
                    pricingPlans = pricingPlans,
                    preselectedServices = preselectedQuoteServices,
                    preselectedNotes = preselectedQuoteNotes,
                    userProfile = userProfile,
                    fallbackName = fallbackName,
                    fallbackEmail = fallbackEmail,
                    isBusy = isBusy,
                    onSubmitQuotation = onSubmitQuotation,
                    onOpenAiAssistant = onOpenAiAssistant
                )

                EngageSubTab.DEMO -> RequestDemoPane(
                    products = products,
                    preselectedProduct = preselectedProduct,
                    userProfile = userProfile,
                    fallbackName = fallbackName,
                    fallbackEmail = fallbackEmail,
                    isBusy = isBusy,
                    onSubmitDemo = onSubmitDemo
                )

                EngageSubTab.CONTACT -> ContactUsPane(
                    preselectedSubject = preselectedInquirySubject,
                    socialConfig = socialConfig,
                    userProfile = userProfile,
                    fallbackName = fallbackName,
                    fallbackEmail = fallbackEmail,
                    isBusy = isBusy,
                    onSubmitLead = onSubmitLead,
                    onOpenExternalUrl = onOpenExternalUrl
                )
            }
        }
    }
}

@Composable
private fun PricingPlansPane(
    plans: List<PricingPlanItem>,
    pricingLoading: Boolean,
    pricingError: String?,
    onRequestQuoteForPackage: (String) -> Unit,
    onOpenCustomQuote: () -> Unit,
    onOpenAiAssistant: () -> Unit
) {
    var cycleFilter by rememberSaveable { mutableStateOf("ALL") }
    val filtered = remember(plans, cycleFilter) {
        if (cycleFilter == "ALL") plans else plans.filter { it.billingCycle == cycleFilter }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                eyebrow = "Transparent Indian Startup Pricing (INR)",
                title = "Introductory Starting Prices",
                subtitle = "All amounts are in Indian Rupees (₹). Starting prices are indicative — request a custom quotation for your exact scope."
            )
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = StatusAmberBg,
                border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = StatusAmber,
                        modifier = Modifier.padding(top = 2.dp).size(18.dp)
                    )
                    Text(
                        text = "Indicative Starting Prices Only: Listed INR prices are starting points, not guaranteed final quotations. Final pricing is confirmed by our team after reviewing your requirements.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SaasTextPrimary
                    )
                }
            }
            if (plans.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("ALL", "STARTING_FROM", "ONE_TIME", "MONTHLY", "ANNUAL", "CUSTOM")) { cycle ->
                        FilterChip(
                            selected = cycleFilter == cycle,
                            onClick = { cycleFilter = cycle },
                            label = { Text(cycle.replace('_', ' ')) }
                        )
                    }
                }
            }
        }

        if (pricingLoading) {
            item {
                SaasListLoadingSkeleton(count = 3)
            }
        } else if (pricingError != null) {
            item {
                BackendErrorCard(
                    title = "Unable to Load Live Rate Card",
                    message = pricingError
                )
            }
        } else if (plans.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Pricing Plans Published Yet",
                    description = "No unconfigured pricing is shown here. Request a custom INR quotation tailored to your requirements or chat with our AI Assistant.",
                    action = {
                        SaasGradientButton(
                            text = "Request Custom Quote ₹",
                            onClick = onOpenCustomQuote,
                            modifier = Modifier.testTag("pricing_empty_custom_quote_btn")
                        )
                    }
                )
            }
        } else if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Packages in This Category",
                    description = "Select ALL to view all live INR packages published by ANRIVONTECHX."
                )
            }
        } else {
            items(filtered, key = { it.id.ifBlank { it.name } }) { plan ->
                IntroductoryPriceCard(
                    name = plan.name,
                    subtitle = plan.subtitle,
                    billingCycle = plan.billingCycle,
                    priceInr = plan.effectivePriceInr,
                    highlights = plan.highlights,
                    popular = plan.popular,
                    indicative = plan.indicative,
                    onRequestQuote = { onRequestQuoteForPackage(plan.name) }
                )
            }
        }

        // Extra Cost Disclosures Card (Mandatory transparency)
        item {
            ExtraCostDisclosureCard(
                onOpenCustomQuote = onOpenCustomQuote,
                onOpenAiAssistant = onOpenAiAssistant
            )
        }

        item { Spacer(modifier = Modifier.height(84.dp)) }
    }
}

@Composable
private fun IntroductoryPriceCard(
    name: String,
    subtitle: String,
    billingCycle: String,
    priceInr: Long,
    highlights: List<String>,
    popular: Boolean,
    indicative: Boolean,
    onRequestQuote: () -> Unit
) {
    val textPrimary = if (popular) Color.White else MaterialTheme.colorScheme.onSurface
    val textSecondary = if (popular) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
    val priceColor = if (popular) SaasCyanLight else MaterialTheme.colorScheme.primary
    val shape = RoundedCornerShape(22.dp)

    Card(
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (popular) Color.Transparent else MaterialTheme.colorScheme.surface
        ),
        border = if (popular) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = if (popular) 6.dp else 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .then(if (popular) Modifier.background(SaasGradients.heroCard) else Modifier)
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (indicative) "INDICATIVE STARTING PRICE" else billingCycle.replace('_', ' '),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (popular) SaasCyanLight else MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Bold
                )
                if (popular) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = SaasRoyalBlue, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("RECOMMENDED", style = MaterialTheme.typography.labelSmall, color = SaasRoyalBlueDeep, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(text = name, style = MaterialTheme.typography.headlineSmall, color = textPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = textSecondary)

            Spacer(modifier = Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = if (priceInr <= 0L) "Custom INR Quote" else formatInr(priceInr),
                    style = MaterialTheme.typography.displaySmall.copy(fontFamily = MonoFontFamily),
                    color = priceColor,
                    fontWeight = FontWeight.Bold
                )
                if (priceInr > 0L) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (billingCycle) {
                            "MONTHLY" -> "/ month (INR)"
                            "ANNUAL" -> "/ year (INR)"
                            "ONE_TIME" -> "one-time (INR)"
                            else -> "onwards (INR)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = textSecondary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            highlights.forEach { hl ->
                FeatureBulletRow(
                    text = hl,
                    tint = if (popular) SaasCyanLight else SaasRoyalBlue,
                    textColor = textPrimary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            if (popular) {
                Button(
                    onClick = onRequestQuote,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = SaasRoyalBlueDeep
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.RequestQuote, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Request Custom INR Quote", fontWeight = FontWeight.Bold)
                }
            } else {
                SaasGradientButton(
                    text = "Request Custom INR Quote",
                    icon = Icons.Filled.RequestQuote,
                    onClick = onRequestQuote,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ExtraCostDisclosureCard(
    onOpenCustomQuote: () -> Unit,
    onOpenAiAssistant: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("extra_cost_disclosure_card")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Transparent Extra Costs Disclosure",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Base introductory INR prices cover design & development only. The following items are billed separately as applicable:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            CompanyStaticContent.extraCostDisclosures.forEach { disclosure ->
                FeatureBulletRow(text = disclosure)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onOpenCustomQuote,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Custom Quote", color = Color.White)
                }
                OutlinedButton(
                    onClick = onOpenAiAssistant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ask AI")
                }
            }
        }
    }
}

@Composable
private fun QuotationEstimatorPane(
    pricingPlans: List<PricingPlanItem>,
    preselectedServices: List<String>,
    preselectedNotes: String?,
    userProfile: UserProfile?,
    fallbackName: String,
    fallbackEmail: String,
    isBusy: Boolean,
    onSubmitQuotation: (
        clientName: String,
        clientEmail: String,
        clientPhone: String,
        companyName: String,
        selectedServices: List<String>,
        requirements: String,
        timeline: String,
        estimatedAmountInr: Long,
        includesExclusionsAck: Boolean
    ) -> Unit,
    onOpenAiAssistant: () -> Unit
) {
    // Build selectable items strictly from live Firestore pricing plans + official service names (Custom INR Quote)
    val selectableItems = remember(pricingPlans) {
        val items = mutableListOf<Pair<String, Long>>()
        val seenLower = mutableSetOf<String>()
        pricingPlans.forEach { plan ->
            val cleanName = plan.name.trim()
            if (cleanName.isNotEmpty() && seenLower.add(cleanName.lowercase())) {
                items.add(cleanName to plan.effectivePriceInr)
            }
        }
        CompanyStaticContent.services.forEach { svc ->
            if (seenLower.add(svc.title.lowercase())) {
                items.add(svc.title to 0L)
            }
        }
        items
    }

    val selectedServices = remember { mutableStateListOf<String>() }
    var clientName by rememberSaveable { mutableStateOf(userProfile?.fullName?.ifBlank { fallbackName } ?: fallbackName) }
    var clientEmail by rememberSaveable { mutableStateOf(userProfile?.email?.ifBlank { fallbackEmail } ?: fallbackEmail) }
    var clientPhone by rememberSaveable { mutableStateOf(userProfile?.phone.orEmpty()) }
    var companyName by rememberSaveable { mutableStateOf(userProfile?.companyName.orEmpty()) }
    var timeline by rememberSaveable { mutableStateOf("2–4 weeks") }
    var requirements by rememberSaveable { mutableStateOf("") }
    var acknowledgedExclusions by rememberSaveable { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(preselectedServices, preselectedNotes, selectableItems) {
        if (preselectedServices.isNotEmpty()) {
            selectedServices.clear()
            preselectedServices.forEach { raw ->
                val matched = selectableItems.firstOrNull { it.first.equals(raw, ignoreCase = true) }?.first ?: raw
                if (matched !in selectedServices) selectedServices.add(matched)
            }
        }
        if (!preselectedNotes.isNullOrBlank()) {
            requirements = preselectedNotes
        }
    }

    val estimatedTotalInr = selectedServices.sumOf { selectedName ->
        selectableItems.firstOrNull { it.first == selectedName }?.second ?: 0L
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("quotation_estimator_pane")
    ) {
        item {
            SectionHeader(
                eyebrow = "Custom INR Quotation",
                title = "Estimate & Request Quotation",
                subtitle = "Select the services you need, share your requirements, and receive an admin-confirmed INR quotation in your Client Portal."
            )
        }

        // Service selection checklist
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "1. Select Services / Packages",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap any services to calculate an indicative INR starting estimate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    selectableItems.forEach { (serviceName, priceInr) ->
                        val checked = serviceName in selectedServices
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (checked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                            border = BorderStroke(
                                1.dp,
                                if (checked) AnrivonNavy else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (checked) selectedServices.remove(serviceName)
                                    else selectedServices.add(serviceName)
                                }
                                .testTag("quote_service_item_${serviceName.lowercase().replace(' ', '_')}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            if (isChecked && serviceName !in selectedServices) selectedServices.add(serviceName)
                                            else if (!isChecked) selectedServices.remove(serviceName)
                                        }
                                    )
                                    Text(
                                        text = serviceName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = if (priceInr > 0L) formatInrStarting(priceInr) else "Custom ₹",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                    color = AnrivonNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Indicative Estimate Summary Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SaasGradients.heroCard)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CurrencyRupee,
                            contentDescription = null,
                            tint = SaasCyanLight,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "INDICATIVE ESTIMATE (NOT FINAL QUOTATION)",
                            style = MaterialTheme.typography.labelSmall,
                            color = SaasCyanLight,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (selectedServices.isEmpty()) "Select services above"
                        else if (estimatedTotalInr > 0L) formatInrStarting(estimatedTotalInr)
                        else "Custom INR Scope",
                        style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Estimate vs Confirmed Quotation: This auto-calculated INR estimate is only an indicative starting range. An ANRIVONTECHX admin will review your requirements and issue a confirmed INR quotation in your Client Portal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }
        }

        // Requirements & Client Info Form
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "2. Project Details & Contact",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = clientName,
                        onValueChange = { clientName = it },
                        label = { Text("Full Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("quote_name_input")
                    )
                    OutlinedTextField(
                        value = clientEmail,
                        onValueChange = { clientEmail = it },
                        label = { Text("Email Address *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("quote_email_input")
                    )
                    OutlinedTextField(
                        value = clientPhone,
                        onValueChange = { clientPhone = it },
                        label = { Text("Phone / WhatsApp Number *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("quote_phone_input")
                    )
                    OutlinedTextField(
                        value = companyName,
                        onValueChange = { companyName = it },
                        label = { Text("Business / Startup Name (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("quote_company_input")
                    )
                    OutlinedTextField(
                        value = timeline,
                        onValueChange = { timeline = it },
                        label = { Text("Target Timeline (e.g. 2–4 weeks)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("quote_timeline_input")
                    )
                    OutlinedTextField(
                        value = requirements,
                        onValueChange = { requirements = it },
                        label = { Text("Project Requirements, Pages & Features *") },
                        placeholder = { Text("Describe pages needed, AI chatbot use case, payment gateway, integrations, etc.") },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth().testTag("quote_requirements_input")
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        verticalAlignment = Alignment.Top,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { acknowledgedExclusions = !acknowledgedExclusions }
                    ) {
                        Checkbox(
                            checked = acknowledgedExclusions,
                            onCheckedChange = { acknowledgedExclusions = it },
                            modifier = Modifier.testTag("quote_exclusions_checkbox")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "I understand this is an indicative INR estimate (not a guaranteed final quote) and excludes extra third-party costs such as domain, hosting, ongoing maintenance, AI API usage, and payment gateway/API fees.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    if (validationError != null) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    SaasGradientButton(
                        text = "Request Custom INR Quotation",
                        icon = Icons.Filled.RequestQuote,
                        enabled = !isBusy,
                        loading = isBusy,
                        onClick = {
                            val err = when {
                                selectedServices.isEmpty() -> "Please select at least one service above."
                                clientName.trim().length < 2 -> "Please enter your full name."
                                clientEmail.trim().length < 3 -> "Please enter a valid email address."
                                clientPhone.trim().length < 5 -> "Please enter a valid phone / WhatsApp number."
                                requirements.trim().length < 5 -> "Please describe your project requirements (5+ chars)."
                                !acknowledgedExclusions -> "Please tick the checkbox acknowledging extra cost exclusions."
                                else -> null
                            }
                            validationError = err
                            if (err == null) {
                                onSubmitQuotation(
                                    clientName,
                                    clientEmail,
                                    clientPhone,
                                    companyName,
                                    selectedServices.toList(),
                                    requirements,
                                    timeline,
                                    estimatedTotalInr,
                                    acknowledgedExclusions
                                )
                                requirements = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_quotation_button")
                    )

                    OutlinedButton(
                        onClick = onOpenAiAssistant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Need help scoping? Chat with ANRIVONTECHX AI")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(84.dp)) }
    }
}

@Composable
private fun RequestDemoPane(
    products: List<ProductItem>,
    preselectedProduct: String?,
    userProfile: UserProfile?,
    fallbackName: String,
    fallbackEmail: String,
    isBusy: Boolean,
    onSubmitDemo: (String, String, String, String, String, String, String) -> Unit
) {
    var fullName by rememberSaveable { mutableStateOf(userProfile?.fullName?.ifBlank { fallbackName } ?: fallbackName) }
    var email by rememberSaveable { mutableStateOf(userProfile?.email?.ifBlank { fallbackEmail } ?: fallbackEmail) }
    var companyName by rememberSaveable { mutableStateOf(userProfile?.companyName.orEmpty()) }
    var phone by rememberSaveable { mutableStateOf(userProfile?.phone.orEmpty()) }
    var selectedProduct by rememberSaveable {
        mutableStateOf(
            preselectedProduct ?: products.firstOrNull()?.name ?: "Business Website + AI Chatbot"
        )
    }
    var preferredDate by rememberSaveable { mutableStateOf("") }
    var notes by rememberSaveable { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(preselectedProduct) {
        if (!preselectedProduct.isNullOrBlank()) {
            selectedProduct = preselectedProduct
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                eyebrow = "Live Walkthrough",
                title = "Request a Consultation / Demo",
                subtitle = "Book a live walkthrough of our web development & AI chatbot capabilities. Track status in your Client Portal."
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val quickTopics = remember(products) {
                        val prodNames = products.map { it.name }.distinct()
                        if (prodNames.isNotEmpty()) prodNames
                        else CompanyStaticContent.services.map { it.title }
                    }
                    Text(
                        text = "Select Service or Product",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickTopics) { topic ->
                            FilterChip(
                                selected = selectedProduct == topic,
                                onClick = { selectedProduct = topic },
                                label = { Text(topic) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = selectedProduct,
                        onValueChange = { selectedProduct = it },
                        label = { Text("Service or Solution of Interest *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("demo_product_input")
                    )
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("demo_name_input")
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Work Email *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("demo_email_input")
                    )
                    OutlinedTextField(
                        value = companyName,
                        onValueChange = { companyName = it },
                        label = { Text("Business / Startup / Organization Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("demo_company_input")
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone / WhatsApp Number *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("demo_phone_input")
                    )
                    OutlinedTextField(
                        value = preferredDate,
                        onValueChange = { preferredDate = it },
                        label = { Text("Preferred Date (YYYY-MM-DD) *") },
                        leadingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("demo_date_input")
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Goals or Questions (Optional)") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("demo_notes_input")
                    )

                    if (validationError != null) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    SaasGradientButton(
                        text = "Book Demo Session",
                        icon = Icons.AutoMirrored.Filled.Send,
                        enabled = !isBusy,
                        loading = isBusy,
                        onClick = {
                            val err = when {
                                selectedProduct.trim().length < 2 -> "Please enter the service or solution name."
                                fullName.trim().length < 2 -> "Please enter your full name."
                                email.trim().length < 3 -> "Please enter a valid email."
                                companyName.trim().length < 2 -> "Please enter your organization name."
                                phone.trim().length < 5 -> "Please enter a valid phone number (5+ chars)."
                                preferredDate.trim().length < 4 -> "Please enter a preferred date (e.g. YYYY-MM-DD)."
                                else -> null
                            }
                            validationError = err
                            if (err == null) {
                                onSubmitDemo(fullName, email, companyName, phone, selectedProduct, preferredDate, notes)
                                notes = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_demo_button")
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(84.dp)) }
    }
}

@Composable
private fun ContactUsPane(
    preselectedSubject: String?,
    socialConfig: SocialMediaConfig,
    userProfile: UserProfile?,
    fallbackName: String,
    fallbackEmail: String,
    isBusy: Boolean,
    onSubmitLead: (String, String, String, String, String, String, String) -> Unit,
    onOpenExternalUrl: (String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(userProfile?.fullName?.ifBlank { fallbackName } ?: fallbackName) }
    var email by rememberSaveable { mutableStateOf(userProfile?.email?.ifBlank { fallbackEmail } ?: fallbackEmail) }
    var phone by rememberSaveable { mutableStateOf(userProfile?.phone.orEmpty()) }
    var company by rememberSaveable { mutableStateOf(userProfile?.companyName.orEmpty()) }
    var subject by rememberSaveable { mutableStateOf(preselectedSubject.orEmpty()) }
    var message by rememberSaveable { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(preselectedSubject) {
        if (!preselectedSubject.isNullOrBlank()) {
            subject = preselectedSubject
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                eyebrow = "Direct Startup Desk",
                title = "Contact ANRIVONTECHX",
                subtitle = "Reach our team directly via WhatsApp, email, or the enquiry form below. All enquiries sync to Cloud Firestore."
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SaasGradients.footerCard)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("ANRIVONTECHX — India", style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                onClickLabel = "Email ${CompanyStaticContent.OFFICIAL_EMAIL}",
                                onClick = {
                                    onOpenExternalUrl(
                                        CompanyStaticContent.buildMailtoUrl(
                                            subject = "AnrivonTechX Business Inquiry"
                                        )
                                    )
                                }
                            )
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 4.dp)
                            .testTag("contact_email_link")
                    ) {
                        Icon(Icons.Filled.MailOutline, contentDescription = "Email AnrivonTechX", tint = SaasCyanLight, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(CompanyStaticContent.OFFICIAL_EMAIL, style = MaterialTheme.typography.bodyMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                onClickLabel = "Open AnrivonTechX website",
                                onClick = { onOpenExternalUrl(CompanyStaticContent.OFFICIAL_WEBSITE) }
                            )
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 4.dp)
                    ) {
                        Icon(Icons.Filled.Language, contentDescription = "Open website", tint = SaasCyanLight, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(CompanyStaticContent.OFFICIAL_WEBSITE, style = MaterialTheme.typography.bodyMedium, color = SaasCyanLight)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { onOpenExternalUrl(socialConfig.buildWhatsAppLaunchUrl()) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppBrand,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("contact_whatsapp_cta_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Chat on WhatsApp (+${socialConfig.whatsappCountryCode} ${socialConfig.whatsappPhone})",
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            onOpenExternalUrl(
                                CompanyStaticContent.buildMailtoUrl(
                                    subject = "AnrivonTechX Business Inquiry"
                                )
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("contact_email_cta_btn")
                    ) {
                        Icon(Icons.Filled.MailOutline, contentDescription = null, tint = SaasCyanLight, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Email Us (${CompanyStaticContent.OFFICIAL_EMAIL})",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        item {
            ContactSocialMediaSection(
                socialConfig = socialConfig,
                onLaunchUrl = onOpenExternalUrl
            )
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Your Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("contact_name_input")
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("contact_email_input")
                    )
                    OutlinedTextField(
                        value = company,
                        onValueChange = { company = it },
                        label = { Text("Business / Startup Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone / WhatsApp Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("Subject *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("contact_subject_input")
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("How can ANRIVONTECHX help? *") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("contact_message_input")
                    )

                    if (validationError != null) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    SaasGradientButton(
                        text = "Send Inquiry",
                        icon = Icons.AutoMirrored.Filled.Send,
                        enabled = !isBusy,
                        loading = isBusy,
                        onClick = {
                            val err = when {
                                name.trim().length < 2 -> "Please enter your name."
                                email.trim().length < 3 -> "Please enter your email."
                                subject.trim().length < 2 -> "Please enter a subject."
                                message.trim().length < 5 -> "Please write a brief message (5+ chars)."
                                else -> null
                            }
                            validationError = err
                            if (err == null) {
                                val src = if (subject.contains("Service", ignoreCase = true)) "SERVICE_INQUIRY" else "CONTACT_FORM"
                                onSubmitLead(name, email, phone, company, subject, message, src)
                                message = ""
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("submit_contact_button")
                    )
                }
            }
        }
        item {
            CompanyFooterSection(
                socialConfig = socialConfig,
                onLaunchUrl = onOpenExternalUrl
            )
        }
        item { Spacer(modifier = Modifier.height(84.dp)) }
    }
}
