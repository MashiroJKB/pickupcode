package io.github.mashirojkb.pickupcode.ui.home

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
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.util.lerp
import io.github.mashirojkb.pickupcode.ui.theme.rememberReducedMotionEnabled
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.runtime.snapshotFlow
import kotlin.math.abs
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
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import io.github.mashirojkb.pickupcode.util.RomRestrictedGuide
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * 弹窗退场控制器：在弹窗内部调用 dismiss() 或 dismiss { action() } 时，
 * 先完整播放 115ms 中心微缩淡出动画，再执行回调并卸载弹窗，彻底消除点击关闭时的突兀消失。
 */
class SpringDialogScope internal constructor(
    private val dismissWithAction: (afterDismiss: (() -> Unit)?) -> Unit
) {
    fun dismiss(afterDismiss: (() -> Unit)? = null) {
        dismissWithAction(afterDismiss)
    }
}

internal fun copyPickupCodeToClipboard(context: Context, code: String): Boolean {
    val trimmed = code.trim()
    if (trimmed.isEmpty()) return false
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return false
    clipboard.setPrimaryClip(ClipData.newPlainText("pickup_code", trimmed))
    return true
}

/**
 * 历史包裹关键词过滤（支持取件码、忽略横杠的紧凑码、商品备注、快递房名称大小写不敏感匹配）
 */
internal fun filterPickedUpHistoryItems(
    items: List<PickupItemEntity>,
    query: String,
    stationRules: List<StationRule>
): List<PickupItemEntity> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return items
    val compactQuery = trimmed.replace("-", "").replace(" ", "")
    val rulesByNum = stationRules.associateBy { it.stationNumber }
    return items.filter { item ->
        val compactCode = item.code.replace("-", "").replace(" ", "")
        val stationName = if (item.stationNumber > 0) {
            rulesByNum[item.stationNumber]?.displayName ?: "${item.stationNumber}号快递房"
        } else {
            "待分类快递房"
        }
        item.code.contains(trimmed, ignoreCase = true) ||
            (compactQuery.isNotEmpty() && compactCode.contains(compactQuery, ignoreCase = true)) ||
            item.productName.contains(trimmed, ignoreCase = true) ||
            stationName.contains(trimmed, ignoreCase = true)
    }
}

/**
 * 借鉴 compose-miuix-ui/miuix（MiuixPopupUtils / OverlayDialog）的同窗口弹窗覆盖层宿主：
 * 彻底规避 Android 原生 DialogWindow 独立窗口创建延迟、默认黑幕闪烁及系统 windowAnimations 冲突，
 * 使全应用所有弹窗在主窗口内 120Hz 同步渲染并支持多层嵌套叠放。
 */
@Stable
class DialogOverlayEntry internal constructor(
    val id: Long,
    val zIndex: Float,
    val content: @Composable () -> Unit
)

@Stable
class DialogOverlayHostState {
    private var nextId = 1L
    private var nextZIndex = 1f
    val entries = mutableStateListOf<DialogOverlayEntry>()
    private val entryDepths = mutableStateMapOf<Long, Float>()

    val maxDepthProgress: Float
        get() = entryDepths.values.maxOrNull()?.coerceIn(0f, 1f) ?: 0f

    internal fun register(content: @Composable (entryId: Long) -> Unit): Long {
        val id = nextId++
        val z = nextZIndex++
        entryDepths[id] = 0f
        entries.add(DialogOverlayEntry(id = id, zIndex = z, content = { content(id) }))
        return id
    }

    internal fun updateDepth(id: Long, progress: Float) {
        if (id in entryDepths) {
            entryDepths[id] = progress.coerceIn(0f, 1f)
        }
    }

    internal fun unregister(id: Long) {
        entryDepths.remove(id)
        entries.removeAll { it.id == id }
    }
}

val LocalDialogOverlayHost = staticCompositionLocalOf<DialogOverlayHostState?> { null }

@Composable
fun DialogOverlayHost(
    hostState: DialogOverlayHostState,
    modifier: Modifier = Modifier
) {
    if (hostState.entries.isEmpty()) return
    Box(modifier = modifier.fillMaxSize()) {
        hostState.entries.forEach { entry ->
            key(entry.id) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(entry.zIndex)
                ) {
                    entry.content()
                }
            }
        }
    }
}

/**
 * 严格对齐 compose-miuix-ui/miuix（DialogMotion.Glass + BottomSheetContentLayout）的底部悬浮液态玻璃动效参数：
 * - 进场：0.84 / 0.30s 物理弹簧从底部滑起，遮罩 115ms 线性同步渐显；
 * - 退场：0.97 / 0.33s 柔和弹簧落回屏幕下方，遮罩与景深平滑退净；
 * - 回弹：松手未达关闭阈值时以临界阻尼物理弹簧回弹至原位。
 */
internal val DIALOG_SHEET_ENTER_SPRING = folmeSpringSpec(
    damping = 0.84f,
    response = 0.30f,
    visibilityThreshold = 0.001f
)
internal val DIALOG_SHEET_EXIT_SPRING = folmeSpringSpec(
    damping = 0.97f,
    response = 0.33f,
    visibilityThreshold = 0.001f
)
internal val DIALOG_SHEET_SETTLE_SPRING = folmeSpringSpec(
    damping = 0.92f,
    response = 0.28f,
    visibilityThreshold = 0.5f
)
internal val DIALOG_ENTER_SCALE_SPRING = DIALOG_SHEET_ENTER_SPRING
internal val DIALOG_EXIT_SCALE_SPRING = DIALOG_SHEET_EXIT_SPRING
internal val DIALOG_GLASS_FADE_IN_EASING: Easing = CubicBezierEasing(0.39f, 0.575f, 0.565f, 1f)
internal val DIALOG_GLASS_FADE_OUT_EASING: Easing = Easing { fraction ->
    1f - DIALOG_GLASS_FADE_IN_EASING.transform(1f - fraction)
}

/**
 * 全局统一的底部悬浮液态玻璃卡片弹窗容器（参考 compose-miuix-ui/miuix + Apple HIG Sheets）：
 * 1. 优先挂载于同窗口 LocalDialogOverlayHost（零独立 DialogWindow 黑幕闪屏与系统动画打架）；
 * 2. 底部悬浮四周全圆角卡片，单手更易触达，顶部带按压微弹 iOS 拖条；
 * 3. 完整复刻 miuix NestedScrollConnection：内部列表滚到顶前绝不抢手势，到顶后继续下拉丝滑无缝关闭，
 *    上拉或不可关闭态（dismissEnabled=false）自动施加 0.1x 阻尼橡皮筋回弹；
 * 4. 全部动画值仅在 drawBehind / graphicsLayer 绘制阶段读取，120Hz 零重组且遵循系统减弱动画。
 */
@Composable
fun SpringGlassDialog(
    onDismissRequest: () -> Unit,
    dismissEnabled: Boolean = true,
    content: @Composable SpringDialogScope.() -> Unit
) {
    val overlayHost = LocalDialogOverlayHost.current
    val latestOnDismiss by rememberUpdatedState(onDismissRequest)
    val latestDismissEnabled by rememberUpdatedState(dismissEnabled)
    val latestContent by rememberUpdatedState(content)

    if (overlayHost != null) {
        DisposableEffect(overlayHost) {
            val entryId = overlayHost.register { id ->
                SpringGlassDialogBody(
                    latestOnDismiss = { latestOnDismiss() },
                    latestDismissEnabled = { latestDismissEnabled },
                    interceptBack = true,
                    onDepthProgressChanged = { depth -> overlayHost.updateDepth(id, depth) },
                    content = { latestContent() }
                )
            }
            onDispose {
                overlayHost.unregister(entryId)
            }
        }
    } else {
        Dialog(
            onDismissRequest = { if (latestDismissEnabled) latestOnDismiss() },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
            LaunchedEffect(dialogWindow) {
                dialogWindow?.apply {
                    setDimAmount(0f)
                    setWindowAnimations(0)
                }
            }
            SpringGlassDialogBody(
                latestOnDismiss = { latestOnDismiss() },
                latestDismissEnabled = { latestDismissEnabled },
                interceptBack = false,
                onDepthProgressChanged = {},
                content = { latestContent() }
            )
        }
    }
}

@Composable
private fun SpringGlassDialogBody(
    latestOnDismiss: () -> Unit,
    latestDismissEnabled: () -> Boolean,
    interceptBack: Boolean,
    onDepthProgressChanged: (Float) -> Unit,
    content: @Composable SpringDialogScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val reducedMotion = rememberReducedMotionEnabled()
    val density = LocalDensity.current
    val imeInsets = WindowInsets.ime
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    val enterProgress = remember { Animatable(0f, visibilityThreshold = 0.001f) }
    val panelAlpha = remember { Animatable(0f) }
    val scrimAlpha = remember { Animatable(0f) }
    val dragOffsetY = remember { Animatable(0f) }
    val dragSnapChannel = remember { Channel<Float>(capacity = Channel.CONFLATED) }
    val sheetHeightPx = remember { mutableIntStateOf(0) }
    val settlingJob = remember { mutableStateOf<Job?>(null) }
    var isDismissing by remember { mutableStateOf(false) }

    val fallbackSlideDistancePx = with(density) { 280.dp.toPx() }
    val bottomClearancePx = with(density) { 28.dp.toPx() }
    val dismissDistanceCapPx = with(density) { 140.dp.toPx() }
    val dismissVelocityThresholdPx = with(density) { 800.dp.toPx() }

    fun currentTravelDistancePx(): Float {
        val measured = sheetHeightPx.intValue.toFloat()
        return if (measured > 0f) {
            (measured + bottomClearancePx).coerceAtLeast(fallbackSlideDistancePx * 0.65f)
        } else {
            fallbackSlideDistancePx
        }
    }

    fun computeEffectiveDepth(): Float {
        val travel = currentTravelDistancePx()
        val dragFactor = if (dragOffsetY.value > 0f) {
            (1f - (dragOffsetY.value / travel).coerceIn(0f, 1f))
        } else {
            1f
        }
        return (scrimAlpha.value * dragFactor).coerceIn(0f, 1f)
    }

    LaunchedEffect(dragOffsetY) {
        for (target in dragSnapChannel) {
            if (!isDismissing) {
                dragOffsetY.snapTo(target)
                onDepthProgressChanged(computeEffectiveDepth())
            }
        }
    }

    val triggerDismiss: ((() -> Unit)?) -> Unit = { afterDismiss ->
        val allowNow = latestDismissEnabled() || afterDismiss != null
        if (allowNow && !isDismissing) {
            isDismissing = true
            settlingJob.value?.cancel()
            keyboardController?.hide()
            scope.launch {
                try {
                    coroutineScope {
                        if (reducedMotion) {
                            launch {
                                panelAlpha.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 100, easing = LinearEasing)
                                )
                            }
                            launch {
                                scrimAlpha.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(durationMillis = 100, easing = LinearEasing)
                                ) {
                                    onDepthProgressChanged(computeEffectiveDepth())
                                }
                            }
                        } else {
                            launch {
                                enterProgress.animateTo(
                                    targetValue = 0f,
                                    animationSpec = DIALOG_SHEET_EXIT_SPRING
                                )
                            }
                            launch {
                                panelAlpha.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(
                                        durationMillis = 135,
                                        easing = DIALOG_GLASS_FADE_OUT_EASING
                                    )
                                )
                            }
                            launch {
                                scrimAlpha.animateTo(
                                    targetValue = 0f,
                                    animationSpec = tween(
                                        durationMillis = 150,
                                        easing = DIALOG_GLASS_FADE_OUT_EASING
                                    )
                                ) {
                                    onDepthProgressChanged(computeEffectiveDepth())
                                }
                            }
                        }
                    }
                } finally {
                    onDepthProgressChanged(0f)
                    afterDismiss?.invoke()
                    latestOnDismiss()
                }
            }
        }
    }

    fun applyDragDelta(delta: Float): Float {
        val current = dragOffsetY.value
        val allowDismiss = latestDismissEnabled()
        val candidate = current + delta
        val next = when {
            candidate < 0f -> (current + delta * 0.10f).coerceAtMost(0f)
            !allowDismiss && delta > 0f -> (current + delta * 0.10f).coerceAtLeast(0f)
            else -> candidate.coerceAtLeast(0f)
        }
        dragSnapChannel.trySend(next)
        return next
    }

    fun settleDrag(velocityY: Float) {
        if (isDismissing) return
        settlingJob.value?.cancel()
        val allowDismiss = latestDismissEnabled()
        val currentOffset = dragOffsetY.value
        val travel = currentTravelDistancePx()
        val distanceThreshold = minOf(dismissDistanceCapPx, travel * 0.34f).coerceAtLeast(64f)
        val shouldDismiss = allowDismiss && (
            velocityY > dismissVelocityThresholdPx ||
                (currentOffset > distanceThreshold && velocityY > -dismissVelocityThresholdPx)
            )
        if (shouldDismiss) {
            isDismissing = true
            keyboardController?.hide()
            settlingJob.value = scope.launch {
                try {
                    coroutineScope {
                        launch {
                            dragOffsetY.animateTo(
                                targetValue = travel,
                                animationSpec = DIALOG_SHEET_EXIT_SPRING,
                                initialVelocity = velocityY.coerceAtLeast(0f)
                            ) {
                                onDepthProgressChanged(computeEffectiveDepth())
                            }
                        }
                        launch {
                            panelAlpha.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 130, easing = LinearEasing)
                            )
                        }
                        launch {
                            scrimAlpha.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 140, easing = LinearEasing)
                            ) {
                                onDepthProgressChanged(computeEffectiveDepth())
                            }
                        }
                    }
                } finally {
                    onDepthProgressChanged(0f)
                    latestOnDismiss()
                }
            }
        } else {
            settlingJob.value = scope.launch {
                val effectiveVel = if (!allowDismiss && velocityY > 0f) 0f else velocityY
                dragOffsetY.animateTo(
                    targetValue = 0f,
                    animationSpec = DIALOG_SHEET_SETTLE_SPRING,
                    initialVelocity = effectiveVel
                ) {
                    onDepthProgressChanged(computeEffectiveDepth())
                }
            }
        }
    }

    // 完整复刻 miuix BottomSheetContentLayout 的嵌套滚动连接：
    // 内部列表可正常上下滚动；仅当列表到顶且继续下拉时无缝接管为下拉关闭卡片，绝不冲突。
    val isNestedGestureStarted = remember { mutableStateOf(false) }
    val canDragSheetFromNested = remember { mutableStateOf(false) }
    val nestedScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || isDismissing) return Offset.Zero
                settlingJob.value?.cancel()
                val delta = available.y
                if (delta < 0f && dragOffsetY.value > 0f) {
                    val prev = dragOffsetY.value
                    val next = (prev + delta).coerceAtLeast(0f)
                    dragSnapChannel.trySend(next)
                    return Offset(0f, next - prev)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source != NestedScrollSource.UserInput || isDismissing) return Offset.Zero
                val delta = available.y
                if (!isNestedGestureStarted.value) {
                    isNestedGestureStarted.value = true
                    canDragSheetFromNested.value = delta > 0f && abs(consumed.y) < 0.5f
                }
                if (canDragSheetFromNested.value && delta > 0f) {
                    settlingJob.value?.cancel()
                    applyDragDelta(delta)
                    return available
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                try {
                    if (isDismissing) return Velocity.Zero
                    if (dragOffsetY.value != 0f) {
                        settleDrag(available.y)
                        return available
                    }
                    return Velocity.Zero
                } finally {
                    isNestedGestureStarted.value = false
                    canDragSheetFromNested.value = false
                }
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                try {
                    if (isDismissing) return Velocity.Zero
                    if (dragOffsetY.value != 0f) {
                        settleDrag(available.y)
                        return available
                    }
                    return Velocity.Zero
                } finally {
                    isNestedGestureStarted.value = false
                    canDragSheetFromNested.value = false
                }
            }
        }
    }

    if (interceptBack) {
        BackHandler(enabled = true) {
            triggerDismiss(null)
        }
    }

    val dialogScope = remember { SpringDialogScope(triggerDismiss) }

    LaunchedEffect(Unit) {
        if (reducedMotion) {
            enterProgress.snapTo(1f)
            launch {
                panelAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 110, easing = LinearEasing)
                )
            }
            launch {
                scrimAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 110, easing = LinearEasing)
                ) {
                    onDepthProgressChanged(computeEffectiveDepth())
                }
            }
        } else {
            // 等待首帧完成真实高度测量后再启动弹簧入场，避免大弹窗（如历史包裹）从 280dp 兜底高度突变到真实高度
            if (sheetHeightPx.intValue <= 0) {
                withTimeoutOrNull(80L) {
                    snapshotFlow { sheetHeightPx.intValue }.first { it > 0 }
                }
            }
            launch {
                enterProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = DIALOG_SHEET_ENTER_SPRING
                )
            }
            launch {
                panelAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 120,
                        easing = DIALOG_GLASS_FADE_IN_EASING
                    )
                )
            }
            launch {
                scrimAlpha.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = 140,
                        easing = DIALOG_GLASS_FADE_IN_EASING
                    )
                ) {
                    onDepthProgressChanged(computeEffectiveDepth())
                }
            }
        }
    }

    val scrimColor = if (isDark) {
        Color.Black.copy(alpha = 0.50f)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.26f)
    }
    val handleBaseColor = if (isDark) Color.White else Color(0xFF1C1C1E)

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val currentScrim = computeEffectiveDepth()
                if (currentScrim > 0.001f) {
                    drawRect(color = scrimColor.copy(alpha = scrimColor.alpha * currentScrim))
                }
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { triggerDismiss(null) }
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .onSizeChanged { size ->
                    // 仅在输入法未弹起且未处于拖动中记录自然高度（对齐 miuix BottomSheetContentLayout）
                    if (imeInsets.getBottom(density) == 0 && dragOffsetY.value == 0f && size.height > 0) {
                        sheetHeightPx.intValue = size.height
                    }
                }
                .graphicsLayer {
                    val progress = enterProgress.value
                    val travel = currentTravelDistancePx()
                    val slideY = if (reducedMotion) 0f else (1f - progress) * travel
                    translationY = slideY + dragOffsetY.value
                    val subtleScale = if (reducedMotion) {
                        1f
                    } else {
                        lerp(0.982f, 1f, progress.coerceIn(0f, 1f))
                    }
                    scaleX = subtleScale
                    scaleY = subtleScale
                    val awaitingInitialMeasure = !reducedMotion && sheetHeightPx.intValue <= 0 && progress == 0f
                    alpha = if (awaitingInitialMeasure) 0f else panelAlpha.value.coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin(0.5f, 1f)
                }
                .nestedScroll(nestedScrollConnection)
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        if (!isDismissing) {
                            settlingJob.value?.cancel()
                            applyDragDelta(delta)
                        }
                    },
                    onDragStopped = { velocity ->
                        settleDrag(velocity)
                    }
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .liquidGlassDialog(cornerRadius = AppleCorners.OuterCard)
                .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 20.dp)
        ) {
            FloatingSheetDragHandle(
                baseColor = handleBaseColor,
                onDragDelta = { delta ->
                    if (!isDismissing) {
                        settlingJob.value?.cancel()
                        applyDragDelta(delta)
                    }
                },
                onDragStopped = { velocity ->
                    settleDrag(velocity)
                }
            )
            dialogScope.content()
        }
    }
}

/**
 * 顶部精致 iOS / miuix 弹性小拖条：
 * 平时为 38dp × 4dp 柔和圆角短横条；手指按压或拖动时轻微展宽至 48dp、微增厚并提亮，松手平滑回弹。
 */
@Composable
private fun FloatingSheetDragHandle(
    baseColor: Color,
    onDragDelta: (Float) -> Unit,
    onDragStopped: (Float) -> Unit
) {
    val scope = rememberCoroutineScope()
    val pressProgress = remember { Animatable(0f) }

    fun animatePress(pressed: Boolean) {
        scope.launch {
            pressProgress.animateTo(
                targetValue = if (pressed) 1f else 0f,
                animationSpec = tween(durationMillis = if (pressed) 100 else 150)
            )
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(20.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        animatePress(true)
                        tryAwaitRelease()
                        animatePress(false)
                    }
                )
            }
            .draggable(
                orientation = Orientation.Vertical,
                state = rememberDraggableState { delta -> onDragDelta(delta) },
                onDragStarted = { animatePress(true) },
                onDragStopped = { velocity ->
                    animatePress(false)
                    onDragStopped(velocity)
                }
            )
    ) {
        Box(
            modifier = Modifier
                .width(48.dp)
                .height(6.dp)
                .drawBehind {
                    val p = pressProgress.value.coerceIn(0f, 1f)
                    val wPx = lerp(38.dp.toPx(), 48.dp.toPx(), p)
                    val hPx = lerp(4.dp.toPx(), 4.6.dp.toPx(), p)
                    val left = (size.width - wPx) * 0.5f
                    val top = (size.height - hPx) * 0.5f
                    val alpha = lerp(0.22f, 0.38f, p)
                    drawRoundRect(
                        color = baseColor.copy(alpha = alpha),
                        topLeft = Offset(left, top),
                        size = androidx.compose.ui.geometry.Size(wPx, hPx),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(hPx * 0.5f, hPx * 0.5f)
                    )
                }
        )
    }
    Spacer(modifier = Modifier.height(4.dp))
}

@Composable
internal fun DialogCloseCircleButton(
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val closeBtnBg = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF1C1C1E).copy(alpha = 0.06f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(32.dp)
            .background(closeBtnBg, CircleShape)
            .clip(CircleShape)
            .appleBounceClick(enabled = enabled, pressedScale = 0.90f, role = Role.Button, onClick = onClick)
    ) {
        Icon(
            imageVector = AppIcons.Close,
            contentDescription = "关闭",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
internal fun DialogSquircleIconBadge(
    icon: ImageVector,
    containerColor: Color,
    size: androidx.compose.ui.unit.Dp = 36.dp,
    iconSize: androidx.compose.ui.unit.Dp = 19.dp
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clipAppleIconSquircle()
            .background(containerColor)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * 1. 原始短信全文与归类编辑弹窗（点击取件码条右侧三个竖点按钮触发）
 * 支持一键复制取件码，以及待分类/重新归类时顺手记住驿站关键词。
 */
/**
 * 判断取件码记录是否存在真实原始短信（手动输入取件码及历史旧版手动占位文案均不展示原始短信栏）
 */
internal fun hasOriginalSmsMessage(item: PickupItemEntity): Boolean {
    val raw = io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor
        .stripManualSubLocationTag(item.rawMessage)
        .trim()
    if (raw.isEmpty()) return false
    val isLegacyManualPlaceholder =
        item.source == PickupItemEntity.SOURCE_MANUAL &&
            item.senderOrPackage == "user" &&
            raw.startsWith("【手动录入】")
    return !isLegacyManualPlaceholder
}

/**
 * 归属/选择快递房胶囊芯片：
 * 始终保留前置色点占位（未选中为快递房主题色，选中平滑过渡为高对比前景色），
 * 彻底消除选中切换时圆点消失导致宽度突缩与横向列表动画冲突。
 */
@Composable
internal fun StationSelectorChip(
    label: String,
    accentColor: Color,
    selected: Boolean,
    groupedSurface: Color,
    onClick: () -> Unit
) {
    val selectedForeground = accessibleOnAccentColor(accentColor)
    val chipBg by animateColorAsState(
        targetValue = if (selected) accentColor else groupedSurface,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "station_selector_chip_bg"
    )
    val chipTextColor by animateColorAsState(
        targetValue = if (selected) selectedForeground else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "station_selector_chip_fg"
    )
    val dotColor by animateColorAsState(
        targetValue = if (selected) selectedForeground.copy(alpha = 0.88f) else accentColor,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "station_selector_chip_dot"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(color = chipBg, shape = AppleCorners.PillShape)
            .clip(AppleCorners.PillShape)
            .appleBounceClick(
                pressedScale = 0.94f,
                highlightAlpha = 0.12f,
                onClick = onClick
            )
            .padding(horizontal = 11.dp, vertical = 7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = chipTextColor,
            softWrap = false,
            maxLines = 1
        )
    }
}


/**
 * 首次安装/未授权时的分步权限引导阶段（受限设置解除 → 短信读取 → 通知读取 → 实况通知提醒）
 */
enum class SmsOnboardingStep {
    RESTRICTED_SETTINGS,
    SMS_PERMISSION,
    NOTIFICATION_ACCESS,
    POST_NOTIFICATIONS
}

