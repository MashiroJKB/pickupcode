package io.github.mashirojkb.pickupcode.widget

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import io.github.mashirojkb.pickupcode.MainActivity
import io.github.mashirojkb.pickupcode.PickupApplication
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.service.StationClosingReminderManager
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.TaobaoDeepLinkLauncher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * 桌面小组件内部交互广播接收器（android:exported="false"）：
 * 仅接收本应用通过显式 PendingIntent 下发的条目点击与快捷入口回退广播，
 * 避免 exported AppWidgetProvider 暴露自定义广播动作被第三方应用伪造触发。
 */
class PickupWidgetActionReceiver : BroadcastReceiver() {

    private fun handleShortcutLaunchBroadcast(
        context: Context,
        type: IdentityCodeType
    ) {
        val appContext = context.applicationContext
        var hadFallbackToast = false
        TaobaoDeepLinkLauncher.launchIdentityCode(
            context = appContext,
            type = type,
            onFeedbackMessage = { msg ->
                hadFallbackToast = true
                Toast.makeText(appContext, msg, Toast.LENGTH_SHORT).show()
            }
        )
        if (!hadFallbackToast) {
            val pendingResult = goAsync()
            PickupWidgetProvider.widgetRefreshScope.launch {
                try {
                    PickupWidgetProvider.notifyWidgetDataChangedSuspend(appContext)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        when (action) {
            PickupWidgetProvider.ACTION_LAUNCH_CAINIAO_APP ->
                handleShortcutLaunchBroadcast(context, IdentityCodeType.CAINIAO_APP)
            PickupWidgetProvider.ACTION_LAUNCH_CAINIAO ->
                handleShortcutLaunchBroadcast(context, IdentityCodeType.CAINIAO)
            PickupWidgetProvider.ACTION_LAUNCH_TAOBAO ->
                handleShortcutLaunchBroadcast(context, IdentityCodeType.TAOBAO)
            PickupWidgetProvider.ACTION_LAUNCH_PINDUODUO ->
                handleShortcutLaunchBroadcast(context, IdentityCodeType.PINDUODUO)
            PickupWidgetProvider.ACTION_LAUNCH_JD ->
                handleShortcutLaunchBroadcast(context, IdentityCodeType.JD)
            PickupWidgetProvider.ACTION_LAUNCH_JD_ORDER ->
                handleShortcutLaunchBroadcast(context, IdentityCodeType.JD_ORDER)
            PickupWidgetProvider.ACTION_LAUNCH_DOUYIN ->
                handleShortcutLaunchBroadcast(context, IdentityCodeType.DOUYIN)
            PickupWidgetProvider.ACTION_LAUNCH_IDENTITY -> {
                val typeName = intent.getStringExtra(PickupWidgetProvider.EXTRA_IDENTITY_TYPE)
                val type = typeName?.let { runCatching { IdentityCodeType.valueOf(it) }.getOrNull() }
                if (type != null) {
                    handleShortcutLaunchBroadcast(context, type)
                }
            }

            PickupWidgetProvider.ACTION_ITEM_CLICK -> {
                val appContext = context.applicationContext
                val itemId = intent.getLongExtra(PickupWidgetProvider.EXTRA_ITEM_ID, -1L)
                val isMarkDone = intent.getBooleanExtra(PickupWidgetProvider.EXTRA_MARK_DONE, false)
                if (isMarkDone && itemId > 0L) {
                    val app = appContext as? PickupApplication ?: return
                    val pendingResult = goAsync()
                    PickupWidgetProvider.widgetRefreshScope.launch {
                        try {
                            app.repository.confirmPickedUpBatch(listOf(itemId))
                            PickupWidgetProvider.notifyWidgetDataChangedSuspend(appContext)
                            PickupLiveUpdateManager.syncLiveUpdateSync(appContext)
                            StationClosingReminderManager.syncClosingReminderSync(appContext)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                        } finally {
                            pendingResult.finish()
                        }
                    }
                } else {
                    val openIntent = Intent(appContext, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    try {
                        appContext.startActivity(openIntent)
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }
}
