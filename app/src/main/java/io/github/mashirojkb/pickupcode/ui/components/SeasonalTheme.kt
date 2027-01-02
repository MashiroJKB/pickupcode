package io.github.mashirojkb.pickupcode.ui.components

import android.icu.util.ChineseCalendar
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.mashirojkb.pickupcode.ui.theme.rememberReducedMotionEnabled
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * 限时季节与节日主题枚举（按优先级：春节 > 春日 > 冬日；非时段内返回 NONE 并隐藏设置开关）：
 * - 严格零第三方依赖：离线农历基于 Android 系统内置 android.icu.util.ChineseCalendar（minSdk=29）；
 * - 严格克制配色：仅用于首页/底栏氛围底色、底栏 + 按钮挂件与分享长图，绝不改动快递房原色。
 */
enum class SeasonalThemeType(
    val displayName: String
) {
    NONE(""),
    SPRING_FESTIVAL("春节主题"),
    WINTER("冬日主题"),
    SPRING("春日主题")
}

/**
 * 用户可选的外观主题偏好（长期保留，支持自动跟随日期与随时手动切换/预览三季主题）
 */
enum class SeasonalThemePreference(
    val key: String,
    val displayName: String
) {
    AUTO("auto", "跟随日期"),
    OFF("off", "始终关闭"),
    SPRING_FESTIVAL("spring_festival", "春节主题"),
    WINTER("winter", "冬日主题"),
    SPRING("spring", "春日主题");

    companion object {
        fun fromKey(
            raw: String?,
            fallbackLegacyEnabled: Boolean = true
        ): SeasonalThemePreference {
            val normalized = raw?.trim()?.lowercase()
            return entries.firstOrNull { it.key == normalized }
                ?: if (fallbackLegacyEnabled) AUTO else OFF
        }
    }
}

data class SeasonalThemePalette(
    val lightBackground: Color,
    val darkBackground: Color,
    val lightAddTop: Color,
    val lightAddBottom: Color,
    val darkAddTop: Color,
    val darkAddBottom: Color,
    val darkAddPlusTint: Color,
    val lightNavAccent: Color,
    val darkNavAccent: Color
)

object SeasonalThemeRegistry {

    private val SPRING_FESTIVAL_PALETTE = SeasonalThemePalette(
        lightBackground = Color(0xFFFBF5EC),   // 暖宣纸米白
        darkBackground = Color(0xFF1A0D0E),    // 绛红墨夜
        lightAddTop = Color(0xFFD93829),       // 朱红渐变
        lightAddBottom = Color(0xFFB52216),
        darkAddTop = Color(0xFFE0B45A),        // 烫金渐变
        darkAddBottom = Color(0xFFB88428),
        darkAddPlusTint = Color(0xFF211306),
        lightNavAccent = Color(0xFFC42B1C),
        darkNavAccent = Color(0xFFE5BA5C)
    )

    private val WINTER_PALETTE = SeasonalThemePalette(
        lightBackground = Color(0xFFF2F6FB),   // 冰霜雾白
        darkBackground = Color(0xFF0C1524),    // 冬夜静谧深蓝
        lightAddTop = Color(0xFF2B7CE9),       // 冰蓝渐变
        lightAddBottom = Color(0xFF1B5FC2),
        darkAddTop = Color(0xFF5FA8F5),
        darkAddBottom = Color(0xFF357ED4),
        darkAddPlusTint = Color(0xFF071628),
        lightNavAccent = Color(0xFF1D6FD6),
        darkNavAccent = Color(0xFF72B6FF)
    )

    private val SPRING_PALETTE = SeasonalThemePalette(
        lightBackground = Color(0xFFFDF5F7),   // 樱雾柔粉
        darkBackground = Color(0xFF101918),    // 春夜青墨
        lightAddTop = Color(0xFFE46C8E),       // 樱粉渐变
        lightAddBottom = Color(0xFFC84D72),
        darkAddTop = Color(0xFFEE89A5),
        darkAddBottom = Color(0xFFCC5E80),
        darkAddPlusTint = Color(0xFF240B13),
        lightNavAccent = Color(0xFFD14F76),
        darkNavAccent = Color(0xFFF29AB3)
    )

    fun paletteOf(type: SeasonalThemeType): SeasonalThemePalette? = when (type) {
        SeasonalThemeType.SPRING_FESTIVAL -> SPRING_FESTIVAL_PALETTE
        SeasonalThemeType.WINTER -> WINTER_PALETTE
        SeasonalThemeType.SPRING -> SPRING_PALETTE
        SeasonalThemeType.NONE -> null
    }

    /**
     * 纯函数按本地日期解析当前生效的限时主题（优先级：春节 > 春日 > 冬日）：
     * - 春节：非闰月农历 腊月廿三（12月23日）至 正月十五（1月15日）；
     * - 春日：公历 3 月 1 日 ～ 5 月 31 日（非春节时段）；
     * - 冬日：公历 12 月 1 日 ～ 2 月底（非春节时段）；
     * - 其余日期（6 月 ～ 11 月）：NONE。
     */
    fun resolveActiveThemeForDate(
        date: LocalDate = LocalDate.now(),
        lunarDateResolver: (LocalDate) -> Triple<Int, Int, Boolean> = ::resolveChineseLunarDate
    ): SeasonalThemeType {
        val (lunarMonth, lunarDay, isLeapMonth) = runCatching { lunarDateResolver(date) }
            .getOrDefault(Triple(0, 0, false))
        if (!isLeapMonth) {
            val isSpringFestival = (lunarMonth == 12 && lunarDay >= 23) ||
                (lunarMonth == 1 && lunarDay in 1..15)
            if (isSpringFestival) return SeasonalThemeType.SPRING_FESTIVAL
        }
        return when (date.monthValue) {
            3, 4, 5 -> SeasonalThemeType.SPRING
            12, 1, 2 -> SeasonalThemeType.WINTER
            else -> SeasonalThemeType.NONE
        }
    }

    /**
     * 基于系统内置 android.icu.util.ChineseCalendar 计算 (农历月 1..12, 农历日 1..30, 是否闰月)
     */
    internal fun resolveChineseLunarDate(date: LocalDate): Triple<Int, Int, Boolean> {
        val millis = date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val cal = ChineseCalendar()
        cal.timeInMillis = millis
        val month = cal.get(ChineseCalendar.MONTH) + 1
        val day = cal.get(ChineseCalendar.DAY_OF_MONTH)
        val isLeap = cal.get(ChineseCalendar.IS_LEAP_MONTH) == 1
        return Triple(month, day, isLeap)
    }

    fun resolveEffectiveTheme(
        enabledInSettings: Boolean,
        date: LocalDate = LocalDate.now()
    ): SeasonalThemeType {
        if (!enabledInSettings) return SeasonalThemeType.NONE
        return resolveActiveThemeForDate(date)
    }

    fun resolveEffectiveTheme(
        preference: SeasonalThemePreference,
        date: LocalDate = LocalDate.now(),
        lunarDateResolver: (LocalDate) -> Triple<Int, Int, Boolean> = ::resolveChineseLunarDate
    ): SeasonalThemeType = when (preference) {
        SeasonalThemePreference.AUTO -> resolveActiveThemeForDate(date, lunarDateResolver)
        SeasonalThemePreference.OFF -> SeasonalThemeType.NONE
        SeasonalThemePreference.SPRING_FESTIVAL -> SeasonalThemeType.SPRING_FESTIVAL
        SeasonalThemePreference.WINTER -> SeasonalThemeType.WINTER
        SeasonalThemePreference.SPRING -> SeasonalThemeType.SPRING
    }
}

private data class FallingSeasonalParticle(
    var xFraction: Float,
    var yFraction: Float,
    val radiusDp: Float,
    val speedYPerSec: Float,
    val driftXPerSec: Float,
    val swayAmpDp: Float,
    val swayFreqRad: Float,
    val phaseRad: Float,
    val spinSpeedDeg: Float,
    val alphaLight: Float,
    val alphaDark: Float,
    val variant: Int
)

private data class FireworkBurstSpec(
    val centerXFraction: Float,
    val centerYFraction: Float,
    val cycleSec: Float,
    val phaseOffsetSec: Float,
    val maxRadiusDp: Float,
    val rayCount: Int,
    val warmGold: Boolean
)

private fun createFallingParticles(
    type: SeasonalThemeType,
    seed: Int
): List<FallingSeasonalParticle> {
    val count = if (type == SeasonalThemeType.WINTER) 32 else 22
    val rng = Random(seed)
    return List(count) { idx ->
        val layer = idx % 3 // 3 层视差：远景慢小、中景适中、近景微大（借鉴 android-snowfall）
        val speedFactor = when (layer) {
            0 -> 0.55f
            1 -> 0.85f
            else -> 1.15f
        }
        val sizeBase = if (type == SeasonalThemeType.WINTER) {
            when (layer) {
                0 -> 2.0f
                1 -> 3.1f
                else -> 4.4f
            }
        } else {
            when (layer) {
                0 -> 3.6f
                1 -> 4.8f
                else -> 6.0f
            }
        }
        FallingSeasonalParticle(
            xFraction = rng.nextFloat(),
            yFraction = rng.nextFloat(),
            radiusDp = sizeBase + rng.nextFloat() * 1.4f,
            speedYPerSec = (0.028f + rng.nextFloat() * 0.022f) * speedFactor,
            driftXPerSec = if (type == SeasonalThemeType.SPRING) {
                0.010f + rng.nextFloat() * 0.012f
            } else {
                (rng.nextFloat() - 0.5f) * 0.010f
            },
            swayAmpDp = 6f + rng.nextFloat() * 10f,
            swayFreqRad = 0.55f + rng.nextFloat() * 0.75f,
            phaseRad = rng.nextFloat() * (2f * PI.toFloat()),
            spinSpeedDeg = (22f + rng.nextFloat() * 44f) * if (idx % 2 == 0) 1f else -1f,
            alphaLight = when (layer) {
                0 -> 0.24f
                1 -> 0.36f
                else -> 0.50f
            },
            alphaDark = when (layer) {
                0 -> 0.22f
                1 -> 0.34f
                else -> 0.48f
            },
            variant = idx % 3
        )
    }
}

private fun createSpringFestivalFireworks(): List<FireworkBurstSpec> = listOf(
    FireworkBurstSpec(0.22f, 0.16f, cycleSec = 5.4f, phaseOffsetSec = 0.4f, maxRadiusDp = 34f, rayCount = 12, warmGold = true),
    FireworkBurstSpec(0.78f, 0.14f, cycleSec = 6.2f, phaseOffsetSec = 2.6f, maxRadiusDp = 38f, rayCount = 14, warmGold = false),
    FireworkBurstSpec(0.52f, 0.24f, cycleSec = 7.0f, phaseOffsetSec = 4.3f, maxRadiusDp = 30f, rayCount = 10, warmGold = true)
)

/**
 * 零依赖轻量限时季节/节日底层背景（位于首页卡片最底层，零交互拦截）：
 * - 120Hz withFrameNanos 驱动，监听 Lifecycle 在 ON_PAUSE / ON_STOP 自动暂停；
 * - 尊重系统减弱动态效果（ANIMATOR_DURATION_SCALE == 0），自动降级为静态优雅分布。
 */
@Composable
fun SeasonalThemeBackground(
    themeType: SeasonalThemeType,
    isDark: Boolean,
    isActive: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (themeType == SeasonalThemeType.NONE) return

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

    val particles = remember(themeType) {
        if (themeType == SeasonalThemeType.WINTER || themeType == SeasonalThemeType.SPRING) {
            createFallingParticles(themeType, seed = if (themeType == SeasonalThemeType.WINTER) 20271201 else 20270301)
        } else {
            emptyList()
        }
    }
    val fireworks = remember { createSpringFestivalFireworks() }
    var elapsedSec by remember(themeType) { mutableFloatStateOf(0f) }
    var frameTick by remember(themeType) { mutableLongStateOf(0L) }

    LaunchedEffect(themeType, isActive, isLifecycleResumed, reducedMotion) {
        if (!isActive || !isLifecycleResumed || reducedMotion) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastFrameNanos != 0L) {
                    val dt = ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    elapsedSec += dt
                    for (p in particles) {
                        p.yFraction += p.speedYPerSec * dt
                        p.xFraction += p.driftXPerSec * dt
                        if (p.yFraction > 1.06f) {
                            p.yFraction = -0.04f
                        }
                        if (p.xFraction > 1.05f) p.xFraction = -0.05f
                        if (p.xFraction < -0.05f) p.xFraction = 1.05f
                    }
                    frameTick++
                }
                lastFrameNanos = frameNanos
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val tick = frameTick
        if (tick < 0L) return@Canvas
        when (themeType) {
            SeasonalThemeType.WINTER -> drawWinterSnowfall(
                particles = particles,
                elapsedSec = elapsedSec,
                isDark = isDark
            )
            SeasonalThemeType.SPRING -> drawSpringPetals(
                particles = particles,
                elapsedSec = elapsedSec,
                isDark = isDark
            )
            SeasonalThemeType.SPRING_FESTIVAL -> drawSpringFestivalAmbience(
                fireworks = fireworks,
                elapsedSec = elapsedSec,
                isDark = isDark,
                reducedMotion = reducedMotion
            )
            SeasonalThemeType.NONE -> Unit
        }
    }
}

private fun DrawScope.drawWinterSnowfall(
    particles: List<FallingSeasonalParticle>,
    elapsedSec: Float,
    isDark: Boolean
) {
    val w = size.width
    val h = size.height
    val baseColor = if (isDark) Color(0xFFEAF4FF) else Color(0xFF7CB2EB)
    for (p in particles) {
        val swayPx = sin(elapsedSec * p.swayFreqRad + p.phaseRad) * p.swayAmpDp.dp.toPx()
        val cx = p.xFraction * w + swayPx
        val cy = p.yFraction * h
        // 底部接近屏幕底边自然渐隐（借鉴 android-snowfall fade-out）
        val edgeFade = ((1f - p.yFraction) / 0.18f).coerceIn(0f, 1f)
        val alpha = (if (isDark) p.alphaDark else p.alphaLight) * edgeFade
        if (alpha <= 0.01f) continue
        val r = p.radiusDp.dp.toPx()
        if (p.variant == 0 && p.radiusDp >= 3.6f) {
            val angle = elapsedSec * p.spinSpeedDeg
            drawSnowflakeGlyph(
                center = Offset(cx, cy),
                radius = r * 1.15f,
                color = baseColor.copy(alpha = alpha),
                rotationDeg = angle,
                strokeWidth = 1.0.dp.toPx()
            )
        } else {
            drawCircle(
                color = baseColor.copy(alpha = alpha),
                radius = r,
                center = Offset(cx, cy)
            )
        }
    }
}

private fun DrawScope.drawSpringPetals(
    particles: List<FallingSeasonalParticle>,
    elapsedSec: Float,
    isDark: Boolean
) {
    val w = size.width
    val h = size.height
    val lightPink = if (isDark) Color(0xFFF6B2C6) else Color(0xFFF091AC)
    val softPink = if (isDark) Color(0xFFFAD1DD) else Color(0xFFF7B8CA)
    val petalPath = Path()
    for (p in particles) {
        val swayPx = sin(elapsedSec * p.swayFreqRad + p.phaseRad) * p.swayAmpDp.dp.toPx()
        val cx = p.xFraction * w + swayPx
        val cy = p.yFraction * h
        val edgeFade = ((1f - p.yFraction) / 0.20f).coerceIn(0f, 1f)
        val alpha = (if (isDark) p.alphaDark else p.alphaLight) * edgeFade
        if (alpha <= 0.01f) continue
        val r = p.radiusDp.dp.toPx()
        val color = (if (p.variant == 0) lightPink else softPink).copy(alpha = alpha)
        val rot = elapsedSec * p.spinSpeedDeg + p.phaseRad * 30f
        val flipScale = (0.55f + 0.45f * cos(elapsedSec * 1.8f + p.phaseRad)).coerceIn(0.35f, 1f)
        rotate(degrees = rot, pivot = Offset(cx, cy)) {
            petalPath.reset()
            petalPath.moveTo(cx, cy - r)
            petalPath.cubicTo(
                cx + r * 0.95f * flipScale, cy - r * 0.45f,
                cx + r * 0.85f * flipScale, cy + r * 0.65f,
                cx, cy + r
            )
            petalPath.cubicTo(
                cx - r * 0.85f * flipScale, cy + r * 0.65f,
                cx - r * 0.95f * flipScale, cy - r * 0.45f,
                cx, cy - r
            )
            petalPath.close()
            drawPath(path = petalPath, color = color)
        }
    }
}

private fun DrawScope.drawSpringFestivalAmbience(
    fireworks: List<FireworkBurstSpec>,
    elapsedSec: Float,
    isDark: Boolean,
    reducedMotion: Boolean
) {
    val w = size.width
    val h = size.height
    val goldColor = if (isDark) Color(0xFFF3CA6C) else Color(0xFFD69E2E)
    val vermilionColor = if (isDark) Color(0xFFFF6B5B) else Color(0xFFD93829)

    // 1. 顶部两侧极克制红金小鞭炮点缀（位于状态栏下方边角，绝不挡标题与卡片）
    val cornerY = 64.dp.toPx()
    val sparklePulse = if (reducedMotion) 0.7f else 0.55f + 0.45f * sin(elapsedSec * 5.2f)
    drawMiniFirecrackerCluster(
        origin = Offset(22.dp.toPx(), cornerY),
        vermilion = vermilionColor.copy(alpha = if (isDark) 0.34f else 0.24f),
        gold = goldColor.copy(alpha = (if (isDark) 0.52f else 0.40f) * sparklePulse)
    )
    drawMiniFirecrackerCluster(
        origin = Offset(w - 22.dp.toPx(), cornerY),
        vermilion = vermilionColor.copy(alpha = if (isDark) 0.34f else 0.24f),
        gold = goldColor.copy(alpha = (if (isDark) 0.52f else 0.40f) * sparklePulse)
    )

    // 2. 稀疏远景阻尼烟花绽放（借鉴 Konfetti 阻尼减速扩散 + 柔和渐隐）
    for (fw in fireworks) {
        val localT = if (reducedMotion) {
            0.48f
        } else {
            ((elapsedSec + fw.phaseOffsetSec) % fw.cycleSec) / fw.cycleSec
        }
        // 仅在周期前 45% 绽放消散，后 55% 保持留白克制
        if (localT > 0.45f) continue
        val p = (localT / 0.45f).coerceIn(0f, 1f)
        val dampedDist = 1f - (1f - p) * (1f - p) * (1f - p) // cubic ease-out 阻尼扩散
        val fade = if (p < 0.2f) p / 0.2f else ((1f - p) / 0.8f)
        val alpha = fade * (if (isDark) 0.34f else 0.22f)
        if (alpha <= 0.01f) continue

        val center = Offset(fw.centerXFraction * w, fw.centerYFraction * h)
        val maxR = fw.maxRadiusDp.dp.toPx()
        val burstColor = (if (fw.warmGold) goldColor else vermilionColor).copy(alpha = alpha)
        val gravityDrop = p * p * 10.dp.toPx()
        for (i in 0 until fw.rayCount) {
            val angle = (2.0 * PI * i / fw.rayCount).toFloat()
            val dist = maxR * dampedDist
            val dotCenter = Offset(
                x = center.x + cos(angle) * dist,
                y = center.y + sin(angle) * dist + gravityDrop
            )
            drawCircle(
                color = burstColor,
                radius = (2.2f - 0.9f * p).dp.toPx(),
                center = dotCenter
            )
        }
    }
}

private fun DrawScope.drawMiniFirecrackerCluster(
    origin: Offset,
    vermilion: Color,
    gold: Color
) {
    val segW = 4.2.dp.toPx()
    val segH = 8.5.dp.toPx()
    val offsets = listOf(
        Offset(-3.dp.toPx(), 0f) to -16f,
        Offset(3.dp.toPx(), 6.dp.toPx()) to 16f,
        Offset(-2.dp.toPx(), 13.dp.toPx()) to -12f
    )
    for ((delta, angle) in offsets) {
        val c = Offset(origin.x + delta.x, origin.y + delta.y)
        rotate(degrees = angle, pivot = c) {
            drawRect(
                color = vermilion,
                topLeft = Offset(c.x - segW * 0.5f, c.y - segH * 0.5f),
                size = Size(segW, segH)
            )
            drawLine(
                color = gold,
                start = Offset(c.x - segW * 0.5f, c.y - segH * 0.18f),
                end = Offset(c.x + segW * 0.5f, c.y - segH * 0.18f),
                strokeWidth = 1.dp.toPx()
            )
        }
    }
    // 底部微小金火花点
    drawCircle(
        color = gold,
        radius = 2.0.dp.toPx(),
        center = Offset(origin.x, origin.y + 22.dp.toPx())
    )
}

private fun DrawScope.drawSnowflakeGlyph(
    center: Offset,
    radius: Float,
    color: Color,
    rotationDeg: Float,
    strokeWidth: Float
) {
    rotate(degrees = rotationDeg, pivot = center) {
        for (i in 0 until 3) {
            val angle = (i * PI / 3.0).toFloat()
            val dx = cos(angle) * radius
            val dy = sin(angle) * radius
            drawLine(
                color = color,
                start = Offset(center.x - dx, center.y - dy),
                end = Offset(center.x + dx, center.y + dy),
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * 精致六角分叉冰晶雪花：6 条主干 + 6 组对称 V 型结晶分支 + 内环六角星结
 */
private fun DrawScope.drawDetailedSnowflake(
    center: Offset,
    radius: Float,
    color: Color,
    strokeScale: Float = 1f
) {
    val mainStroke = (1.35.dp.toPx() * strokeScale).coerceAtLeast(1f)
    val branchStroke = (1.05.dp.toPx() * strokeScale).coerceAtLeast(0.8f)
    val branchOriginFrac = 0.56f
    val branchLen = radius * 0.36f
    val innerHexR = radius * 0.27f

    val hexPath = Path()
    for (i in 0 until 6) {
        val deg = i * 60.0 - 90.0
        val rad = (deg * PI / 180.0).toFloat()
        val cosA = cos(rad)
        val sinA = sin(rad)
        val tip = Offset(center.x + cosA * radius, center.y + sinA * radius)

        // 主轴
        drawLine(
            color = color,
            start = center,
            end = tip,
            strokeWidth = mainStroke,
            cap = StrokeCap.Round
        )

        // 外侧对称 V 型晶枝
        val bx = center.x + cosA * (radius * branchOriginFrac)
        val by = center.y + sinA * (radius * branchOriginFrac)
        val leftRad = ((deg - 48.0) * PI / 180.0).toFloat()
        val rightRad = ((deg + 48.0) * PI / 180.0).toFloat()
        drawLine(
            color = color,
            start = Offset(bx, by),
            end = Offset(bx + cos(leftRad) * branchLen, by + sin(leftRad) * branchLen),
            strokeWidth = branchStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color,
            start = Offset(bx, by),
            end = Offset(bx + cos(rightRad) * branchLen, by + sin(rightRad) * branchLen),
            strokeWidth = branchStroke,
            cap = StrokeCap.Round
        )

        val hx = center.x + cosA * innerHexR
        val hy = center.y + sinA * innerHexR
        if (i == 0) hexPath.moveTo(hx, hy) else hexPath.lineTo(hx, hy)
    }
    hexPath.close()
    drawPath(
        path = hexPath,
        color = color,
        style = Stroke(width = branchStroke * 0.85f)
    )
}

/**
 * 底部悬浮栏 `+` 按钮右上角季节/节日微型挂件：
 * - 春节：红底金边菱形倒「福」
 * - 冬日：六瓣冰蓝/雪白雪晶
 * - 春日：五瓣柔和樱花
 */
@Composable
fun SeasonalAddButtonBadge(
    themeType: SeasonalThemeType,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    if (themeType == SeasonalThemeType.NONE) return
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.5f, h * 0.5f)
        when (themeType) {
            SeasonalThemeType.SPRING_FESTIVAL -> {
                val half = minOf(w, h) * 0.44f
                val diamond = Path().apply {
                    moveTo(center.x, center.y - half)
                    lineTo(center.x + half, center.y)
                    lineTo(center.x, center.y + half)
                    lineTo(center.x - half, center.y)
                    close()
                }
                drawPath(diamond, color = Color(0xFFD92B1E))
                drawPath(diamond, color = Color(0xFFF6D27A), style = Stroke(width = 1.1.dp.toPx()))
                // 倒「福」：旋转 180° 绘制金色小「福」字
                drawContext.canvas.nativeCanvas.apply {
                    save()
                    rotate(180f, center.x, center.y)
                    val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.parseColor("#FFE49B")
                        textSize = half * 1.05f
                        textAlign = android.graphics.Paint.Align.CENTER
                        isFakeBoldText = true
                    }
                    val fm = paint.fontMetrics
                    val baseline = center.y - (fm.ascent + fm.descent) * 0.5f
                    drawText("福", center.x, baseline, paint)
                    restore()
                }
            }
            SeasonalThemeType.WINTER -> {
                // 精致六瓣分叉结晶雪花（无生硬圆底外圈，柔和双层投影保证浅/深色冰蓝渐变按钮上清晰锐利）
                val outerR = minOf(w, h) * 0.45f
                val mainColor = if (isDark) Color(0xFFF4FAFF) else Color(0xFFFFFFFF)
                val accentColor = if (isDark) Color(0xFF9AD0FF) else Color(0xFFD6ECFF)
                val shadowColor = Color(0xFF0A2E5C).copy(alpha = if (isDark) 0.42f else 0.30f)
                drawDetailedSnowflake(
                    center = Offset(center.x, center.y + 0.9.dp.toPx()),
                    radius = outerR,
                    color = shadowColor,
                    strokeScale = 1.12f
                )
                drawDetailedSnowflake(
                    center = center,
                    radius = outerR,
                    color = mainColor,
                    strokeScale = 1f
                )
                // 中心冰晶六边形亮点
                drawCircle(
                    color = accentColor,
                    radius = outerR * 0.17f,
                    center = center
                )
                drawCircle(
                    color = mainColor,
                    radius = outerR * 0.09f,
                    center = center
                )
            }
            SeasonalThemeType.SPRING -> {
                val badgeR = minOf(w, h) * 0.44f
                val petalColor = if (isDark) Color(0xFFFFB5CA) else Color(0xFFF2789B)
                val centerDot = Color(0xFFFFE082)
                for (i in 0 until 5) {
                    val angle = (i * 72f - 90f)
                    val rad = (angle * PI / 180.0).toFloat()
                    val px = center.x + cos(rad) * badgeR * 0.42f
                    val py = center.y + sin(rad) * badgeR * 0.42f
                    drawCircle(
                        color = petalColor,
                        radius = badgeR * 0.34f,
                        center = Offset(px, py)
                    )
                }
                drawCircle(
                    color = centerDot,
                    radius = badgeR * 0.22f,
                    center = center
                )
            }
            SeasonalThemeType.NONE -> Unit
        }
    }
}
