package io.github.mashirojkb.pickupcode.ui.settings

import android.app.TimePickerDialog
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.HomeSectionType
import io.github.mashirojkb.pickupcode.data.local.LiveUpdateMode
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.REORDER_DISPLACE_SPRING
import io.github.mashirojkb.pickupcode.ui.components.REORDER_SETTLE_SPRING
import io.github.mashirojkb.pickupcode.ui.components.ReorderItemInterval
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.clampReorderDragOffset
import io.github.mashirojkb.pickupcode.ui.components.computeReorderNeighborTargetOffsets
import io.github.mashirojkb.pickupcode.ui.components.computeReorderSettleTarget
import io.github.mashirojkb.pickupcode.ui.components.materialFadeThrough
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.AddNewStationDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.EditStationRuleDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ExcludeFromRecentsConfirmDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ExcludedCodeTokensDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ImportStationRulesDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.KeepAliveGateDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.LiveUpdateCompatDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ResetStationRulesConfirmDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.RuleMatchTestDialog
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
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import io.github.mashirojkb.pickupcode.util.AppIconStyle
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun NotificationBackgroundScreen(
    settings: AppSettings,
    hasNotificationAccess: Boolean,
    hasPostNotificationsPermission: Boolean,
    canPostPromotedNotifications: Boolean,
    canScheduleExactAlarms: Boolean,
    isIgnoringBatteryOptimizations: Boolean,
    isLiveUpdateActive: Boolean,
    onRequestNotificationAccess: () -> Unit,
    onToggleLiveUpdateEnabled: (Boolean) -> Unit,
    onSelectLiveUpdateMode: (LiveUpdateMode) -> Unit,
    onUpdateLiveUpdateSchedule: (startMinute: Int, endMinute: Int) -> Unit,
    onToggleLiveUpdateLockscreenPersistent: (Boolean) -> Unit,
    onToggleExcludeFromRecents: (Boolean) -> Unit,
    onToggleLiveUpdateManualPreview: () -> Unit,
    onRequestPostNotificationsPermission: () -> Unit,
    onOpenPromotedNotificationSettings: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onRequestIgnoreBatteryOptimizations: () -> Unit,
    onOpenBackgroundAutoStartSettings: () -> Unit,
    onConfirmAutoStartDone: () -> Unit = {},
    onToggleOverdueAlertEnabled: (Boolean) -> Unit = {},
    onSelectOverdueAlertDays: (Int) -> Unit = {},
    onToggleIncludeSmsAppNotifications: (Boolean) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val listState = rememberLazyListState()

    var showLiveUpdateCompatDialog by remember { mutableStateOf(false) }
    var showExcludeRecentsConfirmDialog by remember { mutableStateOf(false) }
    var pendingKeepAliveTarget by remember { mutableStateOf<String?>(null) }
    val needsOemAutoStart = remember { PickupLiveUpdateManager.needsOemAutoStartStep() }
    val isKeepAliveReady = PickupLiveUpdateManager.isBackgroundKeepAliveReady(
        isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations,
        autoStartConfirmed = settings.autoStartConfirmed
    )
    val liveUpdateRomStatus = remember(canPostPromotedNotifications) {
        PickupLiveUpdateManager.detectLiveUpdateRomStatus(
            canPostPromotedNotifications = canPostPromotedNotifications
        )
    }

    SettingsSubPageScaffold(
        title = SettingsSubPage.NOTIFICATION_BACKGROUND.title,
        onBack = onBack,
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "notification_access_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "通知取件码读取")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    ) {
                        SettingsStandardActionRow(
                            icon = AppIcons.MarkEmailRead,
                            badgeColor = if (hasNotificationAccess) statusGreen else statusAmber,
                            title = "读取通知中的取件码",
                            subtitle = "本地读取主流快递与电商通知",
                            trailingText = if (hasNotificationAccess) "已开启" else "去开启",
                            trailingColor = if (hasNotificationAccess) statusGreen else blueAccent,
                            onClick = {
                                if (!hasNotificationAccess && !isKeepAliveReady) {
                                    pendingKeepAliveTarget = "notif_access"
                                } else {
                                    onRequestNotificationAccess()
                                }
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
                                        maxLines = 1,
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

        item(key = "live_update_settings_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            val tealAccent = if (isDark) Color(0xFF64D2FF) else Color(0xFF32ADE6)
            val purpleAccent = if (isDark) Color(0xFFBF5AF2) else Color(0xFFAF52DE)
            val slateAccent = if (isDark) Color(0xFF8E8E93) else Color(0xFF636366)
            val pillBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.055f)
            val isIsland = liveUpdateRomStatus.useIslandTerminology
            val startText = PickupLiveUpdateManager.formatMinuteOfDay(settings.liveUpdateStartMinute)
            val endText = PickupLiveUpdateManager.formatMinuteOfDay(settings.liveUpdateEndMinute)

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
                    // 1. 总开关（默认开启）
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val target = !settings.liveUpdateEnabled
                                if (target && !isKeepAliveReady) {
                                    pendingKeepAliveTarget = "live_update"
                                } else {
                                    onToggleLiveUpdateEnabled(target)
                                }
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
                                if (enabled && !isKeepAliveReady) {
                                    pendingKeepAliveTarget = "live_update"
                                } else {
                                    onToggleLiveUpdateEnabled(enabled)
                                }
                            }
                        )
                    }

                    AnimatedVisibility(
                        visible = settings.liveUpdateEnabled,
                        enter = expandVertically(tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                        exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(130))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // 2. 显示时机（统一 56dp 文本脊线 + 行内紧凑分段器）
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
                                    modifier = Modifier.width(164.dp)
                                )
                            }

                            // 3. 每日定时起止时段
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

                            // 4. 锁屏常驻显示（默认开启）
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

                            // 5. 手动预览 / 收起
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

                            // 按需标准权限行（仅缺失时显示，严格遵循 56dp 脊线）
                            if (!hasPostNotificationsPermission) {
                                AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                SettingsStandardActionRow(
                                    icon = AppIcons.NotificationsActive,
                                    badgeColor = statusAmber,
                                    title = "通知权限",
                                    subtitle = "开启后才能发送待取提醒",
                                    trailingText = "去开启",
                                    trailingColor = blueAccent,
                                    onClick = onRequestPostNotificationsPermission
                                )
                            } else if (settings.liveUpdateMode == LiveUpdateMode.SCHEDULED &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                !canScheduleExactAlarms
                            ) {
                                AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                SettingsStandardActionRow(
                                    icon = AppIcons.AccessTime,
                                    badgeColor = statusAmber,
                                    title = "闹钟与提醒权限",
                                    subtitle = "确保每天按时弹出提醒",
                                    trailingText = "去开启",
                                    trailingColor = blueAccent,
                                    onClick = onOpenExactAlarmSettings
                                )
                            }

                            // 6. 支持机型与系统说明（短标题 + 短状态徽标，绝不截断）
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

                // Apple 原生分组底部说明脚注：精准检测当前系统并明确提示是否支持第三方上岛
                Text(
                    text = liveUpdateRomStatus.footerMessage,
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 7.dp)
                )
            }
        }

        // 2.6 后台运行（独立分组：在最近任务中隐藏 + 允许后台高耗电 + 允许自启动，全行对齐 56dp 脊线）
        item(key = "background_runtime_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            val indigoAccent = if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)
            val tealAccent = if (isDark) Color(0xFF30D158) else Color(0xFF34C759)

            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "后台运行")

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    // 1. 在最近任务中隐藏（开启前提醒先在系统多任务加锁固定后台）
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

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    // 2. 允许后台高耗电（关闭电池优化）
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

                    // 3. 允许自启动（国产 ROM 专属跳转）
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
                }

                Text(
                    text = "仅在收到新短信或到点时刷新，平时不常驻后台。",
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 16.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 7.dp)
                )
            }
        }

        // 超期滞留本地预警
        item(key = "overdue_alert_card") {
            val redAccent = if (isDark) AppleRedDark else AppleRedLight
            val dayOptions = remember { listOf(2, 3, 5, 7) }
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
                                    maxLines = 1,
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

        // 3. 身份码/取件码（iOS Inset Grouped 无缝列表 + 统一系统绿开关，完整保留原长按拖拽弹簧动效）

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

    if (showLiveUpdateCompatDialog) {
        LiveUpdateCompatDialog(
            romStatus = liveUpdateRomStatus,
            onOpenSystemSettings = onOpenPromotedNotificationSettings,
            onDismiss = { showLiveUpdateCompatDialog = false }
        )
    }

    pendingKeepAliveTarget?.let { target ->
        val featureTitle = if (target == "notif_access") {
            "读取通知中的取件码"
        } else if (liveUpdateRomStatus.useIslandTerminology) {
            "灵动岛提醒"
        } else {
            "实况通知"
        }
        KeepAliveGateDialog(
            featureTitle = featureTitle,
            isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations,
            autoStartConfirmed = settings.autoStartConfirmed,
            needsOemAutoStart = needsOemAutoStart,
            onRequestIgnoreBatteryOptimizations = onRequestIgnoreBatteryOptimizations,
            onOpenAutoStartSettings = onOpenBackgroundAutoStartSettings,
            onConfirmAutoStartDone = onConfirmAutoStartDone,
            onAllReadyContinue = {
                pendingKeepAliveTarget = null
                if (target == "notif_access") {
                    onRequestNotificationAccess()
                } else {
                    onToggleLiveUpdateEnabled(true)
                }
            },
            onDismiss = { pendingKeepAliveTarget = null }
        )
    }
}
