package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.SaasCyan
import com.example.ui.theme.SaasCyanGlow
import com.example.ui.theme.SaasGradients
import com.example.ui.theme.SaasIndigo
import com.example.ui.theme.SaasMagenta
import com.example.ui.theme.SaasPink
import com.example.ui.theme.SaasPurple
import com.example.ui.theme.SaasRoyalBlue

/**
 * Full-screen atmospheric international-tech aurora backdrop with layered purple, blue, cyan,
 * indigo, pink, and magenta glowing radial orbs. Eliminates plain white backgrounds everywhere.
 */
@Composable
fun AnrivonAuroraBackdrop(
    isDarkTheme: Boolean = MaterialTheme.colorScheme.background.luminance() < 0.4f,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val baseGradient = if (isDarkTheme) SaasGradients.auroraDarkBackdrop else SaasGradients.auroraPrismBackdrop
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseGradient)
            .drawBehind {
                val orbAlpha = if (isDarkTheme) 0.24f else 0.22f
                val secondaryAlpha = if (isDarkTheme) 0.20f else 0.18f
                // Top-left Electric Purple & Indigo orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SaasPurple.copy(alpha = orbAlpha), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.08f),
                        radius = size.maxDimension * 0.48f
                    )
                )
                // Top-right Neon Cyan & Royal Blue orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SaasCyan.copy(alpha = secondaryAlpha), Color.Transparent),
                        center = Offset(size.width * 0.90f, size.height * 0.16f),
                        radius = size.maxDimension * 0.44f
                    )
                )
                // Mid-right Hot Pink & Electric Magenta orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SaasMagenta.copy(alpha = secondaryAlpha), Color.Transparent),
                        center = Offset(size.width * 0.84f, size.height * 0.62f),
                        radius = size.maxDimension * 0.46f
                    )
                )
                // Bottom-left Pink-Indigo orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(SaasPink.copy(alpha = secondaryAlpha * 0.85f), Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.88f),
                        radius = size.maxDimension * 0.44f
                    )
                )
            },
        content = content
    )
}

/**
 * Premium Glassmorphism Card calibrated for Cosmic Aurora Dark and Aurora Prism modes.
 * Combines translucent frosted gradient fill, iridescent cyan-purple-magenta border,
 * and ambient pink/cyan corner glow.
 */
@Composable
fun SaasGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    accentGlow: Boolean = true,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.4f
    val shape = RoundedCornerShape(cornerRadius)
    val glassFill = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF1A184A).copy(alpha = 0.84f),
                Color(0xFF111036).copy(alpha = 0.90f),
                Color(0xFF1F1247).copy(alpha = 0.86f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFFF6F1FF).copy(alpha = 0.86f),
                Color(0xFFECE6FF).copy(alpha = 0.82f),
                Color(0xFFFAEAFD).copy(alpha = 0.80f)
            )
        )
    }
    val glassBorder = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                SaasCyanGlow.copy(alpha = 0.42f),
                SaasPurple.copy(alpha = 0.36f),
                SaasPink.copy(alpha = 0.38f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                SaasIndigo.copy(alpha = 0.34f),
                SaasMagenta.copy(alpha = 0.30f),
                SaasCyan.copy(alpha = 0.32f)
            )
        )
    }
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.1.dp, glassBorder),
        shadowElevation = if (isDark) 6.dp else 4.dp,
        modifier = modifier
            .then(if (onClick != null) Modifier.saasInteractive(interactionSource) else Modifier)
            .clip(shape)
            .background(glassFill)
            .then(
                if (accentGlow) {
                    Modifier.drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    SaasMagenta.copy(alpha = if (isDark) 0.16f else 0.11f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.92f, size.height * 0.10f),
                                radius = size.maxDimension * 0.55f
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    SaasCyan.copy(alpha = if (isDark) 0.14f else 0.10f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.08f, size.height * 0.92f),
                                radius = size.maxDimension * 0.48f
                            )
                        )
                    }
                } else {
                    Modifier
                }
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(color = SaasMagenta),
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            )
    ) {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * Translucent Glassmorphism Pill for gradient headers and status highlights.
 */
@Composable
fun SaasGlassPill(
    text: String,
    modifier: Modifier = Modifier,
    textColor: Color = Color.White,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(999.dp)
    Surface(
        shape = shape,
        color = Color.White.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, Brush.linearGradient(listOf(SaasCyanGlow.copy(alpha = 0.55f), SaasPink.copy(alpha = 0.45f)))),
        modifier = modifier
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

data class DonutSegment(
    val label: String,
    val value: Float,
    val displayValue: String,
    val color: Color
)

/**
 * Interactive Animated Donut / Ring Analytics Chart Card for real financial and pipeline distributions.
 * Tapping any legend item highlights that segment and displays its exact value & percentage in the center ring.
 */
@Composable
fun AnalyticsDonutChartCard(
    title: String,
    subtitle: String,
    centerLabel: String,
    centerValue: String,
    segments: List<DonutSegment>,
    modifier: Modifier = Modifier
) {
    val total = segments.sumOf { it.value.toDouble() }.toFloat()
    val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    var selectedIdx by remember(segments) { mutableIntStateOf(-1) }

    var played by remember(segments) { mutableStateOf(false) }
    LaunchedEffect(segments) { played = true }
    val sweepProgress by animateFloatAsState(
        targetValue = if (played) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "donutSweep"
    )

    val activeSeg = segments.getOrNull(selectedIdx)
    val displayCenterValue = activeSeg?.displayValue ?: centerValue
    val displayCenterLabel = activeSeg?.let { seg ->
        val pct = if (total > 0f) ((seg.value / total) * 100f).toInt() else 0
        "${seg.label} • $pct%"
    } ?: centerLabel

    SaasGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(SaasGradients.pinkMagenta)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "LIVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        if (total <= 0f) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No activity available yet. Live distribution will render automatically as records are created.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(140.dp)
                        .clip(CircleShape)
                        .clickable { selectedIdx = -1 }
                ) {
                    Canvas(modifier = Modifier.size(140.dp)) {
                        val baseStroke = 18.dp.toPx()
                        val inset = baseStroke / 2f + 4.dp.toPx()
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = baseStroke)
                        )
                        var startAngle = -90f
                        segments.forEachIndexed { idx, seg ->
                            if (seg.value <= 0f) return@forEachIndexed
                            val isSelected = selectedIdx == idx
                            val dimmed = selectedIdx >= 0 && !isSelected
                            val sweep = (seg.value / total) * 360f * sweepProgress
                            drawArc(
                                color = if (dimmed) seg.color.copy(alpha = 0.35f) else seg.color,
                                startAngle = startAngle,
                                sweepAngle = sweep.coerceAtLeast(2f),
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(
                                    width = if (isSelected) baseStroke + 4.dp.toPx() else baseStroke,
                                    cap = StrokeCap.Round
                                )
                            )
                            startAngle += sweep
                        }
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = displayCenterValue,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                            color = activeSeg?.color ?: MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = displayCenterLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    segments.forEachIndexed { idx, seg ->
                        val pct = if (total > 0f) ((seg.value / total) * 100f).toInt() else 0
                        val isSelected = selectedIdx == idx
                        val rowBg by animateColorAsState(
                            targetValue = if (isSelected) seg.color.copy(alpha = 0.20f) else Color.Transparent,
                            label = "donutRowBg"
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(rowBg)
                                .clickable { selectedIdx = if (isSelected) -1 else idx }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("donut_segment_${idx}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isSelected) 12.dp else 10.dp)
                                        .clip(CircleShape)
                                        .background(seg.color)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = seg.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${seg.displayValue} ($pct%)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                color = if (isSelected) seg.color else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable Advanced Filter Bar with instant search, vibrant gradient status/category pills,
 * optional sort toggle, and active-filter reset.
 */
@Composable
fun SaasAdvancedFilterBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    filterOptions: List<String>,
    selectedFilter: String,
    onSelectFilter: (String) -> Unit,
    modifier: Modifier = Modifier,
    sortLabel: String? = null,
    onToggleSort: (() -> Unit)? = null,
    resultCount: Int? = null,
    testTagPrefix: String = "filter"
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = SaasCyan,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (query.isNotBlank()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SaasMagenta,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("${testTagPrefix}_search_input")
            )

            if (sortLabel != null && onToggleSort != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .heightIn(min = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleSort)
                        .testTag("${testTagPrefix}_sort_btn")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapVert,
                            contentDescription = "Sort",
                            tint = SaasPink,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = sortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        if (filterOptions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.FilterList,
                    contentDescription = null,
                    tint = SaasCyan,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filterOptions) { option ->
                        val active = option == selectedFilter
                        val shape = RoundedCornerShape(999.dp)
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .clip(shape)
                                .then(
                                    if (active) Modifier.background(SaasGradients.primaryButton)
                                    else Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                                )
                                .clickable { onSelectFilter(option) }
                                .testTag("${testTagPrefix}_chip_${option.lowercase()}")
                        ) {
                            Surface(
                                shape = shape,
                                color = Color.Transparent,
                                border = if (active) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = option.replace('_', ' '),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
                if (resultCount != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$resultCount",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = SaasCyan,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (query.isNotBlank() || (filterOptions.isNotEmpty() && selectedFilter != filterOptions.first())) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = {
                        onQueryChange("")
                        if (filterOptions.isNotEmpty()) onSelectFilter(filterOptions.first())
                    }
                ) {
                    Text("Reset Filters", style = MaterialTheme.typography.labelSmall, color = SaasPink)
                }
            }
        }
    }
}
