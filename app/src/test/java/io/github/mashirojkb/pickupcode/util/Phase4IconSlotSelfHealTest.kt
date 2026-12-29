package io.github.mashirojkb.pickupcode.util

import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase4IconSlotSelfHealTest {

    @Test
    fun all63IconsMapToUniqueSemanticFreeSlots() {
        val entries = AppIconStyle.entries
        assertEquals(63, entries.size)
        assertEquals(63, AppIconManager.slotRegistry.size)

        // 默认图标固定绑定 .LauncherDefault
        assertEquals("default", AppIconStyle.HARA.slotId)
        assertEquals(
            "io.github.mashirojkb.pickupcode.LauncherDefault",
            AppIconStyle.HARA.aliasClassName
        )

        // 其余 62 款精准绑定 .IconSlot01 ~ .IconSlot62
        val numberedSlots = entries.drop(1)
        assertEquals(62, numberedSlots.size)
        numberedSlots.forEachIndexed { idx, style ->
            val num = "%02d".format(idx + 1)
            assertEquals("slot_$num", style.slotId)
            assertEquals("io.github.mashirojkb.pickupcode.IconSlot$num", style.aliasClassName)
            assertFalse(style.aliasClassName.contains("MainActivity"))
            val meta = AppIconManager.metaBySlotId(style.slotId)
            assertNotNull(meta)
            assertEquals(style.displayName, meta!!.displayName)
            assertEquals(style.foregroundDrawableRes, meta.previewRes)
            assertFalse(meta.deprecated)
        }
    }

    @Test
    fun backupKeyResolutionSupportsLegacyEnumNamesAndNewSlotIds() {
        assertEquals(AppIconStyle.HARA, AppIconManager.resolveStyleByBackupKey("HARA"))
        assertEquals(AppIconStyle.HARA, AppIconManager.resolveStyleByBackupKey("default"))
        assertEquals(AppIconStyle.MONDRIAN, AppIconManager.resolveStyleByBackupKey("MONDRIAN"))
        assertEquals(AppIconStyle.MONDRIAN, AppIconManager.resolveStyleByBackupKey(AppIconStyle.MONDRIAN.slotId))
        assertEquals(AppIconStyle.VANGOGH, AppIconManager.resolveStyleByBackupKey("VANGOGH"))
        assertEquals(AppIconStyle.VANGOGH, AppIconManager.resolveStyleByBackupKey("slot_62"))
        assertNull(AppIconManager.resolveStyleByBackupKey("NON_EXISTENT_ICON"))
        assertNull(AppIconManager.resolveStyleByBackupKey(""))
    }

    @Test
    fun repairPlanRestoresDefaultWhenAllSlotsDisabled() {
        val allDisabled = AppIconManager.slotRegistry.keys.associateWith {
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        val plan = computeLauncherIconRepairPlan(allDisabled)
        assertEquals(
            listOf(AppIconManager.DEFAULT_SLOT_ID to PackageManager.COMPONENT_ENABLED_STATE_ENABLED),
            plan
        )
    }

    @Test
    fun repairPlanRestoresDefaultAndDisablesDeprecatedActiveSlot() {
        val states = AppIconManager.slotRegistry.keys.associateWith { slotId ->
            if (slotId == "slot_15") PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        }
        val plan = computeLauncherIconRepairPlan(
            states = states,
            deprecatedSlotIds = setOf("slot_15")
        )
        // 严格遵循「先启用 .LauncherDefault，再禁用已弃用槽位」
        assertEquals(
            listOf(
                AppIconManager.DEFAULT_SLOT_ID to PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                "slot_15" to PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            ),
            plan
        )
    }

    @Test
    fun repairPlanIsNoOpWhenSingleValidSlotIsActive() {
        val freshInstall = AppIconManager.slotRegistry.keys.associateWith {
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        }
        assertTrue(computeLauncherIconRepairPlan(freshInstall).isEmpty())

        val switchedToMondrian = AppIconManager.slotRegistry.keys.associateWith { slotId ->
            if (slotId == AppIconStyle.MONDRIAN.slotId) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
        }
        assertTrue(computeLauncherIconRepairPlan(switchedToMondrian).isEmpty())
    }

    @Test
    fun repairPlanDeduplicatesMultipleSimultaneouslyEnabledSlots() {
        val duplicateEnabled = AppIconManager.slotRegistry.keys.associateWith { slotId ->
            when (slotId) {
                AppIconManager.DEFAULT_SLOT_ID -> PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                "slot_05" -> PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                "slot_12" -> PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else -> PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
        }
        val plan = computeLauncherIconRepairPlan(duplicateEnabled)
        assertTrue(plan.isNotEmpty())
        // 保留 slot_05（已是 ENABLED 无需重复写），禁用 default 与 slot_12
        assertEquals(
            listOf(
                AppIconManager.DEFAULT_SLOT_ID to PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                "slot_12" to PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            ),
            plan
        )

        // 验证执行自愈后 cachedActiveStyle 同步更新为实际保留的非默认槽位 slot_05，而非硬编码 HARA
        val applied = mutableListOf<Pair<String, Int>>()
        val repaired = AppIconManager.applyLauncherIconRepairWithStates(
            statesBySlotId = duplicateEnabled,
            applyComponentState = { slotId, state -> applied.add(slotId to state) }
        )
        assertTrue(repaired)
        assertEquals(plan, applied)
        val expectedStyle = AppIconManager.metaBySlotId("slot_05")!!.style
        assertEquals(
            "多槽位修复后 cachedActiveStyle 必须与保留槽位严格一致",
            expectedStyle,
            AppIconManager.getCachedActiveIconStyle()
        )
    }
}
