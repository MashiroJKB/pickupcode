package io.github.mashirojkb.pickupcode

import io.github.mashirojkb.pickupcode.util.OcrTextBlock
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 回归验证：多通道 OCR 合并必须是非破坏性的，且只采用 OCR 字面原文。
 * 对应真实截图 99efa590.jpg 上旧投票逻辑误杀 2/3 取件码的问题。
 */
class ScreenshotOcrMergeTest {

    private fun block(
        text: String,
        centerY: Double,
        height: Double = 20.0,
        confidence: Float = 0.99f
    ) = OcrTextBlock(
        text = text,
        left = 100.0,
        centerY = centerY,
        height = height,
        confidence = confidence,
        right = 300.0
    )

    private fun codesOf(blocks: List<OcrTextBlock>): List<String> =
        blocks.flatMap { ScreenshotOcrHelper.strictTripleCodes(it.text) }

    @Test
    fun contrastChannelCannotDeleteCorrectPrimaryCodes() {
        val primary = listOf(
            block("又件码4-4-1689", 381.0, confidence = 0.992f),
            block("又件码15-8-4156", 540.0, confidence = 0.991f),
            block("文件码17-1-9766", 698.0, confidence = 0.985f)
        )
        val contrast = listOf(
            block("又件码4-4-1689", 388.0, confidence = 0.976f),
            block("X-515-8-4156", 542.0, confidence = 0.950f)
        )
        val merged = ScreenshotOcrHelper.mergeOcrBlocks(primary, listOf(contrast))
        assertEquals(listOf("4-4-1689", "15-8-4156", "17-1-9766"), codesOf(merged))
        assertEquals(3, merged.size)
        assertFalse(merged.any { it.text.contains("X-515") })
    }

    @Test
    fun betterLiteralReplacesSameVisualLineWithoutConcatenation() {
        val primary = listOf(block("件码4-4-1689", 381.0, confidence = 0.98f))
        val candidate = listOf(block("取件码4-4-1689", 383.0, confidence = 0.995f))
        val merged = ScreenshotOcrHelper.mergeOcrBlocks(primary, listOf(candidate))
        assertEquals(1, merged.size)
        assertEquals("取件码4-4-1689", merged.first().text)
        assertEquals(listOf("4-4-1689"), codesOf(merged))
    }

    @Test
    fun uniqueStrictTripleFromExtraChannelIsAdded() {
        val primary = listOf(block("取件码4-4-1689", 381.0))
        val candidate = listOf(block("取件码9-9-2222", 900.0))
        val merged = ScreenshotOcrHelper.mergeOcrBlocks(primary, listOf(candidate))
        assertEquals(listOf("4-4-1689", "9-9-2222"), codesOf(merged))
    }

    @Test
    fun garbledExtraLiteralNeverConstructsOrCorrectsCode() {
        val primary = listOf(block("取件码15-8-4156", 540.0))
        val candidate = listOf(block("15 8 4156", 542.0, confidence = 0.999f))
        val merged = ScreenshotOcrHelper.mergeOcrBlocks(primary, listOf(candidate))
        assertEquals(listOf("15-8-4156"), codesOf(merged))
        assertTrue(merged.any { it.text == "取件码15-8-4156" })
        assertFalse(merged.any { it.text == "15 8 4156" })
    }

    @Test
    fun strictTripleCodesRejectsContinuousDigitsAndSpacedTriplets() {
        assertTrue(ScreenshotOcrHelper.strictTripleCodes("取件码4-4-1689").contains("4-4-1689"))
        assertTrue(ScreenshotOcrHelper.strictTripleCodes("441689").isEmpty())
        assertTrue(ScreenshotOcrHelper.strictTripleCodes("13 3 2326").isEmpty())
        assertTrue(ScreenshotOcrHelper.strictTripleCodes("X-515-8-4156").isEmpty())
    }
}
