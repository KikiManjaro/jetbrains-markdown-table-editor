package com.kikimanjaro.markdowntable.action

import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.util.ui.JBUI
import com.kikimanjaro.markdowntable.formatter.MarkdownTableFormatter
import com.kikimanjaro.markdowntable.model.MarkdownTable
import com.kikimanjaro.markdowntable.model.TableAlignment
import java.awt.BorderLayout
import java.awt.GridLayout
import javax.swing.*

class InsertTableAction : AnAction() {
    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val editor = e.getData(CommonDataKeys.EDITOR) ?: return
        val dialog = InsertDialog(project)
        if (!dialog.showAndGet()) return
        val table = MarkdownTable(
            headers = (1..dialog.cols).map { "Header $it" },
            alignments = List(dialog.cols) { dialog.alignment },
            rows = List(dialog.rows) { r -> List(dialog.cols) { c -> "Cell ${r + 1}-${c + 1}" } }
        )
        val formatted = MarkdownTableFormatter.format(table)
        WriteCommandAction.runWriteCommandAction(project) {
            val offset = editor.caretModel.offset
            val doc = editor.document
            // ensure newline before if not at line start
            val text = if (offset > 0 && doc.text.getOrNull(offset - 1) != '\n') "\n" + formatted + "\n" else formatted + "\n"
            doc.insertString(offset, text)
        }
    }

    private class InsertDialog(project: com.intellij.openapi.project.Project) : DialogWrapper(project) {
        var rows = 3
        var cols = 3
        var alignment = TableAlignment.NONE
        private val rowSpinner = JSpinner(SpinnerNumberModel(3, 1, 20, 1))
        private val colSpinner = JSpinner(SpinnerNumberModel(3, 1, 12, 1))
        private val alignCombo = JComboBox(arrayOf("None", "Left", "Center", "Right"))

        init { title = "Insert Markdown Table"; init() }

        override fun createCenterPanel(): JComponent {
            val panel = JPanel(BorderLayout(12, 12))
            panel.border = JBUI.Borders.empty(12)
            val grid = JPanel(GridLayout(3, 2, 8, 8))
            grid.add(JLabel("Rows (body):")); grid.add(rowSpinner)
            grid.add(JLabel("Columns:")); grid.add(colSpinner)
            grid.add(JLabel("Alignment:")); grid.add(alignCombo)
            panel.add(grid, BorderLayout.CENTER)
            val hint = JLabel("<html><small>Headers will be <code>Header 1..N</code>. Edit after insert with <b>Edit Table</b>.</small></html>")
            panel.add(hint, BorderLayout.SOUTH)
            return panel
        }

        override fun doOKAction() {
            rows = (rowSpinner.value as Int)
            cols = (colSpinner.value as Int)
            alignment = when (alignCombo.selectedItem) {
                "Left" -> TableAlignment.LEFT
                "Center" -> TableAlignment.CENTER
                "Right" -> TableAlignment.RIGHT
                else -> TableAlignment.NONE
            }
            super.doOKAction()
        }
    }
}
