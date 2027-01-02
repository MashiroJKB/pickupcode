package io.github.mashirojkb.pickupcode.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityManager
import android.app.AlarmManager
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import androidx.core.content.ContextCompat
import io.github.mashirojkb.pickupcode.MainActivity
import io.github.mashirojkb.pickupcode.PickupApplication
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.LiveUpdateMode
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.util.AppIconManager
import io.github.mashirojkb.pickupcode.util.AppLocalizer
import io.github.mashirojkb.pickupcode.util.OverdueAlertHelper
import io.github.mashirojkb.pickupcode.util.RestrictedSettingsHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale

data class LiveUpdateSummary(
    val totalCount: Int,
    val distinctStationCount: Int,
    val chipText: String,
    val title: String,
    val body: String
)

data class LiveUpdateRomStatus(
    val romName: String,
    val isNativeIslandSupported: Boolean,
    val useIslandTerminology: Boolean,
    val badgeText: String,
    val footerMessage: String,
    val showSystemPromoSettingsButton: Boolean
)

/**
 * Android 16 (API 36) 标准 Live Updates（实况通知 / 上岛）与低版本置顶常驻通知管理器：
 * - 严格纯本地事件驱动，零联网、零后台常驻进程；
 * - Android 16+ 通过 POST_PROMOTED_NOTIFICATIONS + setShortCriticalText + EXTRA_REQUEST_PROMOTED_ONGOING 触发原生上岛；
 * - Android 10–15 或未对第三方开放标准 Live Updates 的定制 ROM 自动降级为静音置顶常驻通知；
 * - 胶囊统一展示「N件待取」，展开卡片极简汇总「X个快递房 · Y个待取」（单快递房或全在同一快递房时仅展示「Y个待取」），点击进 App，不置核销按钮防误触。
 */
object PickupLiveUpdateManager {

    const val CHANNEL_ID = "pickup_live_update_v3"
    const val CHANNEL_ID_NO_LOCKSCREEN = "pickup_live_update_no_lockscreen_v3"
    private const val LEGACY_CHANNEL_ID_V1 = "pickup_live_update_v1"
    private const val LEGACY_CHANNEL_ID_V2 = "pickup_live_update_v2"
    private const val LEGACY_CHANNEL_ID_NO_LOCKSCREEN_V2 = "pickup_live_update_no_lockscreen_v2"
    const val NOTIFICATION_ID = 3601

    internal val LEGACY_CHANNEL_IDS_TO_CLEAN: List<String> = listOf(
        LEGACY_CHANNEL_ID_V1,
        LEGACY_CHANNEL_ID_V2,
        LEGACY_CHANNEL_ID_NO_LOCKSCREEN_V2
    )

    const val ACTION_ALARM_START = "io.github.mashirojkb.pickupcode.action.LIVE_UPDATE_ALARM_START"
    const val ACTION_ALARM_END = "io.github.mashirojkb.pickupcode.action.LIVE_UPDATE_ALARM_END"
    const val ACTION_NOTIFICATION_DELETED = "io.github.mashirojkb.pickupcode.action.LIVE_UPDATE_NOTIFICATION_DELETED"

    private const val EXTRA_REQUEST_PROMOTED_ONGOING_KEY = "android.requestPromotedOngoing"
    private const val ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS_COMPAT =
        "android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS"

    private const val REQ_CODE_OPEN_APP = 3610
    private const val REQ_CODE_ALARM_START = 3612
    private const val REQ_CODE_ALARM_END = 3613
    private const val REQ_CODE_DELETE_REPOST = 3614
    private const val DELETE_REPOST_THROTTLE_MS = 800L

    @Volatile
    private var lastDeleteRepostUptimeMs: Long = 0L

    private val syncScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun ensureNotificationChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        LEGACY_CHANNEL_IDS_TO_CLEAN.forEach { oldId ->
            runCatching { nm.deleteNotificationChannel(oldId) }
        }
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val publicChannel = NotificationChannel(
                CHANNEL_ID,
                "待取快递提醒（锁屏常驻）",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "用于灵动岛 / 实况通知及锁屏常驻提醒，静音更新不打扰"
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(publicChannel)
        }
        if (nm.getNotificationChannel(CHANNEL_ID_NO_LOCKSCREEN) == null) {
            val hiddenLockscreenChannel = NotificationChannel(
                CHANNEL_ID_NO_LOCKSCREEN,
                "待取快递提醒（仅解锁显示）",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "用于灵动岛 / 实况通知，锁屏界面隐藏不显示"
                setSound(null, null)
                enableVibration(false)
                enableLights(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_SECRET
            }
            nm.createNotificationChannel(hiddenLockscreenChannel)
        }
    }

    /**
     * 诊断核心锁屏通知通道是否被系统或用户调低重要性/关闭锁屏显示（Phase 7）
     */
    internal fun isChannelLockscreenRestricted(
        notificationsEnabled: Boolean,
        channelImportance: Int?,
        channelLockscreenVisibility: Int?
    ): Boolean {
        if (!notificationsEnabled) return true
        val imp = channelImportance ?: return false
        if (imp <= NotificationManager.IMPORTANCE_LOW) return true
        if (channelLockscreenVisibility == Notification.VISIBILITY_SECRET) return true
        return false
    }

    fun isLockscreenChannelRestricted(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        ensureNotificationChannel(context)
        val ch = nm.getNotificationChannel(CHANNEL_ID)
        return isChannelLockscreenRestricted(
            notificationsEnabled = nm.areNotificationsEnabled(),
            channelImportance = ch?.importance,
            channelLockscreenVisibility = ch?.lockscreenVisibility
        )
    }

    fun openLockscreenChannelSettings(context: Context): Boolean {
        ensureNotificationChannel(context)
        val channelIntent = Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL_ID)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(channelIntent) }.isSuccess) return true
        return openNotificationSettings(context)
    }

    /**
     * 读取系统「显示锁屏通知详情」全局开关（1 = 始终显示详情；0 = 隐藏敏感内容；null = ROM 未开放读取）
     */
    fun isLockscreenPrivateDetailsAllowed(context: Context): Boolean? {
        return runCatching {
            val value = Settings.Secure.getInt(
                context.contentResolver,
                "lock_screen_allow_private_notifications",
                -1
            )
            when (value) {
                1 -> true
                0 -> false
                else -> null
            }
        }.getOrNull()
    }

    /**
     * 按当前系统返回「显示锁屏通知详情 → 始终显示」的简明一步路径指引
     */
    fun resolveLockscreenDetailGuideText(
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        brand: String = Build.BRAND.orEmpty()
    ): String {
        val sig = "$manufacturer $brand".lowercase(Locale.ROOT)
        return when {
            "vivo" in sig || "iqoo" in sig ->
                "请在系统「通知与状态栏 → 锁屏通知 / 锁屏显示通知详情」中设为「始终显示」，并在取件码的「待取快递提醒（锁屏常驻）」通道开启锁屏显示。"
            "xiaomi" in sig || "redmi" in sig || "poco" in sig ->
                "请在系统「通知与状态栏 → 锁屏通知 → 显示规则」中设为「显示通知并显示内容」。"
            "oppo" in sig || "oneplus" in sig || "realme" in sig ->
                "请在系统「通知与状态栏 → 锁屏通知」中将锁屏通知详情设为「始终显示」。"
            "honor" in sig || "huawei" in sig ->
                "请在系统「通知和状态栏 → 锁屏通知」中关闭「隐藏通知内容」，保持始终显示通知详情。"
            else ->
                "请在系统「通知 → 锁屏通知」中将显示方式设为「始终显示通知详情」，以确保锁屏直接看到待取提醒。"
        }
    }

    /**
     * 优先跳转到系统锁屏/通知总设置页以便用户设置「显示锁屏通知详情 → 始终显示」，不可达时回退应用锁屏通知通道设置页
     */
    fun openLockscreenNotificationDetailSettings(context: Context): Boolean {
        val sig = "${Build.MANUFACTURER.orEmpty()} ${Build.BRAND.orEmpty()}".lowercase(Locale.ROOT)
        val candidates = buildList {
            if ("vivo" in sig || "iqoo" in sig) {
                add(
                    Intent().apply {
                        component = ComponentName(
                            "com.android.settings",
                            "com.vivo.settings.notification.NotificationAndStatusBarActivity"
                        )
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
            add(
                Intent("android.settings.LOCK_SCREEN_NOTIFICATION_SETTINGS").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            add(
                Intent(Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
            add(
                Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL_ID)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
        for (intent in candidates) {
            if (runCatching { context.startActivity(intent) }.isSuccess) return true
        }
        return openNotificationSettings(context)
    }

    /**
     * 判断当前设备是否处于息屏或锁屏界面（用于自动选择亮屏常驻形态 vs 锁屏公开形态）
     */
    internal fun isDeviceInLockscreenMode(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isScreenOff = pm?.isInteractive == false
        val isLocked = km?.isKeyguardLocked == true
        return isScreenOff || isLocked
    }

    /**
     * 双态常驻决策（亮屏防一键清除 + 锁屏稳定可见）：
     * - 原生 Android 16 上岛或关闭锁屏常驻：始终挂 ONGOING + NO_CLEAR；
     * - 非原生上岛机型且开启锁屏常驻：
     *   - 亮屏解锁态（forLockscreenMode = false）挂 ONGOING + NO_CLEAR，亮屏通知栏无法被一键清除；
     *   - 锁屏态（forLockscreenMode = true）去掉 ONGOING 标记以绕开 OriginOS 7 VivoKeyguardCoordinator 拦截。
     */
    internal fun shouldUseOngoingFlag(
        isPromotedCapable: Boolean,
        lockscreenPersistent: Boolean,
        forLockscreenMode: Boolean
    ): Boolean {
        if (isPromotedCapable) return true
        if (!lockscreenPersistent) return true
        return !forLockscreenMode
    }

    fun hasPostNotificationsPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canPostPromotedNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return true
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return runCatching { nm.canPostPromotedNotifications() }.getOrDefault(false)
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return runCatching { am.canScheduleExactAlarms() }.getOrDefault(false)
    }

    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
        return runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(false)
    }

    /**
     * 判断当前系统是否需要国产 ROM 专属「允许自启动」步骤（类原生系统如 Pixel / Nothing / 三星自动放行）
     */
    fun needsOemAutoStartStep(
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        brand: String = Build.BRAND.orEmpty()
    ): Boolean {
        val sig = "$manufacturer $brand".lowercase(Locale.ROOT)
        return "vivo" in sig || "iqoo" in sig ||
            "xiaomi" in sig || "redmi" in sig || "poco" in sig ||
            "oppo" in sig || "oneplus" in sig || "realme" in sig ||
            "honor" in sig || "huawei" in sig || "meizu" in sig
    }

    fun isBackgroundKeepAliveReady(
        isIgnoringBatteryOptimizations: Boolean,
        autoStartConfirmed: Boolean,
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        brand: String = Build.BRAND.orEmpty()
    ): Boolean {
        if (!isIgnoringBatteryOptimizations) return false
        return autoStartConfirmed || !needsOemAutoStartStep(manufacturer, brand)
    }

    /**
     * 动态控制是否在系统「最近任务（多任务卡片）」中隐藏本应用（参考 GKD / FlClash 方案，无需额外权限）
     */
    fun applyExcludeFromRecents(context: Context, exclude: Boolean) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return
        runCatching {
            am.appTasks.forEach { task ->
                task.setExcludeFromRecents(exclude)
            }
        }
    }

    fun isLiveUpdateActive(context: Context): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return runCatching {
            nm.activeNotifications.any { it.id == NOTIFICATION_ID }
        }.getOrDefault(false)
    }

    fun isLiveUpdatePromoted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return runCatching {
            val active = nm.activeNotifications.firstOrNull { it.id == NOTIFICATION_ID }?.notification
                ?: return@runCatching false
            (active.flags and Notification.FLAG_PROMOTED_ONGOING) != 0
        }.getOrDefault(false)
    }

    /**
     * 检测当前手机系统 / ROM 与 Android 16 标准实况上岛的实际支持状态，明确告知用户当前系统是否支持第三方上岛
     */
    fun detectLiveUpdateRomStatus(
        canPostPromotedNotifications: Boolean,
        manufacturer: String = Build.MANUFACTURER.orEmpty(),
        brand: String = Build.BRAND.orEmpty(),
        sdkInt: Int = Build.VERSION.SDK_INT
    ): LiveUpdateRomStatus {
        val sig = "$manufacturer $brand".lowercase(Locale.ROOT)
        val romName = when {
            "vivo" in sig || "iqoo" in sig -> "vivo OriginOS"
            "xiaomi" in sig || "redmi" in sig || "poco" in sig -> if (sdkInt >= 34) "小米澎湃 OS" else "MIUI"
            "oneplus" in sig -> "一加 ColorOS / OxygenOS"
            "realme" in sig -> "真我 Realme UI"
            "oppo" in sig -> "OPPO ColorOS"
            "honor" in sig -> "荣耀 MagicOS"
            "huawei" in sig -> "华为 HarmonyOS"
            "samsung" in sig -> "三星 One UI"
            "meizu" in sig -> "魅族 Flyme"
            "nothing" in sig -> "Nothing OS"
            "google" in sig -> "原生 Android"
            else -> "Android"
        }

        val leadingSpace = if (romName.firstOrNull()?.let { it in 'A'..'Z' || it in 'a'..'z' } == true) " " else ""
        val trailingSpace = if (romName.lastOrNull()?.let { it in 'A'..'Z' || it in 'a'..'z' } == true) " " else ""
        val romLabel = "$leadingSpace$romName$trailingSpace"

        if (sdkInt < 36) {
            return LiveUpdateRomStatus(
                romName = romName,
                isNativeIslandSupported = false,
                useIslandTerminology = false,
                badgeText = "需安卓 16",
                footerMessage = "当前${romLabel}系统低于 Android 16，暂不支持第三方灵动岛，将使用常驻通知提醒。",
                showSystemPromoSettingsButton = false
            )
        }

        if (canPostPromotedNotifications) {
            return LiveUpdateRomStatus(
                romName = romName,
                isNativeIslandSupported = true,
                useIslandTerminology = true,
                badgeText = "已支持",
                footerMessage = "当前${romLabel}系统已支持灵动岛，状态栏仅显示待取件数，点开可查看取件码。",
                showSystemPromoSettingsButton = false
            )
        }

        val isKnownWhitelistRestrictedRom = "vivo" in sig || "iqoo" in sig ||
            "honor" in sig || "huawei" in sig || "meizu" in sig

        return when {
            isKnownWhitelistRestrictedRom -> LiveUpdateRomStatus(
                romName = romName,
                isNativeIslandSupported = false,
                useIslandTerminology = false,
                badgeText = "暂不支持",
                footerMessage = "当前为${romLabel}系统，不支持第三方应用上岛，将使用常驻通知提醒。",
                showSystemPromoSettingsButton = true
            )
            else -> LiveUpdateRomStatus(
                romName = romName,
                isNativeIslandSupported = false,
                useIslandTerminology = true,
                badgeText = "待开启",
                footerMessage = "当前${romLabel}系统支持灵动岛，请在系统通知设置中允许「实况更新」。",
                showSystemPromoSettingsButton = true
            )
        }
    }

    /**
     * 格式化胶囊与极简展开卡片文案：
     * - 状态栏胶囊固定「N件待取」；
     * - 多个快递房存在待取包裹时标题「X个快递房 · Y个待取」；
     * - 仅一个快递房或全部包裹都在同一快递房内时标题「Y个待取」（不显示「X个快递房」）。
     */
    internal fun formatLiveUpdateSummary(
        pendingItems: List<PickupItemEntity>,
        overdueAlertEnabled: Boolean = false,
        overdueAlertDays: Int = 3,
        nowMillis: Long = System.currentTimeMillis()
    ): LiveUpdateSummary? {
        if (pendingItems.isEmpty()) return null
        val totalCount = pendingItems.size
        val distinctStationCount = pendingItems.map { it.stationNumber }.distinct().size
        val chipText = "${totalCount}件待取"
        val title = if (distinctStationCount > 1) {
            "${distinctStationCount}个快递房 · ${totalCount}个待取"
        } else {
            "${totalCount}个待取"
        }
        val overdueCount = OverdueAlertHelper.countOverdueItems(
            pendingItems = pendingItems,
            enabled = overdueAlertEnabled,
            thresholdDays = overdueAlertDays,
            nowMillis = nowMillis
        )
        val body = if (overdueCount > 0) {
            "有 ${overdueCount} 件已滞留超 ${overdueAlertDays} 天，请尽快取件"
        } else {
            "点击打开查看取件码"
        }
        return LiveUpdateSummary(
            totalCount = totalCount,
            distinctStationCount = distinctStationCount,
            chipText = chipText,
            title = title,
            body = body
        )
    }

    internal fun formatMinuteOfDay(minuteOfDay: Int): String {
        val normalized = ((minuteOfDay % 1440) + 1440) % 1440
        val hour = normalized / 60
        val minute = normalized % 60
        return String.format(Locale.US, "%02d:%02d", hour, minute)
    }

    internal fun isWithinScheduleWindow(
        nowMinuteOfDay: Int,
        startMinute: Int,
        endMinute: Int
    ): Boolean {
        val now = ((nowMinuteOfDay % 1440) + 1440) % 1440
        val start = ((startMinute % 1440) + 1440) % 1440
        val end = ((endMinute % 1440) + 1440) % 1440
        return when {
            start == end -> true
            start < end -> now in start until end
            else -> now >= start || now < end
        }
    }

    internal fun computeCurrentWindowKey(
        nowMillis: Long,
        zoneId: ZoneId,
        startMinute: Int,
        endMinute: Int
    ): String {
        val start = ((startMinute % 1440) + 1440) % 1440
        val end = ((endMinute % 1440) + 1440) % 1440
        val zdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val nowMinute = zdt.hour * 60 + zdt.minute
        val anchorDate: LocalDate = if (start > end && nowMinute < end) {
            zdt.toLocalDate().minusDays(1)
        } else {
            zdt.toLocalDate()
        }
        return "$anchorDate#$start-$end"
    }

    internal fun computeNextAlarmTriggerMillis(
        nowMillis: Long,
        zoneId: ZoneId,
        targetMinute: Int
    ): Long {
        val normalized = ((targetMinute % 1440) + 1440) % 1440
        val hour = normalized / 60
        val minute = normalized % 60
        val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        var candidate: ZonedDateTime = nowZdt
            .withHour(hour)
            .withMinute(minute)
            .withSecond(0)
            .withNano(0)
        if (!candidate.isAfter(nowZdt)) {
            candidate = candidate.plusDays(1)
        }
        return candidate.toInstant().toEpochMilli()
    }

    internal fun shouldShowLiveUpdate(
        settings: AppSettings,
        pendingCount: Int,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): Boolean {
        if (!settings.liveUpdateEnabled || pendingCount <= 0) return false
        return when (settings.liveUpdateMode) {
            LiveUpdateMode.ALWAYS_ON -> true
            LiveUpdateMode.SCHEDULED -> {
                val zdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
                val nowMinute = zdt.hour * 60 + zdt.minute
                isWithinScheduleWindow(nowMinute, settings.liveUpdateStartMinute, settings.liveUpdateEndMinute)
            }
        }
    }

    fun syncLiveUpdateAsync(context: Context, newParcelArrived: Boolean = false) {
        val appContext = context.applicationContext
        syncScope.launch {
            syncLiveUpdateSync(appContext, newParcelArrived = newParcelArrived)
        }
    }

    /**
     * Phase 7（OriginOS 7 / 国产 ROM 锁屏仅显示未读新通知适配）：
     * 熄屏进入锁屏后延迟 450ms，将已处于活跃态的锁屏提醒先撤回再以非 ongoing 公开态静音重投，
     * 使其成为锁屏后新到达的未读公开通知，避免被 VivoKeyguardCoordinator / UnseenFilter 隐藏。
     */
    fun repostForLockscreenOnScreenOffAsync(context: Context) {
        val appContext = context.applicationContext
        syncScope.launch {
            if (Build.VERSION.SDK_INT >= 36 && canPostPromotedNotifications(appContext)) return@launch
            if (!hasPostNotificationsPermission(appContext)) return@launch
            val app = appContext as? PickupApplication ?: return@launch
            val settings = runCatching { app.settingsDataStore.settingsFlow.first() }.getOrNull() ?: return@launch
            if (!settings.liveUpdateEnabled || !settings.liveUpdateLockscreenPersistent) return@launch
            val pendingItems = runCatching { app.database.pickupDao().getPendingItemsSnapshot() }.getOrDefault(emptyList())
            val now = System.currentTimeMillis()
            if (!shouldShowLiveUpdate(settings, pendingItems.size, now)) return@launch
            val summary = formatLiveUpdateSummary(
                pendingItems = pendingItems,
                overdueAlertEnabled = settings.overdueAlertEnabled,
                overdueAlertDays = settings.overdueAlertDays,
                nowMillis = now
            ) ?: return@launch

            delay(450L)
            // 仅在仍处于息屏/锁屏状态时切换为锁屏公开版，避免瞬间亮屏误切回非 ongoing 态
            if (!isDeviceInLockscreenMode(appContext)) return@launch
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return@launch
            nm.cancel(NOTIFICATION_ID)
            delay(150L)
            if (!isDeviceInLockscreenMode(appContext)) return@launch
            postLiveUpdateNotification(
                context = appContext,
                summary = summary,
                lockscreenPersistent = true,
                forLockscreenMode = true
            )
        }
    }

    /**
     * 解锁回到亮屏后，将待取通知无缝切回 ONGOING + FLAG_NO_CLEAR 形态，确保亮屏通知栏无法被一键清除。
     */
    fun restoreOngoingOnUnlockAsync(context: Context) {
        val appContext = context.applicationContext
        syncScope.launch {
            if (Build.VERSION.SDK_INT >= 36 && canPostPromotedNotifications(appContext)) return@launch
            if (!hasPostNotificationsPermission(appContext)) return@launch
            val app = appContext as? PickupApplication ?: return@launch
            val settings = runCatching { app.settingsDataStore.settingsFlow.first() }.getOrNull() ?: return@launch
            if (!settings.liveUpdateEnabled) return@launch
            val pendingItems = runCatching { app.database.pickupDao().getPendingItemsSnapshot() }.getOrDefault(emptyList())
            val now = System.currentTimeMillis()
            if (!shouldShowLiveUpdate(settings, pendingItems.size, now)) return@launch
            val summary = formatLiveUpdateSummary(
                pendingItems = pendingItems,
                overdueAlertEnabled = settings.overdueAlertEnabled,
                overdueAlertDays = settings.overdueAlertDays,
                nowMillis = now
            ) ?: return@launch

            delay(200L)
            if (isDeviceInLockscreenMode(appContext)) return@launch
            postLiveUpdateNotification(
                context = appContext,
                summary = summary,
                lockscreenPersistent = settings.liveUpdateLockscreenPersistent,
                forLockscreenMode = false
            )
        }
    }

    /**
     * setDeleteIntent 强清自动补发（兜底 Android 14+ 允许强划常驻通知或锁屏非 ongoing 通知被一键清除）：
     * 仅在仍有待取包裹且处于应显示窗口时，经节流保护后静音补发；全部取完或手动收起时绝不重发。
     */
    suspend fun handleNotificationDeleted(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val nowUptime = SystemClock.elapsedRealtime()
        if (nowUptime - lastDeleteRepostUptimeMs < DELETE_REPOST_THROTTLE_MS) return
        lastDeleteRepostUptimeMs = nowUptime

        val appContext = context.applicationContext
        val app = appContext as? PickupApplication ?: return
        if (!hasPostNotificationsPermission(appContext)) return
        val settings = runCatching { app.settingsDataStore.settingsFlow.first() }.getOrNull() ?: return
        val pendingItems = runCatching { app.database.pickupDao().getPendingItemsSnapshot() }.getOrDefault(emptyList())
        if (!shouldShowLiveUpdate(settings, pendingItems.size, nowMillis)) return
        val summary = formatLiveUpdateSummary(
            pendingItems = pendingItems,
            overdueAlertEnabled = settings.overdueAlertEnabled,
            overdueAlertDays = settings.overdueAlertDays,
            nowMillis = nowMillis
        ) ?: return

        delay(350L)
        val latestPending = runCatching { app.database.pickupDao().getPendingItemsSnapshot() }.getOrDefault(emptyList())
        val latestSettings = runCatching { app.settingsDataStore.settingsFlow.first() }.getOrNull() ?: settings
        if (!shouldShowLiveUpdate(latestSettings, latestPending.size, System.currentTimeMillis())) return
        postLiveUpdateNotification(
            context = appContext,
            summary = summary,
            lockscreenPersistent = latestSettings.liveUpdateLockscreenPersistent,
            forLockscreenMode = isDeviceInLockscreenMode(appContext)
        )
    }

    suspend fun syncLiveUpdateSync(
        context: Context,
        @Suppress("UNUSED_PARAMETER") newParcelArrived: Boolean = false,
        nowMillis: Long = System.currentTimeMillis()
    ) = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val app = appContext as? PickupApplication ?: return@withContext
        ensureNotificationChannel(appContext)

        val settings = runCatching { app.settingsDataStore.settingsFlow.first() }.getOrNull() ?: return@withContext
        val pendingItems = runCatching { app.database.pickupDao().getPendingItemsSnapshot() }.getOrDefault(emptyList())

        scheduleNextAlarms(appContext, settings, nowMillis)

        if (pendingItems.isEmpty()) {
            cancelLiveUpdate(appContext)
            if (settings.liveUpdateManualPinned) {
                app.settingsDataStore.setLiveUpdateManualPinned(false)
            }
            return@withContext
        }

        val shouldShow = shouldShowLiveUpdate(
            settings = settings,
            pendingCount = pendingItems.size,
            nowMillis = nowMillis
        )
        if (!shouldShow || !hasPostNotificationsPermission(appContext)) {
            cancelLiveUpdate(appContext)
            return@withContext
        }

        val summary = formatLiveUpdateSummary(
            pendingItems = pendingItems,
            overdueAlertEnabled = settings.overdueAlertEnabled,
            overdueAlertDays = settings.overdueAlertDays,
            nowMillis = nowMillis
        ) ?: run {
            cancelLiveUpdate(appContext)
            return@withContext
        }
        postLiveUpdateNotification(
            context = appContext,
            summary = summary,
            lockscreenPersistent = settings.liveUpdateLockscreenPersistent
        )
    }

    suspend fun handleAlarmEnd(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val appContext = context.applicationContext
        val app = appContext as? PickupApplication ?: return
        val settings = runCatching { app.settingsDataStore.settingsFlow.first() }.getOrNull() ?: return
        if (settings.liveUpdateManualPinned) {
            app.settingsDataStore.setLiveUpdateManualPinned(false)
        }
        if (settings.liveUpdateMode == LiveUpdateMode.SCHEDULED) {
            cancelLiveUpdate(appContext)
        }
        scheduleNextAlarms(appContext, settings.copy(liveUpdateManualPinned = false), nowMillis)
    }

    suspend fun stopManualPreview(context: Context) {
        val appContext = context.applicationContext
        val app = appContext as? PickupApplication
        app?.settingsDataStore?.setLiveUpdateManualPinned(false)
        cancelLiveUpdate(appContext)
    }

    suspend fun triggerManualShowNow(context: Context): Boolean {
        val appContext = context.applicationContext
        val app = appContext as? PickupApplication ?: return false
        ensureNotificationChannel(appContext)
        if (!hasPostNotificationsPermission(appContext)) return false
        val pendingItems = runCatching { app.database.pickupDao().getPendingItemsSnapshot() }.getOrDefault(emptyList())
        if (pendingItems.isEmpty()) return false
        val settings = runCatching { app.settingsDataStore.settingsFlow.first() }.getOrNull()
        app.settingsDataStore.setLiveUpdateManualPinned(true)
        val summary = formatLiveUpdateSummary(
            pendingItems = pendingItems,
            overdueAlertEnabled = settings?.overdueAlertEnabled ?: true,
            overdueAlertDays = settings?.overdueAlertDays ?: 3
        ) ?: return false
        postLiveUpdateNotification(
            context = appContext,
            summary = summary,
            lockscreenPersistent = settings?.liveUpdateLockscreenPersistent ?: true
        )
        return true
    }

    fun cancelLiveUpdate(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.cancel(NOTIFICATION_ID)
    }

    private fun postLiveUpdateNotification(
        context: Context,
        summary: LiveUpdateSummary,
        lockscreenPersistent: Boolean,
        forLockscreenMode: Boolean = isDeviceInLockscreenMode(context)
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val targetChannelId = if (lockscreenPersistent) CHANNEL_ID else CHANNEL_ID_NO_LOCKSCREEN

        // 切换锁屏常驻开关时若渠道变更，先取消再重发以确保系统立刻迁移至新渠道
        val existingChannelId = runCatching {
            nm.activeNotifications.firstOrNull { it.id == NOTIFICATION_ID }?.notification?.channelId
        }.getOrNull()
        if (existingChannelId != null && existingChannelId != targetChannelId) {
            nm.cancel(NOTIFICATION_ID)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            REQ_CODE_OPEN_APP,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val deletePendingIntent = PendingIntent.getBroadcast(
            context,
            REQ_CODE_DELETE_REPOST,
            Intent(context, LiveUpdateReceiver::class.java).apply {
                action = ACTION_NOTIFICATION_DELETED
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val smallIconRes = AppIconManager.resolveNotificationSmallIconRes(
            AppIconManager.getActiveIconStyle(context)
        )

        val lang = AppLocalizer.getCachedLanguage(context)
        val locTitle = AppLocalizer.translate(summary.title, lang)
        val locBody = AppLocalizer.translate(summary.body, lang)
        val locChip = AppLocalizer.translate(summary.chipText, lang)

        val isPromotedCapable = Build.VERSION.SDK_INT >= 36 && canPostPromotedNotifications(context)
        val notificationCategory = if (isPromotedCapable) {
            Notification.CATEGORY_STATUS
        } else {
            Notification.CATEGORY_REMINDER
        }
        val visibility = if (lockscreenPersistent) {
            Notification.VISIBILITY_PUBLIC
        } else {
            Notification.VISIBILITY_SECRET
        }

        // 双态常驻 + setDeleteIntent 强清重发双保险：
        // - 亮屏解锁态挂 ONGOING_EVENT + FLAG_NO_CLEAR，防止被通知栏「一键清除」误清；
        // - 息屏锁屏态切为非 ongoing 公开通知，绕开 OriginOS 7 VivoKeyguardCoordinator 锁屏拦截；
        // - 始终挂 setDeleteIntent，若在 Android 14+ 被用户强划或清除则自动静音补发。
        val useOngoingFlag = shouldUseOngoingFlag(
            isPromotedCapable = isPromotedCapable,
            lockscreenPersistent = lockscreenPersistent,
            forLockscreenMode = forLockscreenMode
        )

        val builder = Notification.Builder(context, targetChannelId)
            .setSmallIcon(smallIconRes)
            .setContentTitle(locTitle)
            .setContentText(locBody)
            .setOngoing(useOngoingFlag)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setWhen(System.currentTimeMillis())
            .setCategory(notificationCategory)
            .setVisibility(visibility)
            .setContentIntent(openPendingIntent)
            .setDeleteIntent(deletePendingIntent)

        if (lockscreenPersistent) {
            val publicVersion = Notification.Builder(context, targetChannelId)
                .setSmallIcon(smallIconRes)
                .setContentTitle(locTitle)
                .setContentText(locBody)
                .setAutoCancel(false)
                .setShowWhen(true)
                .setCategory(notificationCategory)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(openPendingIntent)
                .build()
            builder.setPublicVersion(publicVersion)
        }

        if (isPromotedCapable) {
            builder.setShortCriticalText(locChip)
            val extras = Bundle().apply {
                putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING_KEY, true)
            }
            builder.addExtras(extras)
        }

        val notification = builder.build().apply {
            if (isPromotedCapable || useOngoingFlag) {
                flags = flags or Notification.FLAG_ONGOING_EVENT or Notification.FLAG_NO_CLEAR
            }
        }
        nm.notify(NOTIFICATION_ID, notification)
    }

    fun scheduleNextAlarms(
        context: Context,
        settings: AppSettings,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val startPi = buildAlarmPendingIntent(context, ACTION_ALARM_START, REQ_CODE_ALARM_START)
        val endPi = buildAlarmPendingIntent(context, ACTION_ALARM_END, REQ_CODE_ALARM_END)

        if (!settings.liveUpdateEnabled || settings.liveUpdateMode != LiveUpdateMode.SCHEDULED) {
            am.cancel(startPi)
            am.cancel(endPi)
            return
        }

        val zone = ZoneId.systemDefault()
        val nextStart = computeNextAlarmTriggerMillis(nowMillis, zone, settings.liveUpdateStartMinute)
        val nextEnd = computeNextAlarmTriggerMillis(nowMillis, zone, settings.liveUpdateEndMinute)
        scheduleSingleAlarm(context, am, nextStart, startPi)
        if (settings.liveUpdateStartMinute != settings.liveUpdateEndMinute) {
            scheduleSingleAlarm(context, am, nextEnd, endPi)
        } else {
            am.cancel(endPi)
        }
    }

    private fun scheduleSingleAlarm(
        context: Context,
        am: AlarmManager,
        triggerAtMillis: Long,
        pendingIntent: PendingIntent
    ) {
        val canExact = canScheduleExactAlarms(context)
        runCatching {
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }.onFailure {
            runCatching {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        }
    }

    private fun buildAlarmPendingIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, LiveUpdateReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun openNotificationSettings(context: Context): Boolean {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(intent) }.isSuccess) return true
        return RestrictedSettingsHelper.openAppDetailsSettings(context)
    }

    fun openPromotedNotificationSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 36) {
            val promotedIntent = Intent(ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS_COMPAT).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(promotedIntent) }.isSuccess) return true
        }
        return openNotificationSettings(context)
    }

    fun openExactAlarmSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(intent) }.isSuccess) return true
        }
        return RestrictedSettingsHelper.openAppDetailsSettings(context)
    }

    /**
     * 申请忽略电池优化（允许后台高耗电）：
     * - 未开启时优先拉起系统原生一键授权弹窗，不可达时直接跳本应用「应用信息」详情页；
     * - 已开启时直接跳转「取件码」本应用的系统应用详情页（不再打开全系统应用总列表）。
     */
    @SuppressLint("BatteryLife")
    fun requestIgnoreBatteryOptimizations(context: Context): Boolean {
        if (isIgnoringBatteryOptimizations(context)) {
            return openBatteryOptimizationSettings(context)
        }
        val directIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(directIntent) }.isSuccess) return true

        return openBatteryOptimizationSettings(context)
    }

    /**
     * 直接跳转到「取件码」本应用的系统应用/电池详情项（避免落入全系统应用总列表）
     */
    fun openBatteryOptimizationSettings(context: Context): Boolean {
        val pkg = context.packageName
        val signature = "${Build.MANUFACTURER.orEmpty()} ${Build.BRAND.orEmpty()}".lowercase(Locale.ROOT)
        val oemBatteryDirectCandidates = buildList {
            if ("xiaomi" in signature || "redmi" in signature || "poco" in signature) {
                add(
                    Intent().apply {
                        component = ComponentName(
                            "com.miui.powerkeeper",
                            "com.miui.powerkeeper.ui.HiddenAppsConfigActivity"
                        )
                        putExtra("package_name", pkg)
                        putExtra("package_label", "取件码")
                    }
                )
            }
        }
        val pm = context.packageManager
        for (intent in oemBatteryDirectCandidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val exported = runCatching {
                pm.resolveActivity(intent, 0)?.activityInfo?.exported == true
            }.getOrDefault(false)
            if (exported && runCatching { context.startActivity(intent) }.isSuccess) {
                return true
            }
        }
        return RestrictedSettingsHelper.openAppDetailsSettings(context)
    }

    /**
     * 跳转到「取件码」本应用的权限/自启动详情页：
     * 优先直达带包名参数的厂商单应用权限页（避免落到全量应用列表），不可达时直接打开本应用「应用信息」页
     */
    fun openBackgroundAutoStartSettings(context: Context): Boolean {
        val pkg = context.packageName
        val signature = "${Build.MANUFACTURER.orEmpty()} ${Build.BRAND.orEmpty()}".lowercase(Locale.ROOT)
        val oemDirectCandidates = buildList {
            if ("vivo" in signature || "iqoo" in signature) {
                add(
                    Intent().apply {
                        component = ComponentName(
                            "com.vivo.permissionmanager",
                            "com.vivo.permissionmanager.activity.SoftPermissionDetailActivity"
                        )
                        putExtra("packagename", pkg)
                        putExtra("packageName", pkg)
                    }
                )
                add(
                    Intent().apply {
                        component = ComponentName(
                            "com.iqoo.secure",
                            "com.iqoo.secure.safeguard.SoftPermissionDetailActivity"
                        )
                        putExtra("packagename", pkg)
                        putExtra("packageName", pkg)
                    }
                )
            }
            if ("xiaomi" in signature || "redmi" in signature || "poco" in signature) {
                add(
                    Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                        setClassName(
                            "com.miui.securitycenter",
                            "com.miui.permcenter.permissions.PermissionsEditorActivity"
                        )
                        putExtra("extra_pkgname", pkg)
                        putExtra("packageName", pkg)
                    }
                )
                add(
                    Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                        putExtra("extra_pkgname", pkg)
                    }
                )
            }
        }
        val pm = context.packageManager
        for (intent in oemDirectCandidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val exported = runCatching {
                pm.resolveActivity(intent, 0)?.activityInfo?.exported == true
            }.getOrDefault(false)
            if (exported && runCatching { context.startActivity(intent) }.isSuccess) {
                return true
            }
        }
        val appDetailsIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$pkg")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching { context.startActivity(appDetailsIntent) }.isSuccess
    }
}
