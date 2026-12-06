package io.github.mashirojkb.pickupcode.ui.settings

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.HomeSectionType
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.ParseDiagnoseStatus
import io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser
import io.github.mashirojkb.pickupcode.ui.components.AppBrandIcon
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.REORDER_DISPLACE_SPRING
import io.github.mashirojkb.pickupcode.ui.components.REORDER_SETTLE_SPRING
import io.github.mashirojkb.pickupcode.ui.components.ReorderItemInterval
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.clampReorderDragOffset
import io.github.mashirojkb.pickupcode.ui.components.computeReorderNeighborTargetOffsets
import io.github.mashirojkb.pickupcode.ui.components.computeReorderSettleTarget
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeMonospaceStyle
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleContinuous
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlassInnerCard
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val GITHUB_REPO_URL = "https://github.com/MashiroJKB/pickupcode"
private const val GITHUB_RELEASES_URL = "https://github.com/MashiroJKB/pickupcode/releases"
private const val LANZOU_UPDATE_URL = "https://mashirojk.lanzoub.com/b00ctlhpta"
private const val LANZOU_PASSWORD = "43tf"

@Composable
fun SettingsScreen(
    settings: AppSettings,
    hasSmsPermission: Boolean,
    onRequestSmsPermission: () -> Unit,
    onToggleCainiaoAppBanner: (Boolean) -> Unit,
    onToggleCainiaoBanner: (Boolean) -> Unit,
    onToggleTaobaoBanner: (Boolean) -> Unit,
    onTogglePinduoduoBanner: (Boolean) -> Unit,
    onToggleJdBanner: (Boolean) -> Unit,
    onToggleDouyinBanner: (Boolean) -> Unit,
    onSelectPickupSortMode: (PickupSortMode) -> Unit,
    onReorderIdentityCodes: (List<IdentityCodeType>) -> Unit = {},
    onReorderHomeSections: (List<HomeSectionType>) -> Unit,
    onAddStation: (displayName: String, badgeNumber: Int?, keywords: List<String>) -> Unit,
    onDeleteStation: (stationNumber: Int) -> Unit,
    onReorderStations: (List<StationRule>) -> Unit,
    onAddStationKeyword: (stationNumber: Int, keyword: String) -> Unit,
    onRemoveStationKeyword: (stationNumber: Int, keyword: String) -> Unit,
    onUpdateStationRuleInfo: (stationNumber: Int, newName: String, badgeNumber: Int?, keywords: List<String>, pendingNewKeyword: String) -> Unit,
    onResetStationRules: () -> Unit,
    onExportStationRules: () -> Unit,
    onImportStationRules: (String) -> Unit,
    onFeedbackMessage: (String) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val isDark = isSystemInDarkTheme()
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight

    val appVersionName = remember(context) {
        try {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.versionName.orEmpty().ifBlank { "3.4.11" }
        } catch (_: Exception) {
            "3.4.11"
        }
    }

    var editingStationNumber by remember { mutableStateOf<Int?>(null) }
    var showAddStationDialog by remember { mutableStateOf(false) }
    var showImportRulesDialog by remember { mutableStateOf(false) }
    var showRuleTestDialog by remember { mutableStateOf(false) }
    var showResetRulesConfirmDialog by remember { mutableStateOf(false) }
    var showSupportPosterDialog by remember { mutableStateOf(false) }

    val itemSpacingPx = 0f
    val overdragLimitPx = remember(density) { with(density) { 6.dp.toPx() } }

    // 统一首页 Reorderable 弹簧手感：识别规则拖拽排序状态（邻居弹簧让位 + 落槽零闪烁提交）
    var localRules by remember { mutableStateOf(settings.stationRules) }
    var draggingStationNumber by remember { mutableStateOf<Int?>(null) }
    var settlingStationNumber by remember { mutableStateOf<Int?>(null) }
    val stationIntervals = remember { mutableStateMapOf<Int, ReorderItemInterval>() }
    val stationOffsets = remember { mutableMapOf<Int, Animatable<Float, AnimationVector1D>>() }
    val isStationReorderActive = draggingStationNumber != null || settlingStationNumber != null
    val latestOnReorderStations by rememberUpdatedState(onReorderStations)
    val latestPersistedRules by rememberUpdatedState(settings.stationRules)
    fun stationOffsetAnimFor(num: Int): Animatable<Float, AnimationVector1D> =
        stationOffsets.getOrPut(num) { Animatable(0f) }

    LaunchedEffect(settings.stationRules) {
        if (draggingStationNumber == null && settlingStationNumber == null) {
            localRules = settings.stationRules
            val validNums = settings.stationRules.asSequence().map { it.stationNumber }.toSet()
            stationOffsets.keys.retainAll(validNums)
            stationIntervals.keys.retainAll(validNums)
            stationOffsets.values.forEach { it.snapTo(0f) }
        }
    }

    // 统一首页 Reorderable 弹簧手感：首页模块顺序拖拽状态（身份码/取件码、取件码区域、历史包裹）
    var localHomeSections by remember { mutableStateOf(settings.homeSectionOrder) }
    var draggingHomeSection by remember { mutableStateOf<HomeSectionType?>(null) }
    var settlingHomeSection by remember { mutableStateOf<HomeSectionType?>(null) }
    val homeSectionIntervals = remember { mutableStateMapOf<HomeSectionType, ReorderItemInterval>() }
    val homeSectionOffsets = remember { mutableMapOf<HomeSectionType, Animatable<Float, AnimationVector1D>>() }
    val isHomeSectionReorderActive = draggingHomeSection != null || settlingHomeSection != null
    val latestOnReorderHomeSections by rememberUpdatedState(onReorderHomeSections)
    val latestPersistedHomeSections by rememberUpdatedState(settings.homeSectionOrder)
    fun homeSectionOffsetAnimFor(type: HomeSectionType): Animatable<Float, AnimationVector1D> =
        homeSectionOffsets.getOrPut(type) { Animatable(0f) }

    LaunchedEffect(settings.homeSectionOrder) {
        if (draggingHomeSection == null && settlingHomeSection == null) {
            localHomeSections = settings.homeSectionOrder
            homeSectionOffsets.values.forEach { it.snapTo(0f) }
        }
    }

    // 统一首页 Reorderable 弹簧手感：「身份码/取件码」自定义顺序拖拽状态
    var localIdentityOrder by remember { mutableStateOf(settings.identityCodeOrder) }
    var draggingIdentityType by remember { mutableStateOf<IdentityCodeType?>(null) }
    var settlingIdentityType by remember { mutableStateOf<IdentityCodeType?>(null) }
    val identityIntervals = remember { mutableStateMapOf<IdentityCodeType, ReorderItemInterval>() }
    val identityOffsets = remember { mutableMapOf<IdentityCodeType, Animatable<Float, AnimationVector1D>>() }
    val isIdentityReorderActive = draggingIdentityType != null || settlingIdentityType != null
    val latestOnReorderIdentityCodes by rememberUpdatedState(onReorderIdentityCodes)
    val latestPersistedIdentityOrder by rememberUpdatedState(settings.identityCodeOrder)
    fun identityOffsetAnimFor(type: IdentityCodeType): Animatable<Float, AnimationVector1D> =
        identityOffsets.getOrPut(type) { Animatable(0f) }

    LaunchedEffect(settings.identityCodeOrder) {
        if (draggingIdentityType == null && settlingIdentityType == null) {
            localIdentityOrder = settings.identityCodeOrder
            identityOffsets.values.forEach { it.snapTo(0f) }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusBarTop + 14.dp,
            bottom = 116.dp + navBarBottom
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 顶部栏：与首页「取件码」Large Title 标题层级与基线 1:1 对齐
        item(key = "settings_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Text(
                        text = "设置",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        softWrap = false,
                        maxLines = 1,
                        modifier = Modifier.semantics { heading() }
                    )
                }
                Text(
                    text = "自定义首页布局、识别规则与快捷入口",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        // 0. 取件码排序方式（iOS Inset Grouped 分组头 + 原生分段控制器）
        item(key = "pickup_sort_mode_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            val sortOptions = remember { PickupSortMode.entries.map { it.displayName } }
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "取件码排序方式")
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                        .padding(12.dp)
                ) {
                    LiquidSegmentedControl(
                        options = sortOptions,
                        selectedIndex = PickupSortMode.entries.indexOf(settings.pickupSortMode).coerceAtLeast(0),
                        onSelectIndex = { idx ->
                            PickupSortMode.entries.getOrNull(idx)?.let(onSelectPickupSortMode)
                        },
                        accentColor = blueAccent
                    )
                }
            }
        }

        // 1. 首页布局排序（iOS Inset Grouped 无缝列表 + 发丝分割线，完整保留原长按拖拽弹簧动效）
        item(key = "home_layout_order_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            val draggedRowBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFFFFFFF)
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "首页布局排序")

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    localHomeSections.forEachIndexed { index, sectionType ->
                        key(sectionType.key) {
                            val rowOffsetAnim = remember(sectionType) { homeSectionOffsetAnimFor(sectionType) }
                            val isDragging = draggingHomeSection == sectionType
                            val isElevated = isDragging || settlingHomeSection == sectionType
                            val sectionAccent = when (sectionType) {
                                HomeSectionType.IDENTITY_CODES -> blueAccent
                                HomeSectionType.PICKUP_LIST -> statusAmber
                                HomeSectionType.HISTORY_PACKAGES -> statusGreen
                            }
                            val sectionIcon = when (sectionType) {
                                HomeSectionType.IDENTITY_CODES -> Icons.Rounded.QrCode2
                                HomeSectionType.PICKUP_LIST -> Icons.Rounded.Inventory2
                                HomeSectionType.HISTORY_PACKAGES -> Icons.Rounded.History
                            }
                            val dragScale by animateFloatAsState(
                                targetValue = if (isDragging) 1.022f else 1f,
                                animationSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = 460f
                                ),
                                label = "home_section_drag_scale"
                            )
                            val dragBorderColor by animateColorAsState(
                                targetValue = if (isDragging) {
                                    sectionAccent.copy(alpha = if (isDark) 0.50f else 0.36f)
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                label = "home_section_drag_border"
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .zIndex(if (isElevated) 2f else 0f)
                                    .onGloballyPositioned { coords ->
                                        if (!isHomeSectionReorderActive && coords.size.height > 0) {
                                            homeSectionIntervals[sectionType] = ReorderItemInterval(
                                                start = coords.positionInParent().y,
                                                size = coords.size.height.toFloat()
                                            )
                                        }
                                    }
                                    .graphicsLayer {
                                        translationY = rowOffsetAnim.value
                                        scaleX = dragScale
                                        scaleY = dragScale
                                    }
                                    .then(
                                        if (isDragging) {
                                            Modifier
                                                .background(draggedRowBg, AppleCorners.InnerCardShape)
                                                .border(1.dp, dragBorderColor, AppleCorners.InnerCardShape)
                                                .clip(AppleCorners.InnerCardShape)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .pointerInput(sectionType) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val longPress = awaitLongPressOrCancellation(down.id)
                                                ?: return@awaitEachGesture
                                            longPress.consume()
                                            if (draggingHomeSection != null || settlingHomeSection != null) {
                                                return@awaitEachGesture
                                            }
                                            val startList = localHomeSections
                                            val startIndex = startList.indexOf(sectionType)
                                            if (startIndex == -1) return@awaitEachGesture

                                            val intervals = startList.mapIndexed { idx, entry ->
                                                homeSectionIntervals[entry] ?: ReorderItemInterval(
                                                    start = idx * (58.dp.toPx() + itemSpacingPx),
                                                    size = 58.dp.toPx()
                                                )
                                            }
                                            val draggedInterval = intervals[startIndex]
                                            val minOffset = intervals.first().start - draggedInterval.start
                                            val maxOffset = intervals.last().end - draggedInterval.end

                                            draggingHomeSection = sectionType
                                            settlingHomeSection = sectionType
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                            val velocityTracker = VelocityTracker()
                                            velocityTracker.addPointerInputChange(longPress)
                                            var rawAccumulatedOffset = 0f
                                            var currentClampedOffset = 0f
                                            val lastDisplaced = MutableList(startList.size) { 0f }
                                            val pointerId = down.id

                                            try {
                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val change = event.changes.firstOrNull { it.id == pointerId }
                                                        ?: event.changes.firstOrNull()
                                                        ?: break
                                                    if (!change.pressed) {
                                                        change.consume()
                                                        break
                                                    }
                                                    val deltaY = change.positionChange().y
                                                    change.consume()
                                                    if (deltaY != 0f) {
                                                        velocityTracker.addPointerInputChange(change)
                                                        rawAccumulatedOffset += deltaY
                                                        currentClampedOffset = clampReorderDragOffset(
                                                            rawOffset = rawAccumulatedOffset,
                                                            minOffset = minOffset,
                                                            maxOffset = maxOffset,
                                                            overdragLimitPx = overdragLimitPx
                                                        )
                                                        coroutineScope.launch {
                                                            rowOffsetAnim.snapTo(currentClampedOffset)
                                                        }
                                                        val neighborTargets = computeReorderNeighborTargetOffsets(
                                                            intervals = intervals,
                                                            draggingIndex = startIndex,
                                                            draggingOffset = currentClampedOffset,
                                                            spacingPx = itemSpacingPx
                                                        )
                                                        var moved = false
                                                        for (j in startList.indices) {
                                                            if (j == startIndex) continue
                                                            val targetOffset = neighborTargets[j]
                                                            if (lastDisplaced[j] != targetOffset) {
                                                                lastDisplaced[j] = targetOffset
                                                                val neighborAnim = homeSectionOffsetAnimFor(startList[j])
                                                                coroutineScope.launch {
                                                                    neighborAnim.animateTo(
                                                                        targetValue = targetOffset,
                                                                        animationSpec = REORDER_DISPLACE_SPRING
                                                                    )
                                                                }
                                                                moved = true
                                                            }
                                                        }
                                                        if (moved) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        }
                                                    }
                                                }
                                            } finally {
                                                val releaseVelocityY = velocityTracker.calculateVelocity().y
                                                val (targetIndex, settleOffset) = computeReorderSettleTarget(
                                                    intervals = intervals,
                                                    draggingIndex = startIndex,
                                                    draggingOffset = currentClampedOffset
                                                )
                                                draggingHomeSection = null
                                                coroutineScope.launch {
                                                    rowOffsetAnim.animateTo(
                                                        targetValue = settleOffset,
                                                        animationSpec = REORDER_SETTLE_SPRING,
                                                        initialVelocity = releaseVelocityY
                                                    )
                                                    if (targetIndex != startIndex &&
                                                        startIndex in localHomeSections.indices &&
                                                        targetIndex in localHomeSections.indices
                                                    ) {
                                                        val reordered = localHomeSections.toMutableList()
                                                        val movedItem = reordered.removeAt(startIndex)
                                                        reordered.add(targetIndex, movedItem)
                                                        for (entry in startList) {
                                                            homeSectionOffsetAnimFor(entry).snapTo(0f)
                                                        }
                                                        localHomeSections = reordered
                                                        settlingHomeSection = null
                                                        if (reordered != latestPersistedHomeSections) {
                                                            latestOnReorderHomeSections(reordered)
                                                        }
                                                    } else {
                                                        for (entry in startList) {
                                                            homeSectionOffsetAnimFor(entry).snapTo(0f)
                                                        }
                                                        settlingHomeSection = null
                                                    }
                                                }
                                            }
                                        }
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                ) {
                                    AppleSettingsIconBadge(
                                        icon = sectionIcon,
                                        containerColor = sectionAccent
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = sectionType.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = sectionType.subtitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (index < localHomeSections.lastIndex && !isDragging) {
                                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                }
                            }
                        }
                    }
                }

                SettingsSectionFooter(text = "长按并拖动条目可调整首页各区域展示顺序")
            }
        }

        // 2. 仅当未开启短信读取权限时展示授权卡片
        if (!hasSmsPermission) {
            item(key = "sms_permission_card") {
                PermissionStatusCard(
                    title = "短信读取权限未开启",
                    subtitle = "开启后自动扫描最近 7 天短信",
                    accentColor = statusAmber,
                    buttonText = "开启权限",
                    onClick = onRequestSmsPermission,
                    modifier = Modifier.animateItem()
                )
            }
        }

        // 3. 识别规则（iOS Inset Grouped 分组头操作 + 顶部工具条 + 发丝分隔规则列表）
        item(key = "station_rules_card") {
            val draggedRowBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFFFFFFF)
            val actionIconBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFF1C1C1E).copy(alpha = 0.055f)
            val verticalSepColor = if (isDark) Color(0xFF545458).copy(alpha = 0.55f) else Color(0xFF3C3C43).copy(alpha = 0.12f)
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(
                    title = "识别规则",
                    trailing = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(AppleCorners.PillShape)
                                    .appleBounceClick(pressedScale = 0.94f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showAddStationDialog = true
                                    }
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "添加快递房",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "添加快递房",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(AppleCorners.PillShape)
                                    .appleBounceClick(pressedScale = 0.94f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showResetRulesConfirmDialog = true
                                    }
                                    .padding(horizontal = 6.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RestartAlt,
                                    contentDescription = "重置默认",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Text(
                                    text = "重置",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    // 识别规则模拟测试 / 导出规则 / 导入规则三联发丝操作栏
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .appleBounceClick(pressedScale = 0.96f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showRuleTestDialog = true
                                }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.FactCheck,
                                contentDescription = "模拟测试",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "模拟测试",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                softWrap = false,
                                maxLines = 1
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(0.5.dp)
                                .height(20.dp)
                                .background(verticalSepColor)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .appleBounceClick(pressedScale = 0.96f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onExportStationRules()
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileUpload,
                                contentDescription = "导出规则",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "导出规则",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                softWrap = false,
                                maxLines = 1
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(0.5.dp)
                                .height(20.dp)
                                .background(verticalSepColor)
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .appleBounceClick(pressedScale = 0.96f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showImportRulesDialog = true
                                }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileDownload,
                                contentDescription = "导入规则",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "导入规则",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }

                    AppleInsetDivider(startIndent = 16.dp, endIndent = 16.dp)

                    if (localRules.isEmpty()) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 20.dp)
                        ) {
                            Text(
                                text = "暂无快递房规则，可点击上方添加或重置",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            localRules.forEachIndexed { index, rule ->
                                key(rule.stationNumber) {
                                    val rowOffsetAnim = remember(rule.stationNumber) { stationOffsetAnimFor(rule.stationNumber) }
                                    val isDragging = draggingStationNumber == rule.stationNumber
                                    val isElevated = isDragging || settlingStationNumber == rule.stationNumber
                                    val accent = stationAccentColor(rule.stationNumber, isDark)
                                    val dragScale by animateFloatAsState(
                                        targetValue = if (isDragging) 1.022f else 1f,
                                        animationSpec = spring(
                                            dampingRatio = 0.78f,
                                            stiffness = 460f
                                        ),
                                        label = "station_drag_scale"
                                    )
                                    val dragBorderColor by animateColorAsState(
                                        targetValue = if (isDragging) {
                                            accent.copy(alpha = if (isDark) 0.50f else 0.36f)
                                        } else {
                                            Color.Transparent
                                        },
                                        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                        label = "station_drag_border"
                                    )

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .zIndex(if (isElevated) 2f else 0f)
                                            .onGloballyPositioned { coords ->
                                                if (!isStationReorderActive && coords.size.height > 0) {
                                                    stationIntervals[rule.stationNumber] = ReorderItemInterval(
                                                        start = coords.positionInParent().y,
                                                        size = coords.size.height.toFloat()
                                                    )
                                                }
                                            }
                                            .graphicsLayer {
                                                translationY = rowOffsetAnim.value
                                                scaleX = dragScale
                                                scaleY = dragScale
                                            }
                                            .then(
                                                if (isDragging) {
                                                    Modifier
                                                        .background(draggedRowBg, AppleCorners.InnerCardShape)
                                                        .border(1.dp, dragBorderColor, AppleCorners.InnerCardShape)
                                                        .clip(AppleCorners.InnerCardShape)
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .then(
                                                if (localRules.size > 1) {
                                                    Modifier.pointerInput(rule.stationNumber) {
                                                        awaitEachGesture {
                                                            val down = awaitFirstDown(requireUnconsumed = true)
                                                            val longPress = awaitLongPressOrCancellation(down.id)
                                                                ?: return@awaitEachGesture
                                                            longPress.consume()
                                                            if (draggingStationNumber != null || settlingStationNumber != null) {
                                                                return@awaitEachGesture
                                                            }
                                                            val startList = localRules
                                                            val startIndex = startList.indexOfFirst { it.stationNumber == rule.stationNumber }
                                                            if (startIndex == -1) return@awaitEachGesture

                                                            val intervals = startList.mapIndexed { idx, entry ->
                                                                stationIntervals[entry.stationNumber] ?: ReorderItemInterval(
                                                                    start = idx * (54.dp.toPx() + itemSpacingPx),
                                                                    size = 54.dp.toPx()
                                                                )
                                                            }
                                                            val draggedInterval = intervals[startIndex]
                                                            val minOffset = intervals.first().start - draggedInterval.start
                                                            val maxOffset = intervals.last().end - draggedInterval.end

                                                            draggingStationNumber = rule.stationNumber
                                                            settlingStationNumber = rule.stationNumber
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                                            val velocityTracker = VelocityTracker()
                                                            velocityTracker.addPointerInputChange(longPress)
                                                            var rawAccumulatedOffset = 0f
                                                            var currentClampedOffset = 0f
                                                            val lastDisplaced = MutableList(startList.size) { 0f }
                                                            val pointerId = down.id

                                                            try {
                                                                while (true) {
                                                                    val event = awaitPointerEvent()
                                                                    val change = event.changes.firstOrNull { it.id == pointerId }
                                                                        ?: event.changes.firstOrNull()
                                                                        ?: break
                                                                    if (!change.pressed) {
                                                                        change.consume()
                                                                        break
                                                                    }
                                                                    val deltaY = change.positionChange().y
                                                                    change.consume()
                                                                    if (deltaY != 0f) {
                                                                        velocityTracker.addPointerInputChange(change)
                                                                        rawAccumulatedOffset += deltaY
                                                                        currentClampedOffset = clampReorderDragOffset(
                                                                            rawOffset = rawAccumulatedOffset,
                                                                            minOffset = minOffset,
                                                                            maxOffset = maxOffset,
                                                                            overdragLimitPx = overdragLimitPx
                                                                        )
                                                                        coroutineScope.launch {
                                                                            rowOffsetAnim.snapTo(currentClampedOffset)
                                                                        }
                                                                        val neighborTargets = computeReorderNeighborTargetOffsets(
                                                                            intervals = intervals,
                                                                            draggingIndex = startIndex,
                                                                            draggingOffset = currentClampedOffset,
                                                                            spacingPx = itemSpacingPx
                                                                        )
                                                                        var moved = false
                                                                        for (j in startList.indices) {
                                                                            if (j == startIndex) continue
                                                                            val targetOffset = neighborTargets[j]
                                                                            if (lastDisplaced[j] != targetOffset) {
                                                                                lastDisplaced[j] = targetOffset
                                                                                val neighborAnim = stationOffsetAnimFor(startList[j].stationNumber)
                                                                                coroutineScope.launch {
                                                                                    neighborAnim.animateTo(
                                                                                        targetValue = targetOffset,
                                                                                        animationSpec = REORDER_DISPLACE_SPRING
                                                                                    )
                                                                                }
                                                                                moved = true
                                                                            }
                                                                        }
                                                                        if (moved) {
                                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                        }
                                                                    }
                                                                }
                                                            } finally {
                                                                val releaseVelocityY = velocityTracker.calculateVelocity().y
                                                                val (targetIndex, settleOffset) = computeReorderSettleTarget(
                                                                    intervals = intervals,
                                                                    draggingIndex = startIndex,
                                                                    draggingOffset = currentClampedOffset
                                                                )
                                                                draggingStationNumber = null
                                                                coroutineScope.launch {
                                                                    rowOffsetAnim.animateTo(
                                                                        targetValue = settleOffset,
                                                                        animationSpec = REORDER_SETTLE_SPRING,
                                                                        initialVelocity = releaseVelocityY
                                                                    )
                                                                    if (targetIndex != startIndex &&
                                                                        startIndex in localRules.indices &&
                                                                        targetIndex in localRules.indices
                                                                    ) {
                                                                        val reordered = localRules.toMutableList()
                                                                        val movedItem = reordered.removeAt(startIndex)
                                                                        reordered.add(targetIndex, movedItem)
                                                                        for (entry in startList) {
                                                                            stationOffsetAnimFor(entry.stationNumber).snapTo(0f)
                                                                        }
                                                                        localRules = reordered
                                                                        settlingStationNumber = null
                                                                        if (reordered != latestPersistedRules) {
                                                                            latestOnReorderStations(reordered)
                                                                        }
                                                                    } else {
                                                                        for (entry in startList) {
                                                                            stationOffsetAnimFor(entry.stationNumber).snapTo(0f)
                                                                        }
                                                                        settlingStationNumber = null
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 11.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(4.dp)
                                                        .height(16.dp)
                                                        .background(accent, AppleCorners.PillShape)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = rule.displayName,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .background(actionIconBg, CircleShape)
                                                        .clip(CircleShape)
                                                        .appleBounceClick(pressedScale = 0.90f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            editingStationNumber = rule.stationNumber
                                                        }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Edit,
                                                        contentDescription = "编辑识别规则",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }

                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .background(deleteRed.copy(alpha = if (isDark) 0.16f else 0.10f), CircleShape)
                                                        .clip(CircleShape)
                                                        .appleBounceClick(pressedScale = 0.90f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            draggingStationNumber = null
                                                            settlingStationNumber = null
                                                            onDeleteStation(rule.stationNumber)
                                                        }
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.DeleteOutline,
                                                        contentDescription = "删除快递房",
                                                        tint = deleteRed,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (index < localRules.lastIndex && !isDragging) {
                                            AppleInsetDivider(startIndent = 30.dp, endIndent = 16.dp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSectionFooter(text = "长按并拖动条目可调整快递房显示顺序")
            }
        }

        // 4. 身份码/取件码（iOS Inset Grouped 无缝列表 + 统一系统绿开关，完整保留原长按拖拽弹簧动效）
        item(key = "identity_code_switches_card") {
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "身份码/取件码")

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    localIdentityOrder.forEachIndexed { index, type ->
                        key(type.name) {
                            val rowOffsetAnim = remember(type) { identityOffsetAnimFor(type) }
                            val isDragging = draggingIdentityType == type
                            val isElevated = isDragging || settlingIdentityType == type
                            val checked = settings.isIdentityCodeEnabled(type)
                            val dragScale by animateFloatAsState(
                                targetValue = if (isDragging) 1.022f else 1f,
                                animationSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = 460f
                                ),
                                label = "identity_drag_scale"
                            )
                            val dragBorderColor by animateColorAsState(
                                targetValue = if (isDragging) {
                                    type.primaryColor.copy(alpha = if (isDark) 0.50f else 0.36f)
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                label = "identity_drag_border"
                            )

                            val longPressDragModifier = Modifier.pointerInput(type) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val longPress = awaitLongPressOrCancellation(down.id)
                                        ?: return@awaitEachGesture
                                    longPress.consume()
                                    if (draggingIdentityType != null || settlingIdentityType != null) {
                                        return@awaitEachGesture
                                    }
                                    val startList = localIdentityOrder
                                    val startIndex = startList.indexOf(type)
                                    if (startIndex == -1) return@awaitEachGesture

                                    val intervals = startList.mapIndexed { idx, entry ->
                                        identityIntervals[entry] ?: ReorderItemInterval(
                                            start = idx * (54.dp.toPx() + itemSpacingPx),
                                            size = 54.dp.toPx()
                                        )
                                    }
                                    val draggedInterval = intervals[startIndex]
                                    val minOffset = intervals.first().start - draggedInterval.start
                                    val maxOffset = intervals.last().end - draggedInterval.end

                                    draggingIdentityType = type
                                    settlingIdentityType = type
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)

                                    val velocityTracker = VelocityTracker()
                                    velocityTracker.addPointerInputChange(longPress)
                                    var rawAccumulatedOffset = 0f
                                    var currentClampedOffset = 0f
                                    val lastDisplaced = MutableList(startList.size) { 0f }
                                    val pointerId = down.id

                                    try {
                                        while (true) {
                                            val event = awaitPointerEvent()
                                            val change = event.changes.firstOrNull { it.id == pointerId }
                                                ?: event.changes.firstOrNull()
                                                ?: break
                                            if (!change.pressed) {
                                                change.consume()
                                                break
                                            }
                                            val deltaY = change.positionChange().y
                                            change.consume()
                                            if (deltaY != 0f) {
                                                velocityTracker.addPointerInputChange(change)
                                                rawAccumulatedOffset += deltaY
                                                currentClampedOffset = clampReorderDragOffset(
                                                    rawOffset = rawAccumulatedOffset,
                                                    minOffset = minOffset,
                                                    maxOffset = maxOffset,
                                                    overdragLimitPx = overdragLimitPx
                                                )
                                                coroutineScope.launch {
                                                    rowOffsetAnim.snapTo(currentClampedOffset)
                                                }
                                                val neighborTargets = computeReorderNeighborTargetOffsets(
                                                    intervals = intervals,
                                                    draggingIndex = startIndex,
                                                    draggingOffset = currentClampedOffset,
                                                    spacingPx = itemSpacingPx
                                                )
                                                var moved = false
                                                for (j in startList.indices) {
                                                    if (j == startIndex) continue
                                                    val targetOffset = neighborTargets[j]
                                                    if (lastDisplaced[j] != targetOffset) {
                                                        lastDisplaced[j] = targetOffset
                                                        val neighborAnim = identityOffsetAnimFor(startList[j])
                                                        coroutineScope.launch {
                                                            neighborAnim.animateTo(
                                                                targetValue = targetOffset,
                                                                animationSpec = REORDER_DISPLACE_SPRING
                                                            )
                                                        }
                                                        moved = true
                                                    }
                                                }
                                                if (moved) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            }
                                        }
                                    } finally {
                                        val releaseVelocityY = velocityTracker.calculateVelocity().y
                                        val (targetIndex, settleOffset) = computeReorderSettleTarget(
                                            intervals = intervals,
                                            draggingIndex = startIndex,
                                            draggingOffset = currentClampedOffset
                                        )
                                        draggingIdentityType = null
                                        coroutineScope.launch {
                                            rowOffsetAnim.animateTo(
                                                targetValue = settleOffset,
                                                animationSpec = REORDER_SETTLE_SPRING,
                                                initialVelocity = releaseVelocityY
                                            )
                                            if (targetIndex != startIndex &&
                                                startIndex in localIdentityOrder.indices &&
                                                targetIndex in localIdentityOrder.indices
                                            ) {
                                                val reordered = localIdentityOrder.toMutableList()
                                                val movedItem = reordered.removeAt(startIndex)
                                                reordered.add(targetIndex, movedItem)
                                                for (entry in startList) {
                                                    identityOffsetAnimFor(entry).snapTo(0f)
                                                }
                                                localIdentityOrder = reordered
                                                settlingIdentityType = null
                                                if (reordered != latestPersistedIdentityOrder) {
                                                    latestOnReorderIdentityCodes(reordered)
                                                }
                                            } else {
                                                for (entry in startList) {
                                                    identityOffsetAnimFor(entry).snapTo(0f)
                                                }
                                                settlingIdentityType = null
                                            }
                                        }
                                    }
                                }
                            }

                            IdentitySwitchRow(
                                type = type,
                                checked = checked,
                                isDragging = isDragging,
                                dragBorderColor = dragBorderColor,
                                showDivider = index < localIdentityOrder.lastIndex && !isDragging,
                                longPressDragModifier = longPressDragModifier,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    when (type) {
                                        IdentityCodeType.CAINIAO_APP -> onToggleCainiaoAppBanner(enabled)
                                        IdentityCodeType.CAINIAO -> onToggleCainiaoBanner(enabled)
                                        IdentityCodeType.TAOBAO -> onToggleTaobaoBanner(enabled)
                                        IdentityCodeType.PINDUODUO -> onTogglePinduoduoBanner(enabled)
                                        IdentityCodeType.JD -> onToggleJdBanner(enabled)
                                        IdentityCodeType.DOUYIN -> onToggleDouyinBanner(enabled)
                                    }
                                },
                                modifier = Modifier
                                    .zIndex(if (isElevated) 2f else 0f)
                                    .onGloballyPositioned { coords ->
                                        if (!isIdentityReorderActive && coords.size.height > 0) {
                                            identityIntervals[type] = ReorderItemInterval(
                                                start = coords.positionInParent().y,
                                                size = coords.size.height.toFloat()
                                            )
                                        }
                                    }
                                    .graphicsLayer {
                                        translationY = rowOffsetAnim.value
                                        scaleX = dragScale
                                        scaleY = dragScale
                                    }
                            )
                        }
                    }
                }

                SettingsSectionFooter(text = "长按并拖动条目可调整首页与桌面小组件展示顺序")
            }
        }

        // 5. 检查更新（iOS Inset Grouped 双渠道合并分组）
        item(key = "check_update_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "检查更新")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    SettingsActionRow(
                        icon = Icons.Rounded.SystemUpdateAlt,
                        iconColor = blueAccent,
                        title = "GitHub Release",
                        subtitle = null,
                        trailingText = null,
                        isExternalLink = true,
                        showDivider = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (!openUrlInDefaultBrowser(context, GITHUB_RELEASES_URL)) {
                                onFeedbackMessage("未检测到可用浏览器")
                            }
                        }
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.CloudDownload,
                        iconColor = statusGreen,
                        title = "蓝奏云",
                        subtitle = null,
                        trailingText = "密码 $LANZOU_PASSWORD",
                        isExternalLink = true,
                        showDivider = false,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("蓝奏云密码", LANZOU_PASSWORD))
                            if (openUrlInDefaultBrowser(context, LANZOU_UPDATE_URL)) {
                                onFeedbackMessage("已复制密码 $LANZOU_PASSWORD，正在打开蓝奏云")
                            } else {
                                onFeedbackMessage("已复制密码 $LANZOU_PASSWORD，未检测到浏览器")
                            }
                        }
                    )
                }
            }
        }

        // 6. 关于与支持（iOS Inset Grouped 合并分组）
        item(key = "about_and_support_card") {
            val aboutAccent = if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)
            val supportAccent = if (isDark) Color(0xFFFF375F) else Color(0xFFFF2D55)
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "关于与支持")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    SettingsActionRow(
                        icon = Icons.Rounded.Code,
                        iconColor = aboutAccent,
                        title = "关于",
                        subtitle = "GitHub 开源项目",
                        trailingText = "v$appVersionName",
                        isExternalLink = true,
                        showDivider = true,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (!openUrlInDefaultBrowser(context, GITHUB_REPO_URL)) {
                                onFeedbackMessage("未检测到可用浏览器")
                            }
                        }
                    )
                    SettingsActionRow(
                        icon = Icons.Rounded.Favorite,
                        iconColor = supportAccent,
                        title = "支持开发者",
                        subtitle = "扫码领红包，支持开发者",
                        trailingText = null,
                        isExternalLink = false,
                        showDivider = false,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showSupportPosterDialog = true
                        }
                    )
                }
            }
        }
    }

    // 快递房识别规则编辑弹窗
    val activeEditingRule = editingStationNumber?.let { num ->
        settings.stationRules.firstOrNull { it.stationNumber == num }
    }
    if (activeEditingRule != null) {
        EditStationRuleDialog(
            rule = activeEditingRule,
            onDismiss = { editingStationNumber = null },
            onAddKeyword = { newKw ->
                onAddStationKeyword(activeEditingRule.stationNumber, newKw)
            },
            onRemoveKeyword = { kw ->
                onRemoveStationKeyword(activeEditingRule.stationNumber, kw)
            },
            onSaveRuleInfo = { newName, newBadgeNum, pendingKw ->
                onUpdateStationRuleInfo(
                    activeEditingRule.stationNumber,
                    newName,
                    newBadgeNum,
                    activeEditingRule.keywords,
                    pendingKw
                )
            }
        )
    }

    // 添加新快递房弹窗
    if (showAddStationDialog) {
        AddNewStationDialog(
            onDismiss = { showAddStationDialog = false },
            onConfirm = { name, badgeNum, keywords ->
                onAddStation(name, badgeNum, keywords)
                showAddStationDialog = false
            }
        )
    }

    // 导入识别规则口令弹窗
    if (showImportRulesDialog) {
        ImportStationRulesDialog(
            onDismiss = { showImportRulesDialog = false },
            onImport = { tokenText ->
                onImportStationRules(tokenText)
                showImportRulesDialog = false
            },
            onFeedbackMessage = onFeedbackMessage
        )
    }

    // 支持弹窗（支付宝扫码领红包海报）
    if (showSupportPosterDialog) {
        SupportPosterDialog(
            onDismiss = { showSupportPosterDialog = false },
            onFeedbackMessage = onFeedbackMessage
        )
    }

    // 识别规则模拟测试弹窗（实时离线预览提取结果与命中关键词）
    if (showRuleTestDialog) {
        RuleMatchTestDialog(
            stationRules = settings.stationRules,
            onDismiss = { showRuleTestDialog = false },
            onFeedbackMessage = onFeedbackMessage
        )
    }

    // 重置默认识别规则确认弹窗（防止误触直接清空自定义配置）
    if (showResetRulesConfirmDialog) {
        ResetStationRulesConfirmDialog(
            onDismiss = { showResetRulesConfirmDialog = false },
            onConfirmReset = {
                showResetRulesConfirmDialog = false
                onResetStationRules()
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(
    title: String,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 6.dp, bottom = 7.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            softWrap = false,
            maxLines = 1
        )
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
private fun SettingsSectionFooter(
    text: String
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 7.dp)
    )
}

@Composable
private fun AppleSettingsIconBadge(
    icon: ImageVector,
    containerColor: Color
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(28.dp)
            .background(containerColor, AppleCorners.MicroElementShape)
            .clip(AppleCorners.MicroElementShape)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconColor: Color,
    title: String,
    subtitle: String?,
    trailingText: String?,
    isExternalLink: Boolean,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f, onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 13.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                AppleSettingsIconBadge(
                    icon = icon,
                    containerColor = iconColor
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!trailingText.isNullOrBlank()) {
                    Text(
                        text = trailingText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = false,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Icon(
                    imageVector = if (isExternalLink) {
                        Icons.AutoMirrored.Rounded.OpenInNew
                    } else {
                        Icons.AutoMirrored.Rounded.ArrowForwardIos
                    },
                    contentDescription = if (isExternalLink) "在默认浏览器打开 $title" else "打开 $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(if (isExternalLink) 15.dp else 13.dp)
                )
            }
        }
        if (showDivider) {
            AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
        }
    }
}

private fun openUrlInDefaultBrowser(
    context: Context,
    url: String
): Boolean {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }
}

@Composable
private fun PermissionStatusCard(
    title: String,
    subtitle: String,
    accentColor: Color,
    buttonText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            AppleSettingsIconBadge(
                icon = Icons.Rounded.Security,
                containerColor = accentColor
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primary, AppleCorners.PillShape)
                .clip(AppleCorners.PillShape)
                .appleBounceClick(pressedScale = 0.93f, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(
                text = buttonText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                softWrap = false,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun IdentitySwitchRow(
    type: IdentityCodeType,
    checked: Boolean,
    isDragging: Boolean,
    dragBorderColor: Color,
    showDivider: Boolean,
    longPressDragModifier: Modifier,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val draggedRowBg = if (isDark) Color(0xFF2C2C2E) else Color(0xFFFFFFFF)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (isDragging) {
                    Modifier
                        .background(draggedRowBg, AppleCorners.InnerCardShape)
                        .border(1.dp, dragBorderColor, AppleCorners.InnerCardShape)
                        .clip(AppleCorners.InnerCardShape)
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                    onCheckedChange(!checked)
                }
                .then(longPressDragModifier)
                .padding(horizontal = 16.dp, vertical = 11.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                AppBrandIcon(
                    type = type,
                    size = 30.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = type.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 遵循 Apple HIG Toggles › Mobile：统一使用 iOS 系统绿开关，不随品牌色变五彩开关
            LiquidSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
        if (showDivider) {
            AppleInsetDivider(startIndent = 58.dp, endIndent = 16.dp)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditStationRuleDialog(
    rule: StationRule,
    onDismiss: () -> Unit,
    onAddKeyword: (String) -> Unit,
    onRemoveKeyword: (String) -> Unit,
    onSaveRuleInfo: (newName: String, badgeNumber: Int?, pendingNewKeyword: String) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    var displayName by remember(rule.stationNumber) { mutableStateOf(rule.displayName) }
    var newKeyword by remember(rule.stationNumber) { mutableStateOf("") }

    val accent = stationAccentColor(rule.stationNumber, isDark)

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "配置识别规则",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(18) },
                label = { Text("快递房显示名称") },
                singleLine = true,
                shape = RoundedCornerShape(AppleCorners.InnerCard),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = newKeyword,
                onValueChange = { newKeyword = it.take(20) },
                label = { Text("新增匹配关键词", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                trailingIcon = {
                    if (newKeyword.isNotBlank()) {
                        TextButton(
                            onClick = {
                                onAddKeyword(newKeyword.trim())
                                newKeyword = ""
                            },
                            shape = AppleCorners.SmallElementShape
                        ) {
                            Text("添加", fontWeight = FontWeight.Bold, softWrap = false, maxLines = 1)
                        }
                    }
                },
                shape = RoundedCornerShape(AppleCorners.InnerCard),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "当前匹配关键词",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                softWrap = false,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp, max = 160.dp)
                    .background(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.08f else 0.05f),
                        shape = AppleCorners.InnerCardShape
                    )
                    .border(
                        width = 0.7.dp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.10f else 0.06f),
                        shape = AppleCorners.InnerCardShape
                    )
                    .clip(AppleCorners.InnerCardShape)
                    .padding(12.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                if (rule.keywords.isEmpty()) {
                    Text(
                        text = "暂无匹配关键词",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rule.keywords.forEach { kw ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(AppleCorners.PillShape)
                                    .background(accent.copy(alpha = if (isDark) 0.20f else 0.12f))
                                    .padding(start = 11.dp, end = 7.dp, top = 5.dp, bottom = 5.dp)
                            ) {
                                Text(
                                    text = kw,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "删除关键词 $kw",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clip(CircleShape)
                                        .clickable { onRemoveKeyword(kw) }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = { dismiss() },
                    shape = AppleCorners.InnerCardShape
                ) {
                    Text("取消", softWrap = false, maxLines = 1)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    onClick = {
                        val finalName = displayName.trim().ifEmpty { rule.displayName }
                        dismiss { onSaveRuleInfo(finalName, null, newKeyword.trim()) }
                    },
                    shape = AppleCorners.InnerCardShape
                ) {
                    Text("保存", fontWeight = FontWeight.Bold, softWrap = false, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun AddNewStationDialog(
    onDismiss: () -> Unit,
    onConfirm: (displayName: String, badgeNumber: Int?, keywords: List<String>) -> Unit
) {
    var displayName by remember { mutableStateOf("") }
    var keywordsText by remember { mutableStateOf("") }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "添加快递房",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(18) },
                label = { Text("快递房名称") },
                singleLine = true,
                shape = RoundedCornerShape(AppleCorners.InnerCard),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = keywordsText,
                onValueChange = { keywordsText = it },
                label = { Text("匹配关键词（留空使用默认）", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                placeholder = { Text("多个词用空格或逗号分隔", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                singleLine = true,
                shape = RoundedCornerShape(AppleCorners.InnerCard),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = { dismiss() },
                    shape = AppleCorners.InnerCardShape
                ) {
                    Text("取消", softWrap = false, maxLines = 1)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    onClick = {
                        val kws = keywordsText
                            .split(Regex("""[、,，/\s]+"""))
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        dismiss { onConfirm(displayName.trim(), null, kws) }
                    },
                    shape = AppleCorners.InnerCardShape
                ) {
                    Text("添加", fontWeight = FontWeight.Bold, softWrap = false, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun ResetStationRulesConfirmDialog(
    onDismiss: () -> Unit,
    onConfirmReset: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "恢复默认识别规则？",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "将恢复为默认 1～8 号快递房规则\n当前自定义名称与关键词将被覆盖",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = { dismiss() },
                    shape = AppleCorners.InnerCardShape
                ) {
                    Text("取消", softWrap = false, maxLines = 1)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    onClick = { dismiss { onConfirmReset() } },
                    colors = ButtonDefaults.buttonColors(containerColor = deleteRed),
                    shape = AppleCorners.InnerCardShape
                ) {
                    Text(
                        text = "确认重置",
                        fontWeight = FontWeight.Bold,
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
private fun ImportStationRulesDialog(
    onDismiss: () -> Unit,
    onImport: (String) -> Unit,
    onFeedbackMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var inputToken by remember { mutableStateOf("") }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "导入识别规则",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )

                TextButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clip = clipboard?.primaryClip
                        val clipText = if (clip != null && clip.itemCount > 0) {
                            clip.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        } else {
                            ""
                        }
                        if (clipText.isNotBlank()) {
                            inputToken = clipText
                        } else {
                            onFeedbackMessage("剪贴板暂无内容")
                        }
                    },
                    shape = AppleCorners.SmallElementShape
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("粘贴剪贴板", fontWeight = FontWeight.Bold, softWrap = false, maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = inputToken,
                onValueChange = { inputToken = it },
                placeholder = { Text("在此粘贴【取件码识别规则】口令...") },
                minLines = 4,
                maxLines = 6,
                shape = RoundedCornerShape(AppleCorners.InnerCard),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(
                    onClick = { dismiss() },
                    shape = AppleCorners.InnerCardShape
                ) {
                    Text("取消", softWrap = false, maxLines = 1)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    enabled = inputToken.isNotBlank(),
                    onClick = { dismiss { onImport(inputToken) } },
                    shape = AppleCorners.InnerCardShape
                ) {
                    Text("导入规则", fontWeight = FontWeight.Bold, softWrap = false, maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RuleMatchTestDialog(
    stationRules: List<StationRule>,
    onDismiss: () -> Unit,
    onFeedbackMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val statusRed = if (isDark) AppleRedDark else AppleRedLight
    var sampleText by remember { mutableStateOf("") }

    val diagnostic = remember(sampleText, stationRules) {
        PickupMessageParser.diagnose(sampleText, stationRules)
    }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "识别规则模拟测试",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )

                TextButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val clip = clipboard?.primaryClip
                        val clipText = if (clip != null && clip.itemCount > 0) {
                            clip.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                        } else {
                            ""
                        }
                        if (clipText.isNotBlank()) {
                            sampleText = clipText
                        } else {
                            onFeedbackMessage("剪贴板暂无内容")
                        }
                    },
                    shape = AppleCorners.SmallElementShape
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("粘贴短信", fontWeight = FontWeight.Bold, softWrap = false, maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = sampleText,
                onValueChange = { sampleText = it },
                placeholder = { Text("粘贴任意快递短信，实时测试取件码提取与快递房归类...") },
                minLines = 3,
                maxLines = 5,
                shape = RoundedCornerShape(AppleCorners.InnerCard),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            val resultAccent = when {
                diagnostic.status == ParseDiagnoseStatus.EMPTY_INPUT -> MaterialTheme.colorScheme.primary
                diagnostic.status == ParseDiagnoseStatus.MATCHED && diagnostic.stationNumber > 0 ->
                    stationAccentColor(diagnostic.stationNumber, isDark)
                diagnostic.status == ParseDiagnoseStatus.MATCHED -> statusAmber
                else -> statusRed
            }
            val statusBadgeText = when {
                diagnostic.status == ParseDiagnoseStatus.EMPTY_INPUT -> "等待输入"
                diagnostic.status == ParseDiagnoseStatus.MATCHED && diagnostic.stationNumber > 0 -> "识别成功"
                diagnostic.status == ParseDiagnoseStatus.MATCHED -> "待分类"
                else -> "未识别"
            }
            val statusBadgeColor = when {
                diagnostic.status == ParseDiagnoseStatus.EMPTY_INPUT -> MaterialTheme.colorScheme.onSurfaceVariant
                diagnostic.status == ParseDiagnoseStatus.MATCHED && diagnostic.stationNumber > 0 -> statusGreen
                diagnostic.status == ParseDiagnoseStatus.MATCHED -> statusAmber
                else -> statusRed
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlassInnerCard(
                        cornerRadius = AppleCorners.InnerCard,
                        accentTint = if (diagnostic.status == ParseDiagnoseStatus.EMPTY_INPUT) {
                            Color.Transparent
                        } else {
                            resultAccent
                        }
                    )
                    .padding(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "测试结果",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .background(statusBadgeColor.copy(alpha = 0.14f), AppleCorners.PillShape)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = statusBadgeText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = statusBadgeColor,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = diagnostic.reasonText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (diagnostic.status == ParseDiagnoseStatus.MATCHED) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "归属快递房",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            softWrap = false,
                            maxLines = 1
                        )
                        Box(
                            modifier = Modifier
                                .background(resultAccent.copy(alpha = 0.14f), AppleCorners.SmallElementShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = diagnostic.stationDisplayName,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = resultAccent,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        diagnostic.codes.forEach { code ->
                            Box(
                                modifier = Modifier
                                    .background(
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.10f else 0.06f),
                                        shape = AppleCorners.SmallElementShape
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = code,
                                    style = PickupCodeMonospaceStyle.copy(fontSize = 15.sp),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (diagnostic.productName.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "识别商品：${diagnostic.productName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (diagnostic.suggestedKeywords.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "建议可添加到规则的关键词：${diagnostic.suggestedKeywords.joinToString("、")}",
                            style = MaterialTheme.typography.labelMedium,
                            color = statusAmber
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (sampleText.isNotEmpty()) {
                    TextButton(
                        onClick = { sampleText = "" },
                        shape = AppleCorners.InnerCardShape
                    ) {
                        Text("清空", softWrap = false, maxLines = 1)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Button(
                    onClick = { dismiss() },
                    shape = AppleCorners.InnerCardShape
                ) {
                    Text("完成", fontWeight = FontWeight.Bold, softWrap = false, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SupportPosterDialog(
    onDismiss: () -> Unit,
    onFeedbackMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isDark = isSystemInDarkTheme()
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val configuration = LocalConfiguration.current
    val maxPosterHeight = remember(configuration.screenHeightDp) {
        (configuration.screenHeightDp * 0.56f).dp.coerceIn(280.dp, 460.dp)
    }
    var isSaving by remember { mutableStateOf(false) }
    var saveSucceeded by remember { mutableStateOf(false) }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "支持",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )

                IconButton(
                    onClick = { dismiss() },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "关闭",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxPosterHeight)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_support_alipay),
                    contentDescription = "支付宝扫码领红包",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .aspectRatio(705f / 1024f)
                        .clipAppleContinuous(AppleCorners.InnerCard)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            val saveBtnBg by animateColorAsState(
                targetValue = if (saveSucceeded) {
                    statusGreen.copy(alpha = 0.16f)
                } else {
                    MaterialTheme.colorScheme.primary
                },
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                label = "support_save_btn_bg"
            )
            val saveBtnFg by animateColorAsState(
                targetValue = if (saveSucceeded) statusGreen else Color.White,
                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                label = "support_save_btn_fg"
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = saveBtnBg, shape = AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
                    .appleBounceClick(enabled = !isSaving, pressedScale = 0.97f) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isSaving = true
                        scope.launch {
                            val saved = saveSupportPosterToGallery(context)
                            isSaving = false
                            saveSucceeded = saved
                            onFeedbackMessage(
                                if (saved) "已保存到相册，可打开支付宝扫一扫" else "保存失败，请截图后在支付宝扫码"
                            )
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Icon(
                    imageVector = if (saveSucceeded) Icons.Rounded.Check else Icons.Rounded.Download,
                    contentDescription = null,
                    tint = saveBtnFg,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        isSaving -> "正在保存..."
                        saveSucceeded -> "已保存 · 可打开支付宝扫码"
                        else -> "保存图片到相册"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = saveBtnFg,
                    softWrap = false,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private suspend fun saveSupportPosterToGallery(context: Context): Boolean =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val fileName = "pickupcode_support_${System.currentTimeMillis()}.jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/取件码")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext false
        var committed = false
        try {
            val wrote = resolver.openOutputStream(uri)?.use { out ->
                val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.img_support_alipay)
                    ?: return@use false
                try {
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 98, out)
                } finally {
                    bitmap.recycle()
                }
            } ?: false
            if (!wrote) return@withContext false

            val doneValues = ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
            }
            resolver.update(uri, doneValues, null, null)
            committed = true
            true
        } catch (_: Exception) {
            false
        } finally {
            if (!committed) {
                runCatching { resolver.delete(uri, null, null) }
            }
        }
    }
