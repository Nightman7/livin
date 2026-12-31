package com.morningos.app.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.PopButterYellow
import com.morningos.app.ui.theme.PopCoralPink
import com.morningos.app.ui.theme.PopMint
import com.morningos.app.ui.theme.PopPeriwinkle
import com.morningos.app.ui.theme.PopSoftTangerine
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Respects Android's system "Remove animations" / animator duration scale setting.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * Lightweight, one-shot celebration burst triggered strictly by a non-zero [triggerToken]
 * (never runs at rest, zero idle CPU/battery drain).
 *
 * - Editorial: calm velvety accent sparkles & tiny floating dots.
 * - Pop: bouncy 5-color confetti dots (Yellow, Periwinkle, Tangerine, Mint, Coral).
 * - Cyber: crisp mechanical angled bracket ticks & micro squares.
 */
@Composable
fun CelebrationSparkBurst(
    triggerToken: Int,
    modifier: Modifier = Modifier,
    accentColor: Color = MorningTheme.colors.accent
) {
    val reducedMotion = rememberReducedMotion()
    val isPop = MorningTheme.isPop
    val isCyber = MorningTheme.isCyber
    val progress = remember { Animatable(1f) }

    LaunchedEffect(triggerToken) {
        if (triggerToken > 0 && !reducedMotion) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = when {
                    isPop -> spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow)
                    isCyber -> tween(durationMillis = 420, easing = FastOutSlowInEasing)
                    else -> tween(durationMillis = 680, easing = FastOutSlowInEasing)
                }
            )
        }
    }

    if (progress.value >= 0.99f || triggerToken <= 0 || reducedMotion) return

    val popColors = remember {
        listOf(PopButterYellow, PopMint, PopCoralPink, PopSoftTangerine, PopPeriwinkle)
    }

    Canvas(modifier = modifier) {
        val t = progress.value.coerceIn(0f, 1f)
        val alpha = (1f - t) * (1f - t * 0.45f)
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = (size.minDimension * 0.48f).coerceAtLeast(36f)
        val particleCount = if (isPop) 14 else if (isCyber) 10 else 10

        for (i in 0 until particleCount) {
            val angle = (i.toFloat() / particleCount) * (2f * PI.toFloat()) - 0.3f
            val jitter = if (i % 2 == 0) 1f else 0.76f
            val dist = maxR * (0.35f + 0.65f * t) * jitter
            val px = cx + cos(angle) * dist
            val py = cy + sin(angle) * dist - (if (isPop) t * 14f else 0f)
            val color = when {
                isPop -> popColors[i % popColors.size].copy(alpha = alpha)
                else -> accentColor.copy(alpha = alpha * if (i % 2 == 0) 0.92f else 0.62f)
            }
            val sizePx = (if (isPop) 5.5f else if (isCyber) 4.5f else 4.2f) * (1f - t * 0.45f) * density

            when {
                isCyber -> {
                    // Crisp tiny rotated cross/tick
                    drawLine(
                        color = color,
                        start = Offset(px - sizePx, py),
                        end = Offset(px + sizePx, py),
                        strokeWidth = 1.6f * density
                    )
                    if (i % 2 == 0) {
                        drawLine(
                            color = color,
                            start = Offset(px, py - sizePx),
                            end = Offset(px, py + sizePx),
                            strokeWidth = 1.6f * density
                        )
                    }
                }
                !isPop && i % 3 == 0 -> {
                    // Delicate 4-point Editorial sparkle
                    val p = Path().apply {
                        moveTo(px, py - sizePx * 1.35f)
                        lineTo(px + sizePx * 0.35f, py - sizePx * 0.35f)
                        lineTo(px + sizePx * 1.35f, py)
                        lineTo(px + sizePx * 0.35f, py + sizePx * 0.35f)
                        lineTo(px, py + sizePx * 1.35f)
                        lineTo(px - sizePx * 0.35f, py + sizePx * 0.35f)
                        lineTo(px - sizePx * 1.35f, py)
                        lineTo(px - sizePx * 0.35f, py - sizePx * 0.35f)
                        close()
                    }
                    drawPath(p, color = color)
                }
                else -> {
                    drawCircle(color = color, radius = sizePx, center = Offset(px, py))
                }
            }
        }

        // Subtle expanding halo ring
        if (!isCyber) {
            drawCircle(
                color = accentColor.copy(alpha = alpha * 0.25f),
                radius = maxR * (0.3f + 0.65f * t),
                center = Offset(cx, cy),
                style = Stroke(width = 1.4f * density)
            )
        }
    }
}
