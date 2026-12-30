package com.morningos.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.morningos.app.ui.theme.JetBrainsMono
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.OnAccentCharcoal
import com.morningos.app.ui.theme.tabular

/**
 * Lightweight dotted rule drawn inside Cyber chassis trays to separate rows cleanly.
 */
@Composable
fun CyberDottedDivider(
    modifier: Modifier = Modifier,
    color: Color = MorningTheme.colors.border.copy(alpha = 0.85f)
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
    ) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 0.9.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 4.dp.toPx()), 0f)
        )
    }
}

/**
 * Cyber machined hardware module card:
 * - Wider chamfered top header plate with module tag (`[01]`), tiny glowing status dot, uppercase mono title.
 * - Narrower recessed body bay directly underneath with hairline rails, bottom corner ticks, and optional footer strip.
 */
@Composable
fun CyberChassisSection(
    moduleTag: String,
    title: String,
    modifier: Modifier = Modifier,
    dotColor: Color = MorningTheme.colors.accent,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onHeaderClick: (() -> Unit)? = null,
    leadingBadge: (@Composable () -> Unit)? = null,
    footerText: String? = null,
    showTray: Boolean = true,
    trayContent: @Composable ColumnScope.() -> Unit
) {
    val isDark = MorningTheme.colors.isDark
    val isAmoled = MorningTheme.colors.isAmoled
    val accent = MorningTheme.colors.accent

    val plateShape = CutCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 2.dp, bottomEnd = 2.dp)
    val plateBg = when {
        isAmoled -> Color(0xFF101318)
        isDark -> Color(0xFF161A21)
        else -> Color(0xFFE6EAEE)
    }
    val plateBorder = if (isDark) accent.copy(alpha = 0.34f) else Color(0xFF14161A).copy(alpha = 0.24f)

    val bayBg = when {
        isAmoled -> Color(0xFF07090C)
        isDark -> Color(0xFF0E1116)
        else -> Color(0xFFF6F7F9)
    }
    val bayRail = if (isDark) Color.White.copy(alpha = 0.13f) else Color(0xFF14161A).copy(alpha = 0.16f)
    val tickTint = dotColor.copy(alpha = 0.55f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
    ) {
        // Wider chamfered header plate
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
                .heightIn(min = 38.dp)
                .clip(plateShape)
                .background(plateBg)
                .border(1.dp, plateBorder, plateShape)
                .drawBehind {
                    // Subtle accent top bevel highlight
                    val cut = 8.dp.toPx()
                    drawLine(
                        color = dotColor.copy(alpha = if (isDark) 0.65f else 0.75f),
                        start = Offset(cut, 1.dp.toPx()),
                        end = Offset(size.width - cut, 1.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
                .then(if (onHeaderClick != null) Modifier.clickable(onClick = onHeaderClick) else Modifier)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (leadingBadge != null) {
                    leadingBadge()
                } else {
                    // Tiny glowing status dot (lightweight radial halo, zero blur)
                    Box(
                        modifier = Modifier.size(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(dotColor.copy(alpha = 0.24f), CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(4.5.dp)
                                .background(dotColor, CircleShape)
                        )
                    }
                }
                Text(
                    text = "[$moduleTag]",
                    style = MaterialTheme.typography.labelSmall.tabular().copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = TextUnit(0.4f, TextUnitType.Sp)
                    ),
                    color = dotColor,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelMedium.tabular().copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = TextUnit(0.6f, TextUnitType.Sp)
                    ),
                    color = MorningTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            when {
                trailing != null -> trailing()
                actionLabel != null && onAction != null -> {
                    Text(
                        text = actionLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = TextUnit(0.35f, TextUnitType.Sp)
                        ),
                        color = accent,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier
                            .clip(CutCornerShape(3.dp))
                            .border(0.75.dp, accent.copy(alpha = 0.35f), CutCornerShape(3.dp))
                            .clickable(onClick = onAction)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Narrower recessed body bay directly underneath (zero vertical gap)
        AnimatedVisibility(
            visible = showTray,
            enter = expandVertically(
                animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
                expandFrom = Alignment.Top
            ) + fadeIn(tween(durationMillis = 320, delayMillis = 80)),
            exit = shrinkVertically(
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                shrinkTowards = Alignment.Top
            ) + fadeOut(tween(durationMillis = 260))
        ) {
            val bayShape = CutCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
                    .clip(bayShape)
                    .background(bayBg)
                    .drawBehind {
                        val w = size.width
                        val h = size.height
                        val cut = 6.dp.toPx()
                        val stroke = 1.dp.toPx()
                        val half = stroke / 2f
                        val path = Path().apply {
                            moveTo(half, 0f)
                            lineTo(half, h - cut)
                            lineTo(cut, h - half)
                            lineTo(w - cut, h - half)
                            lineTo(w - half, h - cut)
                            lineTo(w - half, 0f)
                        }
                        drawPath(path, color = bayRail, style = Stroke(width = stroke))
                        // Bottom corner ticks
                        val tick = 7.dp.toPx()
                        drawLine(tickTint, Offset(half, h - cut - tick), Offset(half, h - cut), strokeWidth = 1.5.dp.toPx())
                        drawLine(tickTint, Offset(w - half, h - cut - tick), Offset(w - half, h - cut), strokeWidth = 1.5.dp.toPx())
                        drawLine(tickTint, Offset(cut, h - half), Offset(cut + tick, h - half), strokeWidth = 1.5.dp.toPx())
                        drawLine(tickTint, Offset(w - cut - tick, h - half), Offset(w - cut, h - half), strokeWidth = 1.5.dp.toPx())
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                trayContent()
                if (footerText != null) {
                    Spacer(Modifier.height(6.dp))
                    CyberDottedDivider(color = bayRail.copy(alpha = 0.7f))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = footerText.uppercase(),
                        style = MaterialTheme.typography.labelSmall.tabular().copy(
                            fontFamily = JetBrainsMono,
                            fontSize = TextUnit(8.5f, TextUnitType.Sp),
                            letterSpacing = TextUnit(0.5f, TextUnitType.Sp)
                        ),
                        color = MorningTheme.colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }
        }
    }
}

/**
 * Pop Neo-Brutalist pastel file-folder card:
 * - Wider overhanging colored header tab with #141311 dark ink, 1.5dp dark border, and 3dp solid offset lip.
 * - Narrower dark 3D tray tucked squarely inside the flat underside of the lid (12dp symmetric inset)
 *   so vertical borders never pinch or leave corner slivers peeking out.
 */
@Composable
fun PopFolderSection(
    tabColor: Color,
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onHeaderClick: (() -> Unit)? = null,
    leadingBadge: (@Composable () -> Unit)? = null,
    showTray: Boolean = true,
    trayContent: @Composable ColumnScope.() -> Unit
) {
    val isDark = MorningTheme.colors.isDark
    val isAmoled = MorningTheme.colors.isAmoled
    val ink = OnAccentCharcoal
    val tabShape = RoundedCornerShape(14.dp)
    val tabLipColor = if (isDark) lerp(tabColor, ink, 0.56f) else ink

    val trayBg = when {
        isAmoled -> Color(0xFF121216)
        isDark -> Color(0xFF15151B)
        else -> Color.White
    }
    val trayBorderColor = if (isDark) tabColor.copy(alpha = 0.85f) else ink
    val trayLipColor = if (isDark) lerp(tabColor, ink, 0.60f) else ink

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp)
            .animateContentSize()
    ) {
        // Wider overhanging colored folder tab (zIndex 1f over tray seam)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(1f)
                .heightIn(min = 40.dp)
                .drawBehind {
                    val r = 14.dp.toPx()
                    drawRoundRect(
                        color = tabLipColor,
                        topLeft = Offset(1.5.dp.toPx(), 3.dp.toPx()),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(r, r)
                    )
                }
                .clip(tabShape)
                .background(tabColor)
                .border(1.5.dp, ink, tabShape)
                .then(if (onHeaderClick != null) Modifier.clickable(onClick = onHeaderClick) else Modifier)
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (leadingBadge != null) {
                    leadingBadge()
                } else if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = ink,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            when {
                trailing != null -> trailing()
                actionLabel != null && onAction != null -> {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(9.dp))
                            .background(ink)
                            .clickable(onClick = onAction)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFFF7F5F0),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Symmetrical inset dark 3D tray rising cleanly underneath the flat center of the lid
        AnimatedVisibility(
            visible = showTray,
            enter = expandVertically(
                animationSpec = tween(durationMillis = 460, easing = FastOutSlowInEasing),
                expandFrom = Alignment.Top
            ) + fadeIn(tween(durationMillis = 320, delayMillis = 80)),
            exit = shrinkVertically(
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                shrinkTowards = Alignment.Top
            ) + fadeOut(tween(durationMillis = 260))
        ) {
            val trayRadius = 16.dp
            val trayShape = RoundedCornerShape(bottomStart = trayRadius, bottomEnd = trayRadius)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .drawBehind {
                        val r = trayRadius.toPx()
                        val ox = 1.5.dp.toPx()
                        val oy = 3.dp.toPx()
                        val p = Path().apply {
                            moveTo(ox, 0f)
                            lineTo(ox, size.height - r + oy)
                            quadraticTo(ox, size.height + oy, r + ox, size.height + oy)
                            lineTo(size.width - r + ox, size.height + oy)
                            quadraticTo(size.width + ox, size.height + oy, size.width + ox, size.height - r + oy)
                            lineTo(size.width + ox, 0f)
                            close()
                        }
                        drawPath(p, color = trayLipColor)
                    }
                    .clip(trayShape)
                    .background(trayBg)
                    .drawBehind {
                        val stroke = 1.5.dp.toPx()
                        val half = stroke / 2f
                        val r = trayRadius.toPx()
                        val w = size.width
                        val h = size.height
                        val borderPath = Path().apply {
                            moveTo(half, 0f)
                            lineTo(half, h - r)
                            quadraticTo(half, h - half, r, h - half)
                            lineTo(w - r, h - half)
                            quadraticTo(w - half, h - half, w - half, h - r)
                            lineTo(w - half, 0f)
                        }
                        drawPath(borderPath, color = trayBorderColor, style = Stroke(width = stroke))
                    }
                    .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 10.dp),
                content = trayContent
            )
        }
    }
}

/**
 * Framed empty-state card guaranteed to keep its proper Editorial / Cyber / Pop shell
 * instead of collapsing to a flat unbordered strip.
 */
@Composable
fun ThemedEmptySlotCard(
    label: String,
    actionLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    popAccentColor: Color = com.morningos.app.ui.theme.PopButterYellow,
    subtitle: String? = null
) {
    val isCyber = MorningTheme.isCyber
    val isPop = MorningTheme.isPop
    val isDark = MorningTheme.colors.isDark
    val accent = MorningTheme.colors.accent

    when {
        isPop -> {
            val shape = RoundedCornerShape(18.dp)
            val lipColor = if (isDark) lerp(popAccentColor, OnAccentCharcoal, 0.58f) else OnAccentCharcoal
            val borderColor = if (isDark) Color(0xFF38363F) else OnAccentCharcoal
            val bg = if (isDark) MorningTheme.colors.elevated else Color.White
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(bottom = 3.dp)
                    .drawBehind {
                        drawRoundRect(
                            color = lipColor,
                            topLeft = Offset(1.5.dp.toPx(), 3.dp.toPx()),
                            size = size,
                            cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx())
                        )
                    }
                    .clip(shape)
                    .background(bg)
                    .border(1.5.dp, borderColor, shape)
                    .clickable(onClick = onClick)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            drawRoundRect(
                                color = popAccentColor.copy(alpha = if (isDark) 0.45f else 0.7f),
                                size = size,
                                cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                                style = Stroke(
                                    width = 1.25.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f)
                                )
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MorningTheme.colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MorningTheme.colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(popAccentColor)
                            .border(1.25.dp, OnAccentCharcoal, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = actionLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = OnAccentCharcoal,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        isCyber -> {
            val shape = CutCornerShape(6.dp)
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(shape)
                    .background(if (MorningTheme.colors.isAmoled) Color(0xFF0A0C10) else Color(0xFF11151B))
                    .border(1.dp, MorningTheme.colors.border, shape)
                    .cyberReticles(enabled = true, color = accent, tickLength = 5.dp, inset = 4.dp)
                    .clickable(onClick = onClick)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "[EMPTY] ${label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall.tabular().copy(fontFamily = JetBrainsMono),
                        color = MorningTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                            color = MorningTheme.colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = actionLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = accent,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .border(0.75.dp, accent.copy(alpha = 0.4f), CutCornerShape(3.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        else -> {
            val shape = RoundedCornerShape(14.dp)
            Row(
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .clip(shape)
                    .background(MorningTheme.colors.surface.copy(alpha = 0.72f))
                    .border(
                        0.85.dp,
                        if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.09f),
                        shape
                    )
                    .clickable(onClick = onClick)
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MorningTheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MorningTheme.colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
