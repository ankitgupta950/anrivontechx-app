package com.example.data

enum class SearchCategory(val label: String) {
    ALL("All"),
    SERVICE("Services"),
    PRODUCT("Products"),
    PRICING("Pricing ₹"),
    PROJECT("Projects"),
    QUOTATION("Quotes"),
    INVOICE("Invoices"),
    TICKET("Tickets"),
    LEAD("CRM Leads"),
    CLIENT("Clients"),
    AUDIT("Audit Logs")
}

sealed interface SearchNavigationTarget {
    data object Services : SearchNavigationTarget
    data object Products : SearchNavigationTarget
    data object Pricing : SearchNavigationTarget
    data class Quotation(val serviceName: String? = null) : SearchNavigationTarget
    data object PortalProjects : SearchNavigationTarget
    data object PortalQuotations : SearchNavigationTarget
    data object PortalInvoices : SearchNavigationTarget
    data object PortalTickets : SearchNavigationTarget
    data object AdminProjects : SearchNavigationTarget
    data object AdminQuotations : SearchNavigationTarget
    data object AdminBilling : SearchNavigationTarget
    data object AdminLeads : SearchNavigationTarget
    data object AdminClients : SearchNavigationTarget
    data object AdminTickets : SearchNavigationTarget
    data object AdminLogs : SearchNavigationTarget
}

data class GlobalSearchHit(
    val id: String,
    val category: SearchCategory,
    val title: String,
    val subtitle: String,
    val badge: String,
    val target: SearchNavigationTarget
)

/**
 * Pure, RBAC-aware global search engine across all live ANRIVONTECHX collections.
 * Zero fake data: searches strictly what exists in Firestore + official static service catalog.
 */
object GlobalSearchEngine {

    fun search(
        rawQuery: String,
        categoryFilter: SearchCategory = SearchCategory.ALL,
        isAdmin: Boolean,
        products: List<ProductItem>,
        pricingPlans: List<PricingPlanItem>,
        projects: List<ProjectItem>,
        quotations: List<QuotationItem>,
        invoices: List<InvoiceItem>,
        tickets: List<SupportTicketItem>,
        leads: List<LeadItem>,
        clients: List<UserProfile>,
        activityLogs: List<ActivityLogItem>,
        limit: Int = 40
    ): List<GlobalSearchHit> {
        val q = rawQuery.trim().lowercase()
        val hits = mutableListOf<GlobalSearchHit>()

        fun matches(vararg fields: String): Boolean {
            if (q.isEmpty()) return true
            return fields.any { it.lowercase().contains(q) }
        }

        fun allow(cat: SearchCategory): Boolean =
            categoryFilter == SearchCategory.ALL || categoryFilter == cat

        if (allow(SearchCategory.SERVICE)) {
            CompanyStaticContent.services.forEach { svc ->
                if (matches(svc.title, svc.summary, svc.billingLabel, svc.deliverables.joinToString(" "))) {
                    hits += GlobalSearchHit(
                        id = "svc_${svc.title}",
                        category = SearchCategory.SERVICE,
                        title = svc.title,
                        subtitle = svc.summary,
                        badge = if (svc.startingPriceInr > 0L) formatInrStarting(svc.startingPriceInr) else svc.billingLabel,
                        target = SearchNavigationTarget.Services
                    )
                }
            }
        }

        if (allow(SearchCategory.PRODUCT)) {
            products.forEach { prod ->
                if (matches(prod.name, prod.code, prod.category, prod.tagline, prod.description)) {
                    hits += GlobalSearchHit(
                        id = "prod_${prod.id.ifBlank { prod.code }}",
                        category = SearchCategory.PRODUCT,
                        title = prod.name,
                        subtitle = "${prod.category} · ${prod.tagline}",
                        badge = prod.code,
                        target = SearchNavigationTarget.Products
                    )
                }
            }
        }

        if (allow(SearchCategory.PRICING)) {
            pricingPlans.forEach { plan ->
                if (matches(plan.name, plan.subtitle, plan.billingCycle, plan.highlights.joinToString(" "))) {
                    hits += GlobalSearchHit(
                        id = "plan_${plan.id.ifBlank { plan.name }}",
                        category = SearchCategory.PRICING,
                        title = plan.name,
                        subtitle = plan.subtitle,
                        badge = if (plan.effectivePriceInr > 0L) formatInr(plan.effectivePriceInr) else "Custom ₹",
                        target = SearchNavigationTarget.Pricing
                    )
                }
            }
        }

        if (allow(SearchCategory.PROJECT)) {
            projects.forEach { proj ->
                if (matches(proj.title, proj.clientName, proj.serviceType, proj.status, proj.leadAssignee, proj.description)) {
                    hits += GlobalSearchHit(
                        id = "proj_${proj.id}",
                        category = SearchCategory.PROJECT,
                        title = proj.title,
                        subtitle = "${proj.clientName} · ${proj.serviceType} · ${proj.progressPercent}%",
                        badge = proj.status,
                        target = if (isAdmin) SearchNavigationTarget.AdminProjects else SearchNavigationTarget.PortalProjects
                    )
                }
            }
        }

        if (allow(SearchCategory.QUOTATION)) {
            quotations.forEach { quote ->
                val svcs = quote.selectedServices.joinToString(" + ").ifBlank { "Custom Project" }
                if (matches(svcs, quote.clientName, quote.clientEmail, quote.requirements, quote.status)) {
                    val amt = if (quote.quotedAmountInr > 0L) formatInr(quote.quotedAmountInr)
                    else if (quote.estimatedAmountInr > 0L) formatInrStarting(quote.estimatedAmountInr)
                    else "Custom ₹"
                    hits += GlobalSearchHit(
                        id = "quote_${quote.id}",
                        category = SearchCategory.QUOTATION,
                        title = svcs,
                        subtitle = "${quote.clientName} · $amt",
                        badge = quote.status,
                        target = if (isAdmin) SearchNavigationTarget.AdminQuotations else SearchNavigationTarget.PortalQuotations
                    )
                }
            }
        }

        if (allow(SearchCategory.INVOICE)) {
            invoices.forEach { inv ->
                if (matches(inv.invoiceNumber, inv.clientName, inv.productName, inv.status, inv.paymentReference, inv.receiptNumber)) {
                    hits += GlobalSearchHit(
                        id = "inv_${inv.id.ifBlank { inv.invoiceNumber }}",
                        category = SearchCategory.INVOICE,
                        title = "${inv.invoiceNumber} · ${formatInr(inv.effectiveAmountInr)}",
                        subtitle = "${inv.clientName} · ${inv.productName}",
                        badge = inv.status,
                        target = if (isAdmin) SearchNavigationTarget.AdminBilling else SearchNavigationTarget.PortalInvoices
                    )
                }
            }
        }

        if (allow(SearchCategory.TICKET)) {
            tickets.forEach { t ->
                if (matches(t.subject, t.productName, t.description, t.status, t.priority, t.clientName)) {
                    hits += GlobalSearchHit(
                        id = "ticket_${t.id}",
                        category = SearchCategory.TICKET,
                        title = t.subject,
                        subtitle = "${t.productName} · Priority ${t.priority}",
                        badge = t.status,
                        target = if (isAdmin) SearchNavigationTarget.AdminTickets else SearchNavigationTarget.PortalTickets
                    )
                }
            }
        }

        if (isAdmin && allow(SearchCategory.LEAD)) {
            leads.forEach { l ->
                if (matches(l.name, l.email, l.company, l.subject, l.message, l.source, l.status, l.assignedTo)) {
                    hits += GlobalSearchHit(
                        id = "lead_${l.id}",
                        category = SearchCategory.LEAD,
                        title = "${l.name} — ${l.subject}",
                        subtitle = "${l.company.ifBlank { l.email }} · ${l.source}",
                        badge = l.status,
                        target = SearchNavigationTarget.AdminLeads
                    )
                }
            }
        }

        if (isAdmin && allow(SearchCategory.CLIENT)) {
            clients.forEach { c ->
                if (matches(c.fullName, c.email, c.companyName, c.phone, c.industry, c.role)) {
                    hits += GlobalSearchHit(
                        id = "client_${c.id.ifBlank { c.userId }}",
                        category = SearchCategory.CLIENT,
                        title = c.fullName.ifBlank { c.email },
                        subtitle = "${c.email} · ${c.companyName.ifBlank { c.role }}",
                        badge = c.role,
                        target = SearchNavigationTarget.AdminClients
                    )
                }
            }
        }

        if (isAdmin && allow(SearchCategory.AUDIT)) {
            activityLogs.forEach { log ->
                if (matches(log.action, log.actorEmail, log.summary, log.targetCollection)) {
                    hits += GlobalSearchHit(
                        id = "log_${log.id}",
                        category = SearchCategory.AUDIT,
                        title = log.action,
                        subtitle = "${log.actorEmail} · ${log.summary}",
                        badge = log.targetCollection,
                        target = SearchNavigationTarget.AdminLogs
                    )
                }
            }
        }

        return hits.take(limit)
    }

    fun availableCategories(isAdmin: Boolean): List<SearchCategory> =
        if (isAdmin) {
            SearchCategory.entries
        } else {
            listOf(
                SearchCategory.ALL,
                SearchCategory.SERVICE,
                SearchCategory.PRODUCT,
                SearchCategory.PRICING,
                SearchCategory.PROJECT,
                SearchCategory.QUOTATION,
                SearchCategory.INVOICE,
                SearchCategory.TICKET
            )
        }
}
