package io.github.mashirojkb.pickupcode.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
 * 圣诞主题配色常量（严格克制：仅用于底色、底栏 + 按钮与底栏选中态，绝不改动快递房配色）
 */
object ChristmasThemeColors {
    val LightBackground = Color(0xFFECF2F8)
    val DarkBackground = Color(0xFF0F1724)
    val LightPineGreen = Color(0xFF2E6F40)
    val DarkPineGreen = Color(0xFF52A668)
    val SantaRedTop = Color(0xFFD93E3E)
    val SantaRedBottom = Color(0xFFB52B2B)
    val LightSnowIceBlue = Color(0xFFBDD3EA)
}

internal data class SnowParticle(
    val xFraction: Float,
    var yFraction: Float,
    val radiusDp: Float,
    val speedPerSec: Float,
    val swayAmpDp: Float,
    val swayFreqRad: Float,
    val phaseRad: Float,
    val alphaLight: Float,
    val alphaDark: Float,
    val useIceBlueInLight: Boolean,
    val isSixPointFlake: Boolean,
    val rotationSpeedRad: Float
)

internal fun createSnowParticles(
    count: Int = 30,
    seed: Int = 20261225
): List<SnowParticle> {
    val rng = Random(seed)
    return List(count) { idx ->
        val isFlake = idx < 6
        SnowParticle(
            xFraction = rng.nextFloat(),
            yFraction = rng.nextFloat(),
            radiusDp = if (isFlake) {
                4.2f + rng.nextFloat() * 2.6f
            } else {
                1.8f + rng.nextFloat() * 2.8f
            },
            speedPerSec = if (isFlake) {
                0.022f + rng.nextFloat() * 0.018f
            } else {
                0.026f + rng.nextFloat() * 0.036f
            },
            swayAmpDp = if (isFlake) {
                10f + rng.nextFloat() * 12f
            } else {
                5f + rng.nextFloat() * 11f
            },
            swayFreqRad = 0.65f + rng.nextFloat() * 1.15f,
            phaseRad = rng.nextFloat() * (2f * PI.toFloat()),
            alphaLight = 0.45f + rng.nextFloat() * 0.40f,
            alphaDark = 0.22f + rng.nextFloat() * 0.46f,
            useIceBlueInLight = idx % 2 == 1,
            isSixPointFlake = isFlake,
            rotationSpeedRad = (if (idx % 2 == 0) 1f else -1f) * (0.25f + rng.nextFloat() * 0.45f)
        )
    }
}

/**
 * 极简冬日飘雪背景层（位于首页白色卡片与 Header 最底层，零交互拦截）：
 * - 单 Canvas + withFrameNanos 驱动 30 个柔和雪花粒子（24 圆点 + 6 片 6 角矢量雪花）；
 * - 监听 Lifecycle，退到后台（ON_PAUSE / ON_STOP）时自动暂停帧循环零耗电；
 * - 尊重系统无障碍 ANIMATOR_DURATION_SCALE == 0，自动降级为静态分布不循环重绘。
 */
@Composable
fun SnowfallBackground(
    isDark: Boolean,
    isActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotionEnabled()
    val lifecycleOwner = LocalLifecycleOwner.current
    var isLifecycleResumed by remember {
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

    val particles = remember { createSnowParticles(count = 30) }
    var elapsedSec by remember { mutableStateOf(0f) }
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
                    p.yFraction += p.speedPerSec * dt
                    if (p.yFraction > 1.04f) {
                        p.yFraction -= 1.08f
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
            val alpha = if (isDark) p.alphaDark else p.alphaLight
            val color = when {
                isDark -> Color.White.copy(alpha = alpha)
                p.useIceBlueInLight -> ChristmasThemeColors.LightSnowIceBlue.copy(alpha = alpha)
                else -> Color.White.copy(alpha = alpha)
            }

            if (p.isSixPointFlake) {
                drawSixPointSnowflake(
                    center = Offset(cx, cy),
                    radius = radiusPx,
                    angleRad = p.phaseRad + t * p.rotationSpeedRad,
                    color = color,
                    strokeWidth = 1.15.dp.toPx()
                )
            } else {
                // 外层柔边光晕 + 内核实心，柔和自然无硬锯齿
                drawCircle(
                    color = color.copy(alpha = alpha * 0.35f),
                    radius = radiusPx * 1.45f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = color,
                    radius = radiusPx,
                    center = Offset(cx, cy)
                )
            }
        }
    }
}

private fun DrawScope.drawSixPointSnowflake(
    center: Offset,
    radius: Float,
    angleRad: Float,
    color: Color,
    strokeWidth: Float
) {
    val step = (PI / 3.0).toFloat()
    for (i in 0 until 3) {
        val theta = angleRad + i * step
        val dx = cos(theta) * radius
        val dy = sin(theta) * radius
        drawLine(
            color = color,
            start = Offset(center.x - dx, center.y - dy),
            end = Offset(center.x + dx, center.y + dy),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round
        )
    }
}
