package io.github.mashirojkb.pickupcode.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.mashirojkb.pickupcode.util.AppIconManager

/**
 * 覆盖升级自愈广播接收器：
 * 在应用包被替换（ACTION_MY_PACKAGE_REPLACED）后自动校验桌面入口槽位，
 * 若检测到无有效启用图标或当前启用的是已弃用槽位，立即恢复默认入口 .LauncherDefault，
 * 避免升级后桌面图标消失。
 */
class PackageReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        AppIconManager.ensureValidLauncherIconEnabled(context.applicationContext)
    }
}
