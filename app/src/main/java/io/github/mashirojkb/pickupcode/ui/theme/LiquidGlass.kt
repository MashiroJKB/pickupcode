package io.github.mashirojkb.pickupcode.ui.theme

import android.graphics.Path as AndroidPath
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader as AndroidShader
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.zIndex

/**
 * Apple 连续圆角（iOS CALayerCornerCurve.continuous / G2 曲率平滑超椭圆）通用形状：
 * - 当圆角半径 r <= min(w, h) / 2 / 1.52866 时，严格采用 iOS 原生三段三次贝塞尔连续曲线；
 * - 当圆角趋近短边一半时平滑过渡至标准半圆胶囊（零自交、零折角），兼顾卡片、按钮与胶囊。
 */
@Immutable
class AppleContinuousCornerShape(
    val topStartRadius: Dp,
    val topEndRadius: Dp = topStartRadius,
    val bottomEndRadius: Dp = topStartRadius,
    val bottomStartRadius: Dp = topStartRadius
) : CornerBasedShape(
    topStart = CornerSize(topStartRadius),
    topEnd = CornerSize(topEndRadius),
    bottomEnd = CornerSize(bottomEndRadius),
    bottomStart = CornerSize(bottomStartRadius)
) {
    val cornerRadius: Dp get() = topStartRadius

    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection
    ): Outline {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) {
            return Outline.Rectangle(androidx.compose.ui.geometry.Rect(0f, 0f, w, h))
        }
        val halfMin = minOf(w, h) * 0.5f
        val maxR = maxOf(topStart, topEnd, bottomEnd, bottomStart).coerceAtLeast(0f)
        if (maxR <= 0.01f) {
            return Outline.Rectangle(androidx.compose.ui.geometry.Rect(0f, 0f, w, h))
        }
        val isUniform = topStart == topEnd && topEnd == bottomEnd && bottomEnd == bottomStart
        if (isUniform && maxR >= halfMin * 0.99f) {
            return Outline.Rounded(
                RoundRect(
                    left = 0f,
                    top = 0f,
                    right = w,
                    bottom = h,
                    cornerRadius = CornerRadius(halfMin, halfMin)
                )
            )
        }
        val isRtl = layoutDirection == LayoutDirection.Rtl
        val tl = if (isRtl) topEnd else topStart
        val tr = if (isRtl) topStart else topEnd
        val br = if (isRtl) bottomStart else bottomEnd
        val bl = if (isRtl) bottomEnd else bottomStart
        val path = Path().apply {
            addAppleContinuousRectPath(
                w = w,
                h = h,
                topLeftRadiusPx = tl,
                topRightRadiusPx = tr,
                bottomRightRadiusPx = br,
                bottomLeftRadiusPx = bl
            )
        }
        return Outline.Generic(path)
    }

    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize
    ): CornerBasedShape = AppleContinuousCornerShape(
        topStartRadius = topStartRadius,
        topEndRadius = topEndRadius,
        bottomEndRadius = bottomEndRadius,
        bottomStartRadius = bottomStartRadius
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        return other is AppleContinuousCornerShape &&
            topStartRadius == other.topStartRadius &&
            topEndRadius == other.topEndRadius &&
            bottomEndRadius == other.bottomEndRadius &&
            bottomStartRadius == other.bottomStartRadius
    }

    override fun hashCode(): Int {
        var result = topStartRadius.hashCode()
        result = 31 * result + topEndRadius.hashCode()
        result = 31 * result + bottomEndRadius.hashCode()
        result = 31 * result + bottomStartRadius.hashCode()
        return result
    }
}

/**
 * 在 Compose [Path] 上绘制严格对齐 iOS 原生连续曲率（CALayerCornerCurve.continuous）的圆角矩形路径
 */
fun Path.addAppleContinuousRectPath(w: Float, h: Float, cornerRadiusPx: Float) {
    addAppleContinuousRectPath(
        w = w,
        h = h,
        topLeftRadiusPx = cornerRadiusPx,
        topRightRadiusPx = cornerRadiusPx,
        bottomRightRadiusPx = cornerRadiusPx,
        bottomLeftRadiusPx = cornerRadiusPx
    )
}

/**
 * 在 Compose [Path] 上绘制支持四角独立半径的 Apple G2 连续曲率路径（供分组首行/末行卡片与拖拽浮卡共用）
 */
fun Path.addAppleContinuousRectPath(
    w: Float,
    h: Float,
    topLeftRadiusPx: Float,
    topRightRadiusPx: Float,
    bottomRightRadiusPx: Float,
    bottomLeftRadiusPx: Float
) {
    val halfMin = minOf(w, h) * 0.5f
    val tl = topLeftRadiusPx.coerceIn(0f, halfMin)
    val tr = topRightRadiusPx.coerceIn(0f, halfMin)
    val br = bottomRightRadiusPx.coerceIn(0f, halfMin)
    val bl = bottomLeftRadiusPx.coerceIn(0f, halfMin)
    if (tl <= 0.01f && tr <= 0.01f && br <= 0.01f && bl <= 0.01f) {
        addRect(androidx.compose.ui.geometry.Rect(0f, 0f, w, h))
        return
    }

    val maxContinuousR = halfMin / 1.52866483f
    fun params(r: Float): FloatArray {
        if (r <= 0.01f) return floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f)
        val smooth = if (r <= maxContinuousR) {
            1f
        } else {
            ((halfMin - r) / (halfMin - maxContinuousR)).coerceIn(0f, 1f)
        }
        fun l(a0: Float, a1: Float): Float = a0 + (a1 - a0) * smooth
        val p = (l(1.00000000f, 1.52866483f) * r).coerceAtMost(halfMin)
        return floatArrayOf(
            p,
            l(1.00000000f, 1.08849323f) * r,
            l(1.00000000f, 0.86840689f) * r,
            l(1.00000000f, 0.63149399f) * r,
            l(0.00000000f, 0.07491176f) * r,
            l(0.44771525f, 0.37282392f) * r,
            l(0.00000000f, 0.16906013f) * r
        )
    }

    val cTL = params(tl)
    val cTR = params(tr)
    val cBR = params(br)
    val cBL = params(bl)

    moveTo(cTL[0], 0f)
    lineTo(w - cTR[0], 0f)

    // 右上角
    if (tr > 0.01f) {
        cubicTo(w - cTR[1], 0f, w - cTR[2], 0f, w - cTR[3], cTR[4])
        cubicTo(w - cTR[5], cTR[6], w - cTR[6], cTR[5], w - cTR[4], cTR[3])
        cubicTo(w, cTR[2], w, cTR[1], w, cTR[0])
    } else {
        lineTo(w, 0f)
    }

    lineTo(w, h - cBR[0])

    // 右下角
    if (br > 0.01f) {
        cubicTo(w, h - cBR[1], w, h - cBR[2], w - cBR[4], h - cBR[3])
        cubicTo(w - cBR[6], h - cBR[5], w - cBR[5], h - cBR[6], w - cBR[3], h - cBR[4])
        cubicTo(w - cBR[2], h, w - cBR[1], h, w - cBR[0], h)
    } else {
        lineTo(w, h)
    }

    lineTo(cBL[0], h)

    // 左下角
    if (bl > 0.01f) {
        cubicTo(cBL[1], h, cBL[2], h, cBL[3], h - cBL[4])
        cubicTo(cBL[5], h - cBL[6], cBL[6], h - cBL[5], cBL[4], h - cBL[3])
        cubicTo(0f, h - cBL[2], 0f, h - cBL[1], 0f, h - cBL[0])
    } else {
        lineTo(0f, h)
    }

    lineTo(0f, cTL[0])

    // 左上角
    if (tl > 0.01f) {
        cubicTo(0f, cTL[1], 0f, cTL[2], cTL[4], cTL[3])
        cubicTo(cTL[6], cTL[5], cTL[5], cTL[6], cTL[3], cTL[4])
        cubicTo(cTL[2], 0f, cTL[1], 0f, cTL[0], 0f)
    } else {
        lineTo(0f, 0f)
    }

    close()
}

private fun Path.addAppleContinuousOpenOutlinePath(
    w: Float,
    h: Float,
    halfStroke: Float,
    isFirst: Boolean,
    isLast: Boolean,
    topRadiusPx: Float,
    bottomRadiusPx: Float
) {
    val iw = (w - halfStroke * 2f).coerceAtLeast(0f)
    val ih = (h - halfStroke * 2f).coerceAtLeast(0f)
    val halfMin = minOf(iw, ih) * 0.5f
    val tr = (topRadiusPx - halfStroke).coerceIn(0f, halfMin)
    val br = (bottomRadiusPx - halfStroke).coerceIn(0f, halfMin)
    val maxContinuousR = halfMin / 1.52866483f

    fun params(r: Float): FloatArray {
        if (r <= 0.01f) return floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f)
        val smooth = if (r <= maxContinuousR) 1f else ((halfMin - r) / (halfMin - maxContinuousR)).coerceIn(0f, 1f)
        fun l(a0: Float, a1: Float): Float = a0 + (a1 - a0) * smooth
        val p = (l(1.00000000f, 1.52866483f) * r).coerceAtMost(halfMin)
        return floatArrayOf(
            p,
            l(1.00000000f, 1.08849323f) * r,
            l(1.00000000f, 0.86840689f) * r,
            l(1.00000000f, 0.63149399f) * r,
            l(0.00000000f, 0.07491176f) * r,
            l(0.44771525f, 0.37282392f) * r,
            l(0.00000000f, 0.16906013f) * r
        )
    }

    val l0 = halfStroke
    val t0 = halfStroke
    val r0 = w - halfStroke
    val b0 = h - halfStroke

    when {
        isFirst && isLast -> {
            val closed = Path().apply {
                addAppleContinuousRectPath(
                    w = iw,
                    h = ih,
                    topLeftRadiusPx = tr,
                    topRightRadiusPx = tr,
                    bottomRightRadiusPx = br,
                    bottomLeftRadiusPx = br
                )
            }
            addPath(closed, Offset(l0, t0))
        }
        isFirst -> {
            val c = params(tr)
            moveTo(l0, h)
            lineTo(l0, t0 + c[0])
            if (tr > 0.01f) {
                cubicTo(l0, t0 + c[1], l0, t0 + c[2], l0 + c[4], t0 + c[3])
                cubicTo(l0 + c[6], t0 + c[5], l0 + c[5], t0 + c[6], l0 + c[3], t0 + c[4])
                cubicTo(l0 + c[2], t0, l0 + c[1], t0, l0 + c[0], t0)
            }
            lineTo(r0 - c[0], t0)
            if (tr > 0.01f) {
                cubicTo(r0 - c[1], t0, r0 - c[2], t0, r0 - c[3], t0 + c[4])
                cubicTo(r0 - c[5], t0 + c[6], r0 - c[6], t0 + c[5], r0 - c[4], t0 + c[3])
                cubicTo(r0, t0 + c[2], r0, t0 + c[1], r0, t0 + c[0])
            }
            lineTo(r0, h)
        }
        isLast -> {
            val c = params(br)
            moveTo(l0, 0f)
            lineTo(l0, b0 - c[0])
            if (br > 0.01f) {
                cubicTo(l0, b0 - c[1], l0, b0 - c[2], l0 + c[4], b0 - c[3])
                cubicTo(l0 + c[6], b0 - c[5], l0 + c[5], b0 - c[6], l0 + c[3], b0 - c[4])
                cubicTo(l0 + c[2], b0, l0 + c[1], b0, l0 + c[0], b0)
            }
            lineTo(r0 - c[0], b0)
            if (br > 0.01f) {
                cubicTo(r0 - c[1], b0, r0 - c[2], b0, r0 - c[3], b0 - c[4])
                cubicTo(r0 - c[5], b0 - c[6], r0 - c[6], b0 - c[5], r0 - c[4], b0 - c[3])
                cubicTo(r0, b0 - c[2], r0, b0 - c[1], r0, b0 - c[0])
            }
            lineTo(r0, 0f)
        }
        else -> {
            moveTo(l0, 0f)
            lineTo(l0, h)
            moveTo(r0, 0f)
            lineTo(r0, h)
        }
    }
}

/**
 * 构建 Android 原生 Canvas 用的严格 Apple 连续圆角矩形 [AndroidPath]（桌面小组件图标与分享长图卡片共用）
 */
fun buildAndroidAppleContinuousRectPath(
    left: Float,
    top: Float,
    right: Float,
    bottom: Float,
    cornerRadiusPx: Float
): AndroidPath {
    val w = (right - left).coerceAtLeast(0f)
    val h = (bottom - top).coerceAtLeast(0f)
    val path = AndroidPath()
    if (w <= 0f || h <= 0f) return path

    val halfMin = minOf(w, h) * 0.5f
    val r = cornerRadiusPx.coerceIn(0f, halfMin)
    if (r <= 0.01f) {
        path.addRect(left, top, right, bottom, AndroidPath.Direction.CW)
        return path
    }

    val maxContinuousR = halfMin / 1.52866483f
    val smooth = if (r <= maxContinuousR) {
        1f
    } else {
        ((halfMin - r) / (halfMin - maxContinuousR)).coerceIn(0f, 1f)
    }

    fun lerp(a0: Float, a1: Float): Float = a0 + (a1 - a0) * smooth

    val p = (lerp(1.00000000f, 1.52866483f) * r).coerceAtMost(halfMin)
    val a = lerp(1.00000000f, 1.08849323f) * r
    val b = lerp(1.00000000f, 0.86840689f) * r
    val c = lerp(1.00000000f, 0.63149399f) * r
    val d = lerp(0.00000000f, 0.07491176f) * r
    val e = lerp(0.44771525f, 0.37282392f) * r
    val f = lerp(0.00000000f, 0.16906013f) * r

    path.moveTo(left + p, top)
    path.lineTo(right - p, top)

    // 右上角
    path.cubicTo(right - a, top, right - b, top, right - c, top + d)
    path.cubicTo(right - e, top + f, right - f, top + e, right - d, top + c)
    path.cubicTo(right, top + b, right, top + a, right, top + p)

    path.lineTo(right, bottom - p)

    // 右下角
    path.cubicTo(right, bottom - a, right, bottom - b, right - d, bottom - c)
    path.cubicTo(right - f, bottom - e, right - e, bottom - f, right - c, bottom - d)
    path.cubicTo(right - b, bottom, right - a, bottom, right - p, bottom)

    path.lineTo(left + p, bottom)

    // 左下角
    path.cubicTo(left + a, bottom, left + b, bottom, left + c, bottom - d)
    path.cubicTo(left + e, bottom - f, left + f, bottom - e, left + d, bottom - c)
    path.cubicTo(left, bottom - b, left, bottom - a, left, bottom - p)

    path.lineTo(left, top + p)

    // 左上角
    path.cubicTo(left, top + a, left, top + b, left + d, top + c)
    path.cubicTo(left + f, top + e, left + e, top + f, left + c, top + d)
    path.cubicTo(left + b, top, left + a, top, left + p, top)

    path.close()
    return path
}

/**
 * Apple Concentric & Continuous Corners 圆角与等距边距规范（全局统一单例缓存，零重组开销）：
 * 严格遵循 Apple 同心圆角公式 R_outer = R_inner + padding：
 * - 设置页卡片外圆角 22dp = 图标连续圆角 8dp + 四边等距内边距 14dp
 * - 分隔线起始缩进 56dp = 左内边距 14dp + 图标 30dp + 间距 12dp（与标题左缘像素对齐）
 * - 胶囊按钮 / 徽章 / 开关轨道统一使用 PillShape（跑道圆）
 */
object AppleCorners {
    val OuterCard = 22.dp
    val SettingsCard = 22.dp
    val SettingsRowPadding = 14.dp
    val SettingsIconSize = 30.dp
    val SettingsIconCorner = 8.dp
    val InnerCard = 12.dp
    val SmallElement = 8.dp
    val MicroElement = 7.dp
    val Pill = 999.dp
    val SettingsDividerIndent = 56.dp

    val OuterCardShape: CornerBasedShape = AppleContinuousCornerShape(OuterCard)
    val SettingsCardShape: CornerBasedShape = AppleContinuousCornerShape(SettingsCard)
    val SettingsIconShape: CornerBasedShape = AppleContinuousCornerShape(SettingsIconCorner)
    val InnerCardShape: CornerBasedShape = AppleContinuousCornerShape(InnerCard)
    val SmallElementShape: CornerBasedShape = AppleContinuousCornerShape(SmallElement)
    val MicroElementShape: CornerBasedShape = AppleContinuousCornerShape(MicroElement)
    val PillShape: CornerBasedShape = RoundedCornerShape(Pill)

    fun shapeFor(cornerRadius: Dp): Shape = when (cornerRadius) {
        OuterCard -> OuterCardShape
        SettingsCard -> SettingsCardShape
        InnerCard -> InnerCardShape
        SmallElement -> SmallElementShape
        MicroElement -> MicroElementShape
        Pill -> PillShape
        else -> AppleContinuousCornerShape(cornerRadius)
    }
}

/**
 * Apple iOS 26 Inset Grouped 卡片表面修饰符（严格遵循 Apple HIG Liquid Glass 分层原则）：
 * - 内容层使用纯净的 Apple Secondary System Grouped Background（浅色纯白 / 深色 #1C1C1E），
 *   彻底摒弃内容层玻璃叠玻璃与彩色大面底染，让悬浮液态玻璃底栏成为真正的视觉焦点；
 * - 采用 Apple 连续超椭圆圆角 + 0.5dp 发丝精描边，零白边、零脏色、满帧 120Hz。
 */
@Composable
fun Modifier.liquidGlass(
    cornerRadius: Dp = AppleCorners.OuterCard,
    @Suppress("UNUSED_PARAMETER") tintColor: Color = Color.Unspecified,
    clip: Boolean = true
): Modifier {
    val isDark = isSystemInDarkTheme()
    val shape = remember(cornerRadius) { AppleCorners.shapeFor(cornerRadius) }
    val fillColor = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.085f)
    } else {
        Color(0xFF1C1C1E).copy(alpha = 0.055f)
    }

    return this
        .drawWithCache {
            val w = size.width
            val h = size.height
            val rPx = cornerRadius.toPx().coerceIn(0f, minOf(w, h) * 0.5f)
            val strokePx = 0.6.dp.toPx()
            val halfStroke = strokePx * 0.5f
            val fillPath = Path().apply {
                addAppleContinuousRectPath(w = w, h = h, cornerRadiusPx = rPx)
            }
            val borderPath = Path().apply {
                addAppleContinuousRectPath(
                    w = (w - strokePx).coerceAtLeast(0f),
                    h = (h - strokePx).coerceAtLeast(0f),
                    cornerRadiusPx = (rPx - halfStroke).coerceAtLeast(0f)
                )
            }
            onDrawBehind {
                drawPath(path = fillPath, color = fillColor)
                translate(left = halfStroke, top = halfStroke) {
                    drawPath(
                        path = borderPath,
                        color = borderColor,
                        style = Stroke(width = strokePx)
                    )
                }
            }
        }
        .then(if (clip) Modifier.clip(shape) else Modifier)
}

/**
 * LazyColumn / Column 内无缝拼接的 Inset Grouped 可拖拽单行表面修饰符（120Hz 零重组 iOS 极简浮卡）：
 * - 动画进度仅在 graphicsLayer / drawBehind 绘制阶段读取 .value，浮起与落位全程 0 次重组、0 次 Modifier 树变更；
 * - 交由 ReorderableItem 原生管理拖拽与归位期间 zIndex，彻底消除松手层级冲突与最后一帧闪烁；
 * - 单一弹簧进度连续驱动 1.025x 微浮起、连续圆角变形（0/22dp -> 16dp）、柔和扩散投影与中性发丝描边。
 */
@Composable
fun Modifier.groupedReorderCardRow(
    isFirst: Boolean,
    isLast: Boolean,
    isDragging: Boolean,
    dragAccentBorder: Color = Color.Transparent,
    cornerRadius: Dp = AppleCorners.SettingsCard
): Modifier {
    val isDark = isSystemInDarkTheme()
    val reducedMotion = rememberReducedMotionEnabled()
    val dragProgressState = animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = if (reducedMotion) {
            snap()
        } else {
            spring(dampingRatio = 0.82f, stiffness = 420f)
        },
        label = "reorder_card_drag_progress"
    )

    val normalFill = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    val dragFill = if (isDark) Color(0xFF2C2C2E).copy(alpha = 0.96f) else Color(0xFFFFFFFF).copy(alpha = 0.96f)
    val normalBorder = if (isDark) {
        Color.White.copy(alpha = 0.085f)
    } else {
        Color(0xFF1C1C1E).copy(alpha = 0.055f)
    }
    val dragHairlineBorder = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color(0xFF1C1C1E).copy(alpha = 0.065f)
    }
    val ambientShadow = if (isDark) {
        Color.Black.copy(alpha = 0.55f)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.14f)
    }
    val spotShadow = if (isDark) {
        Color.Black.copy(alpha = 0.68f)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.22f)
    }

    val restTopRadius = if (isFirst) cornerRadius else 0.dp
    val restBottomRadius = if (isLast) cornerRadius else 0.dp
    val dragCornerRadius = 18.dp
    val targetElevation = if (isDark) 18.dp else 14.dp
    val shadowShape = remember { AppleCorners.SettingsCardShape }

    return this
        .graphicsLayer {
            val p = dragProgressState.value.coerceIn(0f, 1f)
            val s = if (reducedMotion) 1f else 1f + 0.025f * p
            scaleX = s
            scaleY = s
            shadowElevation = (targetElevation * p).toPx()
            shape = shadowShape
            clip = false
            ambientShadowColor = ambientShadow
            spotShadowColor = spotShadow
        }
        .drawBehind {
            val p = dragProgressState.value.coerceIn(0f, 1f)
            val strokePx = 0.6.dp.toPx()
            val half = strokePx * 0.5f
            val w = size.width
            val h = size.height
            val maxR = minOf(w, h) * 0.5f
            val tr = lerpDp(restTopRadius, dragCornerRadius, p).toPx().coerceIn(0f, maxR)
            val br = lerpDp(restBottomRadius, dragCornerRadius, p).toPx().coerceIn(0f, maxR)

            val fillPath = Path().apply {
                addAppleContinuousRectPath(
                    w = w,
                    h = h,
                    topLeftRadiusPx = tr,
                    topRightRadiusPx = tr,
                    bottomRightRadiusPx = br,
                    bottomLeftRadiusPx = br
                )
            }
            drawPath(
                path = fillPath,
                color = lerpColor(normalFill, dragFill, p)
            )

            val restBorderAlpha = (1f - p).coerceIn(0f, 1f)
            if (restBorderAlpha > 0.01f) {
                val restOutlinePath = Path().apply {
                    addAppleContinuousOpenOutlinePath(
                        w = w,
                        h = h,
                        halfStroke = half,
                        isFirst = isFirst,
                        isLast = isLast,
                        topRadiusPx = tr,
                        bottomRadiusPx = br
                    )
                }
                drawPath(
                    path = restOutlinePath,
                    color = normalBorder.copy(alpha = normalBorder.alpha * restBorderAlpha),
                    style = Stroke(width = strokePx)
                )
            }

            if (p > 0.01f) {
                val fullFloatPath = Path().apply {
                    val innerW = (w - strokePx).coerceAtLeast(0f)
                    val innerH = (h - strokePx).coerceAtLeast(0f)
                    addAppleContinuousRectPath(
                        w = innerW,
                        h = innerH,
                        topLeftRadiusPx = (tr - half).coerceAtLeast(0f),
                        topRightRadiusPx = (tr - half).coerceAtLeast(0f),
                        bottomRightRadiusPx = (br - half).coerceAtLeast(0f),
                        bottomLeftRadiusPx = (br - half).coerceAtLeast(0f)
                    )
                }
                translate(left = half, top = half) {
                    drawPath(
                        path = fullFloatPath,
                        color = dragHairlineBorder.copy(alpha = dragHairlineBorder.alpha * p),
                        style = Stroke(width = strokePx)
                    )
                }
            }
        }
}

/**
 * 零布局占位的底部分隔发丝线（用于可拖拽排序列表行）：
 * 所有行（含末行）测量高度 100% 恒定，避免拖拽换位引起行高/容器高度突变导致底部文字跳动。
 */
@Composable
fun Modifier.drawReorderHairlineDivider(
    alphaProvider: () -> Float,
    startIndent: Dp = AppleCorners.SettingsDividerIndent,
    endIndent: Dp = 16.dp
): Modifier {
    val isDark = isSystemInDarkTheme()
    val baseColor = if (isDark) {
        Color.White.copy(alpha = 0.085f)
    } else {
        Color(0xFF1C1C1E).copy(alpha = 0.085f)
    }
    return this.drawWithContent {
        drawContent()
        val a = alphaProvider().coerceIn(0f, 1f)
        if (a > 0.01f) {
            val strokePx = 0.55.dp.toPx()
            val y = size.height - strokePx * 0.5f
            val startX = startIndent.toPx().coerceIn(0f, size.width)
            val endX = (size.width - endIndent.toPx()).coerceIn(startX, size.width)
            drawLine(
                color = baseColor.copy(alpha = baseColor.alpha * a),
                start = Offset(startX, y),
                end = Offset(endX, y),
                strokeWidth = strokePx
            )
        }
    }
}

/**
 * LazyColumn 虚拟化分组卡片单行背景修饰符（与 liquidGlass 视觉完全一致，且闭合多行四角圆弧描边）。
 */
@Composable
fun Modifier.groupedVirtualCardRow(
    isFirst: Boolean,
    isLast: Boolean,
    cornerRadius: Dp = AppleCorners.SettingsCard
): Modifier {
    val isDark = isSystemInDarkTheme()
    val fillColor = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.085f)
    } else {
        Color(0xFF1C1C1E).copy(alpha = 0.055f)
    }
    val clipShape = remember(isFirst, isLast, cornerRadius) {
        when {
            isFirst && isLast -> AppleCorners.shapeFor(cornerRadius)
            isFirst -> AppleContinuousCornerShape(
                topStartRadius = cornerRadius,
                topEndRadius = cornerRadius,
                bottomEndRadius = 0.dp,
                bottomStartRadius = 0.dp
            )
            isLast -> AppleContinuousCornerShape(
                topStartRadius = 0.dp,
                topEndRadius = 0.dp,
                bottomEndRadius = cornerRadius,
                bottomStartRadius = cornerRadius
            )
            else -> androidx.compose.ui.graphics.RectangleShape
        }
    }

    return this
        .drawBehind {
            val strokePx = 0.6.dp.toPx()
            val half = strokePx * 0.5f
            val w = size.width
            val h = size.height
            val maxR = minOf(w, h) * 0.5f
            val tr = if (isFirst) cornerRadius.toPx().coerceIn(0f, maxR) else 0f
            val br = if (isLast) cornerRadius.toPx().coerceIn(0f, maxR) else 0f

            val fillPath = Path().apply {
                addAppleContinuousRectPath(
                    w = w,
                    h = h,
                    topLeftRadiusPx = tr,
                    topRightRadiusPx = tr,
                    bottomRightRadiusPx = br,
                    bottomLeftRadiusPx = br
                )
            }
            drawPath(path = fillPath, color = fillColor)

            val outlinePath = Path().apply {
                addAppleContinuousOpenOutlinePath(
                    w = w,
                    h = h,
                    halfStroke = half,
                    isFirst = isFirst,
                    isLast = isLast,
                    topRadiusPx = tr,
                    bottomRadiusPx = br
                )
            }
            drawPath(
                path = outlinePath,
                color = borderColor,
                style = Stroke(width = strokePx)
            )
        }
        .clip(clipShape)
}

/**
 * 弹窗专用高可读性雾面液态玻璃修饰符（参考 compose-miuix-ui/miuix GlassDialogSurface 规范）：
 * - 相比普通列表卡片更高的近实心雾面底色（~98% 不透明度），彻底隔绝底层取件码与彩色卡片透字；
 * - 保留 Apple 连续圆角、柔和悬浮投影、顶部玻璃倒角柔光与 45° 斜角镜面描边，兼顾通透质感与极致清晰度。
 */
@Composable
fun Modifier.liquidGlassDialog(
    cornerRadius: Dp = AppleCorners.OuterCard
): Modifier {
    val isDark = isSystemInDarkTheme()
    val shape = remember(cornerRadius) { AppleCorners.shapeFor(cornerRadius) }

    // Apple iOS 26 Elevated Sheet / Alert 材质：浅色纯净纯白 / 深色 Apple Elevated #1C1C1E + 单道 0.6dp 精描边
    val fillColor = if (isDark) {
        Color(0xFF1C1C1E).copy(alpha = 0.985f)
    } else {
        Color(0xFFFFFFFF).copy(alpha = 0.985f)
    }
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color(0xFF1C1C1E).copy(alpha = 0.07f)
    }
    val shadowColor = remember(isDark) {
        if (isDark) Color.Black.copy(alpha = 0.60f) else Color(0xFF1C1C1E).copy(alpha = 0.16f)
    }

    return this
        .shadow(
            elevation = 20.dp,
            shape = shape,
            clip = false,
            ambientColor = shadowColor,
            spotColor = shadowColor
        )
        .drawWithCache {
            val w = size.width
            val h = size.height
            val rPx = cornerRadius.toPx().coerceIn(0f, minOf(w, h) * 0.5f)
            val strokePx = 0.65.dp.toPx()
            val halfStroke = strokePx * 0.5f
            val fillPath = Path().apply {
                addAppleContinuousRectPath(w = w, h = h, cornerRadiusPx = rPx)
            }
            val borderPath = Path().apply {
                addAppleContinuousRectPath(
                    w = (w - strokePx).coerceAtLeast(0f),
                    h = (h - strokePx).coerceAtLeast(0f),
                    cornerRadiusPx = (rPx - halfStroke).coerceAtLeast(0f)
                )
            }
            onDrawBehind {
                drawPath(path = fillPath, color = fillColor)
                translate(left = halfStroke, top = halfStroke) {
                    drawPath(
                        path = borderPath,
                        color = borderColor,
                        style = Stroke(width = strokePx)
                    )
                }
            }
        }
        .clip(shape)
}

/**
 * Apple iOS 原生发丝分割线（0.5dp，支持与左侧图标/正文对齐的起始缩进）
 */
@Composable
fun AppleInsetDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 0.dp,
    endIndent: Dp = 0.dp
) {
    val isDark = isSystemInDarkTheme()
    val separatorColor = if (isDark) {
        Color(0xFF545458).copy(alpha = 0.55f)
    } else {
        Color(0xFF3C3C43).copy(alpha = 0.12f)
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = startIndent, end = endIndent)
            .height(0.5.dp)
            .background(separatorColor)
    )
}

/**
 * 位图/海报专用硬件抗锯齿 Apple 连续圆角裁剪修饰符（避免部分 GPU 上 clipPath 模板裁剪产生 1px 锯齿）
 */
fun Modifier.clipAppleContinuous(cornerRadius: Dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithCache {
        val w = size.width
        val h = size.height
        val rPx = cornerRadius.toPx().coerceIn(0f, minOf(w, h) * 0.5f)
        val inverseMask = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(-4f, -4f, w + 4f, h + 4f))
            addAppleContinuousRectPath(w = w, h = h, cornerRadiusPx = rPx)
        }
        onDrawWithContent {
            drawContent()
            drawPath(path = inverseMask, color = Color.Black, blendMode = BlendMode.Clear)
        }
    }

/**
 * 应用图标专用硬件抗锯齿 iOS App Icon Squircle（r = 0.2237 * min(w, h)）裁剪修饰符
 */
fun Modifier.clipAppleIconSquircle(): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithCache {
        val w = size.width
        val h = size.height
        val rPx = minOf(w, h) * 0.2237f
        val inverseMask = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(-4f, -4f, w + 4f, h + 4f))
            addAppleContinuousRectPath(w = w, h = h, cornerRadiusPx = rPx)
        }
        onDrawWithContent {
            drawContent()
            drawPath(path = inverseMask, color = Color.Black, blendMode = BlendMode.Clear)
        }
    }

/**
 * Apple iOS 原生分组底色画布（浅色 #F2F2F7 systemGroupedBackground / 深色 #000000 OLED 纯黑）：
 * 消除杂乱彩色背景光斑，让内容层级与底部悬浮液态玻璃导航栏形成鲜明的前后景分离。
 */
@Composable
fun LiquidGlassBackdrop(
    seasonalThemeType: io.github.mashirojkb.pickupcode.ui.components.SeasonalThemeType =
        io.github.mashirojkb.pickupcode.ui.components.SeasonalThemeType.NONE,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val seasonalPalette = io.github.mashirojkb.pickupcode.ui.components.SeasonalThemeRegistry.paletteOf(seasonalThemeType)
    val baseBg = when {
        seasonalPalette != null && isDark -> seasonalPalette.darkBackground
        seasonalPalette != null -> seasonalPalette.lightBackground
        isDark -> Color(0xFF000000)
        else -> Color(0xFFF2F2F7)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        content()
    }
}

/**
 * 悬浮液态玻璃实时背景采集状态（供根容器与底部悬浮液态玻璃底栏/胶囊共享，零循环依赖）
 */
@Stable
class LiquidGlassBackdropState(
    val layer: GraphicsLayer
) {
    var hostRootOrigin by mutableStateOf(Offset.Zero)
    var hostCoordinates by mutableStateOf<LayoutCoordinates?>(null)
    var drawInvalidationProvider: () -> Unit = {}

    /**
     * 计算子玻璃表面相对于背景录制宿主的本地偏移：
     * 优先使用 LayoutCoordinates.localPositionOf，确保外层景深平移/缩放动画期间
     * 两者共同祖先变换精确抵消，彻底杜绝返回动画结束瞬间折射坐标跳变。
     */
    fun relativeOffsetOf(
        childCoordinates: LayoutCoordinates?,
        fallbackRootOrigin: Offset
    ): Offset {
        val host = hostCoordinates
        if (host != null && childCoordinates != null && host.isAttached && childCoordinates.isAttached) {
            return host.localPositionOf(childCoordinates, Offset.Zero)
        }
        return Offset(
            x = fallbackRootOrigin.x - hostRootOrigin.x,
            y = fallbackRootOrigin.y - hostRootOrigin.y
        )
    }
}

val LocalLiquidGlassBackdropState = staticCompositionLocalOf<LiquidGlassBackdropState?> { null }

/**
 * 响应 Android 系统「移除动画」（Settings.Global.ANIMATOR_DURATION_SCALE == 0f）无障碍偏好：
 * 对自研 withFrameNanos 物理弹簧及弹性缩放动效提供减动效开关（Apple HIG Accessibility › Cognitive / Motion）。
 */
@Composable
fun rememberReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}

/**
 * 完整复刻 FlClash（prism_ui/shaders/liquid_glass.frag）7 层光学物理模型的 Android 13+ AGSL 着色器：
 * 1. 双向边缘折射：uRefraction > 0 为常规玻璃面板圆弧内折；uRefraction < 0 为抬起水滴透镜外拉放大；
 * 2. 边缘色散（Chromatic Dispersion）：距边 10dp 内沿法线镜像 normal.yx 将 R/B 通道错位采样；
 * 3. 背景自适应对比度增厚（Adaptive Clash Contrast）：5 点采样背景亮度，明暗反差过大时自动推厚玻璃底色；
 * 4. 色彩饱和度与光学亮度增益 + 透镜两端微压暗（uEndShade）；
 * 5. 非均匀边缘镜面高光：按 normal.y 高次幂向圆角两端衰减，采用 Screen + Add 混合防浅底死白环；
 * 6. 极细背景压暗外描边（0.67dp，压暗真实背景而非贴死黑框）；
 * 7. 触控指尖光晕：高斯衰减光斑 + uGlowWash 整片漫射，松手时半径扩大淡出。
 */
private const val LIQUID_GLASS_AGSL_SOURCE = """
uniform shader uContent;
uniform float2 uSize;
uniform float uRadius;
uniform float uBevel;
uniform float uRefraction;
uniform float uDispersion;
uniform float uSaturation;
uniform float uBrightness;
uniform float4 uTint;
uniform float uContrast;
uniform float uRimStrength;
uniform float uRimWidth;
uniform float uRimTail;
uniform float uRimFocus;
uniform float uRimAdded;
uniform float uEndShade;
uniform float uLineWidth;
uniform float uHairline;
uniform float uHairlineSide;
uniform float2 uGlowCenter;
uniform float uGlowStrength;
uniform float uGlowRadius;
uniform float uGlowWash;

float sdRoundedBox(float2 p, float2 halfSize, float r) {
    float2 q = abs(p) - halfSize + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float2 roundedBoxNormal(float2 p, float2 halfSize, float r) {
    float2 q = abs(p) - halfSize + r;
    float2 n = (q.x > 0.0 && q.y > 0.0)
        ? normalize(q)
        : ((q.x > q.y) ? float2(1.0, 0.0) : float2(0.0, 1.0));
    return n * float2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0);
}

half4 sampleClamped(float2 pos) {
    float2 safeMax = max(uSize - float2(0.5), float2(0.5));
    return uContent.eval(clamp(pos, float2(0.5), safeMax));
}

half4 main(float2 fragCoord) {
    float2 halfSize = uSize * 0.5;
    float halfMinor = max(min(halfSize.x, halfSize.y), 1.0);
    float radius = clamp(uRadius, 1.0, halfMinor);
    float2 centered = fragCoord - halfSize;

    float dist = sdRoundedBox(centered, halfSize, radius);
    float inset = max(-dist, 0.0);
    float2 normal = roundedBoxNormal(centered, halfSize, radius);

    // 1. 双向边缘折射（普通面板内折 vs 抬起水滴透镜外拉放大）
    bool isLens = uRefraction < 0.0;
    float bevel = max(min(uBevel, halfMinor * 0.55), 1.0);
    float rise = 1.0 - clamp(inset / bevel, 0.0, 1.0);
    float2 shift = float2(0.0);
    if (isLens) {
        shift = normal * (-uRefraction)
            * smoothstep(0.0, bevel, inset)
            * (1.0 - smoothstep(bevel, halfMinor, inset));
    } else if (uRefraction > 0.001) {
        float depth = min(uRefraction, halfMinor) * (1.0 - sqrt(max(1.0 - rise * rise, 0.0)));
        shift = -normal * depth;
    }

    float2 refractedPos = fragCoord + shift;
    half4 base = sampleClamped(refractedPos);

    // 2. 边缘色散（R/B 通道沿 normal.yx 错位采样，复刻 prism_ui 棱边彩边）
    float partReach = max(uLineWidth * 14.5, bevel * 1.15);
    float partHold = partReach * 0.70;
    if (uDispersion > 0.01 && inset < partReach) {
        float falloff = 1.0 - smoothstep(partHold, partReach, inset);
        float2 part = normal.yx * (0.5 * uDispersion)
            * (0.6 + 0.4 * abs(normal.y) * max(1.0 - inset / max(partHold, 1.0), 0.0))
            * falloff;
        half4 rSample = sampleClamped(refractedPos + part);
        half4 bSample = sampleClamped(refractedPos - part);
        base = half4(rSample.r, base.g, bSample.b, max(base.a, max(rSample.a, bSample.a)));
    }

    // 3. 色彩饱和度与光学亮度增益 + 透镜圆端微压暗
    float alpha = max(float(base.a), 0.001);
    float3 color = float3(base.rgb) / alpha;
    float3 kLuma = float3(0.2126, 0.7152, 0.0722);
    color = mix(float3(dot(color, kLuma)), color, uSaturation) * uBrightness;
    if (uEndShade > 0.001) {
        float endDecay = max(uLineWidth * 4.5, 2.0);
        color *= 1.0 - uEndShade * abs(normal.x) * exp(-inset / endDecay);
    }

    // 4. 背景自适应对比度增厚（5 点采样背景亮度防明暗反差糊字）
    float clash = 0.0;
    if (abs(uContrast) > 0.001) {
        half4 b0 = sampleClamped(halfSize);
        half4 b1 = sampleClamped(halfSize * float2(0.4, 0.6));
        half4 b2 = sampleClamped(halfSize * float2(1.6, 0.6));
        half4 b3 = sampleClamped(halfSize * float2(0.4, 1.4));
        half4 b4 = sampleClamped(halfSize * float2(1.6, 1.4));
        float4 behind = (float4(b0) + float4(b1) + float4(b2) + float4(b3) + float4(b4)) * 0.2;
        float behindLuma = dot(behind.rgb / max(behind.a, 0.001), kLuma);
        float tintLuma = dot(uTint.rgb, kLuma);
        clash = clamp((sign(uContrast) * (tintLuma - behindLuma) - 0.3) / 0.5, 0.0, 1.0);
    }
    float cover = clamp(uTint.a + (1.0 - uTint.a) * clash * abs(uContrast), 0.0, 1.0);
    float coverage = alpha * (1.0 - cover) + cover;
    float3 glass = color * alpha * (1.0 - cover) + uTint.rgb * cover;

    // 5. 非均匀镜面高光（Screen + Add 混合，沿圆角两端按高次幂衰减）
    float kLine = max(uLineWidth, 0.75);
    if (uRimStrength > 0.001) {
        float within = max(inset - kLine, 0.0);
        float facing;
        if (isLens) {
            facing = smoothstep(0.65, 0.95, abs(normal.y));
        } else {
            float rise2 = normal.y * normal.y;
            float rise4 = rise2 * rise2;
            float rise16 = rise4 * rise4 * rise4 * rise4;
            facing = mix(rise2, 0.5 * rise2 * abs(normal.y) * (1.0 + rise16), uRimFocus);
        }
        float band = clamp(1.0 - within / max(uRimWidth, 1.0), 0.0, 1.0);
        float tail = clamp(1.0 - within / max(uRimWidth * 3.5, 1.0), 0.0, 1.0);
        float shine = min(uRimStrength * facing * mix(band, tail, uRimTail), 1.0);
        glass += (float3(coverage) - (1.0 - uRimAdded) * glass) * shine;
    }

    // 6. 极细背景压暗外描边（0.67dp，压暗真实底色而非死黑边框）
    float line = clamp((kLine - inset) + 0.5, 0.0, 1.0);
    float across = abs(normal.x);
    float darken = mix(uHairline, uHairlineSide, across * across * across);
    if ((uHairline > 0.001 || uHairlineSide > 0.001) && line > 0.0) {
        half4 under = sampleClamped(fragCoord);
        float3 underRgb = float3(under.rgb);
        float underA = float(under.a);
        float3 dark = max(underRgb - 0.298 * underA, 0.22 * underRgb);
        glass = mix(glass, mix(underRgb, dark, darken), line);
        coverage = mix(coverage, underA, line);
    }

    // 7. 触控指尖光晕 + 整片漫射
    if (uGlowStrength > 0.001) {
        float2 toGlow = fragCoord - uGlowCenter;
        float r2 = max(uGlowRadius * uGlowRadius, 1.0);
        glass += float3(uGlowStrength * coverage * mix(exp(-dot(toGlow, toGlow) / r2), 1.0, uGlowWash));
    }

    glass = clamp(glass, float3(0.0), float3(coverage));
    return half4(half3(glass), half(coverage));
}
"""

/**
 * 构建 Android 13+ AGSL 液态玻璃 RenderEffect（供悬浮底栏、抬起水滴透镜与透镜内放大内容共用）
 */
internal fun createLiquidGlassRenderEffect(
    shader: RuntimeShader?,
    blurEffect: AndroidRenderEffect?,
    widthPx: Float,
    heightPx: Float,
    radiusPx: Float,
    bevelPx: Float,
    refractionPx: Float,
    dispersionPx: Float,
    saturation: Float,
    brightness: Float,
    tint: Color,
    contrast: Float,
    rimStrength: Float,
    rimWidthPx: Float,
    rimTail: Float,
    rimFocus: Float,
    rimAdded: Float,
    endShade: Float,
    lineWidthPx: Float,
    hairline: Float,
    hairlineSide: Float,
    glowCenter: Offset = Offset.Unspecified,
    glowStrength: Float = 0f,
    glowRadiusPx: Float = 1f,
    glowWash: Float = 0.7f
): androidx.compose.ui.graphics.RenderEffect? {
    if (widthPx <= 0f || heightPx <= 0f) return null
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && shader != null) {
        return runCatching {
            val effRadius = minOf(radiusPx, minOf(widthPx, heightPx) * 0.5f)
            shader.setFloatUniform("uSize", widthPx, heightPx)
            shader.setFloatUniform("uRadius", effRadius)
            shader.setFloatUniform("uBevel", bevelPx)
            shader.setFloatUniform("uRefraction", refractionPx)
            shader.setFloatUniform("uDispersion", dispersionPx)
            shader.setFloatUniform("uSaturation", saturation)
            shader.setFloatUniform("uBrightness", brightness)
            shader.setFloatUniform("uTint", tint.red, tint.green, tint.blue, tint.alpha)
            shader.setFloatUniform("uContrast", contrast)
            shader.setFloatUniform("uRimStrength", rimStrength)
            shader.setFloatUniform("uRimWidth", rimWidthPx)
            shader.setFloatUniform("uRimTail", rimTail)
            shader.setFloatUniform("uRimFocus", rimFocus)
            shader.setFloatUniform("uRimAdded", rimAdded)
            shader.setFloatUniform("uEndShade", endShade)
            shader.setFloatUniform("uLineWidth", lineWidthPx)
            shader.setFloatUniform("uHairline", hairline)
            shader.setFloatUniform("uHairlineSide", hairlineSide)
            val gx = if (glowCenter == Offset.Unspecified) widthPx * 0.5f else glowCenter.x
            val gy = if (glowCenter == Offset.Unspecified) heightPx * 0.5f else glowCenter.y
            shader.setFloatUniform("uGlowCenter", gx, gy)
            shader.setFloatUniform("uGlowStrength", glowStrength.coerceIn(0f, 0.22f))
            shader.setFloatUniform("uGlowRadius", glowRadiusPx.coerceAtLeast(1f))
            shader.setFloatUniform("uGlowWash", glowWash.coerceIn(0f, 1f))

            val shaderEffect = AndroidRenderEffect.createRuntimeShaderEffect(shader, "uContent")
            val finalEffect = if (blurEffect != null) {
                AndroidRenderEffect.createChainEffect(shaderEffect, blurEffect)
            } else {
                shaderEffect
            }
            finalEffect.asComposeRenderEffect()
        }.getOrNull()
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurEffect != null) {
        return runCatching { blurEffect.asComposeRenderEffect() }.getOrNull()
    }
    return null
}

/**
 * 创建新的 AGSL RuntimeShader 实例（每个独立玻璃面板/透镜持有一个实例，避免 uniform 串扰）
 */
@Composable
internal fun rememberLiquidGlassRuntimeShader(): RuntimeShader? = remember {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching { RuntimeShader(LIQUID_GLASS_AGSL_SOURCE) }.getOrNull()
    } else {
        null
    }
}

/**
 * 悬浮实时光学液态玻璃容器（用于底部悬浮导航栏、操作胶囊与轻提示）：
 * - Android 13+：实时采集下方内容层 -> GPU 高斯雾面 -> 完整 7 层 AGSL 光学折射/色散/自适应对比度/镜面高光/触控光晕；
 * - Android 12：实时采集下方内容层 -> GPU 原生 RenderEffect 高斯磨砂 + 光学镜面描边；
 * - Android 10~11：高通透多段光学渐变磨砂 + 镜面高光描边，确保全版本 120Hz 流畅无崩溃。
 */
@Composable
fun FloatingLiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = AppleCorners.Pill,
    glowOverlay: (DrawScope.() -> Unit)? = null,
    elevation: Dp = 14.dp,
    clipContent: Boolean = true,
    backdropRecorder: GraphicsLayer? = null,
    forceOpaqueFallback: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val density = LocalDensity.current
    val backdropState = LocalLiquidGlassBackdropState.current
    val useOpaqueFallback = forceOpaqueFallback || LocalElderMode.current.enabled
    val shape = remember(cornerRadius) { AppleCorners.shapeFor(cornerRadius) }

    var surfaceRootOrigin by remember { mutableStateOf(Offset.Zero) }
    var surfaceCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var surfaceSizePx by remember { mutableStateOf(IntSize.Zero) }

    val agslShader = rememberLiquidGlassRuntimeShader()

    val shadowColor = if (isDark) {
        Color.Black.copy(alpha = 0.50f)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.14f)
    }

    val blurPx = with(density) { 14.dp.toPx() }
    val cornerPx = with(density) { cornerRadius.toPx() }
    val bevelPx = with(density) { 20.dp.toPx() }
    val refractionPx = with(density) { 28.dp.toPx() }
    val dispersionPx = with(density) { 1.6.dp.toPx() }
    val rimWidthPx = with(density) { 1.3.dp.toPx() }
    val lineWidthPx = with(density) { 0.67.dp.toPx() }

    val hardwareBlurEffect = remember(blurPx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                AndroidRenderEffect.createBlurEffect(
                    blurPx,
                    blurPx,
                    AndroidShader.TileMode.CLAMP
                )
            }.getOrNull()
        } else {
            null
        }
    }

    // 静态缓存底栏 14dp 模糊 + AGSL 着色器管线，仅在尺寸或深浅主题变化时重建，确保交互回弹全程零 GPU 管线失效
    val composeRenderEffect = remember(
        agslShader,
        hardwareBlurEffect,
        surfaceSizePx,
        isDark,
        cornerPx
    ) {
        if (backdropState == null || surfaceSizePx.width <= 0 || surfaceSizePx.height <= 0) {
            null
        } else {
            createLiquidGlassRenderEffect(
                shader = agslShader,
                blurEffect = hardwareBlurEffect,
                widthPx = surfaceSizePx.width.toFloat(),
                heightPx = surfaceSizePx.height.toFloat(),
                radiusPx = cornerPx,
                bevelPx = bevelPx,
                refractionPx = refractionPx,
                dispersionPx = dispersionPx,
                saturation = if (isDark) 1.925f else 2.08f,
                brightness = if (isDark) 1.04f else 1.0f,
                tint = if (isDark) Color(0x7A212533) else Color(0x93F4F4F4),
                contrast = if (isDark) -0.4f else 0.4f,
                rimStrength = if (isDark) 0.35f else 0.60f,
                rimWidthPx = rimWidthPx,
                rimTail = 0.17f,
                rimFocus = 0f,
                rimAdded = 0.38f,
                endShade = 0f,
                lineWidthPx = lineWidthPx,
                hairline = if (isDark) 0.08f else 0.35f,
                hairlineSide = if (isDark) 0.08f else 0.35f
            )
        }
    }

    val fallbackSurfaceBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF282D3B).copy(alpha = 0.88f),
                    Color(0xFF1B1F2A).copy(alpha = 0.84f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color(0xFFFFFFFF).copy(alpha = 0.86f),
                    Color(0xFFF3F6FC).copy(alpha = 0.82f)
                )
            )
        }
    }

    val blurTintOverlay = remember(isDark) {
        if (isDark) Color(0xFF202532).copy(alpha = 0.54f) else Color.White.copy(alpha = 0.56f)
    }

    val outerSpecularBorderBrush = remember(isDark, agslShader) {
        val usingAgsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && agslShader != null
        if (isDark) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (usingAgsl) 0.18f else 0.30f),
                    Color.White.copy(alpha = 0.05f),
                    Color.White.copy(alpha = if (usingAgsl) 0.10f else 0.16f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (usingAgsl) 0.55f else 0.96f),
                    Color(0xFFCBD5E1).copy(alpha = 0.22f),
                    Color.White.copy(alpha = if (usingAgsl) 0.36f else 0.72f)
                )
            )
        }
    }

    val hasAgsl = !useOpaqueFallback &&
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        agslShader != null &&
        composeRenderEffect != null
    val hasLiveBlur = !useOpaqueFallback &&
        backdropState != null &&
        surfaceSizePx.width > 0 &&
        surfaceSizePx.height > 0 &&
        composeRenderEffect != null

    val opaqueFallbackBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(listOf(Color(0xF51C1C1E), Color(0xF518181A)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFAFFFFFF), Color(0xF7F7F7FA)))
        }
    }
    val opaqueFallbackBorder = remember(isDark) {
        if (isDark) Color.White.copy(alpha = 0.18f) else Color(0xFF1C1C1E).copy(alpha = 0.12f)
    }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                surfaceCoordinates = coords
                surfaceRootOrigin = coords.positionInRoot()
                surfaceSizePx = coords.size
            }
            .shadow(
                elevation = elevation,
                shape = shape,
                clip = false,
                ambientColor = shadowColor,
                spotColor = shadowColor
            )
    ) {
        // 玻璃底层（可选同步录制至 backdropRecorder，供上方抬起的水滴透镜二次折射）
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (backdropRecorder != null) {
                        Modifier.drawWithCache {
                            onDrawWithContent {
                                backdropRecorder.record {
                                    this@onDrawWithContent.drawContent()
                                }
                                drawLayer(backdropRecorder)
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            // 实时光学玻璃背景层（与前景图标/文字解耦，保证前景 100% 锐利无模糊）
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(
                        if (useOpaqueFallback) {
                            Modifier
                                .clip(shape)
                                .background(brush = opaqueFallbackBrush, shape = shape)
                                .border(width = 1.dp, color = opaqueFallbackBorder, shape = shape)
                        } else if (hasLiveBlur) {
                            Modifier
                                .graphicsLayer {
                                    clip = true
                                    this.shape = shape
                                    renderEffect = composeRenderEffect
                                }
                                .drawBehind {
                                    backdropState.drawInvalidationProvider()
                                    val relative = backdropState.relativeOffsetOf(
                                        childCoordinates = surfaceCoordinates,
                                        fallbackRootOrigin = surfaceRootOrigin
                                    )
                                    translate(left = -relative.x, top = -relative.y) {
                                        drawLayer(backdropState.layer)
                                    }
                                }
                        } else {
                            Modifier
                                .clip(shape)
                                .background(brush = fallbackSurfaceBrush, shape = shape)
                        }
                    )
            )

            // 精细光学镜面描边叠加层
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val rPx = cornerRadius.toPx().coerceIn(0f, minOf(w, h) * 0.5f)
                        val strokePx = (if (hasAgsl) 0.55.dp else 1.0.dp).toPx()
                        val halfStroke = strokePx * 0.5f
                        val borderPath = Path().apply {
                            addAppleContinuousRectPath(
                                w = (w - strokePx).coerceAtLeast(0f),
                                h = (h - strokePx).coerceAtLeast(0f),
                                cornerRadiusPx = (rPx - halfStroke).coerceAtLeast(0f)
                            )
                        }
                        onDrawBehind {
                            if (hasLiveBlur && !hasAgsl) {
                                drawRoundRect(
                                    color = blurTintOverlay,
                                    cornerRadius = CornerRadius(rPx, rPx)
                                )
                            }
                            translate(left = halfStroke, top = halfStroke) {
                                drawPath(
                                    path = borderPath,
                                    brush = outerSpecularBorderBrush,
                                    style = Stroke(width = strokePx)
                                )
                            }
                        }
                    }
                    .clip(shape)
            )
        }

        // 独立绘制阶段触控光晕层（不触发底层模糊重录，120Hz 零重组开销）
        if (glowOverlay != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(shape)
                    .drawBehind { glowOverlay() }
            )
        }

        // 锐利前景内容层（底栏传 clipContent=false 允许抬起的水滴透镜自然溢出上下边缘）
        Box(
            modifier = if (clipContent) Modifier.clip(shape) else Modifier,
            content = content
        )
    }
}

/**
 * 与主界面 1:1 同源的顶部 & 底部柔和渐隐边缘过渡（Apple HIG Scroll Edge Effect）：
 * 通过 Offscreen + DstIn 非线性渐变遮罩消除上下硬切边，滚动时内容自然淡入系统栏与底缘。
 */
fun Modifier.scrollEdgeFade(
    topFadeHeight: Dp,
    bottomFadeHeight: Dp,
    topClearRatio: Float = 0.42f
): Modifier = this
    .graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
    }
    .drawWithCache {
        val topEndPx = topFadeHeight.toPx().coerceIn(0f, size.height * 0.45f)
        val topBrush = if (topEndPx > 1f) {
            val clearStop = topClearRatio.coerceIn(0f, 0.78f)
            val midStop1 = (clearStop + (1f - clearStop) * 0.35f).coerceIn(clearStop, 0.99f)
            val midStop2 = (clearStop + (1f - clearStop) * 0.72f).coerceIn(midStop1, 0.995f)
            Brush.verticalGradient(
                0f to Color.Transparent,
                clearStop to Color.Transparent,
                midStop1 to Color.Black.copy(alpha = 0.28f),
                midStop2 to Color.Black.copy(alpha = 0.78f),
                1f to Color.Black,
                startY = 0f,
                endY = topEndPx
            )
        } else {
            null
        }
        val bottomHeightPx = bottomFadeHeight.toPx().coerceIn(0f, size.height * 0.45f)
        val bottomBrush = if (bottomHeightPx > 1f && size.height > bottomHeightPx) {
            val bottomStartY = size.height - bottomHeightPx
            Brush.verticalGradient(
                0f to Color.Black,
                0.28f to Color.Black.copy(alpha = 0.76f),
                0.74f to Color.Black.copy(alpha = 0.24f),
                1f to Color.Transparent,
                startY = bottomStartY,
                endY = size.height
            )
        } else {
            null
        }
        onDrawWithContent {
            drawContent()
            if (topBrush != null) {
                drawRect(
                    brush = topBrush,
                    topLeft = Offset.Zero,
                    size = Size(size.width, topEndPx),
                    blendMode = BlendMode.DstIn
                )
            }
            if (bottomBrush != null) {
                drawRect(
                    brush = bottomBrush,
                    topLeft = Offset(0f, size.height - bottomHeightPx),
                    size = Size(size.width, bottomHeightPx),
                    blendMode = BlendMode.DstIn
                )
            }
        }
    }

/**
 * 横向滚动列表左右边缘柔和渐隐（Apple HIG Scroll Edge Effect）：
 * 仅在传入的 start/end 宽度 > 0 时绘制对应侧渐隐，消除横向芯片栏边缘硬裁切。
 */
fun Modifier.horizontalScrollEdgeFade(
    startFadeWidth: Dp,
    endFadeWidth: Dp
): Modifier = this
    .graphicsLayer {
        compositingStrategy = CompositingStrategy.Offscreen
    }
    .drawWithCache {
        val startPx = startFadeWidth.toPx().coerceIn(0f, size.width * 0.35f)
        val endPx = endFadeWidth.toPx().coerceIn(0f, size.width * 0.35f)
        val startBrush = if (startPx > 1f) {
            Brush.horizontalGradient(
                0f to Color.Transparent,
                0.35f to Color.Black.copy(alpha = 0.32f),
                0.78f to Color.Black.copy(alpha = 0.85f),
                1f to Color.Black,
                startX = 0f,
                endX = startPx
            )
        } else {
            null
        }
        val endBrush = if (endPx > 1f && size.width > endPx) {
            val endStartX = size.width - endPx
            Brush.horizontalGradient(
                0f to Color.Black,
                0.22f to Color.Black.copy(alpha = 0.85f),
                0.65f to Color.Black.copy(alpha = 0.32f),
                1f to Color.Transparent,
                startX = endStartX,
                endX = size.width
            )
        } else {
            null
        }
        onDrawWithContent {
            drawContent()
            if (startBrush != null) {
                drawRect(
                    brush = startBrush,
                    topLeft = Offset.Zero,
                    size = Size(startPx, size.height),
                    blendMode = BlendMode.DstIn
                )
            }
            if (endBrush != null) {
                drawRect(
                    brush = endBrush,
                    topLeft = Offset(size.width - endPx, 0f),
                    size = Size(endPx, size.height),
                    blendMode = BlendMode.DstIn
                )
            }
        }
    }
