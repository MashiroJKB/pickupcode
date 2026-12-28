package io.github.mashirojkb.pickupcode.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import io.github.hzkitty.RapidOCR
import io.github.hzkitty.entity.OcrConfig
import io.github.hzkitty.entity.ParamConfig
import io.github.hzkitty.entity.RecResult
import io.github.mashirojkb.pickupcode.util.OcrTextBlock
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrHelper
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * full 完整版离线截图 OCR 实现（RapidOCR PP-OCRv4 + ONNX Runtime，关闭方向分类 Cls 模型以提速并减包）
 */
private object RapidOcrEngine : OcrEngine {

    private const val TAG = "PickupOcr"
    private const val MAX_IMAGE_EDGE_PX = 1920
    private const val DET_MAX_SIDE_LEN = 1440
    private const val DET_RETRY_MAX_SIDE_LEN = 960
    private const val REC_BATCH_SIZE = 6
    /** 截图增强通道预算：主 pass 已读出完整码时不再逐块重复 det+rec */
    private const val MAX_REEXPAND_BLOCKS = 4
    private const val MAX_CONTRAST_BANDS = 2
    private const val CROP_EDGE_PADDING_PX = 24
    private const val ROI_SAFE_EXPAND_X_PX = 16
    private const val ROI_EXPAND_Y_RATIO = 0.18f
    private const val DET_MODEL_ASSET = "ch_PP-OCRv4_det_infer.onnx"
    private const val REC_MODEL_ASSET = "ch_PP-OCRv4_rec_infer.onnx"
    private const val CLS_MODEL_ASSET = "ch_ppocr_mobile_v2.0_cls_infer.onnx"
    private const val DET_MODEL_SHA256 = "d2a7720d45a54257208b1e13e36a8479894cb74155a5efe29462512d42f49da9"
    private const val REC_MODEL_SHA256 = "48fc40f24f6d2a207a2b1091d3437eb3cc3eb6b676dc3ef9c37384005483683b"
    private const val CLS_MODEL_SHA256 = "e47acedf663230f8863ff1ab0e64dd2d82b838fceb5957146dab185a89d6215c"

    private val CODE_LINE_HINT = Regex(
        """(?:取件码|件码|提货码|取货码|领取码|自提码|\d{1,3}-\d{1,2}-\d{4})"""
    )
    private val CODE_SIGNAL_IN_LINE = Regex("""(?:\d{4,}|[A-Za-z]\d{2,}-\d{3,})""")

    private fun blockHasCodeSignal(text: String): Boolean =
        ScreenshotOcrHelper.strictTripleCodes(text).isNotEmpty() ||
            CODE_SIGNAL_IN_LINE.containsMatchIn(text)

    private data class PreparedOcrBitmap(
        val bitmap: Bitmap,
        val contentWidth: Int,
        val contentHeight: Int,
        val padPx: Int
    )

    override val isSupported: Boolean = true
    override val editionLabel: String = "完整版"

    private val warmupScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val engineMutex = Mutex()

    @Volatile
    private var engineInstance: RapidOCR? = null

    private val fastRunParam: ParamConfig = ParamConfig().apply {
        useDet = true
        useCls = false
        useRec = true
        returnWordBox = false
        // 略放宽检测框阈值并增加外扩，找全细横杠与首字；仍只采用 OCR 字面原文
        setBoxThresh(0.4f)
        setUnclipRatio(1.8f)
    }

    private val safeRunParam: ParamConfig = ParamConfig().apply {
        useDet = true
        useCls = false
        useRec = true
        returnWordBox = false
    }

    /** OCR 单次调用异常隔离：任何原生/OpenCV 异常都降级为空结果，绝不冒泡中断整条截图识别链路 */
    private fun safeRun(
        engine: RapidOCR,
        bitmap: Bitmap,
        param: ParamConfig = fastRunParam
    ): io.github.hzkitty.entity.OcrResult? = runCatching {
        engine.run(bitmap, param)
    }.onFailure { ex ->
        Log.w(TAG, "OCR pass failed (${bitmap.width}x${bitmap.height}): ${ex.javaClass.simpleName}: ${ex.message}", ex)
    }.getOrNull()

    /**
     * 自行原子部署 ONNX 模型并校验 SHA-256：
     * RapidOCR4J 自带的 copyAssetToCache 仅判断文件是否存在就跳过复制，
     * 一旦 cacheDir 残留半截模型（例如首次预热被中断），引擎会永久初始化失败。
     * 这里清理其缓存，改用 filesDir 下带哈希校验的绝对路径模型，绕过该缺陷。
     */
    private fun ensureModelFiles(context: Context): Triple<String, String, String> {
        val dir = File(context.filesDir, "ocr_models").apply { mkdirs() }
        runCatching {
            File(context.cacheDir, DET_MODEL_ASSET).delete()
            File(context.cacheDir, REC_MODEL_ASSET).delete()
            File(context.cacheDir, CLS_MODEL_ASSET).delete()
        }
        fun deploy(assetName: String, expectedSha: String): String {
            val target = File(dir, assetName)
            if (target.isFile && sha256Hex(target) == expectedSha) return target.absolutePath
            val tmp = File(dir, "$assetName.tmp")
            runCatching {
                if (tmp.exists()) tmp.delete()
                FileOutputStream(tmp).use { out ->
                    context.assets.open(assetName).use { input ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                        }
                    }
                }
                val actual = sha256Hex(tmp)
                if (actual != expectedSha) {
                    throw IllegalStateException("模型校验失败: $assetName sha=$actual")
                }
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) throw IllegalStateException("模型落盘失败: $assetName")
            }.onFailure {
                if (tmp.exists()) tmp.delete()
                Log.e(TAG, "部署模型失败: $assetName", it)
            }.getOrThrow()
            return target.absolutePath
        }
        return Triple(
            deploy(DET_MODEL_ASSET, DET_MODEL_SHA256),
            deploy(REC_MODEL_ASSET, REC_MODEL_SHA256),
            deploy(CLS_MODEL_ASSET, CLS_MODEL_SHA256)
        )
    }

    private fun sha256Hex(file: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }

    private fun buildFastOcrConfig(
        detPath: String? = null,
        recPath: String? = null,
        clsPath: String? = null,
        useArena: Boolean = false
    ): OcrConfig {
        val optimalThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)
        return OcrConfig().apply {
            global.apply {
                useDet = true
                useCls = false
                useRec = true
                maxSideLen = MAX_IMAGE_EDGE_PX
                returnWordBox = false
                intraOpNumThreads = optimalThreads
                interOpNumThreads = 1
            }
            det.apply {
                limitType = "max"
                limitSideLen = DET_MAX_SIDE_LEN
                useDilation = false
                intraOpNumThreads = optimalThreads
                interOpNumThreads = 1
                this.useArena = useArena
                if (detPath != null) modelPath = detPath
            }
            rec.apply {
                recBatchNum = REC_BATCH_SIZE
                intraOpNumThreads = optimalThreads
                interOpNumThreads = 1
                this.useArena = useArena
                if (recPath != null) modelPath = recPath
            }
            cls.apply {
                intraOpNumThreads = 1
                interOpNumThreads = 1
                this.useArena = useArena
                if (clsPath != null) modelPath = clsPath
            }
        }
    }

    /** 多级自愈初始化：哈希校验模型 + useArena 兜底 + 清缓存重建 + AAR 默认配置 */
    private fun createEngineOrThrow(context: Context): RapidOCR {
        val appContext = context.applicationContext
        // 固定原生库加载顺序，避免部分机型上 JNI 库依赖顺序导致 UnsatisfiedLinkError
        listOf("opencv_java4", "onnxruntime", "onnxruntime4j_jni").forEach { lib ->
            runCatching { System.loadLibrary(lib) }.onFailure { ex ->
                Log.e(TAG, "原生库加载失败: $lib - ${ex.javaClass.simpleName}: ${ex.message}", ex)
            }
        }
        var lastError: Throwable? = null
        val attemptErrors = mutableListOf<String>()
        val attempts = listOf(
            { runCatching {
                val (det, rec, cls) = ensureModelFiles(appContext)
                RapidOCR.create(appContext, buildFastOcrConfig(det, rec, cls, useArena = false))
            } },
            { runCatching {
                val (det, rec, cls) = ensureModelFiles(appContext)
                RapidOCR.create(appContext, buildFastOcrConfig(det, rec, cls, useArena = true))
            } },
            { runCatching {
                File(appContext.filesDir, "ocr_models").listFiles()?.forEach { it.delete() }
                File(appContext.cacheDir, DET_MODEL_ASSET).delete()
                File(appContext.cacheDir, REC_MODEL_ASSET).delete()
                val (det, rec, cls) = ensureModelFiles(appContext)
                RapidOCR.create(appContext, buildFastOcrConfig(det, rec, cls, useArena = false))
            } },
            { runCatching { RapidOCR.create(appContext, buildFastOcrConfig()) } }
        )
        attempts.forEachIndexed { index, attempt ->
            attempt().onSuccess { return it }.onFailure { ex ->
                lastError = ex
                val summary = "#${index + 1} ${ex.javaClass.simpleName}: ${ex.message}"
                attemptErrors += summary
                Log.e(TAG, "RapidOCR 初始化尝试 ${index + 1} 失败: ${ex.javaClass.simpleName}: ${ex.message}", ex)
            }
        }
        throw IllegalStateException(attemptErrors.joinToString(" | "), lastError)
    }

    private suspend fun getOrCreateEngine(appContext: Context): RapidOCR {
        engineInstance?.let { return it }
        return engineMutex.withLock {
            engineInstance ?: createEngineOrThrow(appContext).also {
                engineInstance = it
            }
        }
    }

    /** 已校验 SHA-256 的 rec ONNX 绝对路径，供照片找件快速通道直调 TextRecognizer 复用 */
    fun recModelPath(context: Context): String = ensureModelFiles(context.applicationContext).second

    /** 供照片找件等扩展功能复用同一个离线 RapidOCR 单例（串行访问，避免重复加载模型） */
    suspend fun <T> withEngine(context: Context, action: (RapidOCR) -> T): T = engineMutex.withLock {
        val appContext = context.applicationContext
        val engine = engineInstance ?: createEngineOrThrow(appContext).also {
            engineInstance = it
        }
        action(engine)
    }

    override fun warmupAsync(context: Context) {
        if (engineInstance != null) return
        val appContext = context.applicationContext
        warmupScope.launch {
            runCatching { getOrCreateEngine(appContext) }.onFailure { ex ->
                Log.e(TAG, "预热失败: ${ex.javaClass.simpleName}: ${ex.message}", ex)
            }
        }
    }

    override suspend fun recognizeFromUri(
        context: Context,
        imageUri: Uri
    ): ScreenshotOcrResult = withContext(Dispatchers.Default) {
        val appContext = context.applicationContext
        val startNs = System.nanoTime()
        val decoded = runCatching { decodeScaledSoftwareBitmap(appContext, imageUri) }
            .getOrElse { ex ->
                Log.w(TAG, "ImageDecoder failed, fallback to BitmapFactory: ${ex.javaClass.simpleName}: ${ex.message}", ex)
                decodeScaledSoftwareBitmapFallback(appContext, imageUri)
            }
        var active = decoded
        var engineError: String? = null
        try {
            val (recognizedLines, blockCount) = engineMutex.withLock {
                val engineResult = runCatching {
                    engineInstance ?: createEngineOrThrow(appContext).also {
                        engineInstance = it
                    }
                }
                val engine = engineResult.getOrNull()
                if (engine == null) {
                    val ex = engineResult.exceptionOrNull()
                    engineError = "${ex?.javaClass?.simpleName}: ${ex?.message}"
                    Log.e(TAG, "RapidOCR create failed: $engineError", ex)
                    return@withLock emptyList<io.github.mashirojkb.pickupcode.util.OcrRecognizedLine>() to 0
                }
                var ocrResult = safeRun(engine, active.bitmap, fastRunParam)
                // 首次检测异常时降分辨率重试一次，避免个别机型/尺寸下的 OpenCV 异常导致整张截图失败
                if (ocrResult == null) {
                    val small = downscaleIfNeeded(active.bitmap, DET_RETRY_MAX_SIDE_LEN)
                    if (small != null && small !== active.bitmap) {
                        val ratio = active.bitmap.width.toFloat() / small.width.toFloat()
                        val oldBitmap = active.bitmap
                        active = active.copy(
                            bitmap = small,
                            contentWidth = small.width,
                            contentHeight = small.height,
                            padPx = (active.padPx / ratio).roundToInt()
                        )
                        if (!oldBitmap.isRecycled) oldBitmap.recycle()
                        ocrResult = safeRun(engine, active.bitmap, safeRunParam)
                    }
                }
                val baseBlocks = ocrResult?.recRes.orEmpty().mapNotNull { rec ->
                    toTextBlock(rec, active.padPx)
                }
                val primaryNs = System.nanoTime()
                // 通道 A：仅对疑似码且尚未读出完整码信号的块做外扩重识别，预算受控
                val channelA = reexpandCodeBlocks(engine, active.bitmap, baseBlocks)
                // 通道 B：仅对剩余缺码的疑似码 Y 带做灰度对比增强（最贵的一步）
                val channelB = runContrastChannel(engine, active.bitmap, channelA)
                // 非破坏性字面合并：只从 OCR 原文择优补录/替换，绝不因其他通道没读到而删掉正确码
                val merged = ScreenshotOcrHelper.mergeOcrBlocks(channelA, listOf(channelB))
                Log.w(
                    TAG,
                    "recognize ${active.bitmap.width}x${active.bitmap.height} " +
                        "base=${baseBlocks.size} merged=${merged.size} " +
                        "enhance=${(System.nanoTime() - primaryNs) / 1_000_000L}ms"
                )
                val lines = ScreenshotOcrHelper.assembleBlocksToLines(
                    blocks = merged,
                    imageHeight = active.contentHeight,
                    imageWidth = active.contentWidth
                )
                val fallbackText = ocrResult?.strRes.orEmpty().trim()
                if (lines.isEmpty() && fallbackText.isNotEmpty()) {
                    listOf(io.github.mashirojkb.pickupcode.util.OcrRecognizedLine(text = fallbackText)) to merged.size
                } else {
                    lines to merged.size
                }
            }
            val assembled = recognizedLines.joinToString("\n") { it.text }.trim()
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            ScreenshotOcrResult(
                text = assembled,
                elapsedMillis = elapsedMs,
                blockCount = blockCount,
                lines = recognizedLines,
                engineError = engineError
            )
        } finally {
            if (!active.bitmap.isRecycled) {
                active.bitmap.recycle()
            }
        }
    }

    private fun decodeScaledSoftwareBitmap(context: Context, imageUri: Uri): PreparedOcrBitmap {
        val source = ImageDecoder.createSource(context.contentResolver, imageUri)
        var isSmallOrCropped = false
        val decoded = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = true
            val width = info.size.width
            val height = info.size.height
            if (width > 0 && height > 0) {
                isSmallOrCropped = min(width, height) < ScreenshotOcrHelper.MIN_OCR_SHORT_EDGE_PX
                val (targetW, targetH) = ScreenshotOcrHelper.computeOcrTargetSize(width, height)
                if (targetW != width || targetH != height) {
                    decoder.setTargetSize(targetW, targetH)
                }
            }
        }
        return finalizePreparedBitmap(decoded, isSmallOrCropped)
    }

    /** ImageDecoder 失败时的兜底解码（部分机型对 content:// 的 ImageDecoder 兼容不佳） */
    private fun decodeScaledSoftwareBitmapFallback(context: Context, imageUri: Uri): PreparedOcrBitmap {
        val raw = context.contentResolver.openInputStream(imageUri).use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: throw IllegalStateException("无法读取截图内容")
        val width = raw.width
        val height = raw.height
        val isSmallOrCropped = width > 0 && height > 0 &&
            min(width, height) < ScreenshotOcrHelper.MIN_OCR_SHORT_EDGE_PX
        val (targetW, targetH) = if (width > 0 && height > 0) {
            ScreenshotOcrHelper.computeOcrTargetSize(width, height)
        } else {
            width to height
        }
        val scaled = if (targetW != width || targetH != height) {
            Bitmap.createScaledBitmap(raw, targetW, targetH, true).also {
                if (!raw.isRecycled) raw.recycle()
            }
        } else raw
        return finalizePreparedBitmap(scaled, isSmallOrCropped)
    }

    private fun finalizePreparedBitmap(decoded: Bitmap, isSmallOrCropped: Boolean): PreparedOcrBitmap {
        val contentW = decoded.width.coerceAtLeast(1)
        val contentH = decoded.height.coerceAtLeast(1)
        if (!isSmallOrCropped) {
            return PreparedOcrBitmap(
                bitmap = decoded,
                contentWidth = contentW,
                contentHeight = contentH,
                padPx = 0
            )
        }
        // 局部裁切小图/扁图四周补充纯白安全边，防止紧贴边缘的大字号取件码被检测框漏切
        val pad = CROP_EDGE_PADDING_PX
        val padded = Bitmap.createBitmap(contentW + pad * 2, contentH + pad * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(padded)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(decoded, null, Rect(pad, pad, pad + contentW, pad + contentH), paint)
        if (!decoded.isRecycled) {
            decoded.recycle()
        }
        return PreparedOcrBitmap(
            bitmap = padded,
            contentWidth = contentW,
            contentHeight = contentH,
            padPx = pad
        )
    }

    private fun downscaleIfNeeded(bitmap: Bitmap, maxLongEdge: Int): Bitmap? {
        val longEdge = maxOf(bitmap.width, bitmap.height)
        if (longEdge <= maxLongEdge) return null
        val scale = maxLongEdge.toFloat() / longEdge.toFloat()
        val w = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val h = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        return runCatching { Bitmap.createScaledBitmap(bitmap, w, h, true) }
            .onFailure { ex -> Log.w(TAG, "Downscale failed: ${ex.message}", ex) }
            .getOrNull()
    }

    private fun toTextBlock(rec: RecResult, padPx: Int = 0): OcrTextBlock? {
        val cleaned = rec.text?.trim().orEmpty()
        if (cleaned.isEmpty()) return null
        val points = rec.dtBoxes
        if (points == null || points.isEmpty()) {
            return OcrTextBlock(
                text = cleaned,
                left = 0.0,
                centerY = 0.0,
                height = 24.0,
                confidence = rec.confidence,
                right = 0.0
            )
        }
        var minX = Double.POSITIVE_INFINITY
        var maxX = Double.NEGATIVE_INFINITY
        var minY = Double.POSITIVE_INFINITY
        var maxY = Double.NEGATIVE_INFINITY
        for (pt in points) {
            if (pt == null) continue
            if (pt.x < minX) minX = pt.x
            if (pt.x > maxX) maxX = pt.x
            if (pt.y < minY) minY = pt.y
            if (pt.y > maxY) maxY = pt.y
        }
        if (!minX.isFinite() || !maxX.isFinite() || !minY.isFinite() || !maxY.isFinite()) {
            return OcrTextBlock(
                text = cleaned,
                left = 0.0,
                centerY = 0.0,
                height = 24.0,
                confidence = rec.confidence,
                right = 0.0
            )
        }
        val boxHeight = (maxY - minY).coerceAtLeast(12.0)
        val adjLeft = (minX - padPx).coerceAtLeast(0.0)
        val adjRight = (maxX - padPx).coerceAtLeast(adjLeft)
        val adjCenterY = ((minY + maxY) * 0.5 - padPx).coerceAtLeast(0.0)
        return OcrTextBlock(
            text = cleaned,
            left = adjLeft,
            centerY = adjCenterY,
            height = boxHeight,
            confidence = rec.confidence,
            right = adjRight
        )
    }

    /**
     * 输入侧加固：疑似码检测框左右安全外扩 16px 与少量上下余量后再交给 OCR 识别，
     * 找回被检测框切掉的标签首字。只采用 OCR 读到的更完整原文，绝不切分或改写数字。
     */
    private fun reexpandCodeBlocks(
        engine: RapidOCR,
        bitmap: Bitmap,
        blocks: List<OcrTextBlock>
    ): List<OcrTextBlock> {
        // 主 pass 已字面读出完整码信号的块无需再跑一次完整 det+rec；
        // 仅对残缺疑似码块补扫，并设硬上限，避免页面上每个「取件码」都触发一次全推理
        val candidates = blocks.withIndex().filter { (_, block) ->
            CODE_LINE_HINT.containsMatchIn(block.text) &&
                block.text.any { it.isDigit() } && !blockHasCodeSignal(block.text)
        }.take(MAX_REEXPAND_BLOCKS)
        if (candidates.isEmpty()) return blocks
        val replacements = HashMap<Int, OcrTextBlock>(candidates.size)
        for ((index, block) in candidates) {
            val x1 = (block.left - ROI_SAFE_EXPAND_X_PX).roundToInt().coerceAtLeast(0)
            val x2 = (block.right + ROI_SAFE_EXPAND_X_PX).roundToInt().coerceAtMost(bitmap.width)
            val padY = (block.height * ROI_EXPAND_Y_RATIO).roundToInt().coerceAtLeast(2)
            val y1 = (block.centerY - block.height * 0.5 - padY).roundToInt().coerceAtLeast(0)
            val y2 = (block.centerY + block.height * 0.5 + padY).roundToInt().coerceAtMost(bitmap.height)
            if (x2 - x1 < 8 || y2 - y1 < 8) continue
            val crop = runCatching { Bitmap.createBitmap(bitmap, x1, y1, x2 - x1, y2 - y1) }
                .getOrDefault(null) ?: continue
            val retryRecs = safeRun(engine, crop, fastRunParam)?.recRes.orEmpty()
            if (!crop.isRecycled) crop.recycle()
            // 合并外扩后同一视觉行的 OCR 原文（兼容 det 将「取件码」与码值拆成多框）
            val yTolerance = block.height * 0.7
            val lineRecs = retryRecs.mapNotNull { rec ->
                val text = rec.text?.trim().orEmpty()
                if (text.isEmpty()) return@mapNotNull null
                val cy = rec.dtBoxes?.mapNotNull { it?.y }?.average()?.let { it + y1 } ?: block.centerY
                val left = rec.dtBoxes?.mapNotNull { it?.x }?.minOrNull()?.let { it + x1 } ?: block.left
                Triple(text, cy, left)
            }.filter { abs(it.second - block.centerY) <= yTolerance }
                .sortedBy { it.third }
            val newText = lineRecs.joinToString(" ") { it.first }.trim()
            val oldCount = ScreenshotOcrHelper.strictTripleCodes(block.text).size
            val newCount = ScreenshotOcrHelper.strictTripleCodes(newText).size
            val avgConf = if (lineRecs.isNotEmpty()) {
                retryRecs.map { it.confidence }.average().toFloat()
            } else 0f
            if (newText.length > block.text.length && newCount >= oldCount) {
                replacements[index] = block.copy(text = newText, confidence = maxOf(block.confidence, avgConf))
            }
        }
        return blocks.mapIndexed { index, block -> replacements[index] ?: block }
    }

    /** 增强通道：仅对疑似码所在 Y 带做灰度 + 对比度拉伸，增强浅色细横杠 */
    private fun runContrastChannel(
        engine: RapidOCR,
        bitmap: Bitmap,
        baseBlocks: List<OcrTextBlock>
    ): List<OcrTextBlock> {
        val bandH = (bitmap.height * 0.085f).roundToInt().coerceAtLeast(96)
        val centers = baseBlocks.filter {
            CODE_LINE_HINT.containsMatchIn(it.text) &&
                it.text.any { c -> c.isDigit() } && !blockHasCodeSignal(it.text)
        }.map { it.centerY }.distinctBy { (it / bandH).toInt() }.take(MAX_CONTRAST_BANDS)
        val out = mutableListOf<OcrTextBlock>()
        for (cy in centers) {
            val top = (cy - bandH * 0.5f).roundToInt().coerceAtLeast(0)
            val bottom = (cy + bandH * 0.5f).roundToInt().coerceAtMost(bitmap.height)
            if (bottom - top < 48) continue
            val strip = runCatching { Bitmap.createBitmap(bitmap, 0, top, bitmap.width, bottom - top) }
                .getOrDefault(null) ?: continue
            val contrasted = runCatching { Bitmap.createBitmap(strip.width, strip.height, Bitmap.Config.ARGB_8888) }
                .getOrDefault(null)
            if (contrasted == null) {
                if (!strip.isRecycled) strip.recycle()
                continue
            }
            val cm = ColorMatrix().apply { setSaturation(0f) }
            cm.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.55f, 0f, 0f, 0f, -70f,
                        0f, 1.55f, 0f, 0f, -70f,
                        0f, 0f, 1.55f, 0f, -70f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            Canvas(contrasted).drawBitmap(strip, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
            val recs = safeRun(engine, contrasted, fastRunParam)?.recRes.orEmpty()
            out += recs.mapNotNull { toTextBlock(it, 0) }.map { it.copy(centerY = it.centerY + top) }
            if (!strip.isRecycled) strip.recycle()
            if (!contrasted.isRecycled) contrasted.recycle()
        }
        return out
    }

}

object OcrEngineProvider {
    val engine: OcrEngine = RapidOcrEngine

    /** 已校验 SHA-256 的 rec ONNX 绝对路径，供端侧性能探针与扩展能力复用 */
    fun recModelPath(context: Context): String = RapidOcrEngine.recModelPath(context)

    suspend fun <T> withRapidOcr(context: Context, action: (RapidOCR) -> T): T =
        RapidOcrEngine.withEngine(context, action)
}
