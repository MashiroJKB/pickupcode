package io.github.mashirojkb.pickupcode.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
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
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenButtonDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeMonospaceStyle
import io.github.mashirojkb.pickupcode.ui.theme.accessibleOnAccentColor
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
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

internal val STATION_EXPAND_SPRING = folmeSpringSpec(damping = 0.66f, response = 0.42f)
internal val STATION_COLLAPSE_SPRING = folmeSpringSpec(damping = 0.72f, response = 0.34f)
internal val STATION_TRIANGLE_SPRING = folmeSpringSpec(damping = 0.62f, response = 0.38f, visibilityThreshold = 0.1f)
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
    isExpanded: Boolean = true,
    collapseEnabled: Boolean = true,
    showMarkAllAction: Boolean = true,
    onToggleExpand: () -> Unit = {},
    onToggleSelectItem: (PickupItemEntity) -> Unit,
    onLongPressItem: (PickupItemEntity) -> Unit,
    onClickMoreActions: (PickupItemEntity) -> Unit,
    onClickProductRemark: (PickupItemEntity) -> Unit,
    onQuickAddToStation: () -> Unit,
    onMarkStationAllPickedUp: () -> Unit = {},
    externalExpandProgressState: State<Float>? = null,
    externalTriangleRotationState: State<Float>? = null,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val accentColor = stationAccentColor(stationNumber, isDark)
    // 优先使用 HomeScreen 顶层托管的按快递房隔离 Animatable 状态，彻底免疫 LazyColumn 离屏回收与槽位复用导致的动画丢失
    val triangleRotationState = externalTriangleRotationState ?: animateFloatAsState(
        targetValue = if (isExpanded) 180f else 270f,
        animationSpec = STATION_TRIANGLE_SPRING,
        label = "station_expand_triangle_rotation"
    )
    // 单一连续 Folme 弹力弹簧进度（展开过冲约 +6.2%，收起落地微缓冲约 -3.8%），全程仅在 layout/graphicsLayer 阶段读取零重组
    val expandProgressState = externalExpandProgressState ?: animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = if (isExpanded) STATION_EXPAND_SPRING else STATION_COLLAPSE_SPRING,
        label = "station_elastic_expand_progress"
    )
    val latestIsExpanded by rememberUpdatedState(isExpanded)
    val showExpandedBody by remember(expandProgressState) {
        derivedStateOf { latestIsExpanded || expandProgressState.value > 0.002f }
    }

    val headerIconBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFF1C1C1E).copy(alpha = 0.055f)
    val headerIconTint = MaterialTheme.colorScheme.onSurfaceVariant
    val countPillBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val countPillFg = if (isDark) Color(0xFFD1D1D6) else Color(0xFF48484A)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val transform = computeStationElasticTransform(expandProgressState.value)
                transformOrigin = TransformOrigin(0.5f, 0f)
                scaleX = transform.cardSquishScaleX
                scaleY = transform.cardSquishScaleY
            }
            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (collapseEnabled) {
                        Modifier
                            .semantics {
                                stateDescription = if (isExpanded) "已展开" else "已收起"
                            }
                            .clickable(
                                onClickLabel = if (isExpanded) "收起$stationDisplayName" else "展开$stationDisplayName"
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleExpand()
                            }
                    } else {
                        Modifier
                    }
                )
                .padding(
                    start = 14.dp,
                    end = 12.dp,
                    top = 13.dp,
                    bottom = if (showExpandedBody) 6.dp else 13.dp
                )
                .heightIn(min = 32.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // 快递房识别色标：克制聚焦于单处纵向胶囊，不污染整卡底色
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .background(accentColor, AppleCorners.PillShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = stationDisplayName,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (stationNumber == 0) {
                        Text(
                            text = "点击竖点指定快递房",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(countPillBg, AppleCorners.PillShape)
                        .clip(AppleCorners.PillShape)
                        .padding(horizontal = 7.dp, vertical = 3.5.dp)
                ) {
                    Text(
                        text = "${items.size} 件",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = countPillFg,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                // 2 阶段严格裁切水平过渡：退场先 80ms 淡出再折叠空间、进场先腾出空间再延迟 70ms 淡入，杜绝与件数徽章或三角按钮重叠裁切
                AnimatedVisibility(
                    visible = !isShareSelectionMode,
                    enter = expandHorizontally(
                        expandFrom = Alignment.End,
                        clip = true,
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                    ) + fadeIn(
                        animationSpec = tween(durationMillis = 150, delayMillis = 70, easing = LinearOutSlowInEasing)
                    ),
                    exit = fadeOut(
                        animationSpec = tween(durationMillis = 80, easing = FastOutLinearInEasing)
                    ) + shrinkHorizontally(
                        shrinkTowards = Alignment.End,
                        clip = true,
                        animationSpec = tween(durationMillis = 200, delayMillis = 40, easing = FastOutSlowInEasing)
                    )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showMarkAllAction && items.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(5.dp))
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(26.dp)
                                    .background(headerIconBg, AppleCorners.PillShape)
                                    .clip(AppleCorners.PillShape)
                                    .appleBounceClick(pressedScale = 0.92f, role = Role.Button) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onMarkStationAllPickedUp()
                                    }
                                    .padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = "一键已取",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 11.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.90f else 0.82f),
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(5.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .background(headerIconBg, CircleShape)
                                .clip(CircleShape)
                                .appleBounceClick(pressedScale = 0.90f, role = Role.Button) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onQuickAddToStation()
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "添加取件码到$stationDisplayName",
                                tint = headerIconTint,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                if (collapseEnabled) {
                    Spacer(modifier = Modifier.width(5.dp))

                    // 右上角展开/收起小三角：展开时倒三角（▼），收起时顺时针转至左三角（◀）
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .background(headerIconBg, CircleShape)
                            .clip(CircleShape)
                            .semantics {
                                role = Role.Button
                                contentDescription = if (isExpanded) "收起$stationDisplayName" else "展开$stationDisplayName"
                            }
                            .appleBounceClick(pressedScale = 0.90f, role = Role.Button) {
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
                            drawPath(path = path, color = headerIconTint, style = Fill)
                            drawPath(
                                path = path,
                                color = headerIconTint,
                                style = Stroke(width = 1.4.dp.toPx(), join = StrokeJoin.Round)
                            )
                        }
                    }
                }
            }
        }

        // 单一 Folme 弹力弹簧驱动展开/收起：仅在折叠/展开过渡期间开启裁切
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
                        clip = abs(progress - 1f) > 0.002f
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                ) {
                    items.forEach { item ->
                        key(item.id) {
                            PickupItemCard(
                                item = item,
                                isSelected = item.id in selectedItemIds,
                                isShareSelectionMode = isShareSelectionMode,
                                accentColor = accentColor,
                                onToggleSelect = { onToggleSelectItem(item) },
                                onLongPress = { onLongPressItem(item) },
                                onClickMoreActions = { onClickMoreActions(item) },
                                onClickProductRemark = { onClickProductRemark(item) }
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
    accentColor: Color,
    onToggleSelect: () -> Unit,
    onLongPress: () -> Unit,
    onClickMoreActions: () -> Unit,
    onClickProductRemark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current

    val checkGreen = if (isDark) AppleGreenButtonDark else AppleGreenLight
    val activeCheckColor = if (isShareSelectionMode) MaterialTheme.colorScheme.primary else checkGreen

    val checkScale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "check_circle_scale"
    )

    val rowSelectionBg by animateColorAsState(
        targetValue = if (isSelected) {
            activeCheckColor.copy(alpha = if (isDark) 0.14f else 0.07f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "pickup_row_selection_bg"
    )

    val codeFontSize = when {
        item.code.length >= 14 -> 19.sp
        item.code.length >= 11 -> 21.sp
        else -> 23.sp
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(rowSelectionBg)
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
                start = 16.dp,
                end = 6.dp,
                top = 10.dp,
                bottom = 10.dp
            )
    ) {

        // 左侧 Apple Reminders 风格圆形勾选框
        val checkFillColor by animateColorAsState(
            targetValue = if (isSelected) activeCheckColor else Color.Transparent,
            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
            label = "check_circle_fill"
        )
        val checkBorderColor by animateColorAsState(
            targetValue = if (isSelected) activeCheckColor else accentColor.copy(alpha = if (isDark) 0.85f else 0.78f),
            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
            label = "check_circle_border"
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .scale(checkScale)
                .size(26.dp)
                .background(color = checkFillColor, shape = CircleShape)
                .border(
                    width = 2.dp,
                    color = checkBorderColor,
                    shape = CircleShape
                )
                .clip(CircleShape)
                .semantics {
                    role = Role.Checkbox
                    stateDescription = if (isSelected) "已勾选" else "未勾选"
                    contentDescription = "${if (isSelected) "取消勾选" else "勾选"}取件码 ${item.code}"
                }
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
                    contentDescription = null,
                    tint = accessibleOnAccentColor(activeCheckColor),
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        // 中部：高对比特粗取件码与克制商品备注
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

            Spacer(modifier = Modifier.height(3.dp))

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
                    text = if (hasRemark) item.productName else "添加商品备注",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = if (hasRemark) FontWeight.Medium else FontWeight.Normal,
                        fontSize = 13.sp
                    ),
                    color = if (hasRemark) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Rounded.EditNote,
                    contentDescription = "备注商品",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        // 右侧三个竖点按钮（⋮），采用 Apple HIG 44×44dp 标准触控热区
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClickMoreActions()
                }
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "更多操作",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
