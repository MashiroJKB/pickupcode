package io.github.mashirojkb.pickupcode.ui.home.dialogs

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.ui.components.LiquidGlassCapsuleButton
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.home.DialogSquircleIconBadge
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.widget.PickupWidget3x2Provider
import io.github.mashirojkb.pickupcode.widget.PickupWidgetCompactProvider
import io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider

private data class FeaturedWidgetPreset(
    val title: String,
    val sizeBadge: String,
    val description: String,
    @param:DrawableRes val previewRes: Int,
    val providerClass: Class<out AppWidgetProvider>
)

private val FEATURED_ONBOARDING_WIDGETS = listOf(
    FeaturedWidgetPreset(
        title = "全能双列",
        sizeBadge = "4×4",
        description = "顶栏快捷入口 + 双列独立卡片",
        previewRes = R.drawable.widget_preview_4x4,
        providerClass = PickupWidgetProvider::class.java
    ),
    FeaturedWidgetPreset(
        title = "紧凑双列",
        sizeBadge = "4×2",
        description = "半屏双列卡片，省空间易浏览",
        previewRes = R.drawable.widget_preview_4x2,
        providerClass = PickupWidgetCompactProvider::class.java
    ),
    FeaturedWidgetPreset(
        title = "紧凑单列",
        sizeBadge = "3×2",
        description = "小巧单列合并卡片，随手核销",
        previewRes = R.drawable.widget_preview_3x2,
        providerClass = PickupWidget3x2Provider::class.java
    )
)

/**
 * 首次启动收尾引导弹窗：推荐将取件码小组件添加到桌面（仅展示一次，支持跳过与一键固定）
 */
@Composable
fun WidgetOnboardingGuideDialog(
    onFeedbackMessage: (String) -> Unit,
    onOpenAllWidgets: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isDark = isSystemInDarkTheme()
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val greenAccent = if (isDark) AppleGreenDark else AppleGreenLight
    val groupedSurface = if (isDark) Color(0xFF2C2C2E) else Color(0xFFF2F2F7)
    val previewCanvasBg = if (isDark) Color(0xFF1A1A1D) else Color(0xFFE7ECF3)
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.05f)

    val appWidgetManager = remember(context) { AppWidgetManager.getInstance(context) }
    val supportsPinApi = remember(appWidgetManager) {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appWidgetManager.isRequestPinAppWidgetSupported
    }

    SpringGlassDialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DialogSquircleIconBadge(
                    icon = AppIcons.Widgets,
                    containerColor = greenAccent
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "添加桌面小组件",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (supportsPinApi) {
                            "在桌面一眼看码、点「已取」直接核销"
                        } else {
                            "在桌面一眼看码核销，按以下步骤即可添加"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (supportsPinApi) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FEATURED_ONBOARDING_WIDGETS.forEach { preset ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(AppleCorners.InnerCardShape)
                                .background(groupedSurface)
                                .border(0.6.dp, cardBorder, AppleCorners.InnerCardShape)
                                .padding(horizontal = 11.dp, vertical = 9.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(AppleCorners.PillShape)
                                        .background(blueAccent.copy(alpha = if (isDark) 0.22f else 0.12f))
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = preset.sizeBadge,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = blueAccent,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(AppleCorners.PillShape)
                                        .background(blueAccent)
                                        .appleBounceClick(pressedScale = 0.92f) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            val provider = ComponentName(context, preset.providerClass)
                                            val requested = runCatching {
                                                appWidgetManager.requestPinAppWidget(provider, null, null)
                                            }.getOrDefault(false)
                                            if (requested) {
                                                onFeedbackMessage("已请求添加 ${preset.sizeBadge} ${preset.title}，请在桌面确认")
                                            } else {
                                                onFeedbackMessage("桌面未响应一键固定，请长按桌面空白处手动添加")
                                            }
                                            dismiss()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "添加",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        softWrap = false,
                                        maxLines = 1
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .width(84.dp)
                                        .height(52.dp)
                                        .clip(AppleCorners.SmallElementShape)
                                        .background(previewCanvasBg)
                                        .padding(4.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = preset.previewRes),
                                        contentDescription = "${preset.sizeBadge} ${preset.title}预览",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = preset.description,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AppleCorners.InnerCardShape)
                        .background(groupedSurface)
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "手动添加步骤（适用于所有系统桌面）",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = blueAccent
                    )
                    Text(
                        text = "1. 返回系统桌面，长按空白区域或双指捏合\n2. 点击底部「添加组件 / 原子组件 / 桌面插件」\n3. 在列表中找到「取件码」，选择心仪尺寸拖放至桌面",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                        text = "暂不添加",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        softWrap = false,
                        maxLines = 1
                    )
                }
                if (supportsPinApi) {
                    LiquidGlassCapsuleButton(
                        onClick = { dismiss { onOpenAllWidgets() } },
                        containerColor = blueAccent.copy(alpha = if (isDark) 0.22f else 0.12f),
                        borderColor = Color.Transparent,
                        height = 42.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "全部 7 款尺寸",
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
