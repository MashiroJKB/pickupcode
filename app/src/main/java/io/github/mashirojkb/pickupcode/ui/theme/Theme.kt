package io.github.mashirojkb.pickupcode.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * 全库设置页语义徽标色表唯一真源（方案 A：经典 Apple 语义实心徽标 + 浅/深色成对映射）。
 * 严禁在任意设置页面局部声明散装强调色或手写裸 Color(0xFF...)。
 */
object SettingsBadgePalette {
    fun green(isDark: Boolean): Color = if (isDark) Color(0xFF30D158) else Color(0xFF34C759)
    fun blue(isDark: Boolean): Color = if (isDark) Color(0xFF0A84FF) else Color(0xFF007AFF)
    fun orange(isDark: Boolean): Color = if (isDark) Color(0xFFFF9F0A) else Color(0xFFFF9500)
    fun red(isDark: Boolean): Color = if (isDark) Color(0xFFFF453A) else Color(0xFFFF3B30)
    fun purple(isDark: Boolean): Color = if (isDark) Color(0xFFBF5AF2) else Color(0xFFAF52DE)
    fun teal(isDark: Boolean): Color = if (isDark) Color(0xFF64D2FF) else Color(0xFF32ADE6)
    fun indigo(isDark: Boolean): Color = if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)
    fun amber(isDark: Boolean): Color = if (isDark) Color(0xFFFFD60A) else Color(0xFFE5A000)
    fun gray(isDark: Boolean): Color = if (isDark) Color(0xFF98989D) else Color(0xFF8E8E93)
    fun pink(isDark: Boolean): Color = if (isDark) Color(0xFFFF375F) else Color(0xFFFF2D55)

    // 高对比度文本状态绿/橙（用于浅/深色文字状态词）
    fun statusGreenText(isDark: Boolean): Color = if (isDark) AppleGreenDark else AppleGreenTextLight
    fun statusOrangeText(isDark: Boolean): Color = if (isDark) AppleOrangeDark else AppleOrangeTextLight
    fun neutralSurface(isDark: Boolean): Color = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    fun pillSurface(isDark: Boolean): Color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF1C1C1E).copy(alpha = 0.055f)
    fun subtleBorder(isDark: Boolean): Color = if (isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF1C1C1E).copy(alpha = 0.065f)
}

private val DarkColorScheme = darkColorScheme(
    primary = AppleBlueDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF173054),
    onPrimaryContainer = Color(0xFFD6E8FF),
    secondary = AppleGreenDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF173A26),
    onSecondaryContainer = Color(0xFFC8F7D6),
    tertiary = AppleOrangeDark,
    onTertiary = Color.White,
    background = Color(0xFF000000),
    onBackground = Color(0xFFFFFFFF),
    surface = Color(0xFF1C1C1E),
    onSurface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFF2C2C2E),
    onSurfaceVariant = Color(0xFF98989F),
    outline = Color(0xFF48484A),
    outlineVariant = Color(0xFF38383A),
    error = AppleRedDark,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = AppleBlueLight,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE5F1FF),
    onPrimaryContainer = Color(0xFF00326E),
    secondary = AppleGreenLight,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3F9E8),
    onSecondaryContainer = Color(0xFF0B4620),
    tertiary = AppleOrangeLight,
    onTertiary = Color.White,
    background = Color(0xFFF2F2F7),
    onBackground = Color(0xFF1C1C1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1C1E),
    surfaceVariant = Color(0xFFF2F2F7),
    onSurfaceVariant = Color(0xFF636366),
    outline = Color(0xFFC7C7CC),
    outlineVariant = Color(0xFFE5E5EA),
    error = AppleRedLight,
    onError = Color.White
)

private val AppShapes = Shapes(
    extraSmall = AppleCorners.MicroElementShape,
    small = AppleCorners.SmallElementShape,
    medium = AppleCorners.InnerCardShape,
    large = AppleCorners.OuterCardShape,
    extraLarge = AppleCorners.OuterCardShape
)

@Composable
fun PickupCodeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
