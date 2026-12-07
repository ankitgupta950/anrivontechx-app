package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AnnouncementMemberSnapshot
import com.example.data.CompanyStaticContent
import com.example.data.OfficialAnnouncementItem
import com.example.data.TeamAppointmentFormatter
import com.example.data.TeamAppointmentItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SaasGlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.SaasCyan
import com.example.ui.theme.SaasCyanLight
import com.example.ui.theme.SaasGradients
import com.example.ui.theme.SaasPurple
import com.example.ui.theme.SaasRoyalBlue
import com.example.ui.theme.StatusEmerald

/**
 * Dedicated "Official Announcements" screen for AnrivonTechX team appointment announcements.
 *
 * Strictly enforces Founder & team privacy: only official company branding ("AnrivonTechX"),
 * announcement date, member name, designation, and department are displayed — zero personal
 * mobile numbers or private contact details.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OfficialAnnouncementsPane(
    announcements: List<OfficialAnnouncementItem>,
    approvedAppointments: List<TeamAppointmentItem>,
    selectedAnnouncementId: String?,
    onSelectAnnouncementId: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeAnnouncement = remember(announcements, selectedAnnouncementId) {
        if (!selectedAnnouncementId.isNullOrBlank()) {
            announcements.firstOrNull { it.id == selectedAnnouncementId } ?: announcements.firstOrNull()
        } else {
            announcements.firstOrNull()
        }
    }

    val liveApprovedRoster = remember(approvedAppointments) {
        approvedAppointments
            .filter { it.status.equals("APPROVED", ignoreCase = true) }
            .sortedWith(compareBy<TeamAppointmentItem> { it.displayOrder }.thenBy { it.fullName.lowercase() })
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 640.dp

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("official_announcements_screen")
        ) {
            // 1. Official Branded Header Banner
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("official_announcements_hero")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SaasGradients.heroCard)
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(SaasGradients.brandTri)
                                        .padding(2.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_ar_app_icon_clean),
                                        contentDescription = "AnrivonTechX Official Emblem",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(11.dp))
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "OFFICIAL COMPANY ANNOUNCEMENTS",
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
                                        color = SaasCyanLight,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = CompanyStaticContent.COMPANY_DISPLAY_NAME,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontFamily = DisplayFontFamily
                                        ),
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = CompanyStaticContent.COMPANY_TAGLINE,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AnnouncementHeroChip(
                                    icon = Icons.Filled.Verified,
                                    label = "Sender: ${TeamAppointmentFormatter.OFFICIAL_SENDER}"
                                )
                                AnnouncementHeroChip(
                                    icon = Icons.Filled.Campaign,
                                    label = "${announcements.size} Official Bulletin${if (announcements.size == 1) "" else "s"}"
                                )
                                AnnouncementHeroChip(
                                    icon = Icons.Filled.Groups,
                                    label = "${liveApprovedRoster.size} Approved Role${if (liveApprovedRoster.size == 1) "" else "s"}"
                                )
                            }
                        }
                    }
                }
            }

            // 2. Featured / Selected Full Announcement Detail
            if (activeAnnouncement == null) {
                item {
                    EmptyStateCard(
                        title = "No Official Announcements Published Yet",
                        description = "Whenever the AnrivonTechX Founder/Admin approves a team appointment or publishes an official announcement, it will appear here in real time.",
                        icon = Icons.Filled.Campaign
                    )
                }
            } else {
                item {
                    FullOfficialAnnouncementCard(
                        announcement = activeAnnouncement,
                        isWide = isWide
                    )
                }
            }

            // 3. Announcement History
            if (announcements.size > 1) {
                item {
                    SectionHeader(
                        eyebrow = "Chronological Archive",
                        title = "Announcement History (${announcements.size})",
                        subtitle = "Tap any official bulletin below to inspect the full team appointment list."
                    )
                }
                items(announcements, key = { it.id }) { item ->
                    val isSelected = item.id == activeAnnouncement?.id
                    AnnouncementHistoryRowCard(
                        announcement = item,
                        selected = isSelected,
                        onClick = { onSelectAnnouncementId(item.id) }
                    )
                }
            }

            // 4. Live Admin-Approved Official Roster (Dynamically Fetched)
            if (liveApprovedRoster.isNotEmpty()) {
                item {
                    SectionHeader(
                        eyebrow = "Admin-Approved Team Database",
                        title = "Current Official Designations (${liveApprovedRoster.size})",
                        subtitle = "Live designations fetched directly from the Admin-approved AnrivonTechX team database."
                    )
                }
                item {
                    AppointedMembersGrid(
                        members = liveApprovedRoster.map {
                            AnnouncementMemberSnapshot(
                                fullName = it.fullName,
                                initials = it.initials.ifBlank { TeamAppointmentFormatter.computeInitials(it.fullName) },
                                designation = it.designation,
                                department = it.department,
                                company = it.company.ifBlank { CompanyStaticContent.COMPANY_DISPLAY_NAME }
                            )
                        },
                        isWide = isWide,
                        testTagPrefix = "live_roster_member"
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(84.dp)) }
        }
    }
}

@Composable
private fun AnnouncementHeroChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = SaasCyanLight,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullOfficialAnnouncementCard(
    announcement: OfficialAnnouncementItem,
    isWide: Boolean
) {
    SaasGlassCard(
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("official_announcement_detail_card")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.5.dp)
                .background(Brush.horizontalGradient(listOf(SaasCyan, SaasRoyalBlue, SaasPurple)))
        )
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Meta
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusPill(
                    status = if (announcement.announcementType == "AUTO_APPOINTMENT") "AUTO_PUBLISHED" else "OFFICIAL"
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = SaasRoyalBlue.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, SaasRoyalBlue.copy(alpha = 0.28f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CalendarToday,
                            contentDescription = null,
                            tint = SaasRoyalBlue,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = announcement.announcementDate.ifBlank { "Official Bulletin" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = StatusEmerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, StatusEmerald.copy(alpha = 0.30f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            tint = StatusEmerald,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = announcement.senderIdentity.ifBlank { TeamAppointmentFormatter.OFFICIAL_SENDER },
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Title
            Text(
                text = announcement.title.ifBlank { TeamAppointmentFormatter.OFFICIAL_TITLE },
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = DisplayFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.ExtraBold
            )

            // Featured Newly Appointed Highlight Banner
            if (announcement.featuredMemberName.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SaasRoyalBlue.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, SaasRoyalBlue.copy(alpha = 0.24f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = SaasRoyalBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LATEST APPOINTMENT UPDATE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${announcement.featuredMemberName} — ${announcement.featuredDesignation}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                            if (announcement.featuredDepartment.isNotBlank()) {
                                Text(
                                    text = "Department: ${announcement.featuredDepartment}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Full Official Message Body (Privacy-sanitized)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = TeamAppointmentFormatter.sanitizeNoPersonalPhone(announcement.formattedBody),
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(16.dp)
                )
            }

            // Appointed Member Profile Cards
            if (announcement.appointedMembers.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "APPOINTED TEAM PROFILES (${announcement.appointedMembers.size})",
                    style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.1.sp),
                    color = MaterialTheme.colorScheme.tertiary,
                    fontWeight = FontWeight.Bold
                )
                AppointedMembersGrid(
                    members = announcement.appointedMembers,
                    isWide = isWide,
                    testTagPrefix = "announcement_member_card"
                )
            }

            // Footer Metadata
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Official Sender: ${announcement.senderIdentity.ifBlank { TeamAppointmentFormatter.OFFICIAL_SENDER }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                if (announcement.recipientCount > 0) {
                    Text(
                        text = "Notified ${announcement.recipientCount} member${if (announcement.recipientCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusEmerald,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun AppointedMembersGrid(
    members: List<AnnouncementMemberSnapshot>,
    isWide: Boolean,
    testTagPrefix: String
) {
    if (isWide) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            members.chunked(2).forEachIndexed { rowIdx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEachIndexed { colIdx, member ->
                        AppointedMemberMiniCard(
                            member = member,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("${testTagPrefix}_${rowIdx * 2 + colIdx}")
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            members.forEachIndexed { idx, member ->
                AppointedMemberMiniCard(
                    member = member,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_$idx")
                )
            }
        }
    }
}

@Composable
private fun AppointedMemberMiniCard(
    member: AnnouncementMemberSnapshot,
    modifier: Modifier = Modifier
) {
    val isExecutive = member.designation.contains("Founder", ignoreCase = true) ||
        member.designation.contains("CEO", ignoreCase = true) ||
        member.designation.contains("CTO", ignoreCase = true) ||
        member.designation.contains("Cyber", ignoreCase = true)

    val avatarGradient = if (isExecutive) {
        Brush.linearGradient(listOf(SaasPurple, SaasRoyalBlue, SaasCyan))
    } else {
        Brush.linearGradient(listOf(SaasCyan, SaasRoyalBlue, SaasPurple))
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(14.dp)
        ) {
            val isFounder = member.fullName.equals(CompanyStaticContent.FOUNDER_NAME, ignoreCase = true)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(avatarGradient)
                    .then(if (isFounder) Modifier.padding(2.dp) else Modifier)
            ) {
                if (isFounder) {
                    Image(
                        painter = painterResource(id = R.drawable.img_founder_ankit_gupta),
                        contentDescription = "${member.fullName}, ${member.designation}",
                        contentScale = ContentScale.Crop,
                        alignment = Alignment.TopCenter,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color.White)
                    )
                } else {
                    Text(
                        text = member.initials.ifBlank { TeamAppointmentFormatter.computeInitials(member.fullName) },
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayFontFamily),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = member.fullName,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isExecutive) Icons.Filled.Shield else Icons.Filled.Badge,
                        contentDescription = null,
                        tint = if (isExecutive) SaasPurple else SaasRoyalBlue,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = member.designation,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = member.department.ifBlank { "AnrivonTechX Team" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.Filled.Apartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = member.company.ifBlank { CompanyStaticContent.COMPANY_DISPLAY_NAME },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun AnnouncementHistoryRowCard(
    announcement: OfficialAnnouncementItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) SaasRoyalBlue else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .testTag("announcement_history_card_${announcement.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SaasGradients.primaryButton)
            ) {
                Icon(
                    imageVector = Icons.Filled.Campaign,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = announcement.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val subtitle = if (announcement.featuredMemberName.isNotBlank()) {
                    "${announcement.featuredMemberName} · ${announcement.featuredDesignation}"
                } else {
                    "${announcement.appointedMembers.size} approved team appointments"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${announcement.announcementDate}  •  ${announcement.senderIdentity}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            StatusPill(status = if (selected) "OPEN" else "VIEW")
        }
    }
}
