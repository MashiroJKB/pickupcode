package io.github.mashirojkb.pickupcode.util

import android.app.RecoverableSecurityException
import android.content.ContentUris
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import io.github.mashirojkb.pickupcode.ocr.OcrEngineProvider
import kotlin.math.abs
import kotlin.math.max

/**
 * 单个 OCR 识别文本框（用于纯 Kotlin 视觉行序重组与 JVM 单元测试）
 */
internal data class OcrTextBlock(
    val text: String,
    val left: Double,
    val centerY: Double,
    val height: Double,
    val confidence: Float
)

/**
 * 单行重组后的 OCR 文本及其归一化纵向坐标（用于详情页顶部浮层锚点与多包裹卡片 Y 轴分桶）
 */
data class OcrRecognizedLine(
    val text: String,
    val centerYRatio: Float = -1f,
    val heightRatio: Float = 0f
)

data class ScreenshotOcrResult(
    val text: String,
    val elapsedMillis: Long,
    val blockCount: Int,
    val lines: List<OcrRecognizedLine> = emptyList()
)

sealed interface ScreenshotDeleteOutcome {
    data object DeletedDirectly : ScreenshotDeleteOutcome
    data class RequiresConfirmation(val intentSender: IntentSender) : ScreenshotDeleteOutcome
    data object UnsupportedSource : ScreenshotDeleteOutcome
}

/**
 * 离线截图识别入口（通过 OcrEngineProvider 按渠道解耦：full 版使用 RapidOCR，lite 版为空壳零原生库）
 */
object ScreenshotOcrHelper {

    private const val MIN_BLOCK_CONFIDENCE = 0.45f
    private const val SAME_LINE_Y_TOLERANCE_RATIO = 0.55

    val isSupported: Boolean
        get() = OcrEngineProvider.engine.isSupported

    val editionLabel: String
        get() = OcrEngineProvider.engine.editionLabel

    fun warmupAsync(context: Context) {
        OcrEngineProvider.engine.warmupAsync(context)
    }

    suspend fun recognizeFromUri(
        context: Context,
        imageUri: Uri
    ): ScreenshotOcrResult = OcrEngineProvider.engine.recognizeFromUri(context, imageUri)

    /**
     * 将 OCR 识别出的分散文本框按视觉阅读顺序（从上到下、同行从左到右）重组为连续文本，
     * 使「取件码」与同行右侧码值（如「J2-3-4126」）连成一行，直接命中 PickupMessageParser 策略 A。
     */
    internal fun assembleBlocksToText(blocks: List<OcrTextBlock>): String {
        return assembleBlocksToLines(blocks, imageHeight = 0)
            .joinToString("\n") { it.text }
            .trim()
    }

    /**
     * 将 OCR 识别出的分散文本框重组为带归一化纵向坐标的行列表（供版面感知分桶与顶部锚点使用）。
     */
    internal fun assembleBlocksToLines(
        blocks: List<OcrTextBlock>,
        imageHeight: Int = 0
    ): List<OcrRecognizedLine> {
        val filtered = blocks.filter { it.text.isNotBlank() && it.confidence >= MIN_BLOCK_CONFIDENCE }
        if (filtered.isEmpty()) return emptyList()

        val sortedByY = filtered.sortedWith(compareBy<OcrTextBlock> { it.centerY }.thenBy { it.left })
        val lines = mutableListOf<MutableList<OcrTextBlock>>()

        for (block in sortedByY) {
            val currentLine = lines.lastOrNull()
            if (currentLine == null) {
                lines.add(mutableListOf(block))
                continue
            }
            val lineAvgY = currentLine.map { it.centerY }.average()
            val lineAvgHeight = currentLine.map { it.height }.average().coerceAtLeast(12.0)
            val threshold = max(lineAvgHeight, block.height) * SAME_LINE_Y_TOLERANCE_RATIO
            if (abs(block.centerY - lineAvgY) <= threshold) {
                currentLine.add(block)
            } else {
                lines.add(mutableListOf(block))
            }
        }

        val effectiveHeight = if (imageHeight > 0) {
            imageHeight.toDouble()
        } else {
            val maxBottom = filtered.maxOfOrNull { it.centerY + it.height * 0.5 } ?: 0.0
            maxBottom.takeIf { it > 0.0 } ?: 0.0
        }

        return lines.mapNotNull { line ->
            val mergedText = line.sortedBy { it.left }
                .joinToString(" ") { it.text.trim() }
                .trim()
            if (mergedText.isEmpty()) return@mapNotNull null
            val avgY = line.map { it.centerY }.average()
            val avgH = line.map { it.height }.average().coerceAtLeast(12.0)
            val yRatio = if (effectiveHeight > 0.0) (avgY / effectiveHeight).toFloat().coerceIn(0f, 1f) else -1f
            val hRatio = if (effectiveHeight > 0.0) (avgH / effectiveHeight).toFloat().coerceIn(0f, 1f) else 0f
            OcrRecognizedLine(
                text = mergedText,
                centerYRatio = yRatio,
                heightRatio = hRatio
            )
        }
    }

    /**
     * 将 PickVisualMedia / 标准 MediaStore / MediaDocuments Uri 映射为可交给 MediaStore.createDeleteRequest 的实体 Uri。
     */
    internal fun resolveDeletableMediaStoreUri(context: Context, sourceUri: Uri): Uri? {
        if (sourceUri.scheme != "content") return null
        val authority = sourceUri.authority.orEmpty()
        val path = sourceUri.path.orEmpty()

        if (authority == "media" && !path.contains("picker")) {
            return sourceUri
        }

        if (authority == "media" && path.contains("picker")) {
            val mediaId = sourceUri.lastPathSegment?.toLongOrNull() ?: return null
            return ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, mediaId)
        }

        if (authority == "com.android.providers.media.documents" && DocumentsContract.isDocumentUri(context, sourceUri)) {
            val docId = runCatching { DocumentsContract.getDocumentId(sourceUri) }.getOrNull().orEmpty()
            val parts = docId.split(":")
            if (parts.size == 2 && parts[0] == "image") {
                val mediaId = parts[1].toLongOrNull() ?: return null
                return ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, mediaId)
            }
        }

        return null
    }

    /**
     * 零存储权限请求系统删除识别后的原截图
     */
    fun prepareDeleteOriginalImage(context: Context, sourceUri: Uri): ScreenshotDeleteOutcome {
        val mediaUri = resolveDeletableMediaStoreUri(context, sourceUri)
            ?: return ScreenshotDeleteOutcome.UnsupportedSource
        val resolver = context.contentResolver
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val pendingIntent = MediaStore.createDeleteRequest(resolver, listOf(mediaUri))
                ScreenshotDeleteOutcome.RequiresConfirmation(pendingIntent.intentSender)
            }.getOrElse {
                ScreenshotDeleteOutcome.UnsupportedSource
            }
        } else {
            try {
                val rows = resolver.delete(mediaUri, null, null)
                if (rows > 0) {
                    ScreenshotDeleteOutcome.DeletedDirectly
                } else {
                    ScreenshotDeleteOutcome.UnsupportedSource
                }
            } catch (rse: RecoverableSecurityException) {
                ScreenshotDeleteOutcome.RequiresConfirmation(rse.userAction.actionIntent.intentSender)
            } catch (_: Exception) {
                ScreenshotDeleteOutcome.UnsupportedSource
            }
        }
    }
}
