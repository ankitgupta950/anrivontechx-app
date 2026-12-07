package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.rememberCoroutineScope
import com.example.data.AppLanguage
import com.example.data.AppStrings
import com.example.data.BusinessReportExporter
import com.example.data.DeletionRequestItem
import com.example.data.DemoRequestItem
import com.example.data.GatewayDiagnosticReport
import com.example.data.GstInvoicePdfGenerator
import com.example.data.IndianMobileValidator
import com.example.data.InvoiceItem
import com.example.data.LeadItem
import com.example.data.MobileOtpAuthClient
import com.example.data.NotificationItem
import com.example.data.OfficialAnnouncementItem
import com.example.data.OtpSessionPreferences
import com.example.data.ProductItem
import com.example.data.ProjectItem
import com.example.data.QuotationItem
import com.example.data.SiteContentConfig
import com.example.data.SubscriptionItem
import com.example.data.SupportTicketItem
import com.example.data.TeamAppointmentItem
import com.example.data.ThemePreference
import com.example.data.UserProfile
import com.example.data.WhatsAppCloudApiClient
import com.example.data.formatInr
import com.example.data.formatInrStarting
import com.example.ui.components.BackendErrorCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SaasAdvancedFilterBar
import com.example.ui.components.SaasGlassCard
import com.example.ui.components.SaasGradientButton
import com.example.ui.components.SaasSubTabBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AnrivonCyan
import com.example.ui.theme.AnrivonNavy
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SaasCyanGlow
import com.example.ui.theme.SaasCyanLight
import com.example.ui.theme.SaasGradients
import com.example.ui.theme.SaasMagenta
import com.example.ui.theme.SaasPink
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import kotlinx.coroutines.launch

enum class PortalSubTab(val label: String) {
    SOFTWARE("Projects"),
    QUOTATIONS("Quotations"),
    INVOICES("Invoices (₹)"),
    ANNOUNCEMENTS("Announcements"),
    NOTIFICATIONS("Alerts"),
    SUPPORT("Support"),
    TRACKING("Demos & Leads"),
    PROFILE("Profile & Legal")
}

@Composable
fun ClientPortalScreen(
    selectedSubTab: PortalSubTab,
    onSelectSubTab: (PortalSubTab) -> Unit,
    userId: String,
    userName: String,
    userEmail: String,
    isAdmin: Boolean,
    userProfile: UserProfile?,
    siteContent: SiteContentConfig,
    themePreference: ThemePreference,
    products: List<ProductItem>,
    projects: List<ProjectItem>,
    quotations: List<QuotationItem>,
    subscriptions: List<SubscriptionItem>,
    invoices: List<InvoiceItem>,
    notifications: List<NotificationItem>,
    officialAnnouncements: List<OfficialAnnouncementItem> = emptyList(),
    teamAppointments: List<TeamAppointmentItem> = emptyList(),
    selectedAnnouncementId: String? = null,
    onSelectAnnouncementId: (String?) -> Unit = {},
    tickets: List<SupportTicketItem>,
    demoRequests: List<DemoRequestItem>,
    leads: List<LeadItem>,
    deletionRequests: List<DeletionRequestItem>,
    portalError: String?,
    isBusy: Boolean,
    onPostProjectComment: (ProjectItem, String) -> Unit,
    onConfirmProjectDelivery: (ProjectItem) -> Unit,
    onDeclineQuotation: (String) -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onToggleNotificationRead: (String, Boolean) -> Unit = { id, read -> if (read) onMarkNotificationRead(id) },
    onMarkAllNotificationsRead: (List<String>) -> Unit = {},
    onCreateTicket: (String, String, String, String, String, String) -> Unit,
    onCloseTicket: (String) -> Unit,
    onCancelDemo: (String) -> Unit,
    onUpdateProfile: (String, String, String, String) -> Unit,
    onChangeTheme: (ThemePreference) -> Unit,
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    onChangeLanguage: (AppLanguage) -> Unit = {},
    onToggleConsent: (Boolean) -> Unit,
    onSubmitDataDeletion: (String) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onRequestQuotation: () -> Unit,
    onRequestDemo: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onFeedback: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = AppStrings.current()
    var showNewTicketDialog by remember { mutableStateOf(false) }
    var razorpayInfoInvoice by remember { mutableStateOf<InvoiceItem?>(null) }
    var invoiceSearch by remember { mutableStateOf("") }
    var invoiceStatusFilter by remember { mutableStateOf("ALL") }
    val unreadCount = remember(notifications) { notifications.count { !it.read } }

    Column(modifier = modifier.fillMaxSize()) {
        SaasSubTabBar(
            tabs = PortalSubTab.entries,
            selectedTab = selectedSubTab,
            labelOf = { tab ->
                if (tab == PortalSubTab.NOTIFICATIONS && unreadCount > 0) {
                    "${tab.label} ($unreadCount)"
                } else tab.label
            },
            testTagOf = { tab -> "portal_tab_${tab.name.lowercase()}" },
            onSelect = onSelectSubTab
        )

        AnimatedContent(
            targetState = selectedSubTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
            },
            label = "portalSubTabTransition",
            modifier = Modifier.weight(1f)
        ) { activeTab ->
            when (activeTab) {
            PortalSubTab.SOFTWARE -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        // Personal Dashboard Summary Strip
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(SaasGradients.heroCard)
                                    .padding(20.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "PERSONAL CLIENT WORKSPACE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SaasCyanLight,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Welcome, ${userProfile?.fullName?.ifBlank { userName } ?: userName.ifBlank { "Client" }}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PortalDashStat("Projects", "${projects.size}", Modifier.weight(1f))
                                        PortalDashStat("Quotes", "${quotations.size}", Modifier.weight(1f))
                                        PortalDashStat(
                                            "Due ₹",
                                            formatInr(invoices.filter { it.status == "DUE" || it.status == "OVERDUE" }.sumOf { it.effectiveAmountInr }),
                                            Modifier.weight(1.25f)
                                        )
                                        PortalDashStat("Alerts", "$unreadCount", Modifier.weight(0.9f))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        SectionHeader(
                            eyebrow = "Delivery Workspace",
                            title = "My Projects (${projects.size})",
                            subtitle = "Track live progress %, assigned team, milestones, deliverables, and comments."
                        )
                    }

                    if (portalError != null) {
                        item { BackendErrorCard(title = "Unable to Load Projects", message = portalError) }
                    } else if (projects.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Active Projects Assigned Yet",
                                description = "Once your quotation is confirmed and kickoff starts, your project progress, milestones, team, and documents will appear here.",
                                icon = Icons.Filled.FolderOpen,
                                action = {
                                    Button(
                                        onClick = onRequestQuotation,
                                        colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                                    ) { Text("Request INR Quotation", color = Color.White) }
                                }
                            )
                        }
                    } else {
                        items(projects, key = { it.id }) { project ->
                            ClientProjectCard(
                                project = project,
                                isBusy = isBusy,
                                onPostComment = onPostProjectComment,
                                onConfirmDelivery = onConfirmProjectDelivery,
                                onOpenDeliverableUrl = onOpenExternalUrl
                            )
                        }
                    }

                    if (subscriptions.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            SectionHeader(
                                eyebrow = "Maintenance & Software Plans",
                                title = "Subscriptions (${subscriptions.size})"
                            )
                        }
                        items(subscriptions, key = { it.id.ifBlank { it.productCode } }) { sub ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(sub.productCode, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                        StatusPill(status = sub.status)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(sub.productName, style = MaterialTheme.typography.titleMedium)
                                    Text("${sub.planName}  •  ${sub.billingCycle.replace('_', ' ')}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        PortalMetaCell("Amount (INR)", formatInr(sub.effectiveAmountInr))
                                        PortalMetaCell("Units", "${sub.seatsCount}")
                                        PortalMetaCell("Renewal", sub.renewalDate)
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }

            PortalSubTab.QUOTATIONS -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        SectionHeader(
                            eyebrow = "Estimates vs Confirmed Quotations (INR)",
                            title = "My Quotations (${quotations.size})",
                            subtitle = "Track your indicative INR estimates and review admin-confirmed final quotations.",
                            trailing = {
                                Button(
                                    onClick = onRequestQuotation,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy),
                                    modifier = Modifier.testTag("portal_new_quote_btn")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("New Quote", color = Color.White, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        )
                    }
                    if (portalError != null) {
                        item { BackendErrorCard(title = "Unable to Load Quotations", message = portalError) }
                    } else if (quotations.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Quotations Yet",
                                description = "Select services and submit your requirements to receive an indicative INR estimate and an official admin-confirmed quotation.",
                                icon = Icons.Filled.RequestQuote,
                                action = {
                                    Button(
                                        onClick = onRequestQuotation,
                                        colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                                    ) { Text("Request Custom INR Quote", color = Color.White) }
                                }
                            )
                        }
                    } else {
                        items(quotations, key = { it.id }) { q ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = q.selectedServices.joinToString(" + ").ifBlank { "Custom Project" },
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        StatusPill(status = q.status)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        PortalMetaCell("Indicative Estimate", if (q.estimatedAmountInr > 0L) formatInrStarting(q.estimatedAmountInr) else "Custom ₹")
                                        PortalMetaCell("Confirmed Quote", if (q.quotedAmountInr > 0L) formatInr(q.quotedAmountInr) else "Pending Review")
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(q.requirements, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (q.adminNotes.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = if (q.status == "CONFIRMED_QUOTATION") "CONFIRMED QUOTATION NOTES" else "ADMIN REVIEW",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (q.status == "CONFIRMED_QUOTATION") StatusEmerald else MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(q.adminNotes, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                    if (q.status == "ESTIMATE_REQUESTED" && q.userId == userId) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        OutlinedButton(onClick = { onDeclineQuotation(q.id) }, enabled = !isBusy, shape = RoundedCornerShape(10.dp)) {
                                            Text("Withdraw Request")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }

            PortalSubTab.INVOICES -> {
                val filteredInvoices = remember(invoices, invoiceSearch, invoiceStatusFilter) {
                    val q = invoiceSearch.trim().lowercase()
                    invoices.filter { inv ->
                        val stOk = invoiceStatusFilter == "ALL" || inv.status == invoiceStatusFilter
                        val qOk = q.isEmpty() ||
                            inv.invoiceNumber.lowercase().contains(q) ||
                            inv.productName.lowercase().contains(q) ||
                            inv.paymentReference.lowercase().contains(q)
                        stOk && qOk
                    }
                }
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        SectionHeader(
                            eyebrow = "GST Billing & Payment Receipts (INR)",
                            title = "Invoice History (${invoices.size})",
                            subtitle = "Download official GST Invoice / Payment Receipt PDFs or export your account statement to PDF & Excel."
                        )
                        if (invoices.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            SaasAdvancedFilterBar(
                                query = invoiceSearch,
                                onQueryChange = { invoiceSearch = it },
                                placeholder = "Search invoice #, service, or reference...",
                                filterOptions = listOf("ALL", "PAID", "DUE", "OVERDUE"),
                                selectedFilter = invoiceStatusFilter,
                                onSelectFilter = { invoiceStatusFilter = it },
                                resultCount = filteredInvoices.size,
                                testTagPrefix = "portal_invoice_filter"
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            BusinessReportExporter.exportClientStatementPdf(
                                                context = context,
                                                clientName = userProfile?.fullName?.ifBlank { userName } ?: userName.ifBlank { "Client" },
                                                clientEmail = userEmail,
                                                invoices = filteredInvoices,
                                                projects = projects,
                                                siteContent = siteContent
                                            ).onSuccess { file ->
                                                BusinessReportExporter.shareExportedFile(context, file, BusinessReportExporter.MIME_PDF, "Share Account Statement PDF")
                                            }.onFailure { onFeedback("Statement PDF failed: ${it.message}") }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).testTag("portal_export_statement_pdf_btn")
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.exportPdf, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val xml = BusinessReportExporter.buildSingleSheetExcelWorkbook(
                                                sheetName = "My Invoices",
                                                headers = listOf("Invoice #", "Service", "Amount ₹", "Status", "Issued", "Due", "Receipt #"),
                                                rows = filteredInvoices.map { i ->
                                                    listOf(i.invoiceNumber, i.productName, i.effectiveAmountInr.toString(), i.status, i.issuedDate, i.dueDate, i.receiptNumber)
                                                }
                                            )
                                            BusinessReportExporter.writeExcelFile(context, "ANRIVONTECHX_MyInvoices", xml)
                                                .onSuccess { file ->
                                                    BusinessReportExporter.shareExportedFile(context, file, BusinessReportExporter.MIME_EXCEL, "Share My Invoices Excel")
                                                }
                                                .onFailure { onFeedback("Excel export failed: ${it.message}") }
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).testTag("portal_export_invoices_excel_btn")
                                ) {
                                    Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.exportExcel, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                    if (portalError != null) {
                        item { BackendErrorCard(title = "Unable to Load Invoices", message = portalError) }
                    } else if (filteredInvoices.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = if (invoices.isEmpty()) "No Invoices Yet" else strings.noResultsFilter,
                                description = if (invoices.isEmpty()) "GST invoices and payment receipts will appear here once generated for your account." else "Try resetting your search or status filter.",
                                icon = Icons.AutoMirrored.Filled.ReceiptLong
                            )
                        }
                    } else {
                        items(filteredInvoices, key = { it.id.ifBlank { it.invoiceNumber } }) { inv ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                            Text(inv.invoiceNumber, style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily))
                                        }
                                        StatusPill(status = inv.status)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(inv.productName, style = MaterialTheme.typography.bodyMedium)
                                    if (inv.gstAmountInr > 0L) {
                                        Text(
                                            text = "Subtotal ${formatInr(inv.subtotalInr)} + GST (${inv.gstRatePercent}%) ${formatInr(inv.gstAmountInr)} · SAC ${inv.sacCode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        PortalMetaCell("Grand Total", formatInr(inv.effectiveAmountInr))
                                        PortalMetaCell("Issued", inv.issuedDate)
                                        PortalMetaCell("Due", inv.dueDate)
                                    }
                                    if (inv.receiptNumber.isNotBlank() || inv.paymentReference.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "Receipt: ${inv.receiptNumber.ifBlank { "Issued" }} · Ref: ${inv.paymentReference.ifBlank { inv.paymentMethod }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusEmerald
                                        )
                                    }
                                    if (inv.refundStatus != "NONE" && inv.refundStatus.isNotBlank()) {
                                        Text(
                                            text = "Refund Status: ${inv.refundStatus}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                GstInvoicePdfGenerator.generateInvoicePdf(context, inv, siteContent)
                                                    .onSuccess { pdf -> GstInvoicePdfGenerator.shareOrOpenInvoicePdf(context, pdf) }
                                                    .onFailure { onFeedback("Could not generate PDF: ${it.message}") }
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f).testTag("download_pdf_${inv.id}")
                                        ) {
                                            Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(if (inv.status == "PAID") "Receipt PDF" else "GST PDF")
                                        }
                                        if (inv.status == "DUE" || inv.status == "OVERDUE") {
                                            Button(
                                                onClick = { razorpayInfoInvoice = inv },
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Filled.Payments, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Pay ₹", color = Color.White, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }

            PortalSubTab.ANNOUNCEMENTS -> {
                OfficialAnnouncementsPane(
                    announcements = officialAnnouncements,
                    approvedAppointments = teamAppointments,
                    selectedAnnouncementId = selectedAnnouncementId,
                    onSelectAnnouncementId = onSelectAnnouncementId
                )
            }

            PortalSubTab.NOTIFICATIONS -> {
                NotificationsCenterPane(
                    notifications = notifications,
                    currentUserId = userId,
                    onMarkRead = onMarkNotificationRead,
                    onToggleRead = onToggleNotificationRead,
                    onOpenAnnouncement = { annId ->
                        onSelectAnnouncementId(annId.ifBlank { null })
                        onSelectSubTab(PortalSubTab.ANNOUNCEMENTS)
                    },
                    onMarkAllRead = onMarkAllNotificationsRead
                )
            }

            PortalSubTab.SUPPORT -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        SectionHeader(
                            eyebrow = "Customer Support",
                            title = "Support Tickets (${tickets.size})",
                            subtitle = "Direct engineering support with attachments, status updates, and resolution alerts.",
                            trailing = {
                                Button(
                                    onClick = { showNewTicketDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy),
                                    modifier = Modifier.testTag("new_ticket_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("New Ticket", color = Color.White, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        )
                    }

                    if (tickets.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Support Tickets Yet",
                                description = "Need deployment help, custom configuration, or technical assistance? Open a ticket anytime.",
                                icon = Icons.Filled.SupportAgent,
                                action = {
                                    Button(
                                        onClick = { showNewTicketDialog = true },
                                        colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                                    ) { Text("Create Support Ticket", color = Color.White) }
                                }
                            )
                        }
                    } else {
                        items(tickets, key = { it.id }) { ticket ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        StatusPill(status = ticket.priority)
                                        StatusPill(status = ticket.status)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(ticket.subject, style = MaterialTheme.typography.titleMedium)
                                    Text("Service: ${ticket.productName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(ticket.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (ticket.attachmentName.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(ticket.attachmentName, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    if (ticket.adminReply.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text("ANRIVONTECHX SUPPORT RESPONSE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(ticket.adminReply, style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                    if (ticket.status != "CLOSED" && ticket.userId == userId) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        OutlinedButton(onClick = { onCloseTicket(ticket.id) }, enabled = !isBusy, shape = RoundedCornerShape(10.dp)) {
                                            Text("Mark Ticket Closed")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }

            PortalSubTab.TRACKING -> {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        SectionHeader(
                            eyebrow = "Request Tracking",
                            title = "Demo Requests (${demoRequests.size})",
                            subtitle = "Live status of your scheduled walkthroughs and submitted inquiries."
                        )
                    }
                    if (demoRequests.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Demo Requests Yet",
                                description = "Book a personalized walkthrough of our web applications or AI chatbot solutions.",
                                icon = Icons.Filled.CalendarMonth,
                                action = {
                                    Button(onClick = onRequestDemo, colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)) {
                                        Text("Book Live Demo", color = Color.White)
                                    }
                                }
                            )
                        }
                    } else {
                        items(demoRequests, key = { it.id }) { req ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(req.productName, style = MaterialTheme.typography.titleMedium)
                                        StatusPill(status = req.status)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text("${req.companyName}  •  Preferred: ${req.preferredDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (req.adminNotes.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Scheduling Note: ${req.adminNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                                    }
                                    if (req.status == "PENDING" && req.userId == userId) {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        OutlinedButton(onClick = { onCancelDemo(req.id) }, enabled = !isBusy, shape = RoundedCornerShape(10.dp)) {
                                            Text("Cancel Request")
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (leads.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(8.dp))
                            SectionHeader(eyebrow = "Contact History", title = "Submitted Inquiries (${leads.size})")
                        }
                        items(leads, key = { it.id }) { lead ->
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(lead.subject, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        StatusPill(status = lead.status)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(lead.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }

            PortalSubTab.PROFILE -> {
                ProfileManagementPane(
                    userProfile = userProfile,
                    siteContent = siteContent,
                    themePreference = themePreference,
                    appLanguage = appLanguage,
                    deletionRequests = deletionRequests,
                    fallbackName = userName,
                    fallbackEmail = userEmail,
                    isAdmin = isAdmin,
                    isBusy = isBusy,
                    onSaveProfile = onUpdateProfile,
                    onChangeTheme = onChangeTheme,
                    onChangeLanguage = onChangeLanguage,
                    onToggleConsent = onToggleConsent,
                    onSubmitDataDeletion = onSubmitDataDeletion,
                    onDeleteAccount = onDeleteAccount,
                    onSignOut = onSignOut
                )
            }
            }
        }
    }

    if (showNewTicketDialog) {
        NewSupportTicketDialog(
            productNames = products.map { it.name }.distinct(),
            onDismiss = { showNewTicketDialog = false },
            onSubmit = { product, subject, desc, priority, attachName, attachUrl ->
                onCreateTicket(product, subject, desc, priority, attachName, attachUrl)
                showNewTicketDialog = false
            }
        )
    }

    razorpayInfoInvoice?.let { inv ->
        RazorpayReadinessInfoDialog(
            invoiceNumber = inv.invoiceNumber,
            amountFormatted = formatInr(inv.effectiveAmountInr),
            onDismiss = { razorpayInfoInvoice = null }
        )
    }
}

@Composable
private fun PortalDashStat(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = SaasCyanLight, maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PortalMetaCell(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily), fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun ProfileManagementPane(
    userProfile: UserProfile?,
    siteContent: SiteContentConfig,
    themePreference: ThemePreference,
    appLanguage: AppLanguage,
    deletionRequests: List<DeletionRequestItem>,
    fallbackName: String,
    fallbackEmail: String,
    isAdmin: Boolean,
    isBusy: Boolean,
    onSaveProfile: (String, String, String, String) -> Unit,
    onChangeTheme: (ThemePreference) -> Unit,
    onChangeLanguage: (AppLanguage) -> Unit,
    onToggleConsent: (Boolean) -> Unit,
    onSubmitDataDeletion: (String) -> Unit,
    onDeleteAccount: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val strings = AppStrings.current()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var fullName by rememberSaveable { mutableStateOf(userProfile?.fullName?.ifBlank { fallbackName } ?: fallbackName) }
    var companyName by rememberSaveable { mutableStateOf(userProfile?.companyName.orEmpty()) }
    var phone by rememberSaveable { mutableStateOf(userProfile?.phone.orEmpty()) }
    var industry by rememberSaveable { mutableStateOf(userProfile?.industry.orEmpty()) }

    val isMobileOtpAccount = userProfile?.authMethod == "MOBILE_OTP" || userProfile?.userId?.startsWith("in91_") == true
    val contactDisplay = userProfile?.email?.takeIf { it.isNotBlank() }
        ?: fallbackEmail.takeIf { it.isNotBlank() }
        ?: phone.takeIf { it.isNotBlank() }?.let { IndianMobileValidator.formatDisplay(it) }
        ?: "AnrivonTechX Verified Member"

    var gatewayDraft by rememberSaveable {
        mutableStateOf(MobileOtpAuthClient.resolveEffectiveOtpBackendUrl(context = context))
    }
    var testingGateway by remember { mutableStateOf(false) }
    var gatewayReport by remember { mutableStateOf<GatewayDiagnosticReport?>(null) }
    var gatewayError by remember { mutableStateOf<String?>(null) }
    var gatewaySavedNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(userProfile) {
        if (userProfile != null) {
            if (userProfile.fullName.isNotBlank()) fullName = userProfile.fullName
            companyName = userProfile.companyName
            phone = userProfile.phone
            industry = userProfile.industry
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SaasGradients.heroCard)
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(56.dp)
                            .background(SaasGradients.pinkMagenta, CircleShape)
                    ) {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(fullName.ifBlank { fallbackName.ifBlank { "AnrivonTechX Member" } }, style = MaterialTheme.typography.titleMedium, color = Color.White, fontWeight = FontWeight.ExtraBold)
                        Text(contactDisplay, style = MaterialTheme.typography.bodySmall, color = SaasCyanLight)
                        Spacer(modifier = Modifier.height(7.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            StatusPill(status = if (isAdmin) "SUPER_ADMIN" else (userProfile?.role ?: "CLIENT"))
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = SaasCyanGlow, modifier = Modifier.size(12.dp))
                                    Text(
                                        text = if (isMobileOtpAccount) "+91 OTP Verified" else "Google Verified",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Theme Preference + Hindi/English Language Selector (Glassmorphic)
        item {
            SaasGlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.DarkMode, contentDescription = null, tint = SaasMagenta, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.appearanceTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { mode ->
                            FilterChip(
                                selected = themePreference == mode,
                                onClick = { onChangeTheme(mode) },
                                label = { Text(mode.label, fontWeight = if (themePreference == mode) FontWeight.Bold else FontWeight.Medium) },
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Translate, contentDescription = null, tint = SaasCyanGlow, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(strings.languageSettingTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(strings.languageSettingSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = appLanguage == lang,
                                onClick = { onChangeLanguage(lang) },
                                label = { Text(lang.nativeName, fontWeight = if (appLanguage == lang) FontWeight.Bold else FontWeight.Medium) },
                                modifier = Modifier.testTag("language_mode_${lang.code}")
                            )
                        }
                    }
                }
            }
        }

        // Unified Backend Gateway & Mobile OTP Connectivity Center
        item {
            SaasGlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_gateway_status_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Cloud, contentDescription = null, tint = SaasCyanGlow, modifier = Modifier.size(20.dp))
                            Text("Backend Gateway & SMS OTP", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        StatusPill(
                            status = when {
                                gatewayReport?.isOtpFullyReady == true -> "LIVE"
                                gatewayDraft.isNotBlank() -> "CONFIGURED"
                                else -> "NOT LIVE"
                            }
                        )
                    }
                    Text(
                        text = "Connect your deployed Cloud Run or Firebase Functions HTTPS URL to power real +91 SMS OTP authentication and WhatsApp Cloud API.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = gatewayDraft,
                        onValueChange = {
                            gatewayDraft = it
                            gatewaySavedNotice = null
                            gatewayError = null
                        },
                        label = { Text("HTTPS Backend Gateway URL") },
                        placeholder = { Text("https://anrivontechx-gateway-xxxx.run.app") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_gateway_url_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                WhatsAppCloudApiClient.validateGatewayBaseUrl(gatewayDraft).fold(
                                    onSuccess = { cleanUrl ->
                                        OtpSessionPreferences.saveGatewayBaseUrl(context, cleanUrl)
                                        gatewayDraft = cleanUrl
                                        gatewayError = null
                                        gatewaySavedNotice = "Saved public HTTPS gateway URL."
                                    },
                                    onFailure = { err ->
                                        gatewaySavedNotice = null
                                        gatewayError = err.localizedMessage
                                    }
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("profile_gateway_save_btn")
                        ) {
                            Text("Save URL", fontWeight = FontWeight.SemiBold)
                        }
                        SaasGradientButton(
                            text = "Test Live",
                            loading = testingGateway,
                            onClick = {
                                if (testingGateway) return@SaasGradientButton
                                scope.launch {
                                    testingGateway = true
                                    gatewayReport = null
                                    gatewayError = null
                                    gatewaySavedNotice = null
                                    MobileOtpAuthClient.runGatewayConnectivityCheck(gatewayDraft).fold(
                                        onSuccess = { report ->
                                            gatewayReport = report
                                            OtpSessionPreferences.saveGatewayBaseUrl(context, report.gatewayBaseUrl)
                                            gatewayDraft = report.gatewayBaseUrl
                                        },
                                        onFailure = { err ->
                                            gatewayError = err.localizedMessage
                                                ?: "Unable to reach the backend gateway."
                                        }
                                    )
                                    testingGateway = false
                                }
                            },
                            brush = SaasGradients.cyanIndigo,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_gateway_test_btn")
                        )
                    }
                    if (!gatewaySavedNotice.isNullOrBlank()) {
                        Text(gatewaySavedNotice.orEmpty(), style = MaterialTheme.typography.labelSmall, color = StatusEmerald, fontWeight = FontWeight.SemiBold)
                    }
                    val report = gatewayReport
                    if (report != null) {
                        val tone = if (report.isOtpFullyReady) StatusEmerald else StatusAmber
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = tone.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, tone.copy(alpha = 0.40f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = if (report.isOtpFullyReady) {
                                        "ONLINE (${report.latencyMs}ms) • Provider: ${report.otpStatus?.activeProvider} • Signer Ready"
                                    } else {
                                        "HEALTH OK (${report.latencyMs}ms) • Missing Server Variables"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = tone,
                                    fontWeight = FontWeight.Bold
                                )
                                if (report.missingServerVars.isNotEmpty()) {
                                    Text(
                                        text = report.missingServerVars.joinToString("\n• ", prefix = "• "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                    if (!gatewayError.isNullOrBlank()) {
                        Text(gatewayError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item {
            SaasGlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Organization Profile", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("profile_name_input"))
                    OutlinedTextField(value = companyName, onValueChange = { companyName = it }, label = { Text("Company / Business Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("profile_company_input"))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { if (!isMobileOtpAccount) phone = it },
                        readOnly = isMobileOtpAccount,
                        label = { Text(if (isMobileOtpAccount) "Verified Mobile (+91)" else "Phone / WhatsApp") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(value = industry, onValueChange = { industry = it }, label = { Text("Industry Vertical") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    SaasGradientButton(
                        text = "Save Profile Changes",
                        onClick = { onSaveProfile(fullName, companyName, phone, industry) },
                        enabled = !isBusy && fullName.isNotBlank(),
                        loading = isBusy,
                        modifier = Modifier.fillMaxWidth().testTag("profile_save_button")
                    )
                }
            }
        }

        item {
            PrivacyAndLegalPane(
                siteContent = siteContent,
                consentAccepted = userProfile?.consentAccepted ?: false,
                deletionRequests = deletionRequests,
                isBusy = isBusy,
                onToggleConsent = onToggleConsent,
                onSubmitDataDeletion = onSubmitDataDeletion,
                onDeleteAccount = onDeleteAccount
            )
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", fontWeight = FontWeight.Bold)
            }
        }
        item { Spacer(modifier = Modifier.height(84.dp)) }
    }
}

@Composable
private fun NewSupportTicketDialog(
    productNames: List<String>,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var selectedProduct by remember { mutableStateOf(productNames.firstOrNull() ?: "Website / AI Support") }
    var subject by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("MEDIUM") }
    var attachmentName by remember { mutableStateOf("") }
    var attachmentUrl by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            var picked = "Attachment"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) picked = cursor.getString(idx) ?: picked
            }
            attachmentName = picked
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Open Support Ticket", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = selectedProduct, onValueChange = { selectedProduct = it }, label = { Text("Project / Service") }, singleLine = true)
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject *") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Issue Details *") }, minLines = 3)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("LOW", "MEDIUM", "HIGH", "URGENT")) { p ->
                        FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { filePicker.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(attachmentName.ifBlank { "Attach File" }.take(18))
                    }
                }
                OutlinedTextField(
                    value = attachmentUrl,
                    onValueChange = { attachmentUrl = it },
                    label = { Text("Optional Screenshot / Doc Link (https://...)") },
                    singleLine = true
                )
                if (error != null) Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanUrl = attachmentUrl.trim()
                    when {
                        subject.trim().length < 3 -> error = "Subject must be at least 3 characters."
                        description.trim().length < 5 -> error = "Please provide issue details."
                        cleanUrl.isNotEmpty() && !cleanUrl.startsWith("https://") -> error = "Attachment link must start with https://"
                        else -> onSubmit(selectedProduct, subject, description, priority, attachmentName, cleanUrl)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
            ) { Text("Submit Ticket", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
