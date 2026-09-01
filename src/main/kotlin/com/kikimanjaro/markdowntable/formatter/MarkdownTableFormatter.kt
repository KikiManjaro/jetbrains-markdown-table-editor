package com.kikimanjaro.markdowntable.formatter

import com.kikimanjaro.markdowntable.model.MarkdownTable
import com.kikimanjaro.markdowntable.model.TableAlignment
import kotlin.math.max

object MarkdownTableFormatter {

    fun format(table: MarkdownTable): String {
        val t = table.normalized()
        val cols = t.columnCount
        // compute max width per column (header + rows + separator minimum 3)
        val widths = IntArray(cols) { col ->
            var w = 3
            w = max(w, t.headers.getOrNull(col)?.length ?: 0)
            for (row in t.rows) w = max(w, row.getOrNull(col)?.length ?: 0)
            // keep header readable: at least 3
            max(w, 3)
        }

        fun padCell(content: String, width: Int, align: TableAlignment): String {
            val len = content.length
            val pad = width - len
            return when (align) {
                TableAlignment.CENTER -> {
                    val left = pad / 2
                    val right = pad - left
                    " " + " ".repeat(left) + content + " ".repeat(right) + " "
                }
                TableAlignment.RIGHT -> " " + " ".repeat(pad) + content + " "
                else -> " " + content + " ".repeat(pad) + " "
            }
        }

        val sb = StringBuilder()
        // header
        sb.append("|")
        for (c in 0 until cols) {
            val align = t.alignments.getOrNull(c) ?: TableAlignment.NONE
            sb.append(padCell(t.headers.getOrNull(c) ?: "", widths[c], align))
            sb.append("|")
        }
        sb.append("\n|")
        for (c in 0 until cols) {
            val align = t.alignments.getOrNull(c) ?: TableAlignment.NONE
            val sep = align.toSeparatorCell(widths[c] + 2) // +2 for the surrounding spaces
            // sep already includes dashes with colons; we wrap with spaces? No, keep markdown style: | --- |
            // Use centered dash block with fixed width = widths[c]+2
            // Simpler: produce separator padded to widths[c]+2
            val formattedSep = when (align) {
                TableAlignment.LEFT -> ":" + "-".repeat(widths[c] + 1)
                TableAlignment.RIGHT -> "-".repeat(widths[c] + 1) + ":"
                TableAlignment.CENTER -> ":" + "-".repeat(widths[c]) + ":"
                TableAlignment.NONE -> "-".repeat(widths[c] + 2)
            }
            sb.append(formattedSep)
            sb.append("|")
        }
        // rows
        for (row in t.rows) {
            sb.append("\n|")
            for (c in 0 until cols) {
                val align = t.alignments.getOrNull(c) ?: TableAlignment.NONE
                sb.append(padCell(row.getOrNull(c) ?: "", widths[c], align))
                sb.append("|")
            }
        }
        return sb.toString()
    }

    fun formatLines(lines: List<String>): String? {
        val table = com.kikimanjaro.markdowntable.parser.MarkdownTableParser.parse(lines) ?: return null
        return format(table)
    }
}
