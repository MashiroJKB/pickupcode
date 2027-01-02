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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.SupportPosterDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.SettingsBadgePalette
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text

/**
 * 设置页一级目录（无组标题 · 三卡片布局 · 4 + 2 + 4 共 10 项）：
 * - 卡片 1：权限与保活 / 识别与来源 / 快递房管理 / 提醒与通知
 * - 卡片 2：外观与首页 / 桌面与快捷
 * - 卡片 3：数据与备份 / 常见问题 / 关于与更新 / 支持开发者
 */
@Composable
fun SettingsScreen(
    appVersionName: String,
    isPermissionsReady: Boolean = false,
    onOpenSubPage: (SettingsSubPage) -> Unit,
    onFeedbackMessage: (String) -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var showSupportPosterDialog by remember { mutableStateOf(false) }
    val canScroll by remember(listState) {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }

    LazyColumn(
        state = listState,
        userScrollEnabled = canScroll,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusBarTop + 14.dp,
            bottom = 116.dp + navBarBottom
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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

        // 卡片 1（4 项）：权限与保活 / 识别与来源 / 快递房管理 / 提醒与通知
        item(key = "settings_group_core") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
            ) {
                SettingsActionRow(
                    icon = AppIcons.VerifiedUser,
                    iconColor = SettingsBadgePalette.green(isDark),
                    title = SettingsSubPage.PERMISSIONS.title,
                    showDivider = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.PERMISSIONS)
                    }
                )
                SettingsActionRow(
                    icon = AppIcons.AutoAwesome,
                    iconColor = SettingsBadgePalette.blue(isDark),
                    title = SettingsSubPage.RECOGNITION_SOURCES.title,
                    showDivider = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.RECOGNITION_SOURCES)
                    }
                )
                SettingsActionRow(
                    icon = AppIcons.Storefront,
                    iconColor = SettingsBadgePalette.orange(isDark),
                    title = SettingsSubPage.STATION_MANAGEMENT.title,
                    showDivider = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.STATION_MANAGEMENT)
                    }
                )
                SettingsActionRow(
                    icon = AppIcons.NotificationsActive,
                    iconColor = SettingsBadgePalette.red(isDark),
                    title = SettingsSubPage.NOTIFICATIONS.title,
                    showDivider = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.NOTIFICATIONS)
                    }
                )
            }
        }

        // 卡片 2（2 项）：外观与首页 / 桌面与快捷
        item(key = "settings_group_personal") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
            ) {
                SettingsActionRow(
                    icon = AppIcons.Palette,
                    iconColor = SettingsBadgePalette.purple(isDark),
                    title = SettingsSubPage.APPEARANCE.title,
                    showDivider = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.APPEARANCE)
                    }
                )
                SettingsActionRow(
                    icon = AppIcons.Widgets,
                    iconColor = SettingsBadgePalette.teal(isDark),
                    title = SettingsSubPage.SHORTCUTS_WIDGETS.title,
                    showDivider = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.SHORTCUTS_WIDGETS)
                    }
                )
            }
        }

        // 卡片 3（4 项）：数据与备份 / 常见问题 / 支持开发者 / 关于与更新
        item(key = "settings_group_about") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
            ) {
                SettingsActionRow(
                    icon = AppIcons.Backup,
                    iconColor = SettingsBadgePalette.indigo(isDark),
                    title = SettingsSubPage.DATA_BACKUP.title,
                    showDivider = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.DATA_BACKUP)
                    }
                )
                SettingsActionRow(
                    icon = AppIcons.HelpOutline,
                    iconColor = SettingsBadgePalette.amber(isDark),
                    title = SettingsSubPage.FAQ.title,
                    showDivider = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.FAQ)
                    }
                )
                SettingsActionRow(
                    icon = AppIcons.Favorite,
                    iconColor = SettingsBadgePalette.pink(isDark),
                    title = "支持开发者",
                    showDivider = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showSupportPosterDialog = true
                    }
                )
                SettingsActionRow(
                    icon = AppIcons.Info,
                    iconColor = SettingsBadgePalette.gray(isDark),
                    title = SettingsSubPage.ABOUT_UPDATE.title,
                    trailingText = "v$appVersionName",
                    showDivider = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.ABOUT_UPDATE)
                    }
                )
            }
        }
    }

    if (showSupportPosterDialog) {
        SupportPosterDialog(
            onDismiss = { showSupportPosterDialog = false },
            onFeedbackMessage = onFeedbackMessage
        )
    }
}
