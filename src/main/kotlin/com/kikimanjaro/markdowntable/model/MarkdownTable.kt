package com.kikimanjaro.markdowntable.model

data class MarkdownTable(
    val headers: List<String>,
    val alignments: List<TableAlignment>,
    val rows: List<List<String>>,
    val hasHeader: Boolean = true
) {
    val columnCount: Int get() = maxOf(
        headers.size,
        alignments.size,
        rows.maxOfOrNull { it.size } ?: 0
    )

    fun normalized(): MarkdownTable {
        val cols = columnCount
        fun pad(list: List<String>, fill: String = ""): List<String> =
            list + List(maxOf(0, cols - list.size)) { fill }
        return copy(
            headers = pad(headers),
            alignments = padAlignments(cols),
            rows = rows.map { pad(it) }
        )
    }

    private fun padAlignments(cols: Int): List<TableAlignment> =
        alignments + List(maxOf(0, cols - alignments.size)) { TableAlignment.NONE }

    fun withCell(row: Int, col: Int, value: String): MarkdownTable {
        // row -1 = header, 0..n = data rows
        return if (row == -1) {
            val h = headers.toMutableList()
            while (h.size <= col) h.add("")
            h[col] = value
            copy(headers = h)
        } else {
            val r = rows.toMutableList()
            while (r.size <= row) r.add(List(columnCount) { "" })
            val rowList = r[row].toMutableList()
            while (rowList.size <= col) rowList.add("")
            rowList[col] = value
            r[row] = rowList
            copy(rows = r)
        }
    }
}
