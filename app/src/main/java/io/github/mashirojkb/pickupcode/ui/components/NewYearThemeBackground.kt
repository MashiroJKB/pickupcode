package io.github.mashirojkb.pickupcode.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.mashirojkb.pickupcode.ui.theme.rememberReducedMotionEnabled
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 元旦跨年主题配色常量（严格克制：仅用于底色、星点背景、底栏 + 按钮、底栏选中态与分享长图，绝不改动快递房原色）
 */
object NewYearThemeColors {
    val LightBackground = Color(0xFFF7F4EE)
    val DarkBackground = Color(0xFF0D1322)

    val LightParticleGold = Color(0xFFD6AE4E)
    val LightParticleSilverBlue = Color(0xFF9CB0C9)
    val DarkParticleGold = Color(0xFFF0CA72)
    val DarkParticleMoonWhite = Color(0xFFE8F0FC)

    // 底部悬浮栏中间圆形 + 按钮（浅色午夜靛蓝渐变 + 白加号；深色暖香槟金渐变 + 深色加号）
    val LightAddTop = Color(0xFF2C4070)
    val LightAddBottom = Color(0xFF19284C)
    val DarkAddTop = Color(0xFFDFAD4B)
    val DarkAddBottom = Color(0xFFB68022)
    val DarkAddPlusTint = Color(0xFF1A1408)

    // 底栏选中态（香槟琥珀金）
    val LightNavAccent = Color(0xFFA6761E)
    val DarkNavAccent = Color(0xFFE5BA5C)

    // 最后一个包裹核销进入空状态时的一次性轻量彩带配色
    val ConfettiGold = Color(0xFFE5BA5C)
    val ConfettiStarBlue = Color(0xFF5B9CF5)
    val ConfettiSilverLight = Color(0xFFCBD5E1)
    val ConfettiSilverDark = Color(0xFFF1F5F9)
}

internal data class NewYearStarParticle(
    val xFraction: Float,
    var yFraction: Float,
    val radiusDp: Float,
    val speedPerSec: Float,
    val swayAmpDp: Float,
    val swayFreqRad: Float,
    val phaseRad: Float,
    val twinkleSpeedRad: Float,
    val alphaLight: Float,
    val alphaDark: Float,
    val useGold: Boolean,
    val isFourPointStar: Boolean
)

internal fun createNewYearStarParticles(
    count: Int = 30,
    seed: Int = 20270101
): List<NewYearStarParticle> {
    val safeCount = count.coerceIn(25, 35)
    val rng = Random(seed)
    val fourPointStarCount = 5
    return List(safeCount) { idx ->
        val isStar = idx < fourPointStarCount
        NewYearStarParticle(
            xFraction = rng.nextFloat(),
            yFraction = rng.nextFloat(),
            radiusDp = if (isStar) {
                4.2f + rng.nextFloat() * 2.4f
            } else {
                1.5f + rng.nextFloat() * 2.3f
            },
            speedPerSec = if (isStar) {
                0.012f + rng.nextFloat() * 0.010f
            } else {
                0.015f + rng.nextFloat() * 0.022f
            },
            swayAmpDp = if (isStar) {
                6f + rng.nextFloat() * 8f
            } else {
                4f + rng.nextFloat() * 9f
            },
            swayFreqRad = 0.45f + rng.nextFloat() * 0.85f,
            phaseRad = rng.nextFloat() * (2f * PI.toFloat()),
            twinkleSpeedRad = 1.1f + rng.nextFloat() * 1.4f,
            alphaLight = if (isStar) {
                0.38f + rng.nextFloat() * 0.24f
            } else {
                0.24f + rng.nextFloat() * 0.28f
            },
            alphaDark = if (isStar) {
                0.44f + rng.nextFloat() * 0.30f
            } else {
                0.22f + rng.nextFloat() * 0.36f
            },
            useGold = isStar || idx % 3 != 0,
            isFourPointStar = isStar
        )
    }
}

/**
 * 底层星点飘浮背景（位于首页卡片与 Header 最底层，零交互拦截）：
 * - 浅色模式：香槟金（#D6AE4E）与银灰蓝微光圆点 + 5 枚极简四角星芒；
 * - 深色模式：柔和香槟金（#F0CA72）与月白微光星点 + 5 枚极简四角星芒；
 * - 单 Canvas + withFrameNanos 驱动 30 个粒子；监听 Lifecycle 在 ON_PAUSE / ON_STOP 自动暂停；
 * - 尊重系统 ANIMATOR_DURATION_SCALE == 0，自动降级为静态分布不循环重绘。
 */
@Composable
fun NewYearStarfieldBackground(
    isDark: Boolean,
    isActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val lifecycleOwner = LocalLifecycleOwner.current
    var isLifecycleResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isLifecycleResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isLifecycleResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val particles = remember { createNewYearStarParticles(count = 30) }
    val reusableStarPath = remember { Path() }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }

    val shouldAnimate = isActive && isLifecycleResumed && !reducedMotion

    LaunchedEffect(shouldAnimate) {
        if (!shouldAnimate) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) {
                    1f / 60f
                } else {
                    ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastNanos = frameNanos
                elapsedSec += dt
                for (p in particles) {
                    // 柔和缓升漂浮感，越过顶边平滑回到下方循环
                    p.yFraction -= p.speedPerSec * dt
                    if (p.yFraction < -0.04f) {
                        p.yFraction += 1.08f
                    }
                }
                frameTick++
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        @Suppress("UNUSED_VARIABLE")
        val ignored = frameTick
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val t = elapsedSec
        for (p in particles) {
            val baseX = p.xFraction * w
            val swayPx = sin(t * p.swayFreqRad + p.phaseRad) * p.swayAmpDp.dp.toPx()
            val cx = (baseX + swayPx).coerceIn(-16f, w + 16f)
            val cy = p.yFraction * h
            val radiusPx = p.radiusDp.dp.toPx()
            val twinkle = if (reducedMotion) {
                1f
            } else {
                0.76f + 0.24f * sin(t * p.twinkleSpeedRad + p.phaseRad)
            }
            val baseAlpha = if (isDark) p.alphaDark else p.alphaLight
            val alpha = (baseAlpha * twinkle).coerceIn(0.08f, 0.85f)
            val baseColor = when {
                isDark && p.useGold -> NewYearThemeColors.DarkParticleGold
                isDark -> NewYearThemeColors.DarkParticleMoonWhite
                p.useGold -> NewYearThemeColors.LightParticleGold
                else -> NewYearThemeColors.LightParticleSilverBlue
            }

            if (p.isFourPointStar) {
                drawFourPointStar(
                    path = reusableStarPath,
                    center = Offset(cx, cy),
                    radius = radiusPx,
                    color = baseColor.copy(alpha = alpha)
                )
            } else {
                drawCircle(
                    color = baseColor.copy(alpha = alpha * 0.30f),
                    radius = radiusPx * 1.65f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = baseColor.copy(alpha = alpha),
                    radius = radiusPx,
                    center = Offset(cx, cy)
                )
            }
        }
    }
}

private fun DrawScope.drawFourPointStar(
    path: Path,
    center: Offset,
    radius: Float,
    color: Color
) {
    val inner = radius * 0.28f
    path.reset()
    path.moveTo(center.x, center.y - radius)
    path.quadraticTo(center.x + inner * 0.35f, center.y - inner * 0.35f, center.x + radius, center.y)
    path.quadraticTo(center.x + inner * 0.35f, center.y + inner * 0.35f, center.x, center.y + radius)
    path.quadraticTo(center.x - inner * 0.35f, center.y + inner * 0.35f, center.x - radius, center.y)
    path.quadraticTo(center.x - inner * 0.35f, center.y - inner * 0.35f, center.x, center.y - radius)
    path.close()
    drawPath(path = path, color = color)
}

internal data class ConfettiPiece(
    val angleRad: Float,
    val speedDpPerSec: Float,
    val widthDp: Float,
    val heightDp: Float,
    val initialRotationDeg: Float,
    val spinDegPerSec: Float,
    val colorBucket: Int, // 0 = champagne gold, 1 = star blue, 2 = silver white
    val isCircle: Boolean
)

internal fun createNewYearConfettiPieces(
    count: Int = 26,
    seed: Int = 20270102
): List<ConfettiPiece> {
    val rng = Random(seed)
    return List(count) { idx ->
        // 扇形偏上方 360° 柔和扩散，兼具烟花绽放与彩带飘落感
        val baseAngle = (idx.toFloat() / count) * (2f * PI.toFloat())
        val jitter = (rng.nextFloat() - 0.5f) * 0.28f
        ConfettiPiece(
            angleRad = baseAngle + jitter,
            speedDpPerSec = 68f + rng.nextFloat() * 78f,
            widthDp = 3.2f + rng.nextFloat() * 3.0f,
            heightDp = 1.9f + rng.nextFloat() * 2.2f,
            initialRotationDeg = rng.nextFloat() * 360f,
            spinDegPerSec = (if (idx % 2 == 0) 1f else -1f) * (120f + rng.nextFloat() * 200f),
            colorBucket = idx % 3,
            isCircle = idx % 5 == 0
        )
    }
}

/**
 * 首页最后一个待取包裹核销完成进入空状态时的一次性 1.5s 轻量彩带庆祝动效：
 * - 纯 Compose Canvas 绘制香槟金 + 星蓝 + 银白彩带与微光圆点；
 * - 系统开启减弱动画（reducedMotion == true）或非刚清空态不播放，平时浏览零干扰。
 */
@Composable
fun NewYearClearConfettiBurst(
    play: Boolean,
    isDark: Boolean,
    originOffset: Offset? = null,
    initialRadiusDp: Float = 20f,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    if (!play || reducedMotion) return

    val pieces = remember { createNewYearConfettiPieces(count = 26) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 1500,
                delayMillis = 140,
                easing = LinearEasing
            )
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        if (p <= 0.001f || p >= 0.999f) return@Canvas

        val originX = originOffset?.x ?: (size.width * 0.5f)
        val originY = originOffset?.y ?: 66.dp.toPx()
        val initialRadiusPx = initialRadiusDp.dp.toPx()
        val tSec = p * 1.5f
        val drag = 1f - 0.38f * p
        val gravityPx = 56.dp.toPx()

        val fadeIn = (p / 0.10f).coerceIn(0f, 1f)
        val fadeOut = (1f - ((p - 0.62f) / 0.38f).coerceIn(0f, 1f))
        val masterAlpha = fadeIn * fadeOut * fadeOut

        for (piece in pieces) {
            val speedPx = piece.speedDpPerSec.dp.toPx()
            val dirX = cos(piece.angleRad)
            val dirY = sin(piece.angleRad)
            val vx = dirX * speedPx
            val vy = dirY * speedPx - 14.dp.toPx()
            val x = originX + dirX * initialRadiusPx + vx * tSec * drag
            val rawY = originY + dirY * initialRadiusPx + vy * tSec * drag + 0.5f * gravityPx * tSec * tSec
            val y = rawY.coerceAtLeast(8.dp.toPx())

            val color = when (piece.colorBucket) {
                0 -> NewYearThemeColors.ConfettiGold
                1 -> NewYearThemeColors.ConfettiStarBlue
                else -> if (isDark) NewYearThemeColors.ConfettiSilverDark else NewYearThemeColors.ConfettiSilverLight
            }.copy(alpha = masterAlpha * 0.92f)

            if (piece.isCircle) {
                drawCircle(
                    color = color,
                    radius = (piece.heightDp * 0.72f).dp.toPx(),
                    center = Offset(x, y)
                )
            } else {
                val wPx = piece.widthDp.dp.toPx()
                val hPx = piece.heightDp.dp.toPx()
                // 翻转宽度模拟彩带空中轻旋
                val flip = (0.35f + 0.65f * kotlin.math.abs(cos(tSec * 4.5f + piece.angleRad)))
                rotate(
                    degrees = piece.initialRotationDeg + piece.spinDegPerSec * tSec,
                    pivot = Offset(x, y)
                ) {
                    drawRect(
                        color = color,
                        topLeft = Offset(x - wPx * 0.5f, y - hPx * flip * 0.5f),
                        size = Size(wPx, hPx * flip)
                    )
                }
            }
        }
    }
}
