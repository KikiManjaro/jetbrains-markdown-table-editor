package com.kikimanjaro.markdowntable.parser

import com.kikimanjaro.markdowntable.model.MarkdownTable
import com.kikimanjaro.markdowntable.model.TableAlignment

object MarkdownTableParser {

    fun parse(lines: List<String>): MarkdownTable? {
        if (lines.size < 2) return null
        val headerCells = splitRow(lines[0]) ?: return null
        val sepCells = splitRow(lines[1]) ?: return null
        if (!isSeparatorRow(sepCells)) return null
        val alignments = sepCells.map { TableAlignment.fromSeparator(it) }
        val dataRows = lines.drop(2).mapNotNull { line ->
            if (line.trim().isEmpty()) null else splitRow(line)
        }
        return MarkdownTable(
            headers = headerCells,
            alignments = alignments,
            rows = dataRows,
            hasHeader = true
        )
    }

    fun parseFromText(text: String): MarkdownTable? {
        val lines = text.trim().lines().filter { it.isNotBlank() }
        return parse(lines)
    }

    fun splitRow(line: String): List<String>? {
        val trimmed = line.trim()
        if (!trimmed.contains("|")) return null
        // remove leading/trailing pipe for easier split, but keep empty cells meaningful
        var s = trimmed
        if (s.startsWith("|")) s = s.substring(1)
        if (s.endsWith("|")) s = s.substring(0, s.length - 1)
        return s.split("|").map { it.trim() }
    }

    fun isSeparatorRow(cells: List<String>): Boolean {
        if (cells.isEmpty()) return false
        return cells.all { c ->
            val t = c.trim()
            t.matches(Regex("^:?-{1,}:?$")) || t.matches(Regex("^:?-{3,}:?$"))
        }
    }
}
