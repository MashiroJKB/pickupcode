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
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.SettingsBadgePalette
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
    val statusGreen = SettingsBadgePalette.green(isDark)
    val statusGreenText = SettingsBadgePalette.statusGreenText(isDark)
    val statusAmber = SettingsBadgePalette.orange(isDark)
    val blueAccent = SettingsBadgePalette.blue(isDark)
    val redAccent = SettingsBadgePalette.red(isDark)
    val tealAccent = SettingsBadgePalette.teal(isDark)
    val purpleAccent = SettingsBadgePalette.purple(isDark)
    val slateAccent = SettingsBadgePalette.gray(isDark)
    val pillBg = SettingsBadgePalette.pillSurface(isDark)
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
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = if (isIsland) "灵动岛" else "实况通知")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsSwitchRow(
                            icon = AppIcons.Smartphone,
                            iconColor = blueAccent,
                            title = if (isIsland) "灵动岛提醒" else "实况通知",
                            checked = settings.liveUpdateEnabled,
                            showDivider = false,
                            onCheckedChange = onToggleLiveUpdateEnabled
                        )

                        AnimatedVisibility(
                            visible = settings.liveUpdateEnabled,
                            enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(130))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = AppleCorners.SettingsRowPadding)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(AppleCorners.SettingsRowPadding)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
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
                                    Spacer(modifier = Modifier.height(10.dp))
                                    LiquidSegmentedControl(
                                        options = LiveUpdateMode.entries.map { it.displayName },
                                        selectedIndex = LiveUpdateMode.entries.indexOf(settings.liveUpdateMode).coerceAtLeast(0),
                                        onSelectIndex = { idx ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSelectLiveUpdateMode(LiveUpdateMode.entries[idx])
                                        },
                                        accentColor = blueAccent,
                                        height = 38.dp
                                    )
                                }

                                AnimatedVisibility(
                                    visible = settings.liveUpdateMode == LiveUpdateMode.SCHEDULED,
                                    enter = expandVertically(tween(200)) + fadeIn(tween(160)),
                                    exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = AppleCorners.SettingsRowPadding)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(AppleCorners.SettingsRowPadding)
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

                                AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = AppleCorners.SettingsRowPadding)
                                SettingsSwitchRow(
                                    icon = AppIcons.Lock,
                                    iconColor = purpleAccent,
                                    title = "锁屏常驻显示",
                                    checked = settings.liveUpdateLockscreenPersistent,
                                    showDivider = true,
                                    onCheckedChange = onToggleLiveUpdateLockscreenPersistent
                                )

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

                    SettingsSectionFooter(text = liveUpdateRomStatus.footerMessage)
                }
            }

            // 2. 打烊提醒
            item(key = "closing_reminder_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "打烊提醒")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsSwitchRow(
                            icon = AppIcons.Schedule,
                            iconColor = statusAmber,
                            title = "打烊前提醒",
                            checked = settings.closingReminderEnabled,
                            showDivider = false,
                            onCheckedChange = onToggleClosingReminderEnabled
                        )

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
                                AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = AppleCorners.SettingsRowPadding)
                                SettingsStandardActionRow(
                                    icon = AppIcons.Tune,
                                    badgeColor = statusAmber,
                                    title = "提前提醒",
                                    subtitle = null,
                                    trailingText = StationClosingReminderManager.formatLeadLabel(settings.closingReminderLeadMinutes),
                                    trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    onClick = { showClosingLeadWheelDialog = true }
                                )

                                AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = AppleCorners.SettingsRowPadding)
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

                                AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = AppleCorners.SettingsRowPadding)
                                SettingsSwitchRow(
                                    icon = AppIcons.Storefront,
                                    iconColor = tealAccent,
                                    title = "按快递房单独设置",
                                    checked = settings.perStationBusinessHoursEnabled,
                                    showDivider = false,
                                    onCheckedChange = { enabled ->
                                        if (enabled) expandPerStationHours = true
                                        onTogglePerStationBusinessHoursEnabled(enabled)
                                    }
                                )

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
                                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = AppleCorners.SettingsRowPadding)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .settingsRowClick {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    expandPerStationHours = !expandPerStationHours
                                                }
                                                .padding(
                                                    start = AppleCorners.SettingsDividerIndent,
                                                    end = AppleCorners.SettingsRowPadding,
                                                    top = AppleCorners.SettingsRowPadding,
                                                    bottom = AppleCorners.SettingsRowPadding
                                                )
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
                                                    AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = AppleCorners.SettingsRowPadding)
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .settingsRowClick {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                editingStationHoursNumber = rule.stationNumber
                                                            }
                                                            .padding(
                                                                start = AppleCorners.SettingsDividerIndent,
                                                                end = AppleCorners.SettingsRowPadding,
                                                                top = AppleCorners.SettingsRowPadding,
                                                                bottom = AppleCorners.SettingsRowPadding
                                                            )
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

            // 3. 滞留提醒
            item(key = "overdue_alert_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "滞留提醒")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsSwitchRow(
                            icon = AppIcons.WarningAmber,
                            iconColor = redAccent,
                            title = "超期高亮提醒",
                            checked = settings.overdueAlertEnabled,
                            showDivider = false,
                            onCheckedChange = onToggleOverdueAlertEnabled
                        )

                        AnimatedVisibility(
                            visible = settings.overdueAlertEnabled,
                            enter = expandVertically(tween(200)) + fadeIn(tween(150)),
                            exit = shrinkVertically(tween(160)) + fadeOut(tween(120))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = AppleCorners.SettingsRowPadding)
                                SettingsStandardActionRow(
                                    icon = AppIcons.WarningAmber,
                                    badgeColor = redAccent,
                                    title = "滞留天数",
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
