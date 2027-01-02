package io.github.mashirojkb.pickupcode.ui.settings.dialogs

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.SettingsBadgePalette
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text

/**
 * 常用快捷填入词管理弹窗（商品备注与待到货清单共用）：
 * - 手动添加、逐项删除、支持一键恢复默认（生鲜/水果/零食/日用品/药品/衣服/书籍/文件）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemarkPresetsManageDialog(
    presets: List<String>,
    onAddPreset: (String) -> Unit,
    onRemovePreset: (String) -> Unit,
    onResetPresets: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val primaryColor = SettingsBadgePalette.blue(isDark)
    val groupedSurface = SettingsBadgePalette.neutralSurface(isDark)
    var inputPreset by remember { mutableStateOf("") }

    val cleanedInput = SettingsDataStore.normalizeRemarkPreset(inputPreset).orEmpty()
    val alreadyExists = cleanedInput.isNotEmpty() && presets.any { it.equals(cleanedInput, ignoreCase = true) }
    val reachedLimit = presets.size >= SettingsDataStore.MAX_REMARK_PRESETS
    val canAdd = cleanedInput.isNotEmpty() && !alreadyExists && !reachedLimit
    val isDefault = presets == SettingsDataStore.DEFAULT_REMARK_PRESETS

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "快捷填入词",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(30.dp)
                        .background(groupedSurface, CircleShape)
                        .clip(CircleShape)
                        .appleBounceClick(pressedScale = 0.90f) { dismiss() }
                ) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = "关闭",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "商品备注与待到货清单共用，最多 ${SettingsDataStore.MAX_REMARK_PRESETS} 项。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = inputPreset,
                    onValueChange = {
                        inputPreset = it.replace("\n", " ").replace("\r", "")
                            .take(SettingsDataStore.MAX_REMARK_PRESET_LENGTH)
                    },
                    placeholder = { Text("输入常用词，如 零食、猫粮", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    shape = AppleCorners.InnerCardShape,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (canAdd) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAddPreset(cleanedInput)
                                inputPreset = ""
                            }
                        }
                    ),
                    modifier = Modifier.weight(1f)
                )

                val addBtnBg by animateColorAsState(
                    targetValue = if (canAdd) primaryColor else groupedSurface,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                    label = "remark_preset_add_bg"
                )
                val addBtnFg by animateColorAsState(
                    targetValue = if (canAdd) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                    label = "remark_preset_add_fg"
                )
                LiquidGlassCapsuleButton(
                    onClick = {
                        if (canAdd) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onAddPreset(cleanedInput)
                            inputPreset = ""
                        }
                    },
                    enabled = canAdd,
                    containerColor = addBtnBg,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    horizontalPadding = 14.dp
                ) {
                    Icon(
                        imageVector = AppIcons.Add,
                        contentDescription = null,
                        tint = addBtnFg,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "添加",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = addBtnFg,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (presets.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(groupedSurface, AppleCorners.InnerCardShape)
                        .padding(vertical = 20.dp, horizontal = 14.dp)
                ) {
                    Text(
                        text = "暂无快捷填入词，可上方添加或恢复默认",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        presets.forEach { preset ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(groupedSurface, AppleCorners.PillShape)
                                    .clip(AppleCorners.PillShape)
                                    .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
                            ) {
                                Text(
                                    text = preset,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    softWrap = false,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .appleBounceClick(pressedScale = 0.86f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onRemovePreset(preset)
                                        }
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Close,
                                        contentDescription = "删除 $preset",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LiquidGlassCapsuleButton(
                    onClick = {
                        if (!isDefault) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onResetPresets()
                        }
                    },
                    enabled = !isDefault,
                    containerColor = groupedSurface,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "恢复默认",
                        style = MaterialTheme.typography.titleSmall,
                        color = if (!isDefault) {
                            primaryColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f)
                        },
                        softWrap = false,
                        maxLines = 1
                    )
                }
                LiquidGlassCapsuleButton(
                    onClick = { dismiss() },
                    containerColor = primaryColor,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "完成",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
