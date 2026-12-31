package com.morningos.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.OnAccentCharcoal
import com.morningos.app.ui.theme.PopButterYellow
import com.morningos.app.ui.theme.PopCoralPink
import com.morningos.app.ui.theme.PopMint
import com.morningos.app.ui.theme.PopPeriwinkle
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Reusable Material 3 Expressive completion checkbox with ZERO layout shift:
 * - Unchecked: clean 1.5dp circular outline (press scales to 0.90f).
 * - Checked: morphs into scalloped Cookie9Sided (Editorial), chamfered diamond-square (Cyber),
 *   or bordered bouncy pill (Pop) filled with active Accent (Editorial/Cyber) or Mint (Pop) & #141311 ink.
 * - Progressive checkmark stroke draw via PathMeasure (0f -> 1f over 200ms).
 * - Subtle expanding ring (12dp -> 26dp) + 8-dot micro spark burst ONLY on explicit user
 *   unchecked -> checked transition (never replays on initial screen load or scroll).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveCheckButton(
    checked: Boolean,
    modifier: Modifier = Modifier,
    visualSize: Dp = 22.dp,
    touchSize: Dp = 48.dp,
    accentColor: Color = if (MorningTheme.isPop) PopMint else MorningTheme.colors.accent,
    interactive: Boolean = true,
    onToggle: () -> Unit = {}
) {
    val isCyber = MorningTheme.isCyber
    val isPop = MorningTheme.isPop
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    // Explicit user-toggle counter so bursts & spring pops NEVER replay on initial list load or scroll
    var burstToken by remember { mutableIntStateOf(0) }
    val reducedMotion = rememberReducedMotion()
    val popScale = remember { Animatable(1f) }
    val bonusTwist = remember { Animatable(0f) }
    val checkDraw = remember { Animatable(if (checked) 1f else 0f) }
    val ringProgress = remember { Animatable(0f) }
    val sparkProgress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(checked) {
        if (reducedMotion) {
            checkDraw.snapTo(if (checked) 1f else 0f)
        } else if (checked) {
            checkDraw.animateTo(1f, tween(durationMillis = if (isCyber) 220 else 420, easing = FastOutSlowInEasing))
        } else {
            checkDraw.animateTo(0f, tween(durationMillis = 160, easing = FastOutSlowInEasing))
        }
    }

    LaunchedEffect(burstToken) {
        if (burstToken > 0 && !reducedMotion) {
            launch {
                popScale.snapTo(0.84f)
                popScale.animateTo(
                    targetValue = if (isPop) 1.20f else if (isCyber) 1.08f else 1.14f,
                    animationSpec = if (isCyber) {
                        tween(durationMillis = 110, easing = FastOutSlowInEasing)
                    } else {
                        spring(dampingRatio = if (isPop) Spring.DampingRatioLowBouncy else Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
                    }
                )
                popScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
                )
            }
            if (burstToken % 3 == 0) {
                launch {
                    bonusTwist.snapTo(0f)
                    bonusTwist.animateTo(if (isCyber) -6f else -11f, tween(90, easing = FastOutSlowInEasing))
                    bonusTwist.animateTo(if (isCyber) 4f else 9f, tween(110, easing = FastOutSlowInEasing))
                    bonusTwist.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow))
                }
            }
            launch {
                ringProgress.snapTo(0f)
                ringProgress.animateTo(1f, tween(durationMillis = if (isCyber) 260 else 480, easing = FastOutSlowInEasing))
            }
            launch {
                sparkProgress.snapTo(0f)
                sparkProgress.animateTo(1f, tween(durationMillis = if (isCyber) 280 else 520, easing = FastOutSlowInEasing))
            }
        }
    }

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = Spring.StiffnessHigh),
        label = "checkPress"
    )
    val bgColor by animateColorAsState(
        targetValue = if (checked) accentColor else Color.Transparent,
        animationSpec = tween(280),
        label = "checkFill"
    )
    val strokeColor by animateColorAsState(
        targetValue = if (checked) {
            if (isPop) Color(0xFF141311) else accentColor
        } else {
            MorningTheme.colors.textMuted.copy(alpha = 0.72f)
        },
        animationSpec = tween(280),
        label = "checkBorder"
    )

    val checkedShape = when {
        isCyber -> CutCornerShape(4.dp)
        isPop -> RoundedCornerShape(8.dp)
        else -> MaterialShapes.Cookie9Sided.toShape()
    }
    val activeShape = if (checked) checkedShape else CircleShape
    val popSparkColors = remember { listOf(PopButterYellow, PopMint, PopCoralPink, PopPeriwinkle) }
    val checkPathMeasure = remember { PathMeasure() }
    val drawnPath = remember { Path() }
    val fullTickPath = remember { Path() }

    val boxMod = modifier
        .size(touchSize)
        .then(
            if (interactive) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null
                ) {
                    if (!checked) {
                        burstToken++
                    } else {
                        scope.launch {
                            popScale.snapTo(0.92f)
                            popScale.animateTo(1f, spring(stiffness = Spring.StiffnessMedium))
                        }
                    }
                    onToggle()
                }
            } else Modifier
        )
        .drawWithContent {
            drawContent()
            // Unclipped subtle ring & 8-spark radial burst strictly on user unchecked -> checked transition
            val rp = ringProgress.value
            val sp = sparkProgress.value
            val cx = size.width / 2f
            val cy = size.height / 2f
            if (burstToken > 0 && rp in 0.001f..0.999f) {
                val radius = (12.dp.toPx() + (14.dp.toPx() * rp))
                drawCircle(
                    color = accentColor.copy(alpha = 0.65f * (1f - rp)),
                    radius = radius,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }
            if (burstToken > 0 && sp in 0.001f..0.999f) {
                val count = 8
                val alpha = 1f - sp
                for (i in 0 until count) {
                    val angle = (i * (360f / count) + 22.5f) * (PI / 180.0)
                    val isLong = i % 2 == 0
                    val innerR = 11.dp.toPx() + sp * (if (isLong) 7.dp.toPx() else 4.dp.toPx())
                    val outerR = innerR + (if (isLong) 4.5.dp.toPx() else 2.5.dp.toPx()) * (1f - sp * 0.45f)
                    val sparkColor = if (isPop) popSparkColors[i % popSparkColors.size] else accentColor
                    drawLine(
                        color = sparkColor.copy(alpha = alpha * 0.9f),
                        start = Offset(cx + cos(angle).toFloat() * innerR, cy + sin(angle).toFloat() * innerR),
                        end = Offset(cx + cos(angle).toFloat() * outerR, cy + sin(angle).toFloat() * outerR),
                        strokeWidth = (if (isLong) 2.dp.toPx() else 1.5.dp.toPx()),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

    Box(modifier = boxMod, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(visualSize)
                .graphicsLayer {
                    val s = popScale.value * pressScale
                    scaleX = s
                    scaleY = s
                    rotationZ = bonusTwist.value
                }
                .clip(activeShape)
                .background(bgColor)
                .border(
                    width = if (isPop && checked) 1.5.dp else 1.5.dp,
                    color = strokeColor,
                    shape = activeShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checkDraw.value > 0.01f) {
                Canvas(modifier = Modifier.size(visualSize * 0.58f)) {
                    val w = size.width
                    val h = size.height
                    fullTickPath.reset()
                    fullTickPath.moveTo(w * 0.14f, h * 0.52f)
                    fullTickPath.lineTo(w * 0.42f, h * 0.80f)
                    fullTickPath.lineTo(w * 0.88f, h * 0.24f)

                    checkPathMeasure.setPath(fullTickPath, forceClosed = false)
                    drawnPath.reset()
                    checkPathMeasure.getSegment(
                        startDistance = 0f,
                        stopDistance = checkPathMeasure.length * checkDraw.value,
                        destination = drawnPath,
                        startWithMoveTo = true
                    )
                    drawPath(
                        path = drawnPath,
                        color = OnAccentCharcoal,
                        style = Stroke(
                            width = 2.1.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
            }
        }
    }
}

/**
 * Title text with a smooth left-to-right animated strikethrough sweep (220ms) and gentle color dim.
 */
@Composable
fun AnimatedStrikeText(
    text: String,
    struck: Boolean,
    style: TextStyle,
    activeColor: Color = MorningTheme.colors.textPrimary,
    mutedColor: Color = MorningTheme.colors.textMuted,
    maxLines: Int = 3,
    modifier: Modifier = Modifier
) {
    val strikeProgress by animateFloatAsState(
        targetValue = if (struck) 1f else 0f,
        animationSpec = if (struck) {
            tween(durationMillis = 560, delayMillis = 60, easing = FastOutSlowInEasing)
        } else {
            tween(durationMillis = 220, easing = FastOutSlowInEasing)
        },
        label = "strikeSweep"
    )
    val textColor by animateColorAsState(
        targetValue = if (struck) mutedColor else activeColor,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "strikeColor"
    )
    var layoutResult: TextLayoutResult? = remember(text) { null }
    val resolvedStyle = if (style.lineHeight == androidx.compose.ui.unit.TextUnit.Unspecified && style.fontSize != androidx.compose.ui.unit.TextUnit.Unspecified) {
        style.copy(lineHeight = style.fontSize * 1.3f)
    } else style

    Text(
        text = text,
        style = resolvedStyle,
        color = textColor,
        softWrap = true,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { layoutResult = it },
        modifier = modifier.drawWithContent {
            drawContent()
            if (strikeProgress > 0.01f) {
                val res = layoutResult
                val lineCount = res?.lineCount ?: 1
                if (res != null && lineCount > 0) {
                    val strokePx = 1.3.dp.toPx()
                    for (line in 0 until lineCount) {
                        val y = (res.getLineTop(line) + res.getLineBottom(line)) / 2f
                        val lineWidth = res.getLineRight(line)
                        drawLine(
                            color = mutedColor.copy(alpha = 0.85f),
                            start = Offset(0f, y),
                            end = Offset(lineWidth * strikeProgress, y),
                            strokeWidth = strokePx,
                            cap = StrokeCap.Round
                        )
                    }
                } else {
                    val y = size.height / 2f
                    drawLine(
                        color = mutedColor.copy(alpha = 0.85f),
                        start = Offset(0f, y),
                        end = Offset(size.width * strikeProgress, y),
                        strokeWidth = 1.3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    )
}
