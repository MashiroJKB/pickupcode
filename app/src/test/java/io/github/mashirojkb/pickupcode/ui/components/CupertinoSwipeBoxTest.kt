package io.github.mashirojkb.pickupcode.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CupertinoSwipeBoxTest {

    @Test
    fun overlaySwipeTargetFollowsTwoStageThresholdsAndPreventsAccidentalFlickDismiss() {
        val rowW = 1000f
        val actionW = 228f
        val flickV = 1080f

        // 轻微误触 -> 回弹闭合
        assertEquals(
            OverlaySwipeTarget.Collapsed,
            resolveOverlaySwipeTarget(
                revealPx = 60f,
                rowWidthPx = rowW,
                actionWidthPx = actionW,
                velocityX = -100f,
                flickVelocityPx = flickV
            )
        )

        // 快速向左轻甩但未滑过 55% -> 仅停驻在 76dp，绝不越级误核销
        assertEquals(
            OverlaySwipeTarget.Expanded,
            resolveOverlaySwipeTarget(
                revealPx = 90f,
                rowWidthPx = rowW,
                actionWidthPx = actionW,
                velocityX = -1800f,
                flickVelocityPx = flickV
            )
        )

        // 慢滑超过按钮半宽（>= 45% * 228）但不足 55% 行宽 -> 稳稳停驻露出「已取」
        assertEquals(
            OverlaySwipeTarget.Expanded,
            resolveOverlaySwipeTarget(
                revealPx = 240f,
                rowWidthPx = rowW,
                actionWidthPx = actionW,
                velocityX = 0f,
                flickVelocityPx = flickV
            )
        )

        // 深滑达到 55% 行宽 -> 直接铺满整行核销
        assertEquals(
            OverlaySwipeTarget.Dismissed,
            resolveOverlaySwipeTarget(
                revealPx = 560f,
                rowWidthPx = rowW,
                actionWidthPx = actionW,
                velocityX = 0f,
                flickVelocityPx = flickV
            )
        )

        // 手势被系统取消 -> 回弹闭合
        assertEquals(
            OverlaySwipeTarget.Collapsed,
            resolveOverlaySwipeTarget(
                revealPx = 700f,
                rowWidthPx = rowW,
                actionWidthPx = actionW,
                velocityX = -1500f,
                flickVelocityPx = flickV,
                cancelled = true
            )
        )
    }

    @Test
    fun curtainLeftShadowAppearsWhileRevealingAndFadesOutAtFullWidth() {
        assertEquals(0f, computeCurtainShadowAlpha(0f, 1000f), 0.0001f)
        assertTrue(computeCurtainShadowAlpha(228f, 1000f) > 0.10f)
        assertTrue(computeCurtainShadowAlpha(600f, 1000f) > 0.10f)
        // 临近满宽开始自然消隐，100% 铺满时彻底为 0
        assertTrue(computeCurtainShadowAlpha(950f, 1000f) < 0.07f)
        assertEquals(0f, computeCurtainShadowAlpha(1000f, 1000f), 0.0001f)
    }

    @Test
    fun undoDockStateMergesConsecutivePickupsAndConsumesRestoreEntranceOnce() {
        val toaster = PickupUndoToasterState()
        toaster.showPickupUndo(listOf(10L))
        assertEquals(1, toaster.activeEntry?.count)
        assertEquals(listOf(10L), toaster.activeEntry?.itemIds)

        // 连续核销第二件自动合并进同一个底栏变形撤销胶囊（零叠罗汉）
        toaster.showPickupUndo(listOf(20L, 10L))
        assertEquals(2, toaster.activeEntry?.count)
        assertEquals(listOf(10L, 20L), toaster.activeEntry?.itemIds)

        // 标记恢复入场仅首次消费返回 true，避免普通滚屏重复播放
        toaster.markRestoredForEntrance(listOf(10L, 20L))
        assertTrue(toaster.consumeRestoredEntrance(10L))
        assertFalse(toaster.consumeRestoredEntrance(10L))
        assertTrue(toaster.consumeRestoredEntrance(20L))

        val id = toaster.activeEntry!!.id
        toaster.dismiss(id)
        assertEquals(null, toaster.activeEntry)
    }

    @Test
    fun listRowResizingStateTracksNestedRowTransitionsSafely() {
        val state = ListRowResizingState()
        assertFalse(state.isActive)

        state.acquire()
        assertTrue(state.isActive)
        state.acquire()
        assertTrue(state.isActive)

        state.release()
        assertTrue(state.isActive)
        state.release()
        assertFalse(state.isActive)

        // 防止多余 release 变负
        state.release()
        assertFalse(state.isActive)
    }
}
