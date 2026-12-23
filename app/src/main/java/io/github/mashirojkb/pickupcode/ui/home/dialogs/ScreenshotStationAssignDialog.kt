package io.github.mashirojkb.pickupcode.ui.home.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.ParsedPickupResult
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.home.DialogSquircleIconBadge
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeMonospaceStyle
import io.github.mashirojkb.pickupcode.ui.theme.scrollEdgeFade
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text

/**
 * 局部截图无驿站名时的目标快递房确认弹窗：
 * - 支持顶部「全部归入」一键统一指定，也支持逐条独立切换目标快递房；
 * - 极简呈现：标题下不添加任何注释性质副标题。
 */
@Composable
fun ScreenshotStationAssignDialog(
    parsedItems: List<ParsedPickupResult>,
    stationRules: List<StationRule>,
    onConfirm: (List<ParsedPickupResult>) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val defaultFallbackStation = stationRules.firstOrNull()?.stationNumber ?: 0

    // 每条待确认记录对应的目标快递房（原已识别到快递房的保留原值，未识别到的默认预选首个快递房）
    val assignments = remember(parsedItems, defaultFallbackStation) {
        mutableStateMapOf<Int, Int>().apply {
            parsedItems.forEachIndexed { idx, item ->
                put(idx, if (item.stationNumber > 0) item.stationNumber else defaultFallbackStation)
            }
        }
    }

    val stationOptions = remember(stationRules) {
        buildList {
            stationRules.forEach { rule -> add(rule.stationNumber to rule.displayName) }
            add(0 to "待分类快递房")
        }
    }

    val unifiedStationNum: Int? = remember(assignments.toMap(), parsedItems.size) {
        val values = parsedItems.indices.mapNotNull { assignments[it] }.distinct()
        if (values.size == 1) values.first() else null
    }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DialogSquircleIconBadge(
                    icon = AppIcons.Storefront,
                    containerColor = blueAccent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "指定快递房",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            if (parsedItems.size > 1) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "全部归入",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = false,
                        maxLines = 1
                    )
                    stationOptions.forEach { (stationNum, label) ->
                        val selected = unifiedStationNum == stationNum
                        val accent = if (stationNum > 0) stationAccentColor(stationNum, isDark) else blueAccent
                        Box(
                            modifier = Modifier
                                .clip(AppleCorners.PillShape)
                                .background(
                                    if (selected) accent.copy(alpha = if (isDark) 0.28f else 0.14f)
                                    else groupedSurface
                                )
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) accent.copy(alpha = 0.55f) else Color.Transparent,
                                    shape = AppleCorners.PillShape
                                )
                                .appleBounceClick(pressedScale = 0.94f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    parsedItems.indices.forEach { idx ->
                                        assignments[idx] = stationNum
                                    }
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .scrollEdgeFade(topFadeHeight = 8.dp, bottomFadeHeight = 14.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 2.dp)
            ) {
                parsedItems.forEachIndexed { idx, item ->
                    val chosenStation = assignments[idx] ?: defaultFallbackStation
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AppleCorners.InnerCardShape)
                            .background(groupedSurface)
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = item.code,
                                style = PickupCodeMonospaceStyle.copy(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            val remarkLabel = item.productName.ifBlank { item.courierName }
                            if (remarkLabel.isNotBlank()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = remarkLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            stationOptions.forEach { (stationNum, label) ->
                                val selected = chosenStation == stationNum
                                val accent = if (stationNum > 0) stationAccentColor(stationNum, isDark) else blueAccent
                                Box(
                                    modifier = Modifier
                                        .clip(AppleCorners.PillShape)
                                        .background(
                                            if (selected) accent.copy(alpha = if (isDark) 0.28f else 0.14f)
                                            else MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.55f else 0.9f)
                                        )
                                        .border(
                                            width = if (selected) 1.dp else 0.dp,
                                            color = if (selected) accent.copy(alpha = 0.55f) else Color.Transparent,
                                            shape = AppleCorners.PillShape
                                        )
                                        .appleBounceClick(pressedScale = 0.94f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            assignments[idx] = stationNum
                                        }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        softWrap = false,
                                        maxLines = 1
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
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val resolved = parsedItems.mapIndexed { idx, item ->
                            val target = (assignments[idx] ?: defaultFallbackStation).coerceIn(0, 100)
                            item.copy(stationNumber = target)
                        }
                        dismiss { onConfirm(resolved) }
                    },
                    containerColor = blueAccent,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "确认添加",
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
