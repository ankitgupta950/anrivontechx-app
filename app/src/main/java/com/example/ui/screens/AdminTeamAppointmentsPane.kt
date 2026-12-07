package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.CompanyStaticContent
import com.example.data.OfficialAnnouncementItem
import com.example.data.TeamAppointmentFormatter
import com.example.data.TeamAppointmentItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AnrivonNavy
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.SaasCyan
import com.example.ui.theme.SaasGradients
import com.example.ui.theme.SaasPurple
import com.example.ui.theme.SaasRoyalBlue
import com.example.ui.theme.StatusEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Founder/Admin control center for Official Team Appointments & Announcement Publishing.
 *
 * Strictly gated by Admin RBAC (UI + Firestore Security Rules).
 * - Assign, edit, approve, or remove team designations & departments in `team_appointments`.
 * - Automatically publishes an Official Team Appointment Announcement & notifies all registered
 *   team members (zero duplicates) whenever a new or updated designation is approved.
 * - Supports manual Official Announcement publishing with live dynamic preview.
 * - Maintains full chronological announcement history.
 * - Enforces Founder privacy: personal phone numbers are never stored or broadcast.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminTeamAppointmentsPane(
    appointments: List<TeamAppointmentItem>,
    announcements: List<OfficialAnnouncementItem>,
    isBusy: Boolean,
    onInitializeRoster: () -> Unit,
    onSaveAppointment: (TeamAppointmentItem, Boolean) -> Unit,
    onApproveAppointment: (TeamAppointmentItem) -> Unit,
    onDeleteAppointment: (String) -> Unit,
    onPublishManualAnnouncement: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingAppointment by remember { mutableStateOf<TeamAppointmentItem?>(null) }
    var showAppointmentDialog by remember { mutableStateOf(false) }
    var showManualPublishDialog by remember { mutableStateOf(false) }

    val approvedCount = remember(appointments) {
        appointments.count { it.status.equals("APPROVED", ignoreCase = true) }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_team_appointments_pane")
    ) {
        // 1. Privacy & Official Sender Guarantee Banner
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SaasRoyalBlue.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, SaasRoyalBlue.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PrivacyTip,
                        contentDescription = null,
                        tint = SaasRoyalBlue,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Founder Privacy & Official Sender Active",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "All announcements publish strictly under \"AnrivonTechX\" with zero personal phone numbers or private contact details.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2. Header & Primary Admin Controls
        item {
            SectionHeader(
                eyebrow = "Admin-Approved Team Database",
                title = "Team Appointments ($approvedCount Approved / ${appointments.size} Total)",
                subtitle = "Assign or update designations and departments. Approving a new designation automatically publishes an Official Announcement and notifies all registered members."
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        editingAppointment = null
                        showAppointmentDialog = true
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_add_appointment_btn")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Assign Designation", color = Color.White, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { showManualPublishDialog = true },
                    enabled = !isBusy && approvedCount > 0,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("admin_manual_announcement_btn")
                ) {
                    Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Send Manual Announcement", fontWeight = FontWeight.Bold)
                }

                if (appointments.isEmpty()) {
                    OutlinedButton(
                        onClick = onInitializeRoster,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("admin_init_roster_btn")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Initialize Official Roster", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 3. Appointments Roster List
        if (appointments.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "Official Team Roster Not Initialized Yet",
                    description = "Tap \"Initialize Official Roster\" to load the current AnrivonTechX leadership & team into Firestore, or tap \"Assign Designation\" to create an appointment directly.",
                    icon = Icons.Filled.Badge
                )
            }
        } else {
            items(appointments, key = { it.id }) { item ->
                AdminAppointmentRowCard(
                    item = item,
                    isBusy = isBusy,
                    onApprove = { onApproveAppointment(item) },
                    onEdit = {
                        editingAppointment = item
                        showAppointmentDialog = true
                    },
                    onDelete = { onDeleteAppointment(item.id) }
                )
            }
        }

        // 4. Announcement History
        item {
            Spacer(modifier = Modifier.height(6.dp))
            SectionHeader(
                eyebrow = "Audit & Broadcast Archive",
                title = "Announcement History (${announcements.size})",
                subtitle = "Every automatic and manual Official Team Appointment Announcement published by AnrivonTechX."
            )
        }

        if (announcements.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Announcements Published Yet",
                    description = "Approving a new team appointment or tapping \"Send Manual Announcement\" will publish and log your first official bulletin here.",
                    icon = Icons.Filled.History
                )
            }
        } else {
            items(announcements, key = { "hist_${it.id}" }) { ann ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                status = if (ann.announcementType == "AUTO_APPOINTMENT") "AUTO_PUBLISHED" else "MANUAL"
                            )
                            Text(
                                text = ann.announcementDate,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = ann.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        if (ann.featuredMemberName.isNotBlank()) {
                            Text(
                                text = "Triggered by: ${ann.featuredMemberName} — ${ann.featuredDesignation} (${ann.featuredDepartment})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = ann.formattedBody,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Sender: ${ann.senderIdentity}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = "Delivered to ${ann.recipientCount} registered member${if (ann.recipientCount == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusEmerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(32.dp)) }
    }

    // Add / Edit Appointment Dialog
    if (showAppointmentDialog) {
        TeamAppointmentEditorDialog(
            editing = editingAppointment,
            nextOrder = (appointments.maxOfOrNull { it.displayOrder } ?: 0) + 1,
            onDismiss = { showAppointmentDialog = false },
            onSave = { updatedItem, autoAnnounce ->
                onSaveAppointment(updatedItem, autoAnnounce)
                showAppointmentDialog = false
            }
        )
    }

    // Manual Official Announcement Composer Dialog
    if (showManualPublishDialog) {
        ManualAnnouncementComposerDialog(
            approvedAppointments = appointments.filter { it.status.equals("APPROVED", ignoreCase = true) },
            onDismiss = { showManualPublishDialog = false },
            onPublish = { title, intro, note ->
                onPublishManualAnnouncement(title, intro, note)
                showManualPublishDialog = false
            }
        )
    }
}

@Composable
private fun AdminAppointmentRowCard(
    item: TeamAppointmentItem,
    isBusy: Boolean,
    onApprove: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_appt_card_${item.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val isFounder = item.fullName.equals(CompanyStaticContent.FOUNDER_NAME, ignoreCase = true)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(SaasCyan, SaasRoyalBlue, SaasPurple)))
                        .then(if (isFounder) Modifier.padding(2.dp) else Modifier)
                ) {
                    if (isFounder) {
                        Image(
                            painter = painterResource(id = R.drawable.img_founder_ankit_gupta),
                            contentDescription = "${item.fullName}, ${item.designation}",
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(Color.White)
                        )
                    } else {
                        Text(
                            text = item.initials.ifBlank { TeamAppointmentFormatter.computeInitials(item.fullName) },
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = DisplayFontFamily),
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(status = item.status)
                    }
                    Text(
                        text = item.designation,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${item.department}  •  ${item.company}  •  ${item.appointedDate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onEdit,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("admin_edit_appt_${item.id}")
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit appointment")
                }
                IconButton(
                    onClick = onDelete,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("admin_delete_appt_${item.id}")
                ) {
                    Icon(
                        Icons.Filled.DeleteOutline,
                        contentDescription = "Delete appointment",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            if (item.status.equals("PENDING", ignoreCase = true)) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Button(
                    onClick = onApprove,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = StatusEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("admin_approve_appt_${item.id}")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Approve & Auto-Announce to Team", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun TeamAppointmentEditorDialog(
    editing: TeamAppointmentItem?,
    nextOrder: Int,
    onDismiss: () -> Unit,
    onSave: (TeamAppointmentItem, Boolean) -> Unit
) {
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var fullName by remember(editing?.id) { mutableStateOf(editing?.fullName.orEmpty()) }
    var designation by remember(editing?.id) { mutableStateOf(editing?.designation.orEmpty()) }
    var department by remember(editing?.id) { mutableStateOf(editing?.department.orEmpty()) }
    var status by remember(editing?.id) { mutableStateOf(editing?.status ?: "APPROVED") }
    var displayOrderStr by remember(editing?.id) { mutableStateOf((editing?.displayOrder ?: nextOrder).toString()) }
    var autoAnnounce by remember(editing?.id) { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (editing == null) "Assign Official Team Designation" else "Update Team Appointment",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Founder Privacy: Personal phone numbers are excluded from official appointment records.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Member Full Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("appt_input_name")
                )
                OutlinedTextField(
                    value = designation,
                    onValueChange = { designation = it },
                    label = { Text("Official Designation *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("appt_input_designation")
                )
                Text("Quick Designation Presets", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TeamAppointmentFormatter.DESIGNATION_PRESETS) { preset ->
                        FilterChip(
                            selected = designation.equals(preset, ignoreCase = true),
                            onClick = { designation = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("Department *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("appt_input_department")
                )
                Text("Quick Department Presets", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TeamAppointmentFormatter.DEPARTMENT_PRESETS) { preset ->
                        FilterChip(
                            selected = department.equals(preset, ignoreCase = true),
                            onClick = { department = preset },
                            label = { Text(preset, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Text("Approval Status", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("APPROVED", "PENDING", "INACTIVE").forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st) }
                        )
                    }
                }
                OutlinedTextField(
                    value = displayOrderStr,
                    onValueChange = { displayOrderStr = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("Display Order (1 = top)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (status == "APPROVED") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Auto-send Official Announcement",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(checked = autoAnnounce, onCheckedChange = { autoAnnounce = it })
                    }
                }
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = fullName.trim()
                    val cleanDesig = designation.trim()
                    val cleanDept = department.trim()
                    if (cleanName.length < 2 || cleanDesig.length < 2 || cleanDept.length < 2) {
                        error = "Enter valid full name, official designation, and department."
                        return@Button
                    }
                    onSave(
                        TeamAppointmentItem(
                            id = editing?.id.orEmpty(),
                            fullName = cleanName,
                            initials = TeamAppointmentFormatter.computeInitials(cleanName),
                            designation = cleanDesig,
                            department = cleanDept,
                            company = CompanyStaticContent.COMPANY_DISPLAY_NAME,
                            status = status,
                            displayOrder = displayOrderStr.toIntOrNull()?.coerceIn(0, 1000) ?: nextOrder,
                            appointedDate = editing?.appointedDate?.ifBlank { todayIso } ?: todayIso,
                            approvedByBrand = TeamAppointmentFormatter.OFFICIAL_SENDER
                        ),
                        autoAnnounce
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy),
                modifier = Modifier.testTag("appt_save_confirm_btn")
            ) {
                Text(
                    text = if (status == "APPROVED" && autoAnnounce) "Save & Announce" else "Save",
                    color = Color.White
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ManualAnnouncementComposerDialog(
    approvedAppointments: List<TeamAppointmentItem>,
    onDismiss: () -> Unit,
    onPublish: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf(TeamAppointmentFormatter.OFFICIAL_TITLE) }
    var intro by remember { mutableStateOf(TeamAppointmentFormatter.OFFICIAL_INTRO) }
    var note by remember { mutableStateOf("") }

    val previewText = remember(approvedAppointments, intro, note) {
        TeamAppointmentFormatter.buildOfficialAnnouncementBody(
            approvedAppointments = approvedAppointments,
            introMessage = intro,
            additionalNote = note
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Publish Official Announcement", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Announcement Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = intro,
                    onValueChange = { intro = it },
                    label = { Text("Opening Message") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Optional Official Note (Phone numbers auto-stripped)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "LIVE OFFICIAL PREVIEW (${approvedAppointments.size} APPROVED MEMBERS)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = previewText,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onPublish(title.trim(), intro.trim(), note.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy),
                modifier = Modifier.testTag("confirm_manual_announcement_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Publish & Notify", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
