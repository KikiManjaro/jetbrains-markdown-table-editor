package com.kikimanjaro.markdowntable.action

import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.command.WriteCommandAction
import com.kikimanjaro.markdowntable.formatter.MarkdownTableFormatter
import com.kikimanjaro.markdowntable.parser.MarkdownTableDetector
import com.kikimanjaro.markdowntable.parser.MarkdownTableParser

class FormatTableAction : AnAction() {
    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val editor = e.getData(CommonDataKeys.EDITOR) ?: return
        val document = editor.document
        val offset = editor.caretModel.offset
        val block = MarkdownTableDetector.detectAtOffset(document, offset)
        if (block == null) {
            NotificationGroupManager.getInstance().getNotificationGroup("Markdown Table Editor")
                .createNotification("Markdown Table", "No table at caret to format.", NotificationType.WARNING).notify(project)
            return
        }
        val table = MarkdownTableParser.parse(block.lines) ?: return
        val formatted = MarkdownTableFormatter.format(table)
        WriteCommandAction.runWriteCommandAction(project) {
            document.replaceString(block.range.startOffset, block.range.endOffset, formatted)
        }
        NotificationGroupManager.getInstance().getNotificationGroup("Markdown Table Editor")
            .createNotification("Markdown Table", "Table formatted — pipes aligned.", NotificationType.INFORMATION).notify(project)
    }
}
