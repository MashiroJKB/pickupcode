package io.github.mashirojkb.pickupcode.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.media.ImageReader
import android.app.Activity
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.Surface
import android.view.TextureView
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.photo.PhotoFindHit
import io.github.mashirojkb.pickupcode.data.photo.PhotoFindTarget
import io.github.mashirojkb.pickupcode.data.photo.PhotoFindTextUtil
import io.github.mashirojkb.pickupcode.ocr.PhotoFindScannerProvider
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val MAX_CAPTURE_COUNT = 8

/**
 * 拍照找件：应用内连续拍照页（camera2，零新依赖、全本地离线）。
 * - 顶部展示待取码勾选面板，默认全选；仅把勾选的码交给 OCR 匹配，收敛救援算力；
 * - 最多连续拍 8 张货架实拍，照片仅临时保存于 cacheDir/photofind/，不写入系统相册；
 * - 拍一张即扫一张：每落盘一张即在后台串行识别该张；一旦命中任一目标，立即在对应照片上
 *   框出取件码位置并暂停后续扫描，待用户确认「已取，继续」后再恢复队列；
 * - 点击「开始找件」时把已完成的命中交给结果页，未命中目标由结果页按完整批次补扫。
 */
@Composable
fun PhotoCaptureScreen(
    pendingItems: List<PickupItemEntity>,
    onClose: () -> Unit,
    onCaptured: (
        List<Uri>,
        Set<Long>,
        List<PhotoFindHit>,
        Set<Uri>,
        Long
    ) -> Unit,
    onConfirmPickedUp: (List<Long>) -> Unit,
    onFeedbackMessage: (String) -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cameraDir = remember(context) {
        File(context.cacheDir, "photofind").apply {
            if (exists()) listFiles()?.forEach { runCatching { it.delete() } }
            else mkdirs()
        }
    }
    var capturedFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    val activePending = remember(pendingItems) { pendingItems.filterNot { it.isPickedUp } }
    var selectedIds by remember(activePending) {
        mutableStateOf(activePending.map { it.id }.toSet())
    }
    var hasCameraPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var cameraError by remember { mutableStateOf<String?>(null) }
    var previewAspect by remember { mutableStateOf<Float?>(null) }
    var isCapturing by remember { mutableStateOf(false) }
    val latestCaptured by rememberUpdatedState(capturedFiles)

    // 拍一张即扫一张：所有已拍照片按顺序进入串行队列，避免并发抢 RapidOCR 全局锁
    val scanner = remember { PhotoFindScannerProvider.scanner }
    val liveQueue = remember { ConcurrentLinkedQueue<File>() }
    var liveHits by remember { mutableStateOf<List<PhotoFindHit>>(emptyList()) }
    var completedFiles by remember { mutableStateOf<Set<File>>(emptySet()) }
    var liveProgress by remember { mutableStateOf<String?>(null) }
    var liveElapsedMillis by remember { mutableLongStateOf(0L) }
    var liveScanJob by remember { mutableStateOf<Job?>(null) }
    // 命中一个即暂停：在对应照片上框出取件码位置，待用户确认已取后再继续后续扫描
    var pausedHit by remember { mutableStateOf<PhotoFindHit?>(null) }
    var pausedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val pausedImageBitmap = remember(pausedBitmap) { pausedBitmap?.asImageBitmap() }
    val pendingShowcase = remember { mutableListOf<PhotoFindHit>() }
    var skippedTails by remember { mutableStateOf<Set<String>>(emptySet()) }
    val latestSelectedIds by rememberUpdatedState(selectedIds)
    val latestActivePending by rememberUpdatedState(activePending)
    val latestLiveHits by rememberUpdatedState(liveHits)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            onFeedbackMessage("需要相机权限才能拍照找件")
        }
    }

    val controller = remember(context) { ShelfCameraController(context) }
    DisposableEffect(controller) {
        onDispose {
            liveScanJob?.cancel()
            controller.close()
        }
    }

    fun uriForFile(file: File): Uri? = runCatching {
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()

    fun selectedTargets(excludeHitTails: Set<String> = emptySet()): List<PhotoFindTarget> =
        PhotoFindTextUtil.normalizeTargets(
            latestActivePending.filter { it.id in latestSelectedIds }.map { it.id to it.code }
        ).filterNot { it.tail.uppercase() in excludeHitTails }

    /** 在拍照页弹出命中照片并在 OCR 框位置标注，等待用户确认已取 */
    fun showPausedHit(hit: PhotoFindHit) {
        pausedHit = hit
        val file = capturedFiles.getOrNull(hit.photoIndex)
        if (file == null) {
            val old = pausedBitmap
            pausedBitmap = null
            old?.recycle()
            return
        }
        scope.launch(Dispatchers.IO) {
            val decoded = runCatching {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, _, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            }.getOrNull()
            withContext(Dispatchers.Main) {
                if (pausedHit?.target?.tail?.uppercase() != hit.target.tail.uppercase()) {
                    decoded?.recycle()
                    return@withContext
                }
                val previous = pausedBitmap
                pausedBitmap = decoded
                if (previous !== decoded) previous?.recycle()
            }
        }
    }

    fun clearPausedHit() {
        pausedHit = null
        val previous = pausedBitmap
        pausedBitmap = null
        previous?.recycle()
    }

    /** 每落盘一张即入队，后台按队列串行识别；命中任一目标即暂停，待用户取件后继续 */
    fun startLiveScan() {
        if (liveScanJob?.isActive == true || pausedHit != null) return
        liveScanJob = scope.launch(Dispatchers.Default) {
            val self = coroutineContext[Job]
            var pauseRequested = false
            try {
                while (isActive && !pauseRequested) {
                    val nextFile = liveQueue.poll() ?: break
                    // 队列中的照片可能已被用户删除；索引按当前列表实时计算，避免缩略图删除后错位
                    val state = withContext(Dispatchers.Main) {
                        val idx = capturedFiles.indexOf(nextFile)
                        val excluded = liveHits.map { it.target.tail.uppercase() }.toSet() +
                            skippedTails
                        Triple(idx, selectedTargets(excluded), uriForFile(nextFile))
                    }
                    val (photoIndex, remaining, uri) = state
                    if (photoIndex < 0) continue
                    if (remaining.isEmpty()) {
                        withContext(Dispatchers.Main) {
                            liveProgress = null
                            while (liveQueue.poll() != null) Unit
                        }
                        break
                    }
                    if (uri == null) continue
                    withContext(Dispatchers.Main) { liveProgress = "正在识别第 ${photoIndex + 1} 张…" }
                    val result = scanner.scan(context, listOf(uri), remaining, onProgress = {}, onIncremental = {})
                    withContext(Dispatchers.Main) {
                        val currentIndex = capturedFiles.indexOf(nextFile)
                        if (currentIndex >= 0) {
                            val selectedTails = selectedTargets(skippedTails)
                                .map { it.tail.uppercase() }.toSet()
                            val incoming = result.hits.filter { it.target.tail.uppercase() in selectedTails }
                                .map { it.copy(photoIndex = currentIndex) }
                            val merged = (liveHits + incoming)
                                .groupBy { it.target.tail.uppercase() }
                                .mapNotNull { group -> group.value.maxByOrNull { it.confidence } }
                            liveHits = merged
                            completedFiles = completedFiles + nextFile
                            liveElapsedMillis += result.elapsedMillis
                            if (incoming.isNotEmpty() && pausedHit == null) {
                                pendingShowcase.addAll(incoming.sortedByDescending { it.confidence })
                                showPausedHit(pendingShowcase.removeAt(0))
                                pauseRequested = true
                            }
                        }
                        liveProgress = null
                    }
                }
            } catch (_: CancellationException) {
                // 离开拍照页或进入结果页时正常终止
            } catch (ex: Exception) {
                android.util.Log.w("PhotoFindLive", "拍一张即扫一张失败", ex)
                withContext(Dispatchers.Main) { liveProgress = null }
            } finally {
                if (liveScanJob === self) liveScanJob = null
            }
        }
    }

    /** 每落盘一张即入队 */
    fun enqueueLiveScan(file: File) {
        liveQueue.offer(file)
        startLiveScan()
    }

    /** 逐个展示本批命中；全部处理完毕后再恢复扫描队列 */
    fun advanceShowcase() {
        if (pausedHit != null) return
        while (pendingShowcase.isNotEmpty() &&
            pendingShowcase.first().target.tail.uppercase() in skippedTails
        ) {
            pendingShowcase.removeAt(0)
        }
        if (pendingShowcase.isEmpty()) {
            val selectedTails = selectedTargets().map { it.tail.uppercase() }.toSet()
            val unshown = liveHits.filter {
                it.target.tail.uppercase() in selectedTails &&
                    it.target.tail.uppercase() !in skippedTails
            }
            pendingShowcase.addAll(unshown.sortedBy { it.photoIndex })
        }
        if (pendingShowcase.isNotEmpty()) {
            showPausedHit(pendingShowcase.removeAt(0))
            return
        }
        startLiveScan()
    }

    fun captureOne() {
        if (isCapturing || capturedFiles.size >= MAX_CAPTURE_COUNT) return
        isCapturing = true
        controller.takePicture(
            onError = { msg ->
                isCapturing = false
                if (msg == "相机尚未就绪，请稍候") {
                    cameraError = null
                    onFeedbackMessage("相机正在重启，请再点一次快门")
                } else {
                    cameraError = msg
                }
            }
        )
    }

    // 相机 JPEG 回调：按设备方向旋转后临时落盘
    DisposableEffect(controller, cameraDir) {
        controller.onReady = {
            cameraError = null
            isCapturing = false
        }
        controller.onJpeg = { bytes ->
            val rotation = controller.rotationDegrees()
            scope.launch(Dispatchers.IO) {
                val currentCount = latestCaptured.size
                if (currentCount >= MAX_CAPTURE_COUNT) return@launch
                val file = File(cameraDir, "photofind_${System.currentTimeMillis()}_${currentCount}.jpg")
                val ok = runCatching { saveRotatedJpeg(bytes, file, rotation) }.getOrDefault(false)
                withContext(Dispatchers.Main) {
                    isCapturing = false
                    if (ok) {
                        capturedFiles = capturedFiles + file
                        enqueueLiveScan(file)
                    } else {
                        onFeedbackMessage("照片保存失败，请重试")
                    }
                }
            }
        }
        onDispose {
            controller.onJpeg = null
            controller.onReady = null
        }
    }

    // 仅可调试构建：供 ADB 注入样本照片验证「拍一张即扫一张」队列，Release 构建不触发
    if (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0) {
        val debugLivePhotos = remember {
            (context as? Activity)?.intent?.getStringExtra("photofind_live_debug")
        }
        LaunchedEffect(debugLivePhotos) {
            if (!debugLivePhotos.isNullOrBlank()) {
                val sources = debugLivePhotos.split(',')
                    .mapNotNull { path -> java.io.File(path.trim()).takeIf { it.exists() } }
                sources.forEachIndexed { idx, src ->
                    val dst = java.io.File(cameraDir, "debug_live_${idx}_${src.name}")
                    if (runCatching { src.copyTo(dst, overwrite = true) }.isSuccess) {
                        capturedFiles = capturedFiles + dst
                        enqueueLiveScan(dst)
                    }
                }
            }
        }
    }

    // 勾选变化后：已拍完成的照片按新勾选集入队补扫，队列内仍会剔除已命中目标，不重复算力
    LaunchedEffect(selectedIds) {
        // 待展示命中优先于重新入队，避免「已取」后勾选变化抢先启动扫描而漏弹同张照片的其它命中
        if (pausedHit != null || pendingShowcase.isNotEmpty()) return@LaunchedEffect
        val excluded = latestLiveHits.map { it.target.tail.uppercase() }.toSet() + skippedTails
        if (selectedTargets(excluded).isEmpty()) return@LaunchedEffect
        completedFiles.forEach { enqueueLiveScan(it) }
    }

    val selectedTailSet = remember(selectedIds, activePending) {
        PhotoFindTextUtil.normalizeTargets(
            activePending.filter { it.id in selectedIds }.map { it.id to it.code }
        ).map { it.tail.uppercase() }.toSet()
    }
    val activeLiveHits = remember(liveHits, selectedTailSet) {
        liveHits.filter { it.target.tail.uppercase() in selectedTailSet }
    }
    val allSelectedHit = selectedTailSet.isNotEmpty() && activeLiveHits.size >= selectedTailSet.size

    Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (hasCameraPermission) {
                val textureListener = remember(controller) {
                    object : TextureView.SurfaceTextureListener {
                        var view: TextureView? = null

                        /**
                         * TextureView 配合 Camera2 时，相机服务已按屏幕方向输出旋转后的缓冲；
                         * 预览视图只用 aspectRatio 约束为同比例并重置矩阵，避免二次旋转或拉伸。
                         */
                        fun refreshTransform() {
                            val tv = view ?: return
                            Handler(Looper.getMainLooper()).post {
                                if (tv.width > 0 && tv.height > 0) tv.setTransform(Matrix())
                            }
                        }

                        override fun onSurfaceTextureAvailable(
                            surfaceTexture: SurfaceTexture, width: Int, height: Int
                        ) {
                            android.util.Log.w("PhotoFindCamera", "surfaceTextureAvailable ${width}x${height}")
                            val config = controller.resolveConfig()
                            if (config == null) {
                                cameraError = "未找到可用摄像头"
                                return
                            }
                            surfaceTexture.setDefaultBufferSize(config.previewWidth, config.previewHeight)
                            val degrees = controller.rotationDegrees()
                            previewAspect = if (degrees % 180 != 0) {
                                config.previewHeight.toFloat() / config.previewWidth
                            } else {
                                config.previewWidth.toFloat() / config.previewHeight
                            }
                            controller.open(Surface(surfaceTexture), config) { error ->
                                android.util.Log.w("PhotoFindCamera", "open error: $error")
                                Handler(Looper.getMainLooper()).post { cameraError = error }
                            }
                            refreshTransform()
                        }

                        override fun onSurfaceTextureSizeChanged(
                            surfaceTexture: SurfaceTexture, width: Int, height: Int
                        ) {
                            refreshTransform()
                        }

                        override fun onSurfaceTextureDestroyed(surfaceTexture: SurfaceTexture): Boolean {
                            android.util.Log.w("PhotoFindCamera", "surfaceTextureDestroyed")
                            controller.releaseSurfaceCamera()
                            return true
                        }

                        override fun onSurfaceTextureUpdated(surfaceTexture: SurfaceTexture) = Unit
                    }
                }
                AndroidView(
                    factory = { ctx ->
                        TextureView(ctx).apply {
                            surfaceTextureListener = textureListener
                            textureListener.view = this
                        }
                    },
                    update = { tv ->
                        textureListener.view = tv
                        textureListener.refreshTransform()
                    },
                    onRelease = { view ->
                        android.util.Log.w("PhotoFindCamera", "AndroidView onRelease")
                        view.surfaceTextureListener = null
                        controller.releaseSurfaceCamera()
                    },
                    modifier = previewAspect?.let { aspect ->
                        Modifier.fillMaxWidth().aspectRatio(aspect).align(Alignment.Center)
                    } ?: Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color(0xFF11151C)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "拍照找件需要使用相机",
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "照片仅临时保存于本机，不写入相册、不联网",
                            color = Color.White.copy(alpha = 0.65f),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(18.dp))
                        androidx.compose.material3.Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                        ) {
                            Text("开启相机权限")
                        }
                    }
                }
            }

            // 顶部渐变信息条
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable { onClose() }
                    ) {
                        Icon(
                            imageVector = AppIcons.Close,
                            contentDescription = "返回",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "拍照找件",
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "连续拍摄货架 / 包裹面单，最多 ${MAX_CAPTURE_COUNT} 张",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 11.sp
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${capturedFiles.size} / $MAX_CAPTURE_COUNT",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // 顶部待取码勾选面板：只把勾选的码作为 OCR 匹配目标，减少无关救援算力
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 106.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.54f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                PendingCodeSelector(
                    pendingItems = activePending,
                    selectedIds = selectedIds,
                    onToggle = { id ->
                        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
                    },
                    onToggleAll = { selectAll ->
                        selectedIds = if (selectAll) activePending.map { it.id }.toSet() else emptySet()
                    },
                    darkOverlay = true
                )
            }

            if (cameraError != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = cameraError.orEmpty(),
                        color = Color.White,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // 底部控制区
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                if (liveProgress != null || activeLiveHits.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = when {
                                allSelectedHit -> "已全部命中 ${activeLiveHits.size}/${selectedTailSet.size}，可直接点「开始找件」"
                                liveProgress != null -> "$liveProgress · 已命中 ${activeLiveHits.size}/${selectedTailSet.size}"
                                else -> "已命中 ${activeLiveHits.size}/${selectedTailSet.size}"
                            },
                            color = if (allSelectedHit) Color(0xFF7EE2A8) else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (activeLiveHits.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = activeLiveHits.map { it.target.tail }.sorted().joinToString("  "),
                                color = Color(0xFFB7F5D0),
                                fontSize = 12.sp
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (capturedFiles.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        capturedFiles.forEachIndexed { index, file ->
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                            ) {
                                CapturedThumbnail(
                                    file = file,
                                    contentDescription = "第 ${index + 1} 张照片"
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.65f))
                                        .clickable {
                                            runCatching { file.delete() }
                                            capturedFiles = capturedFiles.filterNot { it == file }
                                            completedFiles = completedFiles - file
                                            if (pausedHit?.photoIndex == index) clearPausedHit()
                                            pendingShowcase.removeAll { it.photoIndex == index }
                                            for (i in pendingShowcase.indices) {
                                                if (pendingShowcase[i].photoIndex > index) {
                                                    pendingShowcase[i] = pendingShowcase[i]
                                                        .copy(photoIndex = pendingShowcase[i].photoIndex - 1)
                                                }
                                            }
                                            liveHits = liveHits
                                                .filterNot { it.photoIndex == index }
                                                .map { hit ->
                                                    if (hit.photoIndex > index) {
                                                        hit.copy(photoIndex = hit.photoIndex - 1)
                                                    } else hit
                                                }
                                        }
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Close,
                                        contentDescription = "删除第 ${index + 1} 张",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(
                        enabled = capturedFiles.isNotEmpty(),
                        onClick = {
                            liveScanJob?.cancel()
                            liveScanJob = null
                            liveQueue.clear()
                            pendingShowcase.clear()
                            clearPausedHit()
                            skippedTails = emptySet()
                            capturedFiles.forEach { runCatching { it.delete() } }
                            capturedFiles = emptyList()
                            completedFiles = emptySet()
                            liveHits = emptyList()
                            liveElapsedMillis = 0L
                            liveProgress = null
                        }
                    ) {
                        Text("清空", color = Color.White)
                    }
                    Spacer(Modifier.weight(1f))
                    // 快门按钮
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(3.dp, Color.White, CircleShape)
                            .clickable(enabled = hasCameraPermission && capturedFiles.size < MAX_CAPTURE_COUNT && !isCapturing) {
                                captureOne()
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(
                                    if (capturedFiles.size >= MAX_CAPTURE_COUNT) Color.Gray
                                    else Color.White.copy(alpha = if (isCapturing) 0.55f else 0.95f)
                                )
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        enabled = capturedFiles.isNotEmpty() && selectedIds.isNotEmpty(),
                        onClick = {
                            // 进入结果页前停止实时队列；未命中目标由结果页按完整批次补扫
                            liveScanJob?.cancel()
                            liveScanJob = null
                            liveQueue.clear()
                            pendingShowcase.clear()
                            clearPausedHit()
                            val uris = capturedFiles.mapNotNull { uriForFile(it) }
                            val completedUris = completedFiles.mapNotNull { uriForFile(it) }.toSet()
                            if (uris.isEmpty()) {
                                onFeedbackMessage("照片已失效，请重新拍摄")
                            } else {
                                onCaptured(uris, selectedIds, activeLiveHits, completedUris, liveElapsedMillis)
                            }
                        }
                    ) {
                        Text(
                            text = if (capturedFiles.isEmpty()) "开始找件"
                            else "开始找件 (${capturedFiles.size})",
                            color = if (capturedFiles.isEmpty() || selectedIds.isEmpty()) {
                                Color.White.copy(alpha = 0.45f)
                            } else Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (selectedIds.isEmpty()) {
                        "请先在上方勾选至少 1 个待取码"
                    } else if (allSelectedHit) {
                        "全部勾选码已命中，无需继续拍照"
                    } else {
                        "命中一个即框出位置并暂停 · 取件后点「已取，继续扫描」"
                    },
                    color = Color.White.copy(alpha = 0.62f),
                    fontSize = 11.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            // 命中暂停覆盖层：在对应照片上框出取件码位置，待用户取件后再恢复后续扫描
            val hit = pausedHit
            if (hit != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.88f))
                        .clickable(interactionSource = null, indication = null) {}
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF16191E))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "已找到取件码",
                            color = Color(0xFFB7F5D0),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = hit.target.code,
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "第 ${hit.photoIndex + 1} 张 · 红框为包裹标签位置 · 置信 ${"%.2f".format(hit.confidence)}",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        val bmp = pausedBitmap
                        val img = pausedImageBitmap
                        if (img != null && bmp != null && bmp.width > 0 && bmp.height > 0) {
                            val box = hit.box
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .aspectRatio(bmp.width.toFloat() / bmp.height)
                            ) {
                                Image(
                                    bitmap = img,
                                    contentDescription = "命中照片",
                                    contentScale = ContentScale.FillBounds,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val sx = size.width / bmp.width
                                    val sy = size.height / bmp.height
                                    drawRect(
                                        color = Color(0xFFFF3B30),
                                        topLeft = Offset(box[0] * sx, box[1] * sy),
                                        size = Size((box[2] - box[0]) * sx, (box[3] - box[1]) * sy),
                                        style = Stroke(width = 3.dp.toPx())
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.Black.copy(alpha = 0.4f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("正在加载命中照片…", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                modifier = Modifier.weight(1.25f),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                onClick = {
                                    onConfirmPickedUp(listOf(hit.target.itemId))
                                    liveHits = liveHits.filterNot {
                                        it.target.tail.uppercase() == hit.target.tail.uppercase()
                                    }
                                    skippedTails = skippedTails + hit.target.tail.uppercase()
                                    clearPausedHit()
                                    advanceShowcase()
                                }
                            ) {
                                Text("已取，继续扫描", fontSize = 13.sp)
                            }
                            TextButton(
                                modifier = Modifier.weight(0.9f),
                                contentPadding = PaddingValues(horizontal = 4.dp),
                                onClick = {
                                    skippedTails = skippedTails + hit.target.tail.uppercase()
                                    clearPausedHit()
                                    advanceShowcase()
                                }
                            ) {
                                Text("暂未取，跳过", color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class CameraConfig(
    val cameraId: String,
    val sensorOrientation: Int,
    val previewWidth: Int,
    val previewHeight: Int,
    val pictureWidth: Int,
    val pictureHeight: Int,
    val distortionMode: Int,
    val equiv35mm: Float
)

private class ShelfCameraController(private val context: Context) {

    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val handlerThread = HandlerThread("PhotoFindCamera").apply { start() }
    private val handler = Handler(handlerThread.looper)
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var imageReader: ImageReader? = null
    private var pendingPreviewSurface: Surface? = null
    private var sensorOrientation: Int = 90
    private var distortionMode: Int = CameraMetadata.DISTORTION_CORRECTION_MODE_OFF
    private var closed = false

    var onJpeg: ((ByteArray) -> Unit)? = null
    var onReady: (() -> Unit)? = null

    /**
     * 选择主摄（35mm 等效焦距最接近 27mm，避开超广角/长焦），并让预览与拍照输出
     * 统一 16:9 原生比例；同时开启硬件级镜头畸变矫正，消除货架近距离拍摄的桶形畸变与拉伸。
     */
    fun resolveConfig(): CameraConfig? {
        val backIds = cameraManager.cameraIdList.filter { id ->
            cameraManager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        }
        val candidates = backIds.ifEmpty { cameraManager.cameraIdList.toList() }
        if (candidates.isEmpty()) return null
        val scored = candidates.mapNotNull { id ->
            val chars = cameraManager.getCameraCharacteristics(id)
            val sensorW = chars.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)?.width ?: 6f
            val focals = chars.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                ?.toList().orEmpty()
            // 逻辑多摄可能同时列出超广角与主摄焦距：取最接近 27mm 的一档，
            // 并对多焦段逻辑摄像头加轻微惩罚，优先选物理主摄避免不同 ROM 的预览兼容问题
            val equiv35 = focals.map { it / sensorW * 36f }.minByOrNull { abs(it - 27f) } ?: 27f
            val lensPenalty = if (focals.size > 1) 0.5f * (focals.size - 1) else 0f
            val map = chars.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP) ?: return@mapNotNull null
            val previewSizes = map.getOutputSizes(SurfaceTexture::class.java)
                ?.filter { it.width in 640..1920 && it.height >= 480 }.orEmpty()
            if (previewSizes.isEmpty()) return@mapNotNull null
            val targetAspect = 16f / 9f
            val preview = previewSizes.minWithOrNull(
                compareBy<android.util.Size> { kotlin.math.abs(it.width.toFloat() / it.height - targetAspect) }
                    .thenByDescending { it.width.toLong() * it.height }
            ) ?: return@mapNotNull null
            val previewAspect = preview.width.toFloat() / preview.height
            val picture = map.getOutputSizes(ImageFormat.JPEG)
                ?.filter { it.width <= 2560 && it.height <= 1920 && it.width >= 640 && it.height >= 480 }
                ?.minWithOrNull(
                    compareBy<android.util.Size> { kotlin.math.abs(it.width.toFloat() / it.height - previewAspect) }
                        .thenByDescending { it.width.toLong() * it.height }
                ) ?: preview
            val modes = chars.get(CameraCharacteristics.DISTORTION_CORRECTION_AVAILABLE_MODES)
                ?: intArrayOf()
            val distortion = when {
                CameraMetadata.DISTORTION_CORRECTION_MODE_HIGH_QUALITY in modes ->
                    CameraMetadata.DISTORTION_CORRECTION_MODE_HIGH_QUALITY
                CameraMetadata.DISTORTION_CORRECTION_MODE_FAST in modes ->
                    CameraMetadata.DISTORTION_CORRECTION_MODE_FAST
                else -> CameraMetadata.DISTORTION_CORRECTION_MODE_OFF
            }
            Triple(
                abs(equiv35 - 27f) + lensPenalty,
                CameraConfig(
                    cameraId = id,
                    sensorOrientation = chars.get(CameraCharacteristics.SENSOR_ORIENTATION) ?: 90,
                    // 保持 getOutputSizes 原生宽高顺序，不要交换为竖向
                    previewWidth = preview.width,
                    previewHeight = preview.height,
                    pictureWidth = picture.width,
                    pictureHeight = picture.height,
                    distortionMode = distortion,
                    equiv35mm = equiv35
                ),
                preview
            )
        }
        val best = scored.minByOrNull { it.first }?.second ?: return null
        android.util.Log.w(
            "PhotoFindCamera",
            "config camera=${best.cameraId} equiv35=${best.equiv35mm.roundToInt()}mm " +
                "sensorOrientation=${best.sensorOrientation} preview=${best.previewWidth}x${best.previewHeight} " +
                "picture=${best.pictureWidth}x${best.pictureHeight} distortion=${best.distortionMode}"
        )
        return best
    }

    fun open(surface: Surface, config: CameraConfig, onError: (String) -> Unit) {
        if (closed) return
        releaseSurfaceCamera()
        pendingPreviewSurface = surface
        sensorOrientation = config.sensorOrientation
        distortionMode = config.distortionMode
        imageReader = ImageReader.newInstance(
            config.pictureWidth, config.pictureHeight, ImageFormat.JPEG, 2
        ).apply {
            setOnImageAvailableListener({ reader ->
                val image = reader.acquireLatestImage() ?: return@setOnImageAvailableListener
                val buffer = image.planes[0].buffer
                val bytes = ByteArray(buffer.remaining())
                buffer.get(bytes)
                image.close()
                onJpeg?.invoke(bytes)
            }, handler)
        }
        try {
            cameraManager.openCamera(config.cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    cameraDevice = camera
                    pendingPreviewSurface?.let { startPreview(it) }
                }
                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    cameraDevice = null
                    captureSession = null
                }
                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    cameraDevice = null
                    captureSession = null
                    onError("相机打开失败 ($error)")
                }
            }, handler)
        } catch (ex: Exception) {
            onError("相机打开失败：${ex.javaClass.simpleName}")
        }
    }

    private fun startPreview(surface: Surface) {
        val device = cameraDevice ?: return
        val readerSurface = imageReader?.surface ?: return
        try {
            device.createCaptureSession(
                listOf(surface, readerSurface),
                object : CameraCaptureSession.StateCallback() {
                    override fun onConfigured(session: CameraCaptureSession) {
                        android.util.Log.w("PhotoFindCamera", "session configured surface=${surface.isValid}")
                        captureSession = session
                        val request = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                            addTarget(surface)
                            set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_AUTO)
                            if (distortionMode != CameraMetadata.DISTORTION_CORRECTION_MODE_OFF) {
                                set(CaptureRequest.DISTORTION_CORRECTION_MODE, distortionMode)
                            }
                        }
                        runCatching { session.setRepeatingRequest(request.build(), null, handler) }
                            .onFailure { android.util.Log.w("PhotoFindCamera", "setRepeatingRequest failed", it) }
                        Handler(Looper.getMainLooper()).post { onReady?.invoke() }
                    }
                    override fun onConfigureFailed(session: CameraCaptureSession) {
                        android.util.Log.w("PhotoFindCamera", "session configure failed")
                        captureSession = null
                    }
                },
                handler
            )
        } catch (_: Exception) {
        }
    }

    fun takePicture(onError: (String) -> Unit) {
        val device = cameraDevice
        val session = captureSession
        val readerSurface = imageReader?.surface
        if (device == null || session == null || readerSurface == null) {
            onError("相机尚未就绪，请稍候")
            return
        }
        try {
            val request = device.createCaptureRequest(CameraDevice.TEMPLATE_STILL_CAPTURE).apply {
                addTarget(readerSurface)
                set(CaptureRequest.CONTROL_MODE, CameraMetadata.CONTROL_MODE_AUTO)
                if (distortionMode != CameraMetadata.DISTORTION_CORRECTION_MODE_OFF) {
                    set(CaptureRequest.DISTORTION_CORRECTION_MODE, distortionMode)
                }
            }
            session.capture(request.build(), null, handler)
        } catch (ex: Exception) {
            onError("拍摄失败：${ex.javaClass.simpleName}")
        }
    }

    fun rotationDegrees(): Int {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        val rotation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            wm?.defaultDisplay?.rotation ?: Surface.ROTATION_0
        } else {
            @Suppress("DEPRECATION")
            wm?.defaultDisplay?.rotation ?: Surface.ROTATION_0
        }
        val degrees = when (rotation) {
            Surface.ROTATION_90 -> 90
            Surface.ROTATION_180 -> 180
            Surface.ROTATION_270 -> 270
            else -> 0
        }
        return (sensorOrientation - degrees + 360) % 360
    }

    /** 仅释放 Surface 绑定的相机资源，保留后台线程，允许返回前台后重新 open。 */
    fun releaseSurfaceCamera() {
        if (closed) return
        runCatching { captureSession?.close() }
        runCatching { cameraDevice?.close() }
        runCatching { imageReader?.close() }
        captureSession = null
        cameraDevice = null
        imageReader = null
        pendingPreviewSurface = null
    }

    fun close() {
        if (closed) return
        closed = true
        releaseSurfaceCamera()
        handlerThread.quitSafely()
    }
}

@Composable
private fun CapturedThumbnail(file: File, contentDescription: String) {
    val bitmap = remember(file) {
        runCatching {
            val src = BitmapFactory.decodeFile(file.absolutePath) ?: return@runCatching null
            val scale = minOf(1f, 160f / maxOf(src.width, src.height).toFloat())
            val thumb = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    src,
                    (src.width * scale).roundToInt().coerceAtLeast(1),
                    (src.height * scale).roundToInt().coerceAtLeast(1),
                    true
                )
            } else src
            if (thumb !== src) src.recycle()
            thumb.asImageBitmap()
        }.getOrNull()
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

private fun saveRotatedJpeg(bytes: ByteArray, outFile: File, rotation: Int): Boolean {
    val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return false
    val rotated: Bitmap = if (rotation % 360 != 0) {
        Bitmap.createBitmap(
            source, 0, 0, source.width, source.height,
            Matrix().apply { postRotate(rotation.toFloat()) }, true
        )
    } else source
    return try {
        FileOutputStream(outFile).use { stream ->
            rotated.compress(Bitmap.CompressFormat.JPEG, 92, stream)
        }
        outFile.length() > 0
    } catch (_: Exception) {
        false
    } finally {
        if (rotated !== source) rotated.recycle()
        source.recycle()
    }
}
