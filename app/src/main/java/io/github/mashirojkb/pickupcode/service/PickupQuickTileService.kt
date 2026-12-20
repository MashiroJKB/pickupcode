package io.github.mashirojkb.pickupcode.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.mashirojkb.pickupcode.MainActivity
import io.github.mashirojkb.pickupcode.util.AppShortcutsManager
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrHelper

/**
 * 下拉控制中心快捷磁贴（Quick Settings Tile）：
 * - full 版点击一键呼出本地离线截图识码；
 * - lite 版点击一键打开快速添加取件码。
 */
class PickupQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = if (ScreenshotOcrHelper.isSupported) "截图识码" else "添加取件码"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = "取件码"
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
