package io.github.mashirojkb.pickupcode.ui.settings.dialogs

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.data.local.DayBusinessSchedule
import io.github.mashirojkb.pickupcode.data.local.StationBusinessHours
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.home.DialogCloseCircleButton
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import java.time.DayOfWeek

private val DAY_LABELS: List<Pair<DayOfWeek, String>> = listOf(
    DayOfWeek.MONDAY to "周一",
    DayOfWeek.TUESDAY to "周二",
    DayOfWeek.WEDNESDAY to "周三",
    DayOfWeek.THURSDAY to "周四",
    DayOfWeek.FRIDAY to "周五",
    DayOfWeek.SATURDAY to "周六",
    DayOfWeek.SUNDAY to "周日"
)

/**
 * Phase 1：快递房营业时间段配置弹窗
 * - 支持全局默认模式（isPerStation = false）与单快递房独立覆盖模式（isPerStation = true）；
 * - 支持快捷模板：「每天相同」「工作日+周末」「逐日自定义」，按周一～周日细化营业/休息与起止时间；
 * - 严禁标题下添加注释性质副标题。
 */
@Composable
fun BusinessHoursDialog(
    title: String,
    initialHours: StationBusinessHours,
    isPerStation: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (StationBusinessHours?) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val pillBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.055f)

    var useCustomOverride by remember(initialHours) {
        mutableStateOf(!isPerStation || initialHours.enabled)
    }
    var workingHours by remember(initialHours) {
        mutableStateOf(initialHours.copy(enabled = true))
    }
    var templateIndex by remember { mutableIntStateOf(0) } // 0=每天相同 1=工作日+周末 2=逐日自定义

    fun applyQuickTemplate(idx: Int) {
        templateIndex = idx
        when (idx) {
            0 -> {
                val base = workingHours.scheduleFor(DayOfWeek.MONDAY)
                workingHours = StationBusinessHours.everyDay(
                    openMinute = base.openMinute,
                    closeMinute = base.closeMinute,
                    enabled = true
                )
            }
            1 -> {
                val wd = workingHours.scheduleFor(DayOfWeek.MONDAY)
                val we = workingHours.scheduleFor(DayOfWeek.SATURDAY)
                workingHours = StationBusinessHours.weekdayAndWeekend(
                    weekdayOpen = wd.openMinute,
                    weekdayClose = wd.closeMinute,
                    weekendOpen = we.openMinute,
                    weekendClose = we.closeMinute,
                    weekendOpenFlag = we.isOpen,
                    enabled = true
                )
            }
        }
    }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                DialogCloseCircleButton(onClick = { dismiss() })
            }

            if (isPerStation) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(groupedSurface, AppleCorners.InnerCardShape)
                        .clip(AppleCorners.InnerCardShape)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "启用独立营业时间",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    LiquidSwitch(
                        checked = useCustomOverride,
                        onCheckedChange = { useCustomOverride = it }
                    )
                }
            }

            AnimatedVisibility(
                visible = useCustomOverride,
                enter = expandVertically(
                    expandFrom = Alignment.Top,
                    clip = true,
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                ) + fadeIn(tween(160, delayMillis = 40, easing = FastOutSlowInEasing)),
                exit = fadeOut(tween(85, easing = FastOutSlowInEasing)) + shrinkVertically(
                    shrinkTowards = Alignment.Top,
                    clip = true,
                    animationSpec = spring(dampingRatio = 0.92f, stiffness = 460f)
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(12.dp))
                LiquidSegmentedControl(
                    options = listOf("每天相同", "工作日/周末", "逐日自定义"),
                    selectedIndex = templateIndex,
                    onSelectIndex = { idx ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        applyQuickTemplate(idx)
                    },
                    accentColor = blueAccent,
                    height = 36.dp
                )

                Spacer(modifier = Modifier.height(12.dp))

                AnimatedContent(
                    targetState = templateIndex,
                    transitionSpec = {
                        val forward = targetState > initialState
                        ((slideInHorizontally(
                            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                            initialOffsetX = { fullWidth -> if (forward) fullWidth / 8 else -fullWidth / 8 }
                        ) + fadeIn(tween(170, easing = FastOutSlowInEasing))) togetherWith
                            (slideOutHorizontally(
                                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                targetOffsetX = { fullWidth -> if (forward) -fullWidth / 8 else fullWidth / 8 }
                            ) + fadeOut(tween(110, easing = FastOutSlowInEasing)))) using
                            SizeTransform(clip = true) { _, _ ->
                                spring(dampingRatio = 0.88f, stiffness = 420f)
                            }
                    },
                    label = "business_hours_template_transition"
                ) { activeTemplate ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .background(groupedSurface, AppleCorners.InnerCardShape)
                        .clip(AppleCorners.InnerCardShape)
                        .verticalScroll(rememberScrollState())
                ) {
                    when (activeTemplate) {
                        0 -> {
                            val base = workingHours.scheduleFor(DayOfWeek.MONDAY)
                            BusinessDayTimeRow(
                                label = "每天",
                                schedule = base,
                                showToggle = false,
                                blueAccent = blueAccent,
                                pillBg = pillBg,
                                onToggleOpen = {},
                                onPickOpen = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            workingHours = StationBusinessHours.everyDay(h * 60 + m, base.closeMinute, true)
                                        },
                                        base.openMinute / 60,
                                        base.openMinute % 60,
                                        true
                                    ).show()
                                },
                                onPickClose = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            workingHours = StationBusinessHours.everyDay(base.openMinute, h * 60 + m, true)
                                        },
                                        base.closeMinute / 60,
                                        base.closeMinute % 60,
                                        true
                                    ).show()
                                }
                            )
                        }
                        1 -> {
                            val wd = workingHours.scheduleFor(DayOfWeek.MONDAY)
                            val we = workingHours.scheduleFor(DayOfWeek.SATURDAY)
                            BusinessDayTimeRow(
                                label = "周一至周五",
                                schedule = wd,
                                showToggle = false,
                                blueAccent = blueAccent,
                                pillBg = pillBg,
                                onToggleOpen = {},
                                onPickOpen = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            workingHours = StationBusinessHours.weekdayAndWeekend(
                                                h * 60 + m, wd.closeMinute, we.openMinute, we.closeMinute, we.isOpen, true
                                            )
                                        },
                                        wd.openMinute / 60,
                                        wd.openMinute % 60,
                                        true
                                    ).show()
                                },
                                onPickClose = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            workingHours = StationBusinessHours.weekdayAndWeekend(
                                                wd.openMinute, h * 60 + m, we.openMinute, we.closeMinute, we.isOpen, true
                                            )
                                        },
                                        wd.closeMinute / 60,
                                        wd.closeMinute % 60,
                                        true
                                    ).show()
                                }
                            )
                            AppleInsetDivider(startIndent = 14.dp, endIndent = 14.dp)
                            BusinessDayTimeRow(
                                label = "周六至周日",
                                schedule = we,
                                showToggle = true,
                                blueAccent = blueAccent,
                                pillBg = pillBg,
                                onToggleOpen = { open ->
                                    workingHours = StationBusinessHours.weekdayAndWeekend(
                                        wd.openMinute, wd.closeMinute, we.openMinute, we.closeMinute, open, true
                                    )
                                },
                                onPickOpen = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            workingHours = StationBusinessHours.weekdayAndWeekend(
                                                wd.openMinute, wd.closeMinute, h * 60 + m, we.closeMinute, we.isOpen, true
                                            )
                                        },
                                        we.openMinute / 60,
                                        we.openMinute % 60,
                                        true
                                    ).show()
                                },
                                onPickClose = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, m ->
                                            workingHours = StationBusinessHours.weekdayAndWeekend(
                                                wd.openMinute, wd.closeMinute, we.openMinute, h * 60 + m, we.isOpen, true
                                            )
                                        },
                                        we.closeMinute / 60,
                                        we.closeMinute % 60,
                                        true
                                    ).show()
                                }
                            )
                        }
                        else -> {
                            DAY_LABELS.forEachIndexed { idx, (dow, label) ->
                                val sched = workingHours.scheduleFor(dow)
                                BusinessDayTimeRow(
                                    label = label,
                                    schedule = sched,
                                    showToggle = true,
                                    blueAccent = blueAccent,
                                    pillBg = pillBg,
                                    onToggleOpen = { open ->
                                        workingHours = workingHours.withDay(dow, sched.copy(isOpen = open))
                                    },
                                    onPickOpen = {
                                        TimePickerDialog(
                                            context,
                                            { _, h, m ->
                                                workingHours = workingHours.withDay(dow, sched.copy(openMinute = h * 60 + m))
                                            },
                                            sched.openMinute / 60,
                                            sched.openMinute % 60,
                                            true
                                        ).show()
                                    },
                                    onPickClose = {
                                        TimePickerDialog(
                                            context,
                                            { _, h, m ->
                                                workingHours = workingHours.withDay(dow, sched.copy(closeMinute = h * 60 + m))
                                            },
                                            sched.closeMinute / 60,
                                            sched.closeMinute % 60,
                                            true
                                        ).show()
                                    }
                                )
                                if (idx < DAY_LABELS.lastIndex) {
                                    AppleInsetDivider(startIndent = 14.dp, endIndent = 14.dp)
                                }
                            }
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
                        val result = if (isPerStation && !useCustomOverride) null else workingHours.copy(enabled = true)
                        dismiss { onSave(result) }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "保存",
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

@Composable
private fun BusinessDayTimeRow(
    label: String,
    schedule: DayBusinessSchedule,
    showToggle: Boolean,
    blueAccent: Color,
    pillBg: Color,
    onToggleOpen: (Boolean) -> Unit,
    onPickOpen: () -> Unit,
    onPickClose: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showToggle) {
                Box(
                    modifier = Modifier
                        .clip(AppleCorners.PillShape)
                        .background(
                            if (schedule.isOpen) blueAccent.copy(alpha = 0.16f) else pillBg
                        )
                        .appleBounceClick(pressedScale = 0.92f) { onToggleOpen(!schedule.isOpen) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (schedule.isOpen) "营业" else "休息",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (schedule.isOpen) blueAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1
            )
        }

        if (schedule.isOpen) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(AppleCorners.PillShape)
                        .background(pillBg)
                        .appleBounceClick(pressedScale = 0.94f, onClick = onPickOpen)
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = PickupLiveUpdateManager.formatMinuteOfDay(schedule.openMinute),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = blueAccent,
                        softWrap = false,
                        maxLines = 1
                    )
                }
                Text(
                    text = "～",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box(
                    modifier = Modifier
                        .clip(AppleCorners.PillShape)
                        .background(pillBg)
                        .appleBounceClick(pressedScale = 0.94f, onClick = onPickClose)
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = PickupLiveUpdateManager.formatMinuteOfDay(schedule.closeMinute),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = blueAccent,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        } else {
            Text(
                text = "当日不提醒",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                softWrap = false,
                maxLines = 1
            )
        }
    }
}
