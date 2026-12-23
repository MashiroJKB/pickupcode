package io.github.mashirojkb.pickupcode.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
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
import kotlin.math.min

/**
 * full 完整版离线截图 OCR 实现（RapidOCR PP-OCRv4 + ONNX Runtime，关闭方向分类 Cls 模型以提速并减包）
 */
private object RapidOcrEngine : OcrEngine {

    private const val MAX_IMAGE_EDGE_PX = 1920
    private const val DET_MAX_SIDE_LEN = 1440
    private const val REC_BATCH_SIZE = 6
    private const val CROP_EDGE_PADDING_PX = 24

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
        val prepared = decodeScaledSoftwareBitmap(appContext, imageUri)
        val bitmap = prepared.bitmap
        try {
            val ocrResult = engineMutex.withLock {
                val engine = engineInstance ?: RapidOCR.create(appContext, buildFastOcrConfig()).also {
                    engineInstance = it
                }
                engine.run(bitmap, fastRunParam)
            }
            val recList = ocrResult?.recRes.orEmpty()
            val blocks = recList.mapNotNull { rec -> toTextBlock(rec, prepared.padPx) }
            val recognizedLines = ScreenshotOcrHelper.assembleBlocksToLines(
                blocks = blocks,
                imageHeight = prepared.contentHeight,
                imageWidth = prepared.contentWidth
            )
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
