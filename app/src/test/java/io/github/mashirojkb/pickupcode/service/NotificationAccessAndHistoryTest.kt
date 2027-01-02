package io.github.mashirojkb.pickupcode.service

import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.NotificationHistoryRecord
import io.github.mashirojkb.pickupcode.data.local.NotificationHistoryStore
import io.github.mashirojkb.pickupcode.util.AppLanguage
import io.github.mashirojkb.pickupcode.util.AppLocalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationAccessAndHistoryTest {

    @Test
    fun defaultAllAppsModeAllowsThirdPartyAppsButRespectsBlacklistAndSmsSwitch() {
        val defaultSettings = AppSettings()
        assertTrue(defaultSettings.notificationListenAllApps)

        // 默认允许任意第三方应用（含小众/校园应用），排除自身包名
        assertTrue(
            PickupNotificationListenerService.isPackageAllowedForSettings(
                pkg = "com.example.campus.express",
                settings = defaultSettings,
                selfPackageName = "io.github.mashirojkb.pickupcode"
            )
        )
        assertFalse(
            PickupNotificationListenerService.isPackageAllowedForSettings(
                pkg = "io.github.mashirojkb.pickupcode",
                settings = defaultSettings,
                selfPackageName = "io.github.mashirojkb.pickupcode"
            )
        )

        // 6.5 系统短信应用（含 5G 消息）已统一纳入监听应用，默认允许，可通过排除列表关闭
        assertTrue(
            PickupNotificationListenerService.isPackageAllowedForSettings(
                pkg = "com.android.mms",
                settings = defaultSettings
            )
        )
        assertFalse(
            PickupNotificationListenerService.isPackageAllowedForSettings(
                pkg = "com.android.mms",
                settings = defaultSettings.copy(excludedNotificationPackages = setOf("com.android.mms"))
            )
        )

        // 排除列表生效
        val excluded = defaultSettings.copy(excludedNotificationPackages = setOf("com.example.noisy"))
        assertFalse(PickupNotificationListenerService.isPackageAllowedForSettings("com.example.noisy", excluded))
        assertTrue(PickupNotificationListenerService.isPackageAllowedForSettings("com.example.other", excluded))

        // 切换为仅常见快递电商白名单模式
        val commonOnly = defaultSettings.copy(
            notificationListenAllApps = false,
            includedNotificationPackages = PickupNotificationListenerService.ALLOWED_PACKAGES
        )
        assertTrue(PickupNotificationListenerService.isPackageAllowedForSettings("com.cainiao.wireless", commonOnly))
        assertFalse(PickupNotificationListenerService.isPackageAllowedForSettings("com.example.campus.express", commonOnly))
    }

    @Test
    fun genericAppNotificationsRequireParcelContextToPreventNoise() {
        // 通用第三方 App：无关闲聊/含数字账单拦截，含取件语境放行
        assertFalse(
            PickupNotificationListenerService.shouldProcessNotificationText(
                pkg = "com.example.chat",
                extractedText = "明天上午10点在302会议室开会"
            )
        )
        assertTrue(
            PickupNotificationListenerService.shouldProcessNotificationText(
                pkg = "com.example.campus.express",
                extractedText = "您的包裹已到东门驿站，取件码 18-3-2045"
            )
        )
    }

    @Test
    fun notificationHistoryStoreFiltersPrivacyDedupsAndPrunes() {
        // 登录验证码严禁缓存
        assertFalse(
            NotificationHistoryStore.shouldCacheNotification(
                packageName = "com.example.bank",
                text = "您的登录验证码为 482910，请勿泄露",
                isCommonExpressPackage = false
            )
        )
        // 疑似快递通知允许缓存
        assertTrue(
            NotificationHistoryStore.shouldCacheNotification(
                packageName = "com.example.campus.express",
                text = "驿站提醒：包裹已入库，取件码 12-4-3501",
                isCommonExpressPackage = false
            )
        )

        val now = 1_760_000_000_000L
        val oldExpired = NotificationHistoryRecord(
            id = "expired",
            packageName = "com.cainiao.wireless",
            appLabel = "菜鸟",
            text = "取件码 1-2-3001",
            postTime = now - NotificationHistoryStore.RETENTION_MILLIS - 1000L
        )
        val first = NotificationHistoryRecord(
            id = "r1",
            packageName = "com.cainiao.wireless",
            appLabel = "菜鸟",
            text = "取件码 12-4-3501 已到站",
            postTime = now - 60_000L,
            extractedCodes = emptyList()
        )
        val duplicateWithCode = first.copy(
            id = "r2",
            postTime = now,
            extractedCodes = listOf("12-4-3501")
        )

        val afterUpsert = NotificationHistoryStore.upsertRecord(
            existing = listOf(oldExpired, first),
            incoming = duplicateWithCode,
            nowMillis = now
        )
        assertEquals(1, afterUpsert.size)
        assertEquals(listOf("12-4-3501"), afterUpsert.first().extractedCodes)

        // JSON 序列化往返无损
        val roundTrip = NotificationHistoryStore.parseFromJson(
            NotificationHistoryStore.serializeToJson(afterUpsert)
        )
        assertEquals(afterUpsert, roundTrip)
    }

    @Test
    fun newPermissionAndHistoryLabelsLocalizeAcrossLanguages() {
        assertEquals("SMS Recognition", AppLocalizer.translate("短信识别", AppLanguage.EN))
        assertEquals("Notification Recognition", AppLocalizer.translate("通知识别", AppLanguage.EN))
        assertEquals("Monitored Apps", AppLocalizer.translate("监听应用管理", AppLanguage.EN))
        assertEquals("Notification History", AppLocalizer.translate("历史通知记录", AppLanguage.EN))
        assertEquals("2 excluded", AppLocalizer.translate("已排除 2 个", AppLanguage.EN))
        assertEquals("簡訊辨識", AppLocalizer.translate("短信识别", AppLanguage.ZH_TW))
        assertEquals("監聽應用程式管理", AppLocalizer.translate("监听应用管理", AppLanguage.ZH_TW))
        assertEquals("歷史通知紀錄", AppLocalizer.translate("历史通知记录", AppLanguage.ZH_TW))
    }
}
