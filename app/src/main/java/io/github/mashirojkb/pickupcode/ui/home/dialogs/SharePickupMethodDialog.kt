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
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleRedLight
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeMonospaceStyle
import io.github.mashirojkb.pickupcode.ui.theme.accessibleOnAccentColor
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleIconSquircle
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
 * 6. 分享取件码弹窗（支持「以图片分享」与「保存图片到相册」，存在商品备注时显示「不分享商品备注」隐私开关）
 */
@Composable
fun SharePickupMethodDialog(
    selectedCount: Int,
    hasAnyProductRemark: Boolean = true,
    isGeneratingImage: Boolean,
    isSavingImage: Boolean = false,
    shouldDismiss: Boolean = false,
    onDismiss: () -> Unit,
    onShareAsImage: (includeRemarks: Boolean) -> Unit,
    onSaveImageToGallery: (includeRemarks: Boolean) -> Unit = {}
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val imageAccent = MaterialTheme.colorScheme.primary
    val saveAccent = if (isDark) AppleGreenDark else AppleGreenLight
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val isBusy = isGeneratingImage || isSavingImage
    // 勾选表示「不分享商品备注」（默认勾选以保护隐私；取消勾选则附带商品备注）
    var excludeProductRemark by remember { mutableStateOf(true) }
    val idleControlAlpha by animateFloatAsState(
        targetValue = if (isBusy) 0.45f else 1f,
        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
        label = "share_idle_control_alpha"
    )

    SpringGlassDialog(
        onDismissRequest = onDismiss,
        dismissEnabled = !isBusy
    ) {
        LaunchedEffect(shouldDismiss) {
            if (shouldDismiss) {
                dismiss()
            }
        }
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    DialogSquircleIconBadge(
                        icon = AppIcons.Share,
                        containerColor = imageAccent
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "分享取件码",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.graphicsLayer { alpha = idleControlAlpha }) {
                    DialogCloseCircleButton(
                        enabled = !isBusy,
                        onClick = { dismiss() }
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(groupedSurface, AppleCorners.InnerCardShape)
                    .clip(AppleCorners.InnerCardShape)
            ) {
                ShareOptionCard(
                    icon = AppIcons.Image,
                    title = if (isGeneratingImage) "正在准备清单图片..." else "以图片分享",
                    accent = imageAccent,
                    isLoading = isGeneratingImage,
                    enabled = !isBusy,
                    onClick = { onShareAsImage(hasAnyProductRemark && !excludeProductRemark) }
                )

                AppleInsetDivider(
                    startIndent = AppleCorners.SettingsDividerIndent,
                    endIndent = AppleCorners.SettingsRowPadding
                )

                ShareOptionCard(
                    icon = AppIcons.Download,
                    title = if (isSavingImage) "正在保存清单图片..." else "保存图片到相册",
                    accent = saveAccent,
                    isLoading = isSavingImage,
                    enabled = !isBusy,
                    onClick = { onSaveImageToGallery(hasAnyProductRemark && !excludeProductRemark) }
                )

                if (hasAnyProductRemark) {
                    AppleInsetDivider(
                        startIndent = AppleCorners.SettingsDividerIndent,
                        endIndent = AppleCorners.SettingsRowPadding
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { alpha = idleControlAlpha }
                            .appleBounceClick(
                                enabled = !isBusy,
                                pressedScale = 0.985f,
                                highlightAlpha = 0f
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                excludeProductRemark = !excludeProductRemark
                            }
                            .padding(AppleCorners.SettingsRowPadding)
                    ) {
                        AppleAnimatedCheckCircle(
                            isSelected = excludeProductRemark,
                            activeColor = imageAccent,
                            unselectedBorderColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            contentDescriptionText = if (excludeProductRemark) "取消勾选不分享商品备注" else "勾选不分享商品备注",
                            size = 22.dp,
                            enabled = !isBusy,
                            onToggle = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                excludeProductRemark = !excludeProductRemark
                            }
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                            text = "不分享商品备注",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            LiquidGlassCapsuleButton(
                onClick = { dismiss() },
                enabled = !isBusy,
                containerColor = groupedSurface,
                borderColor = Color.Transparent,
                height = 42.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = idleControlAlpha }
            ) {
                Text(
                    text = "取消",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    softWrap = false,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ShareOptionCard(
    icon: ImageVector,
    title: String,
    accent: Color,
    isLoading: Boolean = false,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .appleBounceClick(enabled = enabled, pressedScale = 0.985f, highlightAlpha = 0f, onClick = onClick)
            .padding(AppleCorners.SettingsRowPadding)
    ) {
        DialogSquircleIconBadge(
            icon = icon,
            containerColor = accent,
            size = AppleCorners.SettingsIconSize,
            iconSize = 17.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        AnimatedContent(
            targetState = title,
            transitionSpec = { materialFadeThrough(durationMillis = 180) },
            label = "share_option_title",
            modifier = Modifier.weight(1f)
        ) { currentTitle ->
            Text(
                text = currentTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        AnimatedContent(
            targetState = isLoading,
            transitionSpec = { materialFadeThrough(durationMillis = 180) },
            label = "share_option_trailing"
        ) { loading ->
            if (loading) {
                CircularProgressIndicator(
                    color = accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Icon(
                    imageVector = AppIcons.ArrowForwardIos,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(13.dp)
                )
            }
        }
    }
}

