package io.github.mashirojkb.pickupcode.ui.settings

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Rect
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.service.PickupNotificationListenerService
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.settingsRowClick
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueDark
import io.github.mashirojkb.pickupcode.ui.theme.AppleBlueLight
import io.github.mashirojkb.pickupcode.ui.theme.AppleContinuousCornerShape
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleIconSquircle
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

private data class InstalledAppEntry(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val isCommonExpress: Boolean
)

/**
 * 监听应用管理页：
 * - 默认监听所有第三方应用通知（系统短信应用由「短信识别 → 读取短信通知」独立控制，此处不重复列出）；
 * - 顶部提供「全部应用 / 仅常见快递电商」快捷切换（与全局二选一分段控件同源，自定义调整后自动半选态淡出）；
 * - 零敏感权限：仅通过标准 LAUNCHER <queries> 加载本机桌面可启动应用图标与名称。
 */
@Composable
fun NotificationAppsSettingsScreen(
    settings: AppSettings,
    onSelectListenAllApps: (Boolean) -> Unit,
    onTogglePackageEnabled: (packageName: String, enabled: Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = if (isDark) AppleBlueDark else AppleBlueLight
    val searchBg = if (isDark) Color(0xFF1C1C1E) else Color.White
    val searchBorder = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFF1C1C1E).copy(alpha = 0.06f)

    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var installedApps by remember { mutableStateOf<List<InstalledAppEntry>>(emptyList()) }

    LaunchedEffect(Unit) {
        isLoading = true
        installedApps = withContext(Dispatchers.IO) {
            loadLaunchableApps(context)
        }
        isLoading = false
    }

    val filteredApps = remember(installedApps, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) installedApps
        else installedApps.filter {
            it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
        }
    }
    val commonApps = remember(filteredApps) { filteredApps.filter { it.isCommonExpress } }
    val otherApps = remember(filteredApps) { filteredApps.filter { !it.isCommonExpress } }

    val modeSelectedIndex = remember(
        settings.notificationListenAllApps,
        settings.excludedNotificationPackages,
        settings.includedNotificationPackages
    ) {
        when {
            settings.notificationListenAllApps && settings.excludedNotificationPackages.isEmpty() -> 0
            !settings.notificationListenAllApps &&
                settings.includedNotificationPackages == PickupNotificationListenerService.ALLOWED_PACKAGES -> 1
            else -> -1
        }
    }

    SettingsSubPageScaffold(
        title = "监听应用管理",
        onBack = onBack,
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. 监听范围快捷切换（上下两行 + 全宽 38dp 滑块分段控件）
            item(key = "notif_scope_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppleSettingsIconBadge(
                            icon = AppIcons.NotificationsActive,
                            containerColor = blueAccent
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "监听范围",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    val scopeOptions = remember { listOf("全部应用", "仅常见快递电商") }
                    LiquidSegmentedControl(
                        options = scopeOptions,
                        selectedIndex = modeSelectedIndex,
                        onSelectIndex = { idx ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectListenAllApps(idx == 0)
                        },
                        accentColor = blueAccent,
                        height = 38.dp
                    )
                }
            }

            // 2. 搜索栏
            item(key = "notif_apps_search") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(searchBg, AppleCorners.InnerCardShape)
                        .border(width = 0.6.dp, color = searchBorder, shape = AppleCorners.InnerCardShape)
                        .clip(AppleCorners.InnerCardShape)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "搜索应用名称",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(blueAccent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = AppIcons.Close,
                            contentDescription = "清空搜索",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(18.dp)
                                .appleBounceClick(pressedScale = 0.88f) { searchQuery = "" }
                        )
                    }
                }
            }

            if (isLoading) {
                item(key = "notif_apps_loading") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp)
                    ) {
                        CircularProgressIndicator(
                            color = blueAccent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            } else if (commonApps.isEmpty() && otherApps.isEmpty()) {
                item(key = "notif_apps_empty") {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                            .padding(vertical = 28.dp, horizontal = 16.dp)
                    ) {
                        Text(
                            text = "未找到匹配的应用",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                if (commonApps.isNotEmpty()) {
                    item(key = "common_apps_section") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsSectionHeader(title = "常见快递与电商")
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                            ) {
                                commonApps.forEachIndexed { idx, app ->
                                    val enabled = settings.isNotificationAppEnabled(app.packageName)
                                    NotificationAppSwitchRow(
                                        app = app,
                                        checked = enabled,
                                        showDivider = idx < commonApps.lastIndex,
                                        onCheckedChange = { target ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onTogglePackageEnabled(app.packageName, target)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (otherApps.isNotEmpty()) {
                    item(key = "other_apps_section") {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsSectionHeader(title = "其他应用")
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                            ) {
                                otherApps.forEachIndexed { idx, app ->
                                    val enabled = settings.isNotificationAppEnabled(app.packageName)
                                    NotificationAppSwitchRow(
                                        app = app,
                                        checked = enabled,
                                        showDivider = idx < otherApps.lastIndex,
                                        onCheckedChange = { target ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onTogglePackageEnabled(app.packageName, target)
                                        }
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
private fun NotificationAppSwitchRow(
    app: InstalledAppEntry,
    checked: Boolean,
    showDivider: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val fallbackBg = if (isDark) Color(0xFF3A3A3C) else Color(0xFFE5E5EA)
    val iconShape = remember { AppleContinuousCornerShape(30.dp * 0.2237f) }
    val iconBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.07f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .settingsRowClick { onCheckedChange(!checked) }
                .padding(horizontal = 16.dp, vertical = 11.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (app.icon != null) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .border(width = 0.5.dp, color = iconBorder, shape = iconShape)
                    ) {
                        Image(
                            bitmap = app.icon,
                            contentDescription = app.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clipAppleIconSquircle()
                        )
                    }
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clipAppleIconSquircle()
                            .background(fallbackBg)
                    ) {
                        Icon(
                            imageVector = AppIcons.Apps,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                androidx.compose.material3.Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            LiquidSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
        if (showDivider) {
            AppleInsetDivider(startIndent = AppleCorners.SettingsDividerIndent, endIndent = 16.dp)
        }
    }
}

private fun loadLaunchableApps(context: Context): List<InstalledAppEntry> {
    val pm = context.packageManager
    val selfPkg = context.packageName
    val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }
    val resolveList = runCatching { pm.queryIntentActivities(launcherIntent, 0) }.getOrDefault(emptyList())
    val seen = linkedMapOf<String, InstalledAppEntry>()
    val collator = Collator.getInstance(Locale.CHINA)

    for (info in resolveList) {
        val pkg = info.activityInfo?.packageName?.trim().orEmpty()
        if (pkg.isEmpty() || pkg == selfPkg) continue
        if (pkg in PickupNotificationListenerService.SMS_APP_PACKAGES) continue
        if (pkg in seen) continue
        val label = runCatching { info.loadLabel(pm)?.toString()?.trim().orEmpty() }
            .getOrDefault("")
            .ifBlank { pkg }
        val iconBitmap = runCatching {
            val drawable = info.loadIcon(pm)
            drawable?.toScaledImageBitmap(96)
        }.getOrNull()
        seen[pkg] = InstalledAppEntry(
            packageName = pkg,
            label = label,
            icon = iconBitmap,
            isCommonExpress = pkg in PickupNotificationListenerService.ALLOWED_PACKAGES
        )
    }

    return seen.values.sortedWith { a, b ->
        collator.compare(a.label, b.label)
    }
}

/**
 * 将任意系统/第三方应用图标归一化为满幅无系统蒙版裁切的正方形位图，
 * 再统一由外层 clipAppleIconSquircle() 按 0.2237 iOS Squircle 比例裁切，彻底消除各 App 圆角不一：
 * - AdaptiveIconDrawable：跳过系统主题圆形/大圆角 mask，直接合成原始 background + foreground（按标准 1.44x 填满安全区）；
 * - 传统 Drawable：自动裁去四周透明留白并居中铺白底填满，避免老式图标显得更小或自带不一致圆角。
 */
private fun Drawable.toScaledImageBitmap(sizePx: Int): ImageBitmap {
    val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)
    canvas.drawColor(AndroidColor.WHITE)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && this is AdaptiveIconDrawable) {
        val bg = background
        val fg = foreground
        // AdaptiveIcon 原始画布 108dp 含四周 18dp 留白，缩放 ~1.44x 恰好将 72dp 核心安全区铺满正方形画布
        val layerSize = (sizePx * 1.44f).toInt()
        val offset = (sizePx - layerSize) / 2
        if (bg != null) {
            bg.mutate().apply {
                setBounds(offset, offset, offset + layerSize, offset + layerSize)
                draw(canvas)
            }
        }
        if (fg != null) {
            fg.mutate().apply {
                setBounds(offset, offset, offset + layerSize, offset + layerSize)
                draw(canvas)
            }
        }
        return output.asImageBitmap()
    }

    val raw = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val rawCanvas = Canvas(raw)
    mutate().apply {
        setBounds(0, 0, sizePx, sizePx)
        draw(rawCanvas)
    }

    val trimBounds = findOpaqueBounds(raw)
    if (trimBounds != null) {
        val srcRect = if (hasTransparentCorners(raw, trimBounds)) {
            // 自带圆角/圆形透明边的传统图标轻微内收 5% 铺满四角，避免露出旧圆角切边
            val insetX = (trimBounds.width() * 0.05f).toInt()
            val insetY = (trimBounds.height() * 0.05f).toInt()
            Rect(
                (trimBounds.left + insetX).coerceAtMost(trimBounds.right - 1),
                (trimBounds.top + insetY).coerceAtMost(trimBounds.bottom - 1),
                (trimBounds.right - insetX).coerceAtLeast(trimBounds.left + 1),
                (trimBounds.bottom - insetY).coerceAtLeast(trimBounds.top + 1)
            )
        } else {
            trimBounds
        }
        canvas.drawBitmap(raw, srcRect, Rect(0, 0, sizePx, sizePx), null)
    } else {
        canvas.drawBitmap(raw, 0f, 0f, null)
    }
    raw.recycle()
    return output.asImageBitmap()
}

private fun findOpaqueBounds(bitmap: Bitmap): Rect? {
    val w = bitmap.width
    val h = bitmap.height
    val pixels = IntArray(w * h)
    bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
    var minX = w
    var minY = h
    var maxX = -1
    var maxY = -1
    for (y in 0 until h) {
        val rowOffset = y * w
        for (x in 0 until w) {
            val alpha = (pixels[rowOffset + x] ushr 24) and 0xFF
            if (alpha > 20) {
                if (x < minX) minX = x
                if (x > maxX) maxX = x
                if (y < minY) minY = y
                if (y > maxY) maxY = y
            }
        }
    }
    if (maxX < minX || maxY < minY) return null
    return Rect(minX, minY, maxX + 1, maxY + 1)
}

private fun hasTransparentCorners(bitmap: Bitmap, bounds: Rect): Boolean {
    val corners = listOf(
        bounds.left to bounds.top,
        (bounds.right - 1).coerceAtLeast(bounds.left) to bounds.top,
        bounds.left to (bounds.bottom - 1).coerceAtLeast(bounds.top),
        (bounds.right - 1).coerceAtLeast(bounds.left) to (bounds.bottom - 1).coerceAtLeast(bounds.top)
    )
    return corners.count { (x, y) ->
        ((bitmap.getPixel(x, y) ushr 24) and 0xFF) < 200
    } >= 3
}
