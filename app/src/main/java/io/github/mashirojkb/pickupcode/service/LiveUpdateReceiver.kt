package io.github.mashirojkb.pickupcode.service

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.mashirojkb.pickupcode.PickupApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 实况通知事件驱动接收器（零后台常驻进程）：
 * - 每日定时上岛开始 / 结束闹钟唤醒；
 * - 用户点击「暂时收起」或划掉实况通知时记录当前时段收起标记；
 * - 开机重启、系统时间/时区变更或精确闹钟权限变更后自动重建定时闹钟并同步状态。
 */
class LiveUpdateReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        val action = intent.action ?: return
        val appContext = context.applicationContext
        val scope = (appContext as? PickupApplication)?.appScope ?: fallbackScope
        val pendingResult = goAsync()

        scope.launch {
            try {
                when (action) {
                    PickupLiveUpdateManager.ACTION_ALARM_START -> {
                        PickupLiveUpdateManager.syncLiveUpdateSync(appContext)
                    }
                    PickupLiveUpdateManager.ACTION_ALARM_END -> {
                        PickupLiveUpdateManager.handleAlarmEnd(appContext)
                    }
                    PickupLiveUpdateManager.ACTION_NOTIFICATION_DELETED -> {
                        PickupLiveUpdateManager.handleNotificationDeleted(appContext)
                    }
                    StationClosingReminderManager.ACTION_CLOSING_REMINDER_ALARM -> {
                        StationClosingReminderManager.handleClosingReminderAlarm(appContext)
                    }
                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED,
                    AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED -> {
                        PickupLiveUpdateManager.syncLiveUpdateSync(appContext)
                        StationClosingReminderManager.syncClosingReminderSync(appContext)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val fallbackScope = CoroutineScope(
            SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> }
        )
    }
}
