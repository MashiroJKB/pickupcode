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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.RestartAlt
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
            info.versionName.orEmpty().ifBlank { "3.4.1" }
        } catch (_: Exception) {
            "3.4.1"
        }
    }

    var editingStationNumber by remember { mutableStateOf<Int?>(null) }
    var showAddStationDialog by remember { mutableStateOf(false) }
    var showImportRulesDialog by remember { mutableStateOf(false) }
    var showRuleTestDialog by remember { mutableStateOf(false) }
    var showResetRulesConfirmDialog by remember { mutableStateOf(false) }
    var showSupportPosterDialog by remember { mutableStateOf(false) }

    val itemSpacingPx = remember(density) { with(density) { 9.dp.toPx() } }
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
            top = statusBarTop + 12.dp,
            bottom = 112.dp + navBarBottom
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 顶部栏：与首页「取件码」标题层级与基线 1:1 对齐（返回/切换由底部悬浮液态玻璃底栏统一承接）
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
                        .height(40.dp)
                ) {
                    Text(
                        text = "设置",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        softWrap = false,
                        maxLines = 1
                    )
                }
                Text(
                    text = "自定义首页布局、识别规则与快捷入口",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        // 0. 取件码排序方式（位于设置界面最顶上：名称（A~Z）、到站时间、手动排序）
        item(key = "pickup_sort_mode_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            val sortOptions = remember { PickupSortMode.entries.map { it.displayName } }
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    .padding(18.dp)
            ) {
                Text(
                    text = "取件码排序方式",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(12.dp))

                LiquidSegmentedControl(
                    options = sortOptions,
                    selectedIndex = PickupSortMode.entries.indexOf(settings.pickupSortMode),
                    onSelectIndex = { idx ->
                        PickupSortMode.entries.getOrNull(idx)?.let(onSelectPickupSortMode)
                    },
                    accentColor = blueAccent
                )

                AnimatedVisibility(
                    visible = settings.pickupSortMode == PickupSortMode.MANUAL,
                    enter = expandVertically(
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                    ) + fadeIn(animationSpec = tween(durationMillis = 160)),
                    exit = shrinkVertically(
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(durationMillis = 110))
                ) {
                    Text(
                        text = "可在首页按住取件码左侧手柄上下拖动排序",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }
        }

        // 1. 首页布局排序卡片（长按拖动调整身份码、取件码区域、历史包裹上下顺序）
        item(key = "home_layout_order_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    .padding(18.dp)
            ) {
                Text(
                    text = "首页布局排序",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )

                Text(
                    text = "按住左侧手柄上下拖动可调整首页各区域展示顺序",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp, bottom = 12.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    localHomeSections.forEach { sectionType ->
                        key(sectionType.key) {
                            val rowOffsetAnim = remember(sectionType) { homeSectionOffsetAnimFor(sectionType) }
                            val isDragging = draggingHomeSection == sectionType
                            val isElevated = isDragging || settlingHomeSection == sectionType
                            val sectionAccent = when (sectionType) {
                                HomeSectionType.IDENTITY_CODES -> blueAccent
                                HomeSectionType.PICKUP_LIST -> statusAmber
                                HomeSectionType.HISTORY_PACKAGES -> statusGreen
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

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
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
                                    .liquidGlassInnerCard(
                                        cornerRadius = AppleCorners.InnerCard,
                                        accentTint = sectionAccent
                                    )
                                    .border(
                                        width = if (isDragging) 1.2.dp else 0.dp,
                                        color = dragBorderColor,
                                        shape = AppleCorners.InnerCardShape
                                    )
                                    .padding(start = 10.dp, end = 14.dp, top = 12.dp, bottom = 12.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isDragging) sectionAccent.copy(alpha = 0.14f) else Color.Transparent
                                        )
                                        .pointerInput(sectionType) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                down.consume()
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
                                                velocityTracker.addPointerInputChange(down)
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
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = "按住手柄拖动排序",
                                        tint = if (isDragging) sectionAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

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
                        }
                    }
                }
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

        // 3. 识别规则（支持按住并拖动排序，前缀 ①② 等与实心圆可在笔图标弹窗内自定义）
        item(key = "station_rules_card") {
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "识别规则",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.13f),
                                    shape = AppleCorners.PillShape
                                )
                                .border(
                                    width = 0.75.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.30f else 0.22f),
                                    shape = AppleCorners.PillShape
                                )
                                .clip(AppleCorners.PillShape)
                                .appleBounceClick(pressedScale = 0.94f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showAddStationDialog = true
                                }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "添加快递房",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "添加快递房",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary,
                                softWrap = false,
                                maxLines = 1
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.10f else 0.06f),
                                    shape = AppleCorners.PillShape
                                )
                                .border(
                                    width = 0.75.dp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.14f else 0.09f),
                                    shape = AppleCorners.PillShape
                                )
                                .clip(AppleCorners.PillShape)
                                .appleBounceClick(pressedScale = 0.94f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showResetRulesConfirmDialog = true
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "重置默认",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "重置",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 识别规则模拟测试 / 一键导出 / 导入口令三联操作栏
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.10f),
                                shape = AppleCorners.SmallElementShape
                            )
                            .border(
                                width = 0.75.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.28f else 0.20f),
                                shape = AppleCorners.SmallElementShape
                            )
                            .clip(AppleCorners.SmallElementShape)
                            .appleBounceClick(pressedScale = 0.96f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showRuleTestDialog = true
                            }
                            .padding(vertical = 9.dp)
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
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            softWrap = false,
                            maxLines = 1
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.08f else 0.05f),
                                shape = AppleCorners.SmallElementShape
                            )
                            .border(
                                width = 0.75.dp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.12f else 0.08f),
                                shape = AppleCorners.SmallElementShape
                            )
                            .clip(AppleCorners.SmallElementShape)
                            .appleBounceClick(pressedScale = 0.96f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onExportStationRules()
                            }
                            .padding(vertical = 9.dp)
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
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            softWrap = false,
                            maxLines = 1
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .background(
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.08f else 0.05f),
                                shape = AppleCorners.SmallElementShape
                            )
                            .border(
                                width = 0.75.dp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.12f else 0.08f),
                                shape = AppleCorners.SmallElementShape
                            )
                            .clip(AppleCorners.SmallElementShape)
                            .appleBounceClick(pressedScale = 0.96f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showImportRulesDialog = true
                            }
                            .padding(vertical = 9.dp)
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
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (localRules.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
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
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    localRules.forEach { rule ->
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

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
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
                                    .liquidGlassInnerCard(
                                        cornerRadius = AppleCorners.InnerCard,
                                        accentTint = accent
                                    )
                                    .border(
                                        width = if (isDragging) 1.2.dp else 0.dp,
                                        color = dragBorderColor,
                                        shape = AppleCorners.InnerCardShape
                                    )
                                    .padding(
                                        start = if (localRules.size > 1) 10.dp else 14.dp,
                                        end = 14.dp,
                                        top = 12.dp,
                                        bottom = 12.dp
                                    )
                            ) {
                                // 最左侧独立弹簧拖拽手柄（与首页手动排序同源，按住即拖且绝不误触编辑/删除）
                                if (localRules.size > 1) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isDragging) accent.copy(alpha = 0.14f) else Color.Transparent
                                            )
                                            .pointerInput(rule.stationNumber) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    down.consume()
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
                                                    velocityTracker.addPointerInputChange(down)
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
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DragHandle,
                                            contentDescription = "按住手柄拖动排序",
                                            tint = if (isDragging) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                }

                                Text(
                                    text = rule.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // 圆形笔图标按钮
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.14f))
                                            .appleBounceClick(pressedScale = 0.90f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                editingStationNumber = rule.stationNumber
                                            }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = "编辑识别规则",
                                            tint = accent,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }

                                    // 圆形删除按钮
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(deleteRed.copy(alpha = 0.12f))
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
                        }
                    }
                }
                }
            }
        }

        // 4. 身份码/取件码卡片（支持按住左侧手柄拖动自定义展示顺序，同步生效于首页与桌面小组件）
        item(key = "identity_code_switches_card") {
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    .padding(18.dp)
            ) {
                Text(
                    text = "身份码/取件码",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )

                Text(
                    text = "按住左侧手柄上下拖动可调整展示顺序",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 3.dp, bottom = 12.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    localIdentityOrder.forEach { type ->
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

                            val dragHandleModifier = Modifier.pointerInput(type) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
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
                                    velocityTracker.addPointerInputChange(down)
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
                                dragHandleModifier = dragHandleModifier,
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
            }
        }

        // 5. 关于（版本号 + GitHub 开源入口，不展示具体 URL，点击调用默认浏览器打开）
        item(key = "about_card") {
            SettingsLinkCard(
                badgeAccent = MaterialTheme.colorScheme.primary,
                title = "关于",
                badgeText = "v$appVersionName",
                subtitle = "GitHub 开源项目",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (!openUrlInDefaultBrowser(context, GITHUB_REPO_URL)) {
                        onFeedbackMessage("未检测到可用浏览器")
                    }
                },
                modifier = Modifier.animateItem()
            )
        }

        // 6. 检查更新（提供 GitHub Release 与蓝奏云双渠道，不展示具体 URL，点击调用默认浏览器打开）
        item(key = "check_update_card") {
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    .padding(18.dp)
            ) {
                Text(
                    text = "检查更新",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )

                Spacer(modifier = Modifier.height(12.dp))

                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    UpdateChannelRow(
                        title = "GitHub Release",
                        badgeText = null,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (!openUrlInDefaultBrowser(context, GITHUB_RELEASES_URL)) {
                                onFeedbackMessage("未检测到可用浏览器")
                            }
                        }
                    )

                    UpdateChannelRow(
                        title = "蓝奏云",
                        badgeText = "密码 $LANZOU_PASSWORD",
                        accentColor = statusGreen,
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

        // 7. 支持（点击居中弹出支付宝扫码领红包海报）
        item(key = "support_card") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
                    .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                    .appleBounceClick(pressedScale = 0.982f, highlightAlpha = 0.08f) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showSupportPosterDialog = true
                    }
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "支持",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "扫码领红包，支持开发者",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                    contentDescription = "打开支持页面",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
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
private fun SettingsLinkCard(
    badgeAccent: Color,
    title: String,
    badgeText: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
            .appleBounceClick(pressedScale = 0.982f, highlightAlpha = 0.08f, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(AppleCorners.PillShape)
                        .background(badgeAccent.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeAccent,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = "在默认浏览器打开",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
private fun UpdateChannelRow(
    title: String,
    badgeText: String?,
    accentColor: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlassInnerCard(
                cornerRadius = AppleCorners.InnerCard,
                accentTint = accentColor
            )
            .appleBounceClick(pressedScale = 0.975f, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 13.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!badgeText.isNullOrBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(AppleCorners.PillShape)
                        .background(accentColor.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = "在默认浏览器打开 $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(17.dp)
        )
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
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .clip(AppleCorners.PillShape)
                .background(accentColor.copy(alpha = 0.16f))
                .border(0.8.dp, accentColor.copy(alpha = 0.4f), AppleCorners.PillShape)
                .appleBounceClick(pressedScale = 0.93f, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = buttonText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = accentColor,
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
    dragHandleModifier: Modifier,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .liquidGlassInnerCard(
                cornerRadius = AppleCorners.InnerCard,
                accentTint = if (checked) type.primaryColor else Color.Unspecified
            )
            .border(
                width = if (isDragging) 1.2.dp else 0.dp,
                color = dragBorderColor,
                shape = AppleCorners.InnerCardShape
            )
            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.06f) {
                onCheckedChange(!checked)
            }
            .padding(start = 10.dp, end = 14.dp, top = 11.dp, bottom = 11.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = dragHandleModifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (isDragging) type.primaryColor.copy(alpha = 0.14f) else Color.Transparent
                    )
            ) {
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = "按住手柄拖动排序",
                    tint = if (isDragging) type.primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            AppBrandIcon(
                type = type,
                size = 32.dp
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

        LiquidSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            checkedTrackColor = type.primaryColor
        )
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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/取件码")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return@withContext false
        var committed = false
        try {
            val wrote = resolver.openOutputStream(uri)?.use { out ->
                val rawCopied = runCatching {
                    context.resources.openRawResource(R.drawable.img_support_alipay).use { input ->
                        input.copyTo(out)
                    }
                    true
                }.getOrDefault(false)
                if (!rawCopied) {
                    val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.img_support_alipay)
                        ?: return@use false
                    try {
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 96, out)
                    } finally {
                        bitmap.recycle()
                    }
                } else {
                    true
                }
            } ?: false
            if (!wrote) return@withContext false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val doneValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, doneValues, null, null)
            }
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
