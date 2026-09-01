package com.kikimanjaro.markdowntable.intention

import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiFile
import com.kikimanjaro.markdowntable.editor.TableEditorDialog
import com.kikimanjaro.markdowntable.parser.MarkdownTableDetector
import com.kikimanjaro.markdowntable.parser.MarkdownTableParser

class EditTableIntention : IntentionAction {
    override fun getText() = "Edit markdown table visually"
    override fun getFamilyName() = "Markdown Table"
    override fun isAvailable(project: Project, editor: Editor?, file: PsiFile?): Boolean {
        if (editor == null || file == null) return false
        if (!file.name.endsWith(".md") && !file.name.endsWith(".markdown") && !file.name.endsWith(".mdx")) return false
        val offset = editor.caretModel.offset
        return MarkdownTableDetector.detectAtOffset(editor.document, offset) != null
    }
    override fun invoke(project: Project, editor: Editor?, file: PsiFile?) {
        if (editor == null) return
        val block = MarkdownTableDetector.detectAtOffset(editor.document, editor.caretModel.offset) ?: return
        val table = MarkdownTableParser.parse(block.lines) ?: return
        TableEditorDialog(project, editor, block.range, table).show()
    }
    override fun startInWriteAction() = false
}
