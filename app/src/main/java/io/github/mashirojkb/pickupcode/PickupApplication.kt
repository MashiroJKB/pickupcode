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
import io.github.mashirojkb.pickupcode.data.backup.RecoveryWriteBlockedException
import io.github.mashirojkb.pickupcode.data.backup.StartupRecoveryReport
import io.github.mashirojkb.pickupcode.data.backup.StartupRecoveryStatus
import io.github.mashirojkb.pickupcode.data.local.PickupDatabase
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.ProcessedSourceEntity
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    private val _startupRecoveryState = MutableStateFlow(
        StartupRecoveryReport(StartupRecoveryStatus.IDLE)
    )
    val startupRecoveryState: StateFlow<StartupRecoveryReport> = _startupRecoveryState.asStateFlow()

    /**
     * 供仓库写入、广播接收器、通知监听与备份预览在冷启动时等待中断恢复完成，
     * 避免并发入库先写入新数据后被后台恢复回滚覆盖。
     */
    suspend fun awaitStartupRecovery() {
        startupRecoveryDeferred.await()
    }

    /**
     * 当磁盘仍残留未完成的 PREPARING 回滚日志（冷启动回滚失败）时阻断一切新写库操作，
     * 避免用户新增或编辑的数据在下次重启重试恢复成功时被旧快照清空覆盖。
     */
    fun ensureWriteAllowed() {
        val current = _startupRecoveryState.value
        if (current.status == StartupRecoveryStatus.FAILED_LOCKED) {
            throw RecoveryWriteBlockedException(
                current.errorReason ?: "存在未完成的备份恢复快照，已暂停新写入以保护数据"
            )
        }
    }

    internal fun lockWritesAfterFailedRestore(reason: String) {
        _startupRecoveryState.value = StartupRecoveryReport(
            status = StartupRecoveryStatus.FAILED_LOCKED,
            errorReason = reason.ifBlank { "存在未完成的备份恢复快照，已暂停新写入以保护数据" }
        )
    }

    internal suspend fun syncPeripheralStatesSafe() {
        runCatching {
            io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider.notifyWidgetDataChangedSuspend(applicationContext)
        }
        runCatching { PickupLiveUpdateManager.syncLiveUpdateSync(applicationContext) }
        runCatching {
            io.github.mashirojkb.pickupcode.service.StationClosingReminderManager.syncClosingReminderSync(applicationContext)
        }
    }

    suspend fun retryStartupRecovery(): StartupRecoveryReport {
        val report = LocalBackupManager.recoverInterruptedRestoreReport(applicationContext)
        _startupRecoveryState.value = report
        if (report.status != StartupRecoveryStatus.FAILED_LOCKED) {
            runCatching { applyOneTimeV409DataRepairIfNeeded() }
        }
        if (report.status == StartupRecoveryStatus.IDLE) {
            syncPeripheralStatesSafe()
        }
        return report
    }

    suspend fun abandonPendingRecovery(): Result<Unit> {
        val result = LocalBackupManager.abandonPendingRecoveryJournal(applicationContext)
        if (result.isSuccess) {
            _startupRecoveryState.value = StartupRecoveryReport(StartupRecoveryStatus.IDLE)
            runCatching { applyOneTimeV409DataRepairIfNeeded() }
            syncPeripheralStatesSafe()
        }
        return result
    }

    private suspend fun applyOneTimeV409DataRepairIfNeeded() {
        if (settingsDataStore.isV409DataRepairApplied()) return
        repository.withIngestLockForStartupRecovery {
            val dao = database.pickupDao()
            database.withTransaction {
                dao.extendDismissedParcelTombstonesToPermanent(
                    kind = ProcessedSourceEntity.KIND_DISMISSED_PARCEL,
                    permanentExpiresAt = ProcessedSourceEntity.DISMISSED_PARCEL_PERMANENT_EXPIRES_AT
                )
                dao.markLegacyAutoArchivedSmsItems(PickupItemEntity.SOURCE_SMS)
            }
        }
        settingsDataStore.markV409DataRepairApplied()
    }

    val repository: PickupRepository by lazy {
        PickupRepository(
            pickupDao = database.pickupDao(),
            settingsDataStore = settingsDataStore,
            runInDbTransaction = { block -> database.withTransaction { block() } },
            awaitStartupRecovery = ::awaitStartupRecovery,
            ensureWriteAllowed = ::ensureWriteAllowed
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
        return activity !is ScreenCaptureOcrActivity &&
            activity !is ProcessTextPickupActivity &&
            activity !is WidgetLaunchBridgeActivity
    }

    override fun onCreate() {
        super.onCreate()
        // 启动兜底自愈与中断恢复检查全部调度到 IO 线程，消除冷启动主线程 PackageManager Binder IPC；
        // ensureValidLauncherIconEnabled 已在无冲突和修复两条分支均准确更新 cachedActiveStyle，无需再做一次冗余 63 次查询。
        appScope.launch(Dispatchers.IO) {
            var recoveryReport = StartupRecoveryReport(StartupRecoveryStatus.IDLE)
            try {
                runCatching { AppIconManager.ensureValidLauncherIconEnabled(applicationContext) }
                recoveryReport = runCatching {
                    LocalBackupManager.recoverInterruptedRestoreReport(applicationContext)
                }.getOrElse { err ->
                    StartupRecoveryReport(
                        status = StartupRecoveryStatus.FAILED_LOCKED,
                        errorReason = err.message ?: err.javaClass.simpleName
                    )
                }
                _startupRecoveryState.value = recoveryReport
                if (recoveryReport.status != StartupRecoveryStatus.FAILED_LOCKED) {
                    runCatching { applyOneTimeV409DataRepairIfNeeded() }
                }
            } finally {
                startupRecoveryDeferred.complete(Unit)
            }
            // 若中断恢复已完整刷新过全部外围状态（RECOVERED），跳过此处重复同步；
            // 若处于恢复失败保护态（FAILED_LOCKED），暂不触发外围同步，等待用户处理弹窗。
            if (recoveryReport.status == StartupRecoveryStatus.IDLE) {
                runCatching { PickupLiveUpdateManager.syncLiveUpdateSync(applicationContext) }
                runCatching {
                    io.github.mashirojkb.pickupcode.service.StationClosingReminderManager.syncClosingReminderSync(applicationContext)
                }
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
