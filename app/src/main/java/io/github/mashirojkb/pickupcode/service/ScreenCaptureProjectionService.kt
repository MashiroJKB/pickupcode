package io.github.mashirojkb.pickupcode.service

import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import io.github.mashirojkb.pickupcode.MainActivity
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.util.AppLocalizer
import io.github.mashirojkb.pickupcode.util.TempCaptureFileGuard
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 纯本地单帧截屏短时前台服务：
 * - 仅在用户主动点击「截屏识别取件码」控制中心磁贴并授权系统截屏后短暂启动；
 * - 抓取当前屏幕单帧图片写入私有缓存后立刻释放 MediaProjection 并退出，绝不常驻、绝不联网。
 */
class ScreenCaptureProjectionService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var captureThread: HandlerThread? = null
    private var captureHandler: Handler? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val handled = AtomicBoolean(false)
    private val isCapturing = AtomicBoolean(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED) ?: Activity.RESULT_CANCELED
        val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent?.getParcelableExtra(EXTRA_RESULT_DATA)
        }

        if (resultCode != Activity.RESULT_OK || resultData == null) {
            if (!isCapturing.get()) {
                stopSelf()
            }
            return START_NOT_STICKY
        }

        // 防重入：若已有截屏任务在运行，先完整释放旧资源避免 HandlerThread/ImageReader/VirtualDisplay 泄漏
        if (!isCapturing.compareAndSet(false, true)) {
            releaseCaptureResourcesOnly()
            isCapturing.set(true)
        }

        handled.set(false)
        if (!startShortForegroundNotification()) {
            cleanupAndStop()
            return START_NOT_STICKY
        }

        // 稍作等待，确保系统「开始录制或投射」弹窗彻底淡出后再抓取纯净目标画面
        mainHandler.postDelayed({
            captureSingleFrame(resultCode, resultData)
        }, 320L)

        return START_NOT_STICKY
    }

    private fun startShortForegroundNotification(): Boolean {
        return try {
            val lang = AppLocalizer.getCachedLanguage(this)
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    AppLocalizer.translate("截屏识别取件码", lang),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    setShowBadge(false)
                }
                nm.createNotificationChannel(ch)
            }
            val notification = NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_pickup_box)
                .setContentTitle(AppLocalizer.translate("正在截屏识别取件码…", lang))
                .setOngoing(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            true
        } catch (_: SecurityException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    private fun captureSingleFrame(resultCode: Int, resultData: Intent) {
        try {
            val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val projection = mpm.getMediaProjection(resultCode, resultData)
            if (projection == null) {
                notifyFailureAndFinish()
                return
            }
            mediaProjection = projection

            val metrics = resources.displayMetrics
            val width = metrics.widthPixels.coerceAtLeast(360)
            val height = metrics.heightPixels.coerceAtLeast(640)
            val densityDpi = metrics.densityDpi.coerceAtLeast(160)

            val thread = HandlerThread("pickup_qs_capture").apply { start() }
            captureThread = thread
            val bgHandler = Handler(thread.looper)
            captureHandler = bgHandler

            val projectionCallback = object : MediaProjection.Callback() {
                override fun onStop() {
                    if (handled.compareAndSet(false, true)) {
                        mainHandler.post { cleanupAndStop() }
                    }
                }
            }
            projection.registerCallback(projectionCallback, bgHandler)

            val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
            imageReader = reader

            reader.setOnImageAvailableListener({ r ->
                if (!handled.compareAndSet(false, true)) return@setOnImageAvailableListener
                var bitmap: Bitmap? = null
                try {
                    val image = r.acquireLatestImage()
                    if (image == null) {
                        handled.set(false)
                        return@setOnImageAvailableListener
                    }
                    image.use { img ->
                        val plane = img.planes[0]
                        val buffer = plane.buffer
                        val pixelStride = plane.pixelStride
                        val rowStride = plane.rowStride
                        val rowPadding = rowStride - pixelStride * width
                        val paddedBitmap = Bitmap.createBitmap(
                            width + rowPadding / pixelStride,
                            height,
                            Bitmap.Config.ARGB_8888
                        )
                        paddedBitmap.copyPixelsFromBuffer(buffer)
                        bitmap = if (rowPadding == 0) {
                            paddedBitmap
                        } else {
                            Bitmap.createBitmap(paddedBitmap, 0, 0, width, height).also {
                                paddedBitmap.recycle()
                            }
                        }
                    }

                    val captured = bitmap
                    if (captured == null) {
                        mainHandler.post { notifyFailureAndFinish() }
                        return@setOnImageAvailableListener
                    }

                    val cacheDir = File(cacheDir, "shared_images").apply { mkdirs() }
                    val outFile = File(cacheDir, "qs_capture_${System.currentTimeMillis()}.png")
                    FileOutputStream(outFile).use { fos ->
                        captured.compress(Bitmap.CompressFormat.PNG, 100, fos)
                    }
                    captured.recycle()

                    val uri = FileProvider.getUriForFile(
                        this@ScreenCaptureProjectionService,
                        "${packageName}.fileprovider",
                        outFile
                    )

                    mainHandler.post {
                        launchMainActivityForOcr(uri, outFile.absolutePath)
                        cleanupAndStop()
                    }
                } catch (_: Exception) {
                    bitmap?.recycle()
                    mainHandler.post { notifyFailureAndFinish() }
                }
            }, bgHandler)

            virtualDisplay = projection.createVirtualDisplay(
                "PickupCodeQuickCapture",
                width,
                height,
                densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                bgHandler
            )

            // 超时兜底保护，防止任何 ROM 异常导致前台服务挂起
            mainHandler.postDelayed({
                if (handled.compareAndSet(false, true)) {
                    notifyFailureAndFinish()
                }
            }, 3500L)
        } catch (_: Exception) {
            if (handled.compareAndSet(false, true)) {
                notifyFailureAndFinish()
            }
        }
    }

    private fun launchMainActivityForOcr(uri: android.net.Uri, tempFilePath: String) {
        val token = TempCaptureFileGuard.register(tempFilePath)
        val intent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_PROCESS_CAPTURED_SCREENSHOT
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(EXTRA_TEMP_CAPTURE_TOKEN, token)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        startActivity(intent)
    }

    private fun notifyFailureAndFinish() {
        val lang = AppLocalizer.getCachedLanguage(this)
        Toast.makeText(
            this,
            AppLocalizer.translate("截屏失败，请重试或改用相册导入", lang),
            Toast.LENGTH_SHORT
        ).show()
        cleanupAndStop()
    }

    private fun releaseCaptureResourcesOnly() {
        mainHandler.removeCallbacksAndMessages(null)
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { imageReader?.setOnImageAvailableListener(null, null) }
        runCatching { imageReader?.close() }
        imageReader = null
        runCatching { mediaProjection?.stop() }
        mediaProjection = null
        runCatching { captureThread?.quitSafely() }
        captureThread = null
        captureHandler = null
    }

    private fun cleanupAndStop() {
        releaseCaptureResourcesOnly()
        isCapturing.set(false)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        }
        stopSelf()
    }

    override fun onDestroy() {
        cleanupAndStop()
        super.onDestroy()
    }

    companion object {
        const val ACTION_PROCESS_CAPTURED_SCREENSHOT =
            "io.github.mashirojkb.pickupcode.action.PROCESS_CAPTURED_SCREENSHOT"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
        const val EXTRA_TEMP_CAPTURE_TOKEN = "extra_temp_capture_token"
        private const val CHANNEL_ID = "pickup_screen_capture_channel"
        private const val NOTIFICATION_ID = 37020
    }
}
