package com.morningos.app.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.Keep
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatAlignLeft
import androidx.compose.material.icons.automirrored.outlined.FormatAlignRight
import androidx.compose.material.icons.automirrored.outlined.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.outlined.FormatIndentIncrease
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FormatAlignCenter
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatColorText
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.FormatStrikethrough
import androidx.compose.material.icons.outlined.FormatUnderlined
import androidx.compose.material.icons.outlined.HorizontalRule
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.ShortText
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.morningos.app.data.local.JournalAlign
import com.morningos.app.data.local.JournalBlock
import com.morningos.app.data.local.JournalBlockType
import com.morningos.app.data.local.JournalColors
import com.morningos.app.data.local.JournalDocument
import com.morningos.app.data.local.JournalSpan
import com.morningos.app.data.local.SpanStyleType
import com.morningos.app.ui.components.HairlineDivider
import com.morningos.app.ui.components.MorningHaptics
import com.morningos.app.ui.components.cyberReticles
import com.morningos.app.ui.theme.JetBrainsMono
import com.morningos.app.ui.theme.MorningTheme
import com.morningos.app.ui.theme.OnAccentCharcoal
import com.morningos.app.ui.theme.PopButterYellow
import com.morningos.app.ui.theme.PopCoralPink
import com.morningos.app.ui.theme.PopMint
import com.morningos.app.ui.theme.PopPeriwinkle
import com.morningos.app.ui.theme.PopSoftTangerine
import com.morningos.app.ui.theme.tabular
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.PI
import kotlin.math.sin

@Keep
enum class JournalSlashCommand(
    val label: String,
    val group: String,
    val icon: ImageVector
) {
    TITLE("Title", "Text styles", Icons.Outlined.Title),
    SUBTITLE("Subtitle", "Text styles", Icons.Outlined.ShortText),
    HEADING("Heading", "Text styles", Icons.Outlined.Title),
    BODY("Body", "Text styles", Icons.Outlined.ShortText),
    QUOTE("Quote / Note", "Text styles", Icons.Outlined.FormatQuote),
    BULLET("Bulleted list", "Lists & spacing", Icons.AutoMirrored.Outlined.FormatListBulleted),
    NUMBERED("Numbered list", "Lists & spacing", Icons.Outlined.FormatListNumbered),
    CHECKLIST("Checklist", "Lists & spacing", Icons.Outlined.CheckBox),
    INDENT_INC("Increase indent", "Lists & spacing", Icons.AutoMirrored.Outlined.FormatIndentIncrease),
    INDENT_DEC("Decrease indent", "Lists & spacing", Icons.AutoMirrored.Outlined.FormatIndentDecrease),
    ALIGN_LEFT("Align left", "Alignment", Icons.AutoMirrored.Outlined.FormatAlignLeft),
    ALIGN_CENTER("Align center", "Alignment", Icons.Outlined.FormatAlignCenter),
    ALIGN_RIGHT("Align right", "Alignment", Icons.AutoMirrored.Outlined.FormatAlignRight),
    DIVIDER("Divider", "Extras", Icons.Outlined.HorizontalRule),
    PHOTO("Photo", "Extras", Icons.Outlined.Image)
}

object JournalRecentCommands {
    private const val PREF = "morningos_journal_recent_cmds"
    private const val KEY = "recent"

    fun load(context: Context): List<JournalSlashCommand> {
        val raw = context.applicationContext
            .getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .getString(KEY, "")
            .orEmpty()
        return raw.split(",")
            .mapNotNull { name -> JournalSlashCommand.entries.firstOrNull { it.name == name } }
            .distinct()
            .take(4)
    }

    fun record(context: Context, cmd: JournalSlashCommand): List<JournalSlashCommand> {
        val updated = (listOf(cmd) + load(context).filterNot { it == cmd }).take(4)
        context.applicationContext
            .getSharedPreferences(PREF, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, updated.joinToString(",") { it.name })
            .apply()
        return updated
    }
}

fun JournalBlock.textAlign(): TextAlign = when (align) {
    JournalAlign.START -> TextAlign.Start
    JournalAlign.CENTER -> TextAlign.Center
    JournalAlign.END -> TextAlign.End
}

@Composable
fun journalBlockTextStyle(block: JournalBlock): TextStyle {
    val scale = when (block.fontScaleStep.coerceIn(-1, 2)) {
        -1 -> 0.90f
        1 -> 1.12f
        2 -> 1.26f
        else -> 1.0f
    }
    val base = when (block.type) {
        JournalBlockType.TITLE -> MaterialTheme.typography.headlineMedium.copy(
            fontFamily = MorningTheme.displayFont,
            fontSize = (26f * scale).sp,
            lineHeight = (33f * scale).sp,
            fontWeight = FontWeight.SemiBold
        )
        JournalBlockType.SUBTITLE -> MaterialTheme.typography.titleLarge.copy(
            fontSize = (19f * scale).sp,
            lineHeight = (26f * scale).sp,
            fontWeight = FontWeight.Medium
        )
        JournalBlockType.HEADING -> MaterialTheme.typography.titleLarge.copy(
            fontSize = (20.5f * scale).sp,
            lineHeight = (28f * scale).sp,
            fontWeight = FontWeight.SemiBold
        )
        JournalBlockType.QUOTE -> MaterialTheme.typography.bodyLarge.copy(
            fontSize = (16f * scale).sp,
            lineHeight = (25f * scale).sp,
            fontStyle = FontStyle.Italic
        )
        else -> MaterialTheme.typography.bodyLarge.copy(
            fontSize = (16.5f * scale).sp,
            lineHeight = (26f * scale).sp
        )
    }
    val color = when {
        block.type == JournalBlockType.CHECKLIST && block.checked -> MorningTheme.colors.textMuted
        block.type == JournalBlockType.SUBTITLE -> MorningTheme.colors.textSecondary
        block.type == JournalBlockType.QUOTE -> MorningTheme.colors.textSecondary
        else -> MorningTheme.colors.textPrimary
    }
    val decoration = if (block.type == JournalBlockType.CHECKLIST && block.checked) {
        TextDecoration.LineThrough
    } else TextDecoration.None
    return base.copy(
        color = color,
        textAlign = block.textAlign(),
        textDecoration = decoration
    )
}

fun computeListNumbers(blocks: List<JournalBlock>): Map<String, Int> {
    val result = mutableMapOf<String, Int>()
    val counters = IntArray(6)
    var inNumbered = false
    for (b in blocks) {
        if (b.type == JournalBlockType.NUMBERED) {
            val lvl = b.indent.coerceIn(0, 4)
            counters[lvl] = if (inNumbered) counters[lvl] + 1 else 1
            for (k in (lvl + 1) until counters.size) counters[k] = 0
            result[b.id] = counters[lvl]
            inNumbered = true
        } else {
            inNumbered = false
            counters.fill(0)
        }
    }
    return result
}

/**
 * Draws a subtle sinusoidal wavy underline under every WAVY_UNDERLINE span.
 */
fun Modifier.wavyUnderlineOverlay(
    spans: List<JournalSpan>,
    layoutResultProvider: () -> TextLayoutResult?,
    color: Color
): Modifier = drawWithContent {
    drawContent()
    val wavySpans = spans.filter { it.type == SpanStyleType.WAVY_UNDERLINE }
    if (wavySpans.isEmpty()) return@drawWithContent
    val res = layoutResultProvider() ?: return@drawWithContent
    val textLen = res.layoutInput.text.length
    val amp = 1.3.dp.toPx()
    val wavelength = 6.dp.toPx()
    val strokePx = 1.1.dp.toPx()

    wavySpans.forEach { sp ->
        val s = sp.start.coerceIn(0, textLen)
        val e = sp.end.coerceIn(s, textLen)
        if (e <= s) return@forEach
        val firstLine = res.getLineForOffset(s)
        val lastLine = res.getLineForOffset((e - 1).coerceAtLeast(s))
        for (line in firstLine..lastLine) {
            val lineStartOff = res.getLineStart(line)
            val lineEndOff = res.getLineEnd(line, visibleEnd = true).coerceAtLeast(lineStartOff)
            val segStart = s.coerceIn(lineStartOff, lineEndOff)
            val segEnd = e.coerceIn(segStart, lineEndOff)
            if (segEnd <= segStart) continue
            val startX = res.getHorizontalPosition(segStart, usePrimaryDirection = true)
            val endX = if (segEnd == lineEndOff) res.getLineRight(line) else res.getHorizontalPosition(segEnd, usePrimaryDirection = true)
            val baseY = res.getLineBottom(line) - 1.5.dp.toPx()
            if (endX <= startX + 1f) continue
            val path = Path()
            var x = startX
            path.moveTo(x, baseY)
            while (x <= endX) {
                val y = baseY + sin(((x - startX) / wavelength) * 2.0 * PI).toFloat() * amp
                path.lineTo(x, y)
                x += 1.8.dp.toPx()
            }
            drawPath(path, color = color.copy(alpha = 0.78f), style = Stroke(width = strokePx, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun JournalChecklistBox(
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = MorningTheme.colors.accent
    val bg by animateColorAsState(if (checked) accent else Color.Transparent, tween(180), label = "jCheckBg")
    val border by animateColorAsState(
        if (checked) accent else MorningTheme.colors.textMuted.copy(alpha = 0.75f),
        tween(180),
        label = "jCheckBorder"
    )
    Box(
        modifier = modifier
            .size(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(bg)
                .border(1.4.dp, border, RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Checked",
                    tint = OnAccentCharcoal,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun JournalPhotoBlockView(
    photoPath: String,
    editable: Boolean,
    onRemove: (() -> Unit)? = null
) {
    var showRemoveConfirm by remember { mutableStateOf(false) }
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = photoPath) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val f = File(photoPath)
                if (!f.exists()) null else BitmapFactory.decodeFile(f.absolutePath)
            }.getOrNull()
        }
    }
    val bmp = bitmap
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MorningTheme.colors.surface)
            .border(0.75.dp, MorningTheme.colors.border.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
            .then(
                if (editable && onRemove != null) {
                    Modifier.combinedClickable(
                        onClick = { showRemoveConfirm = true },
                        onLongClick = { showRemoveConfirm = true }
                    )
                } else Modifier
            )
    ) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Attached journal photo",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth()
            )
            if (editable && onRemove != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable { showRemoveConfirm = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Remove photo",
                        tint = Color(0xFFF2F0EA),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Image, contentDescription = null, tint = MorningTheme.colors.textMuted, modifier = Modifier.size(18.dp))
                    Text("Photo unavailable", style = MaterialTheme.typography.bodySmall, color = MorningTheme.colors.textMuted)
                }
            }
        }
    }

    if (showRemoveConfirm && onRemove != null) {
        AlertDialog(
            onDismissRequest = { showRemoveConfirm = false },
            title = { Text("Remove this photo?") },
            text = { Text("This removes the attached image from this entry.") },
            confirmButton = {
                TextButton(onClick = {
                    showRemoveConfirm = false
                    onRemove()
                }) {
                    Text("Remove", color = MorningTheme.colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

/**
 * Compact floating selection formatting pill: Bold, Highlight, Underline, Text color.
 */
@Composable
fun JournalSelectionPill(
    boldActive: Boolean,
    highlightActive: Boolean,
    underlineActive: Boolean,
    onToggleBold: () -> Unit,
    onToggleHighlight: () -> Unit,
    onToggleUnderline: () -> Unit,
    onPickColor: (String) -> Unit
) {
    var showColors by remember { mutableStateOf(false) }
    val isDark = MorningTheme.colors.isDark
    val accent = MorningTheme.colors.accent
    val pillBg = if (isDark) Color(0xFF1D1C22) else Color(0xFFFFFFFF)
    val pillBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = pillBg,
        border = BorderStroke(0.85.dp, pillBorder),
        shadowElevation = if (MorningTheme.colors.isAmoled) 0.dp else 4.dp
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SelectionPillButton("B", boldActive, FontWeight.Bold, onToggleBold)
                SelectionPillButton("Hi", highlightActive, FontWeight.SemiBold, onToggleHighlight)
                SelectionPillButton("U", underlineActive, FontWeight.Medium, onToggleUnderline, underline = true)
                IconButton(
                    onClick = { showColors = !showColors },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FormatColorText,
                        contentDescription = "Text color",
                        tint = if (showColors) accent else MorningTheme.colors.textPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            AnimatedVisibility(visible = showColors) {
                Row(
                    modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    JournalColors.KEYS.forEach { key ->
                        val swatch = JournalColors.resolveText(
                            key = key,
                            defaultInk = MorningTheme.colors.textPrimary,
                            accent = accent,
                            mutedInk = MorningTheme.colors.textMuted,
                            isDark = isDark
                        )
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(1.dp, pillBorder, CircleShape)
                                .clickable {
                                    onPickColor(key)
                                    showColors = false
                                }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionPillButton(
    label: String,
    active: Boolean,
    weight: FontWeight,
    onClick: () -> Unit,
    underline: Boolean = false
) {
    val accent = MorningTheme.colors.accent
    Box(
        modifier = Modifier
            .height(30.dp)
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) accent.copy(alpha = 0.24f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = weight,
                textDecoration = if (underline) TextDecoration.Underline else TextDecoration.None
            ),
            color = if (active) accent else MorningTheme.colors.textPrimary
        )
    }
}

/**
 * Floating "/" quick command menu with Recently used section at the top.
 */
@Composable
fun JournalSlashMenu(
    query: String,
    recent: List<JournalSlashCommand>,
    onSelect: (JournalSlashCommand) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = MorningTheme.colors.isDark
    val bg = if (isDark) Color(0xFF19181D) else Color(0xFFFFFFFF)
    val border = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.09f)
    val cleanQ = query.trim().lowercase()
    val filtered = remember(cleanQ) {
        if (cleanQ.isEmpty()) JournalSlashCommand.entries
        else JournalSlashCommand.entries.filter {
            it.label.lowercase().contains(cleanQ) || it.group.lowercase().contains(cleanQ)
        }
    }
    val groups = remember(filtered) { filtered.groupBy { it.group } }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(0.85.dp, border),
        shadowElevation = if (MorningTheme.colors.isAmoled) 0.dp else 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 260.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (cleanQ.isEmpty()) "QUICK INSERT" else "MATCHING \"/$cleanQ\"",
                    style = MaterialTheme.typography.labelSmall,
                    color = MorningTheme.colors.textMuted
                )
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = "Close menu",
                    tint = MorningTheme.colors.textMuted,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable(onClick = onDismiss)
                )
            }
            if (cleanQ.isEmpty() && recent.isNotEmpty()) {
                Text(
                    text = "Recently used",
                    style = MaterialTheme.typography.labelSmall,
                    color = MorningTheme.colors.accent,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
                recent.forEach { cmd ->
                    SlashCommandRow(cmd = cmd, onClick = { onSelect(cmd) })
                }
                HairlineDivider(Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
            }
            if (filtered.isEmpty()) {
                Text(
                    text = "No matching commands",
                    style = MaterialTheme.typography.bodySmall,
                    color = MorningTheme.colors.textMuted,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            } else {
                groups.forEach { (groupName, cmds) ->
                    Text(
                        text = groupName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MorningTheme.colors.textMuted,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                    cmds.forEach { cmd ->
                        SlashCommandRow(cmd = cmd, onClick = { onSelect(cmd) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SlashCommandRow(
    cmd: JournalSlashCommand,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = cmd.icon,
            contentDescription = null,
            tint = MorningTheme.colors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = cmd.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MorningTheme.colors.textPrimary
        )
    }
}

/**
 * Floating M3 Expressive Journal formatting capsule:
 * - Lifts cleanly off all edges above the soft keyboard or gesture bar.
 * - Tucks gracefully to the bottom-right as a compact chip while actively typing.
 * - Expands back with a soft spring & staggered icon pop when tapped, paused, or selecting text.
 * - Morphs smoothly into an unobstructed Quick Format row (`B`, `I`, `U`, `Hi`, `Color`, `More`)
 *   whenever text is selected so Android's system Cut/Copy/Paste/Translate menu never covers it.
 */
@Composable
fun JournalBottomToolbar(
    formatDrawerOpen: Boolean,
    activeBlockType: JournalBlockType = JournalBlockType.BODY,
    tucked: Boolean = false,
    onExpandFromTuck: () -> Unit = {},
    voiceListening: Boolean = false,
    hasRichSelection: Boolean = false,
    hasPlainSelection: Boolean = false,
    boldActive: Boolean = false,
    italicActive: Boolean = false,
    underlineActive: Boolean = false,
    highlightActive: Boolean = false,
    onToggleBold: () -> Unit = {},
    onToggleItalic: () -> Unit = {},
    onToggleUnderline: () -> Unit = {},
    onToggleHighlight: () -> Unit = {},
    onPickColor: (String) -> Unit = {},
    onCut: () -> Unit = {},
    onCopy: () -> Unit = {},
    onPaste: () -> Unit = {},
    onSelectAll: () -> Unit = {},
    onToggleFormatDrawer: () -> Unit,
    onInsertChecklist: () -> Unit,
    onToggleBullet: () -> Unit,
    onToggleNumbered: () -> Unit,
    onVoiceInput: () -> Unit,
    onInsertDivider: () -> Unit,
    onInsertQuote: () -> Unit,
    onInsertPhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val isDark = MorningTheme.colors.isDark
    val isAmoled = MorningTheme.colors.isAmoled
    val isPop = MorningTheme.isPop
    val isCyber = MorningTheme.isCyber
    val accent = MorningTheme.colors.accent

    var showInsertMenu by remember { mutableStateOf(false) }
    var showListMenu by remember { mutableStateOf(false) }
    var showColorStrip by remember { mutableStateOf(false) }
    var showClipMenu by remember { mutableStateOf(false) }

    // Close transient popups if toolbar tucks or selection clears
    LaunchedEffect(tucked, hasRichSelection, hasPlainSelection) {
        if (tucked) {
            showInsertMenu = false
            showListMenu = false
        }
        if (!hasRichSelection) {
            showColorStrip = false
        }
        if (!hasRichSelection && !hasPlainSelection) {
            showClipMenu = false
        }
    }

    // Track toolbar mode: 0 = Tucked Chip, 1 = Full Floating Tools, 2 = Quick Format (Rich), 3 = Clipboard (Plain)
    val mode = when {
        hasRichSelection -> 2
        hasPlainSelection -> 3
        tucked -> 0
        else -> 1
    }

    // Stagger pulse when returning from tucked chip to full bar
    var expandTick by remember { mutableStateOf(0) }
    var wasTucked by remember { mutableStateOf(tucked) }
    LaunchedEffect(tucked) {
        if (wasTucked && !tucked) expandTick++
        wasTucked = tucked
    }

    val capsuleShape = when {
        isCyber -> CutCornerShape(10.dp)
        isPop -> RoundedCornerShape(22.dp)
        else -> RoundedCornerShape(999.dp)
    }
    val capsuleBg = when {
        isCyber && isAmoled -> Color(0xFF0E1117).copy(alpha = 0.96f)
        isCyber && isDark -> Color(0xFF151921).copy(alpha = 0.96f)
        isCyber -> Color(0xFFF3F5F8).copy(alpha = 0.97f)
        isPop && isAmoled -> Color(0xFF17161C)
        isPop && isDark -> Color(0xFF1E1D24)
        isPop -> Color(0xFFFFFFFF)
        isAmoled -> Color(0xFF18171C).copy(alpha = 0.96f)
        isDark -> Color(0xFF22201E).copy(alpha = 0.94f)
        else -> Color(0xFFFAF7F1).copy(alpha = 0.96f)
    }
    val capsuleBorder = when {
        isCyber && isDark -> accent.copy(alpha = 0.42f)
        isCyber -> Color(0xFF14161A).copy(alpha = 0.30f)
        isPop && isDark -> Color(0xFF3E3B47)
        isPop -> OnAccentCharcoal
        isDark -> Color.White.copy(alpha = 0.13f)
        else -> Color.Black.copy(alpha = 0.09f)
    }
    val capsuleBorderWidth = if (isPop) 1.5.dp else if (isCyber) 1.dp else 0.85.dp
    val popLipColor = if (isDark) Color(0xFF33303B) else OnAccentCharcoal

    val plusRotation by animateFloatAsState(
        targetValue = if (showInsertMenu) 45f else 0f,
        animationSpec = when {
            isCyber -> tween(120, easing = FastOutSlowInEasing)
            isPop -> spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
            else -> spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
        },
        label = "insertPlusRotate"
    )

    val containerAlign = if (mode == 0) Alignment.BottomEnd else Alignment.BottomCenter

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = containerAlign
    ) {
        Column(
            horizontalAlignment = if (mode == 0) Alignment.End else Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Optional inline color swatch strip above the Quick Format bar (never hides selection)
            AnimatedVisibility(
                visible = mode == 2 && showColorStrip,
                enter = fadeIn(tween(130)) + expandVertically(expandFrom = Alignment.Bottom),
                exit = fadeOut(tween(100)) + shrinkVertically(shrinkTowards = Alignment.Bottom)
            ) {
                Surface(
                    shape = capsuleShape,
                    color = capsuleBg,
                    border = BorderStroke(capsuleBorderWidth, capsuleBorder),
                    shadowElevation = if (isAmoled || isPop || isCyber) 0.dp else 4.dp,
                    modifier = Modifier
                        .then(
                            if (isPop) Modifier
                                .padding(bottom = 2.dp)
                                .drawBehind {
                                    val r = 22.dp.toPx()
                                    drawRoundRect(
                                        color = popLipColor,
                                        topLeft = Offset(1.5.dp.toPx(), 2.5.dp.toPx()),
                                        size = size,
                                        cornerRadius = CornerRadius(r, r)
                                    )
                                }
                            else Modifier
                        )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        JournalColors.KEYS.forEach { key ->
                            val swatch = JournalColors.resolveText(
                                key = key,
                                defaultInk = MorningTheme.colors.textPrimary,
                                accent = if (isPop) PopPeriwinkle else accent,
                                mutedInk = MorningTheme.colors.textMuted,
                                isDark = isDark
                            )
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(if (isCyber) CutCornerShape(4.dp) else CircleShape)
                                    .background(swatch)
                                    .border(1.dp, capsuleBorder, if (isCyber) CutCornerShape(4.dp) else CircleShape)
                                    .clickable {
                                        MorningHaptics.tick(view)
                                        onPickColor(key)
                                        showColorStrip = false
                                    }
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = mode,
                transitionSpec = {
                    val enterSpec = when {
                        isCyber -> tween<Float>(130, easing = FastOutSlowInEasing)
                        isPop -> spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
                        else -> spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                    }
                    (fadeIn(tween(if (isCyber) 110 else 150)) + scaleIn(enterSpec, initialScale = 0.86f))
                        .togetherWith(fadeOut(tween(90)) + scaleOut(tween(90), targetScale = 0.90f))
                },
                label = "journalToolbarMode"
            ) { currentMode ->
                when (currentMode) {
                    0 -> {
                        // Tucked compact corner chip (Aa / [Aa])
                        val chipShape = when {
                            isCyber -> CutCornerShape(8.dp)
                            isPop -> RoundedCornerShape(16.dp)
                            else -> RoundedCornerShape(18.dp)
                        }
                        val chipBg = when {
                            isPop -> PopButterYellow
                            isCyber -> if (isAmoled) Color(0xFF10141B) else Color(0xFF181E27)
                            else -> accent
                        }
                        val chipBorder = when {
                            isPop -> OnAccentCharcoal
                            isCyber -> accent.copy(alpha = 0.72f)
                            else -> Color.White.copy(alpha = if (isDark) 0.16f else 0.35f)
                        }
                        val chipInk = when {
                            isPop -> OnAccentCharcoal
                            isCyber -> accent
                            else -> OnAccentCharcoal
                        }
                        val chipLip = if (isDark) lerp(PopButterYellow, OnAccentCharcoal, 0.56f) else OnAccentCharcoal
                        Box(
                            modifier = Modifier
                                .padding(bottom = if (isPop) 3.dp else 0.dp)
                                .then(
                                    if (isPop) Modifier.drawBehind {
                                        val r = 16.dp.toPx()
                                        drawRoundRect(
                                            color = chipLip,
                                            topLeft = Offset(1.5.dp.toPx(), 3.dp.toPx()),
                                            size = size,
                                            cornerRadius = CornerRadius(r, r)
                                        )
                                    } else Modifier
                                )
                        ) {
                            Surface(
                                shape = chipShape,
                                color = chipBg,
                                border = BorderStroke(if (isPop) 1.5.dp else 1.dp, chipBorder),
                                shadowElevation = if (isAmoled || isPop || isCyber) 0.dp else 6.dp,
                                modifier = Modifier
                                    .height(44.dp)
                                    .cyberReticles(enabled = isCyber, color = accent, tickLength = 4.dp, inset = 3.dp)
                                    .clip(chipShape)
                                    .clickable {
                                        MorningHaptics.tick(view)
                                        onExpandFromTuck()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = if (isCyber) 11.dp else 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (isCyber) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                    }
                                    Text(
                                        text = if (isCyber) "[Aa]" else "Aa",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontFamily = if (isCyber) JetBrainsMono else MaterialTheme.typography.titleSmall.fontFamily,
                                            fontWeight = if (isPop) FontWeight.ExtraBold else FontWeight.SemiBold
                                        ),
                                        color = chipInk
                                    )
                                }
                            }
                        }
                    }

                    2 -> {
                        // Quick Format row (Rich Text Selection) — 100% unobstructed above the keyboard
                        Box(
                            modifier = Modifier
                                .padding(bottom = if (isPop) 3.dp else 0.dp)
                                .then(
                                    if (isPop) Modifier.drawBehind {
                                        val r = 22.dp.toPx()
                                        drawRoundRect(
                                            color = popLipColor,
                                            topLeft = Offset(1.5.dp.toPx(), 3.dp.toPx()),
                                            size = size,
                                            cornerRadius = CornerRadius(r, r)
                                        )
                                    } else Modifier
                                )
                        ) {
                            Surface(
                                shape = capsuleShape,
                                color = capsuleBg,
                                border = BorderStroke(capsuleBorderWidth, capsuleBorder),
                                shadowElevation = if (isAmoled || isPop || isCyber) 0.dp else 6.dp,
                                modifier = Modifier
                                    .cyberReticles(enabled = isCyber, color = accent, tickLength = 4.dp, inset = 3.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(50.dp)
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    QuickStylePill(
                                        label = "B",
                                        active = boldActive,
                                        fontWeight = FontWeight.ExtraBold,
                                        popActiveColor = PopButterYellow,
                                        onClick = { MorningHaptics.tick(view); onToggleBold() }
                                    )
                                    QuickStylePill(
                                        label = "I",
                                        active = italicActive,
                                        fontWeight = FontWeight.Medium,
                                        italic = true,
                                        popActiveColor = PopPeriwinkle,
                                        onClick = { MorningHaptics.tick(view); onToggleItalic() }
                                    )
                                    QuickStylePill(
                                        label = "U",
                                        active = underlineActive,
                                        fontWeight = FontWeight.Medium,
                                        underline = true,
                                        popActiveColor = PopMint,
                                        onClick = { MorningHaptics.tick(view); onToggleUnderline() }
                                    )
                                    QuickStylePill(
                                        label = "Hi",
                                        active = highlightActive,
                                        fontWeight = FontWeight.SemiBold,
                                        popActiveColor = PopSoftTangerine,
                                        onClick = { MorningHaptics.tick(view); onToggleHighlight() }
                                    )
                                    QuickIconPill(
                                        icon = Icons.Outlined.FormatColorText,
                                        contentDescription = "Text color",
                                        active = showColorStrip,
                                        popActiveColor = PopCoralPink,
                                        onClick = { MorningHaptics.tick(view); showColorStrip = !showColorStrip }
                                    )
                                    Box {
                                        QuickIconPill(
                                            icon = Icons.Outlined.MoreVert,
                                            contentDescription = "More actions",
                                            active = showClipMenu,
                                            popActiveColor = PopPeriwinkle,
                                            onClick = { MorningHaptics.tick(view); showClipMenu = true }
                                        )
                                        DropdownMenu(
                                            expanded = showClipMenu,
                                            onDismissRequest = { showClipMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Cut") },
                                                leadingIcon = { Icon(Icons.Outlined.ContentCut, null, modifier = Modifier.size(18.dp)) },
                                                onClick = { showClipMenu = false; onCut() }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Copy") },
                                                leadingIcon = { Icon(Icons.Outlined.ContentCopy, null, modifier = Modifier.size(18.dp)) },
                                                onClick = { showClipMenu = false; onCopy() }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Paste") },
                                                leadingIcon = { Icon(Icons.Outlined.ContentPaste, null, modifier = Modifier.size(18.dp)) },
                                                onClick = { showClipMenu = false; onPaste() }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Select all") },
                                                leadingIcon = { Icon(Icons.Outlined.SelectAll, null, modifier = Modifier.size(18.dp)) },
                                                onClick = { showClipMenu = false; onSelectAll() }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        // Compact clipboard bar for plain-text Gratitude / Daily Reflection selection
                        Box(
                            modifier = Modifier
                                .padding(bottom = if (isPop) 3.dp else 0.dp)
                                .then(
                                    if (isPop) Modifier.drawBehind {
                                        val r = 22.dp.toPx()
                                        drawRoundRect(
                                            color = popLipColor,
                                            topLeft = Offset(1.5.dp.toPx(), 3.dp.toPx()),
                                            size = size,
                                            cornerRadius = CornerRadius(r, r)
                                        )
                                    } else Modifier
                                )
                        ) {
                            Surface(
                                shape = capsuleShape,
                                color = capsuleBg,
                                border = BorderStroke(capsuleBorderWidth, capsuleBorder),
                                shadowElevation = if (isAmoled || isPop || isCyber) 0.dp else 6.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(48.dp)
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    QuickStylePill("Cut", false, FontWeight.Medium, onClick = { MorningHaptics.tick(view); onCut() })
                                    QuickStylePill("Copy", false, FontWeight.Medium, onClick = { MorningHaptics.tick(view); onCopy() })
                                    QuickStylePill("Paste", false, FontWeight.Medium, onClick = { MorningHaptics.tick(view); onPaste() })
                                    QuickStylePill("All", false, FontWeight.Medium, onClick = { MorningHaptics.tick(view); onSelectAll() })
                                }
                            }
                        }
                    }

                    else -> {
                        // Full centered floating 5-tool capsule
                        val checklistActive = activeBlockType == JournalBlockType.CHECKLIST
                        val listActive = activeBlockType == JournalBlockType.BULLET || activeBlockType == JournalBlockType.NUMBERED

                        Box(
                            modifier = Modifier
                                .padding(bottom = if (isPop) 3.dp else 0.dp)
                                .then(
                                    if (isPop) Modifier.drawBehind {
                                        val r = 22.dp.toPx()
                                        drawRoundRect(
                                            color = popLipColor,
                                            topLeft = Offset(1.5.dp.toPx(), 3.dp.toPx()),
                                            size = size,
                                            cornerRadius = CornerRadius(r, r)
                                        )
                                    } else Modifier
                                )
                        ) {
                            Surface(
                                shape = capsuleShape,
                                color = capsuleBg,
                                border = BorderStroke(capsuleBorderWidth, capsuleBorder),
                                shadowElevation = if (isAmoled || isPop || isCyber) 0.dp else 6.dp,
                                modifier = Modifier
                                    .cyberReticles(enabled = isCyber, color = accent, tickLength = 4.dp, inset = 3.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(52.dp)
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // 1. Aa (Format panel)
                                    StaggerToolbarSlot(index = 0, expandTick = expandTick) {
                                        ToolbarSquircleButton(
                                            active = formatDrawerOpen,
                                            popActiveColor = PopPeriwinkle,
                                            onClick = {
                                                MorningHaptics.tick(view)
                                                onToggleFormatDrawer()
                                            }
                                        ) { fg ->
                                            Text(
                                                text = "Aa",
                                                style = MaterialTheme.typography.titleSmall.copy(
                                                    fontFamily = if (isCyber) JetBrainsMono else MaterialTheme.typography.titleSmall.fontFamily,
                                                    fontWeight = if (isPop) FontWeight.ExtraBold else FontWeight.SemiBold
                                                ),
                                                color = fg
                                            )
                                        }
                                    }

                                    // 2. Checklist
                                    StaggerToolbarSlot(index = 1, expandTick = expandTick) {
                                        ToolbarSquircleButton(
                                            active = checklistActive,
                                            popActiveColor = PopMint,
                                            onClick = {
                                                MorningHaptics.tick(view)
                                                onInsertChecklist()
                                            }
                                        ) { fg ->
                                            Icon(
                                                imageVector = Icons.Outlined.CheckBox,
                                                contentDescription = "Checklist",
                                                tint = fg,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    // 3. Bullet / Numbered list
                                    StaggerToolbarSlot(index = 2, expandTick = expandTick) {
                                        Box {
                                            ToolbarSquircleButton(
                                                active = listActive || showListMenu,
                                                popActiveColor = PopMint,
                                                onClick = {
                                                    MorningHaptics.tick(view)
                                                    showListMenu = true
                                                }
                                            ) { fg ->
                                                Icon(
                                                    imageVector = if (activeBlockType == JournalBlockType.NUMBERED) {
                                                        Icons.Outlined.FormatListNumbered
                                                    } else {
                                                        Icons.AutoMirrored.Outlined.FormatListBulleted
                                                    },
                                                    contentDescription = "Lists",
                                                    tint = fg,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = showListMenu,
                                                onDismissRequest = { showListMenu = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("Bulleted list") },
                                                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.FormatListBulleted, null, modifier = Modifier.size(18.dp)) },
                                                    onClick = { showListMenu = false; onToggleBullet() }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Numbered list") },
                                                    leadingIcon = { Icon(Icons.Outlined.FormatListNumbered, null, modifier = Modifier.size(18.dp)) },
                                                    onClick = { showListMenu = false; onToggleNumbered() }
                                                )
                                            }
                                        }
                                    }

                                    // 4. Voice input with subtle gentle pulse ring while listening
                                    StaggerToolbarSlot(index = 3, expandTick = expandTick) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (voiceListening) {
                                                val inf = rememberInfiniteTransition(label = "micPulse")
                                                val pulseScale by inf.animateFloat(
                                                    initialValue = 0.92f,
                                                    targetValue = 1.28f,
                                                    animationSpec = infiniteRepeatable(
                                                        animation = tween(900, easing = FastOutSlowInEasing),
                                                        repeatMode = RepeatMode.Restart
                                                    ),
                                                    label = "micPulseScale"
                                                )
                                                val pulseAlpha by inf.animateFloat(
                                                    initialValue = 0.55f,
                                                    targetValue = 0.0f,
                                                    animationSpec = infiniteRepeatable(
                                                        animation = tween(900, easing = FastOutSlowInEasing),
                                                        repeatMode = RepeatMode.Restart
                                                    ),
                                                    label = "micPulseAlpha"
                                                )
                                                val pulseColor = if (isPop) PopSoftTangerine else accent
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .graphicsLayer {
                                                            scaleX = pulseScale
                                                            scaleY = pulseScale
                                                            alpha = pulseAlpha
                                                        }
                                                        .border(1.8.dp, pulseColor, if (isCyber) CutCornerShape(6.dp) else CircleShape)
                                                )
                                            }
                                            ToolbarSquircleButton(
                                                active = voiceListening,
                                                popActiveColor = PopSoftTangerine,
                                                onClick = {
                                                    MorningHaptics.tick(view)
                                                    onVoiceInput()
                                                }
                                            ) { fg ->
                                                Icon(
                                                    imageVector = Icons.Outlined.Mic,
                                                    contentDescription = "Voice input",
                                                    tint = fg,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }

                                    // 5. + Insert (smoothly turns into × when popup opens)
                                    StaggerToolbarSlot(index = 4, expandTick = expandTick) {
                                        Box {
                                            ToolbarSquircleButton(
                                                active = showInsertMenu,
                                                popActiveColor = PopCoralPink,
                                                onClick = {
                                                    MorningHaptics.tick(view)
                                                    showInsertMenu = !showInsertMenu
                                                }
                                            ) { fg ->
                                                Icon(
                                                    imageVector = Icons.Outlined.Add,
                                                    contentDescription = "Insert",
                                                    tint = fg,
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .graphicsLayer { rotationZ = plusRotation }
                                                )
                                            }
                                            DropdownMenu(
                                                expanded = showInsertMenu,
                                                onDismissRequest = { showInsertMenu = false }
                                            ) {
                                                DropdownMenuItem(
                                                    text = { Text("Divider") },
                                                    leadingIcon = { Icon(Icons.Outlined.HorizontalRule, null, modifier = Modifier.size(18.dp)) },
                                                    onClick = { showInsertMenu = false; onInsertDivider() }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Quote / Note") },
                                                    leadingIcon = { Icon(Icons.Outlined.FormatQuote, null, modifier = Modifier.size(18.dp)) },
                                                    onClick = { showInsertMenu = false; onInsertQuote() }
                                                )
                                                DropdownMenuItem(
                                                    text = { Text("Photo") },
                                                    leadingIcon = { Icon(Icons.Outlined.Image, null, modifier = Modifier.size(18.dp)) },
                                                    onClick = { showInsertMenu = false; onInsertPhoto() }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StaggerToolbarSlot(
    index: Int,
    expandTick: Int,
    content: @Composable () -> Unit
) {
    val scale = remember { androidx.compose.animation.core.Animatable(1f) }
    val isCyber = MorningTheme.isCyber
    val isPop = MorningTheme.isPop
    LaunchedEffect(expandTick) {
        if (expandTick > 0) {
            scale.snapTo(0.72f)
            delay(index * (if (isCyber) 18L else 28L))
            scale.animateTo(
                targetValue = 1f,
                animationSpec = when {
                    isCyber -> tween(110, easing = FastOutSlowInEasing)
                    isPop -> spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium)
                    else -> spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
                }
            )
        }
    }
    Box(modifier = Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value }) {
        content()
    }
}

@Composable
private fun ToolbarSquircleButton(
    active: Boolean,
    popActiveColor: Color,
    onClick: () -> Unit,
    content: @Composable (Color) -> Unit
) {
    val isPop = MorningTheme.isPop
    val isCyber = MorningTheme.isCyber
    val accent = MorningTheme.colors.accent
    val shape = when {
        isCyber -> CutCornerShape(5.dp)
        isPop -> RoundedCornerShape(13.dp)
        else -> RoundedCornerShape(14.dp)
    }
    val bg by animateColorAsState(
        targetValue = when {
            active && isPop -> popActiveColor
            active && isCyber -> accent.copy(alpha = 0.16f)
            active -> accent.copy(alpha = 0.22f)
            else -> Color.Transparent
        },
        animationSpec = tween(140),
        label = "tbBtnBg"
    )
    val fg by animateColorAsState(
        targetValue = when {
            active && isPop -> OnAccentCharcoal
            active && isCyber -> accent
            active -> accent
            else -> MorningTheme.colors.textPrimary
        },
        animationSpec = tween(140),
        label = "tbBtnFg"
    )
    Box(
        modifier = Modifier
            .size(width = 42.dp, height = 38.dp)
            .clip(shape)
            .background(bg)
            .then(
                when {
                    active && isPop -> Modifier.border(1.25.dp, OnAccentCharcoal, shape)
                    active && isCyber -> Modifier.drawBehind {
                        drawLine(
                            color = accent,
                            start = Offset(6.dp.toPx(), size.height - 1.5.dp.toPx()),
                            end = Offset(size.width - 6.dp.toPx(), size.height - 1.5.dp.toPx()),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                    else -> Modifier
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content(fg)
    }
}

@Composable
private fun QuickStylePill(
    label: String,
    active: Boolean,
    fontWeight: FontWeight,
    italic: Boolean = false,
    underline: Boolean = false,
    popActiveColor: Color = PopButterYellow,
    onClick: () -> Unit
) {
    val isPop = MorningTheme.isPop
    val isCyber = MorningTheme.isCyber
    val accent = MorningTheme.colors.accent
    val shape = when {
        isCyber -> CutCornerShape(4.dp)
        isPop -> RoundedCornerShape(12.dp)
        else -> RoundedCornerShape(999.dp)
    }
    val bg = when {
        active && isPop -> popActiveColor
        active && isCyber -> accent.copy(alpha = 0.20f)
        active -> accent
        else -> Color.Transparent
    }
    val fg = when {
        active && isCyber -> accent
        active -> OnAccentCharcoal
        else -> MorningTheme.colors.textPrimary
    }
    Box(
        modifier = Modifier
            .heightIn(min = 34.dp)
            .clip(shape)
            .background(bg)
            .then(
                if (active && isPop) Modifier.border(1.25.dp, OnAccentCharcoal, shape)
                else if (active && isCyber) Modifier.border(0.85.dp, accent.copy(alpha = 0.65f), shape)
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = if (isCyber) JetBrainsMono else MaterialTheme.typography.labelLarge.fontFamily,
                fontWeight = fontWeight,
                fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
                textDecoration = if (underline) TextDecoration.Underline else TextDecoration.None
            ),
            color = fg,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun QuickIconPill(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    popActiveColor: Color,
    onClick: () -> Unit
) {
    val isPop = MorningTheme.isPop
    val isCyber = MorningTheme.isCyber
    val accent = MorningTheme.colors.accent
    val shape = when {
        isCyber -> CutCornerShape(4.dp)
        isPop -> RoundedCornerShape(12.dp)
        else -> RoundedCornerShape(999.dp)
    }
    val bg = when {
        active && isPop -> popActiveColor
        active && isCyber -> accent.copy(alpha = 0.20f)
        active -> accent
        else -> Color.Transparent
    }
    val fg = when {
        active && isCyber -> accent
        active -> OnAccentCharcoal
        else -> MorningTheme.colors.textPrimary
    }
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(shape)
            .background(bg)
            .then(
                if (active && isPop) Modifier.border(1.25.dp, OnAccentCharcoal, shape)
                else if (active && isCyber) Modifier.border(0.85.dp, accent.copy(alpha = 0.65f), shape)
                else Modifier
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = fg,
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Tidy slide-up Format drawer ("Aa") swapping cleanly with the soft keyboard.
 */
@Composable
fun JournalFormatDrawer(
    block: JournalBlock,
    boldActive: Boolean,
    italicActive: Boolean,
    strikeActive: Boolean,
    highlightActive: Boolean,
    underlineActive: Boolean,
    wavyActive: Boolean,
    onClose: () -> Unit,
    onSetBlockType: (JournalBlockType) -> Unit,
    onToggleStyle: (SpanStyleType) -> Unit,
    onIndentDelta: (Int) -> Unit,
    onSetAlign: (JournalAlign) -> Unit,
    onInsertDivider: () -> Unit,
    onSizeStepDelta: (Int) -> Unit,
    onSetTextColor: (String) -> Unit
) {
    val view = LocalView.current
    val isDark = MorningTheme.colors.isDark
    val accent = MorningTheme.colors.accent
    val bg = if (MorningTheme.colors.isAmoled) Color(0xFF141318) else MorningTheme.colors.elevated
    val border = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)

    Surface(
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        color = bg,
        border = BorderStroke(0.85.dp, border),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Format", style = MaterialTheme.typography.titleSmall, color = MorningTheme.colors.textPrimary)
                IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close format panel", tint = MorningTheme.colors.textSecondary, modifier = Modifier.size(18.dp))
                }
            }

            // Row 1: Block style pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    JournalBlockType.TITLE,
                    JournalBlockType.SUBTITLE,
                    JournalBlockType.HEADING,
                    JournalBlockType.BODY,
                    JournalBlockType.QUOTE
                ).forEach { bt ->
                    val selected = block.type == bt
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) accent else MorningTheme.colors.surface)
                            .clickable { MorningHaptics.tick(view); onSetBlockType(bt) }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = bt.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) OnAccentCharcoal else MorningTheme.colors.textPrimary
                        )
                    }
                }
            }

            // Row 2: Inline toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FormatIconToggle(Icons.Outlined.FormatBold, "Bold", boldActive, Modifier.weight(1f)) { onToggleStyle(SpanStyleType.BOLD) }
                FormatIconToggle(Icons.Outlined.FormatItalic, "Italic", italicActive, Modifier.weight(1f)) { onToggleStyle(SpanStyleType.ITALIC) }
                FormatIconToggle(Icons.Outlined.FormatStrikethrough, "Strike", strikeActive, Modifier.weight(1f)) { onToggleStyle(SpanStyleType.STRIKETHROUGH) }
                FormatTextToggle("Hi", highlightActive, Modifier.weight(1f)) { onToggleStyle(SpanStyleType.HIGHLIGHT) }
                FormatIconToggle(Icons.Outlined.FormatUnderlined, "Underline", underlineActive, Modifier.weight(1f)) { onToggleStyle(SpanStyleType.UNDERLINE) }
                FormatTextToggle("~", wavyActive, Modifier.weight(1f)) { onToggleStyle(SpanStyleType.WAVY_UNDERLINE) }
            }

            // Row 3: Lists, Indent, Alignment
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FormatIconToggle(Icons.AutoMirrored.Outlined.FormatListBulleted, "Bullet", block.type == JournalBlockType.BULLET, Modifier.weight(1f)) {
                    onSetBlockType(if (block.type == JournalBlockType.BULLET) JournalBlockType.BODY else JournalBlockType.BULLET)
                }
                FormatIconToggle(Icons.Outlined.FormatListNumbered, "Numbered", block.type == JournalBlockType.NUMBERED, Modifier.weight(1f)) {
                    onSetBlockType(if (block.type == JournalBlockType.NUMBERED) JournalBlockType.BODY else JournalBlockType.NUMBERED)
                }
                FormatIconToggle(Icons.AutoMirrored.Outlined.FormatIndentDecrease, "Outdent", false, Modifier.weight(1f)) { onIndentDelta(-1) }
                FormatIconToggle(Icons.AutoMirrored.Outlined.FormatIndentIncrease, "Indent", false, Modifier.weight(1f)) { onIndentDelta(1) }
                FormatIconToggle(Icons.AutoMirrored.Outlined.FormatAlignLeft, "Align left", block.align == JournalAlign.START, Modifier.weight(1f)) { onSetAlign(JournalAlign.START) }
                FormatIconToggle(Icons.Outlined.FormatAlignCenter, "Align center", block.align == JournalAlign.CENTER, Modifier.weight(1f)) { onSetAlign(JournalAlign.CENTER) }
                FormatIconToggle(Icons.AutoMirrored.Outlined.FormatAlignRight, "Align right", block.align == JournalAlign.END, Modifier.weight(1f)) { onSetAlign(JournalAlign.END) }
            }

            // Row 4: Divider, Text size steps, Text color swatches
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MorningTheme.colors.surface)
                        .clickable { MorningHaptics.tick(view); onInsertDivider() }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Outlined.HorizontalRule, null, tint = MorningTheme.colors.textPrimary, modifier = Modifier.size(16.dp))
                        Text("Line", style = MaterialTheme.typography.labelMedium, color = MorningTheme.colors.textPrimary)
                    }
                }

                // Simple text size step control (-1..2)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(MorningTheme.colors.surface)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { onSizeStepDelta(-1) }, enabled = block.fontScaleStep > -1, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Outlined.Remove, "Smaller", modifier = Modifier.size(15.dp), tint = MorningTheme.colors.textPrimary)
                    }
                    val sizeLbl = when (block.fontScaleStep) {
                        -1 -> "S"
                        1 -> "L"
                        2 -> "XL"
                        else -> "M"
                    }
                    Text(sizeLbl, style = MaterialTheme.typography.labelMedium.tabular(), color = MorningTheme.colors.textPrimary, modifier = Modifier.padding(horizontal = 4.dp))
                    IconButton(onClick = { onSizeStepDelta(1) }, enabled = block.fontScaleStep < 2, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Outlined.Add, "Larger", modifier = Modifier.size(15.dp), tint = MorningTheme.colors.textPrimary)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    JournalColors.KEYS.take(6).forEach { key ->
                        val swatch = JournalColors.resolveText(
                            key = key,
                            defaultInk = MorningTheme.colors.textPrimary,
                            accent = accent,
                            mutedInk = MorningTheme.colors.textMuted,
                            isDark = isDark
                        )
                        Box(
                            modifier = Modifier
                                .size(19.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(1.dp, border, CircleShape)
                                .clickable { MorningHaptics.tick(view); onSetTextColor(key) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatIconToggle(
    icon: ImageVector,
    desc: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (active) MorningTheme.colors.accent.copy(alpha = 0.22f) else MorningTheme.colors.surface
    val fg = if (active) MorningTheme.colors.accent else MorningTheme.colors.textPrimary
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = desc, tint = fg, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun FormatTextToggle(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val bg = if (active) MorningTheme.colors.accent.copy(alpha = 0.22f) else MorningTheme.colors.surface
    val fg = if (active) MorningTheme.colors.accent else MorningTheme.colors.textPrimary
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = fg
        )
    }
}

/**
 * Renders a saved JournalBlock list identically to the live editor inside JournalReaderScreen.
 * Supports toggling checklist boxes directly when reading!
 */
@Composable
fun JournalRichReader(
    blocks: List<JournalBlock>,
    onToggleChecklist: ((String) -> Unit)? = null
) {
    val isDark = MorningTheme.colors.isDark
    val accent = MorningTheme.colors.accent
    val defaultInk = MorningTheme.colors.textPrimary
    val mutedInk = MorningTheme.colors.textMuted
    val numbers = remember(blocks) { computeListNumbers(blocks) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        blocks.forEach { block ->
            val indentDp = (block.indent.coerceIn(0, 4) * 20).dp
            when (block.type) {
                JournalBlockType.DIVIDER -> {
                    HairlineDivider(Modifier.padding(vertical = 10.dp))
                }
                JournalBlockType.PHOTO -> {
                    JournalPhotoBlockView(photoPath = block.photoPath, editable = false)
                }
                JournalBlockType.QUOTE -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = indentDp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .heightIn(min = 24.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(accent.copy(alpha = 0.72f))
                        )
                        Spacer(Modifier.width(12.dp))
                        StyledJournalText(
                            block = block,
                            defaultInk = defaultInk,
                            accent = accent,
                            mutedInk = mutedInk,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                JournalBlockType.BULLET -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = indentDp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 11.dp, start = 4.dp, end = 10.dp)
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(accent.copy(alpha = 0.85f))
                        )
                        StyledJournalText(
                            block = block,
                            defaultInk = defaultInk,
                            accent = accent,
                            mutedInk = mutedInk,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                JournalBlockType.NUMBERED -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = indentDp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = "${numbers[block.id] ?: 1}.",
                            style = MaterialTheme.typography.bodyLarge.tabular(),
                            color = accent,
                            modifier = Modifier.padding(end = 8.dp, top = 1.dp)
                        )
                        StyledJournalText(
                            block = block,
                            defaultInk = defaultInk,
                            accent = accent,
                            mutedInk = mutedInk,
                            isDark = isDark,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                JournalBlockType.CHECKLIST -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = indentDp),
                        verticalAlignment = Alignment.Top
                    ) {
                        JournalChecklistBox(
                            checked = block.checked,
                            onToggle = { onToggleChecklist?.invoke(block.id) }
                        )
                        Spacer(Modifier.width(6.dp))
                        StyledJournalText(
                            block = block,
                            defaultInk = defaultInk,
                            accent = accent,
                            mutedInk = mutedInk,
                            isDark = isDark,
                            modifier = Modifier.weight(1f).padding(top = 1.dp)
                        )
                    }
                }
                else -> {
                    if (block.text.isNotEmpty()) {
                        StyledJournalText(
                            block = block,
                            defaultInk = defaultInk,
                            accent = accent,
                            mutedInk = mutedInk,
                            isDark = isDark,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = indentDp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StyledJournalText(
    block: JournalBlock,
    defaultInk: Color,
    accent: Color,
    mutedInk: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val style = journalBlockTextStyle(block)
    val annotated = remember(block.text, block.spans, defaultInk, accent, mutedInk, isDark) {
        JournalDocument.toAnnotatedString(block.text, block.spans, defaultInk, accent, mutedInk, isDark)
    }
    var layoutRes by remember(block.id, block.text) { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text = annotated,
        style = style,
        onTextLayout = { layoutRes = it },
        modifier = modifier.wavyUnderlineOverlay(block.spans, { layoutRes }, accent)
    )
}
