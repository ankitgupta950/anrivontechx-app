package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityLogItem
import com.example.data.AnrivonExtendedRepository
import com.example.data.AnrivonRepository
import com.example.data.BROADCAST_ALL_CLIENTS
import com.example.data.DeletionRequestItem
import com.example.data.DemoAuditRecord
import com.example.data.DemoRequestItem
import com.example.data.EmployeeItem
import com.example.data.InvoiceItem
import com.example.data.LeadItem
import com.example.data.NotificationItem
import com.example.data.OfficialAnnouncementItem
import com.example.data.PricingPlanItem
import com.example.data.ProductItem
import com.example.data.ProjectItem
import com.example.data.QuotationItem
import com.example.data.SiteContentConfig
import com.example.data.SocialMediaConfig
import com.example.data.SubscriptionItem
import com.example.data.SupportTicketItem
import com.example.data.TeamAppointmentFormatter
import com.example.data.TeamAppointmentItem
import com.example.data.TeamAppointmentRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.data.toUserFriendlyMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MonthlyMetricPoint(
    val monthLabel: String,
    val amountInr: Long,
)

data class StatusCountPoint(
    val label: String,
    val count: Int,
)

enum class AnalyticsTimeframe(val label: String) {
    ALL_TIME("All Time"),
    LAST_30_DAYS("30 Days"),
    LAST_90_DAYS("90 Days"),
    THIS_YEAR("This Year")
}

data class BusinessAnalyticsSummary(
    val totalRevenueInr: Long = 0L,
    val activeSubscriptions: Int = 0,
    val totalClients: Int = 0,
    val totalProjects: Int = 0,
    val activeProjects: Int = 0,
    val completedProjects: Int = 0,
    val averageProjectProgress: Int = 0,
    val pendingDemos: Int = 0,
    val openTickets: Int = 0,
    val newLeads: Int = 0,
    val activeLeads: Int = 0,
    val convertedLeads: Int = 0,
    val conversionRatePercent: Int = 0,
    val publishedProducts: Int = 0,
    val paidInvoicesTotalInr: Long = 0L,
    val dueInvoicesTotalInr: Long = 0L,
    val pendingQuotations: Int = 0,
    val confirmedQuotations: Int = 0,
    val collectionRatePercent: Int = 0,
    val averageInvoiceInr: Long = 0L,
    val quotationApprovalRatePercent: Int = 0,
    val monthlyRevenueSeries: List<MonthlyMetricPoint> = emptyList(),
    val projectStatusSeries: List<StatusCountPoint> = emptyList(),
    val leadSourceSeries: List<StatusCountPoint> = emptyList(),
)

/**
 * Pure, deterministic analytics & CRM assignment logic — fully testable via JVM unit tests.
 */
object AnalyticsCalculator {

    private fun parseIsoDateMillis(isoDate: String): Long? {
        val clean = isoDate.trim().take(10)
        if (clean.length < 10) return null
        return runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(clean)?.time
        }.getOrNull()
    }

    private fun isWithinTimeframe(
        timestampMillis: Long?,
        isoDateFallback: String,
        timeframe: AnalyticsTimeframe,
        nowMillis: Long
    ): Boolean {
        if (timeframe == AnalyticsTimeframe.ALL_TIME) return true
        val recordMillis = timestampMillis ?: parseIsoDateMillis(isoDateFallback) ?: return true
        val cutoffMillis = when (timeframe) {
            AnalyticsTimeframe.ALL_TIME -> 0L
            AnalyticsTimeframe.LAST_30_DAYS -> nowMillis - (30L * 24L * 60L * 60L * 1000L)
            AnalyticsTimeframe.LAST_90_DAYS -> nowMillis - (90L * 24L * 60L * 60L * 1000L)
            AnalyticsTimeframe.THIS_YEAR -> {
                val yearStr = SimpleDateFormat("yyyy", Locale.US).format(Date(nowMillis))
                parseIsoDateMillis("$yearStr-01-01") ?: 0L
            }
        }
        return recordMillis >= cutoffMillis
    }

    fun computeForTimeframe(
        timeframe: AnalyticsTimeframe,
        products: List<ProductItem>,
        subs: List<SubscriptionItem>,
        invoices: List<InvoiceItem>,
        quotations: List<QuotationItem>,
        projects: List<ProjectItem>,
        demos: List<DemoRequestItem>,
        leads: List<LeadItem>,
        tickets: List<SupportTicketItem>,
        clients: List<UserProfile>,
        nowMillis: Long = System.currentTimeMillis()
    ): BusinessAnalyticsSummary {
        if (timeframe == AnalyticsTimeframe.ALL_TIME) {
            return compute(products, subs, invoices, quotations, projects, demos, leads, tickets, clients)
        }
        return compute(
            products = products,
            subs = subs,
            invoices = invoices.filter {
                isWithinTimeframe(it.createdAt?.toDate()?.time, it.paidAtDate.ifBlank { it.issuedDate }, timeframe, nowMillis)
            },
            quotations = quotations.filter {
                isWithinTimeframe(it.createdAt?.toDate()?.time, "", timeframe, nowMillis)
            },
            projects = projects.filter {
                isWithinTimeframe(it.createdAt?.toDate()?.time, it.startDate, timeframe, nowMillis)
            },
            demos = demos.filter {
                isWithinTimeframe(it.createdAt?.toDate()?.time, it.preferredDate, timeframe, nowMillis)
            },
            leads = leads.filter {
                isWithinTimeframe(it.createdAt?.toDate()?.time, it.followUpDate, timeframe, nowMillis)
            },
            tickets = tickets.filter {
                isWithinTimeframe(it.createdAt?.toDate()?.time, "", timeframe, nowMillis)
            },
            clients = clients
        )
    }

    fun compute(
        products: List<ProductItem>,
        subs: List<SubscriptionItem>,
        invoices: List<InvoiceItem>,
        quotations: List<QuotationItem>,
        projects: List<ProjectItem>,
        demos: List<DemoRequestItem>,
        leads: List<LeadItem>,
        tickets: List<SupportTicketItem>,
        clients: List<UserProfile>,
    ): BusinessAnalyticsSummary {
        val activeSubs = subs.filter { it.status == "ACTIVE" || it.status == "TRIAL" }
        val paidInvoices = invoices.filter { it.status == "PAID" }
        val paidSum = paidInvoices.sumOf { it.effectiveAmountInr }
        val dueSum = invoices.filter { it.status == "DUE" || it.status == "OVERDUE" }.sumOf { it.effectiveAmountInr }
        val subRev = activeSubs.sumOf { it.effectiveAmountInr }

        val billedTotal = paidSum + dueSum
        val collectionRate = if (billedTotal <= 0L) 0 else ((paidSum * 100.0) / billedTotal).toInt()
        val avgInvoice = if (invoices.isEmpty()) 0L else (invoices.sumOf { it.effectiveAmountInr } / invoices.size)

        val activeProj = projects.count { it.status in setOf("PLANNING", "IN_PROGRESS", "REVIEW") }
        val completedProj = projects.count { it.status == "COMPLETED" || it.status == "DELIVERED" }
        val avgProgress = if (projects.isEmpty()) 0 else (projects.sumOf { it.progressPercent } / projects.size)

        val newLeadsCount = leads.count { it.status == "NEW" }
        val convertedCount = leads.count { it.status == "CONVERTED" || it.status == "WON" }
        val conversionPct = if (leads.isEmpty()) 0 else ((convertedCount * 100.0) / leads.size).toInt()

        val confirmedQuotesCount = quotations.count { it.status == "CONFIRMED_QUOTATION" }
        val quoteApprovalPct = if (quotations.isEmpty()) 0 else ((confirmedQuotesCount * 100.0) / quotations.size).toInt()

        val monthlySeries = paidInvoices
            .groupBy { inv ->
                val raw = inv.paidAtDate.ifBlank { inv.issuedDate }.trim()
                if (raw.length >= 7) raw.substring(0, 7) else "Other"
            }
            .toSortedMap()
            .entries
            .toList()
            .takeLast(6)
            .map { (month, list) ->
                MonthlyMetricPoint(
                    monthLabel = if (month.length == 7) month.substring(2) else month,
                    amountInr = list.sumOf { it.effectiveAmountInr }
                )
            }

        val projectSeries = listOf(
            StatusCountPoint("Plan", projects.count { it.status == "PLANNING" }),
            StatusCountPoint("Active", projects.count { it.status == "IN_PROGRESS" }),
            StatusCountPoint("Review", projects.count { it.status == "REVIEW" }),
            StatusCountPoint("Deliv.", projects.count { it.status == "DELIVERED" }),
            StatusCountPoint("Done", projects.count { it.status == "COMPLETED" }),
            StatusCountPoint("Hold", projects.count { it.status == "ON_HOLD" }),
        )

        val leadSourceSeries = leads
            .groupBy { it.source.ifBlank { "DIRECT" }.uppercase() }
            .entries
            .sortedByDescending { it.value.size }
            .take(5)
            .map { (src, list) ->
                val shortLabel = src
                    .replace("CONTACT_FORM", "Contact")
                    .replace("SERVICE_INQUIRY", "Service")
                    .replace("WHATSAPP", "WhatsApp")
                    .replace("AI_CHAT", "AI Chat")
                    .take(10)
                StatusCountPoint(shortLabel, list.size)
            }

        return BusinessAnalyticsSummary(
            totalRevenueInr = maxOf(subRev, paidSum),
            activeSubscriptions = activeSubs.size,
            totalClients = clients.size,
            totalProjects = projects.size,
            activeProjects = activeProj,
            completedProjects = completedProj,
            averageProjectProgress = avgProgress,
            pendingDemos = demos.count { it.status == "PENDING" || it.status == "SCHEDULED" },
            openTickets = tickets.count { it.status == "OPEN" || it.status == "IN_PROGRESS" },
            newLeads = newLeadsCount,
            activeLeads = leads.count { it.status !in setOf("LOST", "REJECTED") },
            convertedLeads = convertedCount,
            conversionRatePercent = conversionPct,
            publishedProducts = products.count { it.published },
            paidInvoicesTotalInr = paidSum,
            dueInvoicesTotalInr = dueSum,
            pendingQuotations = quotations.count { it.status == "ESTIMATE_REQUESTED" || it.status == "UNDER_REVIEW" },
            confirmedQuotations = confirmedQuotesCount,
            collectionRatePercent = collectionRate,
            averageInvoiceInr = avgInvoice,
            quotationApprovalRatePercent = quoteApprovalPct,
            monthlyRevenueSeries = monthlySeries,
            projectStatusSeries = projectSeries,
            leadSourceSeries = leadSourceSeries,
        )
    }

    /**
     * Picks the active Sales/Management employee (or any active employee fallback) with the fewest active leads.
     */
    fun pickAutoAssignee(employees: List<EmployeeItem>, leads: List<LeadItem>): EmployeeItem? {
        val activePool = employees.filter { it.active }
        if (activePool.isEmpty()) return null
        val salesPool = activePool.filter { it.department == "SALES" || it.department == "MANAGEMENT" }
            .ifEmpty { activePool }
        val openLeads = leads.filter { it.status !in setOf("CONVERTED", "WON", "LOST", "REJECTED") }
        return salesPool.minByOrNull { emp ->
            openLeads.count {
                it.assignedTo.equals(emp.fullName, ignoreCase = true) ||
                    it.assignedTo.equals(emp.email, ignoreCase = true)
            }
        }
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AnrivonViewModel(
    private val repository: AnrivonRepository,
    private val extRepository: AnrivonExtendedRepository,
    private val teamAppointmentRepository: TeamAppointmentRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserName: String,
    val isEmailVerified: Boolean,
    val currentUserPhone: String = "",
    val currentAuthMethod: String = "GOOGLE",
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedbackEvents = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val feedbackEvents = _feedbackEvents.asSharedFlow()

    private val _demoAuditRecords = MutableStateFlow<List<DemoAuditRecord>?>(null)
    val demoAuditRecords: StateFlow<List<DemoAuditRecord>?> = _demoAuditRecords.asStateFlow()

    init {
        viewModelScope.launch {
            val adminRes = repository.resolveIsAdmin(currentUserId, currentUserEmail, isEmailVerified)
            val resolvedAdmin = adminRes.getOrDefault(false)
            _isAdmin.value = resolvedAdmin
            val isMobileOtp = currentAuthMethod == "MOBILE_OTP" && currentUserPhone.isNotBlank()
            repository.ensureUserProfile(
                uid = currentUserId,
                displayName = currentUserName,
                email = currentUserEmail,
                isAdmin = resolvedAdmin,
                phone = currentUserPhone,
                authMethod = if (isMobileOtp) "MOBILE_OTP" else "GOOGLE",
                phoneVerified = isMobileOtp,
            )
        }
    }

    private fun actorRoleLabel(): String = if (_isAdmin.value) "SUPER_ADMIN" else "CLIENT"

    private fun <T> Flow<T>.toSafeUiState(tag: String, fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream failure [$tag]", rootError)
                emit(UiState.Error(rootError.toUserFriendlyMessage(fallbackError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId)
            .toSafeUiState("profile", "Unable to load profile")

    val productsState: StateFlow<UiState<List<ProductItem>>> =
        _isAdmin.flatMapLatest { admin ->
            repository.observeProducts(admin)
        }.toSafeUiState("products", "Unable to load product catalog")

    val pricingPlansState: StateFlow<UiState<List<PricingPlanItem>>> =
        _isAdmin.flatMapLatest { admin ->
            repository.observePricingPlans(admin)
        }.toSafeUiState("pricing", "Unable to load pricing plans")

    val socialMediaState: StateFlow<SocialMediaConfig> =
        repository.observeSocialMediaConfig()
            .map { it ?: SocialMediaConfig.defaultAnrivon() }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Stream failure [social_media]", firestoreError ?: error)
                emit(SocialMediaConfig.defaultAnrivon())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = SocialMediaConfig.defaultAnrivon()
            )

    val siteContentState: StateFlow<SiteContentConfig> =
        extRepository.observeSiteContent()
            .map { it ?: SiteContentConfig.defaultContent() }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "Stream failure [site_content]", firestoreError ?: error)
                emit(SiteContentConfig.defaultContent())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = SiteContentConfig.defaultContent()
            )

    val projectsState: StateFlow<UiState<List<ProjectItem>>> =
        _isAdmin.flatMapLatest { admin ->
            extRepository.observeProjects(currentUserId, admin)
        }.toSafeUiState("projects", "Unable to load projects")

    val employeesState: StateFlow<UiState<List<EmployeeItem>>> =
        _isAdmin.flatMapLatest { admin ->
            extRepository.observeEmployees(admin)
        }.toSafeUiState("employees", "Unable to load employees")

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> =
        _isAdmin.flatMapLatest { admin ->
            extRepository.observeNotifications(currentUserId, admin)
        }.toSafeUiState("notifications", "Unable to load notifications")

    val teamAppointmentsState: StateFlow<UiState<List<TeamAppointmentItem>>> =
        _isAdmin.flatMapLatest { admin ->
            teamAppointmentRepository.observeTeamAppointments(admin)
        }.toSafeUiState("team_appointments", "Unable to load official team appointments")

    val officialAnnouncementsState: StateFlow<UiState<List<OfficialAnnouncementItem>>> =
        _isAdmin.flatMapLatest { admin ->
            teamAppointmentRepository.observeOfficialAnnouncements(admin)
        }.toSafeUiState("official_announcements", "Unable to load official announcements")

    val unreadNotificationsCount: StateFlow<Int> =
        notificationsState.map { state ->
            (state as? UiState.Success)?.data?.count { !it.read } ?: 0
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = 0
        )

    val activityLogsState: StateFlow<UiState<List<ActivityLogItem>>> =
        _isAdmin.flatMapLatest { admin ->
            extRepository.observeActivityLogs(admin)
        }.toSafeUiState("activity_logs", "Unable to load activity logs")

    val deletionRequestsState: StateFlow<UiState<List<DeletionRequestItem>>> =
        _isAdmin.flatMapLatest { admin ->
            extRepository.observeDeletionRequests(currentUserId, admin)
        }.toSafeUiState("deletion_requests", "Unable to load privacy requests")

    val demoRequestsState: StateFlow<UiState<List<DemoRequestItem>>> =
        _isAdmin.flatMapLatest { admin ->
            repository.observeDemoRequests(currentUserId, admin)
        }.toSafeUiState("demo_requests", "Unable to load demo requests")

    val leadsState: StateFlow<UiState<List<LeadItem>>> =
        _isAdmin.flatMapLatest { admin ->
            repository.observeLeads(currentUserId, admin)
        }.toSafeUiState("leads", "Unable to load inquiries")

    val subscriptionsState: StateFlow<UiState<List<SubscriptionItem>>> =
        _isAdmin.flatMapLatest { admin ->
            repository.observeSubscriptions(currentUserId, admin)
        }.toSafeUiState("subscriptions", "Unable to load subscriptions")

    val invoicesState: StateFlow<UiState<List<InvoiceItem>>> =
        _isAdmin.flatMapLatest { admin ->
            repository.observeInvoices(currentUserId, admin)
        }.toSafeUiState("invoices", "Unable to load invoices")

    val supportTicketsState: StateFlow<UiState<List<SupportTicketItem>>> =
        _isAdmin.flatMapLatest { admin ->
            repository.observeSupportTickets(currentUserId, admin)
        }.toSafeUiState("support_tickets", "Unable to load support tickets")

    val quotationsState: StateFlow<UiState<List<QuotationItem>>> =
        _isAdmin.flatMapLatest { admin ->
            repository.observeQuotations(currentUserId, admin)
        }.toSafeUiState("quotations", "Unable to load quotations")

    val allClientsState: StateFlow<UiState<List<UserProfile>>> =
        _isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllClients() else flowOf(emptyList())
        }.toSafeUiState("clients", "Unable to load client directory")

    val analyticsState: StateFlow<BusinessAnalyticsSummary> = combine(
        combine(productsState, subscriptionsState, invoicesState, quotationsState, projectsState) { p, s, i, q, pr ->
            listOf(p, s, i, q, pr)
        },
        combine(demoRequestsState, leadsState, supportTicketsState, allClientsState) { d, l, t, c ->
            listOf(d, l, t, c)
        }
    ) { firstGroup, secondGroup ->
        @Suppress("UNCHECKED_CAST")
        val products = (firstGroup[0] as? UiState.Success<List<ProductItem>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val subs = (firstGroup[1] as? UiState.Success<List<SubscriptionItem>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val invoices = (firstGroup[2] as? UiState.Success<List<InvoiceItem>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val quotations = (firstGroup[3] as? UiState.Success<List<QuotationItem>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val projects = (firstGroup[4] as? UiState.Success<List<ProjectItem>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val demos = (secondGroup[0] as? UiState.Success<List<DemoRequestItem>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val leads = (secondGroup[1] as? UiState.Success<List<LeadItem>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val tickets = (secondGroup[2] as? UiState.Success<List<SupportTicketItem>>)?.data.orEmpty()
        @Suppress("UNCHECKED_CAST")
        val clients = (secondGroup[3] as? UiState.Success<List<UserProfile>>)?.data.orEmpty()

        AnalyticsCalculator.compute(
            products = products,
            subs = subs,
            invoices = invoices,
            quotations = quotations,
            projects = projects,
            demos = demos,
            leads = leads,
            tickets = tickets,
            clients = clients
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = BusinessAnalyticsSummary()
    )

    private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = block()
                if (res.isSuccess) {
                    _feedbackEvents.tryEmit(successMessage)
                } else {
                    val msg = res.exceptionOrNull()?.toUserFriendlyMessage("Operation failed.")
                        ?: "Operation failed."
                    _feedbackEvents.tryEmit(msg)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    private suspend fun logAudit(action: String, collection: String, targetId: String, summary: String) {
        extRepository.appendActivityLog(
            actorEmail = currentUserEmail.ifBlank { currentUserPhone.ifBlank { currentUserId } },
            actorRole = actorRoleLabel(),
            action = action,
            targetCollection = collection,
            targetId = targetId,
            summary = summary
        )
    }

    // --- CLIENT ACTIONS ---

    fun submitDemoRequest(
        fullName: String,
        email: String,
        companyName: String,
        phone: String,
        productName: String,
        preferredDate: String,
        notes: String
    ) = runMutation("Demo request submitted! Track status in your Client Portal.") {
        val res = repository.createDemoRequest(fullName, email, companyName, phone, productName, preferredDate, notes)
        if (res.isSuccess) logAudit("CREATE_DEMO", "demo_requests", currentUserId, "Demo requested for $productName by $fullName")
        res
    }

    fun cancelDemoRequest(requestId: String) = runMutation("Demo request cancelled.") {
        repository.cancelDemoRequest(requestId)
    }

    fun submitContactLead(
        name: String,
        email: String,
        phone: String,
        company: String,
        subject: String,
        message: String,
        source: String = "CONTACT_FORM"
    ) = runMutation("Thank you! Your inquiry has been received by ANRIVONTECHX.") {
        val res = repository.createLead(name, email, phone, company, subject, message, source)
        if (res.isSuccess) logAudit("CREATE_LEAD", "leads", currentUserId, "Lead submitted: $subject ($source)")
        res
    }

    fun createSupportTicket(
        productName: String,
        subject: String,
        description: String,
        priority: String,
        attachmentName: String = "",
        attachmentUrl: String = ""
    ) = runMutation("Support ticket opened. Our engineering team will respond shortly.") {
        val profile = (userProfile.value as? UiState.Success)?.data
        val res = extRepository.createSupportTicketWithAttachment(
            clientName = profile?.fullName?.ifBlank { currentUserName } ?: currentUserName,
            clientEmail = profile?.email?.ifBlank { currentUserEmail } ?: currentUserEmail,
            productName = productName,
            subject = subject,
            description = description,
            priority = priority,
            attachmentName = attachmentName,
            attachmentUrl = attachmentUrl
        )
        res.map { id ->
            logAudit("CREATE_TICKET", "support_tickets", id, "Support ticket opened: $subject ($priority)")
        }
    }

    fun closeSupportTicket(ticketId: String) = runMutation("Support ticket marked as closed.") {
        repository.closeSupportTicket(ticketId)
    }

    fun updateProfile(
        fullName: String,
        companyName: String,
        phone: String,
        industry: String
    ) = runMutation("Profile updated successfully.") {
        val existing = (userProfile.value as? UiState.Success)?.data
        val effectivePhone = if (existing?.authMethod == "MOBILE_OTP" && existing.phoneVerified && existing.phone.isNotBlank()) {
            existing.phone
        } else {
            phone
        }
        repository.updateOwnProfile(currentUserId, fullName, companyName, effectivePhone, industry)
    }

    fun saveUserConsent(accepted: Boolean) = runMutation(
        if (accepted) "Privacy Policy & Terms consent recorded." else "Consent preference updated."
    ) {
        val res = extRepository.saveUserConsent(currentUserId, accepted)
        if (res.isSuccess) logAudit("USER_CONSENT", "users", currentUserId, "User privacy consent set to $accepted")
        res
    }

    fun submitQuotationRequest(
        clientName: String,
        clientEmail: String,
        clientPhone: String,
        companyName: String,
        selectedServices: List<String>,
        requirements: String,
        timeline: String,
        estimatedAmountInr: Long,
        includesExclusionsAck: Boolean
    ) = runMutation("Quotation request submitted! Track indicative estimate & confirmed INR quote in Client Portal.") {
        val res = repository.createQuotationRequest(
            clientName = clientName,
            clientEmail = clientEmail,
            clientPhone = clientPhone,
            companyName = companyName,
            selectedServices = selectedServices,
            requirements = requirements,
            timeline = timeline,
            estimatedAmountInr = estimatedAmountInr,
            includesExclusionsAck = includesExclusionsAck
        )
        if (res.isSuccess) {
            logAudit("REQUEST_QUOTATION", "quotations", currentUserId, "Estimate ${formatInr(estimatedAmountInr)} for ${selectedServices.joinToString(", ")}")
        }
        res
    }

    fun declineQuotationClient(quotationId: String) = runMutation("Quotation request withdrawn.") {
        repository.declineQuotationClient(quotationId)
    }

    fun addProjectComment(project: ProjectItem, message: String) = runMutation("Comment posted to project timeline.") {
        val profile = (userProfile.value as? UiState.Success)?.data
        val author = profile?.fullName?.ifBlank { currentUserName } ?: currentUserName.ifBlank { currentUserEmail }
        val dateStr = SimpleDateFormat("dd MMM, HH:mm", Locale.US).format(Date())
        val res = extRepository.addProjectComment(
            project = project,
            authorName = author,
            authorRole = actorRoleLabel(),
            message = message,
            createdAtStr = dateStr
        )
        if (res.isSuccess) {
            logAudit("PROJECT_COMMENT", "projects", project.id, "Comment added on '${project.title}'")
        }
        res
    }

    fun confirmProjectDeliveryClient(project: ProjectItem) = runMutation("Project delivery confirmed! Thank you for partnering with ANRIVONTECHX.") {
        val res = extRepository.confirmProjectDeliveryClient(project.id)
        if (res.isSuccess) {
            logAudit("CONFIRM_DELIVERY", "projects", project.id, "Client confirmed delivery for '${project.title}'")
        }
        res
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            extRepository.markNotificationRead(notificationId)
        }
    }

    fun setNotificationReadState(notificationId: String, read: Boolean) {
        viewModelScope.launch {
            extRepository.setNotificationReadState(notificationId, read)
        }
    }

    fun markAllNotificationsRead(unreadPersonalIds: List<String>) {
        if (unreadPersonalIds.isEmpty()) return
        viewModelScope.launch {
            var marked = 0
            unreadPersonalIds.forEach { id ->
                if (extRepository.markNotificationRead(id).isSuccess) {
                    marked++
                }
            }
            if (marked > 0) {
                _feedbackEvents.tryEmit("Marked $marked notification${if (marked == 1) "" else "s"} as read.")
            }
        }
    }

    fun submitDataDeletionRequest(reason: String) = runMutation("Data deletion request submitted to ANRIVONTECHX Privacy Team.") {
        val res = extRepository.submitDeletionRequest(
            email = currentUserEmail.ifBlank { com.example.data.CompanyStaticContent.OFFICIAL_EMAIL },
            requestType = "DATA_DELETION",
            reason = reason
        )
        if (res.isSuccess) logAudit("DATA_DELETION_REQUEST", "deletion_requests", currentUserId, "Client submitted data deletion request")
        res
    }

    fun deleteAccountSelfService(reason: String, onDeleted: () -> Unit) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = extRepository.deleteOwnAccountAndProfile(reason)
                if (res.isSuccess) {
                    _feedbackEvents.tryEmit("Account and profile deleted.")
                    onDeleted()
                } else {
                    val err = res.exceptionOrNull()
                    val msg = if (err?.javaClass?.simpleName?.contains("RecentLogin", ignoreCase = true) == true) {
                        "For security, please sign out and sign in with Google again before deleting your account."
                    } else {
                        err?.toUserFriendlyMessage("Unable to delete account right now.")
                            ?: "Unable to delete account right now."
                    }
                    _feedbackEvents.tryEmit(msg)
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    // --- ADMIN ACTIONS ---

    fun saveProjectAdmin(project: ProjectItem) = runMutation("Project '${project.title}' saved.") {
        val res = extRepository.saveProjectAdmin(project)
        res.map { projId ->
            logAudit("SAVE_PROJECT", "projects", projId, "Saved project '${project.title}' (${project.status}, ${project.progressPercent}%)")
            extRepository.createNotificationAdmin(
                targetUserId = project.userId,
                title = "Project Update: ${project.title}",
                body = "Status is now ${project.status.replace('_', ' ')} (${project.progressPercent}% complete). Est. delivery: ${project.estimatedDeliveryDate}.",
                category = "PROJECT",
                actionTarget = "PORTAL_PROJECTS"
            )
        }
    }

    fun saveEmployeeAdmin(employee: EmployeeItem) = runMutation("Team member '${employee.fullName}' saved.") {
        val res = extRepository.saveEmployeeAdmin(employee)
        res.map { empId ->
            logAudit("SAVE_EMPLOYEE", "employees", empId, "Updated employee ${employee.fullName} (${employee.department} · ${employee.accessLevel})")
        }
    }

    fun deleteEmployeeAdmin(employeeId: String) = runMutation("Team member removed.") {
        val res = extRepository.deleteEmployeeAdmin(employeeId)
        if (res.isSuccess) logAudit("DELETE_EMPLOYEE", "employees", employeeId, "Removed employee record $employeeId")
        res
    }

    fun setUserRbacRoleAdmin(targetUid: String, targetEmail: String, newRole: String) =
        runMutation("RBAC role updated to $newRole for $targetEmail.") {
            val res = extRepository.setUserRbacRoleAdmin(targetUid, targetEmail, newRole, currentUserEmail)
            if (res.isSuccess) {
                logAudit("UPDATE_RBAC", "admins", targetUid, "Assigned role $newRole to $targetEmail")
            }
            res
        }

    fun broadcastAnnouncementAdmin(title: String, body: String, targetUserId: String = BROADCAST_ALL_CLIENTS) =
        runMutation("Notification published.") {
            val res = extRepository.createNotificationAdmin(
                targetUserId = targetUserId,
                title = title,
                body = body,
                category = "ANNOUNCEMENT",
                actionTarget = "NOTIFICATIONS"
            )
            if (res.isSuccess) {
                logAudit("SEND_ANNOUNCEMENT", "notifications", targetUserId, "Sent announcement: $title")
            }
            res
        }

    // --- OFFICIAL TEAM APPOINTMENTS & AUTO/MANUAL ANNOUNCEMENTS (ADMIN ONLY) ---

    fun initializeOfficialTeamRosterAdmin() {
        if (_isBusy.value || !_isAdmin.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = teamAppointmentRepository.initializeOfficialRosterAdmin()
                if (res.isSuccess) {
                    val created = res.getOrDefault(0)
                    logAudit(
                        "INIT_TEAM_APPOINTMENTS",
                        "team_appointments",
                        "official_roster",
                        "Initialized $created official AnrivonTechX team appointment(s)"
                    )
                    _feedbackEvents.tryEmit(
                        if (created > 0) {
                            "Initialized $created official AnrivonTechX team appointment(s). You can now assign or update roles."
                        } else {
                            "Official AnrivonTechX team appointments are already initialized."
                        }
                    )
                } else {
                    _feedbackEvents.tryEmit(
                        res.exceptionOrNull()?.toUserFriendlyMessage("Unable to initialize team roster.")
                            ?: "Unable to initialize team roster."
                    )
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveTeamAppointmentAdmin(
        appointment: TeamAppointmentItem,
        autoAnnounce: Boolean = true
    ) {
        if (_isBusy.value || !_isAdmin.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val existingList = (teamAppointmentsState.value as? UiState.Success)?.data.orEmpty()
                val previous = appointment.id.takeIf { it.isNotBlank() }?.let { id ->
                    existingList.firstOrNull { it.id == id }
                }

                val saveRes = teamAppointmentRepository.saveTeamAppointmentAdmin(appointment)
                if (saveRes.isFailure) {
                    _feedbackEvents.tryEmit(
                        saveRes.exceptionOrNull()?.toUserFriendlyMessage("Unable to save appointment.")
                            ?: "Unable to save appointment."
                    )
                    return@launch
                }

                val saved = saveRes.getOrThrow()
                logAudit(
                    "SAVE_TEAM_APPOINTMENT",
                    "team_appointments",
                    saved.id,
                    "Saved official appointment: ${saved.fullName} — ${saved.designation} (${saved.department}, ${saved.status})"
                )

                val shouldTrigger = autoAnnounce && TeamAppointmentFormatter.shouldAutoAnnounce(previous, saved)
                if (shouldTrigger) {
                    val pubRes = teamAppointmentRepository.publishOfficialAnnouncementAdmin(
                        announcementType = "AUTO_APPOINTMENT",
                        featuredMember = saved
                    )
                    if (pubRes.isSuccess) {
                        val outcome = pubRes.getOrThrow()
                        if (outcome.skippedAsDuplicate) {
                            _feedbackEvents.tryEmit(
                                "Appointment saved for ${saved.fullName}. Official announcement was already sent for this designation (duplicate prevented)."
                            )
                        } else {
                            logAudit(
                                "AUTO_TEAM_ANNOUNCEMENT",
                                "official_announcements",
                                outcome.announcementId,
                                "Auto-published appointment announcement for ${saved.fullName} (${saved.designation}) to ${outcome.recipientCount} member(s)"
                            )
                            _feedbackEvents.tryEmit(
                                "Official appointment saved & announcement sent to ${outcome.recipientCount} registered member(s)!"
                            )
                        }
                    } else {
                        _feedbackEvents.tryEmit(
                            "Appointment saved, but announcement dispatch failed: " +
                                (pubRes.exceptionOrNull()?.toUserFriendlyMessage("Try manual publish.") ?: "Try manual publish.")
                        )
                    }
                } else {
                    _feedbackEvents.tryEmit("Team appointment saved for ${saved.fullName} (${saved.status}).")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun approveTeamAppointmentAdmin(appointment: TeamAppointmentItem) {
        saveTeamAppointmentAdmin(
            appointment = appointment.copy(status = "APPROVED"),
            autoAnnounce = true
        )
    }

    fun deleteTeamAppointmentAdmin(appointmentId: String) = runMutation("Team appointment removed.") {
        val res = teamAppointmentRepository.deleteTeamAppointmentAdmin(appointmentId)
        if (res.isSuccess) {
            logAudit("DELETE_TEAM_APPOINTMENT", "team_appointments", appointmentId, "Removed team appointment $appointmentId")
        }
        res
    }

    fun publishManualAnnouncementAdmin(
        title: String = TeamAppointmentFormatter.OFFICIAL_TITLE,
        introMessage: String = TeamAppointmentFormatter.OFFICIAL_INTRO,
        additionalNote: String = ""
    ) {
        if (_isBusy.value || !_isAdmin.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = teamAppointmentRepository.publishOfficialAnnouncementAdmin(
                    announcementType = "MANUAL_ANNOUNCEMENT",
                    featuredMember = null,
                    customTitle = title,
                    customIntro = introMessage,
                    additionalNote = additionalNote
                )
                if (res.isSuccess) {
                    val outcome = res.getOrThrow()
                    logAudit(
                        "MANUAL_TEAM_ANNOUNCEMENT",
                        "official_announcements",
                        outcome.announcementId,
                        "Published manual Official Team Announcement to ${outcome.recipientCount} member(s)"
                    )
                    _feedbackEvents.tryEmit(
                        "Official Team Announcement published & sent to ${outcome.recipientCount} registered member(s)!"
                    )
                } else {
                    _feedbackEvents.tryEmit(
                        res.exceptionOrNull()?.toUserFriendlyMessage("Unable to publish announcement.")
                            ?: "Unable to publish announcement."
                    )
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveSiteContentAdmin(config: SiteContentConfig) = runMutation("Website & App CMS content updated live.") {
        val res = extRepository.saveSiteContentAdmin(config)
        if (res.isSuccess) logAudit("UPDATE_CMS", "company_settings", SiteContentConfig.DOC_ID, "Updated company CMS & GST billing details")
        res
    }

    fun updateDeletionRequestAdmin(requestId: String, status: String) =
        runMutation("Privacy request updated to $status.") {
            val res = extRepository.updateDeletionRequestAdmin(requestId, status)
            if (res.isSuccess) logAudit("UPDATE_PRIVACY_REQ", "deletion_requests", requestId, "Privacy request set to $status")
            res
        }

    fun saveProductAdmin(product: ProductItem) = runMutation("Product saved to Cloud Firestore.") {
        val res = repository.saveProduct(product)
        if (res.isSuccess) logAudit("SAVE_PRODUCT", "products", product.id.ifBlank { product.code }, "Saved product ${product.name}")
        res
    }

    fun deleteProductAdmin(productId: String) = runMutation("Product removed from catalog.") {
        val res = repository.deleteProduct(productId)
        if (res.isSuccess) logAudit("DELETE_PRODUCT", "products", productId, "Deleted product $productId")
        res
    }

    fun savePricingPlanAdmin(plan: PricingPlanItem) = runMutation("INR pricing plan saved.") {
        val res = repository.savePricingPlan(plan)
        if (res.isSuccess) logAudit("SAVE_PRICING", "pricing_plans", plan.id.ifBlank { plan.name }, "Saved INR plan ${plan.name} (${formatInr(plan.priceInr)})")
        res
    }

    fun scanConfirmedDemoRecordsAdmin() {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.scanConfirmedDemoRecords()
                if (res.isSuccess) {
                    val found = res.getOrDefault(emptyList())
                    _demoAuditRecords.value = found
                    val msg = if (found.isEmpty()) {
                        "Audit complete: 0 legacy demo records found. Database contains only genuine records."
                    } else {
                        "Audit found ${found.size} confirmed legacy demo record(s) (demoTag == true). Review before deleting."
                    }
                    _feedbackEvents.tryEmit(msg)
                } else {
                    _feedbackEvents.tryEmit(
                        res.exceptionOrNull()?.toUserFriendlyMessage("Unable to scan database for demo records.")
                            ?: "Unable to scan database for demo records."
                    )
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun purgeConfirmedDemoRecordsAdmin() {
        val toPurge = _demoAuditRecords.value.orEmpty()
        if (toPurge.isEmpty()) {
            _feedbackEvents.tryEmit("No confirmed demo records to remove.")
            return
        }
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = repository.purgeConfirmedDemoRecords(toPurge)
                if (res.isSuccess) {
                    val deleted = res.getOrDefault(0)
                    _demoAuditRecords.value = emptyList()
                    logAudit(
                        action = "PURGE_DEMO_RECORDS",
                        collection = "firestore_audit",
                        targetId = "demoTag_true",
                        summary = "Removed $deleted confirmed legacy demo record(s) without affecting genuine user/business data"
                    )
                    _feedbackEvents.tryEmit("Removed $deleted confirmed demo record(s). All genuine records preserved.")
                } else {
                    _feedbackEvents.tryEmit(
                        res.exceptionOrNull()?.toUserFriendlyMessage("Unable to remove confirmed demo records.")
                            ?: "Unable to remove confirmed demo records."
                    )
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updateQuotationAdmin(
        quotationId: String,
        status: String,
        quotedAmountInr: Long,
        adminNotes: String,
        clientUid: String = ""
    ) = runMutation("Quotation updated to $status.") {
        val res = repository.updateQuotationAdmin(quotationId, status, quotedAmountInr, adminNotes)
        if (res.isSuccess) {
            logAudit("UPDATE_QUOTATION", "quotations", quotationId, "Quotation $quotationId -> $status (${formatInr(quotedAmountInr)})")
            if (clientUid.isNotBlank()) {
                extRepository.createNotificationAdmin(
                    targetUserId = clientUid,
                    title = "Quotation Update (${status.replace('_', ' ')})",
                    body = if (quotedAmountInr > 0L) "Confirmed quote: ${formatInr(quotedAmountInr)}. ${adminNotes.take(160)}" else adminNotes.ifBlank { "Your quotation status was updated." },
                    category = "QUOTATION",
                    actionTarget = "PORTAL_QUOTATIONS"
                )
            }
        }
        res
    }

    fun deletePricingPlanAdmin(planId: String) = runMutation("Pricing plan deleted.") {
        repository.deletePricingPlan(planId)
    }

    fun updateDemoRequestAdmin(requestId: String, status: String, adminNotes: String) =
        runMutation("Demo request updated to $status.") {
            val res = repository.updateDemoRequestAdmin(requestId, status, adminNotes)
            if (res.isSuccess) logAudit("UPDATE_DEMO", "demo_requests", requestId, "Demo $requestId -> $status")
            res
        }

    fun updateLeadStatusAdmin(leadId: String, status: String) =
        runMutation("Lead moved to $status.") {
            val res = repository.updateLeadStatusAdmin(leadId, status)
            if (res.isSuccess) logAudit("UPDATE_LEAD", "leads", leadId, "Lead $leadId moved to $status")
            res
        }

    fun updateLeadCrmAdmin(
        leadId: String,
        status: String,
        assignedTo: String,
        followUpDate: String,
        adminNotes: String
    ) = runMutation("CRM lead updated.") {
        val res = extRepository.updateLeadCrmAdmin(leadId, status, assignedTo, followUpDate, adminNotes)
        if (res.isSuccess) {
            logAudit("UPDATE_LEAD_CRM", "leads", leadId, "Lead $leadId -> $status, assignee=$assignedTo, followUp=$followUpDate")
        }
        res
    }

    fun autoAssignLeadAdmin(lead: LeadItem) {
        val employees = (employeesState.value as? UiState.Success)?.data.orEmpty()
        val leads = (leadsState.value as? UiState.Success)?.data.orEmpty()
        val picked = AnalyticsCalculator.pickAutoAssignee(employees, leads)
        if (picked == null) {
            _feedbackEvents.tryEmit("Add at least one active team member in Team/RBAC first to enable automatic assignment.")
            return
        }
        updateLeadCrmAdmin(
            leadId = lead.id,
            status = if (lead.status == "NEW") "CONTACTED" else lead.status,
            assignedTo = "${picked.fullName} (${picked.department})",
            followUpDate = lead.followUpDate,
            adminNotes = lead.adminNotes
        )
    }

    fun updateSupportTicketAdmin(ticketId: String, status: String, adminReply: String, clientUid: String = "") =
        runMutation("Support ticket updated.") {
            val res = repository.updateSupportTicketAdmin(ticketId, status, adminReply)
            if (res.isSuccess) {
                logAudit("UPDATE_TICKET", "support_tickets", ticketId, "Ticket $ticketId -> $status")
                if (clientUid.isNotBlank()) {
                    extRepository.createNotificationAdmin(
                        targetUserId = clientUid,
                        title = "Support Ticket $status",
                        body = adminReply.ifBlank { "Your support ticket status changed to $status." }.take(240),
                        category = "SUPPORT",
                        actionTarget = "PORTAL_SUPPORT"
                    )
                }
            }
            res
        }

    fun updateClientAccountStatus(targetUid: String, status: String) =
        runMutation("Client status updated to $status.") {
            val res = repository.updateClientAccountStatus(targetUid, status)
            if (res.isSuccess) logAudit("UPDATE_CLIENT_STATUS", "users", targetUid, "Account $targetUid -> $status")
            res
        }

    fun createSubscriptionAdmin(sub: SubscriptionItem) =
        runMutation("Subscription provisioned for ${sub.clientName}.") {
            val res = repository.createSubscriptionAdmin(sub)
            if (res.isSuccess) logAudit("CREATE_SUBSCRIPTION", "subscriptions", sub.userId, "Assigned ${sub.productName} (${formatInr(sub.amountInr)}) to ${sub.clientName}")
            res
        }

    fun updateSubscriptionStatusAdmin(subId: String, status: String) =
        runMutation("Subscription updated to $status.") {
            repository.updateSubscriptionStatusAdmin(subId, status)
        }

    fun createInvoiceAdmin(invoice: InvoiceItem) =
        runMutation("GST Invoice ${invoice.invoiceNumber} created.") {
            val res = extRepository.createGstInvoiceAdmin(invoice)
            res.map { invId ->
                logAudit("CREATE_GST_INVOICE", "invoices", invId, "Generated GST invoice ${invoice.invoiceNumber} for ${invoice.clientName}")
                extRepository.createNotificationAdmin(
                    targetUserId = invoice.userId,
                    title = "New GST Invoice: ${invoice.invoiceNumber}",
                    body = "Invoice for ${invoice.productName} is ready in INR. Due: ${invoice.dueDate}. Download PDF in Client Portal.",
                    category = "INVOICE",
                    actionTarget = "PORTAL_INVOICES"
                )
            }
        }

    fun updateInvoiceStatusAdmin(invoiceId: String, status: String) =
        runMutation("Invoice status updated to $status.") {
            val res = repository.updateInvoiceStatusAdmin(invoiceId, status)
            if (res.isSuccess) logAudit("UPDATE_INVOICE", "invoices", invoiceId, "Invoice $invoiceId -> $status")
            res
        }

    fun updateInvoicePaymentAdmin(
        invoice: InvoiceItem,
        status: String,
        paymentMethod: String,
        paymentReference: String,
        paidAtDate: String,
        receiptNumber: String,
        refundStatus: String
    ) = runMutation("Payment & receipt record saved for ${invoice.invoiceNumber}.") {
        val res = extRepository.updateInvoicePaymentAdmin(
            invoiceId = invoice.id,
            status = status,
            paymentMethod = paymentMethod,
            paymentReference = paymentReference,
            paidAtDate = paidAtDate,
            receiptNumber = receiptNumber,
            refundStatus = refundStatus
        )
        if (res.isSuccess) {
            logAudit("RECORD_PAYMENT", "invoices", invoice.id, "Invoice ${invoice.invoiceNumber}: status=$status, ref=$paymentReference, refund=$refundStatus")
            extRepository.createNotificationAdmin(
                targetUserId = invoice.userId,
                title = if (status == "PAID") "Payment Confirmed: ${invoice.invoiceNumber}" else "Billing Update: ${invoice.invoiceNumber}",
                body = "Status: $status · Amount: ${formatInr(invoice.effectiveAmountInr)}${if (receiptNumber.isNotBlank()) " · Receipt: $receiptNumber" else ""}",
                category = "PAYMENT",
                actionTarget = "PORTAL_INVOICES"
            )
        }
        res
    }

    fun saveSocialMediaAdmin(config: SocialMediaConfig) =
        runMutation("Social media links & verification settings saved to Cloud Firestore.") {
            val res = repository.saveSocialMediaConfig(config)
            if (res.isSuccess) logAudit("UPDATE_SOCIAL", "company_settings", SocialMediaConfig.DOC_ID, "Updated official social media & WhatsApp settings")
            res
        }

    private companion object {
        const val TAG = "AnrivonVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
