package com.example.pickupcode.ui.theme

import android.graphics.Path as AndroidPath
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader as AndroidShader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Apple 连续圆角（iOS CALayerCornerCurve.continuous / G2 曲率平滑超椭圆）通用形状：
 * - 当圆角半径 r <= min(w, h) / 2 / 1.52866 时，严格采用 iOS 原生三段三次贝塞尔连续曲线；
 * - 当圆角趋近短边一半时平滑过渡至标准半圆胶囊（零自交、零折角），兼顾卡片、按钮与胶囊。
 */
@Immutable
class AppleContinuousCornerShape(
    val cornerRadius: Dp
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) {
            return Outline.Rectangle(androidx.compose.ui.geometry.Rect(0f, 0f, w, h))
        }
        val halfMin = minOf(w, h) * 0.5f
        val rPx = with(density) { cornerRadius.toPx() }.coerceAtLeast(0f)
        if (rPx <= 0.01f) {
            return Outline.Rectangle(androidx.compose.ui.geometry.Rect(0f, 0f, w, h))
        }
        if (rPx >= halfMin * 0.99f) {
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
        val path = Path().apply {
            addAppleContinuousRectPath(w = w, h = h, cornerRadiusPx = rPx)
        }
        return Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        return other is AppleContinuousCornerShape && cornerRadius == other.cornerRadius
    }

    override fun hashCode(): Int = cornerRadius.hashCode()
}

/**
 * 在 Compose [Path] 上绘制严格对齐 iOS 原生连续曲率（CALayerCornerCurve.continuous）的圆角矩形路径
 */
fun Path.addAppleContinuousRectPath(w: Float, h: Float, cornerRadiusPx: Float) {
    val halfMin = minOf(w, h) * 0.5f
    val r = cornerRadiusPx.coerceIn(0f, halfMin)
    if (r <= 0.01f) {
        addRect(androidx.compose.ui.geometry.Rect(0f, 0f, w, h))
        return
    }

    // Apple 原生连续圆角延伸系数 p = 1.52866483 * r；当延伸超过短边一半时平滑向标准圆弧收敛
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

    moveTo(p, 0f)
    lineTo(w - p, 0f)

    // 右上角（3 段 G2 连续曲线）
    cubicTo(w - a, 0f, w - b, 0f, w - c, d)
    cubicTo(w - e, f, w - f, e, w - d, c)
    cubicTo(w, b, w, a, w, p)

    lineTo(w, h - p)

    // 右下角
    cubicTo(w, h - a, w, h - b, w - d, h - c)
    cubicTo(w - f, h - e, w - e, h - f, w - c, h - d)
    cubicTo(w - b, h, w - a, h, w - p, h)

    lineTo(p, h)

    // 左下角
    cubicTo(a, h, b, h, c, h - d)
    cubicTo(e, h - f, f, h - e, d, h - c)
    cubicTo(0f, h - b, 0f, h - a, 0f, h - p)

    lineTo(0f, p)

    // 左上角
    cubicTo(0f, a, 0f, b, d, c)
    cubicTo(f, e, e, f, c, d)
    cubicTo(b, 0f, a, 0f, p, 0f)

    close()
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
 * Apple Concentric & Continuous Corners 圆角规范（全局统一单例缓存，零重组开销）
 */
object AppleCorners {
    val OuterCard = 24.dp
    val InnerCard = 16.dp
    val SmallElement = 12.dp
    val MicroElement = 8.dp
    val Pill = 999.dp

    val OuterCardShape: Shape = AppleContinuousCornerShape(OuterCard)
    val InnerCardShape: Shape = AppleContinuousCornerShape(InnerCard)
    val SmallElementShape: Shape = AppleContinuousCornerShape(SmallElement)
    val MicroElementShape: Shape = AppleContinuousCornerShape(MicroElement)
    val PillShape: Shape = RoundedCornerShape(Pill)

    fun shapeFor(cornerRadius: Dp): Shape = when (cornerRadius) {
        OuterCard -> OuterCardShape
        InnerCard -> InnerCardShape
        SmallElement -> SmallElementShape
        MicroElement -> MicroElementShape
        Pill -> PillShape
        else -> AppleContinuousCornerShape(cornerRadius)
    }
}

/**
 * 120Hz 高帧率优化版液态玻璃（Liquid Glass）修饰符
 *
 * 采用预缓存 Apple 连续圆角 Shape 与 Brush，移除滚动列表中的重度离屏阴影与实时模糊开销，确保 120 帧丝滑滚动。
 */
@Composable
fun Modifier.liquidGlass(
    cornerRadius: Dp = AppleCorners.OuterCard,
    tintColor: Color = Color.Unspecified
): Modifier {
    val isDark = isSystemInDarkTheme()
    val shape = remember(cornerRadius) { AppleCorners.shapeFor(cornerRadius) }

    val surfaceBrush = remember(isDark, tintColor) {
        val topSurface = if (isDark) {
            Color(0xFF232734).copy(alpha = 0.86f)
        } else {
            Color(0xFFFFFFFF).copy(alpha = 0.88f)
        }

        val bottomSurface = if (isDark) {
            Color(0xFF181B24).copy(alpha = 0.80f)
        } else {
            Color(0xFFF6F9FF).copy(alpha = 0.82f)
        }

        val colors = if (tintColor != Color.Unspecified) {
            listOf(
                tintColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                topSurface,
                bottomSurface
            )
        } else {
            listOf(topSurface, bottomSurface)
        }
        Brush.verticalGradient(colors = colors)
    }

    val borderBrush = remember(isDark, tintColor) {
        val topSpecularBorder = if (tintColor != Color.Unspecified) {
            // 有色渐变卡片顶部边框与主题色柔和融合，避免高不透明白线形成白条
            tintColor.copy(alpha = if (isDark) 0.30f else 0.18f)
        } else if (isDark) {
            Color.White.copy(alpha = 0.24f)
        } else {
            Color.White.copy(alpha = 0.94f)
        }
        val bottomRefractionBorder = if (isDark) {
            Color.White.copy(alpha = 0.08f)
        } else {
            Color(0xFFCBD5E1).copy(alpha = 0.46f)
        }
        Brush.verticalGradient(listOf(topSpecularBorder, bottomRefractionBorder))
    }

    val outerHairlineColor = remember(isDark) {
        if (isDark) Color.Black.copy(alpha = 0.22f) else Color(0xFF0F172A).copy(alpha = 0.045f)
    }

    return this
        .drawWithCache {
            val w = size.width
            val h = size.height
            val rPx = cornerRadius.toPx().coerceIn(0f, minOf(w, h) * 0.5f)
            val strokePx = 0.85.dp.toPx()
            val halfStroke = strokePx * 0.5f
            val hairlinePx = 0.5.dp.toPx()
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
                drawPath(path = fillPath, brush = surfaceBrush)
                drawPath(
                    path = fillPath,
                    color = outerHairlineColor,
                    style = Stroke(width = hairlinePx)
                )
                translate(left = halfStroke, top = halfStroke) {
                    drawPath(
                        path = borderPath,
                        brush = borderBrush,
                        style = Stroke(width = strokePx)
                    )
                }
            }
        }
        .clip(shape)
}

/**
 * 内部子卡片专用高帧率液态玻璃修饰符（16.dp 同心嵌套圆角）
 */
@Composable
fun Modifier.liquidGlassInnerCard(
    cornerRadius: Dp = AppleCorners.InnerCard,
    accentTint: Color = Color.Unspecified
): Modifier {
    val isDark = isSystemInDarkTheme()
    val shape = remember(cornerRadius) { AppleCorners.shapeFor(cornerRadius) }

    val surfaceBrush = remember(isDark, accentTint) {
        val topFill = if (isDark) {
            Color(0xFF2D3140).copy(alpha = 0.78f)
        } else {
            Color.White.copy(alpha = 0.92f)
        }
        val bottomFill = if (isDark) {
            Color(0xFF232633).copy(alpha = 0.72f)
        } else {
            Color(0xFFF8FAFC).copy(alpha = 0.85f)
        }

        val colors = if (accentTint != Color.Unspecified) {
            listOf(
                accentTint.copy(alpha = if (isDark) 0.14f else 0.08f),
                topFill,
                bottomFill
            )
        } else {
            listOf(topFill, bottomFill)
        }
        Brush.horizontalGradient(colors = colors)
    }

    val borderColor = remember(isDark) {
        if (isDark) {
            Color.White.copy(alpha = 0.14f)
        } else {
            Color(0xFFE2E8F0).copy(alpha = 0.85f)
        }
    }

    return this
        .drawWithCache {
            val w = size.width
            val h = size.height
            val rPx = cornerRadius.toPx().coerceIn(0f, minOf(w, h) * 0.5f)
            val strokePx = 0.75.dp.toPx()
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
                drawPath(path = fillPath, brush = surfaceBrush)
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
 * 全局液态光影背景容器（使用 drawWithCache 缓存径向渐变 Brush，零帧率损耗，满帧 120Hz）
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val baseBg = if (isDark) Color(0xFF0B0D13) else Color(0xFFEEF2F9)

    key(isDark) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(baseBg)
                .drawWithCache {
                    val w = size.width
                    val h = size.height

                    val c1 = Offset(w * 0.18f, h * 0.10f)
                    val r1 = w * 0.85f
                    val b1 = Brush.radialGradient(
                        colors = listOf(
                            if (isDark) Color(0x300A84FF) else Color(0x28007AFF),
                            Color.Transparent
                        ),
                        center = c1,
                        radius = r1
                    )

                    val c2 = Offset(w * 0.88f, h * 0.08f)
                    val r2 = w * 0.70f
                    val b2 = Brush.radialGradient(
                        colors = listOf(
                            if (isDark) Color(0x26FF6A00) else Color(0x20FF7A22),
                            Color.Transparent
                        ),
                        center = c2,
                        radius = r2
                    )

                    val c3 = Offset(w * 0.75f, h * 0.55f)
                    val r3 = w * 0.90f
                    val b3 = Brush.radialGradient(
                        colors = listOf(
                            if (isDark) Color(0x225E5CE6) else Color(0x1E30B0C7),
                            Color.Transparent
                        ),
                        center = c3,
                        radius = r3
                    )

                    val c4 = Offset(w * 0.25f, h * 0.88f)
                    val r4 = w * 0.80f
                    val b4 = Brush.radialGradient(
                        colors = listOf(
                            if (isDark) Color(0x2030D158) else Color(0x1C34C759),
                            Color.Transparent
                        ),
                        center = c4,
                        radius = r4
                    )

                    onDrawBehind {
                        drawCircle(brush = b1, center = c1, radius = r1)
                        drawCircle(brush = b2, center = c2, radius = r2)
                        drawCircle(brush = b3, center = c3, radius = r3)
                        drawCircle(brush = b4, center = c4, radius = r4)
                    }
                }
        ) {
            content()
        }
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
    var drawInvalidationProvider: () -> Unit = {}
}

val LocalLiquidGlassBackdropState = staticCompositionLocalOf<LiquidGlassBackdropState?> { null }

/**
 * 借鉴 FlClash（prism_ui/shaders/liquid_glass.frag）光学物理模型的 Android 13+ AGSL 实时液态玻璃着色器：
 * - 圆角胶囊 SDF 边缘斜角折射（circular-profile bevel refraction）
 * - 边缘微色散（chromatic dispersion along rim normal）
 * - 背景色彩饱和度增益与半透明玻璃着色融合
 * - 顶部/底部随圆角曲率衰减的镜面高光与极细外轮廓微描边
 * - 跟随触控位置的柔和玻璃内部光晕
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
uniform float uRimStrength;
uniform float uRimWidth;
uniform float uLineWidth;
uniform float uHairline;
uniform float2 uGlowCenter;
uniform float uGlowStrength;
uniform float uGlowRadius;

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
    float2 safeMax = max(uSize - float2(1.0), float2(1.0));
    return uContent.eval(clamp(pos, float2(1.0), safeMax));
}

half4 main(float2 fragCoord) {
    float2 halfSize = uSize * 0.5;
    float halfMinor = max(min(halfSize.x, halfSize.y), 1.0);
    float radius = clamp(uRadius, 1.0, halfMinor);
    float2 centered = fragCoord - halfSize;

    float dist = sdRoundedBox(centered, halfSize, radius);
    float inset = max(-dist, 0.0);
    float2 normal = roundedBoxNormal(centered, halfSize, radius);

    // 圆弧剖面边缘斜角折射（边缘陡峭弯曲，内部平滑过渡）
    float bevel = max(min(uBevel, halfMinor * 0.58), 1.0);
    float rise = 1.0 - clamp(inset / bevel, 0.0, 1.0);
    float depth = min(uRefraction, halfMinor * 0.70) * (1.0 - sqrt(max(1.0 - rise * rise, 0.0)));
    float2 refractedPos = fragCoord - normal * depth;

    half4 base = sampleClamped(refractedPos);

    // 边缘微色散（红蓝通道沿边缘切向轻微分离，增强真实玻璃质感）
    float partReach = max(bevel * 0.72, 1.0);
    if (uDispersion > 0.01 && inset < partReach) {
        float falloff = 1.0 - smoothstep(partReach * 0.42, partReach, inset);
        float2 part = normal.yx * (0.5 * uDispersion * falloff * (0.65 + 0.35 * abs(normal.y)));
        half4 rSample = sampleClamped(refractedPos + part);
        half4 bSample = sampleClamped(refractedPos - part);
        base = half4(rSample.r, base.g, bSample.b, max(base.a, max(rSample.a, bSample.a)));
    }

    // 解除预乘后增强背景色彩饱和度，避免磨砂玻璃发灰发脏
    float alpha = max(float(base.a), 0.001);
    float3 rgb = float3(base.rgb) / alpha;
    float luma = dot(rgb, float3(0.2126, 0.7152, 0.0722));
    rgb = mix(float3(luma), rgb, uSaturation) * uBrightness;

    // 叠加液态玻璃透光基色
    float cover = clamp(uTint.a, 0.0, 1.0);
    float coverage = alpha * (1.0 - cover) + cover;
    float3 glass = rgb * alpha * (1.0 - cover) + uTint.rgb * cover;

    // 顶部/底部镜面高光，沿两侧圆弧平滑衰减
    float kLine = max(uLineWidth, 1.0);
    float within = max(inset - kLine, 0.0);
    float rise2 = normal.y * normal.y;
    float topBias = mix(0.60, 1.0, step(normal.y, 0.0));
    float facing = rise2 * topBias;
    float band = clamp(1.0 - within / max(uRimWidth, 1.0), 0.0, 1.0);
    float tail = clamp(1.0 - within / max(uRimWidth * 3.5, 1.0), 0.0, 1.0);
    float shine = clamp(uRimStrength * facing * mix(band, tail, 0.22), 0.0, 1.0);
    glass += (float3(coverage) - 0.65 * glass) * shine;

    // 极细外轮廓微压暗描边，确保浅/深色内容滚过时边界依然清晰立体
    float lineMask = clamp(1.0 - inset / kLine, 0.0, 1.0);
    if (uHairline > 0.001 && lineMask > 0.0) {
        float3 edgeDark = glass * (1.0 - uHairline * (0.48 + 0.52 * abs(normal.x)));
        glass = mix(glass, edgeDark, lineMask);
    }

    // 触控按压交互光晕
    if (uGlowStrength > 0.001) {
        float2 toGlow = fragCoord - uGlowCenter;
        float r2 = max(uGlowRadius * uGlowRadius, 1.0);
        float g = exp(-dot(toGlow, toGlow) / r2);
        glass += float3(uGlowStrength * coverage * mix(g, 0.25, 0.22));
    }

    glass = clamp(glass, float3(0.0), float3(coverage));
    return half4(half3(glass), half(coverage));
}
"""

/**
 * 悬浮实时光学液态玻璃容器（用于底部悬浮导航栏、操作胶囊与轻提示）：
 * - Android 13+：实时采集下方内容层 -> GPU 高斯磨砂 -> AGSL 斜角折射/微色散/镜面高光/触控光晕；
 * - Android 12：实时采集下方内容层 -> GPU 原生 RenderEffect 高斯磨砂 + 光学镜面描边；
 * - Android 10~11：高通透多段光学渐变磨砂 + 镜面高光描边，确保全版本 120Hz 流畅无崩溃。
 */
@Composable
fun FloatingLiquidGlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = AppleCorners.Pill,
    glowCenter: Offset = Offset.Unspecified,
    glowStrength: Float = 0f,
    elevation: Dp = 14.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val density = LocalDensity.current
    val backdropState = LocalLiquidGlassBackdropState.current
    val shape = remember(cornerRadius) { AppleCorners.shapeFor(cornerRadius) }

    var surfaceRootOrigin by remember { mutableStateOf(Offset.Zero) }
    var surfaceSizePx by remember { mutableStateOf(IntSize.Zero) }

    val agslShader = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { RuntimeShader(LIQUID_GLASS_AGSL_SOURCE) }.getOrNull()
        } else {
            null
        }
    }

    val shadowColor = if (isDark) {
        Color.Black.copy(alpha = 0.52f)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.16f)
    }

    val blurPx = with(density) { (if (isDark) 13.dp else 11.dp).toPx() }
    val cornerPx = with(density) { cornerRadius.toPx() }
    val bevelPx = with(density) { 16.dp.toPx() }
    val refractionPx = with(density) { 22.dp.toPx() }
    val dispersionPx = with(density) { 2.4.dp.toPx() }
    val rimWidthPx = with(density) { 1.35.dp.toPx() }
    val lineWidthPx = with(density) { 0.72.dp.toPx() }
    val glowRadiusPx = with(density) { 46.dp.toPx() }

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

    val composeRenderEffect = remember(
        agslShader,
        hardwareBlurEffect,
        surfaceSizePx,
        isDark,
        cornerPx,
        glowCenter,
        glowStrength
    ) {
        if (backdropState == null || surfaceSizePx.width <= 0 || surfaceSizePx.height <= 0) {
            null
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            agslShader != null &&
            hardwareBlurEffect != null
        ) {
            runCatching {
                val w = surfaceSizePx.width.toFloat()
                val h = surfaceSizePx.height.toFloat()
                val effRadius = minOf(cornerPx, minOf(w, h) * 0.5f)
                agslShader.setFloatUniform("uSize", w, h)
                agslShader.setFloatUniform("uRadius", effRadius)
                agslShader.setFloatUniform("uBevel", bevelPx)
                agslShader.setFloatUniform("uRefraction", refractionPx)
                agslShader.setFloatUniform("uDispersion", dispersionPx)
                agslShader.setFloatUniform("uSaturation", if (isDark) 1.85f else 1.70f)
                agslShader.setFloatUniform("uBrightness", if (isDark) 1.06f else 1.02f)
                if (isDark) {
                    // 深色液态玻璃：通透深灰蓝基调
                    agslShader.setFloatUniform("uTint", 0.145f, 0.165f, 0.220f, 0.56f)
                    agslShader.setFloatUniform("uRimStrength", 0.36f)
                    agslShader.setFloatUniform("uHairline", 0.28f)
                } else {
                    // 浅色液态玻璃：高透亮白磨砂基调
                    agslShader.setFloatUniform("uTint", 0.985f, 0.990f, 1.000f, 0.58f)
                    agslShader.setFloatUniform("uRimStrength", 0.54f)
                    agslShader.setFloatUniform("uHairline", 0.10f)
                }
                agslShader.setFloatUniform("uRimWidth", rimWidthPx)
                agslShader.setFloatUniform("uLineWidth", lineWidthPx)
                val gx = if (glowCenter == Offset.Unspecified) w * 0.5f else glowCenter.x
                val gy = if (glowCenter == Offset.Unspecified) h * 0.5f else glowCenter.y
                agslShader.setFloatUniform("uGlowCenter", gx, gy)
                agslShader.setFloatUniform("uGlowStrength", glowStrength.coerceIn(0f, 0.18f))
                agslShader.setFloatUniform("uGlowRadius", glowRadiusPx)

                val shaderEffect = AndroidRenderEffect.createRuntimeShaderEffect(
                    agslShader,
                    "uContent"
                )
                AndroidRenderEffect.createChainEffect(shaderEffect, hardwareBlurEffect)
                    .asComposeRenderEffect()
            }.getOrNull()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && hardwareBlurEffect != null) {
            runCatching { hardwareBlurEffect.asComposeRenderEffect() }.getOrNull()
        } else {
            null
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
                    Color.White.copy(alpha = if (usingAgsl) 0.22f else 0.30f),
                    Color.White.copy(alpha = 0.06f),
                    Color.White.copy(alpha = if (usingAgsl) 0.12f else 0.16f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = if (usingAgsl) 0.65f else 0.96f),
                    Color(0xFFCBD5E1).copy(alpha = 0.24f),
                    Color.White.copy(alpha = if (usingAgsl) 0.45f else 0.72f)
                )
            )
        }
    }

    val hasAgsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        agslShader != null &&
        composeRenderEffect != null
    val hasLiveBlur = backdropState != null &&
        surfaceSizePx.width > 0 &&
        surfaceSizePx.height > 0 &&
        composeRenderEffect != null

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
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
        // 实时光学玻璃背景层（与前景图标/文字解耦，保证前景 100% 锐利无模糊）
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (hasLiveBlur) {
                        Modifier
                            .graphicsLayer {
                                clip = true
                                this.shape = shape
                                renderEffect = composeRenderEffect
                            }
                            .drawBehind {
                                // 在绘制阶段触发滚动同步重绘，避免任何重组开销与静止期空转
                                backdropState.drawInvalidationProvider()
                                val offsetX = surfaceRootOrigin.x - backdropState.hostRootOrigin.x
                                val offsetY = surfaceRootOrigin.y - backdropState.hostRootOrigin.y
                                translate(left = -offsetX, top = -offsetY) {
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

        // 精细光学镜面描边叠加层（Android 12 补齐透光基色与高光描边；Android 13+ 强化边缘通透立体感）
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val rPx = cornerRadius.toPx().coerceIn(0f, minOf(w, h) * 0.5f)
                    val strokePx = (if (hasAgsl) 0.6.dp else 1.0.dp).toPx()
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

        // 锐利前景内容层（不强制 matchParentSize，支持固定尺寸与自适应宽度胶囊两种用法）
        Box(
            modifier = Modifier.clip(shape),
            content = content
        )
    }
}
