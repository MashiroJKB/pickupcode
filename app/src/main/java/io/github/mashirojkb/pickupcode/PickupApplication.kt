package io.github.mashirojkb.pickupcode

import android.app.Application
import io.github.mashirojkb.pickupcode.data.local.PickupDatabase
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.repository.PickupRepository
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.service.SmsContentObserver

class PickupApplication : Application() {

    val database: PickupDatabase by lazy {
        PickupDatabase.getInstance(this)
    }

    val settingsDataStore: SettingsDataStore by lazy {
        SettingsDataStore(this)
    }

    val repository: PickupRepository by lazy {
        PickupRepository(
            pickupDao = database.pickupDao(),
            settingsDataStore = settingsDataStore
        )
    }

    private var smsContentObserver: SmsContentObserver? = null

    override fun onCreate() {
        super.onCreate()
        // 注册短信数据库 ContentObserver，配合 SMS_RECEIVED 广播实现秒级入库
        val observer = SmsContentObserver(applicationContext, repository)
        observer.register()
        smsContentObserver = observer

        // 创建实况通知渠道并确保每日定时闹钟就绪（零常驻后台服务）
        PickupLiveUpdateManager.ensureNotificationChannel(applicationContext)
        PickupLiveUpdateManager.syncLiveUpdateAsync(applicationContext)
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
}
