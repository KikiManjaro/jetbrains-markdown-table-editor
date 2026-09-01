package com.kikimanjaro.markdowntable.intention

import com.intellij.codeInsight.intention.IntentionAction
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.project.Project
import com.intellij.psi.PsiFile
import com.kikimanjaro.markdowntable.formatter.MarkdownTableFormatter
import com.kikimanjaro.markdowntable.parser.MarkdownTableDetector
import com.kikimanjaro.markdowntable.parser.MarkdownTableParser

class FormatTableIntention : IntentionAction {
    override fun getText() = "Format / normalize markdown table"
    override fun getFamilyName() = "Markdown Table"
    override fun isAvailable(project: Project, editor: Editor?, file: PsiFile?): Boolean {
        if (editor == null || file == null) return false
        if (!file.name.endsWith(".md") && !file.name.endsWith(".markdown") && !file.name.endsWith(".mdx")) return false
        return MarkdownTableDetector.detectAtOffset(editor.document, editor.caretModel.offset) != null
    }
    override fun invoke(project: Project, editor: Editor?, file: PsiFile?) {
        if (editor == null) return
        val block = MarkdownTableDetector.detectAtOffset(editor.document, editor.caretModel.offset) ?: return
        val table = MarkdownTableParser.parse(block.lines) ?: return
        val formatted = MarkdownTableFormatter.format(table)
        WriteCommandAction.runWriteCommandAction(project) {
            editor.document.replaceString(block.range.startOffset, block.range.endOffset, formatted)
        }
    }
    override fun startInWriteAction() = true
}
