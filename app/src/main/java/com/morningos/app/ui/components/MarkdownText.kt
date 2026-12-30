package com.morningos.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.morningos.app.ui.theme.EditorialMono
import com.morningos.app.ui.theme.EditorialSerif
import com.morningos.app.ui.theme.MorningTheme

sealed interface MarkdownBlock {
    data class Heading(val level: Int, val text: String) : MarkdownBlock
    data class Bullet(val text: String) : MarkdownBlock
    data class Numbered(val number: String, val text: String) : MarkdownBlock
    data class Paragraph(val text: String) : MarkdownBlock
    data object SpacerBlock : MarkdownBlock
}

/**
 * Pure Kotlin Markdown block parser used by Personal Coach (and unit-tested cleanly).
 */
object MarkdownParser {
    private val numberedRegex = Regex("^(\\d+)\\.\\s+(.*)$")
    private val headingRegex = Regex("^(#{1,3})\\s+(.*)$")
    private val bulletRegex = Regex("^[-*•]\\s+(.*)$")

    fun parseBlocks(raw: String): List<MarkdownBlock> {
        val lines = raw.replace("\r\n", "\n").split("\n")
        val blocks = mutableListOf<MarkdownBlock>()
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) {
                if (blocks.isNotEmpty() && blocks.last() !is MarkdownBlock.SpacerBlock) {
                    blocks.add(MarkdownBlock.SpacerBlock)
                }
                continue
            }
            val heading = headingRegex.matchEntire(trimmed)
            if (heading != null) {
                blocks.add(MarkdownBlock.Heading(heading.groupValues[1].length, heading.groupValues[2]))
                continue
            }
            val bullet = bulletRegex.matchEntire(trimmed)
            if (bullet != null) {
                blocks.add(MarkdownBlock.Bullet(bullet.groupValues[1]))
                continue
            }
            val numbered = numberedRegex.matchEntire(trimmed)
            if (numbered != null) {
                blocks.add(MarkdownBlock.Numbered(numbered.groupValues[1], numbered.groupValues[2]))
                continue
            }
            blocks.add(MarkdownBlock.Paragraph(trimmed))
        }
        return blocks
    }
}

/**
 * Converts inline **bold**, *italic*, _italic_, and `code` syntax into a styled AnnotatedString.
 */
fun buildInlineMarkdown(
    text: String,
    codeBg: Color,
    codeColor: Color
): AnnotatedString = buildAnnotatedString {
    var i = 0
    val n = text.length
    while (i < n) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end > i + 2) {
                    withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                } else {
                    append(text[i])
                    i++
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    withStyle(
                        SpanStyle(
                            fontFamily = EditorialMono,
                            background = codeBg,
                            color = codeColor
                        )
                    ) {
                        append(" ${text.substring(i + 1, end)} ")
                    }
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            text[i] == '*' || text[i] == '_' -> {
                val marker = text[i]
                val end = text.indexOf(marker, i + 1)
                // Avoid turning single snake_case underscores into italics
                val validBoundary = end > i + 1 && (i == 0 || !text[i - 1].isLetterOrDigit())
                if (validBoundary) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            else -> {
                append(text[i])
                i++
            }
        }
    }
}

@Composable
fun MarkdownText(
    markdown: String,
    color: Color = MorningTheme.colors.textPrimary,
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown) { MarkdownParser.parseBlocks(markdown) }
    val codeBg = MorningTheme.colors.surfaceHigh
    val accent = MorningTheme.colors.accent
    val codeColor = MorningTheme.colors.textPrimary

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MarkdownBlock.SpacerBlock -> Spacer(Modifier.height(4.dp))
                is MarkdownBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge.copy(fontFamily = MorningTheme.displayFont)
                        2 -> MaterialTheme.typography.titleMedium.copy(fontFamily = MorningTheme.displayFont)
                        else -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = buildInlineMarkdown(block.text, codeBg, codeColor),
                        style = style,
                        color = color
                    )
                }
                is MarkdownBlock.Bullet -> {
                    Row(modifier = Modifier.padding(start = 4.dp)) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.width(14.dp)
                        )
                        Text(
                            text = buildInlineMarkdown(block.text, codeBg, codeColor),
                            style = MaterialTheme.typography.bodyMedium,
                            color = color,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is MarkdownBlock.Numbered -> {
                    Row(modifier = Modifier.padding(start = 2.dp)) {
                        Text(
                            text = "${block.number}.",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = accent,
                            modifier = Modifier.width(22.dp)
                        )
                        Text(
                            text = buildInlineMarkdown(block.text, codeBg, codeColor),
                            style = MaterialTheme.typography.bodyMedium,
                            color = color,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = buildInlineMarkdown(block.text, codeBg, codeColor),
                        style = MaterialTheme.typography.bodyMedium,
                        color = color
                    )
                }
            }
        }
    }
}
