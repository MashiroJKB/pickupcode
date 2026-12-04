package io.github.mashirojkb.pickupcode.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import android.graphics.Paint as AndroidPaint
import android.graphics.Rect as AndroidRect
import android.graphics.Typeface as AndroidTypeface
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeMonospaceStyle
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlassInnerCard
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import kotlin.math.PI
import kotlin.math.roundToInt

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

internal data class StationBadgeLayout(
    val outerDiameterPx: Float,
    val strokeWidthPx: Float,
    val circleRadiusPx: Float,
    val solidCircleRadiusPx: Float,
    val textSizePx: Float,
    val letterSpacing: Float
)

/**
 * 计算自绘矢量圆形序号徽章的像素级几何参数：
 * - 圆环外径固定占容器的 90%，留出抗锯齿边距，杜绝任何机型/字号下的裁切；
 * - 单位数（1~9 / ?）与两位数（10~20）分别自适应字号与字距，配合 getTextBounds 实现墨迹精确居中。
 */
internal fun computeStationBadgeLayout(
    boxSizePx: Float,
    label: String
): StationBadgeLayout {
    val safeSize = boxSizePx.coerceAtLeast(1f)
    val outerDiameterPx = safeSize * 0.90f
    val strokeWidthPx = (safeSize * 0.082f).coerceAtLeast(1.2f)
    val circleRadiusPx = ((outerDiameterPx - strokeWidthPx) / 2f).coerceAtLeast(1f)
    val solidCircleRadiusPx = safeSize * 0.39f
    val isTwoDigit = label.length >= 2
    val textSizePx = outerDiameterPx * if (isTwoDigit) 0.47f else 0.57f
    val letterSpacing = if (isTwoDigit) -0.04f else 0f
    return StationBadgeLayout(
        outerDiameterPx = outerDiameterPx,
        strokeWidthPx = strokeWidthPx,
        circleRadiusPx = circleRadiusPx,
        solidCircleRadiusPx = solidCircleRadiusPx,
        textSizePx = textSizePx,
        letterSpacing = letterSpacing
    )
}

/**
 * 统一的快递房前缀序号/实心圆组件（主页、弹窗与设置页共用）：
 * 摒弃依赖系统字体的 Unicode 带圈字符 ①~⑳，改用矢量圆环 + getTextBounds 墨迹居中数字，
 * 彻底避免不同厂商字体、自定义圆体或系统大字号导致的圆圈被截断、下沉、变形问题。
 */
@Composable
fun StationBadgeSymbol(
    badgeNumber: Int?,
    accentColor: Color,
    isUnclassified: Boolean = false,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    val label = when {
        isUnclassified -> "?"
        badgeNumber != null && badgeNumber in 1..20 -> badgeNumber.toString()
        else -> null
    }
    val textPaint = remember {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            typeface = AndroidTypeface.create(AndroidTypeface.SANS_SERIF, AndroidTypeface.BOLD)
            textAlign = AndroidPaint.Align.LEFT
        }
    }
    val textBounds = remember { AndroidRect() }

    Canvas(modifier = modifier.size(size)) {
        val layout = computeStationBadgeLayout(this.size.minDimension, label.orEmpty())
        if (label != null) {
            drawCircle(
                color = accentColor,
                radius = layout.circleRadiusPx,
                center = center,
                style = Stroke(width = layout.strokeWidthPx)
            )
            textPaint.color = accentColor.toArgb()
            textPaint.textSize = layout.textSizePx
            textPaint.letterSpacing = layout.letterSpacing
            textPaint.getTextBounds(label, 0, label.length, textBounds)
            val drawX = center.x - (textBounds.left + textBounds.right) / 2f
            val drawY = center.y - (textBounds.top + textBounds.bottom) / 2f
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawText(label, drawX, drawY, textPaint)
            }
        } else {
            drawCircle(
                color = accentColor,
                radius = layout.solidCircleRadiusPx,
                center = center
            )
        }
    }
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
    onToggleExpand: () -> Unit = {},
    onToggleSelectItem: (PickupItemEntity) -> Unit,
    onLongPressItem: (PickupItemEntity) -> Unit,
    onClickMoreActions: (PickupItemEntity) -> Unit,
    onClickProductRemark: (PickupItemEntity) -> Unit,
    onQuickAddToStation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val accentColor = stationAccentColor(badgeNumber ?: stationNumber, isDark)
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
                StationBadgeSymbol(
                    badgeNumber = badgeNumber,
                    accentColor = accentColor,
                    isUnclassified = stationNumber == 0
                )

                Spacer(modifier = Modifier.width(10.dp))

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
                        .clip(AppleCorners.PillShape)
                        .background(accentColor)
                        .padding(horizontal = 11.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${items.size} 件",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = Color.White,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                AnimatedVisibility(
                    visible = !isShareSelectionMode,
                    enter = fadeIn(
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                    ) + expandHorizontally(
                        expandFrom = Alignment.End,
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                    ),
                    exit = fadeOut(
                        animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing)
                    ) + shrinkHorizontally(
                        shrinkTowards = Alignment.End,
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                    )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.14f))
                                .clickable {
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
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f))
                        .clickable {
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

        // 单一 Folme 弹力弹簧驱动展开/收起（支持连点零重叠即时反转、展开过冲微伸、收起压缩缓冲）
        if (showExpandedBody) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clipToBounds()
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
                        val transform = computeStationElasticTransform(expandProgressState.value)
                        transformOrigin = TransformOrigin(0.5f, 0f)
                        scaleX = transform.contentScaleX
                        scaleY = transform.contentScaleY
                        translationY = transform.contentOffsetDp.dp.toPx()
                        alpha = transform.contentAlpha
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    for (item in items) {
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

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassInnerCard(
                cornerRadius = AppleCorners.InnerCard,
                accentTint = if (isSelected) activeCheckColor else accentColor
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
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)
    ) {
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
