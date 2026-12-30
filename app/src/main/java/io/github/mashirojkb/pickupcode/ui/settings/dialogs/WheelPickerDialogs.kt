package io.github.mashirojkb.pickupcode.ui.settings.dialogs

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sd.lib.compose.wheelpicker.VerticalWheelPicker
import com.sd.lib.compose.wheelpicker.rememberWheelPickerState
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeButtonDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeButtonLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeTextLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text

/**
 * 滞留阈值滑动滚轮弹窗（基于开源库 io.github.zj565061763.android:compose-wheelpicker，支持 1~7 天丝滑吸附）
 */
@Composable
fun OverdueThresholdWheelDialog(
    initialDays: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val accent = if (isDark) AppleRedDark else AppleRedLight
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val focusBg = accent.copy(alpha = if (isDark) 0.22f else 0.12f)
    val dayValues = remember { (1..7).toList() }
    val initIdx = remember(initialDays) {
        dayValues.indexOf(initialDays.coerceIn(1, 7)).coerceAtLeast(0)
    }
    val wheelState = rememberWheelPickerState(initialIndex = initIdx)
    var lastHapticIdx by remember { mutableIntStateOf(initIdx) }

    LaunchedEffect(wheelState.currentIndex) {
        val idx = wheelState.currentIndex
        if (idx >= 0 && idx != lastHapticIdx) {
            lastHapticIdx = idx
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val currentDays = dayValues.getOrElse(wheelState.currentIndex.coerceAtLeast(0)) { initialDays.coerceIn(1, 7) }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "滞留阈值",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(14.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(groupedSurface, AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
                    .padding(vertical = 8.dp)
            ) {
                VerticalWheelPicker(
                    count = { dayValues.size },
                    state = wheelState,
                    itemHeight = 42.dp,
                    unfocusedCount = 2,
                    focus = {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp)
                                .background(focusBg, AppleCorners.InnerCardShape)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { index ->
                    val day = dayValues[index]
                    val isFocused = wheelState.currentIndex == index
                    Text(
                        text = "${day}天",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (isFocused) 19.sp else 16.sp,
                            fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (isFocused) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = false,
                        maxLines = 1
                    )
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
                        dismiss { onConfirm(currentDays) }
                    },
                    containerColor = accent,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "确定",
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

/**
 * 打烊前提前提醒双列滑动滚轮弹窗（左列「0~4 小时」，右列「0~55 分钟」5 分钟步进，自动防 0 小时 0 分钟）
 */
@Composable
fun ClosingLeadTimeWheelDialog(
    initialLeadMinutes: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val accentText = if (isDark) AppleOrangeDark else AppleOrangeTextLight
    val accentButton = if (isDark) AppleOrangeButtonDark else AppleOrangeButtonLight
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val focusBg = accentText.copy(alpha = if (isDark) 0.22f else 0.12f)

    val clampedInit = initialLeadMinutes.coerceIn(5, 240)
    val hourValues = remember { (0..4).toList() }
    val minuteValues = remember { (0..55 step 5).toList() }

    val initHourIdx = remember(clampedInit) {
        hourValues.indexOf((clampedInit / 60).coerceIn(0, 4)).coerceAtLeast(0)
    }
    val initMinuteIdx = remember(clampedInit) {
        val roundedMin = ((clampedInit % 60) / 5) * 5
        minuteValues.indexOf(roundedMin.coerceIn(0, 55)).coerceAtLeast(0)
    }

    val hourState = rememberWheelPickerState(initialIndex = initHourIdx)
    val minuteState = rememberWheelPickerState(initialIndex = initMinuteIdx)
    var lastHourHaptic by remember { mutableIntStateOf(initHourIdx) }
    var lastMinHaptic by remember { mutableIntStateOf(initMinuteIdx) }

    LaunchedEffect(hourState.currentIndex) {
        val idx = hourState.currentIndex
        if (idx >= 0 && idx != lastHourHaptic) {
            lastHourHaptic = idx
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
    LaunchedEffect(minuteState.currentIndex) {
        val idx = minuteState.currentIndex
        if (idx >= 0 && idx != lastMinHaptic) {
            lastMinHaptic = idx
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    // 防止选到 0 小时 0 分钟或超过 4 小时（4 小时时自动归零分钟）
    LaunchedEffect(hourState.snappedIndex, minuteState.snappedIndex) {
        val hIdx = hourState.snappedIndex
        val mIdx = minuteState.snappedIndex
        if (hIdx == 0 && mIdx == 0) {
            minuteState.animateScrollToIndex(1) // 自动弹至 5 分钟
        } else if (hIdx == hourValues.lastIndex && mIdx > 0) {
            minuteState.animateScrollToIndex(0) // 4 小时上限，分钟归零
        }
    }

    val selectedHours = hourValues.getOrElse(hourState.currentIndex.coerceAtLeast(0)) { clampedInit / 60 }
    val selectedMinutes = minuteValues.getOrElse(minuteState.currentIndex.coerceAtLeast(0)) { clampedInit % 60 }
    val effectiveTotalMinutes = (selectedHours * 60 + selectedMinutes).coerceIn(5, 240)

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "提前提醒",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(groupedSurface, AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                // 贯穿两列的统一 iOS 选中高亮条
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .padding(horizontal = 6.dp)
                        .background(focusBg, AppleCorners.InnerCardShape)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    VerticalWheelPicker(
                        count = { hourValues.size },
                        state = hourState,
                        itemHeight = 42.dp,
                        unfocusedCount = 2,
                        focus = {},
                        modifier = Modifier.weight(1f)
                    ) { index ->
                        val h = hourValues[index]
                        val isFocused = hourState.currentIndex == index
                        Text(
                            text = "${h}小时",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = if (isFocused) 19.sp else 16.sp,
                                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (isFocused) accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                            softWrap = false,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    VerticalWheelPicker(
                        count = { minuteValues.size },
                        state = minuteState,
                        itemHeight = 42.dp,
                        unfocusedCount = 2,
                        focus = {},
                        modifier = Modifier.weight(1f)
                    ) { index ->
                        val m = minuteValues[index]
                        val isFocused = minuteState.currentIndex == index
                        Text(
                            text = "${m}分钟",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = if (isFocused) 19.sp else 16.sp,
                                fontWeight = if (isFocused) FontWeight.Bold else FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            ),
                            color = if (isFocused) accentText else MaterialTheme.colorScheme.onSurfaceVariant,
                            softWrap = false,
                            maxLines = 1
                        )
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
                        dismiss { onConfirm(effectiveTotalMinutes) }
                    },
                    containerColor = accentButton,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "确定",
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
