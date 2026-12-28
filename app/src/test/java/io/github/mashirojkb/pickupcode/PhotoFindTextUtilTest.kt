package io.github.mashirojkb.pickupcode

import io.github.mashirojkb.pickupcode.data.photo.PhotoFindTextUtil
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoFindTextUtilTest {

    @Test
    fun literalCodes_只裁标点噪声不切数字不补横杠() {
        assertEquals(listOf("7615"), PhotoFindTextUtil.literalCodes("-7615").map { it.tail })
        assertEquals(listOf("0286"), PhotoFindTextUtil.literalCodes("*0286").map { it.tail })
        assertEquals(listOf("0540"), PhotoFindTextUtil.literalCodes("\"-0540").map { it.tail })
        assertEquals(listOf("9985"), PhotoFindTextUtil.literalCodes("158-9985").map { it.tail })
        // 连续 6 位数字无法按 OCR 原文确定尾段，绝不主动切分，直接不放行
        assertTrue(PhotoFindTextUtil.literalCodes("441689").isEmpty())
    }

    @Test
    fun literalCodes_完整三段码与前缀提取() {
        val codes = PhotoFindTextUtil.literalCodes("取件码15-8-5739")
        assertEquals(1, codes.size)
        assertEquals("15-8-5739", codes[0].full)
        assertEquals("5739", codes[0].tail)
        assertEquals("15-8", PhotoFindTextUtil.firstFullPrefix("取件码15-8-5739"))
    }

    @Test
    fun lastLargeTails_片区拍照只取末尾大号尾码且保留空格边界() {
        // 末尾唯一大号尾码
        assertEquals(listOf("9675"), PhotoFindTextUtil.lastLargeTails("17-4 9675"))
        // 独立单数字 + 尾码：不能先压缩空格，否则 "0 9675" 变 "09675" 边界失效
        // 放宽到 3 位后 "T-004" 的 "004" 也是独立 3 位数字，但末组优先仍是 "9675"
        assertEquals(listOf("9675", "004"), PhotoFindTextUtil.lastLargeTails("T-004 厚场 0 9675"))
        // 末尾混入小号噪声数字时，末组优先、倒数第二组兜底，最多两组
        assertEquals(
            listOf("1125", "9675"),
            PhotoFindTextUtil.lastLargeTails("B5008 ... 厚场 0 9675 1125 8. 58 SUPOR")
        )
        // 位数不写死 4 位：3 / 4 / 5 位均可作为最后一组数字
        assertEquals(listOf("573"), PhotoFindTextUtil.lastLargeTails("A 12-3 573"))
        assertEquals(listOf("12345"), PhotoFindTextUtil.lastLargeTails("17-4 12345"))
        assertEquals(listOf("12345"), PhotoFindTextUtil.lastLargeTails("取件码17-4-12345"))
        // 连续 6 位数字不切分，直接不放行
        assertTrue(PhotoFindTextUtil.lastLargeTails("441689").isEmpty())
        assertTrue(PhotoFindTextUtil.lastLargeTails("441689 12345").size == 1)
        // 完整三段码取最后尾段
        assertEquals(listOf("5739"), PhotoFindTextUtil.lastLargeTails("取件码15-8-5739"))
        // 全角数字归一化
        assertEquals(listOf("9675"), PhotoFindTextUtil.lastLargeTails("１７-４ ９６７５"))
    }

    @Test
    fun 禁止把OCR误读纠正为目标码() {
        val ocr = PhotoFindTextUtil.literalCodes("5833").map { it.tail }
        assertFalse(ocr.contains("5893"))
        assertTrue(ocr.contains("5833"))
    }

    @Test
    fun normalizeTargets_支持全角与去重() {
        val targets = PhotoFindTextUtil.normalizeTargets(
            listOf(1L to "15-8-5739", 2L to "１５-８-５７３９", 3L to "17-1-9675", 4L to "纯文本无码")
        )
        assertEquals(2, targets.size)
        assertEquals("5739", targets[0].tail)
        assertEquals("15-8", targets[0].shelfPrefix)
        assertEquals("15-8-5739", targets[0].code)
        assertEquals("9675", targets[1].tail)
        assertNull(PhotoFindTextUtil.firstFullPrefix("无码文本"))
    }

    @Test
    fun normalizeTargets_支持3位与5位尾码() {
        val targets = PhotoFindTextUtil.normalizeTargets(
            listOf(1L to "A-2-573", 2L to "17-4-12345", 3L to "纯数字 98765")
        )
        assertEquals(listOf("573", "12345", "98765"), targets.map { it.tail })
        assertEquals("17-4", targets[1].shelfPrefix)
    }
}
