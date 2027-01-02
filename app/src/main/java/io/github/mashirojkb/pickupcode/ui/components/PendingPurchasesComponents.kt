package io.github.mashirojkb.pickupcode.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.data.local.PendingPurchaseItem
import io.github.mashirojkb.pickupcode.ui.home.DialogCloseCircleButton
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.home.dialogs.ProductRemarkPresetStrip
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenTextLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeTextLight
import io.github.mashirojkb.pickupcode.ui.theme.SettingsBadgePalette
import io.github.mashirojkb.pickupcode.ui.theme.appleGroupedSurface
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleIconSquircle
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import kotlinx.coroutines.delay

private const val COLLAPSED_VISIBLE_CHIPS = 8

/**
 * 首页「待到货清单」卡片（方案 B · 紧凑流式胶囊 FlowRow）：
 * - 空态：与「历史包裹」同规格单行紧凑入口卡（无副标题），整行可点击记一笔；
 * - 非空态：顶栏（徽标 + 标题 + 数量 + 超 8 条折叠按钮 +「+ 记一笔」）+ 流式胶囊；
 *   已关联当前待取包裹的胶囊以绿点 + 浅绿高亮呈现，点胶囊编辑，点 × 快速移除并走撤销条。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomePendingPurchasesCard(
    items: List<PendingPurchaseItem>,
    activePendingParcelIds: Set<Long>,
    isDark: Boolean,
    onAddClick: () -> Unit,
    onEditItem: (PendingPurchaseItem) -> Unit,
    onDeleteItem: (PendingPurchaseItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val badgeOrange = SettingsBadgePalette.orange(isDark)
    val accentOrangeText = if (isDark) AppleOrangeDark else AppleOrangeTextLight
    val linkedGreen = if (isDark) AppleGreenDark else AppleGreenTextLight
    val groupedSurface = appleGroupedSurface(isDark)

    if (items.isEmpty()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = modifier
                .fillMaxWidth()
                .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                .appleBounceClick(pressedScale = 0.982f, highlightAlpha = 0.06f, role = Role.Button) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onAddClick()
                }
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clipAppleIconSquircle()
                        .background(badgeOrange)
                ) {
                    Icon(
                        imageVector = AppIcons.ShoppingCart,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "待到货清单",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .background(
                        color = badgeOrange.copy(alpha = if (isDark) 0.18f else 0.11f),
                        shape = AppleCorners.PillShape
                    )
                    .clip(AppleCorners.PillShape)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Add,
                    contentDescription = null,
                    tint = accentOrangeText,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "记一笔",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = accentOrangeText,
                    softWrap = false,
                    maxLines = 1
                )
            }
        }
        return
    }

    var expandedAll by remember { mutableStateOf(false) }
    val canCollapse = items.size > COLLAPSED_VISIBLE_CHIPS
    val visibleItems = if (!canCollapse || expandedAll) {
        items
    } else {
        items.take(COLLAPSED_VISIBLE_CHIPS)
    }
    val expandChevronRotation by animateFloatAsState(
        targetValue = if (expandedAll) 180f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "pending_purchases_expand_chevron"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clipAppleIconSquircle()
                        .background(badgeOrange)
                ) {
                    Icon(
                        imageVector = AppIcons.ShoppingCart,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "待到货清单",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .background(
                            color = badgeOrange.copy(alpha = if (isDark) 0.20f else 0.12f),
                            shape = AppleCorners.PillShape
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    RollingCounterText(
                        count = items.size,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = accentOrangeText
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (canCollapse) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .background(groupedSurface, AppleCorners.PillShape)
                            .clip(AppleCorners.PillShape)
                            .appleBounceClick(pressedScale = 0.93f, role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expandedAll = !expandedAll
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (expandedAll) "收起" else "+${items.size - COLLAPSED_VISIBLE_CHIPS}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            softWrap = false,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = AppIcons.KeyboardArrowDown,
                            contentDescription = if (expandedAll) "收起" else "展开全部",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(15.dp)
                                .graphicsLayer { rotationZ = expandChevronRotation }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .background(
                            color = badgeOrange.copy(alpha = if (isDark) 0.18f else 0.11f),
                            shape = AppleCorners.PillShape
                        )
                        .clip(AppleCorners.PillShape)
                        .appleBounceClick(pressedScale = 0.93f, role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAddClick()
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Add,
                        contentDescription = null,
                        tint = accentOrangeText,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "记一笔",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = accentOrangeText,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            visibleItems.forEach { purchase ->
                val isLinkedToPending = purchase.linkedParcelIds.any { it in activePendingParcelIds }
                val chipBg = if (isLinkedToPending) {
                    linkedGreen.copy(alpha = if (isDark) 0.20f else 0.11f)
                } else {
                    groupedSurface
                }
                val chipBorder = if (isLinkedToPending) {
                    linkedGreen.copy(alpha = if (isDark) 0.42f else 0.28f)
                } else {
                    Color.Transparent
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(chipBg, AppleCorners.PillShape)
                        .then(
                            if (isLinkedToPending) {
                                Modifier.border(0.8.dp, chipBorder, AppleCorners.PillShape)
                            } else {
                                Modifier
                            }
                        )
                        .clip(AppleCorners.PillShape)
                        .appleBounceClick(pressedScale = 0.95f, role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onEditItem(purchase)
                        }
                        .padding(start = 11.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                ) {
                    if (isLinkedToPending) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(linkedGreen, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = purchase.title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = if (isLinkedToPending) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = if (isLinkedToPending) linkedGreen else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 196.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .appleBounceClick(pressedScale = 0.86f, role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onDeleteItem(purchase)
                            }
                    ) {
                        Icon(
                            imageVector = AppIcons.Close,
                            contentDescription = "移除待到货商品",
                            tint = if (isLinkedToPending) {
                                linkedGreen.copy(alpha = 0.72f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            },
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 待到货商品添加 / 编辑弹窗：
 * - 自动拉起输入法，单行输入限 40 字；
 * - 添加态提供「继续记下一件」+「保存」，方便网购后连续快记多件；
 * - 编辑态提供「取消」+「保存」。
 */
@Composable
fun AddOrEditPendingPurchaseDialog(
    editingItem: PendingPurchaseItem? = null,
    remarkPresets: List<String> = emptyList(),
    onDismiss: () -> Unit,
    onAddItem: (title: String, keepOpen: Boolean) -> Unit,
    onUpdateItem: (id: String, newTitle: String) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val groupedSurface = appleGroupedSurface(isDark)
    val isEditing = editingItem != null
    var titleInput by remember(editingItem?.id) { mutableStateOf(editingItem?.title.orEmpty()) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(120)
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    val cleanTitle = PendingPurchaseItem.normalizeTitle(titleInput).orEmpty()
    val canSave = cleanTitle.isNotEmpty()
    val saveBg by animateColorAsState(
        targetValue = if (canSave) primaryColor else groupedSurface,
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "pending_purchase_save_bg"
    )
    val saveFg by animateColorAsState(
        targetValue = if (canSave) {
            Color.White
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
        },
        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
        label = "pending_purchase_save_fg"
    )

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isEditing) "编辑待到货商品" else "记一笔待到货",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                DialogCloseCircleButton(onClick = { dismiss() })
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = titleInput,
                onValueChange = {
                    titleInput = it.replace("\n", " ").replace("\r", "")
                        .take(PendingPurchaseItem.MAX_TITLE_LENGTH)
                },
                placeholder = {
                    Text(
                        text = "如 蓝牙耳机、猫粮、换季外套",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                trailingIcon = {
                    AnimatedVisibility(visible = titleInput.isNotEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(groupedSurface)
                                .appleBounceClick(pressedScale = 0.88f) {
                                    titleInput = ""
                                }
                        ) {
                            Icon(
                                imageVector = AppIcons.Close,
                                contentDescription = "清空",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = AppleCorners.InnerCardShape,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (canSave) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (isEditing && editingItem != null) {
                                dismiss { onUpdateItem(editingItem.id, cleanTitle) }
                            } else {
                                dismiss { onAddItem(cleanTitle, false) }
                            }
                        }
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )

            if (remarkPresets.isNotEmpty()) {
                ProductRemarkPresetStrip(
                    presets = remarkPresets,
                    currentText = titleInput,
                    onSelectPreset = { preset ->
                        titleInput = preset.take(PendingPurchaseItem.MAX_TITLE_LENGTH)
                    },
                    onRemovePreset = {},
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isEditing && editingItem != null) {
                    LiquidGlassCapsuleButton(
                        onClick = { dismiss() },
                        containerColor = groupedSurface,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "取消",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                    LiquidGlassCapsuleButton(
                        onClick = {
                            if (canSave) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dismiss { onUpdateItem(editingItem.id, cleanTitle) }
                            }
                        },
                        enabled = canSave,
                        containerColor = saveBg,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "保存",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = saveFg,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                } else {
                    LiquidGlassCapsuleButton(
                        onClick = {
                            if (canSave) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAddItem(cleanTitle, true)
                                titleInput = ""
                                runCatching { focusRequester.requestFocus() }
                            }
                        },
                        enabled = canSave,
                        containerColor = groupedSurface,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "继续记下一件",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (canSave) {
                                primaryColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            },
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                    LiquidGlassCapsuleButton(
                        onClick = {
                            if (canSave) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dismiss { onAddItem(cleanTitle, false) }
                            }
                        },
                        enabled = canSave,
                        containerColor = saveBg,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "保存",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = saveFg,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
