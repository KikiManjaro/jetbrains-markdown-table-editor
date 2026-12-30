package com.kikimanjaro.markdowntable.clipboard

import com.kikimanjaro.markdowntable.model.MarkdownTable
import com.kikimanjaro.markdowntable.model.TableAlignment

/**
 * Pure (Swing-free, IntelliJ-free) codec for moving tabular data between a
 * spreadsheet (Excel, LibreOffice, Google Sheets) and the Markdown table model.
 */
object TableClipboardCodec {

    /**
     * Detects the column separator used by a clipboard payload.
     *
     * Decision rules, in order:
     * 1. If the text contains at least one tab character ('\t'), return '\t'.
     * 2. Otherwise, if the text contains at least one semicolon (';'), return ';'.
     * 3. Otherwise, return ',' (comma CSV).
     */
    fun detectSeparator(text: String): Char = when {
        text.contains('\t') -> '\t'
        text.contains(';') -> ';'
        else -> ','
    }

    /**
     * Parses delimited text (CSV/TSV) following the RFC 4180 conventions.
     *
     * Decision rules:
     * - Fields may be wrapped in double quotes; a doubled quote ("") inside a
     *   quoted field is decoded as a single literal quote.
     * - Quoted fields may contain the separator and line breaks; those line
     *   breaks are preserved inside the field value.
     * - Record separators are \r\n, \n or \r, all treated identically.
     * - Trailing empty lines are dropped; an empty input yields an empty list.
     * - Rows with differing column counts are kept as-is (the normalizer pads them later).
     * - Unquoted fields are preserved verbatim (no trimming).
     */
    fun parse(text: String, separator: Char = detectSeparator(text)): List<List<String>> {
        if (text.isEmpty()) return emptyList()

        val rows = mutableListOf<MutableList<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var fieldStarted = false
        var i = 0
        val n = text.length

        fun endField() {
            row.add(field.toString())
            field.setLength(0)
            fieldStarted = false
        }

        fun endRecord() {
            endField()
            rows.add(row)
            row = mutableListOf()
        }

        while (i < n) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < n && text[i + 1] == '"') {
                        field.append('"')
                        i += 2
                    } else {
                        inQuotes = false
                        i++
                    }
                } else {
                    field.append(ch)
                    i++
                }
                continue
            }
            when {
                ch == '"' && field.isEmpty() && !fieldStarted -> {
                    inQuotes = true
                    fieldStarted = true
                    i++
                }
                ch == separator -> {
                    endField()
                    i++
                }
                ch == '\r' -> {
                    endRecord()
                    i = if (i + 1 < n && text[i + 1] == '\n') i + 2 else i + 1
                }
                ch == '\n' -> {
                    endRecord()
                    i++
                }
                else -> {
                    field.append(ch)
                    i++
                }
            }
        }

        if (field.isNotEmpty() || row.isNotEmpty() || fieldStarted) {
            endRecord()
        }

        while (rows.isNotEmpty() && rows.last().size == 1 && rows.last()[0].isEmpty()) {
            rows.removeAt(rows.size - 1)
        }
        return rows
    }

    /**
     * Serializes a [MarkdownTable] as CSV with the given separator.
     *
     * Decision rules:
     * - The header row is emitted first when [MarkdownTable.hasHeader] is true,
     *   followed by all data rows, joined by \n.
     * - A field is quoted only when necessary, that is when it contains the
     *   separator, a double quote, a line break (\n or \r), or leading/trailing
     *   whitespace.
     * - Inside a quoted field, double quotes are doubled ("").
     */
    fun formatCsv(table: MarkdownTable, separator: Char = ','): String {
        val lines = mutableListOf<String>()
        if (table.hasHeader) lines.add(formatRow(table.headers, separator))
        for (row in table.rows) lines.add(formatRow(row, separator))
        return lines.joinToString("\n")
    }

    /**
     * Serializes a [MarkdownTable] as tab-separated values.
     *
     * Decision rules: identical to [formatCsv] with separator '\t', so a cell
     * containing a tab, a quote, a line break or leading/trailing whitespace
     * is quoted and internal quotes are doubled.
     */
    fun formatTsv(table: MarkdownTable): String = formatCsv(table, '\t')

    /**
     * Builds a normalized [MarkdownTable] from raw spreadsheet cells.
     *
     * Decision rules:
     * - The first row becomes the headers when the existing table has headers
     *   (that is, when [existing] is null or [MarkdownTable.hasHeader] is true);
     *   otherwise every row is a data row.
     * - The result is normalized with [MarkdownTable.normalized], padding short
     *   rows and headers with empty cells up to the widest row.
     * - Alignments from [existing] are preserved for the columns that existed,
     *   and new columns default to [TableAlignment.NONE]. Extras beyond the new
     *   column count are dropped.
     */
    fun fromCells(cells: List<List<String>>, existing: MarkdownTable? = null): MarkdownTable {
        val hasHeader = existing?.hasHeader != false
        val headers = if (hasHeader && cells.isNotEmpty()) cells.first() else emptyList()
        val rows = if (hasHeader) cells.drop(1) else cells
        val cols = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0)
        val alignments = List(cols) { c ->
            existing?.alignments?.getOrNull(c) ?: TableAlignment.NONE
        }
        return MarkdownTable(
            headers = headers,
            alignments = alignments,
            rows = rows,
            hasHeader = hasHeader
        ).normalized()
    }

    private fun formatRow(fields: List<String>, separator: Char): String =
        fields.joinToString(separator.toString()) { formatField(it, separator) }

    private fun formatField(field: String, separator: Char): String {
        val needsQuoting = field.any { it == separator || it == '"' || it == '\n' || it == '\r' } ||
            (field.isNotEmpty() && (field.first().isWhitespace() || field.last().isWhitespace()))
        return if (needsQuoting) {
            "\"" + field.replace("\"", "\"\"") + "\""
        } else {
            field
        }
    }
}
