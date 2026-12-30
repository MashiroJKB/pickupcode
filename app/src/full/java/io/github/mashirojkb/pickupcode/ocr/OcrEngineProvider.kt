package io.github.mashirojkb.pickupcode.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import androidx.core.content.pm.PackageInfoCompat
import io.github.hzkitty.RapidOCR
import io.github.hzkitty.entity.OcrConfig
import io.github.hzkitty.entity.OcrResult
import io.github.hzkitty.entity.ParamConfig
import io.github.hzkitty.entity.RecResult
import io.github.mashirojkb.pickupcode.util.OcrRecognizedLine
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
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * full 完整版离线截图 OCR 实现（RapidOCR PP-OCRv4 + ONNX Runtime，关闭方向分类 Cls 模型以提速并减包）：
 * - 模型原子落盘到 filesDir/ocr_models 并做版本+尺寸+SHA-256 自校验，杜绝 cacheDir 半截残留导致永久初始化失败；
 * - ImageDecoder 失败自动降级 BitmapFactory（带采样防 OOM），单次推理异常自动 960px 降采样重试；
 * - 正常截图单 pass 直接出结果（零额外耗时）；仅在出现残缺疑似码块时按需局部外扩与灰度高对比补扫。
 */
private object RapidOcrEngine : OcrEngine {

    private const val MAX_IMAGE_EDGE_PX = 1920
    private const val DET_MAX_SIDE_LEN = 1440
    private const val DET_RETRY_MAX_SIDE_LEN = 960
    private const val REC_BATCH_SIZE = 6
    private const val CROP_EDGE_PADDING_PX = 24
    private const val MAX_REEXPAND_BLOCKS = 4
    private const val MAX_CONTRAST_BANDS = 2
    private const val ROI_SAFE_EXPAND_X_PX = 16
    private const val ROI_EXPAND_Y_RATIO = 0.18f

    private const val DET_MODEL_ASSET = "ch_PP-OCRv4_det_infer.onnx"
    private const val REC_MODEL_ASSET = "ch_PP-OCRv4_rec_infer.onnx"
    private const val CLS_MODEL_ASSET = "ch_ppocr_mobile_v2.0_cls_infer.onnx"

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
        // 轻微放宽检测框阈值并增加外扩，保住细短横线与紧贴边界的首字
        setBoxThresh(0.4f)
        setUnclipRatio(1.8f)
    }

    private val safeRunParam: ParamConfig = ParamConfig().apply {
        useDet = true
        useCls = false
        useRec = true
        returnWordBox = false
    }

    private fun safeRun(
        engine: RapidOCR,
        bitmap: Bitmap,
        param: ParamConfig = fastRunParam
    ): OcrResult? = runCatching {
        engine.run(bitmap, param)
    }.getOrNull()

    private fun currentAppVersionCode(context: Context): Long = runCatching {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        PackageInfoCompat.getLongVersionCode(info)
    }.getOrDefault(0L)

    /**
     * 原子部署内置 ONNX 模型到 filesDir/ocr_models，并通过伴随元信息（versionCode|size|sha256）校验完整性：
     * - 避免 RapidOCR4J 默认 copyAssetToCache 在中断后留下半截缓存导致永久初始化失败；
     * - 随版本升级自动刷新，无需硬编码脆弱的模型哈希常量。
     */
    private fun ensureModelFiles(context: Context): Triple<String, String, String> {
        val dir = File(context.filesDir, "ocr_models").apply { mkdirs() }
        val appVersionCode = currentAppVersionCode(context)
        // 清理 RapidOCR4J 历史上可能遗留在 cacheDir 的半截模型缓存
        runCatching {
            File(context.cacheDir, DET_MODEL_ASSET).delete()
            File(context.cacheDir, REC_MODEL_ASSET).delete()
            File(context.cacheDir, CLS_MODEL_ASSET).delete()
        }

        fun deploy(assetName: String): String {
            val target = File(dir, assetName)
            val meta = File(dir, "$assetName.meta")
            if (isVerifiedModelFile(target, meta, appVersionCode)) {
                return target.absolutePath
            }
            val tmp = File(dir, "$assetName.tmp")
            val tmpMeta = File(dir, "$assetName.meta.tmp")
            runCatching {
                if (tmp.exists()) tmp.delete()
                if (tmpMeta.exists()) tmpMeta.delete()
                val md = MessageDigest.getInstance("SHA-256")
                var totalBytes = 0L
                FileOutputStream(tmp).use { out ->
                    context.assets.open(assetName).use { input ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            md.update(buf, 0, n)
                            out.write(buf, 0, n)
                            totalBytes += n
                        }
                    }
                    out.flush()
                }
                if (totalBytes <= 0L) {
                    throw IllegalStateException("模型内容为空: $assetName")
                }
                val sha = md.digest().joinToString("") { "%02x".format(it) }
                if (target.exists()) target.delete()
                if (!tmp.renameTo(target)) {
                    throw IllegalStateException("模型原子落盘失败: $assetName")
                }
                val metaContent = "$appVersionCode|$totalBytes|$sha"
                tmpMeta.writeText(metaContent, Charsets.UTF_8)
                if (meta.exists()) meta.delete()
                if (!tmpMeta.renameTo(meta)) {
                    meta.writeText(metaContent, Charsets.UTF_8)
                    runCatching { tmpMeta.delete() }
                }
            }.onFailure {
                runCatching { tmp.delete() }
                runCatching { tmpMeta.delete() }
            }.getOrThrow()
            return target.absolutePath
        }

        return Triple(
            deploy(DET_MODEL_ASSET),
            deploy(REC_MODEL_ASSET),
            deploy(CLS_MODEL_ASSET)
        )
    }

    private fun isVerifiedModelFile(target: File, meta: File, expectedVersionCode: Long): Boolean {
        if (!target.isFile || !meta.isFile) return false
        val parts = runCatching { meta.readText(Charsets.UTF_8).trim().split("|") }.getOrNull()
            ?: return false
        if (parts.size != 3) return false
        val storedVersion = parts[0].toLongOrNull() ?: return false
        val storedSize = parts[1].toLongOrNull() ?: return false
        val storedSha = parts[2]
        if (storedVersion != expectedVersionCode || storedSize <= 0L || target.length() != storedSize) {
            return false
        }
        return runCatching { sha256Hex(target) == storedSha }.getOrDefault(false)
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

    /** 多级自愈初始化：固定原生库加载顺序 + 校验模型落盘 + useArena 切换 + 清缓存重建 + 默认配置兜底 */
    private fun createEngineOrThrow(context: Context): RapidOCR {
        val appContext = context.applicationContext
        listOf("opencv_java4", "onnxruntime", "onnxruntime4j_jni").forEach { lib ->
            runCatching { System.loadLibrary(lib) }
        }
        var lastError: Throwable? = null
        val attempts: List<() -> Result<RapidOCR>> = listOf(
            {
                runCatching {
                    val (det, rec, cls) = ensureModelFiles(appContext)
                    RapidOCR.create(appContext, buildFastOcrConfig(det, rec, cls, useArena = true))
                }
            },
            {
                runCatching {
                    val (det, rec, cls) = ensureModelFiles(appContext)
                    RapidOCR.create(appContext, buildFastOcrConfig(det, rec, cls, useArena = false))
                }
            },
            {
                runCatching {
                    File(appContext.filesDir, "ocr_models").listFiles()?.forEach { it.delete() }
                    File(appContext.cacheDir, DET_MODEL_ASSET).delete()
                    File(appContext.cacheDir, REC_MODEL_ASSET).delete()
                    File(appContext.cacheDir, CLS_MODEL_ASSET).delete()
                    val (det, rec, cls) = ensureModelFiles(appContext)
                    RapidOCR.create(appContext, buildFastOcrConfig(det, rec, cls, useArena = true))
                }
            },
            {
                runCatching { RapidOCR.create(appContext, buildFastOcrConfig(useArena = true)) }
            }
        )
        for (attempt in attempts) {
            attempt().onSuccess { return it }.onFailure { lastError = it }
        }
        throw IllegalStateException("离线 OCR 引擎初始化失败", lastError)
    }

    private suspend fun getOrCreateEngine(appContext: Context): RapidOCR {
        engineInstance?.let { return it }
        return engineMutex.withLock {
            engineInstance ?: createEngineOrThrow(appContext).also {
                engineInstance = it
            }
        }
    }

    override fun warmupAsync(context: Context) {
        if (engineInstance != null) return
        val appContext = context.applicationContext
        warmupScope.launch {
            runCatching { getOrCreateEngine(appContext) }
        }
    }

    override suspend fun recognizeFromUri(
        context: Context,
        imageUri: Uri
    ): ScreenshotOcrResult = withContext(Dispatchers.Default) {
        val appContext = context.applicationContext
        val startNs = System.nanoTime()
        var active = runCatching { decodeScaledSoftwareBitmap(appContext, imageUri) }
            .getOrElse { decodeScaledSoftwareBitmapFallback(appContext, imageUri) }
        try {
            val (recognizedLines, blockCount, fallbackText) = engineMutex.withLock {
                val engine = engineInstance ?: createEngineOrThrow(appContext).also {
                    engineInstance = it
                }
                var ocrResult = safeRun(engine, active.bitmap, fastRunParam)
                // 主通道推理异常时降采样至 960px 用默认安全参数重试一次，避免偶发 OpenCV/尺寸异常导致整图失败
                if (ocrResult == null) {
                    val downscaled = downscaleIfNeeded(active.bitmap, DET_RETRY_MAX_SIDE_LEN)
                    if (downscaled != null && downscaled !== active.bitmap) {
                        val ratio = active.bitmap.width.toFloat() / downscaled.width.toFloat()
                        val oldBitmap = active.bitmap
                        val newPad = (active.padPx / ratio).roundToInt()
                        active = PreparedOcrBitmap(
                            bitmap = downscaled,
                            contentWidth = (downscaled.width - newPad * 2).coerceAtLeast(1),
                            contentHeight = (downscaled.height - newPad * 2).coerceAtLeast(1),
                            padPx = newPad
                        )
                        if (!oldBitmap.isRecycled) oldBitmap.recycle()
                        ocrResult = safeRun(engine, active.bitmap, safeRunParam)
                    }
                }

                val baseBlocks = ocrResult?.recRes.orEmpty().mapNotNull { rec ->
                    toTextBlock(rec, active.padPx)
                }
                // 按需残缺码补扫：主 pass 已读出完整码时直接跳过（0 额外耗时）
                val afterReexpand = reexpandIncompleteCodeBlocks(engine, active, baseBlocks)
                val contrastBlocks = runContrastBandRescue(engine, active, afterReexpand)
                val mergedBlocks = ScreenshotOcrHelper.mergeOcrEnhancementBlocks(
                    primary = afterReexpand,
                    enhancedChannels = if (contrastBlocks.isEmpty()) emptyList() else listOf(contrastBlocks)
                )

                val lines = ScreenshotOcrHelper.assembleBlocksToLines(
                    blocks = mergedBlocks,
                    imageHeight = active.contentHeight,
                    imageWidth = active.contentWidth
                )
                Triple(lines, mergedBlocks.size, ocrResult?.strRes.orEmpty().trim())
            }
            val finalLines = if (recognizedLines.isEmpty() && fallbackText.isNotEmpty()) {
                listOf(OcrRecognizedLine(text = fallbackText))
            } else {
                recognizedLines
            }
            val assembled = finalLines.joinToString("\n") { it.text }.trim().ifBlank { fallbackText }
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            ScreenshotOcrResult(
                text = assembled,
                elapsedMillis = elapsedMs,
                blockCount = blockCount,
                lines = finalLines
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

    /** ImageDecoder 失败时的兜底解码（先读边界并算采样率防超大图 OOM） */
    private fun decodeScaledSoftwareBitmapFallback(context: Context, imageUri: Uri): PreparedOcrBitmap {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(imageUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, boundsOpts)
        } ?: throw IllegalStateException("无法读取截图内容")

        val rawW = boundsOpts.outWidth
        val rawH = boundsOpts.outHeight
        val isSmallOrCropped = rawW > 0 && rawH > 0 &&
            min(rawW, rawH) < ScreenshotOcrHelper.MIN_OCR_SHORT_EDGE_PX
        val (targetW, targetH) = if (rawW > 0 && rawH > 0) {
            ScreenshotOcrHelper.computeOcrTargetSize(rawW, rawH)
        } else {
            rawW to rawH
        }
        var sampleSize = 1
        if (rawW > targetW && rawH > targetH && targetW > 0 && targetH > 0) {
            while ((rawW / (sampleSize * 2)) >= targetW && (rawH / (sampleSize * 2)) >= targetH) {
                sampleSize *= 2
            }
        }
        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
            inMutable = true
        }
        val raw = context.contentResolver.openInputStream(imageUri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOpts)
        } ?: throw IllegalStateException("无法读取截图内容")

        val scaled = if (targetW > 0 && targetH > 0 && (raw.width != targetW || raw.height != targetH)) {
            Bitmap.createScaledBitmap(raw, targetW, targetH, true).also {
                if (!raw.isRecycled) raw.recycle()
            }
        } else {
            raw
        }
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
        val longEdge = max(bitmap.width, bitmap.height)
        if (longEdge <= maxLongEdge) return null
        val scale = maxLongEdge.toFloat() / longEdge.toFloat()
        val w = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val h = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        return runCatching { Bitmap.createScaledBitmap(bitmap, w, h, true) }.getOrNull()
    }

    /**
     * 补扫通道 A：仅针对残缺疑似码块做左右 16px / 上下 18% 安全外扩重识别（上限 4 块），
     * 严格换算 active.padPx 坐标，只在读出更完整原文时替换。
     */
    private fun reexpandIncompleteCodeBlocks(
        engine: RapidOCR,
        prepared: PreparedOcrBitmap,
        blocks: List<OcrTextBlock>
    ): List<OcrTextBlock> {
        val candidates = blocks.withIndex()
            .filter { (_, block) -> ScreenshotOcrHelper.needsSecondaryCodeRescue(block.text) }
            .take(MAX_REEXPAND_BLOCKS)
        if (candidates.isEmpty()) return blocks

        val bitmap = prepared.bitmap
        val pad = prepared.padPx
        val replacements = HashMap<Int, OcrTextBlock>(candidates.size)
        for ((index, block) in candidates) {
            val bmpLeft = block.left + pad
            val bmpRight = max(block.right, block.left) + pad
            val bmpCenterY = block.centerY + pad
            val x1 = (bmpLeft - ROI_SAFE_EXPAND_X_PX).roundToInt().coerceIn(0, bitmap.width)
            val x2 = (bmpRight + ROI_SAFE_EXPAND_X_PX).roundToInt().coerceIn(x1, bitmap.width)
            val padY = (block.height * ROI_EXPAND_Y_RATIO).roundToInt().coerceAtLeast(2)
            val y1 = (bmpCenterY - block.height * 0.5 - padY).roundToInt().coerceIn(0, bitmap.height)
            val y2 = (bmpCenterY + block.height * 0.5 + padY).roundToInt().coerceIn(y1, bitmap.height)
            if (x2 - x1 < 8 || y2 - y1 < 8) continue

            val crop = runCatching { Bitmap.createBitmap(bitmap, x1, y1, x2 - x1, y2 - y1) }.getOrNull()
                ?: continue
            val retryRecs = try {
                safeRun(engine, crop, fastRunParam)?.recRes.orEmpty()
            } finally {
                if (!crop.isRecycled) crop.recycle()
            }
            val yTolerance = block.height * 0.7
            val lineRecs = retryRecs.mapNotNull { rec ->
                val text = rec.text?.trim().orEmpty()
                if (text.isEmpty()) return@mapNotNull null
                val cy = rec.dtBoxes?.mapNotNull { it?.y }?.average()?.let { it + y1 - pad } ?: block.centerY
                val left = rec.dtBoxes?.mapNotNull { it?.x }?.minOrNull()?.let { it + x1 - pad } ?: block.left
                Triple(text, cy, left)
            }.filter { abs(it.second - block.centerY) <= yTolerance }
                .sortedBy { it.third }
            val newText = lineRecs.joinToString(" ") { it.first }.trim()
            val oldCount = ScreenshotOcrHelper.extractCompleteHyphenCodes(block.text).size
            val newCount = ScreenshotOcrHelper.extractCompleteHyphenCodes(newText).size
            val avgConf = if (retryRecs.isNotEmpty()) {
                retryRecs.map { it.confidence }.average().toFloat()
            } else 0f
            if (newCount > oldCount || (newText.length > block.text.length && newCount >= oldCount)) {
                replacements[index] = block.copy(text = newText, confidence = max(block.confidence, avgConf))
            }
        }
        return blocks.mapIndexed { idx, block -> replacements[idx] ?: block }
    }

    /**
     * 补扫通道 B：对仍残缺的疑似码所在水平条带（最多 2 条）做灰度 + 高对比度拉伸重识别，
     * 增强浅色细短横杠的可见性；非破坏性结果交由 mergeOcrEnhancementBlocks 择优合并。
     */
    private fun runContrastBandRescue(
        engine: RapidOCR,
        prepared: PreparedOcrBitmap,
        blocks: List<OcrTextBlock>
    ): List<OcrTextBlock> {
        val bitmap = prepared.bitmap
        val pad = prepared.padPx
        val bandH = (bitmap.height * 0.085f).roundToInt().coerceAtLeast(96)
        val centersInBitmap = blocks.asSequence()
            .filter { ScreenshotOcrHelper.needsSecondaryCodeRescue(it.text) }
            .map { it.centerY + pad }
            .distinctBy { (it / bandH).toInt() }
            .take(MAX_CONTRAST_BANDS)
            .toList()
        if (centersInBitmap.isEmpty()) return emptyList()

        val colorMatrix = ColorMatrix().apply { setSaturation(0f) }.apply {
            postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1.55f, 0f, 0f, 0f, -70f,
                        0f, 1.55f, 0f, 0f, -70f,
                        0f, 0f, 1.55f, 0f, -70f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
        }
        val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(colorMatrix) }
        val out = mutableListOf<OcrTextBlock>()
        for (cy in centersInBitmap) {
            val top = (cy - bandH * 0.5f).roundToInt().coerceIn(0, bitmap.height)
            val bottom = (cy + bandH * 0.5f).roundToInt().coerceIn(top, bitmap.height)
            if (bottom - top < 48) continue
            val strip = runCatching { Bitmap.createBitmap(bitmap, 0, top, bitmap.width, bottom - top) }.getOrNull()
                ?: continue
            val contrasted = runCatching { Bitmap.createBitmap(strip.width, strip.height, Bitmap.Config.ARGB_8888) }
                .getOrNull()
            if (contrasted == null) {
                if (!strip.isRecycled) strip.recycle()
                continue
            }
            try {
                Canvas(contrasted).drawBitmap(strip, 0f, 0f, paint)
                val recs = safeRun(engine, contrasted, fastRunParam)?.recRes.orEmpty()
                for (rec in recs) {
                    val blk = toTextBlock(rec, padPx = 0) ?: continue
                    val adjLeft = (blk.left - pad).coerceAtLeast(0.0)
                    val adjRight = (blk.right - pad).coerceAtLeast(adjLeft)
                    val adjCenterY = (blk.centerY + top - pad).coerceAtLeast(0.0)
                    out += blk.copy(left = adjLeft, right = adjRight, centerY = adjCenterY)
                }
            } finally {
                if (!strip.isRecycled) strip.recycle()
                if (!contrasted.isRecycled) contrasted.recycle()
            }
        }
        return out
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
}

object OcrEngineProvider {
    val engine: OcrEngine = RapidOcrEngine
}
