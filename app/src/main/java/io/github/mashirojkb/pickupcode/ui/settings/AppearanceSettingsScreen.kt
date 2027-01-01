package io.github.mashirojkb.pickupcode.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.settingsRowClick
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeLight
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
    onSelectAppLanguage: (AppLanguage) -> Unit = {},
    onSelectPickupSortMode: (PickupSortMode) -> Unit,
    onToggleStationCollapse: (Boolean) -> Unit,
    onToggleStationMarkAll: (Boolean) -> Unit,
    onToggleNewYearTheme: (Boolean) -> Unit = {},
    onReorderHomeSections: (List<HomeSectionType>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val tealAccent = if (isDark) Color(0xFF64D2FF) else Color(0xFF32ADE6)
    val listState = rememberLazyListState()
    var showLanguagePickerDialog by remember { mutableStateOf(false) }
    var showProductRemarkModeDialog by remember { mutableStateOf(false) }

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
            // 1. 长辈模式（独立置顶单卡）
            item(key = "elder_mode_top_card") {
                Column(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .settingsRowClick {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleElderMode(!settings.elderModeEnabled)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = AppIcons.TouchApp,
                                containerColor = statusAmber
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "长辈模式",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        LiquidSwitch(
                            checked = settings.elderModeEnabled,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleElderMode(enabled)
                            }
                        )
                    }
                }
            }

            // 2. 主题与语言（应用图标 / 元旦跨年主题 / 应用语言单行弹窗）
            item(key = "theme_and_language_card") {
                Column(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                ) {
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
                                .settingsRowClick {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenAppIconPicker()
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AppleSettingsIconBadge(
                                    icon = AppIcons.Palette,
                                    containerColor = Color(0xFFCC8E55)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "应用图标",
                                    style = MaterialTheme.typography.titleSmall,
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
                                    size = 30.dp,
                                    isDark = isDark
                                )
                                Text(
                                    text = activeAppIconStyle.displayName,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    softWrap = false,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = AppIcons.ArrowForwardIos,
                                    contentDescription = "选择应用图标",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)

                        SettingsStandardActionRow(
                            icon = AppIcons.Public,
                            badgeColor = blueAccent,
                            title = "应用语言",
                            subtitle = null,
                            trailingText = settings.appLanguage.displayName,
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { showLanguagePickerDialog = true }
                        )

                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsRowClick {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleNewYearTheme(!settings.newYearThemeEnabled)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AppleSettingsIconBadge(
                                    icon = AppIcons.AutoAwesome,
                                    containerColor = Color(0xFFC99532)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "元旦跨年主题",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            LiquidSwitch(
                                checked = settings.newYearThemeEnabled,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleNewYearTheme(enabled)
                                }
                            )
                        }
                    }
                }
            }

            // 3. 列表与交互（排序方式 / 快递房收起 / 一键已取 / 左滑核销）
            item(key = "list_and_interaction_card") {
                val sortOptions = remember { PickupSortMode.entries.map { it.displayName } }
                Column(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                ) {
                    SettingsSectionHeader(title = "列表与交互")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AppleSettingsIconBadge(
                                    icon = AppIcons.Tune,
                                    containerColor = blueAccent
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "取件码排序方式",
                                    style = MaterialTheme.typography.titleSmall,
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

                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)

                        SettingsStandardActionRow(
                            icon = AppIcons.EditNote,
                            badgeColor = statusAmber,
                            title = "商品备注",
                            subtitle = null,
                            trailingText = settings.productRemarkDisplayMode.displayName,
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { showProductRemarkModeDialog = true }
                        )

                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsRowClick {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleStationCollapse(!settings.enableStationCollapse)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AppleSettingsIconBadge(
                                    icon = AppIcons.UnfoldLess,
                                    containerColor = tealAccent
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "收起快递房",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            LiquidSwitch(
                                checked = settings.enableStationCollapse,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleStationCollapse(enabled)
                                }
                            )
                        }

                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsRowClick {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleStationMarkAll(!settings.enableStationMarkAll)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AppleSettingsIconBadge(
                                    icon = AppIcons.DoneAll,
                                    containerColor = statusGreen
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "快递房一键已取",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            LiquidSwitch(
                                checked = settings.enableStationMarkAll,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleStationMarkAll(enabled)
                                }
                            )
                        }

                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsRowClick {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleSwipeToMarkPickedUp(!settings.swipeToMarkPickedUpEnabled)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AppleSettingsIconBadge(
                                    icon = AppIcons.CheckCircle,
                                    containerColor = statusGreen
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "左滑标记已取",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            LiquidSwitch(
                                checked = settings.swipeToMarkPickedUpEnabled,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleSwipeToMarkPickedUp(enabled)
                                }
                            )
                        }
                    }
                }
            }

            // 4. 首页布局排序（接入 Calvin-LL/Reorderable ReorderableColumn，关闭外层裁剪避免悬浮裁边）
            item(key = "home_layout_order_card") {
                val draggedRowBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFFFFFFF)
                val dragShadowColor = if (isDark) Color.Black.copy(alpha = 0.50f) else Color(0xFF1C1C1E).copy(alpha = 0.16f)
                Column(
                    modifier = Modifier
                        .animateItem()
                        .fillMaxWidth()
                ) {
                    SettingsSectionHeader(title = "首页布局排序")

                    var isDraggingAnyHomeSection by remember { mutableStateOf(false) }

                    ReorderableColumn(
                        list = localHomeSections,
                        onSettle = { fromIndex, toIndex ->
                            isDraggingAnyHomeSection = false
                            if (fromIndex != toIndex &&
                                fromIndex in localHomeSections.indices &&
                                toIndex in localHomeSections.indices
                            ) {
                                val reordered = localHomeSections.toMutableList().apply {
                                    add(toIndex, removeAt(fromIndex))
                                }
                                localHomeSections = reordered
                                pendingHomeSections = reordered
                                latestOnReorderHomeSections(reordered)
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
                                    HomeSectionType.IDENTITY_CODES -> blueAccent
                                    HomeSectionType.PICKUP_LIST -> statusAmber
                                    HomeSectionType.HISTORY_PACKAGES -> statusGreen
                                }
                                val sectionIcon = when (sectionType) {
                                    HomeSectionType.IDENTITY_CODES -> AppIcons.QrCode2
                                    HomeSectionType.PICKUP_LIST -> AppIcons.Inventory2
                                    HomeSectionType.HISTORY_PACKAGES -> AppIcons.History
                                }
                                val sectionDividerAlpha by animateFloatAsState(
                                    targetValue = if (index < localHomeSections.lastIndex && !isDragging && !isDraggingAnyHomeSection) 1f else 0f,
                                    animationSpec = tween(
                                        durationMillis = if (isDragging || isDraggingAnyHomeSection) 90 else 180,
                                        easing = FastOutSlowInEasing
                                    ),
                                    label = "home_section_divider_alpha"
                                )

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .groupedReorderCardRow(
                                            isFirst = index == 0,
                                            isLast = index == localHomeSections.lastIndex,
                                            isDragging = isDragging,
                                            cornerRadius = AppleCorners.SettingsCard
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
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        AppleSettingsIconBadge(
                                            icon = sectionIcon,
                                            containerColor = sectionAccent
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = sectionType.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (index < localHomeSections.lastIndex) {
                                        Box(modifier = Modifier.graphicsLayer { alpha = sectionDividerAlpha }) {
                                            AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)
                                        }
                                    }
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
}

@Composable
private fun ProductRemarkDisplayModePickerDialog(
    currentMode: ProductRemarkDisplayMode,
    onSelect: (ProductRemarkDisplayMode) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val closeBtnBg = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF1C1C1E).copy(alpha = 0.06f)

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
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val closeBtnBg = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF1C1C1E).copy(alpha = 0.06f)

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
