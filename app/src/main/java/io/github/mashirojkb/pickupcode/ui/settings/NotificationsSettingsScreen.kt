package io.github.mashirojkb.pickupcode.ui.settings

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.LiveUpdateMode
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.LiveUpdateCompatDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text

@Composable
fun NotificationsSettingsScreen(
    settings: AppSettings,
    canPostPromotedNotifications: Boolean,
    isLiveUpdateActive: Boolean,
    onToggleOverdueAlertEnabled: (Boolean) -> Unit,
    onSelectOverdueAlertDays: (Int) -> Unit,
    onToggleLiveUpdateEnabled: (Boolean) -> Unit,
    onSelectLiveUpdateMode: (LiveUpdateMode) -> Unit,
    onUpdateLiveUpdateSchedule: (startMinute: Int, endMinute: Int) -> Unit,
    onToggleLiveUpdateLockscreenPersistent: (Boolean) -> Unit,
    onToggleLiveUpdateManualPreview: () -> Unit,
    onOpenPromotedNotificationSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val redAccent = if (isDark) AppleRedDark else AppleRedLight
    val tealAccent = if (isDark) Color(0xFF64D2FF) else Color(0xFF32ADE6)
    val purpleAccent = if (isDark) Color(0xFFBF5AF2) else Color(0xFFAF52DE)
    val slateAccent = if (isDark) Color(0xFF8E8E93) else Color(0xFF636366)
    val pillBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.055f)
    val listState = rememberLazyListState()

    var showLiveUpdateCompatDialog by remember { mutableStateOf(false) }
    val liveUpdateRomStatus = remember(canPostPromotedNotifications) {
        PickupLiveUpdateManager.detectLiveUpdateRomStatus(
            canPostPromotedNotifications = canPostPromotedNotifications
        )
    }
    val isIsland = liveUpdateRomStatus.useIslandTerminology
    val startText = PickupLiveUpdateManager.formatMinuteOfDay(settings.liveUpdateStartMinute)
    val endText = PickupLiveUpdateManager.formatMinuteOfDay(settings.liveUpdateEndMinute)
    val dayOptions = remember { listOf(2, 3, 5, 7) }

    SettingsSubPageScaffold(
        title = SettingsSubPage.NOTIFICATIONS.title,
        onBack = onBack,
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. 超期滞留预警（置于「通知」页最开始）
            item(key = "overdue_alert_card") {
                Column(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                ) {
                    SettingsSectionHeader(title = "超期滞留预警")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleOverdueAlertEnabled(!settings.overdueAlertEnabled)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AppleSettingsIconBadge(
                                    icon = AppIcons.WarningAmber,
                                    containerColor = redAccent
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "超期未取高亮提醒",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = "卡片、小组件与通知标红提示",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            LiquidSwitch(
                                checked = settings.overdueAlertEnabled,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleOverdueAlertEnabled(enabled)
                                }
                            )
                        }

                        AnimatedVisibility(
                            visible = settings.overdueAlertEnabled,
                            enter = expandVertically(tween(200)) + fadeIn(tween(150)),
                            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 11.dp)
                                ) {
                                    Text(
                                        text = "滞留阈值",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(start = 42.dp)
                                    )
                                    LiquidSegmentedControl(
                                        options = dayOptions.map { "${it}天" },
                                        selectedIndex = dayOptions.indexOf(settings.overdueAlertDays).coerceAtLeast(1),
                                        onSelectIndex = { idx ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            dayOptions.getOrNull(idx)?.let(onSelectOverdueAlertDays)
                                        },
                                        accentColor = redAccent,
                                        height = 32.dp,
                                        modifier = Modifier.width(188.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. 灵动岛 / 实况通知
            item(key = "live_update_settings_card") {
                Column(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                ) {
                    SettingsSectionHeader(title = if (isIsland) "灵动岛" else "实况通知")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleLiveUpdateEnabled(!settings.liveUpdateEnabled)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AppleSettingsIconBadge(
                                    icon = AppIcons.NotificationsActive,
                                    containerColor = statusGreen
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isIsland) "灵动岛提醒" else "实况通知",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = "有新件自动更新，取完消失",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            LiquidSwitch(
                                checked = settings.liveUpdateEnabled,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleLiveUpdateEnabled(enabled)
                                }
                            )
                        }

                        AnimatedVisibility(
                            visible = settings.liveUpdateEnabled,
                            enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(130))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 11.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        AppleSettingsIconBadge(
                                            icon = AppIcons.Tune,
                                            containerColor = blueAccent
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = "显示时机",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    LiquidSegmentedControl(
                                        options = LiveUpdateMode.entries.map { it.displayName },
                                        selectedIndex = LiveUpdateMode.entries.indexOf(settings.liveUpdateMode).coerceAtLeast(0),
                                        onSelectIndex = { idx ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectLiveUpdateMode(LiveUpdateMode.entries[idx])
                                        },
                                        accentColor = blueAccent,
                                        height = 34.dp,
                                        modifier = Modifier.width(180.dp)
                                    )
                                }

                                AnimatedVisibility(
                                    visible = settings.liveUpdateMode == LiveUpdateMode.SCHEDULED,
                                    enter = expandVertically(tween(200)) + fadeIn(tween(160)),
                                    exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 11.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                AppleSettingsIconBadge(
                                                    icon = AppIcons.AccessTime,
                                                    containerColor = tealAccent
                                                )
                                                Spacer(modifier = Modifier.width(12.dp))
                                                Text(
                                                    text = "显示时段",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(AppleCorners.PillShape)
                                                        .background(pillBg)
                                                        .appleBounceClick(pressedScale = 0.94f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            TimePickerDialog(
                                                                context,
                                                                { _, hour, minute ->
                                                                    onUpdateLiveUpdateSchedule(
                                                                        hour * 60 + minute,
                                                                        settings.liveUpdateEndMinute
                                                                    )
                                                                },
                                                                settings.liveUpdateStartMinute / 60,
                                                                settings.liveUpdateStartMinute % 60,
                                                                true
                                                            ).show()
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = startText,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                        color = blueAccent,
                                                        softWrap = false,
                                                        maxLines = 1
                                                    )
                                                }
                                                Text(
                                                    text = "～",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .clip(AppleCorners.PillShape)
                                                        .background(pillBg)
                                                        .appleBounceClick(pressedScale = 0.94f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            TimePickerDialog(
                                                                context,
                                                                { _, hour, minute ->
                                                                    onUpdateLiveUpdateSchedule(
                                                                        settings.liveUpdateStartMinute,
                                                                        hour * 60 + minute
                                                                    )
                                                                },
                                                                settings.liveUpdateEndMinute / 60,
                                                                settings.liveUpdateEndMinute % 60,
                                                                true
                                                            ).show()
                                                        }
                                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        text = endText,
                                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                                        color = blueAccent,
                                                        softWrap = false,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleLiveUpdateLockscreenPersistent(!settings.liveUpdateLockscreenPersistent)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        AppleSettingsIconBadge(
                                            icon = AppIcons.Lock,
                                            containerColor = purpleAccent
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "锁屏常驻显示",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(1.dp))
                                            Text(
                                                text = "在锁屏界面持续显示提醒",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    LiquidSwitch(
                                        checked = settings.liveUpdateLockscreenPersistent,
                                        onCheckedChange = { enabled ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleLiveUpdateLockscreenPersistent(enabled)
                                        }
                                    )
                                }

                                AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 11.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        AppleSettingsIconBadge(
                                            icon = AppIcons.Bolt,
                                            containerColor = statusAmber
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = when {
                                                    isLiveUpdateActive && isIsland -> "灵动岛显示中"
                                                    isLiveUpdateActive -> "实况通知显示中"
                                                    else -> "手动预览"
                                                },
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(1.dp))
                                            Text(
                                                text = if (isLiveUpdateActive) {
                                                    "取完消失，可随时收起"
                                                } else {
                                                    "随时测试显示效果"
                                                },
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    LiquidGlassCapsuleButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleLiveUpdateManualPreview()
                                        },
                                        containerColor = if (isLiveUpdateActive) {
                                            pillBg
                                        } else {
                                            blueAccent.copy(alpha = if (isDark) 0.22f else 0.12f)
                                        },
                                        borderColor = Color.Transparent,
                                        horizontalPadding = 12.dp,
                                        height = 32.dp
                                    ) {
                                        Text(
                                            text = when {
                                                isLiveUpdateActive -> "收起"
                                                isIsland -> "立即上岛"
                                                else -> "立即显示"
                                            },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (isLiveUpdateActive) MaterialTheme.colorScheme.onSurface else blueAccent,
                                            softWrap = false,
                                            maxLines = 1
                                        )
                                    }
                                }

                                AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                SettingsStandardActionRow(
                                    icon = AppIcons.Info,
                                    badgeColor = if (liveUpdateRomStatus.isNativeIslandSupported) statusGreen else slateAccent,
                                    title = "支持机型与系统",
                                    subtitle = null,
                                    trailingText = liveUpdateRomStatus.badgeText,
                                    trailingColor = if (liveUpdateRomStatus.isNativeIslandSupported) {
                                        statusGreen
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    onClick = { showLiveUpdateCompatDialog = true }
                                )
                            }
                        }
                    }

                    Text(
                        text = liveUpdateRomStatus.footerMessage,
                        style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 7.dp)
                    )
                }
            }
        }
    }

    if (showLiveUpdateCompatDialog) {
        LiveUpdateCompatDialog(
            romStatus = liveUpdateRomStatus,
            onOpenSystemSettings = onOpenPromotedNotificationSettings,
            onDismiss = { showLiveUpdateCompatDialog = false }
        )
    }
}
