package com.example.pickupcode.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.pickupcode.ui.theme.AppleBlueDark
import com.example.pickupcode.ui.theme.AppleBlueLight
import com.example.pickupcode.ui.theme.AppleCorners
import com.example.pickupcode.ui.theme.AppleGreenDark
import com.example.pickupcode.ui.theme.AppleGreenLight
import com.example.pickupcode.ui.theme.AppleOrangeDark
import com.example.pickupcode.ui.theme.AppleOrangeLight
import com.example.pickupcode.ui.theme.AppleRedDark
import com.example.pickupcode.ui.theme.AppleRedLight
import com.example.pickupcode.ui.theme.FloatingLiquidGlassSurface
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

/**
 * 底部液态玻璃悬浮导航栏主标签页
 */
enum class AppTab {
    HOME,
    SETTINGS
}

private enum class BottomDockMode {
    NAV_DOCK,
    BATCH_PICKUP,
    SHARE_HINT,
    HIDDEN
}

private val DOCK_WIDTH = 288.dp
private val DOCK_HEIGHT = 64.dp
private val DOCK_INNER_PADDING = 5.dp
private val TAB_SLOT_WIDTH = 107.dp
private val CENTER_ADD_SIZE = 50.dp
private val CENTER_ADD_GAP = 7.dp

/**
 * 计算导航底栏选中气泡的弹性果冻形变（参考 FlClash NavigationDock 物理曲线）
 */
internal fun computeLensJellyScale(
    fraction: Float,
    pressLift: Float
): Pair<Float, Float> {
    val clamped = fraction.coerceIn(0f, 1f)
    val lift = pressLift.coerceIn(0f, 1f)
    val travelArc = sin(clamped * PI).toFloat().coerceIn(0f, 1f)
    val scaleX = 1f + 0.085f * travelArc + 0.035f * lift
    val scaleY = 1f - 0.045f * travelArc + 0.035f * lift
    return scaleX to scaleY
}

/**
 * 参考 FlClash 的橡皮筋越界阻尼曲线，避免拖出底栏两端时生硬卡死
 */
internal fun rubberBandDragOffset(overshootPx: Float, limitPx: Float): Float {
    if (limitPx <= 0f || overshootPx == 0f) return 0f
    val absOver = abs(overshootPx)
    val pull = 1f - 1f / (absOver * 0.55f / limitPx + 1f)
    return limitPx * pull * if (overshootPx >= 0f) 1f else -1f
}

/**
 * 全局底部液态玻璃悬浮交互中枢：
 * 1. 普通模式下展示三段式实时折射液态玻璃底栏（左「首页」· 中圆形「+」· 右「设置」齿轮），
 *    选中气泡支持弹簧果冻滑动、触控膨胀光晕与水平拖拽切换；
 * 2. 首页勾选待取件时，平滑变形为同高度液态玻璃批量操作胶囊（红删除圆钮 + 绿「确认已取 (N)」）；
 * 3. 标记已取后的 3 秒内，在底栏正上方浮现橙色「撤销已取」胶囊，不打断底部导航；
 * 4. 分享选择模式未勾选时提示「请勾选要分享的取件码」，勾选后操作收归顶栏「分享已选」，底栏平滑退场。
 */
@Composable
fun HomeBottomFloatingBar(
    currentTab: AppTab,
    selectedCount: Int,
    canUndo: Boolean,
    isShareSelectionMode: Boolean,
    shareSelectedCount: Int,
    onSelectTab: (AppTab) -> Unit,
    onReselectTab: (AppTab) -> Unit,
    onQuickAddClick: () -> Unit,
    onConfirmPickedUp: () -> Unit,
    onDeleteSelected: () -> Unit,
    onUndoPickedUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val confirmGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val undoOrange = if (isDark) AppleOrangeDark else AppleOrangeLight
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight

    val dockMode = when {
        currentTab == AppTab.HOME && isShareSelectionMode && shareSelectedCount > 0 -> BottomDockMode.HIDDEN
        currentTab == AppTab.HOME && isShareSelectionMode -> BottomDockMode.SHARE_HINT
        currentTab == AppTab.HOME && selectedCount > 0 -> BottomDockMode.BATCH_PICKUP
        else -> BottomDockMode.NAV_DOCK
    }

    // 退场过渡期保留最后有效模式与勾选计数，避免胶囊闪现 (0) 或切换文案
    val lastState = remember {
        object {
            var mode: BottomDockMode = BottomDockMode.NAV_DOCK
            var selectedCount: Int = 1
        }
    }
    if (dockMode != BottomDockMode.HIDDEN) {
        lastState.mode = dockMode
    }
    if (selectedCount > 0) {
        lastState.selectedCount = selectedCount
    }
    val displayedMode = if (dockMode != BottomDockMode.HIDDEN) dockMode else lastState.mode
    val displayedSelectedCount = if (selectedCount > 0) selectedCount else lastState.selectedCount

    val showUndoPill = canUndo && !isShareSelectionMode && selectedCount == 0

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        // 上层瞬态胶囊：3 秒「撤销已取」（悬浮于底栏上方，底栏保持沉稳不闪烁）
        AnimatedVisibility(
            visible = showUndoPill,
            enter = slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = 440f
                )
            ) + scaleIn(
                initialScale = 0.88f,
                animationSpec = spring(stiffness = 440f)
            ) + fadeIn(animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)),
            exit = slideOutVertically(
                targetOffsetY = { it / 2 },
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
            ) + scaleOut(
                targetScale = 0.88f,
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing))
        ) {
            Box(modifier = Modifier.padding(bottom = 10.dp)) {
                CompactActionPill(
                    icon = Icons.AutoMirrored.Rounded.Undo,
                    text = "撤销已取",
                    accentColor = undoOrange,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onUndoPickedUp()
                    }
                )
            }
        }

        // 主悬浮底栏层
        AnimatedVisibility(
            visible = dockMode != BottomDockMode.HIDDEN,
            enter = scaleIn(
                initialScale = 0.90f,
                animationSpec = spring(
                    dampingRatio = 0.84f,
                    stiffness = 420f
                )
            ) + fadeIn(animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)),
            exit = scaleOut(
                targetScale = 0.90f,
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing))
        ) {
            AnimatedContent(
                targetState = displayedMode,
                transitionSpec = {
                    (fadeIn(
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                    ) + scaleIn(
                        initialScale = 0.94f,
                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 460f)
                    )) togetherWith (fadeOut(
                        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                    ) + scaleOut(
                        targetScale = 0.94f,
                        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                    )) using SizeTransform(clip = false) { _, _ ->
                        spring(dampingRatio = 0.86f, stiffness = 420f)
                    }
                },
                contentAlignment = Alignment.Center,
                label = "bottom_dock_mode_transition"
            ) { mode ->
                when (mode) {
                    BottomDockMode.NAV_DOCK -> {
                        LiquidGlassNavigationDock(
                            currentTab = currentTab,
                            onSelectTab = onSelectTab,
                            onReselectTab = onReselectTab,
                            onQuickAddClick = onQuickAddClick
                        )
                    }

                    BottomDockMode.BATCH_PICKUP -> {
                        LiquidGlassBatchActionDock(
                            selectedCount = displayedSelectedCount,
                            deleteRed = deleteRed,
                            confirmGreen = confirmGreen,
                            onDeleteSelected = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDeleteSelected()
                            },
                            onConfirmPickedUp = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onConfirmPickedUp()
                            }
                        )
                    }

                    BottomDockMode.SHARE_HINT -> {
                        FloatingLiquidGlassSurface(
                            cornerRadius = AppleCorners.Pill,
                            elevation = 14.dp
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(50.dp)
                                    .padding(horizontal = 22.dp)
                            ) {
                                Text(
                                    text = "请勾选要分享的取件码",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    BottomDockMode.HIDDEN -> {
                        Spacer(modifier = Modifier.size(1.dp))
                    }
                }
            }
        }
    }
}

/**
 * 借鉴 FlClash（prism_ui/lib/navigation_dock.dart）光学与动力学设计的三段式液态玻璃悬浮底栏：
 * - 左「首页」（实心圆角屋顶房形图标）
 * - 中「+」（独立高亮圆形液态玻璃按钮）
 * - 右「设置」（实心圆润齿轮图标，选中平滑旋转）
 * - 选中气泡采用弹性弹簧滑轨 + 果冻拉伸 + 触控光晕 + 边缘拖拽橡皮筋阻尼
 */
@Composable
private fun LiquidGlassNavigationDock(
    currentTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
    onReselectTab: (AppTab) -> Unit,
    onQuickAddClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val latestCurrentTab by rememberUpdatedState(currentTab)
    val latestOnSelectTab by rememberUpdatedState(onSelectTab)
    val latestOnReselectTab by rememberUpdatedState(onReselectTab)

    val dockWidthPx = with(density) { DOCK_WIDTH.toPx() }
    val innerPadPx = with(density) { DOCK_INNER_PADDING.toPx() }
    val tabWidthPx = with(density) { TAB_SLOT_WIDTH.toPx() }
    val innerWidthPx = dockWidthPx - innerPadPx * 2f
    val maxLensOffsetPx = (innerWidthPx - tabWidthPx).coerceAtLeast(1f)
    val rubberLimitPx = with(density) { 6.dp.toPx() }
    val dragSlopPx = with(density) { 10.dp.toPx() }

    val lensFraction = remember { Animatable(if (currentTab == AppTab.HOME) 0f else 1f) }
    var isDraggingLens by remember { mutableStateOf(false) }
    var isDockPressed by remember { mutableStateOf(false) }
    var rubberOffsetX by remember { mutableFloatStateOf(0f) }
    var touchGlowPoint by remember { mutableStateOf(Offset.Unspecified) }

    LaunchedEffect(currentTab, isDraggingLens) {
        if (!isDraggingLens) {
            val target = if (currentTab == AppTab.HOME) 0f else 1f
            lensFraction.animateTo(
                targetValue = target,
                animationSpec = spring(
                    dampingRatio = 0.76f,
                    stiffness = 360f
                )
            )
        }
    }

    val dockSwell by animateFloatAsState(
        targetValue = if (isDockPressed) 1.022f else 1f,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = 380f
        ),
        label = "dock_elastic_swell"
    )
    val animatedRubberX by animateFloatAsState(
        targetValue = if (isDraggingLens) rubberOffsetX else 0f,
        animationSpec = spring(
            dampingRatio = 0.70f,
            stiffness = 340f
        ),
        label = "dock_rubber_band_x"
    )
    val pressLift by animateFloatAsState(
        targetValue = if (isDockPressed || isDraggingLens) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = 420f
        ),
        label = "dock_lens_lift"
    )
    val glowStrength by animateFloatAsState(
        targetValue = if (isDockPressed) (if (isDark) 0.12f else 0.08f) else 0f,
        animationSpec = tween(
            durationMillis = if (isDockPressed) 110 else 320,
            easing = FastOutSlowInEasing
        ),
        label = "dock_touch_glow"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val inactiveColor = if (isDark) {
        Color(0xFFE2E8F0).copy(alpha = 0.82f)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.86f)
    }

    val visualTab = if (isDraggingLens) {
        if (lensFraction.value < 0.5f) AppTab.HOME else AppTab.SETTINGS
    } else {
        currentTab
    }
    val homeTint by animateColorAsState(
        targetValue = if (visualTab == AppTab.HOME) primaryColor else inactiveColor,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "dock_home_tint"
    )
    val settingsTint by animateColorAsState(
        targetValue = if (visualTab == AppTab.SETTINGS) primaryColor else inactiveColor,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "dock_settings_tint"
    )
    val gearRotation by animateFloatAsState(
        targetValue = if (visualTab == AppTab.SETTINGS) 45f else 0f,
        animationSpec = spring(
            dampingRatio = 0.74f,
            stiffness = 360f
        ),
        label = "dock_gear_rotation"
    )

    // 选中液态玻璃气泡配色（融合参考图浅灰磨砂胶囊与主题蓝呼吸光感）
    val lensFillBrush = remember(isDark, primaryColor) {
        if (isDark) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.17f),
                    primaryColor.copy(alpha = 0.14f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF0F172A).copy(alpha = 0.065f),
                    primaryColor.copy(alpha = 0.105f)
                )
            )
        }
    }
    val lensRimBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.30f),
                    Color.White.copy(alpha = 0.06f)
                )
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.88f),
                    Color(0xFF94A3B8).copy(alpha = 0.16f)
                )
            )
        }
    }

    FloatingLiquidGlassSurface(
        cornerRadius = AppleCorners.Pill,
        glowCenter = touchGlowPoint,
        glowStrength = glowStrength,
        elevation = 16.dp,
        modifier = Modifier
            .width(DOCK_WIDTH)
            .height(DOCK_HEIGHT)
            .graphicsLayer {
                scaleX = dockSwell
                scaleY = dockSwell
                translationX = animatedRubberX
            }
            .pointerInput(dockWidthPx, maxLensOffsetPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val downX = down.position.x
                    // 中央圆形加号区域由子按钮独立接管，底栏轨道不抢占事件
                    val centerMinX = innerPadPx + tabWidthPx
                    val centerMaxX = dockWidthPx - innerPadPx - tabWidthPx
                    if (downX in centerMinX..centerMaxX) {
                        return@awaitEachGesture
                    }

                    isDockPressed = true
                    touchGlowPoint = down.position
                    val startX = downX
                    var lastPosition = down.position
                    var movedBeyondSlop = false
                    val dockHeightPx = size.height.toFloat()
                    val tapVerticalMarginPx = with(density) { 24.dp.toPx() }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        lastPosition = change.position
                        if (!change.pressed) {
                            break
                        }
                        touchGlowPoint = change.position
                        val deltaX = change.position.x - startX
                        if (!movedBeyondSlop && abs(deltaX) > dragSlopPx) {
                            movedBeyondSlop = true
                            isDraggingLens = true
                        }
                        if (movedBeyondSlop) {
                            change.consume()
                            val localTrackX = change.position.x - innerPadPx - tabWidthPx * 0.5f
                            val rawFraction = localTrackX / maxLensOffsetPx
                            val clamped = rawFraction.coerceIn(0f, 1f)
                            val overshoot = when {
                                rawFraction < 0f -> rawFraction * maxLensOffsetPx
                                rawFraction > 1f -> (rawFraction - 1f) * maxLensOffsetPx
                                else -> 0f
                            }
                            rubberOffsetX = rubberBandDragOffset(overshoot, rubberLimitPx)
                            scope.launch {
                                lensFraction.snapTo(clamped)
                            }
                        }
                    }

                    val releasedInsideTapZone = lastPosition.y in -tapVerticalMarginPx..(dockHeightPx + tapVerticalMarginPx)
                    val targetTab = if (movedBeyondSlop) {
                        if (lensFraction.value < 0.5f) AppTab.HOME else AppTab.SETTINGS
                    } else if (releasedInsideTapZone) {
                        if (downX < dockWidthPx * 0.5f) AppTab.HOME else AppTab.SETTINGS
                    } else {
                        null
                    }

                    isDockPressed = false
                    isDraggingLens = false
                    rubberOffsetX = 0f

                    if (targetTab != null && targetTab != latestCurrentTab) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnSelectTab(targetTab)
                    } else if (targetTab != null && !movedBeyondSlop) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnReselectTab(targetTab)
                    } else {
                        scope.launch {
                            lensFraction.animateTo(
                                targetValue = if (latestCurrentTab == AppTab.HOME) 0f else 1f,
                                animationSpec = spring(dampingRatio = 0.76f, stiffness = 360f)
                            )
                        }
                    }
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(DOCK_INNER_PADDING)
        ) {
            // 1. 滑动液态玻璃选中透镜（位于中央圆形按钮之下，滑动时从加号背后流过）
            val (jellyScaleX, jellyScaleY) = computeLensJellyScale(
                fraction = lensFraction.value,
                pressLift = pressLift
            )
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (lensFraction.value * maxLensOffsetPx).roundToInt(),
                            y = 0
                        )
                    }
                    .width(TAB_SLOT_WIDTH)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = jellyScaleX
                        scaleY = jellyScaleY
                    }
                    .background(brush = lensFillBrush, shape = AppleCorners.PillShape)
                    .border(
                        width = 0.85.dp,
                        brush = lensRimBrush,
                        shape = AppleCorners.PillShape
                    )
                    .clip(AppleCorners.PillShape)
            )

            // 2. 前景三槽位：左首页 · 中圆形加号 · 右设置齿轮
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxSize()
            ) {
                // 左：首页
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .width(TAB_SLOT_WIDTH)
                        .fillMaxHeight()
                ) {
                    HomeHouseIcon(
                        color = homeTint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "首页",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 13.sp
                        ),
                        color = homeTint,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(CENTER_ADD_GAP))

                // 中：圆形加号按钮
                CenterAddCircleButton(
                    isDark = isDark,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onQuickAddClick()
                    }
                )

                Spacer(modifier = Modifier.width(CENTER_ADD_GAP))

                // 右：设置（齿轮）
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .width(TAB_SLOT_WIDTH)
                        .fillMaxHeight()
                ) {
                    SettingsGearIcon(
                        color = settingsTint,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                rotationZ = gearRotation
                            }
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "设置",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 13.sp
                        ),
                        color = settingsTint,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * 底栏正中独立圆形液态玻璃加号按钮
 */
@Composable
private fun CenterAddCircleButton(
    isDark: Boolean,
    onClick: () -> Unit
) {
    val latestOnClick by rememberUpdatedState(onClick)
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = 460f
        ),
        label = "center_add_circle_scale"
    )
    val topColor = if (isDark) AppleBlueDark else AppleBlueLight
    val bottomColor = if (isDark) Color(0xFF0064E0) else Color(0xFF005ED1)
    val buttonBrush = remember(isDark) {
        Brush.verticalGradient(listOf(topColor, bottomColor))
    }
    val rimBrush = remember {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.56f),
                Color.White.copy(alpha = 0.14f)
            )
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(CENTER_ADD_SIZE)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 8.dp,
                shape = CircleShape,
                ambientColor = topColor.copy(alpha = 0.42f),
                spotColor = topColor.copy(alpha = 0.42f)
            )
            .clip(CircleShape)
            .background(brush = buttonBrush)
            .border(
                width = 1.dp,
                brush = rimBrush,
                shape = CircleShape
            )
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        isPressed = true
                        val released = tryAwaitRelease()
                        isPressed = false
                        if (released) {
                            latestOnClick()
                        }
                    }
                )
            }
    ) {
        // 顶部柔和液态高光反光 + 粗圆润白色加号
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, h * 0.18f),
                    radius = w * 0.52f
                ),
                radius = w * 0.5f
            )
            val arm = w * 0.21f
            val strokePx = 2.9.dp.toPx()
            val cx = w * 0.5f
            val cy = h * 0.5f
            drawLine(
                color = Color.White,
                start = Offset(cx - arm, cy),
                end = Offset(cx + arm, cy),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(cx, cy - arm),
                end = Offset(cx, cy + arm),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * 多选勾选态液态玻璃操作底栏（与导航底栏保持同高 64dp 与同一实时折射玻璃材质）
 */
@Composable
private fun LiquidGlassBatchActionDock(
    selectedCount: Int,
    deleteRed: Color,
    confirmGreen: Color,
    onDeleteSelected: () -> Unit,
    onConfirmPickedUp: () -> Unit
) {
    FloatingLiquidGlassSurface(
        cornerRadius = AppleCorners.Pill,
        elevation = 16.dp,
        modifier = Modifier.height(DOCK_HEIGHT)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 8.dp)
        ) {
            // 左侧 48dp 红色圆形删除按钮
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(deleteRed, deleteRed.copy(alpha = 0.88f))
                        )
                    )
                    .border(
                        width = 0.9.dp,
                        color = Color.White.copy(alpha = 0.36f),
                        shape = CircleShape
                    )
                    .clickable(onClick = onDeleteSelected)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "删除选中取件码",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            // 右侧 48dp 绿色「确认已取 (N)」胶囊按钮
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(48.dp)
                    .clip(AppleCorners.PillShape)
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(confirmGreen, confirmGreen.copy(alpha = 0.88f))
                        )
                    )
                    .border(
                        width = 0.9.dp,
                        color = Color.White.copy(alpha = 0.36f),
                        shape = AppleCorners.PillShape
                    )
                    .clickable(onClick = onConfirmPickedUp)
                    .padding(horizontal = 22.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "确认已取",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "确认已取 ($selectedCount)",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    ),
                    color = Color.White,
                    softWrap = false,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 3 秒瞬态「撤销已取」胶囊按钮
 */
@Composable
private fun CompactActionPill(
    icon: ImageVector,
    text: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(44.dp)
            .shadow(
                elevation = 10.dp,
                shape = AppleCorners.PillShape,
                ambientColor = accentColor.copy(alpha = 0.35f),
                spotColor = accentColor.copy(alpha = 0.35f)
            )
            .clip(AppleCorners.PillShape)
            .background(
                brush = Brush.verticalGradient(
                    listOf(accentColor, accentColor.copy(alpha = 0.88f))
                )
            )
            .border(
                width = 0.9.dp,
                color = Color.White.copy(alpha = 0.38f),
                shape = AppleCorners.PillShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = text,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            ),
            color = Color.White,
            softWrap = false,
            maxLines = 1
        )
    }
}

/**
 * 实心圆角屋顶首页图标（带居中竖向胶囊门洞镂空，严格对齐参考图极简几何风格）
 */
@Composable
private fun HomeHouseIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val housePath = Path().apply {
                fillType = PathFillType.EvenOdd
                // 柔和圆角屋顶五边形轮廓
                moveTo(w * 0.44f, h * 0.12f)
                quadraticTo(w * 0.50f, h * 0.07f, w * 0.56f, h * 0.12f)
                lineTo(w * 0.87f, h * 0.36f)
                quadraticTo(w * 0.91f, h * 0.39f, w * 0.91f, h * 0.45f)
                lineTo(w * 0.91f, h * 0.80f)
                quadraticTo(w * 0.91f, h * 0.91f, w * 0.80f, h * 0.91f)
                lineTo(w * 0.20f, h * 0.91f)
                quadraticTo(w * 0.09f, h * 0.91f, w * 0.09f, h * 0.80f)
                lineTo(w * 0.09f, h * 0.45f)
                quadraticTo(w * 0.09f, h * 0.39f, w * 0.13f, h * 0.36f)
                close()

                // 居中竖向圆角胶囊门洞镂空
                val doorHalfW = w * 0.068f
                addRoundRect(
                    RoundRect(
                        left = w * 0.50f - doorHalfW,
                        top = h * 0.47f,
                        right = w * 0.50f + doorHalfW,
                        bottom = h * 0.77f,
                        cornerRadius = CornerRadius(doorHalfW, doorHalfW)
                    )
                )
            }
            onDrawBehind {
                drawPath(path = housePath, color = color)
            }
        }
    )
}

/**
 * 实心圆润八齿齿轮设置图标（带居中圆形轴孔镂空，与首页屋形图标保持一致的实心量感）
 */
@Composable
private fun SettingsGearIcon(
    color: Color,
    modifier: Modifier = Modifier
) {
    Spacer(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.5f
            val s = minOf(w, h)
            val rMid = s * 0.405f
            val rAmp = s * 0.062f
            val rHole = s * 0.165f
            val steps = 96

            val gearPath = Path().apply {
                fillType = PathFillType.EvenOdd
                for (i in 0 until steps) {
                    val theta = (2.0 * PI * i) / steps
                    val r = rMid + rAmp * tanh(2.55 * cos(8.0 * theta)).toFloat()
                    val x = cx + r * cos(theta).toFloat()
                    val y = cy + r * sin(theta).toFloat()
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                close()
                addOval(
                    Rect(
                        left = cx - rHole,
                        top = cy - rHole,
                        right = cx + rHole,
                        bottom = cy + rHole
                    )
                )
            }
            onDrawBehind {
                drawPath(path = gearPath, color = color)
            }
        }
    )
}
