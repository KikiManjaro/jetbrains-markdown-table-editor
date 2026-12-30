package com.kikimanjaro.markdowntable.editor

import com.intellij.ui.table.JBTable
import com.intellij.util.ui.JBUI
import com.kikimanjaro.markdowntable.model.MarkdownTable
import com.kikimanjaro.markdowntable.model.TableAlignment
import java.awt.Color
import java.awt.Component
import javax.swing.JTable
import javax.swing.table.AbstractTableModel
import javax.swing.table.DefaultTableCellRenderer

class TableGridPanel(initial: MarkdownTable) {

    private val model = TableModel(initial)
    val table: JBTable = JBTable(model).apply {
        rowHeight = 26
        setShowGrid(true)
        gridColor = Color(0xE0E0E0)
        isStriped = true
        tableHeader.reorderingAllowed = false
        tableHeader.defaultRenderer = HeaderRenderer()
        setDefaultRenderer(Any::class.java, CellRenderer())
        putClientProperty("terminateEditOnFocusLost", true)
        autoResizeMode = JTable.AUTO_RESIZE_ALL_COLUMNS
    }

    val columnCount: Int get() = model.columnCount
    val rowCount: Int get() = model.rowCount

    fun addRow() { model.addRow() }
    fun addColumn() { model.addColumn() }
    fun insertRowAbove() { val r = selectedRow(); model.insertRow(if (r < 0) model.rowCount else maxOf(1, r)) }
    fun insertColumnLeft() { val c = selectedColumn(); model.insertColumn(if (c < 0) model.columnCount else c) }
    fun duplicateRow() { val r = selectedRow(); if (r >= 0) model.duplicateRow(r) }
    fun deleteRow() { val r = selectedRow(); if (r >= 0 && model.rowCount > 1) model.deleteRow(r) }
    fun deleteColumn() { val c = selectedColumn(); if (c >= 0 && model.columnCount > 1) model.deleteColumn(c) }
    fun moveRow(delta: Int) { val r = selectedRow(); if (r >= 0) model.moveRow(r, delta) }
    fun sortByColumn(asc: Boolean) { val c = selectedColumn().takeIf { it >= 0 } ?: 0; model.sortByColumn(c, asc) }

    /** Replaces the whole grid content with [rows]; the first row is shown as the header. */
    fun setData(rows: List<List<String>>) { model.setData(rows) }

    private fun selectedRow(): Int = table.selectedRow
    private fun selectedColumn(): Int = table.selectedColumn

    fun toMarkdownTable(alignments: List<TableAlignment>): MarkdownTable {
        val headers = (0 until model.columnCount).map { c -> model.getValueAt(0, c)?.toString() ?: "" }
        val rows = (1 until model.rowCount).map { r -> (0 until model.columnCount).map { c -> model.getValueAt(r, c)?.toString() ?: "" } }
        return MarkdownTable(headers = headers, alignments = alignments, rows = rows, hasHeader = true)
    }

    private class TableModel(initial: MarkdownTable) : AbstractTableModel() {
        private val data: MutableList<MutableList<String>> = mutableListOf()

        init {
            data.add(initial.headers.toMutableList())
            for (row in initial.rows) data.add(row.toMutableList())
            normalizeWidths()
        }

        override fun getRowCount(): Int = data.size
        override fun getColumnCount(): Int = data.maxOfOrNull { it.size } ?: 0
        override fun getColumnName(column: Int): String = "Column ${column + 1}"
        override fun getValueAt(row: Int, col: Int): Any = data.getOrNull(row)?.getOrNull(col) ?: ""
        override fun isCellEditable(row: Int, col: Int): Boolean = true
        override fun setValueAt(v: Any?, row: Int, col: Int) {
            ensureSize(row, col)
            data[row][col] = v?.toString() ?: ""
            fireTableCellUpdated(row, col)
        }

        fun addRow() { data.add(MutableList(columnCount) { "" }); normalizeWidths(); fireTableDataChanged() }
        fun addColumn() { for (r in data) r.add(""); fireTableStructureChanged() }
        fun insertRow(at: Int) { data.add(at.coerceIn(0, data.size), MutableList(columnCount) { "" }); fireTableDataChanged() }
        fun insertColumn(at: Int) { for (r in data) r.add(at.coerceIn(0, r.size), ""); fireTableStructureChanged() }
        fun deleteRow(at: Int) { if (data.size > 1) { data.removeAt(at); fireTableDataChanged() } }
        fun deleteColumn(at: Int) { for (r in data) if (at in r.indices) r.removeAt(at); fireTableStructureChanged() }
        fun duplicateRow(at: Int) { if (at in data.indices) { data.add(at + 1, data[at].toMutableList()); fireTableDataChanged() } }
        fun moveRow(from: Int, delta: Int) {
            val to = from + delta
            if (from in data.indices && to in data.indices && from != 0 && to != 0) {
                val tmp = data[from]; data[from] = data[to]; data[to] = tmp; fireTableDataChanged()
            }
        }
        fun setData(rows: List<List<String>>) {
            data.clear()
            if (rows.isEmpty()) {
                data.add(mutableListOf(""))
            } else {
                for (r in rows) data.add(r.toMutableList())
            }
            normalizeWidths()
            fireTableStructureChanged()
        }
        fun sortByColumn(col: Int, asc: Boolean) {
            if (data.size <= 2) return
            val header = data[0]
            val body = data.drop(1).toMutableList()
            body.sortWith(compareBy { it.getOrNull(col) ?: "" })
            if (!asc) body.reverse()
            data.clear(); data.add(header); data.addAll(body); fireTableDataChanged()
        }
        private fun ensureSize(row: Int, col: Int) {
            while (data.size <= row) data.add(MutableList(columnCount) { "" })
            for (r in data) while (r.size <= col) r.add("")
        }
        private fun normalizeWidths() { val cols = columnCount; for (r in data) while (r.size < cols) r.add("") }
    }

    private class HeaderRenderer : DefaultTableCellRenderer() {
        init { horizontalAlignment = CENTER }
        override fun getTableCellRendererComponent(table: JTable, value: Any?, isSelected: Boolean, hasFocus: Boolean, row: Int, column: Int): Component {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column)
            text = value?.toString() ?: ""
            font = font.deriveFont(java.awt.Font.BOLD, 12f)
            background = Color(0xF5F0FF)
            foreground = Color(0x5A3E99)
            border = JBUI.Borders.empty(4, 6)
            return this
        }
    }

    private class CellRenderer : DefaultTableCellRenderer() {
        override fun getTableCellRendererComponent(table: JTable, value: Any?, isSelected: Boolean, hasFocus: Boolean, row: Int, column: Int): Component {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column)
            text = value?.toString() ?: ""
            border = JBUI.Borders.empty(3, 6)
            if (!isSelected) {
                background = if (row % 2 == 0) Color.WHITE else Color(0xF9F7FF)
            }
            return this
        }
    }
}
