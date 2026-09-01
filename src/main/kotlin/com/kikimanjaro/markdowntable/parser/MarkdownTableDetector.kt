package com.kikimanjaro.markdowntable.parser

import com.intellij.openapi.editor.Document
import com.intellij.openapi.util.TextRange

data class TableBlock(val range: TextRange, val lines: List<String>, val startLine: Int, val endLine: Int)

object MarkdownTableDetector {

    /**
     * Detects the GFM table block that contains the given offset.
     * Skips tables inside fenced code blocks.
     */
    fun detectAtOffset(document: Document, offset: Int): TableBlock? {
        val text = document.text
        if (text.isEmpty()) return null
        val line = document.getLineNumber(offset.coerceIn(0, maxOf(0, text.length - 1)))
        val lineCount = document.lineCount
        val fences = computeFencedRanges(document)

        fun isFenced(l: Int): Boolean = fences.any { l in it }

        if (isFenced(line)) return null

        // expand upward/downward while lines look like table rows
        var start = line
        var end = line

        // quick check: current line must be table-like
        if (!isTableLine(document, line)) {
            // maybe caret is on separator line or between — still try to find nearby table
            // look one line up/down
            val candidates = listOf(line - 1, line + 1).filter { it in 0 until lineCount && !isFenced(it) }
            val found = candidates.firstOrNull { isTableLine(document, it) && isPartOfTable(document, it, fences) }
                ?: return null
            start = found; end = found
        }

        if (!isPartOfTable(document, line, fences) && !isPartOfTable(document, start, fences)) return null

        // expand
        while (start > 0 && isTableLine(document, start - 1) && !isFenced(start - 1)) start--
        while (end < lineCount - 1 && isTableLine(document, end + 1) && !isFenced(end + 1)) end++

        // need at least header + separator
        if (end - start < 1) return null
        val sepLine = start + 1
        val sepText = getLineText(document, sepLine)
        val sepCells = MarkdownTableParser.splitRow(sepText) ?: return null
        if (!MarkdownTableParser.isSeparatorRow(sepCells)) {
            // try shifting window: maybe header is one above
            return null
        }

        val lines = (start..end).map { getLineText(document, it) }
        // validate parseable
        if (MarkdownTableParser.parse(lines) == null) return null

        val startOffset = document.getLineStartOffset(start)
        val endOffset = document.getLineEndOffset(end)
        return TableBlock(TextRange(startOffset, endOffset), lines, start, end)
    }

    private fun isTableLine(document: Document, line: Int): Boolean {
        val t = getLineText(document, line)
        if (t.trim().isEmpty()) return false
        if (!t.contains("|")) return false
        // separator-like or row-like
        return t.trim().contains("|")
    }

    private fun isPartOfTable(document: Document, line: Int, fences: List<IntRange>): Boolean {
        if (line !in 0 until document.lineCount) return false
        if (fences.any { line in it }) return false
        // check that within a 3-line window there exists a separator row
        val lo = maxOf(0, line - 2)
        val hi = minOf(document.lineCount - 1, line + 2)
        for (i in lo..hi) {
            val cells = MarkdownTableParser.splitRow(getLineText(document, i)) ?: continue
            if (MarkdownTableParser.isSeparatorRow(cells)) return true
        }
        // also accept if line itself adjacent to separator
        return isTableLine(document, line)
    }

    private fun getLineText(document: Document, line: Int): String {
        val s = document.getLineStartOffset(line)
        val e = document.getLineEndOffset(line)
        return document.getText(com.intellij.openapi.util.TextRange(s, e))
    }

    private fun computeFencedRanges(document: Document): List<IntRange> {
        val ranges = mutableListOf<IntRange>()
        var inFence = false
        var fenceStart = 0
        var fenceChar = '`'
        for (i in 0 until document.lineCount) {
            val line = getLineText(document, i).trimStart()
            if (line.startsWith("```") || line.startsWith("~~~")) {
                val ch = line[0]
                if (!inFence) {
                    inFence = true; fenceStart = i; fenceChar = ch
                } else if (ch == fenceChar) {
                    ranges.add(fenceStart..i); inFence = false
                }
            }
        }
        if (inFence) ranges.add(fenceStart until document.lineCount)
        return ranges
    }
}
