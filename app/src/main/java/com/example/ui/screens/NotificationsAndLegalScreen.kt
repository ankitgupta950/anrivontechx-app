package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.filled.DoneAll
import com.example.data.AppStrings
import com.example.data.BROADCAST_ALL_CLIENTS
import com.example.data.CompanyStaticContent
import com.example.data.DeletionRequestItem
import com.example.data.LocalNotificationHelper
import com.example.data.NotificationItem
import com.example.data.SiteContentConfig
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SaasAdvancedFilterBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.openExternalSocialUrl
import com.example.ui.theme.AnrivonCyan
import com.example.ui.theme.AnrivonNavy
import com.example.ui.theme.StatusEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NotificationsCenterPane(
    notifications: List<NotificationItem>,
    currentUserId: String,
    onMarkRead: (String) -> Unit,
    onToggleRead: (String, Boolean) -> Unit = { id, read -> if (read) onMarkRead(id) },
    onOpenAnnouncement: (String) -> Unit = {},
    onMarkAllRead: (List<String>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = AppStrings.current()
    var permissionGranted by remember { mutableStateOf(LocalNotificationHelper.hasNotificationPermission(context)) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionGranted = granted
        if (granted) {
            LocalNotificationHelper.ensureChannel(context)
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    val unreadPersonalIds = remember(notifications, currentUserId) {
        notifications.filter { !it.read && it.userId == currentUserId && it.id.isNotBlank() }.map { it.id }
    }
    val filteredNotifications = remember(notifications, searchQuery, selectedCategory) {
        val q = searchQuery.trim().lowercase()
        notifications.filter { item ->
            val catMatch = when (selectedCategory) {
                "ALL" -> true
                "UNREAD" -> !item.read
                else -> item.category.equals(selectedCategory, ignoreCase = true)
            }
            val queryMatch = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.body.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                item.memberName.lowercase().contains(q) ||
                item.memberDesignation.lowercase().contains(q) ||
                item.memberDepartment.lowercase().contains(q)
            catMatch && queryMatch
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            SectionHeader(
                eyebrow = "Smart Alerts & Announcements",
                title = "Notifications (${notifications.size})",
                subtitle = "Real-time updates for projects, GST invoices, payments, support replies, and announcements.",
                trailing = if (unreadPersonalIds.isNotEmpty()) {
                    {
                        OutlinedButton(
                            onClick = { onMarkAllRead(unreadPersonalIds) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("notifications_mark_all_read_btn")
                        ) {
                            Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.markAllRead, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                } else null
            )
        }

        if (notifications.isNotEmpty()) {
            item {
                SaasAdvancedFilterBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Filter alerts by title, member, role, or category...",
                    filterOptions = listOf("ALL", "UNREAD", "TEAM_APPOINTMENT", "ANNOUNCEMENT", "PROJECT", "INVOICE", "SUPPORT"),
                    selectedFilter = selectedCategory,
                    onSelectFilter = { selectedCategory = it },
                    resultCount = filteredNotifications.size,
                    testTagPrefix = "notif_filter"
                )
            }
        }

        if (!permissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Enable Device Notifications", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                "Allow Android alerts for invoice updates, project milestones, and ticket replies.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                        ) { Text("Allow", color = Color.White) }
                    }
                }
            }
        }

        if (notifications.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No Notifications Yet",
                    description = "Project updates, GST invoice alerts, support responses, and company announcements will appear here.",
                    icon = Icons.Filled.NotificationsNone
                )
            }
        } else if (filteredNotifications.isEmpty()) {
            item {
                EmptyStateCard(
                    title = strings.noResultsFilter,
                    description = "Try switching back to All notifications or clearing your search query.",
                    icon = Icons.Filled.NotificationsNone
                )
            }
        } else {
            items(filteredNotifications, key = { it.id }) { item ->
                val isBroadcast = item.userId == BROADCAST_ALL_CLIENTS
                val isTeamAppointment = item.category == "TEAM_APPOINTMENT" || item.announcementId.isNotBlank()
                val isOwnNotification = item.userId == currentUserId
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (!item.read) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                    ),
                    border = BorderStroke(
                        width = if (!item.read) 1.5.dp else 1.dp,
                        color = if (!item.read) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notification_card_${item.id}")
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = if (isBroadcast || isTeamAppointment) Icons.Filled.Campaign else Icons.Filled.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                                StatusPill(status = item.category)
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (item.read) StatusEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Text(
                                        text = if (item.read) "Read" else "Unread",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.read) StatusEmerald else MaterialTheme.colorScheme.onTertiaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (isOwnNotification) {
                                TextButton(
                                    onClick = { onToggleRead(item.id, !item.read) },
                                    modifier = Modifier.testTag("notif_toggle_read_${item.id}")
                                ) {
                                    if (item.read) {
                                        Icon(Icons.Filled.MarkEmailUnread, contentDescription = null, modifier = Modifier.size(15.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Mark Unread")
                                    } else {
                                        Text("Mark Read")
                                    }
                                }
                            }
                        }

                        Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)

                        if (item.memberName.isNotBlank() || item.memberDesignation.isNotBlank() || item.memberDepartment.isNotBlank()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (item.memberName.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        ) {
                                            Icon(Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(13.dp))
                                            Text(
                                                text = item.memberName,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                                if (item.memberDesignation.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = AnrivonNavy.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = item.memberDesignation,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (item.memberDepartment.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Text(
                                            text = item.memberDepartment,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Text(item.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        if (item.senderName.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Filled.Verified, contentDescription = null, tint = StatusEmerald, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "Official Sender: ${item.senderName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusEmerald,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (isTeamAppointment) {
                            Button(
                                onClick = {
                                    if (isOwnNotification && !item.read) {
                                        onMarkRead(item.id)
                                    }
                                    onOpenAnnouncement(item.announcementId)
                                },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("notif_open_announcement_${item.id}")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Open Full Announcement", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(84.dp)) }
    }
}

@Composable
fun PrivacyAndLegalPane(
    siteContent: SiteContentConfig,
    consentAccepted: Boolean,
    deletionRequests: List<DeletionRequestItem>,
    isBusy: Boolean,
    onToggleConsent: (Boolean) -> Unit,
    onSubmitDataDeletion: (String) -> Unit,
    onDeleteAccount: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showPolicyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showDataDeleteDialog by remember { mutableStateOf(false) }
    var showAccountDeleteDialog by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        SectionHeader(
            eyebrow = "Compliance & Trust",
            title = "Privacy, Legal & Data Control",
            subtitle = "Transparent data handling, consent management, and self-service deletion rights."
        )

        // Consent Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Privacy Policy & Terms Consent", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (consentAccepted) "You have accepted the ANRIVONTECHX Privacy Policy and Terms." else "Review and confirm consent for service communications and account processing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = consentAccepted,
                    onCheckedChange = onToggleConsent,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("privacy_consent_switch")
                )
            }
        }

        // Legal Policy Buttons
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { showPolicyDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("open_privacy_policy_btn")
            ) {
                Icon(Icons.Filled.Policy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Privacy Policy")
            }
            OutlinedButton(
                onClick = { showTermsDialog = true },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("open_terms_btn")
            ) {
                Icon(Icons.Filled.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Terms of Use")
            }
        }

        // Security & Payment Architecture Honesty Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Security & Payment Safeguards", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Text(
                    "Authentication uses Google Sign-In, Cloud Firestore enforces per-user & role-based rules, and Firebase App Check protects AI calls. Payment gateway secrets (e.g., Razorpay Key Secret) are never embedded in this Android APK. No digital system is 100% immune to risk; report security concerns to ${siteContent.supportEmail}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                val supportContext = LocalContext.current
                TextButton(
                    onClick = {
                        openExternalSocialUrl(
                            context = supportContext,
                            url = CompanyStaticContent.buildMailtoUrl(
                                email = siteContent.supportEmail,
                                subject = "AnrivonTechX Support & Security Inquiry"
                            ),
                            onError = {}
                        )
                    },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    modifier = Modifier.testTag("support_email_link")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MailOutline,
                        contentDescription = "Email support",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Email Support: ${siteContent.supportEmail}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Data Deletion & Self-Service Account Deletion
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { showDataDeleteDialog = true },
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("request_data_deletion_btn")
            ) {
                Text("Request Data Deletion", maxLines = 1)
            }
            OutlinedButton(
                onClick = { showAccountDeleteDialog = true },
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.weight(1f).height(48.dp).testTag("delete_account_btn")
            ) {
                Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Delete Account", maxLines = 1)
            }
        }

        if (deletionRequests.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("My Privacy Requests (${deletionRequests.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    deletionRequests.forEach { req ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(req.requestType.replace('_', ' '), style = MaterialTheme.typography.bodySmall)
                            StatusPill(status = req.status)
                        }
                    }
                }
            }
        }
    }

    if (showPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPolicyDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("ANRIVONTECHX Privacy Policy", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "${siteContent.companyLegalName} collects only the information required to deliver software development, AI chatbot setup, quotations, support, and INR GST billing:\n\n" +
                        "1. Account Info: Name, Google account email, company name, and optional phone/industry stored securely in Google Cloud Firestore with strict user-level isolation.\n" +
                        "2. AI Assistant: Messages sent to the ANRIVONTECHX AI Sales & Support Assistant are processed via Firebase AI Logic (Gemini) to answer service questions and are not persisted as public records.\n" +
                        "3. Payments & Invoices: Invoice records are stored in INR. Sensitive banking or payment gateway secrets are never stored in the Android app.\n" +
                        "4. Your Rights: You may request data deletion or permanently delete your account directly from the Profile tab or by emailing ${siteContent.supportEmail} (${siteContent.supportHours}).",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = { TextButton(onClick = { showPolicyDialog = false }) { Text("Close") } }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Terms & Conditions", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Welcome to ${siteContent.companyLegalName}.\n\n" +
                        "1. Indicative INR Pricing: Any starting prices published in the live INR rate card are indicative estimates only and do not constitute a binding final quotation.\n" +
                        "2. Confirmed Quotations: Final scope, milestones, delivery dates, and INR pricing take effect only after admin confirmation in writing.\n" +
                        "3. Extra Costs: Domain registration, cloud hosting, SSL/email add-ons, ongoing maintenance, third-party AI API usage, and payment gateway fees are billed separately unless explicitly included.\n" +
                        "4. Delivery & Support: Clients review project milestones and confirm final delivery inside the Client Portal. Support is provided during ${siteContent.supportHours}.\n" +
                        "5. Contact: ${siteContent.supportEmail} · ${siteContent.companyAddress}.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = { TextButton(onClick = { showTermsDialog = false }) { Text("Close") } }
        )
    }

    if (showDataDeleteDialog) {
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDataDeleteDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Request Data Deletion", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Submit a verified request to erase your inquiry, quotation, or ticket data (subject to statutory GST billing retention laws in India).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Specify data to delete / reason") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitDataDeletion(reason.ifBlank { "Client requested personal data erasure." })
                        showDataDeleteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
                ) { Text("Submit Request", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showDataDeleteDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAccountDeleteDialog) {
        var confirmText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAccountDeleteDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Permanently Delete Account", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "This permanently deletes your ANRIVONTECHX profile and Firebase Authentication account and logs a compliance erasure request. Type DELETE to confirm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    OutlinedTextField(
                        value = confirmText,
                        onValueChange = { confirmText = it },
                        label = { Text("Type DELETE") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAccount("User initiated self-service account deletion.")
                        showAccountDeleteDialog = false
                    },
                    enabled = confirmText.trim().equals("DELETE", ignoreCase = true),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Permanently", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showAccountDeleteDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun RazorpayReadinessInfoDialog(
    invoiceNumber: String,
    amountFormatted: String,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Online Payment Setup (Razorpay)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Invoice $invoiceNumber · Total: $amountFormatted",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "For your security, Razorpay Key Secret and order-signing credentials are NEVER stored inside this Android APK.",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "To enable live Razorpay UPI/Card checkout:\n" +
                        "1. Deploy a Cloud Function / HTTPS endpoint that creates a Razorpay Order using RAZORPAY_KEY_SECRET on the server.\n" +
                        "2. Verify Razorpay payment signatures via server webhook and update `/invoices/{id}` to PAID.\n" +
                        "3. Until server checkout is connected, pay via UPI/NEFT/IMPS and ANRIVONTECHX Admin will record your payment reference and issue an instant GST Payment Receipt PDF.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AnrivonNavy)
            ) {
                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Understood", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}
