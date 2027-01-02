package io.github.mashirojkb.pickupcode.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.StationBusinessHours
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.settingsRowClick
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.AddNewStationDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.BusinessHoursDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.CustomSubLocationRulesDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.EditStationRuleDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ImportStationRulesDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ResetStationRulesConfirmDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.RuleMatchTestDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.SmsTokenRuleBuilderDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.SplitStationRuleDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.StationRuleQrDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.SettingsBadgePalette
import io.github.mashirojkb.pickupcode.ui.theme.drawReorderHairlineDivider
import io.github.mashirojkb.pickupcode.ui.theme.groupedReorderCardRow
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private const val STATION_RULE_KEY_PREFIX = "station_rule_"

@Composable
fun RulesSettingsScreen(
    settings: AppSettings,
    items: List<PickupItemEntity> = emptyList(),
    initialOpenRuleTest: Boolean = false,
    initialOpenRuleQrExport: Boolean = false,
    onAddStation: (displayName: String, badgeNumber: Int?, keywords: List<String>) -> Unit,
    onDeleteStation: (stationNumber: Int) -> Unit,
    onReorderStations: (List<StationRule>) -> Unit,
    onAddStationKeyword: (stationNumber: Int, keyword: String) -> Unit,
    onRemoveStationKeyword: (stationNumber: Int, keyword: String) -> Unit,
    onUpdateStationRuleInfo: (stationNumber: Int, newName: String, badgeNumber: Int?, keywords: List<String>, pendingNewKeyword: String) -> Unit,
    onSplitStationRule: (sourceStationNumber: Int, sourceRemainingKeywords: List<String>, newStationName: String, newStationKeywords: List<String>) -> Unit = { _, _, _, _ -> },
    onSetSubLocationGlobal: (Boolean) -> Unit = {},
    onTogglePrioritizeSubLocationSort: (Boolean) -> Unit = {},
    onSetSubLocationForStation: (stationNumber: Int, enabled: Boolean) -> Unit = { _, _ -> },
    onAddCustomSubLocationRule: (pattern: String, stationNumber: Int?, isRegex: Boolean) -> Unit = { _, _, _ -> },
    onRemoveCustomSubLocationRule: (ruleId: String) -> Unit = {},
    onUpdateStationCustomBusinessHours: (stationNumber: Int, hours: StationBusinessHours?) -> Unit = { _, _ -> },
    onResetStationRules: () -> Unit,
    onAddExcludedCodeToken: (String) -> Unit,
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
    val deleteRed = SettingsBadgePalette.red(isDark)
    val listState = rememberLazyListState()

    var editingStationNumber by remember { mutableStateOf<Int?>(null) }
    var splittingStationNumber by remember { mutableStateOf<Int?>(null) }
    var showAddStationDialog by remember { mutableStateOf(false) }
    var showImportRulesDialog by remember { mutableStateOf(false) }
    var showRuleTestDialog by remember { mutableStateOf(initialOpenRuleTest) }
    var showSmsTokenBuilderDialog by remember { mutableStateOf(false) }
    var smsTokenBuilderTargetStation by remember { mutableStateOf<Int?>(null) }
    var smsTokenBuilderInitialText by remember { mutableStateOf("") }
    var showResetRulesConfirmDialog by remember { mutableStateOf(false) }
    var showRuleQrExportDialog by remember { mutableStateOf(initialOpenRuleQrExport) }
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
            val anchorIdx = listState.firstVisibleItemIndex
            val anchorOffset = listState.firstVisibleItemScrollOffset
            localRules = localRules.toMutableList().apply {
                add(toIdx, removeAt(fromIdx))
            }
            if (from.index == anchorIdx || to.index == anchorIdx) {
                listState.requestScrollToItem(anchorIdx, anchorOffset)
            }
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val actionIconBg = SettingsBadgePalette.pillSurface(isDark)
    val verticalSepColor = SettingsBadgePalette.subtleBorder(isDark)

    SettingsSubPageScaffold(
        title = SettingsSubPage.STATION_MANAGEMENT.title,
        onBack = onBack,
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
        // 1. 快递房列表（独立工具条 + 下方无缝可拖拽快递房列表）
        item(key = "station_rules_header") {
            SettingsSectionHeader(
                title = "快递房列表",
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
            val rulesTopDividerAlphaState = animateFloatAsState(
                targetValue = if (localRules.isNotEmpty() && !isDraggingAnyStation) 1f else 0f,
                animationSpec = tween(
                    durationMillis = if (isDraggingAnyStation) 90 else 180,
                    easing = FastOutSlowInEasing
                ),
                label = "station_rules_top_divider_alpha"
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .groupedReorderCardRow(
                        isFirst = true,
                        isLast = localRules.isEmpty(),
                        isDragging = false
                    )
                    .drawReorderHairlineDivider(
                        alphaProvider = { rulesTopDividerAlphaState.value },
                        startIndent = 16.dp,
                        endIndent = 16.dp
                    )
            ) {
                    // 模拟测试 / 导出规则 / 导入规则三联发丝操作栏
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
                                contentDescription = "导出规则二维码",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "导出规则二维码",
                                style = MaterialTheme.typography.labelMedium.copy(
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
                                contentDescription = "导入规则二维码",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = "导入规则二维码",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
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

        // 各快递房规则直接作为 LazyColumn 子项，使用零布局占位发丝线彻底消除拖拽高度差跳动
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
                    val ruleDividerAlphaState = animateFloatAsState(
                        targetValue = if (index < localRules.lastIndex && !isDragging && !isDraggingAnyStation) 1f else 0f,
                        animationSpec = tween(
                            durationMillis = if (isDragging || isDraggingAnyStation) 90 else 180,
                            easing = FastOutSlowInEasing
                        ),
                        label = "station_rule_divider_alpha"
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .groupedReorderCardRow(
                                isFirst = false,
                                isLast = index == localRules.lastIndex,
                                isDragging = isDragging
                            )
                            .drawReorderHairlineDivider(
                                alphaProvider = { ruleDividerAlphaState.value },
                                startIndent = 28.dp,
                                endIndent = AppleCorners.SettingsRowPadding
                            )
                            .padding(AppleCorners.SettingsRowPadding)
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
                }
            }
        }

        item(key = "station_rules_footer") {
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsSectionFooter(text = "长按拖动可调整顺序")
                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        // 2. 柜号 / 分区（严禁挂载 animateItem()，根治收起「按快递房单独设置」回滚时上方文字叠压跳动 Bug）
        item(key = "sub_location_display_card") {
            val blueAccent = SettingsBadgePalette.blue(isDark)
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
            val subLocArrowRotation by animateFloatAsState(
                targetValue = if (expandSubLocationStations) 90f else 0f,
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                label = "sub_loc_station_arrow_rotation"
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsSectionHeader(title = "柜号 / 分区")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(AppleCorners.SettingsRowPadding)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AppleSettingsIconBadge(
                                icon = AppIcons.Layers,
                                containerColor = SettingsBadgePalette.teal(isDark)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "取件码前显示柜号 / 分区",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val subLocOptions = remember { listOf("全部开启", "全部关闭") }
                        val subLocSelectedIndex = when {
                            allEnabled -> 0
                            allDisabled -> 1
                            else -> -1
                        }
                        LiquidSegmentedControl(
                            options = subLocOptions,
                            selectedIndex = subLocSelectedIndex,
                            onSelectIndex = { idx ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSetSubLocationGlobal(idx == 0)
                            },
                            accentColor = blueAccent,
                            height = 38.dp
                        )
                    }

                    AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = AppleCorners.SettingsRowPadding)

                    SettingsStandardActionRow(
                        icon = AppIcons.Tune,
                        badgeColor = SettingsBadgePalette.indigo(isDark),
                        title = "自定义柜号 / 分区规则",
                        subtitle = null,
                        trailingText = if (settings.customSubLocationRules.isEmpty()) "未设置" else "已设 ${settings.customSubLocationRules.size} 条",
                        trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = { showCustomSubLocationDialog = true }
                    )

                    AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = AppleCorners.SettingsRowPadding)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .settingsRowClick {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expandSubLocationStations = !expandSubLocationStations
                            }
                            .padding(AppleCorners.SettingsRowPadding)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = AppIcons.Storefront,
                                containerColor = SettingsBadgePalette.orange(isDark)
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
                        Spacer(modifier = Modifier.width(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "已开 $enabledCount / $totalStations",
                                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                softWrap = false,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = AppIcons.ArrowForwardIos,
                                contentDescription = if (expandSubLocationStations) "收起" else "展开",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f),
                                modifier = Modifier
                                    .size(13.dp)
                                    .graphicsLayer { rotationZ = subLocArrowRotation }
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = expandSubLocationStations,
                        enter = expandVertically(
                            expandFrom = Alignment.Top,
                            animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                        ) + fadeIn(tween(160)),
                        exit = fadeOut(tween(100)) + shrinkVertically(
                            shrinkTowards = Alignment.Top,
                            animationSpec = spring(dampingRatio = 0.92f, stiffness = 460f)
                        )
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            allStationEntries.forEach { (stationNum, displayName) ->
                                AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = AppleCorners.SettingsRowPadding)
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

                    AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = AppleCorners.SettingsRowPadding)

                    SettingsSwitchRow(
                        icon = AppIcons.SwapHoriz,
                        iconColor = SettingsBadgePalette.blue(isDark),
                        title = "优先按柜号 / 分区排序",
                        checked = settings.prioritizeSubLocationSort,
                        showDivider = false,
                        onCheckedChange = onTogglePrioritizeSubLocationSort
                    )
                }

                SettingsSectionFooter(text = "首页、桌面组件与分享长图同步生效")
            }
        }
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
