package io.github.mashirojkb.pickupcode.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenButtonDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenTextLight
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.ui.theme.rememberReducedMotionEnabled
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

/**
 * 承载单条或批量「标为已取」的撤销上下文（统一按件数展示，不显示具体取件码）。
 */
data class PickupUndoToastEntry(
    val id: Long,
    val count: Int,
    val itemIds: List<Long>,
    val durationMs: Long = DEFAULT_UNDO_DURATION_MS
) {
    val message: String
        get() = "已标为已取 $count 件"

    companion object {
        const val DEFAULT_UNDO_DURATION_MS = 3500L
    }
}

private val undoToastIdSeed = AtomicLong(1L)

/**
 * 同窗口 Sonner 风格撤销浮窗队列控制器（复刻 emilkowalski/sonner 叠层堆叠与物理退场模型，
 * 零独立 PopupWindow 触摸拦截问题，点击「撤销」100% 精准响应）。
 */
@Stable
class PickupUndoToasterState {
    internal val entries = mutableStateListOf<PickupUndoToastEntry>()

    fun showPickupUndo(
        itemIds: List<Long>,
        durationMs: Long = PickupUndoToastEntry.DEFAULT_UNDO_DURATION_MS
    ) {
        if (itemIds.isEmpty()) return
        val entry = PickupUndoToastEntry(
            id = undoToastIdSeed.getAndIncrement(),
            count = itemIds.size,
            itemIds = itemIds,
            durationMs = durationMs
        )
        entries.add(entry)
        // 最多保留 3 层 Sonner 叠层
        while (entries.size > MAX_STACKED_TOASTS) {
            entries.removeAt(0)
        }
    }

    fun dismiss(id: Long) {
        entries.removeAll { it.id == id }
    }

    fun dismissAll() {
        if (entries.isNotEmpty()) {
            entries.clear()
        }
    }

    companion object {
        const val MAX_STACKED_TOASTS = 3
    }
}

@Composable
fun rememberPickupUndoToasterState(): PickupUndoToasterState = remember { PickupUndoToasterState() }

/**
 * 首页同窗口 120Hz Sonner 液态玻璃撤销浮窗宿主：
 * - 物理弹簧上浮缩放进场 + 多条连续核销自动 Sonner 叠层堆叠；
 * - 支持向下或左右滑动顺手关闭；
 * - 3.5 秒平滑倒计时圆环，到期自动微缩下沉退场；
 * - 点击「撤销」即刻触发触觉、批量恢复包裹并退场，零独立窗口触摸穿透风险。
 */
@Composable
fun PickupUndoToasterHost(
    toaster: PickupUndoToasterState,
    visible: Boolean,
    onUndoItems: (List<Long>) -> Unit,
    modifier: Modifier = Modifier
) {
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LaunchedEffect(visible) {
        if (!visible) {
            toaster.dismissAll()
        }
    }

    if (!visible || toaster.entries.isEmpty()) return

    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxSize()
            .padding(start = 18.dp, end = 18.dp, bottom = navBarBottom + 92.dp)
    ) {
        val snapshot = toaster.entries.toList()
        val lastIndex = snapshot.lastIndex
        snapshot.forEachIndexed { index, entry ->
            val stackDepthFromFront = (lastIndex - index).coerceAtLeast(0)
            key(entry.id) {
                PickupUndoToastPill(
                    entry = entry,
                    stackDepth = stackDepthFromFront,
                    onUndo = {
                        onUndoItems(entry.itemIds)
                    },
                    onDismissFinished = {
                        toaster.dismiss(entry.id)
                    }
                )
            }
        }
    }
}

@Composable
private fun PickupUndoToastPill(
    entry: PickupUndoToastEntry,
    stackDepth: Int,
    onUndo: () -> Unit,
    onDismissFinished: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val reducedMotion = rememberReducedMotionEnabled()
    val coroutineScope = rememberCoroutineScope()
    val accentGreen = if (isDark) AppleGreenButtonDark else AppleGreenTextLight

    val enterSlidePx = with(density) { 26.dp.toPx() }
    val stackStepPx = with(density) { 10.dp.toPx() }
    val swipeDismissXThresholdPx = with(density) { 72.dp.toPx() }
    val swipeDismissYThresholdPx = with(density) { 36.dp.toPx() }

    val enterProgress = remember(entry.id) { Animatable(0f) }
    val countdownProgress = remember(entry.id) { Animatable(1f) }
    val dragOffsetX = remember(entry.id) { Animatable(0f) }
    val dragOffsetY = remember(entry.id) { Animatable(0f) }
    var isExiting by remember(entry.id) { mutableStateOf(false) }
    var isDragging by remember(entry.id) { mutableStateOf(false) }

    fun dismissWithMotion(exitVelocityX: Float = 0f, exitVelocityY: Float = 0f) {
        if (isExiting) return
        isExiting = true
        coroutineScope.launch {
            if (reducedMotion) {
                enterProgress.animateTo(0f, tween(durationMillis = 110, easing = FastOutSlowInEasing))
            } else {
                val exitJob = launch {
                    enterProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
                    )
                }
                if (abs(exitVelocityX) > 0.5f) {
                    launch {
                        dragOffsetX.animateTo(
                            targetValue = if (exitVelocityX > 0f) enterSlidePx * 5f else -enterSlidePx * 5f,
                            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                        )
                    }
                } else if (exitVelocityY > 0.5f) {
                    launch {
                        dragOffsetY.animateTo(
                            targetValue = enterSlidePx * 2.2f,
                            animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                        )
                    }
                }
                exitJob.join()
            }
            onDismissFinished()
        }
    }

    // Sonner 物理弹簧进场
    LaunchedEffect(entry.id, reducedMotion) {
        if (reducedMotion) {
            enterProgress.animateTo(1f, tween(durationMillis = 120, easing = FastOutSlowInEasing))
        } else {
            enterProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 430f)
            )
        }
    }

    // 3.5 秒平滑倒计时圆环 + 到期自动优雅退场（拖拽中暂停自动消失）
    LaunchedEffect(entry.id, reducedMotion) {
        if (reducedMotion) {
            delay(entry.durationMs)
            while (isDragging && !isExiting) {
                delay(120L)
            }
            dismissWithMotion()
        } else {
            countdownProgress.snapTo(1f)
            countdownProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = entry.durationMs.toInt(),
                    easing = LinearEasing
                )
            )
            while (isDragging && !isExiting) {
                delay(120L)
            }
            dismissWithMotion()
        }
    }

    // Sonner 叠层堆叠参数：后层微缩、微微上移并柔和降透明度
    val stackScale by animateFloatAsState(
        targetValue = (1f - stackDepth * 0.055f).coerceAtLeast(0.86f),
        animationSpec = if (reducedMotion) tween(100) else spring(dampingRatio = 0.84f, stiffness = 420f),
        label = "sonner_stack_scale"
    )
    val stackTranslateY by animateFloatAsState(
        targetValue = -stackDepth * stackStepPx,
        animationSpec = if (reducedMotion) tween(100) else spring(dampingRatio = 0.84f, stiffness = 420f),
        label = "sonner_stack_offset_y"
    )
    val stackAlpha by animateFloatAsState(
        targetValue = (1f - stackDepth * 0.22f).coerceAtLeast(0.45f),
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "sonner_stack_alpha"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .zIndex((10 - stackDepth).toFloat())
            .widthIn(min = 216.dp, max = 328.dp)
            .graphicsLayer {
                val p = enterProgress.value.coerceIn(0f, 1.08f)
                val clamped = p.coerceIn(0f, 1f)
                val dragFadeX = (1f - abs(dragOffsetX.value) / (swipeDismissXThresholdPx * 2.4f)).coerceIn(0.25f, 1f)
                val dragFadeY = (1f - dragOffsetY.value.coerceAtLeast(0f) / (swipeDismissYThresholdPx * 2.4f)).coerceIn(0.25f, 1f)
                val scale = (0.90f + 0.10f * p) * stackScale
                scaleX = scale
                scaleY = scale
                translationX = dragOffsetX.value
                translationY = (1f - p) * enterSlidePx + stackTranslateY + dragOffsetY.value
                alpha = clamped * stackAlpha * minOf(dragFadeX, dragFadeY)
                transformOrigin = TransformOrigin(0.5f, 1f)
            }
            .pointerInput(entry.id, stackDepth) {
                if (stackDepth != 0) return@pointerInput
                detectDragGestures(
                    onDragStart = { isDragging = true },
                    onDragCancel = {
                        isDragging = false
                        coroutineScope.launch {
                            launch { dragOffsetX.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 460f)) }
                            launch { dragOffsetY.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 460f)) }
                        }
                    },
                    onDragEnd = {
                        isDragging = false
                        val dx = dragOffsetX.value
                        val dy = dragOffsetY.value
                        when {
                            abs(dx) >= swipeDismissXThresholdPx -> dismissWithMotion(exitVelocityX = dx)
                            dy >= swipeDismissYThresholdPx -> dismissWithMotion(exitVelocityY = dy)
                            else -> coroutineScope.launch {
                                launch { dragOffsetX.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 460f)) }
                                launch { dragOffsetY.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 460f)) }
                            }
                        }
                    },
                    onDrag = { change, dragAmount ->
                        if (isExiting) return@detectDragGestures
                        change.consume()
                        coroutineScope.launch {
                            dragOffsetX.snapTo(dragOffsetX.value + dragAmount.x)
                            // 向下可自由滑走，向上轻微橡皮筋阻尼
                            val nextY = dragOffsetY.value + dragAmount.y
                            dragOffsetY.snapTo(if (nextY < 0f) nextY * 0.25f else nextY)
                        }
                    }
                )
            }
            .liquidGlass(cornerRadius = AppleCorners.Pill)
            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
    ) {
        // 左侧绿色勾选圆环（带 3.5 秒平滑倒计时进度弧）
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(28.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(
                        color = accentGreen.copy(alpha = if (isDark) 0.22f else 0.14f),
                        shape = CircleShape
                    )
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = 2.dp.toPx()
                val inset = strokePx * 0.5f
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                drawArc(
                    color = accentGreen.copy(alpha = if (isDark) 0.20f else 0.14f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentGreen,
                    startAngle = -90f,
                    sweepAngle = 360f * countdownProgress.value.coerceIn(0f, 1f),
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
            Icon(
                imageVector = AppIcons.Check,
                contentDescription = null,
                tint = accentGreen,
                modifier = Modifier.size(14.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = entry.message,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )

        Spacer(modifier = Modifier.width(12.dp))

        LiquidGlassCapsuleButton(
            onClick = {
                if (isExiting) return@LiquidGlassCapsuleButton
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                } else {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                onUndo()
                dismissWithMotion()
            },
            containerColor = MaterialTheme.colorScheme.primary,
            borderColor = Color.Transparent,
            height = 34.dp,
            horizontalPadding = 14.dp
        ) {
            Text(
                text = "撤销",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                softWrap = false,
                maxLines = 1
            )
        }
    }
}
