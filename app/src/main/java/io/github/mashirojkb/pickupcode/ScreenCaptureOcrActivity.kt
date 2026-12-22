package io.github.mashirojkb.pickupcode

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import io.github.mashirojkb.pickupcode.service.ScreenCaptureProjectionService
import io.github.mashirojkb.pickupcode.util.AppLocalizer
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrHelper

/**
 * 透明无界面中转页：承接控制中心「截屏识别取件码」磁贴点击，请求系统单帧截屏后立刻退出不遮挡原界面。
 */
class ScreenCaptureOcrActivity : ComponentActivity() {

    private val capturePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            val serviceIntent = Intent(this, ScreenCaptureProjectionService::class.java).apply {
                putExtra(ScreenCaptureProjectionService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenCaptureProjectionService.EXTRA_RESULT_DATA, data)
            }
            ContextCompat.startForegroundService(this, serviceIntent)
        }
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!ScreenshotOcrHelper.isSupported) {
            val lang = AppLocalizer.getCachedLanguage(this)
            Toast.makeText(
                this,
                AppLocalizer.translate("轻量版不含离线截图识别，请安装完整版", lang),
                Toast.LENGTH_SHORT
            ).show()
            finish()
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
            return
        }
        ScreenshotOcrHelper.warmupAsync(this)
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        if (mpm == null) {
            finish()
            return
        }
        capturePermissionLauncher.launch(mpm.createScreenCaptureIntent())
    }
}
