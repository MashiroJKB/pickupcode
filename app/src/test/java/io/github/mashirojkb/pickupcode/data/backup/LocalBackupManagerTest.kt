package io.github.mashirojkb.pickupcode.data.backup

import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.HomeSectionType
import io.github.mashirojkb.pickupcode.data.local.LiveUpdateMode
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.StationRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class LocalBackupManagerTest {

    @Test
    fun defaultBackupFileNameMatchesExpectedPattern() {
        val epoch = ZonedDateTime.of(2026, 12, 20, 14, 0, 0, 0, ZoneId.of("Asia/Shanghai"))
            .toInstant()
            .toEpochMilli()
        assertEquals(
            "pickupcode-backup-20261220.json",
            LocalBackupManager.defaultBackupFileName(epoch, ZoneId.of("Asia/Shanghai"))
        )
    }

    @Test
    fun serializeAndParseRoundTripPreservesAllData() {
        val settings = AppSettings(
            pickupSortMode = PickupSortMode.ARRIVAL_TIME,
            enableStationCollapse = false,
            showWidgetProductRemark = false,
            liveUpdateMode = LiveUpdateMode.ALWAYS_ON,
            liveUpdateStartMinute = 18 * 60,
            liveUpdateEndMinute = 21 * 60 + 30,
            liveUpdateLockscreenPersistent = false,
            excludeFromRecents = true,
            overdueAlertEnabled = true,
            overdueAlertDays = 5,
            homeSectionOrder = listOf(
                HomeSectionType.PICKUP_LIST,
                HomeSectionType.IDENTITY_CODES,
                HomeSectionType.HISTORY_PACKAGES
            ),
            stationRules = listOf(
                StationRule(1, "东门驿站", listOf("东门驿站", "东门"), 1),
                StationRule(2, "南门快递柜", listOf("南门快递柜"), 2)
            ),
            excludedCodeTokens = listOf("24-101", "88-99")
        )
        val items = listOf(
            PickupItemEntity(
                id = 10L,
                code = "12-3-4567",
                stationNumber = 1,
                stationRawName = "东门驿站",
                productName = "数据线",
                isCustomRemark = true,
                rawMessage = "【测试驿站】取件码12-3-4567",
                source = PickupItemEntity.SOURCE_SMS,
                isPickedUp = false,
                createdAt = 1_734_000_000_000L
            ),
            PickupItemEntity(
                id = 11L,
                code = "88-1-2026",
                stationNumber = 2,
                stationRawName = "南门快递柜",
                productName = "笔记本",
                isCustomRemark = false,
                rawMessage = "【测试柜】取件码88-1-2026",
                source = PickupItemEntity.SOURCE_NOTIFICATION,
                isPickedUp = true,
                pickedUpAt = 1_734_010_000_000L,
                createdAt = 1_734_005_000_000L
            )
        )

        val json = LocalBackupManager.serialize(
            settings = settings,
            items = items,
            activeIconKey = "MONDRIAN",
            exportedAtMillis = 1_734_020_000_000L
        )
        val parsed = LocalBackupManager.parse(json)
        assertNotNull(parsed)
        parsed!!
        assertEquals(LocalBackupManager.CURRENT_SCHEMA_VERSION, parsed.schemaVersion)
        assertEquals(2, parsed.stationRules.size)
        assertEquals("东门驿站", parsed.stationRules[0].displayName)
        assertEquals(listOf("24-101", "88-99"), parsed.excludedTokens)
        assertEquals("MONDRIAN", parsed.preferences.activeIconKey)
        assertEquals(PickupSortMode.ARRIVAL_TIME, parsed.preferences.pickupSortMode)
        assertFalse(parsed.preferences.enableStationCollapse)
        assertEquals(LiveUpdateMode.ALWAYS_ON, parsed.preferences.liveUpdateMode)
        assertEquals(5, parsed.preferences.overdueAlertDays)
        assertTrue(parsed.preferences.excludeFromRecents)
        assertEquals(2, parsed.pickupItems.size)
        assertEquals("12-3-4567", parsed.pickupItems[0].code)
        assertEquals("数据线", parsed.pickupItems[0].productName)
        assertTrue(parsed.pickupItems[1].isPickedUp)
        assertEquals(1_734_010_000_000L, parsed.pickupItems[1].pickedUpAt)
    }

    @Test
    fun parseRejectsInvalidJsonAndUnsupportedSchemaVersion() {
        assertNull(LocalBackupManager.parse("not json"))
        assertNull(LocalBackupManager.parse("""{"schemaVersion": 999}"""))
        assertNull(LocalBackupManager.parse("""{"schemaVersion": 0}"""))
    }
}
