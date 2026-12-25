package io.github.mashirojkb.pickupcode.ui.settings.dialogs

import io.github.mashirojkb.pickupcode.ui.home.DialogSquircleIconBadge
import io.github.mashirojkb.pickupcode.ui.settings.AppleSettingsIconBadge
import androidx.compose.ui.graphics.asImageBitmap

import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import android.app.TimePickerDialog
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
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.mutableIntStateOf
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalInspectionMode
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
import io.github.mashirojkb.pickupcode.data.local.LiveUpdateMode
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.ParseDiagnoseStatus
import io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.ui.components.AppBrandIcon
import io.github.mashirojkb.pickupcode.ui.components.CONTROL_POP_SPRING
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.materialFadeThrough
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleContinuousCornerShape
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
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleIconSquircle
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import io.github.mashirojkb.pickupcode.util.AppIconStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class SupportChannelSpec(
    val tabLabel: String,
    val drawableRes: Int,
    val contentDesc: String,
    val aspectRatio: Float,
    val accentColor: Color,
    val filePrefix: String,
    val appDisplayName: String
)

@Composable
fun SupportPosterDialog(
    onDismiss: () -> Unit,
    onFeedbackMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val isDark = isSystemInDarkTheme()
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val closeBtnBg = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF1C1C1E).copy(alpha = 0.06f)
    val configuration = LocalConfiguration.current
    val posterBoxHeight = remember(configuration.screenHeightDp) {
        (configuration.screenHeightDp * 0.46f).dp.coerceIn(270.dp, 400.dp)
    }
    val channels = remember {
        listOf(
            SupportChannelSpec(
                tabLabel = "微信",
                drawableRes = R.drawable.img_support_wechat,
                contentDesc = "微信支付赞赏码",
                aspectRatio = 793f / 1080f,
                accentColor = Color(0xFF07C160),
                filePrefix = "pickupcode_support_wechat",
                appDisplayName = "微信"
            ),
            SupportChannelSpec(
                tabLabel = "支付宝",
                drawableRes = R.drawable.img_support_alipay_pay,
                contentDesc = "支付宝收款码",
                aspectRatio = 720f / 1080f,
                accentColor = Color(0xFF1677FF),
                filePrefix = "pickupcode_support_alipay",
                appDisplayName = "支付宝"
            ),
            SupportChannelSpec(
                tabLabel = "支付宝红包",
                drawableRes = R.drawable.img_support_alipay,
                contentDesc = "支付宝扫码领红包",
                aspectRatio = 705f / 1024f,
                accentColor = Color(0xFFFF4D4F),
                filePrefix = "pickupcode_support_redpacket",
                appDisplayName = "支付宝"
            )
        )
    }
    var selectedTabIndex by remember { mutableIntStateOf(0) }
    var isSaving by remember { mutableStateOf(false) }
    var savedChannelIndex by remember { mutableIntStateOf(-1) }
    val activeChannel = channels[selectedTabIndex]
    val saveSucceeded = savedChannelIndex == selectedTabIndex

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
                    text = "支持开发者",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .background(closeBtnBg, CircleShape)
                        .clip(CircleShape)
                        .appleBounceClick(pressedScale = 0.90f) {
                            dismiss()
                        }
                ) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = "关闭",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 严格按顺序：先微信、后支付宝、最后支付宝红包（与项目原有分段切换动效完全一致）
            LiquidSegmentedControl(
                options = channels.map { it.tabLabel },
                selectedIndex = selectedTabIndex,
                onSelectIndex = { idx ->
                    selectedTabIndex = idx
                },
                accentColor = activeChannel.accentColor,
                height = 38.dp,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            AnimatedContent(
                targetState = selectedTabIndex,
                transitionSpec = {
                    val forward = targetState > initialState
                    (slideInHorizontally(
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        initialOffsetX = { fullWidth -> if (forward) fullWidth / 8 else -fullWidth / 8 }
                    ) + fadeIn(animationSpec = tween(durationMillis = 170, easing = FastOutSlowInEasing))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                            targetOffsetX = { fullWidth -> if (forward) -fullWidth / 8 else fullWidth / 8 }
                        ) + fadeOut(animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing)))
                },
                label = "support_qr_tab_transition",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(posterBoxHeight)
            ) { idx ->
                val spec = channels[idx]
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Image(
                        painter = painterResource(id = spec.drawableRes),
                        contentDescription = spec.contentDesc,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .aspectRatio(spec.aspectRatio)
                            .clipAppleContinuous(AppleCorners.InnerCard)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val saveBtnBg by animateColorAsState(
                targetValue = if (saveSucceeded) {
                    statusGreen.copy(alpha = if (isDark) 0.20f else 0.14f)
                } else {
                    activeChannel.accentColor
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
                    .height(44.dp)
                    .background(color = saveBtnBg, shape = AppleCorners.PillShape)
                    .clip(AppleCorners.PillShape)
                    .appleBounceClick(enabled = !isSaving, pressedScale = 0.97f) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        isSaving = true
                        val targetIdx = selectedTabIndex
                        val targetSpec = channels[targetIdx]
                        scope.launch {
                            val saved = saveSupportPosterToGallery(
                                context = context,
                                drawableRes = targetSpec.drawableRes,
                                filePrefix = targetSpec.filePrefix
                            )
                            isSaving = false
                            if (saved) savedChannelIndex = targetIdx
                            onFeedbackMessage(
                                if (saved) {
                                    "已保存到相册，可打开${targetSpec.appDisplayName}扫一扫"
                                } else {
                                    "保存失败，请截图后在${targetSpec.appDisplayName}扫码"
                                }
                            )
                        }
                    }
                    .padding(horizontal = 16.dp)
            ) {
                val posterSaveState = when {
                    isSaving -> 1
                    saveSucceeded -> 2
                    else -> 0
                }
                AnimatedContent(
                    targetState = posterSaveState,
                    transitionSpec = { materialFadeThrough(durationMillis = 180, initialScale = 0.95f) },
                    contentAlignment = Alignment.Center,
                    label = "support_poster_save_state"
                ) { state ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        when (state) {
                            1 -> CircularProgressIndicator(
                                color = saveBtnFg,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            2 -> Icon(
                                imageVector = AppIcons.Check,
                                contentDescription = null,
                                tint = saveBtnFg,
                                modifier = Modifier.size(18.dp)
                            )
                            else -> Icon(
                                imageVector = AppIcons.Download,
                                contentDescription = null,
                                tint = saveBtnFg,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (state) {
                                1 -> "正在保存..."
                                2 -> "已保存 · 可打开${activeChannel.appDisplayName}扫码"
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
    }
}

private suspend fun saveSupportPosterToGallery(
    context: Context,
    drawableRes: Int,
    filePrefix: String
): Boolean =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val fileName = "${filePrefix}_${System.currentTimeMillis()}.jpg"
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
                val bitmap = BitmapFactory.decodeResource(context.resources, drawableRes)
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


@Composable
fun ExcludeFromRecentsConfirmDialog(
    onDismiss: () -> Unit,
    onConfirmEnable: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val indigoAccent = if (isDark) Color(0xFF5E5CE6) else Color(0xFF5856D6)
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AppleSettingsIconBadge(
                    icon = AppIcons.Lock,
                    containerColor = indigoAccent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "开启前请先加锁后台",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(groupedSurface, AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
                    .padding(horizontal = 14.dp, vertical = 13.dp)
            ) {
                Text(
                    text = "1. 打开多任务界面，下拉或长按「取件码」卡片并加锁。",
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = MaterialTheme.colorScheme.onSurface
                )
                AppleInsetDivider()
                Text(
                    text = "2. 加锁后再开启此开关，防一键清理误杀后台。",
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 20.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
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
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        dismiss { onConfirmEnable() }
                    },
                    containerColor = blueAccent,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "已加锁，开启",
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

@Composable
fun LiveUpdateCompatDialog(
    romStatus: io.github.mashirojkb.pickupcode.service.LiveUpdateRomStatus,
    onOpenSystemSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val slateAccent = if (isDark) Color(0xFF8E8E93) else Color(0xFF636366)
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val maxBodyHeight = (LocalConfiguration.current.screenHeightDp.dp * 0.56f).coerceIn(240.dp, 460.dp)

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                AppleSettingsIconBadge(
                    icon = AppIcons.Info,
                    containerColor = if (romStatus.isNativeIslandSupported) statusGreen else slateAccent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "支持机型与系统",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "当前系统：${romStatus.romName}（${romStatus.badgeText}）",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (romStatus.isNativeIslandSupported) statusGreen else statusAmber,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxBodyHeight)
                    .background(groupedSurface, AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 13.dp)
            ) {
                Text(
                    text = romStatus.footerMessage,
                    style = MaterialTheme.typography.bodySmall.copy(
                        lineHeight = 19.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                AppleInsetDivider()
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "支持灵动岛",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = statusGreen
                    )
                    listOf(
                        "• 原生 / 类原生 Android 16+（Pixel、Nothing OS 等）",
                        "• 三星 One UI 8+",
                        "• OPPO ColorOS 16+ / 一加 OxygenOS 16+",
                        "• 小米澎湃 OS 3+"
                    ).forEach { line ->
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (romStatus.showSystemPromoSettingsButton) {
                    LiquidGlassCapsuleButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            dismiss { onOpenSystemSettings() }
                        },
                        containerColor = groupedSurface,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "通知设置",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
                LiquidGlassCapsuleButton(
                    onClick = { dismiss() },
                    containerColor = blueAccent,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "知道了",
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
 * 后台保活前置授权引导弹窗：
 * 开启「灵动岛 / 实况通知」或「读取通知中的取件码」前，需先完成「允许后台高耗电」与「允许自启动」授权。
 */
@Composable
fun KeepAliveGateDialog(
    featureTitle: String,
    isIgnoringBatteryOptimizations: Boolean,
    autoStartConfirmed: Boolean,
    needsOemAutoStart: Boolean,
    onRequestIgnoreBatteryOptimizations: () -> Unit,
    onOpenAutoStartSettings: () -> Unit,
    onConfirmAutoStartDone: () -> Unit,
    onAllReadyContinue: () -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val greenAccent = if (isDark) AppleGreenDark else AppleGreenLight
    val amberAccent = if (isDark) AppleOrangeDark else AppleOrangeLight
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val autoStartReady = autoStartConfirmed || !needsOemAutoStart
    val allReady = isIgnoringBatteryOptimizations && autoStartReady

    androidx.compose.runtime.LaunchedEffect(allReady) {
        if (allReady) {
            onAllReadyContinue()
        }
    }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DialogSquircleIconBadge(
                    icon = AppIcons.BatteryChargingFull,
                    containerColor = amberAccent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "开启「$featureTitle」前请先设置后台保活",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "完成以下两项设置后自动开启",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AppleCorners.InnerCardShape)
                        .background(groupedSurface)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "1. 允许后台高耗电",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "关闭省电限制，防止后台刷新被中断",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (isIgnoringBatteryOptimizations) {
                        Text(
                            text = "已开启",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = greenAccent
                        )
                    } else {
                        LiquidGlassCapsuleButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRequestIgnoreBatteryOptimizations()
                            },
                            containerColor = blueAccent,
                            borderColor = Color.Transparent,
                            horizontalPadding = 12.dp,
                            height = 32.dp
                        ) {
                            Text(
                                text = "去开启",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AppleCorners.InnerCardShape)
                        .background(groupedSurface)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "2. 允许自启动",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (needsOemAutoStart) "防止重启或清理后台后失效" else "当前系统无需单独配置",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (autoStartReady) {
                        Text(
                            text = "已就绪",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = greenAccent
                        )
                    } else {
                        LiquidGlassCapsuleButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenAutoStartSettings()
                                onConfirmAutoStartDone()
                            },
                            containerColor = blueAccent,
                            borderColor = Color.Transparent,
                            horizontalPadding = 12.dp,
                            height = 32.dp
                        ) {
                            Text(
                                text = "去开启",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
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
                if (needsOemAutoStart && !autoStartReady) {
                    LiquidGlassCapsuleButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onConfirmAutoStartDone()
                        },
                        containerColor = blueAccent.copy(alpha = if (isDark) 0.22f else 0.14f),
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "已开启自启动",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = blueAccent,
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
 * 桌面长按快捷方式自定义弹窗（最多勾选 4 项）
 */
@Composable
fun AppShortcutsConfigDialog(
    selectedIds: List<String>,
    onConfirm: (List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val options = remember { io.github.mashirojkb.pickupcode.util.AppShortcutsManager.availableOptions() }
    var currentSelection by remember(selectedIds) {
        mutableStateOf(
            io.github.mashirojkb.pickupcode.util.AppShortcutsManager.normalizeShortcutIds(selectedIds)
        )
    }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DialogSquircleIconBadge(
                    icon = AppIcons.AppShortcut,
                    containerColor = blueAccent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "桌面长按快捷方式",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "已选 ${currentSelection.size} / ${io.github.mashirojkb.pickupcode.util.AppShortcutsManager.MAX_SHORTCUTS} 项",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                options.forEach { option ->
                    val isChecked = option.id in currentSelection
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AppleCorners.InnerCardShape)
                            .background(
                                if (isChecked) blueAccent.copy(alpha = if (isDark) 0.20f else 0.12f)
                                else groupedSurface
                            )
                            .appleBounceClick(pressedScale = 0.98f) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentSelection = if (isChecked) {
                                    currentSelection - option.id
                                } else {
                                    if (currentSelection.size < io.github.mashirojkb.pickupcode.util.AppShortcutsManager.MAX_SHORTCUTS) {
                                        currentSelection + option.id
                                    } else {
                                        currentSelection.drop(1) + option.id
                                    }
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isChecked) blueAccent else MaterialTheme.colorScheme.onSurface
                        )
                        if (isChecked) {
                            Icon(
                                imageVector = AppIcons.Check,
                                contentDescription = "已选中",
                                tint = blueAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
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
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                LiquidGlassCapsuleButton(
                    onClick = { dismiss { onConfirm(currentSelection) } },
                    containerColor = blueAccent,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "保存",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * 纯本地规则二维码导出与保存弹窗
 */
@Composable
fun StationRuleQrDialog(
    ruleToken: String,
    onFeedbackMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)

    val qrBitmap = remember(ruleToken) {
        io.github.mashirojkb.pickupcode.util.StationRuleQrHelper.encodeRuleTokenToBitmap(ruleToken, 640)
    }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                DialogSquircleIconBadge(
                    icon = AppIcons.QrCode2,
                    containerColor = blueAccent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "识别规则二维码",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (qrBitmap != null) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(220.dp)
                        .clip(AppleCorners.InnerCardShape)
                        .background(Color.White)
                        .padding(10.dp)
                ) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "快递房识别规则二维码",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Text(
                    text = "当前规则内容过长，建议使用文本口令导出",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                LiquidGlassCapsuleButton(
                    onClick = { dismiss() },
                    containerColor = groupedSurface,
                    borderColor = Color.Transparent,
                    height = 42.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "关闭",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (qrBitmap != null) {
                    LiquidGlassCapsuleButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            scope.launch {
                                val saved = io.github.mashirojkb.pickupcode.util.StationRuleQrHelper.saveQrBitmapToGallery(
                                    context,
                                    qrBitmap
                                )
                                onFeedbackMessage(if (saved) "二维码已保存到相册" else "保存失败，请截图分享")
                            }
                        },
                        containerColor = blueAccent,
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "保存到相册",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
