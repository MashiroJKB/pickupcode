package io.github.mashirojkb.pickupcode.ui.home.dialogs

import io.github.mashirojkb.pickupcode.ui.home.DialogCloseCircleButton
import io.github.mashirojkb.pickupcode.ui.home.DialogSquircleIconBadge
import io.github.mashirojkb.pickupcode.ui.home.SmsOnboardingStep
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.home.StationSelectorChip
import io.github.mashirojkb.pickupcode.ui.home.filterPickedUpHistoryItems
import io.github.mashirojkb.pickupcode.ui.home.hasOriginalSmsMessage

import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.zIndex
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import io.github.mashirojkb.pickupcode.ui.components.AppleAnimatedCheckCircle
import io.github.mashirojkb.pickupcode.ui.components.RollingCounterText
import io.github.mashirojkb.pickupcode.ui.components.materialFadeThrough
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.folmeSpringSpec
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenButtonDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeMonospaceStyle
import io.github.mashirojkb.pickupcode.ui.theme.accessibleOnAccentColor
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleIconSquircle
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlassDialog
import io.github.mashirojkb.pickupcode.ui.theme.scrollEdgeFade
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import io.github.mashirojkb.pickupcode.util.HistoryDayCell
import io.github.mashirojkb.pickupcode.util.HistoryMonthKey
import io.github.mashirojkb.pickupcode.util.HistoryMonthStats
import io.github.mashirojkb.pickupcode.util.HistoryStatsCalculator
import io.github.mashirojkb.pickupcode.util.RomRestrictedGuide
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale


/**
 * 历史包裹记录弹窗（首页最底部「历史包裹」入口点击展开，支持搜索取件码/备注、一键清空、恢复待取与单条删除）
 */
@Composable
fun PickedUpHistoryDialog(
    pickedUpItems: List<PickupItemEntity>,
    stationRules: List<StationRule>,
    onDismiss: () -> Unit,
    onRestoreItem: (PickupItemEntity) -> Unit,
    onDeleteItem: (PickupItemEntity) -> Unit,
    onClearAllHistory: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    val sameYearFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    val fullDateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
    val rulesByNum = remember(stationRules) { stationRules.associateBy { it.stationNumber } }
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight
    val primaryColor = MaterialTheme.colorScheme.primary
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val closeBtnBg = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF1C1C1E).copy(alpha = 0.06f)
    var searchQuery by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    var activeTabIndex by remember { mutableIntStateOf(0) } // 0 = 明细, 1 = 统计
    val currentMonthKey = remember { HistoryMonthKey.current() }
    var selectedMonthKey by remember { mutableStateOf(currentMonthKey) }
    var selectedDayOfMonth by remember(selectedMonthKey) { mutableStateOf<Int?>(null) }
    var detailFilterMonthKey by remember { mutableStateOf<HistoryMonthKey?>(null) }
    var activeMonthPickerMode by remember { mutableStateOf<HistoryMonthPickerMode?>(null) }

    val monthCounts by androidx.compose.runtime.produceState(
        initialValue = emptyMap<HistoryMonthKey, Int>(),
        key1 = pickedUpItems,
        key2 = activeMonthPickerMode != null || activeTabIndex == 1
    ) {
        if (activeMonthPickerMode != null || activeTabIndex == 1 || value.isNotEmpty()) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                HistoryStatsCalculator.countByMonth(pickedUpItems)
            }
        }
    }

    val monthStats by androidx.compose.runtime.produceState<io.github.mashirojkb.pickupcode.util.HistoryMonthStats?>(
        initialValue = null,
        key1 = activeTabIndex == 1,
        key2 = pickedUpItems,
        key3 = selectedMonthKey
    ) {
        if (activeTabIndex == 1) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                HistoryStatsCalculator.calculate(
                    pickedUpItems = pickedUpItems,
                    stationRules = stationRules,
                    targetMonth = selectedMonthKey
                )
            }
        }
    }

    val monthScopedDetailItems = remember(pickedUpItems, detailFilterMonthKey) {
        HistoryStatsCalculator.filterByMonth(
            pickedUpItems = pickedUpItems,
            targetMonth = detailFilterMonthKey
        )
    }

    val filteredItems = remember(monthScopedDetailItems, searchQuery, stationRules) {
        filterPickedUpHistoryItems(
            items = monthScopedDetailItems,
            query = searchQuery,
            stationRules = stationRules
        )
    }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.95f)
        ) {
            // 顶部标题栏：Apple Sheet 标题 + 轻量化破坏性「清空」胶囊 + 圆形单色关闭按钮
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "历史包裹",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1,
                        modifier = Modifier.semantics { heading() }
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    AnimatedContent(
                        targetState = activeTabIndex == 0 && (searchQuery.isNotBlank() || detailFilterMonthKey != null),
                        transitionSpec = { materialFadeThrough(durationMillis = 180, initialScale = 0.96f) },
                        label = "history_subtitle_transition"
                    ) { filtering ->
                        if (filtering) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RollingCounterText(
                                    count = filteredItems.size,
                                    prefix = "匹配 ",
                                    suffix = " / 共 ${pickedUpItems.size} 件",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            RollingCounterText(
                                count = pickedUpItems.size,
                                prefix = "共 ",
                                suffix = " 件",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AnimatedVisibility(
                        visible = pickedUpItems.isNotEmpty(),
                        enter = fadeIn(tween(durationMillis = 150)) + scaleIn(
                            initialScale = 0.88f,
                            animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing)
                        ),
                        exit = fadeOut(tween(durationMillis = 100)) + scaleOut(
                            targetScale = 0.88f,
                            animationSpec = tween(durationMillis = 110)
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .height(32.dp)
                                .background(
                                    color = deleteRed.copy(alpha = if (isDark) 0.18f else 0.10f),
                                    shape = AppleCorners.PillShape
                                )
                                .clip(AppleCorners.PillShape)
                                .appleBounceClick(pressedScale = 0.93f, role = Role.Button) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showClearConfirm = true
                                }
                                .padding(horizontal = 11.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.DeleteSweep,
                                contentDescription = "一键清空历史包裹",
                                tint = deleteRed,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "清空",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = deleteRed,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .background(closeBtnBg, CircleShape)
                            .clip(CircleShape)
                            .appleBounceClick(pressedScale = 0.90f, role = Role.Button) {
                                dismiss()
                            }
                    ) {
                        Icon(
                            imageVector = AppIcons.Close,
                            contentDescription = "关闭",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Phase 3.2：顶部分段切换「明细 | 统计」（严格对齐 AddOrPastePickupDialog 等高轻滑切换，绝不跳动）
            LiquidSegmentedControl(
                options = listOf("明细", "统计"),
                selectedIndex = activeTabIndex,
                onSelectIndex = { idx ->
                    activeTabIndex = idx
                    if (idx == 1) {
                        focusManager.clearFocus()
                        keyboardController?.hide()
                    }
                },
                accentColor = primaryColor,
                height = 40.dp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            AnimatedContent(
                targetState = activeTabIndex,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        initialOffsetX = { fullWidth -> if (forward) fullWidth / 8 else -fullWidth / 8 }
                    ) + fadeIn(animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                            targetOffsetX = { fullWidth -> if (forward) -fullWidth / 8 else fullWidth / 8 }
                        ) + fadeOut(animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)))
                },
                label = "history_tab_content_transition",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { currentTab ->
                if (currentTab == 1) {
                    val resolvedStats = monthStats
                    if (resolvedStats == null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            androidx.compose.material3.CircularProgressIndicator(
                                color = primaryColor,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    } else {
                        HistoryMonthlyStatsSection(
                            stats = resolvedStats,
                        currentMonthKey = currentMonthKey,
                        selectedDayOfMonth = selectedDayOfMonth,
                        rulesByNum = rulesByNum,
                        isDark = isDark,
                        groupedSurface = groupedSurface,
                        primaryColor = primaryColor,
                        onPreviousMonth = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedMonthKey = selectedMonthKey.previous()
                        },
                        onNextMonth = {
                            if (selectedMonthKey < currentMonthKey) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedMonthKey = selectedMonthKey.next()
                            }
                        },
                        onOpenMonthPicker = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            activeMonthPickerMode = HistoryMonthPickerMode.STATS
                        },
                        onSelectDay = { dayCell ->
                            if (dayCell.count > 0) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedDayOfMonth = if (selectedDayOfMonth == dayCell.dayOfMonth) {
                                    null
                                } else {
                                    dayCell.dayOfMonth
                                }
                            }
                        }
                    )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
            // 与首页完全一致的 Apple iOS 26 胶囊搜索栏 + 同行月份快速跳转筛选胶囊
            AnimatedVisibility(
                visible = pickedUpItems.isNotEmpty(),
                enter = expandVertically(
                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                ) + fadeIn(tween(durationMillis = 160)),
                exit = shrinkVertically(
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                ) + fadeOut(tween(durationMillis = 110))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .background(groupedSurface, AppleCorners.PillShape)
                            .clip(AppleCorners.PillShape)
                            .padding(start = 14.dp, end = 6.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "搜索取件码、备注或快递房",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it.take(36) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium
                                ),
                                cursorBrush = SolidColor(primaryColor),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        AnimatedVisibility(
                            visible = searchQuery.isNotEmpty(),
                            enter = fadeIn(tween(durationMillis = 120)) + scaleIn(
                                initialScale = 0.85f,
                                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                            ),
                            exit = fadeOut(tween(durationMillis = 80)) + scaleOut(
                                targetScale = 0.85f,
                                animationSpec = tween(durationMillis = 90)
                            )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .appleBounceClick(pressedScale = 0.90f, role = Role.Button) {
                                        searchQuery = ""
                                    }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .background(
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.18f else 0.10f),
                                            CircleShape
                                        )
                                        .clip(CircleShape)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Close,
                                        contentDescription = "清除搜索词",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }

                    val activeFilterMonth = detailFilterMonthKey
                    val monthChipLabel = when {
                        activeFilterMonth == null -> "全部月份"
                        activeFilterMonth.year == currentMonthKey.year -> "${activeFilterMonth.month}月"
                        else -> "${activeFilterMonth.year % 100}年${activeFilterMonth.month}月"
                    }
                    val monthChipBg = if (activeFilterMonth != null) {
                        primaryColor.copy(alpha = if (isDark) 0.22f else 0.12f)
                    } else {
                        groupedSurface
                    }
                    val monthChipFg = if (activeFilterMonth != null) {
                        primaryColor
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .height(42.dp)
                            .background(monthChipBg, AppleCorners.PillShape)
                            .clip(AppleCorners.PillShape)
                            .appleBounceClick(pressedScale = 0.94f, role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                activeMonthPickerMode = HistoryMonthPickerMode.DETAIL
                            }
                            .padding(start = 12.dp, end = 8.dp)
                    ) {
                        Text(
                            text = monthChipLabel,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = monthChipFg,
                            softWrap = false,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = "选择月份",
                            tint = monthChipFg.copy(alpha = 0.85f),
                            modifier = Modifier
                                .size(15.dp)
                                .graphicsLayer { rotationZ = 90f }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val historyDisplayState = when {
                pickedUpItems.isEmpty() -> 0
                filteredItems.isEmpty() -> 1
                else -> 2
            }
            AnimatedContent(
                targetState = historyDisplayState,
                transitionSpec = {
                    materialFadeThrough(durationMillis = 200, initialScale = 0.97f)
                },
                label = "history_body_state_transition",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { stateCode ->
                if (stateCode == 0) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(groupedSurface, AppleCorners.InnerCardShape)
                            .clip(AppleCorners.InnerCardShape)
                    ) {
                        Text(
                            text = "暂无历史包裹记录",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                } else if (stateCode == 1) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(groupedSurface, AppleCorners.InnerCardShape)
                            .clip(AppleCorners.InnerCardShape)
                    ) {
                        Text(
                            text = "未找到匹配的历史包裹",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                } else {
                    // Apple iOS 26 Inset Grouped 无缝列表：单层同心圆角容器 + 左侧纵向快递房色标 + 发丝分割线
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(groupedSurface, AppleCorners.InnerCardShape)
                            .clip(AppleCorners.InnerCardShape)
                            .scrollEdgeFade(
                                topFadeHeight = 10.dp,
                                bottomFadeHeight = 14.dp,
                                topClearRatio = 0.05f
                            )
                    ) {
                        itemsIndexed(
                            items = filteredItems,
                            key = { _, item -> item.id }
                        ) { itemIndex, item ->
                            val rule = rulesByNum[item.stationNumber]
                            val accent = stationAccentColor(item.stationNumber, isDark)
                            val stationName = if (item.stationNumber > 0) {
                                rule?.displayName ?: "${item.stationNumber}号快递房"
                            } else {
                                "待分类快递房"
                            }
                            val timestamp = item.createdAt
                            val timeText = remember(timestamp, currentYear) {
                                val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
                                if (cal.get(Calendar.YEAR) == currentYear) {
                                    sameYearFormat.format(Date(timestamp))
                                } else {
                                    fullDateFormat.format(Date(timestamp))
                                }
                            }
                            val codeFontSize = when {
                                item.code.length >= 14 -> 16.sp
                                item.code.length >= 11 -> 18.sp
                                else -> 20.sp
                            }

                            Column(
                                modifier = Modifier
                                    .animateItem(
                                        fadeInSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                        placementSpec = spring(dampingRatio = 0.88f, stiffness = 420f),
                                        fadeOutSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                                    )
                                    .fillMaxWidth()
                            ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                            ) {
                                // 第一行：与主界面/桌面小组件 1:1 同源的纵向色标 + 主文本色快递房名 + 等宽时间戳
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
                                            modifier = Modifier
                                                .width(3.5.dp)
                                                .height(13.dp)
                                                .background(accent, AppleCorners.PillShape)
                                        )
                                        Spacer(modifier = Modifier.width(7.dp))
                                        Text(
                                            text = stationName,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Text(
                                        text = timeText,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 11.5.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                // 第二行：高对比特粗取件码 + 无框 iOS 胶囊操作按钮
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = item.code,
                                        style = PickupCodeMonospaceStyle.copy(
                                            fontSize = codeFontSize,
                                            lineHeight = 23.sp
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        softWrap = false,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .height(30.dp)
                                                .background(
                                                    primaryColor.copy(alpha = if (isDark) 0.18f else 0.11f),
                                                    AppleCorners.PillShape
                                                )
                                                .clip(AppleCorners.PillShape)
                                                .appleBounceClick(pressedScale = 0.92f, role = Role.Button) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onRestoreItem(item)
                                                }
                                                .padding(horizontal = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Undo,
                                                contentDescription = "恢复待取",
                                                tint = primaryColor,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = "恢复",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                color = primaryColor,
                                                softWrap = false,
                                                maxLines = 1
                                            )
                                        }

                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(30.dp)
                                                .background(
                                                    deleteRed.copy(alpha = if (isDark) 0.16f else 0.10f),
                                                    CircleShape
                                                )
                                                .clip(CircleShape)
                                                .appleBounceClick(pressedScale = 0.90f, role = Role.Button) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onDeleteItem(item)
                                                }
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.DeleteOutline,
                                                contentDescription = "删除记录",
                                                tint = deleteRed,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    }
                                }

                                // 第三行（可选）：商品备注
                                if (item.productName.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = item.productName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = Int.MAX_VALUE,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            if (itemIndex in 0 until filteredItems.lastIndex) {
                                AppleInsetDivider(startIndent = 14.dp, endIndent = 14.dp)
                            }
                        }
                    }
                }
            }
            }
            }
            }
            }
        }
    }

    if (activeMonthPickerMode != null) {
        val pickerMode = activeMonthPickerMode!!
        val initialTarget = if (pickerMode == HistoryMonthPickerMode.STATS) {
            selectedMonthKey
        } else {
            detailFilterMonthKey ?: currentMonthKey
        }
        HistoryMonthPickerDialog(
            currentMonthKey = currentMonthKey,
            selectedMonthKey = if (pickerMode == HistoryMonthPickerMode.STATS) selectedMonthKey else detailFilterMonthKey,
            initialDisplayYear = initialTarget.year,
            monthCounts = monthCounts,
            allowSelectAll = pickerMode == HistoryMonthPickerMode.DETAIL,
            isDark = isDark,
            groupedSurface = groupedSurface,
            primaryColor = primaryColor,
            onSelectMonth = { chosen ->
                if (pickerMode == HistoryMonthPickerMode.STATS) {
                    if (chosen != null) {
                        selectedMonthKey = chosen
                    }
                } else {
                    detailFilterMonthKey = chosen
                }
                activeMonthPickerMode = null
            },
            onDismiss = { activeMonthPickerMode = null }
        )
    }

    if (showClearConfirm) {
        SpringGlassDialog(onDismissRequest = { showClearConfirm = false }) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "清空全部历史包裹？",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "将永久删除全部 ${pickedUpItems.size} 条已取记录，删除后无法恢复。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(18.dp))
                // Apple HIG Buttons › Style：同宽同高胶囊按钮，仅以样式区分取消与破坏性确认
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
                            dismiss {
                                searchQuery = ""
                                onClearAllHistory()
                            }
                        },
                        containerColor = deleteRed,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "确认清空",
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
}

private enum class HistoryMonthPickerMode {
    DETAIL,
    STATS
}

/**
 * 年月快速跳转弹窗（参考 GitHub MonthPickerComposeLibrary 3×4 月份网格布局）：
 * 支持左右快速切年、标注每个历史月份的包裹件数、一键跳回本月或在明细页恢复全部月份。
 */
@Composable
private fun HistoryMonthPickerDialog(
    currentMonthKey: HistoryMonthKey,
    selectedMonthKey: HistoryMonthKey?,
    initialDisplayYear: Int,
    monthCounts: Map<HistoryMonthKey, Int>,
    allowSelectAll: Boolean,
    isDark: Boolean,
    groupedSurface: Color,
    primaryColor: Color,
    onSelectMonth: (HistoryMonthKey?) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val minYear = remember(monthCounts, currentMonthKey) {
        val earliestDataYear = monthCounts.keys.minOfOrNull { it.year }
        minOf(earliestDataYear ?: currentMonthKey.year, currentMonthKey.year - 5)
    }
    var displayYear by remember(initialDisplayYear) {
        mutableIntStateOf(initialDisplayYear.coerceIn(minYear, currentMonthKey.year))
    }
    val canPrevYear = displayYear > minYear
    val canNextYear = displayYear < currentMonthKey.year

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 年份切换顶栏
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "选择月份",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .background(groupedSurface, AppleCorners.PillShape)
                        .clip(AppleCorners.PillShape)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .then(
                                if (canPrevYear) {
                                    Modifier.appleBounceClick(pressedScale = 0.90f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        displayYear--
                                    }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Icon(
                            imageVector = AppIcons.KeyboardArrowLeft,
                            contentDescription = "上一年",
                            tint = if (canPrevYear) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = "${displayYear}年",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .then(
                                if (canNextYear) {
                                    Modifier.appleBounceClick(pressedScale = 0.90f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        displayYear++
                                    }
                                } else {
                                    Modifier
                                }
                            )
                    ) {
                        Icon(
                            imageVector = AppIcons.ChevronRight,
                            contentDescription = "下一年",
                            tint = if (canNextYear) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 3×4 月份网格（有包裹记录的月份直观标注件数）
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                for (row in 0 until 4) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        for (col in 0 until 3) {
                            val monthNum = row * 3 + col + 1
                            val key = HistoryMonthKey(displayYear, monthNum)
                            val isFuture = key > currentMonthKey
                            val isSelected = selectedMonthKey == key
                            val count = monthCounts[key] ?: 0
                            val cellBg = when {
                                isSelected -> primaryColor
                                isFuture -> groupedSurface.copy(alpha = 0.45f)
                                count > 0 -> primaryColor.copy(alpha = if (isDark) 0.16f else 0.09f)
                                else -> groupedSurface
                            }
                            val titleColor = when {
                                isSelected -> Color.White
                                isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            val subColor = when {
                                isSelected -> Color.White.copy(alpha = 0.88f)
                                count > 0 -> primaryColor
                                else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            }
                            val cellShape = RoundedCornerShape(12.dp)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp)
                                    .background(cellBg, cellShape)
                                    .clip(cellShape)
                                    .then(
                                        if (!isFuture) {
                                            Modifier.appleBounceClick(pressedScale = 0.93f, role = Role.Button) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                dismiss {
                                                    onSelectMonth(key)
                                                }
                                            }
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                Text(
                                    text = "${monthNum}月",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (isSelected || count > 0) FontWeight.Bold else FontWeight.Medium,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = titleColor,
                                    softWrap = false,
                                    maxLines = 1
                                )
                                if (count > 0 && !isFuture) {
                                    Text(
                                        text = "${count}件",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = subColor,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 底部快捷跳转行
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (allowSelectAll) {
                    LiquidGlassCapsuleButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            dismiss { onSelectMonth(null) }
                        },
                        containerColor = if (selectedMonthKey == null) primaryColor else groupedSurface,
                        borderColor = Color.Transparent,
                        height = 40.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "全部月份",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (selectedMonthKey == null) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selectedMonthKey == null) Color.White else MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
                LiquidGlassCapsuleButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        dismiss { onSelectMonth(currentMonthKey) }
                    },
                    containerColor = groupedSurface,
                    borderColor = Color.Transparent,
                    height = 40.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "回到本月",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = primaryColor,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun HistoryMonthlyStatsSection(
    stats: HistoryMonthStats,
    currentMonthKey: HistoryMonthKey,
    selectedDayOfMonth: Int?,
    rulesByNum: Map<Int, StationRule>,
    isDark: Boolean,
    groupedSurface: Color,
    primaryColor: Color,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onOpenMonthPicker: () -> Unit,
    onSelectDay: (HistoryDayCell) -> Unit
) {
    val canGoNext = stats.monthKey < currentMonthKey
    val weekHeaders = remember { listOf("一", "二", "三", "四", "五", "六", "日") }
    val timeOnlyFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val selectedDayCell = remember(stats, selectedDayOfMonth) {
        selectedDayOfMonth?.let { day -> stats.days.firstOrNull { it.dayOfMonth == day && it.count > 0 } }
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // 1. 月份切换条 + 双汇总指标
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(groupedSurface, AppleCorners.InnerCardShape)
                .clip(AppleCorners.InnerCardShape)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .appleBounceClick(pressedScale = 0.90f, onClick = onPreviousMonth)
            ) {
                Icon(
                    imageVector = AppIcons.KeyboardArrowLeft,
                    contentDescription = "上个月",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .clip(AppleCorners.PillShape)
                    .appleBounceClick(pressedScale = 0.93f, role = Role.Button, onClick = onOpenMonthPicker)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${stats.monthKey.year}年${stats.monthKey.month}月",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
                Icon(
                    imageVector = AppIcons.ChevronRight,
                    contentDescription = "快速选择月份",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { rotationZ = 90f }
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .then(
                        if (canGoNext) {
                            Modifier.appleBounceClick(pressedScale = 0.90f, onClick = onNextMonth)
                        } else {
                            Modifier
                        }
                    )
            ) {
                Icon(
                    imageVector = AppIcons.ChevronRight,
                    contentDescription = "下个月",
                    tint = if (canGoNext) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                    },
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(groupedSurface, AppleCorners.InnerCardShape)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "本月取件",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${stats.monthTotalCount}",
                    style = PickupCodeMonospaceStyle.copy(fontSize = 24.sp),
                    color = primaryColor,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(groupedSurface, AppleCorners.InnerCardShape)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "累计历史",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${stats.allTimeTotalCount}",
                    style = PickupCodeMonospaceStyle.copy(fontSize = 24.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // 2. 月度日历热力网格
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(groupedSurface, AppleCorners.InnerCardShape)
                .padding(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                weekHeaders.forEach { dayLabel ->
                    Text(
                        text = dayLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            val leadingBlanks = stats.firstDayMondayOffset
            val totalCells = leadingBlanks + stats.days.size
            val rowCount = (totalCells + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                for (rowIdx in 0 until rowCount) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        for (colIdx in 0 until 7) {
                            val cellIndex = rowIdx * 7 + colIdx
                            val dayIdx = cellIndex - leadingBlanks
                            if (dayIdx in stats.days.indices) {
                                val cell = stats.days[dayIdx]
                                val isSelected = selectedDayOfMonth == cell.dayOfMonth && cell.count > 0
                                val cellBg = when (cell.heatLevel) {
                                    0 -> if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.04f)
                                    1 -> primaryColor.copy(alpha = if (isDark) 0.28f else 0.18f)
                                    2 -> primaryColor.copy(alpha = if (isDark) 0.48f else 0.36f)
                                    3 -> primaryColor.copy(alpha = if (isDark) 0.70f else 0.62f)
                                    else -> primaryColor
                                }
                                val cellFg = if (cell.heatLevel >= 3) {
                                    Color.White
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                                val cellShape = RoundedCornerShape(8.dp)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .background(cellBg, cellShape)
                                        .then(
                                            if (isSelected) {
                                                Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurface, cellShape)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .clip(cellShape)
                                        .then(
                                            if (cell.count > 0) {
                                                Modifier.appleBounceClick(pressedScale = 0.90f) {
                                                    onSelectDay(cell)
                                                }
                                            } else {
                                                Modifier
                                            }
                                        )
                                ) {
                                    Text(
                                        text = "${cell.dayOfMonth}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (cell.count > 0) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 12.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = cellFg,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    if (cell.count > 0) {
                                        Text(
                                            text = "${cell.count}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = cellFg.copy(alpha = 0.85f),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // 点击有记录日期展开当日明细（严格对齐项目原有弹簧展开与渐隐规范）
            AnimatedVisibility(
                visible = selectedDayCell != null,
                enter = expandVertically(
                    expandFrom = Alignment.Top,
                    clip = true,
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
                ) + fadeIn(
                    animationSpec = tween(durationMillis = 160, delayMillis = 40, easing = FastOutSlowInEasing)
                ),
                exit = fadeOut(
                    animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing)
                ) + shrinkVertically(
                    shrinkTowards = Alignment.Top,
                    clip = true,
                    animationSpec = spring(dampingRatio = 0.92f, stiffness = 460f)
                )
            ) {
                val cell = selectedDayCell
                if (cell != null) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp)
                    ) {
                        AppleInsetDivider(startIndent = 0.dp, endIndent = 0.dp)
                        Text(
                            text = "${stats.monthKey.month}月${cell.dayOfMonth}日 · 共 ${cell.count} 件",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            softWrap = false
                        )
                        cell.items.forEach { dayItem ->
                            val stAccent = stationAccentColor(dayItem.stationNumber, isDark)
                            val stName = if (dayItem.stationNumber > 0) {
                                rulesByNum[dayItem.stationNumber]?.displayName ?: "${dayItem.stationNumber}号快递房"
                            } else {
                                "待分类快递房"
                            }
                            val ts = HistoryStatsCalculator.effectivePickedUpTimestamp(dayItem)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        color = if (isDark) Color(0xFF3A3A3C) else Color.White,
                                        shape = AppleCorners.SmallElementShape
                                    )
                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(3.dp)
                                            .height(14.dp)
                                            .background(stAccent, AppleCorners.PillShape)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dayItem.code,
                                            style = PickupCodeMonospaceStyle.copy(fontSize = 14.sp),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (dayItem.productName.isNotBlank()) {
                                                "$stName · ${dayItem.productName}"
                                            } else {
                                                stName
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = timeOnlyFormat.format(Date(ts)),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. 快递房分布横向进度条
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(groupedSurface, AppleCorners.InnerCardShape)
                .padding(12.dp)
        ) {
            Text(
                text = "快递房分布",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
            if (stats.stationStats.isEmpty()) {
                Text(
                    text = "本月暂无已取记录",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                stats.stationStats.forEach { stat ->
                    val stAccent = stationAccentColor(stat.stationNumber, isDark)
                    val pct = (stat.ratio * 100f).toInt().coerceIn(0, 100)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                    modifier = Modifier
                                        .width(3.5.dp)
                                        .height(13.dp)
                                        .background(stAccent, AppleCorners.PillShape)
                                )
                                Spacer(modifier = Modifier.width(7.dp))
                                Text(
                                    text = stat.displayName,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${stat.count} 件 ($pct%)",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .background(
                                    color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                                    shape = AppleCorners.PillShape
                                )
                                .clip(AppleCorners.PillShape)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(stat.ratio.coerceIn(0.04f, 1f))
                                    .height(6.dp)
                                    .background(stAccent, AppleCorners.PillShape)
                            )
                        }
                    }
                }
            }
        }
    }
}
