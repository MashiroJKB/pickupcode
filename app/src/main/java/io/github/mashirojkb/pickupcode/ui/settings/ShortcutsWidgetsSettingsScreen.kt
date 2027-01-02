package io.github.mashirojkb.pickupcode.ui.settings

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.AddDesktopWidgetDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.AppShortcutsConfigDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.SettingsBadgePalette
import io.github.mashirojkb.pickupcode.ui.theme.drawReorderHairlineDivider
import io.github.mashirojkb.pickupcode.ui.theme.groupedReorderCardRow
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.util.AppShortcutsManager
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private const val IDENTITY_ITEM_KEY_PREFIX = "identity_"

/**
 * 独立「桌面与快捷」设置页：
 * - 分组「桌面组件」：添加桌面组件 / 长按快捷菜单 / 组件显示商品备注
 * - 分组「首页平台入口」：使用原生图标 + 平台开关与长按拖拽排序（零高度差发丝分隔线 + 锚点锁定）
 */
@Composable
fun ShortcutsWidgetsSettingsScreen(
    settings: AppSettings,
    onToggleWidgetProductRemark: (Boolean) -> Unit,
    onToggleUseOriginalBrandIcons: (Boolean) -> Unit,
    onToggleIdentityCode: (IdentityCodeType, Boolean) -> Unit,
    onReorderIdentityCodes: (List<IdentityCodeType>) -> Unit,
    onResetIdentityCodeOrder: () -> Unit,
    onUpdateAppShortcuts: (List<String>) -> Unit,
    onFeedbackMessage: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val blueAccent = SettingsBadgePalette.blue(isDark)
    val listState = rememberLazyListState()

    var showAppShortcutsDialog by remember { mutableStateOf(false) }
    var showAddWidgetDialog by remember { mutableStateOf(false) }

    var localIdentityOrder by remember { mutableStateOf(settings.identityCodeOrder) }
    var pendingIdentityOrder by remember { mutableStateOf<List<IdentityCodeType>?>(null) }
    var isDraggingAnyIdentity by remember { mutableStateOf(false) }
    val latestOnReorderIdentityCodes by rememberUpdatedState(onReorderIdentityCodes)
    val latestPersistedIdentityOrder by rememberUpdatedState(settings.identityCodeOrder)

    LaunchedEffect(settings.identityCodeOrder) {
        val pending = pendingIdentityOrder
        if (pending != null) {
            if (settings.identityCodeOrder == pending) {
                pendingIdentityOrder = null
            }
        } else if (!isDraggingAnyIdentity) {
            localIdentityOrder = settings.identityCodeOrder
        }
    }

    val reorderableLazyListState = rememberReorderableLazyListState(listState) { from, to ->
        val fromKey = from.key as? String ?: return@rememberReorderableLazyListState
        val toKey = to.key as? String ?: return@rememberReorderableLazyListState
        if (!fromKey.startsWith(IDENTITY_ITEM_KEY_PREFIX) || !toKey.startsWith(IDENTITY_ITEM_KEY_PREFIX)) {
            return@rememberReorderableLazyListState
        }
        val fromIdx = localIdentityOrder.indexOfFirst { "$IDENTITY_ITEM_KEY_PREFIX${it.name}" == fromKey }
        val toIdx = localIdentityOrder.indexOfFirst { "$IDENTITY_ITEM_KEY_PREFIX${it.name}" == toKey }
        if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
            val anchorIdx = listState.firstVisibleItemIndex
            val anchorOffset = listState.firstVisibleItemScrollOffset
            localIdentityOrder = localIdentityOrder.toMutableList().apply {
                add(toIdx, removeAt(fromIdx))
            }
            if (from.index == anchorIdx || to.index == anchorIdx) {
                listState.requestScrollToItem(anchorIdx, anchorOffset)
            }
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    SettingsSubPageScaffold(
        title = SettingsSubPage.SHORTCUTS_WIDGETS.title,
        onBack = onBack,
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // 1. 桌面组件
            item(key = "widgets_and_shortcuts_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "桌面组件")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsStandardActionRow(
                            icon = AppIcons.Widgets,
                            badgeColor = SettingsBadgePalette.teal(isDark),
                            title = "添加桌面组件",
                            subtitle = null,
                            trailingText = "7 款",
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { showAddWidgetDialog = true }
                        )
                        AppleInsetDivider(
                            startIndent = AppleCorners.SettingsDividerIndent,
                            endIndent = AppleCorners.SettingsRowPadding
                        )
                        SettingsStandardActionRow(
                            icon = AppIcons.TouchApp,
                            badgeColor = SettingsBadgePalette.blue(isDark),
                            title = "长按快捷菜单",
                            subtitle = null,
                            trailingText = "${AppShortcutsManager.normalizeShortcutIds(settings.appShortcutIds).size} 项",
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { showAppShortcutsDialog = true }
                        )
                        AppleInsetDivider(
                            startIndent = AppleCorners.SettingsDividerIndent,
                            endIndent = AppleCorners.SettingsRowPadding
                        )
                        SettingsSwitchRow(
                            icon = AppIcons.EditNote,
                            iconColor = SettingsBadgePalette.orange(isDark),
                            title = "组件显示商品备注",
                            checked = settings.showWidgetProductRemark,
                            showDivider = false,
                            onCheckedChange = onToggleWidgetProductRemark
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            // 2. 首页平台入口
            item(key = "identity_code_header") {
                SettingsSectionHeader(
                    title = "首页平台入口",
                    trailing = if (localIdentityOrder != IdentityCodeType.entries) {
                        {
                            Text(
                                text = "恢复默认",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = blueAccent,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(AppleCorners.PillShape)
                                    .appleBounceClick(pressedScale = 0.94f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onResetIdentityCodeOrder()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        null
                    }
                )
            }

            // 使用原生图标独立成卡，与下方可拖拽平台入口列表形成明确视觉分隔
            item(key = "identity_use_original_icons_row") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsSwitchRow(
                            icon = AppIcons.Palette,
                            iconColor = SettingsBadgePalette.purple(isDark),
                            title = "使用原生图标",
                            checked = settings.useOriginalBrandIcons,
                            showDivider = false,
                            onCheckedChange = onToggleUseOriginalBrandIcons
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            itemsIndexed(
                items = localIdentityOrder,
                key = { _, type -> "$IDENTITY_ITEM_KEY_PREFIX${type.name}" }
            ) { index, type ->
                val itemKey = "$IDENTITY_ITEM_KEY_PREFIX${type.name}"
                ReorderableItem(
                    state = reorderableLazyListState,
                    key = itemKey
                ) { isDragging ->
                    val checked = settings.isIdentityCodeEnabled(type)

                    IdentitySwitchRow(
                        type = type,
                        checked = checked,
                        useOriginalBrandIcons = settings.useOriginalBrandIcons,
                        showDivider = index < localIdentityOrder.lastIndex && !isDragging && !isDraggingAnyIdentity,
                        longPressDragModifier = Modifier.longPressDraggableHandle(
                            onDragStarted = {
                                isDraggingAnyIdentity = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onDragStopped = {
                                isDraggingAnyIdentity = false
                                if (localIdentityOrder != latestPersistedIdentityOrder) {
                                    pendingIdentityOrder = localIdentityOrder
                                    latestOnReorderIdentityCodes(localIdentityOrder)
                                }
                            }
                        ),
                        onCheckedChange = { enabled ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleIdentityCode(type, enabled)
                        },
                        modifier = Modifier.groupedReorderCardRow(
                            isFirst = index == 0,
                            isLast = index == localIdentityOrder.lastIndex,
                            isDragging = isDragging,
                            cornerRadius = AppleCorners.SettingsCard
                        )
                    )
                }
            }

            item(key = "identity_code_footer") {
                SettingsSectionFooter(text = "长按拖动可调整顺序")
            }
        }
    }

    if (showAppShortcutsDialog) {
        AppShortcutsConfigDialog(
            selectedIds = settings.appShortcutIds,
            onConfirm = { selectedIds ->
                showAppShortcutsDialog = false
                onUpdateAppShortcuts(selectedIds)
            },
            onDismiss = { showAppShortcutsDialog = false }
        )
    }

    if (showAddWidgetDialog) {
        AddDesktopWidgetDialog(
            onFeedbackMessage = onFeedbackMessage,
            onDismiss = { showAddWidgetDialog = false }
        )
    }
}
