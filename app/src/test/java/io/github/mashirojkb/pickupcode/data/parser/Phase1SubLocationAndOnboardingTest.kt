package io.github.mashirojkb.pickupcode.data.parser

import io.github.mashirojkb.pickupcode.data.backup.LocalBackupManager
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.util.AppLanguage
import io.github.mashirojkb.pickupcode.util.AppLocalizer
import io.github.mashirojkb.pickupcode.util.PickupShareHelper
import io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase1SubLocationAndOnboardingTest {

    private fun item(
        id: Long,
        code: String,
        raw: String,
        stationNumber: Int = 1,
        createdAt: Long = 1_700_000_000_000L + id * 1000L
    ) = PickupItemEntity(
        id = id,
        code = code,
        stationNumber = stationNumber,
        rawMessage = raw,
        createdAt = createdAt
    )

    @Test
    fun extractsSubLocationAndDeduplicatesAgainstStationName() {
        // 1. 常规：1号快递房下的 2号柜
        val i1 = item(1, "579633", "【菜鸟驿站】您的包裹已到1号快递房2号柜，取件码579633")
        assertEquals(
            "2号柜",
            SubLocationExtractor.extract(i1, "1号快递房", listOf("1号快递房", "1号房"))
        )

        // 2. 丰巢快递柜下的 2号丰巢柜 -> 归一为 2号柜（不与“丰巢快递柜”重复）
        val i2 = item(2, "884422", "【丰巢】快递已存入东门2号丰巢柜，请凭取件码884422取件")
        assertEquals(
            "2号柜",
            SubLocationExtractor.extract(i2, "丰巢快递柜", listOf("丰巢", "丰巢快递柜", "快递柜"))
        )

        // 3. 去重：快递房本身就是「2号快递柜」/关键词含「2号柜」时不再重复显示 2号柜
        val i3 = item(3, "579633", "【丰巢】快递已到2号快递柜，取件码579633")
        assertEquals(
            "",
            SubLocationExtractor.extract(i3, "2号快递柜", listOf("2号快递柜", "2号柜"))
        )

        // 4. 字母分区与复合字母柜：A区、B2柜
        val i4 = item(4, "12-3-4567", "包裹已到菜鸟驿站A区，取件码12-3-4567")
        assertEquals("A区", SubLocationExtractor.extract(i4, "菜鸟驿站", listOf("菜鸟驿站", "菜鸟")))
        val i5 = item(5, "667788", "包裹已存放至B2柜，凭667788领取")
        assertEquals("B2柜", SubLocationExtractor.extract(i5, "菜鸟驿站", listOf("菜鸟驿站")))

        // 5. 中文数字归一 & 反向写法 & 功能区
        val i6 = item(6, "112233", "包裹已到1号快递房三号货架，取件码112233")
        assertEquals("3号货架", SubLocationExtractor.extract(i6, "1号快递房", listOf("1号快递房")))
        val i7 = item(7, "445566", "包裹已存至丰巢柜#10，取件码445566")
        assertEquals("10号柜", SubLocationExtractor.extract(i7, "丰巢快递柜", listOf("丰巢")))
        val i8 = item(8, "990011", "包裹已放至1号快递房大件区，取件码990011")
        assertEquals("大件区", SubLocationExtractor.extract(i8, "1号快递房", listOf("1号快递房")))

        // 6. 取件码本体自带前缀（大件区-12）或普通横杠码（A1-2048）不误抽
        val i9 = item(9, "大件区-12", "已放至1号快递房大件区-12，请及时取件")
        assertEquals("", SubLocationExtractor.extract(i9, "1号快递房", listOf("1号快递房")))
        val i10 = item(10, "A1-2048", "包裹已到1号快递房，取件码A1-2048")
        assertEquals("", SubLocationExtractor.extract(i10, "1号快递房", listOf("1号快递房")))
    }

    @Test
    fun twoLevelNaturalSortingOrdersNumericThenAlphaThenZoneThenEmpty() {
        val list = listOf(
            item(1, "000001", "包裹已到菜鸟驿站，取件码000001"), // 无二级位置 -> 固定归尾
            item(2, "999999", "包裹已到菜鸟驿站2号柜，取件码999999"),
            item(3, "111111", "包裹已到菜鸟驿站2号柜，取件码111111"),
            item(4, "222222", "包裹已到菜鸟驿站10号柜，取件码222222"),
            item(5, "888888", "包裹已到菜鸟驿站1号柜，取件码888888"),
            item(6, "333333", "包裹已到菜鸟驿站B区，取件码333333"),
            item(7, "777777", "包裹已到菜鸟驿站A区，取件码777777"),
            item(8, "100000", "包裹已到菜鸟驿站大件区，取件码100000")
        )

        val sorted = SubLocationExtractor.sortItemsForDisplay(
            items = list,
            sortMode = PickupSortMode.NAME_ASC,
            showSubLocation = true,
            stationDisplayName = "菜鸟驿站",
            stationKeywords = listOf("菜鸟驿站")
        )
        assertEquals(
            listOf("888888", "111111", "999999", "222222", "777777", "333333", "100000", "000001"),
            sorted.map { it.code }
        )

        // 关闭开关时严格回退为原有按取件码自然排序
        val sortedOff = SubLocationExtractor.sortItemsForDisplay(
            items = list,
            sortMode = PickupSortMode.NAME_ASC,
            showSubLocation = false,
            stationDisplayName = "菜鸟驿站",
            stationKeywords = listOf("菜鸟驿站")
        )
        assertEquals("000001", sortedOff.first().code)
    }

    @Test
    fun subLocationSettingsBackupRoundTripAndDefaults() {
        val defaultSettings = AppSettings()
        assertFalse(defaultSettings.showSubLocationGlobal)
        assertFalse(defaultSettings.isSubLocationEnabledForStation(1))

        val custom = AppSettings(
            showSubLocationGlobal = false,
            subLocationStationOverrides = mapOf(1 to true, 2 to false, 0 to true)
        )
        assertTrue(custom.isSubLocationEnabledForStation(1))
        assertFalse(custom.isSubLocationEnabledForStation(2))
        assertTrue(custom.isSubLocationEnabledForStation(0))

        // DataStore 序列化往返与非法 JSON 兜底
        val raw = SettingsDataStore.serializeSubLocationOverrides(custom.subLocationStationOverrides)
        assertEquals(custom.subLocationStationOverrides, SettingsDataStore.parseSubLocationOverrides(raw))
        assertTrue(SettingsDataStore.parseSubLocationOverrides("not-json").isEmpty())

        // LocalBackupManager JSON 往返
        val json = LocalBackupManager.serialize(custom, emptyList())
        val parsed = LocalBackupManager.parse(json)
        assertNotNull(parsed)
        assertFalse(parsed!!.preferences.showSubLocationGlobal)
        assertEquals(mapOf(1 to true, 2 to false, 0 to true), parsed.preferences.subLocationStationOverrides)

        // 分享分组遵循分快递房开关与两级排序
        val rules = listOf(StationRule(1, "1号快递房", listOf("1号快递房")))
        val shareItems = listOf(
            item(1, "000111", "包裹已到1号快递房，取件码000111", stationNumber = 1),
            item(2, "999000", "包裹已到1号快递房2号柜，取件码999000", stationNumber = 1)
        )
        val groupsOn = PickupShareHelper.groupItemsForShare(
            items = shareItems,
            stationRules = rules,
            isSubLocationEnabledForStation = { it == 1 }
        )
        assertEquals(listOf("999000", "000111"), groupsOn.first().items.map { it.code })
        assertEquals("2号柜", groupsOn.first().subLocationsByItemId[2L])
    }

    @Test
    fun widgetOnboardingHintShowsWithin72HoursAndHidesAfter3Days() {
        val install = 1_750_000_000_000L
        val hour = 3_600_000L
        assertTrue(PickupWidgetProvider.shouldShowWidgetOnboardingHint(install, install))
        assertTrue(PickupWidgetProvider.shouldShowWidgetOnboardingHint(install, install + 71 * hour))
        assertFalse(PickupWidgetProvider.shouldShowWidgetOnboardingHint(install, install + 72 * hour))
        assertFalse(PickupWidgetProvider.shouldShowWidgetOnboardingHint(install, install + 100 * hour))
        assertFalse(PickupWidgetProvider.shouldShowWidgetOnboardingHint(0L, install))
    }

    @Test
    fun phase1StringsAreLocalizedInTraditionalChineseAndEnglish() {
        val keys = listOf(
            "二级位置显示",
            "显示柜号 / 货架分区",
            "全部开启",
            "全部关闭",
            "按快递房单独设置",
            "添加桌面小组件",
            "暂不添加",
            "点击“已取”进行核销",
            "已开 3 / 9"
        )
        for (k in keys) {
            val en = AppLocalizer.translate(k, AppLanguage.EN)
            assertFalse("Missing English translation for: $k -> $en", Regex("""[\u4e00-\u9fff]""").containsMatchIn(en))
            val tw = AppLocalizer.translate(k, AppLanguage.ZH_TW)
            assertTrue(tw.isNotBlank())
        }
    }
}
