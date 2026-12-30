package com.morningos.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.material3.toShape
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.morningos.app.ui.theme.MorningSpacing
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.OnAccentCharcoal
import com.morningos.app.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * Editorial tonal card.
 * Uses Material 3 tonal surface separation in Light and Dark modes (NO default border clutter!).
 * Applies a subtle 1dp hairline border primarily in AMOLED mode or when explicitly highlighted.
 */
@Composable
fun EditorialCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MorningTheme.colors.elevated,
    borderColor: Color? = null,
    popLipTint: Color? = null,
    cornerRadius: Dp = 18.dp,
    contentPadding: Dp = 14.dp,
    verticalPadding: Dp? = null,
    isHero: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isCyber = MorningTheme.isCyber
    val isPop = MorningTheme.isPop
    val isEditorial = !isCyber && !isPop
    val isDark = MorningTheme.colors.isDark
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val resolvedRadius = when {
        isPop -> 20.dp
        else -> cornerRadius
    }
    val shape = when {
        isPop -> MorningTheme.shapes.secondaryCard
        isCyber && isHero -> MorningTheme.shapes.heroCard
        isCyber -> MorningTheme.shapes.secondaryCard
        else -> RoundedCornerShape(resolvedRadius)
    }

    val isPopFilledColor = isPop &&
        containerColor != MorningTheme.colors.elevated &&
        containerColor != MorningTheme.colors.surface &&
        containerColor != Color.White &&
        containerColor.alpha >= 0.85f &&
        (0.299f * containerColor.red + 0.587f * containerColor.green + 0.114f * containerColor.blue) > 0.48f
    val isEditorialNeutralDark = isEditorial && isDark && containerColor == MorningTheme.colors.elevated
    val isPopNeutralDark = isPop && isDark && containerColor == MorningTheme.colors.elevated
    val resolvedContainerColor = when {
        isEditorialNeutralDark -> containerColor.copy(alpha = 0.94f)
        isPopNeutralDark -> containerColor.copy(alpha = 0.94f)
        else -> containerColor
    }
    val resolvedContentColor = if (isPopFilledColor) OnAccentCharcoal else MorningTheme.colors.textPrimary
    val effectiveBorder: BorderStroke? = when {
        isPopFilledColor -> BorderStroke(1.5.dp, borderColor ?: Color(0xFF141311))
        isPop && !isDark -> BorderStroke(1.5.dp, borderColor ?: Color(0xFF141311))
        isPop -> BorderStroke(1.5.dp, borderColor ?: popLipTint?.copy(alpha = 0.42f) ?: Color(0xFF38363F))
        borderColor != null -> BorderStroke(1.dp, borderColor)
        isCyber && isHero -> BorderStroke(1.dp, MorningTheme.colors.accent.copy(alpha = 0.28f))
        isCyber -> BorderStroke(1.dp, MorningTheme.colors.border)
        isEditorial && isHero -> BorderStroke(1.dp, MorningTheme.colors.accent.copy(alpha = 0.28f))
        isEditorial && isDark -> BorderStroke(
            1.dp,
            androidx.compose.ui.graphics.lerp(Color(0xFF2E2C28), MorningTheme.colors.accent, 0.12f)
        )
        isEditorial -> BorderStroke(1.dp, Color(0xFFE3DFD6))
        else -> null
    }

    val popLipColor = when {
        isPopFilledColor && !isDark -> Color(0xFF141311)
        isPopFilledColor -> androidx.compose.ui.graphics.lerp(containerColor, Color(0xFF141311), 0.55f)
        !isDark -> Color(0xFF141311)
        popLipTint != null -> androidx.compose.ui.graphics.lerp(Color(0xFF2B2933), popLipTint, 0.35f)
        else -> Color(0xFF2B2933)
    }
    val editorialRimColor = when {
        isHero && isDark -> androidx.compose.ui.graphics.lerp(Color(0xFF24221F), MorningTheme.colors.accent, 0.20f)
        isHero -> androidx.compose.ui.graphics.lerp(Color(0xFFDDD8CE), MorningTheme.colors.accent, 0.22f)
        isDark -> Color(0xFF24221F)
        else -> Color(0xFFDDD8CE)
    }

    val pressOffsetY by animateDpAsState(
        targetValue = if (onClick != null && isPressed && isPop) 2.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "cardPressY"
    )
    val popLipY by animateDpAsState(
        targetValue = if (onClick != null && isPressed && isPop) 1.dp else 4.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "cardLipY"
    )

    val cardMod = modifier
        .fillMaxWidth()
        .offset(y = pressOffsetY)
        .popKeycapLip(
            enabled = isPop,
            cornerRadius = 20.dp,
            offsetX = 1.5.dp,
            offsetY = popLipY,
            lipColor = popLipColor
        )
        .editorialBottomRim(
            enabled = isEditorial,
            cornerRadius = resolvedRadius,
            rimDepth = 2.5.dp,
            rimColor = editorialRimColor
        )
        .cyberReticles(
            enabled = isCyber && isHero,
            color = borderColor ?: MorningTheme.colors.accent
        )

    val verticalPad = verticalPadding ?: when {
        contentPadding == 0.dp -> 0.dp
        contentPadding == 14.dp -> MorningSpacing.cardPaddingV
        else -> (contentPadding - 2.dp).coerceAtLeast(10.dp)
    }
    val horizontalPad = if (contentPadding == 14.dp) MorningSpacing.cardPaddingH else contentPadding

    if (onClick != null) {
        Surface(
            modifier = cardMod,
            onClick = onClick,
            interactionSource = interactionSource,
            shape = shape,
            color = resolvedContainerColor,
            contentColor = resolvedContentColor,
            border = effectiveBorder,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Column(modifier = Modifier.padding(horizontal = horizontalPad, vertical = verticalPad), content = content)
        }
    } else {
        Surface(
            modifier = cardMod,
            shape = shape,
            color = resolvedContainerColor,
            contentColor = resolvedContentColor,
            border = effectiveBorder,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Column(modifier = Modifier.padding(horizontal = horizontalPad, vertical = verticalPad), content = content)
        }
    }
}

/**
 * Crisp ease-out entrance for dashboard and narrative cards.
 */
@Composable
fun EntranceFadeSlide(
    delayMillis: Int = 0,
    content: @Composable () -> Unit
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (delayMillis > 0) delay(delayMillis.toLong())
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260, easing = FastOutSlowInEasing)) +
            slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 10 }
    ) {
        content()
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = com.morningos.app.ui.theme.styledEyebrow(title),
            style = MaterialTheme.typography.labelMedium,
            color = MorningTheme.colors.textSecondary
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MorningTheme.colors.accent,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun HairlineDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.fillMaxWidth(),
        thickness = 1.dp,
        color = MorningTheme.colors.divider
    )
}

/**
 * Clean, understated straight horizontal hairline divider across all styles and themes.
 * Keeps optional styleOverride param for source compatibility.
 */
@Composable
fun ExpressiveDivider(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") styleOverride: com.morningos.app.ui.theme.DividerStyle? = null
) {
    val isDark = MorningTheme.colors.isDark
    val isPop = MorningTheme.isPop
    val thickness = if (isPop || !isDark) 1.dp else 0.75.dp
    val color = when {
        isPop && isDark -> Color(0xFF2A292E)
        isDark -> Color.White.copy(alpha = 0.08f)
        else -> Color.Black.copy(alpha = 0.09f)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(thickness)
            .background(color)
    )
}

/**
 * Accessible 48dp minimum touch target check circle with crisp grounded spring fill.
 * Always uses OnAccentCharcoal (#141311) when drawn on pastel accent/success fills.
 */
@Composable
fun MinimalCheckCircle(
    checked: Boolean,
    accentColor: Color = MorningTheme.colors.olive,
    size: Dp = 22.dp,
    touchSize: Dp = 48.dp,
    onToggle: () -> Unit,
) {
    ExpressiveCheckButton(
        checked = checked,
        visualSize = size,
        touchSize = touchSize,
        accentColor = accentColor,
        interactive = true,
        onToggle = onToggle
    )
}

/**
 * Compact non-48dp visual wrapper for dense inline rows where the whole row handles tapping.
 */
@Composable
fun InlineCheckIndicator(
    checked: Boolean,
    accentColor: Color = MorningTheme.colors.olive,
    size: Dp = 22.dp
) {
    val bgColor by animateColorAsState(
        targetValue = if (checked) accentColor else Color.Transparent,
        animationSpec = tween(180),
        label = "inlineCheckBg"
    )
    val strokeColor by animateColorAsState(
        targetValue = if (checked) accentColor else MorningTheme.colors.textMuted.copy(alpha = 0.7f),
        animationSpec = tween(180),
        label = "inlineCheckStroke"
    )
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.75.dp, strokeColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(visible = checked, enter = fadeIn(tween(120)), exit = fadeOut(tween(100))) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = "Completed",
                tint = OnAccentCharcoal,
                modifier = Modifier.size(size * 0.64f)
            )
        }
    }
}

/**
 * Material 3 Expressive connected segmented control with crisp active pill morphing.
 * Active segment uses dark charcoal (#141311) text on muted pastel accent fill.
 */
@Composable
fun ConnectedSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    modifier: Modifier = Modifier,
    activeColor: Color = MorningTheme.colors.accent,
    activeColors: List<Color>? = null,
    activeContentColor: Color = OnAccentCharcoal,
    onSelect: (Int) -> Unit
) {
    val isCyber = MorningTheme.isCyber
    val isPop = MorningTheme.isPop
    val containerRadius = if (isCyber) 6.dp else 22.dp
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(containerRadius))
            .background(MorningTheme.colors.surface)
            .then(
                when {
                    isPop -> Modifier.border(
                        1.5.dp,
                        if (MorningTheme.colors.isDark) Color(0xFF38363F) else OnAccentCharcoal,
                        RoundedCornerShape(containerRadius)
                    )
                    isCyber || MorningTheme.colors.isAmoled -> Modifier.border(
                        1.dp,
                        MorningTheme.colors.border,
                        RoundedCornerShape(containerRadius)
                    )
                    else -> Modifier
                }
            )
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        options.forEachIndexed { idx, label ->
            val isSelected = idx == selectedIndex
            val isFirst = idx == 0
            val isLast = idx == options.lastIndex
            val slotActiveColor = activeColors?.getOrNull(idx) ?: activeColor
            val bg by animateColorAsState(
                if (isSelected) slotActiveColor else Color.Transparent,
                animationSpec = tween(if (isCyber) 120 else 160),
                label = "segBg"
            )
            val fg by animateColorAsState(
                if (isSelected) activeContentColor else MorningTheme.colors.textSecondary,
                animationSpec = tween(if (isCyber) 120 else 160),
                label = "segFg"
            )
            val startCorner by animateDpAsState(
                targetValue = when {
                    isCyber -> 4.dp
                    isSelected -> 20.dp
                    isFirst -> 18.dp
                    else -> 6.dp
                },
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "segStartCorner"
            )
            val endCorner by animateDpAsState(
                targetValue = when {
                    isCyber -> 4.dp
                    isSelected -> 20.dp
                    isLast -> 18.dp
                    else -> 6.dp
                },
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                label = "segEndCorner"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clip(
                        RoundedCornerShape(
                            topStart = startCorner,
                            bottomStart = startCorner,
                            topEnd = endCorner,
                            bottomEnd = endCorner
                        )
                    )
                    .background(bg)
                    .clickable { onSelect(idx) }
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = androidx.compose.ui.unit.TextUnit(12.5f, androidx.compose.ui.unit.TextUnitType.Sp)
                    ),
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = fg,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Primary action button that subtly morphs from pill (24dp) to softer rectangle (12dp) on press.
 */
@Composable
fun MorphingActionButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MorningTheme.colors.accent,
    contentColor: Color = OnAccentCharcoal,
    leadingIcon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val isCyber = MorningTheme.isCyber
    val isPop = MorningTheme.isPop
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val corner by animateDpAsState(
        targetValue = if (pressed) 12.dp else 24.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
        label = "btnMorph"
    )
    val shape = when {
        isPop -> MorningTheme.shapes.primaryButton
        isCyber -> MorningTheme.shapes.primaryButton
        else -> RoundedCornerShape(corner)
    }
    val isAccentFill = containerColor == MorningTheme.colors.accent && enabled
    val isFilledPop = isPop && enabled && containerColor != MorningTheme.colors.surface && containerColor != MorningTheme.colors.elevated
    val popLipColor = when {
        isFilledPop && !MorningTheme.colors.isDark -> Color(0xFF141311)
        isFilledPop -> androidx.compose.ui.graphics.lerp(containerColor, Color(0xFF141311), 0.55f)
        !MorningTheme.colors.isDark -> Color(0xFF141311)
        else -> Color(0xFF2B2933)
    }
    val btnPressY by animateDpAsState(
        targetValue = if (pressed && isPop && enabled) 2.dp else 0.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "btnPressY"
    )
    val btnLipY by animateDpAsState(
        targetValue = if (pressed && isPop && enabled) 1.dp else 3.dp,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "btnLipY"
    )
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .offset(y = btnPressY)
            .popKeycapLip(
                enabled = isPop && enabled,
                cornerRadius = 16.dp,
                offsetX = 1.dp,
                offsetY = btnLipY,
                lipColor = popLipColor
            )
            .cyberAmbientGlow(
                enabled = isCyber && isAccentFill,
                color = containerColor,
                alpha = 0.13f,
                radiusMultiplier = 0.7f
            ),
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        color = if (enabled) containerColor else MorningTheme.colors.surfaceHigh,
        contentColor = if (enabled) contentColor else MorningTheme.colors.textMuted,
        border = when {
            isFilledPop -> BorderStroke(1.5.dp, Color(0xFF141311))
            isPop -> BorderStroke(1.5.dp, MorningTheme.colors.border)
            isCyber && !isAccentFill -> BorderStroke(1.dp, MorningTheme.colors.border)
            else -> null
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = if (isCyber) text.uppercase() else text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EditorialChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    selectedColor: Color = MorningTheme.colors.accent,
    selectedTextColor: Color = OnAccentCharcoal,
    onClick: () -> Unit,
) {
    val isCyber = MorningTheme.isCyber
    val bg by animateColorAsState(
        if (selected) selectedColor else MorningTheme.colors.surface,
        animationSpec = tween(160),
        label = "chipBg"
    )
    val fg by animateColorAsState(
        if (selected) selectedTextColor else MorningTheme.colors.textSecondary,
        animationSpec = tween(160),
        label = "chipFg"
    )
    val chipShape = if (isCyber) MorningTheme.shapes.chip else RoundedCornerShape(12.dp)
    Surface(
        modifier = modifier.heightIn(min = 36.dp),
        onClick = onClick,
        shape = chipShape,
        color = bg,
        border = when {
            isCyber && selected -> BorderStroke(1.dp, selectedColor)
            isCyber -> BorderStroke(1.dp, MorningTheme.colors.border)
            MorningTheme.colors.isAmoled && !selected -> BorderStroke(1.dp, MorningTheme.colors.border)
            else -> null
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = fg,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
fun AnimatedProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    color: Color = MorningTheme.colors.accent,
    trackColor: Color = MorningTheme.colors.track
) {
    if (MorningTheme.isCyber) {
        MicroBlockBar(
            progress = progress,
            color = color,
            trackColor = trackColor.copy(alpha = 0.65f),
            height = height.coerceAtLeast(4.dp),
            modifier = modifier
        )
        return
    }
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
        label = "barProgress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height))
            .background(trackColor)
    ) {
        if (animated > 0.004f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .height(height)
                    .clip(RoundedCornerShape(height))
                    .background(color)
            )
        }
    }
}

/**
 * Restrained Material 3 Expressive wavy linear progress indicator for active Deep Work sessions.
 */
@Composable
fun ExpressiveWavyLinearProgress(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = MorningTheme.colors.accent,
    trackColor: Color = MorningTheme.colors.track,
    active: Boolean = true
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(420, easing = FastOutSlowInEasing),
        label = "wavyProg"
    )
    val transition = rememberInfiniteTransition(label = "wavePhase")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phaseVal"
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val midY = size.height / 2f
        val strokePx = 4.dp.toPx()
        val endX = (size.width * animatedProgress).coerceAtLeast(0f)

        // Flat background track beyond progress
        drawLine(
            color = trackColor,
            start = Offset(endX, midY),
            end = Offset(size.width, midY),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )

        if (endX > 4f) {
            val path = Path()
            val amp = if (active) 3.dp.toPx() else 0f
            val wavelength = 28.dp.toPx()
            var x = 0f
            path.moveTo(0f, midY + amp * sin(phase))
            while (x <= endX) {
                val y = midY + amp * sin((x / wavelength) * (2f * PI).toFloat() - phase)
                path.lineTo(x, y)
                x += 3f
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 80.dp,
    strokeWidth: Dp = 9.dp,
    trackColor: Color = MorningTheme.colors.track,
    progressColor: Color = MorningTheme.colors.accent,
    breathing: Boolean = false,
    centerContent: @Composable () -> Unit = {}
) {
    if (MorningTheme.isCyber) {
        SegmentedTickRing(
            progress = progress,
            modifier = modifier,
            size = size,
            tickLength = (strokeWidth * 0.95f).coerceIn(6.dp, 11.dp),
            accentColor = progressColor,
            isRunning = breathing,
            showGlow = breathing,
            content = { centerContent() }
        )
        return
    }
    val effectiveStrokeWidth = if (MorningTheme.isPop) (strokeWidth + 4.dp).coerceAtMost(14.dp) else strokeWidth
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "progressRing"
    )
    val pulse = if (breathing) {
        val transition = rememberInfiniteTransition(label = "ringPulse")
        val p by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.022f,
            animationSpec = infiniteRepeatable(
                animation = tween(2200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ringPulseVal"
        )
        p
    } else 1f

    Box(
        modifier = modifier
            .size(size)
            .scale(pulse),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val px = effectiveStrokeWidth.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(px / 2f, px / 2f),
                size = Size(this.size.width - px, this.size.height - px),
                style = Stroke(width = px, cap = StrokeCap.Round)
            )
            if (animated > 0.005f) {
                drawArc(
                    color = progressColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = Offset(px / 2f, px / 2f),
                    size = Size(this.size.width - px, this.size.height - px),
                    style = Stroke(width = px, cap = StrokeCap.Round)
                )
            }
        }
        centerContent()
    }
}

@Composable
fun TypingDotsIndicator(
    color: Color = MorningTheme.colors.accent,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "typingDots")
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { idx ->
            val offsetY by transition.animateFloat(
                initialValue = 0f,
                targetValue = -5f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 480, delayMillis = idx * 140, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "dot$idx"
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .offset(y = offsetY.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.85f))
            )
        }
    }
}

@Composable
fun StatMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    accent: Color = MorningTheme.colors.textPrimary
) {
    Column(modifier = modifier) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MorningTheme.colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.tabular(),
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = MorningTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Interactive dual Focus vs Instagram bar chart with subtle Y-axis scale and tap-to-inspect daily tooltip.
 */
@Composable
fun DualComparisonBarChart(
    primaryValues: List<Float>,
    secondaryValues: List<Float>,
    labels: List<String>,
    primaryColor: Color = MorningTheme.colors.accent,
    secondaryColor: Color = MorningTheme.colors.danger,
    height: Dp = 140.dp,
    selectedIndex: Int = -1,
    onSelectIndex: (Int) -> Unit = {}
) {
    val trackColor = MorningTheme.colors.track
    val isPopBar = MorningTheme.isPop
    val isCyberBar = MorningTheme.isCyber
    val resolvedPrimary = if (isPopBar) com.morningos.app.ui.theme.PopMint else primaryColor
    val resolvedSecondary = if (isPopBar) com.morningos.app.ui.theme.PopCoralPink else secondaryColor
    val rawMax = maxOf(
        primaryValues.maxOrNull() ?: 0f,
        secondaryValues.maxOrNull() ?: 0f,
        30f
    )
    val maxVal = ((rawMax / 30f).toInt() + 1) * 30f
    val midVal = (maxVal / 2f).toInt()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            // Subtle Y-axis labels
            Column(
                modifier = Modifier
                    .width(34.dp)
                    .height(height),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("${maxVal.toInt()}m", style = MaterialTheme.typography.labelSmall.tabular(), color = MorningTheme.colors.textMuted)
                Text("${midVal}m", style = MaterialTheme.typography.labelSmall.tabular(), color = MorningTheme.colors.textMuted)
                Text("0", style = MaterialTheme.typography.labelSmall.tabular(), color = MorningTheme.colors.textMuted)
            }
            Spacer(Modifier.width(4.dp))
            Box(modifier = Modifier.weight(1f)) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height)
                ) {
                    val count = labels.size
                    if (count == 0) return@Canvas
                    val slot = size.width / count
                    val barW = (slot * 0.28f).coerceAtMost(14.dp.toPx())
                    val gap = 3.dp.toPx()

                    drawLine(trackColor.copy(alpha = 0.7f), Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
                    drawLine(trackColor.copy(alpha = 0.7f), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 1.dp.toPx())
                    drawLine(trackColor, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())

                    val barRadius = if (isCyberBar) 1.5.dp.toPx() else 4.dp.toPx()
                    for (i in 0 until count) {
                        val center = i * slot + slot / 2f
                        if (i == selectedIndex) {
                            drawRoundRect(
                                color = trackColor.copy(alpha = 0.35f),
                                topLeft = Offset(i * slot + 2.dp.toPx(), 0f),
                                size = Size(slot - 4.dp.toPx(), size.height),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                        val pVal = primaryValues.getOrElse(i) { 0f }
                        val sVal = secondaryValues.getOrElse(i) { 0f }
                        val pH = (pVal / maxVal).coerceIn(0f, 1f) * size.height
                        val sH = (sVal / maxVal).coerceIn(0f, 1f) * size.height

                        if (pH > 2f) {
                            drawRoundRect(
                                color = resolvedPrimary,
                                topLeft = Offset(center - barW - gap / 2f, size.height - pH),
                                size = Size(barW, pH),
                                cornerRadius = CornerRadius(barRadius, barRadius)
                            )
                            if (isPopBar) {
                                drawRoundRect(
                                    color = Color(0xFF141311),
                                    topLeft = Offset(center - barW - gap / 2f, size.height - pH),
                                    size = Size(barW, pH),
                                    cornerRadius = CornerRadius(barRadius, barRadius),
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                        } else {
                            drawRoundRect(
                                color = trackColor.copy(alpha = 0.85f),
                                topLeft = Offset(center - barW - gap / 2f, size.height - 2.dp.toPx()),
                                size = Size(barW, 2.dp.toPx()),
                                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                            )
                        }
                        if (sH > 2f) {
                            drawRoundRect(
                                color = resolvedSecondary,
                                topLeft = Offset(center + gap / 2f, size.height - sH),
                                size = Size(barW, sH),
                                cornerRadius = CornerRadius(barRadius, barRadius)
                            )
                            if (isPopBar) {
                                drawRoundRect(
                                    color = Color(0xFF141311),
                                    topLeft = Offset(center + gap / 2f, size.height - sH),
                                    size = Size(barW, sH),
                                    cornerRadius = CornerRadius(barRadius, barRadius),
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                        } else {
                            drawRoundRect(
                                color = trackColor.copy(alpha = 0.85f),
                                topLeft = Offset(center + gap / 2f, size.height - 2.dp.toPx()),
                                size = Size(barW, 2.dp.toPx()),
                                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                            )
                        }
                    }
                }
                // Transparent tap hit zones matching columns
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(height)
                ) {
                    labels.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(height)
                                .clickable { onSelectIndex(if (selectedIndex == idx) -1 else idx) }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 38.dp)
        ) {
            labels.forEachIndexed { idx, lbl ->
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Medium,
                    color = if (idx == selectedIndex) MorningTheme.colors.textPrimary else MorningTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelectIndex(if (selectedIndex == idx) -1 else idx) }
                        .padding(vertical = 2.dp),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun MoodTrendChart(
    points: List<Float>,
    labels: List<String>,
    modifier: Modifier = Modifier,
    lineColor: Color = MorningTheme.colors.accent,
    height: Dp = 110.dp
) {
    val gridColor = MorningTheme.colors.track
    val resolvedLineColor = if (MorningTheme.isPop) com.morningos.app.ui.theme.PopPeriwinkle else lineColor
    val nonZeroCount = points.count { it > 0f }
    val resolvedHeight = if (nonZeroCount <= 2) minOf(height, 88.dp) else height
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .height(resolvedHeight)
                    .padding(end = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text("5", style = MaterialTheme.typography.labelSmall.tabular(), color = MorningTheme.colors.textMuted)
                Text("3", style = MaterialTheme.typography.labelSmall.tabular(), color = MorningTheme.colors.textMuted)
                Text("1", style = MaterialTheme.typography.labelSmall.tabular(), color = MorningTheme.colors.textMuted)
            }
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(resolvedHeight)
            ) {
                val rows = 4
                for (r in 0..rows) {
                    val y = size.height * (r.toFloat() / rows)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }
                val validPoints = mutableListOf<Offset>()
                if (points.size == 1 && points[0] > 0f) {
                    val y = size.height - ((points[0] - 1f) / 4f) * (size.height - 16.dp.toPx()) - 8.dp.toPx()
                    validPoints.add(Offset(size.width / 2f, y))
                } else if (points.size >= 2) {
                    val step = size.width / (points.size - 1)
                    points.forEachIndexed { i, v ->
                        if (v > 0f) {
                            val x = i * step
                            val y = size.height - ((v - 1f) / 4f).coerceIn(0f, 1f) * (size.height - 16.dp.toPx()) - 8.dp.toPx()
                            validPoints.add(Offset(x, y))
                        }
                    }
                }
                if (validPoints.size == 1) {
                    val pt = validPoints[0]
                    drawLine(
                        color = resolvedLineColor.copy(alpha = 0.40f),
                        start = Offset(0f, pt.y),
                        end = Offset(size.width, pt.y),
                        strokeWidth = 1.4.dp.toPx(),
                        pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                    )
                    drawCircle(resolvedLineColor.copy(alpha = 0.22f), radius = 10.dp.toPx(), center = pt)
                    drawCircle(resolvedLineColor, radius = 4.5.dp.toPx(), center = pt)
                } else if (validPoints.size >= 2) {
                    val linePath = Path().apply {
                        moveTo(validPoints[0].x, validPoints[0].y)
                        for (i in 1 until validPoints.size) {
                            lineTo(validPoints[i].x, validPoints[i].y)
                        }
                    }
                    val areaPath = Path().apply {
                        addPath(linePath)
                        lineTo(validPoints.last().x, size.height)
                        lineTo(validPoints.first().x, size.height)
                        close()
                    }
                    drawPath(
                        path = areaPath,
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            0f to resolvedLineColor.copy(alpha = 0.24f),
                            1f to Color.Transparent
                        )
                    )
                    drawPath(
                        path = linePath,
                        color = resolvedLineColor,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                    validPoints.forEach { pt ->
                        drawCircle(resolvedLineColor, radius = 4.5.dp.toPx(), center = pt)
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            labels.forEach { lbl ->
                Text(
                    text = lbl,
                    style = MaterialTheme.typography.labelSmall,
                    color = MorningTheme.colors.textSecondary
                )
            }
        }
    }
}

/**
 * Enhanced 28-day heatmap supporting optional weekday headers, today's ring highlight,
 * and tap-to-inspect cell callback.
 */
@Composable
fun ConsistencyHeatmap(
    cells: List<Int>,
    columns: Int = 7,
    modifier: Modifier = Modifier,
    completedColor: Color = MorningTheme.colors.accent,
    restColor: Color = MorningTheme.colors.amber.copy(alpha = 0.5f),
    emptyColor: Color = MorningTheme.colors.surface,
    showWeekdayHeaders: Boolean = false,
    todayIndex: Int = -1,
    selectedIndex: Int = -1,
    onCellClick: ((Int) -> Unit)? = null
) {
    val rows = (cells.size + columns - 1) / columns
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (showWeekdayHeaders && columns == 7) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf("M", "T", "W", "T", "F", "S", "S").forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = MorningTheme.colors.textMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
        for (r in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (c in 0 until columns) {
                    val idx = r * columns + c
                    val state = cells.getOrNull(idx)
                    val color = when (state) {
                        2 -> completedColor
                        1 -> restColor
                        else -> emptyColor
                    }
                    val isToday = idx == todayIndex
                    val isSelected = idx == selectedIndex
                    val todayBorderColor = if (MorningTheme.isPop) com.morningos.app.ui.theme.PopButterYellow else MorningTheme.colors.accent
                    val borderStroke = when {
                        isSelected -> Modifier.border(2.dp, MorningTheme.colors.textPrimary, RoundedCornerShape(6.dp))
                        isToday -> Modifier.border(1.5.dp, todayBorderColor, RoundedCornerShape(6.dp))
                        state == 0 && MorningTheme.colors.isAmoled -> Modifier.border(0.75.dp, MorningTheme.colors.border, RoundedCornerShape(6.dp))
                        else -> Modifier
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (state == null) Color.Transparent else color)
                            .then(borderStroke)
                            .then(
                                if (state != null && onCellClick != null) {
                                    Modifier.clickable { onCellClick(idx) }
                                } else Modifier
                            )
                    )
                }
            }
        }
    }
}

@Composable
fun EditorialEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    EditorialCard(
        modifier = modifier,
        containerColor = MorningTheme.colors.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MorningTheme.colors.textPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MorningTheme.colors.textSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(12.dp))
                EditorialChip(
                    label = actionLabel,
                    selected = true,
                    selectedColor = MorningTheme.colors.accent,
                    selectedTextColor = OnAccentCharcoal,
                    onClick = onAction
                )
            }
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    val isCyber = MorningTheme.isCyber
    val shape = if (isCyber) MorningTheme.shapes.chip else RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor)
            .then(
                when {
                    MorningTheme.isPop -> Modifier.border(1.25.dp, MorningTheme.colors.border, shape)
                    isCyber -> Modifier.border(1.dp, contentColor.copy(alpha = 0.28f), shape)
                    else -> Modifier
                }
            )
            .padding(horizontal = 8.dp, vertical = 3.5.dp)
    ) {
        Text(
            text = if (isCyber) text.uppercase() else text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Tactile vertical digit-rolling timer display with tabular numerals (`tnum`) so
 * digits transition smoothly without horizontal jitter.
 */
@Composable
fun RollingTimerText(
    text: String,
    style: androidx.compose.ui.text.TextStyle,
    color: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        text.forEachIndexed { idx, ch ->
            androidx.compose.animation.AnimatedContent(
                targetState = ch,
                transitionSpec = {
                    if (ch.isDigit()) {
                        (androidx.compose.animation.slideInVertically(tween(180)) { -it / 2 } + fadeIn(tween(160))) togetherWith
                            (androidx.compose.animation.slideOutVertically(tween(160)) { it / 2 } + fadeOut(tween(120)))
                    } else {
                        fadeIn(tween(100)) togetherWith fadeOut(tween(100))
                    }
                },
                label = "digit_$idx"
            ) { digit ->
                Text(
                    text = digit.toString(),
                    style = style.copy(fontFeatureSettings = "tnum"),
                    color = color,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * M3 Expressive scalloped/cookie milestone badge (exclusively for celebrating
 * completed Daily Progress / First Win on Today and strong Weekly Intelligence).
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveMilestoneBadge(
    label: String,
    size: Dp = 76.dp,
    containerColor: Color = MorningTheme.colors.accent,
    contentColor: Color = OnAccentCharcoal,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(androidx.compose.material3.MaterialShapes.Cookie9Sided.toShape())
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(size * 0.28f)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = contentColor,
                maxLines = 1
            )
        }
    }
}
