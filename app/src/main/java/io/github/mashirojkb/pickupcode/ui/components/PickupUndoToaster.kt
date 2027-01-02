package io.github.mashirojkb.pickupcode.ui.components

import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.data.local.PendingPurchaseItem
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenButtonDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenTextLight
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.FloatingLiquidGlassSurface
import io.github.mashirojkb.pickupcode.ui.theme.rememberReducedMotionEnabled
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

/**
 * 承载单条或连续批量「标为已取」以及「待到货移除」的底栏变形撤销上下文。
 */
data class PickupUndoToastEntry(
    val id: Long,
    val count: Int,
    val itemIds: List<Long>,
    val customMessage: String? = null,
    val pendingPurchaseToRestore: PendingPurchaseItem? = null,
    val durationMs: Long = DEFAULT_UNDO_DURATION_MS
) {
    val message: String
        get() = customMessage ?: "已标为已取 $count 件"

    companion object {
        const val DEFAULT_UNDO_DURATION_MS = 3500L
    }
}

private val undoToastIdSeed = AtomicLong(1L)

/**
 * 底栏原地变形融合撤销控制器（iOS 26 Morphing Dock）：
 * - 连续核销多条包裹时自动合并累计件数并刷新倒计时，始终只占用底部唯一一个液态玻璃胶囊；
 * - 同步维护刚撤销/恢复的包裹 ID 集合，驱动列表内对应的轻柔弹簧展开入场动效。
 */
@Stable
class PickupUndoToasterState {
    var activeEntry: PickupUndoToastEntry? by mutableStateOf(null)
        private set

    internal val recentlyRestoredIds = mutableStateMapOf<Long, Long>()

    fun showPickupUndo(
        itemIds: List<Long>,
        durationMs: Long = PickupUndoToastEntry.DEFAULT_UNDO_DURATION_MS
    ) {
        if (itemIds.isEmpty()) return
        val current = activeEntry?.takeIf { it.pendingPurchaseToRestore == null }
        val mergedIds = if (current != null) {
            (current.itemIds + itemIds).distinct()
        } else {
            itemIds.distinct()
        }
        activeEntry = PickupUndoToastEntry(
            id = undoToastIdSeed.getAndIncrement(),
            count = mergedIds.size,
            itemIds = mergedIds,
            durationMs = durationMs
        )
    }

    fun showPendingPurchaseUndo(
        item: PendingPurchaseItem,
        durationMs: Long = PickupUndoToastEntry.DEFAULT_UNDO_DURATION_MS
    ) {
        activeEntry = PickupUndoToastEntry(
            id = undoToastIdSeed.getAndIncrement(),
            count = 1,
            itemIds = emptyList(),
            customMessage = "已移除「${item.title.take(10)}」",
            pendingPurchaseToRestore = item,
            durationMs = durationMs
        )
    }

    fun markRestoredForEntrance(itemIds: List<Long>) {
        val now = System.currentTimeMillis()
        itemIds.forEach { id ->
            recentlyRestoredIds[id] = now
        }
    }

    fun consumeRestoredEntrance(itemId: Long): Boolean {
        val ts = recentlyRestoredIds.remove(itemId) ?: return false
        return (System.currentTimeMillis() - ts) <= RESTORE_ENTRANCE_WINDOW_MS
    }

    fun dismiss(id: Long) {
        if (activeEntry?.id == id) {
            activeEntry = null
        }
    }

    fun dismissAll() {
        if (activeEntry != null) {
            activeEntry = null
        }
    }

    companion object {
        private const val RESTORE_ENTRANCE_WINDOW_MS = 2200L
    }
}

@Composable
fun rememberPickupUndoToasterState(): PickupUndoToasterState = remember { PickupUndoToasterState() }

/**
 * 与导航底栏及批量操作底栏完全同高（64dp）、同实时折射材质（FloatingLiquidGlassSurface）的
 * 原地变形撤销底栏：
 * - 左侧 3.5 秒绿色平滑倒计时圆环 + 对勾；
 * - 中间滚动计数「已标为已取 N 件」；
 * - 右侧 48dp 高亮「撤销」液态胶囊按钮（独立于拖拽区域，确保轻点 100% 响应）；
 * - 左侧与文字区域支持向下/横滑顺手提前恢复导航底栏。
 */
@Composable
fun LiquidGlassUndoDock(
    entry: PickupUndoToastEntry,
    onUndo: (List<Long>) -> Unit,
    onUndoPendingPurchase: (PendingPurchaseItem) -> Unit = {},
    onDismiss: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val reducedMotion = rememberReducedMotionEnabled()
    val coroutineScope = rememberCoroutineScope()

    val accentGreen = if (isDark) AppleGreenButtonDark else AppleGreenTextLight
    val primaryColor = MaterialTheme.colorScheme.primary
    val swipeDismissXThresholdPx = with(density) { 68.dp.toPx() }
    val swipeDismissYThresholdPx = with(density) { 32.dp.toPx() }

    val countdownProgress = remember(entry.id) { Animatable(1f) }
    val dragOffsetX = remember(entry.id) { Animatable(0f) }
    val dragOffsetY = remember(entry.id) { Animatable(0f) }
    var isDragging by remember(entry.id) { mutableStateOf(false) }
    var dismissed by remember(entry.id) { mutableStateOf(false) }

    fun finishDismiss() {
        if (dismissed) return
        dismissed = true
        onDismiss(entry.id)
    }

    // 3.5 秒平滑倒计时圆环，拖拽期间暂停，到期自动丝滑变回导航底栏
    LaunchedEffect(entry.id, reducedMotion) {
        if (reducedMotion) {
            delay(entry.durationMs)
            while (isDragging && !dismissed) {
                delay(120L)
            }
            finishDismiss()
        } else {
            countdownProgress.snapTo(1f)
            countdownProgress.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = entry.durationMs.toInt(),
                    easing = LinearEasing
                )
            )
            while (isDragging && !dismissed) {
                delay(120L)
            }
            finishDismiss()
        }
    }

    FloatingLiquidGlassSurface(
        cornerRadius = AppleCorners.Pill,
        elevation = 16.dp,
        modifier = modifier
            .height(64.dp)
            .graphicsLayer {
                val dragFadeX = (1f - abs(dragOffsetX.value) / (swipeDismissXThresholdPx * 2.2f)).coerceIn(0.35f, 1f)
                val dragFadeY = (1f - dragOffsetY.value.coerceAtLeast(0f) / (swipeDismissYThresholdPx * 2.2f)).coerceIn(0.35f, 1f)
                translationX = dragOffsetX.value
                translationY = dragOffsetY.value
                alpha = minOf(dragFadeX, dragFadeY)
            }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxHeight()
                .padding(start = 14.dp, end = 8.dp)
        ) {
            // 左侧状态与文案区承接下滑/横滑提前关闭手势，绝不干扰右侧「撤销」按钮点击
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxHeight()
                    .pointerInput(entry.id) {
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
                                if (abs(dx) >= swipeDismissXThresholdPx || dy >= swipeDismissYThresholdPx) {
                                    finishDismiss()
                                } else {
                                    coroutineScope.launch {
                                        launch { dragOffsetX.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 460f)) }
                                        launch { dragOffsetY.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = 460f)) }
                                    }
                                }
                            },
                            onDrag = { change, dragAmount ->
                                if (dismissed) return@detectDragGestures
                                change.consume()
                                coroutineScope.launch {
                                    dragOffsetX.snapTo(dragOffsetX.value + dragAmount.x)
                                    val nextY = dragOffsetY.value + dragAmount.y
                                    dragOffsetY.snapTo(if (nextY < 0f) nextY * 0.25f else nextY)
                                }
                            }
                        )
                    }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(
                                color = accentGreen.copy(alpha = if (isDark) 0.24f else 0.14f),
                                shape = CircleShape
                            )
                    )
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 2.2.dp.toPx()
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
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                if (entry.customMessage != null) {
                    Text(
                        text = entry.customMessage,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    RollingCounterText(
                        count = entry.count,
                        prefix = "已标为已取 ",
                        suffix = " 件",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.width(4.dp))

            // 右侧 48dp 高亮「撤销」胶囊（与批量确认按钮严格同高、同液态高光描边）
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(48.dp)
                    .clip(AppleCorners.PillShape)
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(primaryColor, primaryColor.copy(alpha = 0.88f))
                        )
                    )
                    .border(
                        width = 0.9.dp,
                        color = Color.White.copy(alpha = 0.36f),
                        shape = AppleCorners.PillShape
                    )
                    .appleBounceClick(pressedScale = 0.94f, role = Role.Button) {
                        if (dismissed) return@appleBounceClick
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                        } else {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        val pendingPurchase = entry.pendingPurchaseToRestore
                        val idsToRestore = entry.itemIds
                        finishDismiss()
                        if (pendingPurchase != null) {
                            onUndoPendingPurchase(pendingPurchase)
                        } else {
                            onUndo(idsToRestore)
                        }
                    }
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = "撤销",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp
                    ),
                    color = Color.White,
                    softWrap = false,
                    maxLines = 1
                )
            }
        }
    }
}
