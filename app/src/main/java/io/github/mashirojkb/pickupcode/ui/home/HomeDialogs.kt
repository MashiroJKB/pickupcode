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
 * 严格对齐 compose-miuix-ui/miuix（DialogMotion.Glass）的 HyperOS 液态玻璃弹窗多通道物理动效参数：
 * 缩放+轻浮（Folme 物理弹簧）、面板透明（167ms easeOutSine / 112ms 反向 easeInSine）与冷雾遮罩独立解耦驱动。
 */
internal val DIALOG_ENTER_SCALE_SPRING = folmeSpringSpec(
    damping = 0.84f,
    response = 0.30f,
    visibilityThreshold = 0.001f
)
internal val DIALOG_EXIT_SCALE_SPRING = folmeSpringSpec(
    damping = 0.97f,
    response = 0.30f,
    visibilityThreshold = 0.001f
)
internal val DIALOG_GLASS_FADE_IN_EASING: Easing = CubicBezierEasing(0.39f, 0.575f, 0.565f, 1f)
internal val DIALOG_GLASS_FADE_OUT_EASING: Easing = Easing { fraction ->
    1f - DIALOG_GLASS_FADE_IN_EASING.transform(1f - fraction)
}

/**
 * 全局统一的屏幕正中心液态玻璃弹窗容器：
 * 1. 优先挂载于同窗口 LocalDialogOverlayHost（零独立 DialogWindow 黑幕闪屏与系统动画打架）；
 * 2. 借鉴 miuix DialogMotion.Glass 将缩放/轻浮、面板显隐与冷雾遮罩三通道分离驱动；
 * 3. 所有动画值均仅在 drawBehind / graphicsLayer 绘制阶段读取，进退场全程 120Hz 零重组；
 * 4. 退场时自动收起软键盘，遮罩点击、系统返回键与按钮关闭均经统一 SpringDialogScope 丝滑退场。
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
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current
    val scale = remember { Animatable(1.07f) }
    val panelAlpha = remember { Animatable(0f) }
    val scrimAlpha = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    val triggerDismiss: ((() -> Unit)?) -> Unit = { afterDismiss ->
        if (latestDismissEnabled() && !isDismissing) {
            isDismissing = true
            keyboardController?.hide()
            scope.launch {
                try {
                    coroutineScope {
                        launch {
                            scale.animateTo(
                                targetValue = 0.93f,
                                animationSpec = DIALOG_EXIT_SCALE_SPRING
                            )
                        }
                        launch {
                            panelAlpha.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(
                                    durationMillis = 110,
                                    easing = DIALOG_GLASS_FADE_OUT_EASING
                                )
                            )
                        }
                        launch {
                            scrimAlpha.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(
                                    durationMillis = 125,
                                    easing = DIALOG_GLASS_FADE_OUT_EASING
                                )
                            ) {
                                onDepthProgressChanged(value)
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

    if (interceptBack) {
        BackHandler(enabled = true) {
            triggerDismiss(null)
        }
    }

    val dialogScope = remember { SpringDialogScope(triggerDismiss) }

    LaunchedEffect(Unit) {
        launch {
            scale.animateTo(
                targetValue = 1f,
                animationSpec = DIALOG_ENTER_SCALE_SPRING
            )
        }
        launch {
            panelAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 155,
                    easing = DIALOG_GLASS_FADE_IN_EASING
                )
            )
        }
        launch {
            scrimAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 155,
                    easing = DIALOG_GLASS_FADE_IN_EASING
                )
            ) {
                onDepthProgressChanged(value)
            }
        }
    }

    val scrimColor = if (isDark) {
        Color.Black.copy(alpha = 0.50f)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.26f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val currentScrim = scrimAlpha.value.coerceIn(0f, 1f)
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .graphicsLayer {
                    val s = scale.value
                    scaleX = s
                    scaleY = s
                    alpha = panelAlpha.value.coerceIn(0f, 1f)
                    transformOrigin = TransformOrigin.Center
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .liquidGlassDialog(cornerRadius = AppleCorners.OuterCard)
                .padding(20.dp)
        ) {
            dialogScope.content()
        }
    }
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

