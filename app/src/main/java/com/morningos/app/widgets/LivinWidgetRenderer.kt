package com.morningos.app.widgets

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.res.ResourcesCompat
import com.morningos.app.R
import com.morningos.app.data.prefs.WidgetTheme
import com.morningos.app.ui.theme.AccentColorOption
import com.morningos.app.ui.theme.AppStyle
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

data class WidgetTaskRow(
    val id: String,
    val title: String,
    val isCompleted: Boolean
)

data class WidgetSnapshot(
    val widgetTheme: WidgetTheme,
    val appStyle: AppStyle,
    val accentOption: AccentColorOption,
    val todayEpochDay: Long,
    val completedDays: Set<Long>,
    val screenTimeMinutes: Int,
    val igMinutes: Int,
    val igLimitMinutes: Int,
    val usageGranted: Boolean,
    val topThreeTasks: List<WidgetTaskRow>,
    val progressPercent: Int,
    val focusedMinutes: Int,
    val tasksDoneCount: Int,
    val tasksTotalCount: Int
)

private data class WidgetPalette(
    val isDark: Boolean,
    val isCyber: Boolean,
    val isPop: Boolean,
    val cardBg: Int,
    val cardBorder: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textMuted: Int,
    val cellEmpty: Int,
    val cellFilled: Int,
    val cellFilledText: Int,
    val ringTrack: Int,
    val accent: Int,
    val divider: Int,
    val popYellow: Int,
    val popPeriwinkle: Int,
    val popTangerine: Int,
    val popMint: Int,
    val popCoral: Int,
    val cornerRadius: Float
)

object LivinWidgetRenderer {

    private var serifTypeface: Typeface? = null
    private var monoMediumTypeface: Typeface? = null
    private var monoRegularTypeface: Typeface? = null
    private var bricolageBoldTypeface: Typeface? = null
    private var jakartaMedTypeface: Typeface? = null
    private var jakartaBoldTypeface: Typeface? = null

    private fun ensureFonts(context: Context) {
        if (serifTypeface == null) {
            serifTypeface = runCatching { ResourcesCompat.getFont(context, R.font.instrument_serif_regular) }.getOrNull() ?: Typeface.SERIF
        }
        if (monoMediumTypeface == null) {
            monoMediumTypeface = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono_medium) }.getOrNull() ?: Typeface.MONOSPACE
        }
        if (monoRegularTypeface == null) {
            monoRegularTypeface = runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono_regular) }.getOrNull() ?: Typeface.MONOSPACE
        }
        if (bricolageBoldTypeface == null) {
            bricolageBoldTypeface = runCatching { ResourcesCompat.getFont(context, R.font.bricolage_grotesque_bold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
        }
        if (jakartaMedTypeface == null) {
            jakartaMedTypeface = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_medium) }.getOrNull() ?: Typeface.SANS_SERIF
        }
        if (jakartaBoldTypeface == null) {
            jakartaBoldTypeface = runCatching { ResourcesCompat.getFont(context, R.font.plus_jakarta_sans_bold) }.getOrNull() ?: Typeface.DEFAULT_BOLD
        }
    }

    private fun accentInt(option: AccentColorOption, isDark: Boolean): Int {
        // Keep colors tasteful and high-contrast on crisp white as well as dark cards
        val c = if (isDark) option.darkAccent else option.lightAccent
        return android.graphics.Color.argb(
            255,
            (c.red * 255f).toInt().coerceIn(0, 255),
            (c.green * 255f).toInt().coerceIn(0, 255),
            (c.blue * 255f).toInt().coerceIn(0, 255)
        )
    }

    private fun palette(snap: WidgetSnapshot): WidgetPalette {
        val isDark = snap.widgetTheme == WidgetTheme.DARK
        val isCyber = snap.appStyle == AppStyle.CYBER
        val isPop = snap.appStyle == AppStyle.POP
        val accent = accentInt(snap.accentOption, isDark)
        val cellFilled = when {
            isPop -> Color.parseColor("#141311")
            isCyber && !isDark -> Color.parseColor("#141311")
            else -> accent
        }
        val cellFilledText = if (isDark && !isPop) Color.parseColor("#141311") else Color.parseColor("#FFFFFF")

        return if (isDark) {
            WidgetPalette(
                isDark = true,
                isCyber = isCyber,
                isPop = isPop,
                cardBg = Color.parseColor("#141412"),
                cardBorder = Color.parseColor("#2A2926"),
                textPrimary = Color.parseColor("#F2F0EA"),
                textSecondary = Color.parseColor("#9C9A92"),
                textMuted = Color.parseColor("#6E6C66"),
                cellEmpty = Color.parseColor("#23221F"),
                cellFilled = if (isPop) Color.parseColor("#8CE6B8") else accent,
                cellFilledText = Color.parseColor("#141311"),
                ringTrack = Color.parseColor("#262522"),
                accent = accent,
                divider = Color.parseColor("#262522"),
                popYellow = Color.parseColor("#F6DC6B"),
                popPeriwinkle = Color.parseColor("#A6ADFF"),
                popTangerine = Color.parseColor("#FFB07C"),
                popMint = Color.parseColor("#8CE6B8"),
                popCoral = Color.parseColor("#F794B4"),
                cornerRadius = if (isCyber) 22f else 52f
            )
        } else {
            WidgetPalette(
                isDark = false,
                isCyber = isCyber,
                isPop = isPop,
                cardBg = Color.parseColor("#FFFFFF"),
                cardBorder = Color.parseColor("#ECEAE4"),
                textPrimary = Color.parseColor("#141311"),
                textSecondary = Color.parseColor("#6B6860"),
                textMuted = Color.parseColor("#9B9890"),
                cellEmpty = Color.parseColor("#F1EFEA"),
                cellFilled = cellFilled,
                cellFilledText = cellFilledText,
                ringTrack = Color.parseColor("#EDEBE6"),
                accent = accent,
                divider = Color.parseColor("#ECEAE4"),
                popYellow = Color.parseColor("#F6DC6B"),
                popPeriwinkle = Color.parseColor("#A6ADFF"),
                popTangerine = Color.parseColor("#FFB07C"),
                popMint = Color.parseColor("#8CE6B8"),
                popCoral = Color.parseColor("#F794B4"),
                cornerRadius = if (isCyber) 22f else 52f
            )
        }
    }

    private fun displayFont(p: WidgetPalette): Typeface = when {
        p.isCyber -> monoMediumTypeface ?: Typeface.MONOSPACE
        p.isPop -> bricolageBoldTypeface ?: Typeface.DEFAULT_BOLD
        else -> serifTypeface ?: Typeface.SERIF
    }

    private fun bodyFont(p: WidgetPalette, bold: Boolean = false): Typeface = when {
        p.isCyber -> if (bold) (monoMediumTypeface ?: Typeface.MONOSPACE) else (monoRegularTypeface ?: Typeface.MONOSPACE)
        else -> if (bold) (jakartaBoldTypeface ?: Typeface.DEFAULT_BOLD) else (jakartaMedTypeface ?: Typeface.SANS_SERIF)
    }

    private fun drawCardBackground(canvas: Canvas, w: Float, h: Float, p: WidgetPalette, radius: Float = p.cornerRadius) {
        val pad = 2f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.cardBg
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, radius, radius, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.cardBorder
            style = Paint.Style.STROKE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)
    }

    /** 1. Consistency Grid (4×2 wide rounded card) */
    fun renderWinsGrid(context: Context, snap: WidgetSnapshot): Bitmap {
        ensureFonts(context)
        val p = palette(snap)
        val w = 960
        val h = 440
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawCardBackground(canvas, w.toFloat(), h.toFloat(), p)

        // Header title ("Wins") + subtle active-days count right
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textPrimary
            typeface = displayFont(p)
            textSize = if (p.isCyber) 34f else if (p.isPop) 38f else 48f
        }
        canvas.drawText(if (p.isCyber) "WINS_GRID" else "Wins", 48f, 70f, titlePaint)

        val today = LocalDate.ofEpochDay(snap.todayEpochDay)
        val weeks = 14
        val daysToMondayOffset = (today.dayOfWeek.value - 1) // Mon=0..Sun=6
        val currentWeekMonday = today.minusDays(daysToMondayOffset.toLong())
        val firstMonday = currentWeekMonday.minusWeeks((weeks - 1).toLong())

        val recentDone = (0 until weeks * 7).count { i ->
            val d = firstMonday.plusDays(i.toLong()).toEpochDay()
            d <= snap.todayEpochDay && snap.completedDays.contains(d)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textMuted
            typeface = bodyFont(p, bold = false)
            textSize = 23f
            textAlign = Paint.Align.RIGHT
        }
        val subText = if (recentDone == 1) "1 active day" else "$recentDone active days"
        canvas.drawText(subText, w - 48f, 64f, subPaint)

        // Grid geometry
        val labelLeft = 48f
        val gridLeft = 108f
        val gridRight = w - 44f
        val gridTop = 128f
        val gridBottom = h - 38f
        val cellGap = 7f
        val cellW = (gridRight - gridLeft - cellGap * (weeks - 1)) / weeks
        val cellH = (gridBottom - gridTop - cellGap * 6) / 7f
        val cellRadius = if (p.isCyber) 4f else 10f

        val dayLabels = listOf("M", "T", "W", "T", "F", "S", "S")
        val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textMuted
            typeface = bodyFont(p, bold = false)
            textSize = 18f
            textAlign = Paint.Align.LEFT
        }
        val dayFm = dayPaint.fontMetrics
        for (r in 0..6) {
            val cy = gridTop + r * (cellH + cellGap) + cellH / 2f - (dayFm.ascent + dayFm.descent) / 2f
            canvas.drawText(dayLabels[r], labelLeft, cy, dayPaint)
        }

        val monthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textSecondary
            typeface = bodyFont(p, bold = true)
            textSize = 19f
            textAlign = Paint.Align.LEFT
        }

        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = bodyFont(p, bold = false)
            textSize = 14.5f
            textAlign = Paint.Align.CENTER
        }
        val numFm = numPaint.fontMetrics
        val todayRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (p.isPop) p.popCoral else p.accent
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }

        var lastMonth = -1
        for (col in 0 until weeks) {
            val colMonday = firstMonday.plusWeeks(col.toLong())
            val x = gridLeft + col * (cellW + cellGap)
            // Draw month label when month changes (or first column)
            val m = colMonday.monthValue
            if (col == 0 || m != lastMonth) {
                val monthLabel = colMonday.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
                canvas.drawText(
                    if (p.isCyber) monthLabel.uppercase() else monthLabel,
                    x,
                    gridTop - 16f,
                    monthPaint
                )
                lastMonth = m
            }
            for (row in 0..6) {
                val date = colMonday.plusDays(row.toLong())
                val epochDay = date.toEpochDay()
                val y = gridTop + row * (cellH + cellGap)
                val rect = RectF(x, y, x + cellW, y + cellH)
                val isFuture = epochDay > snap.todayEpochDay
                val isDone = !isFuture && snap.completedDays.contains(epochDay)
                val isToday = epochDay == snap.todayEpochDay

                if (isFuture) {
                    cellPaint.color = p.cellEmpty
                    cellPaint.alpha = 95
                } else if (isDone) {
                    cellPaint.color = when {
                        p.isPop && !p.isDark -> when (col % 4) {
                            0 -> p.popMint
                            1 -> p.popYellow
                            2 -> p.popPeriwinkle
                            else -> p.popCoral
                        }
                        else -> p.cellFilled
                    }
                    cellPaint.alpha = 255
                } else {
                    cellPaint.color = p.cellEmpty
                    cellPaint.alpha = 255
                }
                canvas.drawRoundRect(rect, cellRadius, cellRadius, cellPaint)

                if (isToday && !isDone) {
                    canvas.drawRoundRect(rect, cellRadius, cellRadius, todayRingPaint)
                }

                // Tiny day number inside each cell
                if (!isFuture) {
                    numPaint.color = when {
                        isDone && p.isPop && !p.isDark -> Color.parseColor("#141311")
                        isDone -> p.cellFilledText
                        else -> p.textMuted
                    }
                    val ny = rect.centerY() - (numFm.ascent + numFm.descent) / 2f
                    canvas.drawText(date.dayOfMonth.toString(), rect.centerX(), ny, numPaint)
                }
            }
        }
        return bmp
    }

    /** 2. Screen Time & Guardrail (4×1 wide rounded card) */
    fun renderScreenTime(context: Context, snap: WidgetSnapshot): Bitmap {
        ensureFonts(context)
        val p = palette(snap)
        val w = 960
        val h = 232
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawCardBackground(canvas, w.toFloat(), h.toFloat(), p)

        // Quiet "Screen time" label top-left
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textSecondary
            typeface = bodyFont(p, bold = false)
            textSize = 24f
        }
        canvas.drawText(if (p.isCyber) "SCREEN TIME" else "Screen time", 48f, 60f, labelPaint)

        // Minimal refresh icon top-right
        val rx = w - 68f
        val ry = 52f
        val refreshPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textSecondary
            style = Paint.Style.STROKE
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }
        val rr = 15f
        canvas.drawArc(RectF(rx - rr, ry - rr, rx + rr, ry + rr), -35f, 290f, false, refreshPaint)
        // Small arrowhead
        canvas.drawLine(rx + rr - 2f, ry - 11f, rx + rr + 6f, ry - 3f, refreshPaint)
        canvas.drawLine(rx + rr - 2f, ry - 11f, rx + rr - 9f, ry - 3f, refreshPaint)

        // Bold total screen time readout
        val totalText = if (!snap.usageGranted) {
            "Enable usage"
        } else {
            formatDuration(snap.screenTimeMinutes)
        }
        val bigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textPrimary
            typeface = if (p.isCyber) monoMediumTypeface else if (p.isPop) bricolageBoldTypeface else jakartaBoldTypeface
            textSize = if (!snap.usageGranted) 44f else 66f
        }
        canvas.drawText(totalText, 48f, 146f, bigPaint)

        // Thin guardrail bar & IG caption along bottom
        val barTop = 178f
        val barHeight = 10f
        val barLeft = 48f
        val barWidth = 540f
        val igFrac = if (snap.igLimitMinutes > 0) {
            (snap.igMinutes.toFloat() / snap.igLimitMinutes.toFloat()).coerceIn(0f, 1f)
        } else 0f
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.ringTrack
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + barWidth, barTop + barHeight), 5f, 5f, trackPaint)
        if (igFrac > 0.01f) {
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when {
                    p.isPop -> p.popCoral
                    snap.igMinutes >= snap.igLimitMinutes -> Color.parseColor("#D14F43")
                    else -> p.accent
                }
                style = Paint.Style.FILL
            }
            val fw = (barWidth * igFrac).coerceAtLeast(10f)
            canvas.drawRoundRect(RectF(barLeft, barTop, barLeft + fw, barTop + barHeight), 5f, 5f, fillPaint)
        }

        val igPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textSecondary
            typeface = bodyFont(p, bold = false)
            textSize = 23f
            textAlign = Paint.Align.RIGHT
        }
        val igCaption = "IG ${snap.igMinutes}m / ${snap.igLimitMinutes}m"
        canvas.drawText(igCaption, w - 48f, barTop + 12f, igPaint)

        return bmp
    }

    /** 3. Top 3 Priorities (4×2 wide rounded card) */
    fun renderTopThree(context: Context, snap: WidgetSnapshot): Bitmap {
        ensureFonts(context)
        val p = palette(snap)
        val w = 960
        val h = 440
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawCardBackground(canvas, w.toFloat(), h.toFloat(), p)

        // Header
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textPrimary
            typeface = displayFont(p)
            textSize = if (p.isCyber) 32f else if (p.isPop) 36f else 44f
        }
        canvas.drawText(if (p.isCyber) "TOP_03" else "Top 3", 48f, 70f, titlePaint)

        val doneCount = snap.topThreeTasks.count { it.isCompleted }
        val totalCount = snap.topThreeTasks.size
        val countPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textMuted
            typeface = bodyFont(p, bold = false)
            textSize = 23f
            textAlign = Paint.Align.RIGHT
        }
        if (totalCount > 0) {
            canvas.drawText("$doneCount/$totalCount", w - 48f, 64f, countPaint)
        }

        if (snap.topThreeTasks.isEmpty()) {
            val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = p.textSecondary
                typeface = bodyFont(p, bold = false)
                textSize = 30f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Pick today's 3 priorities", w / 2f, h / 2f + 16f, emptyPaint)
            return bmp
        }

        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.divider
            strokeWidth = 2f
        }
        val rowStart = 104f
        val rowH = 102f
        val checkX = 76f
        val checkR = 19f
        val titleMaxW = w - 180f

        snap.topThreeTasks.take(3).forEachIndexed { idx, task ->
            val topY = rowStart + idx * rowH
            val cy = topY + rowH / 2f
            if (idx > 0) {
                canvas.drawLine(48f, topY, w - 48f, topY, dividerPaint)
            }

            if (task.isCompleted) {
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = when {
                        p.isPop -> p.popMint
                        else -> p.accent
                    }
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(checkX, cy, checkR, fill)
                val tick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (p.isDark || p.isPop) Color.parseColor("#141311") else Color.WHITE
                    style = Paint.Style.STROKE
                    strokeWidth = 4.2f
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                canvas.drawLine(checkX - 7.5f, cy + 0.5f, checkX - 2f, cy + 6.5f, tick)
                canvas.drawLine(checkX - 2f, cy + 6.5f, checkX + 8.5f, cy - 6f, tick)
            } else {
                val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (p.isPop) p.popPeriwinkle else p.textMuted
                    style = Paint.Style.STROKE
                    strokeWidth = 3.2f
                }
                canvas.drawCircle(checkX, cy, checkR, ring)
            }

            val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (task.isCompleted) p.textMuted else p.textPrimary
                typeface = bodyFont(p, bold = !task.isCompleted)
                textSize = 31f
                isStrikeThruText = task.isCompleted
            }
            val ellipsized = TextUtils.ellipsize(task.title, tp, titleMaxW, TextUtils.TruncateAt.END).toString()
            val fm = tp.fontMetrics
            val ty = cy - (fm.ascent + fm.descent) / 2f
            canvas.drawText(ellipsized, 122f, ty, tp)
        }
        return bmp
    }

    /** 4. Daily Progress (2×2 square) */
    fun renderDailyProgress(context: Context, snap: WidgetSnapshot): Bitmap {
        ensureFonts(context)
        val p = palette(snap)
        val w = 480
        val h = 480
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawCardBackground(canvas, w.toFloat(), h.toFloat(), p)

        // Quiet title at top
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textSecondary
            typeface = bodyFont(p, bold = false)
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(if (p.isCyber) "PROGRESS" else "Today", w / 2f, 66f, titlePaint)

        // Crisp circular progress ring
        val cx = w / 2f
        val cy = 228f
        val radius = 112f
        val stroke = 24f
        val rect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.ringTrack
            style = Paint.Style.STROKE
            strokeWidth = stroke
        }
        canvas.drawArc(rect, 0f, 360f, false, trackPaint)

        val pct = snap.progressPercent.coerceIn(0, 100)
        if (pct > 0) {
            val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (p.isPop) p.popYellow else p.accent
                style = Paint.Style.STROKE
                strokeWidth = stroke
                strokeCap = if (p.isCyber) Paint.Cap.BUTT else Paint.Cap.ROUND
            }
            canvas.drawArc(rect, -90f, 360f * (pct / 100f), false, arcPaint)
        }

        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textPrimary
            typeface = if (p.isCyber) monoMediumTypeface else if (p.isPop) bricolageBoldTypeface else jakartaBoldTypeface
            textSize = 58f
            textAlign = Paint.Align.CENTER
        }
        val pctFm = pctPaint.fontMetrics
        canvas.drawText("$pct%", cx, cy - (pctFm.ascent + pctFm.descent) / 2f, pctPaint)

        // Tiny stat line underneath: focused min + tasks done
        val statPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textSecondary
            typeface = bodyFont(p, bold = false)
            textSize = 24f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "${snap.focusedMinutes}m · ${snap.tasksDoneCount}/${snap.tasksTotalCount} tasks",
            cx,
            418f,
            statPaint
        )
        return bmp
    }

    /** 5. Quick Capture Strip (4×1 slim floating pill) */
    fun renderQuickStrip(context: Context, snap: WidgetSnapshot): Bitmap {
        ensureFonts(context)
        val p = palette(snap)
        val w = 960
        val h = 168
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawCardBackground(canvas, w.toFloat(), h.toFloat(), p, radius = if (p.isCyber) 20f else h / 2f)

        val items = listOf("+ Task", "Focus", "Write", "Mood")
        val popDots = listOf(p.popPeriwinkle, p.popYellow, p.popMint, p.popCoral)
        val segW = w / 4f
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.divider
            strokeWidth = 2f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textPrimary
            typeface = bodyFont(p, bold = true)
            textSize = 23f
            textAlign = Paint.Align.CENTER
        }
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.textPrimary
            style = Paint.Style.STROKE
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        items.forEachIndexed { idx, label ->
            val cx = segW * idx + segW / 2f
            val iconY = 64f
            if (idx > 0) {
                canvas.drawLine(segW * idx, 42f, segW * idx, h - 42f, dividerPaint)
            }
            if (p.isPop) {
                val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = popDots[idx]
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(cx, iconY, 26f, dot)
            }
            val drawColor = if (p.isPop) Color.parseColor("#141311") else p.textPrimary
            iconPaint.color = drawColor
            when (idx) {
                0 -> { // + Task
                    canvas.drawLine(cx - 12f, iconY, cx + 12f, iconY, iconPaint)
                    canvas.drawLine(cx, iconY - 12f, cx, iconY + 12f, iconPaint)
                }
                1 -> { // Focus (minimal clock circle)
                    canvas.drawCircle(cx, iconY, 14f, iconPaint)
                    canvas.drawLine(cx, iconY, cx, iconY - 7f, iconPaint)
                    canvas.drawLine(cx, iconY, cx + 5f, iconY + 4f, iconPaint)
                }
                2 -> { // Write (minimal pencil diagonal)
                    canvas.drawLine(cx - 11f, iconY + 11f, cx + 9f, iconY - 9f, iconPaint)
                    canvas.drawLine(cx - 11f, iconY + 11f, cx - 5f, iconY + 12f, iconPaint)
                    canvas.drawLine(cx - 11f, iconY + 11f, cx - 12f, iconY + 5f, iconPaint)
                }
                3 -> { // Mood (minimal calm dot inside circle)
                    canvas.drawCircle(cx, iconY, 14f, iconPaint)
                    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = if (p.isPop) Color.parseColor("#141311") else p.accent
                        style = Paint.Style.FILL
                    }
                    canvas.drawCircle(cx, iconY, 5.5f, dotPaint)
                }
            }
            canvas.drawText(label, cx, 126f, labelPaint)
        }
        return bmp
    }

    private fun formatDuration(totalMinutes: Int): String {
        val hrs = totalMinutes / 60
        val mins = totalMinutes % 60
        return when {
            hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
            hrs > 0 -> "${hrs}h"
            else -> "${mins}m"
        }
    }
}
