package io.github.mashirojkb.pickupcode.util

import android.content.Context
import android.content.Intent
import io.github.mashirojkb.pickupcode.data.repository.PickupRepository

/**
 * 系统分享文本（ACTION_SEND text/plain）与长按划词菜单（ACTION_PROCESS_TEXT）公共提取与反馈格式化工具。
 */
object SharedTextExtractor {

    internal const val MAX_SHARED_TEXT_CHARS = 8192
    private const val RULE_TOKEN_PREFIX = "【取件码识别规则】"

    internal fun combineSharedText(
        subject: String?,
        text: String?,
        clipText: String? = null
    ): String? {
        val cleanSubject = subject?.trim().orEmpty()
        val primaryBody = text?.trim().orEmpty().ifEmpty { clipText?.trim().orEmpty() }
        val combined = when {
            primaryBody.isEmpty() -> cleanSubject
            cleanSubject.isEmpty() -> primaryBody
            primaryBody.contains(cleanSubject) -> primaryBody
            else -> "$cleanSubject\n$primaryBody"
        }.trim()
        if (combined.isEmpty()) return null
        return combined.take(MAX_SHARED_TEXT_CHARS)
    }

    internal fun isRuleTokenText(text: String): Boolean =
        text.contains(RULE_TOKEN_PREFIX)

    internal fun formatIngestFeedback(
        report: PickupRepository.IngestMessageReport,
        isScreenshot: Boolean = false
    ): String {
        if (report.addedOrUpdatedCount > 0) {
            return if (isScreenshot) {
                "截图识别成功：提取 ${report.addedOrUpdatedCount} 个取件码"
            } else {
                "智能解析成功：提取 ${report.addedOrUpdatedCount} 个取件码"
            }
        }
        val recognized = report.recognizedCount
        if (recognized <= 0) {
            return if (isScreenshot) "未在截图中识别到有效取件码" else "未识别到有效取件码"
        }
        return when {
            report.existingPendingCount > 0 && report.skippedPickedUpOrDismissedCount > 0 ->
                "已识别 $recognized 个取件码，均已在待取或已取记录中"
            report.existingPendingCount > 0 ->
                "已识别 $recognized 个取件码，均已在待取列表中"
            report.skippedPickedUpOrDismissedCount > 0 ->
                "已识别 $recognized 个取件码，均已标记已取或已删除"
            else ->
                if (isScreenshot) "未在截图中识别到新的有效取件码" else "未识别到新的有效取件码"
        }
    }

    fun extractFromSendIntent(context: Context, intent: Intent?): String? {
        if (intent == null || intent.action != Intent.ACTION_SEND) return null
        val mime = intent.type.orEmpty()
        if (mime.isNotEmpty() && !mime.startsWith("text/")) return null

        val subject = intent.getCharSequenceExtra(Intent.EXTRA_SUBJECT)?.toString()
        val extraText = intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            ?: intent.getStringExtra(Intent.EXTRA_TEXT)
        val clipText = if (extraText.isNullOrBlank()) {
            runCatching {
                intent.clipData
                    ?.takeIf { it.itemCount > 0 }
                    ?.getItemAt(0)
                    ?.coerceToText(context)
                    ?.toString()
            }.getOrNull()
        } else {
            null
        }
        return combineSharedText(subject = subject, text = extraText, clipText = clipText)
    }

    fun extractFromProcessTextIntent(intent: Intent?): String? {
        if (intent == null || intent.action != Intent.ACTION_PROCESS_TEXT) return null
        val selected = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
            ?: intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT_READONLY)?.toString()
        return combineSharedText(subject = null, text = selected)
    }
}
