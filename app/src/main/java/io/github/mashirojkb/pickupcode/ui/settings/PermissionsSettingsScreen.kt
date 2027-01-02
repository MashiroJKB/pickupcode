package io.github.mashirojkb.pickupcode.ui.settings

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ExcludeFromRecentsConfirmDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.SettingsBadgePalette
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import io.github.mashirojkb.pickupcode.util.RestrictedSettingsHelper

/**
 * 独立「权限与保活」设置页（仅保留系统授权与后台保活，共 3 组）：
 * - 短信权限：允许受限设置 / 读取短信
 * - 通知与提醒：通知读取权限（前置后台高耗电 + 自启动双保活门控，老用户运行期软拦截）/ 允许通知 / 锁屏显示通知内容 / 闹钟和提醒
 * - 后台运行：允许后台高耗电 / 允许自启动 / 隐藏后台卡片
 */
@Composable
fun PermissionsSettingsScreen(
    settings: AppSettings,
    hasSmsPermission: Boolean,
    hasNotificationAccess: Boolean,
    hasPostNotificationsPermission: Boolean,
    isLockscreenDetailsAlwaysShown: Boolean? = null,
    canScheduleExactAlarms: Boolean,
    isIgnoringBatteryOptimizations: Boolean,
    onRequestSmsPermission: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onRequestPostNotificationsPermission: () -> Unit,
    onOpenLockscreenDetailSettings: () -> Unit = {},
    onOpenExactAlarmSettings: () -> Unit,
    onRequestIgnoreBatteryOptimizations: () -> Unit,
    onOpenBackgroundAutoStartSettings: () -> Unit,
    onConfirmAutoStartDone: () -> Unit,
    onToggleExcludeFromRecents: (Boolean) -> Unit,
    onFeedbackMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val enabledTrailingColor = MaterialTheme.colorScheme.onSurfaceVariant
    val disabledTrailingColor = SettingsBadgePalette.red(isDark)
    val blueAccent = SettingsBadgePalette.blue(isDark)
    val groupedSurface = SettingsBadgePalette.neutralSurface(isDark)
    val listState = rememberLazyListState()
    val canScroll by remember(listState) {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }

    var showExcludeRecentsConfirmDialog by remember { mutableStateOf(false) }
    var showLockscreenDetailGuideDialog by remember { mutableStateOf(false) }
    var showKeepAliveGateDialog by remember { mutableStateOf(false) }

    val needsOemAutoStart = remember { PickupLiveUpdateManager.needsOemAutoStartStep() }
    val lockscreenDetailGuideText = remember { PickupLiveUpdateManager.resolveLockscreenDetailGuideText() }
    val isAutoStartReady = !needsOemAutoStart || settings.autoStartConfirmed
    val isBackgroundKeepAliveReady = isIgnoringBatteryOptimizations && isAutoStartReady

    SettingsSubPageScaffold(
        title = SettingsSubPage.PERMISSIONS.title,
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
            // 1. 短信权限
            item(key = "perm_sms_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "短信权限")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasSmsPermission) {
                            SettingsStandardActionRow(
                                icon = AppIcons.AdminPanelSettings,
                                badgeColor = SettingsBadgePalette.orange(isDark),
                                title = "允许受限设置",
                                subtitle = null,
                                trailingText = "去设置",
                                trailingColor = disabledTrailingColor,
                                onClick = {
                                    if (!RestrictedSettingsHelper.openAppDetailsSettings(context)) {
                                        onFeedbackMessage("无法打开系统应用信息页面")
                                    }
                                }
                            )
                            AppleInsetDivider(
                                startIndent = AppleCorners.SettingsDividerIndent,
                                endIndent = AppleCorners.SettingsRowPadding
                            )
                        }
                        SettingsStandardActionRow(
                            icon = AppIcons.Sms,
                            badgeColor = SettingsBadgePalette.green(isDark),
                            title = "读取短信",
                            subtitle = null,
                            trailingText = if (hasSmsPermission) "已开启" else "未开启",
                            trailingColor = if (hasSmsPermission) enabledTrailingColor else disabledTrailingColor,
                            onClick = onRequestSmsPermission
                        )
                    }
                }
            }

            // 2. 通知与提醒
            item(key = "perm_notification_card") {
                val notificationAccessTrailing = when {
                    !isBackgroundKeepAliveReady -> "需先开后台"
                    hasNotificationAccess -> "已开启"
                    else -> "未开启"
                }
                val notificationAccessTrailingColor = when {
                    !isBackgroundKeepAliveReady -> disabledTrailingColor
                    hasNotificationAccess -> enabledTrailingColor
                    else -> disabledTrailingColor
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "通知与提醒")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsStandardActionRow(
                            icon = AppIcons.NotificationsActive,
                            badgeColor = SettingsBadgePalette.red(isDark),
                            title = "通知读取权限",
                            subtitle = null,
                            trailingText = notificationAccessTrailing,
                            trailingColor = notificationAccessTrailingColor,
                            onClick = {
                                if (!isBackgroundKeepAliveReady) {
                                    showKeepAliveGateDialog = true
                                } else {
                                    onRequestNotificationAccess()
                                }
                            }
                        )
                        AppleInsetDivider(
                            startIndent = AppleCorners.SettingsDividerIndent,
                            endIndent = AppleCorners.SettingsRowPadding
                        )
                        SettingsStandardActionRow(
                            icon = AppIcons.Notifications,
                            badgeColor = SettingsBadgePalette.blue(isDark),
                            title = "允许通知",
                            subtitle = null,
                            trailingText = if (hasPostNotificationsPermission) "已开启" else "未开启",
                            trailingColor = if (hasPostNotificationsPermission) enabledTrailingColor else disabledTrailingColor,
                            onClick = onRequestPostNotificationsPermission
                        )
                        AppleInsetDivider(
                            startIndent = AppleCorners.SettingsDividerIndent,
                            endIndent = AppleCorners.SettingsRowPadding
                        )
                        SettingsStandardActionRow(
                            icon = AppIcons.Lock,
                            badgeColor = SettingsBadgePalette.indigo(isDark),
                            title = "锁屏显示通知内容",
                            subtitle = null,
                            trailingText = if (isLockscreenDetailsAlwaysShown == true) "始终显示" else "去设置",
                            trailingColor = if (isLockscreenDetailsAlwaysShown == true) enabledTrailingColor else disabledTrailingColor,
                            onClick = { showLockscreenDetailGuideDialog = true }
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            AppleInsetDivider(
                                startIndent = AppleCorners.SettingsDividerIndent,
                                endIndent = AppleCorners.SettingsRowPadding
                            )
                            SettingsStandardActionRow(
                                icon = AppIcons.Timer,
                                badgeColor = SettingsBadgePalette.amber(isDark),
                                title = "闹钟和提醒",
                                subtitle = null,
                                trailingText = if (canScheduleExactAlarms) "已开启" else "未开启",
                                trailingColor = if (canScheduleExactAlarms) enabledTrailingColor else disabledTrailingColor,
                                onClick = onOpenExactAlarmSettings
                            )
                        }
                    }
                }
            }

            // 3. 后台运行
            item(key = "perm_background_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "后台运行")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsStandardActionRow(
                            icon = AppIcons.BatteryChargingFull,
                            badgeColor = SettingsBadgePalette.green(isDark),
                            title = "允许后台高耗电",
                            subtitle = null,
                            trailingText = if (isIgnoringBatteryOptimizations) "已开启" else "未开启",
                            trailingColor = if (isIgnoringBatteryOptimizations) enabledTrailingColor else disabledTrailingColor,
                            onClick = onRequestIgnoreBatteryOptimizations
                        )
                        AppleInsetDivider(
                            startIndent = AppleCorners.SettingsDividerIndent,
                            endIndent = AppleCorners.SettingsRowPadding
                        )
                        SettingsStandardActionRow(
                            icon = AppIcons.Bolt,
                            badgeColor = SettingsBadgePalette.teal(isDark),
                            title = "允许自启动",
                            subtitle = null,
                            trailingText = if (isAutoStartReady) "已开启" else "未开启",
                            trailingColor = if (isAutoStartReady) enabledTrailingColor else disabledTrailingColor,
                            onClick = {
                                onOpenBackgroundAutoStartSettings()
                                onConfirmAutoStartDone()
                            }
                        )
                        AppleInsetDivider(
                            startIndent = AppleCorners.SettingsDividerIndent,
                            endIndent = AppleCorners.SettingsRowPadding
                        )
                        SettingsSwitchRow(
                            icon = AppIcons.VisibilityOff,
                            iconColor = SettingsBadgePalette.gray(isDark),
                            title = "隐藏后台卡片",
                            checked = settings.excludeFromRecents,
                            showDivider = false,
                            onCheckedChange = { target ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (target) {
                                    showExcludeRecentsConfirmDialog = true
                                } else {
                                    onToggleExcludeFromRecents(false)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    if (showKeepAliveGateDialog) {
        val missingText = when {
            !isIgnoringBatteryOptimizations && !isAutoStartReady ->
                "通知识别依赖后台保活，请先开启「允许后台高耗电」和「允许自启动」后再启用通知读取权限。"
            !isIgnoringBatteryOptimizations ->
                "通知识别依赖后台保活，请先开启「允许后台高耗电」后再启用通知读取权限。"
            else ->
                "通知识别依赖后台保活，请先开启「允许自启动」后再启用通知读取权限。"
        }
        val primaryButtonText = when {
            !isIgnoringBatteryOptimizations -> "开启后台高耗电"
            else -> "开启自启动"
        }
        SpringGlassDialog(onDismissRequest = { showKeepAliveGateDialog = false }) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "请先开启后台保活",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = missingText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LiquidGlassCapsuleButton(
                        onClick = { dismiss() },
                        containerColor = groupedSurface,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "取消",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                    LiquidGlassCapsuleButton(
                        onClick = {
                            dismiss {
                                if (!isIgnoringBatteryOptimizations) {
                                    onRequestIgnoreBatteryOptimizations()
                                } else {
                                    onOpenBackgroundAutoStartSettings()
                                    onConfirmAutoStartDone()
                                }
                            }
                        },
                        containerColor = blueAccent,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = primaryButtonText,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    if (showExcludeRecentsConfirmDialog) {
        ExcludeFromRecentsConfirmDialog(
            onDismiss = { showExcludeRecentsConfirmDialog = false },
            onConfirmEnable = {
                showExcludeRecentsConfirmDialog = false
                onToggleExcludeFromRecents(true)
            }
        )
    }

    if (showLockscreenDetailGuideDialog) {
        SpringGlassDialog(onDismissRequest = { showLockscreenDetailGuideDialog = false }) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "锁屏显示通知内容",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = lockscreenDetailGuideText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LiquidGlassCapsuleButton(
                        onClick = { dismiss() },
                        containerColor = groupedSurface,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "取消",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                    LiquidGlassCapsuleButton(
                        onClick = {
                            dismiss {
                                onOpenLockscreenDetailSettings()
                            }
                        },
                        containerColor = blueAccent,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "前往设置",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
