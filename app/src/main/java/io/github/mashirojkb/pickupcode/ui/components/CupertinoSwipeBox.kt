package io.github.mashirojkb.pickupcode.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.ui.theme.rememberReducedMotionEnabled
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * 覆盖式左滑已取默认参数（参考 GitHub TeamBitChord/BitChord QueueSwipeRow 与
 * Cocolalilal/LastChat PhysicsSwipeToDelete 的单一状态所有者架构，
 * 搭配 Google android/compose-samples SwipeDismissItem 原位垂直收拢/展开范式）。
 */
@Immutable
object CupertinoSwipeBoxDefaults {
    val ItemWidth: Dp = 76.dp
    const val DismissThreshold: Float = 0.55f
    const val RevealSnapRatio: Float = 0.45f
    val FlickRevealVelocityThreshold: Dp = 360.dp
    val CurtainShadowWidth: Dp = 8.dp
    const val MaxForegroundDimAlpha: Float = 0.06f
    const val RestoreRevealHeightThreshold: Float = 0.72f
    const val RestoreInitialScaleY: Float = 0.96f
}

/**
 * 复刻 GitHub MorpheApp/morphe-manager (Animations.kt) 的 ListRowResizing 协同器：
 * 当卡片内某一行正在执行高度折叠或撤销展开时，通知外层 LazyColumn 临时暂停下方列表项的独立 placementSpec 弹簧，
 * 让下方「历史包裹」等卡片 1:1 紧贴底边同步随动，彻底消除间距先挤扁再弹开的拉风箱撕裂感。
 */
@Stable
class ListRowResizingState {
    private var activeCount by mutableIntStateOf(0)

    val isActive: Boolean
        get() = activeCount > 0

    internal fun acquire() {
        activeCount++
    }

    internal fun release() {
        activeCount = (activeCount - 1).coerceAtLeast(0)
    }
}

val LocalListRowResizing = staticCompositionLocalOf<ListRowResizingState?> { null }

@Composable
fun rememberListRowResizingState(): ListRowResizingState = remember { ListRowResizingState() }

@Composable
fun TrackListRowResizing(active: Boolean) {
    val state = LocalListRowResizing.current ?: return
    if (active) {
        DisposableEffect(state) {
            state.acquire()
            onDispose { state.release() }
        }
    }
}

internal enum class OverlaySwipeTarget {
    Collapsed,
    Expanded,
    Dismissed
}

/**
 * 纯函数手势落位判定（便于单元测试）：
 * - 只有真实滑过 [dismissThreshold] 行宽才直触核销，杜绝快速轻甩误触；
 * - 未达直触线但超过停驻半程或带明显向左轻甩速度时停驻露出「已取」按钮；
 * - 其余回弹闭合。
 */
internal fun resolveOverlaySwipeTarget(
    revealPx: Float,
    rowWidthPx: Float,
    actionWidthPx: Float,
    velocityX: Float,
    flickVelocityPx: Float,
    dismissThreshold: Float = CupertinoSwipeBoxDefaults.DismissThreshold,
    cancelled: Boolean = false
): OverlaySwipeTarget {
    if (cancelled || rowWidthPx <= 0f || actionWidthPx <= 0f) {
        return OverlaySwipeTarget.Collapsed
    }
    if (revealPx >= rowWidthPx * dismissThreshold) {
        return OverlaySwipeTarget.Dismissed
    }
    val reachedRevealHalf = revealPx >= actionWidthPx * CupertinoSwipeBoxDefaults.RevealSnapRatio
    val isLeftFlick = velocityX <= -flickVelocityPx && revealPx >= actionWidthPx * 0.18f
    if (reachedRevealHalf || isLeftFlick) {
        return OverlaySwipeTarget.Expanded
    }
    return OverlaySwipeTarget.Collapsed
}

/**
 * 覆盖幕布左侧柔和阴影透明度：
 * - 刚滑出时快速建立层次，临近铺满 100% 整行（90% -> 100%）时自然消隐，铺满后零残边。
 */
internal fun computeCurtainShadowAlpha(revealPx: Float, rowWidthPx: Float): Float {
    if (rowWidthPx <= 0f || revealPx <= 1f) return 0f
    val fraction = (revealPx / rowWidthPx).coerceIn(0f, 1f)
    val enterFade = (revealPx / 24f).coerceIn(0f, 1f)
    val fullExitFade = if (fraction >= 0.90f) {
        ((1f - fraction) / 0.10f).coerceIn(0f, 1f)
    } else {
        1f
    }
    return 0.12f * enterFade * fullExitFade
}

private object CollapseAllToken

/**
 * 跨快递房全局单行互斥控制器：
 * 任意一条开始左滑展开时自动平滑收起其他已展开条目；外部也可调用 [collapse] 一键收起。
 */
@Stable
class SharedSwipeBoxController {
    internal val activeOwner: MutableSharedFlow<Any> = MutableSharedFlow(extraBufferCapacity = 8)

    internal fun notifyOpened(ownerKey: Any) {
        activeOwner.tryEmit(ownerKey)
    }

    fun collapse() {
        activeOwner.tryEmit(CollapseAllToken)
    }
}

@Composable
fun rememberSharedSwipeBoxController(): SharedSwipeBoxController = remember { SharedSwipeBoxController() }

/**
 * 覆盖式左滑「已取」行容器（Overlay Curtain 模式）：
 * - 前景取件码行稳在原地（零水平位移），仅随覆盖进度施加最多 6% 极轻柔暗；
 * - 绿色「✓ / 已取」幕布从卡片右边缘贴边滑入覆盖前景，左缘带柔和微阴影并在铺满整行时消隐；
 * - 顺手双档：轻滑停驻 `76dp`，深滑超过行宽 `55%` 清脆震动、松手直接满行铺绿核销；
 * - 两阶段退场：绿幕先 100% 铺满整行宽度，到位即刻无缝垂直合拢（末项柔滑淡出衔接空态）；
 * - 撤销/历史恢复：绿幕初始宽度为 `0`，前景从头到尾在原地，纯原位垂直展开淡入（零水平跳变）。
 */
@Composable
fun CupertinoDismissibleSwipeRow(
    itemKey: Any,
    sharedController: SharedSwipeBoxController,
    scrollableState: ScrollableState?,
    isLastItemInStation: Boolean,
    swipeEnabled: Boolean = true,
    isExternalExiting: Boolean = false,
    isAllItemsExitingInStation: Boolean = false,
    actionLabel: String,
    actionColor: Color,
    actionIcon: @Composable () -> Unit,
    actionLabelContent: @Composable () -> Unit,
    onDismissed: () -> Unit,
    onRequestWholeCardExit: (() -> Unit)? = null,
    consumeRestoredEntrance: () -> Boolean = { false },
    allowRowRestoreHeightAnim: Boolean = true,
    modifier: Modifier = Modifier,
    itemWidth: Dp = CupertinoSwipeBoxDefaults.ItemWidth,
    dismissThreshold: Float = CupertinoSwipeBoxDefaults.DismissThreshold,
    content: @Composable RowScope.() -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val reducedMotion = rememberReducedMotionEnabled()

    val latestOnDismissed by rememberUpdatedState(onDismissed)
    val latestOnRequestWholeCardExit by rememberUpdatedState(onRequestWholeCardExit)
    val latestIsLast by rememberUpdatedState(isLastItemInStation)

    val actionWidthPx = with(density) { itemWidth.toPx() }
    val flickVelocityPx = with(density) { CupertinoSwipeBoxDefaults.FlickRevealVelocityThreshold.toPx() }

    // 纯内存状态（绝不用 rememberSaveable），撤销或从历史包裹恢复后重新挂载必为干净初始态
    var rowWidthPx by remember(itemKey) { mutableIntStateOf(0) }
    var isCommitted by remember(itemKey) { mutableStateOf(false) }
    var isArmed by remember(itemKey) { mutableStateOf(false) }
    var isSweepFullLocked by remember(itemKey) { mutableStateOf(false) }
    var isDragging by remember(itemKey) { mutableStateOf(false) }
    var dragRevealPx by remember(itemKey) { mutableFloatStateOf(0f) }
    var activeJob by remember(itemKey) { mutableStateOf<Job?>(null) }

    val revealPx = remember(itemKey) { Animatable(0f) }

    // 编排式撤销/历史恢复入场（MorpheApp + Apple HIG 范式）：
    // 1. 仅当所在卡片原本已在屏幕上、向内插回单条/部分包裹（allowRowRestoreHeightAnim == true）时才播放行高展开；
    //    若整张卡片是刚从空态全新恢复挂载，则内部包裹直接满高满不透明随整卡登场，彻底消除前两帧全白板空壳；
    // 2. 撑开至 >= 72% 后以柔和淡入 + 纯纵向 0.96 -> 1.0 居中轻盈舒展完整浮现（严格零水平位移、零半截裁切）。
    val consumedRestoreFlag = remember(itemKey) { consumeRestoredEntrance() }
    val playRestoreEntrance = consumedRestoreFlag && allowRowRestoreHeightAnim
    val animateHeightRestore = playRestoreEntrance && !isLastItemInStation && !reducedMotion
    var isRestoringLayout by remember(itemKey) { mutableStateOf(animateHeightRestore) }
    var isExternalExitCollapsing by remember(itemKey) { mutableStateOf(false) }
    val collapseProgress = remember(itemKey) {
        Animatable(if (animateHeightRestore) 0f else 1f)
    }
    val rowAlpha = remember(itemKey) {
        Animatable(if (playRestoreEntrance && !reducedMotion) 0f else 1f)
    }
    val restoreScaleY = remember(itemKey) {
        Animatable(if (playRestoreEntrance && !reducedMotion) CupertinoSwipeBoxDefaults.RestoreInitialScaleY else 1f)
    }

    // 勾选确认「批量已取」触发外部退场动画：
    // 若该快递房内全部包裹同时退场（isAllItemsExitingInStation），整卡退场交由外层 StationGroupCard 统一驱动，
    // 本行仅复位绿幕、不再单独淡白留下空壳；若仅部分包裹勾选，本行柔和淡出并垂直收拢。
    LaunchedEffect(itemKey, isExternalExiting, isAllItemsExitingInStation, reducedMotion) {
        if (isExternalExiting && !isCommitted) {
            activeJob?.cancel()
            isDragging = false
            isArmed = false
            revealPx.snapTo(0f)
            if (isAllItemsExitingInStation) {
                return@LaunchedEffect
            }
            if (reducedMotion) {
                rowAlpha.animateTo(0f, tween(durationMillis = 90, easing = FastOutSlowInEasing))
                isExternalExitCollapsing = true
                collapseProgress.animateTo(0f, tween(durationMillis = 90, easing = FastOutSlowInEasing))
            } else {
                isExternalExitCollapsing = true
                launch {
                    rowAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 135, easing = FastOutSlowInEasing)
                    )
                }
                launch {
                    restoreScaleY.animateTo(
                        targetValue = 0.95f,
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
                    )
                }
                collapseProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 215, easing = FastOutSlowInEasing)
                )
            }
        } else if (!isExternalExiting && !isCommitted) {
            // 若用户在 200ms 延迟落库窗口内秒点「撤销」，原行并未离开组合：
            // 必须立即平滑恢复高度、透明度与纵向缩放并解除布局动画锁，避免该行保持透明或折叠不可点击。
            val needsCancelRecovery = isExternalExitCollapsing ||
                rowAlpha.value < 0.999f ||
                collapseProgress.value < 0.999f ||
                restoreScaleY.value < 0.999f
            if (needsCancelRecovery) {
                try {
                    if (reducedMotion) {
                        collapseProgress.snapTo(1f)
                        rowAlpha.snapTo(1f)
                        restoreScaleY.snapTo(1f)
                    } else {
                        val heightJob = launch {
                            collapseProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = 0.96f, stiffness = 460f)
                            )
                        }
                        val alphaJob = launch {
                            rowAlpha.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 160, easing = LinearOutSlowInEasing)
                            )
                        }
                        val scaleJob = launch {
                            restoreScaleY.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f)
                            )
                        }
                        heightJob.join()
                        alphaJob.join()
                        scaleJob.join()
                    }
                } finally {
                    isExternalExitCollapsing = false
                }
            }
        }
    }

    // 退场折叠（左滑或勾选已取）或撤销展开行高期间，锁定下方列表项 1:1 紧贴底边随动
    val isResizingRowHeight = isRestoringLayout ||
        isExternalExitCollapsing ||
        (isCommitted && !latestIsLast && isSweepFullLocked)
    TrackListRowResizing(active = isResizingRowHeight)

    LaunchedEffect(itemKey, playRestoreEntrance, animateHeightRestore, reducedMotion) {
        if (playRestoreEntrance) {
            if (reducedMotion) {
                collapseProgress.snapTo(1f)
                rowAlpha.snapTo(1f)
                restoreScaleY.snapTo(1f)
                isRestoringLayout = false
            } else {
                val heightJob = if (animateHeightRestore) {
                    launch {
                        // 临界近阻尼 0.96f 展开避免裁切边界过冲
                        collapseProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.96f, stiffness = 460f)
                        )
                        isRestoringLayout = false
                    }
                } else {
                    isRestoringLayout = false
                    null
                }

                // 按物理行高进度编排：必须等行高实际撑开至 >= 72%（足以完整容纳主码、副标题与圆圈）再浮现内容，
                // 彻底免疫不同帧率/慢动作倍率下被外卡底缘横腰裁切副标题的问题
                if (animateHeightRestore) {
                    snapshotFlow { collapseProgress.value }.first {
                        it >= CupertinoSwipeBoxDefaults.RestoreRevealHeightThreshold
                    }
                }

                launch {
                    rowAlpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 190, easing = LinearOutSlowInEasing)
                    )
                }
                launch {
                    restoreScaleY.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 460f)
                    )
                }
                heightJob?.join()
            }
        }
    }

    fun animateCurtainTo(targetPx: Float, fromPx: Float? = null) {
        if (isCommitted) return
        activeJob?.cancel()
        activeJob = coroutineScope.launch {
            if (fromPx != null) {
                revealPx.snapTo(fromPx)
            }
            if (reducedMotion) {
                revealPx.snapTo(targetPx)
            } else {
                revealPx.animateTo(
                    targetValue = targetPx,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 480f)
                )
            }
        }
    }

    fun commitDismiss(fromPx: Float? = null) {
        if (isCommitted) return
        isCommitted = true
        isArmed = true
        isDragging = false
        activeJob?.cancel()
        activeJob = coroutineScope.launch {
            val fullWidth = rowWidthPx.toFloat().coerceAtLeast(actionWidthPx)
            if (fromPx != null) {
                revealPx.snapTo(fromPx.coerceIn(0f, fullWidth))
            }
            if (reducedMotion) {
                revealPx.snapTo(fullWidth)
                isSweepFullLocked = true
                rowAlpha.animateTo(0f, tween(durationMillis = 100, easing = FastOutSlowInEasing))
                if (!latestIsLast) {
                    collapseProgress.animateTo(0f, tween(durationMillis = 100, easing = FastOutSlowInEasing))
                }
                latestOnDismissed()
                return@launch
            }

            // 阶段 1：参照 BitChord/QueueSwipeRow 成熟写法，用 FastOutSlowIn tween 干脆横扫至 100% 整行宽度（零弹簧末段拖尾）
            if (revealPx.value < fullWidth - 1f) {
                revealPx.animateTo(
                    targetValue = fullWidth,
                    animationSpec = tween(
                        durationMillis = 190,
                        easing = FastOutSlowInEasing
                    )
                )
            }
            revealPx.snapTo(fullWidth)
            isSweepFullLocked = true

            // 阶段 2：100% 满绿铺满后的无缝收尾：
            // - 非末项：本行垂直合拢至 0px 后写库；
            // - 末项且外层接管整卡退场：立即交棒 StationGroupCard 统一微缩淡出（+ 多卡折叠），绝不让标题栏留白壳！
            if (!latestIsLast) {
                collapseProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.94f, stiffness = 460f)
                )
                latestOnDismissed()
            } else {
                val wholeCardHandler = latestOnRequestWholeCardExit
                if (wholeCardHandler != null) {
                    wholeCardHandler()
                } else {
                    rowAlpha.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                    )
                    latestOnDismissed()
                }
            }
        }
    }

    // 跨行全局互斥：其他条目展开或外部调用 collapse() 时平滑收起本行
    LaunchedEffect(itemKey, sharedController) {
        sharedController.activeOwner
            .filter { it != itemKey }
            .collectLatest {
                if (!isCommitted && revealPx.value > 0.5f) {
                    isArmed = false
                    animateCurtainTo(0f)
                }
            }
    }

    // 列表滚动时自动收起已展开的绿幕
    if (scrollableState != null) {
        LaunchedEffect(scrollableState, itemKey) {
            snapshotFlow { scrollableState.isScrollInProgress }
                .filter { it }
                .collectLatest {
                    if (!isCommitted && revealPx.value > 0.5f) {
                        isArmed = false
                        animateCurtainTo(0f)
                    }
                }
        }
    }

    // 跨过 55% 直触线瞬间触觉与图标弹性脉冲
    val armedIconPulse = remember(itemKey) { Animatable(1f) }
    LaunchedEffect(isArmed, reducedMotion) {
        if (reducedMotion) {
            armedIconPulse.snapTo(1f)
            return@LaunchedEffect
        }
        if (isArmed) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            armedIconPulse.animateTo(1.16f, tween(durationMillis = 70, easing = FastOutSlowInEasing))
            armedIconPulse.animateTo(1f, spring(dampingRatio = 0.54f, stiffness = 560f))
        } else if (armedIconPulse.value != 1f) {
            armedIconPulse.animateTo(1f, spring(dampingRatio = 0.80f, stiffness = 480f))
        }
    }

    val iconHorizBias by animateFloatAsState(
        targetValue = if (isArmed || isCommitted) -1f else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f),
        label = "overlay_curtain_icon_bias"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onSizeChanged { rowWidthPx = it.width }
            .semantics {
                if (swipeEnabled) {
                    customActions = listOf(
                        CustomAccessibilityAction(label = "标记为$actionLabel") {
                            commitDismiss()
                            true
                        }
                    )
                }
            }
            .graphicsLayer {
                if (collapseProgress.value < 0.999f) {
                    clip = true
                }
            }
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val progress = collapseProgress.value.coerceIn(0f, 1f)
                val animatedHeight = (placeable.height * progress).roundToInt().coerceAtLeast(0)
                // 撤销展开期间内容垂直居中于逐渐扩大的槽位，退场折叠则贴顶随底边收拢
                val placeY = if (!isCommitted && !isExternalExiting && progress < 0.999f) {
                    ((animatedHeight - placeable.height) / 2f).roundToInt().coerceAtMost(0)
                } else {
                    0
                }
                layout(placeable.width, animatedHeight) {
                    placeable.placeRelative(0, placeY)
                }
            }
            .graphicsLayer {
                val progress = collapseProgress.value.coerceIn(0f, 1f)
                val baseAlpha = rowAlpha.value.coerceIn(0f, 1f)
                val collapseTailFade = if (isCommitted && !latestIsLast && progress < 0.10f) {
                    (progress / 0.10f).coerceIn(0f, 1f)
                } else {
                    1f
                }
                alpha = baseAlpha * collapseTailFade
                val rsy = restoreScaleY.value
                if (latestIsLast && isCommitted) {
                    transformOrigin = TransformOrigin.Center
                    scaleY = 0.94f + 0.06f * baseAlpha
                } else if (rsy < 0.999f) {
                    // 严格锁定 scaleX = 1f，杜绝水平向内缩进，仅做纯纵向轻盈舒展
                    transformOrigin = TransformOrigin.Center
                    scaleY = rsy
                }
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clipToBounds()
                .then(
                    if (swipeEnabled) {
                        Modifier.pointerInput(itemKey, actionWidthPx, dismissThreshold) {
                            var velocityTracker: VelocityTracker? = null
                            var draggingActive = false
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    if (isCommitted || isExternalExiting) return@detectHorizontalDragGestures
                                    draggingActive = true
                                    velocityTracker = VelocityTracker()
                                    activeJob?.cancel()
                                    activeJob = null
                                    dragRevealPx = revealPx.value
                                    isDragging = true
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    if (!draggingActive || isCommitted || isExternalExiting) return@detectHorizontalDragGestures
                                    val maxW = rowWidthPx.toFloat().coerceAtLeast(actionWidthPx)
                                    // 闭合态下向右滑时不拦截，避免干扰系统侧滑返回手势
                                    if (dragRevealPx <= 0.5f && dragAmount > 0f) {
                                        return@detectHorizontalDragGestures
                                    }
                                    change.consume()
                                    velocityTracker?.addPosition(change.uptimeMillis, change.position)
                                    val prev = dragRevealPx
                                    val next = (prev - dragAmount).coerceIn(0f, maxW)
                                    if (next > 2f && prev <= 2f) {
                                        sharedController.notifyOpened(itemKey)
                                    }
                                    // 同步更新零协程延迟，120Hz 1:1 跟手
                                    dragRevealPx = next
                                    val nowArmed = maxW > 0f && next >= maxW * dismissThreshold
                                    if (nowArmed != isArmed) {
                                        isArmed = nowArmed
                                    }
                                },
                                onDragEnd = {
                                    if (!draggingActive || isCommitted || isExternalExiting) return@detectHorizontalDragGestures
                                    draggingActive = false
                                    val finalReveal = dragRevealPx
                                    isDragging = false
                                    val vx = velocityTracker?.calculateVelocity()?.x ?: 0f
                                    velocityTracker = null
                                    val maxW = rowWidthPx.toFloat().coerceAtLeast(actionWidthPx)
                                    when (
                                        resolveOverlaySwipeTarget(
                                            revealPx = finalReveal,
                                            rowWidthPx = maxW,
                                            actionWidthPx = actionWidthPx,
                                            velocityX = vx,
                                            flickVelocityPx = flickVelocityPx,
                                            dismissThreshold = dismissThreshold,
                                            cancelled = false
                                        )
                                    ) {
                                        OverlaySwipeTarget.Dismissed -> commitDismiss(fromPx = finalReveal)
                                        OverlaySwipeTarget.Expanded -> {
                                            isArmed = false
                                            sharedController.notifyOpened(itemKey)
                                            animateCurtainTo(targetPx = actionWidthPx, fromPx = finalReveal)
                                        }
                                        OverlaySwipeTarget.Collapsed -> {
                                            isArmed = false
                                            animateCurtainTo(targetPx = 0f, fromPx = finalReveal)
                                        }
                                    }
                                },
                                onDragCancel = {
                                    if (!draggingActive || isCommitted || isExternalExiting) return@detectHorizontalDragGestures
                                    draggingActive = false
                                    val finalReveal = dragRevealPx
                                    isDragging = false
                                    velocityTracker = null
                                    isArmed = false
                                    animateCurtainTo(targetPx = 0f, fromPx = finalReveal)
                                }
                            )
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
                // Layer 0：前景取件码行（永远稳在原地，零水平位移、零白洞）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    content = content
                )

                val currentReveal = when {
                    isSweepFullLocked && rowWidthPx > 0 -> rowWidthPx.toFloat()
                    isDragging -> dragRevealPx
                    else -> revealPx.value
                }

                // Layer 1：前景极轻柔暗遮罩（最多 6% 暗化）+ 停驻态点击前景收起绿幕
                if (currentReveal > 0.5f) {
                    val dimFraction = if (rowWidthPx > 0) {
                        (currentReveal / rowWidthPx.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Color.Black.copy(alpha = CupertinoSwipeBoxDefaults.MaxForegroundDimAlpha * dimFraction)
                            )
                            .then(
                                if (!isCommitted) {
                                    Modifier.clickable(
                                        onClickLabel = "收起操作栏",
                                        indication = null,
                                        interactionSource = remember { MutableInteractionSource() }
                                    ) {
                                        isArmed = false
                                        animateCurtainTo(0f)
                                    }
                                } else {
                                    Modifier
                                }
                            )
                    )
                }

                // Layer 2：右侧覆盖式绿色幕布（独立对齐，阴影紧贴左外缘绝不挤占满宽 1px）
                if (currentReveal > 0.5f) {
                    val revealIntPx = currentReveal.roundToInt().coerceAtLeast(1)
                    val curtainWidthDp = with(density) { revealIntPx.toDp() }
                    val shadowAlpha = computeCurtainShadowAlpha(currentReveal, rowWidthPx.toFloat())

                    // 独立悬浮微阴影条（高度 matchParentSize，紧贴绿幕左外缘，绝不挤占满宽 1px）
                    if (shadowAlpha > 0.002f) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                        ) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .offset { IntOffset(x = -revealIntPx, y = 0) }
                                    .width(CupertinoSwipeBoxDefaults.CurtainShadowWidth)
                                    .fillMaxHeight()
                                    .background(
                                        Brush.horizontalGradient(
                                            colors = listOf(
                                                Color.Transparent,
                                                Color.Black.copy(alpha = shadowAlpha)
                                            )
                                        )
                                    )
                            )
                        }
                    }

                    // 绿色覆盖幕布本体（右缘严丝合缝贴齐外卡，铺满时 100% 占满行宽）
                    Box(
                        modifier = Modifier.matchParentSize()
                    ) {
                        val contentAlpha = (currentReveal / (actionWidthPx * 0.45f)).coerceIn(0f, 1f)
                        val innerMinWidth = if (curtainWidthDp < itemWidth) itemWidth else curtainWidthDp
                        CompositionLocalProvider(LocalContentColor provides Color.White) {
                            ProvideTextStyle(MaterialTheme.typography.labelMedium) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .width(curtainWidthDp)
                                        .fillMaxHeight()
                                        .clipToBounds()
                                        .background(actionColor)
                                        .clickable(
                                            enabled = !isCommitted,
                                            role = Role.Button,
                                            onClickLabel = actionLabel
                                        ) {
                                            commitDismiss()
                                        },
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .requiredWidth(innerMinWidth)
                                            .fillMaxHeight()
                                            .padding(horizontal = 14.dp),
                                        contentAlignment = BiasAlignment(
                                            horizontalBias = iconHorizBias,
                                            verticalBias = 0f
                                        )
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.graphicsLayer {
                                                val s = armedIconPulse.value
                                                scaleX = s
                                                scaleY = s
                                                alpha = contentAlpha
                                            }
                                        ) {
                                            actionIcon()
                                            Spacer(modifier = Modifier.height(3.dp))
                                        actionLabelContent()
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
