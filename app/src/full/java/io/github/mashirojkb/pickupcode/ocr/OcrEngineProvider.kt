package io.github.mashirojkb.pickupcode.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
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
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * full 完整版离线截图 OCR 实现（RapidOCR PP-OCRv4 + ONNX Runtime，关闭方向分类 Cls 模型以提速并减包）
 */
private object RapidOcrEngine : OcrEngine {

    private const val MAX_IMAGE_EDGE_PX = 1080
    private const val DET_MAX_SIDE_LEN = 960
    private const val REC_BATCH_SIZE = 6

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
    }

    private fun buildFastOcrConfig(): OcrConfig {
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
            }
            rec.apply {
                recBatchNum = REC_BATCH_SIZE
                intraOpNumThreads = optimalThreads
                interOpNumThreads = 1
            }
        }
    }

    private suspend fun getOrCreateEngine(appContext: Context): RapidOCR {
        engineInstance?.let { return it }
        return engineMutex.withLock {
            engineInstance ?: RapidOCR.create(appContext, buildFastOcrConfig()).also {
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
        val bitmap = decodeScaledSoftwareBitmap(appContext, imageUri)
        try {
            val ocrResult = engineMutex.withLock {
                val engine = engineInstance ?: RapidOCR.create(appContext, buildFastOcrConfig()).also {
                    engineInstance = it
                }
                engine.run(bitmap, fastRunParam)
            }
            val recList = ocrResult?.recRes.orEmpty()
            val blocks = recList.mapNotNull(::toTextBlock)
            val recognizedLines = ScreenshotOcrHelper.assembleBlocksToLines(blocks, imageHeight = bitmap.height)
            val assembled = recognizedLines.joinToString("\n") { it.text }.trim().ifBlank {
                ocrResult?.strRes.orEmpty().trim()
            }
            val elapsedMs = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
            ScreenshotOcrResult(
                text = assembled,
                elapsedMillis = elapsedMs,
                blockCount = blocks.size,
                lines = recognizedLines
            )
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    private fun decodeScaledSoftwareBitmap(context: Context, imageUri: Uri): Bitmap {
        val source = ImageDecoder.createSource(context.contentResolver, imageUri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = true
            val width = info.size.width
            val height = info.size.height
            val longestEdge = max(width, height)
            if (longestEdge > MAX_IMAGE_EDGE_PX && width > 0 && height > 0) {
                val scale = MAX_IMAGE_EDGE_PX.toDouble() / longestEdge.toDouble()
                val targetW = (width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (height * scale).roundToInt().coerceAtLeast(1)
                decoder.setTargetSize(targetW, targetH)
            }
        }
    }

    private fun toTextBlock(rec: RecResult): OcrTextBlock? {
        val cleaned = rec.text?.trim().orEmpty()
        if (cleaned.isEmpty()) return null
        val points = rec.dtBoxes
        if (points == null || points.isEmpty()) {
            return OcrTextBlock(
                text = cleaned,
                left = 0.0,
                centerY = 0.0,
                height = 24.0,
                confidence = rec.confidence
            )
        }
        var minX = Double.POSITIVE_INFINITY
        var minY = Double.POSITIVE_INFINITY
        var maxY = Double.NEGATIVE_INFINITY
        for (pt in points) {
            if (pt == null) continue
            if (pt.x < minX) minX = pt.x
            if (pt.y < minY) minY = pt.y
            if (pt.y > maxY) maxY = pt.y
        }
        if (!minX.isFinite() || !minY.isFinite() || !maxY.isFinite()) {
            return OcrTextBlock(
                text = cleaned,
                left = 0.0,
                centerY = 0.0,
                height = 24.0,
                confidence = rec.confidence
            )
        }
        val boxHeight = (maxY - minY).coerceAtLeast(12.0)
        return OcrTextBlock(
            text = cleaned,
            left = minX,
            centerY = (minY + maxY) * 0.5,
            height = boxHeight,
            confidence = rec.confidence
        )
    }
}

object OcrEngineProvider {
    val engine: OcrEngine = RapidOcrEngine
}
