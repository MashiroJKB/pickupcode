package io.github.mashirojkb.pickupcode.ui.settings

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeLight
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text

/**
 * 设置页一级目录：
 * - 6 个独立一级分类入口（外观与布局 / 识别与规则 / 通知 / 权限 / 数据与备份 / 关于与更新）
 * - 极简呈现：移除全部注释性质文本，仅在「关于与更新」保留版本号展示
 */
@Composable
fun SettingsScreen(
    appVersionName: String = "3.8.5",
    onOpenSubPage: (SettingsSubPage) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val greenAccent = if (isDark) AppleGreenDark else AppleGreenLight
    val orangeAccent = if (isDark) AppleOrangeDark else AppleOrangeLight
    val purpleAccent = if (isDark) Color(0xFFBF5AF2) else Color(0xFFAF52DE)
    val indigoAccent = if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)
    val tealAccent = if (isDark) Color(0xFF64D2FF) else Color(0xFF32ADE6)

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusBarTop + 14.dp,
            bottom = 116.dp + navBarBottom
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "settings_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Text(
                        text = "设置",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        softWrap = false,
                        maxLines = 1,
                        modifier = Modifier.semantics { heading() }
                    )
                }
            }
        }

        // 组 1：核心功能（识别与规则 / 通知 / 权限）
        item(key = "settings_group_core") {
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
            ) {
                SettingsActionRow(
                    icon = AppIcons.Rule,
                    iconColor = blueAccent,
                    title = SettingsSubPage.RULES.title,
                    subtitle = null,
                    trailingText = null,
                    isExternalLink = false,
                    showDivider = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.RULES)
                    }
                )
                SettingsActionRow(
                    icon = AppIcons.NotificationsActive,
                    iconColor = greenAccent,
                    title = SettingsSubPage.NOTIFICATIONS.title,
                    subtitle = null,
                    trailingText = null,
                    isExternalLink = false,
                    showDivider = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.NOTIFICATIONS)
                    }
                )
                SettingsActionRow(
                    icon = AppIcons.AdminPanelSettings,
                    iconColor = orangeAccent,
                    title = SettingsSubPage.PERMISSIONS.title,
                    subtitle = null,
                    trailingText = null,
                    isExternalLink = false,
                    showDivider = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.PERMISSIONS)
                    }
                )
            }
        }

        // 组 2：个性外观与快捷扩展（外观与布局 / 快捷入口与组件）
        item(key = "settings_group_personal") {
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
            ) {
                SettingsActionRow(
                    icon = AppIcons.Palette,
                    iconColor = Color(0xFFCC8E55),
                    title = SettingsSubPage.APPEARANCE.title,
                    subtitle = null,
                    trailingText = null,
                    isExternalLink = false,
                    showDivider = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.APPEARANCE)
                    }
                )
                SettingsActionRow(
                    icon = AppIcons.Widgets,
                    iconColor = tealAccent,
                    title = SettingsSubPage.SHORTCUTS_WIDGETS.title,
                    subtitle = null,
                    trailingText = null,
                    isExternalLink = false,
                    showDivider = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.SHORTCUTS_WIDGETS)
                    }
                )
            }
        }

        // 组 3：数据维护与关于更新
        item(key = "settings_group_about") {
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
            ) {
                SettingsActionRow(
                    icon = AppIcons.Storage,
                    iconColor = purpleAccent,
                    title = SettingsSubPage.DATA_BACKUP.title,
                    subtitle = null,
                    trailingText = null,
                    isExternalLink = false,
                    showDivider = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.DATA_BACKUP)
                    }
                )
                SettingsActionRow(
                    icon = AppIcons.Info,
                    iconColor = indigoAccent,
                    title = SettingsSubPage.ABOUT_UPDATE.title,
                    subtitle = null,
                    trailingText = "v$appVersionName",
                    isExternalLink = false,
                    showDivider = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.ABOUT_UPDATE)
                    }
                )
            }
        }
    }
}
