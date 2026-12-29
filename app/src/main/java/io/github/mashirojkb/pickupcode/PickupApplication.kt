package io.github.mashirojkb.pickupcode

import android.app.Activity
import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.room.withTransaction
import io.github.mashirojkb.pickupcode.data.backup.LocalBackupManager
import io.github.mashirojkb.pickupcode.data.local.PickupDatabase
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.repository.PickupRepository
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.service.SmsContentObserver
import io.github.mashirojkb.pickupcode.util.AppIconManager
import io.github.mashirojkb.pickupcode.widget.WidgetLaunchBridgeActivity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicInteger

class PickupApplication : Application() {

    val database: PickupDatabase by lazy {
        PickupDatabase.getInstance(this)
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(this)
    }

    private val startupRecoveryDeferred = CompletableDeferred<Unit>()

    /**
     * 供仓库写入、广播接收器、通知监听与备份预览在冷启动时等待中断恢复完成，
     * 避免并发入库先写入新数据后被后台恢复回滚覆盖。
     */
    suspend fun awaitStartupRecovery() {
        startupRecoveryDeferred.await()
    }

    val repository: PickupRepository by lazy {
        PickupRepository(
            pickupDao = database.pickupDao(),
            settingsDataStore = settingsDataStore,
            runInDbTransaction = { block -> database.withTransaction { block() } },
            awaitStartupRecovery = ::awaitStartupRecovery
        )
    }

    private var smsContentObserver: SmsContentObserver? = null
    val appScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> }
    )
    private val mainHandler = Handler(Looper.getMainLooper())
    private val startedForegroundActivityCount = AtomicInteger(0)

    @Volatile
    var isAppInForeground: Boolean = false
        private set

    private val backgroundIconSwitchRunnable = Runnable {
        if (startedForegroundActivityCount.get() == 0) {
            appScope.launch(Dispatchers.IO) {
                if (startedForegroundActivityCount.get() != 0) return@launch
                AppIconManager.consumeAndApplyPendingIfBackground(
                    context = applicationContext,
                    isAppInForeground = false
                ) { req, _ ->
                    val dateKey = req.dailyRotateDateKey
                    val remainingQueue = req.updatedShuffleQueueSlotIds
                    appScope.launch {
                        if (!dateKey.isNullOrBlank()) {
                            runCatching {
                                settingsDataStore.markDailyIconRotated(
                                    todayDate = dateKey,
                                    remainingShuffleQueueSlotIds = remainingQueue
                                )
                            }
                        }
                        if (remainingQueue == null) {
                            runCatching {
                                settingsDataStore.consumeIconFromDailyShuffleQueue(req.target.slotId)
                            }
                        }
                        PickupLiveUpdateManager.syncLiveUpdateSync(applicationContext)
                    }
                }
            }
        }
    }

    private fun isTrackedForegroundActivity(activity: Activity): Boolean {
        return activity !is ScreenCaptureOcrActivity && activity !is WidgetLaunchBridgeActivity
    }

    override fun onCreate() {
        super.onCreate()
        // 启动兜底自愈与中断恢复检查全部调度到 IO 线程，消除冷启动主线程 PackageManager Binder IPC；
        // ensureValidLauncherIconEnabled 已在无冲突和修复两条分支均准确更新 cachedActiveStyle，无需再做一次冗余 63 次查询。
        appScope.launch(Dispatchers.IO) {
            try {
                runCatching { AppIconManager.ensureValidLauncherIconEnabled(applicationContext) }
                runCatching { LocalBackupManager.recoverInterruptedRestoreIfNeeded(applicationContext) }
            } finally {
                startupRecoveryDeferred.complete(Unit)
            }
            // 等待中断恢复完全落盘后再同步实况通知与打烊提醒，避免读到半恢复态
            runCatching { PickupLiveUpdateManager.syncLiveUpdateSync(applicationContext) }
            runCatching {
                io.github.mashirojkb.pickupcode.service.StationClosingReminderManager.syncClosingReminderSync(applicationContext)
            }
        }
        // Phase 6：注册全局前后台监听，确保每日自动换图标 / 手动换图标仅在应用完全退至后台后延迟 1.5s 无感执行
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityStarted(activity: Activity) {
                if (!isTrackedForegroundActivity(activity)) return
                startedForegroundActivityCount.incrementAndGet()
                isAppInForeground = true
                mainHandler.removeCallbacks(backgroundIconSwitchRunnable)
            }
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivityStopped(activity: Activity) {
                if (!isTrackedForegroundActivity(activity)) return
                val remaining = startedForegroundActivityCount.updateAndGet { (it - 1).coerceAtLeast(0) }
                if (remaining == 0) {
                    isAppInForeground = false
                    if (AppIconManager.getPendingIconSwitch() != null) {
                        mainHandler.removeCallbacks(backgroundIconSwitchRunnable)
                        mainHandler.postDelayed(backgroundIconSwitchRunnable, BACKGROUND_ICON_SWITCH_DELAY_MS)
                    }
                }
            }
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
        // 注册短信数据库 ContentObserver，配合 SMS_RECEIVED 广播实现秒级入库
        val observer = SmsContentObserver(applicationContext, repository)
        observer.register()
        smsContentObserver = observer
        // 创建实况通知与打烊提醒渠道（实际状态同步已在上方等待中断恢复完成后执行）
        PickupLiveUpdateManager.ensureNotificationChannel(applicationContext)
        io.github.mashirojkb.pickupcode.service.StationClosingReminderManager.ensureNotificationChannel(applicationContext)
        // Phase 7：动态监听息屏与解锁事件（零额外权限）：
        // - 息屏时切为非 ongoing 公开版静音重投，绕开 OriginOS 等 ROM 的锁屏拦截；
        // - 解锁回到亮屏时无缝恢复 ONGOING + FLAG_NO_CLEAR 常驻态，避免在亮屏通知栏被一键清除。
        runCatching {
            val screenStateReceiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    when (intent?.action) {
                        Intent.ACTION_SCREEN_OFF -> {
                            PickupLiveUpdateManager.repostForLockscreenOnScreenOffAsync(applicationContext)
                        }
                        Intent.ACTION_USER_PRESENT -> {
                            PickupLiveUpdateManager.restoreOngoingOnUnlockAsync(applicationContext)
                        }
                    }
                }
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            ContextCompat.registerReceiver(
                applicationContext,
                screenStateReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
        }
    }

    /**
     * 授予 READ_SMS 权限后确保短信内容观察者已完成注册
     */
    fun ensureSmsObserverRegistered() {
        val observer = smsContentObserver ?: SmsContentObserver(applicationContext, repository).also {
            smsContentObserver = it
        }
        observer.register()
    }

    companion object {
        private const val BACKGROUND_ICON_SWITCH_DELAY_MS = 1500L
    }
}
