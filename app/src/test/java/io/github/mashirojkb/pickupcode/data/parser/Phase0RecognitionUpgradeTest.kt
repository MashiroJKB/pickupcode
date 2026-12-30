package io.github.mashirojkb.pickupcode.data.parser

import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.service.PickupNotificationListenerService
import io.github.mashirojkb.pickupcode.util.OcrRecognizedLine
import io.github.mashirojkb.pickupcode.util.OcrTextBlock
import io.github.mashirojkb.pickupcode.util.OverdueAlertHelper
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase0RecognitionUpgradeTest {

    private val defaultRules = SettingsDataStore.defaultStationRules()

    // ===== 0.1 Bug 1：菜鸟详情页顶部商品栏锚点 & 代收点名称强过滤 =====

    @Test
    fun `bug1 cainiao detail extracts top overlay product title and never picks station store name`() {
        val ocrLines = listOf(
            OcrRecognizedLine("新养道零乳糖牛奶全脂型…", centerYRatio = 0.08f, heightRatio = 0.025f),
            OcrRecognizedLine("聚划算 查看商品 >", centerYRatio = 0.11f, heightRatio = 0.022f),
            OcrRecognizedLine("管家", centerYRatio = 0.09f, heightRatio = 0.020f),
            OcrRecognizedLine("当前在代收点", centerYRatio = 0.20f, heightRatio = 0.022f),
            OcrRecognizedLine("顺丰速运SF5179570814066 复制 分享", centerYRatio = 0.42f, heightRatio = 0.024f),
            OcrRecognizedLine("待取件 旧物回收", centerYRatio = 0.46f, heightRatio = 0.024f),
            OcrRecognizedLine("示范大学店", centerYRatio = 0.51f, heightRatio = 0.026f),
            OcrRecognizedLine("某省某市某区东侧示范路… 打电话", centerYRatio = 0.54f, heightRatio = 0.022f),
            OcrRecognizedLine("B9-8205 可能是大重件", centerYRatio = 0.60f, heightRatio = 0.036f),
            OcrRecognizedLine("送至 某市 某区 示范街道 示范校区北园", centerYRatio = 0.67f, heightRatio = 0.024f),
            OcrRecognizedLine("张*三 13800001111-9558 隐私小号", centerYRatio = 0.70f, heightRatio = 0.022f)
        )
        val fullText = ocrLines.joinToString("\n") { it.text }

        val res = PickupMessageParser.parseScreenshot(
            rawText = fullText,
            stationRules = defaultRules,
            ocrLines = ocrLines
        )
        assertEquals(1, res.size)
        assertEquals("B9-8205", res[0].code)
        assertEquals("新养道零乳糖牛奶全脂型", res[0].productName)
        assertFalse(res[0].productName.contains("示范大学店"))

        // 即使顶部浮层被裁剪掉，也绝不能把代收点名「示范大学店」误提取为商品备注
        val croppedWithoutTop = ocrLines.drop(3).joinToString("\n") { it.text }
        val resCropped = PickupMessageParser.parseScreenshot(croppedWithoutTop, defaultRules)
        assertEquals(1, resCropped.size)
        assertEquals("B9-8205", resCropped[0].code)
        assertEquals("", resCropped[0].productName)
    }

    // ===== 0.2 Bug 2：ProductTitleCleaner 促销前缀与截断尾部去噪 =====

    @Test
    fun `bug2 product title cleaner strips promo prefixes, fullwidth symbols, and truncated tail duplicates`() {
        assertEquals(
            "新养道零乳糖牛奶全脂型",
            ProductTitleCleaner.clean("聚划算 | 新养道零乳糖牛奶全脂型全脂")
        )
        assertEquals(
            "热带风味冰红茶",
            ProductTitleCleaner.clean("【百亿补贴】热带风味冰红茶...")
        )
        assertEquals(
            "金银花菊花茉莉花茶",
            ProductTitleCleaner.clean("天猫超市｜金银花菊花茉莉花茶")
        )
        assertEquals(
            "降噪无线蓝牙耳机标准版",
            ProductTitleCleaner.clean("京东自营 · [限时直降] 降噪无线蓝牙耳机标准版…")
        )
        assertTrue(ProductTitleCleaner.isLogisticsOrActionNoiseLine("可能是大重件"))
        assertTrue(ProductTitleCleaner.isLogisticsOrActionNoiseLine("顺丰速运 | 今日入站"))
        assertTrue(ProductTitleCleaner.isLogisticsOrActionNoiseLine("确认已取"))
        assertTrue(ProductTitleCleaner.isStationOrPickupPointName("示范大学店 >"))
        assertTrue(ProductTitleCleaner.isStationOrPickupPointName("代收点 东门快递服务点7号房 >"))

        // 菜鸟到站包裹列表页整页回归
        val listScreenshot = """
            到站包裹·3
            代收点 示范大学店 >
            B9-8205
            聚划算 | 新养道零乳糖牛奶全脂型全脂
            可能是大重件 顺丰速运 | 今日入站
            × 包裹已经取走? 确认已取 找人代取
            代收点 代收点 >
            待取件
            热带风味冰红茶
            圆通速递 | 已入站1天
            去取件
        """.trimIndent()
        val parsed = PickupMessageParser.parseScreenshot(listScreenshot, defaultRules)
        assertEquals(1, parsed.size)
        assertEquals("B9-8205", parsed[0].code)
        assertEquals("新养道零乳糖牛奶全脂型", parsed[0].productName)
    }

    // ===== 0.3 Bug 3：淘宝通知【取件码-15-5-6002】提取与支付宝/菜鸟无码提醒静默忽略 =====

    @Test
    fun `bug3 extracts taobao hyphen separated notification code and ignores codeless alipay or cainiao alerts`() {
        val taobaoCombined = PickupNotificationListenerService.combineNotificationTextParts(
            title = "【订单物流】您购买的宝贝已送达菜..",
            text = "包裹待签收【取件码-15-5-6002】...",
            bigText = "包裹待签收【取件码-15-5-6002】，手机号已加密，享号码保护服务，点击查看详情>>",
            subText = null
        )
        val taobaoRes = PickupMessageParser.parse(taobaoCombined, defaultRules)
        assertEquals(1, taobaoRes.size)
        assertEquals("15-5-6002", taobaoRes[0].code)

        // 连字符分隔的字母数字码同样兼容
        val hyphenAlphaSms = "【菜鸟驿站】包裹已到站，取件码-B9-8205 请及时前往2号房领取。"
        val alphaRes = PickupMessageParser.parse(hyphenAlphaSms, defaultRules)
        assertEquals(1, alphaRes.size)
        assertEquals("B9-8205", alphaRes[0].code)
        assertEquals(2, alphaRes[0].stationNumber)

        // 支付宝与菜鸟无码提醒严格静默忽略
        val alipayCodeless = PickupNotificationListenerService.combineNotificationTextParts(
            title = "菜鸟驿站发来一条取件提醒",
            text = "你有包裹到站啦，点击查看取件码>>>",
            bigText = null,
            subText = null
        )
        val cainiaoCodeless = PickupNotificationListenerService.combineNotificationTextParts(
            title = "待取件",
            text = "您的包裹到站啦! 请查看取件信息>>",
            bigText = null,
            subText = null
        )
        assertTrue(PickupMessageParser.parse(alipayCodeless, defaultRules).isEmpty())
        assertTrue(PickupMessageParser.parse(cainiaoCodeless, defaultRules).isEmpty())
    }

    // ===== 0.5 三级流水线、高频形态、6类负向拦截、多码拆分、宽松粘贴、自动建站与手动拆分 =====

    @Test
    fun `normalizes chinese cabinet numbers and parses composite, short, and multi-station paired codes`() {
        // 中文数字柜号归一 + 避免把柜号当成取件码本体
        val cabinetSms1 = "【丰巢】您的快递已放至6号柜，取件码6号柜123456，请及时领取。"
        val cabinetSms2 = "【丰巢】您的包裹已入柜，取件码四号柜 654321 请尽快自提。"
        val rCab1 = PickupMessageParser.parse(cabinetSms1, defaultRules)
        val rCab2 = PickupMessageParser.parse(cabinetSms2, defaultRules)
        assertEquals(listOf("123456"), rCab1.map { it.code })
        assertEquals(6, rCab1.single().stationNumber)
        assertEquals(listOf("654321"), rCab2.map { it.code })
        assertEquals(4, rCab2.single().stationNumber)

        // 复合区域码与短码覆盖
        val composite1 = PickupMessageParser.parse("【菜鸟驿站】包裹已到3号房，取件码 大件区-12 请尽快领取。", defaultRules)
        val composite2 = PickupMessageParser.parse("【菜鸟驿站】包裹已到2号房，货架码 生鲜B08 请及时自提。", defaultRules)
        val composite3 = PickupMessageParser.parse("【驿站】已入库，位置：货架3层2排，请到1号房领取。", defaultRules)
        val short1 = PickupMessageParser.parse("【妈妈驿站】包裹已到站，取件码：AB-12，请及时领取。", defaultRules)
        val short2 = PickupMessageParser.parse("【近邻宝】包裹已入柜，凭码 A683 领取。", defaultRules)
        val short3 = PickupMessageParser.parse("【兔喜生活】货位号 2-1521，请及时到5号房取件。", defaultRules)

        assertEquals(listOf("大件区-12"), composite1.map { it.code })
        assertEquals(listOf("生鲜B08"), composite2.map { it.code })
        assertEquals(listOf("货架3层2排"), composite3.map { it.code })
        assertEquals(listOf("AB-12"), short1.map { it.code })
        assertEquals(listOf("A683"), short2.map { it.code })
        assertEquals(listOf("2-1521"), short3.map { it.code })

        // 多柜号 + 多码成对拆分不串位
        val pairedForward = """
            1号快递房 取件码 123456
            3号快递房 取件码 654321
        """.trimIndent()
        val paired = PickupMessageParser.parse(pairedForward, defaultRules)
        assertEquals(2, paired.size)
        assertEquals("123456", paired[0].code)
        assertEquals(1, paired[0].stationNumber)
        assertEquals("654321", paired[1].code)
        assertEquals(3, paired[1].stationNumber)
    }

    @Test
    fun `enforces 6 negative hard filters, locker verify exception, and explainable diagnostics`() {
        // 1. 纯在途/派件拦截
        val inTransit = "【顺丰速运】您的快件正在派件中，预计今日送达，派件员电话13800001111。"
        val inTransitDiag = PickupMessageParser.diagnose(inTransit, defaultRules)
        assertEquals(ParseDiagnoseStatus.FILTERED_IN_TRANSIT, inTransitDiag.status)
        assertTrue(PickupMessageParser.parse(inTransit, defaultRules).isEmpty())

        // 2. 精细化验证码拦截：登录/支付/账单屏蔽，丰巢开柜验证码放行
        val payVerify = "【某支付】支付验证码 482910，账单扣款请勿泄露。"
        assertEquals(ParseDiagnoseStatus.FILTERED_VERIFICATION, PickupMessageParser.diagnose(payVerify, defaultRules).status)
        assertTrue(PickupMessageParser.parse(payVerify, defaultRules).isEmpty())

        val lockerOpenVerify = "【丰巢】您的包裹已存入2号丰巢快递柜，开柜验证码 839201，请及时取件。"
        val lockerRes = PickupMessageParser.parse(lockerOpenVerify, defaultRules)
        assertEquals(listOf("839201"), lockerRes.map { it.code })
        assertEquals(2, lockerRes.single().stationNumber)

        // 3. 隐私分机号（转1234 / 分机1234 / #1234）与单号尾号不误识
        val extNoise = "【中通快递】包裹已到2号房，取件码 9-2-3011，联系快递员请拨400-888-9999转1234，单号尾号8877。"
        val extRes = PickupMessageParser.parse(extNoise, defaultRules)
        assertEquals(listOf("9-2-3011"), extRes.map { it.code })

        // 4. 滞留/超时提醒带 isOverdueReminder 标记进入二次去重与预警标红
        val overdueSms = "【丰巢】滞留提醒：您的包裹即将超时收费，请凭取件码 682914 尽快到1号快递柜取走。"
        val overdueRes = PickupMessageParser.parse(overdueSms, defaultRules)
        assertEquals(1, overdueRes.size)
        assertEquals("682914", overdueRes[0].code)
        assertTrue(overdueRes[0].isOverdueReminder)

        val now = System.currentTimeMillis()
        val itemWithOverdueMsg = PickupItemEntity(
            code = "682914",
            stationNumber = 1,
            rawMessage = overdueSms,
            createdAt = now - 3_600_000L
        )
        assertTrue(OverdueAlertHelper.computeOverdueDays(itemWithOverdueMsg, enabled = true, thresholdDays = 3, nowMillis = now) >= 1)

        // 5. 可解释模拟测试返回明确流水线阶段与正向规则
        val okDiag = PickupMessageParser.diagnose("【菜鸟驿站】已到达3号快递房，取件码 8-1-2048", defaultRules)
        assertEquals(ParseDiagnoseStatus.MATCHED, okDiag.status)
        assertEquals("显式标签层", okDiag.pipelineStage)
        assertTrue(okDiag.matchedPositiveRule.isNotBlank())
    }

    @Test
    fun `supports loose manual paste, ocr adhesion cleanup, y-bucket isolation, done-signal, auto-station, and rule split`() {
        // 1. 手动粘贴宽松模式
        val customRules = defaultRules + StationRule(9, "东山快递", listOf("东山快递"))
        val loose1 = PickupMessageParser.parseManualPaste("AB-12", customRules)
        val loose2 = PickupMessageParser.parseManualPaste("A-683 东山快递", customRules)
        assertEquals(listOf("AB-12"), loose1.map { it.code })
        assertEquals(listOf("A-683"), loose2.map { it.code })
        assertEquals(9, loose2.single().stationNumber)

        // 2. OCR 大字号右扩首字黏连清洗
        assertEquals("取件码 347-3-1315", PickupMessageParser.cleanOcrOversizedPrefixAdhesion("取件码3 347-3-1315"))
        val adhesionRes = PickupMessageParser.parseScreenshot("东门2号房\n取件码3 347-3-1315\n不锈钢保温杯", defaultRules)
        assertEquals(listOf("347-3-1315"), adhesionRes.map { it.code })
        assertEquals("不锈钢保温杯", adhesionRes.single().productName)

        // 3. 多包裹 Y 轴分桶防串商品名（第一张卡片无商品名，绝不串到第二张卡片的商品名）
        val bucketedLines = listOf(
            OcrRecognizedLine("12-3-2006", centerYRatio = 0.25f, heightRatio = 0.025f),
            OcrRecognizedLine("中通快递 | 今日入站", centerYRatio = 0.29f, heightRatio = 0.020f),
            OcrRecognizedLine("66-3-3009", centerYRatio = 0.58f, heightRatio = 0.025f),
            OcrRecognizedLine("高钙纯牛奶整箱装", centerYRatio = 0.62f, heightRatio = 0.022f)
        )
        val bucketRes = PickupMessageParser.parseScreenshot(
            rawText = bucketedLines.joinToString("\n") { it.text },
            stationRules = defaultRules,
            ocrLines = bucketedLines
        )
        assertEquals(2, bucketRes.size)
        assertEquals("", bucketRes[0].productName)
        assertEquals("高钙纯牛奶整箱装", bucketRes[1].productName)

        // 4. 已取/已签收自动核销信号解析
        val doneSignal = PickupMessageParser.parsePickedUpDoneSignal(
            "【菜鸟驿站】您的包裹（取件码 12-3-4008）已取走，感谢使用。",
            defaultRules
        )
        assertNotNull(doneSignal)
        assertEquals(listOf("12-3-4008"), doneSignal!!.codes)

        // 5. 自动添加新驿站候选识别（具体新站识别成功，纯泛化名拒绝）
        val newStation = PickupMessageParser.extractNewStationCandidate(
            "【星光苑菜鸟驿站】您的包裹已到达星光苑菜鸟驿站，取件码 5-2-1099。",
            defaultRules
        )
        assertNotNull(newStation)
        assertEquals("星光苑菜鸟驿站", newStation!!.displayName)

        val genericOnly = PickupMessageParser.extractNewStationCandidate(
            "【菜鸟驿站】您的包裹已到达菜鸟驿站，取件码 5-2-1099。",
            defaultRules
        )
        assertNull(genericOnly)

        // 6. 手动规则拆分：从误合并包裹原文中提取差异化位置关键词
        val mergedRuleMsgs = listOf(
            "【菜鸟驿站】包裹已到达东门南侧菜鸟驿站，取件码 1-2-1001。",
            "【菜鸟驿站】包裹已到达西区北门菜鸟驿站，取件码 3-4-2002。"
        )
        val splitCandidates = PickupMessageParser.extractSplitKeywordCandidates(
            rawMessages = mergedRuleMsgs,
            existingKeywords = listOf("菜鸟驿站")
        )
        assertTrue(splitCandidates.any { it.contains("东门南侧") })
        assertTrue(splitCandidates.any { it.contains("西区北门") })
        assertFalse(splitCandidates.any { it == "菜鸟驿站" })

        // 7. 通知白名单与 5G 系统短信补盲校验
        assertTrue(PickupNotificationListenerService.isPackageAllowed("com.xingin.xhs", false))
        assertTrue(PickupNotificationListenerService.isPackageAllowed("com.shizhuang.duapp", false))
        assertTrue(PickupNotificationListenerService.isPackageAllowed("com.sankuai.meituan", false))
        assertFalse(PickupNotificationListenerService.isPackageAllowed("com.android.mms", false))
        assertTrue(PickupNotificationListenerService.isPackageAllowed("com.android.mms", true))
    }

    // ===== Phase 1：局部裁切截图 OCR 取件码识别失败修复回归 =====

    @Test
    fun `phase1 cropped list screenshot extracts dual hyphen codes without grabbing phone tail or courier action noise`() {
        val croppedSample = """
            13-2-2202
            手机尾号5787的包裹
            韵达快递 | 已入站1天

            13-3-2326
            手机尾号5787的包裹
            韵达快递 | 已入站1天
            蜂鸟跑腿
        """.trimIndent()

        val parsed = PickupMessageParser.parseScreenshot(croppedSample, defaultRules)
        assertEquals(listOf("13-2-2202", "13-3-2326"), parsed.map { it.code })
        assertTrue(parsed.none { it.code == "5787" })
        // 匿名尾号包裹应提取韵达快递填充快递信息与备注，且绝不把「蜂鸟跑腿」误识为商品备注
        assertEquals("韵达快递", parsed[0].courierName)
        assertEquals("韵达快递", parsed[0].productName)
        assertEquals("韵达快递", parsed[1].courierName)
        assertEquals("韵达快递", parsed[1].productName)
        assertFalse(parsed[1].productName.contains("蜂鸟跑腿"))

        // OCR 长横线变体（—/–）与空格断横线（13 2 2202）在弱语境下同样稳定识别，且屏蔽尾号/时长数字
        val ocrVariantSample = """
            13—2—2202
            手机尾号5787的包裹
            已入站1天
            13 3 2326
            尾号5787的包裹
            3天前
        """.trimIndent()
        val parsedVariants = PickupMessageParser.parseScreenshot(ocrVariantSample, defaultRules)
        assertEquals(listOf("13-2-2202", "13-3-2326"), parsedVariants.map { it.code })
        assertTrue(parsedVariants.none { it.code == "5787" })
    }

    @Test
    fun `phase1 upscales small cropped images and filters left courier logo noise blocks`() {
        // 短边 < 720px 的局部小图/扁图自动等比放大
        val (upW1, upH1) = ScreenshotOcrHelper.computeOcrTargetSize(540, 360)
        assertEquals(1080, upW1)
        assertEquals(720, upH1)

        // 超宽扁图放大时受最大长边 1920px 约束不爆内存
        val (upW2, upH2) = ScreenshotOcrHelper.computeOcrTargetSize(1080, 360)
        assertEquals(1920, upW2)
        assertEquals(640, upH2)

        // 模拟菜鸟局部列表带左侧「韵达 / EXPRESS」Logo 水印的文本框，验证自动剔除左列图标噪声并正确分组
        val blocks = listOf(
            OcrTextBlock("韵达", left = 24.0, right = 132.0, centerY = 120.0, height = 30.0, confidence = 0.92f),
            OcrTextBlock("EXPRESS", left = 26.0, right = 136.0, centerY = 152.0, height = 18.0, confidence = 0.85f),
            OcrTextBlock("13-2-2202", left = 220.0, right = 480.0, centerY = 118.0, height = 42.0, confidence = 0.98f),
            OcrTextBlock("手机尾号5787的包裹", left = 220.0, right = 540.0, centerY = 175.0, height = 28.0, confidence = 0.95f),
            OcrTextBlock("韵达快递 | 已入站1天", left = 220.0, right = 560.0, centerY = 220.0, height = 24.0, confidence = 0.94f),
            OcrTextBlock("韵达", left = 24.0, right = 132.0, centerY = 380.0, height = 30.0, confidence = 0.92f),
            OcrTextBlock("13-3-2326", left = 220.0, right = 480.0, centerY = 378.0, height = 42.0, confidence = 0.98f),
            OcrTextBlock("手机尾号5787的包裹", left = 220.0, right = 540.0, centerY = 435.0, height = 28.0, confidence = 0.95f),
            OcrTextBlock("韵达快递 | 已入站1天", left = 220.0, right = 560.0, centerY = 480.0, height = 24.0, confidence = 0.94f),
            OcrTextBlock("蜂鸟跑腿", left = 220.0, right = 340.0, centerY = 524.0, height = 24.0, confidence = 0.91f)
        )
        val lines = ScreenshotOcrHelper.assembleBlocksToLines(blocks, imageHeight = 600, imageWidth = 1080)
        assertTrue(lines.none { it.text.contains("EXPRESS") })
        assertEquals("13-2-2202", lines[0].text)
        assertEquals("13-3-2326", lines[3].text)

        val parsed = PickupMessageParser.parseScreenshot(
            rawText = lines.joinToString("\n") { it.text },
            stationRules = defaultRules,
            ocrLines = lines
        )
        assertEquals(listOf("13-2-2202", "13-3-2326"), parsed.map { it.code })
        assertTrue(parsed.none { it.code == "5787" })
        assertEquals("韵达快递", parsed[0].productName)
        assertEquals("韵达快递", parsed[1].productName)
    }

    @Test
    fun `douyin order list screenshot strips left thumbnail watermark text and extracts pickup code cleanly`() {
        val blocks = listOf(
            OcrTextBlock("悠悠卖品 >", left = 135.0, right = 330.0, centerY = 556.0, height = 34.0, confidence = 0.96f),
            OcrTextBlock("已送达", left = 720.0, right = 840.0, centerY = 556.0, height = 34.0, confidence = 0.97f),
            OcrTextBlock("PILOT", left = 195.0, right = 250.0, centerY = 668.0, height = 18.0, confidence = 0.88f),
            OcrTextBlock("大量考动", left = 195.0, right = 255.0, centerY = 674.0, height = 16.0, confidence = 0.72f),
            OcrTextBlock("日本PILOT百乐P500…", left = 290.0, right = 680.0, centerY = 668.0, height = 38.0, confidence = 0.97f),
            OcrTextBlock("¥6.50", left = 740.0, right = 845.0, centerY = 668.0, height = 34.0, confidence = 0.98f),
            OcrTextBlock("金标款【1支黑色】0.5;", left = 290.0, right = 685.0, centerY = 724.0, height = 32.0, confidence = 0.95f),
            OcrTextBlock("×1", left = 805.0, right = 845.0, centerY = 724.0, height = 28.0, confidence = 0.96f),
            OcrTextBlock("7天无理由", left = 290.0, right = 430.0, centerY = 824.0, height = 26.0, confidence = 0.96f),
            OcrTextBlock("待取件 取件码 30-4-3101 您的快件已… >", left = 86.0, right = 820.0, centerY = 934.0, height = 34.0, confidence = 0.98f)
        )
        val lines = ScreenshotOcrHelper.assembleBlocksToLines(blocks, imageHeight = 2000, imageWidth = 900)
        assertTrue(lines.none { it.text.contains("大量考动") })

        val parsed = PickupMessageParser.parseScreenshot(
            rawText = lines.joinToString("\n") { it.text },
            stationRules = defaultRules,
            ocrLines = lines
        )
        assertEquals(listOf("30-4-3101"), parsed.map { it.code })
        assertEquals("日本PILOT百乐P500", parsed.single().productName)
    }

    @Test
    fun `secondary OCR rescue triggers only for incomplete code hints and merges non-destructively`() {
        // 正常已读全三段码、两段码、纯数字码或普通文本一律不触发二次补扫（主路径零额外耗时）
        assertFalse(ScreenshotOcrHelper.needsSecondaryCodeRescue("取件码 4-4-1689"))
        assertFalse(ScreenshotOcrHelper.needsSecondaryCodeRescue("取件码 B9-8205"))
        assertFalse(ScreenshotOcrHelper.needsSecondaryCodeRescue("取件码 845612"))
        assertFalse(ScreenshotOcrHelper.needsSecondaryCodeRescue("圆通速递 已到达菜鸟驿站"))
        assertFalse(ScreenshotOcrHelper.needsSecondaryCodeRescue("取件码"))
        assertFalse(ScreenshotOcrHelper.needsSecondaryCodeRescue("12-23 17:08"))
        assertFalse(ScreenshotOcrHelper.needsSecondaryCodeRescue("2026-12"))

        // 含取件码关键词或带第二根横杠的半截三段码 + 数字但未读全时才触发局部补扫
        assertTrue(ScreenshotOcrHelper.needsSecondaryCodeRescue("取件码 4-4-"))
        assertTrue(ScreenshotOcrHelper.needsSecondaryCodeRescue("件码 15-8"))
        assertTrue(ScreenshotOcrHelper.needsSecondaryCodeRescue("15-8-"))

        // 非破坏性合并：增强通道漏识时绝不删除主通道正确码，仅在更完整/更高置信度时择优替换或补录
        val primary = listOf(
            OcrTextBlock("件码4-4-1689", left = 100.0, right = 300.0, centerY = 380.0, height = 24.0, confidence = 0.96f),
            OcrTextBlock("取件码15-8-4156", left = 100.0, right = 300.0, centerY = 540.0, height = 24.0, confidence = 0.99f),
            OcrTextBlock("取件码17-1-9766", left = 100.0, right = 300.0, centerY = 700.0, height = 24.0, confidence = 0.98f)
        )
        val contrast = listOf(
            OcrTextBlock("取件码4-4-1689", left = 100.0, right = 300.0, centerY = 382.0, height = 24.0, confidence = 0.995f),
            OcrTextBlock("15 8 4156", left = 100.0, right = 300.0, centerY = 542.0, height = 24.0, confidence = 0.999f),
            OcrTextBlock("取件码9-9-2222", left = 100.0, right = 300.0, centerY = 880.0, height = 24.0, confidence = 0.97f)
        )
        val merged = ScreenshotOcrHelper.mergeOcrEnhancementBlocks(primary, listOf(contrast))
        assertEquals(4, merged.size)
        assertEquals("取件码4-4-1689", merged[0].text)
        assertEquals("取件码15-8-4156", merged[1].text)
        assertEquals("取件码17-1-9766", merged[2].text)
        assertEquals("取件码9-9-2222", merged[3].text)
    }
}
