package io.github.mashirojkb.pickupcode.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeMonospaceStyle
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlassInnerCard
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.tanh

private const val FOLME_VISIBILITY_THRESHOLD = 0.0015f

/**
 * 源自 Miuix（GlassMotion.kt / Folme）的参数化物理弹簧构造函数：
 * 通过阻尼比 damping 与响应周期 response（秒）推导 stiffness = (2π / response)²。
 */
internal fun folmeSpringSpec(
    damping: Float,
    response: Float,
    visibilityThreshold: Float = FOLME_VISIBILITY_THRESHOLD
): SpringSpec<Float> {
    val safeResponse = response.coerceAtLeast(0.05f)
    val omega = (2.0 * PI / safeResponse).toFloat()
    return spring(
        dampingRatio = damping.coerceIn(0.2f, 2f),
        stiffness = omega * omega,
        visibilityThreshold = visibilityThreshold
    )
}

internal data class StationElasticTransform(
    val heightFraction: Float,
    val contentScaleX: Float,
    val contentScaleY: Float,
    val contentOffsetDp: Float,
    val contentAlpha: Float,
    val cardSquishScaleX: Float,
    val cardSquishScaleY: Float
)

/**
 * 将单一连续 Folme 弹簧进度（含展开 >1.0 正向弹力过冲与收起 <0.0 负向压缩缓冲）映射为各层物理变换：
 * - 展开过冲阶段（progress > 1）：卡片高度随弹簧自然拉长，内部取件码同步微伸与体积守恒微收，杜绝底边空隙；
 * - 收起缓冲阶段（progress < 0）：高度平滑收至 0 后，整卡以顶部为锚点产生柔和的果冻压缩回弹，告别 0px 撞墙感。
 */
internal fun computeStationElasticTransform(progress: Float): StationElasticTransform {
    val clamped = progress.coerceIn(0f, 1f)
    val expandOvershoot = (progress - 1f).coerceIn(0f, 0.25f)
    val collapseSquish = (-progress).coerceIn(0f, 0.12f)
    return StationElasticTransform(
        heightFraction = progress.coerceAtLeast(0f),
        contentScaleX = 0.965f + 0.035f * clamped - expandOvershoot * 0.14f,
        contentScaleY = 0.92f + 0.08f * clamped + expandOvershoot * 0.72f,
        contentOffsetDp = -(1f - clamped) * 14f + expandOvershoot * 6f,
        contentAlpha = ((clamped - 0.06f) / 0.52f).coerceIn(0f, 1f),
        cardSquishScaleX = 1f + collapseSquish * 0.36f,
        cardSquishScaleY = 1f - collapseSquish * 1.05f
    )
}

private val STATION_EXPAND_SPRING = folmeSpringSpec(damping = 0.66f, response = 0.42f)
private val STATION_COLLAPSE_SPRING = folmeSpringSpec(damping = 0.72f, response = 0.34f)
private val STATION_TRIANGLE_SPRING = folmeSpringSpec(damping = 0.62f, response = 0.38f, visibilityThreshold = 0.1f)
internal val REORDER_DISPLACE_SPRING = spring<Float>(
    dampingRatio = 0.84f,
    stiffness = Spring.StiffnessMediumLow
)
internal val REORDER_SETTLE_SPRING = spring<Float>(
    dampingRatio = 0.86f,
    stiffness = Spring.StiffnessMediumLow
)

/**
 * 源自 Calvin-LL/Reorderable（ReorderableList.kt）的垂直列表区间模型：
 * 记录每张卡片在父 Column 内的真实像素区间，支持不等高卡片（含/不含商品备注）精准计算让位与落槽偏移。
 */
internal data class ReorderItemInterval(
    val start: Float,
    val size: Float
) {
    val center: Float get() = start + size * 0.5f
    val end: Float get() = start + size
}

/**
 * 计算拖拽项越界柔和橡皮筋阻尼位移：
 * 在列表首尾边界内保持 1:1 绝对跟手；越过首/尾边界时通过 tanh 平滑衰减，防止卡片拖出外层玻璃框被裁切。
 */
internal fun clampReorderDragOffset(
    rawOffset: Float,
    minOffset: Float,
    maxOffset: Float,
    overdragLimitPx: Float
): Float {
    val safeLimit = overdragLimitPx.coerceAtLeast(0f)
    return when {
        rawOffset < minOffset -> {
            if (safeLimit <= 0f) minOffset
            else minOffset - safeLimit * tanh(((minOffset - rawOffset) / (safeLimit * 2.2f)).toDouble()).toFloat()
        }
        rawOffset > maxOffset -> {
            if (safeLimit <= 0f) maxOffset
            else maxOffset + safeLimit * tanh(((rawOffset - maxOffset) / (safeLimit * 2.2f)).toDouble()).toFloat()
        }
        else -> rawOffset
    }
}

/**
 * 根据当前拖拽项的位置计算所有非拖拽项的目标让位偏移（像素），与 Calvin-LL/Reorderable 中线判定一致。
 */
internal fun computeReorderNeighborTargetOffsets(
    intervals: List<ReorderItemInterval>,
    draggingIndex: Int,
    draggingOffset: Float,
    spacingPx: Float
): List<Float> {
    if (draggingIndex !in intervals.indices) return List(intervals.size) { 0f }
    val dragged = intervals[draggingIndex]
    val currentStart = dragged.start + draggingOffset
    val currentEnd = currentStart + dragged.size
    val shiftAmount = dragged.size + spacingPx

    return List(intervals.size) { j ->
        if (j == draggingIndex) {
            draggingOffset
        } else {
            val interval = intervals[j]
            when {
                currentStart < dragged.start && interval.center in currentStart..dragged.start -> shiftAmount
                currentStart > dragged.start && interval.center in dragged.end..currentEnd -> -shiftAmount
                else -> 0f
            }
        }
    }
}

/**
 * 根据松手瞬间的位置计算目标落槽下标与精确落槽位移（适配不等高卡片）。
 */
internal fun computeReorderSettleTarget(
    intervals: List<ReorderItemInterval>,
    draggingIndex: Int,
    draggingOffset: Float
): Pair<Int, Float> {
    if (draggingIndex !in intervals.indices) return draggingIndex to 0f
    val dragged = intervals[draggingIndex]
    val currentStart = dragged.start + draggingOffset
    val currentEnd = currentStart + dragged.size

    val targetIndex = when {
        currentStart < dragged.start -> {
            intervals.indices.firstOrNull { j ->
                j != draggingIndex && intervals[j].center >= currentStart && intervals[j].center < dragged.start
            }
        }
        currentStart > dragged.start -> {
            intervals.indices.lastOrNull { j ->
                j != draggingIndex && intervals[j].center > dragged.end && intervals[j].center <= currentEnd
            }
        }
        else -> null
    } ?: return draggingIndex to 0f

    val delta = intervals[targetIndex].start - dragged.start
    val settleOffset = if (delta > 0f) {
        intervals[targetIndex].end - dragged.end
    } else {
        delta
    }
    return targetIndex to settleOffset
}

/**
 * 快递房分组卡片（支持 120Hz 平滑高度过渡）
 */
@Composable
fun StationGroupCard(
    stationNumber: Int,
    badgeNumber: Int?,
    stationDisplayName: String,
    items: List<PickupItemEntity>,
    selectedItemIds: Set<Long>,
    isShareSelectionMode: Boolean = false,
    isManualSortMode: Boolean = false,
    isExpanded: Boolean = true,
    onToggleExpand: () -> Unit = {},
    onToggleSelectItem: (PickupItemEntity) -> Unit,
    onLongPressItem: (PickupItemEntity) -> Unit,
    onClickMoreActions: (PickupItemEntity) -> Unit,
    onClickProductRemark: (PickupItemEntity) -> Unit,
    onQuickAddToStation: () -> Unit,
    onMarkStationAllPickedUp: () -> Unit = {},
    onReorderItems: (List<Long>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val accentColor = stationAccentColor(stationNumber, isDark)
    val allowManualDrag = isManualSortMode && !isShareSelectionMode && items.size > 1
    var localItems by remember(stationNumber) { mutableStateOf(items) }
    var draggingItemId by remember(stationNumber) { mutableStateOf<Long?>(null) }
    var settlingItemId by remember(stationNumber) { mutableStateOf<Long?>(null) }
    val itemIntervals = remember(stationNumber) { mutableStateMapOf<Long, ReorderItemInterval>() }
    val itemOffsets = remember(stationNumber) { mutableMapOf<Long, Animatable<Float, AnimationVector1D>>() }
    val itemSpacingPx = remember(density) { with(density) { 9.dp.toPx() } }
    val overdragLimitPx = remember(density) { with(density) { 6.dp.toPx() } }
    val latestOnReorderItems by rememberUpdatedState(onReorderItems)

    val isReorderActive = draggingItemId != null || settlingItemId != null

    fun offsetAnimFor(id: Long): Animatable<Float, AnimationVector1D> =
        itemOffsets.getOrPut(id) { Animatable(0f) }

    LaunchedEffect(items, allowManualDrag) {
        if (draggingItemId == null && settlingItemId == null) {
            localItems = items
            val validIds = items.asSequence().map { it.id }.toSet()
            itemOffsets.keys.retainAll(validIds)
            itemIntervals.keys.retainAll(validIds)
            itemOffsets.values.forEach { it.snapTo(0f) }
        } else if (!allowManualDrag) {
            draggingItemId = null
            settlingItemId = null
            localItems = items
            itemOffsets.values.forEach { it.snapTo(0f) }
        }
    }
    // 展开为倒三角（180° ▼ 尖朝下），收起时顺时针旋转 90° 至左三角（270° ◀ 尖朝左），采用 Folme 弹力弹簧与卡片同步呼应
    val triangleRotationState = animateFloatAsState(
        targetValue = if (isExpanded) 180f else 270f,
        animationSpec = STATION_TRIANGLE_SPRING,
        label = "station_expand_triangle_rotation"
    )
    // 单一连续 Folme 弹力弹簧进度（展开过冲约 +6.2%，收起落地微缓冲约 -3.8%），全程仅在 layout/graphicsLayer 阶段读取零重组
    val expandProgressState = animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = if (isExpanded) STATION_EXPAND_SPRING else STATION_COLLAPSE_SPRING,
        label = "station_elastic_expand_progress"
    )
    val showExpandedBody by remember(isExpanded) {
        derivedStateOf { isExpanded || expandProgressState.value > 0.002f }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val transform = computeStationElasticTransform(expandProgressState.value)
                transformOrigin = TransformOrigin(0.5f, 0f)
                scaleX = transform.cardSquishScaleX
                scaleY = transform.cardSquishScaleY
            }
            .liquidGlass(
                cornerRadius = AppleCorners.OuterCard,
                tintColor = accentColor
            )
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(AppleCorners.SmallElementShape)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleExpand()
                }
                .padding(horizontal = 4.dp, vertical = 4.dp)
                .heightIn(min = 28.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Column {
                    Text(
                        text = stationDisplayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (stationNumber == 0) {
                        Text(
                            text = "点击右侧竖点按钮指定快递房",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(accentColor, AppleCorners.PillShape)
                        .border(0.75.dp, Color.White.copy(alpha = 0.32f), AppleCorners.PillShape)
                        .clip(AppleCorners.PillShape)
                        .padding(horizontal = 11.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${items.size} 件",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = Color.White,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                AnimatedVisibility(
                    visible = !isShareSelectionMode,
                    enter = fadeIn(
                        animationSpec = tween(durationMillis = 150, easing = GLASS_FADE_IN_EASING)
                    ) + scaleIn(
                        initialScale = 0.84f,
                        transformOrigin = TransformOrigin(1f, 0.5f),
                        animationSpec = CAPSULE_MOTION_SPRING
                    ) + expandHorizontally(
                        expandFrom = Alignment.End,
                        clip = false,
                        animationSpec = CAPSULE_INT_SIZE_SPRING
                    ),
                    exit = fadeOut(
                        animationSpec = tween(durationMillis = 100, easing = GLASS_FADE_OUT_EASING)
                    ) + scaleOut(
                        targetScale = 0.84f,
                        transformOrigin = TransformOrigin(1f, 0.5f),
                        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                    ) + shrinkHorizontally(
                        shrinkTowards = Alignment.End,
                        clip = false,
                        animationSpec = CAPSULE_INT_SIZE_SPRING
                    )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (items.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(accentColor.copy(alpha = if (isDark) 0.18f else 0.13f), CircleShape)
                                    .border(0.75.dp, accentColor.copy(alpha = if (isDark) 0.30f else 0.22f), CircleShape)
                                    .clip(CircleShape)
                                    .appleBounceClick(pressedScale = 0.90f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onMarkStationAllPickedUp()
                                    }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DoneAll,
                                    contentDescription = "一键已取$stationDisplayName",
                                    tint = accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .background(accentColor.copy(alpha = if (isDark) 0.18f else 0.13f), CircleShape)
                                .border(0.75.dp, accentColor.copy(alpha = if (isDark) 0.30f else 0.22f), CircleShape)
                                .clip(CircleShape)
                                .appleBounceClick(pressedScale = 0.90f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onQuickAddToStation()
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "添加取件码到$stationDisplayName",
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                // 右上角展开/收起小三角：展开时倒三角（▼），收起时顺时针转至左三角（◀）
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .background(accentColor.copy(alpha = if (isDark) 0.18f else 0.13f), CircleShape)
                        .border(0.75.dp, accentColor.copy(alpha = if (isDark) 0.30f else 0.22f), CircleShape)
                        .clip(CircleShape)
                        .appleBounceClick(pressedScale = 0.90f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleExpand()
                        }
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(10.dp)
                            .graphicsLayer {
                                rotationZ = triangleRotationState.value
                            }
                    ) {
                        val cx = size.width * 0.5f
                        val cy = size.height * 0.5f
                        val radius = size.minDimension * 0.42f
                        val halfBase = radius * 0.8660254f
                        val path = Path().apply {
                            moveTo(cx, cy - radius)
                            lineTo(cx + halfBase, cy + radius * 0.5f)
                            lineTo(cx - halfBase, cy + radius * 0.5f)
                            close()
                        }
                        drawPath(path = path, color = accentColor, style = Fill)
                        drawPath(
                            path = path,
                            color = accentColor,
                            style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round)
                        )
                    }
                }
            }
        }

        // 单一 Folme 弹力弹簧驱动展开/收起：仅在折叠/展开过渡期间开启裁切，静止展开及手动拖拽排序时关闭裁切，
        // 避免拖拽抬起放大与柔和投影被内框左右裁平
        if (showExpandedBody) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val transform = computeStationElasticTransform(expandProgressState.value)
                        val placeable = measurable.measure(constraints)
                        val animatedHeight = (placeable.height * transform.heightFraction)
                            .roundToInt()
                            .coerceAtLeast(0)
                        layout(placeable.width, animatedHeight) {
                            placeable.placeRelative(0, 0)
                        }
                    }
                    .graphicsLayer {
                        val progress = expandProgressState.value
                        val transform = computeStationElasticTransform(progress)
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        scaleX = transform.contentScaleX
                        scaleY = transform.contentScaleY
                        translationY = transform.contentOffsetDp.dp.toPx()
                        alpha = transform.contentAlpha
                        clip = !isReorderActive && abs(progress - 1f) > 0.002f
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    val displayedItems = if (allowManualDrag) localItems else items
                    for (item in displayedItems) {
                        key(item.id) {
                            val itemOffsetAnim = remember(stationNumber, item.id) { offsetAnimFor(item.id) }
                            val isDragging = draggingItemId == item.id
                            val isElevated = isDragging || settlingItemId == item.id
                            val dragScale by animateFloatAsState(
                                targetValue = if (isDragging) 1.022f else 1f,
                                animationSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = 460f
                                ),
                                label = "pickup_item_drag_scale"
                            )

                            val dragHandleModifier = if (allowManualDrag) {
                                Modifier.pointerInput(item.id, allowManualDrag) {
                                    awaitEachGesture {
                                        // 第一时间消费 down，彻底阻断事件冒泡到外层 combinedClickable，
                                        // 保证按住手柄区域绝不触发长按弹出菜单或点击勾选
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        down.consume()

                                        if (draggingItemId != null || settlingItemId != null) {
                                            return@awaitEachGesture
                                        }

                                        val startItems = localItems
                                        val startIndex = startItems.indexOfFirst { it.id == item.id }
                                        if (startIndex == -1) return@awaitEachGesture

                                        val intervals = startItems.mapIndexed { idx, entry ->
                                            itemIntervals[entry.id] ?: ReorderItemInterval(
                                                start = idx * (68.dp.toPx() + itemSpacingPx),
                                                size = 68.dp.toPx()
                                            )
                                        }
                                        val draggedInterval = intervals[startIndex]
                                        val firstStart = intervals.first().start
                                        val lastEnd = intervals.last().end
                                        val minOffset = firstStart - draggedInterval.start
                                        val maxOffset = lastEnd - draggedInterval.end

                                        draggingItemId = item.id
                                        settlingItemId = item.id
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                        val velocityTracker = VelocityTracker()
                                        velocityTracker.addPointerInputChange(down)
                                        var rawAccumulatedOffset = 0f
                                        var currentClampedOffset = 0f
                                        val lastDisplaced = MutableList(startItems.size) { 0f }

                                        val pointerId = down.id
                                        try {
                                            while (true) {
                                                val event = awaitPointerEvent()
                                                val change = event.changes.firstOrNull { it.id == pointerId }
                                                    ?: event.changes.firstOrNull()
                                                    ?: break
                                                if (!change.pressed) {
                                                    change.consume()
                                                    break
                                                }
                                                val deltaY = change.positionChange().y
                                                change.consume()
                                                if (deltaY != 0f) {
                                                    velocityTracker.addPointerInputChange(change)
                                                    rawAccumulatedOffset += deltaY
                                                    currentClampedOffset = clampReorderDragOffset(
                                                        rawOffset = rawAccumulatedOffset,
                                                        minOffset = minOffset,
                                                        maxOffset = maxOffset,
                                                        overdragLimitPx = overdragLimitPx
                                                    )
                                                    coroutineScope.launch {
                                                        itemOffsetAnim.snapTo(currentClampedOffset)
                                                    }

                                                    val neighborTargets = computeReorderNeighborTargetOffsets(
                                                        intervals = intervals,
                                                        draggingIndex = startIndex,
                                                        draggingOffset = currentClampedOffset,
                                                        spacingPx = itemSpacingPx
                                                    )
                                                    var moved = false
                                                    for (j in startItems.indices) {
                                                        if (j == startIndex) continue
                                                        val targetOffset = neighborTargets[j]
                                                        if (lastDisplaced[j] != targetOffset) {
                                                            lastDisplaced[j] = targetOffset
                                                            val neighborAnim = offsetAnimFor(startItems[j].id)
                                                            coroutineScope.launch {
                                                                neighborAnim.animateTo(
                                                                    targetValue = targetOffset,
                                                                    animationSpec = REORDER_DISPLACE_SPRING
                                                                )
                                                            }
                                                            moved = true
                                                        }
                                                    }
                                                    if (moved) {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    }
                                                }
                                            }
                                        } finally {
                                            val releaseVelocityY = velocityTracker.calculateVelocity().y
                                            val (targetIndex, settleOffset) = computeReorderSettleTarget(
                                                intervals = intervals,
                                                draggingIndex = startIndex,
                                                draggingOffset = currentClampedOffset
                                            )
                                            draggingItemId = null
                                            coroutineScope.launch {
                                                itemOffsetAnim.animateTo(
                                                    targetValue = settleOffset,
                                                    animationSpec = REORDER_SETTLE_SPRING,
                                                    initialVelocity = releaseVelocityY
                                                )
                                                if (targetIndex != startIndex &&
                                                    startIndex in localItems.indices &&
                                                    targetIndex in localItems.indices
                                                ) {
                                                    val reordered = localItems.toMutableList()
                                                    val movedItem = reordered.removeAt(startIndex)
                                                    reordered.add(targetIndex, movedItem)
                                                    // 先同步归零所有位移并提交新列表顺序，实现 0px 零闪烁无缝落槽
                                                    for (entry in startItems) {
                                                        offsetAnimFor(entry.id).snapTo(0f)
                                                    }
                                                    localItems = reordered
                                                    settlingItemId = null
                                                    latestOnReorderItems(reordered.map { it.id })
                                                } else {
                                                    for (entry in startItems) {
                                                        offsetAnimFor(entry.id).snapTo(0f)
                                                    }
                                                    settlingItemId = null
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            }

                            PickupItemCard(
                                item = item,
                                isSelected = item.id in selectedItemIds,
                                isShareSelectionMode = isShareSelectionMode,
                                showDragHandle = allowManualDrag,
                                isDragging = isDragging,
                                dragHandleModifier = dragHandleModifier,
                                accentColor = accentColor,
                                onToggleSelect = { onToggleSelectItem(item) },
                                onLongPress = { onLongPressItem(item) },
                                onClickMoreActions = { onClickMoreActions(item) },
                                onClickProductRemark = { onClickProductRemark(item) },
                                modifier = Modifier
                                    .zIndex(if (isElevated) 2f else 0f)
                                    .onGloballyPositioned { coords ->
                                        if (!isReorderActive && coords.size.height > 0) {
                                            itemIntervals[item.id] = ReorderItemInterval(
                                                start = coords.positionInParent().y,
                                                size = coords.size.height.toFloat()
                                            )
                                        }
                                    }
                                    .graphicsLayer {
                                        translationY = itemOffsetAnim.value
                                        scaleX = dragScale
                                        scaleY = dragScale
                                    }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 液态玻璃取件码卡片（支持多选勾选、长按快捷操作、点击备注与右侧竖点菜单）
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PickupItemCard(
    item: PickupItemEntity,
    isSelected: Boolean,
    isShareSelectionMode: Boolean = false,
    showDragHandle: Boolean = false,
    isDragging: Boolean = false,
    dragHandleModifier: Modifier = Modifier,
    accentColor: Color,
    onToggleSelect: () -> Unit,
    onLongPress: () -> Unit,
    onClickMoreActions: () -> Unit,
    onClickProductRemark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current

    val checkGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val activeCheckColor = if (isShareSelectionMode) MaterialTheme.colorScheme.primary else checkGreen

    val checkScale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "check_circle_scale"
    )

    val codeFontSize = when {
        item.code.length >= 14 -> 18.sp
        item.code.length >= 11 -> 20.sp
        else -> 22.sp
    }

    val dragBorderColor by animateColorAsState(
        targetValue = if (isDragging) accentColor.copy(alpha = if (isDark) 0.50f else 0.36f) else Color.Transparent,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "pickup_item_drag_border"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassInnerCard(
                cornerRadius = AppleCorners.InnerCard,
                accentTint = if (isSelected) activeCheckColor else accentColor
            )
            .border(
                width = 1.2.dp,
                color = dragBorderColor,
                shape = AppleCorners.InnerCardShape
            )
            .combinedClickable(
                onClick = {
                    haptic.performHapticFeedback(
                        if (isShareSelectionMode) HapticFeedbackType.TextHandleMove
                        else HapticFeedbackType.LongPress
                    )
                    onToggleSelect()
                },
                onLongClick = {
                    if (isShareSelectionMode) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleSelect()
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPress()
                    }
                }
            )
            .padding(
                start = if (showDragHandle) 8.dp else 16.dp,
                end = 8.dp,
                top = 12.dp,
                bottom = 12.dp
            )
    ) {
        // 最左侧手动排序拖动手柄（独立消费按下事件，绝不触发勾选、长按菜单或左右滑页）
        if (showDragHandle) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = dragHandleModifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (isDragging) accentColor.copy(alpha = 0.14f) else Color.Transparent
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = "按住拖动排序",
                    tint = if (isDragging) accentColor else accentColor.copy(alpha = 0.85f),
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }

        // 左侧多选圆形勾选框
        val checkFillColor by animateColorAsState(
            targetValue = if (isSelected) activeCheckColor else Color.Transparent,
            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
            label = "check_circle_fill"
        )
        val checkBorderColor by animateColorAsState(
            targetValue = if (isSelected) activeCheckColor else accentColor.copy(alpha = 0.65f),
            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
            label = "check_circle_border"
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .scale(checkScale)
                .size(28.dp)
                .background(color = checkFillColor, shape = CircleShape)
                .border(
                    width = 2.dp,
                    color = checkBorderColor,
                    shape = CircleShape
                )
                .clip(CircleShape)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onToggleSelect()
                }
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = isSelected,
                enter = scaleIn(
                    initialScale = 0.55f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ) + fadeIn(animationSpec = tween(durationMillis = 120)),
                exit = scaleOut(
                    targetScale = 0.55f,
                    animationSpec = tween(durationMillis = 90)
                ) + fadeOut(animationSpec = tween(durationMillis = 90))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "已勾选",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        // 中部：取件码与商品备注
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = item.code,
                style = PickupCodeMonospaceStyle.copy(fontSize = codeFontSize),
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(AppleCorners.MicroElementShape)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClickProductRemark()
                    }
                    .padding(vertical = 2.dp, horizontal = 2.dp)
            ) {
                val hasRemark = item.productName.isNotBlank()
                Text(
                    text = if (hasRemark) item.productName else "点击备注商品",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (hasRemark) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.sp
                    ),
                    color = if (hasRemark) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        accentColor
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = "备注商品",
                    tint = accentColor,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        // 右侧三个竖点按钮（⋮）
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClickMoreActions()
                }
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "更多操作",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
