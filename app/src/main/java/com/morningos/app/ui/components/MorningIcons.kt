package com.morningos.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Crisp 1.75dp-stroke Lucide-style icons crafted specifically for MORNINGOS.
 */
object MorningIcons {
    val Today: ImageVector by lazy {
        ImageVector.Builder("Today", 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f); lineTo(12f, 5f)
                moveTo(5.64f, 5.64f); lineTo(7.05f, 7.05f)
                moveTo(18.36f, 5.64f); lineTo(16.95f, 7.05f)
                moveTo(3f, 17f); lineTo(21f, 17f)
                moveTo(6f, 17f); arcTo(6f, 6f, 0f, false, true, 18f, 17f)
                moveTo(7f, 20.5f); lineTo(17f, 20.5f)
            }
        }.build()
    }

    val Tasks: ImageVector by lazy {
        ImageVector.Builder("Tasks", 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(3.5f, 7.5f); lineTo(5.5f, 9.5f); lineTo(8.5f, 5.5f)
                moveTo(11.5f, 7.5f); lineTo(20.5f, 7.5f)
                moveTo(3.5f, 16.5f); lineTo(5.5f, 18.5f); lineTo(8.5f, 14.5f)
                moveTo(11.5f, 16.5f); lineTo(20.5f, 16.5f)
            }
        }.build()
    }

    val Focus: ImageVector by lazy {
        ImageVector.Builder("Focus", 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 21f); arcTo(9f, 9f, 0f, true, true, 12f, 3f); arcTo(9f, 9f, 0f, true, true, 12f, 21f)
                moveTo(12f, 7.5f); lineTo(12f, 12f); lineTo(15.2f, 14f)
            }
        }.build()
    }

    val Journal: ImageVector by lazy {
        ImageVector.Builder("Journal", 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(5f, 4.5f); lineTo(16f, 4.5f); arcTo(2.5f, 2.5f, 0f, false, true, 18.5f, 7f)
                lineTo(18.5f, 19.5f); lineTo(5f, 19.5f); close()
                moveTo(9f, 4.5f); lineTo(9f, 19.5f)
                moveTo(12f, 9.5f); lineTo(15.5f, 9.5f)
                moveTo(12f, 13f); lineTo(15.5f, 13f)
            }
        }.build()
    }

    val Insights: ImageVector by lazy {
        ImageVector.Builder("Insights", 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 19.5f); lineTo(20f, 19.5f)
                moveTo(7f, 16f); lineTo(7f, 11.5f)
                moveTo(12f, 16f); lineTo(12f, 6.5f)
                moveTo(17f, 16f); lineTo(17f, 9.5f)
            }
        }.build()
    }

    val Sparkle: ImageVector by lazy {
        ImageVector.Builder("Sparkle", 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3.5f); curveTo(12.5f, 8.5f, 15.5f, 11.5f, 20.5f, 12f)
                curveTo(15.5f, 12.5f, 12.5f, 15.5f, 12f, 20.5f)
                curveTo(11.5f, 15.5f, 8.5f, 12.5f, 3.5f, 12f)
                curveTo(8.5f, 11.5f, 11.5f, 8.5f, 12f, 3.5f); close()
            }
        }.build()
    }

    val Shield: ImageVector by lazy {
        ImageVector.Builder("Shield", 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(12f, 3f); lineTo(19f, 6f); lineTo(19f, 12f)
                curveTo(19f, 16.5f, 15.9f, 19.6f, 12f, 21f)
                curveTo(8.1f, 19.6f, 5f, 16.5f, 5f, 12f); lineTo(5f, 6f); close()
                moveTo(9.5f, 12f); lineTo(11.2f, 13.7f); lineTo(14.8f, 10.1f)
            }
        }.build()
    }

    val Settings: ImageVector by lazy {
        ImageVector.Builder("Settings", 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.75f, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round) {
                moveTo(4f, 7f); lineTo(20f, 7f)
                moveTo(4f, 12f); lineTo(20f, 12f)
                moveTo(4f, 17f); lineTo(20f, 17f)
                moveTo(8f, 5.2f); lineTo(8f, 8.8f)
                moveTo(16f, 10.2f); lineTo(16f, 13.8f)
                moveTo(10f, 15.2f); lineTo(10f, 18.8f)
            }
        }.build()
    }

    val Plus: ImageVector by lazy {
        ImageVector.Builder("Plus", 24.dp, 24.dp, 24f, 24f).apply {
            path(stroke = SolidColor(Color.Black), strokeLineWidth = 1.9f, strokeLineCap = StrokeCap.Round) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(5f, 12f); lineTo(19f, 12f)
            }
        }.build()
    }
}
