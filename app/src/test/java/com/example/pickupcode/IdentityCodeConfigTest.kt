package com.example.pickupcode

import android.content.Intent
import com.example.pickupcode.data.local.PickupItemEntity
import com.example.pickupcode.ui.components.AppTab
import com.example.pickupcode.ui.components.IdentityCodeType
import com.example.pickupcode.ui.components.TaobaoDeepLinkLauncher
import com.example.pickupcode.ui.components.computeLensJellyScale
import com.example.pickupcode.ui.components.rubberBandDragOffset
import com.example.pickupcode.widget.PickupWidgetProvider
import com.example.pickupcode.widget.WidgetRowPosition
import com.example.pickupcode.widget.buildGroupedWidgetRows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IdentityCodeConfigTest {

    @Test
    fun `maintains exact six-brand identity code ordering`() {
        assertEquals(
            listOf(
                IdentityCodeType.CAINIAO_APP,
                IdentityCodeType.CAINIAO,
                IdentityCodeType.TAOBAO,
                IdentityCodeType.PINDUODUO,
                IdentityCodeType.JD,
                IdentityCodeType.DOUYIN
            ),
            IdentityCodeType.entries
        )
        assertEquals("菜鸟APP", IdentityCodeType.CAINIAO_APP.title)
        assertEquals("菜鸟身份码", IdentityCodeType.CAINIAO.title)
        assertEquals("淘宝身份码", IdentityCodeType.TAOBAO.title)
        assertEquals("拼多多取件码", IdentityCodeType.PINDUODUO.title)
        assertEquals("京东身份码", IdentityCodeType.JD.title)
        assertEquals("抖音订单", IdentityCodeType.DOUYIN.title)
        assertEquals("com.cainiao.wireless", TaobaoDeepLinkLauncher.CAINIAO_APP_PACKAGE)
    }

    @Test
    fun `exposes exact JD and Douyin deeplinks and packages`() {
        assertEquals("com.jingdong.app.mall", TaobaoDeepLinkLauncher.JD_PACKAGE)
        assertEquals(
            "openapp.jdmobile://virtual?params=%7B%22category%22%3A%22jump%22%2C%22des%22%3A%22m%22%2C%22url%22%3A%22https%3A%2F%2Fconvenient-h5.jd.com%2FidentityCode%3Fchannel%3Dxueshengjirukou%22%7D",
            TaobaoDeepLinkLauncher.JD_IDENTITY_DEEPLINK
        )
        assertTrue(TaobaoDeepLinkLauncher.JD_IDENTITY_DEEPLINK.startsWith("openapp.jdmobile://virtual?"))
        assertEquals("com.ss.android.ugc.aweme", TaobaoDeepLinkLauncher.DOUYIN_PACKAGE)
        assertEquals("snssdk1128://ecom_order_list", TaobaoDeepLinkLauncher.DOUYIN_ORDER_DEEPLINK)
    }

    @Test
    fun `adapts desktop widget shortcut icon sizes and spacing by enabled count`() {
        assertEquals(Triple(36f, 12f, 8f), PickupWidgetProvider.resolveWidgetShortcutLayout(1))
        assertEquals(Triple(36f, 12f, 8f), PickupWidgetProvider.resolveWidgetShortcutLayout(2))
        assertEquals(Triple(36f, 12f, 8f), PickupWidgetProvider.resolveWidgetShortcutLayout(3))
        assertEquals(Triple(32f, 9f, 8f), PickupWidgetProvider.resolveWidgetShortcutLayout(4))
        assertEquals(Triple(28f, 6f, 6f), PickupWidgetProvider.resolveWidgetShortcutLayout(5))
        assertEquals(Triple(25f, 4f, 6f), PickupWidgetProvider.resolveWidgetShortcutLayout(6))
    }

    @Test
    fun `includes clear-top flag on deeplink intents so warm background apps route to target screen`() {
        val flags = TaobaoDeepLinkLauncher.DEEPLINK_INTENT_FLAGS
        assertTrue(flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
        assertTrue(flags and Intent.FLAG_ACTIVITY_CLEAR_TOP != 0)
        assertEquals(0, flags and Intent.FLAG_ACTIVITY_SINGLE_TOP)
        assertEquals(0, flags and Intent.FLAG_ACTIVITY_CLEAR_TASK)
    }

    @Test
    fun `parses and normalizes home section layout ordering`() {
        val defaultOrder = com.example.pickupcode.data.local.HomeSectionType.DEFAULT_ORDER
        assertEquals(
            listOf(
                com.example.pickupcode.data.local.HomeSectionType.IDENTITY_CODES,
                com.example.pickupcode.data.local.HomeSectionType.PICKUP_LIST,
                com.example.pickupcode.data.local.HomeSectionType.HISTORY_PACKAGES
            ),
            defaultOrder
        )
        assertEquals(
            listOf(
                com.example.pickupcode.data.local.HomeSectionType.HISTORY_PACKAGES,
                com.example.pickupcode.data.local.HomeSectionType.PICKUP_LIST,
                com.example.pickupcode.data.local.HomeSectionType.IDENTITY_CODES
            ),
            com.example.pickupcode.data.local.HomeSectionType.parseOrder("history_packages,pickup_list,identity_codes")
        )
        // 残缺或重复键自动补齐且去重
        assertEquals(
            listOf(
                com.example.pickupcode.data.local.HomeSectionType.PICKUP_LIST,
                com.example.pickupcode.data.local.HomeSectionType.IDENTITY_CODES,
                com.example.pickupcode.data.local.HomeSectionType.HISTORY_PACKAGES
            ),
            com.example.pickupcode.data.local.HomeSectionType.parseOrder("pickup_list,pickup_list,unknown")
        )
    }

    @Test
    fun `merges same-station widget rows and closes truncated groups cleanly`() {
        fun item(id: Long, station: Int, code: String) = PickupItemEntity(
            id = id,
            code = code,
            stationNumber = station,
            rawMessage = "test-$code"
        )

        val groups = listOf(
            "① 1号快递房" to listOf(item(1L, 1, "1-1-1001")),
            "② 2号快递房" to listOf(item(2L, 2, "2-1-1001"), item(3L, 2, "2-1-1002")),
            "③ 3号快递房" to listOf(item(4L, 3, "3-1-1001"), item(5L, 3, "3-1-1002"), item(6L, 3, "3-1-1003"))
        )

        val fullRows = buildGroupedWidgetRows(groups, maxRows = 100)
        assertEquals(6, fullRows.size)
        assertEquals(
            listOf(
                WidgetRowPosition.SINGLE,
                WidgetRowPosition.GROUP_TOP,
                WidgetRowPosition.GROUP_BOTTOM,
                WidgetRowPosition.GROUP_TOP,
                WidgetRowPosition.GROUP_MIDDLE,
                WidgetRowPosition.GROUP_BOTTOM
            ),
            fullRows.map { it.position }
        )
        assertEquals(listOf(1, 2, 2, 3, 3, 3), fullRows.map { it.groupCount })
        // 同一条记录在分组位置变化时（如 GROUP_TOP -> SINGLE）拥有不同 collectionId，避免桌面视图复用错乱
        val singleAgain = buildGroupedWidgetRows(
            listOf("② 2号快递房" to listOf(item(2L, 2, "2-1-1001")))
        ).single()
        assertNotEquals(fullRows[1].stableCollectionId, singleAgain.stableCollectionId)

        // 命中 maxRows=4 截断时，3号快递房仅能放 1 条，应自动收敛为 SINGLE 封口
        val truncated4 = buildGroupedWidgetRows(groups, maxRows = 4)
        assertEquals(4, truncated4.size)
        assertEquals(WidgetRowPosition.SINGLE, truncated4[3].position)
        assertEquals(3, truncated4[3].groupCount)

        // 命中 maxRows=5 截断时，3号快递房能放 2 条，应自动收敛为 GROUP_TOP + GROUP_BOTTOM 封口
        val truncated5 = buildGroupedWidgetRows(groups, maxRows = 5)
        assertEquals(5, truncated5.size)
        assertEquals(WidgetRowPosition.GROUP_TOP, truncated5[3].position)
        assertEquals(WidgetRowPosition.GROUP_BOTTOM, truncated5[4].position)
    }

    @Test
    fun `validates v3 floating liquid glass dock tabs and elastic lens physics`() {
        assertEquals(listOf(AppTab.HOME, AppTab.SETTINGS), AppTab.entries)

        // 静止在两端时无拉伸形变
        val (restSx, restSy) = computeLensJellyScale(fraction = 0f, pressLift = 0f)
        assertEquals(1f, restSx, 0.0001f)
        assertEquals(1f, restSy, 0.0001f)

        // 滑动中点横向拉伸、纵向微压（液态果冻物理）
        val (midSx, midSy) = computeLensJellyScale(fraction = 0.5f, pressLift = 0f)
        assertTrue(midSx > 1.05f)
        assertTrue(midSy < 0.98f)

        // 按压抬升微幅膨胀
        val (liftSx, liftSy) = computeLensJellyScale(fraction = 1f, pressLift = 1f)
        assertTrue(liftSx > 1.02f)
        assertTrue(liftSy > 1.02f)

        // 越界拖拽橡皮筋阻尼单调收敛且不越过上限
        val limit = 18f
        val small = rubberBandDragOffset(10f, limit)
        val huge = rubberBandDragOffset(500f, limit)
        assertTrue(small > 0f && small < huge && huge < limit)
        assertEquals(-small, rubberBandDragOffset(-10f, limit), 0.0001f)
        assertEquals(0f, rubberBandDragOffset(0f, limit), 0.0001f)
    }
}
