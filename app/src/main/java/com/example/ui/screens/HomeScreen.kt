package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Workspaces
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppStrings
import com.example.data.CompanyStaticContent
import com.example.data.PricingPlanItem
import com.example.data.ProductItem
import com.example.data.SiteContentConfig
import com.example.data.SocialMediaConfig
import com.example.data.formatInr
import com.example.ui.components.AnalyticsBarChartCard
import com.example.ui.components.BackendErrorCard
import com.example.ui.components.BarChartEntry
import com.example.ui.components.CompanyFooterSection
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SaasCardSkeleton
import com.example.ui.components.SaasGlassCard
import com.example.ui.components.SaasGradientButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.saasInteractive
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SaasCyan
import com.example.ui.theme.SaasCyanGlow
import com.example.ui.theme.SaasCyanLight
import com.example.ui.theme.SaasGradients
import com.example.ui.theme.SaasIndigo
import com.example.ui.theme.SaasIndigoDeep
import com.example.ui.theme.SaasMagenta
import com.example.ui.theme.SaasPink
import com.example.ui.theme.SaasPurple
import com.example.ui.theme.SaasRoyalBlue
import com.example.ui.theme.SaasRoyalBlueDeep
import com.example.ui.theme.StatusEmerald

@Composable
fun HomeScreen(
    userName: String,
    isAdmin: Boolean,
    products: List<ProductItem>,
    pricingPlans: List<PricingPlanItem> = emptyList(),
    productsLoading: Boolean = false,
    productsError: String?,
    socialConfig: SocialMediaConfig,
    siteContent: SiteContentConfig = SiteContentConfig.defaultContent(),
    projectsCount: Int = 0,
    quotationsCount: Int,
    activeSubscriptionsCount: Int,
    openTicketsCount: Int,
    demoRequestsCount: Int,
    onNavigateProducts: () -> Unit,
    onNavigateServices: () -> Unit,
    onNavigatePortfolio: () -> Unit,
    onNavigateAbout: () -> Unit,
    onNavigatePricing: () -> Unit,
    onNavigateGetQuote: () -> Unit,
    onNavigateAiChat: () -> Unit,
    onNavigateRequestDemo: (String?) -> Unit,
    onNavigateContact: () -> Unit,
    onNavigateClientPortal: () -> Unit,
    onNavigateSupport: () -> Unit,
    onNavigateAdmin: () -> Unit,
    onOpenGlobalSearch: () -> Unit = {},
    onOpenExternalUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = AppStrings.current()
    val featuredProducts = products.filter { it.featured }.ifEmpty { products.take(5) }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val shortcutColumns = if (maxWidth >= 680.dp) 3 else 2

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_screen"),
            contentPadding = PaddingValues(top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            // Optional Live Admin Announcement Banner
            if (siteContent.announcementBanner.isNotBlank()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        border = BorderStroke(1.dp, SaasPurple.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .testTag("home_announcement_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SaasGradients.primaryButton)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = siteContent.announcementBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // 1. Luminous Royal Blue -> Purple -> Cyan Hero Banner
            item {
                HeroShowcaseBanner(
                    userName = userName,
                    isAdmin = isAdmin,
                    heroHeadline = siteContent.heroHeadline,
                    heroSubtitle = siteContent.heroSubtitle,
                    onGetQuote = onNavigateGetQuote,
                    onAskAi = onNavigateAiChat
                )
            }

            // 1b. Glassmorphic Global Search Bar
            item {
                SaasGlassCard(
                    cornerRadius = 18.dp,
                    onClick = onOpenGlobalSearch,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("home_global_search_bar")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SaasGradients.primaryButton)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = strings.globalSearchTitle,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = strings.searchPlaceholder,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = strings.globalSearchTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // 2. Live Account & Agency Telemetry Strip (100% Real Data Only)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HeroStatTile(
                        value = "${CompanyStaticContent.services.size}",
                        label = "Services",
                        accent = SaasRoyalBlue,
                        secondaryAccent = SaasCyanGlow,
                        modifier = Modifier.weight(1f)
                    )
                    HeroStatTile(
                        value = "$quotationsCount",
                        label = "My Quotes",
                        accent = SaasPurple,
                        secondaryAccent = SaasMagenta,
                        modifier = Modifier.weight(1f)
                    )
                    HeroStatTile(
                        value = "${projectsCount + activeSubscriptionsCount}",
                        label = "Projects",
                        accent = SaasCyan,
                        secondaryAccent = SaasIndigo,
                        modifier = Modifier.weight(1f)
                    )
                    HeroStatTile(
                        value = "$openTicketsCount",
                        label = "Support",
                        accent = SaasPink,
                        secondaryAccent = SaasMagenta,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 2b. Interactive Live Workspace Activity Overview Chart (Strict Real Counts Only)
            item {
                val activeWorkItems = projectsCount + activeSubscriptionsCount
                AnalyticsBarChartCard(
                    title = "Live Workspace Telemetry",
                    subtitle = "Tap any column to inspect real counts across your ANRIVONTECHX workspace.",
                    entries = listOf(
                        BarChartEntry("Services", CompanyStaticContent.services.size.toFloat(), "${CompanyStaticContent.services.size}"),
                        BarChartEntry("Quotes", quotationsCount.toFloat(), "$quotationsCount"),
                        BarChartEntry("Projects", activeWorkItems.toFloat(), "$activeWorkItems"),
                        BarChartEntry("Demos", demoRequestsCount.toFloat(), "$demoRequestsCount"),
                        BarChartEntry("Support", openTicketsCount.toFloat(), "$openTicketsCount"),
                    ),
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .testTag("home_workspace_telemetry_chart")
                )
            }

            // 3. Complete Platform Quick Access Hub (Responsive 2-col Mobile / 3-col Tablet & Desktop)
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SectionHeader(
                        eyebrow = strings.quickActionsEyebrow,
                        title = strings.quickActionsTitle,
                        subtitle = "Live INR pricing plans, AI assistant, custom quotations, and client portal."
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    val moduleShortcuts = buildList {
                        add(ModuleTileData("AI Assistant", "Sales & Scope", Icons.Filled.AutoAwesome, onNavigateAiChat, "shortcut_ai_chat", accent = SaasMagenta, secondaryAccent = SaasPink, highlight = !isAdmin))
                        add(ModuleTileData("Get Quote (₹)", "INR Estimate", Icons.Filled.RequestQuote, onNavigateGetQuote, "shortcut_get_quote", accent = SaasIndigo, secondaryAccent = SaasPurple))
                        add(ModuleTileData("INR Pricing", if (pricingPlans.isNotEmpty()) "${pricingPlans.size} Live Plans" else "Custom INR", Icons.Filled.CurrencyRupee, onNavigatePricing, "shortcut_pricing", accent = SaasCyan, secondaryAccent = SaasRoyalBlue))
                        add(ModuleTileData("Our Services", "8 Web & AI", Icons.Filled.Build, onNavigateServices, "shortcut_services", accent = SaasRoyalBlue, secondaryAccent = SaasIndigo))
                        add(ModuleTileData("Products", "${products.size} Live", Icons.Filled.Apps, onNavigateProducts, "shortcut_products", accent = SaasPurple, secondaryAccent = SaasPink))
                        add(ModuleTileData("Client Portal", "Projects & Bills", Icons.Filled.Dashboard, onNavigateClientPortal, "shortcut_portal", accent = SaasCyan, secondaryAccent = SaasPurple))
                        add(ModuleTileData("Book Demo", "$demoRequestsCount Booked", Icons.Filled.CalendarMonth, { onNavigateRequestDemo(null) }, "shortcut_demo", accent = SaasPink, secondaryAccent = SaasMagenta))
                        add(ModuleTileData("Support", "$openTicketsCount Open", Icons.Filled.SupportAgent, onNavigateSupport, "shortcut_support", accent = StatusEmerald, secondaryAccent = SaasCyan))
                        add(ModuleTileData("Portfolio", "Verified Work", Icons.Filled.Workspaces, onNavigatePortfolio, "shortcut_portfolio", accent = SaasPurple, secondaryAccent = SaasIndigo))
                        add(ModuleTileData("About Us", "Honest Agency", Icons.Filled.Info, onNavigateAbout, "shortcut_about", accent = SaasCyan, secondaryAccent = SaasMagenta))
                        add(ModuleTileData("Contact Us", "WhatsApp & Form", Icons.Filled.Email, onNavigateContact, "shortcut_contact", accent = SaasRoyalBlue, secondaryAccent = SaasPink))
                        if (isAdmin) {
                            add(ModuleTileData("Admin Hub", "Control Plane", Icons.Filled.AdminPanelSettings, onNavigateAdmin, "shortcut_admin", accent = SaasMagenta, secondaryAccent = SaasPink, highlight = true))
                        }
                    }

                    moduleShortcuts.chunked(shortcutColumns).forEach { rowItems ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { item ->
                                ModuleShortcutCard(
                                    data = item,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(shortcutColumns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // 4. Live Published INR Pricing Plans (Strict Firestore Data Only)
            item {
                Column {
                    SectionHeader(
                        eyebrow = strings.livePackagesEyebrow,
                        title = strings.livePackagesTitle,
                        subtitle = "Live pricing plans in Indian Rupees (₹) — final quotations tailored to your requirements.",
                        modifier = Modifier.padding(horizontal = 16.dp),
                        trailing = {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(onClick = onNavigatePricing)
                                    .testTag("home_view_all_pricing")
                            ) {
                                Text(
                                    text = "View Pricing →",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    if (pricingPlans.isEmpty()) {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            EmptyStateCard(
                                title = "No Pricing Plans Published Yet",
                                description = "Request a transparent custom INR quotation tailored to your website, web application, or AI chatbot requirements.",
                                action = {
                                    SaasGradientButton(
                                        text = strings.getCustomQuote,
                                        onClick = onNavigateGetQuote,
                                        modifier = Modifier.testTag("home_empty_pricing_quote_btn")
                                    )
                                }
                            )
                        }
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(pricingPlans, key = { it.id.ifBlank { it.name } }) { plan ->
                                val interactionSource = remember { MutableInteractionSource() }
                                val isHovered by interactionSource.collectIsHoveredAsState()
                                val borderColor by animateColorAsState(
                                    targetValue = if (isHovered) SaasRoyalBlue.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                                    label = "pkgCardBorder"
                                )

                                Card(
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, borderColor),
                                    elevation = CardDefaults.cardElevation(defaultElevation = if (isHovered) 6.dp else 2.dp),
                                    modifier = Modifier
                                        .width(232.dp)
                                        .saasInteractive(interactionSource)
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = androidx.compose.material3.ripple(color = SaasRoyalBlue),
                                            onClick = onNavigateGetQuote
                                        )
                                ) {
                                    Column {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(4.dp)
                                                .background(if (plan.popular) SaasGradients.brandTri else SaasGradients.primaryButton)
                                        )
                                        Column(modifier = Modifier.padding(16.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = plan.billingCycle.replace('_', ' '),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.tertiary
                                                )
                                                if (plan.popular) {
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = MaterialTheme.colorScheme.secondaryContainer
                                                    ) {
                                                        Text(
                                                            text = "POPULAR",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = plan.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = if (plan.effectivePriceInr > 0L) formatInr(plan.effectivePriceInr) else "Custom INR",
                                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily),
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = plan.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Published Software Catalog (Shimmer Skeleton while loading, Live Firestore Only)
            if (productsLoading || featuredProducts.isNotEmpty() || productsError != null) {
                item {
                    Column {
                        SectionHeader(
                            eyebrow = "Software Catalog (INR)",
                            title = "Published Products",
                            subtitle = "Live ANRIVONTECHX software products configured in Cloud Firestore.",
                            modifier = Modifier.padding(horizontal = 16.dp),
                            trailing = {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(onClick = onNavigateProducts)
                                        .testTag("home_view_all_products")
                                ) {
                                    Text(
                                        text = "View All →",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        when {
                            productsLoading -> {
                                SaasCardSkeleton(modifier = Modifier.padding(horizontal = 16.dp))
                            }
                            productsError != null -> {
                                BackendErrorCard(
                                    title = "Product Catalog Unavailable",
                                    message = productsError,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                            else -> {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(featuredProducts, key = { it.id.ifBlank { it.code } }) { product ->
                                        FeaturedProductCard(
                                            product = product,
                                            onRequestDemo = { onNavigateRequestDemo(product.name) },
                                            onOpenCatalog = onNavigateProducts
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 6. Transparent Startup Promise Visual Card
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(166.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_enterprise_ecosystem_1796463521439),
                                contentDescription = stringResource(R.string.cd_ecosystem_visual),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(
                                                SaasRoyalBlueDeep.copy(alpha = 0.85f),
                                                SaasPurple.copy(alpha = 0.68f),
                                                SaasCyan.copy(alpha = 0.35f)
                                            )
                                        )
                                    )
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(18.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color.White.copy(alpha = 0.2f))
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = null,
                                        tint = SaasCyanLight,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Honest Scope & Transparent INR Quotes",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Transforming Ideas Into Digital Experiences",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(onClick = onNavigateAbout)
                                        .testTag("home_meet_founder_pill")
                                ) {
                                    Text(
                                        text = "About Us →",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = CompanyStaticContent.COMPANY_MISSION + " Every project starts with a transparent INR estimate and a clear written quotation.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                SaasGradientButton(
                                    text = "Get INR Quote",
                                    onClick = onNavigateGetQuote,
                                    modifier = Modifier.testTag("home_ecosystem_quote_btn")
                                )
                                OutlinedButton(
                                    onClick = onNavigateAiChat,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("home_ecosystem_ai_btn")
                                ) {
                                    Text("Ask AI Assistant", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            // 7. Official Company Footer with Social Media Channels
            item {
                CompanyFooterSection(
                    socialConfig = socialConfig,
                    onLaunchUrl = onOpenExternalUrl,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun HeroShowcaseBanner(
    userName: String,
    isAdmin: Boolean,
    heroHeadline: String,
    heroSubtitle: String,
    onGetQuote: () -> Unit,
    onAskAi: () -> Unit
) {
    val strings = AppStrings.current()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(SaasGradients.heroCard)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SaasCyanGlow.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.14f),
                        radius = size.maxDimension * 0.52f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SaasPink.copy(alpha = 0.48f), Color.Transparent),
                        center = Offset(size.width * 0.80f, size.height * 0.88f),
                        radius = size.maxDimension * 0.46f
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SaasMagenta.copy(alpha = 0.34f), Color.Transparent),
                        center = Offset(size.width * 0.10f, size.height * 0.85f),
                        radius = size.maxDimension * 0.40f
                    )
                )
            }
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_banner_1796463521445),
            contentDescription = stringResource(R.string.cd_hero_banner),
            contentScale = ContentScale.Crop,
            alpha = 0.18f,
            modifier = Modifier.matchParentSize()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, Brush.linearGradient(listOf(SaasCyanLight.copy(alpha = 0.65f), SaasPink.copy(alpha = 0.55f))))
            ) {
                Text(
                    text = if (isAdmin) "ADMIN WORKSPACE • INDIA (INR)" else "ANRIVONTECHX • GLOBAL WEB & AI",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = heroHeadline.ifBlank { "Building Smart Digital Solutions." },
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${strings.welcomePrefix} ${userName.substringBefore(' ').ifBlank { "Partner" }}. ${heroSubtitle.ifBlank { "Modern website development, AI-powered solutions, and transparent custom INR quotations." }}",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.92f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onGetQuote,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF5F3FF),
                        contentColor = SaasIndigoDeep
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 5.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("hero_get_quote_btn")
                ) {
                    Text(strings.getCustomQuote, fontWeight = FontWeight.ExtraBold)
                }
                OutlinedButton(
                    onClick = onAskAi,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.3.dp, SaasCyanLight.copy(alpha = 0.72f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = SaasPink.copy(alpha = 0.24f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("hero_ask_ai_btn")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = SaasCyanLight,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.askAiAssistant, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun HeroStatTile(
    value: String,
    label: String,
    accent: Color,
    secondaryAccent: Color = SaasMagenta,
    modifier: Modifier = Modifier
) {
    SaasGlassCard(
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(vertical = 13.dp, horizontal = 8.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Brush.horizontalGradient(listOf(accent, secondaryAccent)))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class ModuleTileData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
    val tag: String,
    val accent: Color = SaasRoyalBlue,
    val secondaryAccent: Color = SaasPurple,
    val highlight: Boolean = false
)

@Composable
private fun ModuleShortcutCard(
    data: ModuleTileData,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val borderBrush = if (data.highlight) {
        Brush.linearGradient(listOf(SaasCyanLight.copy(alpha = 0.65f), Color.White.copy(alpha = 0.45f)))
    } else {
        Brush.linearGradient(
            listOf(
                data.accent.copy(alpha = if (isHovered) 0.78f else 0.36f),
                data.secondaryAccent.copy(alpha = if (isHovered) 0.68f else 0.28f)
            )
        )
    }
    val shape = RoundedCornerShape(18.dp)

    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.1.dp, borderBrush),
        shadowElevation = if (data.highlight || isHovered) 7.dp else 3.dp,
        modifier = modifier
            .saasInteractive(interactionSource)
            .clip(shape)
            .background(
                if (data.highlight) {
                    SaasGradients.primaryButton
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                            data.accent.copy(alpha = 0.12f),
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f)
                        )
                    )
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(
                    color = if (data.highlight) Color.White else data.accent
                ),
                onClick = data.onClick
            )
            .testTag(data.tag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        if (data.highlight) {
                            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.14f)))
                        } else {
                            Brush.linearGradient(listOf(data.accent, data.secondaryAccent))
                        }
                    )
            ) {
                Icon(
                    imageVector = data.icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = data.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (data.highlight) Color.White else MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = data.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (data.highlight) Color.White.copy(alpha = 0.88f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun FeaturedProductCard(
    product: ProductItem,
    onRequestDemo: () -> Unit,
    onOpenCatalog: () -> Unit
) {
    val priceDisplay = when {
        product.oneTimePrice > 0L -> formatInr(product.oneTimePrice)
        product.monthlyPrice > 0L -> "${formatInr(product.monthlyPrice)}/mo"
        product.annualPrice > 0L -> "${formatInr(product.annualPrice)}/yr"
        else -> "Custom INR"
    }
    val interactionSource = remember { MutableInteractionSource() }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .width(272.dp)
            .saasInteractive(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = SaasRoyalBlue),
                onClick = onOpenCatalog
            )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.secondaryContainer
            ) {
                Text(
                    text = product.code.ifBlank { product.category },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = product.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(34.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = priceDisplay,
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = product.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                SaasGradientButton(
                    text = "Demo",
                    onClick = onRequestDemo,
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}
