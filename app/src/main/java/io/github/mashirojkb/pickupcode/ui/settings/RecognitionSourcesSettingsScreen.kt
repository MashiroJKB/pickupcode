package io.github.mashirojkb.pickupcode.ui.settings

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.service.PickupNotificationListenerService
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ExcludedCodeTokensDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.SettingsBadgePalette
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass

/**
 * 独立「识别与来源」设置页：
 * - 分组「通知来源」：监听应用 / 历史通知
 * - 分组「自动识别」：打开时识别剪贴板 / 自动添加新快递房 / 截图识别后删原图 / 误识别屏蔽词
 */
@Composable
fun RecognitionSourcesSettingsScreen(
    settings: AppSettings,
    notificationHistoryCount: Int,
    initialOpenExcludedTokens: Boolean = false,
    onOpenNotificationApps: () -> Unit,
    onOpenNotificationHistory: () -> Unit,
    onToggleAutoReadClipboardOnLaunch: (Boolean) -> Unit,
    onToggleAutoAddNewStation: (Boolean) -> Unit,
    onToggleAutoDeleteScreenshotAfterOcr: (Boolean) -> Unit,
    onAddExcludedCodeToken: (String) -> Unit,
    onRemoveExcludedCodeToken: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val listState = rememberLazyListState()
    val canScroll by remember(listState) {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }
    var showExcludedTokensDialog by remember { mutableStateOf(initialOpenExcludedTokens) }

    val commonPackages = remember(context) {
        PickupNotificationListenerService.resolveCommonPackages(context)
    }
    val appsSummary = when {
        settings.notificationListenAllApps && settings.excludedNotificationPackages.isEmpty() -> "全部应用"
        !settings.notificationListenAllApps && settings.includedNotificationPackages == commonPackages -> "仅常见"
        else -> "自定义"
    }
    val historySummary = if (notificationHistoryCount > 0) {
        "$notificationHistoryCount 条"
    } else {
        "去扫描"
    }

    SettingsSubPageScaffold(
        title = SettingsSubPage.RECOGNITION_SOURCES.title,
        onBack = onBack,
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            state = listState,
            userScrollEnabled = canScroll,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. 通知来源
            item(key = "recog_notification_sources_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "通知来源")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsStandardActionRow(
                            icon = AppIcons.Apps,
                            badgeColor = SettingsBadgePalette.blue(isDark),
                            title = "监听应用",
                            subtitle = null,
                            trailingText = appsSummary,
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onOpenNotificationApps
                        )
                        AppleInsetDivider(
                            startIndent = AppleCorners.SettingsDividerIndent,
                            endIndent = AppleCorners.SettingsRowPadding
                        )
                        SettingsStandardActionRow(
                            icon = AppIcons.History,
                            badgeColor = SettingsBadgePalette.indigo(isDark),
                            title = "历史通知",
                            subtitle = null,
                            trailingText = historySummary,
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onOpenNotificationHistory
                        )
                    }
                }
            }

            // 2. 自动识别
            item(key = "recog_auto_recognition_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "自动识别")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsSwitchRow(
                            icon = AppIcons.ContentPaste,
                            iconColor = SettingsBadgePalette.teal(isDark),
                            title = "打开时识别剪贴板",
                            checked = settings.autoReadClipboardOnLaunch,
                            showDivider = true,
                            onCheckedChange = onToggleAutoReadClipboardOnLaunch
                        )
                        SettingsSwitchRow(
                            icon = AppIcons.Storefront,
                            iconColor = SettingsBadgePalette.orange(isDark),
                            title = "自动添加新快递房",
                            checked = settings.autoAddNewStation,
                            showDivider = true,
                            onCheckedChange = onToggleAutoAddNewStation
                        )
                        SettingsSwitchRow(
                            icon = AppIcons.DeleteOutline,
                            iconColor = SettingsBadgePalette.purple(isDark),
                            title = "截图识别后删原图",
                            checked = settings.autoDeleteScreenshotAfterOcr,
                            showDivider = true,
                            onCheckedChange = onToggleAutoDeleteScreenshotAfterOcr
                        )
                        SettingsStandardActionRow(
                            icon = AppIcons.Block,
                            badgeColor = SettingsBadgePalette.red(isDark),
                            title = "误识别屏蔽词",
                            subtitle = null,
                            trailingText = if (settings.excludedCodeTokens.isEmpty()) {
                                "未添加"
                            } else {
                                "${settings.excludedCodeTokens.size} 项"
                            },
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { showExcludedTokensDialog = true }
                        )
                    }
                }
            }
        }
    }

    if (showExcludedTokensDialog) {
        ExcludedCodeTokensDialog(
            excludedTokens = settings.excludedCodeTokens,
            onAddToken = onAddExcludedCodeToken,
            onRemoveToken = onRemoveExcludedCodeToken,
            onDismiss = { showExcludedTokensDialog = false }
        )
    }
}
