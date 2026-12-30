package com.morningos.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.morningos.app.ui.theme.MorningTheme
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Lightweight static dot-matrix texture drawn on the empty canvas behind Cyber screens.
 * 18dp spacing, 1dp radius dots, 3.5% white opacity in Dark/AMOLED, 4% dark ink in Light.
 * Zero blur, zero overdraw on cards, 120fps-friendly.
 */
fun Modifier.cyberDotMatrix(
    enabled: Boolean,
    isDark: Boolean
): Modifier = if (!enabled) this else this.drawBehind {
    val dotColor = if (isDark) Color.White.copy(alpha = 0.035f) else Color(0xFF14161A).copy(alpha = 0.04f)
    val spacing = 18.dp.toPx()
    val radius = 1.dp.toPx()
    var y = spacing * 0.5f
    while (y < size.height) {
        var x = spacing * 0.5f
        while (x < size.width) {
            drawCircle(color = dotColor, radius = radius, center = Offset(x, y))
            x += spacing
        }
        y += spacing
    }
}

/**
 * Minimal 6dp L-shaped corner reticle brackets drawn on hero cards in Cyber mode.
 * Top-left and bottom-right inner edges, 1dp stroke, 30% active accent opacity.
 */
fun Modifier.cyberReticles(
    enabled: Boolean,
    color: Color,
    tickLength: Dp = 6.dp,
    inset: Dp = 5.dp,
    strokeWidth: Dp = 1.dp
): Modifier = if (!enabled) this else this.drawWithContent {
    drawContent()
    val len = tickLength.toPx()
    val pad = inset.toPx()
    val stroke = strokeWidth.toPx()
    val tint = color.copy(alpha = 0.30f)

    // Top-left L-bracket
    drawLine(tint, Offset(pad, pad), Offset(pad + len, pad), strokeWidth = stroke)
    drawLine(tint, Offset(pad, pad), Offset(pad, pad + len), strokeWidth = stroke)

    // Bottom-right L-bracket
    val rx = size.width - pad
    val by = size.height - pad
    drawLine(tint, Offset(rx - len, by), Offset(rx, by), strokeWidth = stroke)
    drawLine(tint, Offset(rx, by - len), Offset(rx, by), strokeWidth = stroke)
}

/**
 * Whisper-soft phosphor bloom (12-15% opacity radial gradient) using lightweight drawBehind.
 * Never uses Modifier.blur(), keeping Release frame pacing rock solid.
 */
fun Modifier.cyberAmbientGlow(
    enabled: Boolean,
    color: Color,
    alpha: Float = 0.14f,
    radiusMultiplier: Float = 0.85f
): Modifier = if (!enabled) this else this.drawBehind {
    val radius = (maxOf(size.width, size.height) * radiusMultiplier).coerceAtLeast(1f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = alpha), Color.Transparent),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
}

/**
 * 48-segment radial HUD tick ring used across Daily Progress, Active Focus, Ignition, and Instagram Guard
 * when AppStyle.CYBER is active.
 */
@Composable
fun SegmentedTickRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp,
    tickLength: Dp = 8.dp,
    tickWidth: Dp = 2.2.dp,
    segments: Int = 48,
    accentColor: Color = MorningTheme.colors.accent,
    trackColor: Color = Color(0xFF7B808A).copy(alpha = 0.18f),
    isRunning: Boolean = false,
    isPaused: Boolean = false,
    showGlow: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val clamped = progress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "cyberTickProgress"
    )
    val pulseTransition = rememberInfiniteTransition(label = "cyberLeadPulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "leadTickAlpha"
    )

    Box(
        modifier = modifier
            .size(size)
            .cyberAmbientGlow(
                enabled = showGlow,
                color = accentColor,
                alpha = if (isPaused) 0.06f else 0.14f,
                radiusMultiplier = 0.78f
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val outerR = (minOf(this.size.width, this.size.height) / 2f) - 2.dp.toPx()
            val innerR = outerR - tickLength.toPx()
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val litCount = floor(animatedProgress * segments).toInt().coerceIn(0, segments)
            val stroke = tickWidth.toPx()

            for (i in 0 until segments) {
                val angleDeg = -90.0 + (i.toDouble() / segments.toDouble()) * 360.0
                val rad = angleDeg * PI / 180.0
                val start = Offset(
                    x = cx + (innerR * cos(rad)).toFloat(),
                    y = cy + (innerR * sin(rad)).toFloat()
                )
                val end = Offset(
                    x = cx + (outerR * cos(rad)).toFloat(),
                    y = cy + (outerR * sin(rad)).toFloat()
                )

                val isLit = i < litCount
                val isLeading = isLit && i == litCount - 1
                val color = when {
                    isLeading && isRunning && !isPaused -> accentColor.copy(alpha = pulseAlpha)
                    isLit && isPaused -> accentColor.copy(alpha = 0.55f)
                    isLit -> accentColor
                    else -> trackColor
                }
                drawLine(
                    color = color,
                    start = start,
                    end = end,
                    strokeWidth = if (isLeading) stroke * 1.25f else stroke,
                    cap = StrokeCap.Butt
                )
            }
        }
        content()
    }
}

/**
 * Crisp stacked micro-segment horizontal progress bar (3.5dp blocks separated by 1.5dp gaps)
 * for Cyber Screen Time & Most Used app bars.
 */
@Composable
fun MicroBlockBar(
    progress: Float,
    color: Color = MorningTheme.colors.accent,
    trackColor: Color = MorningTheme.colors.track.copy(alpha = 0.35f),
    height: Dp = 5.dp,
    blockWidth: Dp = 4.dp,
    gap: Dp = 1.5.dp,
    modifier: Modifier = Modifier
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "microBlockProgress"
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val bw = blockWidth.toPx()
        val g = gap.toPx()
        val step = bw + g
        val count = ceil(size.width / step).toInt().coerceAtLeast(1)
        val lit = (animated * count).toInt().coerceIn(0, count)
        val cr = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        for (i in 0 until count) {
            val x = i * step
            if (x >= size.width) break
            val w = (bw).coerceAtMost(size.width - x)
            drawRoundRect(
                color = if (i < lit) color else trackColor,
                topLeft = Offset(x, 0f),
                size = Size(w, size.height),
                cornerRadius = cr
            )
        }
    }
}

/**
 * Smooth GPU-composited 4-stop progressive fade scrim for the top overlay of scrollable screens.
 * Softens cards scrolling underneath headers with zero hard clipping line and zero Modifier.blur().
 */
@Composable
fun ProgressiveTopScrim(
    scrolled: Boolean,
    canvasColor: Color = MorningTheme.colors.background,
    modifier: Modifier = Modifier
) {
    val alpha by animateFloatAsState(
        targetValue = if (scrolled) 1f else 0f,
        animationSpec = tween(180, easing = FastOutSlowInEasing),
        label = "topScrimAlpha"
    )
    if (alpha <= 0.01f) return
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0.00f to canvasColor.copy(alpha = 0.96f * alpha),
                    0.42f to canvasColor.copy(alpha = 0.85f * alpha),
                    0.75f to canvasColor.copy(alpha = 0.42f * alpha),
                    1.00f to Color.Transparent
                )
            )
    )
}

/**
 * Matching GPU-composited 4-stop progressive fade scrim behind the floating bottom navigation dock.
 */
@Composable
fun ProgressiveBottomScrim(
    canvasColor: Color = MorningTheme.colors.background,
    height: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(
                Brush.verticalGradient(
                    0.00f to Color.Transparent,
                    0.35f to canvasColor.copy(alpha = 0.42f),
                    0.68f to canvasColor.copy(alpha = 0.88f),
                    1.00f to canvasColor
                )
            )
    )
}

/**
 * Reusable neo-brutalist 3dp hard offset shadow for Pop style.
 * Drawn via lightweight drawBehind rounded rect (zero blur, 120fps-friendly).
 */
fun Modifier.popHardShadow(
    enabled: Boolean,
    cornerRadius: Dp = 14.dp,
    offset: Dp = 3.dp,
    shadowColor: Color = Color(0xFF141311)
): Modifier = if (!enabled) this else this.drawBehind {
    val off = offset.toPx()
    val r = cornerRadius.toPx()
    drawRoundRect(
        color = shadowColor,
        topLeft = Offset(off, off),
        size = Size(size.width, size.height),
        cornerRadius = CornerRadius(r, r)
    )
}

/**
 * Unified 3D "Keycap" extruded bottom-right lip for Pop mode (zero blur).
 * Cards use offsetX = 1.5.dp, offsetY = 4.dp; buttons/inputs use 1.dp / 3.dp; dock/pills use 0.dp / 3.dp.
 */
fun Modifier.popKeycapLip(
    enabled: Boolean,
    cornerRadius: Dp = 20.dp,
    offsetX: Dp = 1.5.dp,
    offsetY: Dp = 4.dp,
    lipColor: Color = Color(0xFF2B2933)
): Modifier = if (!enabled) this else this.drawBehind {
    val ox = offsetX.toPx()
    val oy = offsetY.toPx()
    val r = cornerRadius.toPx()
    drawRoundRect(
        color = lipColor,
        topLeft = Offset(ox, oy),
        size = Size(size.width, size.height),
        cornerRadius = CornerRadius(r, r)
    )
}

/**
 * Subtle refined 2.5.dp bottom-only 3D rim for Editorial cards (minimal, mature physical lift).
 */
fun Modifier.editorialBottomRim(
    enabled: Boolean,
    cornerRadius: Dp = 18.dp,
    rimDepth: Dp = 2.5.dp,
    rimColor: Color = Color(0xFF24221F)
): Modifier = if (!enabled) this else this.drawBehind {
    val dy = rimDepth.toPx()
    val r = cornerRadius.toPx()
    drawRoundRect(
        color = rimColor,
        topLeft = Offset(0f, dy),
        size = Size(size.width, size.height),
        cornerRadius = CornerRadius(r, r)
    )
}
