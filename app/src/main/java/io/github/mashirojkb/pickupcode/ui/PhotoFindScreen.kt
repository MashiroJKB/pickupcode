package io.github.mashirojkb.pickupcode.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.isSystemInDarkTheme
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.photo.PhotoFindHit
import io.github.mashirojkb.pickupcode.data.photo.PhotoFindReport
import io.github.mashirojkb.pickupcode.data.photo.PhotoFindTextUtil
import io.github.mashirojkb.pickupcode.ocr.PhotoFindScannerProvider
import io.github.mashirojkb.pickupcode.ui.components.AppleAnimatedCheckCircle
import io.github.mashirojkb.pickupcode.ui.components.RollingCounterText
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenButtonDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.min

/**
 * 待取码勾选面板：拍照页与找件结果页共用，只有勾选的码会进入 OCR 目标集合。
 * 默认全选；用户可取消不需要的码以收敛救援阶段算力，勾选变化会立即触发重扫。
 */
@Composable
internal fun PendingCodeSelector(
    pendingItems: List<PickupItemEntity>,
    selectedIds: Set<Long>,
    onToggle: (Long) -> Unit,
    onToggleAll: (Boolean) -> Unit,
    darkOverlay: Boolean = false,
    modifier: Modifier = Modifier
) {
    val activePending = remember(pendingItems) { pendingItems.filterNot { it.isPickedUp } }
    var expanded by remember { mutableStateOf(true) }
    val fg = if (darkOverlay) Color.White else MaterialTheme.colorScheme.onSurface
    val muted = if (darkOverlay) Color.White.copy(alpha = 0.72f) else MaterialTheme.colorScheme.onSurfaceVariant
    val selectedBg = if (darkOverlay) Color(0xFF3D8BFD).copy(alpha = 0.36f)
    else MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
    val unselectedBg = if (darkOverlay) Color.Black.copy(alpha = 0.42f)
    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val accent = if (darkOverlay) Color(0xFF8DB9FF) else MaterialTheme.colorScheme.primary

    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "待取码 · 已选 ${selectedIds.size}/${activePending.size}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { onToggleAll(selectedIds.size != activePending.size) }) {
                Text(
                    text = if (selectedIds.size == activePending.size && activePending.isNotEmpty()) "全不选" else "全选",
                    color = accent,
                    style = MaterialTheme.typography.labelSmall
                )
            }
            TextButton(onClick = { expanded = !expanded }) {
                Text(
                    text = if (expanded) "收起" else "展开",
                    color = muted,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
        if (expanded && activePending.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 132.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activePending.forEach { item ->
                        val selected = item.id in selectedIds
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) selectedBg else unselectedBg)
                                .border(
                                    1.dp,
                                    if (selected) accent.copy(alpha = 0.7f) else muted.copy(alpha = 0.35f),
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable { onToggle(item.id) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) accent else Color.Transparent)
                                    .border(
                                        1.5.dp,
                                        if (selected) accent else muted.copy(alpha = 0.7f),
                                        CircleShape
                                    )
                            ) {
                                if (selected) {
                                    Text("✓", color = if (darkOverlay) Color.Black else Color.White, fontSize = 10.sp)
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = item.code,
                                color = fg,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
        if (activePending.isEmpty()) {
            Text(
                text = "当前没有待取快递",
                color = muted,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

/**
 * 拍照找件结果页：
 * - 顶部展示待取码勾选面板，仅对勾选的码执行字面匹配；勾选变化立即重扫；
 * - 对临时拍摄的最多 8 张照片做全静默离线字面匹配；
 * - 结果页可手动勾选命中的取件码并「确认已取」，交互与首页圆圈勾选 + 底部绿色确认胶囊完全一致；
 * - 零弹窗、零联网，只认 OCR 字面读出的码。
 */
@Composable
fun PhotoFindScreen(
    capturedUris: List<Uri>,
    pendingItems: List<PickupItemEntity>,
    initialSelectedIds: Set<Long> = emptySet(),
    initialHits: List<PhotoFindHit> = emptyList(),
    initialElapsedMillis: Long = 0L,
    onClose: () -> Unit,
    onConfirmPickedUp: (List<Long>) -> Unit,
    onFeedbackMessage: (String) -> Unit
) {
    BackHandler(onBack = onClose)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val scanner = remember { PhotoFindScannerProvider.scanner }

    var report by remember { mutableStateOf<PhotoFindReport?>(null) }
    var progress by remember { mutableStateOf<String?>(null) }
    var scanJob by remember { mutableStateOf<Job?>(null) }
    var selectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    // scan() 运行在 Dispatchers.Default，进度与增量结果必须切回主线程写 Compose 状态
    val mainHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }

    val activePending = remember(pendingItems) { pendingItems.filterNot { it.isPickedUp } }
    var selectedTargetIds by remember(initialSelectedIds) {
        mutableStateOf(initialSelectedIds)
    }
    // 未显式传入勾选集时，待取列表就绪后再默认全选，避免首帧空列表把勾选集锁成空
    LaunchedEffect(initialSelectedIds, activePending) {
        if (initialSelectedIds.isEmpty() && activePending.isNotEmpty()) {
            selectedTargetIds = activePending.map { it.id }.toSet()
        }
    }
    val targets = remember(activePending, selectedTargetIds) {
        PhotoFindTextUtil.normalizeTargets(
            activePending.filter { it.id in selectedTargetIds }.map { it.id to it.code }
        )
    }
    val pendingIdSet = remember(activePending) { activePending.map { it.id }.toSet() }
    val activeSelectedIds = remember(selectedIds, pendingIdSet) {
        selectedIds intersect pendingIdSet
    }

    fun startScan() {
        // 勾选变化触发重扫时先取消旧任务；旧任务不得走「用户取消」分支清理照片
        val previous = scanJob
        scanJob = null
        previous?.cancel()
        if (capturedUris.isEmpty() || targets.isEmpty()) {
            report = null
            return
        }
        // 复用拍照阶段「拍一张即扫一张」已命中的目标；未命中目标按完整批次重扫全部照片，
        // 保证与直接进入「开始找件」具备完全一致的识别能力，同时已命中目标不再消耗算力
        val targetTails = targets.map { it.tail.uppercase() }.toSet()
        val baseHits = initialHits.filter { it.target.tail.uppercase() in targetTails }
        val hitTails = baseHits.map { it.target.tail.uppercase() }.toSet()
        val remainingTargets = targets.filterNot { it.tail.uppercase() in hitTails }

        fun mergeReport(incoming: List<PhotoFindHit>, elapsed: Long): PhotoFindReport {
            val allHits = (baseHits + incoming)
                .groupBy { it.target.tail.uppercase() }
                .mapNotNull { group -> group.value.maxByOrNull { it.confidence } }
            val allTails = allHits.map { it.target.tail.uppercase() }.toSet()
            return PhotoFindReport(allHits, targets.filterNot { it.tail.uppercase() in allTails }, elapsed)
        }

        if (remainingTargets.isEmpty()) {
            val ready = mergeReport(emptyList(), initialElapsedMillis)
            report = ready
            if (initialElapsedMillis > 0L) {
                onFeedbackMessage("拍照阶段已命中全部勾选码，无需重复识别")
            }
            return
        }
        if (baseHits.isNotEmpty()) {
            onFeedbackMessage("已复用拍照阶段命中 ${baseHits.size} 件，继续补扫剩余 ${remainingTargets.size} 件")
        }
        scanJob = scope.launch {
            val self = coroutineContext[Job]
            progress = "准备离线识别…"
            try {
                val result = scanner.scan(
                    context, capturedUris, remainingTargets,
                    onProgress = { text -> mainHandler.post { progress = text } },
                    onIncremental = { inc ->
                        val merged = mergeReport(inc.hits, initialElapsedMillis + inc.elapsedMillis)
                        mainHandler.post { report = merged }
                    }
                )
                val merged = mergeReport(result.hits, initialElapsedMillis + result.elapsedMillis)
                mainHandler.post {
                    report = merged
                    selectedIds = emptySet()
                    onFeedbackMessage("照片找件完成：命中 ${merged.hits.size} 件，未命中 ${merged.missing.size} 件")
                }
            } catch (_: CancellationException) {
                if (scanJob === self) {
                    onFeedbackMessage("已取消照片找件")
                    onClose()
                }
            } catch (ex: Exception) {
                android.util.Log.e("PhotoFind", "照片找件异常", ex)
                mainHandler.post { onFeedbackMessage("照片找件失败：${ex.javaClass.simpleName}") }
            } finally {
                mainHandler.post {
                    progress = null
                    if (scanJob === self) scanJob = null
                }
            }
        }
    }

    LaunchedEffect(capturedUris, targets) {
        startScan()
    }

    val confirmGreen = if (isDark) AppleGreenButtonDark else AppleGreenLight
    val checkActiveColor = MaterialTheme.colorScheme.primary

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                ) {
                    IconButton(onClick = onClose) {
                        Icon(AppIcons.KeyboardArrowLeft, contentDescription = "返回")
                    }
                    Text(
                        text = "拍照找件",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${minOf(capturedUris.size, 8)} 张",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider()
            }

            if (!scanner.isSupported) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "精简版不包含离线 OCR 模型，请使用完整版进行拍照找件",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(24.dp)
                    )
                }
                return@Surface
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(top = 56.dp, bottom = if (activeSelectedIds.isNotEmpty()) 96.dp else 24.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    PendingCodeSelector(
                        pendingItems = activePending,
                        selectedIds = selectedTargetIds,
                        onToggle = { id ->
                            selectedTargetIds = if (id in selectedTargetIds) {
                                selectedTargetIds - id
                            } else {
                                selectedTargetIds + id
                            }
                        },
                        onToggleAll = { selectAll ->
                            selectedTargetIds = if (selectAll) pendingIdSet else emptySet()
                        }
                    )
                }

                if (targets.isEmpty() && activePending.isNotEmpty()) {
                    item {
                        Text(
                            text = "请至少勾选 1 个待取码后再找件",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                if (progress != null) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                progress.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { scanJob?.cancel() }) {
                                Text("取消")
                            }
                        }
                    }
                }

                val currentReport = report
                if (currentReport != null) {
                    item {
                        Text(
                            text = "找件结果（命中 ${currentReport.hits.size} / 已勾选 ${targets.size}，耗时 ${currentReport.elapsedMillis / 1000}s）",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "仅匹配上方勾选的待取码 · 命中后可一键设为已取 · 全静默字面匹配，不切数字、不补横杠、不纠错",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(currentReport.hits, key = { it.target.itemId }) { hit ->
                        val isPending = hit.target.itemId in pendingIdSet
                        PhotoFindHitCard(
                            context = context,
                            photoUri = capturedUris.getOrNull(hit.photoIndex),
                            hit = hit,
                            isSelected = hit.target.itemId in activeSelectedIds,
                            isPending = isPending,
                            activeColor = checkActiveColor,
                            onToggleSelect = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                selectedIds = if (hit.target.itemId in activeSelectedIds) {
                                    selectedIds - hit.target.itemId
                                } else {
                                    selectedIds + hit.target.itemId
                                }
                            }
                        )
                    }
                    item {
                        if (currentReport.missing.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "未命中 ${currentReport.missing.size} 件：" +
                                    currentReport.missing.joinToString("、") { it.code },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButtonCompat(onClick = { startScan() }, enabled = scanJob == null) {
                            Text("重新扫描")
                        }
                    }
                }
            }

            // 与首页批量「确认已取」一致的底部绿色操作胶囊
            if (activeSelectedIds.isNotEmpty()) {
                Box(
                    contentAlignment = Alignment.BottomCenter,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(52.dp)
                            .clip(AppleCornersPillShape)
                            .background(
                                brush = Brush.verticalGradient(
                                    listOf(confirmGreen, confirmGreen.copy(alpha = 0.88f))
                                )
                            )
                            .appleBounceClick(pressedScale = 0.95f) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val ids = activeSelectedIds.toList()
                                onConfirmPickedUp(ids)
                                selectedIds = emptySet()
                            }
                            .padding(horizontal = 26.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.CheckCircle,
                            contentDescription = "确认已取",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        RollingCounterText(
                            count = activeSelectedIds.size,
                            prefix = "确认已取 (",
                            suffix = ")",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            ),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

private val AppleCornersPillShape = RoundedCornerShape(50)

@Composable
private fun OutlinedButtonCompat(
    onClick: () -> Unit,
    enabled: Boolean,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit
) {
    androidx.compose.material3.OutlinedButton(onClick = onClick, enabled = enabled, content = content)
}

@Composable
private fun PhotoFindHitCard(
    context: Context,
    photoUri: Uri?,
    hit: PhotoFindHit,
    isSelected: Boolean,
    isPending: Boolean,
    activeColor: Color,
    onToggleSelect: () -> Unit
) {
    val annotated = remember(photoUri, hit) {
        photoUri?.let { annotatePhoto(context, it, hit) }
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppleAnimatedCheckCircle(
                    isSelected = isSelected,
                    activeColor = activeColor,
                    unselectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f),
                    contentDescriptionText = "${if (isSelected) "取消勾选" else "勾选"}已取 ${hit.target.code}",
                    onToggle = onToggleSelect,
                    size = 26.dp,
                    enabled = isPending
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = hit.target.code + if (hit.target.productName.isNotBlank()) " · ${hit.target.productName}" else "",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (!isPending) "已取" else "第 ${hit.photoIndex + 1} 张",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (!isPending) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF3C6B4F)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "OCR 原文「${hit.ocrText}」· 置信 ${"%.2f".format(hit.confidence)} · ${hit.stage}/${hit.channel}" +
                    if (hit.prefixConflict) " · 货架前缀不一致，请核对" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (annotated != null) {
                Spacer(Modifier.height(8.dp))
                androidx.compose.foundation.Image(
                    bitmap = annotated.asImageBitmap(),
                    contentDescription = "命中位置标注",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                )
            }
        }
    }
}

private fun annotatePhoto(context: Context, uri: Uri, hit: PhotoFindHit): Bitmap? = runCatching {
    val src = ImageDecoder.createSource(context.contentResolver, uri)
    var origW = 1
    var origH = 1
    val decoded = ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
        origW = info.size.width
        origH = info.size.height
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.isMutableRequired = true
        val scale = minOf(1f, 720f / maxOf(origW, origH).toFloat())
        val tw = maxOf(1, (origW * scale).roundToIntCompat())
        val th = maxOf(1, (origH * scale).roundToIntCompat())
        decoder.setTargetSize(tw, th)
    }
    val scale = decoded.width.toFloat() / origW.toFloat()
    val paint = Paint().apply {
        color = android.graphics.Color.GREEN
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    Canvas(decoded).drawRect(
        hit.box[0] * scale, hit.box[1] * scale,
        hit.box[2] * scale, hit.box[3] * scale, paint
    )
    decoded
}.getOrNull()

private fun Float.roundToIntCompat(): Int = kotlin.math.round(this).toInt()
