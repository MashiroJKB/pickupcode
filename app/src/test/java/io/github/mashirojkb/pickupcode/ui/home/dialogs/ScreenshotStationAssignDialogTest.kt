package io.github.mashirojkb.pickupcode.ui.home.dialogs

import io.github.mashirojkb.pickupcode.data.parser.ParsedPickupResult
import io.github.mashirojkb.pickupcode.util.AppLanguage
import io.github.mashirojkb.pickupcode.util.AppLocalizer
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenshotStationAssignDialogTest {

    private fun sampleItem(code: String, station: Int = 0): ParsedPickupResult =
        ParsedPickupResult(
            code = code,
            stationNumber = station,
            stationRawName = "",
            productName = "",
            rawMessage = "取件码 $code"
        )

    @Test
    fun resolveConfirmedScreenshotItemsFiltersRemovedAndAppliesAssignments() {
        val items = listOf(
            sampleItem("12-4-3501"),
            sampleItem("2026-11-0711"),
            sampleItem("33-2-1088", station = 2)
        )
        val resolved = resolveConfirmedScreenshotItems(
            parsedItems = items,
            assignments = mapOf(0 to 1, 1 to 1, 2 to 3),
            removedIndices = setOf(1),
            defaultFallbackStation = 1
        )
        assertEquals(2, resolved.size)
        assertEquals("12-4-3501", resolved[0].code)
        assertEquals(1, resolved[0].stationNumber)
        assertEquals("33-2-1088", resolved[1].code)
        assertEquals(3, resolved[1].stationNumber)

        val allRemoved = resolveConfirmedScreenshotItems(
            parsedItems = items,
            assignments = mapOf(0 to 1, 1 to 1, 2 to 3),
            removedIndices = setOf(0, 1, 2),
            defaultFallbackStation = 1
        )
        assertTrue(allRemoved.isEmpty())
    }

    @Test
    fun ocrRescueFilterIgnoresIsoDateTimestampBlocks() {
        assertFalse(ScreenshotOcrHelper.needsSecondaryCodeRescue("待取件 2026-11-07 11:24:52"))
        assertFalse(ScreenshotOcrHelper.needsSecondaryCodeRescue("2026-11-0711:24:52"))
        assertFalse(ScreenshotOcrHelper.needsSecondaryCodeRescue("2026-11-07"))
    }

    @Test
    fun dialogActionLabelsLocalizeProperlyAcrossLanguages() {
        assertEquals("Confirm (1)", AppLocalizer.translate("确认添加 (1)", AppLanguage.EN))
        assertEquals("Restore (1)", AppLocalizer.translate("恢复 (1)", AppLanguage.EN))
        assertEquals("All items removed", AppLocalizer.translate("已全部取消", AppLanguage.EN))
        assertEquals("Restore All", AppLocalizer.translate("恢复全部", AppLanguage.EN))

        assertEquals("確認新增 (1)", AppLocalizer.translate("确认添加 (1)", AppLanguage.ZH_TW))
        assertEquals("還原 (1)", AppLocalizer.translate("恢复 (1)", AppLanguage.ZH_TW))
        assertEquals("還原全部", AppLocalizer.translate("恢复全部", AppLanguage.ZH_TW))
    }
}
