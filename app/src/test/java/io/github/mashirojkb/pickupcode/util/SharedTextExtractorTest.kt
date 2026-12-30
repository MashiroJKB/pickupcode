package io.github.mashirojkb.pickupcode.util

import io.github.mashirojkb.pickupcode.data.repository.PickupRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SharedTextExtractorTest {

    @Test
    fun combineSharedTextMergesSubjectFallsBackToClipAndEnforcesMaxLength() {
        assertNull(SharedTextExtractor.combineSharedText(null, "   ", null))
        assertEquals(
            "【菜鸟驿站】\n凭取件码 1-2-3045 到1号房取件",
            SharedTextExtractor.combineSharedText("【菜鸟驿站】", "凭取件码 1-2-3045 到1号房取件")
        )
        // 正文已包含标题时不重复拼接
        assertEquals(
            "【菜鸟驿站】凭取件码 1-2-3045 到1号房取件",
            SharedTextExtractor.combineSharedText("【菜鸟驿站】", "【菜鸟驿站】凭取件码 1-2-3045 到1号房取件")
        )
        // 正文为空时回退 clipText
        assertEquals(
            "取件码 8-8-1024",
            SharedTextExtractor.combineSharedText(null, "", "  取件码 8-8-1024  ")
        )
        // 超长恶意文本必须被截断在安全上限内
        val huge = "A".repeat(SharedTextExtractor.MAX_SHARED_TEXT_CHARS + 500)
        val truncated = SharedTextExtractor.combineSharedText(null, huge)
        assertEquals(SharedTextExtractor.MAX_SHARED_TEXT_CHARS, truncated?.length)
    }

    @Test
    fun detectsRuleTokenAndFormatsIngestFeedbackConsistently() {
        assertTrue(SharedTextExtractor.isRuleTokenText("【取件码识别规则】[{\"stationNumber\":1}]"))
        assertFalse(SharedTextExtractor.isRuleTokenText("【菜鸟驿站】凭取件码 1-2-3045 取件"))

        assertEquals(
            "智能解析成功：提取 2 个取件码",
            SharedTextExtractor.formatIngestFeedback(
                PickupRepository.IngestMessageReport(recognizedCount = 2, addedOrUpdatedCount = 2),
                isScreenshot = false
            )
        )
        assertEquals(
            "已识别 1 个取件码，均已在待取列表中",
            SharedTextExtractor.formatIngestFeedback(
                PickupRepository.IngestMessageReport(recognizedCount = 1, existingPendingCount = 1),
                isScreenshot = false
            )
        )
        assertEquals(
            "已识别 1 个取件码，均已标记已取或已删除",
            SharedTextExtractor.formatIngestFeedback(
                PickupRepository.IngestMessageReport(recognizedCount = 1, skippedPickedUpOrDismissedCount = 1),
                isScreenshot = false
            )
        )
        assertEquals(
            "未识别到有效取件码",
            SharedTextExtractor.formatIngestFeedback(
                PickupRepository.IngestMessageReport(),
                isScreenshot = false
            )
        )
    }

    @Test
    fun manifestDeclaresTextShareAndProcessTextWithoutForbiddenPermissions() {
        val manifestFile = File("app/src/main/AndroidManifest.xml").takeIf { it.exists() }
            ?: File("../app/src/main/AndroidManifest.xml")
        val manifest = manifestFile.readText(Charsets.UTF_8)
        assertTrue(
            "MainActivity 必须注册 text/plain 系统分享入口",
            manifest.contains("""android:action="android.intent.action.SEND"""") ||
                (manifest.contains("android.intent.action.SEND") && manifest.contains("""android:mimeType="text/plain""""))
        )
        assertTrue(
            "必须声明透明划词中转页 ProcessTextPickupActivity 并注册 ACTION_PROCESS_TEXT",
            manifest.contains("""android:name=".ProcessTextPickupActivity"""") &&
                manifest.contains("android.intent.action.PROCESS_TEXT") &&
                manifest.contains("""android:label="@string/process_text_extract_pickup_code"""")
        )
        assertFalse("零网络红线：严禁声明 INTERNET 权限", manifest.contains("android.permission.INTERNET"))
    }
}
