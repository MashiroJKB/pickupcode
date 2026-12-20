package io.github.mashirojkb.pickupcode.ui.settings

import android.app.TimePickerDialog
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.HomeSectionType
import io.github.mashirojkb.pickupcode.data.local.LiveUpdateMode
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.REORDER_DISPLACE_SPRING
import io.github.mashirojkb.pickupcode.ui.components.REORDER_SETTLE_SPRING
import io.github.mashirojkb.pickupcode.ui.components.ReorderItemInterval
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.clampReorderDragOffset
import io.github.mashirojkb.pickupcode.ui.components.computeReorderNeighborTargetOffsets
import io.github.mashirojkb.pickupcode.ui.components.computeReorderSettleTarget
import io.github.mashirojkb.pickupcode.ui.components.materialFadeThrough
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.AddDesktopWidgetDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.AddNewStationDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.AppShortcutsConfigDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.EditStationRuleDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ExcludeFromRecentsConfirmDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ExcludedCodeTokensDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ImportStationRulesDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.LiveUpdateCompatDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.ResetStationRulesConfirmDialog
import io.github.mashirojkb.pickupcode.ui.settings.dialogs.RuleMatchTestDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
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
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import io.github.mashirojkb.pickupcode.util.AppIconStyle
import io.github.mashirojkb.pickupcode.util.AppLanguage
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun AppearanceSettingsScreen(
    settings: AppSettings,
    activeAppIconStyle: AppIconStyle,
    onOpenAppIconPicker: () -> Unit,
    onSelectAppLanguage: (AppLanguage) -> Unit = {},
    onSelectPickupSortMode: (PickupSortMode) -> Unit,
    onToggleStationCollapse: (Boolean) -> Unit,
    onToggleStationMarkAll: (Boolean) -> Unit,
    onToggleWidgetProductRemark: (Boolean) -> Unit,
    onToggleUseOriginalBrandIcons: (Boolean) -> Unit,
    onToggleAutoDeleteScreenshotAfterOcr: (Boolean) -> Unit,
    onToggleChristmasTheme: (Boolean) -> Unit = {},
    onToggleCainiaoAppBanner: (Boolean) -> Unit,
    onToggleCainiaoBanner: (Boolean) -> Unit,
    onToggleTaobaoBanner: (Boolean) -> Unit,
    onTogglePinduoduoBanner: (Boolean) -> Unit,
    onToggleJdBanner: (Boolean) -> Unit,
    onToggleJdOrderBanner: (Boolean) -> Unit,
    onToggleDouyinBanner: (Boolean) -> Unit,
    onToggleIdentityCode: (IdentityCodeType, Boolean) -> Unit = { _, _ -> },
    onReorderIdentityCodes: (List<IdentityCodeType>) -> Unit,
    onResetIdentityCodeOrder: () -> Unit = {},
    onReorderHomeSections: (List<HomeSectionType>) -> Unit,
    onUpdateAppShortcuts: (List<String>) -> Unit = {},
    onFeedbackMessage: (String) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val isDark = isSystemInDarkTheme()
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight
    val listState = rememberLazyListState()
    var showAppShortcutsDialog by remember { mutableStateOf(false) }
    var showAddWidgetDialog by remember { mutableStateOf(false) }

    val itemSpacingPx = 0f
    val overdragLimitPx = remember(density) { with(density) { 6.dp.toPx() } }

    var localHomeSections by remember { mutableStateOf(settings.homeSectionOrder) }
    var draggingHomeSection by remember { mutableStateOf<HomeSectionType?>(null) }
    var settlingHomeSection by remember { mutableStateOf<HomeSectionType?>(null) }
    var homeSectionSettleJob by remember { mutableStateOf<Job?>(null) }
    val homeSectionIntervals = remember { mutableMapOf<HomeSectionType, ReorderItemInterval>() }
    val homeSectionOffsets = remember { mutableMapOf<HomeSectionType, Animatable<Float, AnimationVector1D>>() }
    val isHomeSectionReorderActive = draggingHomeSection != null || settlingHomeSection != null
    val latestOnReorderHomeSections by rememberUpdatedState(onReorderHomeSections)
    val latestPersistedHomeSections by rememberUpdatedState(settings.homeSectionOrder)
    fun homeSectionOffsetAnimFor(type: HomeSectionType): Animatable<Float, AnimationVector1D> =
        homeSectionOffsets.getOrPut(type) { Animatable(0f) }

    LaunchedEffect(settings.homeSectionOrder, draggingHomeSection, settlingHomeSection) {
        if (draggingHomeSection == null && settlingHomeSection == null) {
            localHomeSections = settings.homeSectionOrder
            homeSectionOffsets.values.forEach { it.snapTo(0f) }
        }
    }

    var localIdentityOrder by remember { mutableStateOf(settings.identityCodeOrder) }
    var draggingIdentityType by remember { mutableStateOf<IdentityCodeType?>(null) }
    var settlingIdentityType by remember { mutableStateOf<IdentityCodeType?>(null) }
    var identitySettleJob by remember { mutableStateOf<Job?>(null) }
    val identityIntervals = remember { mutableMapOf<IdentityCodeType, ReorderItemInterval>() }
    val identityOffsets = remember { mutableMapOf<IdentityCodeType, Animatable<Float, AnimationVector1D>>() }
    val isIdentityReorderActive = draggingIdentityType != null || settlingIdentityType != null
    val latestOnReorderIdentityCodes by rememberUpdatedState(onReorderIdentityCodes)
    val latestPersistedIdentityOrder by rememberUpdatedState(settings.identityCodeOrder)
    fun identityOffsetAnimFor(type: IdentityCodeType): Animatable<Float, AnimationVector1D> =
        identityOffsets.getOrPut(type) { Animatable(0f) }

    LaunchedEffect(settings.identityCodeOrder, draggingIdentityType, settlingIdentityType) {
        if (draggingIdentityType == null && settlingIdentityType == null) {
            localIdentityOrder = settings.identityCodeOrder
            identityOffsets.values.forEach { it.snapTo(0f) }
        }
    }

    SettingsSubPageScaffold(
        title = SettingsSubPage.APPEARANCE.title,
        onBack = onBack,
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
        item(key = "app_language_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            val languageOptions = remember { AppLanguage.entries.map { it.displayName } }
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "应用语言")
                LiquidSegmentedControl(
                    options = languageOptions,
                    selectedIndex = AppLanguage.entries.indexOf(settings.appLanguage).coerceAtLeast(0),
                    onSelectIndex = { idx ->
                        AppLanguage.entries.getOrNull(idx)?.let(onSelectAppLanguage)
                    },
                    accentColor = blueAccent,
                    height = 42.dp
                )
            }
        }

        item(key = "pickup_sort_mode_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            val sortOptions = remember { PickupSortMode.entries.map { it.displayName } }
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "取件码排序方式")
                LiquidSegmentedControl(
                    options = sortOptions,
                    selectedIndex = PickupSortMode.entries.indexOf(settings.pickupSortMode).coerceAtLeast(0),
                    onSelectIndex = { idx ->
                        PickupSortMode.entries.getOrNull(idx)?.let(onSelectPickupSortMode)
                    },
                    accentColor = blueAccent,
                    height = 42.dp
                )
            }
        }

        // 2. 显示与操作（快递房收起功能 + 快递房一键已取 + 桌面组件显示商品备注 + 共用原图标）
        item(key = "station_collapse_toggle_card") {
            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(title = "显示与操作")
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.OuterCard)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleStationCollapse(!settings.enableStationCollapse)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = AppIcons.UnfoldLess,
                                containerColor = blueAccent
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "快递房收起功能",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "显示顶栏收起与分组折叠按钮",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        LiquidSwitch(
                            checked = settings.enableStationCollapse,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleStationCollapse(enabled)
                            }
                        )
                    }

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleStationMarkAll(!settings.enableStationMarkAll)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = AppIcons.DoneAll,
                                containerColor = statusGreen
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "快递房一键已取",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "在快递房标题栏显示一键已取",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        LiquidSwitch(
                            checked = settings.enableStationMarkAll,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleStationMarkAll(enabled)
                            }
                        )
                    }

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleWidgetProductRemark(!settings.showWidgetProductRemark)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = AppIcons.EditNote,
                                containerColor = statusAmber
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "桌面组件显示商品备注",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "关闭后仅显示快递房与取件码",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        LiquidSwitch(
                            checked = settings.showWidgetProductRemark,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleWidgetProductRemark(enabled)
                            }
                        )
                    }

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleUseOriginalBrandIcons(!settings.useOriginalBrandIcons)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = AppIcons.Apps,
                                containerColor = if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "共用原图标",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "隐藏身份码右下角条形码角标",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        LiquidSwitch(
                            checked = settings.useOriginalBrandIcons,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleUseOriginalBrandIcons(enabled)
                            }
                        )
                    }

                    if (ScreenshotOcrHelper.isSupported) {
                        AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleAutoDeleteScreenshotAfterOcr(!settings.autoDeleteScreenshotAfterOcr)
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                AppleSettingsIconBadge(
                                    icon = AppIcons.DeleteOutline,
                                    containerColor = deleteRed
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "识别后自动删除原图",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = "识别成功后提示删除原图",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            LiquidSwitch(
                                checked = settings.autoDeleteScreenshotAfterOcr,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleAutoDeleteScreenshotAfterOcr(enabled)
                                }
                            )
                        }
                    }

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleChristmasTheme(!settings.christmasThemeEnabled)
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = AppIcons.AutoAwesome,
                                containerColor = Color(0xFFD93E3E)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "冬日圣诞主题",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Text(
                                    text = "开启背景飘雪、圣诞帽与节日空状态装饰",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        LiquidSwitch(
                            checked = settings.christmasThemeEnabled,
                            onCheckedChange = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleChristmasTheme(enabled)
                            }
                        )
                    }

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    // 应用桌面图标入口：单行展示当前图标，点击推入 64 款分类二级页
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .appleBounceClick(pressedScale = 0.985f, highlightAlpha = 0.05f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenAppIconPicker()
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            AppleSettingsIconBadge(
                                icon = AppIcons.Palette,
                                containerColor = Color(0xFFCC8E55)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "应用图标",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                softWrap = false,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppIconArtworkThumb(
                                style = activeAppIconStyle,
                                size = 30.dp,
                                cornerRadius = 7.5.dp,
                                isDark = isDark
                            )
                            Text(
                                text = activeAppIconStyle.displayName,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                softWrap = false,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(
                                imageVector = AppIcons.ArrowForwardIos,
                                contentDescription = "选择应用图标",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    SettingsStandardActionRow(
                        icon = AppIcons.Widgets,
                        badgeColor = statusGreen,
                        title = "添加桌面组件",
                        subtitle = "7 款固定尺寸，一键固定到桌面",
                        trailingText = "7 款",
                        trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = { showAddWidgetDialog = true }
                    )

                    AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)

                    SettingsStandardActionRow(
                        icon = AppIcons.AppShortcut,
                        badgeColor = blueAccent,
                        title = "桌面长按快捷方式",
                        subtitle = "自定义长按应用图标的快捷跳转",
                        trailingText = "${io.github.mashirojkb.pickupcode.util.AppShortcutsManager.normalizeShortcutIds(settings.appShortcutIds).size} 项",
                        trailingColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = { showAppShortcutsDialog = true }
                    )
                }
            }
        }

        // 2.5 灵动岛 / 实况通知（支持上岛的系统显示「灵动岛」，不支持的系统显示「实况通知」；统一 56dp 文本脊线）

        item(key = "identity_code_switches_card") {
            Column(
                modifier = Modifier
                    .animateItem()
                    .fillMaxWidth()
            ) {
                SettingsSectionHeader(
                    title = "身份码/取件码",
                    trailing = if (localIdentityOrder != IdentityCodeType.entries) {
                        {
                            val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
                            Text(
                                text = "恢复默认",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = blueAccent,
                                softWrap = false,
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(AppleCorners.PillShape)
                                    .appleBounceClick(pressedScale = 0.94f) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onResetIdentityCodeOrder()
                                    }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        null
                    }
                )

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
                                        identitySettleJob?.cancel()
                                        identitySettleJob = coroutineScope.launch {
                                            rowOffsetAnim.animateTo(
                                                targetValue = settleOffset,
                                                animationSpec = REORDER_SETTLE_SPRING,
                                                initialVelocity = releaseVelocityY
                                            )
                                            if (settlingIdentityType != type) return@launch
                                            if (targetIndex != startIndex &&
                                                localIdentityOrder == startList &&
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
                                useOriginalBrandIcons = settings.useOriginalBrandIcons,
                                isDragging = isDragging,
                                isElevated = isElevated,
                                dragBorderColor = dragBorderColor,
                                showDivider = index < localIdentityOrder.lastIndex && !isDragging,
                                longPressDragModifier = longPressDragModifier,
                                onCheckedChange = { enabled ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleIdentityCode(type, enabled)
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

                SettingsSectionFooter(text = "长按并拖动条目可调整首页与桌面组件展示顺序")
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
                                HomeSectionType.IDENTITY_CODES -> AppIcons.QrCode2
                                HomeSectionType.PICKUP_LIST -> AppIcons.Inventory2
                                HomeSectionType.HISTORY_PACKAGES -> AppIcons.History
                            }
                            val dragScale by animateFloatAsState(
                                targetValue = if (isDragging) 1.022f else 1f,
                                animationSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = 460f
                                ),
                                label = "home_section_drag_scale"
                            )
                            val dragBgColor by animateColorAsState(
                                targetValue = if (isDragging) draggedRowBg else Color.Transparent,
                                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                                label = "home_section_drag_bg"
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
                            val sectionDividerAlpha by animateFloatAsState(
                                targetValue = if (index < localHomeSections.lastIndex && !isDragging) 1f else 0f,
                                animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
                                label = "home_section_divider_alpha"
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
                                        if (isElevated) {
                                            Modifier
                                                .background(dragBgColor, AppleCorners.InnerCardShape)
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
                                                homeSectionSettleJob?.cancel()
                                                homeSectionSettleJob = coroutineScope.launch {
                                                    rowOffsetAnim.animateTo(
                                                        targetValue = settleOffset,
                                                        animationSpec = REORDER_SETTLE_SPRING,
                                                        initialVelocity = releaseVelocityY
                                                    )
                                                    if (settlingHomeSection != sectionType) return@launch
                                                    if (targetIndex != startIndex &&
                                                        localHomeSections == startList &&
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
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = sectionType.subtitle,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (index < localHomeSections.lastIndex) {
                                    Box(modifier = Modifier.graphicsLayer { alpha = sectionDividerAlpha }) {
                                        AppleInsetDivider(startIndent = 56.dp, endIndent = 16.dp)
                                    }
                                }
                            }
                        }
                    }
                }

                SettingsSectionFooter(text = "长按并拖动条目可调整首页各区域展示顺序")
            }
        }

        // 5. 识别规则（iOS Inset Grouped 分组头操作 + 顶部工具条 + 发丝分隔规则列表）

        }
    }

    if (showAppShortcutsDialog) {
        AppShortcutsConfigDialog(
            selectedIds = settings.appShortcutIds,
            onConfirm = { ids ->
                showAppShortcutsDialog = false
                onUpdateAppShortcuts(ids)
            },
            onDismiss = { showAppShortcutsDialog = false }
        )
    }

    if (showAddWidgetDialog) {
        AddDesktopWidgetDialog(
            onFeedbackMessage = onFeedbackMessage,
            onDismiss = { showAddWidgetDialog = false }
        )
    }
}
