package io.github.mashirojkb.pickupcode.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.rememberReducedMotionEnabled

/**
 * 全局统一的液态玻璃胶囊动效体系（源自 fornewid/material-motion-compose MaterialFadeThrough）：
 * - 前 35% 时长旧元素以 FastOutLinearInEasing 干净退场至零不透明，后 65% 新元素以 LinearOutSlowInEasing 配合微缩绽放进场；
 * - 禁用同时占位的 SizeTransform，从根源杜绝顶栏胶囊碰撞越界、底栏双层玻璃重影及阴影叠加发灰。
 */
internal const val FADE_THROUGH_OUTGOING_RATIO = 0.35f

internal fun materialFadeThrough(
    durationMillis: Int = 240,
    initialScale: Float = 0.92f,
    transformOrigin: TransformOrigin = TransformOrigin.Center
): ContentTransform {
    val outgoingMs = (durationMillis * FADE_THROUGH_OUTGOING_RATIO).toInt().coerceAtLeast(1)
    val incomingMs = (durationMillis - outgoingMs).coerceAtLeast(1)
    return ContentTransform(
        targetContentEnter = fadeIn(
            animationSpec = tween(
                durationMillis = incomingMs,
                delayMillis = outgoingMs,
                easing = LinearOutSlowInEasing
            )
        ) + scaleIn(
            initialScale = initialScale,
            transformOrigin = transformOrigin,
            animationSpec = tween(
                durationMillis = incomingMs,
                delayMillis = outgoingMs,
                easing = LinearOutSlowInEasing
            )
        ),
        initialContentExit = fadeOut(
            animationSpec = tween(
                durationMillis = outgoingMs,
                delayMillis = 0,
                easing = FastOutLinearInEasing
            )
        ),
        sizeTransform = null
    )
}

/**
 * 源自 Kyant0/AndroidLiquidGlass（LiquidButton）与 Miuix 的弹性按压微交互：
 * - 基于标准 MutableInteractionSource，天然兼容 LazyColumn 滑动取消，绝不抢占滚动手势；
 * - 仅在 graphicsLayer / drawWithContent 阶段读取缩放与按压白光进度，120Hz 零重组且无硬件阴影白框。
 */
fun Modifier.appleBounceClick(
    enabled: Boolean = true,
    pressedScale: Float = 0.965f,
    highlightAlpha: Float = 0.12f,
    role: Role? = null,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = rememberReducedMotionEnabled()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled && !reducedMotion) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 520f
        ),
        label = "apple_bounce_scale"
    )
    val glowState = animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 1 else 120, easing = FastOutSlowInEasing),
        label = "apple_bounce_glow"
    )

    this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
        .drawWithContent {
            drawContent()
            val glow = glowState.value
            if (glow > 0.01f && highlightAlpha > 0f) {
                drawRect(color = Color.White.copy(alpha = highlightAlpha * glow))
            }
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = onClick
        )
}

/**
 * 统一的高通透液态玻璃胶囊按钮（用于首页顶栏、设置页操作按钮等）：
 * 带有柔和主题色底色 + 45° 玻璃顶光细描边 + 弹性微缩按压反馈。
 */
@Composable
fun LiquidGlassCapsuleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color,
    borderColor: Color,
    shape: Shape = AppleCorners.PillShape,
    horizontalPadding: Dp = 12.dp,
    height: Dp = 36.dp,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .height(height)
            .background(color = containerColor, shape = shape)
            .border(width = 0.8.dp, color = borderColor, shape = shape)
            .clip(shape)
            .appleBounceClick(
                enabled = enabled,
                pressedScale = 0.955f,
                highlightAlpha = 0.14f,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = horizontalPadding),
        content = content
    )
}

/**
 * 计算滑动分段选择器滑块的目标宽度与水平偏移量（像素），供绘制与单元测试共用。
 */
internal fun computeSegmentedIndicatorGeometry(
    trackWidthPx: Float,
    itemCount: Int,
    selectedIndex: Float,
    gapPx: Float
): Pair<Float, Float> {
    if (itemCount <= 0 || trackWidthPx <= 0f) return 0f to 0f
    val totalGap = gapPx * (itemCount - 1).coerceAtLeast(0)
    val segmentWidth = ((trackWidthPx - totalGap) / itemCount).coerceAtLeast(0f)
    val clampedIndex = selectedIndex.coerceIn(0f, (itemCount - 1).toFloat())
    val offsetX = clampedIndex * (segmentWidth + gapPx)
    return segmentWidth to offsetX
}

/**
 * 源自 Miuix TabRow 与 iOS UISegmentedControl 的物理弹簧滑动液态分段控件：
 * - 选中滑块通过 Folme 物理弹簧在各选项间连续横滑（零重组 draw 阶段位移）；
 * - 滑块带顶部晶莹微高光边，绝不使用硬件 shadowElevation，零白框、零裁切。
 */
@Composable
fun LiquidSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color? = null,
    height: Dp = 42.dp
) {
    if (options.isEmpty()) return
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    @Suppress("UNUSED_VARIABLE")
    val ignoredAccent = accentColor
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)

    val animatedIndexState = animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = folmeSpringSpec(damping = 0.80f, response = 0.34f),
        label = "liquid_segmented_indicator_index"
    )

    val innerPad = 3.dp
    val gapDp = 2.dp
    val gapPx = with(density) { gapDp.toPx() }
    val innerRadiusPx = with(density) { 10.dp.toPx() }

    // Apple iOS 原生 UISegmentedControl 配色：中性低饱和轨道 + 抬升纯白/高级灰滑块
    val trackBg = if (isDark) Color(0xFF767680).copy(alpha = 0.24f) else Color(0xFF767680).copy(alpha = 0.12f)
    val trackBorder = if (isDark) Color.White.copy(alpha = 0.06f) else Color(0xFF1C1C1E).copy(alpha = 0.04f)
    val thumbFill = if (isDark) Color(0xFF636366) else Color(0xFFFFFFFF)
    val thumbBorder = if (isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF1C1C1E).copy(alpha = 0.06f)
    val thumbShadow = if (isDark) Color.Black.copy(alpha = 0.30f) else Color(0xFF1C1C1E).copy(alpha = 0.10f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(color = trackBg, shape = AppleCorners.SmallElementShape)
            .border(width = 0.5.dp, color = trackBorder, shape = AppleCorners.SmallElementShape)
            .clip(AppleCorners.SmallElementShape)
            .padding(innerPad)
    ) {
        // 滑动高对比抬升滑块（纯 Canvas draw 阶段绘制，保留原有物理弹簧动效不动，零重组零白框）
        Canvas(modifier = Modifier.matchParentSize()) {
            val (segW, offsetX) = computeSegmentedIndicatorGeometry(
                trackWidthPx = size.width,
                itemCount = options.size,
                selectedIndex = animatedIndexState.value,
                gapPx = gapPx
            )
            if (segW > 0f) {
                val indicatorTopLeft = Offset(offsetX, 0f)
                val indicatorSize = Size(segW, size.height)
                val cr = CornerRadius(innerRadiusPx, innerRadiusPx)
                drawRoundRect(
                    color = thumbShadow,
                    topLeft = Offset(offsetX, 1.dp.toPx()),
                    size = indicatorSize,
                    cornerRadius = cr
                )
                drawRoundRect(
                    color = thumbFill,
                    topLeft = indicatorTopLeft,
                    size = indicatorSize,
                    cornerRadius = cr
                )
                drawRoundRect(
                    color = thumbBorder,
                    topLeft = Offset(offsetX + 0.5f, 0.5f),
                    size = Size((segW - 1f).coerceAtLeast(0f), (size.height - 1f).coerceAtLeast(0f)),
                    cornerRadius = cr,
                    style = Stroke(width = 0.6.dp.toPx())
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(gapDp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.matchParentSize()
        ) {
            options.forEachIndexed { index, label ->
                val isSelected = index == safeIndex
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                    label = "segmented_label_color_$index"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(height - innerPad * 2)
                        .clip(AppleCorners.MicroElementShape)
                        .semantics { selected = isSelected }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab
                        ) {
                            if (!isSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectIndex(index)
                            }
                        }
                        .padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = textColor,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

internal data class LiquidSwitchThumbGeometry(
    val thumbLeftPx: Float,
    val thumbWidthPx: Float,
    val thumbHeightPx: Float
)

/**
 * 计算液态开关圆润拨块在不同进度与按压拉伸态下的精确像素几何位置（确保永不越出轨道边界）。
 */
internal fun computeLiquidSwitchThumbGeometry(
    trackWidthPx: Float,
    trackHeightPx: Float,
    paddingPx: Float,
    progress: Float,
    pressStretchFraction: Float
): LiquidSwitchThumbGeometry {
    val safeProgress = progress.coerceIn(0f, 1f)
    val safeStretch = pressStretchFraction.coerceIn(0f, 1f)
    val thumbHeight = (trackHeightPx - paddingPx * 2f).coerceAtLeast(1f)
    val maxStretch = (thumbHeight * 0.22f).coerceAtMost((trackWidthPx - paddingPx * 2f - thumbHeight).coerceAtLeast(0f))
    val thumbWidth = thumbHeight + maxStretch * safeStretch
    val travel = (trackWidthPx - paddingPx * 2f - thumbWidth).coerceAtLeast(0f)
    val left = paddingPx + travel * safeProgress
    return LiquidSwitchThumbGeometry(
        thumbLeftPx = left,
        thumbWidthPx = thumbWidth,
        thumbHeightPx = thumbHeight
    )
}

/**
 * 源自 Kyant0/AndroidLiquidGlass（LiquidToggle）与 Miuix Switch 的 iOS 26 液态弹簧开关：
 * - 50×30dp 完美胶囊轨道，开启态丝滑过渡至品牌主题色；
 * - 按压时白色高光拨块产生 iOS 经典液滴横向微拉伸形变并沿物理弹簧切换，全程零硬件阴影白框。
 */
@Composable
fun LiquidSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    checkedTrackColor: Color? = null,
    enabled: Boolean = true
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val activeTrackColor = checkedTrackColor ?: if (isDark) AppleGreenDark else AppleGreenLight
    val inactiveTrackColor = if (isDark) Color(0xFF787880).copy(alpha = 0.36f) else Color(0xFF787880).copy(alpha = 0.22f)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val progressState = animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = folmeSpringSpec(damping = 0.76f, response = 0.30f),
        label = "liquid_switch_progress"
    )
    val pressStretchState = animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 540f),
        label = "liquid_switch_stretch"
    )

    Canvas(
        modifier = modifier
            .size(width = 50.dp, height = 30.dp)
            .clip(AppleCorners.PillShape)
            .toggleable(
                value = checked,
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = { next ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(next)
                }
            )
    ) {
        val progress = progressState.value.coerceIn(0f, 1f)
        val radius = size.height * 0.5f
        val trackColor = lerp(inactiveTrackColor, activeTrackColor, progress)

        // 1. 胶囊轨道底色 + 微弱内描边
        drawRoundRect(
            color = trackColor,
            cornerRadius = CornerRadius(radius, radius)
        )
        drawRoundRect(
            color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.06f * (1f - progress)),
            topLeft = Offset(0.5.dp.toPx(), 0.5.dp.toPx()),
            size = Size(size.width - 1.dp.toPx(), size.height - 1.dp.toPx()),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = 0.7.dp.toPx())
        )

        // 2. 液态圆润高光拨块（含柔和微底影与高光顶边，无任何硬件白框）
        val pad = 3.dp.toPx()
        val geom = computeLiquidSwitchThumbGeometry(
            trackWidthPx = size.width,
            trackHeightPx = size.height,
            paddingPx = pad,
            progress = progress,
            pressStretchFraction = pressStretchState.value
        )
        val thumbRadius = geom.thumbHeightPx * 0.5f

        // 极轻柔的贴地接触微影（纯 Canvas 矢量渐变，零硬件 Outline 伪影）
        drawRoundRect(
            color = Color.Black.copy(alpha = if (isDark) 0.24f else 0.13f),
            topLeft = Offset(geom.thumbLeftPx, pad + 1.0.dp.toPx()),
            size = Size(geom.thumbWidthPx, geom.thumbHeightPx),
            cornerRadius = CornerRadius(thumbRadius, thumbRadius)
        )
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.White, Color(0xFFF3F6FB)),
                startY = pad,
                endY = pad + geom.thumbHeightPx
            ),
            topLeft = Offset(geom.thumbLeftPx, pad),
            size = Size(geom.thumbWidthPx, geom.thumbHeightPx),
            cornerRadius = CornerRadius(thumbRadius, thumbRadius)
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.90f),
            topLeft = Offset(geom.thumbLeftPx + 0.4.dp.toPx(), pad + 0.4.dp.toPx()),
            size = Size(
                (geom.thumbWidthPx - 0.8.dp.toPx()).coerceAtLeast(0f),
                (geom.thumbHeightPx - 0.8.dp.toPx()).coerceAtLeast(0f)
            ),
            cornerRadius = CornerRadius(thumbRadius, thumbRadius),
            style = Stroke(width = 0.6.dp.toPx())
        )
    }
}
