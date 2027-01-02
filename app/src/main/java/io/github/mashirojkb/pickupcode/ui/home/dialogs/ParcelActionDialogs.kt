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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import io.github.mashirojkb.pickupcode.data.local.PendingPurchaseItem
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
import io.github.mashirojkb.pickupcode.ui.theme.AppleOrangeTextLight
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
 * 1. 取件码详情与编辑弹窗（支持查看原始短信、编辑取件码、改派归属快递房、编辑商品备注与删除）
 */
@Composable
fun RawMessageDetailDialog(
    item: PickupItemEntity,
    stationRules: List<StationRule>,
    isSubLocationEnabledForStation: (Int) -> Boolean = { false },
    remarkPresets: List<String> = emptyList(),
    pendingPurchases: List<PendingPurchaseItem> = emptyList(),
    activePendingParcelIds: Set<Long> = emptySet(),
    onRemoveRemarkPreset: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onSaveChanges: (
        code: String,
        codeChanged: Boolean,
        stationNumber: Int,
        stationChanged: Boolean,
        productRemark: String,
        remarkChanged: Boolean,
        subLocation: String,
        subLocationChanged: Boolean,
        linkedPendingPurchaseId: String?
    ) -> Unit,
    onCopyCode: (PickupItemEntity) -> Unit,
    onDelete: (PickupItemEntity) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val groupedSurface = appleGroupedSurface(isDark)
    val primaryColor = MaterialTheme.colorScheme.primary
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight
    val dateFormat = remember { SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()) }
    val stationRowState = rememberLazyListState()
    var codeInput by remember(item.id) { mutableStateOf(item.code) }
    var selectedStationNumber by remember(item.id) { mutableIntStateOf(item.stationNumber) }
    var productRemarkInput by remember(item.id) { mutableStateOf(item.productName) }
    var selectedPendingPurchaseId by remember(item.id) { mutableStateOf<String?>(null) }
    val initialManualSubLocation = remember(item.id, item.subLocation, item.rawMessage) {
        io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor.resolveManualSubLocation(item)
    }
    var subLocationInput by remember(item.id, initialManualSubLocation) {
        mutableStateOf(initialManualSubLocation)
    }
    val displayRawMessage = remember(item.id, item.rawMessage) {
        io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor.stripManualSubLocationTag(item.rawMessage)
    }
    val hasOriginalSms = remember(item.id, item.source, item.senderOrPackage, item.rawMessage) {
        hasOriginalSmsMessage(item)
    }
    val showSubLocationField = isSubLocationEnabledForStation(selectedStationNumber)

    val cleanCode = codeInput.trim().uppercase()
    val codeChanged = cleanCode.isNotEmpty() && cleanCode != item.code
    val stationChanged = selectedStationNumber != item.stationNumber
    val trimmedRemark = productRemarkInput.trim()
    val remarkChanged = trimmedRemark != item.productName.trim()
    val trimmedSubLocation = subLocationInput.trim()
    val subLocationChanged = showSubLocationField && trimmedSubLocation != initialManualSubLocation
    val hasPendingChanges = codeChanged || stationChanged || remarkChanged || subLocationChanged || selectedPendingPurchaseId != null
    val canConfirm = cleanCode.isNotEmpty()

    LaunchedEffect(item.id) {
        val targetIndex = if (item.stationNumber == 0) {
            stationRules.size
        } else {
            stationRules.indexOfFirst { it.stationNumber == item.stationNumber }
        }
        if (targetIndex >= 0) {
            stationRowState.scrollToItem(targetIndex)
        }
    }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = cleanCode.ifEmpty { item.code },
                            style = PickupCodeMonospaceStyle.copy(fontSize = 20.sp),
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .background(
                                    color = primaryColor.copy(alpha = if (isDark) 0.18f else 0.11f),
                                    shape = AppleCorners.PillShape
                                )
                                .clip(AppleCorners.PillShape)
                                .appleBounceClick(pressedScale = 0.92f) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCopyCode(item.copy(code = cleanCode.ifEmpty { item.code }))
                                }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.ContentCopy,
                                contentDescription = "复制取件码",
                                tint = primaryColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "复制",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp
                                ),
                                color = primaryColor,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = dateFormat.format(Date(item.createdAt)),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                DialogCloseCircleButton(onClick = { dismiss() })
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
            ) {
                if (hasOriginalSms) {
                    val originalLabel = when {
                        item.rawMessage.contains("\n\n【通知】") -> "原始短信与通知全文"
                        item.source == PickupItemEntity.SOURCE_NOTIFICATION -> "原始通知全文"
                        item.senderOrPackage == "screenshot_ocr" -> "截图识别全文"
                        else -> "原始短信全文"
                    }
                    Text(
                        text = originalLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = false,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 150.dp)
                            .background(color = groupedSurface, shape = AppleCorners.InnerCardShape)
                            .clip(AppleCorners.InnerCardShape)
                            .verticalScroll(rememberScrollState())
                            .padding(14.dp)
                    ) {
                        Text(
                            text = displayRawMessage,
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 22.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Text(
                    text = "取件码",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = false,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it.take(20) },
                    placeholder = { Text("输入取件码", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    singleLine = true,
                    shape = AppleCorners.InnerCardShape,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "归属快递房",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = false,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    state = stationRowState,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(
                        items = stationRules,
                        key = { "detail_station_${it.stationNumber}" }
                    ) { rule ->
                        val num = rule.stationNumber
                        StationSelectorChip(
                            label = rule.displayName,
                            accentColor = stationAccentColor(num, isDark),
                            selected = selectedStationNumber == num,
                            groupedSurface = groupedSurface,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedStationNumber = num
                            }
                        )
                    }
                    item(key = "detail_station_0") {
                        StationSelectorChip(
                            label = "待分类快递房",
                            accentColor = stationAccentColor(0, isDark),
                            selected = selectedStationNumber == 0,
                            groupedSurface = groupedSurface,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedStationNumber = 0
                            }
                        )
                    }
                }

                if (showSubLocationField) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "二级位置 / 柜号",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = false,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = subLocationInput,
                        onValueChange = { subLocationInput = it.replace("\n", " ").replace("\r", "").take(24) },
                        placeholder = { Text("如 2号柜、A区（选填）", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        singleLine = true,
                        shape = AppleCorners.InnerCardShape,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "商品备注",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    softWrap = false,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = productRemarkInput,
                    onValueChange = {
                        val cleaned = it.replace("\n", " ").replace("\r", "").take(60)
                        productRemarkInput = cleaned
                        if (selectedPendingPurchaseId != null) {
                            val selectedItem = pendingPurchases.firstOrNull { p -> p.id == selectedPendingPurchaseId }
                            if (selectedItem == null || !selectedItem.title.equals(cleaned.trim(), ignoreCase = true)) {
                                selectedPendingPurchaseId = null
                            }
                        }
                    },
                    placeholder = { Text("输入商品备注（选填）", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    trailingIcon = {
                        AnimatedVisibility(
                            visible = productRemarkInput.isNotEmpty(),
                            enter = fadeIn(tween(durationMillis = 120)) + scaleIn(
                                initialScale = 0.85f,
                                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                            ),
                            exit = fadeOut(tween(durationMillis = 80)) + scaleOut(
                                targetScale = 0.85f,
                                animationSpec = tween(durationMillis = 90)
                            )
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(groupedSurface)
                                    .appleBounceClick(pressedScale = 0.88f) {
                                        productRemarkInput = ""
                                        selectedPendingPurchaseId = null
                                    }
                            ) {
                                Icon(
                                    imageVector = AppIcons.Close,
                                    contentDescription = "清空商品备注",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    },
                    maxLines = 3,
                    shape = AppleCorners.InnerCardShape,
                    modifier = Modifier.fillMaxWidth()
                )
                ProductRemarkPresetStrip(
                    presets = remarkPresets,
                    currentText = productRemarkInput,
                    onSelectPreset = { preset ->
                        productRemarkInput = preset
                        selectedPendingPurchaseId = null
                    },
                    onRemovePreset = onRemoveRemarkPreset,
                    pendingPurchases = pendingPurchases,
                    selectedPendingPurchaseId = selectedPendingPurchaseId,
                    activePendingParcelIds = activePendingParcelIds,
                    onSelectPendingPurchase = { purchase ->
                        productRemarkInput = purchase.title
                        selectedPendingPurchaseId = purchase.id
                    },
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            val detailSaveBg by animateColorAsState(
                targetValue = if (canConfirm) primaryColor else groupedSurface,
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                label = "detail_save_bg"
            )
            val detailSaveFg by animateColorAsState(
                targetValue = if (canConfirm) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                label = "detail_save_fg"
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                LiquidGlassCapsuleButton(
                    onClick = { dismiss { onDelete(item) } },
                    containerColor = deleteRed.copy(alpha = if (isDark) 0.18f else 0.10f),
                    borderColor = Color.Transparent,
                    horizontalPadding = 14.dp,
                    height = 42.dp
                ) {
                    Icon(
                        imageVector = AppIcons.DeleteOutline,
                        contentDescription = "删除记录",
                        tint = deleteRed,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "删除",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = deleteRed,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                LiquidGlassCapsuleButton(
                    onClick = {
                        if (hasPendingChanges) {
                            dismiss {
                                onSaveChanges(
                                    cleanCode,
                                    codeChanged,
                                    selectedStationNumber,
                                    stationChanged,
                                    trimmedRemark,
                                    remarkChanged,
                                    trimmedSubLocation,
                                    subLocationChanged,
                                    selectedPendingPurchaseId
                                )
                            }
                        } else {
                            dismiss()
                        }
                    },
                    enabled = canConfirm,
                    containerColor = detailSaveBg,
                    borderColor = Color.Transparent,
                    horizontalPadding = 14.dp,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    AnimatedContent(
                        targetState = hasPendingChanges,
                        transitionSpec = { materialFadeThrough(durationMillis = 160, initialScale = 0.94f) },
                        contentAlignment = Alignment.Center,
                        label = "detail_save_label"
                    ) { pending ->
                        Text(
                            text = if (pending) "保存" else "完成",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = detailSaveFg,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * 常用商品备注与「待到货清单」横向候选胶囊条：
 * - 若有待到货商品，优先在上方展示「待到货」候选行（橙点标识，已关联其他待取包裹附带「已选」轻标，一单多件可再选）；
 * - 下方保留原有常用商品备注胶囊，单击填入、长按移除，单行滚动并配边缘渐隐防撑高弹窗。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ProductRemarkPresetStrip(
    presets: List<String>,
    currentText: String,
    onSelectPreset: (String) -> Unit,
    onRemovePreset: (String) -> Unit,
    pendingPurchases: List<PendingPurchaseItem> = emptyList(),
    selectedPendingPurchaseId: String? = null,
    activePendingParcelIds: Set<Long> = emptySet(),
    onSelectPendingPurchase: (PendingPurchaseItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (presets.isEmpty() && pendingPurchases.isEmpty()) return
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val orangeAccent = if (isDark) AppleOrangeDark else AppleOrangeTextLight
    val orangeDot = if (isDark) AppleOrangeDark else AppleOrangeLight
    val groupedSurface = appleGroupedSurface(isDark)
    val trimmedCurrent = currentText.trim()

    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        if (pendingPurchases.isNotEmpty()) {
            val pendingRowState = rememberLazyListState()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "待到货",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = orangeAccent,
                    softWrap = false,
                    maxLines = 1
                )
                LazyRow(
                    state = pendingRowState,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScrollEdgeFade(
                            startFadeWidth = if (pendingRowState.canScrollBackward) 14.dp else 0.dp,
                            endFadeWidth = if (pendingRowState.canScrollForward) 14.dp else 0.dp
                        )
                ) {
                    items(
                        items = pendingPurchases,
                        key = { "pending_purchase_chip_${it.id}" }
                    ) { purchase ->
                        val isSelected = selectedPendingPurchaseId == purchase.id ||
                            (selectedPendingPurchaseId == null && trimmedCurrent.equals(purchase.title, ignoreCase = true))
                        val alreadyLinked = purchase.linkedParcelIds.any { it in activePendingParcelIds }
                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) {
                                orangeDot.copy(alpha = if (isDark) 0.28f else 0.16f)
                            } else {
                                groupedSurface
                            },
                            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                            label = "pending_purchase_chip_bg"
                        )
                        val chipFg by animateColorAsState(
                            targetValue = if (isSelected) orangeAccent else MaterialTheme.colorScheme.onSurface,
                            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                            label = "pending_purchase_chip_fg"
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .clip(AppleCorners.PillShape)
                                .background(chipBg, AppleCorners.PillShape)
                                .appleBounceClick(pressedScale = 0.94f, role = Role.Button) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectPendingPurchase(purchase)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .background(orangeDot, CircleShape)
                            )
                            Text(
                                text = purchase.title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = chipFg,
                                softWrap = false,
                                maxLines = 1
                            )
                            if (alreadyLinked) {
                                Text(
                                    text = "已选",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = orangeAccent.copy(alpha = 0.85f),
                                    softWrap = false,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        if (presets.isNotEmpty()) {
            val rowState = rememberLazyListState()
            LazyRow(
                state = rowState,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScrollEdgeFade(
                        startFadeWidth = if (rowState.canScrollBackward) 16.dp else 0.dp,
                        endFadeWidth = if (rowState.canScrollForward) 16.dp else 0.dp
                    )
            ) {
                items(
                    items = presets,
                    key = { "remark_preset_$it" }
                ) { preset ->
                    val selected = selectedPendingPurchaseId == null && trimmedCurrent.equals(preset, ignoreCase = true)
                    val chipBg by animateColorAsState(
                        targetValue = if (selected) {
                            primaryColor.copy(alpha = if (isDark) 0.28f else 0.14f)
                        } else {
                            groupedSurface
                        },
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        label = "remark_preset_bg"
                    )
                    val chipFg by animateColorAsState(
                        targetValue = if (selected) primaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        label = "remark_preset_fg"
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(AppleCorners.PillShape)
                            .background(chipBg, AppleCorners.PillShape)
                            .appleBounceClick(pressedScale = 0.94f, role = Role.Button) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectPreset(preset)
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = preset,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = chipFg,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * 2. 商品名称快速备注弹窗
 */
@Composable
fun EditProductRemarkDialog(
    item: PickupItemEntity,
    remarkPresets: List<String> = emptyList(),
    pendingPurchases: List<PendingPurchaseItem> = emptyList(),
    activePendingParcelIds: Set<Long> = emptySet(),
    onRemoveRemarkPreset: (String) -> Unit = {},
    onDismiss: () -> Unit,
    onConfirm: (productName: String, linkedPendingPurchaseId: String?) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val groupedSurface = appleGroupedSurface(isDark)
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight
    var text by remember(item.id) { mutableStateOf(item.productName) }
    var selectedPendingPurchaseId by remember(item.id) { mutableStateOf<String?>(null) }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "编辑商品备注",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "取件码 ${item.code}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                DialogCloseCircleButton(onClick = { dismiss() })
            }

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = text,
                onValueChange = {
                    val cleaned = it.replace("\n", " ").replace("\r", "").take(60)
                    text = cleaned
                    if (selectedPendingPurchaseId != null) {
                        val selectedItem = pendingPurchases.firstOrNull { p -> p.id == selectedPendingPurchaseId }
                        if (selectedItem == null || !selectedItem.title.equals(cleaned.trim(), ignoreCase = true)) {
                            selectedPendingPurchaseId = null
                        }
                    }
                },
                label = { Text("输入商品备注") },
                maxLines = 3,
                shape = AppleCorners.InnerCardShape,
                modifier = Modifier.fillMaxWidth()
            )
            ProductRemarkPresetStrip(
                presets = remarkPresets,
                currentText = text,
                onSelectPreset = { preset ->
                    text = preset
                    selectedPendingPurchaseId = null
                },
                onRemovePreset = onRemoveRemarkPreset,
                pendingPurchases = pendingPurchases,
                selectedPendingPurchaseId = selectedPendingPurchaseId,
                activePendingParcelIds = activePendingParcelIds,
                onSelectPendingPurchase = { purchase ->
                    text = purchase.title
                    selectedPendingPurchaseId = purchase.id
                },
                modifier = Modifier.padding(top = 10.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (text.isNotEmpty()) {
                    LiquidGlassCapsuleButton(
                        onClick = {
                            text = ""
                            selectedPendingPurchaseId = null
                        },
                        containerColor = deleteRed.copy(alpha = if (isDark) 0.18f else 0.10f),
                        borderColor = Color.Transparent,
                        horizontalPadding = 12.dp,
                        height = 42.dp
                    ) {
                        Text(
                            text = "清空",
                            style = MaterialTheme.typography.titleSmall,
                            color = deleteRed,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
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
                    onClick = { dismiss { onConfirm(text.trim(), selectedPendingPurchaseId) } },
                    containerColor = MaterialTheme.colorScheme.primary,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "保存",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * 批量将待分类快递房中的包裹移动至指定快递房弹窗
 */
@Composable
fun MoveUnclassifiedStationDialog(
    items: List<PickupItemEntity>,
    stationRules: List<StationRule>,
    onDismiss: () -> Unit,
    onSelectStation: (Int) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val groupedSurface = appleGroupedSurface(isDark)

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "移动到指定快递房",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (items.size == 1) {
                            "将取件码 ${items.first().code} 移至目标快递房"
                        } else {
                            "将当前 ${items.size} 件待分类快递统一移至目标快递房"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                DialogCloseCircleButton(onClick = { dismiss() })
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                stationRules.forEach { rule ->
                    val stationColor = stationAccentColor(rule.stationNumber, isDark)
                    val rowShape = AppleCorners.InnerCardShape
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(color = groupedSurface, shape = rowShape)
                            .clip(rowShape)
                            .appleBounceClick(pressedScale = 0.975f, highlightAlpha = 0.06f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dismiss { onSelectStation(rule.stationNumber) }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .background(color = stationColor, shape = CircleShape)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = rule.displayName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "移入 ›",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.primary,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}


/**
 * 4. 长按取件码快捷操作弹窗（弹出「已取」「复制」「编辑」「删除」四项快捷按钮）
 */
@Composable
fun LongPressQuickActionDialog(
    item: PickupItemEntity,
    onDismiss: () -> Unit,
    onConfirmPickedUp: (PickupItemEntity) -> Unit,
    onCopyCode: (PickupItemEntity) -> Unit,
    onEdit: (PickupItemEntity) -> Unit,
    onDelete: (PickupItemEntity) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val groupedSurface = appleGroupedSurface(isDark)
    val checkGreen = if (isDark) AppleGreenButtonDark else AppleGreenLight
    val checkFg = accessibleOnAccentColor(checkGreen)
    val copyBlue = if (isDark) AppleBlueDark else AppleBlueLight
    val deleteRed = if (isDark) AppleRedDark else AppleRedLight

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = item.code,
                style = PickupCodeMonospaceStyle.copy(fontSize = 22.sp),
                color = MaterialTheme.colorScheme.onSurface,
                softWrap = false,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (item.productName.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.productName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 遵循 Apple HIG Buttons › Style & Role：4 枚等宽等高胶囊按钮，仅主操作「已取」实心突出
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LiquidGlassCapsuleButton(
                    onClick = { dismiss { onConfirmPickedUp(item) } },
                    containerColor = checkGreen,
                    borderColor = Color.Transparent,
                    horizontalPadding = 4.dp,
                    height = 44.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = AppIcons.CheckCircle,
                        contentDescription = null,
                        tint = checkFg,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "已取",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = checkFg,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                LiquidGlassCapsuleButton(
                    onClick = { dismiss { onCopyCode(item) } },
                    containerColor = copyBlue.copy(alpha = if (isDark) 0.18f else 0.11f),
                    borderColor = Color.Transparent,
                    horizontalPadding = 4.dp,
                    height = 44.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = AppIcons.ContentCopy,
                        contentDescription = null,
                        tint = copyBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "复制",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = copyBlue,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                LiquidGlassCapsuleButton(
                    onClick = { dismiss { onEdit(item) } },
                    containerColor = groupedSurface,
                    borderColor = Color.Transparent,
                    horizontalPadding = 4.dp,
                    height = 44.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = AppIcons.Edit,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "编辑",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                }

                LiquidGlassCapsuleButton(
                    onClick = { dismiss { onDelete(item) } },
                    containerColor = deleteRed.copy(alpha = if (isDark) 0.18f else 0.10f),
                    borderColor = Color.Transparent,
                    horizontalPadding = 4.dp,
                    height = 44.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = AppIcons.DeleteOutline,
                        contentDescription = null,
                        tint = deleteRed,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "删除",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = deleteRed,
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

