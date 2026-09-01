package com.kikimanjaro.markdowntable.action

import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.editor.Editor
import com.kikimanjaro.markdowntable.editor.TableEditorDialog
import com.kikimanjaro.markdowntable.formatter.MarkdownTableFormatter
import com.kikimanjaro.markdowntable.parser.MarkdownTableDetector
import com.kikimanjaro.markdowntable.parser.MarkdownTableParser

class EditTableAction : AnAction() {
    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val editor: Editor = e.getData(CommonDataKeys.EDITOR) ?: return
        val document = editor.document
        val offset = editor.caretModel.offset
        val block = MarkdownTableDetector.detectAtOffset(document, offset)
        if (block == null) {
            notify(project, "No markdown table found at caret. Place caret inside a GFM table (| header | ... |).", NotificationType.WARNING)
            return
        }
        val table = MarkdownTableParser.parse(block.lines)
        if (table == null) {
            notify(project, "Could not parse table at caret.", NotificationType.ERROR)
            return
        }
        TableEditorDialog(project, editor, block.range, table).show()
    }

    override fun update(e: AnActionEvent) {
        val editor = e.getData(CommonDataKeys.EDITOR)
        val project = e.project
        val enabled = project != null && editor != null
        e.presentation.isEnabledAndVisible = enabled
    }

    private fun notify(project: com.intellij.openapi.project.Project, content: String, type: NotificationType) {
        NotificationGroupManager.getInstance().getNotificationGroup("Markdown Table Editor")
            .createNotification("Markdown Table Editor", content, type)
            .notify(project)
    }
}
