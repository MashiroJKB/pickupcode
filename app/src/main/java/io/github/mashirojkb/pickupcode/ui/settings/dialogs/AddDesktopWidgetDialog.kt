package io.github.mashirojkb.pickupcode.ui.settings.dialogs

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.home.DialogSquircleIconBadge
import io.github.mashirojkb.pickupcode.ui.home.SpringGlassDialog
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleGreenLight
import io.github.mashirojkb.pickupcode.ui.theme.scrollEdgeFade
import io.github.mashirojkb.pickupcode.widget.PickupWidget3x2Provider
import io.github.mashirojkb.pickupcode.widget.PickupWidget3x3Provider
import io.github.mashirojkb.pickupcode.widget.PickupWidget4x3Provider
import io.github.mashirojkb.pickupcode.widget.PickupWidgetCompactProvider
import io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider
import io.github.mashirojkb.pickupcode.widget.PickupWidgetShortcut3x1Provider
import io.github.mashirojkb.pickupcode.widget.PickupWidgetShortcutProvider

private data class DesktopWidgetPreset(
    val title: String,
    val sizeBadge: String,
    val description: String,
    val groupTitle: String,
    @DrawableRes val previewRes: Int,
    val providerClass: Class<out AppWidgetProvider>
)

private val DESKTOP_WIDGET_PRESETS = listOf(
    DesktopWidgetPreset(
        title = "全能双列",
        sizeBadge = "4×4",
        description = "顶栏快捷入口 + 双列独立卡片",
        groupTitle = "4 格宽 · 双列与快捷栏",
        previewRes = R.drawable.widget_preview_4x4,
        providerClass = PickupWidgetProvider::class.java
    ),
    DesktopWidgetPreset(
        title = "纯净双列",
        sizeBadge = "4×3",
        description = "双列等宽卡片，显示更多取件码",
        groupTitle = "4 格宽 · 双列与快捷栏",
        previewRes = R.drawable.widget_preview_4x3,
        providerClass = PickupWidget4x3Provider::class.java
    ),
    DesktopWidgetPreset(
        title = "紧凑双列",
        sizeBadge = "4×2",
        description = "半屏双列卡片，省空间易浏览",
        groupTitle = "4 格宽 · 双列与快捷栏",
        previewRes = R.drawable.widget_preview_4x2,
        providerClass = PickupWidgetCompactProvider::class.java
    ),
    DesktopWidgetPreset(
        title = "快捷入口栏",
        sizeBadge = "4×1",
        description = "单排大图标直达各平台身份码",
        groupTitle = "4 格宽 · 双列与快捷栏",
        previewRes = R.drawable.widget_preview_4x1,
        providerClass = PickupWidgetShortcutProvider::class.java
    ),
    DesktopWidgetPreset(
        title = "纯净单列",
        sizeBadge = "3×3",
        description = "同快递房无缝合并，清爽窄屏",
        groupTitle = "3 格宽 · 单列与快捷栏",
        previewRes = R.drawable.widget_preview_3x3,
        providerClass = PickupWidget3x3Provider::class.java
    ),
    DesktopWidgetPreset(
        title = "紧凑单列",
        sizeBadge = "3×2",
        description = "小巧单列合并卡片，随手核销",
        groupTitle = "3 格宽 · 单列与快捷栏",
        previewRes = R.drawable.widget_preview_3x2,
        providerClass = PickupWidget3x2Provider::class.java
    ),
    DesktopWidgetPreset(
        title = "快捷入口栏",
        sizeBadge = "3×1",
        description = "紧凑 3 格宽大图标快捷栏",
        groupTitle = "3 格宽 · 单列与快捷栏",
        previewRes = R.drawable.widget_preview_3x1,
        providerClass = PickupWidgetShortcut3x1Provider::class.java
    )
)

/**
 * 添加桌面组件引导弹窗：
 * - 按 4 格宽 → 3 格宽分组展示 7 款固定尺寸组件实时自适应预览图；
 * - 优先调用 Android 8.0+ `AppWidgetManager.requestPinAppWidget` 一键固定到桌面；
 * - 兼容不支持一键固定或限制静默弹窗的国产桌面，底部常驻清晰的手动添加指引。
 */
@Composable
fun AddDesktopWidgetDialog(
    onFeedbackMessage: (String) -> Unit,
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
    val groupedPresets = remember {
        DESKTOP_WIDGET_PRESETS.groupBy { it.groupTitle }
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
                        text = "添加桌面组件",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (supportsPinApi) {
                            "7 款固定尺寸，点「添加」即可放到桌面"
                        } else {
                            "当前桌面不支持一键固定，请按底部步骤手动添加"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 396.dp)
                    .scrollEdgeFade(topFadeHeight = 8.dp, bottomFadeHeight = 14.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp)
            ) {
                groupedPresets.forEach { (groupTitle, items) ->
                    Text(
                        text = groupTitle,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                    )
                    items.forEach { preset ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(AppleCorners.InnerCardShape)
                                .background(groupedSurface)
                                .border(0.6.dp, cardBorder, AppleCorners.InnerCardShape)
                                .padding(horizontal = 12.dp, vertical = 10.dp)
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
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                                                appWidgetManager.isRequestPinAppWidgetSupported
                                            ) {
                                                val provider = ComponentName(context, preset.providerClass)
                                                val requested = runCatching {
                                                    appWidgetManager.requestPinAppWidget(provider, null, null)
                                                }.getOrDefault(false)
                                                if (requested) {
                                                    onFeedbackMessage("已请求添加 ${preset.sizeBadge} ${preset.title}，请在桌面确认")
                                                } else {
                                                    onFeedbackMessage("桌面未响应一键固定，请长按桌面空白处手动添加")
                                                }
                                            } else {
                                                onFeedbackMessage("请长按桌面空白处 → 添加组件 → 找到「取件码」")
                                            }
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
                                        .width(96.dp)
                                        .height(60.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(previewCanvasBg)
                                        .padding(5.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = preset.previewRes),
                                        contentDescription = "${preset.sizeBadge} ${preset.title}预览",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Text(
                                    text = preset.description,
                                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AppleCorners.InnerCardShape)
                        .background(blueAccent.copy(alpha = if (isDark) 0.14f else 0.08f))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "手动添加步骤（适用于所有系统桌面）",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = blueAccent
                    )
                    Text(
                        text = "1. 返回系统桌面，长按空白区域或双指捏合\n2. 点击底部「添加组件 / 原子组件 / 桌面插件」\n3. 在列表中找到「取件码」，选择心仪尺寸拖放至桌面",
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AppleCorners.PillShape)
                    .background(groupedSurface)
                    .appleBounceClick(pressedScale = 0.97f) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDismiss()
                    }
                    .padding(vertical = 11.dp)
            ) {
                Text(
                    text = "完成",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}
