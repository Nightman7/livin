package com.morningos.app.ui.components

import androidx.annotation.Keep
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import com.morningos.app.ui.theme.AppStyle
import com.morningos.app.ui.theme.JetBrainsMono
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.PopButterYellow
import com.morningos.app.ui.theme.PopCoralPink
import com.morningos.app.ui.theme.PopMint
import com.morningos.app.ui.theme.PopPeriwinkle
import kotlinx.coroutines.flow.collectLatest

@Keep
enum class AmbientTab {
    TODAY,
    TASKS,
    FOCUS,
    JOURNAL,
    INSIGHTS,
    COACH,
    SETTINGS
}

/**
 * Scroll-linked alpha controller read strictly inside graphicsLayer so scrolling
 * smoothly fades the ambient glow away with zero recomposition overhead.
 */
@Stable
class AmbientScrollController {
    val glowAlpha = mutableFloatStateOf(1f)

    fun updateFromScrollPx(scrollPx: Float, fadeRangePx: Float) {
        val next = if (fadeRangePx <= 0f) 1f else (1f - (scrollPx / fadeRangePx)).coerceIn(0f, 1f)
        glowAlpha.floatValue = next
    }

    fun reset() {
        glowAlpha.floatValue = 1f
    }
}

val LocalAmbientScroll = staticCompositionLocalOf<AmbientScrollController?> { null }

/**
 * Binds a LazyListState's top scroll offset to the root AmbientBackground fade (0.dp -> 180.dp).
 */
@Composable
fun BindAmbientScroll(listState: LazyListState, active: Boolean = true) {
    val controller = LocalAmbientScroll.current ?: return
    val fadeRangePx = with(LocalDensity.current) { 180.dp.toPx() }
    LaunchedEffect(controller, listState, active, fadeRangePx) {
        if (!active) return@LaunchedEffect
        snapshotFlow {
            if (listState.firstVisibleItemIndex > 0) fadeRangePx + 1f
            else listState.firstVisibleItemScrollOffset.toFloat()
        }.collectLatest { px ->
            controller.updateFromScrollPx(px, fadeRangePx)
        }
    }
}

/**
 * Binds a ScrollState's vertical offset to the root AmbientBackground fade (0.dp -> 180.dp).
 */
@Composable
fun BindAmbientScroll(scrollState: ScrollState, active: Boolean = true) {
    val controller = LocalAmbientScroll.current ?: return
    val fadeRangePx = with(LocalDensity.current) { 180.dp.toPx() }
    LaunchedEffect(controller, scrollState, active, fadeRangePx) {
        if (!active) return@LaunchedEffect
        snapshotFlow { scrollState.value.toFloat() }
            .collectLatest { px ->
                controller.updateFromScrollPx(px, fadeRangePx)
            }
    }
}

/**
 * Battery-friendly atmospheric edge gradients behind the root Scaffold.
 * - Uses static/crossfaded Canvas radialGradient layers (ZERO Modifier.blur(), ZERO RenderEffect,
 *   ZERO infinite 60fps animations).
 * - Keeps the status bar pure solid canvas with a feathered 28.dp mask below it (no hard cut line).
 * - Smoothly fades out via graphicsLayer alpha as the active tab scrolls past 180.dp.
 */
@Composable
fun AmbientBackground(
    activeTab: AmbientTab,
    modifier: Modifier = Modifier,
    scrollController: AmbientScrollController = remember { AmbientScrollController() },
    content: @Composable () -> Unit
) {
    val style = MorningTheme.style
    val colors = MorningTheme.colors
    val isDark = colors.isDark
    val isAmoled = colors.isAmoled
    val density = LocalDensity.current
    val statusBarHeightPx = WindowInsets.statusBars.getTop(density).toFloat()
    val maskFeatherPx = with(density) { 28.dp.toPx() }

    LaunchedEffect(activeTab) {
        scrollController.reset()
    }

    val (targetPrimary, targetSecondary, targetOpacityScale) = remember(activeTab) {
        when (activeTab) {
            AmbientTab.TODAY -> Triple(Offset(0.85f, -0.05f), Offset(0.22f, 1.05f), 1.0f)
            AmbientTab.TASKS -> Triple(Offset(0.14f, -0.04f), Offset(0.86f, 1.04f), 1.0f)
            AmbientTab.FOCUS -> Triple(Offset(0.50f, -0.06f), Offset(0.50f, 1.08f), 0.92f)
            AmbientTab.JOURNAL -> Triple(Offset(0.80f, -0.04f), Offset(0.25f, 1.05f), 0.40f)
            AmbientTab.INSIGHTS -> Triple(Offset(0.86f, -0.05f), Offset(0.24f, 1.05f), 1.0f)
            AmbientTab.COACH -> Triple(Offset(0.88f, -0.04f), Offset(0.20f, 1.05f), 0.95f)
            AmbientTab.SETTINGS -> Triple(Offset(0.85f, -0.05f), Offset(0.22f, 1.05f), 0.0f)
        }
    }

    val primaryFrac by animateOffsetAsState(
        targetValue = targetPrimary,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "ambientPrimaryPos"
    )
    val secondaryFrac by animateOffsetAsState(
        targetValue = targetSecondary,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "ambientSecondaryPos"
    )
    val opacityScale by animateFloatAsState(
        targetValue = targetOpacityScale,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "ambientOpacityScale"
    )

    val tonalCousin = remember(colors.accent) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(colors.accent.toArgb(), hsv)
        hsv[0] = (hsv[0] + 18f) % 360f
        hsv[2] = (hsv[2] * 0.86f).coerceIn(0f, 1f)
        Color(android.graphics.Color.HSVToColor(hsv))
    }

    CompositionLocalProvider(LocalAmbientScroll provides scrollController) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.background)
        ) {
            if (opacityScale > 0.01f) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = scrollController.glowAlpha.floatValue
                        }
                ) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f) return@Canvas

                    when (style) {
                        AppStyle.EDITORIAL -> {
                            val pCenter = Offset(w * primaryFrac.x, h * 0.0f)
                            val pRadius = w * 1.10f
                            val pAlpha = when {
                                isAmoled -> 0.12f
                                isDark -> 0.15f
                                else -> 0.09f
                            } * opacityScale
                            val pMidAlpha = when {
                                isAmoled -> 0.05f
                                isDark -> 0.065f
                                else -> 0.035f
                            } * opacityScale

                            drawRect(
                                brush = Brush.radialGradient(
                                    0.0f to colors.accent.copy(alpha = pAlpha),
                                    0.50f to tonalCousin.copy(alpha = pMidAlpha),
                                    1.0f to Color.Transparent,
                                    center = pCenter,
                                    radius = pRadius
                                )
                            )

                            val sCenter = Offset(w * secondaryFrac.x, h * secondaryFrac.y)
                            val sRadius = w * 0.95f
                            val sAlpha = when {
                                isAmoled -> 0.06f
                                isDark -> 0.08f
                                else -> 0.05f
                            } * opacityScale
                            drawRect(
                                brush = Brush.radialGradient(
                                    0.0f to colors.accent.copy(alpha = sAlpha),
                                    1.0f to Color.Transparent,
                                    center = sCenter,
                                    radius = sRadius
                                )
                            )
                        }

                        AppStyle.POP -> {
                            val topCenter = Offset(
                                w * (primaryFrac.x.coerceIn(0.10f, 0.94f)),
                                h * 0.0f
                            )
                            val topAlpha = when {
                                isAmoled -> 0.13f
                                isDark -> 0.15f
                                else -> 0.10f
                            } * opacityScale
                            drawRect(
                                brush = Brush.radialGradient(
                                    0.0f to PopPeriwinkle.copy(alpha = topAlpha),
                                    0.52f to PopMint.copy(alpha = topAlpha * 0.42f),
                                    1.0f to Color.Transparent,
                                    center = topCenter,
                                    radius = w * 1.05f
                                )
                            )

                            val midLeftAlpha = when {
                                isAmoled -> 0.06f
                                isDark -> 0.07f
                                else -> 0.05f
                            } * opacityScale
                            drawRect(
                                brush = Brush.radialGradient(
                                    0.0f to PopCoralPink.copy(alpha = midLeftAlpha),
                                    1.0f to Color.Transparent,
                                    center = Offset(-w * 0.10f, h * 0.48f),
                                    radius = w * 0.78f
                                )
                            )

                            val bottomAlpha = when {
                                isAmoled -> 0.08f
                                isDark -> 0.10f
                                else -> 0.07f
                            } * opacityScale
                            drawRect(
                                brush = Brush.radialGradient(
                                    0.0f to PopButterYellow.copy(alpha = bottomAlpha),
                                    1.0f to Color.Transparent,
                                    center = Offset(w * (if (activeTab == AmbientTab.TASKS) 0.55f else 0.45f), h * 1.05f),
                                    radius = w * 0.90f
                                )
                            )

                            // Faint playful Pop background stickers: halftone cluster, sparkles, plus, asterisk, mini shapes
                            val gInk = if (isDark) Color(0xFFF7F5F0) else Color(0xFF141311)
                            val gBase = (if (isAmoled) 0.085f else if (isDark) 0.095f else 0.08f) * opacityScale
                            val sStroke = 1.4.dp.toPx()

                            fun drawSparkle(cx: Float, cy: Float, r: Float, tint: Color) {
                                val path = Path().apply {
                                    moveTo(cx, cy - r)
                                    quadraticTo(cx, cy, cx + r, cy)
                                    quadraticTo(cx, cy, cx, cy + r)
                                    quadraticTo(cx, cy, cx - r, cy)
                                    quadraticTo(cx, cy, cx, cy - r)
                                    close()
                                }
                                drawPath(path = path, color = tint)
                            }

                            fun drawPlus(cx: Float, cy: Float, arm: Float, tint: Color) {
                                drawLine(tint, Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = sStroke, cap = StrokeCap.Round)
                                drawLine(tint, Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = sStroke, cap = StrokeCap.Round)
                            }

                            fun drawAsterisk(cx: Float, cy: Float, arm: Float, tint: Color) {
                                drawLine(tint, Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = sStroke, cap = StrokeCap.Round)
                                val d = arm * 0.86f
                                drawLine(tint, Offset(cx - d, cy - arm * 0.5f), Offset(cx + d, cy + arm * 0.5f), strokeWidth = sStroke, cap = StrokeCap.Round)
                                drawLine(tint, Offset(cx - d, cy + arm * 0.5f), Offset(cx + d, cy - arm * 0.5f), strokeWidth = sStroke, cap = StrokeCap.Round)
                            }

                            // Halftone dot corner cluster (top-right edge, safely below status bar)
                            val dotStep = 10.dp.toPx()
                            val startX = w - 62.dp.toPx()
                            val startY = statusBarHeightPx + 18.dp.toPx()
                            for (row in 0..4) {
                                for (col in 0..4) {
                                    if (row + col > 5) continue
                                    val rad = (1.6f - (row + col) * 0.18f).coerceAtLeast(0.6f).dp.toPx()
                                    drawCircle(
                                        color = PopPeriwinkle.copy(alpha = gBase * 1.45f),
                                        radius = rad,
                                        center = Offset(startX + col * dotStep, startY + row * dotStep)
                                    )
                                }
                            }
                            // Faint geometric sticker accents along margins (clear of status bar)
                            drawSparkle(w * 0.72f, statusBarHeightPx + 42.dp.toPx(), 7.dp.toPx(), PopButterYellow.copy(alpha = gBase * 1.8f))
                            drawSparkle(16.dp.toPx(), h * 0.26f, 6.dp.toPx(), PopCoralPink.copy(alpha = gBase * 1.6f))
                            drawPlus(w - 18.dp.toPx(), h * 0.32f, 5.dp.toPx(), PopMint.copy(alpha = gBase * 1.6f))
                            drawAsterisk(w * 0.08f, statusBarHeightPx + 66.dp.toPx(), 5.dp.toPx(), gInk.copy(alpha = gBase * 0.85f))
                            drawCircle(
                                color = PopPeriwinkle.copy(alpha = gBase * 1.3f),
                                radius = 5.dp.toPx(),
                                center = Offset(w - 14.dp.toPx(), h * 0.56f),
                                style = Stroke(width = sStroke)
                            )
                            drawPlus(14.dp.toPx(), h * 0.69f, 4.5.dp.toPx(), PopButterYellow.copy(alpha = gBase * 1.5f))
                            drawSparkle(w - 22.dp.toPx(), h * 0.79f, 6.dp.toPx(), PopCoralPink.copy(alpha = gBase * 1.4f))
                        }

                        AppStyle.CYBER -> {
                            // Subtle Cyber upper-right telemetry bloom (flows seamlessly edge-to-edge to y=0)
                            val pAlpha = when {
                                isAmoled -> 0.11f
                                isDark -> 0.14f
                                else -> 0.08f
                            } * opacityScale
                            drawRect(
                                brush = Brush.radialGradient(
                                    0.0f to colors.accent.copy(alpha = pAlpha),
                                    0.55f to colors.accent.copy(alpha = pAlpha * 0.32f),
                                    1.0f to Color.Transparent,
                                    center = Offset(w * primaryFrac.x, 0f),
                                    radius = w * 1.05f
                                )
                            )
                            drawRect(
                                brush = Brush.radialGradient(
                                    0.0f to colors.accent.copy(alpha = pAlpha * 0.45f),
                                    1.0f to Color.Transparent,
                                    center = Offset(w * secondaryFrac.x, h * secondaryFrac.y),
                                    radius = w * 0.85f
                                )
                            )

                            // Faint scanline grain (smoothly fades up to zero behind status bar)
                            val lineTint = (if (isDark) Color.White else Color(0xFF14161A))
                            val scanAlpha = (if (isAmoled) 0.022f else if (isDark) 0.026f else 0.022f) * opacityScale
                            val scanStep = 6.dp.toPx()
                            var sy = statusBarHeightPx + 4.dp.toPx()
                            val maxScanY = h * 0.44f
                            val scanRange = (maxScanY - sy).coerceAtLeast(1f)
                            while (sy < maxScanY) {
                                val fade = (1f - (sy - statusBarHeightPx) / scanRange).coerceIn(0f, 1f)
                                drawLine(
                                    color = lineTint.copy(alpha = scanAlpha * fade),
                                    start = Offset(0f, sy),
                                    end = Offset(w, sy),
                                    strokeWidth = 0.75.dp.toPx()
                                )
                                sy += scanStep
                            }

                            // Crisp margin ruler ticks along left/right edges (below status bar)
                            val tickAlpha = (if (isAmoled) 0.10f else if (isDark) 0.11f else 0.09f) * opacityScale
                            val tickStep = 28.dp.toPx()
                            var ty = statusBarHeightPx + 24.dp.toPx()
                            var ti = 0
                            while (ty < h * 0.92f) {
                                val major = ti % 4 == 0
                                val tickLen = (if (major) 7.dp else 3.5.dp).toPx()
                                drawLine(
                                    color = (if (major) colors.accent else lineTint).copy(alpha = if (major) tickAlpha * 1.5f else tickAlpha * 0.7f),
                                    start = Offset(0f, ty),
                                    end = Offset(tickLen, ty),
                                    strokeWidth = 0.85.dp.toPx()
                                )
                                drawLine(
                                    color = (if (major) colors.accent else lineTint).copy(alpha = if (major) tickAlpha * 1.3f else tickAlpha * 0.6f),
                                    start = Offset(w - tickLen, ty),
                                    end = Offset(w, ty),
                                    strokeWidth = 0.85.dp.toPx()
                                )
                                ty += tickStep
                                ti++
                            }

                            // Subtle crosshair reticle in upper corner (below status bar)
                            val cx = w - 26.dp.toPx()
                            val cy = statusBarHeightPx + 34.dp.toPx()
                            val arm = 6.dp.toPx()
                            drawLine(colors.accent.copy(alpha = tickAlpha * 1.9f), Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = 0.9.dp.toPx())
                            drawLine(colors.accent.copy(alpha = tickAlpha * 1.9f), Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = 0.9.dp.toPx())
                        }
                    }
                }

                // Faint ghostly monospace terminal syntax overlay for Cyber mode (tucked cleanly below status bar)
                if (style == AppStyle.CYBER) {
                    val synTopDp = with(density) { statusBarHeightPx.toDp() } + 8.dp
                    val synColor = (if (isDark) Color(0xFFE6ECF2) else Color(0xFF14161A))
                        .copy(alpha = (if (isAmoled) 0.08f else if (isDark) 0.085f else 0.065f) * opacityScale)
                    val synAccent = colors.accent.copy(alpha = (if (isAmoled) 0.135f else 0.145f) * opacityScale)
                    val tagStyle = TextStyle(
                        fontFamily = JetBrainsMono,
                        fontSize = TextUnit(8.5f, TextUnitType.Sp),
                        letterSpacing = TextUnit(0.6f, TextUnitType.Sp)
                    )
                    val tabTag = when (activeTab) {
                        AmbientTab.TODAY -> "MOD:DAY"
                        AmbientTab.TASKS -> "MOD:TSK"
                        AmbientTab.FOCUS -> "MOD:FOC"
                        AmbientTab.JOURNAL -> "MOD:LOG"
                        AmbientTab.INSIGHTS -> "MOD:INS"
                        AmbientTab.COACH -> "MOD:AI_"
                        AmbientTab.SETTINGS -> "MOD:CFG"
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = scrollController.glowAlpha.floatValue }
                    ) {
                        Text(
                            text = "// 01  $tabTag",
                            style = tagStyle,
                            color = synAccent,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(start = 10.dp, top = synTopDp)
                        )
                        Text(
                            text = "[OK]  0x1F",
                            style = tagStyle,
                            color = synColor,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 10.dp, top = synTopDp)
                        )
                        Text(
                            text = ">>",
                            style = tagStyle,
                            color = synAccent,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 9.dp)
                        )
                        Text(
                            text = "0xA4",
                            style = tagStyle,
                            color = synColor,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 9.dp)
                        )
                        Text(
                            text = "// SYNC.LOCAL",
                            style = tagStyle,
                            color = synColor,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(start = 10.dp, bottom = 112.dp)
                        )
                        Text(
                            text = "[RDY]",
                            style = tagStyle,
                            color = synAccent,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 10.dp, bottom = 112.dp)
                        )
                    }
                }
            }
            content()
            // Scroll-linked status bar backdrop: completely transparent at scroll 0 so the
            // soft glow flows behind clock/battery; smoothly fades to solid canvas as you scroll down.
            if (statusBarHeightPx > 0f) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = (1f - scrollController.glowAlpha.floatValue).coerceIn(0f, 1f)
                        }
                ) {
                    val w = size.width
                    val capEndY = (statusBarHeightPx + maskFeatherPx * 0.45f).coerceAtLeast(1f)
                    val solidStop = (statusBarHeightPx / capEndY).coerceIn(0f, 0.95f)
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to colors.background,
                            solidStop to colors.background,
                            1.0f to Color.Transparent,
                            startY = 0f,
                            endY = capEndY
                        ),
                        size = Size(w, capEndY)
                    )
                }
            }
        }
    }
}
