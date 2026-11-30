package com.example.pickupcode

import android.content.Intent
import com.example.pickupcode.ui.components.IdentityCodeType
import com.example.pickupcode.ui.components.TaobaoDeepLinkLauncher
import com.example.pickupcode.widget.PickupWidgetProvider
import org.junit.Assert.assertEquals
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
}
