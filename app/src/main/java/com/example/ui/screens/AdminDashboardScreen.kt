package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.TableView
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.example.data.ActivityLogItem
import com.example.data.AppStrings
import com.example.data.BusinessReportExporter
import com.example.data.CURRENCY_CODE_INR
import com.example.data.DeletionRequestItem
import com.example.data.DemoAuditRecord
import com.example.data.DemoRequestItem
import com.example.data.EmployeeItem
import com.example.data.InvoiceItem
import com.example.data.LeadItem
import com.example.data.OfficialAnnouncementItem
import com.example.data.PricingPlanItem
import com.example.data.ProductItem
import com.example.data.ProjectItem
import com.example.data.QuotationItem
import com.example.data.SiteContentConfig
import com.example.data.SocialMediaConfig
import com.example.data.SubscriptionItem
import com.example.data.SupportTicketItem
import com.example.data.TeamAppointmentItem
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.ui.components.AnalyticsBarChartCard
import com.example.ui.components.AnalyticsDonutChartCard
import com.example.ui.components.BarChartEntry
import com.example.ui.components.DonutSegment
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.KpiMetricCard
import com.example.ui.components.SaasGlassCard
import com.example.ui.components.SaasGlassPill
import com.example.ui.components.SaasSubTabBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AnrivonCyan
import com.example.ui.theme.AnrivonCyanDeep
import com.example.ui.theme.AnrivonNavy
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SaasCyan
import com.example.ui.theme.SaasCyanGlow
import com.example.ui.theme.SaasCyanLight
import com.example.ui.theme.SaasGradients
import com.example.ui.theme.SaasIndigo
import com.example.ui.theme.SaasMagenta
import com.example.ui.theme.SaasPink
import com.example.ui.theme.SaasPurple
import com.example.ui.theme.SaasRoyalBlue
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusIndigo
import com.example.ui.theme.StatusRose
import com.example.viewmodel.AnalyticsCalculator
import com.example.viewmodel.AnalyticsTimeframe
import com.example.viewmodel.BusinessAnalyticsSummary
import com.example.viewmodel.WhatsAppAutomationViewModel
import kotlinx.coroutines.launch

enum class AdminSubTab(val label: String) {
    ANALYTICS("Analytics"),
    APPOINTMENTS("Appointments"),
    WHATSAPP_AI("WhatsApp AI"),
    PROJECTS("Projects"),
    QUOTATIONS("Quotations"),
    LEADS("CRM Leads"),
    BILLING("GST Billing"),
    CLIENTS("Clients"),
    EMPLOYEES("Team & RBAC"),
    TICKETS("Tickets"),
    PRICING("INR Pricing"),
    PRODUCTS("Products"),
    DEMOS("Demos"),
    CMS("CMS & Alerts"),
    LOGS("Audit Logs"),
    SOCIAL("Social Media")
}

@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    analytics: BusinessAnalyticsSummary,
    products: List<ProductItem>,
    pricingPlans: List<PricingPlanItem>,
    quotations: List<QuotationItem>,
    projects: List<ProjectItem>,
    employees: List<EmployeeItem>,
    activityLogs: List<ActivityLogItem>,
    deletionRequests: List<DeletionRequestItem>,
    siteContent: SiteContentConfig,
    clients: List<UserProfile>,
    demoRequests: List<DemoRequestItem>,
    leads: List<LeadItem>,
    tickets: List<SupportTicketItem>,
    subscriptions: List<SubscriptionItem>,
    invoices: List<InvoiceItem>,
    socialConfig: SocialMediaConfig,
    isBusy: Boolean,
    onSaveProject: (ProjectItem) -> Unit,
    onPostProjectComment: (ProjectItem, String) -> Unit,
    onSaveEmployee: (EmployeeItem) -> Unit,
    onDeleteEmployee: (String) -> Unit,
    onSetUserRbacRole: (String, String, String) -> Unit,
    onSaveSiteContent: (SiteContentConfig) -> Unit,
    onBroadcastAnnouncement: (String, String, String) -> Unit,
    onUpdateDeletionRequest: (String, String) -> Unit,
    onSaveProduct: (ProductItem) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSavePricingPlan: (PricingPlanItem) -> Unit,
    onDeletePricingPlan: (String) -> Unit,
    onUpdateQuotation: (String, String, Long, String, String) -> Unit,
    onUpdateClientStatus: (String, String) -> Unit,
    onUpdateDemoStatus: (String, String, String) -> Unit,
    onUpdateLeadCrm: (String, String, String, String, String) -> Unit,
    onAutoAssignLead: (LeadItem) -> Unit,
    onUpdateTicket: (String, String, String, String) -> Unit,
    onCreateSubscription: (SubscriptionItem) -> Unit,
    onUpdateSubscriptionStatus: (String, String) -> Unit,
    onCreateInvoice: (InvoiceItem) -> Unit,
    onUpdateInvoicePayment: (InvoiceItem, String, String, String, String, String, String) -> Unit,
    onSaveSocialMedia: (SocialMediaConfig) -> Unit,
    confirmedDemoRecords: List<DemoAuditRecord>?,
    onScanDemoRecords: () -> Unit,
    onPurgeDemoRecords: () -> Unit,
    onOpenExternalUrl: (String) -> Unit,
    onFeedback: (String) -> Unit,
    teamAppointments: List<TeamAppointmentItem> = emptyList(),
    officialAnnouncements: List<OfficialAnnouncementItem> = emptyList(),
    onInitializeTeamRoster: () -> Unit = {},
    onSaveTeamAppointment: (TeamAppointmentItem, Boolean) -> Unit = { _, _ -> },
    onApproveTeamAppointment: (TeamAppointmentItem) -> Unit = {},
    onDeleteTeamAppointment: (String) -> Unit = {},
    onPublishManualAnnouncement: (String, String, String) -> Unit = { _, _, _ -> },
    whatsAppViewModel: WhatsAppAutomationViewModel? = null,
    requestedSubTab: AdminSubTab? = null,
    onRequestedSubTabConsumed: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (!isAdmin) {
        BoxedAccessDenied(modifier)
        return
    }

    var selectedTab by rememberSaveable { mutableStateOf(AdminSubTab.ANALYTICS) }
    LaunchedEffect(requestedSubTab) {
        if (requestedSubTab != null) {
            selectedTab = requestedSubTab
            onRequestedSubTabConsumed()
        }
    }
    var showAddProductDialog by remember { mutableStateOf(false) }
    var editingPlan by remember { mutableStateOf<PricingPlanItem?>(null) }
    var showAddPlanDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        SaasSubTabBar(
            tabs = AdminSubTab.entries,
            selectedTab = selectedTab,
            labelOf = { it.label },
            testTagOf = { tab -> "admin_tab_${tab.name.lowercase()}" },
            onSelect = { selectedTab = it }
        )

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(160))
            },
            label = "adminSubTabTransition",
            modifier = Modifier.weight(1f)
        ) { activeTab ->
            when (activeTab) {
            AdminSubTab.ANALYTICS -> AdminAnalyticsPane(
                defaultAnalytics = analytics,
                products = products,
                subscriptions = subscriptions,
                invoices = invoices,
                quotations = quotations,
                projects = projects,
                demos = demoRequests,
                leads = leads,
                tickets = tickets,
                clients = clients,
                activityLogs = activityLogs,
                siteContent = siteContent,
                onFeedback = onFeedback
            )

            AdminSubTab.APPOINTMENTS -> AdminTeamAppointmentsPane(
                appointments = teamAppointments,
                announcements = officialAnnouncements,
                isBusy = isBusy,
                onInitializeRoster = onInitializeTeamRoster,
                onSaveAppointment = onSaveTeamAppointment,
                onApproveAppointment = onApproveTeamAppointment,
                onDeleteAppointment = onDeleteTeamAppointment,
                onPublishManualAnnouncement = onPublishManualAnnouncement
            )

            AdminSubTab.WHATSAPP_AI -> {
                if (whatsAppViewModel != null) {
                    WhatsAppHubScreen(
                        viewModel = whatsAppViewModel,
                        allLeads = leads,
                        onFeedback = onFeedback
                    )
                }
            }

            AdminSubTab.PROJECTS -> AdminProjectsPane(
                projects = projects,
                clients = clients,
                employees = employees,
                isBusy = isBusy,
                onSaveProject = onSaveProject,
                onPostComment = onPostProjectComment,
                onOpenDeliverableUrl = onOpenExternalUrl
            )

            AdminSubTab.QUOTATIONS -> AdminQuotationsPane(
                quotations = quotations,
                isBusy = isBusy,
                onUpdateQuotation = onUpdateQuotation
            )

            AdminSubTab.PRODUCTS -> AdminProductsPane(
                products = products,
                isBusy = isBusy,
                onAddClick = { showAddProductDialog = true },
                onTogglePublished = { prod -> onSaveProduct(prod.copy(published = !prod.published)) },
                onDelete = onDeleteProduct
            )

            AdminSubTab.PRICING -> AdminPricingPane(
                plans = pricingPlans,
                isBusy = isBusy,
                onAddClick = {
                    editingPlan = null
                    showAddPlanDialog = true
                },
                onEditClick = { plan ->
                    editingPlan = plan
                    showAddPlanDialog = true
                },
                onDelete = onDeletePricingPlan
            )

            AdminSubTab.CLIENTS -> AdminClientsPane(
                clients = clients,
                isBusy = isBusy,
                onToggleStatus = { client ->
                    val next = if (client.accountStatus == "ACTIVE") "SUSPENDED" else "ACTIVE"
                    onUpdateClientStatus(client.userId.ifBlank { client.id }, next)
                }
            )

            AdminSubTab.EMPLOYEES -> AdminEmployeesPane(
                employees = employees,
                clients = clients,
                isBusy = isBusy,
                onSaveEmployee = onSaveEmployee,
                onDeleteEmployee = onDeleteEmployee,
                onSetUserRbacRole = onSetUserRbacRole
            )

            AdminSubTab.DEMOS -> AdminDemosPane(
                demoRequests = demoRequests,
                isBusy = isBusy,
                onUpdateDemo = onUpdateDemoStatus
            )

            AdminSubTab.LEADS -> AdminLeadsPane(
                leads = leads,
                employees = employees,
                conversionRatePercent = analytics.conversionRatePercent,
                isBusy = isBusy,
                onUpdateLeadCrm = onUpdateLeadCrm,
                onAutoAssignLead = onAutoAssignLead,
                onFeedback = onFeedback
            )

            AdminSubTab.TICKETS -> AdminTicketsPane(
                tickets = tickets,
                isBusy = isBusy,
                onUpdateTicket = onUpdateTicket,
                onOpenAttachmentUrl = onOpenExternalUrl
            )

            AdminSubTab.BILLING -> AdminBillingPane(
                clients = clients,
                products = products,
                subscriptions = subscriptions,
                invoices = invoices,
                siteContent = siteContent,
                isBusy = isBusy,
                onCreateSubscription = onCreateSubscription,
                onUpdateSubscriptionStatus = onUpdateSubscriptionStatus,
                onCreateInvoice = onCreateInvoice,
                onUpdateInvoicePayment = onUpdateInvoicePayment,
                onFeedback = onFeedback
            )

            AdminSubTab.CMS -> AdminCmsAndAnnouncementsPane(
                siteContent = siteContent,
                clients = clients,
                deletionRequests = deletionRequests,
                confirmedDemoRecords = confirmedDemoRecords,
                isBusy = isBusy,
                onSaveSiteContent = onSaveSiteContent,
                onBroadcastAnnouncement = onBroadcastAnnouncement,
                onUpdateDeletionRequest = onUpdateDeletionRequest,
                onScanDemoRecords = onScanDemoRecords,
                onPurgeDemoRecords = onPurgeDemoRecords
            )

            AdminSubTab.LOGS -> AdminActivityLogsPane(logs = activityLogs, onFeedback = onFeedback)

            AdminSubTab.SOCIAL -> AdminSocialMediaPane(
                socialConfig = socialConfig,
                isBusy = isBusy,
                onSave = onSaveSocialMedia,
                onOpenExternalUrl = onOpenExternalUrl
            )
            }
        }
    }

    if (showAddProductDialog) {
        AdminProductDialog(
            onDismiss = { showAddProductDialog = false },
            onSave = {
                onSaveProduct(it)
                showAddProductDialog = false
            }
        )
    }

    if (showAddPlanDialog) {
        AdminPricingPlanDialog(
            existingPlan = editingPlan,
            onDismiss = {
                showAddPlanDialog = false
                editingPlan = null
            },
            onSave = {
                onSavePricingPlan(it)
                showAddPlanDialog = false
                editingPlan = null
            }
        )
    }
}

@Composable
private fun BoxedAccessDenied(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        EmptyStateCard(
            title = "Restricted Admin Area",
            description = "Administrative access requires a verified ANRIVONTECHX SUPER_ADMIN or STAFF role. Public admin registration is disabled.",
            icon = Icons.Filled.Lock
        )
    }
}

@Composable
private fun AdminAnalyticsPane(
    defaultAnalytics: BusinessAnalyticsSummary,
    products: List<ProductItem>,
    subscriptions: List<SubscriptionItem>,
    invoices: List<InvoiceItem>,
    quotations: List<QuotationItem>,
    projects: List<ProjectItem>,
    demos: List<DemoRequestItem>,
    leads: List<LeadItem>,
    tickets: List<SupportTicketItem>,
    clients: List<UserProfile>,
    activityLogs: List<ActivityLogItem>,
    siteContent: SiteContentConfig,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = AppStrings.current()
    var timeframe by rememberSaveable { mutableStateOf(AnalyticsTimeframe.ALL_TIME) }
    var isExporting by remember { mutableStateOf(false) }

    val analytics = remember(
        timeframe, defaultAnalytics, products, subscriptions, invoices, quotations, projects, demos, leads, tickets, clients
    ) {
        if (timeframe == AnalyticsTimeframe.ALL_TIME) {
            defaultAnalytics
        } else {
            AnalyticsCalculator.computeForTimeframe(
                timeframe = timeframe,
                products = products,
                subs = subscriptions,
                invoices = invoices,
                quotations = quotations,
                projects = projects,
                demos = demos,
                leads = leads,
                tickets = tickets,
                clients = clients
            )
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
                elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SaasGradients.heroCard)
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.analyticsEyebrow,
                            style = MaterialTheme.typography.labelSmall,
                            color = SaasCyanLight,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.analyticsTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = strings.analyticsSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                        // Timeframe Glass Pills
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AnalyticsTimeframe.entries) { tf ->
                                val tfLabel = when (tf) {
                                    AnalyticsTimeframe.ALL_TIME -> strings.timeframeAll
                                    AnalyticsTimeframe.LAST_30_DAYS -> strings.timeframe30d
                                    AnalyticsTimeframe.LAST_90_DAYS -> strings.timeframe90d
                                    AnalyticsTimeframe.THIS_YEAR -> strings.timeframeYear
                                }
                                val selected = tf == timeframe
                                SaasGlassPill(
                                    text = if (selected) "● $tfLabel" else tfLabel,
                                    textColor = if (selected) SaasCyanLight else Color.White.copy(alpha = 0.85f),
                                    onClick = { timeframe = tf },
                                    modifier = Modifier.testTag("analytics_tf_${tf.name.lowercase()}")
                                )
                            }
                        }
                        // Real PDF & Multi-Sheet Excel Export Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (!isExporting) {
                                        isExporting = true
                                        scope.launch {
                                            BusinessReportExporter.exportExecutivePdfReport(
                                                context = context,
                                                analytics = analytics,
                                                invoices = invoices,
                                                projects = projects,
                                                leads = leads,
                                                quotations = quotations,
                                                siteContent = siteContent,
                                                timeframeLabel = timeframe.label
                                            ).onSuccess { file ->
                                                BusinessReportExporter.shareExportedFile(
                                                    context,
                                                    file,
                                                    BusinessReportExporter.MIME_PDF,
                                                    "Save or Share Executive PDF Report"
                                                )
                                            }.onFailure { err ->
                                                onFeedback("PDF export failed: ${err.message}")
                                            }
                                            isExporting = false
                                        }
                                    }
                                },
                                enabled = !isExporting,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_export_pdf_btn")
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.exportPdf, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    if (!isExporting) {
                                        isExporting = true
                                        scope.launch {
                                            val workbookXml = BusinessReportExporter.buildFullAdminExcelWorkbook(
                                                analytics = analytics,
                                                invoices = invoices,
                                                projects = projects,
                                                quotations = quotations,
                                                leads = leads,
                                                clients = clients,
                                                activityLogs = activityLogs,
                                                timeframeLabel = timeframe.label
                                            )
                                            BusinessReportExporter.writeExcelFile(
                                                context = context,
                                                fileNamePrefix = "ANRIVONTECHX_Workspace_${timeframe.name}",
                                                workbookXml = workbookXml
                                            ).onSuccess { file ->
                                                BusinessReportExporter.shareExportedFile(
                                                    context,
                                                    file,
                                                    BusinessReportExporter.MIME_EXCEL,
                                                    "Save or Share Multi-Sheet Excel Workbook"
                                                )
                                            }.onFailure { err ->
                                                onFeedback("Excel export failed: ${err.message}")
                                            }
                                            isExporting = false
                                        }
                                    }
                                },
                                enabled = !isExporting,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("admin_export_excel_btn")
                            ) {
                                Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.exportExcel, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Executive Health Glassmorphism Strip (Collection Rate, Quote Approval, Avg Invoice)
        item {
            SaasGlassCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.Start, modifier = Modifier.weight(1f)) {
                        Text(strings.collectionRateLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${analytics.collectionRatePercent}%",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                            color = StatusEmerald,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text(strings.quoteApprovalLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "${analytics.quotationApprovalRatePercent}%",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                            color = SaasPurple,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End, modifier = Modifier.weight(1.2f)) {
                        Text(strings.avgInvoiceLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatInr(analytics.averageInvoiceInr),
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                            color = SaasRoyalBlue,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 680.dp
                if (isWide) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            KpiMetricCard(
                                title = "Total Revenue",
                                value = formatInr(analytics.totalRevenueInr),
                                subtitle = "Paid Invoices: ${formatInr(analytics.paidInvoicesTotalInr)}",
                                icon = Icons.Filled.CurrencyRupee,
                                accentColor = StatusEmerald,
                                secondaryAccent = SaasCyan,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetricCard(
                                title = "Pending Payments",
                                value = formatInr(analytics.dueInvoicesTotalInr),
                                subtitle = "Due & Overdue INR",
                                icon = Icons.Filled.Payments,
                                accentColor = StatusAmber,
                                secondaryAccent = SaasPink,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetricCard(
                                title = "Total Projects",
                                value = "${analytics.totalProjects}",
                                subtitle = "${analytics.activeProjects} Active · ${analytics.completedProjects} Done",
                                icon = Icons.Filled.FolderOpen,
                                accentColor = SaasCyan,
                                secondaryAccent = SaasIndigo,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            KpiMetricCard(
                                title = "Total Clients",
                                value = "${analytics.totalClients}",
                                subtitle = "${analytics.activeSubscriptions} Active Plans",
                                icon = Icons.Filled.Group,
                                accentColor = SaasPurple,
                                secondaryAccent = SaasMagenta,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetricCard(
                                title = "Leads & Conv.",
                                value = "${analytics.conversionRatePercent}%",
                                subtitle = "${analytics.newLeads} New · ${analytics.convertedLeads} Converted",
                                icon = Icons.AutoMirrored.Filled.TrendingUp,
                                accentColor = SaasRoyalBlue,
                                secondaryAccent = SaasCyanGlow,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetricCard(
                                title = "Quotes & Support",
                                value = "${analytics.pendingQuotations} / ${analytics.openTickets}",
                                subtitle = "Pending Quotes / Open Tickets",
                                icon = Icons.Filled.SupportAgent,
                                accentColor = SaasPink,
                                secondaryAccent = SaasMagenta,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiMetricCard(
                                title = "Total Revenue",
                                value = formatInr(analytics.totalRevenueInr),
                                subtitle = "Paid Invoices: ${formatInr(analytics.paidInvoicesTotalInr)}",
                                icon = Icons.Filled.CurrencyRupee,
                                accentColor = StatusEmerald,
                                secondaryAccent = SaasCyan,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetricCard(
                                title = "Pending Payments",
                                value = formatInr(analytics.dueInvoicesTotalInr),
                                subtitle = "Due & Overdue INR",
                                icon = Icons.Filled.Payments,
                                accentColor = StatusAmber,
                                secondaryAccent = SaasPink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiMetricCard(
                                title = "Total Projects",
                                value = "${analytics.totalProjects}",
                                subtitle = "${analytics.activeProjects} Active · ${analytics.completedProjects} Done",
                                icon = Icons.Filled.FolderOpen,
                                accentColor = SaasCyan,
                                secondaryAccent = SaasIndigo,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetricCard(
                                title = "Total Clients",
                                value = "${analytics.totalClients}",
                                subtitle = "${analytics.activeSubscriptions} Active Plans",
                                icon = Icons.Filled.Group,
                                accentColor = SaasPurple,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiMetricCard(
                                title = "Leads & Conv.",
                                value = "${analytics.conversionRatePercent}%",
                                subtitle = "${analytics.newLeads} New · ${analytics.convertedLeads} Converted",
                                icon = Icons.AutoMirrored.Filled.TrendingUp,
                                accentColor = SaasRoyalBlue,
                                modifier = Modifier.weight(1f)
                            )
                            KpiMetricCard(
                                title = "Quotes & Support",
                                value = "${analytics.pendingQuotations} / ${analytics.openTickets}",
                                subtitle = "Pending Quotes / Open Tickets",
                                icon = Icons.Filled.SupportAgent,
                                accentColor = StatusRose,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            if (analytics.monthlyRevenueSeries.isEmpty()) {
                EmptyStateCard(
                    title = "No Paid Revenue Yet",
                    description = "Monthly INR (₹) revenue charts will appear automatically once paid GST invoices are recorded."
                )
            } else {
                AnalyticsBarChartCard(
                    title = "Monthly Revenue Chart (INR ₹)",
                    subtitle = "Genuine paid GST invoice collections grouped by month",
                    entries = analytics.monthlyRevenueSeries.map { pt ->
                        BarChartEntry(
                            label = pt.monthLabel,
                            value = pt.amountInr.toFloat(),
                            displayValue = formatInr(pt.amountInr)
                        )
                    }
                )
            }
        }

        item {
            if (analytics.totalProjects == 0) {
                EmptyStateCard(
                    title = "No Projects Yet",
                    description = "Project lifecycle performance charts will appear automatically once real projects are created."
                )
            } else {
                AnalyticsBarChartCard(
                    title = "Project Performance Chart",
                    subtitle = "Projects by lifecycle stage · Avg completion: ${analytics.averageProjectProgress}%",
                    entries = analytics.projectStatusSeries.map { st ->
                        BarChartEntry(
                            label = st.label,
                            value = st.count.toFloat(),
                            displayValue = "${st.count}"
                        )
                    }
                )
            }
        }

        item {
            val totalBilled = analytics.paidInvoicesTotalInr + analytics.dueInvoicesTotalInr
            if (totalBilled <= 0L) {
                EmptyStateCard(
                    title = "No Invoice Billing Data Yet",
                    description = "Paid vs. pending INR receivables breakdown will display automatically once GST invoices are issued."
                )
            } else {
                AnalyticsDonutChartCard(
                    title = strings.revenueSplitTitle,
                    subtitle = "Live ratio of collected paid GST invoices vs pending receivables",
                    centerLabel = "Collected",
                    centerValue = "${analytics.collectionRatePercent}%",
                    segments = listOf(
                        DonutSegment(
                            label = "Paid (INR)",
                            value = analytics.paidInvoicesTotalInr.toFloat(),
                            displayValue = formatInr(analytics.paidInvoicesTotalInr),
                            color = StatusEmerald
                        ),
                        DonutSegment(
                            label = "Due / Overdue",
                            value = analytics.dueInvoicesTotalInr.toFloat(),
                            displayValue = formatInr(analytics.dueInvoicesTotalInr),
                            color = StatusAmber
                        )
                    )
                )
            }
        }

        if (analytics.leadSourceSeries.isNotEmpty()) {
            item {
                AnalyticsBarChartCard(
                    title = strings.leadSourceTitle,
                    subtitle = "Genuine inquiry acquisition channels across ANRIVONTECHX",
                    entries = analytics.leadSourceSeries.map { src ->
                        BarChartEntry(
                            label = src.label,
                            value = src.count.toFloat(),
                            displayValue = "${src.count}"
                        )
                    }
                )
            }
        }

        item {
            val totalQuotes = analytics.pendingQuotations + analytics.confirmedQuotations
            val totalVolume = analytics.totalClients + analytics.totalProjects + totalQuotes +
                analytics.activeLeads + analytics.pendingDemos + analytics.openTickets
            if (totalVolume == 0) {
                EmptyStateCard(
                    title = "No Operations Volume Yet",
                    description = "Real-time record counts across clients, projects, quotations, leads, demos, and tickets will display here."
                )
            } else {
                AnalyticsBarChartCard(
                    title = "CRM & Operations Volume",
                    subtitle = "Live record distribution across ANRIVONTECHX collections",
                    entries = listOf(
                        BarChartEntry("Clients", analytics.totalClients.toFloat(), "${analytics.totalClients}"),
                        BarChartEntry("Projects", analytics.totalProjects.toFloat(), "${analytics.totalProjects}"),
                        BarChartEntry("Quotes", totalQuotes.toFloat(), "$totalQuotes"),
                        BarChartEntry("Leads", analytics.activeLeads.toFloat(), "${analytics.activeLeads}"),
                        BarChartEntry("Demos", analytics.pendingDemos.toFloat(), "${analytics.pendingDemos}"),
                        BarChartEntry("Tickets", analytics.openTickets.toFloat(), "${analytics.openTickets}")
                    )
                )
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun AdminProductsPane(
    products: List<ProductItem>,
    isBusy: Boolean,
    onAddClick: () -> Unit,
    onTogglePublished: (ProductItem) -> Unit,
    onDelete: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                eyebrow = "Catalog Management (INR)",
                title = "Manage Products (${products.size})",
                subtitle = "Live software catalog stored in Cloud Firestore in INR.",
                trailing = {
                    Button(
                        onClick = onAddClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy),
                        modifier = Modifier.testTag("admin_add_product_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }

        if (products.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Products Yet",
                    description = "Create your first software product in INR to publish it to ANRIVONTECHX clients.",
                    action = {
                        Button(
                            onClick = onAddClick,
                            colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                        ) {
                            Text("Create First Product", color = Color.White)
                        }
                    }
                )
            }
        } else {
            items(products, key = { it.id.ifBlank { it.code } }) { prod ->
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
                            Column(modifier = Modifier.weight(1f)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(prod.code, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                    Text(prod.category, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(prod.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                            }
                            StatusPill(status = if (prod.published) "PUBLISHED" else "DRAFT")
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${formatInr(prod.monthlyPrice)}/mo  •  ${formatInr(prod.annualPrice)}/yr  •  ${formatInr(prod.oneTimePrice)} one-time",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (prod.id.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = { onTogglePublished(prod) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(if (prod.published) "Unpublish" else "Publish")
                                }
                                IconButton(
                                    onClick = { onDelete(prod.id) },
                                    enabled = !isBusy
                                ) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete product", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun AdminPricingPane(
    plans: List<PricingPlanItem>,
    isBusy: Boolean,
    onAddClick: () -> Unit,
    onEditClick: (PricingPlanItem) -> Unit,
    onDelete: (String) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                eyebrow = "Live INR Rate Card",
                title = "INR Pricing Plans (${plans.size})",
                subtitle = "Create and edit official packages in Indian Rupees (₹). Live plans sync immediately to Home, Pricing & AI Assistant.",
                trailing = {
                    Button(
                        onClick = onAddClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy),
                        modifier = Modifier.testTag("admin_add_plan_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New ₹ Plan", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }
        if (plans.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Pricing Plans Published Yet",
                    description = "No unconfigured or sample pricing is displayed. Tap 'New ₹ Plan' to publish genuine INR packages into Cloud Firestore.",
                    action = {
                        Button(
                            onClick = onAddClick,
                            colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                        ) {
                            Text("Create First ₹ Plan", color = Color.White)
                        }
                    }
                )
            }
        } else {
            items(plans, key = { it.id.ifBlank { it.name } }) { plan ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(plan.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${plan.billingCycle.replace('_', ' ')}  •  ${if (plan.effectivePriceInr <= 0L) "Custom INR" else formatInr(plan.effectivePriceInr)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(plan.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (plan.id.isNotBlank()) {
                            IconButton(onClick = { onEditClick(plan) }, enabled = !isBusy) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit INR plan", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onDelete(plan.id) }, enabled = !isBusy) {
                                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete plan", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun AdminClientsPane(
    clients: List<UserProfile>,
    isBusy: Boolean,
    onToggleStatus: (UserProfile) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                eyebrow = "Client Directory",
                title = "Registered Clients (${clients.size})",
                subtitle = "Authenticated user accounts and RBAC access status."
            )
        }
        if (clients.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Client Profiles Yet",
                    description = "Client accounts appear automatically when users sign in with Google."
                )
            }
        } else {
            items(clients, key = { it.id.ifBlank { it.userId } }) { client ->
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(client.fullName, style = MaterialTheme.typography.titleMedium)
                                Text(client.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(status = client.accountStatus)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${client.role}  •  ${client.companyName.ifBlank { client.industry }}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            if (client.role != "SUPER_ADMIN") {
                                OutlinedButton(
                                    onClick = { onToggleStatus(client) },
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(if (client.accountStatus == "ACTIVE") "Suspend" else "Reactivate")
                                }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }
}

@Composable
private fun AdminProductDialog(
    onDismiss: () -> Unit,
    onSave: (ProductItem) -> Unit
) {
    var code by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("") }
    var tagline by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var featuresCsv by remember { mutableStateOf("") }
    var monthly by remember { mutableStateOf("") }
    var annual by remember { mutableStateOf("") }
    var oneTime by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Add Software Product (INR)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("SKU Code *") }, singleLine = true)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name *") }, singleLine = true)
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category *") }, singleLine = true)
                OutlinedTextField(value = tagline, onValueChange = { tagline = it }, label = { Text("Tagline *") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description *") }, minLines = 2)
                OutlinedTextField(value = featuresCsv, onValueChange = { featuresCsv = it }, label = { Text("Features (comma separated) *") })
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = monthly, onValueChange = { monthly = it.filter { ch -> ch.isDigit() } }, label = { Text("Mo ₹") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = annual, onValueChange = { annual = it.filter { ch -> ch.isDigit() } }, label = { Text("Yr ₹") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = oneTime, onValueChange = { oneTime = it.filter { ch -> ch.isDigit() } }, label = { Text("1x ₹") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                if (error != null) {
                    Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val features = featuresCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    when {
                        code.trim().length < 2 -> error = "SKU Code must be at least 2 characters."
                        name.trim().length < 2 -> error = "Product Name must be at least 2 characters."
                        category.trim().length < 2 -> error = "Category is required."
                        tagline.trim().length < 2 -> error = "Tagline is required."
                        description.trim().length < 5 -> error = "Description must be at least 5 characters."
                        features.isEmpty() -> error = "Enter at least one feature."
                        else -> onSave(
                            ProductItem(
                                code = code.trim(),
                                name = name.trim(),
                                category = category.trim(),
                                tagline = tagline.trim(),
                                description = description.trim(),
                                features = features,
                                monthlyPrice = monthly.toLongOrNull() ?: 0L,
                                annualPrice = annual.toLongOrNull() ?: 0L,
                                oneTimePrice = oneTime.toLongOrNull() ?: 0L,
                                currency = CURRENCY_CODE_INR,
                                published = true,
                                featured = true,
                                demoTag = false
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
            ) { Text("Save Product", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AdminPricingPlanDialog(
    existingPlan: PricingPlanItem?,
    onDismiss: () -> Unit,
    onSave: (PricingPlanItem) -> Unit
) {
    var name by remember(existingPlan?.id) { mutableStateOf(existingPlan?.name.orEmpty()) }
    var cycle by remember(existingPlan?.id) { mutableStateOf(existingPlan?.billingCycle ?: "STARTING_FROM") }
    var price by remember(existingPlan?.id) {
        mutableStateOf(existingPlan?.effectivePriceInr?.takeIf { it > 0L }?.toString().orEmpty())
    }
    var subtitle by remember(existingPlan?.id) { mutableStateOf(existingPlan?.subtitle.orEmpty()) }
    var highlightsCsv by remember(existingPlan?.id) {
        mutableStateOf(existingPlan?.highlights?.joinToString(", ").orEmpty())
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (existingPlan == null) "Create INR Pricing Plan" else "Edit INR Pricing Plan", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Package Name *") }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("STARTING_FROM", "ONE_TIME", "MONTHLY", "ANNUAL", "CUSTOM")) { c ->
                        FilterChip(
                            selected = cycle == c,
                            onClick = { cycle = c },
                            label = { Text(c.replace('_', ' ')) }
                        )
                    }
                }
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Starting Price INR (₹, 0 for Custom)") },
                    singleLine = true
                )
                OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle *") }, singleLine = true)
                OutlinedTextField(value = highlightsCsv, onValueChange = { highlightsCsv = it }, label = { Text("Highlights (comma separated) *") })
                if (error != null) {
                    Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val highlights = highlightsCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    when {
                        name.trim().length < 2 -> error = "Package Name must be at least 2 characters."
                        subtitle.trim().length < 2 -> error = "Subtitle is required."
                        highlights.isEmpty() -> error = "Enter at least one highlight."
                        else -> onSave(
                            PricingPlanItem(
                                id = existingPlan?.id.orEmpty(),
                                name = name.trim(),
                                billingCycle = cycle,
                                priceInr = price.toLongOrNull() ?: 0L,
                                currency = CURRENCY_CODE_INR,
                                subtitle = subtitle.trim(),
                                highlights = highlights,
                                popular = existingPlan?.popular ?: false,
                                published = existingPlan?.published ?: true,
                                indicative = true,
                                demoTag = false
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
            ) { Text("Save ₹ Plan", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
