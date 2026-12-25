package io.github.mashirojkb.pickupcode.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Phase 2.2：长辈模式（中等力度）排版与触控热区缩放 token：
 * - 仅精准放大核心信息（取件码、快递房标题、商品备注、设置行标题、按钮文字）并提升最小触控热区至 >= 56dp；
 * - 对顶栏标题、胶囊按钮与分段控件施加独立限幅，确保简/繁/英三语均不裁断不爆版；
 * - 关闭后 100% 回到 Default 无损还原。
 */
@Immutable
data class ElderModeMetrics(
    val enabled: Boolean,
    val codeScale: Float,
    val titleScale: Float,
    val bodyScale: Float,
    val minRowHeight: Dp,
    val minActionHeight: Dp,
    val stationTitleSp: TextUnit,
    val elderDoneButtonHeight: Dp
) {
    fun scaleCode(baseSp: Float): TextUnit = (baseSp * codeScale).coerceAtMost(32f).sp
    fun scaleTitle(baseSp: Float): TextUnit = (baseSp * titleScale).coerceAtMost(22f).sp
    fun scaleBody(baseSp: Float): TextUnit = (baseSp * bodyScale).coerceAtMost(19f).sp

    companion object {
        val Default = ElderModeMetrics(
            enabled = false,
            codeScale = 1f,
            titleScale = 1f,
            bodyScale = 1f,
            minRowHeight = 46.dp,
            minActionHeight = 40.dp,
            stationTitleSp = 16.sp,
            elderDoneButtonHeight = 36.dp
        )

        val Elder = ElderModeMetrics(
            enabled = true,
            codeScale = 1.30f,
            titleScale = 1.26f,
            bodyScale = 1.30f,
            minRowHeight = 58.dp,
            minActionHeight = 56.dp,
            stationTitleSp = 21.sp,
            elderDoneButtonHeight = 44.dp
        )

        fun forEnabled(enabled: Boolean): ElderModeMetrics = if (enabled) Elder else Default
    }
}

val LocalElderMode = staticCompositionLocalOf { ElderModeMetrics.Default }
