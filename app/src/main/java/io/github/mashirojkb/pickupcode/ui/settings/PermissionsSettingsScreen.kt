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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.settingsRowClick
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ExcludeFromRecentsConfirmDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenTextLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeLight
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import io.github.mashirojkb.pickupcode.util.RestrictedSettingsHelper

/**
 * 独立「权限」设置页：
 * 集中列出应用所有按需权限与后台运行项，用户完全自主按需开启，首次安装不再强制弹窗要求授权。
 */
@Composable
fun PermissionsSettingsScreen(
    settings: AppSettings,
    hasSmsPermission: Boolean,
    hasNotificationAccess: Boolean,
    notificationHistoryCount: Int = 0,
    hasPostNotificationsPermission: Boolean,
    isLockscreenDetailsAlwaysShown: Boolean? = null,
    canScheduleExactAlarms: Boolean,
    isIgnoringBatteryOptimizations: Boolean,
    onRequestSmsPermission: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onOpenNotificationApps: () -> Unit = {},
    onOpenNotificationHistory: () -> Unit = {},
    onToggleIncludeSmsAppNotifications: (Boolean) -> Unit,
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
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val statusGreenText = if (isDark) AppleGreenDark else AppleGreenTextLight
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val indigoAccent = if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)
    val tealAccent = if (isDark) Color(0xFF30D158) else Color(0xFF34C759)
    val listState = rememberLazyListState()

    var showExcludeRecentsConfirmDialog by remember { mutableStateOf(false) }
    var showLockscreenDetailGuideDialog by remember { mutableStateOf(false) }
    val needsOemAutoStart = remember { PickupLiveUpdateManager.needsOemAutoStartStep() }
    val lockscreenDetailGuideText = remember { PickupLiveUpdateManager.resolveLockscreenDetailGuideText() }
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)

    SettingsSubPageScaffold(
        title = SettingsSubPage.PERMISSIONS.title,
        onBack = onBack,
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. 短信识别（受限设置放行 / 读取系统短信 / 读取短信通知）
            item(key = "perm_sms_recognition_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "短信识别")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasSmsPermission) {
                            SettingsStandardActionRow(
                                icon = AppIcons.Security,
                                badgeColor = indigoAccent,
                                title = "解除受限设置",
                                subtitle = null,
                                trailingText = "去设置",
                                trailingColor = blueAccent,
                                onClick = {
                                    if (!RestrictedSettingsHelper.openAppDetailsSettings(context)) {
                                        onFeedbackMessage("无法打开系统应用信息页面")
                                    }
                                }
                            )
                            AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)
                        }
                        SettingsStandardActionRow(
                            icon = AppIcons.Sms,
                            badgeColor = if (hasSmsPermission) statusGreen else statusAmber,
                            title = "读取系统短信",
                            subtitle = null,
                            trailingText = if (hasSmsPermission) "已开启" else "去开启",
                            trailingColor = if (hasSmsPermission) statusGreenText else blueAccent,
                            onClick = onRequestSmsPermission
                        )
                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsRowClick {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleIncludeSmsAppNotifications(!settings.includeSmsAppNotifications)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AppleSettingsIconBadge(
                                    icon = AppIcons.Sms,
                                    containerColor = if (settings.includeSmsAppNotifications) statusGreen else blueAccent
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "读取短信通知",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            LiquidSwitch(
                                checked = settings.includeSmsAppNotifications,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleIncludeSmsAppNotifications(enabled)
                                }
                            )
                        }
                    }
                }
            }

            // 2. 通知识别（读取应用通知 / 监听应用管理 / 历史通知记录）
            item(key = "perm_notification_recognition_card") {
                val appsSummary = when {
                    settings.notificationListenAllApps && settings.excludedNotificationPackages.isEmpty() -> "全部应用"
                    settings.notificationListenAllApps -> "已排除 ${settings.excludedNotificationPackages.size} 个"
                    else -> "已选 ${settings.includedNotificationPackages.size} 个"
                }
                val historySummary = if (notificationHistoryCount > 0) {
                    "$notificationHistoryCount 条"
                } else {
                    "去扫描"
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "通知识别")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsStandardActionRow(
                            icon = AppIcons.MarkEmailRead,
                            badgeColor = if (hasNotificationAccess) statusGreen else statusAmber,
                            title = "读取应用通知",
                            subtitle = null,
                            trailingText = if (hasNotificationAccess) "已开启" else "去开启",
                            trailingColor = if (hasNotificationAccess) statusGreenText else blueAccent,
                            onClick = onRequestNotificationAccess
                        )
                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)
                        SettingsStandardActionRow(
                            icon = AppIcons.Apps,
                            badgeColor = blueAccent,
                            title = "监听应用管理",
                            subtitle = null,
                            trailingText = appsSummary,
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onOpenNotificationApps
                        )
                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)
                        SettingsStandardActionRow(
                            icon = AppIcons.History,
                            badgeColor = indigoAccent,
                            title = "历史通知记录",
                            subtitle = null,
                            trailingText = historySummary,
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = onOpenNotificationHistory
                        )
                    }
                }
            }

            // 2. 提醒与定时权限
            item(key = "perm_notification_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "提醒与定时")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsStandardActionRow(
                            icon = AppIcons.NotificationsActive,
                            badgeColor = if (hasPostNotificationsPermission) statusGreen else statusAmber,
                            title = "通知权限",
                            subtitle = null,
                            trailingText = if (hasPostNotificationsPermission) "已开启" else "去开启",
                            trailingColor = if (hasPostNotificationsPermission) statusGreenText else blueAccent,
                            onClick = onRequestPostNotificationsPermission
                        )
                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)
                        SettingsStandardActionRow(
                            icon = AppIcons.Lock,
                            badgeColor = if (isLockscreenDetailsAlwaysShown == true) statusGreen else indigoAccent,
                            title = "锁屏通知详情",
                            subtitle = null,
                            trailingText = if (isLockscreenDetailsAlwaysShown == true) "始终显示" else "去设置",
                            trailingColor = if (isLockscreenDetailsAlwaysShown == true) statusGreenText else blueAccent,
                            onClick = { showLockscreenDetailGuideDialog = true }
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)
                            SettingsStandardActionRow(
                                icon = AppIcons.AccessTime,
                                badgeColor = if (canScheduleExactAlarms) statusGreen else statusAmber,
                                title = "闹钟与提醒权限",
                                subtitle = null,
                                trailingText = if (canScheduleExactAlarms) "已开启" else "去开启",
                                trailingColor = if (canScheduleExactAlarms) statusGreenText else blueAccent,
                                onClick = onOpenExactAlarmSettings
                            )
                        }
                    }
                }
            }

            // 3. 后台运行与保活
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
                            badgeColor = if (isIgnoringBatteryOptimizations) tealAccent else statusAmber,
                            title = "允许后台高耗电",
                            subtitle = null,
                            trailingText = if (isIgnoringBatteryOptimizations) "已开启" else "去开启",
                            trailingColor = if (isIgnoringBatteryOptimizations) statusGreenText else blueAccent,
                            onClick = onRequestIgnoreBatteryOptimizations
                        )
                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)
                        SettingsStandardActionRow(
                            icon = AppIcons.PlayArrow,
                            badgeColor = if (settings.autoStartConfirmed || !needsOemAutoStart) tealAccent else blueAccent,
                            title = "允许自启动",
                            subtitle = null,
                            trailingText = if (settings.autoStartConfirmed || !needsOemAutoStart) "已开启" else "去开启",
                            trailingColor = if (settings.autoStartConfirmed || !needsOemAutoStart) statusGreenText else blueAccent,
                            onClick = {
                                onOpenBackgroundAutoStartSettings()
                                onConfirmAutoStartDone()
                            }
                        )
                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsRowClick {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (settings.excludeFromRecents) {
                                        onToggleExcludeFromRecents(false)
                                    } else {
                                        showExcludeRecentsConfirmDialog = true
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AppleSettingsIconBadge(
                                    icon = AppIcons.VisibilityOff,
                                    containerColor = indigoAccent
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "在最近任务中隐藏",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            LiquidSwitch(
                                checked = settings.excludeFromRecents,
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
                    text = "显示锁屏通知详情",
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
