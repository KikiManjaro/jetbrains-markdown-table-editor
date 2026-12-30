package com.kikimanjaro.markdowntable.editor

import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.DialogWrapper
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import com.kikimanjaro.markdowntable.clipboard.TableClipboardCodec
import com.kikimanjaro.markdowntable.formatter.MarkdownTableFormatter
import com.kikimanjaro.markdowntable.model.MarkdownTable
import com.kikimanjaro.markdowntable.model.TableAlignment
import com.kikimanjaro.markdowntable.parser.MarkdownTableParser
import com.intellij.openapi.util.TextRange
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Toolkit
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import javax.swing.*

class TableEditorDialog(
    private val project: Project,
    private val editor: Editor,
    private val tableRange: TextRange,
    initialTable: MarkdownTable
) : DialogWrapper(project, true) {

    private var table: MarkdownTable = initialTable.normalized()
    private val gridPanel = TableGridPanel(table)
    private val alignmentCombos = mutableListOf<JComboBox<String>>()
    private val alignmentPanel = JPanel(FlowLayout(FlowLayout.LEFT, 6, 4))

    init {
        title = "Beautiful Markdown Table Editor"
        setSize(780, 480)
        isResizable = true
        rebuildAlignmentBar()
        // sync grid -> table on dialog OK we read from gridPanel
        init()
    }

    private fun rebuildAlignmentBar() {
        alignmentPanel.removeAll()
        alignmentCombos.clear()
        val cols = gridPanel.columnCount
        for (c in 0 until cols) {
            val current = table.alignments.getOrNull(c) ?: TableAlignment.NONE
            val combo = JComboBox(arrayOf("Left", "Center", "Right", "None"))
            combo.selectedItem = when (current) {
                TableAlignment.LEFT -> "Left"
                TableAlignment.CENTER -> "Center"
                TableAlignment.RIGHT -> "Right"
                TableAlignment.NONE -> "None"
            }
            combo.toolTipText = "Column ${c + 1} alignment"
            combo.addActionListener {
                val sel = combo.selectedItem as String
                val align = when (sel) {
                    "Left" -> TableAlignment.LEFT
                    "Center" -> TableAlignment.CENTER
                    "Right" -> TableAlignment.RIGHT
                    else -> TableAlignment.NONE
                }
                val newAligns = table.alignments.toMutableList()
                while (newAligns.size <= c) newAligns.add(TableAlignment.NONE)
                newAligns[c] = align
                table = table.copy(alignments = newAligns)
            }
            val colPanel = JPanel(BorderLayout())
            colPanel.border = JBUI.Borders.empty(2, 4)
            colPanel.add(JLabel("Col ${c + 1}", SwingConstants.CENTER), BorderLayout.NORTH)
            colPanel.add(combo, BorderLayout.CENTER)
            alignmentPanel.add(colPanel)
            alignmentCombos.add(combo)
        }
        alignmentPanel.revalidate()
        alignmentPanel.repaint()
    }

    override fun createCenterPanel(): JComponent {
        val root = JPanel(BorderLayout(8, 8))
        root.border = JBUI.Borders.empty(8)

        // toolbar
        val toolbar = JToolBar()
        toolbar.isFloatable = false
        toolbar.add(makeBtn("＋ Row", "Add row at end") { gridPanel.addRow(); syncTableFromGrid(); rebuildAlignmentBar(); packIfNeeded() })
        toolbar.add(makeBtn("＋ Col", "Add column") { gridPanel.addColumn(); syncTableFromGrid(); rebuildAlignmentBar() })
        toolbar.addSeparator()
        toolbar.add(makeBtn("Insert Row", "Insert row above selection") { gridPanel.insertRowAbove(); syncTableFromGrid() })
        toolbar.add(makeBtn("Insert Col", "Insert column left of selection") { gridPanel.insertColumnLeft(); syncTableFromGrid(); rebuildAlignmentBar() })
        toolbar.addSeparator()
        toolbar.add(makeBtn("Duplicate Row", "Duplicate selected row") { gridPanel.duplicateRow(); syncTableFromGrid() })
        toolbar.add(makeBtn("Move ↑", "Move row up") { gridPanel.moveRow(-1); syncTableFromGrid() })
        toolbar.add(makeBtn("Move ↓", "Move row down") { gridPanel.moveRow(1); syncTableFromGrid() })
        toolbar.addSeparator()
        toolbar.add(makeBtn("Delete Row", "Delete selected row") { gridPanel.deleteRow(); syncTableFromGrid() })
        toolbar.add(makeBtn("Delete Col", "Delete selected column") { gridPanel.deleteColumn(); syncTableFromGrid(); rebuildAlignmentBar() })
        toolbar.addSeparator()
        toolbar.add(makeBtn("Sort A→Z", "Sort by selected column") { gridPanel.sortByColumn(true); syncTableFromGrid() })
        toolbar.addSeparator()
        toolbar.add(makeBtn(
            "Coller Excel/CSV",
            "Remplace tout le contenu de la grille par le presse-papiers (Excel, LibreOffice, Google Sheets, CSV/TSV). Aucune confirmation n'est demandee."
        ) { pasteFromClipboard() })
        toolbar.add(makeBtn(
            "Copier CSV",
            "Copie la table courante au format CSV dans le presse-papiers pour la recoller dans un tableur."
        ) { copyToClipboard() })

        root.add(toolbar, BorderLayout.NORTH)

        // alignment bar
        val alignWrapper = JPanel(BorderLayout())
        alignWrapper.border = BorderFactory.createTitledBorder("Alignment per column")
        alignWrapper.add(alignmentPanel, BorderLayout.CENTER)
        root.add(alignWrapper, BorderLayout.SOUTH)

        // grid
        val scroll = JBScrollPane(gridPanel.table)
        scroll.preferredSize = Dimension(740, 320)
        root.add(scroll, BorderLayout.CENTER)

        // hint
        val hint = JLabel("  Tab / Shift+Tab to navigate  •  Enter to go down  •  Changes apply on OK", SwingConstants.LEFT)
        hint.font = hint.font.deriveFont(11f)
        root.add(hint, BorderLayout.PAGE_END)

        return root
    }

    private fun makeBtn(text: String, tip: String, action: () -> Unit): JButton {
        val b = JButton(text)
        b.toolTipText = tip
        b.addActionListener { action() }
        b.isFocusable = false
        return b
    }

    private fun packIfNeeded() {
        // keep dialog size
    }

    private fun syncTableFromGrid() {
        table = gridPanel.toMarkdownTable(table.alignments)
    }

    private fun pasteFromClipboard() {
        val text = try {
            Toolkit.getDefaultToolkit().systemClipboard.getData(DataFlavor.stringFlavor) as? String
        } catch (e: Exception) {
            null
        }
        if (text.isNullOrEmpty()) return
        val cells = TableClipboardCodec.parse(text)
        if (cells.isEmpty()) return
        val imported = TableClipboardCodec.fromCells(cells, table)
        gridPanel.setData(listOf(imported.headers) + imported.rows)
        table = imported
        rebuildAlignmentBar()
        syncTableFromGrid()
        gridPanel.table.toolTipText =
            "Grille remplacee par le presse-papiers : ${imported.headers.size} colonnes, ${imported.rows.size} lignes de donnees"
    }

    private fun copyToClipboard() {
        val current = gridPanel.toMarkdownTable(table.alignments)
        val csv = TableClipboardCodec.formatCsv(current)
        try {
            Toolkit.getDefaultToolkit().systemClipboard.setContents(StringSelection(csv), null)
        } catch (e: Exception) {
            // Clipboard unavailable: leave the table unchanged.
        }
    }

    override fun doOKAction() {
        syncTableFromGrid()
        // also read alignment combos (already synced on change, but re-read)
        val aligns = alignmentCombos.map {
            when (it.selectedItem as String) {
                "Left" -> TableAlignment.LEFT
                "Center" -> TableAlignment.CENTER
                "Right" -> TableAlignment.RIGHT
                else -> TableAlignment.NONE
            }
        }
        val finalTable = gridPanel.toMarkdownTable(aligns)
        val formatted = MarkdownTableFormatter.format(finalTable)
        WriteCommandAction.runWriteCommandAction(project) {
            val document = editor.document
            document.replaceString(tableRange.startOffset, tableRange.endOffset, formatted)
        }
        super.doOKAction()
    }

    override fun getPreferredFocusedComponent(): JComponent? = gridPanel.table
}
