package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CompanyStaticContent
import com.example.data.ProductItem
import com.example.data.SocialMediaConfig
import com.example.data.formatInr
import com.example.ui.components.BackendErrorCard
import com.example.ui.components.CompanyFooterSection
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FeatureBulletRow
import com.example.ui.components.SaasGradientButton
import com.example.ui.components.SaasListLoadingSkeleton
import com.example.ui.components.SaasSubTabBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SaasCyanLight
import com.example.ui.theme.SaasGradients
import com.example.ui.theme.SaasRoyalBlue

enum class SolutionsSubTab(val label: String) {
    SERVICES("Services"),
    PRODUCTS("Products"),
    PORTFOLIO("Portfolio"),
    ABOUT("About")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SolutionsScreen(
    selectedSubTab: SolutionsSubTab,
    onSelectSubTab: (SolutionsSubTab) -> Unit,
    products: List<ProductItem>,
    productsLoading: Boolean = false,
    productsError: String?,
    socialConfig: SocialMediaConfig,
    onRequestDemoForProduct: (String) -> Unit,
    onRequestQuoteForService: (String) -> Unit,
    onInquireService: (String) -> Unit,
    onNavigatePricing: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onFeedback: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var expandedProductId by rememberSaveable { mutableStateOf<String?>(null) }

    val categories = remember(products) {
        listOf("All") + products.map { it.category }.distinct().sorted()
    }
    val filteredProducts = remember(products, searchQuery, selectedCategory) {
        products.filter { product ->
            val matchCat = selectedCategory == "All" || product.category.equals(selectedCategory, ignoreCase = true)
            val q = searchQuery.trim()
            val matchQuery = q.isEmpty() ||
                product.name.contains(q, ignoreCase = true) ||
                product.code.contains(q, ignoreCase = true) ||
                product.tagline.contains(q, ignoreCase = true) ||
                product.features.any { it.contains(q, ignoreCase = true) }
            matchCat && matchQuery
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        SaasSubTabBar(
            tabs = SolutionsSubTab.entries,
            selectedTab = selectedSubTab,
            labelOf = { it.label },
            testTagOf = { "solutions_tab_${it.name.lowercase()}" },
            onSelect = onSelectSubTab
        )

        AnimatedContent(
            targetState = selectedSubTab,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(130)) },
            label = "solutionsSubTab"
        ) { activeSubTab ->
            when (activeSubTab) {
            SolutionsSubTab.SERVICES -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        SectionHeader(
                            eyebrow = "Web Development & AI Agency",
                            title = "Our Services (${CompanyStaticContent.services.size})",
                            subtitle = "Practical websites, custom web apps, and AI chatbot solutions with transparent starting INR estimates."
                        )
                    }
                    items(CompanyStaticContent.services, key = { it.id }) { service ->
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = service.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer
                                    ) {
                                        Text(
                                            text = service.billingLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = service.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    service.deliverables.forEach { deliv ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = deliv,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SaasGradientButton(
                                        text = "Get INR Quote",
                                        onClick = { onRequestQuoteForService(service.title) },
                                        cornerRadius = 12.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("service_quote_btn_${service.id}")
                                    )
                                    OutlinedButton(
                                        onClick = { onInquireService(service.title) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                    ) {
                                        Text("Enquire", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }

            SolutionsSubTab.PRODUCTS -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        SectionHeader(
                            eyebrow = "Live Software Catalog (INR)",
                            title = "Software Products (${products.size})",
                            subtitle = "Published software offerings managed in Cloud Firestore with Indian Rupee pricing."
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search published products...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("products_search_input")
                        )
                        if (categories.size > 1) {
                            Spacer(modifier = Modifier.height(10.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(categories) { cat ->
                                    FilterChip(
                                        selected = selectedCategory == cat,
                                        onClick = { selectedCategory = cat },
                                        label = { Text(cat) }
                                    )
                                }
                            }
                        }
                    }

                    if (productsLoading) {
                        item {
                            SaasListLoadingSkeleton(count = 3)
                        }
                    } else if (productsError != null) {
                        item {
                            BackendErrorCard(
                                title = "Unable to Load Products",
                                message = productsError
                            )
                        }
                    } else if (products.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Products Published Yet",
                                description = "Custom software products published by ANRIVONTECHX admins in Cloud Firestore will appear here. Meanwhile, explore our 8 services or request a custom INR quotation.",
                                action = {
                                    SaasGradientButton(
                                        text = "Request Custom INR Quote",
                                        onClick = { onRequestQuoteForService("Custom Web Applications") }
                                    )
                                }
                            )
                        }
                    } else if (filteredProducts.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Matching Products",
                                description = "Try clearing your search filter to see all published products."
                            )
                        }
                    } else {
                        items(filteredProducts, key = { it.id.ifBlank { it.code } }) { product ->
                            val keyId = product.id.ifBlank { product.code }
                            val expanded = expandedProductId == keyId
                            ProductCatalogCard(
                                product = product,
                                expanded = expanded,
                                onToggleExpand = {
                                    expandedProductId = if (expanded) null else keyId
                                },
                                onRequestDemo = { onRequestDemoForProduct(product.name) },
                                onViewPricing = onNavigatePricing
                            )
                        }
                    }
                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }

            SolutionsSubTab.PORTFOLIO -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        SectionHeader(
                            eyebrow = "Verified Client Work",
                            title = "Portfolio",
                            subtitle = "We only publish genuine completed deployments — never placeholder or mock case studies."
                        )
                    }
                    item {
                        EmptyStateCard(
                            title = "No Published Projects Yet",
                            description = "ANRIVONTECHX is a newly established Indian digital startup. Verified client deployments will be added here as we deliver and receive client consent to showcase them.",
                            action = {
                                SaasGradientButton(
                                    text = "Request an INR Quotation",
                                    onClick = { onRequestQuoteForService("Business Websites") }
                                )
                            }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }

            SolutionsSubTab.ABOUT -> {
                AboutUsSection(
                    socialConfig = socialConfig,
                    onRequestQuote = { onRequestQuoteForService("Business Websites") },
                    onInquireStartup = { onInquireService("General Startup Inquiry") },
                    onOpenExternalUrl = onOpenExternalUrl,
                    onFeedback = onFeedback
                )
            }
            }
        }
    }
}

@Composable
private fun ProductCatalogCard(
    product: ProductItem,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onRequestDemo: () -> Unit,
    onViewPricing: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = product.code.ifBlank { "WEB" },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = product.category,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = product.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse details" else "Expand details",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PriceSnippet("Monthly", if (product.monthlyPrice > 0L) formatInr(product.monthlyPrice) else "Custom")
                PriceSnippet("Annual", if (product.annualPrice > 0L) formatInr(product.annualPrice) else "Custom")
                PriceSnippet("One-Time", if (product.oneTimePrice > 0L) formatInr(product.oneTimePrice) else "Custom")
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 14.dp)) {
                    Text(
                        text = product.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "CORE MODULES",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    product.features.forEach { feature ->
                        FeatureBulletRow(text = feature)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SaasGradientButton(
                    text = "Request Demo",
                    onClick = onRequestDemo,
                    cornerRadius = 12.dp,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = if (expanded) onViewPricing else onToggleExpand,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(if (expanded) "INR Pricing" else "View Features", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun PriceSnippet(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
    }
}
