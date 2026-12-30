package com.morningos.app.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.annotation.Keep
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min

@Keep
enum class JournalBlockType(val label: String) {
    BODY("Body"),
    TITLE("Title"),
    SUBTITLE("Subtitle"),
    HEADING("Heading"),
    QUOTE("Quote"),
    BULLET("Bullet"),
    NUMBERED("Numbered"),
    CHECKLIST("Checklist"),
    DIVIDER("Divider"),
    PHOTO("Photo")
}

@Keep
enum class JournalAlign {
    START, CENTER, END
}

@Keep
enum class SpanStyleType {
    BOLD,
    ITALIC,
    STRIKETHROUGH,
    UNDERLINE,
    WAVY_UNDERLINE,
    HIGHLIGHT,
    COLOR
}

@Keep
data class JournalSpan(
    val start: Int,
    val end: Int,
    val type: SpanStyleType,
    val colorKey: String = ""
)

@Keep
data class JournalBlock(
    val id: String = UUID.randomUUID().toString(),
    val type: JournalBlockType = JournalBlockType.BODY,
    val text: String = "",
    val spans: List<JournalSpan> = emptyList(),
    val indent: Int = 0,
    val align: JournalAlign = JournalAlign.START,
    val checked: Boolean = false,
    val photoPath: String = "",
    val fontScaleStep: Int = 0 // -1..2
)

/**
 * Muted editorial color palette for text colors & soft highlights.
 * Tasteful across AMOLED, Dark, and Light themes.
 */
object JournalColors {
    val KEYS = listOf("default", "accent", "olive", "amber", "mauve", "blue", "coral", "muted")

    fun resolveText(
        key: String,
        defaultInk: Color,
        accent: Color,
        mutedInk: Color,
        isDark: Boolean
    ): Color = when (key) {
        "accent" -> accent
        "olive" -> if (isDark) Color(0xFF9EB091) else Color(0xFF5D6F52)
        "amber" -> if (isDark) Color(0xFFD8AE70) else Color(0xFF9A6F2E)
        "mauve" -> if (isDark) Color(0xFFB5A0C2) else Color(0xFF735E80)
        "blue" -> if (isDark) Color(0xFF8AA8C4) else Color(0xFF4F6C87)
        "coral" -> if (isDark) Color(0xFFD48D80) else Color(0xFF9E574B)
        "muted" -> mutedInk
        else -> defaultInk
    }

    fun resolveHighlight(
        key: String,
        accent: Color,
        isDark: Boolean
    ): Color {
        val alpha = if (isDark) 0.28f else 0.24f
        val base = when (key) {
            "olive" -> Color(0xFF8EA382)
            "amber" -> Color(0xFFD8AE70)
            "mauve" -> Color(0xFFB5A0C2)
            "blue" -> Color(0xFF8AA8C4)
            "coral" -> Color(0xFFD48D80)
            else -> accent
        }
        return base.copy(alpha = alpha)
    }
}

/**
 * Versioned rich block document encoder/decoder stored inside JournalEntryEntity.content.
 * - Zero Room migration risk (existing entries remain untouched).
 * - Automatically converts legacy plain text / Markdown entries (stripping raw ** stars).
 */
object JournalDocument {
    private const val PREFIX = "__MOS_DOC_V1__:"

    fun isEncoded(raw: String): Boolean = raw.startsWith(PREFIX)

    fun encode(blocks: List<JournalBlock>): String {
        val safeBlocks = blocks.ifEmpty { listOf(JournalBlock()) }
        val arr = JSONArray()
        safeBlocks.forEach { b ->
            val o = JSONObject().apply {
                put("id", b.id)
                put("t", b.type.name)
                put("x", b.text)
                if (b.indent != 0) put("i", b.indent.coerceIn(0, 4))
                if (b.align != JournalAlign.START) put("a", b.align.name)
                if (b.checked) put("c", true)
                if (b.photoPath.isNotEmpty()) put("p", b.photoPath)
                if (b.fontScaleStep != 0) put("f", b.fontScaleStep.coerceIn(-1, 2))
                if (b.spans.isNotEmpty()) {
                    val sArr = JSONArray()
                    b.spans.forEach { s ->
                        val cs = s.start.coerceIn(0, b.text.length)
                        val ce = s.end.coerceIn(cs, b.text.length)
                        if (ce > cs) {
                            sArr.put(JSONObject().apply {
                                put("s", cs)
                                put("e", ce)
                                put("k", s.type.name)
                                if (s.colorKey.isNotEmpty()) put("v", s.colorKey)
                            })
                        }
                    }
                    if (sArr.length() > 0) put("sp", sArr)
                }
            }
            arr.put(o)
        }
        return PREFIX + arr.toString()
    }

    fun decode(raw: String): List<JournalBlock> {
        if (raw.isBlank()) return listOf(JournalBlock())
        if (raw.startsWith(PREFIX)) {
            val json = raw.removePrefix(PREFIX)
            val parsed = runCatching {
                val arr = JSONArray(json)
                val out = mutableListOf<JournalBlock>()
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val text = o.optString("x", "")
                    val type = JournalBlockType.entries.firstOrNull { it.name == o.optString("t") }
                        ?: JournalBlockType.BODY
                    val align = JournalAlign.entries.firstOrNull { it.name == o.optString("a") }
                        ?: JournalAlign.START
                    val spans = mutableListOf<JournalSpan>()
                    val sArr = o.optJSONArray("sp")
                    if (sArr != null) {
                        for (j in 0 until sArr.length()) {
                            val so = sArr.optJSONObject(j) ?: continue
                            val st = SpanStyleType.entries.firstOrNull { it.name == so.optString("k") } ?: continue
                            val s = so.optInt("s", 0).coerceIn(0, text.length)
                            val e = so.optInt("e", 0).coerceIn(s, text.length)
                            if (e > s) {
                                spans.add(JournalSpan(s, e, st, so.optString("v", "")))
                            }
                        }
                    }
                    out.add(
                        JournalBlock(
                            id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                            type = type,
                            text = text,
                            spans = spans,
                            indent = o.optInt("i", 0).coerceIn(0, 4),
                            align = align,
                            checked = o.optBoolean("c", false),
                            photoPath = o.optString("p", ""),
                            fontScaleStep = o.optInt("f", 0).coerceIn(-1, 2)
                        )
                    )
                }
                out
            }.getOrNull()
            if (!parsed.isNullOrEmpty()) return parsed
        }
        return parseLegacyMarkdown(raw)
    }

    /**
     * Converts legacy plain text / Markdown entries cleanly into rich blocks with no raw ** stars.
     */
    private fun parseLegacyMarkdown(raw: String): List<JournalBlock> {
        val lines = raw.replace("\r\n", "\n").split("\n")
        val out = mutableListOf<JournalBlock>()
        for (line in lines) {
            val trimmed = line.trim()
            when {
                trimmed == "—" || trimmed == "---" || trimmed == "***" -> {
                    out.add(JournalBlock(type = JournalBlockType.DIVIDER))
                }
                trimmed.startsWith("### ") -> {
                    val (t, s) = parseInlineBoldItalic(trimmed.removePrefix("### "))
                    out.add(JournalBlock(type = JournalBlockType.SUBTITLE, text = t, spans = s))
                }
                trimmed.startsWith("## ") -> {
                    val (t, s) = parseInlineBoldItalic(trimmed.removePrefix("## "))
                    out.add(JournalBlock(type = JournalBlockType.HEADING, text = t, spans = s))
                }
                trimmed.startsWith("# ") -> {
                    val (t, s) = parseInlineBoldItalic(trimmed.removePrefix("# "))
                    out.add(JournalBlock(type = JournalBlockType.TITLE, text = t, spans = s))
                }
                trimmed.startsWith("> ") -> {
                    val (t, s) = parseInlineBoldItalic(trimmed.removePrefix("> "))
                    out.add(JournalBlock(type = JournalBlockType.QUOTE, text = t, spans = s))
                }
                trimmed.startsWith("[x] ", ignoreCase = true) -> {
                    val (t, s) = parseInlineBoldItalic(trimmed.drop(4))
                    out.add(JournalBlock(type = JournalBlockType.CHECKLIST, text = t, spans = s, checked = true))
                }
                trimmed.startsWith("[ ] ") -> {
                    val (t, s) = parseInlineBoldItalic(trimmed.drop(4))
                    out.add(JournalBlock(type = JournalBlockType.CHECKLIST, text = t, spans = s, checked = false))
                }
                trimmed.startsWith("• ") || trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    val (t, s) = parseInlineBoldItalic(trimmed.drop(2))
                    out.add(JournalBlock(type = JournalBlockType.BULLET, text = t, spans = s))
                }
                Regex("^\\d+\\.\\s+").containsMatchIn(trimmed) -> {
                    val body = trimmed.replaceFirst(Regex("^\\d+\\.\\s+"), "")
                    val (t, s) = parseInlineBoldItalic(body)
                    out.add(JournalBlock(type = JournalBlockType.NUMBERED, text = t, spans = s))
                }
                else -> {
                    val (t, s) = parseInlineBoldItalic(line)
                    out.add(JournalBlock(type = JournalBlockType.BODY, text = t, spans = s))
                }
            }
        }
        return out.ifEmpty { listOf(JournalBlock()) }
    }

    private fun parseInlineBoldItalic(input: String): Pair<String, List<JournalSpan>> {
        if (!input.contains('*') && !input.contains("~~")) return input to emptyList()
        val sb = StringBuilder()
        val spans = mutableListOf<JournalSpan>()
        var i = 0
        while (i < input.length) {
            if (input.startsWith("**", i)) {
                val close = input.indexOf("**", i + 2)
                if (close > i + 2) {
                    val s = sb.length
                    sb.append(input.substring(i + 2, close))
                    spans.add(JournalSpan(s, sb.length, SpanStyleType.BOLD))
                    i = close + 2
                    continue
                }
            }
            if (input.startsWith("~~", i)) {
                val close = input.indexOf("~~", i + 2)
                if (close > i + 2) {
                    val s = sb.length
                    sb.append(input.substring(i + 2, close))
                    spans.add(JournalSpan(s, sb.length, SpanStyleType.STRIKETHROUGH))
                    i = close + 2
                    continue
                }
            }
            if (input[i] == '*') {
                val close = input.indexOf('*', i + 1)
                if (close > i + 1) {
                    val s = sb.length
                    sb.append(input.substring(i + 1, close))
                    spans.add(JournalSpan(s, sb.length, SpanStyleType.ITALIC))
                    i = close + 1
                    continue
                }
            }
            sb.append(input[i])
            i++
        }
        return sb.toString() to spans
    }

    fun plainText(raw: String): String {
        if (raw.isBlank()) return ""
        val blocks = decode(raw)
        return blocks.mapNotNull { b ->
            when (b.type) {
                JournalBlockType.DIVIDER -> null
                JournalBlockType.PHOTO -> "[Photo]"
                JournalBlockType.CHECKLIST -> if (b.text.isNotBlank()) "${if (b.checked) "☑" else "☐"} ${b.text}" else null
                JournalBlockType.BULLET -> if (b.text.isNotBlank()) "• ${b.text}" else null
                else -> b.text.takeIf { it.isNotBlank() }
            }
        }.joinToString("\n")
    }

    fun previewText(raw: String, gratitude: String, reflection: String): String {
        val main = plainText(raw).replace("[Photo]", "").replace("\n", " ").trim()
        return main.ifBlank {
            gratitude.trim().ifBlank { reflection.trim() }
        }
    }

    fun wordCount(title: String, rawContent: String, gratitude: String, reflection: String): Int {
        val body = plainText(rawContent).replace("[Photo]", "")
        val combined = "$title $body $gratitude $reflection".trim()
        if (combined.isEmpty()) return 0
        return combined.split(Regex("\\s+")).count { it.isNotBlank() }
    }

    fun hasMeaningfulContent(
        title: String,
        blocks: List<JournalBlock>,
        gratitude: String,
        reflection: String
    ): Boolean {
        if (title.isNotBlank() || gratitude.isNotBlank() || reflection.isNotBlank()) return true
        return blocks.any { b ->
            b.type == JournalBlockType.DIVIDER ||
                (b.type == JournalBlockType.PHOTO && b.photoPath.isNotBlank()) ||
                b.text.isNotBlank()
        }
    }

    /**
     * Adjusts span offsets smoothly when text is inserted or deleted inside a block.
     */
    fun adjustSpansOnEdit(spans: List<JournalSpan>, oldText: String, newText: String): List<JournalSpan> {
        if (spans.isEmpty() || oldText == newText) return spans
        var prefix = 0
        val minLen = min(oldText.length, newText.length)
        while (prefix < minLen && oldText[prefix] == newText[prefix]) prefix++

        var suffix = 0
        while (suffix < minLen - prefix &&
            oldText[oldText.length - 1 - suffix] == newText[newText.length - 1 - suffix]
        ) suffix++

        val oldEnd = oldText.length - suffix
        val newEnd = newText.length - suffix
        val delta = newEnd - oldEnd

        return spans.mapNotNull { sp ->
            val s = sp.start
            val e = sp.end
            val (ns, ne) = when {
                e <= prefix -> s to e
                s >= oldEnd -> (s + delta) to (e + delta)
                s <= prefix && e >= oldEnd -> s to (e + delta)
                s < prefix && e > prefix && e <= oldEnd -> s to prefix
                s >= prefix && s < oldEnd && e > oldEnd -> newEnd to (e + delta)
                else -> return@mapNotNull null
            }
            val cs = ns.coerceIn(0, newText.length)
            val ce = ne.coerceIn(cs, newText.length)
            if (ce > cs) sp.copy(start = cs, end = ce) else null
        }
    }

    /**
     * Toggles a span style over [selStart, selEnd). For COLOR/HIGHLIGHT, replaces existing value
     * or removes if already set to the same colorKey.
     */
    fun toggleSpan(
        spans: List<JournalSpan>,
        selStart: Int,
        selEnd: Int,
        type: SpanStyleType,
        colorKey: String = ""
    ): List<JournalSpan> {
        val start = min(selStart, selEnd)
        val end = max(selStart, selEnd)
        if (end <= start) return spans

        val sameType = spans.filter { it.type == type }
        val others = spans.filter { it.type != type }
        val isColorType = type == SpanStyleType.COLOR || type == SpanStyleType.HIGHLIGHT

        val fullyCovered = if (isColorType) {
            sameType.any { it.start <= start && it.end >= end && it.colorKey == colorKey }
        } else {
            sameType.any { it.start <= start && it.end >= end }
        }

        val updatedSame = mutableListOf<JournalSpan>()
        for (sp in sameType) {
            if (sp.end <= start || sp.start >= end) {
                updatedSame.add(sp)
            } else {
                if (sp.start < start) updatedSame.add(sp.copy(end = start))
                if (sp.end > end) updatedSame.add(sp.copy(start = end))
            }
        }
        if (!fullyCovered && !(type == SpanStyleType.COLOR && colorKey == "default")) {
            updatedSame.add(JournalSpan(start, end, type, colorKey))
        }
        return (others + updatedSame.sortedBy { it.start })
    }

    fun hasStyleInRange(spans: List<JournalSpan>, selStart: Int, selEnd: Int, type: SpanStyleType): Boolean {
        val start = min(selStart, selEnd)
        val end = max(selStart, selEnd)
        if (end <= start) return false
        return spans.any { it.type == type && it.start < end && it.end > start }
    }

    fun toAnnotatedString(
        text: String,
        spans: List<JournalSpan>,
        defaultInk: Color,
        accent: Color,
        mutedInk: Color,
        isDark: Boolean
    ): AnnotatedString {
        if (spans.isEmpty() || text.isEmpty()) return AnnotatedString(text)
        val builder = AnnotatedString.Builder(text)
        spans.forEach { sp ->
            val s = sp.start.coerceIn(0, text.length)
            val e = sp.end.coerceIn(s, text.length)
            if (e <= s) return@forEach
            val style = when (sp.type) {
                SpanStyleType.BOLD -> SpanStyle(fontWeight = FontWeight.Bold)
                SpanStyleType.ITALIC -> SpanStyle(fontStyle = FontStyle.Italic)
                SpanStyleType.STRIKETHROUGH -> SpanStyle(textDecoration = TextDecoration.LineThrough)
                SpanStyleType.UNDERLINE -> SpanStyle(textDecoration = TextDecoration.Underline)
                SpanStyleType.WAVY_UNDERLINE -> SpanStyle() // Rendered smoothly via Canvas sine wave
                SpanStyleType.HIGHLIGHT -> SpanStyle(
                    background = JournalColors.resolveHighlight(sp.colorKey, accent, isDark)
                )
                SpanStyleType.COLOR -> SpanStyle(
                    color = JournalColors.resolveText(sp.colorKey, defaultInk, accent, mutedInk, isDark)
                )
            }
            builder.addStyle(style, s, e)
        }
        return builder.toAnnotatedString()
    }
}

/**
 * Copies picked gallery photos into internal app storage (resized to <= 1600px JPEG)
 * so Journal entries stay lightweight, offline-safe, and never break if the user deletes the original.
 */
object JournalPhotoStorage {
    private const val DIR_NAME = "journal_photos"
    private const val MAX_DIM_PX = 1600

    fun importFromUri(context: Context, uri: Uri): String? {
        return runCatching {
            val dir = File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }
            val outFile = File(dir, "${UUID.randomUUID()}.jpg")

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val rawW = bounds.outWidth
            val rawH = bounds.outHeight
            if (rawW <= 0 || rawH <= 0) return null

            var sample = 1
            while (rawW / sample > MAX_DIM_PX || rawH / sample > MAX_DIM_PX) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            val rotation = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                } ?: 0f
            }.getOrDefault(0f)

            val finalBitmap = if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else decoded

            FileOutputStream(outFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 84, fos)
            }
            finalBitmap.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    fun deleteQuietly(path: String) {
        if (path.isBlank()) return
        runCatching {
            val f = File(path)
            if (f.exists()) f.delete()
        }
    }
}
