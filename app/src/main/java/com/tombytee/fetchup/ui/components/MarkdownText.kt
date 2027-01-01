package com.tombytee.fetchup.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tombytee.fetchup.ui.theme.FetchUpTheme
import com.tombytee.fetchup.ui.theme.JetBrainsMonoFamily

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Bullet(val text: String) : MdBlock
    data class CodeBlock(val code: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
}

@Composable
fun MarkdownReleaseNotes(
    markdown: String,
    modifier: Modifier = Modifier,
    maxBlocks: Int = Int.MAX_VALUE
) {
    val colors = FetchUpTheme.colors
    val blocks = remember(markdown) { parseMarkdown(markdown) }
    val visibleBlocks = if (blocks.size > maxBlocks) blocks.take(maxBlocks) else blocks

    if (visibleBlocks.isEmpty()) {
        Text(
            text = "No release notes provided.",
            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
            color = colors.labelTertiary,
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        visibleBlocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val style = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge
                        2 -> MaterialTheme.typography.titleMedium
                        else -> MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        text = buildInlineAnnotated(block.text, colors.accent, colors.cardSecondary),
                        style = style,
                        color = colors.labelPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                is MdBlock.Bullet -> {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Text(
                            text = buildInlineAnnotated(block.text, colors.accent, colors.cardSecondary),
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.labelPrimary.copy(alpha = 0.88f)
                        )
                    }
                }
                is MdBlock.CodeBlock -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.cardSecondary)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = block.code,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp
                            ),
                            color = colors.labelPrimary
                        )
                    }
                }
                is MdBlock.Paragraph -> {
                    Text(
                        text = buildInlineAnnotated(block.text, colors.accent, colors.cardSecondary),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.labelPrimary.copy(alpha = 0.86f)
                    )
                }
            }
        }
        if (blocks.size > maxBlocks) {
            Spacer(modifier = Modifier.width(1.dp))
        }
    }
}

private fun parseMarkdown(raw: String): List<MdBlock> {
    val lines = raw.replace("\r\n", "\n").lines()
    val result = mutableListOf<MdBlock>()
    var inCode = false
    val codeBuffer = StringBuilder()

    for (rawLine in lines) {
        val trimmed = rawLine.trim()
        if (trimmed.startsWith("```")) {
            if (inCode) {
                result.add(MdBlock.CodeBlock(codeBuffer.toString().trimEnd()))
                codeBuffer.clear()
                inCode = false
            } else {
                inCode = true
            }
            continue
        }
        if (inCode) {
            codeBuffer.appendLine(rawLine)
            continue
        }
        if (trimmed.isBlank()) continue

        when {
            trimmed.startsWith("### ") -> result.add(MdBlock.Heading(3, trimmed.removePrefix("### ").trim()))
            trimmed.startsWith("## ") -> result.add(MdBlock.Heading(2, trimmed.removePrefix("## ").trim()))
            trimmed.startsWith("# ") -> result.add(MdBlock.Heading(1, trimmed.removePrefix("# ").trim()))
            trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("+ ") -> {
                result.add(MdBlock.Bullet(trimmed.substring(2).trim()))
            }
            Regex("^\\d+\\.\\s+").containsMatchIn(trimmed) -> {
                result.add(MdBlock.Bullet(trimmed.replaceFirst(Regex("^\\d+\\.\\s+"), "").trim()))
            }
            trimmed.startsWith("> ") -> result.add(MdBlock.Paragraph(trimmed.removePrefix("> ").trim()))
            else -> result.add(MdBlock.Paragraph(trimmed))
        }
    }
    if (inCode && codeBuffer.isNotEmpty()) {
        result.add(MdBlock.CodeBlock(codeBuffer.toString().trimEnd()))
    }
    return result
}

private fun buildInlineAnnotated(
    text: String,
    linkColor: androidx.compose.ui.graphics.Color,
    codeBg: androidx.compose.ui.graphics.Color
): AnnotatedString {
    // Simplify markdown links [label](url) -> label
    val preprocessed = text.replace(Regex("\\[([^]]+)]\\([^)]+\\)"), "$1")
    return buildAnnotatedString {
        var i = 0
        while (i < preprocessed.length) {
            when {
                preprocessed.startsWith("**", i) -> {
                    val end = preprocessed.indexOf("**", i + 2)
                    if (end > i + 2) {
                        val startIdx = length
                        append(preprocessed.substring(i + 2, end))
                        addStyle(SpanStyle(fontWeight = FontWeight.SemiBold), startIdx, length)
                        i = end + 2
                    } else {
                        append(preprocessed[i]); i++
                    }
                }
                preprocessed[i] == '`' -> {
                    val end = preprocessed.indexOf('`', i + 1)
                    if (end > i + 1) {
                        val startIdx = length
                        append(preprocessed.substring(i + 1, end))
                        addStyle(
                            SpanStyle(
                                fontFamily = JetBrainsMonoFamily,
                                background = codeBg,
                                fontSize = 12.5.sp
                            ),
                            startIdx,
                            length
                        )
                        i = end + 1
                    } else {
                        append(preprocessed[i]); i++
                    }
                }
                preprocessed.startsWith("http://", i) || preprocessed.startsWith("https://", i) -> {
                    val end = preprocessed.indexOf(' ', i).takeIf { it > i } ?: preprocessed.length
                    val startIdx = length
                    append(preprocessed.substring(i, end))
                    addStyle(SpanStyle(color = linkColor), startIdx, length)
                    i = end
                }
                else -> {
                    append(preprocessed[i])
                    i++
                }
            }
        }
    }
}
