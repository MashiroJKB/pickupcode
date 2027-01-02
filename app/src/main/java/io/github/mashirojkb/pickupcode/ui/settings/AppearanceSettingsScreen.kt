package io.github.mashirojkb.pickupcode.ui.settings

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.HomeSectionType
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.ProductRemarkDisplayMode
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.settingsRowClick
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.RemarkPresetsManageDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.LocalElderMode
import io.github.mashirojkb.pickupcode.ui.theme.SettingsBadgePalette
import io.github.mashirojkb.pickupcode.ui.theme.drawReorderHairlineDivider
import io.github.mashirojkb.pickupcode.ui.theme.groupedReorderCardRow
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.util.AppIconStyle
import io.github.mashirojkb.pickupcode.util.AppLanguage
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import sh.calvin.reorderable.ReorderableColumn

@Composable
fun AppearanceSettingsScreen(
    settings: AppSettings,
    activeAppIconStyle: AppIconStyle,
    onOpenAppIconPicker: () -> Unit,
    onToggleElderMode: (Boolean) -> Unit = {},
    onToggleSwipeToMarkPickedUp: (Boolean) -> Unit = {},
    onSelectProductRemarkDisplayMode: (ProductRemarkDisplayMode) -> Unit = {},
    onAddRemarkPreset: (String) -> Unit = {},
    onRemoveRemarkPreset: (String) -> Unit = {},
    onResetRemarkPresets: () -> Unit = {},
    onSelectAppLanguage: (AppLanguage) -> Unit = {},
    onSelectPickupSortMode: (PickupSortMode) -> Unit,
    onToggleStationCollapse: (Boolean) -> Unit,
    onToggleStationMarkAll: (Boolean) -> Unit,
    onToggleShowPendingPurchasesOnHome: (Boolean) -> Unit = {},
    onToggleSeasonalTheme: (Boolean, String) -> Unit = { _, _ -> },
    onSelectSeasonalThemePreference: (SeasonalThemePreference) -> Unit = { pref ->
        onToggleSeasonalTheme(pref != SeasonalThemePreference.OFF, pref.displayName)
    },
    onReorderHomeSections: (List<HomeSectionType>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val elder = LocalElderMode.current
    val blueAccent = SettingsBadgePalette.blue(isDark)
    val listState = rememberLazyListState()
    var showLanguagePickerDialog by remember { mutableStateOf(false) }
    var showProductRemarkModeDialog by remember { mutableStateOf(false) }
    var showRemarkPresetsDialog by remember { mutableStateOf(false) }
    var showSeasonalThemePickerDialog by remember { mutableStateOf(false) }

    var localHomeSections by remember { mutableStateOf(settings.homeSectionOrder) }
    var pendingHomeSections by remember { mutableStateOf<List<HomeSectionType>?>(null) }
    val latestOnReorderHomeSections by rememberUpdatedState(onReorderHomeSections)

    LaunchedEffect(settings.homeSectionOrder) {
        val pending = pendingHomeSections
        if (pending != null) {
            if (settings.homeSectionOrder == pending) {
                pendingHomeSections = null
            }
        } else {
            localHomeSections = settings.homeSectionOrder
        }
    }

    SettingsSubPageScaffold(
        title = SettingsSubPage.APPEARANCE.title,
        onBack = onBack,
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // 1. 长辈模式（独立置顶单卡，复用统一 SettingsSwitchRow）
            item(key = "elder_mode_top_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                ) {
                    SettingsSwitchRow(
                        icon = AppIcons.Person,
                        iconColor = SettingsBadgePalette.pink(isDark),
                        title = "长辈模式",
                        checked = settings.elderModeEnabled,
                        showDivider = false,
                        onCheckedChange = onToggleElderMode
                    )
                }
            }

            // 2. 主题与语言（应用图标 / 应用语言 / 外观主题）
            item(key = "theme_and_language_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "主题与语言")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = if (elder.enabled) elder.minRowHeight else 0.dp)
                                .settingsRowClick {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenAppIconPicker()
                                }
                                .padding(
                                    horizontal = AppleCorners.SettingsRowPadding,
                                    vertical = if (elder.enabled) 16.dp else AppleCorners.SettingsRowPadding
                                )
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AppleSettingsIconBadge(
                                    icon = AppIcons.Apps,
                                    containerColor = SettingsBadgePalette.purple(isDark)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "应用图标",
                                    style = if (elder.enabled) {
                                        MaterialTheme.typography.titleSmall.copy(
                                            fontSize = elder.scaleTitle(15f),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    } else {
                                        MaterialTheme.typography.titleSmall
                                    },
                                    color = MaterialTheme.colorScheme.onSurface,
                                    softWrap = false,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppIconArtworkThumb(
                                    style = activeAppIconStyle,
                                    size = AppleCorners.SettingsIconSize,
                                    cornerRadius = AppleCorners.SettingsIconCorner,
                                    isDark = isDark
                                )
                                Text(
                                    text = activeAppIconStyle.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    softWrap = false,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = AppIcons.ArrowForwardIos,
                                    contentDescription = "选择应用图标",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        AppleInsetDivider(
                            startIndent = AppleCorners.SettingsDividerIndent,
                            endIndent = AppleCorners.SettingsRowPadding
                        )

                        SettingsStandardActionRow(
                            icon = AppIcons.Public,
                            badgeColor = SettingsBadgePalette.teal(isDark),
                            title = "应用语言",
                            subtitle = null,
                            trailingText = settings.appLanguage.displayName,
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { showLanguagePickerDialog = true }
                        )

                        AppleInsetDivider(
                            startIndent = AppleCorners.SettingsDividerIndent,
                            endIndent = AppleCorners.SettingsRowPadding
                        )

                        SettingsStandardActionRow(
                            icon = AppIcons.AutoAwesome,
                            badgeColor = SettingsBadgePalette.amber(isDark),
                            title = "外观主题",
                            subtitle = null,
                            trailingText = settings.seasonalThemePreference.displayName,
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { showSeasonalThemePickerDialog = true }
                        )
                    }
                }
            }

            // 3. 列表与交互
            item(key = "list_and_interaction_card") {
                val sortOptions = remember { PickupSortMode.entries.map { it.displayName } }
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "列表与交互")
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
                                    icon = AppIcons.Tune,
                                    containerColor = blueAccent
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "取件码排序",
                                    style = if (elder.enabled) {
                                        MaterialTheme.typography.titleSmall.copy(
                                            fontSize = elder.scaleTitle(15f),
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    } else {
                                        MaterialTheme.typography.titleSmall
                                    },
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            LiquidSegmentedControl(
                                options = sortOptions,
                                selectedIndex = PickupSortMode.entries.indexOf(settings.pickupSortMode).coerceAtLeast(0),
                                onSelectIndex = { idx ->
                                    PickupSortMode.entries.getOrNull(idx)?.let(onSelectPickupSortMode)
                                },
                                accentColor = blueAccent,
                                height = 38.dp
                            )
                        }

                        AppleInsetDivider(
                            startIndent = AppleCorners.SettingsDividerIndent,
                            endIndent = AppleCorners.SettingsRowPadding
                        )

                        SettingsStandardActionRow(
                            icon = AppIcons.EditNote,
                            badgeColor = SettingsBadgePalette.orange(isDark),
                            title = "商品备注",
                            subtitle = null,
                            trailingText = settings.productRemarkDisplayMode.displayName,
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { showProductRemarkModeDialog = true }
                        )

                        AppleInsetDivider(
                            startIndent = AppleCorners.SettingsDividerIndent,
                            endIndent = AppleCorners.SettingsRowPadding
                        )

                        SettingsStandardActionRow(
                            icon = AppIcons.Label,
                            badgeColor = SettingsBadgePalette.pink(isDark),
                            title = "快捷填入词",
                            subtitle = null,
                            trailingText = if (settings.remarkPresets.isEmpty()) {
                                "未设置"
                            } else {
                                "${settings.remarkPresets.size} 项"
                            },
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { showRemarkPresetsDialog = true }
                        )

                        AppleInsetDivider(
                            startIndent = AppleCorners.SettingsDividerIndent,
                            endIndent = AppleCorners.SettingsRowPadding
                        )

                        SettingsSwitchRow(
                            icon = AppIcons.ShoppingCart,
                            iconColor = SettingsBadgePalette.amber(isDark),
                            title = "显示待到货清单",
                            checked = settings.showPendingPurchasesOnHome,
                            showDivider = true,
                            onCheckedChange = onToggleShowPendingPurchasesOnHome
                        )

                        SettingsSwitchRow(
                            icon = AppIcons.UnfoldLess,
                            iconColor = SettingsBadgePalette.indigo(isDark),
                            title = "允许折叠快递房",
                            checked = settings.enableStationCollapse,
                            showDivider = true,
                            onCheckedChange = onToggleStationCollapse
                        )

                        SettingsSwitchRow(
                            icon = AppIcons.DoneAll,
                            iconColor = SettingsBadgePalette.green(isDark),
                            title = "显示一键已取",
                            checked = settings.enableStationMarkAll,
                            showDivider = true,
                            onCheckedChange = onToggleStationMarkAll
                        )

                        SettingsSwitchRow(
                            icon = AppIcons.SwapHoriz,
                            iconColor = SettingsBadgePalette.teal(isDark),
                            title = "左滑标记已取",
                            checked = settings.swipeToMarkPickedUpEnabled,
                            showDivider = false,
                            onCheckedChange = onToggleSwipeToMarkPickedUp
                        )
                    }
                }
            }

            // 4. 首页布局排序（关闭待到货清单时自动隐藏其拖动项，且保留原位供重新开启时还原）
            item(key = "home_layout_order_card") {
                val visibleHomeSections = remember(localHomeSections, settings.showPendingPurchasesOnHome) {
                    if (settings.showPendingPurchasesOnHome) {
                        localHomeSections
                    } else {
                        localHomeSections.filterNot { it == HomeSectionType.PENDING_PURCHASES }
                    }
                }
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "首页布局排序")

                    var isDraggingAnyHomeSection by remember { mutableStateOf(false) }

                    ReorderableColumn(
                        list = visibleHomeSections,
                        onSettle = { fromIndex, toIndex ->
                            isDraggingAnyHomeSection = false
                            if (fromIndex != toIndex &&
                                fromIndex in visibleHomeSections.indices &&
                                toIndex in visibleHomeSections.indices
                            ) {
                                val reorderedVisible = visibleHomeSections.toMutableList().apply {
                                    add(toIndex, removeAt(fromIndex))
                                }
                                val mergedFull = if (settings.showPendingPurchasesOnHome) {
                                    reorderedVisible
                                } else {
                                    val hiddenIdx = localHomeSections.indexOf(HomeSectionType.PENDING_PURCHASES)
                                    reorderedVisible.toMutableList().apply {
                                        val targetIdx = if (hiddenIdx >= 0) hiddenIdx.coerceIn(0, size) else size
                                        add(targetIdx, HomeSectionType.PENDING_PURCHASES)
                                    }
                                }
                                localHomeSections = mergedFull
                                pendingHomeSections = mergedFull
                                latestOnReorderHomeSections(mergedFull)
                            }
                        },
                        onMove = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { index, sectionType, isDragging ->
                        key(sectionType.key) {
                            ReorderableItem {
                                val sectionAccent = when (sectionType) {
                                    HomeSectionType.IDENTITY_CODES -> SettingsBadgePalette.blue(isDark)
                                    HomeSectionType.PICKUP_LIST -> SettingsBadgePalette.orange(isDark)
                                    HomeSectionType.PENDING_PURCHASES -> SettingsBadgePalette.amber(isDark)
                                    HomeSectionType.HISTORY_PACKAGES -> SettingsBadgePalette.green(isDark)
                                }
                                val sectionIcon = when (sectionType) {
                                    HomeSectionType.IDENTITY_CODES -> AppIcons.QrCode2
                                    HomeSectionType.PICKUP_LIST -> AppIcons.Inventory2
                                    HomeSectionType.PENDING_PURCHASES -> AppIcons.ShoppingCart
                                    HomeSectionType.HISTORY_PACKAGES -> AppIcons.History
                                }
                                val sectionDividerAlphaState = animateFloatAsState(
                                    targetValue = if (index < visibleHomeSections.lastIndex && !isDragging && !isDraggingAnyHomeSection) 1f else 0f,
                                    animationSpec = tween(
                                        durationMillis = if (isDragging || isDraggingAnyHomeSection) 90 else 180,
                                        easing = FastOutSlowInEasing
                                    ),
                                    label = "home_section_divider_alpha"
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = if (elder.enabled) elder.minRowHeight else 0.dp)
                                        .groupedReorderCardRow(
                                            isFirst = index == 0,
                                            isLast = index == visibleHomeSections.lastIndex,
                                            isDragging = isDragging,
                                            cornerRadius = AppleCorners.SettingsCard
                                        )
                                        .drawReorderHairlineDivider(
                                            alphaProvider = { sectionDividerAlphaState.value },
                                            startIndent = AppleCorners.SettingsDividerIndent,
                                            endIndent = AppleCorners.SettingsRowPadding
                                        )
                                        .longPressDraggableHandle(
                                            onDragStarted = {
                                                isDraggingAnyHomeSection = true
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onDragStopped = {
                                                isDraggingAnyHomeSection = false
                                            }
                                        )
                                        .padding(
                                            horizontal = AppleCorners.SettingsRowPadding,
                                            vertical = if (elder.enabled) 16.dp else AppleCorners.SettingsRowPadding
                                        )
                                ) {
                                    AppleSettingsIconBadge(
                                        icon = sectionIcon,
                                        containerColor = sectionAccent
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = sectionType.displayName,
                                        style = if (elder.enabled) {
                                            MaterialTheme.typography.titleSmall.copy(
                                                fontSize = elder.scaleTitle(15f),
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        } else {
                                            MaterialTheme.typography.titleSmall
                                        },
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    SettingsSectionFooter(text = "长按拖动可调整顺序")
                }
            }
        }
    }

    if (showLanguagePickerDialog) {
        AppLanguagePickerDialog(
            currentLanguage = settings.appLanguage,
            onSelect = { lang ->
                showLanguagePickerDialog = false
                onSelectAppLanguage(lang)
            },
            onDismiss = { showLanguagePickerDialog = false }
        )
    }

    if (showProductRemarkModeDialog) {
        ProductRemarkDisplayModePickerDialog(
            currentMode = settings.productRemarkDisplayMode,
            onSelect = { mode ->
                showProductRemarkModeDialog = false
                onSelectProductRemarkDisplayMode(mode)
            },
            onDismiss = { showProductRemarkModeDialog = false }
        )
    }

    if (showRemarkPresetsDialog) {
        RemarkPresetsManageDialog(
            presets = settings.remarkPresets,
            onAddPreset = onAddRemarkPreset,
            onRemovePreset = onRemoveRemarkPreset,
            onResetPresets = onResetRemarkPresets,
            onDismiss = { showRemarkPresetsDialog = false }
        )
    }

    if (showSeasonalThemePickerDialog) {
        SeasonalThemePickerDialog(
            currentPreference = settings.seasonalThemePreference,
            onSelect = { pref ->
                showSeasonalThemePickerDialog = false
                onSelectSeasonalThemePreference(pref)
            },
            onDismiss = { showSeasonalThemePickerDialog = false }
        )
    }
}

@Composable
private fun SeasonalThemePickerDialog(
    currentPreference: SeasonalThemePreference,
    onSelect: (SeasonalThemePreference) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = SettingsBadgePalette.blue(isDark)
    val groupedSurface = SettingsBadgePalette.neutralSurface(isDark)
    val closeBtnBg = SettingsBadgePalette.pillSurface(isDark)

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "外观主题",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .background(closeBtnBg, CircleShape)
                        .clip(CircleShape)
                        .appleBounceClick(pressedScale = 0.90f) { dismiss() }
                ) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = "关闭",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(groupedSurface, AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
            ) {
                SeasonalThemePreference.entries.forEachIndexed { idx, pref ->
                    val isSelected = pref == currentPreference
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .settingsRowClick {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dismiss { onSelect(pref) }
                            }
                            .padding(AppleCorners.SettingsRowPadding)
                    ) {
                        Text(
                            text = pref.displayName,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) blueAccent else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = AppIcons.Check,
                                contentDescription = null,
                                tint = blueAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (idx < SeasonalThemePreference.entries.lastIndex) {
                        AppleInsetDivider(
                            startIndent = AppleCorners.SettingsRowPadding,
                            endIndent = AppleCorners.SettingsRowPadding
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductRemarkDisplayModePickerDialog(
    currentMode: ProductRemarkDisplayMode,
    onSelect: (ProductRemarkDisplayMode) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = SettingsBadgePalette.blue(isDark)
    val groupedSurface = SettingsBadgePalette.neutralSurface(isDark)
    val closeBtnBg = SettingsBadgePalette.pillSurface(isDark)

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "商品备注",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .background(closeBtnBg, CircleShape)
                        .clip(CircleShape)
                        .appleBounceClick(pressedScale = 0.90f) { dismiss() }
                ) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = "关闭",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(groupedSurface, AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
            ) {
                ProductRemarkDisplayMode.entries.forEachIndexed { idx, mode ->
                    val isSelected = mode == currentMode
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .settingsRowClick {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dismiss { onSelect(mode) }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = mode.displayName,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) blueAccent else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = AppIcons.Check,
                                contentDescription = null,
                                tint = blueAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (idx < ProductRemarkDisplayMode.entries.lastIndex) {
                        AppleInsetDivider(startIndent = 16.dp, endIndent = 16.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppLanguagePickerDialog(
    currentLanguage: AppLanguage,
    onSelect: (AppLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = SettingsBadgePalette.blue(isDark)
    val groupedSurface = SettingsBadgePalette.neutralSurface(isDark)
    val closeBtnBg = SettingsBadgePalette.pillSurface(isDark)

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "应用语言",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .background(closeBtnBg, CircleShape)
                        .clip(CircleShape)
                        .appleBounceClick(pressedScale = 0.90f) { dismiss() }
                ) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = "关闭",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(groupedSurface, AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
            ) {
                AppLanguage.entries.forEachIndexed { idx, lang ->
                    val isSelected = lang == currentLanguage
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .settingsRowClick {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dismiss { onSelect(lang) }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        androidx.compose.material3.Text(
                            text = lang.displayName,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) blueAccent else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = AppIcons.Check,
                                contentDescription = null,
                                tint = blueAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (idx < AppLanguage.entries.lastIndex) {
                        AppleInsetDivider(startIndent = 16.dp, endIndent = 16.dp)
                    }
                }
            }
        }
    }
}
