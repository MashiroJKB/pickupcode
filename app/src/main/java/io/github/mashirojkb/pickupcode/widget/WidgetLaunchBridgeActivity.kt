package io.github.mashirojkb.pickupcode.widget

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.TaobaoDeepLinkLauncher
import io.github.mashirojkb.pickupcode.util.AppLocalizer

/**
 * 桌面小组件快捷入口轻量透明无动画桥接 Activity：
 * - 统一承接小组件点击的 PendingIntent.getActivity(...)，确保始终处于合法前台态拉起外部电商/快递 App，
 *   彻底绕开 Android 12+ / OriginOS / 澎湃 OS 对 BroadcastReceiver 后台拉起 Activity（BAL）的拦截；
 * - 针对拼多多等冷启动路由受限的 App 内置冷启动多级兜底，拉起后立即静默 finish 无残影。
 */
class WidgetLaunchBridgeActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val typeName = intent?.getStringExtra(EXTRA_IDENTITY_TYPE)
        val type = typeName?.let { runCatching { IdentityCodeType.valueOf(it) }.getOrNull() }
        if (type != null) {
            val lang = AppLocalizer.getCachedLanguage(this)
            TaobaoDeepLinkLauncher.launchIdentityCode(
                context = this,
                type = type,
                onFeedbackMessage = { msg ->
                    Toast.makeText(this, AppLocalizer.translate(msg, lang), Toast.LENGTH_SHORT).show()
                }
            )
            PickupWidgetProvider.notifyWidgetDataChanged(applicationContext)
        }
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    companion object {
        const val EXTRA_IDENTITY_TYPE = "extra_widget_identity_type"

        fun createLaunchIntent(context: Context, type: IdentityCodeType): Intent {
            return Intent(context, WidgetLaunchBridgeActivity::class.java).apply {
                putExtra(EXTRA_IDENTITY_TYPE, type.name)
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION
                )
            }
        }
    }
}
