package io.github.mashirojkb.pickupcode

import io.github.mashirojkb.pickupcode.data.backup.LocalBackupManager
import io.github.mashirojkb.pickupcode.data.backup.LocalBackupPayload
import io.github.mashirojkb.pickupcode.data.backup.LocalBackupPreferences
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.HomeSectionType
import io.github.mashirojkb.pickupcode.data.local.PendingPurchaseItem
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.ProcessedSourceEntity
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser
import io.github.mashirojkb.pickupcode.service.PickupNotificationListenerService
import io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference
import io.github.mashirojkb.pickupcode.ui.components.SeasonalThemeRegistry
import io.github.mashirojkb.pickupcode.ui.components.SeasonalThemeType
import io.github.mashirojkb.pickupcode.ui.settings.FaqRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class V4017ReviewAndFeaturesTest {

    // ─── P1 #2: 同来源同码异站指纹隔离与多站拆段不静默丢件 ──────────────────────

    @Test
    fun p1_2_sameCodeDifferentStationProducesDistinctFingerprintsAndPreservesBoth() {
        val rules = listOf(
            StationRule(1, "菜鸟驿站", listOf("菜鸟驿站")),
            StationRule(2, "兔喜快递超市", listOf("兔喜快递超市"))
        )
        val multiStationText =
            "【菜鸟驿站】您的包裹已到菜鸟驿站，取件码 12-3-4567\n【兔喜快递超市】您的包裹已到兔喜快递超市，取件码 12-3-4567"

        val parsed = PickupMessageParser.parseManualPaste(multiStationText, rules)
        assertEquals(2, parsed.size)
        assertEquals(listOf(1, 2), parsed.map { it.stationNumber })
        assertTrue(parsed.all { it.segmentDiscriminator.isNotBlank() })

        val ts = 1_790_000_000_000L
        val fp1 = ProcessedSourceEntity.computeParcelSourceFingerprint(
            rawMessage = multiStationText,
            createdAt = ts,
            originalCode = "12-3-4567",
            segmentDiscriminator = parsed[0].segmentDiscriminator
        )
        val fp2 = ProcessedSourceEntity.computeParcelSourceFingerprint(
            rawMessage = multiStationText,
            createdAt = ts,
            originalCode = "12-3-4567",
            segmentDiscriminator = parsed[1].segmentDiscriminator
        )
        assertNotEquals("同来源同码异站必须生成独立来源指纹", fp1, fp2)

        // 空 segmentDiscriminator 与历史 v1 指纹 100% 一致
        val legacyFp = ProcessedSourceEntity.computeParcelSourceFingerprint(
            rawMessage = "取件码 12-3-4567",
            createdAt = ts,
            originalCode = "12-3-4567"
        )
        val explicitEmptyFp = ProcessedSourceEntity.computeParcelSourceFingerprint(
            rawMessage = "取件码 12-3-4567",
            createdAt = ts,
            originalCode = "12-3-4567",
            segmentDiscriminator = ""
        )
        assertEquals(legacyFp, explicitEmptyFp)
    }

    // ─── P1 #3 & #4 & P2 #5: 备份合并双向规则缺失、待确认身份跨轮防吸收与重名站签名复用 ───

    @Test
    fun p1_3_and_p1_4_missingSourceRuleRemainsPendingAndIsNotAbsorbedInNextMerge() {
        val now = 1_790_000_000_000L
        val currentRules = listOf(StationRule(1, "东门驿站", listOf("东门驿站")))

        // 来包项指向 stationNumber=1，但来包规则表缺失 stationNumber=1（损坏/未配规则的备份）
        val incomingItem = PickupItemEntity(
            id = 50L,
            code = "8-2-3045",
            normalizedCode = "8-2-3045",
            stationNumber = 1,
            stationRawName = "老西门站点",
            rawMessage = "取件码 8-2-3045",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = "fp_missing_rule_src",
            createdAt = now - 60_000L,
            updatedAt = now - 60_000L
        )
        val incomingPayload = LocalBackupPayload(
            schemaVersion = 2,
            exportedAtMillis = now,
            stationRules = emptyList(),
            excludedTokens = emptyList(),
            preferences = LocalBackupPreferences(),
            pickupItems = listOf(incomingItem)
        )

        val firstMerge = LocalBackupManager.planMergeRestore(
            currentItems = emptyList(),
            currentSources = emptyList(),
            payload = incomingPayload,
            nowMillis = now,
            currentStationRules = currentRules
        )
        val imported = firstMerge.itemsToInsert.single().copy(id = 101L)
        assertEquals("源规则缺失不得直接落入本机 1 号房", 0, imported.stationNumber)
        assertTrue("导入项应保留待确认内部标记", PickupItemEntity.hasPendingStationConfirmation(imported))
        assertEquals("老西门站点", imported.stationRawName)

        // 下一轮合并：来包包含一个确定的 1 号房同码包裹，不能吞并刚才的待确认包裹
        val confirmedIncoming = incomingItem.copy(
            id = 51L,
            stationNumber = 1,
            stationRawName = "东门驿站",
            sourceFingerprint = "fp_confirmed_east_gate",
            createdAt = now - 30_000L,
            updatedAt = now - 30_000L
        )
        val secondPayload = LocalBackupPayload(
            schemaVersion = 2,
            exportedAtMillis = now + 1000L,
            stationRules = currentRules,
            excludedTokens = emptyList(),
            preferences = LocalBackupPreferences(),
            pickupItems = listOf(confirmedIncoming)
        )
        val secondMerge = LocalBackupManager.planMergeRestore(
            currentItems = listOf(imported),
            currentSources = firstMerge.sourcesToUpsert,
            payload = secondPayload,
            nowMillis = now + 1000L,
            currentStationRules = firstMerge.mergedStationRules ?: currentRules
        )
        assertEquals("待确认项不应被后续同码已确定项静默吸收", 1, secondMerge.itemsToInsert.size)
        assertEquals(0, secondMerge.itemsToUpdate.size)
        assertEquals(1, secondMerge.itemsToInsert.single().stationNumber)
    }

    @Test
    fun p2_5_duplicateNamedStationsReuseExactRuleSignatureInsteadOfGrowingInfinitely() {
        val now = 1_790_000_000_000L
        val localRuleA = StationRule(1, "菜鸟驿站", listOf("北门菜鸟"))
        val localRuleB = StationRule(2, "菜鸟驿站", listOf("南门菜鸟"))
        val currentRules = listOf(localRuleA, localRuleB)

        // 来包同样包含名为「菜鸟驿站」且关键词与 localRuleB 完全一致但编号为 5 的规则
        val incomingRule = StationRule(5, "菜鸟驿站", listOf("南门菜鸟"))
        val incomingPayload = LocalBackupPayload(
            schemaVersion = 2,
            exportedAtMillis = now,
            stationRules = listOf(incomingRule),
            excludedTokens = emptyList(),
            preferences = LocalBackupPreferences(),
            pickupItems = emptyList()
        )
        val merged = LocalBackupManager.planMergeRestore(
            currentItems = emptyList(),
            currentSources = emptyList(),
            payload = incomingPayload,
            nowMillis = now,
            currentStationRules = currentRules
        )
        val finalRules = merged.mergedStationRules ?: currentRules
        assertEquals("完整规则签名完全一致的重名站应复用已有站号而不膨胀", 2, finalRules.size)
        assertEquals(2, merged.backupStationMapping[5])
    }

    // ─── P2 #7: 拦截中文动态口令 ────────────────────────────────────────────────

    @Test
    fun p2_7_chineseDynamicPasscodeDoesNotLeakIntoLooseFallback() {
        val rules = listOf(StationRule(1, "菜鸟驿站", listOf("菜鸟驿站")))
        val chineseOtp = "您的登录口令是 482916，请在 5 分钟内输入完成校验"
        val res = PickupMessageParser.parseManualPaste(chineseOtp, rules)
        assertTrue("含中文非快递口令不得命中宽松码兜底", res.isEmpty())

        val bareManual = PickupMessageParser.parseManualPaste("12-3-4096", rules)
        assertEquals(listOf("12-3-4096"), bareManual.map { it.code })
    }

    // ─── 6.3 默认值与 6.5 监听应用合入 ─────────────────────────────────────────

    @Test
    fun v4017DefaultsAndMergedSmsEcommercePackages() {
        val defaults = AppSettings()
        assertTrue(defaults.autoReadClipboardOnLaunch)
        assertTrue(defaults.showSubLocationGlobal)
        assertTrue(defaults.prioritizeSubLocationSort)
        assertTrue(defaults.autoDeleteScreenshotAfterOcr)
        assertTrue(defaults.dailyRandomAppIcon)
        assertTrue(defaults.showPendingPurchasesOnHome)
        assertTrue(HomeSectionType.PENDING_PURCHASES in defaults.homeSectionOrder)
        assertTrue(
            "待到货清单默认应位于取件码区域上方",
            defaults.homeSectionOrder.indexOf(HomeSectionType.PENDING_PURCHASES) <
                defaults.homeSectionOrder.indexOf(HomeSectionType.PICKUP_LIST)
        )
        val migratedOrder = HomeSectionType.parseOrder("identity_codes,pickup_list,history_packages")
        assertTrue(
            "旧版升级补全待到货清单时也应插在取件码区域上方",
            migratedOrder.indexOf(HomeSectionType.PENDING_PURCHASES) <
                migratedOrder.indexOf(HomeSectionType.PICKUP_LIST)
        )

        // 15 个系统短信 App + 电商零售 App（含抖音商城）全部并入 ALLOWED_PACKAGES
        val expectedPkgs = listOf(
            "com.android.mms",
            "com.google.android.apps.messaging",
            "com.hihonor.mms",
            "com.samsung.android.messaging",
            "com.meizu.mms",
            "com.ss.android.ugc.livelite",
            "com.xiaomi.shop",
            "com.vmall.client",
            "com.hihonor.vmall",
            "com.wudaokou.hippo",
            "cn.samsclub.app",
            "com.yaya.zone",
            "com.pupumall.customer",
            "com.wuba.zhuanzhuan",
            "com.dangdang.buy2",
            "com.netease.yanxuan"
        )
        for (pkg in expectedPkgs) {
            assertTrue("期望包名应纳入 ALLOWED_PACKAGES: $pkg", pkg in PickupNotificationListenerService.ALLOWED_PACKAGES)
        }
    }

    // ─── 第二节：待到货清单模型、7 天裁剪、备份合并 ────────────────────────────

    @Test
    fun pendingPurchaseModelPrunesExpiredAndMergesAcrossBackups() {
        val now = 1_790_000_000_000L
        val eightDaysAgo = now - 8L * 24L * 60L * 60L * 1000L
        val twoDaysAgo = now - 2L * 24L * 60L * 60L * 1000L

        val active = PendingPurchaseItem(id = "p1", title = "蓝牙耳机", createdAt = twoDaysAgo, linkedParcelIds = listOf(101L))
        val recentDone = PendingPurchaseItem(id = "p2", title = "猫粮", createdAt = twoDaysAgo, completedAt = twoDaysAgo)
        val expiredDone = PendingPurchaseItem(id = "p3", title = "旧袜子", createdAt = eightDaysAgo, completedAt = eightDaysAgo)

        val pruned = PendingPurchaseItem.pruneAndNormalize(listOf(active, recentDone, expiredDone), nowMillis = now)
        assertEquals(listOf("p1", "p2"), pruned.map { it.id })

        val json = PendingPurchaseItem.serializeJson(pruned, nowMillis = now)
        val parsed = PendingPurchaseItem.parseJson(json, nowMillis = now)
        assertEquals(pruned, parsed)

        // 备份合并：同 ID 合并 linkedParcelIds，不同 ID 活跃同名去重
        val incoming = listOf(
            PendingPurchaseItem(id = "p1", title = "蓝牙耳机", createdAt = now, linkedParcelIds = listOf(102L)),
            PendingPurchaseItem(id = "p_dup", title = "蓝牙耳机", createdAt = now),
            PendingPurchaseItem(id = "p4", title = "显示器支架", createdAt = now)
        )
        val merged = PendingPurchaseItem.mergeLists(pruned, incoming, nowMillis = now)
        val mergedP1 = merged.first { it.id == "p1" }
        assertEquals(listOf(101L, 102L), mergedP1.linkedParcelIds)
        assertTrue(merged.any { it.id == "p4" })
        assertFalse("不同 ID 同名活跃商品不应重复", merged.any { it.id == "p_dup" })
    }

    // ─── 第七节：常见问题 12 条与模糊搜索 ──────────────────────────────────────

    @Test
    fun faqRepositoryContains12EntriesAndSupportsFuzzyMultiTokenSearch() {
        assertEquals(12, FaqRepository.entries.size)

        val xiaomiHits = FaqRepository.search("小米 短信")
        assertTrue(xiaomiHits.isNotEmpty())
        assertEquals("sms_missing", xiaomiHits.first().id)

        val islandHits = FaqRepository.search("灵动岛")
        assertTrue(islandHits.any { it.id == "live_island" })

        val subseqHits = FaqRepository.search("杀后")
        assertTrue(subseqHits.any { it.id == "background_killed" })

        val emptyQuery = FaqRepository.search("   ")
        assertEquals(12, emptyQuery.size)
    }

    // ─── 第八节：三季限时主题优先级与离线日期判定 ──────────────────────────────

    @Test
    fun seasonalThemePriorityAndDateRanges() {
        // 1. 农历腊月廿三至正月十五：春节优先级最高（即使公历在 2 月冬日或 3 月春日）
        val springFestivalOnFeb = SeasonalThemeRegistry.resolveActiveThemeForDate(
            date = LocalDate.of(2027, 2, 6),
            lunarDateResolver = { Triple(1, 1, false) }
        )
        assertEquals(SeasonalThemeType.SPRING_FESTIVAL, springFestivalOnFeb)

        val springFestivalOnMar = SeasonalThemeRegistry.resolveActiveThemeForDate(
            date = LocalDate.of(2027, 3, 2),
            lunarDateResolver = { Triple(1, 15, false) }
        )
        assertEquals(SeasonalThemeType.SPRING_FESTIVAL, springFestivalOnMar)

        // 2. 闰月不误触发春节
        val leapMonth = SeasonalThemeRegistry.resolveActiveThemeForDate(
            date = LocalDate.of(2027, 2, 10),
            lunarDateResolver = { Triple(1, 1, true) }
        )
        assertEquals(SeasonalThemeType.WINTER, leapMonth)

        // 3. 公历 3-5 月非春节 -> 春日
        assertEquals(
            SeasonalThemeType.SPRING,
            SeasonalThemeRegistry.resolveActiveThemeForDate(
                date = LocalDate.of(2027, 4, 15),
                lunarDateResolver = { Triple(3, 9, false) }
            )
        )

        // 4. 公历 12-2 月非春节 -> 冬日
        assertEquals(
            SeasonalThemeType.WINTER,
            SeasonalThemeRegistry.resolveActiveThemeForDate(
                date = LocalDate.of(2027, 1, 2),
                lunarDateResolver = { Triple(11, 25, false) }
            )
        )

        // 5. 公历 6-11 月 -> NONE
        assertEquals(
            SeasonalThemeType.NONE,
            SeasonalThemeRegistry.resolveActiveThemeForDate(
                date = LocalDate.of(2027, 8, 15),
                lunarDateResolver = { Triple(7, 14, false) }
            )
        )

        // 6. 手动外观主题模式优先级（随时预览三季 + 关闭 + 自动）
        val summerDate = LocalDate.of(2027, 8, 15)
        assertEquals(
            SeasonalThemeType.NONE,
            SeasonalThemeRegistry.resolveEffectiveTheme(SeasonalThemePreference.AUTO, summerDate) { Triple(7, 14, false) }
        )
        assertEquals(
            SeasonalThemeType.NONE,
            SeasonalThemeRegistry.resolveEffectiveTheme(SeasonalThemePreference.OFF, LocalDate.of(2027, 1, 2)) { Triple(11, 25, false) }
        )
        assertEquals(
            SeasonalThemeType.SPRING_FESTIVAL,
            SeasonalThemeRegistry.resolveEffectiveTheme(SeasonalThemePreference.SPRING_FESTIVAL, summerDate)
        )
        assertEquals(
            SeasonalThemeType.WINTER,
            SeasonalThemeRegistry.resolveEffectiveTheme(SeasonalThemePreference.WINTER, summerDate)
        )
        assertEquals(
            SeasonalThemeType.SPRING,
            SeasonalThemeRegistry.resolveEffectiveTheme(SeasonalThemePreference.SPRING, summerDate)
        )
        assertEquals(SeasonalThemePreference.AUTO, SeasonalThemePreference.fromKey(null, fallbackLegacyEnabled = true))
        assertEquals(SeasonalThemePreference.OFF, SeasonalThemePreference.fromKey(null, fallbackLegacyEnabled = false))
    }
}
