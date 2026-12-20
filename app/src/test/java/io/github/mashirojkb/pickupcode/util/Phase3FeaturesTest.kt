package io.github.mashirojkb.pickupcode.util

import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase3FeaturesTest {

    @Test
    fun overdueAlertHelperComputesArrivalAgeAndThresholdCorrectly() {
        val now = 1_750_000_000_000L
        val dayMs = 86_400_000L
        val fresh = PickupItemEntity(code = "1-1-1001", stationNumber = 1, rawMessage = "", createdAt = now - 2 * dayMs)
        val exact = PickupItemEntity(code = "1-1-1002", stationNumber = 1, rawMessage = "", createdAt = now - 3 * dayMs)
        val old = PickupItemEntity(code = "1-1-1003", stationNumber = 1, rawMessage = "", createdAt = now - 5 * dayMs)
        val pickedUp = PickupItemEntity(code = "1-1-1004", stationNumber = 1, rawMessage = "", createdAt = now - 6 * dayMs, isPickedUp = true)

        assertEquals(0, OverdueAlertHelper.computeOverdueDays(fresh, true, 3, now))
        assertEquals(3, OverdueAlertHelper.computeOverdueDays(exact, true, 3, now))
        assertEquals(5, OverdueAlertHelper.computeOverdueDays(old, true, 3, now))
        assertEquals(0, OverdueAlertHelper.computeOverdueDays(pickedUp, true, 3, now))
        assertEquals(0, OverdueAlertHelper.computeOverdueDays(old, false, 3, now))
        assertEquals(2, OverdueAlertHelper.countOverdueItems(listOf(fresh, exact, old, pickedUp), true, 3, now))
    }

    @Test
    fun stationRuleQrRoundTripEncodesAndDecodesUtf8ChineseToken() {
        val token = "【取件码识别规则】[{\"stationNumber\":1,\"displayName\":\"菜鸟驿站\",\"keywords\":[\"菜鸟驿站\",\"东门\"]}]"
        val matrix = StationRuleQrHelper.encodeTextToMatrix(token, sizePx = 320)
        assertNotNull(matrix)
        val decoded = StationRuleQrHelper.decodeFromMatrix(matrix!!)
        assertEquals(token, decoded)
    }

    @Test
    fun appShortcutsRespectMaxCountAndHideOcrOnLite() {
        val fullOptions = AppShortcutsManager.availableOptions(supportsScreenshotOcr = true)
        val liteOptions = AppShortcutsManager.availableOptions(supportsScreenshotOcr = false)
        assertTrue(fullOptions.any { it.id == AppShortcutsManager.ID_SCREENSHOT_OCR })
        assertFalse(liteOptions.any { it.id == AppShortcutsManager.ID_SCREENSHOT_OCR })

        val normalizedLite = AppShortcutsManager.normalizeShortcutIds(
            selectedIds = listOf(
                AppShortcutsManager.ID_SCREENSHOT_OCR,
                AppShortcutsManager.ID_QUICK_ADD,
                AppShortcutsManager.platformShortcutId(IdentityCodeType.XIAOHONGSHU),
                AppShortcutsManager.platformShortcutId(IdentityCodeType.MEITUAN),
                AppShortcutsManager.platformShortcutId(IdentityCodeType.BILIBILI),
                AppShortcutsManager.platformShortcutId(IdentityCodeType.DEWU)
            ),
            supportsScreenshotOcr = false
        )
        assertEquals(AppShortcutsManager.MAX_SHORTCUTS, normalizedLite.size)
        assertFalse(AppShortcutsManager.ID_SCREENSHOT_OCR in normalizedLite)
        assertEquals(AppShortcutsManager.ID_QUICK_ADD, normalizedLite[0])

        // 支持全部取消（0 项）且重启持久化不回退默认项
        assertTrue(AppShortcutsManager.normalizeShortcutIds(emptyList(), supportsScreenshotOcr = true).isEmpty())
        assertTrue(SettingsDataStore.parseAppShortcutIds(null).isNotEmpty())
        val serializedEmpty = SettingsDataStore.serializeAppShortcutIds(emptyList())
        assertEquals(AppShortcutsManager.EMPTY_SHORTCUTS_SENTINEL, serializedEmpty)
        assertTrue(SettingsDataStore.parseAppShortcutIds(serializedEmpty).isEmpty())
    }

    @Test
    fun presetTemplatesProvideValidCampusAndCommunityRules() {
        val campus = SettingsDataStore.campusPresetStationRules()
        val community = SettingsDataStore.communityPresetStationRules()
        assertEquals(8, campus.size)
        assertTrue(community.size >= 4)
        assertTrue(community.any { it.displayName.contains("菜鸟") })
        assertTrue(community.any { it.displayName.contains("丰巢") })
        assertTrue(community.any { it.displayName.contains("拼多多") })
    }

    @Test
    fun notificationSmallIconMapsEveryAppIconCategory() {
        for (style in AppIconStyle.entries) {
            val resId = AppIconManager.resolveNotificationSmallIconRes(style)
            assertTrue(resId != 0)
        }
    }
}
