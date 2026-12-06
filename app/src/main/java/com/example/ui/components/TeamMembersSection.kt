package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CompanyStaticContent
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.SaasCyan
import com.example.ui.theme.SaasPurple
import com.example.ui.theme.SaasRoyalBlue
import com.example.ui.theme.StatusEmerald

/**
 * Official Team Members section for AnrivonTechX.
 * Displays current team members using clean initials-based monogram avatars,
 * official designation, department, and responsibilities — strictly authentic with zero
 * fabricated photos, qualifications, experience, social links, or launch claims.
 */
@Composable
fun TeamMembersSection(
    isWide: Boolean,
    members: List<CompanyStaticContent.TeamMemberProfile> = CompanyStaticContent.teamMembers,
    modifier: Modifier = Modifier
) {
    if (members.isEmpty()) return

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("team_members_section")
    ) {
        SectionHeader(
            eyebrow = "Current Team",
            title = "Team Members",
            subtitle = "Current pre-launch team structure shaping AnrivonTechX's technology, security, and digital solutions."
        )

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            members.forEach { member ->
                TeamMemberProfileCard(
                    member = member,
                    isWide = isWide
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeamMemberProfileCard(
    member: CompanyStaticContent.TeamMemberProfile,
    isWide: Boolean
) {
    val interactionSource = remember { MutableInteractionSource() }
    val infiniteTransition = rememberInfiniteTransition(label = "teamRingGlow_${member.id}")
    val ringAlpha by infiniteTransition.animateFloat(
        initialValue = 0.26f,
        targetValue = 0.56f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "teamRingAlpha_${member.id}"
    )

    val isExecutiveSecurity = member.designation.contains("CTO", ignoreCase = true) ||
        member.designation.contains("Cyber Security", ignoreCase = true)
    val isSoftwareDev = member.designation.equals("Software Developer", ignoreCase = true)
    val topStripeBrush = when {
        isExecutiveSecurity -> Brush.horizontalGradient(colors = listOf(SaasPurple, SaasRoyalBlue, SaasCyan))
        isSoftwareDev -> Brush.horizontalGradient(colors = listOf(SaasRoyalBlue, SaasPurple, SaasCyan))
        else -> Brush.horizontalGradient(colors = listOf(SaasCyan, SaasRoyalBlue, SaasPurple))
    }

    SaasGlassCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .saasInteractive(interactionSource, hoverScale = 1.01f, pressScale = 0.992f)
            .testTag("team_member_card_${member.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.5.dp)
                .background(topStripeBrush)
        )

        Column(modifier = Modifier.padding(22.dp)) {
            if (member.responsibilityGroups.isNotEmpty()) {
                // Executive dual-role card (e.g., CTO & Cyber Security Specialist)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TeamMemberInitialsAvatar(
                            initials = member.initials,
                            fullName = member.fullName,
                            designation = member.designation,
                            memberId = member.id,
                            ringAlpha = ringAlpha,
                            executiveAccent = isExecutiveSecurity
                        )
                        TeamMemberIdentityBlock(member = member, modifier = Modifier.weight(1f))
                    }

                    TeamMemberFocusTags(tags = member.focusTags)

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (isWide) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            member.responsibilityGroups.forEach { group ->
                                TeamMemberResponsibilitiesPanel(
                                    title = group.title.uppercase(),
                                    responsibilities = group.items,
                                    isSecurityGroup = group.title.contains("Security", ignoreCase = true),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            member.responsibilityGroups.forEach { group ->
                                TeamMemberResponsibilitiesPanel(
                                    title = group.title.uppercase(),
                                    responsibilities = group.items,
                                    isSecurityGroup = group.title.contains("Security", ignoreCase = true),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            } else if (member.responsibilities.isEmpty()) {
                // Clean, responsive identity-only card (zero invented responsibilities)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isWide) 22.dp else 16.dp)
                ) {
                    TeamMemberInitialsAvatar(
                        initials = member.initials,
                        fullName = member.fullName,
                        designation = member.designation,
                        memberId = member.id,
                        ringAlpha = ringAlpha
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        TeamMemberIdentityBlock(member = member)
                        TeamMemberFocusTags(tags = member.focusTags)
                    }
                }
            } else if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(0.45f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            TeamMemberInitialsAvatar(
                                initials = member.initials,
                                fullName = member.fullName,
                                designation = member.designation,
                                memberId = member.id,
                                ringAlpha = ringAlpha
                            )
                            TeamMemberIdentityBlock(member = member, modifier = Modifier.weight(1f))
                        }
                        TeamMemberFocusTags(tags = member.focusTags)
                    }

                    TeamMemberResponsibilitiesPanel(
                        responsibilities = member.responsibilities,
                        isBusinessRole = member.designation.contains("Business", ignoreCase = true) ||
                            member.department.contains("Business", ignoreCase = true),
                        modifier = Modifier.weight(0.55f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        TeamMemberInitialsAvatar(
                            initials = member.initials,
                            fullName = member.fullName,
                            designation = member.designation,
                            memberId = member.id,
                            ringAlpha = ringAlpha
                        )
                        TeamMemberIdentityBlock(member = member, modifier = Modifier.weight(1f))
                    }

                    TeamMemberFocusTags(tags = member.focusTags)

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    TeamMemberResponsibilitiesPanel(
                        responsibilities = member.responsibilities,
                        isBusinessRole = member.designation.contains("Business", ignoreCase = true) ||
                            member.department.contains("Business", ignoreCase = true),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun TeamMemberInitialsAvatar(
    initials: String,
    fullName: String,
    designation: String,
    memberId: String,
    ringAlpha: Float,
    executiveAccent: Boolean = false
) {
    val avatarGradient = if (executiveAccent) {
        Brush.linearGradient(
            colors = listOf(SaasPurple, SaasRoyalBlue, SaasCyan),
            start = Offset.Zero,
            end = Offset(210f, 210f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(SaasCyan, SaasRoyalBlue, SaasPurple),
            start = Offset.Zero,
            end = Offset(210f, 210f)
        )
    }
    val haloGradient = Brush.sweepGradient(
        colors = listOf(
            SaasCyan.copy(alpha = ringAlpha + 0.16f),
            SaasRoyalBlue.copy(alpha = ringAlpha),
            SaasPurple.copy(alpha = ringAlpha + 0.12f),
            SaasCyan.copy(alpha = ringAlpha + 0.16f)
        )
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(78.dp)
            .clip(CircleShape)
            .background(haloGradient)
            .padding(3.dp)
            .semantics {
                contentDescription = "$fullName, $designation initials avatar"
            }
            .testTag("team_member_avatar_$memberId")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface)
                .padding(3.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(avatarGradient)
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                                center = Offset(size.width * 0.28f, size.height * 0.22f),
                                radius = size.minDimension * 0.62f
                            )
                        )
                    }
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = DisplayFontFamily,
                        letterSpacing = 1.4.sp
                    ),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeamMemberIdentityBlock(
    member: CompanyStaticContent.TeamMemberProfile,
    modifier: Modifier = Modifier
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        Text(
            text = member.department.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
            color = MaterialTheme.colorScheme.tertiary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = member.fullName,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontFamily = DisplayFontFamily,
                letterSpacing = (-0.3).sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = FontWeight.Bold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val isExecutiveSecurity = member.designation.contains("CTO", ignoreCase = true) ||
                member.designation.contains("Cyber Security", ignoreCase = true)
            val isSoftwareDev = member.designation.equals("Software Developer", ignoreCase = true)
            val isBusinessRole = member.designation.contains("Business", ignoreCase = true) ||
                member.department.contains("Business", ignoreCase = true)
            val pillBrush = when {
                isExecutiveSecurity -> Brush.horizontalGradient(colors = listOf(SaasPurple, SaasRoyalBlue))
                isSoftwareDev -> Brush.horizontalGradient(colors = listOf(SaasRoyalBlue, SaasPurple))
                else -> Brush.horizontalGradient(colors = listOf(SaasRoyalBlue, SaasCyan))
            }
            val roleIcon = when {
                isExecutiveSecurity -> Icons.Filled.Shield
                isSoftwareDev -> Icons.Filled.Memory
                isBusinessRole -> Icons.Filled.Work
                else -> Icons.Filled.Code
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(pillBrush)
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = roleIcon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = member.designation,
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.4.sp),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Apartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = member.company,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeamMemberFocusTags(tags: List<String>) {
    if (tags.isEmpty()) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tags.forEach { tag ->
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = SaasRoyalBlue.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, SaasRoyalBlue.copy(alpha = 0.24f))
            ) {
                Text(
                    text = tag,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                )
            }
        }
    }
}

@Composable
private fun TeamMemberResponsibilitiesPanel(
    responsibilities: List<String>,
    title: String = "KEY RESPONSIBILITIES",
    isSecurityGroup: Boolean = false,
    isBusinessRole: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = when {
                        isSecurityGroup -> Icons.Filled.Security
                        isBusinessRole -> Icons.Filled.Work
                        else -> Icons.Filled.Terminal
                    },
                    contentDescription = null,
                    tint = if (isSecurityGroup) SaasPurple else SaasRoyalBlue,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                responsibilities.forEach { item ->
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = StatusEmerald,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(16.dp)
                        )
                        Text(
                            text = item,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
