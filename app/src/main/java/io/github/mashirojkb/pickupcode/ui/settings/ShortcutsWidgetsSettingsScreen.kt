package io.github.mashirojkb.pickupcode.ui.settings

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.settingsRowClick
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.AddDesktopWidgetDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.AppShortcutsConfigDialog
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
import io.github.mashirojkb.pickupcode.util.AppShortcutsManager
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private const val IDENTITY_ITEM_KEY_PREFIX = "identity_"

/**
 * 独立「快捷入口与组件」设置页：
 * 集中管理桌面组件、桌面长按快捷方式、品牌原图标选项，以及 16 项身份码/取件码开关与长按排序。
 * 接入 Calvin-LL/Reorderable（ReorderableLazyListState），支持拖拽悬浮零裁剪与屏幕边缘自动滚动。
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
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val indigoAccent = if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)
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
            localIdentityOrder = localIdentityOrder.toMutableList().apply {
                add(toIdx, removeAt(fromIdx))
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
            // 1. 桌面组件与快捷方式
            item(key = "widgets_and_shortcuts_card") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsSectionHeader(title = "桌面组件与快捷")
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                    ) {
                        SettingsStandardActionRow(
                            icon = AppIcons.Widgets,
                            badgeColor = statusGreen,
                            title = "添加桌面组件",
                            subtitle = null,
                            trailingText = "7 款",
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { showAddWidgetDialog = true }
                        )

                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)

                        SettingsStandardActionRow(
                            icon = AppIcons.AppShortcut,
                            badgeColor = blueAccent,
                            title = "桌面长按快捷方式",
                            subtitle = null,
                            trailingText = "${AppShortcutsManager.normalizeShortcutIds(settings.appShortcutIds).size} 项",
                            trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            onClick = { showAppShortcutsDialog = true }
                        )

                        AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .settingsRowClick {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleWidgetProductRemark(!settings.showWidgetProductRemark)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AppleSettingsIconBadge(
                                    icon = AppIcons.EditNote,
                                    containerColor = statusAmber
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "桌面组件显示商品备注",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            LiquidSwitch(
                                checked = settings.showWidgetProductRemark,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleWidgetProductRemark(enabled)
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }

            // 2. 快捷跳转标题栏
            item(key = "identity_code_header") {
                SettingsSectionHeader(
                    title = "快捷跳转",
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

            // 「使用原生图标」归位于快捷跳转卡片首位，拨动开关即可实时预览下方 16 枚平台图标角标变化
            item(key = "identity_use_original_icons_row") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .groupedReorderCardRow(
                            isFirst = true,
                            isLast = localIdentityOrder.isEmpty(),
                            isDragging = false,
                            cornerRadius = AppleCorners.SettingsCard
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .settingsRowClick {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleUseOriginalBrandIcons(!settings.useOriginalBrandIcons)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = AppIcons.Apps,
                                containerColor = indigoAccent
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "使用原生图标",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        LiquidSwitch(
                            checked = settings.useOriginalBrandIcons,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleUseOriginalBrandIcons(enabled)
                            }
                        )
                    }
                    if (localIdentityOrder.isNotEmpty()) {
                        val headerDividerAlpha by animateFloatAsState(
                            targetValue = if (!isDraggingAnyIdentity) 1f else 0f,
                            animationSpec = tween(
                                durationMillis = if (isDraggingAnyIdentity) 90 else 180,
                                easing = FastOutSlowInEasing
                            ),
                            label = "identity_header_divider_alpha"
                        )
                        Box(modifier = Modifier.graphicsLayer { alpha = headerDividerAlpha }) {
                            AppleInsetDivider(startIndent = 16.dp, endIndent = 16.dp)
                        }
                    }
                }
            }

            // 16 项快捷跳转直接作为 LazyColumn 子项，零裁剪悬浮且支持边缘自动滚动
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
                            isFirst = false,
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
