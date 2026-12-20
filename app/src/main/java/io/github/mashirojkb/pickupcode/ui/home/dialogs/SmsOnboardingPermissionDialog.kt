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
 * 5. 首次打开权限引导弹窗：
 * - Android 15+ 侧载受限时，先按当前系统 ROM 清晰指引解除「设置限制 / 受限设置」并一键直达应用信息；
 * - 返回检测到解除后，丝滑过渡至「授权短信读取权限」与「授权通知读取权限」步骤；
 * - 已有权限后自动收起并隐藏，无需在设置页手动开关。
 */
@Composable
fun SmsOnboardingPermissionDialog(
    step: SmsOnboardingStep,
    visibleSteps: List<SmsOnboardingStep>,
    romGuide: RomRestrictedGuide,
    returnedWithoutLift: Boolean,
    hasTriedDirectSmsAfterReturn: Boolean,
    justUnlockedRestricted: Boolean,
    justGrantedSms: Boolean,
    isSmsPermanentlyDenied: Boolean,
    returnedFromNotifWithoutGrant: Boolean,
    onDismiss: () -> Unit,
    onSelectStep: (SmsOnboardingStep) -> Unit = {},
    onOpenAppInfo: () -> Unit,
    onRequestSmsPermission: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onRequestPostNotificationsPermission: () -> Unit = {}
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val statusGreen = if (isDark) AppleGreenDark else AppleGreenLight
    val statusAmber = if (isDark) AppleOrangeDark else AppleOrangeLight
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (visibleSteps.size > 1) {
                OnboardingStepIndicatorRow(
                    step = step,
                    steps = visibleSteps,
                    primaryColor = primaryColor,
                    statusGreen = statusGreen,
                    onSelectStep = { target ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectStep(target)
                    }
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val enter = slideInHorizontally(
                        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                        initialOffsetX = { fullWidth -> if (forward) fullWidth / 5 else -fullWidth / 5 }
                    ) + fadeIn(animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing))
                    val exit = slideOutHorizontally(
                        animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                        targetOffsetX = { fullWidth -> if (forward) -fullWidth / 5 else fullWidth / 5 }
                    ) + fadeOut(animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing))
                    (enter togetherWith exit).using(
                        SizeTransform(clip = false) { _, _ ->
                            spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        }
                    )
                },
                label = "sms_onboarding_step_transition"
            ) { currentStep ->
                when (currentStep) {
                    SmsOnboardingStep.RESTRICTED_SETTINGS -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    DialogSquircleIconBadge(
                                        icon = AppIcons.AdminPanelSettings,
                                        containerColor = statusAmber
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "先解除设置限制",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Android 15+ 侧载安全保护",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))
                                DialogCloseCircleButton(onClick = { dismiss() })
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(groupedSurface, AppleCorners.InnerCardShape)
                                    .clip(AppleCorners.InnerCardShape)
                                    .padding(horizontal = 14.dp, vertical = 13.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(AppleCorners.PillShape)
                                        .background(primaryColor.copy(alpha = if (isDark) 0.20f else 0.12f))
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "当前系统 · ${romGuide.romName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = primaryColor,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }

                                Spacer(modifier = Modifier.height(9.dp))

                                Text(
                                    text = "通过浏览器或安装包安装的应用\n需先解除系统保护，再开启短信权限",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                AppleInsetDivider()

                                Spacer(modifier = Modifier.height(12.dp))

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OnboardingNumberStepRow(
                                        stepNumber = "1",
                                        text = "点击下方「前往应用信息」",
                                        accentColor = primaryColor
                                    )
                                    OnboardingNumberStepRow(
                                        stepNumber = "2",
                                        text = romGuide.stepTwoText,
                                        accentColor = statusAmber
                                    )
                                    OnboardingNumberStepRow(
                                        stepNumber = "3",
                                        text = "返回本应用，继续授权短信读取",
                                        accentColor = statusGreen
                                    )
                                }
                            }

                            AnimatedVisibility(
                                visible = returnedWithoutLift,
                                enter = expandVertically(
                                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(durationMillis = 180)),
                                exit = shrinkVertically(
                                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                                ) + fadeOut(animationSpec = tween(durationMillis = 120))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .background(
                                            color = statusAmber.copy(alpha = if (isDark) 0.16f else 0.12f),
                                            shape = AppleCorners.InnerCardShape
                                        )
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = if (hasTriedDirectSmsAfterReturn) {
                                            "已触发系统安全提示，请点「再次前往」\n在应用信息页解除限制后返回即可"
                                        } else {
                                            "暂未检测到解除，若未找到受限设置\n可先点「直接授权」激活后再前往设置"
                                        },
                                        style = MaterialTheme.typography.labelMedium.copy(lineHeight = 17.sp),
                                        color = statusAmber
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                LiquidGlassCapsuleButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (returnedWithoutLift) {
                                            onRequestSmsPermission()
                                        } else {
                                            onSelectStep(SmsOnboardingStep.SMS_PERMISSION)
                                        }
                                    },
                                    containerColor = groupedSurface,
                                    borderColor = Color.Transparent,
                                    horizontalPadding = 10.dp,
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (returnedWithoutLift) "直接授权" else "已解除去授权",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }

                                LiquidGlassCapsuleButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenAppInfo()
                                    },
                                    containerColor = primaryColor,
                                    borderColor = Color.Transparent,
                                    horizontalPadding = 10.dp,
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (returnedWithoutLift) "再次前往" else "前往应用信息",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    SmsOnboardingStep.SMS_PERMISSION -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    DialogSquircleIconBadge(
                                        icon = AppIcons.Sms,
                                        containerColor = primaryColor
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "授权短信读取权限",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (justUnlockedRestricted) {
                                                "已解除限制 · 开启后自动识别"
                                            } else {
                                                "自动扫描最近 7 天取件短信"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (justUnlockedRestricted) {
                                                statusGreen
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))
                                DialogCloseCircleButton(onClick = { dismiss() })
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(groupedSurface, AppleCorners.InnerCardShape)
                                    .clip(AppleCorners.InnerCardShape)
                            ) {
                                OnboardingFeatureRow(
                                    icon = AppIcons.MarkEmailRead,
                                    title = "自动提取快递取件码",
                                    subtitle = "扫描最近 7 天短信，过滤验证码",
                                    accentColor = primaryColor
                                )
                                AppleInsetDivider(startIndent = 58.dp, endIndent = 14.dp)
                                OnboardingFeatureRow(
                                    icon = AppIcons.VerifiedUser,
                                    title = "纯本地运行，绝不联网",
                                    subtitle = "无网络权限，短信绝不上传云端",
                                    accentColor = statusGreen
                                )
                            }

                            AnimatedVisibility(
                                visible = isSmsPermanentlyDenied,
                                enter = expandVertically(
                                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(durationMillis = 180)),
                                exit = shrinkVertically(
                                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                                ) + fadeOut(animationSpec = tween(durationMillis = 120))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .background(
                                            color = statusAmber.copy(alpha = if (isDark) 0.16f else 0.12f),
                                            shape = AppleCorners.InnerCardShape
                                        )
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = "系统已限制弹窗，请点「前往应用信息」\n在「权限 → 短信」中允许读取即可",
                                        style = MaterialTheme.typography.labelMedium.copy(lineHeight = 17.sp),
                                        color = statusAmber
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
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
                                        text = "暂不设置",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                                LiquidGlassCapsuleButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (isSmsPermanentlyDenied) {
                                            onOpenAppInfo()
                                        } else {
                                            onRequestSmsPermission()
                                        }
                                    },
                                    containerColor = primaryColor,
                                    borderColor = Color.Transparent,
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = if (isSmsPermanentlyDenied) "前往应用信息" else "授权短信读取",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    SmsOnboardingStep.NOTIFICATION_ACCESS -> {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    DialogSquircleIconBadge(
                                        icon = AppIcons.NotificationsActive,
                                        containerColor = primaryColor
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "授权通知读取权限",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = when {
                                                justGrantedSms -> "短信已开启 · 再开通知不漏单"
                                                justUnlockedRestricted -> "已解除限制 · 开启后自动识别"
                                                else -> "识别拼多多与主流快递应用通知"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (justGrantedSms || justUnlockedRestricted) {
                                                statusGreen
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))
                                DialogCloseCircleButton(onClick = { dismiss() })
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(groupedSurface, AppleCorners.InnerCardShape)
                                    .clip(AppleCorners.InnerCardShape)
                            ) {
                                OnboardingFeatureRow(
                                    icon = AppIcons.NotificationsActive,
                                    title = "识别拼多多与快递通知",
                                    subtitle = "仅监听主流电商与快递应用，与短信自动合并",
                                    accentColor = primaryColor
                                )
                                AppleInsetDivider(startIndent = 58.dp, endIndent = 14.dp)
                                OnboardingFeatureRow(
                                    icon = AppIcons.VerifiedUser,
                                    title = "纯本地运行，绝不联网",
                                    subtitle = "忽略聊天与无关通知，内容绝不上传云端",
                                    accentColor = statusGreen
                                )
                            }

                            AnimatedVisibility(
                                visible = returnedFromNotifWithoutGrant && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                                enter = expandVertically(
                                    animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing)
                                ) + fadeIn(animationSpec = tween(durationMillis = 180)),
                                exit = shrinkVertically(
                                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                                ) + fadeOut(animationSpec = tween(durationMillis = 120))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 10.dp)
                                        .background(
                                            color = statusAmber.copy(alpha = if (isDark) 0.16f else 0.12f),
                                            shape = AppleCorners.InnerCardShape
                                        )
                                        .padding(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = "若开关置灰，请先前往应用信息允许受限设置",
                                        style = MaterialTheme.typography.labelMedium.copy(lineHeight = 17.sp),
                                        color = statusAmber,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "应用信息",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = primaryColor,
                                        softWrap = false,
                                        maxLines = 1,
                                        modifier = Modifier
                                            .clip(AppleCorners.PillShape)
                                            .appleBounceClick(pressedScale = 0.94f) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onOpenAppInfo()
                                            }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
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
                                        text = "暂不开启",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                                LiquidGlassCapsuleButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onOpenNotificationAccessSettings()
                                    },
                                    containerColor = primaryColor,
                                    borderColor = Color.Transparent,
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "授权通知读取",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    SmsOnboardingStep.POST_NOTIFICATIONS -> {
                        val onboardingContext = androidx.compose.ui.platform.LocalContext.current
                        val isIsland = remember(onboardingContext) {
                            val canPromote = io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
                                .canPostPromotedNotifications(onboardingContext)
                            io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
                                .detectLiveUpdateRomStatus(canPostPromotedNotifications = canPromote)
                                .useIslandTerminology
                        }
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    DialogSquircleIconBadge(
                                        icon = AppIcons.NotificationsActive,
                                        containerColor = statusGreen
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (isIsland) "开启灵动岛提醒" else "开启实况通知",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (isIsland) "下班定时上岛提醒，及时取件" else "下班锁屏常驻提醒，及时取件",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))
                                DialogCloseCircleButton(onClick = { dismiss() })
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(groupedSurface, AppleCorners.InnerCardShape)
                                    .clip(AppleCorners.InnerCardShape)
                            ) {
                                OnboardingFeatureRow(
                                    icon = AppIcons.NotificationsActive,
                                    title = if (isIsland) "定时灵动岛与锁屏提醒" else "定时与锁屏常驻提醒",
                                    subtitle = "默认每日 17:30～22:00 自动提醒，取完即消失",
                                    accentColor = primaryColor
                                )
                                AppleInsetDivider(startIndent = 58.dp, endIndent = 14.dp)
                                OnboardingFeatureRow(
                                    icon = AppIcons.VerifiedUser,
                                    title = "本地静音刷新，不常驻耗电",
                                    subtitle = "无联网权限，可随时在设置中调整或关闭",
                                    accentColor = statusGreen
                                )
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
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
                                        text = "暂不开启",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                                LiquidGlassCapsuleButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onRequestPostNotificationsPermission()
                                    },
                                    containerColor = primaryColor,
                                    borderColor = Color.Transparent,
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = "开启通知提醒",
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
            }
        }
    }
}

@Composable
private fun OnboardingStepIndicatorRow(
    step: SmsOnboardingStep,
    steps: List<SmsOnboardingStep>,
    primaryColor: Color,
    statusGreen: Color,
    onSelectStep: (SmsOnboardingStep) -> Unit
) {
    val activeIdx = steps.indexOf(step).coerceAtLeast(0)
    val isUltraCompact = steps.size >= 4
    val isCompact = steps.size >= 3
    val mutedCircleBg = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
    val mutedText = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        steps.forEachIndexed { index, itemStep ->
            val isDone = index < activeIdx
            val isActive = index == activeIdx
            val circleColor by animateColorAsState(
                targetValue = when {
                    isDone -> statusGreen
                    isActive -> primaryColor
                    else -> mutedCircleBg
                },
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                label = "onboarding_step_circle_$index"
            )
            val labelColor by animateColorAsState(
                targetValue = when {
                    isDone -> statusGreen
                    isActive -> MaterialTheme.colorScheme.onSurface
                    else -> mutedText
                },
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                label = "onboarding_step_label_$index"
            )
            val labelText = when (itemStep) {
                SmsOnboardingStep.RESTRICTED_SETTINGS -> when {
                    isUltraCompact -> "限制"
                    isCompact -> "解除限制"
                    isDone -> "已解除限制"
                    else -> "解除设置限制"
                }
                SmsOnboardingStep.SMS_PERMISSION -> when {
                    isUltraCompact -> "短信"
                    isCompact -> "短信权限"
                    else -> "授权短信读取"
                }
                SmsOnboardingStep.NOTIFICATION_ACCESS -> when {
                    isUltraCompact -> "读通知"
                    isCompact -> "通知权限"
                    else -> "授权通知读取"
                }
                SmsOnboardingStep.POST_NOTIFICATIONS -> {
                    val stepCtx = androidx.compose.ui.platform.LocalContext.current
                    val isIsland = remember(stepCtx) {
                        val canPromote = io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
                            .canPostPromotedNotifications(stepCtx)
                        io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
                            .detectLiveUpdateRomStatus(canPostPromotedNotifications = canPromote)
                            .useIslandTerminology
                    }
                    when {
                        isUltraCompact -> if (isIsland) "灵动岛" else "实况"
                        isCompact -> if (isIsland) "灵动岛" else "实况通知"
                        else -> if (isIsland) "开启灵动岛" else "开启实况通知"
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(AppleCorners.PillShape)
                    .appleBounceClick(pressedScale = 0.94f) { onSelectStep(itemStep) }
                    .padding(horizontal = if (isCompact) 2.dp else 4.dp, vertical = 2.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(if (isCompact) 18.dp else 20.dp)
                        .clip(CircleShape)
                        .background(circleColor)
                ) {
                    AnimatedContent(
                        targetState = isDone,
                        transitionSpec = { materialFadeThrough(durationMillis = 180, initialScale = 0.80f) },
                        contentAlignment = Alignment.Center,
                        label = "onboarding_step_icon_$index"
                    ) { done ->
                        if (done) {
                            Icon(
                                imageVector = AppIcons.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(if (isCompact) 11.dp else 13.dp)
                            )
                        } else {
                            Text(
                                text = (index + 1).toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isActive) Color.White else mutedText,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(if (isCompact) 4.dp else 6.dp))
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = if (isCompact) 12.sp else 12.5.sp,
                        fontWeight = if (isActive) FontWeight.Bold else if (isDone) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = labelColor,
                    softWrap = false,
                    maxLines = 1
                )
            }

            if (index < steps.lastIndex) {
                val connectorColor by animateColorAsState(
                    targetValue = if (index < activeIdx) {
                        statusGreen.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f)
                    },
                    animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                    label = "onboarding_connector_$index"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = if (isCompact) 5.dp else 10.dp)
                        .height(1.5.dp)
                        .clip(AppleCorners.PillShape)
                        .background(connectorColor)
                )
            }
        }
    }
}

@Composable
private fun OnboardingNumberStepRow(
    stepNumber: String,
    text: String,
    accentColor: Color
) {
    Row(
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = 1.dp)
                .size(20.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.16f))
        ) {
            Text(
                text = stepNumber,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                softWrap = false,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun OnboardingFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        DialogSquircleIconBadge(
            icon = icon,
            containerColor = accentColor,
            size = 32.dp,
            iconSize = 18.dp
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
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

