package io.github.mashirojkb.pickupcode.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.util.Log
import io.github.hzkitty.entity.ParamConfig
import io.github.mashirojkb.pickupcode.data.photo.PhotoFindHit
import io.github.mashirojkb.pickupcode.data.photo.PhotoFindReport
import io.github.mashirojkb.pickupcode.data.photo.PhotoFindTarget
import io.github.mashirojkb.pickupcode.data.photo.PhotoFindTextUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 照片找件（full 版离线实现）：
 * 用待取代取列表反向定位货架实拍中的具体包裹。
 *
 * 不变量：
 * - OCR 原文是唯一事实：只裁标点噪声，不切分连续数字、不补横杠、不纠错；
 * - 全静默：不弹确认窗，未命中仅灰显；
 * - 全程本地离线，无 INTERNET 权限。
 *
 * 性能不变量：
 * - RapidOCR4J 在 useDet=false 时会跳过 TextDetector，把整张输入图当作唯一裁片
 *   送进 TextRecognizer，返回的 RecResult 没有 dtBoxes（无法定位行、也无坐标）；
 *   因此每个裁片必须走一次 det+rec，且绝不叠加无效的 recOnly 空转；
 * - 救援只针对未命中目标，候选按「含数字 + 标签尺寸」打分排序并设上限与时间预算，
 *   避免手机上出现数分钟无响应的长尾扫描。
 */
object PhotoFindFullScanner : PhotoFindScanner {

    override val isSupported: Boolean = true

    private const val TAG = "PhotoFind"
    private const val MIN_CONFIDENCE = 0.85f
    private const val RESCUE_A_MAX_BOXES = 48
    private const val RESCUE_B_MAX_CENTERS = 32
    private const val RESCUE_BUDGET_MS = 60_000L
    // 与 OcrEngineProvider.DET_MAX_SIDE_LEN 对齐：引擎内部已限长 1440，无需再做 2560 重复检测
    private const val DET_INPUT_LIMIT = 1440
    private const val RESCUE_B_UPSCALE = 1.5f
    /** 蒸馏专用小标签判别器：真机 det 仅约 20 框/图，Pass1 门控无收益，默认关闭保留开关 */
    private const val USE_STUDENT_PASS1_GATE = false
    private const val STUDENT_PASS1_TOP_K = 20
    /** 8 张批次总预算（替代原先每图独立 60s 的无上限长尾） */
    private const val BATCH_BUDGET_MS = 360_000L

    private data class DetBox(
        val left: Float, val top: Float, val right: Float, val bottom: Float, val score: Float
    )
    private data class OcrRead(val text: String, val confidence: Float, val channel: String, val stage: String)

    private val cropParam: ParamConfig = ParamConfig().apply {
        useDet = true
        useCls = false
        useRec = true
        returnWordBox = false
        textScore = 0f
        // 与离线原型对齐：放宽检测框阈值、紧外扩，保住小号面单标签
        setBoxThresh(0.25f)
        setUnclipRatio(1.6f)
    }

    override suspend fun scan(
        context: Context,
        imageUris: List<Uri>,
        targets: List<PhotoFindTarget>,
        onProgress: (String) -> Unit,
        onIncremental: (PhotoFindReport) -> Unit
    ): PhotoFindReport = withContext(Dispatchers.Default) {
        val startNs = System.nanoTime()
        if (targets.isEmpty() || imageUris.isEmpty()) {
            return@withContext PhotoFindReport(emptyList(), targets, 0L)
        }
        val count = minOf(imageUris.size, 8)
        if (imageUris.size > count) {
            Log.w(TAG, "photo batch truncated from ${imageUris.size} to $count")
        }
        val uris = imageUris.take(count)
        // RapidOCR4J 引擎由全局 Mutex 串行保护，逐张扫描比并发抢锁更高效；
        // 批次级硬预算替代原先「每图独立 60s」的无上限长尾（8 图最坏 8 分钟）。
        val deadlineNs = startNs + BATCH_BUDGET_MS * 1_000_000L
        val allHits = ArrayList<PhotoFindHit>()
        val targetByTail = targets.associateBy { it.tail.uppercase() }
        for ((index, uri) in uris.withIndex()) {
            coroutineContext.ensureActive()
            // 勾选目标全部命中后不再扫描剩余照片，避免无谓的 det+rec 推理
            if (allHits.isNotEmpty() &&
                allHits.map { it.target.tail }.toSet().containsAll(targetByTail.keys)
            ) {
                Log.w(TAG, "all selected targets hit before photo[$index], skip remaining ${uris.size - index} photos")
                break
            }
            if (System.nanoTime() >= deadlineNs) {
                Log.w(TAG, "batch budget reached before photo[$index]")
                break
            }
            onProgress("正在扫描第 ${index + 1}/$count 张照片…")
            val decoded = runCatching { decodeFullBitmap(context, uri) }
                .onFailure { ex ->
                    Log.w(TAG, "photo[$index] 解码失败: $uri ${ex.javaClass.simpleName}: ${ex.message}", ex)
                }.getOrNull() ?: continue
            try {
                val photoHits = runCatching {
                    scanOneBitmap(context, decoded, index, targetByTail, onProgress, deadlineNs)
                }.onFailure { ex ->
                    Log.w(TAG, "photo[$index] 扫描异常: ${ex.javaClass.simpleName}: ${ex.message}", ex)
                }.getOrDefault(emptyList())
                allHits += photoHits
                // 每完成一张即刻把已命中结果交给 UI，避免 8 张全部跑完才出结果
                onIncremental(buildReport(allHits, targets, startNs))
            } finally {
                if (!decoded.isRecycled) decoded.recycle()
            }
        }
        val report = buildReport(allHits, targets, startNs)
        Log.w(TAG, "scan finished targets=${targets.size} hits=${report.hits.size} " +
            "tails=${report.hits.joinToString(",") { it.target.tail }} elapsed=${report.elapsedMillis}ms")
        report
    }

    private fun buildReport(
        hits: Collection<PhotoFindHit>,
        targets: List<PhotoFindTarget>,
        startNs: Long
    ): PhotoFindReport {
        val bestByTail = HashMap<String, PhotoFindHit>()
        for (hit in hits) {
            val prev = bestByTail[hit.target.tail]
            if (prev == null || hit.confidence > prev.confidence) {
                bestByTail[hit.target.tail] = hit
            }
        }
        val orderedHits = targets.mapNotNull { bestByTail[it.tail] }
            .sortedWith(Comparator { a, b ->
                io.github.mashirojkb.pickupcode.data.local.PickupItemEntity.compareCodesNaturally(
                    a.target.code, b.target.code
                )
            })
        val hitTails = orderedHits.map { it.target.tail }.toSet()
        val elapsed = ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(1L)
        return PhotoFindReport(orderedHits, targets.filterNot { it.tail in hitTails }, elapsed)
    }

    private fun decodeFullBitmap(context: Context, uri: Uri): Bitmap {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.isMutableRequired = true
        }
    }

    private suspend fun scanOneBitmap(
        context: Context,
        bitmap: Bitmap,
        photoIndex: Int,
        targetByTail: Map<String, PhotoFindTarget>,
        onProgress: (String) -> Unit,
        deadlineNs: Long = Long.MAX_VALUE
    ): List<PhotoFindHit> {
        val startNs = System.nanoTime()
        if (System.nanoTime() >= deadlineNs) return emptyList()
        val tailSet = targetByTail.keys
        val boxes = detectBoxes(context, bitmap, photoIndex, deadlineNs)
        if (boxes.isEmpty()) {
            Log.w(TAG, "photo[$photoIndex] no det boxes (${bitmap.width}x${bitmap.height})")
            return emptyList()
        }
        Log.w(TAG, "photo[$photoIndex] det boxes=${boxes.size} size=${bitmap.width}x${bitmap.height} " +
            "elapsed=${elapsedMs(startNs)}ms")

        // 蒸馏小模型排序：仅对 Top-K 高概率数字行提案跑 Pass1 四通道，异常自动回退全量
        val pass1Idx = if (USE_STUDENT_PASS1_GATE && boxes.size > STUDENT_PASS1_TOP_K) {
            val indexedCrops = ArrayList<Pair<Int, Bitmap>>(boxes.size)
            for ((bi, box) in boxes.withIndex()) {
                val c = safeCrop(bitmap, box.left, box.top, box.right, box.bottom, pad = 3)
                if (c != null && c.width >= 8 && c.height >= 6) indexedCrops += bi to c
                else c?.recycleSafe()
            }
            val scores = try {
                ShelfCodeStudent.scoreCrops(context, indexedCrops.map { it.second })
            } finally {
                for ((_, c) in indexedCrops) if (!c.isRecycled) c.recycleSafe()
            }
            if (scores != null && scores.size == indexedCrops.size) {
                val ranked = indexedCrops.indices.sortedByDescending { scores[it] }
                    .take(STUDENT_PASS1_TOP_K)
                    .map { indexedCrops[it].first }.sorted()
                Log.w(TAG, "photo[$photoIndex] student gate ${ranked.size}/${boxes.size} " +
                    "topScore=${scores.maxOrNull() ?: 0f} elapsed=${elapsedMs(startNs)}ms")
                ranked
            } else {
                Log.w(TAG, "photo[$photoIndex] student gate fallback to all boxes")
                boxes.indices.toList()
            }
        } else boxes.indices.toList()

        // Pass1：紧框 pad=2，0°/180° × RGB/灰度对比 2×
        val pass1Text = HashMap<Int, String>()
        val bestPerBox = HashMap<Int, HashMap<String, OcrRead>>()
        var pass1Calls = 0
        for (bi in pass1Idx) {
            val box = boxes[bi]
            coroutineContext.ensureActive()
            if (System.nanoTime() >= deadlineNs) break
            val crop = safeCrop(bitmap, box.left, box.top, box.right, box.bottom, pad = 2)
            if (crop == null || crop.width < 8 || crop.height < 6) continue
            try {
                val gray2 = upscale(grayContrast(crop, 1.55f), 2f)
                var channels: List<Pair<Bitmap, String>> = emptyList()
                try {
                    channels = listOf(
                        crop to "raw0",
                        rotate(crop, 180f) to "raw180",
                        gray2 to "gray0",
                        rotate(gray2, 180f) to "gray180"
                    )
                    val sb = StringBuilder()
                    for ((img, cn) in channels) {
                        if (img.width < 8 || img.height < 6) continue
                        pass1Calls++
                        val read = readCrop(context, img, cn, "pass1") ?: continue
                        sb.append(read.text).append(' ')
                        val map = bestPerBox.getOrPut(bi) { HashMap() }
                        for (tail in PhotoFindTextUtil.lastLargeTails(read.text)) {
                            if (tail in tailSet && read.confidence >= MIN_CONFIDENCE) {
                                val prev = map[tail]
                                if (prev == null || read.confidence > prev.confidence) map[tail] = read
                            }
                        }
                    }
                    pass1Text[bi] = sb.toString()
                } finally {
                    gray2.recycleSafe()
                    // rotate(..., 180f) 生成的独立 Bitmap 必须一并回收，否则每框泄漏 2 张图像
                    for ((img, _) in channels) {
                        if (img !== crop && img !== gray2) img.recycleSafe()
                    }
                }
            } finally {
                crop.recycleSafe()
            }
        }
        val found = HashMap<String, PhotoFindHit>()
        recordBoxHits(found, boxes, bestPerBox, photoIndex, targetByTail)
        Log.w(TAG, "photo[$photoIndex] pass1 calls=$pass1Calls hits=${found.size} " +
            "tails=${found.keys.sorted().joinToString(",")} elapsed=${elapsedMs(startNs)}ms")

        val rescueStartNs = System.nanoTime()
        val candidateIdx = rankedCandidateIdx(boxes, pass1Text)
        var rescueCalls = 0
        var rescueBCalls = 0
        var missingB: MutableSet<String> = mutableSetOf()
        // 救援阶段隔离：任何异常都不得吞掉 Pass1 已命中的结果
        try {

        // 救援 A：仅对未命中目标，做 90°/270° 与倾斜矫正
        val missingA = (tailSet - found.keys).toMutableSet()
        if (missingA.isNotEmpty() && !budgetExceeded(rescueStartNs, deadlineNs)) {
            onProgress("正在定向矫正倾斜 / 倒置标签…")
            val limit = minOf(RESCUE_A_MAX_BOXES, candidateIdx.size)
            outerA@ for (step in 0 until limit) {
                coroutineContext.ensureActive()
                if (budgetExceeded(rescueStartNs, deadlineNs)) break@outerA
                if (step % 8 == 0) {
                    onProgress("正在定向矫正倾斜 / 倒置标签…(${step + 1}/$limit)")
                }
                val bi = candidateIdx[step]
                val box = boxes[bi]
                val crop = safeCrop(bitmap, box.left, box.top, box.right, box.bottom, pad = 3)
                    ?: continue
                try {
                    val gray19 = upscale(grayContrast(crop, 1.9f), 2f)
                    val variants = ArrayList<Pair<Bitmap, String>>(8)
                    variants += rotate(crop, 90f) to "rot90"
                    variants += rotate(crop, 270f) to "rot270"
                    variants += rotate(gray19, 90f) to "grot90"
                    variants += rotate(gray19, 270f) to "grot270"
                    for (ang in listOf(-16f, -8f, 8f, 16f)) {
                        variants += rotateScale(crop, ang, 2f) to "ds${ang.toInt()}"
                    }
                    try {
                        for ((img, cn) in variants) {
                            if (img === crop || img === gray19) continue
                            coroutineContext.ensureActive()
                            rescueCalls++
                            val read = readCrop(context, img, cn, "rescueA") ?: continue
                            if (read.confidence < MIN_CONFIDENCE) continue
                            for (tail in PhotoFindTextUtil.lastLargeTails(read.text)) {
                                if (tail in missingA) {
                                    recordHit(found, boxes[bi], photoIndex, tail, read, targetByTail)
                                    missingA.remove(tail)
                                }
                            }
                            if (missingA.isEmpty()) break@outerA
                        }
                    } finally {
                        gray19.recycleSafe()
                        for ((img, _) in variants) if (img !== crop && img !== gray19) img.recycleSafe()
                    }
                } finally {
                    crop.recycleSafe()
                }
            }
        }
        Log.w(TAG, "photo[$photoIndex] rescueA missing=${missingA.size} calls=$rescueCalls " +
            "elapsed=${elapsedMs(rescueStartNs)}ms")

        // 救援 B：白色面单 ROI + 1.5× 放大；先跑全块，全块已可读则跳过重叠子区
        missingB = (tailSet - found.keys).toMutableSet()
        if (missingB.isNotEmpty() && !budgetExceeded(rescueStartNs, deadlineNs)) {
            onProgress("正在放大白色面单区域…")
            val seenCenters = HashSet<Pair<Int, Int>>()
            var used = 0
            outerB@ for (bi in candidateIdx) {
                coroutineContext.ensureActive()
                if (used >= RESCUE_B_MAX_CENTERS || budgetExceeded(rescueStartNs, deadlineNs)) break@outerB
                val box = boxes[bi]
                val cx = (box.left + box.right) * 0.5f
                val cy = (box.top + box.bottom) * 0.5f
                val key = (cx / 40f).roundToInt() to (cy / 40f).roundToInt()
                if (!seenCenters.add(key)) continue
                used++
                if (used % 8 == 0) {
                    onProgress("正在放大白色面单区域…(${used}/$RESCUE_B_MAX_CENTERS)")
                }
                val w = max(55f, (box.right - box.left) * 2.0f)
                val h = max(28f, (box.bottom - box.top) * 2.6f)
                val patch = safeCrop(bitmap, cx - w, cy - h, cx + w, cy + h, pad = 0) ?: continue
                val pw = patch.width; val ph = patch.height
                if (pw < 12 || ph < 8) { patch.recycleSafe(); continue }
                val subY = (ph * 0.15f).roundToInt().coerceIn(0, (ph - 1).coerceAtLeast(0))
                val subH = (ph * 0.70f).roundToInt().coerceIn(1, (ph - subY).coerceAtLeast(1))
                val subX = (pw * 0.25f).roundToInt().coerceIn(0, (pw - 1).coerceAtLeast(0))
                val subW = (pw * 0.75f).roundToInt().coerceIn(1, (pw - subX).coerceAtLeast(1))
                val subs = listOfNotNull(
                    patch,
                    subBitmap(patch, 0, subY, pw, subH),
                    subBitmap(patch, subX, subY, subW, subH)
                )
                val subNames = listOf("all", "mid", "right")
                try {
                    var skipSubs = false
                    for ((si, sub) in subs.withIndex()) {
                        if (si > 0 && skipSubs) break
                        if (si >= subNames.size || sub.width < 12 || sub.height < 8) continue
                        coroutineContext.ensureActive()
                        rescueBCalls++
                        val gray = upscale(grayContrast(sub, 1.5f), RESCUE_B_UPSCALE)
                        try {
                            val read = readCrop(context, gray, "sticker-${subNames[si]}x1.5", "rescueB") ?: continue
                            if (si == 0 && read.confidence >= MIN_CONFIDENCE &&
                                read.text.count { it.isDigit() } >= 2
                            ) {
                                // 整块面单已稳定读出数字，不再重复跑高度重叠的 mid/right 子区
                                skipSubs = true
                            }
                            if (read.confidence < MIN_CONFIDENCE) continue
                            for (tail in PhotoFindTextUtil.lastLargeTails(read.text)) {
                                if (tail in missingB) {
                                    recordHit(found, box, photoIndex, tail, read, targetByTail)
                                    missingB.remove(tail)
                                }
                            }
                            if (missingB.isEmpty()) break@outerB
                        } finally {
                            gray.recycleSafe()
                        }
                    }
                } finally {
                    for (sub in subs) if (sub !== patch) sub.recycleSafe()
                    patch.recycleSafe()
                }
            }
        }
        } catch (ex: kotlinx.coroutines.CancellationException) {
            throw ex
        } catch (ex: Exception) {
            Log.w(TAG, "photo[$photoIndex] rescue failed: ${ex.javaClass.simpleName}: ${ex.message}", ex)
        }
        Log.w(TAG, "photo[$photoIndex] rescueB missing=${missingB.size} calls=$rescueBCalls " +
            "totalCalls=${pass1Calls + rescueCalls + rescueBCalls} hits=${found.keys.sorted().joinToString(",")} " +
            "rescueElapsed=${elapsedMs(rescueStartNs)}ms totalElapsed=${elapsedMs(startNs)}ms")
        return found.values.toList()
    }

    private fun budgetExceeded(startNs: Long, deadlineNs: Long = Long.MAX_VALUE): Boolean =
        elapsedMs(startNs) >= RESCUE_BUDGET_MS || System.nanoTime() >= deadlineNs

    private fun elapsedMs(startNs: Long): Long =
        ((System.nanoTime() - startNs) / 1_000_000L).coerceAtLeast(0L)

    /** 救援候选按「pass1 含数字 + 标签尺寸」打分降序，优先覆盖真正可能含码的框 */
    private fun rankedCandidateIdx(
        boxes: List<DetBox>,
        pass1Text: Map<Int, String>
    ): List<Int> = boxes.indices
        .filter { bi ->
            pass1Text[bi].orEmpty().count { it.isDigit() } >= 2 ||
                (boxes[bi].right - boxes[bi].left in 24f..220f &&
                    boxes[bi].bottom - boxes[bi].top in 10f..90f)
        }
        .sortedByDescending { bi ->
            val digits = pass1Text[bi].orEmpty().count { it.isDigit() }
            val w = boxes[bi].right - boxes[bi].left
            val h = boxes[bi].bottom - boxes[bi].top
            val sizeOk = if (w in 24f..220f && h in 10f..90f) 1 else 0
            digits * 2 + sizeOk
        }

    private fun recordBoxHits(
        out: HashMap<String, PhotoFindHit>,
        boxes: List<DetBox>,
        bestPerBox: Map<Int, HashMap<String, OcrRead>>,
        photoIndex: Int,
        targetByTail: Map<String, PhotoFindTarget>
    ) {
        for ((bi, map) in bestPerBox) {
            for ((tail, read) in map) {
                recordHit(out, boxes[bi], photoIndex, tail, read, targetByTail)
            }
        }
    }

    private fun recordHit(
        out: HashMap<String, PhotoFindHit>,
        box: DetBox,
        photoIndex: Int,
        tail: String,
        read: OcrRead,
        targetByTail: Map<String, PhotoFindTarget>
    ) {
        val target = targetByTail[tail] ?: return
        val prev = out[tail]
        if (prev != null && prev.confidence >= read.confidence) return
        // 片区拍照只按末尾大号 4 位尾码匹配，不再做货架前缀冲突判定
        out[tail] = PhotoFindHit(
            target = target,
            photoIndex = photoIndex,
            box = listOf(box.left, box.top, box.right, box.bottom),
            ocrText = read.text.trim(),
            confidence = read.confidence,
            channel = read.channel,
            stage = read.stage,
            prefixConflict = false
        )
    }

    /** 单尺度检测（对齐引擎 det 1440 上限），框坐标统一还原到原图像素 */
    private suspend fun detectBoxes(
        context: Context,
        bitmap: Bitmap,
        photoIndex: Int,
        deadlineNs: Long = Long.MAX_VALUE
    ): List<DetBox> {
        val all = ArrayList<DetBox>()
        val startNs = System.nanoTime()
        coroutineContext.ensureActive()
        if (System.nanoTime() >= deadlineNs) return all
        val scale = minOf(1f, DET_INPUT_LIMIT.toFloat() / maxOf(bitmap.width, bitmap.height))
        val w = (bitmap.width * scale).roundToInt().coerceAtLeast(32)
        val h = (bitmap.height * scale).roundToInt().coerceAtLeast(32)
        val scaled = if (w == bitmap.width && h == bitmap.height) bitmap
        else Bitmap.createScaledBitmap(bitmap, w, h, true)
        try {
            val back = bitmap.width / scaled.width.toFloat()
            val recs = OcrEngineProvider.withRapidOcr(context) { engine ->
                engine.run(scaled, cropParam)?.recRes.orEmpty()
            }
            for (rec in recs) {
                val pts = rec.dtBoxes ?: continue
                var minX = Double.POSITIVE_INFINITY
                var maxX = Double.NEGATIVE_INFINITY
                var minY = Double.POSITIVE_INFINITY
                var maxY = Double.NEGATIVE_INFINITY
                for (pt in pts) {
                    if (pt == null) continue
                    minX = minOf(minX, pt.x); maxX = maxOf(maxX, pt.x)
                    minY = minOf(minY, pt.y); maxY = maxOf(maxY, pt.y)
                }
                if (!minX.isFinite() || !maxX.isFinite()) continue
                val l = (minX * back).toFloat(); val r = (maxX * back).toFloat()
                val t = (minY * back).toFloat(); val b = (maxY * back).toFloat()
                if (r - l >= 18f && b - t >= 7f) all += DetBox(l, t, r, b, rec.confidence)
            }
            Log.w(TAG, "photo[$photoIndex] detect limit=$DET_INPUT_LIMIT boxes=${recs.size} " +
                "elapsed=${elapsedMs(startNs)}ms")
        } finally {
            if (scaled !== bitmap) scaled.recycleSafe()
        }
        return all
    }

    /** 单次 det+rec 调用；不叠加 useDet=false 空转 */
    private suspend fun readCrop(
        context: Context,
        crop: Bitmap,
        channel: String,
        stage: String
    ): OcrRead? {
        val recs = runCatching {
            OcrEngineProvider.withRapidOcr(context) { engine ->
                engine.run(crop, cropParam)?.recRes.orEmpty()
            }
        }.onFailure { ex ->
            Log.w(TAG, "OCR failed ($stage/$channel ${crop.width}x${crop.height}): " +
                "${ex.javaClass.simpleName}: ${ex.message}")
        }.getOrDefault(emptyList())
        val usable = recs.filter { !it.text.isNullOrBlank() }
        if (usable.isEmpty()) return null
        val sorted = usable.sortedWith(compareBy<io.github.hzkitty.entity.RecResult> { rec ->
            rec.dtBoxes?.mapNotNull { it?.y }?.minOrNull() ?: 0.0
        })
        val text = sorted.joinToString(" ") { it.text.trim() }
        val conf = sorted.maxOf { it.confidence }
        return OcrRead(text, conf, channel, stage)
    }

    private fun safeCrop(
        bitmap: Bitmap, left: Float, top: Float, right: Float, bottom: Float, pad: Int
    ): Bitmap? {
        val x1 = max(0, (left - pad).roundToInt())
        val y1 = max(0, (top - pad).roundToInt())
        val x2 = min(bitmap.width, (right + pad).roundToInt().coerceAtLeast(x1 + 1))
        val y2 = min(bitmap.height, (bottom + pad).roundToInt().coerceAtLeast(y1 + 1))
        if (x2 - x1 < 4 || y2 - y1 < 4) return null
        return runCatching { Bitmap.createBitmap(bitmap, x1, y1, x2 - x1, y2 - y1) }.getOrNull()
    }

    /** 安全子裁切：严格把 x+width、y+height 约束在源图内，避免浮点四舍五入越界 */
    private fun subBitmap(src: Bitmap, x: Int, y: Int, width: Int, height: Int): Bitmap? {
        val x1 = x.coerceIn(0, (src.width - 1).coerceAtLeast(0))
        val y1 = y.coerceIn(0, (src.height - 1).coerceAtLeast(0))
        val w = width.coerceIn(1, (src.width - x1).coerceAtLeast(1))
        val h = height.coerceIn(1, (src.height - y1).coerceAtLeast(1))
        return runCatching { Bitmap.createBitmap(src, x1, y1, w, h) }
            .onFailure { ex ->
                Log.w(TAG, "subBitmap failed (${src.width}x${src.height} @$x1,$y1 ${w}x$h): ${ex.message}")
            }.getOrNull()
    }

    /**
     * 按变换后包围盒创建足够大的画布，避免 Bitmap.createBitmap(src, ..., m) 固定使用源尺寸画布，
     * 导致 90°/270° 宽高互换或倾斜放大后的标签被裁掉（救援 A 变体失效的根因）。
     */
    private fun transformCanvas(src: Bitmap, m: Matrix): Bitmap {
        val rect = android.graphics.RectF(0f, 0f, src.width.toFloat(), src.height.toFloat())
        m.mapRect(rect)
        val w = rect.width().roundToInt().coerceAtLeast(1)
        val h = rect.height().roundToInt().coerceAtLeast(1)
        m.postTranslate(-rect.left, -rect.top)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.concat(m)
        canvas.drawBitmap(src, 0f, 0f, null)
        return out
    }

    private fun rotate(src: Bitmap, degrees: Float): Bitmap {
        if (degrees == 0f) return src
        return transformCanvas(src, Matrix().apply { postRotate(degrees) })
    }

    private fun rotateScale(src: Bitmap, degrees: Float, scale: Float): Bitmap =
        transformCanvas(src, Matrix().apply { postRotate(degrees); postScale(scale, scale) })

    private fun upscale(src: Bitmap, scale: Float): Bitmap =
        Bitmap.createScaledBitmap(src, (src.width * scale).roundToInt().coerceAtLeast(1),
            (src.height * scale).roundToInt().coerceAtLeast(1), true)

    private fun grayContrast(src: Bitmap, contrast: Float): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val cm = ColorMatrix().apply { setSaturation(0f) }
        cm.postConcat(
            ColorMatrix(
                floatArrayOf(
                    contrast, 0f, 0f, 0f, -70f,
                    0f, contrast, 0f, 0f, -70f,
                    0f, 0f, contrast, 0f, -70f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
        Canvas(out).drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
        return out
    }

    private fun Bitmap.recycleSafe() {
        if (!isRecycled) runCatching { recycle() }
    }
}

/** full flavor 的照片找件后端提供者 */
object PhotoFindScannerProvider {
    val scanner: PhotoFindScanner = PhotoFindFullScanner
}
