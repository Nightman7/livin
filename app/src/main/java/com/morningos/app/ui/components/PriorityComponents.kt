package com.morningos.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.morningos.app.data.local.TaskPriority
import com.morningos.app.ui.theme.JetBrainsMono
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.OnAccentCharcoal
import com.morningos.app.ui.theme.PopCoralPink
import com.morningos.app.ui.theme.PopPeriwinkle
import com.morningos.app.ui.theme.PopSoftTangerine

/**
 * Tiny ascending 3-bar signal glyph for HIGH priority, hollow dot for LOW, solid dot for MEDIUM,
 * crisp '!' for CRITICAL.
 */
@Composable
fun PrioritySignalIcon(
    priority: TaskPriority,
    tint: Color,
    modifier: Modifier = Modifier
) {
    when (priority) {
        TaskPriority.LOW -> {
            Box(
                modifier = modifier
                    .size(5.5.dp)
                    .clip(CircleShape)
                    .border(1.2.dp, tint, CircleShape)
            )
        }
        TaskPriority.MEDIUM -> {
            Box(
                modifier = modifier
                    .size(5.5.dp)
                    .clip(CircleShape)
                    .background(tint)
            )
        }
        TaskPriority.HIGH -> {
            Row(
                modifier = modifier.height(10.dp),
                horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                Box(Modifier.width(2.dp).height(4.dp).clip(RoundedCornerShape(1.dp)).background(tint))
                Box(Modifier.width(2.dp).height(7.dp).clip(RoundedCornerShape(1.dp)).background(tint))
                Box(Modifier.width(2.dp).height(10.dp).clip(RoundedCornerShape(1.dp)).background(tint))
            }
        }
        TaskPriority.CRITICAL -> {
            Icon(
                imageVector = Icons.Rounded.PriorityHigh,
                contentDescription = null,
                tint = tint,
                modifier = modifier.size(12.dp)
            )
        }
    }
}

/**
 * Style-aware Priority badge used across Tasks, Deep Work task linker, and Today:
 * - Editorial: strict single-accent (zero stray red/green).
 * - Pop: semantic Periwinkle (Medium) / Soft Tangerine (High) / Coral Pink (Critical) with #141311 ink.
 * - Cyber: JetBrains Mono bracket codes (P3 / P2 / P1 / P0!).
 */
@Composable
fun PriorityBadge(
    priority: TaskPriority,
    modifier: Modifier = Modifier
) {
    val colors = MorningTheme.colors
    val isCyber = MorningTheme.isCyber
    val isPop = MorningTheme.isPop

    val shape = when {
        isCyber -> CutCornerShape(topEnd = 4.dp, bottomStart = 4.dp)
        isPop -> RoundedCornerShape(8.dp)
        else -> RoundedCornerShape(6.dp)
    }

    val (bg, fg, border) = when {
        isPop && priority == TaskPriority.CRITICAL -> Triple(PopCoralPink, OnAccentCharcoal, BorderStroke(1.2.dp, OnAccentCharcoal))
        isPop && priority == TaskPriority.HIGH -> Triple(PopSoftTangerine, OnAccentCharcoal, BorderStroke(1.2.dp, OnAccentCharcoal))
        isPop && priority == TaskPriority.MEDIUM -> Triple(PopPeriwinkle.copy(alpha = 0.25f), PopPeriwinkle, null)
        isPop -> Triple(Color.Transparent, colors.textMuted, null)
        isCyber && priority == TaskPriority.CRITICAL -> Triple(colors.accent, OnAccentCharcoal, BorderStroke(1.dp, colors.accent))
        isCyber && priority == TaskPriority.HIGH -> Triple(colors.accent.copy(alpha = 0.16f), colors.accent, BorderStroke(1.dp, colors.accent.copy(alpha = 0.6f)))
        isCyber -> Triple(Color.Transparent, if (priority == TaskPriority.LOW) colors.textMuted else colors.textSecondary, BorderStroke(1.dp, colors.border))
        priority == TaskPriority.CRITICAL -> Triple(colors.accent, OnAccentCharcoal, null)
        priority == TaskPriority.HIGH -> Triple(colors.accent.copy(alpha = 0.18f), colors.accent, null)
        priority == TaskPriority.MEDIUM -> Triple(Color.Transparent, colors.textSecondary, BorderStroke(1.dp, colors.border))
        else -> Triple(Color.Transparent, colors.textMuted, null)
    }

    Surface(
        modifier = modifier,
        shape = shape,
        color = bg,
        border = border
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (isCyber) 6.dp else 7.dp, vertical = 2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (!isCyber && priority != TaskPriority.LOW) {
                PrioritySignalIcon(priority = priority, tint = fg)
            }
            Text(
                text = when {
                    isCyber && priority == TaskPriority.CRITICAL -> "P0!"
                    isCyber -> priority.cyberCode
                    priority == TaskPriority.CRITICAL -> "!"
                    else -> priority.label.uppercase()
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = if (isCyber) JetBrainsMono else MaterialTheme.typography.labelSmall.fontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 0.4.sp,
                    fontWeight = if (priority == TaskPriority.CRITICAL || priority == TaskPriority.HIGH) FontWeight.Bold else FontWeight.Medium
                ),
                color = fg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Clean, unified 4-segment Priority selector (`Low | Medium | High | Critical`) on a single
 * recessed track so ONLY the selected tier receives a crisp solid fill.
 * Includes a dynamic 1-line consequence hint crossfading beneath the selector.
 */
@Composable
fun PrioritySelectorRow(
    selected: TaskPriority,
    onSelect: (TaskPriority) -> Unit,
    showConsequenceHint: Boolean = true,
    modifier: Modifier = Modifier
) {
    val colors = MorningTheme.colors
    val isCyber = MorningTheme.isCyber
    val isPop = MorningTheme.isPop

    val trackShape = when {
        isCyber -> CutCornerShape(topStart = 4.dp, topEnd = 10.dp, bottomEnd = 4.dp, bottomStart = 10.dp)
        isPop -> RoundedCornerShape(14.dp)
        else -> RoundedCornerShape(12.dp)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(trackShape)
                .background(if (colors.isDark) Color(0xFF1A1917) else Color(0xFFE7E3DA))
                .then(
                    if (isPop) Modifier.border(1.5.dp, Color(0xFF38363F), trackShape)
                    else if (isCyber) Modifier.border(1.dp, colors.border, trackShape)
                    else Modifier
                )
                .padding(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TaskPriority.entries.forEach { priority ->
                    val isSelected = priority == selected
                    val targetBg = when {
                        !isSelected -> Color.Transparent
                        isPop && priority == TaskPriority.CRITICAL -> PopCoralPink
                        isPop && priority == TaskPriority.HIGH -> PopSoftTangerine
                        isPop && priority == TaskPriority.MEDIUM -> PopPeriwinkle
                        isPop -> Color(0xFF5A5866)
                        isCyber -> colors.accent
                        priority == TaskPriority.CRITICAL || priority == TaskPriority.HIGH -> colors.accent
                        priority == TaskPriority.MEDIUM -> colors.accent.copy(alpha = 0.24f)
                        else -> colors.surfaceHigh
                    }
                    val targetFg = when {
                        !isSelected -> colors.textSecondary
                        isPop && priority == TaskPriority.LOW -> Color(0xFFF2F0EA)
                        isPop -> OnAccentCharcoal
                        isCyber -> OnAccentCharcoal
                        priority == TaskPriority.CRITICAL || priority == TaskPriority.HIGH -> OnAccentCharcoal
                        else -> colors.textPrimary
                    }
                    val bg by animateColorAsState(targetBg, tween(160), label = "prioBg")
                    val fg by animateColorAsState(targetFg, tween(140), label = "prioFg")
                    val segShape = when {
                        isCyber -> CutCornerShape(topEnd = 6.dp, bottomStart = 6.dp)
                        isPop -> RoundedCornerShape(10.dp)
                        else -> RoundedCornerShape(9.dp)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .clip(segShape)
                            .background(bg)
                            .then(
                                if (isSelected && isPop) Modifier.border(1.5.dp, OnAccentCharcoal, segShape)
                                else Modifier
                            )
                            .semantics { this.selected = isSelected }
                            .clickable(role = Role.RadioButton) { onSelect(priority) }
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            PrioritySignalIcon(
                                priority = priority,
                                tint = fg
                            )
                            Text(
                                text = if (isCyber) priority.cyberCode else priority.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = if (isCyber) JetBrainsMono else MaterialTheme.typography.labelSmall.fontFamily,
                                    fontSize = 11.5.sp,
                                    letterSpacing = 0.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = fg,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (showConsequenceHint) {
            AnimatedContent(
                targetState = selected,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                label = "prioHint"
            ) { tier ->
                Text(
                    text = tier.consequenceHint,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                    color = if (tier == TaskPriority.CRITICAL) colors.accent else colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

