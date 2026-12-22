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
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser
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
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.LiveUpdateCompatDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ResetStationRulesConfirmDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.RuleMatchTestDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.SplitStationRuleDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.StationRuleQrDialog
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
fun RulesSettingsScreen(
    settings: AppSettings,
    items: List<PickupItemEntity> = emptyList(),
    onAddStation: (displayName: String, badgeNumber: Int?, keywords: List<String>) -> Unit,
    onDeleteStation: (stationNumber: Int) -> Unit,
    onReorderStations: (List<StationRule>) -> Unit,
    onAddStationKeyword: (stationNumber: Int, keyword: String) -> Unit,
    onRemoveStationKeyword: (stationNumber: Int, keyword: String) -> Unit,
    onUpdateStationRuleInfo: (stationNumber: Int, newName: String, badgeNumber: Int?, keywords: List<String>, pendingNewKeyword: String) -> Unit,
    onSplitStationRule: (sourceStationNumber: Int, sourceRemainingKeywords: List<String>, newStationName: String, newStationKeywords: List<String>) -> Unit = { _, _, _, _ -> },
    onToggleAutoAddNewStation: (Boolean) -> Unit = {},
    onToggleAutoMarkPickedUpOnDoneNotification: (Boolean) -> Unit = {},
    onSetSubLocationGlobal: (Boolean) -> Unit = {},
    onSetSubLocationForStation: (stationNumber: Int, enabled: Boolean) -> Unit = { _, _ -> },
    onResetStationRules: () -> Unit,
    onAddExcludedCodeToken: (String) -> Unit,
    onRemoveExcludedCodeToken: (String) -> Unit,
    onExportStationRules: () -> Unit,
    onImportStationRules: (String) -> Unit,
    onExportStationRulesTokenText: () -> String = { "" },
    onPickRuleQrImage: () -> Unit = {},
    onFeedbackMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val isDark = isSystemInDarkTheme()
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight
    val listState = rememberLazyListState()

    var editingStationNumber by remember { mutableStateOf<Int?>(null) }
    var splittingStationNumber by remember { mutableStateOf<Int?>(null) }
    var showAddStationDialog by remember { mutableStateOf(false) }
    var showImportRulesDialog by remember { mutableStateOf(false) }
    var showRuleTestDialog by remember { mutableStateOf(false) }
    var showExcludedTokensDialog by remember { mutableStateOf(false) }
    var showResetRulesConfirmDialog by remember { mutableStateOf(false) }
    var showRuleQrExportDialog by remember { mutableStateOf(false) }
    var expandSubLocationStations by remember { mutableStateOf(false) }

    val itemSpacingPx = 0f
    val overdragLimitPx = remember(density) { with(density) { 6.dp.toPx() } }

    var localRules by remember { mutableStateOf(settings.stationRules) }
    var draggingStationNumber by remember { mutableStateOf<Int?>(null) }
    var settlingStationNumber by remember { mutableStateOf<Int?>(null) }
    var stationSettleJob by remember { mutableStateOf<Job?>(null) }
    val stationIntervals = remember { mutableMapOf<Int, ReorderItemInterval>() }
    val stationOffsets = remember { mutableMapOf<Int, Animatable<Float, AnimationVector1D>>() }
    val isStationReorderActive = draggingStationNumber != null || settlingStationNumber != null
    val latestOnReorderStations by rememberUpdatedState(onReorderStations)
    val latestPersistedRules by rememberUpdatedState(settings.stationRules)
    fun stationOffsetAnimFor(num: Int): Animatable<Float, AnimationVector1D> =
        stationOffsets.getOrPut(num) { Animatable(0f) }

    LaunchedEffect(settings.stationRules, draggingStationNumber, settlingStationNumber) {
        if (draggingStationNumber == null && settlingStationNumber == null) {
            localRules = settings.stationRules
            val validNums = settings.stationRules.asSequence().map { it.stationNumber }.toSet()
            stationOffsets.keys.retainAll(validNums)
            stationIntervals.keys.retainAll(validNums)
            stationOffsets.values.forEach { it.snapTo(0f) }
        }
    }

    SettingsSubPageScaffold(
        title = SettingsSubPage.RULES.title,
        onBack = onBack,
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
        item(key = "station_rules_card") {
            val draggedRowBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFFFFFFF)
            val actionIconBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFF1C1C1E).copy(alpha = 0.055f)
            val verticalSepColor = if (isDark) Color(0xFF545458).copy(alpha = 0.55f) else Color(0xFF3C3C43).copy(alpha = 0.12f)
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(
                    title = "识别规则",
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(AppleCorners.PillShape)
                                    .appleBounceClick(pressedScale = 0.94f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showAddStationDialog = true
                                    }
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Add,
                                    contentDescription = "添加快递房",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "添加快递房",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(AppleCorners.PillShape)
                                    .appleBounceClick(pressedScale = 0.94f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showResetRulesConfirmDialog = true
                                    }
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.RestartAlt,
                                    contentDescription = "重置默认",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "重置",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    // 识别规则模拟测试 / 导出规则 / 导入规则三联发丝操作栏
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .appleBounceClick(pressedScale = 0.96f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showRuleTestDialog = true
                                }
                        ) {
                            Icon(
                                imageVector = AppIcons.FactCheck,
                                contentDescription = "模拟测试",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "模拟测试",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                softWrap = false,
                                maxLines = 1
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(0.5.dp)
                                .height(20.dp)
                                .background(verticalSepColor)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .appleBounceClick(pressedScale = 0.96f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onExportStationRules()
                                }
                        ) {
                            Icon(
                                imageVector = AppIcons.FileUpload,
                                contentDescription = "导出规则",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "导出规则",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                softWrap = false,
                                maxLines = 1
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(0.5.dp)
                                .height(20.dp)
                                .background(verticalSepColor)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .appleBounceClick(pressedScale = 0.96f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showImportRulesDialog = true
                                }
                        ) {
                            Icon(
                                imageVector = AppIcons.FileDownload,
                                contentDescription = "导入规则",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "导入规则",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }

                    AppleInsetDivider(startIndent = 16.dp, endIndent = 16.dp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .appleBounceClick(pressedScale = 0.96f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showRuleQrExportDialog = true
                                }
                        ) {
                            Icon(
                                imageVector = AppIcons.QrCode2,
                                contentDescription = "生成规则二维码",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "生成规则二维码",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                softWrap = false,
                                maxLines = 1
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(0.5.dp)
                                .height(20.dp)
                                .background(verticalSepColor)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .appleBounceClick(pressedScale = 0.96f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPickRuleQrImage()
                                }
                        ) {
                            Icon(
                                imageVector = AppIcons.QrCodeScanner,
                                contentDescription = "选图扫二维码导入",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "二维码图片导入",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }

                    AppleInsetDivider(startIndent = 16.dp, endIndent = 16.dp)

                    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
                    val greenAccent = if (isDark) AppleGreenDark else AppleGreenLight

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleAutoAddNewStation(!settings.autoAddNewStation)
                            }
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = AppIcons.Storefront,
                                containerColor = blueAccent
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "自动添加新驿站",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "识别到新驿站时自动建房归类",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        LiquidSwitch(
                            checked = settings.autoAddNewStation,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleAutoAddNewStation(enabled)
                            }
                        )
                    }

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleAutoMarkPickedUpOnDoneNotification(!settings.autoMarkPickedUpOnDoneNotification)
                            }
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = AppIcons.DoneAll,
                                containerColor = greenAccent
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "收到已取通知自动核销",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "收到已签收或已取出短信时自动标为已取",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        LiquidSwitch(
                            checked = settings.autoMarkPickedUpOnDoneNotification,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleAutoMarkPickedUpOnDoneNotification(enabled)
                            }
                        )
                    }

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    // 屏蔽误识别内容入口（地址含 "-" 等固定编号快捷排除）
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showExcludedTokensDialog = true
                            }
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = AppIcons.Block,
                                containerColor = statusAmber
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "屏蔽误识别内容",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "排除驿站门牌或固定干扰编号",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (settings.excludedCodeTokens.isEmpty()) {
                                    "未设置"
                                } else {
                                    "已设 ${settings.excludedCodeTokens.size} 项"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                softWrap = false,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = AppIcons.ArrowForwardIos,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    AppleInsetDivider(startIndent = 16.dp, endIndent = 16.dp)

                    AnimatedContent(
                        targetState = localRules.isEmpty(),
                        transitionSpec = {
                            materialFadeThrough(durationMillis = 190, initialScale = 0.97f) using
                                SizeTransform(clip = false) { _, _ ->
                                    spring(dampingRatio = 0.88f, stiffness = 420f)
                                }
                        },
                        label = "station_rules_empty_transition"
                    ) { isRulesEmpty ->
                        if (isRulesEmpty) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 20.dp)
                            ) {
                                Text(
                                    text = "暂无快递房规则，可点击上方添加或重置",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (!isStationReorderActive) {
                                            Modifier.animateContentSize(
                                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                localRules.forEachIndexed { index, rule ->
                                    key(rule.stationNumber) {
                                        val rowOffsetAnim = remember(rule.stationNumber) { stationOffsetAnimFor(rule.stationNumber) }
                                        val isDragging = draggingStationNumber == rule.stationNumber
                                        val isElevated = isDragging || settlingStationNumber == rule.stationNumber
                                        val accent = stationAccentColor(rule.stationNumber, isDark)
                                        val dragScale by animateFloatAsState(
                                            targetValue = if (isDragging) 1.022f else 1f,
                                            animationSpec = spring(
                                                dampingRatio = 0.78f,
                                                stiffness = 460f
                                            ),
                                            label = "station_drag_scale"
                                        )
                                        val dragBgColor by animateColorAsState(
                                            targetValue = if (isDragging) draggedRowBg else Color.Transparent,
                                            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                            label = "station_drag_bg"
                                        )
                                        val dragBorderColor by animateColorAsState(
                                            targetValue = if (isDragging) {
                                                accent.copy(alpha = if (isDark) 0.50f else 0.36f)
                                            } else {
                                                Color.Transparent
                                            },
                                            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                            label = "station_drag_border"
                                        )
                                        val ruleDividerAlpha by animateFloatAsState(
                                            targetValue = if (index < localRules.lastIndex && !isDragging) 1f else 0f,
                                            animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
                                            label = "station_rule_divider_alpha"
                                        )

                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .zIndex(if (isElevated) 2f else 0f)
                                                .onGloballyPositioned { coords ->
                                                    if (!isStationReorderActive && coords.size.height > 0) {
                                                        stationIntervals[rule.stationNumber] = ReorderItemInterval(
                                                            start = coords.positionInParent().y,
                                                            size = coords.size.height.toFloat()
                                                        )
                                                    }
                                                }
                                                .graphicsLayer {
                                                    translationY = rowOffsetAnim.value
                                                    scaleX = dragScale
                                                    scaleY = dragScale
                                                }
                                                .then(
                                                    if (isElevated) {
                                                        Modifier
                                                            .background(dragBgColor, AppleCorners.InnerCardShape)
                                                            .border(1.dp, dragBorderColor, AppleCorners.InnerCardShape)
                                                            .clip(AppleCorners.InnerCardShape)
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                            .then(
                                                if (localRules.size > 1) {
                                                    Modifier.pointerInput(rule.stationNumber) {
                                                        awaitEachGesture {
                                                            val down = awaitFirstDown(requireUnconsumed = true)
                                                            val longPress = awaitLongPressOrCancellation(down.id)
                                                                ?: return@awaitEachGesture
                                                            longPress.consume()
                                                            if (draggingStationNumber != null || settlingStationNumber != null) {
                                                                return@awaitEachGesture
                                                            }
                                                            val startList = localRules
                                                            val startIndex = startList.indexOfFirst { it.stationNumber == rule.stationNumber }
                                                            if (startIndex == -1) return@awaitEachGesture

                                                            val intervals = startList.mapIndexed { idx, entry ->
                                                                stationIntervals[entry.stationNumber] ?: ReorderItemInterval(
                                                                    start = idx * (54.dp.toPx() + itemSpacingPx),
                                                                    size = 54.dp.toPx()
                                                                )
                                                            }
                                                            val draggedInterval = intervals[startIndex]
                                                            val minOffset = intervals.first().start - draggedInterval.start
                                                            val maxOffset = intervals.last().end - draggedInterval.end

                                                            draggingStationNumber = rule.stationNumber
                                                            settlingStationNumber = rule.stationNumber
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                                            val velocityTracker = VelocityTracker()
                                                            velocityTracker.addPointerInputChange(longPress)
                                                            var rawAccumulatedOffset = 0f
                                                            var currentClampedOffset = 0f
                                                            val lastDisplaced = MutableList(startList.size) { 0f }
                                                            val pointerId = down.id

                                                            try {
                                                                while (true) {
                                                                    val event = awaitPointerEvent()
                                                                    val change = event.changes.firstOrNull { it.id == pointerId }
                                                                        ?: event.changes.firstOrNull()
                                                                        ?: break
                                                                    if (!change.pressed) {
                                                                        change.consume()
                                                                        break
                                                                    }
                                                                    val deltaY = change.positionChange().y
                                                                    change.consume()
                                                                    if (deltaY != 0f) {
                                                                        velocityTracker.addPointerInputChange(change)
                                                                        rawAccumulatedOffset += deltaY
                                                                        currentClampedOffset = clampReorderDragOffset(
                                                                            rawOffset = rawAccumulatedOffset,
                                                                            minOffset = minOffset,
                                                                            maxOffset = maxOffset,
                                                                            overdragLimitPx = overdragLimitPx
                                                                        )
                                                                        coroutineScope.launch {
                                                                            rowOffsetAnim.snapTo(currentClampedOffset)
                                                                        }
                                                                        val neighborTargets = computeReorderNeighborTargetOffsets(
                                                                            intervals = intervals,
                                                                            draggingIndex = startIndex,
                                                                            draggingOffset = currentClampedOffset,
                                                                            spacingPx = itemSpacingPx
                                                                        )
                                                                        var moved = false
                                                                        for (j in startList.indices) {
                                                                            if (j == startIndex) continue
                                                                            val targetOffset = neighborTargets[j]
                                                                            if (lastDisplaced[j] != targetOffset) {
                                                                                lastDisplaced[j] = targetOffset
                                                                                val neighborAnim = stationOffsetAnimFor(startList[j].stationNumber)
                                                                                coroutineScope.launch {
                                                                                    neighborAnim.animateTo(
                                                                                        targetValue = targetOffset,
                                                                                        animationSpec = REORDER_DISPLACE_SPRING
                                                                                    )
                                                                                }
                                                                                moved = true
                                                                            }
                                                                        }
                                                                        if (moved) {
                                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                        }
                                                                    }
                                                                }
                                                            } finally {
                                                                val releaseVelocityY = velocityTracker.calculateVelocity().y
                                                                val (targetIndex, settleOffset) = computeReorderSettleTarget(
                                                                    intervals = intervals,
                                                                    draggingIndex = startIndex,
                                                                    draggingOffset = currentClampedOffset
                                                                )
                                                                draggingStationNumber = null
                                                                stationSettleJob?.cancel()
                                                                stationSettleJob = coroutineScope.launch {
                                                                    rowOffsetAnim.animateTo(
                                                                        targetValue = settleOffset,
                                                                        animationSpec = REORDER_SETTLE_SPRING,
                                                                        initialVelocity = releaseVelocityY
                                                                    )
                                                                    if (settlingStationNumber != rule.stationNumber) return@launch
                                                                    val startNums = startList.map { it.stationNumber }
                                                                    val currentNums = localRules.map { it.stationNumber }
                                                                    if (targetIndex != startIndex &&
                                                                        currentNums == startNums &&
                                                                        startIndex in localRules.indices &&
                                                                        targetIndex in localRules.indices
                                                                    ) {
                                                                        val reordered = localRules.toMutableList()
                                                                        val movedItem = reordered.removeAt(startIndex)
                                                                        reordered.add(targetIndex, movedItem)
                                                                        for (entry in startList) {
                                                                            stationOffsetAnimFor(entry.stationNumber).snapTo(0f)
                                                                        }
                                                                        localRules = reordered
                                                                        settlingStationNumber = null
                                                                        if (reordered != latestPersistedRules) {
                                                                            latestOnReorderStations(reordered)
                                                                        }
                                                                    } else {
                                                                        for (entry in startList) {
                                                                            stationOffsetAnimFor(entry.stationNumber).snapTo(0f)
                                                                        }
                                                                        settlingStationNumber = null
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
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
                                                Box(
                                                    modifier = Modifier
                                                        .width(4.dp)
                                                        .height(16.dp)
                                                        .background(accent, AppleCorners.PillShape)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = rule.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .background(actionIconBg, CircleShape)
                                                        .clip(CircleShape)
                                                        .appleBounceClick(pressedScale = 0.90f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            editingStationNumber = rule.stationNumber
                                                        }
                                                ) {
                                                    Icon(
                                                        imageVector = AppIcons.Edit,
                                                        contentDescription = "编辑识别规则",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }

                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .background(deleteRed.copy(alpha = if (isDark) 0.16f else 0.10f), CircleShape)
                                                        .clip(CircleShape)
                                                        .appleBounceClick(pressedScale = 0.90f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            stationSettleJob?.cancel()
                                                            stationSettleJob = null
                                                            draggingStationNumber = null
                                                            settlingStationNumber = null
                                                            onDeleteStation(rule.stationNumber)
                                                        }
                                                ) {
                                                    Icon(
                                                        imageVector = AppIcons.DeleteOutline,
                                                        contentDescription = "删除快递房",
                                                        tint = deleteRed,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (index < localRules.lastIndex) {
                                            Box(modifier = Modifier.graphicsLayer { alpha = ruleDividerAlpha }) {
                                                AppleInsetDivider(startIndent = 30.dp, endIndent = 16.dp)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                SettingsSectionFooter(text = "长按并拖动条目可调整快递房显示顺序")
            }
        }

        // 二级位置显示（柜号 / 货架分区前缀：支持一键全开/全关与按快递房独立开关）
        item(key = "sub_location_display_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            val greenAccent = if (isDark) AppleGreenDark else AppleGreenLight
            val pillSurface = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF1C1C1E).copy(alpha = 0.055f)
            val allStationEntries = remember(settings.stationRules) {
                buildList {
                    settings.stationRules.forEach { rule ->
                        add(rule.stationNumber to rule.displayName)
                    }
                    add(0 to "待分类快递房")
                }
            }
            val enabledCount = allStationEntries.count { (num, _) ->
                settings.isSubLocationEnabledForStation(num)
            }
            val totalStations = allStationEntries.size
            val allEnabled = totalStations > 0 && enabledCount == totalStations
            val allDisabled = enabledCount == 0

            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "二级位置显示")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppleSettingsIconBadge(
                                icon = AppIcons.Widgets,
                                containerColor = blueAccent
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "在取件码前显示柜号 / 分区",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "如「2号柜 579633」，自动与快递房名去重并两级排序",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(AppleCorners.PillShape)
                                    .background(
                                        if (allEnabled) greenAccent.copy(alpha = if (isDark) 0.24f else 0.14f)
                                        else pillSurface
                                    )
                                    .appleBounceClick(pressedScale = 0.96f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSetSubLocationGlobal(true)
                                    }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = "全部开启",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (allEnabled) greenAccent else MaterialTheme.colorScheme.onSurface,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(AppleCorners.PillShape)
                                    .background(
                                        if (allDisabled) blueAccent.copy(alpha = if (isDark) 0.22f else 0.12f)
                                        else pillSurface
                                    )
                                    .appleBounceClick(pressedScale = 0.96f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSetSubLocationGlobal(false)
                                    }
                                    .padding(vertical = 8.dp)
                            ) {
                                Text(
                                    text = "全部关闭",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (allDisabled) blueAccent else MaterialTheme.colorScheme.onSurface,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    AppleInsetDivider(startIndent = 16.dp, endIndent = 16.dp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expandSubLocationStations = !expandSubLocationStations
                            }
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = "按快递房单独设置",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "已开 $enabledCount / $totalStations",
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                softWrap = false,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = AppIcons.ArrowForwardIos,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                modifier = Modifier
                                    .size(13.dp)
                                    .graphicsLayer {
                                        rotationZ = if (expandSubLocationStations) 90f else 0f
                                    }
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = expandSubLocationStations,
                        enter = expandVertically(animationSpec = tween(220, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                        exit = shrinkVertically(animationSpec = tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(120))
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            allStationEntries.forEachIndexed { idx, (stationNum, displayName) ->
                                AppleInsetDivider(startIndent = 16.dp, endIndent = 16.dp)
                                val checked = settings.isSubLocationEnabledForStation(stationNum)
                                val accent = stationAccentColor(stationNum, isDark)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetSubLocationForStation(stationNum, !checked)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(16.dp)
                                                .background(accent, AppleCorners.PillShape)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    LiquidSwitch(
                                        checked = checked,
                                        onCheckedChange = { enabled ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onSetSubLocationForStation(stationNum, enabled)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                SettingsSectionFooter(text = "首页卡片、桌面小组件与代取分享长图将同步遵循上述开关")
            }
        }

        // 6. 检查更新（iOS Inset Grouped 双渠道合并分组）

        }
    }

    val activeEditingRule = editingStationNumber?.let { num ->
        settings.stationRules.firstOrNull { it.stationNumber == num }
    }
    if (activeEditingRule != null) {
        EditStationRuleDialog(
            rule = activeEditingRule,
            onDismiss = { editingStationNumber = null },
            onAddKeyword = { newKw -> onAddStationKeyword(activeEditingRule.stationNumber, newKw) },
            onRemoveKeyword = { kw -> onRemoveStationKeyword(activeEditingRule.stationNumber, kw) },
            onSaveRuleInfo = { newName, newBadgeNum, updatedKeywords, pendingKw ->
                onUpdateStationRuleInfo(
                    activeEditingRule.stationNumber,
                    newName,
                    newBadgeNum,
                    updatedKeywords,
                    pendingKw
                )
            },
            onOpenSplitRule = {
                editingStationNumber = null
                splittingStationNumber = activeEditingRule.stationNumber
            }
        )
    }

    val activeSplittingRule = splittingStationNumber?.let { num ->
        settings.stationRules.firstOrNull { it.stationNumber == num }
    }
    if (activeSplittingRule != null) {
        val candidateKeywords = remember(activeSplittingRule, items) {
            val rawMsgs = items.filter { !it.isPickedUp && it.stationNumber == activeSplittingRule.stationNumber }
                .map { it.rawMessage }
            PickupMessageParser.extractSplitKeywordCandidates(rawMsgs, activeSplittingRule.keywords)
        }
        SplitStationRuleDialog(
            sourceRule = activeSplittingRule,
            candidateKeywords = candidateKeywords,
            onDismiss = { splittingStationNumber = null },
            onConfirmSplit = { remaining, newName, newKeywords ->
                splittingStationNumber = null
                onSplitStationRule(activeSplittingRule.stationNumber, remaining, newName, newKeywords)
            }
        )
    }

    if (showAddStationDialog) {
        AddNewStationDialog(
            onDismiss = { showAddStationDialog = false },
            onConfirm = { name, badgeNum, keywords ->
                onAddStation(name, badgeNum, keywords)
                showAddStationDialog = false
            }
        )
    }

    if (showImportRulesDialog) {
        ImportStationRulesDialog(
            onDismiss = { showImportRulesDialog = false },
            onImport = { tokenText ->
                onImportStationRules(tokenText)
                showImportRulesDialog = false
            },
            onFeedbackMessage = onFeedbackMessage
        )
    }

    if (showRuleTestDialog) {
        RuleMatchTestDialog(
            stationRules = settings.stationRules,
            excludedCodeTokens = settings.excludedCodeTokens,
            onDismiss = { showRuleTestDialog = false },
            onFeedbackMessage = onFeedbackMessage
        )
    }

    if (showExcludedTokensDialog) {
        ExcludedCodeTokensDialog(
            excludedTokens = settings.excludedCodeTokens,
            onAddToken = onAddExcludedCodeToken,
            onRemoveToken = onRemoveExcludedCodeToken,
            onDismiss = { showExcludedTokensDialog = false }
        )
    }

    if (showResetRulesConfirmDialog) {
        ResetStationRulesConfirmDialog(
            onDismiss = { showResetRulesConfirmDialog = false },
            onConfirmReset = {
                showResetRulesConfirmDialog = false
                onResetStationRules()
            }
        )
    }

    if (showRuleQrExportDialog) {
        StationRuleQrDialog(
            ruleToken = onExportStationRulesTokenText(),
            onFeedbackMessage = onFeedbackMessage,
            onDismiss = { showRuleQrExportDialog = false }
        )
    }
}
