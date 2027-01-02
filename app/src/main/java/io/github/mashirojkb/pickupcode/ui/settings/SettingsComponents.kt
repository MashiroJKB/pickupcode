package io.github.mashirojkb.pickupcode.ui.settings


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
import io.github.mashirojkb.pickupcode.ui.components.settingsRowClick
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
import io.github.mashirojkb.pickupcode.ui.theme.LocalElderMode
import io.github.mashirojkb.pickupcode.ui.theme.PickupCodeMonospaceStyle
import io.github.mashirojkb.pickupcode.ui.theme.SettingsBadgePalette
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleContinuous
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleIconSquircle
import io.github.mashirojkb.pickupcode.ui.theme.drawReorderHairlineDivider
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.ui.theme.scrollEdgeFade
import io.github.mashirojkb.pickupcode.ui.theme.stationAccentColor
import io.github.mashirojkb.pickupcode.util.AppIconStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class SettingsSubPage(
    val title: String
) {
    PERMISSIONS("权限与保活"),
    RECOGNITION_SOURCES("识别与来源"),
    STATION_MANAGEMENT("快递房管理"),
    NOTIFICATIONS("提醒与通知"),
    APPEARANCE("外观与首页"),
    SHORTCUTS_WIDGETS("桌面与快捷"),
    DATA_BACKUP("数据与备份"),
    FAQ("常见问题"),
    ABOUT_UPDATE("关于与更新")
}

internal const val GITHUB_REPO_URL = "https://github.com/MashiroJKB/pickupcode"
internal const val GITHUB_RELEASES_URL = "https://github.com/MashiroJKB/pickupcode/releases"
internal const val GITHUB_ISSUES_URL = "https://github.com/MashiroJKB/pickupcode/issues"
internal const val LANZOU_UPDATE_URL = "https://mashirojk.lanzoub.com/b00ctlhpta"
internal const val LANZOU_PASSWORD = "43tf"
internal const val COOLAPK_HOME_URL = "https://www.coolapk.com/u/10380546"
internal const val COOLAPK_USERNAME = "Yotsubato"
internal const val QQ_GROUP_URL = "https://qm.qq.com/q/5JsbrEMlpu"
internal const val OBTAINIUM_ADD_URL =
    "https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22io.github.mashirojkb.pickupcode%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FMashiroJKB%2Fpickupcode%22%2C%22author%22%3A%22MashiroJKB%22%2C%22name%22%3A%22%E5%8F%96%E4%BB%B6%E7%A0%81%20%28PickupCode%29%22%7D"

@Composable
internal fun SettingsSubPageTopBar(
    title: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val circleBg = if (isDark) Color(0xFF1C1C1E) else Color.White
    val circleBorder = if (isDark) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.06f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .background(color = circleBg, shape = CircleShape)
                    .border(width = 0.75.dp, color = circleBorder, shape = CircleShape)
                    .clip(CircleShape)
                    .appleBounceClick(pressedScale = 0.92f) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onBack()
                    }
            ) {
                Icon(
                    imageVector = AppIcons.KeyboardArrowLeft,
                    contentDescription = "返回设置",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() }
            )
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * 设置二级页统一全屏脚手架：
 * - 列表内容全屏贯通滚动，顶部（顶栏下方）与底部（系统导航栏上方）统一采用与主界面同源的柔和渐隐边缘过渡；
 * - 顶栏悬浮于顶部渐隐托底之上，彻底消除列表与顶栏交界的直角硬切线。
 */
@Composable
internal fun SettingsSubPageScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable (contentPadding: PaddingValues) -> Unit
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bgColor = MaterialTheme.colorScheme.background
    val topBarHeight = 50.dp
    val contentTopPadding = statusBarTop + 8.dp + topBarHeight + 10.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .scrollEdgeFade(
                    topFadeHeight = statusBarTop + topBarHeight + 22.dp,
                    bottomFadeHeight = navBarBottom + 24.dp,
                    topClearRatio = 0.64f
                )
        ) {
            content(
                PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = contentTopPadding,
                    bottom = 32.dp + navBarBottom
                )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                        0f to bgColor.copy(alpha = 0.94f),
                        0.72f to bgColor.copy(alpha = 0.80f),
                        1f to Color.Transparent
                    )
                )
                .padding(top = statusBarTop + 8.dp, bottom = 10.dp)
        ) {
            SettingsSubPageTopBar(
                title = title,
                onBack = onBack,
                trailing = trailing
            )
        }
    }
}

@Composable
internal fun SettingsSectionHeader(
    title: String,
    trailing: (@Composable () -> Unit)? = null
) {
    val elder = LocalElderMode.current
    // 遵循 Apple HIG Typography › Large (default)：分区标题采用 Headline 17sp Bold 主文本色，
    // 严守 31sp 大标题 > 17sp 分区标题 > 15sp 行标题 > 13sp 脚注 的严格递增层级，杜绝中文分组标题倒挂
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp, end = 4.dp, bottom = 10.dp)
    ) {
        Text(
            text = title,
            style = if (elder.enabled) {
                MaterialTheme.typography.titleMedium.copy(
                    fontSize = elder.scaleTitle(17f),
                    fontWeight = FontWeight.Bold
                )
            } else {
                MaterialTheme.typography.titleMedium
            },
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() }
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
internal fun SettingsSectionFooter(
    text: String
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 10.dp)
    )
}

@Composable
internal fun AppleSettingsIconBadge(
    icon: ImageVector,
    containerColor: Color
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(AppleCorners.SettingsIconSize)
            .clipAppleContinuous(AppleCorners.SettingsIconCorner)
            .background(containerColor)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
internal fun AppleSettingsIconBadge(
    iconRes: Int,
    containerColor: Color
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(AppleCorners.SettingsIconSize)
            .clipAppleContinuous(AppleCorners.SettingsIconCorner)
            .background(containerColor)
    ) {
        Icon(
            painter = androidx.compose.ui.res.painterResource(id = iconRes),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
internal fun SettingsActionRow(
    icon: ImageVector? = null,
    iconRes: Int? = null,
    iconColor: Color,
    title: String,
    subtitle: String? = null,
    trailingText: String? = null,
    trailingColor: Color? = null,
    trailingFontWeight: FontWeight? = null,
    isExternalLink: Boolean = false,
    showDivider: Boolean = false,
    onClick: () -> Unit
) {
    val elder = LocalElderMode.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (elder.enabled) elder.minRowHeight else 0.dp)
                .settingsRowClick(onClick = onClick)
                .padding(
                    horizontal = AppleCorners.SettingsRowPadding,
                    vertical = if (elder.enabled) 16.dp else AppleCorners.SettingsRowPadding
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (iconRes != null) {
                    AppleSettingsIconBadge(
                        iconRes = iconRes,
                        containerColor = iconColor
                    )
                } else if (icon != null) {
                    AppleSettingsIconBadge(
                        icon = icon,
                        containerColor = iconColor
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = if (elder.enabled) {
                            MaterialTheme.typography.titleSmall.copy(
                                fontSize = elder.scaleTitle(15f),
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            MaterialTheme.typography.titleSmall
                        },
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!trailingText.isNullOrBlank()) {
                    Text(
                        text = trailingText,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontWeight = trailingFontWeight ?: MaterialTheme.typography.bodyMedium.fontWeight
                        ),
                        color = trailingColor ?: MaterialTheme.colorScheme.onSurfaceVariant,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Icon(
                    imageVector = if (isExternalLink) {
                        AppIcons.OpenInNew
                    } else {
                        AppIcons.ArrowForwardIos
                    },
                    contentDescription = if (isExternalLink) "在默认浏览器打开 $title" else "打开 $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f),
                    modifier = Modifier.size(if (isExternalLink) 15.dp else 13.dp)
                )
            }
        }
        if (showDivider) {
            AppleInsetDivider(
                startIndent = AppleCorners.SettingsDividerIndent,
                endIndent = AppleCorners.SettingsRowPadding
            )
        }
    }
}

/**
 * 全库设置页统一开关行组件：
 * - 与 SettingsActionRow 保持 100% 相同的徽标尺寸、四边等距内边距（14dp）、按压下陷反馈与 LocalElderMode 缩放；
 * - 严禁各二级页局部手写开关行造成字阶或长辈模式不同步。
 */
@Composable
internal fun SettingsSwitchRow(
    icon: ImageVector? = null,
    iconColor: Color = Color.Unspecified,
    title: String,
    checked: Boolean,
    showDivider: Boolean = false,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val elder = LocalElderMode.current
    val dividerIndent = if (icon != null) AppleCorners.SettingsDividerIndent else AppleCorners.SettingsRowPadding
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (elder.enabled) elder.minRowHeight else 0.dp)
                .settingsRowClick {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(!checked)
                }
                .padding(
                    horizontal = AppleCorners.SettingsRowPadding,
                    vertical = if (elder.enabled) 16.dp else AppleCorners.SettingsRowPadding
                )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (icon != null) {
                    AppleSettingsIconBadge(
                        icon = icon,
                        containerColor = iconColor
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                }
                Text(
                    text = title,
                    style = if (elder.enabled) {
                        MaterialTheme.typography.titleSmall.copy(
                            fontSize = elder.scaleTitle(15f),
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        MaterialTheme.typography.titleSmall
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            LiquidSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
        if (showDivider) {
            AppleInsetDivider(startIndent = dividerIndent, endIndent = AppleCorners.SettingsRowPadding)
        }
    }
}

internal fun openUrlInDefaultBrowser(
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
internal fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accentColor: Color,
    buttonColor: Color,
    buttonText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            AppleSettingsIconBadge(
                icon = icon,
                containerColor = accentColor
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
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

        Spacer(modifier = Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .background(buttonColor, AppleCorners.PillShape)
                .clip(AppleCorners.PillShape)
                .appleBounceClick(pressedScale = 0.93f, onClick = onClick)
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(
                text = buttonText,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                softWrap = false,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun IdentitySwitchRow(
    type: IdentityCodeType,
    checked: Boolean,
    useOriginalBrandIcons: Boolean,
    showDivider: Boolean,
    longPressDragModifier: Modifier,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val elder = LocalElderMode.current
    val dividerAlphaState = animateFloatAsState(
        targetValue = if (showDivider) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (showDivider) 180 else 90,
            easing = FastOutSlowInEasing
        ),
        label = "identity_divider_alpha"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (elder.enabled) elder.minRowHeight else 0.dp)
            .drawReorderHairlineDivider(
                alphaProvider = { dividerAlphaState.value },
                startIndent = AppleCorners.SettingsDividerIndent,
                endIndent = AppleCorners.SettingsRowPadding
            )
    ) {
        // 仅左侧图标与标题区域承载点击与长按拖拽排序，右侧开关区域彻底隔离，按住开关绝不触发排序
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .weight(1f)
                .settingsRowClick {
                    onCheckedChange(!checked)
                }
                .then(longPressDragModifier)
                .padding(
                    start = AppleCorners.SettingsRowPadding,
                    end = 12.dp,
                    top = if (elder.enabled) 16.dp else AppleCorners.SettingsRowPadding,
                    bottom = if (elder.enabled) 16.dp else AppleCorners.SettingsRowPadding
                )
        ) {
            AppBrandIcon(
                type = type,
                size = AppleCorners.SettingsIconSize,
                useOriginalBrandIcons = useOriginalBrandIcons
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = type.title,
                style = if (elder.enabled) {
                    MaterialTheme.typography.titleSmall.copy(
                        fontSize = elder.scaleTitle(15f),
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    MaterialTheme.typography.titleSmall
                },
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 遵循 Apple HIG Toggles › Mobile：统一使用 iOS 系统绿原生开关，与左侧拖拽区域完全解耦
        Box(modifier = Modifier.padding(end = AppleCorners.SettingsRowPadding)) {
            LiquidSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)

@Composable
internal fun SettingsStandardActionRow(
    icon: ImageVector,
    badgeColor: Color,
    title: String,
    subtitle: String?,
    trailingText: String?,
    trailingColor: Color,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val elder = LocalElderMode.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (elder.enabled) elder.minRowHeight else 0.dp)
            .settingsRowClick {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(
                horizontal = AppleCorners.SettingsRowPadding,
                vertical = if (elder.enabled) 16.dp else AppleCorners.SettingsRowPadding
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            AppleSettingsIconBadge(
                icon = icon,
                containerColor = badgeColor
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = if (elder.enabled) {
                        MaterialTheme.typography.titleSmall.copy(
                            fontSize = elder.scaleTitle(15f),
                            fontWeight = FontWeight.SemiBold
                        )
                    } else {
                        MaterialTheme.typography.titleSmall
                    },
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!trailingText.isNullOrBlank()) {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFeatureSettings = "tnum",
                        fontWeight = FontWeight.Medium
                    ),
                    color = trailingColor,
                    softWrap = false,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = AppIcons.ArrowForwardIos,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f),
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

