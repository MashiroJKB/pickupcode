package io.github.mashirojkb.pickupcode.data.parser

import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.util.AppLanguage
import io.github.mashirojkb.pickupcode.util.AppLocalizer
import io.github.mashirojkb.pickupcode.util.OcrTextBlock
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeChatStoreAndWaybillTailTest {

    private val defaultRules = listOf(
        StationRule(1, "1号快递房", listOf("1号快递房", "1号房"), 1),
        StationRule(2, "2号快递房", listOf("2号快递房", "2号房", "家属区快递服务点2号房"), 2),
        StationRule(3, "3号快递房", listOf("3号快递房", "3号房"), 3)
    )

    @Test
    fun `extracts clean product title from WeChat Store logistics screenshot without map POI or thumbnail noise`() {
        val blocks = listOf(
            // 顶部地图 POI 与地图按钮（绝不可被误作商品备注）
            OcrTextBlock("待取件", left = 430.0, centerY = 230.0, height = 42.0, confidence = 0.99f, right = 590.0),
            OcrTextBlock("已放入代收点", left = 410.0, centerY = 290.0, height = 34.0, confidence = 0.98f, right = 630.0),
            OcrTextBlock("甲乙丙丁汽", left = 860.0, centerY = 390.0, height = 32.0, confidence = 0.95f, right = 1050.0),
            OcrTextBlock("展开地图", left = 800.0, centerY = 480.0, height = 36.0, confidence = 0.99f, right = 1010.0),
            // 物流主卡片
            OcrTextBlock("圆通速递 YT3953781003323", left = 80.0, centerY = 635.0, height = 38.0, confidence = 0.99f, right = 670.0),
            OcrTextBlock("联系物流客服", left = 740.0, centerY = 635.0, height = 36.0, confidence = 0.99f, right = 990.0),
            OcrTextBlock("送货至：陕西省西安市长安区长安区…", left = 140.0, centerY = 760.0, height = 36.0, confidence = 0.98f, right = 920.0),
            OcrTextBlock("待取件", left = 145.0, centerY = 885.0, height = 42.0, confidence = 0.99f, right = 290.0),
            OcrTextBlock("代收点 | 取件码 30-4-3101", left = 180.0, centerY = 1020.0, height = 46.0, confidence = 0.99f, right = 820.0),
            OcrTextBlock("地址：「代收点」家属区快递服务点2", left = 180.0, centerY = 1110.0, height = 34.0, confidence = 0.98f, right = 930.0),
            OcrTextBlock("号房", left = 180.0, centerY = 1165.0, height = 34.0, confidence = 0.98f, right = 260.0),
            OcrTextBlock("您的快件已到达[代收点](家属区快递服务", left = 145.0, centerY = 1300.0, height = 34.0, confidence = 0.97f, right = 960.0),
            OcrTextBlock("点2号房)师大家属区2号房快递服 展开", left = 145.0, centerY = 1365.0, height = 34.0, confidence = 0.97f, right = 960.0),
            OcrTextBlock("2026年12月23日 17:08:03", left = 145.0, centerY = 1445.0, height = 30.0, confidence = 0.98f, right = 620.0),
            // 下方「包裹内商品」独立卡片（含左侧缩略图印刷小字）
            OcrTextBlock("包裹内商品", left = 75.0, centerY = 1715.0, height = 40.0, confidence = 0.99f, right = 310.0),
            OcrTextBlock("PILOT", left = 195.0, centerY = 1810.0, height = 22.0, confidence = 0.95f, right = 260.0),
            OcrTextBlock("日本PILOT百乐P500金标…", left = 300.0, centerY = 1815.0, height = 40.0, confidence = 0.99f, right = 840.0),
            OcrTextBlock("¥6.50", left = 890.0, centerY = 1815.0, height = 38.0, confidence = 0.99f, right = 1010.0),
            OcrTextBlock("P500", left = 195.0, centerY = 1850.0, height = 36.0, confidence = 0.96f, right = 265.0),
            OcrTextBlock("金标款【1支黑色】0.5；默", left = 300.0, centerY = 1895.0, height = 34.0, confidence = 0.99f, right = 830.0),
            OcrTextBlock("x1", left = 960.0, centerY = 1895.0, height = 32.0, confidence = 0.99f, right = 1005.0),
            OcrTextBlock("单支装", left = 195.0, centerY = 1945.0, height = 24.0, confidence = 0.94f, right = 265.0),
            OcrTextBlock("认书写粗细", left = 300.0, centerY = 1955.0, height = 34.0, confidence = 0.99f, right = 500.0),
            OcrTextBlock("7天无理由", left = 300.0, centerY = 2025.0, height = 28.0, confidence = 0.98f, right = 470.0),
            // 底部推荐流（必须被截断）
            OcrTextBlock("你可能还喜欢", left = 380.0, centerY = 2230.0, height = 36.0, confidence = 0.99f, right = 680.0),
            OcrTextBlock("100%原生木浆", left = 600.0, centerY = 2340.0, height = 38.0, confidence = 0.98f, right = 1020.0)
        )

        val lines = ScreenshotOcrHelper.assembleBlocksToLines(blocks, imageHeight = 2400, imageWidth = 1080)
        val rawText = lines.joinToString("\n") { it.text }
        val results = PickupMessageParser.parseScreenshot(
            rawText = rawText,
            stationRules = defaultRules,
            ocrLines = lines
        )

        assertEquals(1, results.size)
        assertEquals("30-4-3101", results[0].code)
        assertEquals(2, results[0].stationNumber)
        assertEquals("日本PILOT百乐P500金标", results[0].productName)
    }

    @Test
    fun `extracts waybill last 5 digits when SMS only has waybill tail query`() {
        val sms = "【驿站通知】您的包裹已到达2号快递房，凭快递单号后五位84920查询取件信息。"
        val results = PickupMessageParser.parse(sms, defaultRules)

        assertEquals(1, results.size)
        assertEquals("单号后5位 84920", results[0].code)
        assertEquals(2, results[0].stationNumber)
    }

    @Test
    fun `supports 4, 5, and 6 digit waybill tails and Arabic digit forms`() {
        val sms4 = "【快递通知】您的快件已到1号快递房，请凭运单号后4位6789取件。"
        val res4 = PickupMessageParser.parse(sms4, defaultRules)
        assertEquals(1, res4.size)
        assertEquals("单号后4位 6789", res4[0].code)
        assertEquals(1, res4[0].stationNumber)

        val sms6 = "【菜鸟驿站】包裹已到3号房，凭快递单号后六位123456查询取件信息"
        val res6 = PickupMessageParser.parse(sms6, defaultRules)
        assertEquals(1, res6.size)
        assertEquals("单号后6位 123456", res6[0].code)
        assertEquals(3, res6[0].stationNumber)
    }

    @Test
    fun `does not emit waybill tail fallback when regular pickup code already exists`() {
        val sms = "【菜鸟驿站】取件码12-3-4567，包裹已到达1号快递房，凭快递单号后五位84920查询取件信息。"
        val results = PickupMessageParser.parse(sms, defaultRules)

        assertEquals(1, results.size)
        assertEquals("12-3-4567", results[0].code)
    }

    @Test
    fun `localizes waybill tail prefix cleanly in English`() {
        assertEquals(
            "Last 5: 84920",
            AppLocalizer.translate("单号后5位 84920", AppLanguage.EN)
        )
        assertTrue(AppLocalizer.translate("单号后5位 84920", AppLanguage.ZH_TW).contains("84920"))
    }
}
