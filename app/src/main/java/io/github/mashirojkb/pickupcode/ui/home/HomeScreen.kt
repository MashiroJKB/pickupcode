package io.github.mashirojkb.pickupcode.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.UnfoldLess
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.tanh
import io.github.mashirojkb.pickupcode.data.local.HomeSectionType
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.ui.components.CAPSULE_INT_SIZE_SPRING
import io.github.mashirojkb.pickupcode.ui.components.CAPSULE_MOTION_SPRING
import io.github.mashirojkb.pickupcode.ui.components.GLASS_FADE_IN_EASING
import io.github.mashirojkb.pickupcode.ui.components.GLASS_FADE_OUT_EASING
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeBannersSection
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.StationGroupCard
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeLight
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass

data class StationGroupSection(
    val stationNumber: Int,
    val badgeNumber: Int?,
    val displayName: String,
    val items: List<PickupItemEntity>
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    items: List<PickupItemEntity>,
    stationRules: List<StationRule>,
    pickupSortMode: PickupSortMode = PickupSortMode.NAME_ASC,
    manualPickupOrder: List<Long> = emptyList(),
    homeSectionOrder: List<HomeSectionType> = HomeSectionType.DEFAULT_ORDER,
    isDataReady: Boolean = true,
    selectedItemIds: Set<Long>,
    isShareSelectionMode: Boolean,
    shareSelectedIds: Set<Long>,
    showCainiaoAppIdentityBanner: Boolean,
    showCainiaoIdentityBanner: Boolean,
    showTaobaoIdentityBanner: Boolean,
    showPinduoduoIdentityBanner: Boolean,
    showJdIdentityBanner: Boolean,
    showDouyinIdentityBanner: Boolean,
    identityCodeOrder: List<IdentityCodeType> = IdentityCodeType.entries,
    hasSmsPermission: Boolean,
    onEnterShareMode: () -> Unit,
    onConfirmShare: () -> Unit,
    onExitShareMode: () -> Unit,
    onToggleSelectAllForShare: () -> Unit,
    onToggleSelectAllForPickup: () -> Unit,
    onClearPickupSelection: () -> Unit,
    onToggleShareItem: (PickupItemEntity) -> Unit,
    onRequestSmsPermission: () -> Unit,
    onQuickAddClick: () -> Unit,
    onQuickAddToStation: (Int) -> Unit,
    onToggleSelectItem: (PickupItemEntity) -> Unit,
    onLongPressItem: (PickupItemEntity) -> Unit,
    onClickMoreActions: (PickupItemEntity) -> Unit,
    onClickProductRemark: (PickupItemEntity) -> Unit,
    onMarkStationAllPickedUp: (stationDisplayName: String, stationItems: List<PickupItemEntity>) -> Unit = { _, _ -> },
    onReorderStationItems: (List<Long>) -> Unit = {},
    isRefreshingSms: Boolean = false,
    onPullRefreshStart: () -> Unit = {},
    onRefreshSms: () -> Unit = {},
    onOpenHistoryPackages: () -> Unit,
    onFeedbackMessage: (String) -> Unit,
    listState: LazyListState = rememberLazyListState(),
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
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
        showCainiaoAppIdentityBanner,
        showCainiaoIdentityBanner,
        showTaobaoIdentityBanner,
        showPinduoduoIdentityBanner,
        showJdIdentityBanner,
        showDouyinIdentityBanner,
        identityCodeOrder
    ) {
        SettingsDataStore.normalizeIdentityCodeOrder(identityCodeOrder).filter { type ->
            when (type) {
                IdentityCodeType.CAINIAO_APP -> showCainiaoAppIdentityBanner
                IdentityCodeType.CAINIAO -> showCainiaoIdentityBanner
                IdentityCodeType.TAOBAO -> showTaobaoIdentityBanner
                IdentityCodeType.PINDUODUO -> showPinduoduoIdentityBanner
                IdentityCodeType.JD -> showJdIdentityBanner
                IdentityCodeType.DOUYIN -> showDouyinIdentityBanner
            }
        }
    }

    var isSearchExpanded by remember { mutableStateOf(false) }
    var pendingSearchQuery by remember { mutableStateOf("") }
    LaunchedEffect(isShareSelectionMode, selectedItemIds.isNotEmpty(), pendingItems.isEmpty()) {
        if (isShareSelectionMode || selectedItemIds.isNotEmpty() || pendingItems.isEmpty()) {
            if (isSearchExpanded) {
                isSearchExpanded = false
                pendingSearchQuery = ""
            }
        }
    }
    BackHandler(enabled = isSearchExpanded) {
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

    val groupedSections = remember(displayedPendingItems, stationRules, pickupSortMode, manualPickupOrder) {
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
                StationGroupSection(
                    stationNumber = stationNum,
                    badgeNumber = null,
                    displayName = displayName,
                    items = PickupItemEntity.sortItems(
                        items = groupItems,
                        sortMode = pickupSortMode,
                        manualOrderIds = manualPickupOrder
                    )
                )
            }
            .sortedBy { section ->
                if (section.stationNumber == 0) -1
                else orderMap[section.stationNumber] ?: (1000 + section.stationNumber)
            }
    }

    val allStationNumbers = remember(groupedSections) {
        groupedSections.map { it.stationNumber }.toSet()
    }
    var collapsedStationNumbers by remember { mutableStateOf<Set<Int>>(emptySet()) }
    LaunchedEffect(isDataReady, allStationNumbers) {
        if (!isDataReady) return@LaunchedEffect
        if (collapsedStationNumbers.any { it !in allStationNumbers }) {
            collapsedStationNumbers = collapsedStationNumbers.intersect(allStationNumbers)
        }
    }
    val areAllStationsCollapsed = allStationNumbers.isNotEmpty() &&
        allStationNumbers.all { it in collapsedStationNumbers }

    // 首页液态玻璃下拉刷新（仅在列表顶部垂直下拉时生效，绝不抢占水平切页或手动排序拖拽）
    val triggerPullPx = remember(density) { with(density) { 68.dp.toPx() } }
    val restingPullPx = remember(density) { with(density) { 54.dp.toPx() } }
    val maxPullPx = remember(density) { with(density) { 112.dp.toPx() } }
    val pullOffsetAnim = remember { Animatable(0f) }
    var rawPullDistancePx by remember { mutableFloatStateOf(0f) }
    var crossedTriggerHaptic by remember { mutableStateOf(false) }
    val pullRefreshEnabled = !isShareSelectionMode && selectedItemIds.isEmpty()
    val latestPullRefreshEnabled by rememberUpdatedState(pullRefreshEnabled)
    val latestIsRefreshing by rememberUpdatedState(isRefreshingSms)
    val latestOnPullRefreshStart by rememberUpdatedState(onPullRefreshStart)
    val latestOnRefreshSms by rememberUpdatedState(onRefreshSms)

    LaunchedEffect(isRefreshingSms) {
        if (isRefreshingSms) {
            pullOffsetAnim.animateTo(
                targetValue = restingPullPx,
                animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)
            )
        } else {
            rawPullDistancePx = 0f
            crossedTriggerHaptic = false
            if (pullOffsetAnim.value > 0.5f) {
                pullOffsetAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)
                )
            }
        }
    }

    val pullNestedScroll = remember(listState, triggerPullPx, restingPullPx, maxPullPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y < 0f && rawPullDistancePx > 0f && !latestIsRefreshing) {
                    val prev = rawPullDistancePx
                    val next = (prev + available.y).coerceAtLeast(0f)
                    rawPullDistancePx = next
                    val damped = computePullRefreshOffsetPx(next, maxPullPx)
                    if (damped < triggerPullPx) {
                        crossedTriggerHaptic = false
                    }
                    coroutineScope.launch { pullOffsetAnim.snapTo(damped) }
                    return Offset(0f, next - prev)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput &&
                    available.y > 0f &&
                    latestPullRefreshEnabled &&
                    !latestIsRefreshing &&
                    listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0
                ) {
                    if (rawPullDistancePx == 0f) {
                        // 连续下拉刷新时第一时间收起旧提示胶囊，避免「已是最新」遮挡扫描胶囊
                        latestOnPullRefreshStart()
                    }
                    rawPullDistancePx = (rawPullDistancePx + available.y).coerceAtMost(maxPullPx * 4f)
                    val damped = computePullRefreshOffsetPx(rawPullDistancePx, maxPullPx)
                    if (damped >= triggerPullPx && !crossedTriggerHaptic) {
                        crossedTriggerHaptic = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    coroutineScope.launch { pullOffsetAnim.snapTo(damped) }
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (rawPullDistancePx > 0f && !latestIsRefreshing) {
                    val damped = computePullRefreshOffsetPx(rawPullDistancePx, maxPullPx)
                    rawPullDistancePx = 0f
                    crossedTriggerHaptic = false
                    if (damped >= triggerPullPx && latestPullRefreshEnabled) {
                        coroutineScope.launch {
                            pullOffsetAnim.animateTo(
                                targetValue = restingPullPx,
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)
                            )
                        }
                        latestOnRefreshSms()
                    } else {
                        coroutineScope.launch {
                            pullOffsetAnim.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f)
                            )
                        }
                    }
                    return Velocity(0f, available.y)
                }
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(pullNestedScroll)
    ) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationY = pullOffsetAnim.value * 0.42f
            },
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusBarTop + 12.dp,
            bottom = 112.dp + navBarBottom
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "home_header", contentType = "header") {
            val pendingCount = pendingItems.size
            val pendingIds = remember(pendingItems) {
                pendingItems.asSequence().map { it.id }.toSet()
            }
            val activePickupSelectedCount = remember(pendingIds, selectedItemIds) {
                selectedItemIds.count { it in pendingIds }
            }
            val activeShareSelectedCount = remember(pendingIds, shareSelectedIds) {
                shareSelectedIds.count { it in pendingIds }
            }
            HomeTopHeader(
                totalPending = pendingCount,
                activeStationCount = activeStationCount,
                hasSmsPermission = hasSmsPermission,
                hasStationGroups = isDataReady && pendingCount > 0,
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
                allSelectedForPickup = pendingCount > 0 && activePickupSelectedCount == pendingCount,
                isShareSelectionMode = isShareSelectionMode,
                shareSelectedCount = activeShareSelectedCount,
                allSelectedForShare = pendingCount > 0 && activeShareSelectedCount == pendingCount,
                onEnterShareMode = onEnterShareMode,
                onConfirmShare = onConfirmShare,
                onExitShareMode = onExitShareMode,
                onToggleSelectAllForShare = onToggleSelectAllForShare,
                onToggleSelectAllForPickup = onToggleSelectAllForPickup,
                onClearPickupSelection = onClearPickupSelection,
                onRequestSmsPermission = onRequestSmsPermission,
                isDark = isDark
            )
        }

        if (isDataReady) {
            for (sectionType in homeSectionOrder) {
                when (sectionType) {
                    HomeSectionType.IDENTITY_CODES -> {
                        // 身份码入口：开启 1 个时显示完整 Banner；开启 2～6 个时平滑切换为对称图标模式
                        if (enabledIdentityTypes.isNotEmpty()) {
                            item(key = "identity_code_section", contentType = "banner") {
                                IdentityCodeBannersSection(
                                    enabledTypes = enabledIdentityTypes,
                                    onFeedbackMessage = onFeedbackMessage
                                )
                            }
                        }
                    }

                    HomeSectionType.PICKUP_LIST -> {
                        if (groupedSections.isEmpty()) {
                            item(key = "empty_state", contentType = "empty") {
                                if (isSearchExpanded && pendingSearchQuery.isNotBlank() && pendingItems.isNotEmpty()) {
                                    EmptySearchResultCard(
                                        query = pendingSearchQuery,
                                        onClearSearch = { pendingSearchQuery = "" }
                                    )
                                } else {
                                    EmptyPickupStateCard(
                                        hasSmsPermission = hasSmsPermission,
                                        onRequestSmsPermission = onRequestSmsPermission,
                                        onQuickAddClick = onQuickAddClick
                                    )
                                }
                            }
                        } else {
                            items(
                                items = groupedSections,
                                key = { section -> "station_group_${section.stationNumber}" },
                                contentType = { "station_group" }
                            ) { section ->
                                val isSearchingNow = isSearchExpanded && pendingSearchQuery.isNotBlank()
                                val isExpanded = isSearchingNow || section.stationNumber !in collapsedStationNumbers
                                StationGroupCard(
                                    stationNumber = section.stationNumber,
                                    badgeNumber = section.badgeNumber,
                                    stationDisplayName = section.displayName,
                                    items = section.items,
                                    selectedItemIds = if (isShareSelectionMode) shareSelectedIds else selectedItemIds,
                                    isShareSelectionMode = isShareSelectionMode,
                                    isManualSortMode = pickupSortMode == PickupSortMode.MANUAL && !isSearchingNow,
                                    isExpanded = isExpanded,
                                    onToggleExpand = {
                                        collapsedStationNumbers = if (isExpanded) {
                                            collapsedStationNumbers + section.stationNumber
                                        } else {
                                            collapsedStationNumbers - section.stationNumber
                                        }
                                    },
                                    onToggleSelectItem = if (isShareSelectionMode) onToggleShareItem else onToggleSelectItem,
                                    onLongPressItem = onLongPressItem,
                                    onClickMoreActions = onClickMoreActions,
                                    onClickProductRemark = onClickProductRemark,
                                    onQuickAddToStation = { onQuickAddToStation(section.stationNumber) },
                                    onMarkStationAllPickedUp = {
                                        onMarkStationAllPickedUp(section.displayName, section.items)
                                    },
                                    onReorderItems = onReorderStationItems,
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                        placementSpec = null,
                                        fadeOutSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                                    )
                                )
                            }
                        }
                    }

                    HomeSectionType.HISTORY_PACKAGES -> {
                        // 历史包裹入口卡片（永久保存取件记录，点击弹窗查看或恢复）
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

        // 顶部液态玻璃下拉刷新胶囊（零 shadowElevation，derivedStateOf 仅在阈值跨越时切文案，下拉位移全程 graphicsLayer 零重组）
        val showPullIndicator by remember(isRefreshingSms) {
            derivedStateOf { isRefreshingSms || pullOffsetAnim.value > 2f }
        }
        val readyToRefresh by remember(isRefreshingSms, triggerPullPx) {
            derivedStateOf { isRefreshingSms || pullOffsetAnim.value >= triggerPullPx }
        }
        if (showPullIndicator) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = statusBarTop + 6.dp)
                    .graphicsLayer {
                        val visualProgress = (pullOffsetAnim.value / restingPullPx).coerceIn(0f, 1f)
                        alpha = visualProgress
                        scaleX = 0.86f + 0.14f * visualProgress
                        scaleY = 0.86f + 0.14f * visualProgress
                        translationY = (pullOffsetAnim.value * 0.24f - 10.dp.toPx() * (1f - visualProgress))
                    }
                    .liquidGlass(
                        cornerRadius = AppleCorners.Pill,
                        tintColor = if (readyToRefresh) MaterialTheme.colorScheme.primary else Color.Transparent
                    )
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                if (isRefreshingSms) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = if (readyToRefresh) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier
                            .size(15.dp)
                            .graphicsLayer {
                                rotationZ = (pullOffsetAnim.value / triggerPullPx).coerceIn(0f, 1.2f) * 180f
                            }
                    )
                }
                Text(
                    text = when {
                        isRefreshingSms -> "正在扫描短信..."
                        readyToRefresh -> "松手立即扫描"
                        else -> "下拉扫描短信"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    ),
                    color = if (readyToRefresh) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    softWrap = false,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * 首页下拉刷新双曲正切橡皮筋阻尼位移曲线：小幅下拉跟手，逼近上限平缓收束不拉飞。
 */
internal fun computePullRefreshOffsetPx(rawPullPx: Float, maxPullPx: Float): Float {
    if (rawPullPx <= 0f || maxPullPx <= 0f) return 0f
    return maxPullPx * tanh(rawPullPx / (maxPullPx * 1.45f))
}

private enum class HomeHeaderMode {
    NORMAL,
    PICKUP_SELECT,
    SHARE_SELECT
}

@Composable
private fun HomeTopHeader(
    totalPending: Int,
    activeStationCount: Int,
    hasSmsPermission: Boolean,
    hasStationGroups: Boolean,
    areAllStationsCollapsed: Boolean,
    onToggleCollapseAllStations: () -> Unit,
    isSearchExpanded: Boolean,
    searchQuery: String,
    matchedPendingCount: Int,
    onToggleSearch: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    pickupSelectedCount: Int,
    allSelectedForPickup: Boolean,
    isShareSelectionMode: Boolean,
    shareSelectedCount: Int,
    allSelectedForShare: Boolean,
    onEnterShareMode: () -> Unit,
    onConfirmShare: () -> Unit,
    onExitShareMode: () -> Unit,
    onToggleSelectAllForShare: () -> Unit,
    onToggleSelectAllForPickup: () -> Unit,
    onClearPickupSelection: () -> Unit,
    onRequestSmsPermission: () -> Unit,
    isDark: Boolean
) {
    val haptic = LocalHapticFeedback.current
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val primaryColor = MaterialTheme.colorScheme.primary
    val headerMode = when {
        isShareSelectionMode -> HomeHeaderMode.SHARE_SELECT
        pickupSelectedCount > 0 -> HomeHeaderMode.PICKUP_SELECT
        else -> HomeHeaderMode.NORMAL
    }
    val showSelectAllOnLeft = headerMode != HomeHeaderMode.NORMAL
    val isAllSelected = if (headerMode == HomeHeaderMode.SHARE_SELECT) {
        allSelectedForShare
    } else {
        allSelectedForPickup
    }
    // 退场期间保持「全选」最后一次选中配色，防止点击「取消」时从实心蓝闪烁变回浅蓝
    val lastAllSelectedHolder = remember { object { var value = false } }
    if (showSelectAllOnLeft) {
        lastAllSelectedHolder.value = isAllSelected
    }
    val displayedAllSelected = if (showSelectAllOnLeft) isAllSelected else lastAllSelectedHolder.value

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
        ) {
            AnimatedContent(
                targetState = showSelectAllOnLeft,
                transitionSpec = {
                    (fadeIn(animationSpec = tween(durationMillis = 160, easing = GLASS_FADE_IN_EASING)) +
                        scaleIn(
                            initialScale = 0.90f,
                            transformOrigin = TransformOrigin(0f, 0.5f),
                            animationSpec = CAPSULE_MOTION_SPRING
                        )) togetherWith
                        (fadeOut(animationSpec = tween(durationMillis = 110, easing = GLASS_FADE_OUT_EASING)) +
                            scaleOut(
                                targetScale = 0.90f,
                                transformOrigin = TransformOrigin(0f, 0.5f),
                                animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                            )) using SizeTransform(clip = false) { _, _ -> CAPSULE_INT_SIZE_SPRING }
                },
                contentAlignment = Alignment.CenterStart,
                label = "home_header_left_transition",
                modifier = Modifier.weight(1f, fill = false)
            ) { inSelectAllMode ->
                if (inSelectAllMode) {
                    val selectAllBg by animateColorAsState(
                        targetValue = if (displayedAllSelected) primaryColor else primaryColor.copy(alpha = 0.14f),
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                        label = "select_all_pill_bg"
                    )
                    val selectAllFg by animateColorAsState(
                        targetValue = if (displayedAllSelected) Color.White else primaryColor,
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                        label = "select_all_pill_fg"
                    )
                    val selectAllBorder by animateColorAsState(
                        targetValue = if (displayedAllSelected) {
                            Color.White.copy(alpha = 0.34f)
                        } else {
                            primaryColor.copy(alpha = if (isDark) 0.30f else 0.22f)
                        },
                        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                        label = "select_all_pill_border"
                    )
                    LiquidGlassCapsuleButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (headerMode == HomeHeaderMode.SHARE_SELECT) {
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
                            imageVector = Icons.Rounded.DoneAll,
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
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "取件码",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            softWrap = false,
                            maxLines = 1
                        )
                        if (!hasSmsPermission) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(statusAmber.copy(alpha = 0.15f), AppleCorners.PillShape)
                                    .border(0.75.dp, statusAmber.copy(alpha = 0.30f), AppleCorners.PillShape)
                                    .clip(AppleCorners.PillShape)
                                    .appleBounceClick(pressedScale = 0.95f, onClick = onRequestSmsPermission)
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
                                    text = "授权短信",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusAmber,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.animateContentSize(animationSpec = CAPSULE_INT_SIZE_SPRING)
            ) {
                // 正常模式且存在待取包裹时，在「收起」左侧提供同色液态玻璃搜索图标，以及「收起/展开」胶囊
                AnimatedVisibility(
                    visible = headerMode == HomeHeaderMode.NORMAL && hasStationGroups,
                    enter = fadeIn(
                        animationSpec = tween(durationMillis = 160, easing = GLASS_FADE_IN_EASING)
                    ) + scaleIn(
                        initialScale = 0.86f,
                        transformOrigin = TransformOrigin(1f, 0.5f),
                        animationSpec = CAPSULE_MOTION_SPRING
                    ) + expandHorizontally(
                        expandFrom = Alignment.End,
                        clip = false,
                        animationSpec = CAPSULE_INT_SIZE_SPRING
                    ),
                    exit = fadeOut(
                        animationSpec = tween(durationMillis = 100, easing = GLASS_FADE_OUT_EASING)
                    ) + scaleOut(
                        targetScale = 0.86f,
                        transformOrigin = TransformOrigin(1f, 0.5f),
                        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                    ) + shrinkHorizontally(
                        shrinkTowards = Alignment.End,
                        clip = false,
                        animationSpec = CAPSULE_INT_SIZE_SPRING
                    )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val headerPillBg = primaryColor.copy(alpha = if (isDark) 0.18f else 0.13f)
                        val headerPillBorder = primaryColor.copy(alpha = if (isDark) 0.30f else 0.22f)
                        val searchBg by animateColorAsState(
                            targetValue = if (isSearchExpanded) primaryColor else headerPillBg,
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                            label = "home_search_btn_bg"
                        )
                        val searchFg by animateColorAsState(
                            targetValue = if (isSearchExpanded) Color.White else primaryColor,
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                            label = "home_search_btn_fg"
                        )
                        val searchBorder by animateColorAsState(
                            targetValue = if (isSearchExpanded) Color.White.copy(alpha = 0.34f) else headerPillBorder,
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                            label = "home_search_btn_border"
                        )

                        // 「收起」左侧同色系搜索图标按钮（搜索未取快递）
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .background(searchBg, CircleShape)
                                .border(0.8.dp, searchBorder, CircleShape)
                                .clip(CircleShape)
                                .appleBounceClick(pressedScale = 0.92f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleSearch()
                                }
                        ) {
                            Icon(
                                imageVector = if (isSearchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = if (isSearchExpanded) "关闭搜索" else "搜索待取快递",
                                tint = searchFg,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        if (hasSmsPermission) {
                            LiquidGlassCapsuleButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleCollapseAllStations()
                                },
                                containerColor = headerPillBg,
                                borderColor = headerPillBorder,
                                horizontalPadding = 11.dp
                            ) {
                                AnimatedContent(
                                    targetState = areAllStationsCollapsed,
                                    transitionSpec = {
                                        (fadeIn(
                                            animationSpec = tween(durationMillis = 140, easing = GLASS_FADE_IN_EASING)
                                        ) + scaleIn(
                                            initialScale = 0.92f,
                                            animationSpec = CAPSULE_MOTION_SPRING
                                        )) togetherWith (fadeOut(
                                            animationSpec = tween(durationMillis = 90, easing = GLASS_FADE_OUT_EASING)
                                        ) + scaleOut(
                                            targetScale = 0.92f,
                                            animationSpec = tween(durationMillis = 90)
                                        )) using SizeTransform(clip = false) { _, _ -> CAPSULE_INT_SIZE_SPRING }
                                    },
                                    label = "collapse_all_button_content"
                                ) { collapsed ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (collapsed) {
                                                Icons.Rounded.UnfoldMore
                                            } else {
                                                Icons.Rounded.UnfoldLess
                                            },
                                            contentDescription = if (collapsed) "一键展开" else "一键收起",
                                            tint = primaryColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = if (collapsed) "展开" else "收起",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            ),
                                            color = primaryColor,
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
                                    .border(0.8.dp, headerPillBorder, CircleShape)
                                    .clip(CircleShape)
                                    .appleBounceClick(pressedScale = 0.93f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleCollapseAllStations()
                                    }
                            ) {
                                Icon(
                                    imageVector = if (areAllStationsCollapsed) {
                                        Icons.Rounded.UnfoldMore
                                    } else {
                                        Icons.Rounded.UnfoldLess
                                    },
                                    contentDescription = if (areAllStationsCollapsed) "一键展开" else "一键收起",
                                    tint = primaryColor,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }

                // 正常模式展示「分享取件码」；任意勾选模式（普通勾选或分享勾选>=1项）均平滑形变为「分享已选」
                val showShareActionButton = headerMode != HomeHeaderMode.SHARE_SELECT || shareSelectedCount > 0
                val lastShareLabelHolder = remember { object { var label = "分享取件码" } }
                if (showShareActionButton) {
                    lastShareLabelHolder.label = if (headerMode == HomeHeaderMode.NORMAL) "分享取件码" else "分享已选"
                }
                val shareActionLabel = if (showShareActionButton) {
                    if (headerMode == HomeHeaderMode.NORMAL) "分享取件码" else "分享已选"
                } else {
                    lastShareLabelHolder.label
                }
                AnimatedVisibility(
                    visible = showShareActionButton,
                    enter = fadeIn(
                        animationSpec = tween(durationMillis = 160, easing = GLASS_FADE_IN_EASING)
                    ) + scaleIn(
                        initialScale = 0.88f,
                        transformOrigin = TransformOrigin(1f, 0.5f),
                        animationSpec = CAPSULE_MOTION_SPRING
                    ) + expandHorizontally(
                        expandFrom = Alignment.End,
                        clip = false,
                        animationSpec = CAPSULE_INT_SIZE_SPRING
                    ),
                    exit = fadeOut(
                        animationSpec = tween(durationMillis = 100, easing = GLASS_FADE_OUT_EASING)
                    ) + scaleOut(
                        targetScale = 0.88f,
                        transformOrigin = TransformOrigin(1f, 0.5f),
                        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                    ) + shrinkHorizontally(
                        shrinkTowards = Alignment.End,
                        clip = false,
                        animationSpec = CAPSULE_INT_SIZE_SPRING
                    )
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LiquidGlassCapsuleButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (headerMode == HomeHeaderMode.SHARE_SELECT) {
                                    onConfirmShare()
                                } else {
                                    onEnterShareMode()
                                }
                            },
                            containerColor = primaryColor.copy(alpha = if (isDark) 0.18f else 0.13f),
                            borderColor = primaryColor.copy(alpha = if (isDark) 0.30f else 0.22f),
                            horizontalPadding = 12.dp,
                            modifier = Modifier.animateContentSize(animationSpec = CAPSULE_INT_SIZE_SPRING)
                        ) {
                            ForwardArrowIcon(
                                tint = primaryColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            AnimatedContent(
                                targetState = shareActionLabel,
                                transitionSpec = {
                                    fadeIn(
                                        animationSpec = tween(durationMillis = 150, easing = GLASS_FADE_IN_EASING)
                                    ) togetherWith fadeOut(
                                        animationSpec = tween(durationMillis = 90, easing = GLASS_FADE_OUT_EASING)
                                    ) using SizeTransform(clip = false) { _, _ -> CAPSULE_INT_SIZE_SPRING }
                                },
                                label = "share_label_morph"
                            ) { label ->
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    ),
                                    color = primaryColor,
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                        AnimatedVisibility(
                            visible = headerMode != HomeHeaderMode.NORMAL,
                            enter = expandHorizontally(clip = false, animationSpec = CAPSULE_INT_SIZE_SPRING),
                            exit = shrinkHorizontally(clip = false, animationSpec = CAPSULE_INT_SIZE_SPRING)
                        ) {
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                    }
                }

                // 最右侧：仅在勾选/分享选择状态下平滑展开「取消」按钮
                AnimatedVisibility(
                    visible = headerMode != HomeHeaderMode.NORMAL,
                    enter = fadeIn(
                        animationSpec = tween(durationMillis = 160, easing = GLASS_FADE_IN_EASING)
                    ) + scaleIn(
                        initialScale = 0.88f,
                        transformOrigin = TransformOrigin(1f, 0.5f),
                        animationSpec = CAPSULE_MOTION_SPRING
                    ) + expandHorizontally(
                        expandFrom = Alignment.End,
                        clip = false,
                        animationSpec = CAPSULE_INT_SIZE_SPRING
                    ),
                    exit = fadeOut(
                        animationSpec = tween(durationMillis = 100, easing = GLASS_FADE_OUT_EASING)
                    ) + scaleOut(
                        targetScale = 0.88f,
                        transformOrigin = TransformOrigin(1f, 0.5f),
                        animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing)
                    ) + shrinkHorizontally(
                        shrinkTowards = Alignment.End,
                        clip = false,
                        animationSpec = CAPSULE_INT_SIZE_SPRING
                    )
                ) {
                    LiquidGlassCapsuleButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (isShareSelectionMode) {
                                onExitShareMode()
                            } else {
                                onClearPickupSelection()
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.onSurface.copy(
                            alpha = if (isDark) 0.14f else 0.075f
                        ),
                        borderColor = MaterialTheme.colorScheme.onSurface.copy(
                            alpha = if (isDark) 0.16f else 0.10f
                        ),
                        horizontalPadding = 16.dp
                    ) {
                        Text(
                            text = "取消",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // 首页待取快递搜索栏（点击顶栏搜索图标平滑展开，支持按取件码/备注/快递房实时筛选）
        AnimatedVisibility(
            visible = isSearchExpanded && headerMode == HomeHeaderMode.NORMAL,
            enter = expandVertically(
                expandFrom = Alignment.Top,
                clip = false,
                animationSpec = CAPSULE_INT_SIZE_SPRING
            ) + fadeIn(animationSpec = tween(durationMillis = 160, easing = GLASS_FADE_IN_EASING)),
            exit = shrinkVertically(
                shrinkTowards = Alignment.Top,
                clip = false,
                animationSpec = CAPSULE_INT_SIZE_SPRING
            ) + fadeOut(animationSpec = tween(durationMillis = 110, easing = GLASS_FADE_OUT_EASING))
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        text = "搜索待取取件码、备注或快递房",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = primaryColor,
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchQueryChange("") },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "清除搜索词",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(AppleCorners.InnerCard),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 4.dp)
            )
        }

        Text(
            text = when {
                isShareSelectionMode ->
                    "已选 $shareSelectedCount / $totalPending 件 · 点击卡片或「全选」"
                pickupSelectedCount > 0 ->
                    "已选 $pickupSelectedCount / $totalPending 件 · 可底部操作或直接分享"
                isSearchExpanded && searchQuery.isNotBlank() ->
                    "匹配 $matchedPendingCount / 共 $totalPending 件待取快递"
                totalPending > 0 && activeStationCount > 0 ->
                    "当前 $totalPending 件待取 · 分布在 $activeStationCount 个快递房"
                totalPending > 0 ->
                    "当前 $totalPending 件待取 · 待分类快递房"
                else ->
                    "每次打开自动扫描最近 7 天取件短信"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp)
        )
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
            imageVector = Icons.Rounded.Search,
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
    hasSmsPermission: Boolean,
    onRequestSmsPermission: () -> Unit,
    onQuickAddClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(cornerRadius = AppleCorners.OuterCard)
            .padding(horizontal = 24.dp, vertical = 32.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.09f), CircleShape)
                .border(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.20f), CircleShape)
                .clip(CircleShape)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(46.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f), CircleShape)
                    .clip(CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(25.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "暂无待取快递",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            softWrap = false,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (hasSmsPermission) {
                "每次打开自动扫描最近 7 天取件短信\n也可点击底部「+」手动添加"
            } else {
                "授予短信读取权限后\n每次打开将自动扫描最近 7 天取件短信"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = if (hasSmsPermission) onQuickAddClick else onRequestSmsPermission,
            shape = AppleCorners.InnerCardShape
        ) {
            Icon(
                imageVector = if (hasSmsPermission) Icons.Rounded.Add else Icons.Rounded.Security,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (hasSmsPermission) "添加取件码" else "授权短信读取",
                fontWeight = FontWeight.Bold,
                softWrap = false,
                maxLines = 1
            )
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
            .liquidGlass(
                cornerRadius = AppleCorners.OuterCard,
                tintColor = statusGreen
            )
            .appleBounceClick(pressedScale = 0.982f, highlightAlpha = 0.08f) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "历史包裹",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "取件记录永久保存 · 点击查看",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "$pickedUpCount",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = statusGreen,
                    softWrap = false,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = "件",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = false,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .background(statusGreen.copy(alpha = if (isDark) 0.18f else 0.13f), CircleShape)
                    .border(0.75.dp, statusGreen.copy(alpha = if (isDark) 0.30f else 0.22f), CircleShape)
                    .clip(CircleShape)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                    contentDescription = "查看历史包裹",
                    tint = statusGreen,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}
