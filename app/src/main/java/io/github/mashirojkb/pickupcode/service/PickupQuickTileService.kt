package io.github.mashirojkb.pickupcode.service

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.mashirojkb.pickupcode.MainActivity
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.util.AppLocalizer
import io.github.mashirojkb.pickupcode.util.AppShortcutsManager
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrHelper

/**
 * 控制中心快捷磁贴：相册导入取件码
 * - 保留原类名以兼容已固定磁贴的用户，图标统一采用无顶面缺口 + 左立面「34」条形码单色图标。
 * - 完整版直接拉起系统相册选图器进行离线 OCR 识别；轻量版优雅降级至快速添加取件码。
 */
class PickupQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val lang = AppLocalizer.getCachedLanguage(this)
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            icon = Icon.createWithResource(this@PickupQuickTileService, R.drawable.ic_qs_pickup_box_34)
            label = AppLocalizer.translate("相册导入取件码", lang)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = AppLocalizer.translate("取件码", lang)
            }
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val action = if (ScreenshotOcrHelper.isSupported) {
            AppShortcutsManager.ACTION_SHORTCUT_OCR
        } else {
            AppShortcutsManager.ACTION_SHORTCUT_QUICK_ADD
        }
        val intent = Intent(this, MainActivity::class.java).apply {
            this.action = action
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                3701,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
