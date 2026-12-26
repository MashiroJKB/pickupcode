package io.github.mashirojkb.pickupcode.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.StationBusinessHours
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.settingsRowClick
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.AddNewStationDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.BusinessHoursDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.CustomSubLocationRulesDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.EditStationRuleDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ExcludedCodeTokensDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ImportStationRulesDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ResetStationRulesConfirmDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.RuleMatchTestDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.SmsTokenRuleBuilderDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.SplitStationRuleDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.StationRuleQrDialog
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
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.ui.theme.groupedReorderCardRow
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrHelper
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private const val STATION_RULE_KEY_PREFIX = "station_rule_"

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
    onToggleAutoDeleteScreenshotAfterOcr: (Boolean) -> Unit = {},
    onSetSubLocationGlobal: (Boolean) -> Unit = {},
    onSetSubLocationForStation: (stationNumber: Int, enabled: Boolean) -> Unit = { _, _ -> },
    onAddCustomSubLocationRule: (pattern: String, stationNumber: Int?, isRegex: Boolean) -> Unit = { _, _, _ -> },
    onRemoveCustomSubLocationRule: (ruleId: String) -> Unit = {},
    onUpdateStationCustomBusinessHours: (stationNumber: Int, hours: StationBusinessHours?) -> Unit = { _, _ -> },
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
    val isDark = isSystemInDarkTheme()
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight
    val listState = rememberLazyListState()

    var editingStationNumber by remember { mutableStateOf<Int?>(null) }
    var splittingStationNumber by remember { mutableStateOf<Int?>(null) }
    var showAddStationDialog by remember { mutableStateOf(false) }
    var showImportRulesDialog by remember { mutableStateOf(false) }
    var showRuleTestDialog by remember { mutableStateOf(false) }
    var showSmsTokenBuilderDialog by remember { mutableStateOf(false) }
    var smsTokenBuilderTargetStation by remember { mutableStateOf<Int?>(null) }
    var smsTokenBuilderInitialText by remember { mutableStateOf("") }
    var showExcludedTokensDialog by remember { mutableStateOf(false) }
    var showResetRulesConfirmDialog by remember { mutableStateOf(false) }
    var showRuleQrExportDialog by remember { mutableStateOf(false) }
    var showCustomSubLocationDialog by remember { mutableStateOf(false) }
    var businessHoursStationNumber by remember { mutableStateOf<Int?>(null) }
    var expandSubLocationStations by remember { mutableStateOf(false) }

    var localRules by remember { mutableStateOf(settings.stationRules) }
    var pendingRuleOrderIds by remember { mutableStateOf<List<Int>?>(null) }
    var isDraggingAnyStation by remember { mutableStateOf(false) }
    val latestOnReorderStations by rememberUpdatedState(onReorderStations)
    val latestPersistedRules by rememberUpdatedState(settings.stationRules)

    LaunchedEffect(settings.stationRules) {
        val pendingIds = pendingRuleOrderIds
        if (pendingIds != null) {
            if (settings.stationRules.map { it.stationNumber } == pendingIds) {
                pendingRuleOrderIds = null
                localRules = settings.stationRules
            }
        } else if (!isDraggingAnyStation) {
            localRules = settings.stationRules
        }
    }

    val reorderableLazyListState = rememberReorderableLazyListState(listState) { from, to ->
        val fromKey = from.key as? String ?: return@rememberReorderableLazyListState
        val toKey = to.key as? String ?: return@rememberReorderableLazyListState
        if (!fromKey.startsWith(STATION_RULE_KEY_PREFIX) || !toKey.startsWith(STATION_RULE_KEY_PREFIX)) {
            return@rememberReorderableLazyListState
        }
        val fromIdx = localRules.indexOfFirst { "$STATION_RULE_KEY_PREFIX${it.stationNumber}" == fromKey }
        val toIdx = localRules.indexOfFirst { "$STATION_RULE_KEY_PREFIX${it.stationNumber}" == toKey }
        if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
            localRules = localRules.toMutableList().apply {
                add(toIdx, removeAt(fromIdx))
            }
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val actionIconBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFF1C1C1E).copy(alpha = 0.055f)
    val verticalSepColor = if (isDark) Color(0xFF545458).copy(alpha = 0.55f) else Color(0xFF3C3C43).copy(alpha = 0.12f)

    SettingsSubPageScaffold(
        title = SettingsSubPage.RULES.title,
        onBack = onBack,
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
        // 1. 自动识别（独立卡片：自动添加、已取自动标记、OCR 删原图、屏蔽误识别）
        item(key = "auto_recognition_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            val greenAccent = if (isDark) AppleGreenDark else AppleGreenLight
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsSectionHeader(title = "自动识别")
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
                            Text(
                                text = "自动添加新快递房",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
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
                            .settingsRowClick {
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
                            Text(
                                text = "收到已取通知自动标记已取",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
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

                    if (ScreenshotOcrHelper.isSupported) {
                        AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsRowClick {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleAutoDeleteScreenshotAfterOcr(!settings.autoDeleteScreenshotAfterOcr)
                                }
                                .padding(horizontal = 16.dp, vertical = 11.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AppleSettingsIconBadge(
                                    icon = AppIcons.DeleteOutline,
                                    containerColor = deleteRed
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "识别后自动删除原图",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            LiquidSwitch(
                                checked = settings.autoDeleteScreenshotAfterOcr,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleAutoDeleteScreenshotAfterOcr(enabled)
                                }
                            )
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
                            Text(
                                text = "屏蔽误识别内容",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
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
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        // 2. 快递房规则（独立工具条 + 下方无缝可拖拽快递房列表）
        item(key = "station_rules_header") {
            SettingsSectionHeader(
                title = "快递房规则",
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
        }

        item(key = "station_rules_top_panel") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .groupedReorderCardRow(
                        isFirst = true,
                        isLast = localRules.isEmpty(),
                        isDragging = false
                    )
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

                    val rulesTopDividerAlpha by animateFloatAsState(
                        targetValue = if (!isDraggingAnyStation) 1f else 0f,
                        animationSpec = tween(
                            durationMillis = if (isDraggingAnyStation) 90 else 180,
                            easing = FastOutSlowInEasing
                        ),
                        label = "station_rules_top_divider_alpha"
                    )
                    Box(modifier = Modifier.graphicsLayer { alpha = rulesTopDividerAlpha }) {
                        AppleInsetDivider(startIndent = 16.dp, endIndent = 16.dp)
                    }

                    if (localRules.isEmpty()) {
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
                    }
            }
        }

        // 各快递房规则直接作为 LazyColumn 子项，支持 Calvin-LL/Reorderable 零裁剪悬浮与边缘自动滚动
        if (localRules.isNotEmpty()) {
            itemsIndexed(
                items = localRules,
                key = { _, rule -> "$STATION_RULE_KEY_PREFIX${rule.stationNumber}" }
            ) { index, rule ->
                val itemKey = "$STATION_RULE_KEY_PREFIX${rule.stationNumber}"
                ReorderableItem(
                    state = reorderableLazyListState,
                    key = itemKey
                ) { isDragging ->
                    val accent = stationAccentColor(rule.stationNumber, isDark)
                    val ruleDividerAlpha by animateFloatAsState(
                        targetValue = if (index < localRules.lastIndex && !isDragging && !isDraggingAnyStation) 1f else 0f,
                        animationSpec = tween(
                            durationMillis = if (isDragging || isDraggingAnyStation) 90 else 180,
                            easing = FastOutSlowInEasing
                        ),
                        label = "station_rule_divider_alpha"
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .groupedReorderCardRow(
                                isFirst = false,
                                isLast = index == localRules.lastIndex,
                                isDragging = isDragging
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 11.dp)
                        ) {
                            // 左侧色条与名称区绑定长按拖拽，右侧编辑/删除按钮独立无手势冲突
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (localRules.size > 1) {
                                            Modifier.longPressDraggableHandle(
                                                onDragStarted = {
                                                    isDraggingAnyStation = true
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                },
                                                onDragStopped = {
                                                    isDraggingAnyStation = false
                                                    if (localRules != latestPersistedRules) {
                                                        pendingRuleOrderIds = localRules.map { it.stationNumber }
                                                        latestOnReorderStations(localRules)
                                                    }
                                                }
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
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
                                            isDraggingAnyStation = false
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

        item(key = "station_rules_footer") {
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsSectionFooter(text = "长按拖动可调整顺序")
                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        // 二级位置显示（柜号 / 货架分区前缀：支持一键全开/全关与按快递房独立开关）
        item(key = "sub_location_display_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            val greenAccent = if (isDark) AppleGreenDark else AppleGreenTextLight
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
                            Text(
                                text = "在取件码前显示柜号 / 分区",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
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
                            .settingsRowClick {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showCustomSubLocationDialog = true
                            }
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = "自定义二级位置规则",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (settings.customSubLocationRules.isEmpty()) "未设置" else "已设 ${settings.customSubLocationRules.size} 条",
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
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    AppleInsetDivider(startIndent = 16.dp, endIndent = 16.dp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .settingsRowClick {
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
                                        .settingsRowClick {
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

                SettingsSectionFooter(text = "首页卡片、桌面组件与代取分享长图将同步遵循上述开关")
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
            },
            onOpenBusinessHours = {
                editingStationNumber = null
                businessHoursStationNumber = activeEditingRule.stationNumber
            },
            onOpenSmsTokenPicker = {
                editingStationNumber = null
                smsTokenBuilderTargetStation = activeEditingRule.stationNumber
                smsTokenBuilderInitialText = ""
                showSmsTokenBuilderDialog = true
            }
        )
    }

    val activeBusinessHoursRule = businessHoursStationNumber?.let { num ->
        settings.stationRules.firstOrNull { it.stationNumber == num }
    }
    if (activeBusinessHoursRule != null) {
        BusinessHoursDialog(
            title = "${activeBusinessHoursRule.displayName} 营业时间",
            initialHours = activeBusinessHoursRule.customBusinessHours
                ?: settings.globalBusinessHours.copy(enabled = false),
            isPerStation = true,
            onDismiss = { businessHoursStationNumber = null },
            onSave = { updated ->
                onUpdateStationCustomBusinessHours(activeBusinessHoursRule.stationNumber, updated)
                businessHoursStationNumber = null
            }
        )
    }

    if (showCustomSubLocationDialog) {
        CustomSubLocationRulesDialog(
            rules = settings.customSubLocationRules,
            stationRules = settings.stationRules,
            onAddRule = onAddCustomSubLocationRule,
            onRemoveRule = onRemoveCustomSubLocationRule,
            onDismiss = { showCustomSubLocationDialog = false }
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
            },
            onOpenSmsTokenPicker = {
                showAddStationDialog = false
                smsTokenBuilderTargetStation = null
                smsTokenBuilderInitialText = ""
                showSmsTokenBuilderDialog = true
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
            onFeedbackMessage = onFeedbackMessage,
            onOpenSmsTokenPicker = { currentSms ->
                showRuleTestDialog = false
                smsTokenBuilderTargetStation = null
                smsTokenBuilderInitialText = currentSms
                showSmsTokenBuilderDialog = true
            }
        )
    }

    if (showSmsTokenBuilderDialog) {
        SmsTokenRuleBuilderDialog(
            stationRules = settings.stationRules,
            excludedCodeTokens = settings.excludedCodeTokens,
            fixedTargetStationNumber = smsTokenBuilderTargetStation,
            initialSmsText = smsTokenBuilderInitialText,
            onDismiss = {
                showSmsTokenBuilderDialog = false
                smsTokenBuilderTargetStation = null
                smsTokenBuilderInitialText = ""
            },
            onFeedbackMessage = onFeedbackMessage,
            onApply = { targetStationNum, newStationName, stationKeywords, excludedTokens ->
                if (stationKeywords.isNotEmpty()) {
                    if (targetStationNum != null && settings.stationRules.any { it.stationNumber == targetStationNum }) {
                        stationKeywords.forEach { kw ->
                            onAddStationKeyword(targetStationNum, kw)
                        }
                    } else {
                        val finalName = newStationName.ifBlank { stationKeywords.first().take(12) }
                        onAddStation(finalName, null, stationKeywords)
                    }
                }
                excludedTokens.forEach { token ->
                    onAddExcludedCodeToken(token)
                }
                showSmsTokenBuilderDialog = false
                smsTokenBuilderTargetStation = null
                smsTokenBuilderInitialText = ""
                onFeedbackMessage("已应用词块规则")
            }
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
