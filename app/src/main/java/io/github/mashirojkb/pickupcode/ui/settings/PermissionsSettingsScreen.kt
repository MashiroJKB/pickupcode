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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ExcludeFromRecentsConfirmDialog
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
    hasPostNotificationsPermission: Boolean,
    canScheduleExactAlarms: Boolean,
    isIgnoringBatteryOptimizations: Boolean,
    onRequestSmsPermission: () -> Unit,
    onRequestNotificationAccess: () -> Unit,
    onToggleIncludeSmsAppNotifications: (Boolean) -> Unit,
    onRequestPostNotificationsPermission: () -> Unit,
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
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val indigoAccent = if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)
    val tealAccent = if (isDark) Color(0xFF30D158) else Color(0xFF34C759)
    val listState = rememberLazyListState()

    var showExcludeRecentsConfirmDialog by remember { mutableStateOf(false) }
    val needsOemAutoStart = remember { PickupLiveUpdateManager.needsOemAutoStartStep() }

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
            // 1. 取件码识别权限（Android 13+ 未授短信时置顶受限设置放行 / 短信 / 通知读取 / 监听系统短信通知）
            item(key = "perm_recognition_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "取件码识别")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    ) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasSmsPermission) {
                            SettingsStandardActionRow(
                                icon = AppIcons.Security,
                                badgeColor = indigoAccent,
                                title = "解除受限设置",
                                subtitle = "侧载无法授权时前往应用信息放行",
                                trailingText = "应用信息",
                                trailingColor = blueAccent,
                                onClick = {
                                    if (!RestrictedSettingsHelper.openAppDetailsSettings(context)) {
                                        onFeedbackMessage("无法打开系统应用信息页面")
                                    }
                                }
                            )
                            AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                        }
                        SettingsStandardActionRow(
                            icon = AppIcons.Sms,
                            badgeColor = if (hasSmsPermission) statusGreen else statusAmber,
                            title = "短信读取权限",
                            subtitle = "自动扫描并解析取件码短信",
                            trailingText = if (hasSmsPermission) "已开启" else "去开启",
                            trailingColor = if (hasSmsPermission) statusGreen else blueAccent,
                            onClick = onRequestSmsPermission
                        )
                        AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                        SettingsStandardActionRow(
                            icon = AppIcons.MarkEmailRead,
                            badgeColor = if (hasNotificationAccess) statusGreen else statusAmber,
                            title = "通知读取权限",
                            subtitle = "本地读取主流快递与电商通知",
                            trailingText = if (hasNotificationAccess) "已开启" else "去开启",
                            trailingColor = if (hasNotificationAccess) statusGreen else blueAccent,
                            onClick = onRequestNotificationAccess
                        )
                        AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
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
                                    containerColor = blueAccent
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "监听系统短信通知",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = "补盲 5G 消息与服务信息",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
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

            // 2. 提醒与定时权限
            item(key = "perm_notification_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "提醒与定时")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    ) {
                        SettingsStandardActionRow(
                            icon = AppIcons.NotificationsActive,
                            badgeColor = if (hasPostNotificationsPermission) statusGreen else statusAmber,
                            title = "通知权限",
                            subtitle = "用于发送滞留提醒与实况通知",
                            trailingText = if (hasPostNotificationsPermission) "已开启" else "去开启",
                            trailingColor = if (hasPostNotificationsPermission) statusGreen else blueAccent,
                            onClick = onRequestPostNotificationsPermission
                        )
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                            SettingsStandardActionRow(
                                icon = AppIcons.AccessTime,
                                badgeColor = if (canScheduleExactAlarms) statusGreen else statusAmber,
                                title = "闹钟与提醒权限",
                                subtitle = "确保每日定时提醒按时弹出",
                                trailingText = if (canScheduleExactAlarms) "已开启" else "去开启",
                                trailingColor = if (canScheduleExactAlarms) statusGreen else blueAccent,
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
                            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    ) {
                        SettingsStandardActionRow(
                            icon = AppIcons.BatteryChargingFull,
                            badgeColor = if (isIgnoringBatteryOptimizations) tealAccent else statusAmber,
                            title = "允许后台高耗电",
                            subtitle = "防止锁屏后停止后台刷新",
                            trailingText = if (isIgnoringBatteryOptimizations) "已开启" else "去开启",
                            trailingColor = if (isIgnoringBatteryOptimizations) tealAccent else blueAccent,
                            onClick = onRequestIgnoreBatteryOptimizations
                        )
                        AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                        SettingsStandardActionRow(
                            icon = AppIcons.PlayArrow,
                            badgeColor = if (settings.autoStartConfirmed || !needsOemAutoStart) tealAccent else blueAccent,
                            title = "允许自启动",
                            subtitle = "防止重启或清理后失效",
                            trailingText = if (settings.autoStartConfirmed || !needsOemAutoStart) "已设置" else "去开启",
                            trailingColor = if (settings.autoStartConfirmed || !needsOemAutoStart) tealAccent else blueAccent,
                            onClick = {
                                onOpenBackgroundAutoStartSettings()
                                onConfirmAutoStartDone()
                            }
                        )
                        AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "在最近任务中隐藏",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = "建议先在多任务加锁后台",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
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
}
