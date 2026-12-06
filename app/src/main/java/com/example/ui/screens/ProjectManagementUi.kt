package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CURRENCY_CODE_INR
import com.example.data.EmployeeItem
import com.example.data.ProjectDeliverable
import com.example.data.ProjectItem
import com.example.data.ProjectMilestone
import com.example.data.ProjectTask
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AnrivonCyan
import com.example.ui.theme.AnrivonCyanDeep
import com.example.ui.theme.AnrivonNavy
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.StatusEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ClientProjectCard(
    project: ProjectItem,
    isBusy: Boolean,
    onPostComment: (ProjectItem, String) -> Unit,
    onConfirmDelivery: (ProjectItem) -> Unit,
    onOpenDeliverableUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember(project.id) { mutableStateOf(false) }
    var commentDraft by remember(project.id) { mutableStateOf("") }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = project.serviceType,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        text = project.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(status = project.status)
            }

            if (project.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = project.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Overall Progress",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${project.progressPercent}%",
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (project.progressPercent / 100f).coerceIn(0f, 1f) },
                color = AnrivonCyanDeep,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("Est. Delivery", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(project.estimatedDeliveryDate, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Agreed Budget", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = if (project.budgetInr > 0L) formatInr(project.budgetInr) else "Custom INR",
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (project.assignedTeam.isNotEmpty() || project.leadAssignee.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Group, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    val teamText = buildList {
                        if (project.leadAssignee.isNotBlank()) add("Lead: ${project.leadAssignee}")
                        addAll(project.assignedTeam)
                    }.distinct().joinToString(" · ")
                    Text(
                        text = teamText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (project.status == "DELIVERED" && !project.deliveryConfirmedByClient) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { onConfirmDelivery(project) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("confirm_delivery_${project.id}")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Confirm Final Delivery & Sign Off", color = Color.White, fontWeight = FontWeight.Bold)
                }
            } else if (project.deliveryConfirmedByClient) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Delivery confirmed by client.",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusEmerald,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (expanded) "Hide Milestones, Documents & Comments"
                    else "View Milestones (${project.milestones.size}), Docs (${project.deliverables.size}) & Comments (${project.comments.size})"
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = null
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider()

                    // Milestones
                    Text("Project Milestones", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (project.milestones.isEmpty()) {
                        Text("No milestones scheduled yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        project.milestones.forEach { m ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    if (m.dueDate.isNotBlank()) {
                                        Text("Target: ${m.dueDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                StatusPill(status = m.status)
                            }
                        }
                    }

                    // Tasks
                    if (project.tasks.isNotEmpty()) {
                        HorizontalDivider()
                        Text("Active Tasks (${project.tasks.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        project.tasks.forEach { t ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(t.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    if (t.assignee.isNotBlank()) {
                                        Text("Assigned: ${t.assignee}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                StatusPill(status = t.status)
                            }
                        }
                    }

                    // Downloadable Documents & Deliverables
                    HorizontalDivider()
                    Text("Downloadable Documents & Deliverables", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    if (project.deliverables.isEmpty()) {
                        Text("No files or deliverables shared yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        project.deliverables.forEach { doc ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(doc.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = "By ${doc.uploadedBy.ifBlank { "Team" }} · ${doc.uploadedAt}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (doc.url.startsWith("https://")) {
                                        IconButton(onClick = { onOpenDeliverableUrl(doc.url) }) {
                                            Icon(Icons.Filled.Download, contentDescription = "Open document", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Project Comments
                    HorizontalDivider()
                    Text("Project Discussion (${project.comments.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    project.comments.forEach { c ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${c.authorName} (${c.authorRole})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = c.createdAtStr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(c.message, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = commentDraft,
                            onValueChange = { commentDraft = it },
                            placeholder = { Text("Add a comment or feedback...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (commentDraft.trim().length >= 2) {
                                    onPostComment(project, commentDraft.trim())
                                    commentDraft = ""
                                }
                            },
                            enabled = !isBusy && commentDraft.trim().length >= 2
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Post comment", tint = AnrivonCyanDeep)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminProjectsPane(
    projects: List<ProjectItem>,
    clients: List<UserProfile>,
    employees: List<EmployeeItem>,
    isBusy: Boolean,
    onSaveProject: (ProjectItem) -> Unit,
    onPostComment: (ProjectItem, String) -> Unit,
    onOpenDeliverableUrl: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var editingProject by remember { mutableStateOf<ProjectItem?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filtered = remember(projects, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) projects
        else projects.filter {
            it.title.lowercase().contains(q) ||
                it.clientName.lowercase().contains(q) ||
                it.status.lowercase().contains(q)
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                eyebrow = "Delivery Workspace",
                title = "Projects (${projects.size})",
                subtitle = "Assign teams, track progress %, milestones, tasks, files, and client sign-offs.",
                trailing = {
                    Button(
                        onClick = {
                            editingProject = null
                            showCreateDialog = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy),
                        modifier = Modifier.testTag("admin_new_project_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Project", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search projects by title, client, or status...") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Projects Yet",
                    description = "Create a project for any registered client to track milestones, team tasks, progress %, and deliverables.",
                    icon = Icons.Filled.FolderOpen,
                    action = {
                        Button(
                            onClick = {
                                editingProject = null
                                showCreateDialog = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                        ) { Text("Create First Project", color = Color.White) }
                    }
                )
            }
        } else {
            items(filtered, key = { it.id }) { proj ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClientProjectCard(
                        project = proj,
                        isBusy = isBusy,
                        onPostComment = onPostComment,
                        onConfirmDelivery = {},
                        onOpenDeliverableUrl = onOpenDeliverableUrl
                    )
                    OutlinedButton(
                        onClick = {
                            editingProject = proj
                            showCreateDialog = true
                        },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Edit Progress, Milestones, Tasks & Deliverables")
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }

    if (showCreateDialog) {
        AdminProjectEditorDialog(
            existing = editingProject,
            clients = clients,
            employees = employees,
            onDismiss = {
                showCreateDialog = false
                editingProject = null
            },
            onSave = { updated ->
                onSaveProject(updated)
                showCreateDialog = false
                editingProject = null
            }
        )
    }
}

@Composable
private fun AdminProjectEditorDialog(
    existing: ProjectItem?,
    clients: List<UserProfile>,
    employees: List<EmployeeItem>,
    onDismiss: () -> Unit,
    onSave: (ProjectItem) -> Unit
) {
    val context = LocalContext.current
    val today = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var targetUid by remember(existing?.id) { mutableStateOf(existing?.userId ?: clients.firstOrNull()?.userId.orEmpty()) }
    var clientName by remember(existing?.id) { mutableStateOf(existing?.clientName ?: clients.firstOrNull()?.fullName.orEmpty()) }
    var title by remember(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
    var serviceType by remember(existing?.id) { mutableStateOf(existing?.serviceType ?: "Website Development") }
    var description by remember(existing?.id) { mutableStateOf(existing?.description.orEmpty()) }
    var status by remember(existing?.id) { mutableStateOf(existing?.status ?: "PLANNING") }
    var progress by remember(existing?.id) { mutableFloatStateOf((existing?.progressPercent ?: 10).toFloat()) }
    var leadAssignee by remember(existing?.id) { mutableStateOf(existing?.leadAssignee ?: employees.firstOrNull()?.fullName.orEmpty()) }
    var teamCsv by remember(existing?.id) { mutableStateOf(existing?.assignedTeam?.joinToString(", ").orEmpty()) }
    var startDate by remember(existing?.id) { mutableStateOf(existing?.startDate?.ifBlank { today } ?: today) }
    var estDelivery by remember(existing?.id) { mutableStateOf(existing?.estimatedDeliveryDate.orEmpty()) }
    var budgetStr by remember(existing?.id) { mutableStateOf(existing?.budgetInr?.takeIf { it > 0L }?.toString().orEmpty()) }

    var milestones by remember(existing?.id) { mutableStateOf(existing?.milestones.orEmpty()) }
    var newMilestoneTitle by remember { mutableStateOf("") }
    var newMilestoneDue by remember { mutableStateOf("") }

    var tasks by remember(existing?.id) { mutableStateOf(existing?.tasks.orEmpty()) }
    var newTaskTitle by remember { mutableStateOf("") }

    var deliverables by remember(existing?.id) { mutableStateOf(existing?.deliverables.orEmpty()) }
    var newDocName by remember { mutableStateOf("") }
    var newDocUrl by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    // Zero-permission SAF document picker for attaching file metadata safely
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            var pickedName = "Deliverable_File"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    pickedName = cursor.getString(idx) ?: pickedName
                }
            }
            newDocName = pickedName
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (existing == null) "Create & Assign Project" else "Update Project Workspace", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                if (existing == null && clients.isNotEmpty()) {
                    Text("Select Client *", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(clients) { c ->
                            FilterChip(
                                selected = targetUid == c.userId,
                                onClick = {
                                    targetUid = c.userId
                                    clientName = c.fullName
                                },
                                label = { Text(c.fullName.take(18)) }
                            )
                        }
                    }
                }

                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Project Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = serviceType, onValueChange = { serviceType = it }, label = { Text("Service Category *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Scope Summary") }, minLines = 2, modifier = Modifier.fillMaxWidth())

                Text("Project Status", style = MaterialTheme.typography.labelMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf("PLANNING", "IN_PROGRESS", "REVIEW", "DELIVERED", "COMPLETED", "ON_HOLD")) { st ->
                        FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.replace('_', ' ')) })
                    }
                }

                Text("Progress: ${progress.toInt()}%", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Slider(value = progress, onValueChange = { progress = it }, valueRange = 0f..100f)

                if (employees.isNotEmpty()) {
                    Text("Lead Team Member", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(employees.filter { it.active }) { emp ->
                            FilterChip(
                                selected = leadAssignee == emp.fullName,
                                onClick = { leadAssignee = emp.fullName },
                                label = { Text(emp.fullName.take(16)) }
                            )
                        }
                    }
                }
                OutlinedTextField(value = teamCsv, onValueChange = { teamCsv = it }, label = { Text("Assigned Team (comma-separated)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = startDate, onValueChange = { startDate = it }, label = { Text("Start Date *") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = estDelivery, onValueChange = { estDelivery = it }, label = { Text("Est. Delivery *") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = budgetStr, onValueChange = { budgetStr = it.filter { ch -> ch.isDigit() } }, label = { Text("Agreed Budget ₹ (INR)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                // Quick Milestone Adder
                HorizontalDivider()
                Text("Milestones (${milestones.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                milestones.forEachIndexed { idx, m ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${m.title} (${m.dueDate})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            val nextSt = when (m.status) {
                                "PENDING" -> "IN_PROGRESS"
                                "IN_PROGRESS" -> "COMPLETED"
                                else -> "PENDING"
                            }
                            milestones = milestones.toMutableList().also { it[idx] = m.copy(status = nextSt) }
                        }) { Text(m.status) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newMilestoneTitle, onValueChange = { newMilestoneTitle = it }, label = { Text("Milestone") }, modifier = Modifier.weight(1.3f), singleLine = true)
                    OutlinedTextField(value = newMilestoneDue, onValueChange = { newMilestoneDue = it }, label = { Text("Due") }, modifier = Modifier.weight(0.9f), singleLine = true)
                    IconButton(onClick = {
                        if (newMilestoneTitle.isNotBlank()) {
                            milestones = milestones + ProjectMilestone(title = newMilestoneTitle.trim(), dueDate = newMilestoneDue.trim(), status = "PENDING")
                            newMilestoneTitle = ""
                            newMilestoneDue = ""
                        }
                    }) { Icon(Icons.Filled.Add, contentDescription = "Add milestone") }
                }

                // Quick Task Adder
                HorizontalDivider()
                Text("Tasks (${tasks.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                tasks.forEachIndexed { idx, t ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(t.title, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            val next = when (t.status) {
                                "TODO" -> "IN_PROGRESS"
                                "IN_PROGRESS" -> "DONE"
                                else -> "TODO"
                            }
                            tasks = tasks.toMutableList().also { it[idx] = t.copy(status = next) }
                        }) { Text(t.status) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newTaskTitle, onValueChange = { newTaskTitle = it }, label = { Text("Add Task") }, modifier = Modifier.weight(1f), singleLine = true)
                    IconButton(onClick = {
                        if (newTaskTitle.isNotBlank()) {
                            tasks = tasks + ProjectTask(title = newTaskTitle.trim(), assignee = leadAssignee, status = "TODO")
                            newTaskTitle = ""
                        }
                    }) { Icon(Icons.Filled.TaskAlt, contentDescription = "Add task") }
                }

                // Deliverable / File Attachment
                HorizontalDivider()
                Text("Deliverables / Documents (${deliverables.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newDocName, onValueChange = { newDocName = it }, label = { Text("Doc Name") }, modifier = Modifier.weight(1f), singleLine = true)
                    IconButton(onClick = { filePicker.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Filled.AttachFile, contentDescription = "Pick document from device")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = newDocUrl, onValueChange = { newDocUrl = it }, label = { Text("Share URL (https://...)") }, modifier = Modifier.weight(1f), singleLine = true)
                    IconButton(onClick = {
                        if (newDocName.isNotBlank()) {
                            deliverables = deliverables + ProjectDeliverable(
                                name = newDocName.trim(),
                                url = newDocUrl.trim(),
                                uploadedBy = leadAssignee.ifBlank { "Admin" },
                                uploadedAt = today
                            )
                            newDocName = ""
                            newDocUrl = ""
                        }
                    }) { Icon(Icons.Filled.Add, contentDescription = "Add deliverable") }
                }

                if (error != null) {
                    Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        targetUid.isBlank() -> error = "Select a registered client."
                        title.trim().length < 2 -> error = "Project title is required."
                        estDelivery.trim().length < 4 -> error = "Estimated delivery date is required (e.g. 2026-12-30)."
                        else -> onSave(
                            ProjectItem(
                                id = existing?.id.orEmpty(),
                                userId = targetUid,
                                clientName = clientName.ifBlank { "Client" },
                                title = title.trim(),
                                serviceType = serviceType.trim().ifBlank { "Website Development" },
                                description = description.trim(),
                                status = status,
                                progressPercent = progress.toInt().coerceIn(0, 100),
                                assignedTeam = teamCsv.split(',').map { it.trim() }.filter { it.isNotEmpty() },
                                leadAssignee = leadAssignee.trim(),
                                startDate = startDate.trim(),
                                estimatedDeliveryDate = estDelivery.trim(),
                                budgetInr = budgetStr.toLongOrNull() ?: 0L,
                                currency = CURRENCY_CODE_INR,
                                deliveryConfirmedByClient = existing?.deliveryConfirmedByClient ?: false,
                                milestones = milestones,
                                tasks = tasks,
                                deliverables = deliverables,
                                comments = existing?.comments.orEmpty()
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
            ) { Text("Save Project", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
