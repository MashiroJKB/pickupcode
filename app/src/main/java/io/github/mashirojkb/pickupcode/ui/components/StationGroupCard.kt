package io.github.mashirojkb.pickupcode.ui.components

import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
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
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import me.saket.swipe.SwipeAction
import me.saket.swipe.SwipeableActionsBox
import me.saket.swipe.rememberSwipeableActionsState
import kotlin.math.abs
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenButtonDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenTextLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.ui.theme.LocalElderMode
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeMonospaceStyle
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.ui.theme.rememberReducedMotionEnabled
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import io.github.mashirojkb.pickupcode.util.OverdueAlertHelper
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
internal val ROW_PRESS_SPRING = folmeSpringSpec(damping = 0.76f, response = 0.26f)

/**
 * 快递房分组卡片（支持 120Hz 平滑高度过渡）
 */
@Composable
fun StationGroupCard(
    stationNumber: Int,
    badgeNumber: Int?,
    stationDisplayName: String,
    items: List<PickupItemEntity>,
    subLocationsByItemId: Map<Long, String> = emptyMap(),
    selectedItemIds: Set<Long>,
    isShareSelectionMode: Boolean = false,
    isExpanded: Boolean = true,
    collapseEnabled: Boolean = true,
    showMarkAllAction: Boolean = true,
    swipeToMarkPickedUpEnabled: Boolean = true,
    isParentListScrolling: Boolean = false,
    overdueAlertEnabled: Boolean = true,
    overdueAlertDays: Int = 3,
    onToggleExpand: () -> Unit = {},
    onToggleSelectItem: (PickupItemEntity) -> Unit,
    onLongPressItem: (PickupItemEntity) -> Unit,
    onClickMoreActions: (PickupItemEntity) -> Unit,
    onClickProductRemark: (PickupItemEntity) -> Unit,
    onQuickMarkSinglePickedUp: (PickupItemEntity) -> Unit = {},
    onQuickAddToStation: () -> Unit,
    onMarkStationAllPickedUp: () -> Unit = {},
    onMoveUnclassifiedItem: (PickupItemEntity) -> Unit = {},
    externalExpandProgressState: State<Float>? = null,
    externalTriangleRotationState: State<Float>? = null,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val elder = LocalElderMode.current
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

    val headerControlSize = if (elder.enabled) 32.dp else 28.dp
    val headerIconBg = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF1C1C1E).copy(alpha = 0.068f)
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
                    end = 14.dp,
                    top = 13.dp,
                    bottom = lerp(13.dp, 4.dp, expandProgressState.value.coerceIn(0f, 1f))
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
                Text(
                    text = stationDisplayName,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = elder.stationTitleSp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(headerControlSize)
                        .background(countPillBg, AppleCorners.PillShape)
                        .clip(AppleCorners.PillShape)
                        .padding(horizontal = 9.dp)
                ) {
                    val itemSuffix = if (
                        io.github.mashirojkb.pickupcode.util.LocalAppLanguage.current ==
                            io.github.mashirojkb.pickupcode.util.AppLanguage.EN &&
                        items.size == 1
                    ) " item" else " 件"
                    RollingCounterText(
                        count = items.size,
                        suffix = itemSuffix,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = countPillFg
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
                        AnimatedVisibility(
                            visible = showMarkAllAction && items.isNotEmpty(),
                            enter = expandHorizontally(
                                expandFrom = Alignment.End,
                                clip = true,
                                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                            ) + fadeIn(
                                animationSpec = tween(durationMillis = 140, delayMillis = 50, easing = LinearOutSlowInEasing)
                            ),
                            exit = fadeOut(
                                animationSpec = tween(durationMillis = 80, easing = FastOutLinearInEasing)
                            ) + shrinkHorizontally(
                                shrinkTowards = Alignment.End,
                                clip = true,
                                animationSpec = tween(durationMillis = 180, delayMillis = 30, easing = FastOutSlowInEasing)
                            )
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .height(headerControlSize)
                                        .background(headerIconBg, AppleCorners.PillShape)
                                        .clip(AppleCorners.PillShape)
                                        .appleBounceClick(pressedScale = 0.92f, role = Role.Button) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onMarkStationAllPickedUp()
                                        }
                                        .padding(horizontal = 10.dp)
                                ) {
                                    Text(
                                        text = "一键已取",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.5.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.90f else 0.82f),
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(headerControlSize)
                                .background(headerIconBg, CircleShape)
                                .clip(CircleShape)
                                .appleBounceClick(pressedScale = 0.90f, role = Role.Button) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onQuickAddToStation()
                                }
                        ) {
                            Icon(
                                imageVector = AppIcons.Add,
                                contentDescription = "添加取件码到$stationDisplayName",
                                tint = headerIconTint,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = collapseEnabled,
                    enter = expandHorizontally(
                        expandFrom = Alignment.End,
                        clip = true,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                    ) + fadeIn(
                        animationSpec = tween(durationMillis = 140, delayMillis = 50, easing = LinearOutSlowInEasing)
                    ),
                    exit = fadeOut(
                        animationSpec = tween(durationMillis = 80, easing = FastOutLinearInEasing)
                    ) + shrinkHorizontally(
                        shrinkTowards = Alignment.End,
                        clip = true,
                        animationSpec = tween(durationMillis = 180, delayMillis = 30, easing = FastOutSlowInEasing)
                    )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(modifier = Modifier.width(6.dp))

                        // 右上角展开/收起小三角：展开时倒三角（▼），收起时顺时针转至左三角（◀）
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(headerControlSize)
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
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize(
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 440f)
                        )
                        .padding(start = 8.dp, end = 8.dp, top = 2.dp, bottom = 8.dp)
                ) {
                    items.forEach { item ->
                        key(item.id) {
                            val overdueDays = OverdueAlertHelper.computeOverdueDays(
                                item = item,
                                enabled = overdueAlertEnabled,
                                thresholdDays = overdueAlertDays
                            )
                            PickupItemCard(
                                item = item,
                                subLocationPrefix = subLocationsByItemId[item.id].orEmpty(),
                                isSelected = item.id in selectedItemIds,
                                isShareSelectionMode = isShareSelectionMode,
                                accentColor = accentColor,
                                overdueDays = overdueDays,
                                swipeToMarkPickedUpEnabled = swipeToMarkPickedUpEnabled && !elder.enabled && !isShareSelectionMode,
                                isParentListScrolling = isParentListScrolling,
                                onToggleSelect = { onToggleSelectItem(item) },
                                onLongPress = { onLongPressItem(item) },
                                onClickMoreActions = { onClickMoreActions(item) },
                                onClickProductRemark = { onClickProductRemark(item) },
                                onQuickMarkPickedUp = { onQuickMarkSinglePickedUp(item) },
                                onMoveToStation = { onMoveUnclassifiedItem(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Apple iOS 26 极简内嵌同心圆角取件码行（支持笔触绘钩、按压微弹、长按快捷操作、点击备注与右侧竖点菜单）
 * - 外卡 22dp - 8dp 内边距 = 14dp（AppleCorners.InnerCard）严格同心圆角，选中高亮完整包裹无白边与硬直切。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PickupItemCard(
    item: PickupItemEntity,
    subLocationPrefix: String = "",
    isSelected: Boolean,
    isShareSelectionMode: Boolean = false,
    accentColor: Color,
    overdueDays: Int = 0,
    swipeToMarkPickedUpEnabled: Boolean = false,
    isParentListScrolling: Boolean = false,
    onToggleSelect: () -> Unit,
    onLongPress: () -> Unit,
    onClickMoreActions: () -> Unit,
    onClickProductRemark: () -> Unit,
    onQuickMarkPickedUp: () -> Unit = {},
    onMoveToStation: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val elder = LocalElderMode.current
    val reducedMotion = rememberReducedMotionEnabled()
    val doneGreen = if (isDark) AppleGreenButtonDark else AppleGreenTextLight
    val rowInteractionSource = remember { MutableInteractionSource() }
    val isRowPressed by rowInteractionSource.collectIsPressedAsState()

    val activeCheckColor = accentColor

    val pressHighlightAlpha by animateFloatAsState(
        targetValue = if (isRowPressed) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 1 else 100, easing = FastOutSlowInEasing),
        label = "pickup_row_press_highlight"
    )
    val pressOverlayColor = if (isDark) {
        Color.White.copy(alpha = 0.075f * pressHighlightAlpha)
    } else {
        Color.Black.copy(alpha = 0.045f * pressHighlightAlpha)
    }

    val rowSelectionBg by animateColorAsState(
        targetValue = if (isSelected) {
            activeCheckColor.copy(alpha = if (isDark) 0.16f else 0.085f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "pickup_row_selection_bg"
    )

    val rowSelectionBorder by animateColorAsState(
        targetValue = if (isSelected) {
            activeCheckColor.copy(alpha = if (isDark) 0.30f else 0.18f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "pickup_row_selection_border"
    )

    val combinedLength = item.code.length + if (subLocationPrefix.isNotEmpty()) subLocationPrefix.length + 2 else 0
    val baseCodeSp = when {
        combinedLength >= 15 -> 18f
        combinedLength >= 12 -> 20f
        else -> 23f
    }
    val codeFontSize = elder.scaleCode(baseCodeSp)
    val remarkFontSize = elder.scaleBody(13f)

    val rowContent: @Composable (Color) -> Unit = { swipeOverlayBg ->
        val effectiveRowBg = if (isSelected) rowSelectionBg else swipeOverlayBg
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = elder.minRowHeight)
                .background(color = effectiveRowBg, shape = AppleCorners.InnerCardShape)
                .background(color = pressOverlayColor, shape = AppleCorners.InnerCardShape)
                .border(
                    width = 0.8.dp,
                    color = rowSelectionBorder,
                    shape = AppleCorners.InnerCardShape
                )
                .clip(AppleCorners.InnerCardShape)
                .combinedClickable(
                    interactionSource = rowInteractionSource,
                    indication = null,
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
                    start = 10.dp,
                    end = if (elder.enabled) 8.dp else 4.dp,
                    top = if (elder.enabled) 12.dp else 9.dp,
                    bottom = if (elder.enabled) 12.dp else 9.dp
                )
        ) {
            if (!elder.enabled || isShareSelectionMode) {
                AppleAnimatedCheckCircle(
                    isSelected = isSelected,
                    activeColor = activeCheckColor,
                    unselectedBorderColor = accentColor.copy(alpha = if (isDark) 0.85f else 0.78f),
                    contentDescriptionText = "${if (isSelected) "取消勾选" else "勾选"}取件码 ${item.code}",
                    onToggle = {
                        haptic.performHapticFeedback(
                            if (isShareSelectionMode) HapticFeedbackType.TextHandleMove
                            else HapticFeedbackType.LongPress
                        )
                        onToggleSelect()
                    }
                )
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (subLocationPrefix.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .background(
                                    color = accentColor.copy(alpha = if (isDark) 0.20f else 0.12f),
                                    shape = RoundedCornerShape(7.dp)
                                )
                                .clip(RoundedCornerShape(7.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = subLocationPrefix,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = elder.scaleBody(12f),
                                    fontFeatureSettings = "tnum"
                                ),
                                color = accentColor,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = item.code,
                        style = PickupCodeMonospaceStyle.copy(fontSize = codeFontSize),
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (overdueDays > 0) {
                        val overdueColor = if (isDark) AppleRedDark else AppleRedLight
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .background(
                                    color = overdueColor.copy(alpha = if (isDark) 0.22f else 0.12f),
                                    shape = AppleCorners.PillShape
                                )
                                .clip(AppleCorners.PillShape)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "滞留${overdueDays}天",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = if (elder.enabled) 13.sp else 11.sp
                                ),
                                color = overdueColor,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .heightIn(min = 32.dp)
                        .clip(AppleCorners.MicroElementShape)
                        .appleBounceClick(pressedScale = 0.96f, highlightAlpha = 0.05f) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClickProductRemark()
                        }
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                ) {
                    val hasRemark = item.productName.isNotBlank()
                    Text(
                        text = if (hasRemark) item.productName else "添加商品备注",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (hasRemark) FontWeight.Medium else FontWeight.Normal,
                            fontSize = remarkFontSize,
                            lineHeight = (remarkFontSize.value + 5f).sp
                        ),
                        color = if (hasRemark) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.89f)
                        },
                        maxLines = if (hasRemark) Int.MAX_VALUE else 1,
                        overflow = if (hasRemark) TextOverflow.Clip else TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = AppIcons.EditNote,
                        contentDescription = "编辑商品备注",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                        modifier = Modifier.size(if (elder.enabled) 18.dp else 15.dp)
                    )
                }

                if (item.stationNumber == 0 && !isShareSelectionMode) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .heightIn(min = 28.dp)
                            .background(
                                color = accentColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                                shape = AppleCorners.PillShape
                            )
                            .clip(AppleCorners.PillShape)
                            .appleBounceClick(pressedScale = 0.95f, highlightAlpha = 0.08f, role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onMoveToStation()
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "点击移动到指定快递房 ›",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = if (elder.enabled) 14.sp else 11.5.sp
                            ),
                            color = accentColor,
                            softWrap = false,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (elder.enabled && !isShareSelectionMode) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(elder.elderDoneButtonHeight)
                        .background(doneGreen, AppleCorners.PillShape)
                        .clip(AppleCorners.PillShape)
                        .appleBounceClick(pressedScale = 0.92f, role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onQuickMarkPickedUp()
                        }
                        .padding(horizontal = 16.dp)
                ) {
                    Text(
                        text = "已取",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        ),
                        color = Color.White,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .appleBounceClick(pressedScale = 0.88f, highlightAlpha = 0.08f, role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClickMoreActions()
                        }
                ) {
                    Icon(
                        imageVector = AppIcons.MoreVert,
                        contentDescription = "更多操作",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (swipeToMarkPickedUpEnabled) {
        val latestOnQuickMark by rememberUpdatedState(onQuickMarkPickedUp)
        val swipeState = rememberSwipeableActionsState()
        val isSwipingLeft by remember(swipeState) {
            derivedStateOf { abs(swipeState.offset.value) > 2f }
        }
        val swipeCardCoverBg = if (isSwipingLeft) {
            if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
        } else {
            Color.Transparent
        }
        val markPickedUpAction = SwipeAction(
            icon = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = "已取",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "已取",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            },
            background = doneGreen,
            onSwipe = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                latestOnQuickMark()
            }
        )
        // 防斜滑误触：适度拉高水平拖拽起手 touchSlop，让外层 LazyColumn 优先响应竖滑；
        // 且外层列表处于滚动中时暂时置空 endActions，彻底杜绝惯性滚屏时顺手触发左滑。
        val baseViewConfig = LocalViewConfiguration.current
        val antiAccidentalViewConfig = remember(baseViewConfig) {
            object : ViewConfiguration by baseViewConfig {
                override val touchSlop: Float
                    get() = baseViewConfig.touchSlop * 1.85f
            }
        }
        CompositionLocalProvider(LocalViewConfiguration provides antiAccidentalViewConfig) {
            SwipeableActionsBox(
                state = swipeState,
                startActions = emptyList(),
                endActions = if (isParentListScrolling) emptyList() else listOf(markPickedUpAction),
                swipeThreshold = 128.dp,
                backgroundUntilSwipeThreshold = if (isSwipingLeft) {
                    doneGreen.copy(alpha = if (isDark) 0.42f else 0.28f)
                } else {
                    Color.Transparent
                },
                modifier = modifier
                    .fillMaxWidth()
                    .clip(AppleCorners.InnerCardShape)
            ) {
                rowContent(swipeCardCoverBg)
            }
        }
    } else {
        Box(modifier = modifier.fillMaxWidth()) {
            rowContent(Color.Transparent)
        }
    }
}
