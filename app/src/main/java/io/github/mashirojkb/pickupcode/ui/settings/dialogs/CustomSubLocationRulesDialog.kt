package io.github.mashirojkb.pickupcode.ui.settings.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.CustomSubLocationRule
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.home.DialogCloseCircleButton
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.home.StationSelectorChip
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text

/**
 * Phase 4.2：自定义二级位置规则管理弹窗（支持全局或按快递房添加关键词/分隔符或正则规则，无标题下副标题）
 */
@Composable
fun CustomSubLocationRulesDialog(
    rules: List<CustomSubLocationRule>,
    stationRules: List<StationRule>,
    onAddRule: (pattern: String, stationNumber: Int?, isRegex: Boolean) -> Unit,
    onRemoveRule: (ruleId: String) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)

    var patternInput by remember { mutableStateOf("") }
    var modeIndex by remember { mutableIntStateOf(0) } // 0 = 关键词/分隔符, 1 = 正则
    var selectedStation by remember { mutableStateOf<Int?>(null) } // null = 全局
    val rulesByNum = remember(stationRules) { stationRules.associateBy { it.stationNumber } }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "自定义二级位置规则",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                DialogCloseCircleButton(onClick = { dismiss() })
            }

            Spacer(modifier = Modifier.height(12.dp))

            LiquidSegmentedControl(
                options = listOf("关键词/分隔符", "正则表达式"),
                selectedIndex = modeIndex,
                onSelectIndex = { modeIndex = it },
                accentColor = primaryColor,
                height = 36.dp
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item(key = "scope_all") {
                    StationSelectorChip(
                        label = "全部快递房",
                        accentColor = primaryColor,
                        selected = selectedStation == null,
                        groupedSurface = groupedSurface,
                        onClick = { selectedStation = null }
                    )
                }
                items(items = stationRules, key = { "scope_${it.stationNumber}" }) { st ->
                    StationSelectorChip(
                        label = st.displayName,
                        accentColor = stationAccentColor(st.stationNumber, isDark),
                        selected = selectedStation == st.stationNumber,
                        groupedSurface = groupedSurface,
                        onClick = { selectedStation = st.stationNumber }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = patternInput,
                    onValueChange = { patternInput = it.take(64) },
                    placeholder = {
                        Text(
                            text = if (modeIndex == 0) "如 东门柜 或 兔喜-" else "如 ([A-Z]\\d+柜)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(AppleCorners.InnerCard),
                    modifier = Modifier.weight(1f)
                )
                val canAdd = patternInput.trim().isNotEmpty()
                LiquidGlassCapsuleButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAddRule(patternInput.trim(), selectedStation, modeIndex == 1)
                        patternInput = ""
                    },
                    enabled = canAdd,
                    containerColor = if (canAdd) primaryColor else groupedSurface,
                    borderColor = Color.Transparent,
                    horizontalPadding = 14.dp,
                    height = 48.dp
                ) {
                    Text(
                        text = "添加",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (canAdd) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp, max = 220.dp)
                    .background(groupedSurface, AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
            ) {
                if (rules.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 22.dp)
                    ) {
                        Text(
                            text = "暂无自定义规则",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth()) {
                        items(items = rules, key = { it.id }) { rule ->
                            val scopeName = rule.stationNumber?.let { num ->
                                rulesByNum[num]?.displayName ?: "${num}号快递房"
                            } ?: "全部快递房"
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rule.pattern,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "$scopeName · ${if (rule.isRegex) "正则" else "关键词"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(deleteRed.copy(alpha = if (isDark) 0.16f else 0.10f), CircleShape)
                                        .clip(CircleShape)
                                        .appleBounceClick(pressedScale = 0.88f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onRemoveRule(rule.id)
                                        }
                                ) {
                                    Icon(
                                        imageVector = AppIcons.DeleteOutline,
                                        contentDescription = "删除规则",
                                        tint = deleteRed,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            AppleInsetDivider(startIndent = 14.dp, endIndent = 14.dp)
                        }
                    }
                }
            }
        }
    }
}
