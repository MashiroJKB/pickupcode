package io.github.mashirojkb.pickupcode

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.ui.PickupViewModel
import io.github.mashirojkb.pickupcode.ui.components.AppTab
import io.github.mashirojkb.pickupcode.ui.components.CAPSULE_INT_OFFSET_SPRING
import io.github.mashirojkb.pickupcode.ui.components.CAPSULE_INT_SIZE_SPRING
import io.github.mashirojkb.pickupcode.ui.components.CAPSULE_MOTION_SPRING
import io.github.mashirojkb.pickupcode.ui.components.GLASS_FADE_IN_EASING
import io.github.mashirojkb.pickupcode.ui.components.GLASS_FADE_OUT_EASING
import io.github.mashirojkb.pickupcode.ui.components.HomeBottomFloatingBar
import io.github.mashirojkb.pickupcode.ui.home.AddOrPastePickupDialog
import io.github.mashirojkb.pickupcode.ui.home.DialogOverlayHost
import io.github.mashirojkb.pickupcode.ui.home.DialogOverlayHostState
import io.github.mashirojkb.pickupcode.ui.home.EditProductRemarkDialog
import io.github.mashirojkb.pickupcode.ui.home.HomeScreen
import io.github.mashirojkb.pickupcode.ui.home.LocalDialogOverlayHost
import io.github.mashirojkb.pickupcode.ui.home.LongPressQuickActionDialog
import io.github.mashirojkb.pickupcode.ui.home.PickedUpHistoryDialog
import io.github.mashirojkb.pickupcode.ui.home.RawMessageDetailDialog
import io.github.mashirojkb.pickupcode.ui.home.SharePickupMethodDialog
import io.github.mashirojkb.pickupcode.ui.home.SmsOnboardingPermissionDialog
import io.github.mashirojkb.pickupcode.ui.home.SmsOnboardingStep
import io.github.mashirojkb.pickupcode.ui.home.StationCountSetupDialog
import io.github.mashirojkb.pickupcode.ui.home.copyPickupCodeToClipboard
import io.github.mashirojkb.pickupcode.ui.settings.SettingsScreen
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.FloatingLiquidGlassSurface
import io.github.mashirojkb.pickupcode.ui.theme.LiquidGlassBackdrop
import io.github.mashirojkb.pickupcode.ui.theme.LiquidGlassBackdropState
import io.github.mashirojkb.pickupcode.ui.theme.LocalLiquidGlassBackdropState
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeTheme
import io.github.mashirojkb.pickupcode.util.PickupShareHelper
import io.github.mashirojkb.pickupcode.util.RestrictedSettingsHelper
import io.github.mashirojkb.pickupcode.util.RestrictedSettingsState
import io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

class MainActivity : ComponentActivity() {

    private val viewModel: PickupViewModel by viewModels {
        val app = application as PickupApplication
        PickupViewModel.Factory(app.repository, app.settingsDataStore)
    }

    private var openHomeSignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enableHighRefreshRate()

        setContent {
            val isDark = isSystemInDarkTheme()
            DisposableEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { isDark },
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT
                    ) { isDark }
                )
                onDispose {}
            }

            PickupCodeTheme(darkTheme = isDark) {
                PickupMainApp(
                    viewModel = viewModel,
                    openHomeSignal = openHomeSignal
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openHomeSignal++
    }

    override fun onResume() {
        super.onResume()
        enableHighRefreshRate()
    }

    /**
     * 适配 120Hz / 最高刷新率显示模式
     */
    private fun enableHighRefreshRate() {
        try {
            val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return

            val modes = currentDisplay.supportedModes
            val currentMode = currentDisplay.mode
            val bestMode = modes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: modes.maxByOrNull { it.refreshRate }

            if (bestMode != null) {
                val layoutParams = window.attributes
                if (layoutParams.preferredDisplayModeId != bestMode.modeId) {
                    layoutParams.preferredDisplayModeId = bestMode.modeId
                    layoutParams.preferredRefreshRate = bestMode.refreshRate
                    window.attributes = layoutParams
                }
            }
        } catch (_: Exception) {
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PickupMainApp(
    viewModel: PickupViewModel,
    openHomeSignal: Int = 0
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = isSystemInDarkTheme()

    val items by viewModel.itemsState.collectAsState()
    val isItemsLoaded by viewModel.isItemsLoaded.collectAsState()
    val settings by viewModel.settingsState.collectAsState()
    val isSettingsLoaded by viewModel.isSettingsLoaded.collectAsState()
    val selectedItemIds by viewModel.selectedItemIds.collectAsState()
    val undoableItemIds by viewModel.undoableItemIds.collectAsState()
    val capsuleToast by viewModel.capsuleToastMessage.collectAsState()
    val isRefreshingSms by viewModel.isRefreshingSms.collectAsState()
    val latestItemsLoaded by rememberUpdatedState(isItemsLoaded)
    val latestSettings by rememberUpdatedState(settings)

    val coroutineScope = rememberCoroutineScope()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    val showSettingsScreen = currentTab == AppTab.SETTINGS
    var isShareSelectionMode by remember { mutableStateOf(false) }
    var shareSelectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showShareMethodDialog by remember { mutableStateOf(false) }
    var isGeneratingShareImage by remember { mutableStateOf(false) }
    val pagerState = rememberPagerState(
        initialPage = currentTab.ordinal,
        pageCount = { AppTab.entries.size }
    )
    // 首帧仅渲染首页保证冷启动零延迟，首帧绘制完毕后立即预热设置页，确保每次左右切换零冷重组卡顿
    var isPagerWarmedUp by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        isPagerWarmedUp = true
    }
    var isProgrammaticPageSwitch by remember { mutableStateOf(false) }
    var pageSwitchJob by remember { mutableStateOf<Job?>(null) }

    val navigateToTab: (AppTab) -> Unit = { targetTab ->
        if (targetTab == AppTab.SETTINGS) {
            viewModel.clearSelection()
            isShareSelectionMode = false
            shareSelectedIds = emptySet()
        }
        currentTab = targetTab
        val targetIndex = targetTab.ordinal
        val alreadySettled = pagerState.currentPage == targetIndex &&
            abs(pagerState.currentPageOffsetFraction) < 0.001f &&
            pageSwitchJob?.isActive != true
        if (!alreadySettled) {
            pageSwitchJob?.cancel()
            isProgrammaticPageSwitch = true
            val job = coroutineScope.launch(start = CoroutineStart.LAZY) {
                val self = coroutineContext[Job]
                try {
                    pagerState.springAnimateToPage(targetIndex)
                } finally {
                    if (pageSwitchJob === self) {
                        isProgrammaticPageSwitch = false
                        pageSwitchJob = null
                    }
                }
            }
            pageSwitchJob = job
            job.start()
        }
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage to pagerState.isScrollInProgress }
            .collect { (settled, scrolling) ->
                if (!scrolling && !isProgrammaticPageSwitch) {
                    val settledTab = AppTab.entries.getOrElse(settled) { AppTab.HOME }
                    if (currentTab != settledTab) {
                        currentTab = settledTab
                    }
                }
            }
    }

    val lastToastHolder = remember { object { var text = "" } }
    if (capsuleToast != null) {
        lastToastHolder.text = capsuleToast.orEmpty()
    }
    val renderedToast = capsuleToast ?: lastToastHolder.text
    val homeListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()
    val homeItemHeights = remember { mutableMapOf<Int, Int>() }
    val settingsItemHeights = remember { mutableMapOf<Int, Int>() }
    var scrollToTopJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(homeListState) {
        snapshotFlow { homeListState.layoutInfo.visibleItemsInfo }.collect { visible ->
            visible.forEach { info -> homeItemHeights[info.index] = info.size }
        }
    }
    LaunchedEffect(settingsListState) {
        snapshotFlow { settingsListState.layoutInfo.visibleItemsInfo }.collect { visible ->
            visible.forEach { info -> settingsItemHeights[info.index] = info.size }
        }
    }

    LaunchedEffect(openHomeSignal) {
        if (openHomeSignal > 0 && currentTab != AppTab.HOME) {
            navigateToTab(AppTab.HOME)
        }
    }

    BackHandler(enabled = showSettingsScreen) {
        navigateToTab(AppTab.HOME)
    }
    BackHandler(enabled = !showSettingsScreen && isShareSelectionMode) {
        isShareSelectionMode = false
        shareSelectedIds = emptySet()
    }

    var hasSmsPermission by remember {
        mutableStateOf(checkSmsPermission(context))
    }

    // 弹窗控制状态
    var activeDetailItem by remember { mutableStateOf<PickupItemEntity?>(null) }
    var activeEditProductItem by remember { mutableStateOf<PickupItemEntity?>(null) }
    var activeLongPressItem by remember { mutableStateOf<PickupItemEntity?>(null) }
    var showAddOrPasteDialog by remember { mutableStateOf(false) }
    var quickAddTargetStation by remember { mutableStateOf<Int?>(null) }
    var showStationCountSetupDialog by remember { mutableStateOf(false) }
    var showPickedUpHistoryDialog by remember { mutableStateOf(false) }

    // 首次打开与按需触发的短信权限引导状态（适配 Android 15/16 受限设置与各 ROM 指引）
    val romGuide = remember { RestrictedSettingsHelper.detectRomGuide() }
    var showSmsOnboardingDialog by rememberSaveable { mutableStateOf(false) }
    var smsOnboardingStepName by rememberSaveable { mutableStateOf(SmsOnboardingStep.SMS_PERMISSION.name) }
    val smsOnboardingStep = remember(smsOnboardingStepName) {
        runCatching { SmsOnboardingStep.valueOf(smsOnboardingStepName) }
            .getOrDefault(SmsOnboardingStep.SMS_PERMISSION)
    }
    var smsOnboardingShowSteps by rememberSaveable { mutableStateOf(false) }
    var awaitingAppInfoReturn by rememberSaveable { mutableStateOf(false) }
    var hasCompletedRestrictedStepInSession by rememberSaveable { mutableStateOf(false) }
    var returnedWithoutLift by remember { mutableStateOf(false) }
    var hasTriedDirectSmsAfterReturn by remember { mutableStateOf(false) }
    var justUnlockedRestricted by rememberSaveable { mutableStateOf(false) }
    var hasRequestedSmsInSession by rememberSaveable { mutableStateOf(false) }
    var isSmsPermanentlyDenied by remember { mutableStateOf(false) }
    var awaitingStationSetupAfterOnboarding by rememberSaveable { mutableStateOf(false) }
    var hasTriggeredInitialPermissionFlow by rememberSaveable { mutableStateOf(false) }

    val completeOnboardingAndContinue: () -> Unit = {
        showSmsOnboardingDialog = false
        awaitingAppInfoReturn = false
        returnedWithoutLift = false
        hasTriedDirectSmsAfterReturn = false
        justUnlockedRestricted = false
        if (awaitingStationSetupAfterOnboarding) {
            awaitingStationSetupAfterOnboarding = false
            if (!latestSettings.stationCountPrompted) {
                showStationCountSetupDialog = true
            }
        }
    }

    val openSmsOnboardingDialog: (Boolean) -> Unit = { fromStartup ->
        val restrictedState = RestrictedSettingsHelper.checkRestrictedSettingsState(context)
        val needsRestricted = restrictedState == RestrictedSettingsState.RESTRICTED &&
            !hasCompletedRestrictedStepInSession
        smsOnboardingStepName = if (needsRestricted) {
            SmsOnboardingStep.RESTRICTED_SETTINGS.name
        } else {
            SmsOnboardingStep.SMS_PERMISSION.name
        }
        smsOnboardingShowSteps = restrictedState == RestrictedSettingsState.RESTRICTED ||
            hasCompletedRestrictedStepInSession
        awaitingAppInfoReturn = false
        returnedWithoutLift = false
        hasTriedDirectSmsAfterReturn = false
        justUnlockedRestricted = restrictedState == RestrictedSettingsState.ALLOWED ||
            hasCompletedRestrictedStepInSession
        isSmsPermanentlyDenied = RestrictedSettingsHelper.isSmsPermissionPermanentlyDenied(
            context = context,
            hasRequestedBefore = hasRequestedSmsInSession
        )
        if (fromStartup) {
            awaitingStationSetupAfterOnboarding = !latestSettings.stationCountPrompted
        }
        showSmsOnboardingDialog = true
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        hasRequestedSmsInSession = true
        val smsGranted = checkSmsPermission(context)
        hasSmsPermission = smsGranted
        if (smsGranted) {
            (context.applicationContext as? PickupApplication)?.ensureSmsObserverRegistered()
            viewModel.scanRecentSmsOnAppOpen(context)
            viewModel.showCapsuleToast("短信读取权限已开启")
            completeOnboardingAndContinue()
        } else {
            val explicitlyRestrictedNow = RestrictedSettingsHelper.isRestrictedAppOpExplicitlyDenied(context)
            val permanentlyDeniedNow = RestrictedSettingsHelper.isSmsPermissionPermanentlyDenied(
                context = context,
                hasRequestedBefore = true
            )
            isSmsPermanentlyDenied = permanentlyDeniedNow
            if (showSmsOnboardingDialog) {
                if (smsOnboardingStep == SmsOnboardingStep.RESTRICTED_SETTINGS) {
                    if (!explicitlyRestrictedNow) {
                        hasCompletedRestrictedStepInSession = true
                        justUnlockedRestricted = true
                        returnedWithoutLift = false
                        hasTriedDirectSmsAfterReturn = false
                        smsOnboardingStepName = SmsOnboardingStep.SMS_PERMISSION.name
                    } else {
                        returnedWithoutLift = true
                        hasTriedDirectSmsAfterReturn = true
                    }
                } else if (explicitlyRestrictedNow) {
                    smsOnboardingShowSteps = true
                    returnedWithoutLift = true
                    hasTriedDirectSmsAfterReturn = true
                    smsOnboardingStepName = SmsOnboardingStep.RESTRICTED_SETTINGS.name
                }
            } else if (explicitlyRestrictedNow || permanentlyDeniedNow) {
                openSmsOnboardingDialog(false)
                if (explicitlyRestrictedNow) {
                    returnedWithoutLift = true
                    hasTriedDirectSmsAfterReturn = true
                }
            }
        }
    }

    val launchRuntimeSmsRequest: () -> Unit = {
        smsPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.READ_SMS,
                Manifest.permission.RECEIVE_SMS
            )
        )
    }

    val requestSmsPermissions: () -> Unit = {
        val restrictedState = RestrictedSettingsHelper.checkRestrictedSettingsState(context)
        val permanentlyDenied = RestrictedSettingsHelper.isSmsPermissionPermanentlyDenied(
            context = context,
            hasRequestedBefore = hasRequestedSmsInSession
        )
        if ((restrictedState == RestrictedSettingsState.RESTRICTED && !hasCompletedRestrictedStepInSession) ||
            permanentlyDenied
        ) {
            openSmsOnboardingDialog(false)
        } else {
            launchRuntimeSmsRequest()
        }
    }

    // 首次打开：若未获得短信读取权限，自动根据当前系统展示受限设置 / 短信读取引导；已授权则绝不打扰
    LaunchedEffect(isSettingsLoaded) {
        if (!isSettingsLoaded || hasTriggeredInitialPermissionFlow) return@LaunchedEffect
        hasTriggeredInitialPermissionFlow = true

        val smsNow = checkSmsPermission(context)
        hasSmsPermission = smsNow

        if (!smsNow) {
            openSmsOnboardingDialog(true)
        } else if (!settings.stationCountPrompted) {
            showStationCountSetupDialog = true
        }
    }

    // 每次返回应用刷新短信权限与受限设置状态：检测到解除限制后自动衔接短信授权；已获取短信权限立即收起弹窗并扫描
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val smsNow = checkSmsPermission(context)
                val wasSmsGranted = hasSmsPermission
                hasSmsPermission = smsNow

                if (smsNow) {
                    (context.applicationContext as? PickupApplication)?.ensureSmsObserverRegistered()
                    viewModel.scanRecentSmsOnAppOpen(context)
                    if (showSmsOnboardingDialog) {
                        if (!wasSmsGranted) {
                            viewModel.showCapsuleToast("短信读取权限已开启")
                        }
                        completeOnboardingAndContinue()
                    }
                } else if (showSmsOnboardingDialog) {
                    isSmsPermanentlyDenied = RestrictedSettingsHelper.isSmsPermissionPermanentlyDenied(
                        context = context,
                        hasRequestedBefore = hasRequestedSmsInSession
                    )
                    if (smsOnboardingStep == SmsOnboardingStep.RESTRICTED_SETTINGS) {
                        val restrictedNow = RestrictedSettingsHelper.checkRestrictedSettingsState(context)
                        val shouldAdvance = restrictedNow != RestrictedSettingsState.RESTRICTED ||
                            (awaitingAppInfoReturn && RestrictedSettingsHelper.shouldAdvancePastRestrictedStepOnReturn(context))
                        if (shouldAdvance) {
                            awaitingAppInfoReturn = false
                            hasCompletedRestrictedStepInSession = true
                            justUnlockedRestricted = true
                            returnedWithoutLift = false
                            hasTriedDirectSmsAfterReturn = false
                            smsOnboardingStepName = SmsOnboardingStep.SMS_PERMISSION.name
                        } else if (awaitingAppInfoReturn) {
                            awaitingAppInfoReturn = false
                            returnedWithoutLift = true
                        }
                    } else {
                        awaitingAppInfoReturn = false
                    }
                }

                if (latestItemsLoaded) {
                    PickupWidgetProvider.notifyWidgetDataChanged(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // 根据待取快递数量与设置页开关（识别规则、身份码跳转链路）实时更新桌面液态玻璃小组件
    LaunchedEffect(isItemsLoaded, isSettingsLoaded, items, settings) {
        if (!isItemsLoaded || !isSettingsLoaded) return@LaunchedEffect
        PickupWidgetProvider.notifyWidgetDataChanged(context)
    }

    val pendingItems = remember(items) {
        items.filter { !it.isPickedUp }
    }

    val activeSelectedItems = remember(pendingItems, selectedItemIds) {
        pendingItems.filter { it.id in selectedItemIds }
    }
    val activeSelectedCount = activeSelectedItems.size

    BackHandler(enabled = !showSettingsScreen && !isShareSelectionMode && activeSelectedCount > 0) {
        viewModel.clearSelection()
    }

    val activeShareSelectedItems = remember(pendingItems, shareSelectedIds) {
        pendingItems.filter { it.id in shareSelectedIds }
    }

    val dialogShareItems = if (isShareSelectionMode) activeShareSelectedItems else activeSelectedItems

    LaunchedEffect(items) {
        val pendingIdSet = items.asSequence().filter { !it.isPickedUp }.map { it.id }.toSet()
        val allIdSet = items.asSequence().map { it.id }.toSet()
        if (shareSelectedIds.any { it !in pendingIdSet }) {
            shareSelectedIds = shareSelectedIds.intersect(pendingIdSet)
        }
        activeDetailItem?.let { current ->
            if (current.id !in pendingIdSet) activeDetailItem = null
        }
        activeLongPressItem?.let { current ->
            if (current.id !in pendingIdSet) activeLongPressItem = null
        }
        activeEditProductItem?.let { current ->
            if (current.id !in allIdSet) activeEditProductItem = null
        }
    }

    LaunchedEffect(pendingItems, isShareSelectionMode, dialogShareItems) {
        if (isShareSelectionMode && pendingItems.isEmpty()) {
            isShareSelectionMode = false
            shareSelectedIds = emptySet()
            showShareMethodDialog = false
        } else if (showShareMethodDialog && dialogShareItems.isEmpty() && !isGeneratingShareImage) {
            showShareMethodDialog = false
        }
    }

    // 实时液态玻璃背景采集层：录制底层页面内容，供同级悬浮底栏与轻提示实现真实 GPU 光学折射
    val backdropLayer = rememberGraphicsLayer()
    val backdropState = remember(backdropLayer) { LiquidGlassBackdropState(backdropLayer) }
    val dialogOverlayHost = remember { DialogOverlayHostState() }
    var backdropContentVersion by remember { mutableIntStateOf(0) }
    LaunchedEffect(items, settings, isDark) {
        backdropContentVersion++
    }
    backdropState.drawInvalidationProvider = {
        homeListState.firstVisibleItemIndex
        homeListState.firstVisibleItemScrollOffset
        homeListState.layoutInfo.visibleItemsInfo.lastOrNull()?.let { it.offset + it.size }
        settingsListState.firstVisibleItemIndex
        settingsListState.firstVisibleItemScrollOffset
        settingsListState.layoutInfo.visibleItemsInfo.lastOrNull()?.let { it.offset + it.size }
        pagerState.currentPage
        pagerState.currentPageOffsetFraction
        backdropContentVersion
    }

    CompositionLocalProvider(LocalDialogOverlayHost provides dialogOverlayHost) {
    Box(modifier = Modifier.fillMaxSize()) {
        // 层级 1：主内容与光影背景录制层（首页与设置平级水平滑动双页，借鉴 Miuix / KernelSU 预热 Pager + 临界阻尼弹簧）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    backdropState.hostRootOrigin = coords.positionInRoot()
                }
                .drawWithContent {
                    backdropLayer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(backdropLayer)
                }
        ) {
            LiquidGlassBackdrop {
                val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val defaultOverscroll = LocalOverscrollConfiguration.current
                val pagerSwipeEnabled = !isShareSelectionMode && activeSelectedCount == 0
                // 主界面与设置页全屏贯通滚动，顶部状态栏区域叠加纯透明 DstIn 柔化渐隐，彻底消除状态栏下沿直角硬切
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            compositingStrategy = CompositingStrategy.Offscreen
                        }
                        .drawWithCache {
                            val topPadPx = statusBarTop.toPx()
                            val fadeEndPx = topPadPx + 10.dp.toPx()
                            val topFadeBrush = if (fadeEndPx > 1f) {
                                val clearStop = ((topPadPx * 0.42f) / fadeEndPx).coerceIn(0f, 0.72f)
                                val midStop1 = (clearStop + (1f - clearStop) * 0.35f).coerceIn(clearStop, 0.99f)
                                val midStop2 = (clearStop + (1f - clearStop) * 0.72f).coerceIn(midStop1, 0.995f)
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    clearStop to Color.Transparent,
                                    midStop1 to Color.Black.copy(alpha = 0.28f),
                                    midStop2 to Color.Black.copy(alpha = 0.78f),
                                    1f to Color.Black,
                                    startY = 0f,
                                    endY = fadeEndPx
                                )
                            } else {
                                null
                            }
                            onDrawWithContent {
                                drawContent()
                                if (topFadeBrush != null) {
                                    drawRect(
                                        brush = topFadeBrush,
                                        topLeft = Offset.Zero,
                                        size = Size(size.width, fadeEndPx),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                            }
                        }
                ) {
                    // 仅关闭水平 Pager 边缘拉伸形变，内部垂直 LazyColumn 恢复系统原生阻尼过滚
                    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
                        HorizontalPager(
                            state = pagerState,
                            beyondViewportPageCount = if (isPagerWarmedUp) 1 else 0,
                            pageSpacing = 12.dp,
                            userScrollEnabled = pagerSwipeEnabled,
                            flingBehavior = PagerDefaults.flingBehavior(
                                state = pagerState,
                                snapAnimationSpec = PAGE_SWITCH_SPRING_SPEC
                            ),
                            key = { page -> AppTab.entries[page].name },
                            modifier = Modifier.fillMaxSize()
                        ) { page ->
                            CompositionLocalProvider(LocalOverscrollConfiguration provides defaultOverscroll) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            val pageOffset = (pagerState.currentPage - page) +
                                                pagerState.currentPageOffsetFraction
                                            val visuals = computePageTransitionVisuals(pageOffset)
                                            alpha = visuals.alpha
                                            scaleX = visuals.scale
                                            scaleY = visuals.scale
                                            transformOrigin = TransformOrigin(visuals.pivotFractionX, 0.5f)
                                        }
                                ) {
                                    when (AppTab.entries[page]) {
                                        AppTab.HOME -> {
                                            HomeScreen(
                                                items = items,
                                                stationRules = settings.stationRules,
                                                pickupSortMode = settings.pickupSortMode,
                                                manualPickupOrder = settings.manualPickupOrder,
                                                homeSectionOrder = settings.homeSectionOrder,
                                                isDataReady = isItemsLoaded && isSettingsLoaded,
                                                selectedItemIds = selectedItemIds,
                                                isShareSelectionMode = isShareSelectionMode,
                                                shareSelectedIds = shareSelectedIds,
                                                showCainiaoAppIdentityBanner = settings.showCainiaoAppIdentityBanner,
                                                showCainiaoIdentityBanner = settings.showCainiaoIdentityBanner,
                                                showTaobaoIdentityBanner = settings.showTaobaoIdentityBanner,
                                                showPinduoduoIdentityBanner = settings.showPinduoduoIdentityBanner,
                                                showJdIdentityBanner = settings.showJdIdentityBanner,
                                                showDouyinIdentityBanner = settings.showDouyinIdentityBanner,
                                                identityCodeOrder = settings.identityCodeOrder,
                                                hasSmsPermission = hasSmsPermission,
                                                onEnterShareMode = {
                                                    if (pendingItems.isEmpty()) {
                                                        viewModel.showCapsuleToast("暂无待取快递可分享")
                                                    } else if (activeSelectedItems.isNotEmpty()) {
                                                        showShareMethodDialog = true
                                                    } else {
                                                        shareSelectedIds = emptySet()
                                                        isShareSelectionMode = true
                                                    }
                                                },
                                                onConfirmShare = {
                                                    if (activeShareSelectedItems.isNotEmpty()) {
                                                        showShareMethodDialog = true
                                                    }
                                                },
                                                onExitShareMode = {
                                                    isShareSelectionMode = false
                                                    shareSelectedIds = emptySet()
                                                },
                                                onToggleSelectAllForShare = {
                                                    val allIds = pendingItems.asSequence().map { it.id }.toSet()
                                                    shareSelectedIds = if (allIds.isNotEmpty() && allIds.all { it in shareSelectedIds }) {
                                                        emptySet()
                                                    } else {
                                                        allIds
                                                    }
                                                },
                                                onToggleSelectAllForPickup = viewModel::toggleSelectAllPending,
                                                onClearPickupSelection = viewModel::clearSelection,
                                                onToggleShareItem = { item ->
                                                    shareSelectedIds = if (item.id in shareSelectedIds) {
                                                        shareSelectedIds - item.id
                                                    } else {
                                                        shareSelectedIds + item.id
                                                    }
                                                },
                                                onRequestSmsPermission = requestSmsPermissions,
                                                onQuickAddClick = {
                                                    quickAddTargetStation = null
                                                    showAddOrPasteDialog = true
                                                },
                                                onQuickAddToStation = { stationNumber ->
                                                    quickAddTargetStation = stationNumber
                                                    showAddOrPasteDialog = true
                                                },
                                                onToggleSelectItem = viewModel::toggleSelectItem,
                                                onLongPressItem = { activeLongPressItem = it },
                                                onClickMoreActions = { activeDetailItem = it },
                                                onClickProductRemark = { activeEditProductItem = it },
                                                onMarkStationAllPickedUp = viewModel::markStationItemsPickedUp,
                                                onReorderStationItems = viewModel::reorderStationPickupCodes,
                                                isRefreshingSms = isRefreshingSms,
                                                onPullRefreshStart = viewModel::clearCapsuleToast,
                                                onRefreshSms = {
                                                    viewModel.clearCapsuleToast()
                                                    if (hasSmsPermission) {
                                                        viewModel.refreshSmsManually(context)
                                                    } else {
                                                        requestSmsPermissions()
                                                    }
                                                },
                                                onOpenHistoryPackages = { showPickedUpHistoryDialog = true },
                                                onFeedbackMessage = viewModel::showCapsuleToast,
                                                listState = homeListState
                                            )
                                        }

                                        AppTab.SETTINGS -> {
                                            SettingsScreen(
                                                settings = settings,
                                                hasSmsPermission = hasSmsPermission,
                                                onRequestSmsPermission = requestSmsPermissions,
                                                onToggleCainiaoAppBanner = viewModel::setShowCainiaoAppIdentityBanner,
                                                onToggleCainiaoBanner = viewModel::setShowCainiaoIdentityBanner,
                                                onToggleTaobaoBanner = viewModel::setShowTaobaoIdentityBanner,
                                                onTogglePinduoduoBanner = viewModel::setShowPinduoduoIdentityBanner,
                                                onToggleJdBanner = viewModel::setShowJdIdentityBanner,
                                                onToggleDouyinBanner = viewModel::setShowDouyinIdentityBanner,
                                                onSelectPickupSortMode = viewModel::setPickupSortMode,
                                                onReorderIdentityCodes = viewModel::reorderIdentityCodes,
                                                onReorderHomeSections = viewModel::reorderHomeSections,
                                                onAddStation = viewModel::addStationRule,
                                                onDeleteStation = viewModel::deleteStationRule,
                                                onReorderStations = viewModel::reorderStationRules,
                                                onAddStationKeyword = viewModel::addStationKeyword,
                                                onRemoveStationKeyword = viewModel::removeStationKeyword,
                                                onUpdateStationRuleInfo = viewModel::updateStationRuleInfo,
                                                onResetStationRules = viewModel::resetStationRules,
                                                onExportStationRules = { viewModel.exportStationRulesToClipboard(context) },
                                                onImportStationRules = viewModel::importStationRulesFromText,
                                                onFeedbackMessage = viewModel::showCapsuleToast,
                                                listState = settingsListState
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

        // 层级 2：同级悬浮液态玻璃覆盖层（底部三段式悬浮导航底栏 + 顶部胶囊轻提示）
        CompositionLocalProvider(LocalLiquidGlassBackdropState provides backdropState) {
            Box(modifier = Modifier.fillMaxSize()) {
                HomeBottomFloatingBar(
                    currentTab = currentTab,
                    selectedCount = activeSelectedCount,
                    canUndo = undoableItemIds.isNotEmpty(),
                    isShareSelectionMode = isShareSelectionMode,
                    shareSelectedCount = activeShareSelectedItems.size,
                    onSelectTab = navigateToTab,
                    onReselectTab = { tab ->
                        scrollToTopJob?.cancel()
                        scrollToTopJob = coroutineScope.launch {
                            when (tab) {
                                AppTab.HOME -> homeListState.smoothScrollToTop(homeItemHeights)
                                AppTab.SETTINGS -> settingsListState.smoothScrollToTop(settingsItemHeights)
                            }
                        }
                    },
                    onQuickAddClick = {
                        quickAddTargetStation = null
                        showAddOrPasteDialog = true
                    },
                    onConfirmPickedUp = viewModel::confirmSelectedPickedUp,
                    onDeleteSelected = viewModel::deleteSelectedItems,
                    onUndoPickedUp = viewModel::undoRecentPickedUp,
                    pagerProgressProvider = {
                        (pagerState.currentPage + pagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
                    },
                    pagerSettledProgressProvider = {
                        pagerState.settledPage.toFloat().coerceIn(0f, 1f)
                    },
                    isPagerSwipeActiveProvider = {
                        pagerState.isScrollInProgress && !isProgrammaticPageSwitch
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp)
                )

                // 顶部液态玻璃胶囊轻提示（类灵动岛短距轻弹 + 宽度平滑形变；下拉扫描短信期间自动退避绝不遮挡）
                AnimatedVisibility(
                    visible = capsuleToast != null && !isRefreshingSms,
                    enter = slideInVertically(
                        initialOffsetY = { -(it * 0.45f).toInt() },
                        animationSpec = CAPSULE_INT_OFFSET_SPRING
                    ) + scaleIn(
                        initialScale = 0.88f,
                        transformOrigin = TransformOrigin(0.5f, 0f),
                        animationSpec = CAPSULE_MOTION_SPRING
                    ) + fadeIn(animationSpec = tween(durationMillis = 150, easing = GLASS_FADE_IN_EASING)),
                    exit = slideOutVertically(
                        targetOffsetY = { -(it * 0.35f).toInt() },
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing)
                    ) + scaleOut(
                        targetScale = 0.90f,
                        transformOrigin = TransformOrigin(0.5f, 0f),
                        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                    ) + fadeOut(animationSpec = tween(durationMillis = 120, easing = GLASS_FADE_OUT_EASING)),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 8.dp, start = 24.dp, end = 24.dp)
                ) {
                    FloatingLiquidGlassSurface(
                        cornerRadius = AppleCorners.Pill,
                        elevation = 10.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .animateContentSize(animationSpec = CAPSULE_INT_SIZE_SPRING)
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        ) {
                            Text(
                                text = renderedToast,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 层级 3：同窗口 120Hz 弹窗覆盖层（借鉴 Miuix OverlayDialog，零独立窗口黑幕闪烁）
        DialogOverlayHost(hostState = dialogOverlayHost)
    }

    // 1. 原始短信全文与归类弹窗（支持复制取件码、待分类归类并记住关键词）
    activeDetailItem?.let { currentItem ->
        val latestItem = items.firstOrNull { it.id == currentItem.id } ?: currentItem
        RawMessageDetailDialog(
            item = latestItem,
            stationRules = settings.stationRules,
            onDismiss = { activeDetailItem = null },
            onEditProduct = { activeEditProductItem = it },
            onChangeStation = { newStation, keywordToRemember ->
                viewModel.updateStationNumberAndRememberKeyword(
                    itemId = latestItem.id,
                    stationNumber = newStation,
                    keywordToRemember = keywordToRemember
                )
            },
            onCopyCode = { item ->
                if (copyPickupCodeToClipboard(context, item.code)) {
                    viewModel.showCapsuleToast("已复制取件码 ${item.code}")
                }
            },
            onDelete = { viewModel.deleteItem(it) }
        )
    }

    // 2. 商品名称快速备注弹窗
    activeEditProductItem?.let { currentItem ->
        val latestItem = items.firstOrNull { it.id == currentItem.id } ?: currentItem
        EditProductRemarkDialog(
            item = latestItem,
            onDismiss = { activeEditProductItem = null },
            onConfirm = { newRemark ->
                viewModel.updateProductRemark(latestItem.id, newRemark)
            }
        )
    }

    // 3. 长按取件码弹出「已取」「复制」「删除」快捷弹窗
    activeLongPressItem?.let { currentItem ->
        val latestItem = items.firstOrNull { it.id == currentItem.id } ?: currentItem
        LongPressQuickActionDialog(
            item = latestItem,
            onDismiss = { activeLongPressItem = null },
            onConfirmPickedUp = viewModel::markSingleItemPickedUp,
            onCopyCode = { item ->
                if (copyPickupCodeToClipboard(context, item.code)) {
                    viewModel.showCapsuleToast("已复制取件码 ${item.code}")
                }
            },
            onDelete = viewModel::deleteItem
        )
    }

    // 4. 添加取件码弹窗（支持从首页快递房卡片右上角「+」直接归入该快递房）
    if (showAddOrPasteDialog) {
        AddOrPastePickupDialog(
            stationRules = settings.stationRules,
            initialStationNumber = quickAddTargetStation,
            onDismiss = {
                showAddOrPasteDialog = false
                quickAddTargetStation = null
            },
            onPasteParse = { rawText, preferredStation ->
                viewModel.pasteAndParseSms(rawText, preferredStation)
                if (currentTab != AppTab.HOME) navigateToTab(AppTab.HOME)
            },
            onManualAdd = { code, stationNumber, productName ->
                viewModel.addManualPickupCode(code, stationNumber, productName)
                if (currentTab != AppTab.HOME) navigateToTab(AppTab.HOME)
            }
        )
    }

    // 5. 首次打开受限设置解除与短信读取权限分步引导弹窗（已获取短信权限则不再弹出）
    if (showSmsOnboardingDialog && !hasSmsPermission) {
        SmsOnboardingPermissionDialog(
            step = smsOnboardingStep,
            showStepIndicator = smsOnboardingShowSteps,
            romGuide = romGuide,
            returnedWithoutLift = returnedWithoutLift,
            hasTriedDirectSmsAfterReturn = hasTriedDirectSmsAfterReturn,
            justUnlockedRestricted = justUnlockedRestricted,
            isSmsPermanentlyDenied = isSmsPermanentlyDenied,
            onDismiss = completeOnboardingAndContinue,
            onSelectStep = { targetStep ->
                smsOnboardingStepName = targetStep.name
                if (targetStep == SmsOnboardingStep.SMS_PERMISSION) {
                    hasCompletedRestrictedStepInSession = true
                    justUnlockedRestricted = true
                    returnedWithoutLift = false
                }
            },
            onOpenAppInfo = {
                if (RestrictedSettingsHelper.openAppDetailsSettings(context)) {
                    awaitingAppInfoReturn = true
                } else {
                    viewModel.showCapsuleToast("无法打开系统应用信息页面")
                }
            },
            onRequestSmsPermission = launchRuntimeSmsRequest
        )
    }

    // 6. 新安装询问学校快递房数量引导弹窗
    if (showStationCountSetupDialog) {
        StationCountSetupDialog(
            onDismiss = {
                showStationCountSetupDialog = false
                viewModel.markStationCountPrompted()
            },
            onConfirmCount = { count ->
                showStationCountSetupDialog = false
                viewModel.configureInitialStationCount(count)
            }
        )
    }

    // 7. 分享取件码弹窗（仅图片分享，可选是否附带备注）
    if (showShareMethodDialog && dialogShareItems.isNotEmpty()) {
        SharePickupMethodDialog(
            selectedCount = dialogShareItems.size,
            isGeneratingImage = isGeneratingShareImage,
            onDismiss = {
                if (!isGeneratingShareImage) showShareMethodDialog = false
            },
            onShareAsImage = { includeRemarks ->
                if (isGeneratingShareImage) return@SharePickupMethodDialog
                isGeneratingShareImage = true
                coroutineScope.launch {
                    val launched = PickupShareHelper.launchImageShare(
                        context = context,
                        items = dialogShareItems,
                        stationRules = settings.stationRules,
                        includeRemarks = includeRemarks,
                        sortMode = settings.pickupSortMode,
                        manualOrderIds = settings.manualPickupOrder
                    )
                    isGeneratingShareImage = false
                    showShareMethodDialog = false
                    if (launched) {
                        if (isShareSelectionMode) {
                            isShareSelectionMode = false
                            shareSelectedIds = emptySet()
                        } else {
                            viewModel.clearSelection()
                        }
                    } else {
                        viewModel.showCapsuleToast("暂无可调用的图片分享应用")
                    }
                }
            }
        )
    }

    // 8. 历史包裹记录弹窗（首页最底部「历史包裹」入口触发，按短信收到时间倒序）
    if (showPickedUpHistoryDialog) {
        val pickedUpItems = remember(items) {
            items.filter { it.isPickedUp }
                .sortedByDescending { it.createdAt }
        }
        PickedUpHistoryDialog(
            pickedUpItems = pickedUpItems,
            stationRules = settings.stationRules,
            onDismiss = { showPickedUpHistoryDialog = false },
            onRestoreItem = viewModel::restorePickedUpItem,
            onDeleteItem = viewModel::deleteItem,
            onClearAllHistory = viewModel::clearAllPickedUpHistory
        )
    }
    }
}

private fun checkSmsPermission(context: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.READ_SMS
    ) == PackageManager.PERMISSION_GRANTED
}

private val SMOOTH_SCROLL_TOP_EASING = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * 借鉴 compose-miuix-ui/miuix（HyperOS Folme）的页面切换物理弹簧参数：
 * 临界阻尼（dampingRatio = 1.0f）配合 stiffness = 380f，约 360ms 与底部液态玻璃导航栏同步落位，
 * 起步利落、减速丝滑、严格 0px 过冲撞边停顿。
 */
internal val PAGE_SWITCH_SPRING_SPEC: SpringSpec<Float> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = 380f,
    visibilityThreshold = 0.5f
)

internal data class PageTransitionVisuals(
    val alpha: Float,
    val scale: Float,
    val pivotFractionX: Float
)

/**
 * 水平切页时仅在 GPU graphicsLayer 绘制阶段执行的微景深曲线（零重组、零 shadowElevation 白框）：
 * 静止时 100% 不透明与 1.0× 原尺寸，滑移边缘呈现柔和 2.4% 纵深呼吸与轻柔亮度退让。
 */
internal fun computePageTransitionVisuals(pageOffset: Float): PageTransitionVisuals {
    val clamped = pageOffset.coerceIn(-1f, 1f)
    val absOffset = abs(clamped)
    val alpha = (1f - absOffset * absOffset * 0.22f).coerceIn(0.78f, 1f)
    val scale = (1f - absOffset * 0.024f).coerceIn(0.976f, 1f)
    val pivotX = when {
        clamped > 0.0001f -> 0.85f
        clamped < -0.0001f -> 0.15f
        else -> 0.5f
    }
    return PageTransitionVisuals(
        alpha = alpha,
        scale = scale,
        pivotFractionX = pivotX
    )
}

/**
 * 借鉴 miuix PagerGestureUtils.springAnimateToPage：
 * 在 MutatePriority.UserInput 锁定下使用物理弹簧按精确像素差滑向目标页，
 * 支持飞行途中无缝反向切换与手指随时接管。
 */
private suspend fun PagerState.springAnimateToPage(targetPage: Int) {
    if (pageCount <= 0) return
    val destination = targetPage.coerceIn(0, pageCount - 1)
    scroll(MutatePriority.UserInput) {
        val pageSpan = layoutInfo.pageSize + layoutInfo.pageSpacing
        if (pageSpan > 0) {
            val distance = (destination - currentPage - currentPageOffsetFraction) * pageSpan
            if (abs(distance) > 0.5f) {
                var consumed = 0f
                animate(
                    initialValue = 0f,
                    targetValue = distance,
                    animationSpec = PAGE_SWITCH_SPRING_SPEC
                ) { value, _ ->
                    consumed += scrollBy(value - consumed)
                }
                val residual = distance - consumed
                if (abs(residual) > 0.01f) {
                    scrollBy(residual)
                }
            }
        }
    }
    if (currentPage != destination || abs(currentPageOffsetFraction) > 0.001f) {
        scrollToPage(destination)
    }
}

/**
 * 基于已记录的各列表项精确像素高度计算当前位置到顶部的总滚动距离，
 * 避免变高 LazyColumn 使用 animateScrollToItem(0) 时因估算误差触发 ItemFoundInScroll 中断与中途停顿。
 */
internal fun computeExactScrollToTopDistancePx(
    firstVisibleItemIndex: Int,
    firstVisibleItemScrollOffset: Int,
    knownItemHeights: Map<Int, Int>,
    itemSpacingPx: Int,
    fallbackItemHeightPx: Int
): Float {
    if (firstVisibleItemIndex <= 0 && firstVisibleItemScrollOffset <= 0) return 0f
    var distance = firstVisibleItemScrollOffset.coerceAtLeast(0).toFloat()
    val safeSpacing = itemSpacingPx.coerceAtLeast(0)
    val safeFallback = fallbackItemHeightPx.coerceAtLeast(1)
    for (idx in 0 until firstVisibleItemIndex.coerceAtLeast(0)) {
        distance += (knownItemHeights[idx] ?: safeFallback) + safeSpacing
    }
    return distance
}

private suspend fun LazyListState.smoothScrollToTop(knownItemHeights: Map<Int, Int>) {
    if (firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0) return
    val visible = layoutInfo.visibleItemsInfo
    val fallbackHeight = visible
        .takeIf { it.isNotEmpty() }
        ?.let { list -> list.sumOf { it.size } / list.size }
        ?: 240
    val distancePx = computeExactScrollToTopDistancePx(
        firstVisibleItemIndex = firstVisibleItemIndex,
        firstVisibleItemScrollOffset = firstVisibleItemScrollOffset,
        knownItemHeights = knownItemHeights,
        itemSpacingPx = layoutInfo.mainAxisItemSpacing,
        fallbackItemHeightPx = fallbackHeight
    )
    if (distancePx <= 0f) return
    val durationMs = (300 + (distancePx / 12f).toInt()).coerceIn(320, 520)
    animateScrollBy(
        value = -distancePx,
        animationSpec = tween(
            durationMillis = durationMs,
            easing = SMOOTH_SCROLL_TOP_EASING
        )
    )
    // 极少数场景下若上方某卡片在滚离后动态增高，平滑补齐最后残余像素
    if (firstVisibleItemIndex > 0 || firstVisibleItemScrollOffset > 0) {
        val remainingPx = computeExactScrollToTopDistancePx(
            firstVisibleItemIndex = firstVisibleItemIndex,
            firstVisibleItemScrollOffset = firstVisibleItemScrollOffset,
            knownItemHeights = knownItemHeights,
            itemSpacingPx = layoutInfo.mainAxisItemSpacing,
            fallbackItemHeightPx = fallbackHeight
        )
        if (remainingPx > 0.5f) {
            animateScrollBy(
                value = -remainingPx,
                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
            )
        }
    }
}
