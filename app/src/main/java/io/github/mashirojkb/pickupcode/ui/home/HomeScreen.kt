package io.github.mashirojkb.pickupcode.ui.home

import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.data.local.HomeSectionType
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.CustomSubLocationRule
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeBannersSection
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.LocalListRowResizing
import io.github.mashirojkb.pickupcode.ui.components.RollingCounterText
import io.github.mashirojkb.pickupcode.ui.components.NewYearClearConfettiBurst
import io.github.mashirojkb.pickupcode.ui.components.NewYearStarfieldBackground
import io.github.mashirojkb.pickupcode.ui.components.STATION_COLLAPSE_SPRING
import io.github.mashirojkb.pickupcode.ui.components.STATION_EXPAND_SPRING
import io.github.mashirojkb.pickupcode.ui.components.STATION_TRIANGLE_SPRING
import io.github.mashirojkb.pickupcode.ui.components.StationGroupCard
import io.github.mashirojkb.pickupcode.ui.components.TrackListRowResizing
import io.github.mashirojkb.pickupcode.ui.components.rememberListRowResizingState
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.materialFadeThrough
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenButtonDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenTextLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeTextLight
import io.github.mashirojkb.pickupcode.ui.theme.LocalElderMode
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleIconSquircle
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.ui.theme.rememberReducedMotionEnabled
import io.github.mashirojkb.pickupcode.util.AppLanguage
import io.github.mashirojkb.pickupcode.util.LocalAppLanguage
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class StationGroupSection(
    val stationNumber: Int,
    val badgeNumber: Int?,
    val displayName: String,
    val items: List<PickupItemEntity>,
    val subLocationsByItemId: Map<Long, String> = emptyMap()
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    items: List<PickupItemEntity>,
    stationRules: List<StationRule>,
    pickupSortMode: PickupSortMode = PickupSortMode.NAME_ASC,
    showSubLocationGlobal: Boolean = false,
    prioritizeSubLocationSort: Boolean = false,
    subLocationStationOverrides: Map<Int, Boolean> = emptyMap(),
    customSubLocationRules: List<CustomSubLocationRule> = emptyList(),
    enableStationCollapse: Boolean = true,
    enableStationMarkAll: Boolean = true,
    swipeToMarkPickedUpEnabled: Boolean = true,
    productRemarkDisplayMode: io.github.mashirojkb.pickupcode.data.local.ProductRemarkDisplayMode =
        io.github.mashirojkb.pickupcode.data.local.ProductRemarkDisplayMode.ALWAYS,
    overdueAlertEnabled: Boolean = true,
    overdueAlertDays: Int = 3,
    homeSectionOrder: List<HomeSectionType> = HomeSectionType.DEFAULT_ORDER,
    isDataReady: Boolean = true,
    selectedItemIds: Set<Long>,
    exitingItemIds: Set<Long> = emptySet(),
    isShareSelectionMode: Boolean,
    shareSelectedIds: Set<Long>,
    showCainiaoAppIdentityBanner: Boolean,
    showCainiaoIdentityBanner: Boolean,
    showTaobaoIdentityBanner: Boolean,
    showPinduoduoIdentityBanner: Boolean,
    showJdIdentityBanner: Boolean,
    showJdOrderIdentityBanner: Boolean = false,
    showDouyinIdentityBanner: Boolean,
    enabledIdentityTypesOverride: List<IdentityCodeType>? = null,
    useOriginalBrandIcons: Boolean = false,
    identityCodeOrder: List<IdentityCodeType> = IdentityCodeType.entries,
    isTabActive: Boolean = true,
    newYearThemeEnabled: Boolean = false,
    hasSmsPermission: Boolean,
    hasAnyRecognitionPermission: Boolean = hasSmsPermission,
    supportsScreenshotOcr: Boolean = true,
    onEnterShareMode: () -> Unit,
    onConfirmShare: () -> Unit,
    onExitShareMode: () -> Unit,
    onToggleSelectAllForShare: () -> Unit,
    onToggleSelectAllForPickup: () -> Unit,
    onClearPickupSelection: () -> Unit,
    onToggleShareItem: (PickupItemEntity) -> Unit,
    onOpenPermissionsSettings: () -> Unit,
    onQuickAddClick: () -> Unit,
    onQuickAddToStation: (Int) -> Unit,
    onToggleSelectItem: (PickupItemEntity) -> Unit,
    onLongPressItem: (PickupItemEntity) -> Unit,
    onClickMoreActions: (PickupItemEntity) -> Unit,
    onClickProductRemark: (PickupItemEntity) -> Unit,
    onQuickMarkSinglePickedUp: (PickupItemEntity) -> Unit = {},
    consumeRestoredEntrance: (Long) -> Boolean = { false },
    onMarkStationAllPickedUp: (stationDisplayName: String, stationItems: List<PickupItemEntity>) -> Unit = { _, _ -> },
    onMoveUnclassifiedItems: (List<PickupItemEntity>) -> Unit = {},
    onOpenHistoryPackages: () -> Unit,
    onOpenSmsTroubleshoot: () -> Unit = {},
    onFeedbackMessage: (String) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val elder = LocalElderMode.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val pendingItems = remember(items) {
        items.filter { !it.isPickedUp }
    }
    val pickedUpCount = remember(items) {
        items.count { it.isPickedUp }
    }

    val activeStationCount = remember(pendingItems) {
        pendingItems.filter { it.stationNumber > 0 }.map { it.stationNumber }.distinct().size
    }

    val enabledIdentityTypes = remember(
        enabledIdentityTypesOverride,
        showCainiaoAppIdentityBanner,
        showCainiaoIdentityBanner,
        showTaobaoIdentityBanner,
        showPinduoduoIdentityBanner,
        showJdIdentityBanner,
        showJdOrderIdentityBanner,
        showDouyinIdentityBanner,
        identityCodeOrder
    ) {
        enabledIdentityTypesOverride ?: SettingsDataStore.normalizeIdentityCodeOrder(identityCodeOrder).filter { type ->
            when (type) {
                IdentityCodeType.CAINIAO_APP -> showCainiaoAppIdentityBanner
                IdentityCodeType.CAINIAO -> showCainiaoIdentityBanner
                IdentityCodeType.TAOBAO -> showTaobaoIdentityBanner
                IdentityCodeType.PINDUODUO -> showPinduoduoIdentityBanner
                IdentityCodeType.JD -> showJdIdentityBanner
                IdentityCodeType.JD_ORDER -> showJdOrderIdentityBanner
                IdentityCodeType.DOUYIN -> showDouyinIdentityBanner
                else -> false
            }
        }
    }

    var isSearchExpanded by remember { mutableStateOf(false) }
    var pendingSearchQuery by remember { mutableStateOf("") }
    // 追踪是否刚刚在首页取完最后一件包裹，仅在该瞬间播放 Apple 极简完成弹簧与绘钩微动效
    var hadPendingBefore by remember { mutableStateOf(false) }
    var justClearedAllParcels by remember { mutableStateOf(false) }
    LaunchedEffect(isDataReady, pendingItems.size) {
        if (!isDataReady) return@LaunchedEffect
        if (pendingItems.isNotEmpty()) {
            hadPendingBefore = true
            justClearedAllParcels = false
        } else if (hadPendingBefore) {
            justClearedAllParcels = true
        }
    }
    val swipeController = io.github.mashirojkb.pickupcode.ui.components.rememberSharedSwipeBoxController()
    LaunchedEffect(isShareSelectionMode, isTabActive, isSearchExpanded, elder.enabled) {
        if (isShareSelectionMode || !isTabActive || isSearchExpanded || elder.enabled) {
            swipeController.collapse()
        }
    }
    LaunchedEffect(isTabActive) {
        if (!isTabActive && isSearchExpanded) {
            isSearchExpanded = false
            pendingSearchQuery = ""
        }
    }
    LaunchedEffect(isShareSelectionMode, pendingItems.isEmpty(), elder.enabled) {
        if (isShareSelectionMode || pendingItems.isEmpty() || elder.enabled) {
            if (isSearchExpanded) {
                isSearchExpanded = false
                pendingSearchQuery = ""
            }
        }
    }
    BackHandler(enabled = isTabActive && isSearchExpanded) {
        isSearchExpanded = false
        pendingSearchQuery = ""
    }

    val displayedPendingItems = remember(pendingItems, isSearchExpanded, pendingSearchQuery, stationRules) {
        if (isSearchExpanded && pendingSearchQuery.isNotBlank()) {
            filterPickedUpHistoryItems(pendingItems, pendingSearchQuery, stationRules)
        } else {
            pendingItems
        }
    }

    val groupedSections = remember(
        displayedPendingItems,
        stationRules,
        pickupSortMode,
        showSubLocationGlobal,
        prioritizeSubLocationSort,
        subLocationStationOverrides,
        customSubLocationRules
    ) {
        val rulesByNum = stationRules.associateBy { it.stationNumber }
        val orderMap = stationRules.mapIndexed { index, rule -> rule.stationNumber to index }.toMap()

        displayedPendingItems
            .groupBy { it.stationNumber }
            .map { (stationNum, groupItems) ->
                val rule = rulesByNum[stationNum]
                val displayName = if (stationNum > 0) {
                    rule?.displayName ?: "${stationNum}号快递房"
                } else {
                    "待分类快递房"
                }
                val keywords = rule?.keywords.orEmpty()
                val showSubLoc = subLocationStationOverrides[stationNum] ?: showSubLocationGlobal
                val sortedItems = io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor.sortItemsForDisplay(
                    items = groupItems,
                    sortMode = pickupSortMode,
                    showSubLocation = showSubLoc,
                    stationDisplayName = displayName,
                    stationKeywords = keywords,
                    customRules = customSubLocationRules,
                    prioritizeSubLocation = prioritizeSubLocationSort
                )
                val subLocMap = if (showSubLoc) {
                    sortedItems.associate { item ->
                        item.id to io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor.extract(
                            item = item,
                            stationDisplayName = displayName,
                            stationKeywords = keywords,
                            enabled = true,
                            customRules = customSubLocationRules
                        )
                    }.filterValues { it.isNotEmpty() }
                } else {
                    emptyMap()
                }
                StationGroupSection(
                    stationNumber = stationNum,
                    badgeNumber = null,
                    displayName = displayName,
                    items = sortedItems,
                    subLocationsByItemId = subLocMap
                )
            }
            .sortedBy { section ->
                if (section.stationNumber == 0) -1
                else orderMap[section.stationNumber] ?: (1000 + section.stationNumber)
            }
    }

    // 始终基于完整待取包裹集合维护快递房编号，避免搜索过滤误清已收起状态
    val allStationNumbers = remember(pendingItems) {
        pendingItems.map { it.stationNumber }.toSet()
    }
    var collapsedStationNumbers by remember { mutableStateOf<Set<Int>>(emptySet()) }
    LaunchedEffect(enableStationCollapse) {
        if (!enableStationCollapse && collapsedStationNumbers.isNotEmpty()) {
            collapsedStationNumbers = emptySet()
        }
    }
    LaunchedEffect(isDataReady, allStationNumbers) {
        if (!isDataReady) return@LaunchedEffect
        if (collapsedStationNumbers.any { it !in allStationNumbers }) {
            collapsedStationNumbers = collapsedStationNumbers.intersect(allStationNumbers)
        }
    }
    val areAllStationsCollapsed = enableStationCollapse &&
        allStationNumbers.isNotEmpty() &&
        allStationNumbers.all { it in collapsedStationNumbers }
    val isSearchingNow = isSearchExpanded && pendingSearchQuery.isNotBlank()
    val effectiveCollapseEnabled = enableStationCollapse && !isSearchingNow

    // 在 LazyColumn 外部统一托管每个快递房的展开/收起物理弹簧动画状态：
    // 1. 一键收起/展开时，屏幕外的快递房也会同步启动同一弹簧轨迹，滚入视口时完整衔接动画；
    // 2. 彻底杜绝 LazyColumn 离屏回收/槽位复用导致局部快递房动画丢失或错乱；
    // 3. 每个快递房独立持有协程 Job，快速点按多个分组互不打断。
    val expandAnimScope = rememberCoroutineScope()
    val stationExpandAnims = remember { mutableMapOf<Int, Animatable<Float, AnimationVector1D>>() }
    val stationTriangleAnims = remember { mutableMapOf<Int, Animatable<Float, AnimationVector1D>>() }
    val stationExpandedTargets = remember { mutableMapOf<Int, Boolean>() }
    val stationExpandJobs = remember { mutableMapOf<Int, Job>() }

    fun getOrCreateExpandAnim(stationNumber: Int, initialExpanded: Boolean): Animatable<Float, AnimationVector1D> =
        stationExpandAnims.getOrPut(stationNumber) {
            Animatable(if (initialExpanded) 1f else 0f)
        }

    fun getOrCreateTriangleAnim(stationNumber: Int, initialExpanded: Boolean): Animatable<Float, AnimationVector1D> =
        stationTriangleAnims.getOrPut(stationNumber) {
            Animatable(if (initialExpanded) 180f else 270f)
        }

    LaunchedEffect(isDataReady, allStationNumbers, collapsedStationNumbers, isSearchingNow, enableStationCollapse) {
        if (!isDataReady) return@LaunchedEffect
        // 清理已清空的快递房动画状态
        val removed = stationExpandedTargets.keys.filter { it !in allStationNumbers }
        for (stationNum in removed) {
            stationExpandJobs.remove(stationNum)?.cancel()
            stationExpandedTargets.remove(stationNum)
            stationExpandAnims.remove(stationNum)
            stationTriangleAnims.remove(stationNum)
        }
        // 为全部现有快递房（含屏幕外分组）同步驱动一致的 Folme 展开/收起弹簧
        for (stationNum in allStationNumbers) {
            val targetExpanded = !enableStationCollapse || isSearchingNow || stationNum !in collapsedStationNumbers
            val expandAnim = getOrCreateExpandAnim(stationNum, targetExpanded)
            val triangleAnim = getOrCreateTriangleAnim(stationNum, targetExpanded)
            val previousTarget = stationExpandedTargets[stationNum]
            if (previousTarget == null) {
                stationExpandedTargets[stationNum] = targetExpanded
                expandAnim.snapTo(if (targetExpanded) 1f else 0f)
                triangleAnim.snapTo(if (targetExpanded) 180f else 270f)
            } else if (previousTarget != targetExpanded) {
                stationExpandedTargets[stationNum] = targetExpanded
                stationExpandJobs[stationNum]?.cancel()
                stationExpandJobs[stationNum] = expandAnimScope.launch {
                    launch {
                        expandAnim.animateTo(
                            targetValue = if (targetExpanded) 1f else 0f,
                            animationSpec = if (targetExpanded) STATION_EXPAND_SPRING else STATION_COLLAPSE_SPRING
                        )
                    }
                    launch {
                        triangleAnim.animateTo(
                            targetValue = if (targetExpanded) 180f else 270f,
                            animationSpec = STATION_TRIANGLE_SPRING
                        )
                    }
                }
            }
        }
    }

    val visiblePendingItems = remember(pendingItems, exitingItemIds) {
        if (exitingItemIds.isEmpty()) pendingItems else pendingItems.filter { it.id !in exitingItemIds }
    }
    val pendingCount = visiblePendingItems.size
    val visibleActiveStationCount = remember(visiblePendingItems, groupedSections, exitingItemIds) {
        if (exitingItemIds.isEmpty()) {
            activeStationCount
        } else {
            groupedSections.count { section -> section.items.any { it.id !in exitingItemIds } }
        }
    }
    val clearingAllHomeParcels = remember(groupedSections, pendingItems, exitingItemIds) {
        groupedSections.size == 1 ||
            (pendingItems.isNotEmpty() && pendingItems.all { it.id in exitingItemIds })
    }
    val pendingIds = remember(visiblePendingItems) {
        visiblePendingItems.asSequence().map { it.id }.toSet()
    }
    val activePickupSelectedCount = remember(pendingIds, selectedItemIds) {
        selectedItemIds.count { it in pendingIds }
    }
    val activeShareSelectedCount = remember(pendingIds, shareSelectedIds) {
        shareSelectedIds.count { it in pendingIds }
    }
    val isSelectionModeActive = isShareSelectionMode || activePickupSelectedCount > 0
    val currentHeaderMode = when {
        isShareSelectionMode -> HomeHeaderMode.SHARE_SELECT
        activePickupSelectedCount > 0 -> HomeHeaderMode.PICKUP_SELECT
        else -> HomeHeaderMode.NORMAL
    }
    val allSelectedForPickup = pendingCount > 0 && activePickupSelectedCount == pendingCount
    val allSelectedForShare = pendingCount > 0 && activeShareSelectedCount == pendingCount
    val listRowResizing = rememberListRowResizingState()
    val sharedPlacementSpec = if (listRowResizing.isActive) {
        null
    } else {
        spring<androidx.compose.ui.unit.IntOffset>(dampingRatio = 0.88f, stiffness = 420f)
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (newYearThemeEnabled) {
            NewYearStarfieldBackground(
                isDark = isDark,
                isActive = isTabActive
            )
        }
        CompositionLocalProvider(LocalListRowResizing provides listRowResizing) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusBarTop + 14.dp,
                bottom = 116.dp + navBarBottom
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "home_header", contentType = "header") {
                HomeTopHeader(
                    totalPending = pendingCount,
                    activeStationCount = visibleActiveStationCount,
                    hasAnyRecognitionPermission = hasAnyRecognitionPermission,
                    hasStationGroups = isDataReady && pendingCount > 0,
                    enableStationCollapse = effectiveCollapseEnabled,
                    areAllStationsCollapsed = areAllStationsCollapsed,
                    onToggleCollapseAllStations = {
                        collapsedStationNumbers = if (areAllStationsCollapsed) {
                            emptySet()
                        } else {
                            allStationNumbers
                        }
                    },
                    isSearchExpanded = isSearchExpanded,
                    searchQuery = pendingSearchQuery,
                    matchedPendingCount = displayedPendingItems.size,
                    onToggleSearch = {
                        if (isSearchExpanded) {
                            isSearchExpanded = false
                            pendingSearchQuery = ""
                        } else {
                            isSearchExpanded = true
                        }
                    },
                    onSearchQueryChange = { pendingSearchQuery = it.take(36) },
                    pickupSelectedCount = activePickupSelectedCount,
                    isShareSelectionMode = isShareSelectionMode,
                    shareSelectedCount = activeShareSelectedCount,
                    onEnterShareMode = onEnterShareMode,
                    onOpenPermissionsSettings = onOpenPermissionsSettings,
                    isDark = isDark
                )
            }

        if (isDataReady) {
            for (sectionType in homeSectionOrder) {
                when (sectionType) {
                    HomeSectionType.IDENTITY_CODES -> {
                        // 身份码入口：开启 1 个时显示完整 Banner；开启 2～7 个时平滑切换为对称图标模式
                        if (enabledIdentityTypes.isNotEmpty()) {
                            item(key = "identity_code_section", contentType = "banner") {
                                IdentityCodeBannersSection(
                                    enabledTypes = enabledIdentityTypes,
                                    useOriginalBrandIcons = useOriginalBrandIcons,
                                    onFeedbackMessage = onFeedbackMessage,
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                        placementSpec = sharedPlacementSpec,
                                        fadeOutSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                                    )
                                )
                            }
                        }
                    }

                    HomeSectionType.PICKUP_LIST -> {
                        // 使用单一 stage 容器 + updateTransition.AnimatedContent(严格先退后进 + SizeTransform(clip=true))
                        // 承接「快递房列表 ⇄ 空状态卡片」切换：
                        // 1. 缓存最近一次非空快递房列表，确保「列表 -> 空态」退场分支在 130ms 淡出期间持续渲染旧卡片（杜绝第 1 帧瞬变 1280px 大空白）；
                        // 2. 过渡期间联动 TrackListRowResizing 锁定下方「历史包裹」1:1 紧贴真实底边零滞后随动，物理上杜绝压盖 2 号房穿模。
                        item(key = "pickup_list_stage", contentType = "pickup_stage") {
                            val lastNonEmptySectionsHolder = remember {
                                object { var value: List<StationGroupSection> = emptyList() }
                            }
                            if (groupedSections.isNotEmpty()) {
                                lastNonEmptySectionsHolder.value = groupedSections
                            }
                            val stageTransition = updateTransition(
                                targetState = groupedSections.isEmpty(),
                                label = "home_pickup_list_empty_stage_transition"
                            )
                            TrackListRowResizing(active = stageTransition.currentState != stageTransition.targetState)
                            stageTransition.AnimatedContent(
                                transitionSpec = {
                                    if (targetState) {
                                        // 列表 -> 空状态：旧卡片 130ms 柔和微缩淡净，同时 SizeTransform(clip=true) 从 20ms 同步顺滑收拢高度
                                        // （历史包裹紧随上移不留大段空白、严密裁切零压边），135ms 空态卡片即刻无缝浮现（0 帧叠影）。
                                        val enter = fadeIn(
                                            animationSpec = tween(durationMillis = 180, delayMillis = 135, easing = LinearOutSlowInEasing)
                                        )
                                        val exit = fadeOut(
                                            animationSpec = tween(durationMillis = 130, easing = FastOutLinearInEasing)
                                        ) + scaleOut(
                                            targetScale = 0.96f,
                                            animationSpec = tween(durationMillis = 135, easing = FastOutSlowInEasing)
                                        )
                                        (enter togetherWith exit).using(
                                            SizeTransform(clip = true) { _, _ ->
                                                tween(durationMillis = 240, delayMillis = 20, easing = FastOutSlowInEasing)
                                            }
                                        )
                                    } else {
                                        // 空状态 -> 撤销恢复列表：空态 90ms 彻底淡净 -> 110ms 后完整卡片轻柔浮现（0 帧叠影），
                                        // SizeTransform(clip=true) 从 30ms 同步顺滑展开高度让历史包裹平滑让位零压边。
                                        val enter = fadeIn(
                                            animationSpec = tween(durationMillis = 190, delayMillis = 110, easing = LinearOutSlowInEasing)
                                        ) + scaleIn(
                                            initialScale = 0.97f,
                                            animationSpec = tween(durationMillis = 210, delayMillis = 110, easing = FastOutSlowInEasing)
                                        )
                                        val exit = fadeOut(
                                            animationSpec = tween(durationMillis = 90, easing = FastOutLinearInEasing)
                                        )
                                        (enter togetherWith exit).using(
                                            SizeTransform(clip = true) { _, _ ->
                                                tween(durationMillis = 250, delayMillis = 30, easing = FastOutSlowInEasing)
                                            }
                                        )
                                    }
                                }
                            ) { isEmptyStage ->
                                if (isEmptyStage) {
                                    val isSearchEmpty = isSearchExpanded && pendingSearchQuery.isNotBlank() && pendingItems.isNotEmpty()
                                    AnimatedContent(
                                        targetState = isSearchEmpty,
                                        transitionSpec = {
                                            materialFadeThrough(durationMillis = 220, initialScale = 0.95f)
                                        },
                                        label = "home_empty_state_transition"
                                    ) { searchEmpty ->
                                        if (searchEmpty) {
                                            EmptySearchResultCard(
                                                query = pendingSearchQuery,
                                                onClearSearch = { pendingSearchQuery = "" }
                                            )
                                        } else {
                                            EmptyPickupStateCard(
                                                hasAnyRecognitionPermission = hasAnyRecognitionPermission,
                                                supportsScreenshotOcr = supportsScreenshotOcr,
                                                newYearThemeEnabled = newYearThemeEnabled,
                                                justClearedAll = justClearedAllParcels,
                                                onOpenPermissionsSettings = onOpenPermissionsSettings,
                                                onQuickAddClick = onQuickAddClick,
                                                onOpenSmsTroubleshoot = onOpenSmsTroubleshoot
                                            )
                                        }
                                    }
                                } else {
                                    val renderedSections = if (groupedSections.isNotEmpty()) {
                                        groupedSections
                                    } else {
                                        lastNonEmptySectionsHolder.value
                                    }
                                    val isStageTransitioning = stageTransition.currentState != stageTransition.targetState
                                    val stationGapPx = with(LocalDensity.current) { 16.dp.roundToPx() }
                                    // 数学恒等式：每张卡片始终自带固定 16.dp 底间距并随整卡折叠，外层统一扣减末尾恒定 16.dp，
                                    // 使「删顶部/中间/最底部任意快递房」与「撤销恢复单卡」在移出/插回前后对外高度误差精确为 0px，
                                    // 彻底消除最底部快递房取完后「历史包裹」卡片向上硬跳 16dp 的问题。
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .layout { measurable, constraints ->
                                                val placeable = measurable.measure(constraints)
                                                val trimmedHeight = (placeable.height - stationGapPx).coerceAtLeast(0)
                                                layout(placeable.width, trimmedHeight) {
                                                    placeable.placeRelative(0, 0)
                                                }
                                            }
                                    ) {
                                        renderedSections.forEach { section ->
                                            androidx.compose.runtime.key(section.stationNumber) {
                                                val isExpanded = !enableStationCollapse || isSearchingNow || section.stationNumber !in collapsedStationNumbers
                                                val expandAnim = remember(section.stationNumber) {
                                                    getOrCreateExpandAnim(section.stationNumber, isExpanded)
                                                }
                                                val triangleAnim = remember(section.stationNumber) {
                                                    getOrCreateTriangleAnim(section.stationNumber, isExpanded)
                                                }
                                                StationGroupCard(
                                                    stationNumber = section.stationNumber,
                                                    badgeNumber = section.badgeNumber,
                                                    stationDisplayName = section.displayName,
                                                    items = section.items,
                                                    subLocationsByItemId = section.subLocationsByItemId,
                                                    selectedItemIds = if (isShareSelectionMode) shareSelectedIds else selectedItemIds,
                                                    exitingItemIds = exitingItemIds,
                                                    isClearingAllHomeParcels = clearingAllHomeParcels,
                                                    bottomSpacing = 16.dp,
                                                    allowWholeCardRestoreAnim = !isStageTransitioning,
                                                    isShareSelectionMode = isShareSelectionMode,
                                                    isExpanded = isExpanded,
                                                    collapseEnabled = effectiveCollapseEnabled,
                                                    showMarkAllAction = enableStationMarkAll,
                                                    swipeToMarkPickedUpEnabled = swipeToMarkPickedUpEnabled,
                                                    productRemarkDisplayMode = productRemarkDisplayMode,
                                                    parentScrollableState = listState,
                                                    swipeController = swipeController,
                                                    consumeRestoredEntrance = consumeRestoredEntrance,
                                                    overdueAlertEnabled = overdueAlertEnabled,
                                                    overdueAlertDays = overdueAlertDays,
                                                    onToggleExpand = {
                                                        if (effectiveCollapseEnabled) {
                                                            collapsedStationNumbers = if (isExpanded) {
                                                                collapsedStationNumbers + section.stationNumber
                                                            } else {
                                                                collapsedStationNumbers - section.stationNumber
                                                            }
                                                        }
                                                    },
                                                    onToggleSelectItem = if (isShareSelectionMode) onToggleShareItem else onToggleSelectItem,
                                                    onLongPressItem = onLongPressItem,
                                                    onClickMoreActions = onClickMoreActions,
                                                    onClickProductRemark = onClickProductRemark,
                                                    onQuickMarkSinglePickedUp = onQuickMarkSinglePickedUp,
                                                    onQuickAddToStation = { onQuickAddToStation(section.stationNumber) },
                                                    onMarkStationAllPickedUp = {
                                                        onMarkStationAllPickedUp(section.displayName, section.items)
                                                    },
                                                    onMoveUnclassifiedItem = { targetItem ->
                                                        onMoveUnclassifiedItems(listOf(targetItem))
                                                    },
                                                    externalExpandProgressState = expandAnim.asState(),
                                                    externalTriangleRotationState = triangleAnim.asState()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    HomeSectionType.HISTORY_PACKAGES -> {
                        // 历史包裹入口卡片：上方所有列表/空态容器均自带平滑高度动画，禁用二次 placementSpec 弹簧，
                        // 使其 100% 零滞后紧贴上方真实底边随动，彻底杜绝展开/收缩期间横穿叠压上方卡片。
                        item(key = "history_packages_card", contentType = "history_banner") {
                            HistoryPackagesBannerCard(
                                pickedUpCount = pickedUpCount,
                                isDark = isDark,
                                onClick = onOpenHistoryPackages,
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                    placementSpec = null,
                                    fadeOutSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                                )
                            )
                        }
                    }
                }
            }
        }
        }
        }

        // 首页点选（批量已取 / 分享点选）时，固定悬浮于顶部的「全选 / 分享已选 / 取消」操作栏，
        // 附带柔和渐变托底，滚动列表浏览任意快递房时均触手可及。
        PinnedHomeSelectionBar(
            visible = isSelectionModeActive,
            headerMode = currentHeaderMode,
            allSelectedForPickup = allSelectedForPickup,
            allSelectedForShare = allSelectedForShare,
            shareSelectedCount = activeShareSelectedCount,
            statusBarTop = statusBarTop,
            isDark = isDark,
            onToggleSelectAllForShare = onToggleSelectAllForShare,
            onToggleSelectAllForPickup = onToggleSelectAllForPickup,
            onConfirmShare = onConfirmShare,
            onEnterShareMode = onEnterShareMode,
            onExitShareMode = onExitShareMode,
            onClearPickupSelection = onClearPickupSelection,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

private enum class HomeHeaderMode {
    NORMAL,
    PICKUP_SELECT,
    SHARE_SELECT
}

private enum class HomeSubtitleMode {
    SHARE_SELECT,
    PICKUP_SELECT,
    SEARCH_FILTER,
    PENDING_STATIONS,
    PENDING_UNCLASSIFIED,
    EMPTY
}

@Composable
private fun PinnedHomeSelectionBar(
    visible: Boolean,
    headerMode: HomeHeaderMode,
    allSelectedForPickup: Boolean,
    allSelectedForShare: Boolean,
    shareSelectedCount: Int,
    statusBarTop: androidx.compose.ui.unit.Dp,
    isDark: Boolean,
    onToggleSelectAllForShare: () -> Unit,
    onToggleSelectAllForPickup: () -> Unit,
    onConfirmShare: () -> Unit,
    onEnterShareMode: () -> Unit,
    onExitShareMode: () -> Unit,
    onClearPickupSelection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val bgColor = MaterialTheme.colorScheme.background
    val headerPillBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
    val headerPillBorder = if (isDark) {
        Color.White.copy(alpha = 0.10f)
    } else {
        Color(0xFF1C1C1E).copy(alpha = 0.06f)
    }
    val headerPillFg = MaterialTheme.colorScheme.onSurface

    // 退场期间缓存最后一次选择态数据，避免点击「取消」瞬间按钮闪烁或配色跳变
    val lastModeHolder = remember { object { var value = HomeHeaderMode.PICKUP_SELECT } }
    val lastAllSelectedHolder = remember { object { var value = false } }
    val lastShowShareHolder = remember { object { var value = false } }
    if (visible && headerMode != HomeHeaderMode.NORMAL) {
        lastModeHolder.value = headerMode
        lastAllSelectedHolder.value = if (headerMode == HomeHeaderMode.SHARE_SELECT) {
            allSelectedForShare
        } else {
            allSelectedForPickup
        }
        lastShowShareHolder.value = headerMode == HomeHeaderMode.PICKUP_SELECT || shareSelectedCount > 0
    }
    val activeMode = if (visible && headerMode != HomeHeaderMode.NORMAL) headerMode else lastModeHolder.value
    val displayedAllSelected = if (visible) {
        if (activeMode == HomeHeaderMode.SHARE_SELECT) allSelectedForShare else allSelectedForPickup
    } else {
        lastAllSelectedHolder.value
    }
    val showShareSelectedButton = if (visible) {
        activeMode == HomeHeaderMode.PICKUP_SELECT || shareSelectedCount > 0
    } else {
        lastShowShareHolder.value
    }

    // 严格先退后进（70ms 退净 -> 40ms 安全空窗 -> 110ms 后新顶栏浮现，跨帧量化下也彻底 0 重叠）
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(
            animationSpec = tween(durationMillis = 145, delayMillis = 110, easing = LinearOutSlowInEasing)
        ) + slideInVertically(
            animationSpec = tween(durationMillis = 160, delayMillis = 110, easing = FastOutSlowInEasing),
            initialOffsetY = { -it / 10 }
        ),
        exit = fadeOut(
            animationSpec = tween(durationMillis = 70, easing = FastOutLinearInEasing)
        ) + slideOutVertically(
            animationSpec = tween(durationMillis = 70, easing = FastOutLinearInEasing),
            targetOffsetY = { -it / 10 }
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        0.0f to bgColor,
                        0.68f to bgColor.copy(alpha = 0.94f),
                        0.86f to bgColor.copy(alpha = 0.56f),
                        1.0f to Color.Transparent
                    )
                )
                .padding(
                    top = statusBarTop + 14.dp,
                    start = 18.dp,
                    end = 18.dp,
                    bottom = 18.dp
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
            ) {
                val selectAllBg by animateColorAsState(
                    targetValue = if (displayedAllSelected) primaryColor else primaryColor.copy(alpha = 0.14f),
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                    label = "pinned_select_all_pill_bg"
                )
                val selectAllFg by animateColorAsState(
                    targetValue = if (displayedAllSelected) Color.White else primaryColor,
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                    label = "pinned_select_all_pill_fg"
                )
                val selectAllBorder by animateColorAsState(
                    targetValue = if (displayedAllSelected) {
                        Color.Transparent
                    } else {
                        primaryColor.copy(alpha = if (isDark) 0.28f else 0.20f)
                    },
                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                    label = "pinned_select_all_pill_border"
                )
                LiquidGlassCapsuleButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (activeMode == HomeHeaderMode.SHARE_SELECT) {
                            onToggleSelectAllForShare()
                        } else {
                            onToggleSelectAllForPickup()
                        }
                    },
                    containerColor = selectAllBg,
                    borderColor = selectAllBorder,
                    horizontalPadding = 14.dp
                ) {
                    Icon(
                        imageVector = AppIcons.DoneAll,
                        contentDescription = "全选",
                        tint = selectAllFg,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "全选",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        ),
                        color = selectAllFg,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    AnimatedVisibility(
                        visible = showShareSelectedButton,
                        enter = fadeIn(
                            animationSpec = tween(durationMillis = 150, easing = LinearOutSlowInEasing)
                        ) + scaleIn(
                            initialScale = 0.92f,
                            transformOrigin = TransformOrigin(1f, 0.5f),
                            animationSpec = tween(durationMillis = 170, easing = LinearOutSlowInEasing)
                        ),
                        exit = fadeOut(
                            animationSpec = tween(durationMillis = 90, easing = FastOutLinearInEasing)
                        ) + scaleOut(
                            targetScale = 0.92f,
                            transformOrigin = TransformOrigin(1f, 0.5f),
                            animationSpec = tween(durationMillis = 90, easing = FastOutLinearInEasing)
                        )
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LiquidGlassCapsuleButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (activeMode == HomeHeaderMode.SHARE_SELECT) {
                                        onConfirmShare()
                                    } else {
                                        onEnterShareMode()
                                    }
                                },
                                containerColor = primaryColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                                borderColor = Color.Transparent,
                                horizontalPadding = 12.dp
                            ) {
                                ForwardArrowIcon(
                                    tint = primaryColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "分享已选",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    ),
                                    color = primaryColor,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                    }

                    LiquidGlassCapsuleButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (activeMode == HomeHeaderMode.SHARE_SELECT) {
                                onExitShareMode()
                            } else {
                                onClearPickupSelection()
                            }
                        },
                        containerColor = headerPillBg,
                        borderColor = headerPillBorder,
                        horizontalPadding = 14.dp
                    ) {
                        Text(
                            text = "取消",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            ),
                            color = headerPillFg,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeTopHeader(
    totalPending: Int,
    activeStationCount: Int,
    hasAnyRecognitionPermission: Boolean,
    hasStationGroups: Boolean,
    enableStationCollapse: Boolean,
    areAllStationsCollapsed: Boolean,
    onToggleCollapseAllStations: () -> Unit,
    isSearchExpanded: Boolean,
    searchQuery: String,
    matchedPendingCount: Int,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    pickupSelectedCount: Int,
    isShareSelectionMode: Boolean,
    shareSelectedCount: Int,
    onEnterShareMode: () -> Unit,
    onOpenPermissionsSettings: () -> Unit,
    isDark: Boolean
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeTextLight
    val primaryColor = MaterialTheme.colorScheme.primary
    val elder = LocalElderMode.current
    val headerMode = when {
        isShareSelectionMode -> HomeHeaderMode.SHARE_SELECT
        pickupSelectedCount > 0 -> HomeHeaderMode.PICKUP_SELECT
        else -> HomeHeaderMode.NORMAL
    }
    val isNormalMode = headerMode == HomeHeaderMode.NORMAL

    val showSearchField = isSearchExpanded && isNormalMode
    LaunchedEffect(showSearchField) {
        if (showSearchField) {
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        } else {
            focusManager.clearFocus(force = false)
            keyboardController?.hide()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val fontScale = LocalDensity.current.fontScale
            val appLanguage = LocalAppLanguage.current
            val showCollapseToggle = hasStationGroups && enableStationCollapse
            val useIconOnlyCollapse = !hasAnyRecognitionPermission ||
                (appLanguage == AppLanguage.EN && maxWidth < 430.dp)
            // 按实际可用宽度、语言与系统字体缩放自适应分享按钮文案，彻底杜绝窄屏或英文下右侧按钮裁切
            val useCompactShareLabel = (showCollapseToggle && (maxWidth < 344.dp || fontScale > 1.06f)) ||
                (!hasAnyRecognitionPermission && maxWidth < 380.dp) ||
                appLanguage == AppLanguage.EN
            val headerPillBg = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF)
            val headerPillBorder = if (isDark) {
                Color.White.copy(alpha = 0.10f)
            } else {
                Color(0xFF1C1C1E).copy(alpha = 0.06f)
            }
            val headerPillFg = MaterialTheme.colorScheme.onSurface

            // 选择态时第一行由外层 PinnedHomeSelectionBar 固定悬浮接管，严格先退后进（70ms 退净 -> 40ms 空窗 -> 110ms 浮现）彻底消除文字叠影
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = isNormalMode,
                    enter = fadeIn(animationSpec = tween(durationMillis = 145, delayMillis = 110, easing = LinearOutSlowInEasing)),
                    exit = fadeOut(animationSpec = tween(durationMillis = 70, easing = FastOutLinearInEasing)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "取件码",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier.semantics { heading() }
                            )
                            AnimatedVisibility(
                                visible = !hasAnyRecognitionPermission,
                                enter = expandHorizontally(
                                    expandFrom = Alignment.Start,
                                    clip = true,
                                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(durationMillis = 150, delayMillis = 50)),
                                exit = fadeOut(animationSpec = tween(durationMillis = 90)) +
                                    shrinkHorizontally(
                                        shrinkTowards = Alignment.Start,
                                        clip = true,
                                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                                    )
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .heightIn(min = 28.dp)
                                            .background(statusAmber.copy(alpha = if (isDark) 0.18f else 0.12f), AppleCorners.PillShape)
                                            .clip(AppleCorners.PillShape)
                                            .appleBounceClick(pressedScale = 0.95f, onClick = onOpenPermissionsSettings)
                                            .padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(statusAmber)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "去授权",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusAmber,
                                            softWrap = false,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        if (!elder.enabled) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 去掉 expandHorizontally(clip=true) 防止撤销恢复时搜索放大镜半截残缺，改用纯净淡入轻缩
                            AnimatedVisibility(
                                visible = hasStationGroups,
                                enter = fadeIn(
                                    animationSpec = tween(durationMillis = 170, delayMillis = 50, easing = LinearOutSlowInEasing)
                                ) + scaleIn(
                                    initialScale = 0.88f,
                                    animationSpec = tween(durationMillis = 170, delayMillis = 50, easing = FastOutSlowInEasing)
                                ),
                                exit = fadeOut(
                                    animationSpec = tween(durationMillis = 90, easing = FastOutLinearInEasing)
                                ) + scaleOut(
                                    targetScale = 0.88f,
                                    animationSpec = tween(durationMillis = 90, easing = FastOutLinearInEasing)
                                )
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val searchBg by animateColorAsState(
                                        targetValue = if (isSearchExpanded) primaryColor else headerPillBg,
                                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                        label = "home_search_btn_bg"
                                    )
                                    val searchFg by animateColorAsState(
                                        targetValue = if (isSearchExpanded) Color.White else headerPillFg,
                                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                        label = "home_search_btn_fg"
                                    )
                                    val searchBorder by animateColorAsState(
                                        targetValue = if (isSearchExpanded) Color.Transparent else headerPillBorder,
                                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                        label = "home_search_btn_border"
                                    )

                                    // 单色搜索圆形工具按钮（激活态切换系统强调蓝）
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(searchBg, CircleShape)
                                            .border(0.6.dp, searchBorder, CircleShape)
                                            .clip(CircleShape)
                                            .appleBounceClick(pressedScale = 0.92f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleSearch()
                                            }
                                    ) {
                                        AnimatedContent(
                                            targetState = isSearchExpanded,
                                            transitionSpec = {
                                                materialFadeThrough(durationMillis = 180, initialScale = 0.85f)
                                            },
                                            contentAlignment = Alignment.Center,
                                            label = "home_search_icon_morph"
                                        ) { expanded ->
                                            Icon(
                                                imageVector = if (expanded) AppIcons.Close else AppIcons.Search,
                                                contentDescription = if (expanded) "关闭搜索" else "搜索待取快递",
                                                tint = searchFg,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    AnimatedVisibility(
                                        visible = enableStationCollapse,
                                        enter = expandHorizontally(
                                            expandFrom = Alignment.End,
                                            clip = true,
                                            animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                                        ) + fadeIn(animationSpec = tween(durationMillis = 140, delayMillis = 50)),
                                        exit = fadeOut(animationSpec = tween(durationMillis = 80)) +
                                            shrinkHorizontally(
                                                shrinkTowards = Alignment.End,
                                                clip = true,
                                                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                                            )
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            if (!useIconOnlyCollapse) {
                                                LiquidGlassCapsuleButton(
                                                    onClick = {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        onToggleCollapseAllStations()
                                                    },
                                                    containerColor = headerPillBg,
                                                    borderColor = headerPillBorder,
                                                    horizontalPadding = 10.dp
                                                ) {
                                                    AnimatedContent(
                                                        targetState = areAllStationsCollapsed,
                                                        transitionSpec = {
                                                            materialFadeThrough(durationMillis = 180, initialScale = 0.92f)
                                                        },
                                                        contentAlignment = Alignment.Center,
                                                        label = "collapse_all_button_content"
                                                    ) { collapsed ->
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(
                                                                imageVector = if (collapsed) {
                                                                    AppIcons.UnfoldMore
                                                                } else {
                                                                    AppIcons.UnfoldLess
                                                                },
                                                                contentDescription = if (collapsed) "一键展开" else "一键收起",
                                                                tint = headerPillFg,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(3.dp))
                                                            Text(
                                                                text = if (collapsed) "展开" else "收起",
                                                                style = MaterialTheme.typography.labelMedium.copy(
                                                                    fontWeight = FontWeight.SemiBold,
                                                                    fontSize = 13.sp
                                                                ),
                                                                color = headerPillFg,
                                                                softWrap = false,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .background(headerPillBg, CircleShape)
                                                        .border(0.6.dp, headerPillBorder, CircleShape)
                                                        .clip(CircleShape)
                                                        .appleBounceClick(pressedScale = 0.93f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onToggleCollapseAllStations()
                                                        }
                                                ) {
                                                    AnimatedContent(
                                                        targetState = areAllStationsCollapsed,
                                                        transitionSpec = {
                                                            materialFadeThrough(durationMillis = 180, initialScale = 0.85f)
                                                        },
                                                        contentAlignment = Alignment.Center,
                                                        label = "collapse_all_icon_only_content"
                                                    ) { collapsed ->
                                                        Icon(
                                                            imageVector = if (collapsed) {
                                                                AppIcons.UnfoldMore
                                                            } else {
                                                                AppIcons.UnfoldLess
                                                            },
                                                            contentDescription = if (collapsed) "一键展开" else "一键收起",
                                                            tint = headerPillFg,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(6.dp))
                                }
                            }

                            LiquidGlassCapsuleButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onEnterShareMode()
                                },
                                containerColor = headerPillBg,
                                borderColor = headerPillBorder,
                                horizontalPadding = if (useCompactShareLabel) 11.dp else 10.dp
                            ) {
                                ForwardArrowIcon(
                                    tint = headerPillFg,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (useCompactShareLabel) "分享" else "分享取件码",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.sp
                                    ),
                                    color = headerPillFg,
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

        val subtitleMode = when {
            isShareSelectionMode -> HomeSubtitleMode.SHARE_SELECT
            pickupSelectedCount > 0 -> HomeSubtitleMode.PICKUP_SELECT
            isSearchExpanded && searchQuery.isNotBlank() -> HomeSubtitleMode.SEARCH_FILTER
            totalPending > 0 && activeStationCount > 0 -> HomeSubtitleMode.PENDING_STATIONS
            totalPending > 0 -> HomeSubtitleMode.PENDING_UNCLASSIFIED
            else -> HomeSubtitleMode.EMPTY
        }
        val subtitleStyle = MaterialTheme.typography.bodyMedium.copy(
            fontSize = elder.scaleBody(13f),
            lineHeight = (elder.scaleBody(13f).value + 5f).sp,
            fontFeatureSettings = "tnum"
        )
        val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant
        val reducedMotion = rememberReducedMotionEnabled()

        // 两段式丝滑副标题收放控制器：
        // 1. 缓存最近一次非空副标题快照，退场淡出期间稳住真实文案，彻底杜绝闪滚成「0 件」或瞬变 EMPTY；
        // 2. 退场：先 115ms 柔和微上浮淡净，同时延迟 25ms 启动 220ms 高度平滑收拢（文字触底前早已透明，绝无半截裁切）；
        // 3. 入场：先平滑撑开槽位至 >= 72% 再 160ms 柔和淡入，彻底杜绝撤销/新增时文字被裁半截；
        // 4. 高度变化期间通过 TrackListRowResizing 锁定下方快捷图标栏 1:1 零滞后随动，彻底消灭 22dp(60px) 整屏硬跳。
        val isSubtitleVisible = subtitleMode != HomeSubtitleMode.EMPTY
        val lastSubtitleSnapshot = remember {
            object {
                var mode: HomeSubtitleMode = HomeSubtitleMode.PENDING_STATIONS
                var totalPending: Int = 0
                var activeStationCount: Int = 0
                var pickupSelectedCount: Int = 0
                var shareSelectedCount: Int = 0
                var matchedPendingCount: Int = 0
            }
        }
        if (isSubtitleVisible) {
            lastSubtitleSnapshot.mode = subtitleMode
            lastSubtitleSnapshot.totalPending = totalPending
            lastSubtitleSnapshot.activeStationCount = activeStationCount
            lastSubtitleSnapshot.pickupSelectedCount = pickupSelectedCount
            lastSubtitleSnapshot.shareSelectedCount = shareSelectedCount
            lastSubtitleSnapshot.matchedPendingCount = matchedPendingCount
        }

        val subtitleHeightProgress = remember { Animatable(if (isSubtitleVisible) 1f else 0f) }
        val subtitleAlpha = remember { Animatable(if (isSubtitleVisible) 1f else 0f) }
        var isSubtitleAnimatingHeight by remember { mutableStateOf(false) }
        TrackListRowResizing(active = isSubtitleAnimatingHeight)

        LaunchedEffect(isSubtitleVisible, reducedMotion) {
            if (isSubtitleVisible) {
                if (subtitleHeightProgress.value >= 0.999f && subtitleAlpha.value >= 0.999f) {
                    isSubtitleAnimatingHeight = false
                    return@LaunchedEffect
                }
                isSubtitleAnimatingHeight = true
                try {
                    if (reducedMotion) {
                        subtitleHeightProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 85, easing = FastOutSlowInEasing)
                        )
                        subtitleAlpha.snapTo(1f)
                    } else {
                        val heightJob = launch {
                            subtitleHeightProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing)
                            )
                        }
                        snapshotFlow { subtitleHeightProgress.value }.first { it >= 0.72f }
                        val alphaJob = launch {
                            subtitleAlpha.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(durationMillis = 160, easing = LinearOutSlowInEasing)
                            )
                        }
                        heightJob.join()
                        alphaJob.join()
                    }
                } finally {
                    isSubtitleAnimatingHeight = false
                }
            } else {
                if (subtitleHeightProgress.value <= 0.001f && subtitleAlpha.value <= 0.001f) {
                    isSubtitleAnimatingHeight = false
                    return@LaunchedEffect
                }
                isSubtitleAnimatingHeight = true
                try {
                    if (reducedMotion) {
                        subtitleAlpha.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 70, easing = FastOutLinearInEasing)
                        )
                        subtitleHeightProgress.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 80, easing = FastOutSlowInEasing)
                        )
                    } else {
                        val alphaJob = launch {
                            subtitleAlpha.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 115, easing = FastOutLinearInEasing)
                            )
                        }
                        val heightJob = launch {
                            subtitleHeightProgress.animateTo(
                                targetValue = 0f,
                                animationSpec = tween(durationMillis = 220, delayMillis = 25, easing = FastOutSlowInEasing)
                            )
                        }
                        alphaJob.join()
                        heightJob.join()
                    }
                } finally {
                    isSubtitleAnimatingHeight = false
                }
            }
        }

        val hasAnimatedSubtitlePixels by remember {
            derivedStateOf { subtitleHeightProgress.value > 0.001f || subtitleAlpha.value > 0.001f }
        }
        if (isSubtitleVisible || hasAnimatedSubtitlePixels) {
            val renderedMode = if (isSubtitleVisible) subtitleMode else lastSubtitleSnapshot.mode
            val renderedTotal = if (isSubtitleVisible) totalPending else lastSubtitleSnapshot.totalPending
            val renderedStations = if (isSubtitleVisible) activeStationCount else lastSubtitleSnapshot.activeStationCount
            val renderedPickupSelected = if (isSubtitleVisible) pickupSelectedCount else lastSubtitleSnapshot.pickupSelectedCount
            val renderedShareSelected = if (isSubtitleVisible) shareSelectedCount else lastSubtitleSnapshot.shareSelectedCount
            val renderedMatched = if (isSubtitleVisible) matchedPendingCount else lastSubtitleSnapshot.matchedPendingCount
            val shiftPx = with(LocalDensity.current) { 3.dp.toPx() }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        clip = subtitleHeightProgress.value < 0.999f
                    }
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        val progress = subtitleHeightProgress.value.coerceIn(0f, 1f)
                        val animatedHeight = (placeable.height * progress).roundToInt().coerceAtLeast(0)
                        layout(placeable.width, animatedHeight) {
                            placeable.placeRelative(0, 0)
                        }
                    }
            ) {
                AnimatedContent(
                    targetState = renderedMode,
                    transitionSpec = { materialFadeThrough(durationMillis = 200) },
                    label = "home_header_subtitle_transition",
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .graphicsLayer {
                            val a = subtitleAlpha.value.coerceIn(0f, 1f)
                            alpha = a
                            translationY = (1f - a) * -shiftPx
                        }
                ) { mode ->
                    when (mode) {
                        HomeSubtitleMode.SHARE_SELECT -> Row(verticalAlignment = Alignment.CenterVertically) {
                            RollingCounterText(
                                count = renderedShareSelected,
                                prefix = "已选 ",
                                suffix = " / $renderedTotal 件",
                                style = subtitleStyle,
                                color = subtitleColor
                            )
                        }

                        HomeSubtitleMode.PICKUP_SELECT -> Row(verticalAlignment = Alignment.CenterVertically) {
                            RollingCounterText(
                                count = renderedPickupSelected,
                                prefix = "已选 ",
                                suffix = " / $renderedTotal 件",
                                style = subtitleStyle,
                                color = subtitleColor
                            )
                        }

                        HomeSubtitleMode.SEARCH_FILTER -> Row(verticalAlignment = Alignment.CenterVertically) {
                            RollingCounterText(
                                count = renderedMatched,
                                prefix = "匹配 ",
                                suffix = " / 共 $renderedTotal 件待取快递",
                                style = subtitleStyle,
                                color = subtitleColor
                            )
                        }

                        HomeSubtitleMode.PENDING_STATIONS -> Row(verticalAlignment = Alignment.CenterVertically) {
                            val stationSuffix = if (
                                io.github.mashirojkb.pickupcode.util.LocalAppLanguage.current ==
                                    io.github.mashirojkb.pickupcode.util.AppLanguage.EN &&
                                renderedStations == 1
                            ) " station" else " 个快递房"
                            RollingCounterText(
                                count = renderedTotal,
                                prefix = "当前 ",
                                suffix = " 件待取 · 分布在 ",
                                style = subtitleStyle,
                                color = subtitleColor
                            )
                            RollingCounterText(
                                count = renderedStations,
                                suffix = stationSuffix,
                                style = subtitleStyle,
                                color = subtitleColor
                            )
                        }

                        HomeSubtitleMode.PENDING_UNCLASSIFIED -> Row(verticalAlignment = Alignment.CenterVertically) {
                            RollingCounterText(
                                count = renderedTotal,
                                prefix = "当前 ",
                                suffix = " 件待取 · 待分类快递房",
                                style = subtitleStyle,
                                color = subtitleColor
                            )
                        }

                        HomeSubtitleMode.EMPTY -> Unit
                    }
                }
            }
        }

        // 首页液态玻璃待取快递搜索胶囊（参考 compose-miuix-ui/miuix InputField：严格裁切平滑展开、自动聚焦、关闭收键盘）
        AnimatedVisibility(
            visible = showSearchField,
            enter = expandVertically(
                expandFrom = Alignment.Top,
                clip = true,
                animationSpec = spring(dampingRatio = 0.88f, stiffness = 420f)
            ) + fadeIn(
                animationSpec = tween(durationMillis = 160, delayMillis = 50, easing = LinearOutSlowInEasing)
            ),
            exit = fadeOut(
                animationSpec = tween(durationMillis = 85, easing = FastOutLinearInEasing)
            ) + shrinkVertically(
                shrinkTowards = Alignment.Top,
                clip = true,
                animationSpec = spring(dampingRatio = 0.92f, stiffness = 460f)
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .background(
                            color = if (isDark) Color(0xFF1C1C1E) else Color(0xFFFFFFFF),
                            shape = AppleCorners.PillShape
                        )
                        .border(
                            width = 0.6.dp,
                            color = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF1C1C1E).copy(alpha = 0.07f),
                            shape = AppleCorners.PillShape
                        )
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
                                text = "搜索取件码、商品备注或快递房",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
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
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                        )
                    }
                    AnimatedVisibility(
                        visible = searchQuery.isNotEmpty(),
                        enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.85f, animationSpec = tween(120)),
                        exit = fadeOut(tween(80)) + scaleOut(targetScale = 0.85f, animationSpec = tween(80))
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .appleBounceClick(pressedScale = 0.90f, role = Role.Button) {
                                    onSearchQueryChange("")
                                }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.14f else 0.08f))
                            ) {
                                Icon(
                                    imageVector = AppIcons.Close,
                                    contentDescription = "清除搜索词",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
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

@Composable
private fun EmptySearchResultCard(
    query: String,
    onClearSearch: () -> Unit
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Icon(
            imageVector = AppIcons.Search,
            contentDescription = null,
            tint = primaryColor.copy(alpha = 0.72f),
            modifier = Modifier.size(34.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "未找到「$query」相关待取快递",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(12.dp))
        LiquidGlassCapsuleButton(
            onClick = onClearSearch,
            containerColor = primaryColor.copy(alpha = 0.14f),
            borderColor = primaryColor.copy(alpha = 0.26f),
            horizontalPadding = 16.dp
        ) {
            Text(
                text = "清空搜索词",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = primaryColor,
                softWrap = false,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ForwardArrowIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val tipX = w * 0.88f
        val tipY = h * 0.38f

        val stem = Path().apply {
            moveTo(w * 0.12f, h * 0.84f)
            cubicTo(
                w * 0.14f, h * 0.44f,
                w * 0.42f, tipY,
                tipX, tipY
            )
        }
        val head = Path().apply {
            moveTo(w * 0.58f, h * 0.14f)
            lineTo(tipX, tipY)
            lineTo(w * 0.58f, h * 0.62f)
        }
        val stroke = Stroke(
            width = 1.9.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        drawPath(path = stem, color = tint, style = stroke)
        drawPath(path = head, color = tint, style = stroke)
    }
}

@Composable
private fun EmptyPickupStateCard(
    hasAnyRecognitionPermission: Boolean,
    supportsScreenshotOcr: Boolean = true,
    newYearThemeEnabled: Boolean = false,
    justClearedAll: Boolean = false,
    onOpenPermissionsSettings: () -> Unit,
    onQuickAddClick: () -> Unit,
    onOpenSmsTroubleshoot: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val reducedMotion = rememberReducedMotionEnabled()
    val density = LocalDensity.current
    val secondaryBg = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFF1C1C1E).copy(alpha = 0.06f)
    val doneGreen = if (isDark) AppleGreenButtonDark else AppleGreenTextLight

    // 仅在「刚刚取完最后一个包裹」时播放一次克制的 Apple 弹簧上浮 + 动态绘钩 + 柔光涟漪
    val cardReveal = remember(justClearedAll) { Animatable(if (justClearedAll && !reducedMotion) 0f else 1f) }
    val badgePop = remember(justClearedAll) { Animatable(if (justClearedAll && !reducedMotion) 0.78f else 1f) }
    val checkStroke = remember(justClearedAll) { Animatable(if (justClearedAll && !reducedMotion) 0f else 1f) }
    val haloExpand = remember(justClearedAll) { Animatable(if (justClearedAll && !reducedMotion) 0f else 1f) }

    LaunchedEffect(justClearedAll, reducedMotion) {
        if (justClearedAll && !reducedMotion) {
            // 全程使用 Compose 动画时钟 delayMillis（替代挂钟 delay），与外层 AnimatedContent 135ms 进场点严丝合缝对齐
            launch {
                cardReveal.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 230, delayMillis = 135, easing = LinearOutSlowInEasing)
                )
            }
            launch {
                badgePop.animateTo(
                    targetValue = 0.78f,
                    animationSpec = snap(delayMillis = 175)
                )
                badgePop.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f)
                )
            }
            launch {
                checkStroke.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 320, delayMillis = 215, easing = FastOutSlowInEasing)
                )
            }
            launch {
                haloExpand.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 460, delayMillis = 195, easing = LinearOutSlowInEasing)
                )
            }
        }
    }

    val slideUpPx = with(density) { 14.dp.toPx() }
    val checkFullPath = remember { Path() }
    val checkSegmentPath = remember { Path() }
    val checkPathMeasure = remember { PathMeasure() }
    var cardRootOrigin by remember { mutableStateOf<Offset?>(null) }
    var fireworksCenterInCard by remember { mutableStateOf<Offset?>(null) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                cardRootOrigin = coords.positionInRoot()
            }
            .graphicsLayer {
                val p = cardReveal.value.coerceIn(0f, 1.05f)
                val clamped = p.coerceIn(0f, 1f)
                alpha = clamped
                translationY = (1f - p) * slideUpPx
                val scale = 0.93f + 0.07f * p
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f, 0.25f)
            }
            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
    ) {
    // 彩带层置于烟花与文字下方，并以烟花 Emoji 容器实测中心为爆炸原点环绕绽放，绝不遮挡主体或偏至文字区
    if (newYearThemeEnabled && justClearedAll) {
        NewYearClearConfettiBurst(
            play = true,
            isDark = isDark,
            originOffset = fireworksCenterInCard,
            initialRadiusDp = 22f,
            modifier = Modifier.matchParentSize()
        )
    }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 28.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(if (newYearThemeEnabled) 76.dp else 62.dp)
                .onGloballyPositioned { coords ->
                    val rootOrigin = cardRootOrigin
                    if (rootOrigin != null) {
                        val iconTopLeft = coords.positionInRoot()
                        fireworksCenterInCard = Offset(
                            x = (iconTopLeft.x - rootOrigin.x) + coords.size.width * 0.5f,
                            y = (iconTopLeft.y - rootOrigin.y) + coords.size.height * 0.5f
                        )
                    }
                }
        ) {
            if (justClearedAll && !reducedMotion) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val t = haloExpand.value.coerceIn(0f, 1f)
                    if (t in 0.01f..0.99f) {
                        val radius = size.minDimension * (0.42f + 0.28f * t)
                        val haloAlpha = (1f - t) * (1f - t) * if (isDark) 0.32f else 0.26f
                        drawCircle(
                            color = doneGreen.copy(alpha = haloAlpha),
                            radius = radius,
                            style = Stroke(width = (2.2.dp.toPx() * (1f - t * 0.5f)))
                        )
                    }
                }
            }

            if (newYearThemeEnabled) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(72.dp)
                        .graphicsLayer {
                            val s = badgePop.value
                            scaleX = s
                            scaleY = s
                        }
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_new_year_fireworks),
                        contentDescription = null,
                        modifier = Modifier.size(68.dp)
                    )
                    if (justClearedAll) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(24.dp)
                                .background(doneGreen, CircleShape)
                                .border(2.dp, if (isDark) Color(0xFF1C1C1E) else Color.White, CircleShape)
                        ) {
                            Canvas(modifier = Modifier.size(12.dp)) {
                                val progress = checkStroke.value.coerceIn(0f, 1f)
                                if (progress > 0.01f) {
                                    checkFullPath.reset()
                                    checkFullPath.moveTo(size.width * 0.14f, size.height * 0.54f)
                                    checkFullPath.lineTo(size.width * 0.40f, size.height * 0.80f)
                                    checkFullPath.lineTo(size.width * 0.86f, size.height * 0.24f)
                                    checkPathMeasure.setPath(checkFullPath, false)
                                    checkSegmentPath.reset()
                                    checkPathMeasure.getSegment(
                                        0f,
                                        checkPathMeasure.length * progress,
                                        checkSegmentPath,
                                        true
                                    )
                                    drawPath(
                                        path = checkSegmentPath,
                                        color = Color.White,
                                        style = Stroke(
                                            width = 2.1.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (justClearedAll) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(56.dp)
                        .graphicsLayer {
                            val s = badgePop.value
                            scaleX = s
                            scaleY = s
                        }
                        .background(doneGreen.copy(alpha = if (isDark) 0.20f else 0.13f), CircleShape)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .background(doneGreen, CircleShape)
                    ) {
                        Canvas(modifier = Modifier.size(20.dp)) {
                            val progress = checkStroke.value.coerceIn(0f, 1f)
                            if (progress > 0.01f) {
                                checkFullPath.reset()
                                checkFullPath.moveTo(size.width * 0.16f, size.height * 0.54f)
                                checkFullPath.lineTo(size.width * 0.41f, size.height * 0.78f)
                                checkFullPath.lineTo(size.width * 0.85f, size.height * 0.26f)
                                checkPathMeasure.setPath(checkFullPath, false)
                                checkSegmentPath.reset()
                                checkPathMeasure.getSegment(
                                    0f,
                                    checkPathMeasure.length * progress,
                                    checkSegmentPath,
                                    true
                                )
                                drawPath(
                                    path = checkSegmentPath,
                                    color = Color.White,
                                    style = Stroke(
                                        width = 2.7.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        }
                    }
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clipAppleIconSquircle()
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                ) {
                    Icon(
                        imageVector = AppIcons.Security,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = if (justClearedAll) "全部包裹已取完" else "暂无待取快递",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            softWrap = false,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = when {
                justClearedAll -> "可在下方历史包裹中随时查看记录"
                hasAnyRecognitionPermission -> "打开应用自动扫描最近 7 天取件短信"
                else -> "按需开启短信或通知权限后可自动识别取件码"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(18.dp))

        LiquidGlassCapsuleButton(
            onClick = if (hasAnyRecognitionPermission) onQuickAddClick else onOpenPermissionsSettings,
            containerColor = MaterialTheme.colorScheme.primary,
            borderColor = Color.Transparent,
            height = 42.dp,
            horizontalPadding = 20.dp
        ) {
            Icon(
                imageVector = if (hasAnyRecognitionPermission) AppIcons.Add else AppIcons.Security,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = when {
                    !hasAnyRecognitionPermission -> "去授权"
                    supportsScreenshotOcr -> "截图 / 手动添加"
                    else -> "手动添加取件码"
                },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                softWrap = false,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LiquidGlassCapsuleButton(
            onClick = onOpenSmsTroubleshoot,
            containerColor = secondaryBg,
            borderColor = Color.Transparent,
            height = 38.dp,
            horizontalPadding = 16.dp
        ) {
            Icon(
                imageVector = AppIcons.HelpOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "短信读不到？点此排查",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1
            )
        }
    }
    }
}

@Composable
private fun HistoryPackagesBannerCard(
    pickedUpCount: Int,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
            .appleBounceClick(pressedScale = 0.982f, highlightAlpha = 0.06f) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(32.dp)
                    .clipAppleIconSquircle()
                    .background(statusGreen)
            ) {
                Icon(
                    imageVector = AppIcons.History,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "历史包裹",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            RollingCounterText(
                count = pickedUpCount,
                suffix = " 件",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.SemiBold
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = AppIcons.ArrowForwardIos,
                contentDescription = "查看历史包裹",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}
