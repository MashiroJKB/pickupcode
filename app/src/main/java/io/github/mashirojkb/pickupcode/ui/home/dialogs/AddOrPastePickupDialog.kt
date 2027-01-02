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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.zIndex
import io.github.mashirojkb.pickupcode.data.local.PendingPurchaseItem
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import io.github.mashirojkb.pickupcode.ui.components.AppleAnimatedCheckCircle
import io.github.mashirojkb.pickupcode.ui.components.AppleLinearProgressBar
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
import io.github.mashirojkb.pickupcode.ui.theme.AppleInkLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeMonospaceStyle
import io.github.mashirojkb.pickupcode.ui.theme.accessibleOnAccentColor
import io.github.mashirojkb.pickupcode.ui.theme.appleGroupedSurface
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleIconSquircle
import io.github.mashirojkb.pickupcode.ui.theme.horizontalScrollEdgeFade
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
 * 3. 添加取件码弹窗（支持指定默认快递房直达添加，默认选中「手动输入取件码」，切换标签时高度固定不跳动）
 */
@Composable
fun AddOrPastePickupDialog(
    stationRules: List<StationRule>,
    initialStationNumber: Int? = null,
    initialTabIndex: Int = 0,
    initialPasteText: String = "",
    isSubLocationEnabledForStation: (Int) -> Boolean = { false },
    remarkPresets: List<String> = emptyList(),
    pendingPurchases: List<PendingPurchaseItem> = emptyList(),
    activePendingParcelIds: Set<Long> = emptySet(),
    onRemoveRemarkPreset: (String) -> Unit = {},
    supportsScreenshotOcr: Boolean = true,
    isRecognizingScreenshot: Boolean = false,
    onDismiss: () -> Unit,
    onPasteParse: (String, Int?) -> Unit,
    onEnterScreenshotTab: () -> Unit = {},
    onPickScreenshot: (Int?) -> Unit = {},
    onManualAdd: (
        code: String,
        stationNumber: Int,
        productName: String,
        subLocation: String,
        linkedPendingPurchaseId: String?
    ) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val groupedSurface = appleGroupedSurface(isDark)
    val maxTabIndex = if (supportsScreenshotOcr) 2 else 1
    // 动态记录「手动输入」自然紧凑高度，供「粘贴短信」「截图识别」精确对齐，既无多余留白又零跳动
    var measuredManualHeightPx by remember { mutableIntStateOf(0) }
    // 默认 tabIndex = 0 即「手动输入」，支持外部指定直达「粘贴短信」并预填分享原文
    var tabIndex by remember(initialTabIndex, maxTabIndex) {
        mutableIntStateOf(initialTabIndex.coerceIn(0, maxTabIndex))
    }
    var manualCode by remember { mutableStateOf("") }
    var manualStation by remember(initialStationNumber, stationRules) {
        mutableIntStateOf(initialStationNumber ?: stationRules.firstOrNull()?.stationNumber ?: 0)
    }
    var manualSubLocation by remember { mutableStateOf("") }
    var manualProduct by remember { mutableStateOf("") }
    var selectedPendingPurchaseId by remember { mutableStateOf<String?>(null) }
    var rawSmsInput by remember(initialPasteText) { mutableStateOf(initialPasteText) }

    LaunchedEffect(tabIndex) {
        if (tabIndex == 2) {
            onEnterScreenshotTab()
        }
    }

    val stationListState = rememberLazyListState()
    val targetRule = remember(initialStationNumber, stationRules) {
        initialStationNumber?.let { target ->
            stationRules.firstOrNull { it.stationNumber == target }
        }
    }
    val targetStationName = remember(initialStationNumber, targetRule) {
        when {
            initialStationNumber == null -> null
            initialStationNumber == 0 -> "待分类快递房"
            targetRule != null -> targetRule.displayName
            else -> "${initialStationNumber}号快递房"
        }
    }
    val targetStationAccent = remember(initialStationNumber, isDark) {
        initialStationNumber?.let { target ->
            stationAccentColor(target, isDark)
        } ?: primaryColor
    }

    LaunchedEffect(initialStationNumber, stationRules) {
        val target = initialStationNumber ?: return@LaunchedEffect
        val targetIndex = if (target == 0) {
            stationRules.size
        } else {
            stationRules.indexOfFirst { it.stationNumber == target }
        }
        if (targetIndex >= 0) {
            stationListState.scrollToItem(targetIndex)
        }
    }

    SpringGlassDialog(
        onDismissRequest = onDismiss,
        dismissEnabled = !isRecognizingScreenshot
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "添加取件码",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
                if (targetStationName != null && initialStationNumber != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .background(groupedSurface, AppleCorners.PillShape)
                            .clip(AppleCorners.PillShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .height(11.dp)
                                .background(targetStationAccent, AppleCorners.PillShape)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = targetStationName,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            val tabOptions = remember(supportsScreenshotOcr) {
                if (supportsScreenshotOcr) listOf("手动输入", "粘贴短信", "截图识别")
                else listOf("手动输入", "粘贴短信")
            }
            val safeTabIndex = tabIndex.coerceIn(0, tabOptions.lastIndex)
            if (safeTabIndex != tabIndex) {
                tabIndex = safeTabIndex
            }
            LiquidSegmentedControl(
                options = tabOptions,
                selectedIndex = safeTabIndex,
                onSelectIndex = { if (!isRecognizingScreenshot) tabIndex = it },
                accentColor = primaryColor,
                height = 40.dp
            )

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = tabIndex,
                transitionSpec = {
                    val forward = targetState > initialState
                    ((slideInHorizontally(
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        initialOffsetX = { fullWidth -> if (forward) fullWidth / 8 else -fullWidth / 8 }
                    ) + fadeIn(animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                            targetOffsetX = { fullWidth -> if (forward) -fullWidth / 8 else fullWidth / 8 }
                        ) + fadeOut(animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing))))
                        .using(SizeTransform(clip = false))
                },
                label = "add_dialog_tab_transition"
            ) { currentTab ->
                if (currentTab == 0) {
                    // 以「手动输入」的自然紧凑高度为基准（底部零多余留白），超长内容时仅在表单区内滚动
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp)
                            .onSizeChanged { size ->
                                if (size.height > 0) {
                                    measuredManualHeightPx = size.height
                                }
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState())
                        ) {
                            OutlinedTextField(
                                value = manualCode,
                                onValueChange = { manualCode = it.take(20) },
                                label = { Text("取件码") },
                                singleLine = true,
                                shape = AppleCorners.InnerCardShape,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "选择快递房",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                softWrap = false,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            LazyRow(
                                state = stationListState,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScrollEdgeFade(
                                        startFadeWidth = if (stationListState.canScrollBackward) 18.dp else 0.dp,
                                        endFadeWidth = if (stationListState.canScrollForward) 18.dp else 0.dp
                                    )
                            ) {
                                items(
                                    items = stationRules,
                                    key = { "station_chip_${it.stationNumber}" }
                                ) { rule ->
                                    val num = rule.stationNumber
                                    StationSelectorChip(
                                        label = rule.displayName,
                                        accentColor = stationAccentColor(num, isDark),
                                        selected = manualStation == num,
                                        groupedSurface = groupedSurface,
                                        onClick = { manualStation = num }
                                    )
                                }
                                item(key = "station_chip_0") {
                                    StationSelectorChip(
                                        label = "待分类快递房",
                                        accentColor = stationAccentColor(0, isDark),
                                        selected = manualStation == 0,
                                        groupedSurface = groupedSurface,
                                        onClick = { manualStation = 0 }
                                    )
                                }
                            }
                            if (isSubLocationEnabledForStation(manualStation)) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = manualSubLocation,
                                    onValueChange = { manualSubLocation = it.take(16) },
                                    label = { Text("二级位置 / 柜号（选填）") },
                                    placeholder = { Text("如 2号柜、A区") },
                                    singleLine = true,
                                    shape = AppleCorners.InnerCardShape,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = manualProduct,
                                onValueChange = {
                                    val cleaned = it.take(40)
                                    manualProduct = cleaned
                                    if (selectedPendingPurchaseId != null) {
                                        val selectedItem = pendingPurchases.firstOrNull { p -> p.id == selectedPendingPurchaseId }
                                        if (selectedItem == null || !selectedItem.title.equals(cleaned.trim(), ignoreCase = true)) {
                                            selectedPendingPurchaseId = null
                                        }
                                    }
                                },
                                label = { Text("商品备注（选填）") },
                                singleLine = true,
                                shape = AppleCorners.InnerCardShape,
                                modifier = Modifier.fillMaxWidth()
                            )
                            ProductRemarkPresetStrip(
                                presets = remarkPresets,
                                currentText = manualProduct,
                                onSelectPreset = { preset ->
                                    manualProduct = preset
                                    selectedPendingPurchaseId = null
                                },
                                onRemovePreset = onRemoveRemarkPreset,
                                pendingPurchases = pendingPurchases,
                                selectedPendingPurchaseId = selectedPendingPurchaseId,
                                activePendingParcelIds = activePendingParcelIds,
                                onSelectPendingPurchase = { purchase ->
                                    manualProduct = purchase.title
                                    selectedPendingPurchaseId = purchase.id
                                },
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }

                        val canSaveManual = manualCode.isNotBlank()
                        val saveManualBg by animateColorAsState(
                            targetValue = if (canSaveManual) primaryColor else groupedSurface,
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                            label = "save_manual_bg"
                        )
                        val saveManualFg by animateColorAsState(
                            targetValue = if (canSaveManual) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                            label = "save_manual_fg"
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp)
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
                                    val effectiveSubLoc = if (isSubLocationEnabledForStation(manualStation)) {
                                        manualSubLocation.trim()
                                    } else {
                                        ""
                                    }
                                    dismiss {
                                        onManualAdd(
                                            manualCode,
                                            manualStation,
                                            manualProduct,
                                            effectiveSubLoc,
                                            selectedPendingPurchaseId
                                        )
                                    }
                                },
                                enabled = canSaveManual,
                                containerColor = saveManualBg,
                                borderColor = Color.Transparent,
                                height = 42.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "保存取件码",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = saveManualFg,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                } else {
                    val syncedTabHeight = if (measuredManualHeightPx > 0) {
                        with(density) { measuredManualHeightPx.toDp() }
                    } else {
                        292.dp
                    }
                    Column(
                        verticalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(syncedTabHeight)
                    ) {
                        if (currentTab == 1) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            Text(
                                text = if (targetStationName != null) {
                                    "粘贴短信解析后将直接归入「$targetStationName」"
                                } else {
                                    "支持多码合并短信，自动拆分为独立记录"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedTextField(
                                value = rawSmsInput,
                                onValueChange = { rawSmsInput = it },
                                placeholder = {
                                    Text("粘贴快递短信或取件码（如 AB-12）...")
                                },
                                shape = AppleCorners.InnerCardShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                        }

                        val canParseSms = rawSmsInput.isNotBlank()
                        val parseSmsBg by animateColorAsState(
                            targetValue = if (canParseSms) primaryColor else groupedSurface,
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                            label = "parse_sms_bg"
                        )
                        val parseSmsFg by animateColorAsState(
                            targetValue = if (canParseSms) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                            label = "parse_sms_fg"
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp)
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
                                onClick = { dismiss { onPasteParse(rawSmsInput, initialStationNumber) } },
                                enabled = canParseSms,
                                containerColor = parseSmsBg,
                                borderColor = Color.Transparent,
                                height = 42.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "智能解析入库",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = parseSmsFg,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .background(groupedSurface, AppleCorners.InnerCardShape)
                                .clip(AppleCorners.InnerCardShape)
                                .appleBounceClick(
                                    enabled = !isRecognizingScreenshot,
                                    pressedScale = 0.985f,
                                    role = Role.Button
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPickScreenshot(initialStationNumber)
                                }
                                .padding(horizontal = 22.dp, vertical = 20.dp)
                        ) {
                            if (isRecognizingScreenshot) {
                                Text(
                                    text = "正在本地离线识别截图…",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                AppleLinearProgressBar(
                                    progress = null,
                                    accentColor = primaryColor,
                                    trackColor = if (isDark) Color.White.copy(alpha = 0.12f) else AppleInkLight.copy(alpha = 0.08f),
                                    height = 5.dp,
                                    modifier = Modifier.width(180.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "纯本地识别，图片不会上传",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            } else {
                                DialogSquircleIconBadge(
                                    icon = AppIcons.Image,
                                    containerColor = primaryColor,
                                    size = 44.dp,
                                    iconSize = 23.dp
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = if (targetStationName != null) {
                                        "识别截图并归入「$targetStationName」"
                                    } else {
                                        "选择快递截图离线识别"
                                    },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "支持离线识图与相册直接分享导入",
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp)
                        ) {
                            LiquidGlassCapsuleButton(
                                onClick = { dismiss() },
                                enabled = !isRecognizingScreenshot,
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
                                onClick = { onPickScreenshot(initialStationNumber) },
                                enabled = !isRecognizingScreenshot,
                                containerColor = if (isRecognizingScreenshot) groupedSurface else primaryColor,
                                borderColor = Color.Transparent,
                                height = 42.dp,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (isRecognizingScreenshot) "识别中…" else "选择截图",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (isRecognizingScreenshot) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        Color.White
                                    },
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    }
                }
            }
        }
    }
}

