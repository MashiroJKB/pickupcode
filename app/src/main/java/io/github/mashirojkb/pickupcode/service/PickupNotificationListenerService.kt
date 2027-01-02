package io.github.mashirojkb.pickupcode.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import io.github.mashirojkb.pickupcode.PickupApplication
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.NotificationHistoryStore
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser
import io.github.mashirojkb.pickupcode.data.parser.PickupRulesRegistry
import io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.lang.ref.WeakReference

/**
 * 扫描当前通知栏现存通知的返回摘要
 */
data class ActiveNotificationScanResult(
    val serviceConnected: Boolean,
    val scannedCount: Int,
    val addedOrUpdatedCount: Int
)

/**
 * 可选的纯本地通知监听服务：
 * - 默认监听所有第三方应用通知（系统短信通知由「短信识别 → 读取短信通知」独立开关控制），
 *   并支持在「监听应用管理」中按应用开关排除或切换为仅监听常见快递电商；
 * - 复用现有 PickupMessageParser 三级识别规则与负向硬拦截，绝不误收无关聊天与验证码；
 * - 仅将疑似快递/含数字通知纯离线缓存至 NotificationHistoryStore，支持随时查看与一键重扫；
 * - 严格零联网权限。
 */
class PickupNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> }
    )

    override fun onListenerConnected() {
        super.onListenerConnected()
        activeInstanceRef = WeakReference(this)
        serviceScope.launch {
            val active = runCatching { activeNotifications }.getOrNull() ?: return@launch
            processNotificationsBatch(active.toList())
        }
    }

    override fun onListenerDisconnected() {
        if (activeInstanceRef?.get() === this) {
            activeInstanceRef = null
        }
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        if (!shouldInspectStatusBarNotification(sbn, packageName)) return

        val pkg = sbn.packageName.orEmpty()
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
        if (activeInstanceRef?.get() === this) {
            activeInstanceRef = null
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    internal suspend fun processNotificationsBatch(
        notifications: List<StatusBarNotification>
    ): ActiveNotificationScanResult {
        val app = application as? PickupApplication
            ?: return ActiveNotificationScanResult(serviceConnected = true, scannedCount = 0, addedOrUpdatedCount = 0)
        val settings = runCatching { app.repository.settingsFlow.first() }.getOrNull()
            ?: return ActiveNotificationScanResult(serviceConnected = true, scannedCount = 0, addedOrUpdatedCount = 0)

        var scannedCount = 0
        var totalAddedOrUpdated = 0
        val candidates = notifications.mapNotNull { sbn ->
            if (!shouldInspectStatusBarNotification(sbn, packageName)) return@mapNotNull null
            val pkg = sbn.packageName.orEmpty()
            if (!isPackageAllowedForSettings(pkg, settings, packageName)) return@mapNotNull null
            val extracted = extractNotificationText(sbn.notification)
            if (extracted.isBlank() || !shouldProcessNotificationText(pkg, extracted, applicationContext)) return@mapNotNull null
            val postTime = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()
            Triple(pkg, extracted, postTime)
        }.sortedBy { it.third }

        for ((pkg, extracted, postTime) in candidates) {
            scannedCount++
            val parsedResults = PickupMessageParser.parse(
                rawText = extracted,
                stationRules = settings.stationRules,
                excludedCodeTokens = settings.excludedCodeTokens
            )

            val report = app.repository.ingestRawMessageReport(
                rawText = extracted,
                source = PickupItemEntity.SOURCE_NOTIFICATION,
                senderOrPackage = pkg,
                messageTimestamp = postTime,
                preloadedStationRules = settings.stationRules,
                preloadedExcludedTokens = settings.excludedCodeTokens,
                preloadedSettings = settings,
                preParsedResults = parsedResults
            )
            recordIfLikelyParcel(
                context = applicationContext,
                pkg = pkg,
                extractedText = extracted,
                postTime = postTime,
                extractedCodes = report.effectiveCodes
            )
            totalAddedOrUpdated += report.addedOrUpdatedCount
        }
        if (totalAddedOrUpdated > 0) {
            PickupWidgetProvider.notifyWidgetDataChangedSuspend(applicationContext)
            PickupLiveUpdateManager.syncLiveUpdateSync(applicationContext, newParcelArrived = true)
            StationClosingReminderManager.syncClosingReminderSync(applicationContext)
        }
        return ActiveNotificationScanResult(
            serviceConnected = true,
            scannedCount = scannedCount,
            addedOrUpdatedCount = totalAddedOrUpdated
        )
    }

    private suspend fun ingestNotificationIfAllowed(
        senderPackage: String,
        extractedText: String,
        postTime: Long
    ) {
        val app = application as? PickupApplication ?: return
        val settings = runCatching { app.repository.settingsFlow.first() }.getOrNull() ?: return
        if (!isPackageAllowedForSettings(senderPackage, settings, packageName)) return
        if (!shouldProcessNotificationText(senderPackage, extractedText, applicationContext)) return

        val parsedResults = PickupMessageParser.parse(
            rawText = extractedText,
            stationRules = settings.stationRules,
            excludedCodeTokens = settings.excludedCodeTokens
        )

        val report = app.repository.ingestRawMessageReport(
            rawText = extractedText,
            source = PickupItemEntity.SOURCE_NOTIFICATION,
            senderOrPackage = senderPackage,
            messageTimestamp = postTime,
            preloadedStationRules = settings.stationRules,
            preloadedExcludedTokens = settings.excludedCodeTokens,
            preloadedSettings = settings,
            preParsedResults = parsedResults
        )
        recordIfLikelyParcel(
            context = applicationContext,
            pkg = senderPackage,
            extractedText = extractedText,
            postTime = postTime,
            extractedCodes = report.effectiveCodes
        )
        if (report.addedOrUpdatedCount > 0) {
            PickupWidgetProvider.notifyWidgetDataChangedSuspend(applicationContext)
            PickupLiveUpdateManager.syncLiveUpdateSync(
                applicationContext,
                newParcelArrived = true
            )
            StationClosingReminderManager.syncClosingReminderSync(applicationContext)
        }
    }

    companion object {
        internal const val PACKAGE_WECHAT = "com.tencent.mm"

        @Volatile
        private var activeInstanceRef: WeakReference<PickupNotificationListenerService>? = null

        /**
         * 系统短信 App 包名集合（已统一纳入「监听应用」常见置顶分组，补全 5G 消息 / 服务信息）
         */
        internal val SMS_APP_PACKAGES: Set<String> = setOf(
            "com.android.mms",
            "com.google.android.apps.messaging",
            "com.samsung.android.messaging",
            "com.miui.mms",
            "com.huawei.message",
            "com.huawei.mms",
            "com.hihonor.mms",
            "com.vivo.message",
            "com.vivo.mms",
            "com.coloros.mms",
            "com.oplus.mms",
            "com.oneplus.mms",
            "com.meizu.mms",
            "com.zte.mms",
            "com.nubia.mms"
        )

        /**
         * 常见快递、电商、即时零售与系统短信 App 包名集合（用于快捷切换「仅常见」与列表置顶分组）
         */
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
            "com.ss.android.ugc.livelite",      // 抖音商城
            "com.xingin.xhs",                   // 小红书
            "com.shizhuang.duapp",              // 得物
            "com.achievo.vipshop",              // 唯品会
            "com.xiaomi.youpin",                // 小米有品
            "com.xiaomi.shop",                  // 小米商城
            "com.vmall.client",                 // 华为商城
            "com.hihonor.vmall",                // 荣耀商城
            "com.suning.mobile.ebuy",           // 苏宁易购
            "tv.danmaku.bili",                  // 哔哩哔哩
            "com.smile.gifmaker",               // 快手
            "com.kuaishou.nebula",              // 快手极速版
            "com.sankuai.meituan",              // 美团
            "com.sankuai.meituan.takeoutnew",   // 美团外卖/团购
            "com.meituan.retail.v.android",     // 美团优选
            "me.ele",                           // 淘宝闪购（饿了么）
            "com.wudaokou.hippo",               // 盒马
            "cn.samsclub.app",                  // 山姆会员商店
            "com.yaya.zone",                    // 叮咚买菜
            "com.pupumall.customer",            // 朴朴超市
            "com.wuba.zhuanzhuan",              // 转转
            "com.dangdang.buy2",                // 当当
            "com.netease.yanxuan",              // 网易严选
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
        ) + SMS_APP_PACKAGES

        fun resolveCommonPackages(context: Context?): Set<String> {
            val defaultSmsPkg = context?.let { ctx ->
                runCatching { Telephony.Sms.getDefaultSmsPackage(ctx) }.getOrNull()?.trim()
            }.orEmpty()
            return if (defaultSmsPkg.isNotEmpty() && defaultSmsPkg !in ALLOWED_PACKAGES) {
                ALLOWED_PACKAGES + defaultSmsPkg
            } else {
                ALLOWED_PACKAGES
            }
        }

        private val WECHAT_PICKUP_CONTEXT_KEYWORDS = listOf(
            "服务通知", "取件码", "提货码", "取货码", "自提码", "开柜码", "开箱码",
            "快递", "驿站", "丰巢", "菜鸟", "代取", "已到站", "已入库", "已放至", "美团优选"
        )

        internal fun isPackageAllowed(
            pkg: String,
            listenAllApps: Boolean = true,
            excludedPackages: Set<String> = emptySet(),
            includedPackages: Set<String> = ALLOWED_PACKAGES,
            selfPackageName: String = ""
        ): Boolean {
            val cleaned = pkg.trim()
            if (cleaned.isEmpty()) return false
            if (selfPackageName.isNotEmpty() && cleaned == selfPackageName) return false
            return if (listenAllApps) {
                cleaned !in excludedPackages
            } else {
                cleaned in includedPackages
            }
        }

        internal fun isPackageAllowedForSettings(
            pkg: String,
            settings: AppSettings,
            selfPackageName: String = ""
        ): Boolean = isPackageAllowed(
            pkg = pkg,
            listenAllApps = settings.notificationListenAllApps,
            excludedPackages = settings.excludedNotificationPackages,
            includedPackages = settings.includedNotificationPackages,
            selfPackageName = selfPackageName
        )

        private val GENERIC_APP_PARCEL_CONTEXT_KEYWORDS: List<String> = (
            PickupRulesRegistry.STRONG_PICKUP_KEYWORDS +
                PickupRulesRegistry.WEAK_PARCEL_CONTEXT_KEYWORDS.filterNot { it == "尾号" || it == "手机尾号" }
            ).distinct()

        internal fun shouldProcessNotificationText(
            pkg: String,
            extractedText: String,
            context: Context? = null
        ): Boolean {
            if (extractedText.isBlank()) return false
            // 优先硬拦截登录/支付验证码、金融账单与社交私信计数，绝不放行给后续缓存或解析
            if (NotificationHistoryStore.isSensitiveNonParcelNotification(extractedText)) return false
            if (extractedText.none { it.isDigit() }) return false
            if (pkg == PACKAGE_WECHAT) {
                return WECHAT_PICKUP_CONTEXT_KEYWORDS.any { extractedText.contains(it, ignoreCase = true) }
            }
            val commonPackages = resolveCommonPackages(context)
            // 常见快递/电商与系统短信 App 放行非敏感含数字文本给解析器；其余通用 App 要求含明确快递/取件语境关键词
            if (pkg in commonPackages) {
                return true
            }
            return GENERIC_APP_PARCEL_CONTEXT_KEYWORDS.any { extractedText.contains(it, ignoreCase = true) }
        }

        suspend fun rescanActiveNotifications(context: Context): ActiveNotificationScanResult =
            withContext(Dispatchers.IO) {
                val service = activeInstanceRef?.get()
                if (service == null) {
                    if (isNotificationAccessEnabled(context)) {
                        runCatching {
                            requestRebind(ComponentName(context.applicationContext, PickupNotificationListenerService::class.java))
                        }
                    }
                    return@withContext ActiveNotificationScanResult(
                        serviceConnected = false,
                        scannedCount = 0,
                        addedOrUpdatedCount = 0
                    )
                }
                val active = runCatching { service.activeNotifications?.toList().orEmpty() }.getOrDefault(emptyList())
                service.processNotificationsBatch(active)
            }

        private fun recordIfLikelyParcel(
            context: Context,
            pkg: String,
            extractedText: String,
            postTime: Long,
            extractedCodes: List<String>
        ) {
            val isCommonExpress = (pkg in ALLOWED_PACKAGES && pkg != PACKAGE_WECHAT) || pkg in SMS_APP_PACKAGES
            if (!NotificationHistoryStore.shouldCacheNotification(
                    packageName = pkg,
                    text = extractedText,
                    isCommonExpressPackage = isCommonExpress,
                    extractedCodes = extractedCodes
                )
            ) {
                return
            }
            val appLabel = resolveAppDisplayLabel(context, pkg)
            NotificationHistoryStore.record(
                context = context,
                packageName = pkg,
                appLabel = appLabel,
                text = extractedText,
                postTime = postTime,
                extractedCodes = extractedCodes
            )
        }

        private fun resolveAppDisplayLabel(context: Context, pkg: String): String {
            return runCatching {
                val pm = context.packageManager
                val appInfo = pm.getApplicationInfo(pkg, 0)
                pm.getApplicationLabel(appInfo)?.toString()?.trim().orEmpty()
            }.getOrDefault("").ifBlank { pkg }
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
