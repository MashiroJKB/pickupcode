package io.github.mashirojkb.pickupcode.service

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.ScreenCaptureOcrActivity
import io.github.mashirojkb.pickupcode.util.AppLocalizer

/**
 * 控制中心快捷磁贴：截屏识别取件码
 * - 点击后收起控制中心，通过透明中转页调起系统单帧截屏（MediaProjection）并立即交由本地离线 RapidOCR 识别入库。
 * - 与「相册导入取件码」共用左立面「34」条形码单色快递盒图标。
 */
class ScreenCaptureQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        val lang = AppLocalizer.getCachedLanguage(this)
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            icon = Icon.createWithResource(this@ScreenCaptureQuickTileService, R.drawable.ic_qs_pickup_box_34)
            label = AppLocalizer.translate("截屏识别取件码", lang)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                subtitle = AppLocalizer.translate("取件码", lang)
            }
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, ScreenCaptureOcrActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NO_ANIMATION
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                3702,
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
