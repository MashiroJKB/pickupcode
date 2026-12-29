package io.github.mashirojkb.pickupcode.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.mashirojkb.pickupcode.PickupApplication
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 可选的纯本地通知监听服务：
 * - 严格按内置白名单包名过滤（仅处理拼多多、菜鸟、淘宝、京东、抖音、顺丰、丰巢及主流快递 App 通知）；
 * - 复用现有 PickupMessageParser 识别规则与屏蔽词，零额外规则配置；
 * - 复用 PickupRepository 跨来源去重合并逻辑，与短信取件码自动合并、已取件绝不复活；
 * - 严格零联网权限，不留存任何未命中取件码的无关通知文本。
 */
class PickupNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> }
    )

    override fun onListenerConnected() {
        super.onListenerConnected()
        serviceScope.launch {
            val active = runCatching { activeNotifications }.getOrNull() ?: return@launch
            processNotificationsBatch(active.toList())
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (!shouldInspectStatusBarNotification(sbn, packageName)) return

        val pkg = sbn.packageName.orEmpty()
        if (pkg !in ALLOWED_PACKAGES && pkg !in SMS_APP_PACKAGES) return

        val extracted = extractNotificationText(sbn.notification)
        if (extracted.isBlank() || !shouldProcessNotificationText(pkg, extracted)) return

        val postTime = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()

        serviceScope.launch {
            ingestNotificationIfAllowed(
                senderPackage = pkg,
                extractedText = extracted,
                postTime = postTime
            )
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private suspend fun processNotificationsBatch(notifications: List<StatusBarNotification>) {
        val app = application as? PickupApplication ?: return
        val settings = runCatching { app.repository.settingsFlow.first() }.getOrNull() ?: return

        var totalAffected = 0
        for (sbn in notifications) {
            if (!shouldInspectStatusBarNotification(sbn, packageName)) continue
            val pkg = sbn.packageName.orEmpty()
            if (!isPackageAllowed(pkg, settings.includeSmsAppNotifications)) continue

            val extracted = extractNotificationText(sbn.notification)
            if (extracted.isBlank() || !shouldProcessNotificationText(pkg, extracted)) continue

            val postTime = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
            totalAffected += app.repository.ingestRawMessage(
                rawText = extracted,
                source = PickupItemEntity.SOURCE_NOTIFICATION,
                senderOrPackage = pkg,
                messageTimestamp = postTime,
                preloadedStationRules = settings.stationRules,
                preloadedExcludedTokens = settings.excludedCodeTokens
            )
        }
        if (totalAffected > 0) {
            PickupWidgetProvider.notifyWidgetDataChangedSuspend(applicationContext)
            PickupLiveUpdateManager.syncLiveUpdateSync(applicationContext, newParcelArrived = true)
            StationClosingReminderManager.syncClosingReminderSync(applicationContext)
        }
    }

    private suspend fun ingestNotificationIfAllowed(
        senderPackage: String,
        extractedText: String,
        postTime: Long
    ) {
        val app = application as? PickupApplication ?: return
        val settings = runCatching { app.repository.settingsFlow.first() }.getOrNull() ?: return
        if (!isPackageAllowed(senderPackage, settings.includeSmsAppNotifications)) return
        if (!shouldProcessNotificationText(senderPackage, extractedText)) return

        val affected = app.repository.ingestRawMessage(
            rawText = extractedText,
            source = PickupItemEntity.SOURCE_NOTIFICATION,
            senderOrPackage = senderPackage,
            messageTimestamp = postTime,
            preloadedStationRules = settings.stationRules,
            preloadedExcludedTokens = settings.excludedCodeTokens,
            preloadedSettings = settings
        )
        if (affected > 0) {
            PickupWidgetProvider.notifyWidgetDataChangedSuspend(applicationContext)
            PickupLiveUpdateManager.syncLiveUpdateSync(applicationContext, newParcelArrived = true)
            StationClosingReminderManager.syncClosingReminderSync(applicationContext)
        }
    }

    companion object {
        internal const val PACKAGE_WECHAT = "com.tencent.mm"

        internal val ALLOWED_PACKAGES: Set<String> = setOf(
            "com.xunmeng.pinduoduo",            // 拼多多
            "com.cainiao.wireless",             // 菜鸟
            "com.taobao.taobao",                // 淘宝
            "com.tmall.wireless",               // 天猫
            "com.alibaba.wireless",             // 阿里巴巴 (1688)
            "com.taobao.idlefish",              // 闲鱼
            "com.taobao.litetao",               // 淘特
            "com.jingdong.app.mall",            // 京东
            "com.jd.jxj",                       // 京喜
            "com.ss.android.ugc.aweme",         // 抖音
            "com.ss.android.ugc.aweme.lite",    // 抖音极速版
            "com.xingin.xhs",                   // 小红书
            "com.shizhuang.duapp",              // 得物
            "com.achievo.vipshop",              // 唯品会
            "com.xiaomi.youpin",                // 小米有品
            "com.suning.mobile.ebuy",           // 苏宁易购
            "tv.danmaku.bili",                  // 哔哩哔哩
            "com.smile.gifmaker",               // 快手
            "com.kuaishou.nebula",              // 快手极速版
            "com.sankuai.meituan",              // 美团
            "com.sankuai.meituan.takeoutnew",   // 美团外卖/团购
            "com.meituan.retail.v.android",     // 美团优选
            "me.ele",                           // 淘宝闪购（饿了么）
            "com.eg.android.AlipayGphone",      // 支付宝（菜鸟小程序通知）
            PACKAGE_WECHAT,                     // 微信（严格限定服务通知与快递代取消息）
            "com.sf.activity",                  // 顺丰速运
            "com.fcbox.hivebox",                // 丰巢
            "com.jd.jdlogistic",                // 京东快递
            "com.deppon.dpapp",                 // 德邦快递
            "com.Kingdee.Express",              // 快递100
            "com.zto.ztoexpressclient",         // 中通快递
            "com.yto.express",                  // 圆通速递
            "com.sto.express",                  // 申通快递
            "com.yunda.client",                 // 韵达快递
            "com.jtexpress.cn",                 // 极兔速递
            "com.chinapost.ems",                // 中国邮政 EMS
            "com.zto.tuxi",                     // 兔喜生活
            "com.tuxi.client"                   // 兔喜快递超市
        )

        /**
         * 可选纳入监听的系统短信 App 包名集合（用于 5G 消息 / 服务信息补盲）
         */
        internal val SMS_APP_PACKAGES: Set<String> = setOf(
            "com.android.mms",
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging",
            "com.miui.mms",
            "com.huawei.message",
            "com.hihonor.mms",
            "com.vivo.message",
            "com.coloros.mms",
            "com.oneplus.mms",
            "com.meizu.mms"
        )

        private val WECHAT_PICKUP_CONTEXT_KEYWORDS = listOf(
            "服务通知", "取件码", "提货码", "取货码", "自提码", "开柜码", "开箱码",
            "快递", "驿站", "丰巢", "菜鸟", "代取", "已到站", "已入库", "已放至", "美团优选"
        )

        internal fun isPackageAllowed(pkg: String, includeSmsAppNotifications: Boolean): Boolean {
            if (pkg in ALLOWED_PACKAGES) return true
            return includeSmsAppNotifications && pkg in SMS_APP_PACKAGES
        }

        internal fun shouldProcessNotificationText(pkg: String, extractedText: String): Boolean {
            if (extractedText.isBlank()) return false
            // 已取通知可能不带数字（如「您的包裹已取走」），放行给仓库的可选自动核销开关处理
            val hasDigit = extractedText.any { it.isDigit() }
            val hasDoneHint = extractedText.contains("已取") || extractedText.contains("已签收") || extractedText.contains("取件成功")
            if (!hasDigit && !hasDoneHint) return false
            if (pkg == PACKAGE_WECHAT) {
                return WECHAT_PICKUP_CONTEXT_KEYWORDS.any { extractedText.contains(it, ignoreCase = true) }
            }
            return true
        }

        private fun shouldInspectStatusBarNotification(
            sbn: StatusBarNotification,
            selfPackageName: String
        ): Boolean {
            val pkg = sbn.packageName
            if (pkg.isNullOrBlank() || pkg == selfPackageName) return false
            if (sbn.isOngoing) return false
            val flags = sbn.notification?.flags ?: 0
            if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return false
            return true
        }

        internal fun combineNotificationTextParts(
            title: String?,
            text: String?,
            bigText: String?,
            subText: String?,
            textLines: List<String> = emptyList(),
            tickerText: String? = null
        ): String {
            val parts = linkedSetOf<String>()

            fun addPart(raw: String?) {
                val cleaned = raw?.trim().orEmpty()
                if (cleaned.isNotEmpty()) {
                    parts.add(cleaned)
                }
            }

            addPart(title)
            val cleanBig = bigText?.trim().orEmpty()
            val cleanText = text?.trim().orEmpty()
            if (cleanBig.isNotEmpty()) {
                addPart(cleanBig)
                if (cleanText.isNotEmpty() && !cleanBig.contains(cleanText)) {
                    addPart(cleanText)
                }
            } else {
                addPart(cleanText)
            }
            addPart(subText)
            textLines.forEach { addPart(it) }
            if (parts.isEmpty()) {
                addPart(tickerText)
            }
            return parts.joinToString("\n")
        }

        private fun extractNotificationText(notification: Notification?): String {
            if (notification == null) return ""
            val extras = notification.extras ?: return notification.tickerText?.toString().orEmpty().trim()
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
            val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()
            val lines = extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.mapNotNull { it?.toString() }
                .orEmpty()
            return combineNotificationTextParts(
                title = title,
                text = text,
                bigText = bigText,
                subText = subText,
                textLines = lines,
                tickerText = notification.tickerText?.toString()
            )
        }

        fun isNotificationAccessEnabled(context: Context): Boolean {
            val enabledListeners = runCatching {
                Settings.Secure.getString(
                    context.contentResolver,
                    "enabled_notification_listeners"
                )
            }.getOrNull().orEmpty()
            if (enabledListeners.isBlank()) return false
            val targetPackage = context.packageName
            return enabledListeners.split(":").any { flatComponent ->
                val component = ComponentName.unflattenFromString(flatComponent.trim())
                component?.packageName == targetPackage
            }
        }

        fun openNotificationAccessSettings(context: Context): Boolean {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val detailIntent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).apply {
                    putExtra(
                        Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                        ComponentName(context, PickupNotificationListenerService::class.java).flattenToString()
                    )
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (runCatching { context.startActivity(detailIntent) }.isSuccess) {
                    return true
                }
            }
            val listIntent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return runCatching { context.startActivity(listIntent) }.isSuccess
        }
    }
}
