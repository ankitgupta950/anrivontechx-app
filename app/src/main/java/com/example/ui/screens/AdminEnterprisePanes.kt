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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.TableView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLogItem
import com.example.data.BROADCAST_ALL_CLIENTS
import com.example.data.BusinessReportExporter
import com.example.data.DeletionRequestItem
import com.example.data.DemoAuditRecord
import com.example.data.EmployeeItem
import com.example.data.SiteContentConfig
import com.example.data.UserProfile
import com.example.ui.theme.StatusEmerald
import com.example.ui.theme.StatusRose
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SaasAdvancedFilterBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AnrivonCyan
import com.example.ui.theme.AnrivonNavy
import com.example.ui.theme.MonoFontFamily
import kotlinx.coroutines.launch

@Composable
fun AdminEmployeesPane(
    employees: List<EmployeeItem>,
    clients: List<UserProfile>,
    isBusy: Boolean,
    onSaveEmployee: (EmployeeItem) -> Unit,
    onDeleteEmployee: (String) -> Unit,
    onSetUserRbacRole: (String, String, String) -> Unit
) {
    var editingEmp by remember { mutableStateOf<EmployeeItem?>(null) }
    var showEmpDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                eyebrow = "Team & Role-Based Access",
                title = "Employees (${employees.size})",
                subtitle = "Manage internal engineers, designers, sales & support staff used for project & lead assignment.",
                trailing = {
                    Button(
                        onClick = {
                            editingEmp = null
                            showEmpDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy),
                        modifier = Modifier.testTag("admin_add_employee_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Member", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }

        if (employees.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Team Members Added",
                    description = "Add your ANRIVONTECHX engineers, sales, and support members to enable project team assignment and automatic CRM lead routing.",
                    icon = Icons.Filled.Badge
                )
            }
        } else {
            items(employees, key = { it.id }) { emp ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(emp.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                StatusPill(status = if (emp.active) "ACTIVE" else "SUSPENDED")
                            }
                            Text("${emp.roleTitle}  •  ${emp.department}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.tertiary)
                            Text("${emp.email}${if (emp.phone.isNotBlank()) " · ${emp.phone}" else ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = {
                            editingEmp = emp
                            showEmpDialog = true
                        }, enabled = !isBusy) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit member")
                        }
                        IconButton(onClick = { onDeleteEmployee(emp.id) }, enabled = !isBusy) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove member", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            SectionHeader(
                eyebrow = "RBAC Access Control",
                title = "Registered Account Roles",
                subtitle = "Grant or revoke STAFF admin permissions for signed-in users. Public admin signup is blocked."
            )
        }
        items(clients, key = { "rbac_${it.userId.ifBlank { it.id }}" }) { user ->
            val uid = user.userId.ifBlank { user.id }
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(user.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        StatusPill(status = user.role)
                    }
                    if (user.role != "SUPER_ADMIN") {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("CLIENT", "STAFF").forEach { role ->
                                FilterChip(
                                    selected = user.role == role,
                                    enabled = !isBusy,
                                    onClick = { if (user.role != role) onSetUserRbacRole(uid, user.email, role) },
                                    label = { Text(role) }
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showEmpDialog) {
        var fullName by remember(editingEmp?.id) { mutableStateOf(editingEmp?.fullName.orEmpty()) }
        var email by remember(editingEmp?.id) { mutableStateOf(editingEmp?.email.orEmpty()) }
        var phone by remember(editingEmp?.id) { mutableStateOf(editingEmp?.phone.orEmpty()) }
        var roleTitle by remember(editingEmp?.id) { mutableStateOf(editingEmp?.roleTitle.orEmpty()) }
        var department by remember(editingEmp?.id) { mutableStateOf(editingEmp?.department ?: "ENGINEERING") }
        var accessLevel by remember(editingEmp?.id) { mutableStateOf(editingEmp?.accessLevel ?: "MEMBER") }
        var active by remember(editingEmp?.id) { mutableStateOf(editingEmp?.active ?: true) }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showEmpDialog = false },
            title = { Text(if (editingEmp == null) "Add Team Member" else "Edit Team Member") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name *") }, singleLine = true)
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Work Email *") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone / WhatsApp") }, singleLine = true)
                    OutlinedTextField(value = roleTitle, onValueChange = { roleTitle = it }, label = { Text("Role Title (e.g. Full-Stack Dev) *") }, singleLine = true)
                    Text("Department", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("ENGINEERING", "DESIGN", "AI_ML", "SALES", "SUPPORT", "MANAGEMENT")) { d ->
                            FilterChip(selected = department == d, onClick = { department = d }, label = { Text(d) })
                        }
                    }
                    Text("Access Tier", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("MEMBER", "STAFF", "SUPER_ADMIN")) { a ->
                            FilterChip(selected = accessLevel == a, onClick = { accessLevel = a }, label = { Text(a) })
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Active for assignment")
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                    if (error != null) Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        when {
                            fullName.trim().length < 2 -> error = "Full name required."
                            email.trim().length < 3 -> error = "Valid email required."
                            roleTitle.trim().length < 2 -> error = "Role title required."
                            else -> {
                                onSaveEmployee(
                                    EmployeeItem(
                                        id = editingEmp?.id.orEmpty(),
                                        fullName = fullName.trim(),
                                        email = email.trim(),
                                        phone = phone.trim(),
                                        roleTitle = roleTitle.trim(),
                                        department = department,
                                        accessLevel = accessLevel,
                                        linkedUid = editingEmp?.linkedUid.orEmpty(),
                                        active = active
                                    )
                                )
                                showEmpDialog = false
                                editingEmp = null
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                ) { Text("Save", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showEmpDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminActivityLogsPane(
    logs: List<ActivityLogItem>,
    onFeedback: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var search by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("ALL") }
    var visibleCount by remember { mutableIntStateOf(20) }

    val filtered = remember(logs, search, roleFilter) {
        val q = search.trim().lowercase()
        logs.filter {
            val roleOk = roleFilter == "ALL" || it.actorRole.equals(roleFilter, ignoreCase = true)
            val qOk = q.isEmpty() ||
                it.action.lowercase().contains(q) ||
                it.summary.lowercase().contains(q) ||
                it.actorEmail.lowercase().contains(q) ||
                it.targetCollection.lowercase().contains(q)
            roleOk && qOk
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                eyebrow = "Immutable Security Audit",
                title = "Activity Logs (${logs.size})",
                subtitle = "Append-only Cloud Firestore audit trail. Records cannot be edited or deleted.",
                trailing = if (logs.isNotEmpty()) {
                    {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    val xml = BusinessReportExporter.buildSingleSheetExcelWorkbook(
                                        sheetName = "Audit Logs",
                                        headers = listOf("Action", "Actor Email", "Role", "Collection", "Summary"),
                                        rows = filtered.map { l ->
                                            listOf(l.action, l.actorEmail, l.actorRole, l.targetCollection, l.summary)
                                        }
                                    )
                                    BusinessReportExporter.writeExcelFile(context, "ANRIVONTECHX_AuditLogs", xml)
                                        .onSuccess { file ->
                                            BusinessReportExporter.shareExportedFile(context, file, BusinessReportExporter.MIME_EXCEL, "Share Audit Logs Excel")
                                        }
                                        .onFailure { onFeedback("Audit export failed: ${it.message}") }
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
                placeholder = "Filter by action, email, collection, or summary...",
                filterOptions = listOf("ALL", "SUPER_ADMIN", "STAFF", "CLIENT"),
                selectedFilter = roleFilter,
                onSelectFilter = { roleFilter = it },
                resultCount = filtered.size,
                testTagPrefix = "admin_logs_filter"
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Activity Logs Yet",
                    description = "Critical operations (project updates, GST invoices, RBAC changes, leads) are logged automatically here.",
                    icon = Icons.Filled.History
                )
            }
        } else {
            items(filtered.take(visibleCount), key = { it.id }) { log ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = log.action,
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(status = log.actorRole)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(log.summary, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "${log.actorEmail} · ${log.targetCollection}/${log.targetId.take(12)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (filtered.size > visibleCount) {
                item {
                    OutlinedButton(
                        onClick = { visibleCount += 20 },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Load More Logs (${filtered.size - visibleCount} remaining)") }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
fun AdminCmsAndAnnouncementsPane(
    siteContent: SiteContentConfig,
    clients: List<UserProfile>,
    deletionRequests: List<DeletionRequestItem>,
    confirmedDemoRecords: List<DemoAuditRecord>?,
    isBusy: Boolean,
    onSaveSiteContent: (SiteContentConfig) -> Unit,
    onBroadcastAnnouncement: (String, String, String) -> Unit,
    onUpdateDeletionRequest: (String, String) -> Unit,
    onScanDemoRecords: () -> Unit,
    onPurgeDemoRecords: () -> Unit
) {
    var showPurgeConfirmDialog by remember { mutableStateOf(false) }
    var heroHeadline by remember { mutableStateOf(siteContent.heroHeadline) }
    var heroSubtitle by remember { mutableStateOf(siteContent.heroSubtitle) }
    var announcementBanner by remember { mutableStateOf(siteContent.announcementBanner) }
    var legalName by remember { mutableStateOf(siteContent.companyLegalName) }
    var gstin by remember { mutableStateOf(siteContent.companyGstin) }
    var address by remember { mutableStateOf(siteContent.companyAddress) }
    var supportEmail by remember { mutableStateOf(siteContent.supportEmail) }
    var supportHours by remember { mutableStateOf(siteContent.supportHours) }

    LaunchedEffect(siteContent) {
        heroHeadline = siteContent.heroHeadline
        heroSubtitle = siteContent.heroSubtitle
        announcementBanner = siteContent.announcementBanner
        legalName = siteContent.companyLegalName
        gstin = siteContent.companyGstin
        address = siteContent.companyAddress
        supportEmail = siteContent.supportEmail
        supportHours = siteContent.supportHours
    }

    var notifTitle by remember { mutableStateOf("") }
    var notifBody by remember { mutableStateOf("") }
    var notifTargetUid by remember { mutableStateOf(BROADCAST_ALL_CLIENTS) }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Production Data Integrity & Verified Demo Cleanup
        item {
            SectionHeader(
                eyebrow = "Database Integrity Audit",
                title = "Verified Demo-Record Cleanup",
                subtitle = "Safely inspects ONLY documents explicitly marked demoTag == true. Genuine user data, real business records, and admin accounts are never touched."
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onScanDemoRecords,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_scan_demo_btn")
                    ) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Step 1: Scan Firestore for Legacy Demo Records", fontWeight = FontWeight.SemiBold)
                    }

                    when {
                        confirmedDemoRecords == null -> {
                            Text(
                                text = "Live app streams already exclude demoTag == true documents. Run a read-only audit to verify whether any legacy demo documents remain stored in Firestore.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        confirmedDemoRecords.isEmpty() -> {
                            Text(
                                text = "Audit Passed: 0 confirmed legacy demo records found across all collections. Only genuine production data exists.",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusEmerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        else -> {
                            Text(
                                text = "Confirmed Legacy Demo Records (${confirmedDemoRecords.size}):",
                                style = MaterialTheme.typography.labelLarge,
                                color = StatusRose,
                                fontWeight = FontWeight.Bold
                            )
                            confirmedDemoRecords.take(15).forEach { rec ->
                                Text(
                                    text = "• [${rec.collection}] ${rec.label} (${rec.documentId.take(12)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (confirmedDemoRecords.size > 15) {
                                Text(
                                    text = "...and ${confirmedDemoRecords.size - 15} more confirmed demoTag == true record(s).",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { showPurgeConfirmDialog = true },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = StatusRose),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("admin_purge_demo_btn")
                            ) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Step 2: Delete ${confirmedDemoRecords.size} Confirmed Demo Record(s) Only",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Admin Announcement / Notification Sender
        item {
            SectionHeader(
                eyebrow = "Notifications & Broadcasts",
                title = "Send Announcement",
                subtitle = "Publish instant in-app notifications to all clients or a selected user."
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(
                                selected = notifTargetUid == BROADCAST_ALL_CLIENTS,
                                onClick = { notifTargetUid = BROADCAST_ALL_CLIENTS },
                                label = { Text("All Clients") }
                            )
                        }
                        items(clients) { c ->
                            FilterChip(
                                selected = notifTargetUid == c.userId,
                                onClick = { notifTargetUid = c.userId },
                                label = { Text(c.fullName.take(16)) }
                            )
                        }
                    }
                    OutlinedTextField(value = notifTitle, onValueChange = { notifTitle = it }, label = { Text("Announcement Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = notifBody, onValueChange = { notifBody = it }, label = { Text("Message *") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            if (notifTitle.trim().length >= 2 && notifBody.trim().length >= 2) {
                                onBroadcastAnnouncement(notifTitle.trim(), notifBody.trim(), notifTargetUid)
                                notifTitle = ""
                                notifBody = ""
                            }
                        },
                        enabled = !isBusy && notifTitle.trim().length >= 2 && notifBody.trim().length >= 2,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Publish Notification", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Website & App Content CMS
        item {
            SectionHeader(
                eyebrow = "Live CMS & GST Invoice Header",
                title = "Website & App Content",
                subtitle = "Changes sync live to Home hero, legal pages, and generated GST Invoice PDFs."
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = heroHeadline, onValueChange = { heroHeadline = it }, label = { Text("Home Hero Headline *") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = heroSubtitle, onValueChange = { heroSubtitle = it }, label = { Text("Home Hero Subtitle") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = announcementBanner, onValueChange = { announcementBanner = it }, label = { Text("Top Announcement Banner (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = legalName, onValueChange = { legalName = it }, label = { Text("Company Legal Name (for GST Invoices) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = gstin, onValueChange = { gstin = it }, label = { Text("Company GSTIN") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Registered Office Address") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = supportEmail, onValueChange = { supportEmail = it }, label = { Text("Support Email *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = supportHours, onValueChange = { supportHours = it }, label = { Text("Support Hours") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            onSaveSiteContent(
                                SiteContentConfig(
                                    id = SiteContentConfig.DOC_ID,
                                    heroHeadline = heroHeadline.trim(),
                                    heroSubtitle = heroSubtitle.trim(),
                                    announcementBanner = announcementBanner.trim(),
                                    companyLegalName = legalName.trim(),
                                    companyGstin = gstin.trim(),
                                    companyAddress = address.trim(),
                                    supportEmail = supportEmail.trim(),
                                    supportHours = supportHours.trim()
                                )
                            )
                        },
                        enabled = !isBusy && heroHeadline.trim().length >= 3 && legalName.trim().length >= 2,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save CMS & Billing Settings", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Privacy / Data Deletion Requests Queue
        item {
            SectionHeader(
                eyebrow = "Privacy Compliance Queue",
                title = "Data & Account Deletion Requests (${deletionRequests.size})"
            )
        }
        if (deletionRequests.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Deletion Requests",
                    description = "Client data or account deletion requests will appear here for compliance review."
                )
            }
        } else {
            items(deletionRequests, key = { it.id }) { req ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(req.email, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            StatusPill(status = req.status)
                        }
                        Text("${req.requestType.replace('_', ' ')} — ${req.reason}", style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("SUBMITTED", "IN_REVIEW", "COMPLETED").forEach { st ->
                                FilterChip(
                                    selected = req.status == st,
                                    enabled = !isBusy,
                                    onClick = { if (req.status != st) onUpdateDeletionRequest(req.id, st) },
                                    label = { Text(st.replace('_', ' ')) }
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showPurgeConfirmDialog && !confirmedDemoRecords.isNullOrEmpty()) {
        AlertDialog(
            onDismissRequest = { showPurgeConfirmDialog = false },
            title = { Text("Confirm Demo-Only Deletion") },
            text = {
                Text(
                    "Remove ${confirmedDemoRecords.size} confirmed legacy demo record(s) (each re-verified for demoTag == true)? " +
                        "Genuine user accounts, real clients, real invoices, projects, and admin records will NOT be affected."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showPurgeConfirmDialog = false
                        onPurgeDemoRecords()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRose)
                ) {
                    Text("Delete Confirmed Demo Records", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPurgeConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
