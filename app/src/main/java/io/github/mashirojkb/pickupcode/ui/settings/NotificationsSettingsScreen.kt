package io.github.mashirojkb.pickupcode.ui.settings

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.LiveUpdateMode
import io.github.mashirojkb.pickupcode.data.local.StationBusinessHours
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.service.StationClosingReminderManager
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.settingsRowClick
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.BusinessHoursDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ClosingLeadTimeWheelDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.LiveUpdateCompatDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.OverdueThresholdWheelDialog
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
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeTextLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text

@Composable
fun NotificationsSettingsScreen(
    settings: AppSettings,
    canPostPromotedNotifications: Boolean,
    onToggleOverdueAlertEnabled: (Boolean) -> Unit,
    onSelectOverdueAlertDays: (Int) -> Unit,
    onToggleClosingReminderEnabled: (Boolean) -> Unit = {},
    onSelectClosingReminderLeadMinutes: (Int) -> Unit = {},
    onUpdateGlobalBusinessHours: (StationBusinessHours) -> Unit = {},
    onTogglePerStationBusinessHoursEnabled: (Boolean) -> Unit = {},
    onUpdateStationCustomBusinessHours: (stationNumber: Int, hours: StationBusinessHours?) -> Unit = { _, _ -> },
    onToggleLiveUpdateEnabled: (Boolean) -> Unit,
    onSelectLiveUpdateMode: (LiveUpdateMode) -> Unit,
    onUpdateLiveUpdateSchedule: (startMinute: Int, endMinute: Int) -> Unit,
    onToggleLiveUpdateLockscreenPersistent: (Boolean) -> Unit,
    onOpenPromotedNotificationSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val statusGreenText = if (isDark) AppleGreenDark else AppleGreenTextLight
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val statusAmberText = if (isDark) AppleOrangeDark else AppleOrangeTextLight
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val redAccent = if (isDark) AppleRedDark else AppleRedLight
    val tealAccent = if (isDark) Color(0xFF64D2FF) else Color(0xFF32ADE6)
    val purpleAccent = if (isDark) Color(0xFFBF5AF2) else Color(0xFFAF52DE)
    val slateAccent = if (isDark) Color(0xFF8E8E93) else Color(0xFF636366)
    val pillBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.055f)
    val listState = rememberLazyListState()

    var showLiveUpdateCompatDialog by remember { mutableStateOf(false) }
    var showGlobalBusinessHoursDialog by remember { mutableStateOf(false) }
    var showOverdueWheelDialog by remember { mutableStateOf(false) }
    var showClosingLeadWheelDialog by remember { mutableStateOf(false) }
    var expandPerStationHours by remember { mutableStateOf(false) }
    var editingStationHoursNumber by remember { mutableStateOf<Int?>(null) }
    val liveUpdateRomStatus = remember(canPostPromotedNotifications) {
        PickupLiveUpdateManager.detectLiveUpdateRomStatus(
            canPostPromotedNotifications = canPostPromotedNotifications
        )
    }
    val isLockscreenChannelRestricted = remember(
        settings.liveUpdateEnabled,
        settings.liveUpdateLockscreenPersistent
    ) {
        PickupLiveUpdateManager.isLockscreenChannelRestricted(context)
    }
    val isIsland = liveUpdateRomStatus.useIslandTerminology
    val startText = PickupLiveUpdateManager.formatMinuteOfDay(settings.liveUpdateStartMinute)
    val endText = PickupLiveUpdateManager.formatMinuteOfDay(settings.liveUpdateEndMinute)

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
            // 1. 灵动岛 / 实况通知（按使用频率置顶）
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
                                .settingsRowClick {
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
                                Text(
                                    text = if (isIsland) "灵动岛提醒" else "实况通知",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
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
                                        .settingsRowClick {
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
                                        Text(
                                            text = "锁屏常驻显示",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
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

                                AnimatedVisibility(
                                    visible = settings.liveUpdateLockscreenPersistent,
                                    enter = expandVertically(
                                        expandFrom = Alignment.Top,
                                        clip = true,
                                        animationSpec = androidx.compose.animation.core.spring(
                                            dampingRatio = 0.88f,
                                            stiffness = 420f
                                        )
                                    ) + fadeIn(tween(160, delayMillis = 40)),
                                    exit = fadeOut(tween(85)) + shrinkVertically(
                                        shrinkTowards = Alignment.Top,
                                        clip = true,
                                        animationSpec = androidx.compose.animation.core.spring(
                                            dampingRatio = 0.92f,
                                            stiffness = 460f
                                        )
                                    )
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                        SettingsStandardActionRow(
                                            icon = if (isLockscreenChannelRestricted) AppIcons.WarningAmber else AppIcons.Tune,
                                            badgeColor = if (isLockscreenChannelRestricted) statusAmber else slateAccent,
                                            title = "锁屏通知设置",
                                            subtitle = null,
                                            trailingText = if (isLockscreenChannelRestricted) "去开启" else "查看",
                                            trailingColor = if (isLockscreenChannelRestricted) statusAmberText else MaterialTheme.colorScheme.onSurfaceVariant,
                                            onClick = {
                                                PickupLiveUpdateManager.openLockscreenChannelSettings(context)
                                            }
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
                                        statusGreenText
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

            // 2. 快递房打烊提醒
            item(key = "closing_reminder_card") {
                Column(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                ) {
                    SettingsSectionHeader(title = "快递房打烊提醒")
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
                                .settingsRowClick {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleClosingReminderEnabled(!settings.closingReminderEnabled)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AppleSettingsIconBadge(
                                    icon = AppIcons.Schedule,
                                    containerColor = statusAmber
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "打烊前提醒",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            LiquidSwitch(
                                checked = settings.closingReminderEnabled,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleClosingReminderEnabled(enabled)
                                }
                            )
                        }

                        AnimatedVisibility(
                            visible = settings.closingReminderEnabled,
                            enter = expandVertically(
                                expandFrom = Alignment.Top,
                                clip = true,
                                animationSpec = androidx.compose.animation.core.spring(
                                    dampingRatio = 0.88f,
                                    stiffness = 420f
                                )
                            ) + fadeIn(
                                animationSpec = tween(
                                    durationMillis = 160,
                                    delayMillis = 40,
                                    easing = androidx.compose.animation.core.LinearOutSlowInEasing
                                )
                            ),
                            exit = fadeOut(
                                animationSpec = tween(
                                    durationMillis = 85,
                                    easing = androidx.compose.animation.core.FastOutLinearInEasing
                                )
                            ) + shrinkVertically(
                                shrinkTowards = Alignment.Top,
                                clip = true,
                                animationSpec = androidx.compose.animation.core.spring(
                                    dampingRatio = 0.92f,
                                    stiffness = 460f
                                )
                            )
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                SettingsStandardActionRow(
                                    icon = AppIcons.Tune,
                                    badgeColor = statusAmber,
                                    title = "提前提醒",
                                    subtitle = null,
                                    trailingText = StationClosingReminderManager.formatLeadLabel(settings.closingReminderLeadMinutes),
                                    trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    onClick = { showClosingLeadWheelDialog = true }
                                )

                                AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                val monday = settings.globalBusinessHours.scheduleFor(java.time.DayOfWeek.MONDAY)
                                val hoursSummary = "${PickupLiveUpdateManager.formatMinuteOfDay(monday.openMinute)}～${PickupLiveUpdateManager.formatMinuteOfDay(monday.closeMinute)}"
                                SettingsStandardActionRow(
                                    icon = AppIcons.AccessTime,
                                    badgeColor = blueAccent,
                                    title = "全局营业时间",
                                    subtitle = null,
                                    trailingText = hoursSummary,
                                    trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    onClick = { showGlobalBusinessHoursDialog = true }
                                )

                                AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .settingsRowClick {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val next = !settings.perStationBusinessHoursEnabled
                                            if (next) expandPerStationHours = true
                                            onTogglePerStationBusinessHoursEnabled(next)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        AppleSettingsIconBadge(
                                            icon = AppIcons.Widgets,
                                            containerColor = tealAccent
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = "按快递房单独设置",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    LiquidSwitch(
                                        checked = settings.perStationBusinessHoursEnabled,
                                        onCheckedChange = { enabled ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (enabled) expandPerStationHours = true
                                            onTogglePerStationBusinessHoursEnabled(enabled)
                                        }
                                    )
                                }

                                AnimatedVisibility(
                                    visible = settings.perStationBusinessHoursEnabled,
                                    enter = expandVertically(
                                        expandFrom = Alignment.Top,
                                        clip = true,
                                        animationSpec = androidx.compose.animation.core.spring(
                                            dampingRatio = 0.88f,
                                            stiffness = 420f
                                        )
                                    ) + fadeIn(tween(160, delayMillis = 40)),
                                    exit = fadeOut(tween(85)) + shrinkVertically(
                                        shrinkTowards = Alignment.Top,
                                        clip = true,
                                        animationSpec = androidx.compose.animation.core.spring(
                                            dampingRatio = 0.92f,
                                            stiffness = 460f
                                        )
                                    )
                                ) {
                                    val customCount = settings.stationRules.count { it.customBusinessHours?.enabled == true }
                                    val arrowRotation by animateFloatAsState(
                                        targetValue = if (expandPerStationHours) 90f else 0f,
                                        animationSpec = androidx.compose.animation.core.spring(
                                            dampingRatio = 0.88f,
                                            stiffness = 420f
                                        ),
                                        label = "per_station_hours_arrow_rot"
                                    )
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .settingsRowClick {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    expandPerStationHours = !expandPerStationHours
                                                }
                                                .padding(start = 56.dp, end = 16.dp, top = 12.dp, bottom = 12.dp)
                                        ) {
                                            Text(
                                                text = "各快递房营业时间",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = if (customCount > 0) "已自定义 ${customCount} 个" else "全部默认",
                                                    style = MaterialTheme.typography.bodyMedium.copy(
                                                        fontFeatureSettings = "tnum"
                                                    ),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                                Icon(
                                                    imageVector = AppIcons.ArrowForwardIos,
                                                    contentDescription = if (expandPerStationHours) "收起" else "展开",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                                    modifier = Modifier
                                                        .size(13.dp)
                                                        .graphicsLayer { rotationZ = arrowRotation }
                                                )
                                            }
                                        }

                                        AnimatedVisibility(
                                            visible = expandPerStationHours,
                                            enter = expandVertically(
                                                expandFrom = Alignment.Top,
                                                clip = true,
                                                animationSpec = androidx.compose.animation.core.spring(
                                                    dampingRatio = 0.88f,
                                                    stiffness = 420f
                                                )
                                            ) + fadeIn(tween(160, delayMillis = 30)),
                                            exit = fadeOut(tween(85)) + shrinkVertically(
                                                shrinkTowards = Alignment.Top,
                                                clip = true,
                                                animationSpec = androidx.compose.animation.core.spring(
                                                    dampingRatio = 0.92f,
                                                    stiffness = 460f
                                                )
                                            )
                                        ) {
                                            Column(modifier = Modifier.fillMaxWidth()) {
                                                settings.stationRules.forEach { rule ->
                                                    val custom = rule.customBusinessHours?.takeIf { it.enabled }
                                                    val stationSummary = if (custom != null) {
                                                        val mon = custom.scheduleFor(java.time.DayOfWeek.MONDAY)
                                                        if (mon.isOpen) {
                                                            "${PickupLiveUpdateManager.formatMinuteOfDay(mon.openMinute)}～${PickupLiveUpdateManager.formatMinuteOfDay(mon.closeMinute)}"
                                                        } else {
                                                            "已自定义"
                                                        }
                                                    } else {
                                                        "跟随全局"
                                                    }
                                                    val accent = stationAccentColor(rule.stationNumber, isDark)
                                                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .settingsRowClick {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                editingStationHoursNumber = rule.stationNumber
                                                            }
                                                            .padding(start = 56.dp, end = 16.dp, top = 11.dp, bottom = 11.dp)
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.weight(1f)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .width(3.5.dp)
                                                                    .height(14.dp)
                                                                    .background(accent, AppleCorners.PillShape)
                                                            )
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                            Text(
                                                                text = rule.displayName,
                                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                                    fontWeight = FontWeight.Medium
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            Text(
                                                                text = stationSummary,
                                                                style = MaterialTheme.typography.bodySmall.copy(
                                                                    fontFeatureSettings = "tnum"
                                                                ),
                                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                maxLines = 1,
                                                                softWrap = false
                                                            )
                                                            Icon(
                                                                imageVector = AppIcons.ArrowForwardIos,
                                                                contentDescription = "编辑 ${rule.displayName} 营业时间",
                                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. 超期滞留预警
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
                                .settingsRowClick {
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
                                Text(
                                    text = "超期高亮提醒",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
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
                                SettingsStandardActionRow(
                                    icon = AppIcons.Tune,
                                    badgeColor = redAccent,
                                    title = "滞留阈值",
                                    subtitle = null,
                                    trailingText = "${settings.overdueAlertDays}天",
                                    trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    onClick = { showOverdueWheelDialog = true }
                                )
                            }
                        }
                    }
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

    if (showOverdueWheelDialog) {
        OverdueThresholdWheelDialog(
            initialDays = settings.overdueAlertDays,
            onDismiss = { showOverdueWheelDialog = false },
            onConfirm = { days ->
                onSelectOverdueAlertDays(days)
                showOverdueWheelDialog = false
            }
        )
    }

    if (showClosingLeadWheelDialog) {
        ClosingLeadTimeWheelDialog(
            initialLeadMinutes = settings.closingReminderLeadMinutes,
            onDismiss = { showClosingLeadWheelDialog = false },
            onConfirm = { minutes ->
                onSelectClosingReminderLeadMinutes(minutes)
                showClosingLeadWheelDialog = false
            }
        )
    }

    if (showGlobalBusinessHoursDialog) {
        BusinessHoursDialog(
            title = "全局营业时间",
            initialHours = settings.globalBusinessHours,
            isPerStation = false,
            onDismiss = { showGlobalBusinessHoursDialog = false },
            onSave = { updated ->
                if (updated != null) {
                    onUpdateGlobalBusinessHours(updated)
                }
                showGlobalBusinessHoursDialog = false
            }
        )
    }

    val activeStationHoursRule = editingStationHoursNumber?.let { num ->
        settings.stationRules.firstOrNull { it.stationNumber == num }
    }
    if (activeStationHoursRule != null) {
        BusinessHoursDialog(
            title = "${activeStationHoursRule.displayName} 营业时间",
            initialHours = activeStationHoursRule.customBusinessHours?.takeIf { it.enabled }
                ?: settings.globalBusinessHours,
            isPerStation = true,
            onDismiss = { editingStationHoursNumber = null },
            onSave = { updated ->
                onUpdateStationCustomBusinessHours(activeStationHoursRule.stationNumber, updated)
                editingStationHoursNumber = null
            }
        )
    }
}
