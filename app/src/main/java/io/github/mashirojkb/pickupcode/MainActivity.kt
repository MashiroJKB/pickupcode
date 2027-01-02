package io.github.mashirojkb.pickupcode

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader as AndroidShader
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import io.github.mashirojkb.pickupcode.ui.components.rememberPickupUndoToasterState
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.mashirojkb.pickupcode.data.backup.LocalBackupManager
import io.github.mashirojkb.pickupcode.data.local.PendingPurchaseItem
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.service.PickupNotificationListenerService
import io.github.mashirojkb.pickupcode.service.StationClosingReminderManager
import io.github.mashirojkb.pickupcode.ui.PickupViewModel
import io.github.mashirojkb.pickupcode.ui.components.AddOrEditPendingPurchaseDialog
import io.github.mashirojkb.pickupcode.ui.components.AppTab
import io.github.mashirojkb.pickupcode.ui.components.HomeBottomFloatingBar
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.SeasonalThemeRegistry
import io.github.mashirojkb.pickupcode.ui.components.TaobaoDeepLinkLauncher
import io.github.mashirojkb.pickupcode.ui.home.DialogOverlayHost
import io.github.mashirojkb.pickupcode.ui.home.DialogOverlayHostState
import io.github.mashirojkb.pickupcode.ui.home.HomeScreen
import io.github.mashirojkb.pickupcode.ui.home.LocalDialogOverlayHost
import io.github.mashirojkb.pickupcode.ui.home.SmsOnboardingStep
import io.github.mashirojkb.pickupcode.ui.home.copyPickupCodeToClipboard
import io.github.mashirojkb.pickupcode.ui.home.dialogs.AddOrPastePickupDialog
import io.github.mashirojkb.pickupcode.ui.home.dialogs.EditProductRemarkDialog
import io.github.mashirojkb.pickupcode.ui.home.dialogs.LongPressQuickActionDialog
import io.github.mashirojkb.pickupcode.ui.home.dialogs.MoveUnclassifiedStationDialog
import io.github.mashirojkb.pickupcode.ui.home.dialogs.PickedUpHistoryDialog
import io.github.mashirojkb.pickupcode.ui.home.dialogs.RawMessageDetailDialog
import io.github.mashirojkb.pickupcode.ui.home.dialogs.ScreenshotStationAssignDialog
import io.github.mashirojkb.pickupcode.ui.home.dialogs.SharePickupMethodDialog
import io.github.mashirojkb.pickupcode.ui.home.dialogs.SmsOnboardingPermissionDialog
import io.github.mashirojkb.pickupcode.ui.home.dialogs.StationCountSetupDialog
import io.github.mashirojkb.pickupcode.ui.home.dialogs.WidgetOnboardingGuideDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.AddDesktopWidgetDialog
import io.github.mashirojkb.pickupcode.service.ScreenCaptureProjectionService
import io.github.mashirojkb.pickupcode.ui.settings.AboutUpdateScreen
import io.github.mashirojkb.pickupcode.ui.settings.AppIconPickerScreen
import io.github.mashirojkb.pickupcode.ui.settings.AppearanceSettingsScreen
import io.github.mashirojkb.pickupcode.ui.settings.DataBackupScreen
import io.github.mashirojkb.pickupcode.ui.settings.FaqActionType
import io.github.mashirojkb.pickupcode.ui.settings.FaqSettingsScreen
import io.github.mashirojkb.pickupcode.ui.settings.NotificationAppsSettingsScreen
import io.github.mashirojkb.pickupcode.ui.settings.NotificationHistoryScreen
import io.github.mashirojkb.pickupcode.ui.settings.NotificationsSettingsScreen
import io.github.mashirojkb.pickupcode.ui.settings.PermissionsSettingsScreen
import io.github.mashirojkb.pickupcode.ui.settings.RecognitionSourcesSettingsScreen
import io.github.mashirojkb.pickupcode.ui.settings.RulesSettingsScreen
import io.github.mashirojkb.pickupcode.ui.settings.SettingsScreen
import io.github.mashirojkb.pickupcode.ui.settings.SettingsSubPage
import io.github.mashirojkb.pickupcode.ui.settings.ShortcutsWidgetsSettingsScreen
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.ElderModeMetrics
import io.github.mashirojkb.pickupcode.ui.theme.LiquidGlassBackdrop
import io.github.mashirojkb.pickupcode.ui.theme.LiquidGlassBackdropState
import io.github.mashirojkb.pickupcode.ui.theme.LocalElderMode
import io.github.mashirojkb.pickupcode.ui.theme.LocalLiquidGlassBackdropState
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeTheme
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.ui.theme.rememberReducedMotionEnabled
import io.github.mashirojkb.pickupcode.util.AppIconManager
import io.github.mashirojkb.pickupcode.util.AppLocalizer
import io.github.mashirojkb.pickupcode.util.LocalAppLanguage
import io.github.mashirojkb.pickupcode.util.AppShortcutsManager
import io.github.mashirojkb.pickupcode.util.PickupShareHelper
import io.github.mashirojkb.pickupcode.util.StationRuleQrHelper
import io.github.mashirojkb.pickupcode.util.drawNextDailyIconFromShuffleBag
import io.github.mashirojkb.pickupcode.util.shouldRotateDailyAppIcon
import io.github.mashirojkb.pickupcode.util.RestrictedSettingsHelper
import io.github.mashirojkb.pickupcode.util.RestrictedSettingsState
import io.github.mashirojkb.pickupcode.util.ScreenshotDeleteOutcome
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrHelper
import io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    private val viewModel: PickupViewModel by viewModels {
        val app = application as PickupApplication
        PickupViewModel.Factory(app.repository, app.settingsDataStore)
    }

    private var openHomeSignal by mutableIntStateOf(0)
    private var sharedImageUri by mutableStateOf<Uri?>(null)
    private var sharedImageTempFilePath by mutableStateOf<String?>(null)
    private var sharedImageSignal by mutableIntStateOf(0)
    private var sharedTextContent by mutableStateOf<String?>(null)
    private var sharedTextSignal by mutableIntStateOf(0)
    private var shortcutActionPending by mutableStateOf<String?>(null)
    private var shortcutPlatformPending by mutableStateOf<String?>(null)
    private var shortcutSignal by mutableIntStateOf(0)
    private var windowFocusSignal by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enableHighRefreshRate()
        dispatchIncomingSharedImage(intent)
        dispatchIncomingSharedText(intent)
        dispatchIncomingShortcut(intent)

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
                androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !isDark
                    isAppearanceLightNavigationBars = !isDark
                }
                onDispose {}
            }

            PickupCodeTheme(darkTheme = isDark) {
                PickupMainApp(
                    viewModel = viewModel,
                    openHomeSignal = openHomeSignal,
                    sharedImageUri = sharedImageUri,
                    sharedImageTempFilePath = sharedImageTempFilePath,
                    sharedImageSignal = sharedImageSignal,
                    onConsumeSharedImage = {
                        sharedImageUri = null
                        sharedImageTempFilePath = null
                    },
                    sharedTextContent = sharedTextContent,
                    sharedTextSignal = sharedTextSignal,
                    onConsumeSharedText = {
                        sharedTextContent = null
                    },
                    shortcutAction = shortcutActionPending,
                    shortcutPlatformType = shortcutPlatformPending,
                    shortcutSignal = shortcutSignal,
                    windowFocusSignal = windowFocusSignal,
                    onConsumeShortcut = {
                        shortcutActionPending = null
                        shortcutPlatformPending = null
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openHomeSignal++
        dispatchIncomingSharedImage(intent)
        dispatchIncomingSharedText(intent)
        dispatchIncomingShortcut(intent)
    }

    private fun dispatchIncomingShortcut(incomingIntent: Intent?) {
        val action = incomingIntent?.action ?: return
        when (action) {
            AppShortcutsManager.ACTION_SHORTCUT_OCR,
            AppShortcutsManager.ACTION_SHORTCUT_QUICK_ADD -> {
                shortcutActionPending = action
                shortcutPlatformPending = null
                shortcutSignal++
                incomingIntent.action = null
            }
            AppShortcutsManager.ACTION_SHORTCUT_PLATFORM -> {
                shortcutActionPending = action
                shortcutPlatformPending = incomingIntent.getStringExtra(
                    AppShortcutsManager.EXTRA_SHORTCUT_PLATFORM_TYPE
                )
                shortcutSignal++
                incomingIntent.action = null
            }
        }
    }

    private fun dispatchIncomingSharedImage(incomingIntent: Intent?) {
        val uri = extractSharedImageUri(incomingIntent) ?: return
        val isCaptured = incomingIntent?.action == ScreenCaptureProjectionService.ACTION_PROCESS_CAPTURED_SCREENSHOT
        sharedImageUri = uri
        // 仅允许通过内部截屏动作 + 一次性进程内随机令牌换取临时文件路径，彻底杜绝外部伪造路径删除私有文件
        sharedImageTempFilePath = if (isCaptured) {
            val token = incomingIntent?.getStringExtra(
                ScreenCaptureProjectionService.EXTRA_TEMP_CAPTURE_TOKEN
            )
            io.github.mashirojkb.pickupcode.util.TempCaptureFileGuard.consume(token)
        } else {
            null
        }
        sharedImageSignal++
        incomingIntent?.removeExtra(Intent.EXTRA_STREAM)
        incomingIntent?.removeExtra(ScreenCaptureProjectionService.EXTRA_TEMP_CAPTURE_TOKEN)
        incomingIntent?.clipData = null
        if (incomingIntent?.action == Intent.ACTION_SEND) {
            incomingIntent.action = Intent.ACTION_MAIN
        }
    }

    private fun dispatchIncomingSharedText(incomingIntent: Intent?) {
        val text = io.github.mashirojkb.pickupcode.util.SharedTextExtractor
            .extractFromSendIntent(this, incomingIntent)
            ?: return
        sharedTextContent = text
        sharedTextSignal++
        incomingIntent?.removeExtra(Intent.EXTRA_TEXT)
        incomingIntent?.removeExtra(Intent.EXTRA_SUBJECT)
        incomingIntent?.clipData = null
        if (incomingIntent?.action == Intent.ACTION_SEND) {
            incomingIntent.action = Intent.ACTION_MAIN
        }
    }

    private fun extractSharedImageUri(incomingIntent: Intent?): Uri? {
        if (incomingIntent == null) return null
        val isCaptured = incomingIntent.action == ScreenCaptureProjectionService.ACTION_PROCESS_CAPTURED_SCREENSHOT
        if (!isCaptured) {
            if (incomingIntent.action != Intent.ACTION_SEND) return null
            val mime = incomingIntent.type.orEmpty()
            if (!mime.startsWith("image/")) return null
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            incomingIntent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            incomingIntent.getParcelableExtra(Intent.EXTRA_STREAM)
        } ?: incomingIntent.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.uri
    }

    override fun onResume() {
        super.onResume()
        enableHighRefreshRate()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enableHighRefreshRate()
            windowFocusSignal++
        }
    }

    /**
     * 适配 120Hz / 最高刷新率显示模式，并在 Android 15+ (ARR) 显式声明高帧率投票，
     * 避免国产系统（OriginOS / HyperOS 等）在非手指拖拽的页面返回动画期间自动降回 60Hz。
     */
    private fun enableHighRefreshRate() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                window.decorView.requestedFrameRate = View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
            }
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
                if (layoutParams.preferredDisplayModeId != bestMode.modeId ||
                    layoutParams.preferredRefreshRate != bestMode.refreshRate
                ) {
                    layoutParams.preferredDisplayModeId = bestMode.modeId
                    layoutParams.preferredRefreshRate = bestMode.refreshRate
                    window.attributes = layoutParams
                }
            }
        } catch (_: Exception) {
        }
    }
}

private enum class SettingsDetailPage {
    APP_ICON_PICKER,
    NOTIFICATION_APPS,
    NOTIFICATION_HISTORY
}

@Composable
fun PickupMainApp(
    viewModel: PickupViewModel,
    openHomeSignal: Int = 0,
    sharedImageUri: Uri? = null,
    sharedImageTempFilePath: String? = null,
    sharedImageSignal: Int = 0,
    onConsumeSharedImage: () -> Unit = {},
    sharedTextContent: String? = null,
    sharedTextSignal: Int = 0,
    onConsumeSharedText: () -> Unit = {},
    shortcutAction: String? = null,
    shortcutPlatformType: String? = null,
    shortcutSignal: Int = 0,
    windowFocusSignal: Int = 0,
    onConsumeShortcut: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val isDark = isSystemInDarkTheme()

    val items by viewModel.itemsState.collectAsStateWithLifecycle()
    val isItemsLoaded by viewModel.isItemsLoaded.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val isSettingsLoaded by viewModel.isSettingsLoaded.collectAsStateWithLifecycle()
    val selectedItemIds by viewModel.selectedItemIds.collectAsStateWithLifecycle()
    val isRecognizingScreenshot by viewModel.isRecognizingScreenshot.collectAsStateWithLifecycle()
    val pendingScreenshotAssign by viewModel.pendingScreenshotAssign.collectAsStateWithLifecycle()
    val latestItemsLoaded by rememberUpdatedState(isItemsLoaded)
    val latestSettings by rememberUpdatedState(settings)

    // 统一将所有临时信息提示通过 Android 原生 Toast 展示（连续触发即时顶替，不排队不遮挡）
    LaunchedEffect(viewModel, context) {
        val appContext = context.applicationContext
        var activeToast: Toast? = null
        viewModel.toastEvents.collect { message ->
            activeToast?.cancel()
            val localized = AppLocalizer.translate(message, latestSettings.appLanguage)
            activeToast = Toast.makeText(appContext, localized, Toast.LENGTH_SHORT).also { it.show() }
        }
    }

    val coroutineScope = rememberCoroutineScope()
    var currentTab by rememberSaveable { mutableStateOf(AppTab.HOME) }
    val showSettingsScreen = currentTab == AppTab.SETTINGS
    var activeDetailPageName by rememberSaveable { mutableStateOf<String?>(null) }
    val activeDetailPage = remember(activeDetailPageName) {
        activeDetailPageName?.let { name ->
            runCatching { SettingsDetailPage.valueOf(name) }.getOrNull()
        }
    }
    var lastRenderedDetailPage by remember { mutableStateOf<SettingsDetailPage?>(activeDetailPage) }
    if (activeDetailPage != null) {
        lastRenderedDetailPage = activeDetailPage
    }
    val hasActiveDetailPage = activeDetailPage != null
    val notificationHistory by viewModel.notificationHistory.collectAsStateWithLifecycle()
    var activeAppIconStyle by remember {
        mutableStateOf(AppIconManager.getCachedActiveIconStyle())
    }
    LaunchedEffect(Unit) {
        val resolved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            AppIconManager.getActiveIconStyle(context.applicationContext)
        }
        activeAppIconStyle = AppIconManager.getPendingIconSwitch()?.target ?: resolved
    }
    var isShareSelectionMode by remember { mutableStateOf(false) }
    var shareSelectedIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var showShareMethodDialog by remember { mutableStateOf(false) }
    var shareDialogShouldDismiss by remember { mutableStateOf(false) }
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
            val job = coroutineScope.launch(start = CoroutineStart.LAZY) {
                val self = coroutineContext[Job]
                try {
                    pagerState.springAnimateToPage(targetIndex)
                } finally {
                    if (pageSwitchJob === self) {
                        pageSwitchJob = null
                    }
                }
            }
            pageSwitchJob = job
            job.start()
        }
    }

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

    var activeSettingsSubPageName by rememberSaveable { mutableStateOf<String?>(null) }
    val activeSettingsSubPage = remember(activeSettingsSubPageName) {
        activeSettingsSubPageName?.let { name ->
            runCatching { SettingsSubPage.valueOf(name) }.getOrNull()
        }
    }
    // 缓存最近一次非空二级页，确保 AnimatedVisibility 退场滑出期间仍有实体内容可渲染（修复 Compose Nullable State 退场闪断）
    var lastRenderedSettingsSubPage by remember { mutableStateOf<SettingsSubPage?>(activeSettingsSubPage) }
    if (activeSettingsSubPage != null) {
        lastRenderedSettingsSubPage = activeSettingsSubPage
    }
    var pendingRuleSimulatorOpen by remember { mutableStateOf(false) }
    var pendingRuleQrExportOpen by remember { mutableStateOf(false) }
    var pendingExcludedTokensOpen by remember { mutableStateOf(false) }
    var pendingHistorySmsScanOpen by remember { mutableStateOf(false) }
    var showAddPendingPurchaseDialog by remember { mutableStateOf(false) }
    var editingPendingPurchase by remember { mutableStateOf<PendingPurchaseItem?>(null) }

    val activeSeasonalTheme = remember(settings.seasonalThemePreference, windowFocusSignal) {
        SeasonalThemeRegistry.resolveEffectiveTheme(settings.seasonalThemePreference)
    }

    // 6.2 打开/切回应用获焦时自动读取剪贴板（仅走严格识别引擎，非快递文本彻底静默，同内容 SHA-256 防重）
    LaunchedEffect(windowFocusSignal, settings.autoReadClipboardOnLaunch, isSettingsLoaded) {
        if (!isSettingsLoaded || !settings.autoReadClipboardOnLaunch || windowFocusSignal <= 0) {
            return@LaunchedEffect
        }
        val clipboardManager = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
            as? android.content.ClipboardManager ?: return@LaunchedEffect
        val clip = runCatching { clipboardManager.primaryClip }.getOrNull() ?: return@LaunchedEffect
        if (clip.itemCount <= 0) return@LaunchedEffect
        val clipText = runCatching { clip.getItemAt(0)?.coerceToText(context)?.toString() }
            .getOrNull()
            ?.trim()
            .orEmpty()
        if (clipText.isNotEmpty()) {
            viewModel.tryAutoIngestClipboardText(clipText)
        }
    }

    val appVersionName = remember(context) {
        runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            info.versionName.orEmpty().ifBlank { "4.1.1" }
        }.getOrDefault("4.1.1")
    }

    LaunchedEffect(openHomeSignal) {
        if (openHomeSignal > 0) {
            activeDetailPageName = null
            activeSettingsSubPageName = null
            if (currentTab != AppTab.HOME) {
                navigateToTab(AppTab.HOME)
            }
        }
    }

    BackHandler(enabled = showSettingsScreen && activeSettingsSubPage == null && !hasActiveDetailPage) {
        navigateToTab(AppTab.HOME)
    }
    BackHandler(enabled = activeSettingsSubPage != null && !hasActiveDetailPage) {
        activeSettingsSubPageName = null
    }
    BackHandler(enabled = hasActiveDetailPage) {
        activeDetailPageName = null
    }
    BackHandler(enabled = !showSettingsScreen && isShareSelectionMode) {
        isShareSelectionMode = false
        shareSelectedIds = emptySet()
    }

    var hasSmsPermission by remember {
        mutableStateOf(checkSmsPermission(context))
    }
    var hasNotificationAccess by remember {
        mutableStateOf(PickupNotificationListenerService.isNotificationAccessEnabled(context))
    }
    var hasPostNotificationsPermission by remember {
        mutableStateOf(PickupLiveUpdateManager.hasPostNotificationsPermission(context))
    }
    var canPostPromotedNotifications by remember {
        mutableStateOf(PickupLiveUpdateManager.canPostPromotedNotifications(context))
    }
    var canScheduleExactAlarms by remember {
        mutableStateOf(PickupLiveUpdateManager.canScheduleExactAlarms(context))
    }
    var isLockscreenDetailsAlwaysShown by remember {
        mutableStateOf(PickupLiveUpdateManager.isLockscreenPrivateDetailsAllowed(context))
    }
    var isIgnoringBatteryOptimizations by remember {
        mutableStateOf(PickupLiveUpdateManager.isIgnoringBatteryOptimizations(context))
    }
    var isLiveUpdateActive by remember {
        mutableStateOf(PickupLiveUpdateManager.isLiveUpdateActive(context))
    }
    var hasRequestedPostNotifInSession by rememberSaveable { mutableStateOf(false) }

    // 弹窗控制状态
    var activeDetailItem by remember { mutableStateOf<PickupItemEntity?>(null) }
    var activeEditProductItem by remember { mutableStateOf<PickupItemEntity?>(null) }
    var activeLongPressItem by remember { mutableStateOf<PickupItemEntity?>(null) }
    var activeMoveUnclassifiedItems by remember { mutableStateOf<List<PickupItemEntity>?>(null) }
    val undoToaster = rememberPickupUndoToasterState()
    LaunchedEffect(currentTab, isShareSelectionMode, activeSettingsSubPage, hasActiveDetailPage) {
        if (currentTab != AppTab.HOME || isShareSelectionMode || activeSettingsSubPage != null || hasActiveDetailPage) {
            undoToaster.dismissAll()
        }
    }
    LaunchedEffect(activeSettingsSubPage, activeDetailPage) {
        if (activeSettingsSubPage == SettingsSubPage.RECOGNITION_SOURCES ||
            activeDetailPage == SettingsDetailPage.NOTIFICATION_HISTORY
        ) {
            viewModel.ensureNotificationHistoryLoaded(context)
        }
        if (activeSettingsSubPage != SettingsSubPage.STATION_MANAGEMENT) {
            pendingRuleSimulatorOpen = false
            pendingRuleQrExportOpen = false
        }
        if (activeSettingsSubPage != SettingsSubPage.RECOGNITION_SOURCES) {
            pendingExcludedTokensOpen = false
        }
        if (activeSettingsSubPage != SettingsSubPage.DATA_BACKUP) {
            pendingHistorySmsScanOpen = false
        }
    }
    var batchExitingItemIds by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var batchExitJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val reducedMotionEnabled = io.github.mashirojkb.pickupcode.ui.theme.rememberReducedMotionEnabled()

    val triggerUndoRestore: (List<Long>) -> Unit = { ids ->
        // 若用户在退场动画尚未落库的 ~200ms 窗口内秒点撤销，直接取消待落库任务并立即恢复界面，零竞态
        val idSet = ids.toSet()
        val inFlightCancelled = batchExitingItemIds.any { it in idSet }
        if (inFlightCancelled) {
            batchExitJob?.cancel()
            batchExitJob = null
            batchExitingItemIds = batchExitingItemIds - idSet
        }
        undoToaster.markRestoredForEntrance(ids)
        viewModel.undoPickedUpBatchSilent(ids)
    }
    val triggerQuickMarkWithUndo: (PickupItemEntity) -> Unit = { target ->
        viewModel.quickMarkSingleItemPickedUpSilent(target)
        undoToaster.showPickupUndo(itemIds = listOf(target.id))
    }
    val triggerBatchConfirmWithUndo: () -> Unit = {
        val targetIds = selectedItemIds.filter { it !in batchExitingItemIds }
        if (targetIds.isNotEmpty() && batchExitJob?.isActive != true) {
            val targetIdSet = targetIds.toSet()
            val activePending = items.filter { !it.isPickedUp }
            val clearingAllPending = activePending.isNotEmpty() && activePending.all { it.id in targetIdSet }
            // 点击瞬间立即退出多选态并切换底栏撤销胶囊（零 200ms 延迟感，杜绝退出错数「已选 2 / 2 件」与底栏撞车）
            viewModel.clearSelection()
            undoToaster.showPickupUndo(itemIds = targetIds)
            if (clearingAllPending) {
                // 清空全首页全部待取件时，直接提交状态交由 HomeScreen 唯一的 AnimatedContent(clip=true, 先退后进) 统一编排，
                // 彻底消除挂钟 delay 与动画时钟赛跑导致的旧双卡与空态叠影及压边穿模。
                viewModel.markItemIdsPickedUpSilent(targetIds)
            } else {
                batchExitingItemIds = targetIdSet
                batchExitJob = coroutineScope.launch {
                    try {
                        val waitMs = if (reducedMotionEnabled) 90L else 200L
                        kotlinx.coroutines.delay(waitMs)
                        viewModel.markItemIdsPickedUpSilent(targetIds)
                    } finally {
                        batchExitingItemIds = emptySet()
                    }
                }
            }
        }
    }
    val triggerStationMarkAllWithUndo: (String, List<PickupItemEntity>) -> Unit = { _, stationItems ->
        val targetIds = stationItems.map { it.id }.filter { it !in batchExitingItemIds }
        if (targetIds.isNotEmpty() && batchExitJob?.isActive != true) {
            val targetIdSet = targetIds.toSet()
            val activePending = items.filter { !it.isPickedUp }
            val clearingAllPending = activePending.isNotEmpty() && activePending.all { it.id in targetIdSet }
            if (selectedItemIds.isNotEmpty()) {
                viewModel.clearSelection()
            }
            undoToaster.showPickupUndo(itemIds = targetIds)
            if (clearingAllPending) {
                viewModel.markItemIdsPickedUpSilent(targetIds)
            } else {
                batchExitingItemIds = targetIdSet
                batchExitJob = coroutineScope.launch {
                    try {
                        val waitMs = if (reducedMotionEnabled) 90L else 200L
                        kotlinx.coroutines.delay(waitMs)
                        viewModel.markItemIdsPickedUpSilent(targetIds)
                    } finally {
                        batchExitingItemIds = emptySet()
                    }
                }
            }
        }
    }
    var showAddOrPasteDialog by remember { mutableStateOf(false) }
    var quickAddTargetStation by remember { mutableStateOf<Int?>(null) }
    var addDialogInitialTab by remember { mutableIntStateOf(0) }
    var addDialogInitialPasteText by remember { mutableStateOf("") }
    var pendingOcrTargetStation by remember { mutableStateOf<Int?>(null) }
    var showStationCountSetupDialog by remember { mutableStateOf(false) }
    var pendingBackupRestorePreview by remember {
        mutableStateOf<io.github.mashirojkb.pickupcode.data.backup.BackupRestorePreview?>(null)
    }
    var isApplyingBackupRestore by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { targetUri ->
        if (targetUri != null) {
            coroutineScope.launch {
                val res = LocalBackupManager.exportToUri(context, targetUri)
                res.onSuccess { summary ->
                    viewModel.showToast("已导出备份：${summary.itemCount} 条包裹、${summary.ruleCount} 条规则（含短信原文，请妥善保存）")
                }.onFailure { err ->
                    viewModel.showToast("导出失败：${err.message ?: "请重试"}")
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { sourceUri ->
        if (sourceUri != null) {
            coroutineScope.launch {
                val previewRes = LocalBackupManager.previewFromUri(context, sourceUri)
                previewRes.onSuccess { preview ->
                    pendingBackupRestorePreview = preview
                }.onFailure { err ->
                    viewModel.showToast("恢复失败：${err.message ?: "备份文件无效"}")
                }
            }
        }
    }

    val screenshotDeleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.showToast("已删除原截图")
        }
    }

    val maybeDeleteScreenshotAfterOcr: (Uri) -> Unit = { imageUri ->
        if (latestSettings.autoDeleteScreenshotAfterOcr) {
            when (val outcome = ScreenshotOcrHelper.prepareDeleteOriginalImage(context, imageUri)) {
                ScreenshotDeleteOutcome.DeletedDirectly -> {
                    viewModel.showToast("已删除原截图")
                }
                is ScreenshotDeleteOutcome.RequiresConfirmation -> {
                    runCatching {
                        screenshotDeleteLauncher.launch(
                            IntentSenderRequest.Builder(outcome.intentSender).build()
                        )
                    }
                }
                ScreenshotDeleteOutcome.UnsupportedSource -> Unit
            }
        }
    }

    val ruleQrImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        if (pickedUri != null) {
            coroutineScope.launch {
                val decoded = StationRuleQrHelper.decodeRuleTokenFromUri(context, pickedUri)
                if (decoded.isNullOrBlank()) {
                    viewModel.showToast("未在图片中识别到有效规则二维码")
                } else {
                    viewModel.importStationRulesFromText(decoded)
                }
            }
        }
    }

    val screenshotPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { pickedUri ->
        val targetStation = pendingOcrTargetStation
        pendingOcrTargetStation = null
        if (pickedUri != null) {
            viewModel.recognizeScreenshotAndIngest(
                context = context,
                imageUri = pickedUri,
                preferredStationNumber = targetStation
            ) { addedCount, _ ->
                if (addedCount > 0) {
                    showAddOrPasteDialog = false
                    quickAddTargetStation = null
                    if (currentTab != AppTab.HOME) navigateToTab(AppTab.HOME)
                    maybeDeleteScreenshotAfterOcr(pickedUri)
                } else if (addedCount == -1) {
                    showAddOrPasteDialog = false
                    quickAddTargetStation = null
                    if (currentTab != AppTab.HOME) navigateToTab(AppTab.HOME)
                }
            }
        }
    }

    LaunchedEffect(shortcutSignal, shortcutAction, shortcutPlatformType) {
        val action = shortcutAction ?: return@LaunchedEffect
        val platformName = shortcutPlatformType
        onConsumeShortcut()
        when (action) {
            AppShortcutsManager.ACTION_SHORTCUT_OCR -> {
                if (ScreenshotOcrHelper.isSupported) {
                    ScreenshotOcrHelper.warmupAsync(context)
                    pendingOcrTargetStation = null
                    screenshotPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                } else {
                    quickAddTargetStation = null
                    showAddOrPasteDialog = true
                }
            }
            AppShortcutsManager.ACTION_SHORTCUT_QUICK_ADD -> {
                quickAddTargetStation = null
                showAddOrPasteDialog = true
            }
            AppShortcutsManager.ACTION_SHORTCUT_PLATFORM -> {
                val type = platformName?.let { runCatching { IdentityCodeType.valueOf(it) }.getOrNull() }
                if (type != null) {
                    TaobaoDeepLinkLauncher.launchIdentityCode(
                        context = context,
                        type = type,
                        onFeedbackMessage = viewModel::showToast
                    )
                }
            }
        }
    }

    LaunchedEffect(isSettingsLoaded, settings.appShortcutIds, settings.useOriginalBrandIcons) {
        if (!isSettingsLoaded) return@LaunchedEffect
        AppShortcutsManager.syncDynamicShortcuts(
            context = context,
            selectedIds = settings.appShortcutIds,
            useOriginalBrandIcons = settings.useOriginalBrandIcons
        )
    }

    LaunchedEffect(sharedImageSignal, sharedImageUri) {
        val uri = sharedImageUri ?: return@LaunchedEffect
        val tempFilePath = sharedImageTempFilePath
        onConsumeSharedImage()
        if (!ScreenshotOcrHelper.isSupported) {
            io.github.mashirojkb.pickupcode.util.TempCaptureFileGuard.deleteTempCaptureFileSafely(context, tempFilePath)
            viewModel.showToast("轻量版不含离线截图识别，请安装完整版")
            return@LaunchedEffect
        }
        if (currentTab != AppTab.HOME) navigateToTab(AppTab.HOME)
        viewModel.recognizeScreenshotAndIngest(
            context = context,
            imageUri = uri,
            tempFilePath = tempFilePath
        ) { addedCount, _ ->
            if (addedCount == -1) {
                // 等待用户确认目标快递房后再清理临时文件或提示删除原图
            } else if (tempFilePath != null) {
                io.github.mashirojkb.pickupcode.util.TempCaptureFileGuard.deleteTempCaptureFileSafely(context, tempFilePath)
            } else if (addedCount > 0) {
                maybeDeleteScreenshotAfterOcr(uri)
            }
        }
    }

    LaunchedEffect(sharedTextSignal, sharedTextContent) {
        val text = sharedTextContent ?: return@LaunchedEffect
        onConsumeSharedText()
        if (currentTab != AppTab.HOME) navigateToTab(AppTab.HOME)
        viewModel.ingestSharedText(
            rawText = text,
            onNeedManualEdit = { fallbackText ->
                quickAddTargetStation = null
                addDialogInitialTab = 1
                addDialogInitialPasteText = fallbackText
                showAddOrPasteDialog = true
            }
        )
    }
    var showPickedUpHistoryDialog by remember { mutableStateOf(false) }

    // 首次打开与按需触发的权限引导状态（短信读取 + 通知读取，适配 Android 15/16 受限设置与各 ROM 指引）
    val romGuide = remember { RestrictedSettingsHelper.detectRomGuide() }
    var showSmsOnboardingDialog by rememberSaveable { mutableStateOf(false) }
    var smsOnboardingStepName by rememberSaveable { mutableStateOf(SmsOnboardingStep.SMS_PERMISSION.name) }
    val smsOnboardingStep = remember(smsOnboardingStepName) {
        runCatching { SmsOnboardingStep.valueOf(smsOnboardingStepName) }
            .getOrDefault(SmsOnboardingStep.SMS_PERMISSION)
    }
    var onboardingIncludeRestricted by rememberSaveable { mutableStateOf(false) }
    var onboardingIncludeSms by rememberSaveable { mutableStateOf(true) }
    var onboardingIncludeNotification by rememberSaveable { mutableStateOf(true) }
    var onboardingIncludePostNotifications by rememberSaveable { mutableStateOf(false) }
    val onboardingVisibleSteps = remember(
        onboardingIncludeRestricted,
        onboardingIncludeSms,
        onboardingIncludeNotification,
        onboardingIncludePostNotifications
    ) {
        buildList {
            if (onboardingIncludeRestricted) add(SmsOnboardingStep.RESTRICTED_SETTINGS)
            if (onboardingIncludeSms) add(SmsOnboardingStep.SMS_PERMISSION)
            if (onboardingIncludeNotification) add(SmsOnboardingStep.NOTIFICATION_ACCESS)
            if (onboardingIncludePostNotifications) add(SmsOnboardingStep.POST_NOTIFICATIONS)
        }.ifEmpty { listOf(SmsOnboardingStep.SMS_PERMISSION) }
    }
    var awaitingAppInfoReturn by rememberSaveable { mutableStateOf(false) }
    var awaitingNotifSettingsReturn by rememberSaveable { mutableStateOf(false) }
    var hasCompletedRestrictedStepInSession by rememberSaveable { mutableStateOf(false) }
    var returnedWithoutLift by remember { mutableStateOf(false) }
    var hasTriedDirectSmsAfterReturn by remember { mutableStateOf(false) }
    var justUnlockedRestricted by rememberSaveable { mutableStateOf(false) }
    var justGrantedSms by rememberSaveable { mutableStateOf(false) }
    var returnedFromNotifWithoutGrant by remember { mutableStateOf(false) }
    var hasRequestedSmsInSession by rememberSaveable { mutableStateOf(false) }
    var isSmsPermanentlyDenied by remember { mutableStateOf(false) }
    var awaitingPermissionsAfterStationSetup by rememberSaveable { mutableStateOf(false) }
    var awaitingWidgetGuideAfterOnboarding by rememberSaveable { mutableStateOf(false) }
    var showWidgetOnboardingGuideDialog by rememberSaveable { mutableStateOf(false) }
    var showOnboardingAllWidgetsDialog by rememberSaveable { mutableStateOf(false) }
    var hasTriggeredInitialPermissionFlow by rememberSaveable { mutableStateOf(false) }

    val completeOnboardingAndContinue: () -> Unit = {
        showSmsOnboardingDialog = false
        awaitingAppInfoReturn = false
        awaitingNotifSettingsReturn = false
        returnedWithoutLift = false
        hasTriedDirectSmsAfterReturn = false
        justUnlockedRestricted = false
        justGrantedSms = false
        returnedFromNotifWithoutGrant = false
        if (onboardingIncludeNotification && !latestSettings.notificationAccessPrompted) {
            viewModel.markNotificationAccessPrompted()
        }
        if (onboardingIncludePostNotifications && !latestSettings.postNotificationsPrompted) {
            viewModel.markPostNotificationsPrompted()
        }
        if (awaitingWidgetGuideAfterOnboarding) {
            awaitingWidgetGuideAfterOnboarding = false
            if (!latestSettings.widgetOnboardingPrompted) {
                showWidgetOnboardingGuideDialog = true
            }
        }
    }

    val openPermissionOnboardingDialog: (Boolean, Boolean, Boolean) -> Unit = { fromStartup, includeSms, includeNotif ->
        val restrictedState = RestrictedSettingsHelper.checkRestrictedSettingsState(context)
        val needsRestricted = restrictedState == RestrictedSettingsState.RESTRICTED &&
            !hasCompletedRestrictedStepInSession
        // 首次启动仅引导核心取件码来源权限（短信 + 可选白名单通知读取），进阶通知/保活权限延后至开启对应开关时就地引导
        val includePostNotif = false
        onboardingIncludeRestricted = needsRestricted ||
            (includeSms && hasCompletedRestrictedStepInSession)
        onboardingIncludeSms = includeSms
        onboardingIncludeNotification = includeNotif
        onboardingIncludePostNotifications = includePostNotif
        smsOnboardingStepName = when {
            needsRestricted -> SmsOnboardingStep.RESTRICTED_SETTINGS.name
            includeSms -> SmsOnboardingStep.SMS_PERMISSION.name
            else -> SmsOnboardingStep.NOTIFICATION_ACCESS.name
        }
        awaitingAppInfoReturn = false
        awaitingNotifSettingsReturn = false
        returnedWithoutLift = false
        hasTriedDirectSmsAfterReturn = false
        justUnlockedRestricted = restrictedState == RestrictedSettingsState.ALLOWED ||
            hasCompletedRestrictedStepInSession
        justGrantedSms = false
        returnedFromNotifWithoutGrant = false
        isSmsPermanentlyDenied = RestrictedSettingsHelper.isSmsPermissionPermanentlyDenied(
            context = context,
            hasRequestedBefore = hasRequestedSmsInSession
        )
        if (includeNotif && !latestSettings.notificationAccessPrompted) {
            viewModel.markNotificationAccessPrompted()
        }
        if (fromStartup) {
            awaitingWidgetGuideAfterOnboarding = !latestSettings.widgetOnboardingPrompted
        }
        showSmsOnboardingDialog = true
    }

    val continueOnboardingAfterStationSetup: (openCustomRules: Boolean) -> Unit = { openCustomRules ->
        showStationCountSetupDialog = false
        awaitingPermissionsAfterStationSetup = false
        if (openCustomRules) {
            viewModel.markWidgetOnboardingPrompted()
            navigateToTab(AppTab.SETTINGS)
            activeSettingsSubPageName = SettingsSubPage.STATION_MANAGEMENT.name
        } else if (!latestSettings.widgetOnboardingPrompted) {
            showWidgetOnboardingGuideDialog = true
        }
    }

    val openNotificationSettingsPage: () -> Unit = {
        if (PickupNotificationListenerService.openNotificationAccessSettings(context)) {
            awaitingNotifSettingsReturn = true
        } else {
            viewModel.showToast("请在系统设置中搜索「通知使用权」开启")
        }
    }

    val postNotificationsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasRequestedPostNotifInSession = true
        val postNow = granted || PickupLiveUpdateManager.hasPostNotificationsPermission(context)
        hasPostNotificationsPermission = postNow
        canPostPromotedNotifications = PickupLiveUpdateManager.canPostPromotedNotifications(context)
        if (postNow) {
            viewModel.showToast("通知权限已开启")
            coroutineScope.launch {
                PickupLiveUpdateManager.syncLiveUpdateSync(context)
                isLiveUpdateActive = PickupLiveUpdateManager.isLiveUpdateActive(context)
            }
            if (showSmsOnboardingDialog && smsOnboardingStep == SmsOnboardingStep.POST_NOTIFICATIONS) {
                completeOnboardingAndContinue()
            }
        } else {
            if (showSmsOnboardingDialog && smsOnboardingStep == SmsOnboardingStep.POST_NOTIFICATIONS) {
                completeOnboardingAndContinue()
            } else {
                val activity = context as? Activity
                val shouldShowRationale = activity != null &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(
                        activity,
                        Manifest.permission.POST_NOTIFICATIONS
                    )
                if (!shouldShowRationale) {
                    PickupLiveUpdateManager.openNotificationSettings(context)
                }
            }
        }
    }

    val requestPostNotificationsPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val activity = context as? Activity
            val shouldShowRationale = activity != null &&
                androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(
                    activity,
                    Manifest.permission.POST_NOTIFICATIONS
                )
            if (hasRequestedPostNotifInSession && !shouldShowRationale) {
                PickupLiveUpdateManager.openNotificationSettings(context)
            } else {
                postNotificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            hasPostNotificationsPermission = true
        }
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        hasRequestedSmsInSession = true
        val smsGranted = checkSmsPermission(context)
        hasSmsPermission = smsGranted
        if (smsGranted) {
            val app = context.applicationContext as? PickupApplication
            app?.ensureSmsObserverRegistered()
            if (app?.startupRecoveryState?.value?.status != io.github.mashirojkb.pickupcode.data.backup.StartupRecoveryStatus.FAILED_LOCKED) {
                viewModel.scanRecentSmsOnAppOpen(context)
            }
            viewModel.showToast("短信读取权限已开启")
            val notifNow = PickupNotificationListenerService.isNotificationAccessEnabled(context)
            hasNotificationAccess = notifNow
            val postNow = PickupLiveUpdateManager.hasPostNotificationsPermission(context)
            hasPostNotificationsPermission = postNow
            if (showSmsOnboardingDialog && onboardingIncludeNotification && !notifNow) {
                justGrantedSms = true
                returnedFromNotifWithoutGrant = false
                smsOnboardingStepName = SmsOnboardingStep.NOTIFICATION_ACCESS.name
            } else if (showSmsOnboardingDialog && onboardingIncludePostNotifications && !postNow) {
                smsOnboardingStepName = SmsOnboardingStep.POST_NOTIFICATIONS.name
            } else {
                completeOnboardingAndContinue()
            }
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
                        smsOnboardingStepName = if (onboardingIncludeSms) {
                            SmsOnboardingStep.SMS_PERMISSION.name
                        } else {
                            SmsOnboardingStep.NOTIFICATION_ACCESS.name
                        }
                    } else {
                        returnedWithoutLift = true
                        hasTriedDirectSmsAfterReturn = true
                    }
                } else if (explicitlyRestrictedNow) {
                    onboardingIncludeRestricted = true
                    returnedWithoutLift = true
                    hasTriedDirectSmsAfterReturn = true
                    smsOnboardingStepName = SmsOnboardingStep.RESTRICTED_SETTINGS.name
                }
            } else if (explicitlyRestrictedNow || permanentlyDeniedNow) {
                openPermissionOnboardingDialog(false, true, false)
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
            openPermissionOnboardingDialog(false, true, false)
        } else {
            launchRuntimeSmsRequest()
        }
    }

    val requestNotificationAccess: () -> Unit = {
        openPermissionOnboardingDialog(false, false, true)
    }

    // 首次启动分层编排：1. 快递房基础配置（含二级位置可选项） → 2. 核心权限（短信/通知读取） → 3. 桌面小组件收尾推荐（仅一次）
    LaunchedEffect(isSettingsLoaded) {
        if (!isSettingsLoaded || hasTriggeredInitialPermissionFlow) return@LaunchedEffect
        hasTriggeredInitialPermissionFlow = true
        viewModel.ensureFirstLaunchTimestampRecorded()

        val smsNow = checkSmsPermission(context)
        val notifNow = PickupNotificationListenerService.isNotificationAccessEnabled(context)
        val postNow = PickupLiveUpdateManager.hasPostNotificationsPermission(context)
        hasSmsPermission = smsNow
        hasNotificationAccess = notifNow
        hasPostNotificationsPermission = postNow
        canPostPromotedNotifications = PickupLiveUpdateManager.canPostPromotedNotifications(context)
        canScheduleExactAlarms = PickupLiveUpdateManager.canScheduleExactAlarms(context)
                isLockscreenDetailsAlwaysShown = PickupLiveUpdateManager.isLockscreenPrivateDetailsAllowed(context)
        isIgnoringBatteryOptimizations = PickupLiveUpdateManager.isIgnoringBatteryOptimizations(context)
        isLiveUpdateActive = PickupLiveUpdateManager.isLiveUpdateActive(context)
        PickupLiveUpdateManager.applyExcludeFromRecents(context, settings.excludeFromRecents)

        // 首次安装不再强制弹窗要求授权：仅引导设置快递房数量，权限改由首页「去授权」跳转「权限」页由用户自主开启
        when {
            !settings.stationCountPrompted -> {
                showStationCountSetupDialog = true
            }
            !settings.widgetOnboardingPrompted -> {
                showWidgetOnboardingGuideDialog = true
            }
        }
    }

    // Phase 6：每日随机轮换图标严禁在前台/冷启动期间调用 setComponentEnabledSetting，
    // 仅计算并暂存 pending 目标图标，由 PickupApplication 在确认完全退至后台 1.5s 后无感执行
    var rotatedDateInSession by rememberSaveable { mutableStateOf("") }
    fun maybeRotateDailyIconNow(
        dailyEnabled: Boolean,
        lastRotateDate: String,
        shuffleQueue: List<String>
    ) {
        val todayKey = AppIconManager.currentLocalDateKey()
        if (rotatedDateInSession == todayKey) return
        if (shouldRotateDailyAppIcon(dailyEnabled, lastRotateDate, todayKey)) {
            rotatedDateInSession = todayKey
            val currentStyle = AppIconManager.getPendingIconSwitch()?.target
                ?: AppIconManager.getCachedActiveIconStyle()
            val (nextStyle, remainingQueue) = drawNextDailyIconFromShuffleBag(
                current = currentStyle,
                savedQueueSlotIds = shuffleQueue
            )
            AppIconManager.schedulePendingIconSwitch(
                target = nextStyle,
                dailyRotateDateKey = todayKey,
                updatedShuffleQueueSlotIds = remainingQueue
            )
            activeAppIconStyle = nextStyle
        }
    }

    LaunchedEffect(
        isSettingsLoaded,
        settings.dailyRandomAppIcon,
        settings.lastDailyIconRotateDate,
        settings.dailyIconShuffleQueue
    ) {
        if (!isSettingsLoaded) return@LaunchedEffect
        maybeRotateDailyIconNow(
            dailyEnabled = settings.dailyRandomAppIcon,
            lastRotateDate = settings.lastDailyIconRotateDate,
            shuffleQueue = settings.dailyIconShuffleQueue
        )
    }

    // 每次返回应用刷新短信/通知权限与受限设置状态：自动衔接下一步或收起弹窗，并在跨日回到前台时触发每日洗牌轮换
    val latestDailyRandomEnabled by rememberUpdatedState(settings.dailyRandomAppIcon)
    val latestLastRotateDate by rememberUpdatedState(settings.lastDailyIconRotateDate)
    val latestDailyShuffleQueue by rememberUpdatedState(settings.dailyIconShuffleQueue)
    val latestSettingsLoaded by rememberUpdatedState(isSettingsLoaded)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                if (latestSettingsLoaded) {
                    maybeRotateDailyIconNow(
                        dailyEnabled = latestDailyRandomEnabled,
                        lastRotateDate = latestLastRotateDate,
                        shuffleQueue = latestDailyShuffleQueue
                    )
                }
                activeAppIconStyle = AppIconManager.getPendingIconSwitch()?.target
                    ?: AppIconManager.getCachedActiveIconStyle()
                coroutineScope.launch {
                    val resolved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        AppIconManager.getActiveIconStyle(context.applicationContext)
                    }
                    activeAppIconStyle = AppIconManager.getPendingIconSwitch()?.target ?: resolved
                }
                val smsNow = checkSmsPermission(context)
                val wasSmsGranted = hasSmsPermission
                hasSmsPermission = smsNow

                val notifNow = PickupNotificationListenerService.isNotificationAccessEnabled(context)
                val wasNotifGranted = hasNotificationAccess
                hasNotificationAccess = notifNow
                if (!wasNotifGranted && notifNow) {
                    viewModel.showToast("通知读取权限已开启")
                }

                val postNow = PickupLiveUpdateManager.hasPostNotificationsPermission(context)
                hasPostNotificationsPermission = postNow
                canPostPromotedNotifications = PickupLiveUpdateManager.canPostPromotedNotifications(context)
                canScheduleExactAlarms = PickupLiveUpdateManager.canScheduleExactAlarms(context)
                isLockscreenDetailsAlwaysShown = PickupLiveUpdateManager.isLockscreenPrivateDetailsAllowed(context)
                isIgnoringBatteryOptimizations = PickupLiveUpdateManager.isIgnoringBatteryOptimizations(context)
                isLiveUpdateActive = PickupLiveUpdateManager.isLiveUpdateActive(context)
                if (latestSettingsLoaded) {
                    PickupLiveUpdateManager.applyExcludeFromRecents(context, latestSettings.excludeFromRecents)
                }

                if (smsNow) {
                    val app = context.applicationContext as? PickupApplication
                    app?.ensureSmsObserverRegistered()
                    if (app?.startupRecoveryState?.value?.status != io.github.mashirojkb.pickupcode.data.backup.StartupRecoveryStatus.FAILED_LOCKED) {
                        viewModel.scanRecentSmsOnAppOpen(context)
                    }
                    if (!wasSmsGranted) {
                        viewModel.showToast("短信读取权限已开启")
                    }
                }

                if (showSmsOnboardingDialog) {
                    when (smsOnboardingStep) {
                        SmsOnboardingStep.RESTRICTED_SETTINGS -> {
                            val restrictedNow = RestrictedSettingsHelper.checkRestrictedSettingsState(context)
                            val shouldAdvance = restrictedNow != RestrictedSettingsState.RESTRICTED ||
                                (awaitingAppInfoReturn && RestrictedSettingsHelper.shouldAdvancePastRestrictedStepOnReturn(context))
                            if (shouldAdvance) {
                                awaitingAppInfoReturn = false
                                hasCompletedRestrictedStepInSession = true
                                justUnlockedRestricted = true
                                returnedWithoutLift = false
                                hasTriedDirectSmsAfterReturn = false
                                smsOnboardingStepName = when {
                                    onboardingIncludeSms && !smsNow -> SmsOnboardingStep.SMS_PERMISSION.name
                                    onboardingIncludeNotification && !notifNow -> SmsOnboardingStep.NOTIFICATION_ACCESS.name
                                    else -> {
                                        completeOnboardingAndContinue()
                                        smsOnboardingStepName
                                    }
                                }
                            } else if (awaitingAppInfoReturn) {
                                awaitingAppInfoReturn = false
                                returnedWithoutLift = true
                            }
                        }
                        SmsOnboardingStep.SMS_PERMISSION -> {
                            awaitingAppInfoReturn = false
                            if (smsNow) {
                                if (onboardingIncludeNotification && !notifNow) {
                                    justGrantedSms = true
                                    returnedFromNotifWithoutGrant = false
                                    smsOnboardingStepName = SmsOnboardingStep.NOTIFICATION_ACCESS.name
                                } else {
                                    completeOnboardingAndContinue()
                                }
                            } else {
                                isSmsPermanentlyDenied = RestrictedSettingsHelper.isSmsPermissionPermanentlyDenied(
                                    context = context,
                                    hasRequestedBefore = hasRequestedSmsInSession
                                )
                            }
                        }
                        SmsOnboardingStep.NOTIFICATION_ACCESS -> {
                            awaitingAppInfoReturn = false
                            if (notifNow) {
                                awaitingNotifSettingsReturn = false
                                returnedFromNotifWithoutGrant = false
                                if (onboardingIncludePostNotifications && !postNow) {
                                    smsOnboardingStepName = SmsOnboardingStep.POST_NOTIFICATIONS.name
                                } else {
                                    completeOnboardingAndContinue()
                                }
                            } else if (awaitingNotifSettingsReturn) {
                                awaitingNotifSettingsReturn = false
                                returnedFromNotifWithoutGrant = true
                            }
                        }
                        SmsOnboardingStep.POST_NOTIFICATIONS -> {
                            awaitingAppInfoReturn = false
                            awaitingNotifSettingsReturn = false
                            if (postNow) {
                                completeOnboardingAndContinue()
                            }
                        }
                    }
                } else {
                    awaitingAppInfoReturn = false
                    awaitingNotifSettingsReturn = false
                }

                if (latestItemsLoaded) {
                    PickupWidgetProvider.notifyWidgetDataChanged(context)
                    coroutineScope.launch {
                        PickupLiveUpdateManager.syncLiveUpdateSync(context)
                        isLiveUpdateActive = PickupLiveUpdateManager.isLiveUpdateActive(context)
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // 根据待取快递数量与设置页开关（识别规则、身份码跳转链路、实况通知与隐藏后台卡片）实时同步
    LaunchedEffect(isItemsLoaded, isSettingsLoaded, items, settings) {
        if (!isItemsLoaded || !isSettingsLoaded) return@LaunchedEffect
        PickupLiveUpdateManager.applyExcludeFromRecents(context, settings.excludeFromRecents)
        PickupWidgetProvider.notifyWidgetDataChanged(context)
        PickupLiveUpdateManager.syncLiveUpdateSync(context)
        StationClosingReminderManager.syncClosingReminderSync(context)
        isLiveUpdateActive = PickupLiveUpdateManager.isLiveUpdateActive(context)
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
        pagerState.getOffsetDistanceInPages(0)
        backdropContentVersion
    }

    val dialogReducedMotion = rememberReducedMotionEnabled()
    // 单一共享 120Hz 临界阻尼物理弹簧进度（0f -> 1f）：
    // 严格同源驱动一级页视差、压暗遮罩与二级/三级页滑移，消除双独立弹簧失步、硬截断像素跳变与动画收尾微震。
    val subPageTransitionSpec = remember(dialogReducedMotion) {
        if (dialogReducedMotion) {
            tween<Float>(durationMillis = 150, easing = FastOutSlowInEasing)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 460f,
                visibilityThreshold = 0.0002f
            )
        }
    }
    val subPageProgressState = animateFloatAsState(
        targetValue = if (activeSettingsSubPage != null) 1f else 0f,
        animationSpec = subPageTransitionSpec,
        visibilityThreshold = 0.0002f,
        label = "settings_subpage_progress"
    )
    val iconPickerProgressState = animateFloatAsState(
        targetValue = if (hasActiveDetailPage) 1f else 0f,
        animationSpec = subPageTransitionSpec,
        visibilityThreshold = 0.0002f,
        label = "icon_picker_progress"
    )
    val shouldRenderSettingsSubPage by remember {
        derivedStateOf {
            activeSettingsSubPage != null || subPageProgressState.value > 0.0002f
        }
    }
    val shouldRenderIconPicker by remember {
        derivedStateOf {
            hasActiveDetailPage || iconPickerProgressState.value > 0.0002f
        }
    }
    val isSubPageTransitioning by remember {
        derivedStateOf {
            val p1 = subPageProgressState.value
            val p2 = iconPickerProgressState.value
            (p1 > 0.0002f && p1 < 0.9998f) || (p2 > 0.0002f && p2 < 0.9998f)
        }
    }
    var recordedBackdropVersion by remember { mutableIntStateOf(-1) }
    var recordedBackdropSize by remember { mutableStateOf(IntSize.Zero) }

    CompositionLocalProvider(
        LocalDialogOverlayHost provides dialogOverlayHost,
        LocalAppLanguage provides settings.appLanguage,
        LocalElderMode provides ElderModeMetrics.forEnabled(settings.elderModeEnabled)
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (isDark) Color.Black else Color(0xFFE5E5EA))
    ) {
        // 景深承载层：弹窗弹出时做景深微缩 + GPU 模糊；设置二级页推入/返回时纯 GPU 视差左移联动（零重组、无硬截断）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val parallax = subPageProgressState.value
                    translationX = if (!dialogReducedMotion) {
                        -size.width * 0.22f * parallax
                    } else {
                        0f
                    }
                    val depth = dialogOverlayHost.maxDepthProgress
                    if (depth > 0.004f) {
                        if (!dialogReducedMotion) {
                            val depthScale = 1f - 0.032f * depth
                            scaleX = depthScale
                            scaleY = depthScale
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val blurPx = (9f * density * depth).coerceAtLeast(0.5f)
                            renderEffect = AndroidRenderEffect.createBlurEffect(
                                blurPx,
                                blurPx,
                                AndroidShader.TileMode.CLAMP
                            ).asComposeRenderEffect()
                        }
                    } else {
                        renderEffect = null
                    }
                }
        ) {
        // 层级 1：主内容与光影背景录制层（全程统一经 drawLayer(backdropLayer) 合成，过渡期直接复用静态纹理，消除结束帧管线切换微震）
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    backdropState.hostCoordinates = coords
                    backdropState.hostRootOrigin = coords.positionInRoot()
                }
                .drawWithContent {
                    val versionNow = backdropContentVersion
                    val currentSize = IntSize(
                        width = size.width.roundToInt(),
                        height = size.height.roundToInt()
                    )
                    val mustRecord = !isSubPageTransitioning ||
                        recordedBackdropVersion != versionNow ||
                        recordedBackdropSize != currentSize
                    if (mustRecord) {
                        backdropLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        recordedBackdropVersion = versionNow
                        recordedBackdropSize = currentSize
                    }
                    drawLayer(backdropLayer)
                }
        ) {
            LiquidGlassBackdrop(seasonalThemeType = activeSeasonalTheme) {
                val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                val reducedMotion = rememberReducedMotionEnabled()
                // 主界面与设置页全屏贯通滚动，顶部状态栏与底部导航手势条区域叠加纯透明 DstIn 柔化渐隐（Apple HIG Scroll Edge Effect），
                // 彻底消除系统栏边缘直角硬切，且不影响底栏 64dp 液态玻璃的真实背景折射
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
                            val bottomPadPx = navBarBottom.toPx()
                            val bottomFadeHeightPx = bottomPadPx + 12.dp.toPx()
                            val bottomFadeBrush = if (bottomFadeHeightPx > 1f && size.height > bottomFadeHeightPx) {
                                val bottomStartY = size.height - bottomFadeHeightPx
                                val solidEnd = ((12.dp.toPx() * 0.35f) / bottomFadeHeightPx).coerceIn(0.05f, 0.45f)
                                Brush.verticalGradient(
                                    0f to Color.Black,
                                    solidEnd to Color.Black.copy(alpha = 0.76f),
                                    0.74f to Color.Black.copy(alpha = 0.24f),
                                    1f to Color.Transparent,
                                    startY = bottomStartY,
                                    endY = size.height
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
                                if (bottomFadeBrush != null) {
                                    drawRect(
                                        brush = bottomFadeBrush,
                                        topLeft = Offset(0f, size.height - bottomFadeHeightPx),
                                        size = Size(size.width, bottomFadeHeightPx),
                                        blendMode = BlendMode.DstIn
                                    )
                                }
                            }
                        }
                ) {
                    // 仅保留底栏切换与系统返回驱动的平滑弹簧切页，关闭手势水平滑动翻页
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = if (isPagerWarmedUp) 1 else 0,
                        pageSpacing = 12.dp,
                        userScrollEnabled = false,
                        key = { page -> AppTab.entries[page].name },
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val pageOffset = pagerState.getOffsetDistanceInPages(page)
                                    val visuals = computePageTransitionVisuals(pageOffset)
                                    alpha = visuals.alpha
                                    if (!reducedMotion) {
                                        scaleX = visuals.scale
                                        scaleY = visuals.scale
                                    }
                                    transformOrigin = TransformOrigin(visuals.pivotFractionX, 0.5f)
                                }
                        ) {
                                    when (AppTab.entries[page]) {
                                        AppTab.HOME -> {
                                            HomeScreen(
                                                items = items,
                                                stationRules = settings.stationRules,
                                                pickupSortMode = settings.pickupSortMode,
                                                showSubLocationGlobal = settings.showSubLocationGlobal,
                                                prioritizeSubLocationSort = settings.prioritizeSubLocationSort,
                                                subLocationStationOverrides = settings.subLocationStationOverrides,
                                                customSubLocationRules = settings.customSubLocationRules,
                                                enableStationCollapse = settings.enableStationCollapse,
                                                enableStationMarkAll = settings.enableStationMarkAll,
                                                swipeToMarkPickedUpEnabled = settings.swipeToMarkPickedUpEnabled,
                                                productRemarkDisplayMode = settings.productRemarkDisplayMode,
                                                overdueAlertEnabled = settings.overdueAlertEnabled,
                                                overdueAlertDays = settings.overdueAlertDays,
                                                homeSectionOrder = settings.homeSectionOrder,
                                                isDataReady = isItemsLoaded && isSettingsLoaded,
                                                selectedItemIds = selectedItemIds,
                                                exitingItemIds = batchExitingItemIds,
                                                isShareSelectionMode = isShareSelectionMode,
                                                shareSelectedIds = shareSelectedIds,
                                                showCainiaoAppIdentityBanner = settings.showCainiaoAppIdentityBanner,
                                                showCainiaoIdentityBanner = settings.showCainiaoIdentityBanner,
                                                showTaobaoIdentityBanner = settings.showTaobaoIdentityBanner,
                                                showPinduoduoIdentityBanner = settings.showPinduoduoIdentityBanner,
                                                showJdIdentityBanner = settings.showJdIdentityBanner,
                                                showJdOrderIdentityBanner = settings.showJdOrderIdentityBanner,
                                                showDouyinIdentityBanner = settings.showDouyinIdentityBanner,
                                                enabledIdentityTypesOverride = settings.enabledIdentityTypes(),
                                                useOriginalBrandIcons = settings.useOriginalBrandIcons,
                                                identityCodeOrder = settings.identityCodeOrder,
                                                isTabActive = currentTab == AppTab.HOME,
                                                seasonalThemeType = activeSeasonalTheme,
                                                showPendingPurchasesOnHome = settings.showPendingPurchasesOnHome,
                                                pendingPurchases = settings.activePendingPurchases,
                                                hasSmsPermission = hasSmsPermission,
                                                supportsScreenshotOcr = ScreenshotOcrHelper.isSupported,
                                                onEnterShareMode = {
                                                    if (pendingItems.isEmpty()) {
                                                        viewModel.showToast("暂无待取快递可分享")
                                                    } else if (activeSelectedItems.isNotEmpty()) {
                                                        showShareMethodDialog = true
                                                    } else {
                                                        shareSelectedIds = emptySet()
                                                        isShareSelectionMode = true
                                                        viewModel.showToast("请勾选要分享的取件码")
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
                                                hasAnyRecognitionPermission = hasSmsPermission || hasNotificationAccess,
                                                onOpenPermissionsSettings = {
                                                    navigateToTab(AppTab.SETTINGS)
                                                    activeSettingsSubPageName = SettingsSubPage.PERMISSIONS.name
                                                },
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
                                                onQuickMarkSinglePickedUp = triggerQuickMarkWithUndo,
                                                consumeRestoredEntrance = undoToaster::consumeRestoredEntrance,
                                                onMarkStationAllPickedUp = triggerStationMarkAllWithUndo,
                                                onMoveUnclassifiedItems = { activeMoveUnclassifiedItems = it },
                                                onAddPendingPurchase = {
                                                    editingPendingPurchase = null
                                                    showAddPendingPurchaseDialog = true
                                                },
                                                onEditPendingPurchase = { purchase ->
                                                    editingPendingPurchase = purchase
                                                    showAddPendingPurchaseDialog = true
                                                },
                                                onDeletePendingPurchase = { purchase ->
                                                    viewModel.deletePendingPurchaseSilent(purchase.id) { removed ->
                                                        undoToaster.showPendingPurchaseUndo(removed)
                                                    }
                                                },
                                                onOpenHistoryPackages = { showPickedUpHistoryDialog = true },
                                                onFeedbackMessage = viewModel::showToast,
                                                listState = homeListState
                                            )
                                        }

                                        AppTab.SETTINGS -> {
                                            val isKeepAliveReady = isIgnoringBatteryOptimizations &&
                                                (!PickupLiveUpdateManager.needsOemAutoStartStep() || settings.autoStartConfirmed)
                                            val isPermissionsReady = hasSmsPermission ||
                                                (hasNotificationAccess && isKeepAliveReady)
                                            SettingsScreen(
                                                appVersionName = appVersionName,
                                                isPermissionsReady = isPermissionsReady,
                                                onOpenSubPage = { subPage ->
                                                    activeSettingsSubPageName = subPage.name
                                                },
                                                onFeedbackMessage = viewModel::showToast,
                                                listState = settingsListState
                                            )
                                        }
                                    }
                        }
                    }
                }
            }
        }

        // 层级 2：同级悬浮液态玻璃覆盖层（底部三段式悬浮导航底栏）
        CompositionLocalProvider(LocalLiquidGlassBackdropState provides backdropState) {
            Box(modifier = Modifier.fillMaxSize()) {
                HomeBottomFloatingBar(
                    currentTab = currentTab,
                    selectedCount = activeSelectedCount,
                    isShareSelectionMode = isShareSelectionMode,
                    undoEntry = undoToaster.activeEntry,
                    seasonalThemeType = activeSeasonalTheme,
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
                    onConfirmPickedUp = triggerBatchConfirmWithUndo,
                    onDeleteSelected = viewModel::deleteSelectedItems,
                    onUndoPickedUp = triggerUndoRestore,
                    onUndoPendingPurchase = viewModel::restorePendingPurchase,
                    onDismissUndo = undoToaster::dismiss,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 14.dp)
                )
            }
        }
        }

        // 二级页底层柔和压暗遮罩（纯 drawBehind 绘制期读取，与单一共享弹簧严格同步归零）
        val subPageScrimMaxAlpha = if (isDark) 0.28f else 0.14f
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val parallax = subPageProgressState.value
                    if (parallax > 0.0002f) {
                        drawRect(Color.Black.copy(alpha = subPageScrimMaxAlpha * parallax))
                    }
                }
        )

        // 层级 2.4：设置二级子页面（与一级页共用唯一 120Hz 物理弹簧进度，确保同帧落位与屏幕外静默卸载）
        if (shouldRenderSettingsSubPage) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val subProgress = subPageProgressState.value
                        val iconProgress = iconPickerProgressState.value
                        if (dialogReducedMotion) {
                            alpha = subProgress
                            translationX = 0f
                        } else {
                            alpha = 1f
                            translationX = size.width * (1f - subProgress) - size.width * 0.22f * iconProgress
                        }
                        val depth = dialogOverlayHost.maxDepthProgress
                        if (depth > 0.004f) {
                            if (!dialogReducedMotion) {
                                val depthScale = 1f - 0.032f * depth
                                scaleX = depthScale
                                scaleY = depthScale
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val blurPx = (9f * density * depth).coerceAtLeast(0.5f)
                                renderEffect = AndroidRenderEffect.createBlurEffect(
                                    blurPx,
                                    blurPx,
                                    AndroidShader.TileMode.CLAMP
                                ).asComposeRenderEffect()
                            }
                        } else {
                            renderEffect = null
                        }
                    }
            ) {
            val currentSubPage = lastRenderedSettingsSubPage
            when (currentSubPage) {
                SettingsSubPage.APPEARANCE -> {
                    AppearanceSettingsScreen(
                        settings = settings,
                        activeAppIconStyle = activeAppIconStyle,
                        onOpenAppIconPicker = { activeDetailPageName = SettingsDetailPage.APP_ICON_PICKER.name },
                        onToggleElderMode = { enabled ->
                            viewModel.setElderModeEnabled(context, enabled)
                        },
                        onToggleSwipeToMarkPickedUp = viewModel::setSwipeToMarkPickedUpEnabled,
                        onSelectProductRemarkDisplayMode = viewModel::setProductRemarkDisplayMode,
                        onAddRemarkPreset = viewModel::addRemarkPreset,
                        onRemoveRemarkPreset = viewModel::removeRemarkPreset,
                        onResetRemarkPresets = viewModel::resetRemarkPresets,
                        onSelectAppLanguage = { lang ->
                            viewModel.setAppLanguage(context, lang)
                        },
                        onSelectPickupSortMode = viewModel::setPickupSortMode,
                        onToggleStationCollapse = viewModel::setEnableStationCollapse,
                        onToggleStationMarkAll = viewModel::setEnableStationMarkAll,
                        onToggleShowPendingPurchasesOnHome = viewModel::setShowPendingPurchasesOnHome,
                        onToggleSeasonalTheme = viewModel::setSeasonalThemeEnabled,
                        onSelectSeasonalThemePreference = viewModel::setSeasonalThemePreference,
                        onReorderHomeSections = viewModel::reorderHomeSections,
                        onBack = { activeSettingsSubPageName = null }
                    )
                }
                SettingsSubPage.SHORTCUTS_WIDGETS -> {
                    ShortcutsWidgetsSettingsScreen(
                        settings = settings,
                        onToggleWidgetProductRemark = viewModel::setShowWidgetProductRemark,
                        onToggleUseOriginalBrandIcons = viewModel::setUseOriginalBrandIcons,
                        onToggleIdentityCode = viewModel::setIdentityCodeEnabled,
                        onReorderIdentityCodes = viewModel::reorderIdentityCodes,
                        onResetIdentityCodeOrder = viewModel::resetIdentityCodeOrder,
                        onUpdateAppShortcuts = { ids ->
                            viewModel.setAppShortcutIds(context, ids)
                        },
                        onFeedbackMessage = viewModel::showToast,
                        onBack = { activeSettingsSubPageName = null }
                    )
                }
                SettingsSubPage.RECOGNITION_SOURCES -> {
                    RecognitionSourcesSettingsScreen(
                        settings = settings,
                        notificationHistoryCount = notificationHistory.size,
                        initialOpenExcludedTokens = pendingExcludedTokensOpen,
                        onOpenNotificationApps = {
                            activeDetailPageName = SettingsDetailPage.NOTIFICATION_APPS.name
                        },
                        onOpenNotificationHistory = {
                            viewModel.ensureNotificationHistoryLoaded(context)
                            activeDetailPageName = SettingsDetailPage.NOTIFICATION_HISTORY.name
                        },
                        onToggleAutoReadClipboardOnLaunch = viewModel::setAutoReadClipboardOnLaunch,
                        onToggleAutoAddNewStation = viewModel::setAutoAddNewStation,
                        onToggleAutoDeleteScreenshotAfterOcr = viewModel::setAutoDeleteScreenshotAfterOcr,
                        onAddExcludedCodeToken = viewModel::addExcludedCodeToken,
                        onRemoveExcludedCodeToken = viewModel::removeExcludedCodeToken,
                        onBack = { activeSettingsSubPageName = null }
                    )
                }
                SettingsSubPage.STATION_MANAGEMENT -> {
                    RulesSettingsScreen(
                        settings = settings,
                        items = items,
                        initialOpenRuleTest = pendingRuleSimulatorOpen,
                        initialOpenRuleQrExport = pendingRuleQrExportOpen,
                        onAddStation = viewModel::addStationRule,
                        onDeleteStation = viewModel::deleteStationRule,
                        onReorderStations = viewModel::reorderStationRules,
                        onAddStationKeyword = viewModel::addStationKeyword,
                        onRemoveStationKeyword = viewModel::removeStationKeyword,
                        onUpdateStationRuleInfo = viewModel::updateStationRuleInfo,
                        onSplitStationRule = viewModel::splitStationRule,
                        onSetSubLocationGlobal = viewModel::setSubLocationGlobal,
                        onTogglePrioritizeSubLocationSort = viewModel::setPrioritizeSubLocationSort,
                        onSetSubLocationForStation = viewModel::setSubLocationForStation,
                        onAddCustomSubLocationRule = viewModel::addCustomSubLocationRule,
                        onRemoveCustomSubLocationRule = viewModel::removeCustomSubLocationRule,
                        onUpdateStationCustomBusinessHours = { stationNum, hours ->
                            viewModel.setStationCustomBusinessHours(context, stationNum, hours)
                        },
                        onResetStationRules = viewModel::resetStationRules,
                        onAddExcludedCodeToken = viewModel::addExcludedCodeToken,
                        onExportStationRules = { viewModel.exportStationRulesToClipboard(context) },
                        onImportStationRules = viewModel::importStationRulesFromText,
                        onExportStationRulesTokenText = viewModel::exportStationRulesTokenText,
                        onPickRuleQrImage = {
                            ruleQrImagePickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onFeedbackMessage = viewModel::showToast,
                        onBack = { activeSettingsSubPageName = null }
                    )
                }
                SettingsSubPage.NOTIFICATIONS -> {
                    NotificationsSettingsScreen(
                        settings = settings,
                        canPostPromotedNotifications = canPostPromotedNotifications,
                        onToggleOverdueAlertEnabled = { enabled ->
                            viewModel.setOverdueAlertEnabled(context, enabled)
                        },
                        onSelectOverdueAlertDays = { days ->
                            viewModel.setOverdueAlertDays(context, days)
                        },
                        onToggleClosingReminderEnabled = { enabled ->
                            viewModel.setClosingReminderEnabled(context, enabled)
                            if (enabled && !hasPostNotificationsPermission) {
                                requestPostNotificationsPermission()
                            }
                        },
                        onSelectClosingReminderLeadMinutes = { minutes ->
                            viewModel.setClosingReminderLeadMinutes(context, minutes)
                        },
                        onUpdateGlobalBusinessHours = { hours ->
                            viewModel.setGlobalBusinessHours(context, hours)
                        },
                        onTogglePerStationBusinessHoursEnabled = { enabled ->
                            viewModel.setPerStationBusinessHoursEnabled(context, enabled)
                        },
                        onUpdateStationCustomBusinessHours = { stationNum, hours ->
                            viewModel.setStationCustomBusinessHours(context, stationNum, hours)
                        },
                        onToggleLiveUpdateEnabled = { enabled ->
                            viewModel.setLiveUpdateEnabled(context, enabled)
                            if (enabled && !hasPostNotificationsPermission) {
                                requestPostNotificationsPermission()
                            }
                        },
                        onSelectLiveUpdateMode = { mode ->
                            viewModel.setLiveUpdateMode(context, mode)
                        },
                        onUpdateLiveUpdateSchedule = { startMin, endMin ->
                            viewModel.setLiveUpdateSchedule(context, startMin, endMin)
                        },
                        onToggleLiveUpdateLockscreenPersistent = { enabled ->
                            viewModel.setLiveUpdateLockscreenPersistent(context, enabled)
                        },
                        onOpenPromotedNotificationSettings = {
                            PickupLiveUpdateManager.openPromotedNotificationSettings(context)
                        },
                        onBack = { activeSettingsSubPageName = null }
                    )
                }
                SettingsSubPage.PERMISSIONS -> {
                    PermissionsSettingsScreen(
                        settings = settings,
                        hasSmsPermission = hasSmsPermission,
                        hasNotificationAccess = hasNotificationAccess,
                        hasPostNotificationsPermission = hasPostNotificationsPermission,
                        isLockscreenDetailsAlwaysShown = isLockscreenDetailsAlwaysShown,
                        canScheduleExactAlarms = canScheduleExactAlarms,
                        isIgnoringBatteryOptimizations = isIgnoringBatteryOptimizations,
                        onRequestSmsPermission = {
                            if (hasSmsPermission) {
                                if (!RestrictedSettingsHelper.openAppDetailsSettings(context)) {
                                    viewModel.showToast("无法打开系统应用信息页面")
                                }
                            } else {
                                val restrictedState = RestrictedSettingsHelper.checkRestrictedSettingsState(context)
                                val permanentlyDenied = RestrictedSettingsHelper.isSmsPermissionPermanentlyDenied(
                                    context = context,
                                    hasRequestedBefore = hasRequestedSmsInSession
                                )
                                if ((restrictedState == RestrictedSettingsState.RESTRICTED && !hasCompletedRestrictedStepInSession) ||
                                    permanentlyDenied
                                ) {
                                    if (!RestrictedSettingsHelper.openAppDetailsSettings(context)) {
                                        viewModel.showToast("无法打开系统应用信息页面")
                                    }
                                } else {
                                    launchRuntimeSmsRequest()
                                }
                            }
                        },
                        onRequestNotificationAccess = {
                            if (!PickupNotificationListenerService.openNotificationAccessSettings(context)) {
                                viewModel.showToast("无法打开系统通知使用权页面")
                            }
                        },
                        onRequestPostNotificationsPermission = requestPostNotificationsPermission,
                        onOpenLockscreenDetailSettings = {
                            PickupLiveUpdateManager.openLockscreenNotificationDetailSettings(context)
                        },
                        onOpenExactAlarmSettings = {
                            PickupLiveUpdateManager.openExactAlarmSettings(context)
                        },
                        onRequestIgnoreBatteryOptimizations = {
                            PickupLiveUpdateManager.requestIgnoreBatteryOptimizations(context)
                        },
                        onOpenBackgroundAutoStartSettings = {
                            PickupLiveUpdateManager.openBackgroundAutoStartSettings(context)
                        },
                        onConfirmAutoStartDone = {
                            viewModel.setAutoStartConfirmed(true)
                        },
                        onToggleExcludeFromRecents = { exclude ->
                            viewModel.setExcludeFromRecents(context, exclude)
                        },
                        onFeedbackMessage = viewModel::showToast,
                        onBack = { activeSettingsSubPageName = null }
                    )
                }
                SettingsSubPage.DATA_BACKUP -> {
                    val allTimeSmsScanState by viewModel.allTimeSmsScanState.collectAsStateWithLifecycle()
                    DataBackupScreen(
                        pickedUpCount = items.count { it.isPickedUp },
                        hasSmsPermission = hasSmsPermission,
                        allTimeSmsScanState = allTimeSmsScanState,
                        initialOpenAllTimeScan = pendingHistorySmsScanOpen,
                        onExportBackup = {
                            exportBackupLauncher.launch(LocalBackupManager.defaultBackupFileName())
                        },
                        onImportBackup = {
                            importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                        },
                        onRequestSmsPermission = {
                            viewModel.showToast("请先授予读取短信权限")
                            requestSmsPermissions()
                        },
                        onStartAllTimeSmsScan = { includeDismissed ->
                            viewModel.startAllTimeSmsScan(context, includeDismissed)
                        },
                        onStopAllTimeSmsScanJob = viewModel::stopAllTimeSmsScanJob,
                        onCancelAllTimeSmsScan = viewModel::cancelAllTimeSmsScan,
                        onDismissAllTimeSmsScanResult = viewModel::dismissAllTimeSmsScanResult,
                        onClearPickedUpHistory = viewModel::clearAllPickedUpHistory,
                        onBack = { activeSettingsSubPageName = null }
                    )
                }
                SettingsSubPage.FAQ -> {
                    FaqSettingsScreen(
                        onAction = { action ->
                            when (action) {
                                FaqActionType.OPEN_PERMISSIONS -> {
                                    activeSettingsSubPageName = SettingsSubPage.PERMISSIONS.name
                                }
                                FaqActionType.OPEN_APP_INFO -> {
                                    if (!RestrictedSettingsHelper.openAppDetailsSettings(context)) {
                                        viewModel.showToast("无法打开应用权限页面")
                                    }
                                }
                                FaqActionType.OPEN_SCAN_HISTORY_SMS -> {
                                    pendingHistorySmsScanOpen = true
                                    activeSettingsSubPageName = SettingsSubPage.DATA_BACKUP.name
                                }
                                FaqActionType.OPEN_RULE_SIMULATOR -> {
                                    pendingRuleSimulatorOpen = true
                                    activeSettingsSubPageName = SettingsSubPage.STATION_MANAGEMENT.name
                                }
                                FaqActionType.OPEN_NOTIFICATION_APPS -> {
                                    activeSettingsSubPageName = SettingsSubPage.RECOGNITION_SOURCES.name
                                    activeDetailPageName = SettingsDetailPage.NOTIFICATION_APPS.name
                                }
                                FaqActionType.OPEN_NOTIFICATION_HISTORY -> {
                                    viewModel.ensureNotificationHistoryLoaded(context)
                                    activeSettingsSubPageName = SettingsSubPage.RECOGNITION_SOURCES.name
                                    activeDetailPageName = SettingsDetailPage.NOTIFICATION_HISTORY.name
                                }
                                FaqActionType.OPEN_BATTERY_OPTIMIZATION -> {
                                    PickupLiveUpdateManager.requestIgnoreBatteryOptimizations(context)
                                }
                                FaqActionType.OPEN_AUTO_START -> {
                                    PickupLiveUpdateManager.openBackgroundAutoStartSettings(context)
                                }
                                FaqActionType.OPEN_NOTIFICATIONS_SETTINGS -> {
                                    activeSettingsSubPageName = SettingsSubPage.NOTIFICATIONS.name
                                }
                                FaqActionType.OPEN_STATION_MANAGEMENT -> {
                                    activeSettingsSubPageName = SettingsSubPage.STATION_MANAGEMENT.name
                                }
                                FaqActionType.OPEN_EXCLUDED_TOKENS -> {
                                    pendingExcludedTokensOpen = true
                                    activeSettingsSubPageName = SettingsSubPage.RECOGNITION_SOURCES.name
                                }
                                FaqActionType.OPEN_RECOGNITION_SOURCES -> {
                                    activeSettingsSubPageName = SettingsSubPage.RECOGNITION_SOURCES.name
                                }
                                FaqActionType.OPEN_MANUAL_PASTE -> {
                                    activeSettingsSubPageName = null
                                    navigateToTab(AppTab.HOME)
                                    quickAddTargetStation = null
                                    addDialogInitialTab = 1
                                    addDialogInitialPasteText = ""
                                    showAddOrPasteDialog = true
                                }
                                FaqActionType.OPEN_SHORTCUTS_WIDGETS -> {
                                    activeSettingsSubPageName = SettingsSubPage.SHORTCUTS_WIDGETS.name
                                }
                                FaqActionType.OPEN_DATA_BACKUP -> {
                                    activeSettingsSubPageName = SettingsSubPage.DATA_BACKUP.name
                                }
                                FaqActionType.OPEN_EXPORT_RULES_QR -> {
                                    pendingRuleQrExportOpen = true
                                    activeSettingsSubPageName = SettingsSubPage.STATION_MANAGEMENT.name
                                }
                            }
                        },
                        onFeedbackMessage = viewModel::showToast,
                        onBack = { activeSettingsSubPageName = null }
                    )
                }
                SettingsSubPage.ABOUT_UPDATE -> {
                    AboutUpdateScreen(
                        appVersionName = appVersionName,
                        editionLabel = ScreenshotOcrHelper.editionLabel,
                        onFeedbackMessage = viewModel::showToast,
                        onBack = { activeSettingsSubPageName = null }
                    )
                }
                null -> Unit
            }
            }
        }

        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val parallax = iconPickerProgressState.value
                    if (parallax > 0.0002f) {
                        drawRect(Color.Black.copy(alpha = subPageScrimMaxAlpha * parallax))
                    }
                }
        )

        // 层级 2.5：应用图标分类挑选全屏三级页（与二级页共用唯一 120Hz 物理弹簧进度，零失步微震）
        if (shouldRenderIconPicker) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val iconProgress = iconPickerProgressState.value
                        if (dialogReducedMotion) {
                            alpha = iconProgress
                            translationX = 0f
                        } else {
                            alpha = 1f
                            translationX = size.width * (1f - iconProgress)
                        }
                        val depth = dialogOverlayHost.maxDepthProgress
                        if (depth > 0.004f) {
                            if (!dialogReducedMotion) {
                                val depthScale = 1f - 0.032f * depth
                                scaleX = depthScale
                                scaleY = depthScale
                            }
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val blurPx = (9f * density * depth).coerceAtLeast(0.5f)
                                renderEffect = AndroidRenderEffect.createBlurEffect(
                                    blurPx,
                                    blurPx,
                                    AndroidShader.TileMode.CLAMP
                                ).asComposeRenderEffect()
                            }
                        } else {
                            renderEffect = null
                        }
                    }
            ) {
            when (activeDetailPage ?: lastRenderedDetailPage) {
                SettingsDetailPage.APP_ICON_PICKER -> {
                    AppIconPickerScreen(
                        activeStyle = activeAppIconStyle,
                        dailyRandomEnabled = settings.dailyRandomAppIcon,
                        onToggleDailyRandom = viewModel::setDailyRandomAppIcon,
                        onApplyStyle = { targetStyle ->
                            val currentEffective = AppIconManager.getPendingIconSwitch()?.target
                                ?: AppIconManager.getCachedActiveIconStyle()
                            if (targetStyle != currentEffective) {
                                AppIconManager.schedulePendingIconSwitch(
                                    target = targetStyle,
                                    dailyRotateDateKey = AppIconManager.currentLocalDateKey()
                                )
                                activeAppIconStyle = targetStyle
                                viewModel.showToast("已切换为「${targetStyle.displayName}」图标，返回桌面后自动生效")
                            }
                        },
                        onBack = { activeDetailPageName = null }
                    )
                }
                SettingsDetailPage.NOTIFICATION_APPS -> {
                    NotificationAppsSettingsScreen(
                        settings = settings,
                        onSelectListenAllApps = { allApps ->
                            viewModel.setNotificationListenAllApps(context, allApps)
                        },
                        onTogglePackageEnabled = viewModel::setNotificationPackageEnabled,
                        onRemoveResidualPackage = viewModel::removeResidualNotificationPackage,
                        onBack = { activeDetailPageName = null }
                    )
                }
                SettingsDetailPage.NOTIFICATION_HISTORY -> {
                    NotificationHistoryScreen(
                        records = notificationHistory,
                        hasNotificationAccess = hasNotificationAccess,
                        onRequestNotificationAccess = requestNotificationAccess,
                        onRescanActiveNotifications = { viewModel.rescanActiveNotifications(context) },
                        onRescanAllHistory = { viewModel.rescanNotificationHistory(context) },
                        onRescanSingleRecord = { record ->
                            viewModel.rescanSingleNotificationRecord(context, record)
                        },
                        onClearHistory = { viewModel.clearNotificationHistory(context) },
                        onBack = { activeDetailPageName = null }
                    )
                }
                null -> Unit
            }
            }
        }

        // 系统分享截图直出识别时的顶部轻量状态胶囊（仅在未打开添加弹窗时显示）
        AnimatedVisibility(
            visible = isRecognizingScreenshot && !showAddOrPasteDialog,
            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(180)),
            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .liquidGlass(cornerRadius = AppleCorners.Pill)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.2.dp,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "正在本地离线识别截图…",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
            }
        }

        // 层级 3：同窗口 120Hz 弹窗覆盖层（借鉴 Miuix OverlayDialog，零独立窗口黑幕闪烁）
        DialogOverlayHost(hostState = dialogOverlayHost)
    }

    val activePendingParcelIds = remember(pendingItems) {
        pendingItems.asSequence().map { it.id }.toSet()
    }

    if (showAddPendingPurchaseDialog) {
        AddOrEditPendingPurchaseDialog(
            editingItem = editingPendingPurchase,
            remarkPresets = settings.remarkPresets,
            onDismiss = {
                showAddPendingPurchaseDialog = false
                editingPendingPurchase = null
            },
            onAddItem = { title, keepOpen ->
                viewModel.addPendingPurchase(title, silent = keepOpen)
            },
            onUpdateItem = { id, newTitle ->
                viewModel.updatePendingPurchaseTitle(id, newTitle)
            }
        )
    }

    activeDetailItem?.let { currentItem ->
        val latestItem = items.firstOrNull { it.id == currentItem.id } ?: currentItem
        RawMessageDetailDialog(
            item = latestItem,
            stationRules = settings.stationRules,
            isSubLocationEnabledForStation = settings::isSubLocationEnabledForStation,
            remarkPresets = settings.remarkPresets,
            pendingPurchases = settings.activePendingPurchases,
            activePendingParcelIds = activePendingParcelIds,
            onRemoveRemarkPreset = viewModel::removeRemarkPreset,
            onDismiss = { activeDetailItem = null },
            onSaveChanges = { newCode, codeChanged, newStation, stationChanged, newRemark, remarkChanged, newSubLoc, subLocChanged, linkedPendingId ->
                viewModel.saveItemDetailChanges(
                    itemId = latestItem.id,
                    code = newCode,
                    codeChanged = codeChanged,
                    stationNumber = newStation,
                    stationChanged = stationChanged,
                    productRemark = newRemark,
                    remarkChanged = remarkChanged,
                    subLocation = newSubLoc,
                    subLocationChanged = subLocChanged,
                    linkedPendingPurchaseId = linkedPendingId
                )
            },
            onCopyCode = { item ->
                if (copyPickupCodeToClipboard(context, item.code)) {
                    viewModel.showToast("已复制取件码 ${item.code}")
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
            remarkPresets = settings.remarkPresets,
            pendingPurchases = settings.activePendingPurchases,
            activePendingParcelIds = activePendingParcelIds,
            onRemoveRemarkPreset = viewModel::removeRemarkPreset,
            onDismiss = { activeEditProductItem = null },
            onConfirm = { newRemark, linkedPendingId ->
                viewModel.updateProductRemark(latestItem.id, newRemark, linkedPendingId)
            }
        )
    }

    // 2.5 待分类快递一键批量移动到指定快递房弹窗
    activeMoveUnclassifiedItems?.let { targetItems ->
        MoveUnclassifiedStationDialog(
            items = targetItems,
            stationRules = settings.stationRules,
            onDismiss = { activeMoveUnclassifiedItems = null },
            onSelectStation = { targetStationNumber ->
                viewModel.moveUnclassifiedItemsToStation(targetItems, targetStationNumber)
            }
        )
    }

    // 3. 长按取件码弹出「已取」「复制」「编辑」「删除」快捷弹窗
    activeLongPressItem?.let { currentItem ->
        val latestItem = items.firstOrNull { it.id == currentItem.id } ?: currentItem
        LongPressQuickActionDialog(
            item = latestItem,
            onDismiss = { activeLongPressItem = null },
            onConfirmPickedUp = triggerQuickMarkWithUndo,
            onCopyCode = { item ->
                if (copyPickupCodeToClipboard(context, item.code)) {
                    viewModel.showToast("已复制取件码 ${item.code}")
                }
            },
            onEdit = { activeDetailItem = it },
            onDelete = viewModel::deleteItem
        )
    }

    // 4. 添加取件码弹窗（支持手动输入、粘贴短信解析、离线截图识别）
    if (showAddOrPasteDialog) {
        AddOrPastePickupDialog(
            stationRules = settings.stationRules,
            initialStationNumber = quickAddTargetStation,
            initialTabIndex = addDialogInitialTab,
            initialPasteText = addDialogInitialPasteText,
            isSubLocationEnabledForStation = settings::isSubLocationEnabledForStation,
            remarkPresets = settings.remarkPresets,
            pendingPurchases = settings.activePendingPurchases,
            activePendingParcelIds = activePendingParcelIds,
            onRemoveRemarkPreset = viewModel::removeRemarkPreset,
            supportsScreenshotOcr = ScreenshotOcrHelper.isSupported,
            isRecognizingScreenshot = isRecognizingScreenshot,
            onDismiss = {
                if (!isRecognizingScreenshot) {
                    showAddOrPasteDialog = false
                    quickAddTargetStation = null
                    addDialogInitialTab = 0
                    addDialogInitialPasteText = ""
                }
            },
            onPasteParse = { rawText, preferredStation ->
                viewModel.pasteAndParseSms(rawText, preferredStation)
                if (currentTab != AppTab.HOME) navigateToTab(AppTab.HOME)
            },
            onEnterScreenshotTab = {
                ScreenshotOcrHelper.warmupAsync(context)
            },
            onPickScreenshot = { preferredStation ->
                ScreenshotOcrHelper.warmupAsync(context)
                pendingOcrTargetStation = preferredStation
                screenshotPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onManualAdd = { code, stationNumber, productName, subLocation, linkedPendingId ->
                viewModel.addManualPickupCode(code, stationNumber, productName, subLocation, linkedPendingId)
                if (currentTab != AppTab.HOME) navigateToTab(AppTab.HOME)
            }
        )
    }

    // 4.5 局部裁切截图无驿站名时的目标快递房确认弹窗（支持全部统一或逐条指定）
    val backupPreview = pendingBackupRestorePreview
    if (backupPreview != null) {
        io.github.mashirojkb.pickupcode.ui.components.BackupRestoreConfirmDialog(
            preview = backupPreview,
            isRestoring = isApplyingBackupRestore,
            onDismiss = {
                if (!isApplyingBackupRestore) {
                    pendingBackupRestorePreview = null
                }
            },
            onConfirm = { restoreOptions ->
                if (isApplyingBackupRestore) return@BackupRestoreConfirmDialog
                isApplyingBackupRestore = true
                val app = context.applicationContext as PickupApplication
                // 使用独立于界面的 Application 级作用域执行恢复，避免旋屏/切后台/销毁 Activity 打断写入与补偿回滚
                app.appScope.launch {
                    val res = LocalBackupManager.applyRestorePayload(app, backupPreview.payload, restoreOptions)
                    val refreshedIcon = AppIconManager.getPendingIconSwitch()?.target
                        ?: AppIconManager.getActiveIconStyle(app)
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
                        isApplyingBackupRestore = false
                        pendingBackupRestorePreview = null
                        res.onSuccess { summary ->
                            activeAppIconStyle = refreshedIcon
                            val baseMsg = if (summary.mode == io.github.mashirojkb.pickupcode.data.backup.BackupRestoreMode.MERGE) {
                                buildString {
                                    append("合并完成：新增 ${summary.mergedAddedCount} 条")
                                    if (summary.mergedUpdatedCount > 0) append("、更新 ${summary.mergedUpdatedCount} 条")
                                    if (summary.mergedSkippedCount > 0) append("、跳过重复 ${summary.mergedSkippedCount} 条")
                                }
                            } else {
                                "恢复完成：${summary.itemCount} 条包裹、${summary.ruleCount} 条规则"
                            }
                            if (summary.refreshWarnings.isEmpty()) {
                                viewModel.showToast(baseMsg)
                            } else {
                                viewModel.showToast(
                                    "$baseMsg，但${summary.refreshWarnings.joinToString("、")}，可稍后重试"
                                )
                            }
                        }.onFailure { err ->
                            viewModel.showToast("恢复失败：${err.message ?: "已保留原数据"}")
                        }
                    }
                }
            }
        )
    }

    // 4.55 启动中断恢复失败保护弹窗：暂停新写入，提供重试恢复、导出当前备份与放弃旧快照继续三个安全出口
    val pickupApp = context.applicationContext as PickupApplication
    val startupRecoveryReport by pickupApp.startupRecoveryState.collectAsStateWithLifecycle()
    var isHandlingStartupRecovery by remember { mutableStateOf(false) }
    if (startupRecoveryReport.status == io.github.mashirojkb.pickupcode.data.backup.StartupRecoveryStatus.FAILED_LOCKED) {
        io.github.mashirojkb.pickupcode.ui.components.StartupRecoveryBlockedDialog(
            isBusy = isHandlingStartupRecovery,
            onRetryRecovery = {
                if (isHandlingStartupRecovery) return@StartupRecoveryBlockedDialog
                isHandlingStartupRecovery = true
                pickupApp.appScope.launch {
                    val report = pickupApp.retryStartupRecovery()
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
                        isHandlingStartupRecovery = false
                        when (report.status) {
                            io.github.mashirojkb.pickupcode.data.backup.StartupRecoveryStatus.RECOVERED ->
                                viewModel.showToast("已完成中断恢复")
                            io.github.mashirojkb.pickupcode.data.backup.StartupRecoveryStatus.IDLE ->
                                viewModel.showToast("已恢复正常使用")
                            io.github.mashirojkb.pickupcode.data.backup.StartupRecoveryStatus.FAILED_LOCKED ->
                                viewModel.showToast("重试恢复失败：${report.errorReason ?: "请先导出当前备份"}")
                        }
                    }
                }
            },
            onExportCurrentBackup = {
                if (!isHandlingStartupRecovery) {
                    exportBackupLauncher.launch(LocalBackupManager.defaultBackupFileName())
                }
            },
            onAbandonSnapshot = {
                if (isHandlingStartupRecovery) return@StartupRecoveryBlockedDialog
                isHandlingStartupRecovery = true
                pickupApp.appScope.launch {
                    val res = pickupApp.abandonPendingRecovery()
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main.immediate) {
                        isHandlingStartupRecovery = false
                        res.onSuccess {
                            viewModel.showToast("已放弃旧快照并恢复正常使用")
                        }.onFailure { err ->
                            viewModel.showToast("操作失败：${err.message ?: "请检查存储权限"}")
                        }
                    }
                }
            }
        )
    }

    val screenshotAssign = pendingScreenshotAssign
    if (screenshotAssign != null) {
        ScreenshotStationAssignDialog(
            parsedItems = screenshotAssign.items,
            stationRules = settings.stationRules,
            onConfirm = { assigned ->
                viewModel.confirmScreenshotStationAssign(assigned) { addedCount ->
                    val tempPath = screenshotAssign.tempFilePath
                    if (tempPath != null) {
                        io.github.mashirojkb.pickupcode.util.TempCaptureFileGuard.deleteTempCaptureFileSafely(context, tempPath)
                    } else if (addedCount > 0) {
                        maybeDeleteScreenshotAfterOcr(screenshotAssign.sourceImageUri)
                    }
                }
            },
            onDismiss = {
                io.github.mashirojkb.pickupcode.util.TempCaptureFileGuard.deleteTempCaptureFileSafely(
                    context,
                    screenshotAssign.tempFilePath
                )
                viewModel.dismissScreenshotStationAssign()
            }
        )
    }

    // 5. 首次打开权限分步引导弹窗（受限设置解除 → 短信读取 → 通知读取 → 实况提醒；已全部授权后不再弹出）
    if (showSmsOnboardingDialog && (!hasSmsPermission || !hasNotificationAccess || (onboardingIncludePostNotifications && !hasPostNotificationsPermission))) {
        SmsOnboardingPermissionDialog(
            step = smsOnboardingStep,
            visibleSteps = onboardingVisibleSteps,
            romGuide = romGuide,
            returnedWithoutLift = returnedWithoutLift,
            hasTriedDirectSmsAfterReturn = hasTriedDirectSmsAfterReturn,
            justUnlockedRestricted = justUnlockedRestricted,
            justGrantedSms = justGrantedSms,
            isSmsPermanentlyDenied = isSmsPermanentlyDenied,
            returnedFromNotifWithoutGrant = returnedFromNotifWithoutGrant,
            onDismiss = completeOnboardingAndContinue,
            onSelectStep = { targetStep ->
                smsOnboardingStepName = targetStep.name
                if (targetStep != SmsOnboardingStep.RESTRICTED_SETTINGS) {
                    hasCompletedRestrictedStepInSession = true
                    justUnlockedRestricted = true
                    returnedWithoutLift = false
                }
            },
            onOpenAppInfo = {
                if (RestrictedSettingsHelper.openAppDetailsSettings(context)) {
                    awaitingAppInfoReturn = true
                } else {
                    viewModel.showToast("无法打开系统应用信息页面")
                }
            },
            onRequestSmsPermission = launchRuntimeSmsRequest,
            onOpenNotificationAccessSettings = openNotificationSettingsPage,
            onRequestPostNotificationsPermission = requestPostNotificationsPermission
        )
    }

    // 6. 新安装基础配置弹窗（只保留输入快递房数量，填入后可选默认规则或自定义规则）
    if (showStationCountSetupDialog) {
        StationCountSetupDialog(
            onDismiss = {
                viewModel.markStationCountPrompted()
                continueOnboardingAfterStationSetup(false)
            },
            onSelectDefaultRules = { count ->
                viewModel.configureInitialStationCount(count)
                continueOnboardingAfterStationSetup(false)
            },
            onSelectCustomRules = { count ->
                viewModel.configureInitialStationCount(count)
                continueOnboardingAfterStationSetup(true)
            }
        )
    }

    // 6.5 首次启动收尾引导：推荐添加桌面小组件（仅提示一次，支持跳过）
    if (showWidgetOnboardingGuideDialog) {
        WidgetOnboardingGuideDialog(
            onFeedbackMessage = viewModel::showToast,
            onOpenAllWidgets = {
                showWidgetOnboardingGuideDialog = false
                viewModel.markWidgetOnboardingPrompted()
                showOnboardingAllWidgetsDialog = true
            },
            onDismiss = {
                showWidgetOnboardingGuideDialog = false
                viewModel.markWidgetOnboardingPrompted()
            }
        )
    }

    if (showOnboardingAllWidgetsDialog) {
        AddDesktopWidgetDialog(
            onFeedbackMessage = viewModel::showToast,
            onDismiss = { showOnboardingAllWidgetsDialog = false }
        )
    }

    // 7. 分享取件码弹窗（支持图片分享与保存图片到相册，存在商品备注时才显示隐私排除勾选）
    if (showShareMethodDialog && dialogShareItems.isNotEmpty()) {
        var isSavingShareImage by remember { mutableStateOf(false) }
        SharePickupMethodDialog(
            selectedCount = dialogShareItems.size,
            hasAnyProductRemark = dialogShareItems.any { it.productName.isNotBlank() },
            isGeneratingImage = isGeneratingShareImage,
            isSavingImage = isSavingShareImage,
            shouldDismiss = shareDialogShouldDismiss,
            onDismiss = {
                if (!isGeneratingShareImage && !isSavingShareImage) {
                    showShareMethodDialog = false
                    shareDialogShouldDismiss = false
                }
            },
            onShareAsImage = { includeRemarks ->
                if (isGeneratingShareImage || isSavingShareImage) return@SharePickupMethodDialog
                isGeneratingShareImage = true
                coroutineScope.launch {
                    val launched = PickupShareHelper.launchImageShare(
                        context = context,
                        items = dialogShareItems,
                        stationRules = settings.stationRules,
                        includeRemarks = includeRemarks,
                        sortMode = settings.pickupSortMode,
                        seasonalThemeType = activeSeasonalTheme,
                        isSubLocationEnabledForStation = settings::isSubLocationEnabledForStation,
                        customSubLocationRules = settings.customSubLocationRules,
                        prioritizeSubLocationSort = settings.prioritizeSubLocationSort
                    )
                    isGeneratingShareImage = false
                    shareDialogShouldDismiss = true
                    if (launched) {
                        if (isShareSelectionMode) {
                            isShareSelectionMode = false
                            shareSelectedIds = emptySet()
                        } else {
                            viewModel.clearSelection()
                        }
                    } else {
                        viewModel.showToast("暂无可调用的图片分享应用")
                    }
                }
            },
            onSaveImageToGallery = { includeRemarks ->
                if (isGeneratingShareImage || isSavingShareImage) return@SharePickupMethodDialog
                isSavingShareImage = true
                coroutineScope.launch {
                    val saved = PickupShareHelper.saveImageToGallery(
                        context = context,
                        items = dialogShareItems,
                        stationRules = settings.stationRules,
                        includeRemarks = includeRemarks,
                        sortMode = settings.pickupSortMode,
                        seasonalThemeType = activeSeasonalTheme,
                        isSubLocationEnabledForStation = settings::isSubLocationEnabledForStation,
                        customSubLocationRules = settings.customSubLocationRules,
                        prioritizeSubLocationSort = settings.prioritizeSubLocationSort
                    )
                    isSavingShareImage = false
                    shareDialogShouldDismiss = true
                    if (saved) {
                        if (isShareSelectionMode) {
                            isShareSelectionMode = false
                            shareSelectedIds = emptySet()
                        } else {
                            viewModel.clearSelection()
                        }
                        viewModel.showToast("已保存取件码图片到相册")
                    } else {
                        viewModel.showToast("保存图片失败，请重试")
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
            onRestoreItem = { item ->
                undoToaster.markRestoredForEntrance(listOf(item.id))
                viewModel.restorePickedUpItem(item)
            },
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
