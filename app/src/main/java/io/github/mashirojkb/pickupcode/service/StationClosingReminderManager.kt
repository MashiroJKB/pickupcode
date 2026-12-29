package io.github.mashirojkb.pickupcode.service

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import io.github.mashirojkb.pickupcode.MainActivity
import io.github.mashirojkb.pickupcode.PickupApplication
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.util.AppIconManager
import io.github.mashirojkb.pickupcode.util.AppLocalizer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs

data class ClosingStationEntry(
    val stationNumber: Int,
    val displayName: String,
    val pendingCount: Int,
    val closeMinuteOfDay: Int
)

data class ClosingReminderBatch(
    val triggerAtMillis: Long,
    val closeMinuteOfDay: Int,
    val stations: List<ClosingStationEntry>
) {
    val totalPendingCount: Int
        get() = stations.sumOf { it.pendingCount }
}

/**
 * Phase 1：快递房打烊前提醒本地精准调度器（零新权限、复用 AlarmManager、同刻多房合并防刷屏）
 */
object StationClosingReminderManager {

    const val CHANNEL_ID = "pickup_closing_reminder_v1"
    const val NOTIFICATION_ID = 3650
    const val ACTION_CLOSING_REMINDER_ALARM =
        "io.github.mashirojkb.pickupcode.action.CLOSING_REMINDER_ALARM"
    private const val REQ_CODE_ALARM = 3651
    private const val REQ_CODE_OPEN_APP = 3652
    private const val MERGE_WINDOW_MILLIS = 60_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun ensureNotificationChannel(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "快递房打烊前提醒",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "快递房临近打烊且仍有待取包裹时提醒及时取件"
                enableLights(false)
                setShowBadge(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }
    }

    /**
     * 计算下一次最早触发的打烊前提醒批次（纯函数，支持休息日自动顺延与同刻多房合并）
     */
    fun computeNextClosingReminderBatch(
        settings: AppSettings,
        pendingItems: List<PickupItemEntity>,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ClosingReminderBatch? {
        if (!settings.closingReminderEnabled) return null
        val pendingByStation = pendingItems
            .filter { !it.isPickedUp && it.stationNumber > 0 }
            .groupBy { it.stationNumber }
        if (pendingByStation.isEmpty()) return null

        val rulesByNum = settings.stationRules.associateBy { it.stationNumber }
        val leadMinutes = settings.closingReminderLeadMinutes.coerceIn(5, 240)
        val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)

        data class Candidate(
            val triggerAtMillis: Long,
            val entry: ClosingStationEntry
        )

        val candidates = mutableListOf<Candidate>()
        for ((stationNum, items) in pendingByStation) {
            val hours = settings.effectiveBusinessHoursForStation(stationNum)
            if (!hours.enabled) continue
            val displayName = rulesByNum[stationNum]?.displayName ?: "${stationNum}号快递房"

            var earliestForStation: Candidate? = null
            for (dayOffset in 0L..7L) {
                val date = nowZdt.toLocalDate().plusDays(dayOffset)
                val daySchedule = hours.scheduleFor(date.dayOfWeek)
                if (!daySchedule.isOpen) continue
                val closeMin = daySchedule.closeMinute.coerceIn(0, 1439)
                val closeZdt = date.atTime(closeMin / 60, closeMin % 60).atZone(zoneId)
                val triggerZdt = closeZdt.minusMinutes(leadMinutes.toLong())
                val triggerMillis = triggerZdt.toInstant().toEpochMilli()
                if (triggerMillis > nowMillis) {
                    earliestForStation = Candidate(
                        triggerAtMillis = triggerMillis,
                        entry = ClosingStationEntry(
                            stationNumber = stationNum,
                            displayName = displayName,
                            pendingCount = items.size,
                            closeMinuteOfDay = closeMin
                        )
                    )
                    break
                }
            }
            if (earliestForStation != null) {
                candidates.add(earliestForStation)
            }
        }

        if (candidates.isEmpty()) return null
        val minTrigger = candidates.minOf { it.triggerAtMillis }
        val merged = candidates
            .filter { abs(it.triggerAtMillis - minTrigger) <= MERGE_WINDOW_MILLIS }
            .map { it.entry }
            .sortedBy { it.stationNumber }
        return ClosingReminderBatch(
            triggerAtMillis = minTrigger,
            closeMinuteOfDay = merged.first().closeMinuteOfDay,
            stations = merged
        )
    }

    /**
     * 筛选在当前触发窗口内（nowMillis ± 5 分钟，或已到达提醒点但尚未打烊）应当立刻播报的打烊提醒批次
     */
    fun computeDueClosingReminderBatch(
        settings: AppSettings,
        pendingItems: List<PickupItemEntity>,
        nowMillis: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ClosingReminderBatch? {
        if (!settings.closingReminderEnabled) return null
        val pendingByStation = pendingItems
            .filter { !it.isPickedUp && it.stationNumber > 0 }
            .groupBy { it.stationNumber }
        if (pendingByStation.isEmpty()) return null

        val rulesByNum = settings.stationRules.associateBy { it.stationNumber }
        val leadMinutes = settings.closingReminderLeadMinutes.coerceIn(5, 240)
        val nowZdt = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val today = nowZdt.toLocalDate()
        val dueEntries = mutableListOf<ClosingStationEntry>()

        for ((stationNum, items) in pendingByStation) {
            val hours = settings.effectiveBusinessHoursForStation(stationNum)
            if (!hours.enabled) continue
            val daySchedule = hours.scheduleFor(today.dayOfWeek)
            if (!daySchedule.isOpen) continue
            val closeMin = daySchedule.closeMinute.coerceIn(0, 1439)
            val closeZdt = today.atTime(closeMin / 60, closeMin % 60).atZone(zoneId)
            val triggerZdt = closeZdt.minusMinutes(leadMinutes.toLong())
            val triggerMillis = triggerZdt.toInstant().toEpochMilli()
            val closeMillis = closeZdt.toInstant().toEpochMilli()
            // 仅在提醒点前后宽容窗口内（触发前 2 分钟至打烊前）播报，防止误触
            if (nowMillis in (triggerMillis - 120_000L)..(closeMillis - 60_000L)) {
                val displayName = rulesByNum[stationNum]?.displayName ?: "${stationNum}号快递房"
                dueEntries.add(
                    ClosingStationEntry(
                        stationNumber = stationNum,
                        displayName = displayName,
                        pendingCount = items.size,
                        closeMinuteOfDay = closeMin
                    )
                )
            }
        }

        if (dueEntries.isEmpty()) return null
        val sorted = dueEntries.sortedBy { it.stationNumber }
        return ClosingReminderBatch(
            triggerAtMillis = nowMillis,
            closeMinuteOfDay = sorted.first().closeMinuteOfDay,
            stations = sorted
        )
    }

    fun formatLeadLabel(leadMinutes: Int): String {
        val clamped = leadMinutes.coerceIn(5, 240)
        val hours = clamped / 60
        val mins = clamped % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}小时${mins}分钟"
            hours > 0 -> "${hours}小时"
            else -> "${mins}分钟"
        }
    }

    fun formatClosingNotificationContent(
        batch: ClosingReminderBatch,
        leadMinutes: Int
    ): Pair<String, String> {
        val leadText = formatLeadLabel(leadMinutes)
        val closeText = PickupLiveUpdateManager.formatMinuteOfDay(batch.closeMinuteOfDay)
        return if (batch.stations.size == 1) {
            val st = batch.stations.first()
            val title = "${st.displayName}将在 $leadText 后打烊"
            val body = "还有 ${st.pendingCount} 件待取包裹（$closeText 打烊），请及时取件"
            title to body
        } else {
            val title = "${batch.stations.size} 个快递房即将打烊"
            val summary = batch.stations.joinToString("、") { "${it.displayName}（${it.pendingCount}件）" }
            val body = "$summary 将于 $closeText 打烊，共 ${batch.totalPendingCount} 件待取"
            title to body
        }
    }

    fun syncClosingReminderAsync(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            syncClosingReminderSync(appContext)
        }
    }

    suspend fun syncClosingReminderSync(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ) = kotlinx.coroutines.withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val app = appContext as? PickupApplication ?: return@withContext
        ensureNotificationChannel(appContext)

        val settings = runCatching { app.settingsDataStore.settingsFlow.first() }.getOrNull() ?: return@withContext
        val pendingItems = runCatching { app.database.pickupDao().getPendingItemsSnapshot() }.getOrDefault(emptyList())
        val am = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return@withContext
        val pi = buildAlarmPendingIntent(appContext)

        val nextBatch = computeNextClosingReminderBatch(
            settings = settings,
            pendingItems = pendingItems,
            nowMillis = nowMillis
        )
        if (nextBatch == null) {
            am.cancel(pi)
            if (pendingItems.isEmpty() || !settings.closingReminderEnabled) {
                cancelNotification(appContext)
            }
            return@withContext
        }

        val canExact = PickupLiveUpdateManager.canScheduleExactAlarms(appContext)
        runCatching {
            if (canExact) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextBatch.triggerAtMillis, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextBatch.triggerAtMillis, pi)
            }
        }.onFailure {
            runCatching {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextBatch.triggerAtMillis, pi)
            }
        }
    }

    suspend fun handleClosingReminderAlarm(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val appContext = context.applicationContext
        val app = appContext as? PickupApplication ?: return
        ensureNotificationChannel(appContext)

        val settings = runCatching { app.settingsDataStore.settingsFlow.first() }.getOrNull() ?: return
        val pendingItems = runCatching { app.database.pickupDao().getPendingItemsSnapshot() }.getOrDefault(emptyList())
        val dueBatch = computeDueClosingReminderBatch(
            settings = settings,
            pendingItems = pendingItems,
            nowMillis = nowMillis
        )
        if (dueBatch != null && PickupLiveUpdateManager.hasPostNotificationsPermission(appContext)) {
            postClosingNotification(appContext, dueBatch, settings.closingReminderLeadMinutes)
        }
        // 调度下一次提醒（加 65 秒偏移避免同一分钟内重复命中本次）
        syncClosingReminderSync(appContext, nowMillis = nowMillis + 65_000L)
    }

    private fun postClosingNotification(
        context: Context,
        batch: ClosingReminderBatch,
        leadMinutes: Int
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val lang = AppLocalizer.getCachedLanguage(context)
        val (rawTitle, rawBody) = formatClosingNotificationContent(batch, leadMinutes)
        val title = AppLocalizer.translate(rawTitle, lang)
        val body = AppLocalizer.translate(rawBody, lang)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPi = PendingIntent.getActivity(
            context,
            REQ_CODE_OPEN_APP,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val smallIconRes = AppIconManager.resolveNotificationSmallIconRes(
            AppIconManager.getActiveIconStyle(context)
        )
        val publicVer = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(smallIconRes)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(openPi)
            .build()

        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(smallIconRes)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setPublicVersion(publicVer)
            .setContentIntent(openPi)
            .build()
        nm.notify(NOTIFICATION_ID, notification)
    }

    fun cancelNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.cancel(NOTIFICATION_ID)
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, LiveUpdateReceiver::class.java).apply {
            action = ACTION_CLOSING_REMINDER_ALARM
        }
        return PendingIntent.getBroadcast(
            context,
            REQ_CODE_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
