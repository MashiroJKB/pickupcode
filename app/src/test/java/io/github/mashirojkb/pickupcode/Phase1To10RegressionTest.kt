package io.github.mashirojkb.pickupcode

import io.github.mashirojkb.pickupcode.data.backup.LocalBackupManager
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.StationBusinessHours
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.CustomSubLocationRule
import io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser
import io.github.mashirojkb.pickupcode.data.parser.SmsRuleTokenizer
import io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.service.StationClosingReminderManager
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.TaobaoDeepLinkLauncher
import io.github.mashirojkb.pickupcode.ui.home.hasOriginalSmsMessage
import io.github.mashirojkb.pickupcode.ui.theme.ElderModeMetrics
import io.github.mashirojkb.pickupcode.util.AppIconManager
import io.github.mashirojkb.pickupcode.util.AppIconStyle
import io.github.mashirojkb.pickupcode.util.AppLanguage
import io.github.mashirojkb.pickupcode.util.AppLocalizer
import io.github.mashirojkb.pickupcode.util.HistoryMonthKey
import io.github.mashirojkb.pickupcode.util.HistoryStatsCalculator
import io.github.mashirojkb.pickupcode.util.OcrRecognizedLine
import io.github.mashirojkb.pickupcode.util.shouldRotateDailyAppIcon
import io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneId
import java.util.Calendar
import java.util.TimeZone

/**
 * Phase 1 ~ Phase 10 全量核心回归测试
 */
class Phase1To10RegressionTest {

    // ==================== Phase 1：营业时间段与打烊前提醒 ====================

    @Test
    fun phase1_businessHoursJsonCompatAndFallback() {
        // 损坏/空 JSON 兜底返回 null，不会抛异常
        assertNull(StationBusinessHours.fromJsonString("{broken json"))
        assertNull(StationBusinessHours.fromJsonString(null))
        assertNull(StationBusinessHours.fromJsonString(""))

        // 自定义工作日/周末配置往返序列化
        val custom = StationBusinessHours.weekdayAndWeekend(
            weekdayOpen = 9 * 60,
            weekdayClose = 20 * 60 + 30,
            weekendOpen = 10 * 60,
            weekendClose = 18 * 60,
            weekendOpenFlag = false,
            enabled = true
        )
        val roundTrip = StationBusinessHours.fromJsonString(custom.toJsonString())
        assertNotNull(roundTrip)
        assertTrue(roundTrip!!.enabled)
        assertTrue(roundTrip.scheduleFor(DayOfWeek.MONDAY).isOpen)
        assertEquals(20 * 60 + 30, roundTrip.scheduleFor(DayOfWeek.MONDAY).closeMinute)
        assertFalse(roundTrip.scheduleFor(DayOfWeek.SATURDAY).isOpen)
        assertFalse(roundTrip.scheduleFor(DayOfWeek.SUNDAY).isOpen)

        // 旧版备份 JSON 缺失新字段时，向后兼容默认值不崩溃
        val legacyBackupJson = """
            {
              "schemaVersion": 1,
              "exportedAtMillis": 1700000000000,
              "stationRules": [{"stationNumber":1,"displayName":"1号快递房","keywords":["1号房"]}],
              "excludedTokens": [],
              "preferences": {},
              "pickupItems": []
            }
        """.trimIndent()
        val legacyParsed = LocalBackupManager.parse(legacyBackupJson)
        assertNotNull(legacyParsed)
        assertEquals(1, legacyParsed!!.stationRules.size)
        assertNull(legacyParsed.stationRules.first().customBusinessHours)
        assertFalse(legacyParsed.preferences.closingReminderEnabled)
        assertEquals(60, legacyParsed.preferences.closingReminderLeadMinutes)
        assertFalse(legacyParsed.preferences.elderModeEnabled)
        assertTrue(legacyParsed.preferences.largeFontPickupModeEnabled)
        assertTrue(legacyParsed.preferences.swipeToMarkPickedUpEnabled)
    }

    @Test
    fun phase1_closingReminderSchedulingMergeAndRestDayRollover() {
        val zoneId = ZoneId.of("Asia/Shanghai")
        val tz = TimeZone.getTimeZone("Asia/Shanghai")
        // 2026-12-26 是周六；设周六/周日休息，周一～周五 09:00-20:00
        val saturdayMorning = Calendar.getInstance(tz).apply {
            clear()
            set(2026, Calendar.DECEMBER, 26, 10, 0, 0)
        }.timeInMillis

        val weekdaysOnly = StationBusinessHours.weekdayAndWeekend(
            weekdayOpen = 9 * 60,
            weekdayClose = 20 * 60,
            weekendOpen = 10 * 60,
            weekendClose = 18 * 60,
            weekendOpenFlag = false,
            enabled = true
        )
        val rules = listOf(
            StationRule(1, "1号快递房", listOf("1号房")),
            StationRule(2, "2号快递房", listOf("2号房"))
        )
        val settings = AppSettings(
            stationRules = rules,
            closingReminderEnabled = true,
            closingReminderLeadMinutes = 60,
            globalBusinessHours = weekdaysOnly
        )

        // 1. 无待取包裹 -> 静默跳过（返回 null）
        assertNull(
            StationClosingReminderManager.computeNextClosingReminderBatch(
                settings = settings,
                pendingItems = emptyList(),
                nowMillis = saturdayMorning,
                zoneId = zoneId
            )
        )

        // 2. 周六有 1号房 & 2号房待取 -> 自动顺延至下周一（2026-12-28）19:00（20:00 提前 60 分钟）且多房合并为同一批次
        val customHours = StationBusinessHours.weekdayAndWeekend(
            weekdayOpen = 8 * 60,
            weekdayClose = 22 * 60,
            weekendOpen = 8 * 60,
            weekendClose = 22 * 60,
            weekendOpenFlag = true,
            enabled = true
        )
        val settingsWithCustomDisabled = settings.copy(
            stationRules = listOf(
                StationRule(1, "1号快递房", listOf("1号房"), customBusinessHours = customHours),
                StationRule(2, "2号快递房", listOf("2号房"))
            ),
            perStationBusinessHoursEnabled = false
        )
        // 总开关关闭时必须回退全局营业时间
        assertEquals(weekdaysOnly, settingsWithCustomDisabled.effectiveBusinessHoursForStation(1))
        // 总开关开启时单快递房独立配置生效
        assertEquals(customHours, settingsWithCustomDisabled.copy(perStationBusinessHoursEnabled = true).effectiveBusinessHoursForStation(1))
        assertEquals(weekdaysOnly, settingsWithCustomDisabled.copy(perStationBusinessHoursEnabled = true).effectiveBusinessHoursForStation(2))

        val pending = listOf(
            PickupItemEntity(id = 1, code = "1-2-3456", stationNumber = 1, rawMessage = "1号房"),
            PickupItemEntity(id = 2, code = "1-2-3457", stationNumber = 1, rawMessage = "1号房"),
            PickupItemEntity(id = 3, code = "2-3-4567", stationNumber = 2, rawMessage = "2号房")
        )
        val batch = StationClosingReminderManager.computeNextClosingReminderBatch(
            settings = settings,
            pendingItems = pending,
            nowMillis = saturdayMorning,
            zoneId = zoneId
        )
        assertNotNull(batch)
        val triggerCal = Calendar.getInstance(tz).apply { timeInMillis = batch!!.triggerAtMillis }
        assertEquals(2026, triggerCal.get(Calendar.YEAR))
        assertEquals(Calendar.DECEMBER, triggerCal.get(Calendar.MONTH))
        assertEquals(28, triggerCal.get(Calendar.DAY_OF_MONTH))
        assertEquals(19, triggerCal.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, triggerCal.get(Calendar.MINUTE))
        assertEquals(2, batch!!.stations.size)
        assertEquals(3, batch.totalPendingCount)

        // 3. 到达触发时刻后 computeDueClosingReminderBatch 精准命中合并批次
        val due = StationClosingReminderManager.computeDueClosingReminderBatch(
            settings = settings,
            pendingItems = pending,
            nowMillis = batch.triggerAtMillis + 10_000L,
            zoneId = zoneId
        )
        assertNotNull(due)
        assertEquals(2, due!!.stations.size)
    }

    // ==================== Phase 2 & 5：大字模式、长辈模式、左滑核销与备份兼容 ====================

    @Test
    fun phase2And5_elderMetricsAndBackupRoundTrip() {
        val defaultMetrics = ElderModeMetrics.forEnabled(false)
        val elderMetrics = ElderModeMetrics.forEnabled(true)
        assertFalse(defaultMetrics.enabled)
        assertTrue(elderMetrics.enabled)
        assertTrue(elderMetrics.minRowHeight.value >= 56f)
        assertTrue(elderMetrics.minActionHeight.value >= 56f)
        assertTrue(elderMetrics.scaleCode(22f).value > defaultMetrics.scaleCode(22f).value)
        assertTrue(elderMetrics.scaleTitle(16f).value <= 22f)

        val customRule = CustomSubLocationRule(id = "r1", pattern = "西门柜", stationNumber = 1, isRegex = false)
        val settings = AppSettings(
            elderModeEnabled = true,
            largeFontPickupModeEnabled = false,
            swipeToMarkPickedUpEnabled = false,
            closingReminderEnabled = true,
            closingReminderLeadMinutes = 120,
            globalBusinessHours = StationBusinessHours.everyDay(openMinute = 8 * 60, closeMinute = 22 * 60, enabled = true),
            customSubLocationRules = listOf(customRule)
        )
        val json = LocalBackupManager.serialize(
            settings = settings,
            items = emptyList(),
            activeIconKey = AppIconStyle.HARA.name
        )
        val parsed = LocalBackupManager.parse(json)
        assertNotNull(parsed)
        val prefs = parsed!!.preferences
        assertTrue(prefs.elderModeEnabled)
        assertFalse(prefs.largeFontPickupModeEnabled)
        assertFalse(prefs.swipeToMarkPickedUpEnabled)
        assertTrue(prefs.closingReminderEnabled)
        assertEquals(120, prefs.closingReminderLeadMinutes)
        assertTrue(prefs.globalBusinessHours.enabled)
        assertEquals(1, prefs.customSubLocationRules.size)
        assertEquals("西门柜", prefs.customSubLocationRules.first().pattern)
    }

    // ==================== Phase 3：点选短信词块建规则 & 历史包裹月度统计 ====================

    @Test
    fun phase3_1_smsTokenizerAndExclusionPreview() {
        val sms = "【多多代收点】包裹已到家属区快递服务点2号房，地址21栋104号门面，取货码39-3-3028。"
        val tokens = SmsRuleTokenizer.tokenize(sms)
        assertTrue(tokens.contains("多多代收点"))
        assertTrue(tokens.contains("2号房"))
        assertTrue(tokens.contains("39-3-3028"))
        assertFalse(tokens.contains("的"))
        assertFalse(tokens.contains("已"))

        val merged = SmsRuleTokenizer.mergeUniqueTokens(listOf("2号房", "Alpha"), listOf("alpha", "多多代收点"))
        assertEquals(listOf("2号房", "Alpha", "多多代收点"), merged)

        val baseRules = listOf(StationRule(1, "测试驿站", listOf("多多代收点")))
        val (previewRules, previewExclusions) = SmsRuleTokenizer.buildPreviewRulesAndExclusions(
            baseRules = baseRules,
            baseExcludedTokens = emptyList(),
            targetStationNumber = 1,
            newStationName = "",
            markedStationKeywords = listOf("2号房"),
            markedExcludedTokens = listOf("39-3-3028")
        )
        val diag = PickupMessageParser.diagnose(sms, previewRules, previewExclusions)
        assertFalse(diag.codes.contains("39-3-3028"))
    }

    @Test
    fun phase3_2_historyMonthlyStatsLeapYearAndEmptyFallback() {
        val tz = TimeZone.getTimeZone("Asia/Shanghai")
        assertEquals(29, HistoryMonthKey(2024, 2).daysInMonth())
        assertEquals(28, HistoryMonthKey(2025, 2).daysInMonth())

        fun ts(y: Int, m: Int, d: Int, h: Int): Long =
            Calendar.getInstance(tz).apply {
                clear()
                set(y, m - 1, d, h, 0, 0)
            }.timeInMillis

        val rules = listOf(
            StationRule(1, "1号快递房", listOf("1号房")),
            StationRule(2, "2号快递房", listOf("2号房"))
        )
        val items = listOf(
            PickupItemEntity(id = 1, code = "1-1-1001", stationNumber = 1, rawMessage = "1号房", isPickedUp = true, pickedUpAt = ts(2024, 2, 29, 10)),
            PickupItemEntity(id = 2, code = "1-1-1002", stationNumber = 1, rawMessage = "1号房", isPickedUp = true, pickedUpAt = ts(2024, 2, 29, 12)),
            PickupItemEntity(id = 3, code = "2-1-2001", stationNumber = 2, rawMessage = "2号房", isPickedUp = true, pickedUpAt = ts(2024, 2, 29, 15)),
            PickupItemEntity(id = 4, code = "1-1-1003", stationNumber = 1, rawMessage = "1号房", isPickedUp = true, pickedUpAt = ts(2024, 3, 1, 9))
        )

        val febStats = HistoryStatsCalculator.calculate(items, rules, HistoryMonthKey(2024, 2), tz)
        assertEquals(3, febStats.monthTotalCount)
        assertEquals(4, febStats.allTimeTotalCount)
        assertEquals(29, febStats.days.size)
        val day29 = febStats.days[28]
        assertEquals(29, day29.dayOfMonth)
        assertEquals(3, day29.count)
        assertEquals(3, day29.heatLevel)
        assertEquals(2, febStats.stationStats.size)
        assertEquals(1, febStats.stationStats[0].stationNumber)
        assertEquals(2, febStats.stationStats[0].count)

        val emptyStats = HistoryStatsCalculator.calculate(emptyList(), rules, HistoryMonthKey(2025, 2), tz)
        assertEquals(0, emptyStats.monthTotalCount)
        assertEquals(0, emptyStats.allTimeTotalCount)
        assertTrue(emptyStats.stationStats.isEmpty())
    }

    // ==================== Phase 4：全量 6 大规则词库 + 复杂短信/截图 + 二级位置门禁 ====================

    @Test
    fun phase4_complexSmsAndNichePlatformSamples() {
        val rules = listOf(
            StationRule(1, "1号快递房", listOf("1号房", "快宝驿站")),
            StationRule(2, "2号房", listOf("2号房", "2号快递房")),
            StationRule(3, "兔喜生活", listOf("兔喜生活")),
            StationRule(4, "极兔1号主机", listOf("极兔1号主机"))
        )

        fun itemFor(raw: String, stationNum: Int, code: String = "000000") = PickupItemEntity(
            code = code,
            stationNumber = stationNum,
            rawMessage = raw
        )

        // 1. 快宝驿站：仅提取 463623，不误抓 50米 与 13-02格口
        val sms1 = "【快宝驿站】凭取件码463623，前往金煌酒店下来50米极兔1号主机快递柜13-02格口取您的包裹"
        val r1 = PickupMessageParser.parse(sms1, rules)
        assertEquals(listOf("463623"), r1.map { it.code })
        val sub1Full = SubLocationExtractor.extract(itemFor(sms1, 1, "463623"), stationDisplayName = "快宝驿站", enabled = true)
        assertEquals("1号主机·13-02", sub1Full)
        val sub1Dedup = SubLocationExtractor.extract(itemFor(sms1, 4, "463623"), stationDisplayName = "极兔1号主机", enabled = true)
        assertEquals("13-02格口", sub1Dedup)

        // 2. 丰巢：兼容『12345678』且不误抓 24h
        val sms2 = "【丰巢】您的包裹已存放至丰巢快递柜，激活取件码『12345678』，24h未领将超时"
        val r2 = PickupMessageParser.parse(sms2, rules)
        assertEquals(listOf("12345678"), r2.map { it.code })

        // 3. 妈妈驿站：命中取货码 2-2-1521，不误抓 21栋104号门面 与 13726410547
        val sms3 = "【妈妈驿站】取货码2-2-1521，请至21栋104号门面领取，详询13726410547"
        val r3 = PickupMessageParser.parse(sms3, rules)
        assertEquals(listOf("2-2-1521"), r3.map { it.code })

        // 4. 妈妈驿站：三段含中间字母异形码 1023-a-66
        val sms4 = "【妈妈驿站】取货码1023-a-66，请尽快到店领取"
        val r4 = PickupMessageParser.parse(sms4, rules)
        assertEquals(listOf("1023-A-66"), r4.map { it.code })

        // 5. 递易智能：字母数字连写 9VK518 不拆断，不误抓 E区2号楼
        val sms5 = "【递易智能】取件码:9VK518，请到E区2号楼，递易快递服务站智能2号柜取件"
        val r5 = PickupMessageParser.parse(sms5, rules)
        assertEquals(listOf("9VK518"), r5.map { it.code })

        // 6. 兔喜生活-2号柜：强开关门禁 + 自定义规则生效
        val sms6 = "【兔喜生活】取件码 8-3-1029，地址：兔喜生活-2号柜"
        val r6 = PickupMessageParser.parse(sms6, rules)
        assertEquals(listOf("8-3-1029"), r6.map { it.code })
        assertEquals(3, r6.first().stationNumber)
        assertEquals("2号柜", SubLocationExtractor.extract(itemFor(sms6, 3, "8-3-1029"), stationDisplayName = "兔喜生活", enabled = true))
        assertEquals("", SubLocationExtractor.extract(itemFor(sms6, 3, "8-3-1029"), stationDisplayName = "兔喜生活", enabled = false))

        val customSub = SubLocationExtractor.extract(
            item = itemFor("包裹已放至西门自提点冰鲜箱", 3),
            stationDisplayName = "西门自提点",
            enabled = true,
            customRules = listOf(CustomSubLocationRule("c1", "冰鲜箱", 3, false))
        )
        assertEquals("冰鲜箱", customSub)

        // 7. 手动录入 [SUB_LOC:2号柜] 编解码 + hasOriginalSmsMessage 过滤内部标签
        val encoded = SubLocationExtractor.encodeManualSubLocationTag("2号柜")
        val manualItem = PickupItemEntity(
            code = "1-2-3456",
            stationNumber = 3,
            rawMessage = encoded,
            source = PickupItemEntity.SOURCE_MANUAL,
            senderOrPackage = "user"
        )
        assertFalse(hasOriginalSmsMessage(manualItem))
        assertEquals("2号柜", SubLocationExtractor.extract(manualItem, "兔喜生活", enabled = true))
        assertEquals("", SubLocationExtractor.extract(manualItem, "兔喜生活", enabled = false))

        // 8. 小众平台物流详情截图（含 2\n号房 跨行断词 + 运单号 YT3953781003323 + 推荐流截断 + 屏蔽词实时共享）
        val ocrLines = listOf(
            OcrRecognizedLine("物流详情", 0.06f, 0.02f),
            OcrRecognizedLine("待取件 取件码 30-4-3101", 0.17f, 0.03f),
            OcrRecognizedLine("包裹已到达快递服务点2", 0.20f, 0.018f),
            OcrRecognizedLine("号房，请及时凭码取件", 0.22f, 0.018f),
            OcrRecognizedLine("运单号 YT3953781003323 2026年12月23日 17:08:03", 0.24f, 0.016f),
            OcrRecognizedLine("包裹内商品", 0.28f, 0.016f),
            OcrRecognizedLine("日本PILOT百乐P500金标中性笔 ¥6.50", 0.31f, 0.02f),
            OcrRecognizedLine("7天无理由", 0.34f, 0.014f),
            OcrRecognizedLine("你可能还会喜欢", 0.42f, 0.018f),
            OcrRecognizedLine("推荐爆款取件码 99-9-9999", 0.46f, 0.018f)
        )
        val joined = ocrLines.joinToString("\n") { it.text }
        val ocrParsed = PickupMessageParser.parseScreenshot(
            rawText = joined,
            stationRules = rules,
            excludedCodeTokens = emptyList(),
            ocrLines = ocrLines
        )
        assertEquals(listOf("30-4-3101"), ocrParsed.map { it.code })
        assertEquals(2, ocrParsed.first().stationNumber)
        assertTrue(ocrParsed.first().productName.contains("日本PILOT百乐P500金标"))
        assertFalse(ocrParsed.first().productName.contains("7天无理由"))
        assertFalse(ocrParsed.first().productName.contains("你可能还会喜欢"))

        // 验证用户在短信规则中新增的屏蔽词在截图 OCR 中实时生效
        val ocrBlocked = PickupMessageParser.parseScreenshot(
            rawText = joined,
            stationRules = rules,
            excludedCodeTokens = listOf("30-4-3101"),
            ocrLines = ocrLines
        )
        assertTrue(ocrBlocked.isEmpty())
    }

    // ==================== Phase 6/7/8/9：换图标后台暂存、锁屏通道迁移、15 路小组件桥接、多语言 ====================

    @Test
    fun phase6_dailyIconRotationAndPendingSwitch() {
        assertTrue(shouldRotateDailyAppIcon(enabled = true, lastRotateDate = "2026-12-24", todayDate = "2026-12-25"))
        assertFalse(shouldRotateDailyAppIcon(enabled = true, lastRotateDate = "2026-12-25", todayDate = "2026-12-25"))
        assertFalse(shouldRotateDailyAppIcon(enabled = false, lastRotateDate = "2026-12-24", todayDate = "2026-12-25"))

        AppIconManager.clearPendingIconSwitch()
        AppIconManager.schedulePendingIconSwitch(AppIconStyle.MONDRIAN, "2026-12-25")
        val pending = AppIconManager.getPendingIconSwitch()
        assertNotNull(pending)
        assertEquals(AppIconStyle.MONDRIAN, pending!!.target)
        assertEquals("2026-12-25", pending.dailyRotateDateKey)
        AppIconManager.clearPendingIconSwitch()
        assertNull(AppIconManager.getPendingIconSwitch())
    }

    @Test
    fun phase7_lockscreenChannelVersionMigration() {
        assertTrue(PickupLiveUpdateManager.CHANNEL_ID.endsWith("_v3"))
        assertTrue(PickupLiveUpdateManager.CHANNEL_ID_NO_LOCKSCREEN.endsWith("_v3"))
        assertTrue(PickupLiveUpdateManager.CHANNEL_ID != PickupLiveUpdateManager.CHANNEL_ID_NO_LOCKSCREEN)
        assertTrue(
            PickupLiveUpdateManager.isChannelLockscreenRestricted(
                notificationsEnabled = true,
                channelImportance = 1,
                channelLockscreenVisibility = 1
            )
        )
        assertTrue(
            PickupLiveUpdateManager.isChannelLockscreenRestricted(
                notificationsEnabled = true,
                channelImportance = 3,
                channelLockscreenVisibility = -1
            )
        )
        assertFalse(
            PickupLiveUpdateManager.isChannelLockscreenRestricted(
                notificationsEnabled = true,
                channelImportance = 3,
                channelLockscreenVisibility = 1
            )
        )
        // 双态常驻决策：亮屏解锁态挂 ongoing 防一键清除；锁屏态（非上岛机型且开启锁屏常驻）去掉 ongoing 绕开 OriginOS 锁屏过滤
        assertTrue(
            PickupLiveUpdateManager.shouldUseOngoingFlag(
                isPromotedCapable = false,
                lockscreenPersistent = true,
                forLockscreenMode = false
            )
        )
        assertFalse(
            PickupLiveUpdateManager.shouldUseOngoingFlag(
                isPromotedCapable = false,
                lockscreenPersistent = true,
                forLockscreenMode = true
            )
        )
        assertTrue(
            PickupLiveUpdateManager.shouldUseOngoingFlag(
                isPromotedCapable = true,
                lockscreenPersistent = true,
                forLockscreenMode = true
            )
        )
    }

    @Test
    fun phase8_widget16ShortcutsUniqueRequestCodesAndPddFallback() {
        val codes = IdentityCodeType.entries.map { PickupWidgetProvider.widgetShortcutRequestCode(it) }
        assertEquals(18, codes.size)
        assertEquals(18, codes.toSet().size)

        val pddIdCodeCandidates = TaobaoDeepLinkLauncher.resolveDeepLinkCandidates(IdentityCodeType.PINDUODUO_ID_CODE)
        assertTrue(pddIdCodeCandidates.any { (uri, _) -> uri == "pinduoduo://com.xunmeng.pinduoduo/mdkd/package?tab=ID_CODE" })

        val pddOrderCandidates = TaobaoDeepLinkLauncher.resolveDeepLinkCandidates(IdentityCodeType.PINDUODUO_ORDER)
        assertTrue(pddOrderCandidates.size >= 2)
        assertTrue(pddOrderCandidates.any { (uri, _) -> uri.contains("pinduoduo://") })

        val ali1688Candidates = TaobaoDeepLinkLauncher.resolveDeepLinkCandidates(IdentityCodeType.ALIBABA_1688)
        assertTrue(ali1688Candidates.size >= 2)
        assertEquals(
            TaobaoDeepLinkLauncher.ALIBABA_1688_ORDER_DEEPLINK to TaobaoDeepLinkLauncher.ALIBABA_1688_PACKAGE,
            ali1688Candidates.first()
        )

        val shangouCandidates = TaobaoDeepLinkLauncher.resolveDeepLinkCandidates(IdentityCodeType.TAOBAO_SHANGOU)
        assertTrue(shangouCandidates.size >= 3)
        assertEquals(
            TaobaoDeepLinkLauncher.TAOBAO_SHANGOU_ORDER_DEEPLINK to TaobaoDeepLinkLauncher.TAOBAO_SHANGOU_PACKAGE,
            shangouCandidates.first()
        )
    }

    @Test
    fun phase3_historyMonthCountAndFilterByMonth() {
        val tz = TimeZone.getTimeZone("Asia/Shanghai")
        fun ts(y: Int, m: Int, d: Int): Long = Calendar.getInstance(tz).apply {
            clear()
            set(y, m - 1, d, 12, 0, 0)
        }.timeInMillis

        val items = listOf(
            PickupItemEntity(id = 1, code = "1-1-1001", stationNumber = 1, rawMessage = "1号房", isPickedUp = true, pickedUpAt = ts(2026, 10, 5)),
            PickupItemEntity(id = 2, code = "1-1-1002", stationNumber = 1, rawMessage = "1号房", isPickedUp = true, pickedUpAt = ts(2026, 10, 18)),
            PickupItemEntity(id = 3, code = "2-2-2001", stationNumber = 2, rawMessage = "2号房", isPickedUp = true, pickedUpAt = ts(2026, 12, 25))
        )
        val counts = HistoryStatsCalculator.countByMonth(items, tz)
        assertEquals(2, counts[HistoryMonthKey(2026, 10)])
        assertEquals(1, counts[HistoryMonthKey(2026, 12)])
        assertEquals(3, HistoryStatsCalculator.filterByMonth(items, null, tz).size)
        assertEquals(listOf(1L, 2L), HistoryStatsCalculator.filterByMonth(items, HistoryMonthKey(2026, 10), tz).map { it.id })
        assertEquals(listOf(3L), HistoryStatsCalculator.filterByMonth(items, HistoryMonthKey(2026, 12), tz).map { it.id })
        assertTrue(HistoryStatsCalculator.filterByMonth(items, HistoryMonthKey(2026, 11), tz).isEmpty())
    }

    @Test
    fun phase9_trilingualLocalizationSmokeCheck() {
        val keys = listOf(
            "长辈模式",
            "左滑核销取件码",
            "打烊前提醒",
            "从短信点选词块",
            "QQ 群（PickupCode）",
            "自定义二级位置规则",
            "拼多多待取件",
            "拼多多身份码",
            "锁屏通知详情",
            "选择月份",
            "全部月份",
            "回到本月",
            "快捷入口与组件",
            "桌面组件与快捷",
            "主题与语言",
            "列表与交互",
            "按快递房单独设置",
            "各快递房营业时间"
        )
        for (key in keys) {
            val en = AppLocalizer.translate(key, AppLanguage.EN)
            val tw = AppLocalizer.translate(key, AppLanguage.ZH_TW)
            assertTrue("Missing English translation for: $key", en != key && en.isNotBlank())
            assertTrue("Empty Traditional translation for: $key", tw.isNotBlank())
        }
    }
}
