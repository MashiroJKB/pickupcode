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
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeLight
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.util.AppIconStyle

/**
 * 设置页一级目录：
 * - 顶部权限缺失提醒横幅（全部授权后自动隐藏）
 * - 5 个独立一级分类入口，彻底隔离长按拖动排序与主列表滚动冲突
 */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    hasSmsPermission: Boolean,
    hasNotificationAccess: Boolean = false,
    canPostPromotedNotifications: Boolean = true,
    activeAppIconStyle: AppIconStyle = AppIconStyle.HARA,
    appVersionName: String = "3.8.2",
    onRequestSmsPermission: () -> Unit,
    onRequestNotificationAccess: () -> Unit = {},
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

    val liveUpdateRomStatus = remember(canPostPromotedNotifications) {
        PickupLiveUpdateManager.detectLiveUpdateRomStatus(
            canPostPromotedNotifications = canPostPromotedNotifications
        )
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusBarTop + 14.dp,
            bottom = 116.dp + navBarBottom
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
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

        // 未开启短信或通知读取权限时置顶展示授权横幅，全授权后自动隐藏
        if (!hasSmsPermission || !hasNotificationAccess) {
            item(key = "permissions_card") {
                val primaryColor = MaterialTheme.colorScheme.primary
                Column(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    if (!hasSmsPermission) {
                        PermissionStatusRow(
                            icon = AppIcons.Sms,
                            title = "短信读取权限未开启",
                            subtitle = "开启后自动扫描最近 7 天取件短信",
                            accentColor = orangeAccent,
                            buttonColor = primaryColor,
                            buttonText = "去开启",
                            onClick = onRequestSmsPermission
                        )
                    }
                    if (!hasSmsPermission && !hasNotificationAccess) {
                        AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                    }
                    if (!hasNotificationAccess) {
                        PermissionStatusRow(
                            icon = AppIcons.NotificationsActive,
                            title = "通知读取权限未开启",
                            subtitle = "开启后自动识别电商与快递应用通知",
                            accentColor = orangeAccent,
                            buttonColor = primaryColor,
                            buttonText = "去开启",
                            onClick = onRequestNotificationAccess
                        )
                    }
                }
            }
        }

        // 5 个一级分类入口
        item(key = "settings_directory_card") {
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = AppleCorners.OuterCard)
            ) {
                SettingsActionRow(
                    icon = AppIcons.Palette,
                    iconColor = Color(0xFFCC8E55),
                    title = SettingsSubPage.APPEARANCE.title,
                    subtitle = "图标、排序与快捷入口",
                    trailingText = activeAppIconStyle.displayName,
                    isExternalLink = false,
                    showDivider = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.APPEARANCE)
                    }
                )
                SettingsActionRow(
                    icon = AppIcons.Rule,
                    iconColor = blueAccent,
                    title = SettingsSubPage.RULES.title,
                    subtitle = "快递房规则、屏蔽词与模拟测试",
                    trailingText = "${settings.stationRules.size} 组",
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
                    title = SettingsSubPage.NOTIFICATION_BACKGROUND.title,
                    subtitle = if (liveUpdateRomStatus.useIslandTerminology) {
                        "灵动岛、锁屏常驻与后台保活"
                    } else {
                        "实况通知、锁屏常驻与后台保活"
                    },
                    trailingText = if (settings.liveUpdateEnabled) "已开启" else "已关闭",
                    isExternalLink = false,
                    showDivider = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSubPage(SettingsSubPage.NOTIFICATION_BACKGROUND)
                    }
                )
                SettingsActionRow(
                    icon = AppIcons.Storage,
                    iconColor = purpleAccent,
                    title = SettingsSubPage.DATA_BACKUP.title,
                    subtitle = "本地全量备份恢复与历史清理",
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
                    subtitle = "检查更新、开源主页与支持开发者",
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
