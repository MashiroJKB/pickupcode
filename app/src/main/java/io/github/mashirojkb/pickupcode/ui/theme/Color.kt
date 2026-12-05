package io.github.mashirojkb.pickupcode.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

// Apple HIG System Palette (Light & Dark Adaptive, WCAG AA Accessible Variants)
val AppleBlueLight = Color(0xFF007AFF)
val AppleBlueDark = Color(0xFF0A84FF)

val AppleGreenLight = Color(0xFF248A3D)
val AppleGreenDark = Color(0xFF30D158)
val AppleGreenButtonDark = Color(0xFF239641)

val AppleOrangeLight = Color(0xFFC95B00)
val AppleOrangeDark = Color(0xFFFF9F0A)

val AppleRedLight = Color(0xFFE02820)
val AppleRedDark = Color(0xFFFF453A)

/**
 * 依据 sRGB 相对亮度自动返回高对比度前景色（WCAG AA/AAA）：
 * 解决暗黑模式下亮黄(#FFD60A)/冰川青(#40C8E0)/翡翠绿(#30D158)/活力橙(#FF9F0A)实心胶囊配白字对比度不足问题。
 */
fun accessibleOnAccentColor(background: Color): Color {
    return if (background.luminance() > 0.36f) {
        Color(0xFF0F172A)
    } else {
        Color.White
    }
}

// 身份码跳转链路品牌渐变色
val CainiaoBlueStart = Color(0xFF006EFF)
val CainiaoBlueEnd = Color(0xFF0055D4)

val TaobaoOrangeStart = Color(0xFFFF6A00)
val TaobaoOrangeEnd = Color(0xFFFF2E00)

val PinduoduoRedStart = Color(0xFFE12A1F)
val PinduoduoRedEnd = Color(0xFFC8161D)

val JdRedStart = Color(0xFFFF301A)
val JdRedEnd = Color(0xFFE01F14)

val DouyinRedStart = Color(0xFFFE2C55)
val DouyinRedEnd = Color(0xFFE01E48)

// 快递房专属高辨识度 Apple 色彩（浅色采用 WCAG 强化可读色阶，支持任意编号循环映射）
fun stationAccentColor(stationNumber: Int, isDark: Boolean): Color {
    if (stationNumber <= 0) {
        return if (isDark) Color(0xFFFFD60A) else Color(0xFFB85D00) // ？ 待分类琥珀黄
    }
    return when ((stationNumber - 1) % 7 + 1) {
        1 -> if (isDark) Color(0xFF0A84FF) else Color(0xFF007AFF) // 科技蓝
        2 -> if (isDark) Color(0xFF30D158) else Color(0xFF248A3D) // 翡翠绿
        3 -> if (isDark) Color(0xFFFF9F0A) else Color(0xFFC95B00) // 活力橙
        4 -> if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6) // 靛青紫
        5 -> if (isDark) Color(0xFF40C8E0) else Color(0xFF00829E) // 冰川青
        6 -> if (isDark) Color(0xFFBF5AF2) else Color(0xFF9B38D0) // 霓虹紫
        else -> if (isDark) Color(0xFFFF375F) else Color(0xFFD91F47) // 珊瑚红
    }
}
