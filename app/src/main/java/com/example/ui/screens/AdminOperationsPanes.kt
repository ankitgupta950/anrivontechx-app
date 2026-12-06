package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.TableView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BusinessReportExporter
import com.example.data.CURRENCY_CODE_INR
import com.example.data.DemoRequestItem
import com.example.data.EmployeeItem
import com.example.data.GstInvoicePdfGenerator
import com.example.data.InvoiceItem
import com.example.data.LeadItem
import com.example.data.ProductItem
import com.example.data.QuotationItem
import com.example.data.SiteContentConfig
import com.example.data.SubscriptionItem
import com.example.data.SupportTicketItem
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.data.formatInrStarting
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SaasAdvancedFilterBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AnrivonCyan
import com.example.ui.theme.AnrivonNavy
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusEmerald
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AdminQuotationsPane(
    quotations: List<QuotationItem>,
    isBusy: Boolean,
    onUpdateQuotation: (String, String, Long, String, String) -> Unit
) {
    var editingQuotation by remember { mutableStateOf<QuotationItem?>(null) }
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }

    val filteredQuotations = remember(quotations, search, statusFilter) {
        val q = search.trim().lowercase()
        quotations.filter { item ->
            val stOk = statusFilter == "ALL" || item.status == statusFilter
            val qOk = q.isEmpty() ||
                item.clientName.lowercase().contains(q) ||
                item.clientEmail.lowercase().contains(q) ||
                item.selectedServices.any { it.lowercase().contains(q) } ||
                item.requirements.lowercase().contains(q)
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
                eyebrow = "Custom INR Quotations",
                title = "Client Quotations (${quotations.size})",
                subtitle = "Review client requirements, set final INR quotation amounts, and notify clients automatically."
            )
            if (quotations.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                SaasAdvancedFilterBar(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Search client, email, or service...",
                    filterOptions = listOf("ALL", "ESTIMATE_REQUESTED", "UNDER_REVIEW", "CONFIRMED_QUOTATION", "DECLINED"),
                    selectedFilter = statusFilter,
                    onSelectFilter = { statusFilter = it },
                    resultCount = filteredQuotations.size,
                    testTagPrefix = "admin_quote_filter"
                )
            }
        }
        if (filteredQuotations.isEmpty()) {
            item {
                EmptyStateCard(
                    title = if (quotations.isEmpty()) "No Quotation Requests Yet" else "No Matching Quotations",
                    description = if (quotations.isEmpty()) "Incoming customer INR quotation requests will appear here in real time." else "Try adjusting your status filter or search query."
                )
            }
        } else {
            items(filteredQuotations, key = { it.id }) { q ->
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
                                text = q.selectedServices.joinToString(" + ").ifBlank { "Custom Scope" },
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPill(status = q.status)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${q.clientName}${if (q.companyName.isNotBlank()) " (${q.companyName})" else ""}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${q.clientEmail}  •  ${q.clientPhone}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Estimate: ${if (q.estimatedAmountInr > 0L) formatInrStarting(q.estimatedAmountInr) else "Custom ₹"}  •  Confirmed: ${if (q.quotedAmountInr > 0L) formatInr(q.quotedAmountInr) else "Not Set"}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        if (q.timeline.isNotBlank()) {
                            Text(
                                text = "Timeline: ${q.timeline}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Requirements: ${q.requirements}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (q.adminNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Admin Quote Notes: ${q.adminNotes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { editingQuotation = q },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                        ) {
                            Text("Edit Quote (₹) & Confirm", color = Color.White)
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }

    editingQuotation?.let { q ->
        var status by remember(q.id) { mutableStateOf(if (q.status == "ESTIMATE_REQUESTED") "CONFIRMED_QUOTATION" else q.status) }
        var quotedAmt by remember(q.id) {
            mutableStateOf(
                when {
                    q.quotedAmountInr > 0L -> q.quotedAmountInr.toString()
                    q.estimatedAmountInr > 0L -> q.estimatedAmountInr.toString()
                    else -> ""
                }
            )
        }
        var notes by remember(q.id) { mutableStateOf(q.adminNotes) }
        AlertDialog(
            onDismissRequest = { editingQuotation = null },
            title = { Text("Review & Confirm INR Quotation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${q.clientName} — ${q.selectedServices.joinToString(", ")}",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Indicative Estimate: ${if (q.estimatedAmountInr > 0L) formatInrStarting(q.estimatedAmountInr) else "Custom ₹"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("UNDER_REVIEW", "CONFIRMED_QUOTATION", "REVISED", "DECLINED")) { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.replace('_', ' ')) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = quotedAmt,
                        onValueChange = { quotedAmt = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Confirmed Quotation Amount (₹ INR)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Scope Breakdown, Milestones & Exclusions Note") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateQuotation(q.id, status, quotedAmt.toLongOrNull() ?: 0L, notes, q.userId)
                        editingQuotation = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                ) { Text("Save Quote", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { editingQuotation = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminDemosPane(
    demoRequests: List<DemoRequestItem>,
    isBusy: Boolean,
    onUpdateDemo: (String, String, String) -> Unit
) {
    var editingDemo by remember { mutableStateOf<DemoRequestItem?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                eyebrow = "Sales Walkthroughs",
                title = "Demo Requests (${demoRequests.size})",
                subtitle = "Approve, schedule, complete, or add meeting notes to client demo bookings."
            )
        }
        if (demoRequests.isEmpty()) {
            item { EmptyStateCard("No Demo Requests", "Incoming demo bookings appear here in real time.") }
        } else {
            items(demoRequests, key = { it.id }) { req ->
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
                            Text(req.productName, style = MaterialTheme.typography.titleMedium)
                            StatusPill(status = req.status)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("${req.fullName} (${req.companyName})", style = MaterialTheme.typography.bodyMedium)
                        Text("${req.email}  •  ${req.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Preferred Date: ${req.preferredDate}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                        if (req.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Client Note: ${req.notes}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (req.adminNotes.isNotBlank()) {
                            Text("Admin Note: ${req.adminNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { editingDemo = req },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                        ) {
                            Text("Update Status / Notes", color = Color.White)
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }

    editingDemo?.let { req ->
        var status by remember(req.id) { mutableStateOf(req.status) }
        var notes by remember(req.id) { mutableStateOf(req.adminNotes) }
        AlertDialog(
            onDismissRequest = { editingDemo = null },
            title = { Text("Manage Demo Request") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("${req.productName} — ${req.companyName}", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("PENDING", "SCHEDULED", "COMPLETED", "CANCELLED")) { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Admin Scheduling Notes / Link") },
                        minLines = 2
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateDemo(req.id, status, notes)
                        editingDemo = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                ) { Text("Save", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { editingDemo = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminLeadsPane(
    leads: List<LeadItem>,
    employees: List<EmployeeItem>,
    conversionRatePercent: Int,
    isBusy: Boolean,
    onUpdateLeadCrm: (String, String, String, String, String) -> Unit,
    onAutoAssignLead: (LeadItem) -> Unit,
    onFeedback: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editingLead by remember { mutableStateOf<LeadItem?>(null) }
    var search by remember { mutableStateOf("") }
    var stageFilter by remember { mutableStateOf("ALL") }

    val filtered = remember(leads, search, stageFilter) {
        val q = search.trim().lowercase()
        leads.filter {
            val stOk = stageFilter == "ALL" || it.status == stageFilter
            val qOk = q.isEmpty() ||
                it.name.lowercase().contains(q) ||
                it.company.lowercase().contains(q) ||
                it.subject.lowercase().contains(q) ||
                it.status.lowercase().contains(q) ||
                it.source.lowercase().contains(q)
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
                eyebrow = "CRM & Lead Pipeline",
                title = "Leads (${leads.size}) · $conversionRatePercent% Conv.",
                subtitle = "Track source, set follow-up reminders, auto-assign staff, and convert qualified leads.",
                trailing = if (leads.isNotEmpty()) {
                    {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val xml = BusinessReportExporter.buildSingleSheetExcelWorkbook(
                                        sheetName = "CRM Leads",
                                        headers = listOf("Name", "Email", "Phone", "Company", "Source", "Subject", "Status", "Assigned To", "Follow-up"),
                                        rows = filtered.map { l ->
                                            listOf(l.name, l.email, l.phone, l.company, l.source, l.subject, l.status, l.assignedTo, l.followUpDate)
                                        }
                                    )
                                    BusinessReportExporter.writeExcelFile(context, "ANRIVONTECHX_Leads", xml)
                                        .onSuccess { file ->
                                            BusinessReportExporter.shareExportedFile(context, file, BusinessReportExporter.MIME_EXCEL, "Share CRM Leads Excel")
                                        }
                                        .onFailure { onFeedback("Excel export failed: ${it.message}") }
                                }
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Excel", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                } else null
            )
            Spacer(modifier = Modifier.height(8.dp))
            SaasAdvancedFilterBar(
                query = search,
                onQueryChange = { search = it },
                placeholder = "Search leads by client, subject, source, or stage...",
                filterOptions = listOf("ALL", "NEW", "INTERESTED", "CONTACTED", "QUALIFIED", "CONVERTED", "REJECTED"),
                selectedFilter = stageFilter,
                onSelectFilter = { stageFilter = it },
                resultCount = filtered.size,
                testTagPrefix = "admin_leads_filter"
            )
        }
        if (filtered.isEmpty()) {
            item { EmptyStateCard("No Leads Yet", "Contact form, service inquiry, and AI chatbot leads appear here automatically.") }
        } else {
            items(filtered, key = { it.id }) { lead ->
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
                            Text(lead.subject, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusPill(status = lead.status)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${lead.name}  •  ${lead.company.ifBlank { lead.email }}  •  Source: ${lead.source.replace('_', ' ')}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        if (lead.assignedTo.isNotBlank() || lead.followUpDate.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = buildString {
                                    if (lead.assignedTo.isNotBlank()) append("Assignee: ${lead.assignedTo}")
                                    if (lead.followUpDate.isNotBlank()) {
                                        if (isNotEmpty()) append("  •  ")
                                        append("Follow-up: ${lead.followUpDate}")
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusEmerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(lead.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (lead.adminNotes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("CRM Note: ${lead.adminNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("NEW", "INTERESTED", "PENDING", "CONTACTED", "QUALIFIED", "CONVERTED", "REJECTED")) { stage ->
                                FilterChip(
                                    selected = lead.status == stage,
                                    enabled = !isBusy,
                                    onClick = {
                                        if (lead.status != stage) {
                                            onUpdateLeadCrm(lead.id, stage, lead.assignedTo, lead.followUpDate, lead.adminNotes)
                                        }
                                    },
                                    label = { Text(stage) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onAutoAssignLead(lead) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Auto-Assign")
                            }
                            Button(
                                onClick = { editingLead = lead },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                            ) {
                                Icon(Icons.Filled.AssignmentInd, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Follow-up & Notes", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }

    editingLead?.let { lead ->
        var status by remember(lead.id) { mutableStateOf(lead.status) }
        var assignedTo by remember(lead.id) { mutableStateOf(lead.assignedTo) }
        var followUpDate by remember(lead.id) { mutableStateOf(lead.followUpDate) }
        var notes by remember(lead.id) { mutableStateOf(lead.adminNotes) }
        AlertDialog(
            onDismissRequest = { editingLead = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Manage CRM Lead", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("${lead.name} — ${lead.subject}", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("NEW", "INTERESTED", "PENDING", "CONTACTED", "QUALIFIED", "CONVERTED", "REJECTED")) { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                    if (employees.isNotEmpty()) {
                        Text("Assign Team Member", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(employees.filter { it.active }) { emp ->
                                FilterChip(
                                    selected = assignedTo.contains(emp.fullName),
                                    onClick = { assignedTo = "${emp.fullName} (${emp.department})" },
                                    label = { Text(emp.fullName.take(16)) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = assignedTo, onValueChange = { assignedTo = it }, label = { Text("Assigned Owner") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = followUpDate, onValueChange = { followUpDate = it }, label = { Text("Follow-up Reminder Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("CRM Call / Follow-up Notes") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateLeadCrm(lead.id, status, assignedTo, followUpDate, notes)
                        editingLead = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                ) { Text("Save CRM Update", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { editingLead = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminTicketsPane(
    tickets: List<SupportTicketItem>,
    isBusy: Boolean,
    onUpdateTicket: (String, String, String, String) -> Unit,
    onOpenAttachmentUrl: (String) -> Unit
) {
    var replyingTicket by remember { mutableStateOf<SupportTicketItem?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                eyebrow = "Helpdesk Queue",
                title = "Support Tickets (${tickets.size})",
                subtitle = "Respond to client issues; status updates trigger automatic client notifications."
            )
        }
        if (tickets.isEmpty()) {
            item { EmptyStateCard("Zero Open Tickets", "Customer support cases will appear here.") }
        } else {
            items(tickets, key = { it.id }) { ticket ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StatusPill(status = ticket.priority)
                            StatusPill(status = ticket.status)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(ticket.subject, style = MaterialTheme.typography.titleMedium)
                        Text("${ticket.clientName}  •  ${ticket.productName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(ticket.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (ticket.attachmentName.isNotBlank() || ticket.attachmentUrl.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(ticket.attachmentName.ifBlank { "Attached Reference" }, style = MaterialTheme.typography.labelSmall)
                                if (ticket.attachmentUrl.startsWith("https://")) {
                                    TextButton(onClick = { onOpenAttachmentUrl(ticket.attachmentUrl) }) { Text("Open Link") }
                                }
                            }
                        }
                        if (ticket.adminReply.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Your Reply: ${ticket.adminReply}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { replyingTicket = ticket },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                        ) {
                            Text("Reply & Notify Client", color = Color.White)
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }

    replyingTicket?.let { tkt ->
        var status by remember(tkt.id) { mutableStateOf(tkt.status) }
        var reply by remember(tkt.id) { mutableStateOf(tkt.adminReply) }
        AlertDialog(
            onDismissRequest = { replyingTicket = null },
            title = { Text("Respond to Ticket") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tkt.subject, style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("OPEN", "IN_PROGRESS", "RESOLVED", "CLOSED")) { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                    OutlinedTextField(
                        value = reply,
                        onValueChange = { reply = it },
                        label = { Text("Official Engineering Response") },
                        minLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateTicket(tkt.id, status, reply, tkt.userId)
                        replyingTicket = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                ) { Text("Save Reply", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { replyingTicket = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminBillingPane(
    clients: List<UserProfile>,
    products: List<ProductItem>,
    subscriptions: List<SubscriptionItem>,
    invoices: List<InvoiceItem>,
    siteContent: SiteContentConfig,
    isBusy: Boolean,
    onCreateSubscription: (SubscriptionItem) -> Unit,
    onUpdateSubscriptionStatus: (String, String) -> Unit,
    onCreateInvoice: (InvoiceItem) -> Unit,
    onUpdateInvoicePayment: (InvoiceItem, String, String, String, String, String, String) -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showCreateSubDialog by remember { mutableStateOf(false) }
    var showCreateInvoiceDialog by remember { mutableStateOf(false) }
    var recordingPaymentInvoice by remember { mutableStateOf<InvoiceItem?>(null) }
    var invSearch by remember { mutableStateOf("") }
    var invStatusFilter by remember { mutableStateOf("ALL") }
    var sortHighestAmount by remember { mutableStateOf(false) }

    val filteredInvoices = remember(invoices, invSearch, invStatusFilter, sortHighestAmount) {
        val q = invSearch.trim().lowercase()
        val list = invoices.filter { inv ->
            val stOk = invStatusFilter == "ALL" || inv.status == invStatusFilter
            val qOk = q.isEmpty() ||
                inv.invoiceNumber.lowercase().contains(q) ||
                inv.clientName.lowercase().contains(q) ||
                inv.productName.lowercase().contains(q) ||
                inv.paymentReference.lowercase().contains(q)
            stOk && qOk
        }
        if (sortHighestAmount) list.sortedByDescending { it.effectiveAmountInr } else list
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                eyebrow = "GST Billing, Payments & Receipts (INR)",
                title = "GST Invoices (${invoices.size})",
                subtitle = "Generate GST-compliant INR invoices, export PDFs & Excel sheets, record payments & refunds.",
                trailing = {
                    Button(
                        onClick = { showCreateInvoiceDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("GST Invoice", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
            if (invoices.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                SaasAdvancedFilterBar(
                    query = invSearch,
                    onQueryChange = { invSearch = it },
                    placeholder = "Search invoice #, client, service, or UTR...",
                    filterOptions = listOf("ALL", "PAID", "DUE", "OVERDUE"),
                    selectedFilter = invStatusFilter,
                    onSelectFilter = { invStatusFilter = it },
                    sortLabel = if (sortHighestAmount) "Highest ₹" else "Newest",
                    onToggleSort = { sortHighestAmount = !sortHighestAmount },
                    resultCount = filteredInvoices.size,
                    testTagPrefix = "admin_billing_filter"
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            val xml = BusinessReportExporter.buildSingleSheetExcelWorkbook(
                                sheetName = "GST Invoices",
                                headers = listOf("Invoice #", "Client", "Service", "Subtotal ₹", "GST %", "GST ₹", "Total ₹", "Status", "Issued", "Due", "Payment Ref"),
                                rows = filteredInvoices.map { i ->
                                    listOf(i.invoiceNumber, i.clientName, i.productName, i.subtotalInr.toString(), i.gstRatePercent.toString(), i.gstAmountInr.toString(), i.effectiveAmountInr.toString(), i.status, i.issuedDate, i.dueDate, i.paymentReference)
                                }
                            )
                            BusinessReportExporter.writeExcelFile(context, "ANRIVONTECHX_Invoices", xml)
                                .onSuccess { file ->
                                    BusinessReportExporter.shareExportedFile(context, file, BusinessReportExporter.MIME_EXCEL, "Share GST Invoices Excel")
                                }
                                .onFailure { onFeedback("Excel export failed: ${it.message}") }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.TableView, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Filtered Invoices to Excel (.xls)", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (filteredInvoices.isEmpty()) {
            item {
                EmptyStateCard(
                    title = if (invoices.isEmpty()) "No Invoices Generated" else "No Matching Invoices",
                    description = if (invoices.isEmpty()) "Create GST invoices in INR to generate downloadable PDFs and track payments." else "Try adjusting your status filter or search query."
                )
            }
        } else {
            items(filteredInvoices, key = { it.id }) { inv ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${inv.invoiceNumber}  •  ${formatInr(inv.effectiveAmountInr)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(status = inv.status)
                        }
                        Text("${inv.clientName} — ${inv.productName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (inv.gstAmountInr > 0L) {
                            Text(
                                text = "Subtotal: ${formatInr(inv.subtotalInr)} + GST (${inv.gstRatePercent}%): ${formatInr(inv.gstAmountInr)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        if (inv.paymentReference.isNotBlank() || inv.refundStatus != "NONE") {
                            Text(
                                text = "Method: ${inv.paymentMethod.ifBlank { "UPI/Bank" }} · Ref: ${inv.paymentReference} · Refund: ${inv.refundStatus}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusEmerald
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    GstInvoicePdfGenerator.generateInvoicePdf(context, inv, siteContent)
                                        .onSuccess { file ->
                                            GstInvoicePdfGenerator.shareOrOpenInvoicePdf(context, file)
                                        }
                                        .onFailure { onFeedback("Failed to generate PDF: ${it.message}") }
                                },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("GST PDF")
                            }
                            Button(
                                onClick = { recordingPaymentInvoice = inv },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                            ) {
                                Icon(Icons.Filled.Payments, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Payment / Refund", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(8.dp))
            SectionHeader(
                eyebrow = "Recurring Plans & Licenses",
                title = "Subscriptions (${subscriptions.size})",
                trailing = {
                    OutlinedButton(
                        onClick = { showCreateSubDialog = true },
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Assign Plan")
                    }
                }
            )
        }
        if (subscriptions.isEmpty()) {
            item { EmptyStateCard("No Active Subscriptions", "Assign a software or maintenance plan to any registered client.") }
        } else {
            items(subscriptions, key = { it.id }) { sub ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(sub.productName, style = MaterialTheme.typography.titleMedium)
                            StatusPill(status = sub.status)
                        }
                        Text("${sub.clientName}  •  ${formatInr(sub.effectiveAmountInr)} (${sub.billingCycle})", style = MaterialTheme.typography.bodySmall)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("ACTIVE", "TRIAL", "EXPIRED", "CANCELLED")) { st ->
                                FilterChip(
                                    selected = sub.status == st,
                                    enabled = !isBusy,
                                    onClick = { if (sub.status != st) onUpdateSubscriptionStatus(sub.id, st) },
                                    label = { Text(st) }
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(20.dp)) }
    }

    recordingPaymentInvoice?.let { inv ->
        val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        var status by remember(inv.id) { mutableStateOf(inv.status) }
        var method by remember(inv.id) { mutableStateOf(inv.paymentMethod.ifBlank { "UPI" }) }
        var reference by remember(inv.id) { mutableStateOf(inv.paymentReference) }
        var paidAt by remember(inv.id) { mutableStateOf(inv.paidAtDate.ifBlank { todayStr }) }
        var receiptNo by remember(inv.id) { mutableStateOf(inv.receiptNumber.ifBlank { "RCPT-${inv.invoiceNumber.takeLast(6)}" }) }
        var refundStatus by remember(inv.id) { mutableStateOf(inv.refundStatus.ifBlank { "NONE" }) }

        AlertDialog(
            onDismissRequest = { recordingPaymentInvoice = null },
            title = { Text("Payment Receipt & Refund Record") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("${inv.invoiceNumber} · ${formatInr(inv.effectiveAmountInr)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("PAID", "DUE", "OVERDUE", "REFUNDED")) { st ->
                            FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st) })
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("UPI", "NEFT/IMPS", "Bank Transfer", "Razorpay (Server)")) { m ->
                            FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m) })
                        }
                    }
                    OutlinedTextField(value = reference, onValueChange = { reference = it }, label = { Text("UTR / Payment Reference ID") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = paidAt, onValueChange = { paidAt = it }, label = { Text("Payment Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = receiptNo, onValueChange = { receiptNo = it }, label = { Text("Receipt Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Text("Refund Status", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("NONE", "REQUESTED", "PROCESSED", "REJECTED")) { rf ->
                            FilterChip(selected = refundStatus == rf, onClick = { refundStatus = rf }, label = { Text(rf) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateInvoicePayment(inv, status, method, reference, paidAt, receiptNo, refundStatus)
                        recordingPaymentInvoice = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                ) { Text("Save Payment Record", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { recordingPaymentInvoice = null }) { Text("Cancel") } }
        )
    }

    if (showCreateSubDialog) {
        val defaultClient = clients.firstOrNull()
        val defaultProd = products.firstOrNull()
        var targetUid by remember { mutableStateOf(defaultClient?.userId.orEmpty()) }
        var clientName by remember { mutableStateOf(defaultClient?.fullName.orEmpty()) }
        var productName by remember { mutableStateOf(defaultProd?.name.orEmpty()) }
        var productCode by remember { mutableStateOf(defaultProd?.code.orEmpty()) }
        var planName by remember { mutableStateOf("Maintenance & Hosting") }
        var amount by remember { mutableStateOf(defaultProd?.annualPrice?.takeIf { it > 0 }?.toString().orEmpty()) }
        var seats by remember { mutableStateOf("1") }
        var renewalDate by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showCreateSubDialog = false },
            title = { Text("Assign Subscription / Plan") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (clients.isEmpty()) {
                        Text("No registered clients found yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(clients) { c ->
                                FilterChip(
                                    selected = targetUid == c.userId,
                                    onClick = { targetUid = c.userId; clientName = c.fullName },
                                    label = { Text(c.fullName.take(16)) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = productName, onValueChange = { productName = it }, label = { Text("Product / Service *") }, singleLine = true)
                    OutlinedTextField(value = productCode, onValueChange = { productCode = it }, label = { Text("SKU Code *") }, singleLine = true)
                    OutlinedTextField(value = planName, onValueChange = { planName = it }, label = { Text("Plan Name *") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = amount, onValueChange = { amount = it.filter { ch -> ch.isDigit() } }, label = { Text("Amount ₹ *") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = seats, onValueChange = { seats = it.filter { ch -> ch.isDigit() } }, label = { Text("Units *") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(value = renewalDate, onValueChange = { renewalDate = it }, label = { Text("Renewal Date (YYYY-MM-DD) *") }, singleLine = true)
                    if (error != null) Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            targetUid.isBlank() -> error = "Select a registered client."
                            productName.trim().length < 2 -> error = "Product Name is required."
                            productCode.trim().length < 2 -> error = "SKU Code is required."
                            renewalDate.trim().length < 4 -> error = "Date is required."
                            else -> {
                                onCreateSubscription(
                                    SubscriptionItem(
                                        userId = targetUid,
                                        clientName = clientName,
                                        productCode = productCode.trim(),
                                        productName = productName.trim(),
                                        planName = planName.trim().ifBlank { "Standard Plan" },
                                        billingCycle = "PROJECT",
                                        amountInr = amount.toLongOrNull() ?: 0L,
                                        currency = CURRENCY_CODE_INR,
                                        status = "ACTIVE",
                                        renewalDate = renewalDate.trim(),
                                        seatsCount = (seats.toLongOrNull() ?: 1L).coerceAtLeast(1L),
                                        demoTag = false
                                    )
                                )
                                showCreateSubDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                ) { Text("Assign", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showCreateSubDialog = false }) { Text("Cancel") } }
        )
    }

    if (showCreateInvoiceDialog) {
        val defaultClient = clients.firstOrNull()
        val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
        var targetUid by remember { mutableStateOf(defaultClient?.userId.orEmpty()) }
        var clientName by remember { mutableStateOf(defaultClient?.fullName.orEmpty()) }
        var invNum by remember { mutableStateOf("ATX-${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}-01") }
        var prodName by remember { mutableStateOf(products.firstOrNull()?.name ?: "Business Website + AI Chatbot") }
        var subtotalStr by remember { mutableStateOf("") }
        var gstRate by remember { mutableIntStateOf(18) }
        var sacCode by remember { mutableStateOf("998314") }
        var clientGstin by remember { mutableStateOf("") }
        var issuedDate by remember { mutableStateOf(todayStr) }
        var dueDate by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        val preview = remember(subtotalStr, gstRate) {
            GstInvoicePdfGenerator.calculateGst(subtotalStr.toLongOrNull() ?: 0L, gstRate)
        }

        AlertDialog(
            onDismissRequest = { showCreateInvoiceDialog = false },
            title = { Text("Generate GST Invoice (INR)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    if (clients.isEmpty()) {
                        Text("No registered clients found yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(clients) { c ->
                                FilterChip(
                                    selected = targetUid == c.userId,
                                    onClick = { targetUid = c.userId; clientName = c.fullName },
                                    label = { Text(c.fullName.take(16)) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = invNum, onValueChange = { invNum = it }, label = { Text("Invoice Number *") }, singleLine = true)
                    OutlinedTextField(value = prodName, onValueChange = { prodName = it }, label = { Text("Service / Product Description *") }, singleLine = true)
                    OutlinedTextField(value = subtotalStr, onValueChange = { subtotalStr = it.filter { ch -> ch.isDigit() } }, label = { Text("Taxable Subtotal ₹ (INR) *") }, singleLine = true)
                    Text("GST Rate (%)", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(0, 5, 12, 18)) { rate ->
                            FilterChip(selected = gstRate == rate, onClick = { gstRate = rate }, label = { Text("$rate%") })
                        }
                    }
                    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Subtotal: ${formatInr(preview.subtotalInr)}", style = MaterialTheme.typography.bodySmall)
                            Text("GST ($gstRate%): ${formatInr(preview.gstAmountInr)} (CGST ${formatInr(preview.cgstInr)} + SGST ${formatInr(preview.sgstInr)})", style = MaterialTheme.typography.bodySmall)
                            Text("Grand Total: ${formatInr(preview.grandTotalInr)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = sacCode, onValueChange = { sacCode = it }, label = { Text("SAC Code") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = clientGstin, onValueChange = { clientGstin = it }, label = { Text("Client GSTIN") }, modifier = Modifier.weight(1.3f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = issuedDate, onValueChange = { issuedDate = it }, label = { Text("Issued *") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = dueDate, onValueChange = { dueDate = it }, label = { Text("Due Date *") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    if (error != null) Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            targetUid.isBlank() -> error = "Select a registered client."
                            invNum.trim().length < 3 -> error = "Invoice Number must be at least 3 characters."
                            prodName.trim().length < 2 -> error = "Description is required."
                            issuedDate.trim().length < 4 || dueDate.trim().length < 4 -> error = "Issued and Due dates are required."
                            else -> {
                                onCreateInvoice(
                                    InvoiceItem(
                                        userId = targetUid,
                                        invoiceNumber = invNum.trim(),
                                        clientName = clientName,
                                        productName = prodName.trim(),
                                        amountInr = preview.grandTotalInr,
                                        subtotalInr = preview.subtotalInr,
                                        gstRatePercent = gstRate,
                                        gstAmountInr = preview.gstAmountInr,
                                        sacCode = sacCode.trim().ifBlank { "998314" },
                                        clientGstin = clientGstin.trim(),
                                        currency = CURRENCY_CODE_INR,
                                        status = "DUE",
                                        issuedDate = issuedDate.trim(),
                                        dueDate = dueDate.trim(),
                                        demoTag = false
                                    )
                                )
                                showCreateInvoiceDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                ) { Text("Generate GST Invoice", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showCreateInvoiceDialog = false }) { Text("Cancel") } }
        )
    }
}
