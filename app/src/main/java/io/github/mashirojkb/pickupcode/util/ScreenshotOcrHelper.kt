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
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 单个 OCR 识别文本框（用于纯 Kotlin 视觉行序重组与 JVM 单元测试）
 */
internal data class OcrTextBlock(
    val text: String,
    val left: Double,
    val centerY: Double,
    val height: Double,
    val confidence: Float,
    val right: Double = left
)

/**
 * 单行重组后的 OCR 文本及其归一化纵向坐标（用于详情页顶部浮层锚点与多包裹卡片 Y 轴分桶）
 */
data class OcrRecognizedLine(
    val text: String,
    val centerYRatio: Float = -1f,
    val heightRatio: Float = 0f,
    val minLeftRatio: Float = -1f,
    val maxRightRatio: Float = -1f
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
    private const val SAME_LINE_Y_TOLERANCE_RATIO = 0.62
    internal const val MERGE_LINE_Y_TOLERANCE_RATIO = 0.70
    internal const val MIN_OCR_SHORT_EDGE_PX = 720
    internal const val MAX_OCR_UPSCALE_LONG_EDGE_PX = 1920
    internal const val MAX_OCR_NORMAL_LONG_EDGE_PX = 1440

    // 完整标准分段取件码（如 4-4-1689 / J2-3-4126 / B9-8205）
    private val COMPLETE_HYPHEN_CODE_REGEX = Regex(
        """(?<![0-9A-Za-z-])(?:[0-9A-Za-z]{1,4}-[0-9]{1,3}-[0-9]{3,6}|[A-Za-z]\d{0,3}-\d{3,6}|\d{1,3}-\d{4,6})(?![0-9A-Za-z-])"""
    )
    private val COMPLETE_NUMERIC_CODE_SIGNAL_REGEX = Regex(
        """(?<![0-9A-Za-z-])(?:\d{4,8}|[A-Za-z]\d{2,}-\d{3,})(?![0-9A-Za-z-])"""
    )
    private val RESCUE_CODE_HINT_REGEX = Regex(
        """(?:取件码|件码|提货码|取货码|领取码|自提码|货架码|(?<![0-9A-Za-z-])\d{1,3}-\d{1,2}-)"""
    )
    private val ISO_DATE_IN_BLOCK_REGEX = Regex(
        """(?<![0-9A-Za-z-])20[2-3]\d-(?:0?[1-9]|1[0-2])-(?:0?[1-9]|[12]\d|3[01])"""
    )

    internal fun extractCompleteHyphenCodes(text: String): List<String> =
        COMPLETE_HYPHEN_CODE_REGEX.findAll(text).map { it.value.uppercase() }.toList()

    /**
     * 判断主通道 OCR 文本块是否属于「疑似取件码但尚未读全」的残缺块：
     * - 正常已完整识别出取件码的块直接返回 false，确保主路径零额外推理开销；
     * - 排除纯日期时间块（如 2026-11-07 11:24:52），避免无意义补扫；
     * - 仅当含取件码关键词/半截横杠 + 数字，却缺少完整标准码信号时才触发局部补扫。
     */
    internal fun needsSecondaryCodeRescue(text: String): Boolean {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return false
        val withoutDates = ISO_DATE_IN_BLOCK_REGEX.replace(trimmed, " ")
        if (!RESCUE_CODE_HINT_REGEX.containsMatchIn(withoutDates)) return false
        if (!withoutDates.any { it.isDigit() }) return false
        if (extractCompleteHyphenCodes(withoutDates).isNotEmpty()) return false
        if (COMPLETE_NUMERIC_CODE_SIGNAL_REGEX.containsMatchIn(withoutDates)) return false
        return true
    }

    /**
     * 判断局部外扩重识别的新文本是否值得替换原残缺码块：
     * - 完整标准分段码数量增加时直接采纳；
     * - 未救出新增完整码时，仅当新增字符全为纯码字符（数字/字母/横杠分隔符）才采纳，
     *   防止外扩框吸进邻近「复制」「待取」等按钮词并造成重复拼接。
     */
    internal fun shouldAcceptReexpandReplacement(oldText: String, newText: String): Boolean {
        val oldClean = oldText.trim()
        val newClean = newText.trim()
        if (newClean.isEmpty() || newClean == oldClean) return false
        val oldCount = extractCompleteHyphenCodes(oldClean).size
        val newCount = extractCompleteHyphenCodes(newClean).size
        if (newCount > oldCount) return true
        if (newCount < oldCount || newClean.length <= oldClean.length) return false

        val addedChars = if (newClean.contains(oldClean)) {
            newClean.replaceFirst(oldClean, "")
        } else {
            val commonPrefix = oldClean.commonPrefixWith(newClean)
            val oldRem = oldClean.removePrefix(commonPrefix)
            val newRem = newClean.removePrefix(commonPrefix)
            val commonSuffix = oldRem.commonSuffixWith(newRem)
            newRem.removeSuffix(commonSuffix)
        }.trim()
        if (addedChars.isEmpty()) return false
        val hasCodeChar = addedChars.any { it.isDigit() || it in 'A'..'Z' || it in 'a'..'z' }
        val allPureCodeChars = addedChars.all {
            it.isDigit() || it in 'A'..'Z' || it in 'a'..'z' || it == '-' || it == '—' || it == '–' || it == '_' || it == ' '
        }
        return hasCodeChar && allPureCodeChars
    }

    /**
     * 非破坏性增强通道字面合并：
     * - 主通道文本块永不因增强通道未识别到而被删掉；
     * - 仅在同一视觉行且水平区域对齐（重叠 >= 25% 或中心 X 偏差 <= 60%）时择优替换，
     *   杜绝双列截图中补扫出的右列取件码覆盖同行左列驿站名/品牌名；
     * - 不满足水平对齐的增强块作为独立块追加。
     */
    internal fun mergeOcrEnhancementBlocks(
        primary: List<OcrTextBlock>,
        enhancedChannels: List<List<OcrTextBlock>>
    ): List<OcrTextBlock> {
        if (enhancedChannels.isEmpty()) return primary
        val merged = primary.toMutableList()
        for (channel in enhancedChannels) {
            for (candidate in channel) {
                val candidateCodes = extractCompleteHyphenCodes(candidate.text)
                if (candidateCodes.isEmpty()) continue
                val caLeft = min(candidate.left, candidate.right)
                val caRight = max(candidate.left, candidate.right)
                val caWidth = (caRight - caLeft).coerceAtLeast(1.0)
                val caCenterX = (caLeft + caRight) * 0.5

                var matchIndex = -1
                var bestOverlapScore = -1.0
                var bestPrefixBonus = -1
                var minDy = Double.POSITIVE_INFINITY
                for (i in merged.indices) {
                    val existing = merged[i]
                    val dy = abs(existing.centerY - candidate.centerY)
                    val tolerance = max(existing.height, candidate.height) * MERGE_LINE_Y_TOLERANCE_RATIO
                    if (dy > tolerance) continue

                    val exLeft = min(existing.left, existing.right)
                    val exRight = max(existing.left, existing.right)
                    val exWidth = (exRight - exLeft).coerceAtLeast(1.0)
                    val overlapX = (min(exRight, caRight) - max(exLeft, caLeft)).coerceAtLeast(0.0)
                    // 严格要求存在实际水平交集，禁止水平完全不重叠的宽站名块仅因单侧较宽而被右侧补扫码覆写
                    if (overlapX <= 0.0) continue
                    val unionX = (max(exRight, caRight) - min(exLeft, caLeft)).coerceAtLeast(1.0)
                    val overlapRatioMin = overlapX / min(exWidth, caWidth)
                    val iouX = overlapX / unionX
                    if (overlapRatioMin < 0.25 && iouX < 0.15) continue

                    val existingTrim = existing.text.trim()
                    val candidateTrim = candidate.text.trim()
                    val prefixBonus = if (
                        existingTrim.isNotEmpty() &&
                        (candidateTrim.contains(existingTrim, ignoreCase = true) ||
                            existingTrim.any { it.isDigit() })
                    ) 1 else 0

                    val betterCandidate = when {
                        overlapRatioMin > bestOverlapScore + 0.05 -> true
                        abs(overlapRatioMin - bestOverlapScore) <= 0.05 && prefixBonus > bestPrefixBonus -> true
                        abs(overlapRatioMin - bestOverlapScore) <= 0.05 && prefixBonus == bestPrefixBonus && dy < minDy -> true
                        else -> false
                    }
                    if (betterCandidate) {
                        bestOverlapScore = overlapRatioMin
                        bestPrefixBonus = prefixBonus
                        minDy = dy
                        matchIndex = i
                    }
                }
                if (matchIndex < 0) {
                    merged += candidate
                    continue
                }
                val existing = merged[matchIndex]
                val existingCodes = extractCompleteHyphenCodes(existing.text)
                val candidateBetter = candidateCodes.size > existingCodes.size ||
                    (candidateCodes.size == existingCodes.size &&
                        (candidate.confidence > existing.confidence ||
                            (candidate.confidence >= existing.confidence - 0.02f &&
                                candidate.text.trim().length > existing.text.trim().length)))
                if (candidateBetter) {
                    merged[matchIndex] = candidate
                }
            }
        }
        return merged
    }

    // 菜鸟/快递列表左侧品牌 Logo 图标区域常见噪声水印（不含分段取件码时予以过滤）
    private val LEFT_ICON_LOGO_NOISE_REGEX = Regex(
        """^(?:韵达|圆通|中通|申通|极兔|顺丰|菜鸟|京东|邮政|德邦|百世|丰巢|速递|快递|EXPRESS|YUNDA|YTO|ZTO|STO|SF|J&T|JT|JD|EMS|CN|EX|EXP|[A-Za-z]{1,4})$""",
        RegexOption.IGNORE_CASE
    )
    private val BLOCK_CONTAINS_HYPHEN_CODE_REGEX = Regex("""[A-Za-z0-9]{1,5}-\d{1,4}(?:-\d{1,6})?""")

    /**
     * 计算局部裁切小图/扁图与常规全屏截图的 OCR 目标解码尺寸：
     * - 短边 < 720px 时等比放大以提升数字与短横线识别率（同时限制长边不超过 1920px 防内存峰值）；
     * - 常规大图按长边 <= 1440px 等比缩小。
     */
    internal fun computeOcrTargetSize(width: Int, height: Int): Pair<Int, Int> {
        if (width <= 0 || height <= 0) return width to height
        val shortEdge = min(width, height)
        val longEdge = max(width, height)
        if (shortEdge < MIN_OCR_SHORT_EDGE_PX) {
            val desiredScale = MIN_OCR_SHORT_EDGE_PX.toDouble() / shortEdge.toDouble()
            val maxAllowedScale = MAX_OCR_UPSCALE_LONG_EDGE_PX.toDouble() / longEdge.toDouble()
            val scale = min(desiredScale, maxAllowedScale)
            if (scale > 1.0) {
                return (width * scale).roundToInt().coerceAtLeast(1) to
                    (height * scale).roundToInt().coerceAtLeast(1)
            }
            return width to height
        }
        if (longEdge > MAX_OCR_NORMAL_LONG_EDGE_PX) {
            val scale = MAX_OCR_NORMAL_LONG_EDGE_PX.toDouble() / longEdge.toDouble()
            return (width * scale).roundToInt().coerceAtLeast(1) to
                (height * scale).roundToInt().coerceAtLeast(1)
        }
        return width to height
    }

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
     * 当传入 imageWidth > 0 时，自动过滤快递列表卡片左侧图标区 Logo 装饰文字噪声（如「韵达」「EXPRESS」）。
     */
    internal fun assembleBlocksToLines(
        blocks: List<OcrTextBlock>,
        imageHeight: Int = 0,
        imageWidth: Int = 0
    ): List<OcrRecognizedLine> {
        val filtered = blocks.filter { it.text.isNotBlank() && it.confidence >= MIN_BLOCK_CONFIDENCE }
        if (filtered.isEmpty()) return emptyList()

        val hasMainColumnBlocks = imageWidth > 0 && filtered.any {
            it.left / imageWidth.toDouble() >= 0.20
        }
        val withoutLeftIconNoise = if (hasMainColumnBlocks) {
            filtered.filterNot { block -> isLeftIconLogoNoiseBlock(block, imageWidth) }
        } else {
            filtered
        }
        val activeBlocks = if (withoutLeftIconNoise.isNotEmpty()) withoutLeftIconNoise else filtered

        val sortedByY = activeBlocks.sortedWith(compareBy<OcrTextBlock> { it.centerY }.thenBy { it.left })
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
            val maxBottom = activeBlocks.maxOfOrNull { it.centerY + it.height * 0.5 } ?: 0.0
            maxBottom.takeIf { it > 0.0 } ?: 0.0
        }

        return lines.mapNotNull { line ->
            val sortedLine = line.sortedBy { it.left }
            val cleanedLine = filterLeftThumbnailWatermarkBlocks(sortedLine, imageWidth)
            val mergedText = cleanedLine
                .joinToString(" ") { it.text.trim() }
                .trim()
            if (mergedText.isEmpty()) return@mapNotNull null
            val avgY = cleanedLine.map { it.centerY }.average()
            val avgH = cleanedLine.map { it.height }.average().coerceAtLeast(12.0)
            val yRatio = if (effectiveHeight > 0.0) (avgY / effectiveHeight).toFloat().coerceIn(0f, 1f) else -1f
            val hRatio = if (effectiveHeight > 0.0) (avgH / effectiveHeight).toFloat().coerceIn(0f, 1f) else 0f
            val minLeftRatio = if (imageWidth > 0) {
                (cleanedLine.minOf { it.left } / imageWidth.toDouble()).toFloat().coerceIn(0f, 1f)
            } else {
                -1f
            }
            val maxRightRatio = if (imageWidth > 0) {
                (cleanedLine.maxOf { max(it.right, it.left) } / imageWidth.toDouble()).toFloat().coerceIn(0f, 1f)
            } else {
                -1f
            }
            OcrRecognizedLine(
                text = mergedText,
                centerYRatio = yRatio,
                heightRatio = hRatio,
                minLeftRatio = minLeftRatio,
                maxRightRatio = maxRightRatio
            )
        }
    }

    /**
     * 过滤同一水平行左侧商品缩略图内的包装小字水印块（如电商订单页/微信小店缩略图中的品牌/规格印刷字）：
     * 仅当右侧存在主列正文块（leftRatio >= 0.25）且左侧块完全落在缩略图列（rightRatio <= 0.285）、
     * 不含取件码且（字号偏小 或 为短包装印刷字 <= 8 字符）时剔除，避免拼入商品标题。
     */
    private fun filterLeftThumbnailWatermarkBlocks(
        sortedLine: List<OcrTextBlock>,
        imageWidth: Int
    ): List<OcrTextBlock> {
        if (imageWidth <= 0 || sortedLine.size < 2) return sortedLine
        val mainColumnBlocks = sortedLine.filter { it.left / imageWidth.toDouble() >= 0.25 }
        if (mainColumnBlocks.isEmpty()) return sortedLine
        val mainMaxHeight = mainColumnBlocks.maxOf { it.height }
        val filtered = sortedLine.filterNot { block ->
            val effectiveRight = max(block.right, block.left)
            val rightRatio = effectiveRight / imageWidth.toDouble()
            val textLen = block.text.trim().length
            val inThumbnailZone = rightRatio <= 0.285 || (rightRatio <= 0.31 && block.height < mainMaxHeight * 0.78)
            inThumbnailZone &&
                (block.height < mainMaxHeight * 0.92 || textLen <= 8) &&
                !BLOCK_CONTAINS_HYPHEN_CODE_REGEX.containsMatchIn(block.text)
        }
        return if (filtered.isNotEmpty()) filtered else sortedLine
    }

    private fun isLeftIconLogoNoiseBlock(block: OcrTextBlock, imageWidth: Int): Boolean {
        if (imageWidth <= 0) return false
        val cleaned = block.text.trim()
        if (cleaned.isEmpty() || BLOCK_CONTAINS_HYPHEN_CODE_REGEX.containsMatchIn(cleaned)) return false
        val effectiveRight = max(block.right, block.left)
        val rightRatio = effectiveRight / imageWidth.toDouble()
        val centerXRatio = ((block.left + effectiveRight) * 0.5) / imageWidth.toDouble()
        if (rightRatio > 0.24 || centerXRatio > 0.17) return false
        val compact = cleaned.replace(Regex("""[\s·•.\-_]+"""), "")
        return LEFT_ICON_LOGO_NOISE_REGEX.matches(compact)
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
