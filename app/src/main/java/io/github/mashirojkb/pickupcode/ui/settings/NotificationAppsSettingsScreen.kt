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
import android.util.LruCache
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.NotificationHistoryRecord
import io.github.mashirojkb.pickupcode.data.local.NotificationHistoryStore
import io.github.mashirojkb.pickupcode.service.PickupNotificationListenerService
import io.github.mashirojkb.pickupcode.ui.components.AppleSearchBar
import io.github.mashirojkb.pickupcode.ui.components.LiquidSegmentedControl
import io.github.mashirojkb.pickupcode.ui.components.LiquidSwitch
import io.github.mashirojkb.pickupcode.ui.components.appleBounceClick
import io.github.mashirojkb.pickupcode.ui.components.settingsRowClick
import io.github.mashirojkb.pickupcode.ui.theme.AppIcons
import io.github.mashirojkb.pickupcode.ui.theme.AppleContinuousCornerShape
import io.github.mashirojkb.pickupcode.ui.theme.AppleCorners
import io.github.mashirojkb.pickupcode.ui.theme.AppleInsetDivider
import io.github.mashirojkb.pickupcode.ui.theme.SettingsBadgePalette
import io.github.mashirojkb.pickupcode.ui.theme.clipAppleContinuous
import io.github.mashirojkb.pickupcode.ui.theme.groupedVirtualCardRow
import io.github.mashirojkb.pickupcode.ui.theme.liquidGlass
import io.github.mashirojkb.pickupcode.util.LocalizedText as Text
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

private data class MonitoredAppEntry(
    val packageName: String,
    val label: String,
    val isCommonExpress: Boolean,
    val isUninstalled: Boolean = false
)

private object NotificationAppIconCache {
    private const val MAX_ENTRIES = 80
    private val cache = object : LruCache<String, ImageBitmap>(MAX_ENTRIES) {}

    fun get(packageName: String): ImageBitmap? = synchronized(cache) { cache.get(packageName) }

    fun put(packageName: String, bitmap: ImageBitmap) {
        synchronized(cache) { cache.put(packageName, bitmap) }
    }
}

/**
 * 监听应用页：
 * - 真正使用 LazyColumn.itemsIndexed 虚拟化渲染，滚动 200+ 应用零掉帧；
 * - 首屏仅拉取应用名称与包名秒开，图标按可视项异步懒加载并缓存于固定容量 LruCache(80)；
 * - 全部系统短信 App（含 5G 消息）与常见快递/电商 App 统一纳入常见置顶分组；
 * - 合并展示无桌面图标的通知来源以及残留于排除/白名单中的已卸载包名（跨模式一键彻底移除）。
 */
@Composable
fun NotificationAppsSettingsScreen(
    settings: AppSettings,
    onSelectListenAllApps: (Boolean) -> Unit,
    onTogglePackageEnabled: (packageName: String, enabled: Boolean) -> Unit,
    onRemoveResidualPackage: (packageName: String) -> Unit = { pkg ->
        onTogglePackageEnabled(pkg, settings.notificationListenAllApps)
    },
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val haptic = LocalHapticFeedback.current
    val blueAccent = SettingsBadgePalette.blue(isDark)
    val commonPackages = remember(context) {
        PickupNotificationListenerService.resolveCommonPackages(context)
    }

    val historyRecords by NotificationHistoryStore.recordsFlow.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(true) }
    var appEntries by remember { mutableStateOf<List<MonitoredAppEntry>>(emptyList()) }

    LaunchedEffect(
        settings.excludedNotificationPackages,
        settings.includedNotificationPackages,
        historyRecords
    ) {
        if (appEntries.isEmpty()) isLoading = true
        appEntries = withContext(Dispatchers.IO) {
            loadMonitoredAppEntries(
                context = context,
                commonPackages = commonPackages,
                excludedPackages = settings.excludedNotificationPackages,
                includedPackages = settings.includedNotificationPackages,
                historyRecords = historyRecords
            )
        }
        isLoading = false
    }

    val filteredApps = remember(appEntries, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) appEntries
        else appEntries.filter {
            it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
        }
    }
    val commonApps = remember(filteredApps) { filteredApps.filter { it.isCommonExpress && !it.isUninstalled } }
    val otherApps = remember(filteredApps) { filteredApps.filter { !it.isCommonExpress && !it.isUninstalled } }
    val uninstalledApps = remember(filteredApps) { filteredApps.filter { it.isUninstalled } }

    val modeSelectedIndex = remember(
        settings.notificationListenAllApps,
        settings.excludedNotificationPackages,
        settings.includedNotificationPackages,
        commonPackages
    ) {
        when {
            settings.notificationListenAllApps && settings.excludedNotificationPackages.isEmpty() -> 0
            !settings.notificationListenAllApps &&
                settings.includedNotificationPackages == commonPackages -> 1
            else -> -1
        }
    }

    SettingsSubPageScaffold(
        title = "监听应用",
        onBack = onBack,
        modifier = modifier
    ) { contentPadding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.Top
        ) {
            // 1. 监听范围快捷切换（上下两行 + 全宽 38dp 滑块分段控件）
            item(key = "notif_scope_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlass(cornerRadius = AppleCorners.SettingsCard)
                        .padding(AppleCorners.SettingsRowPadding)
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
                    val scopeOptions = remember { listOf("全部应用", "仅常见") }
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

            // 2. 公共搜索栏
            item(key = "notif_apps_search") {
                Spacer(modifier = Modifier.height(16.dp))
                AppleSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "搜索应用名称或包名"
                )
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
            } else if (commonApps.isEmpty() && otherApps.isEmpty() && uninstalledApps.isEmpty()) {
                item(key = "notif_apps_empty") {
                    Spacer(modifier = Modifier.height(16.dp))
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
                    item(key = "common_apps_header") {
                        Spacer(modifier = Modifier.height(18.dp))
                        SettingsSectionHeader(title = "常见快递与电商")
                    }
                    itemsIndexed(
                        items = commonApps,
                        key = { _, app -> "common_${app.packageName}" }
                    ) { idx, app ->
                        val enabled = settings.isNotificationAppEnabled(app.packageName)
                        NotificationAppSwitchRow(
                            app = app,
                            checked = enabled,
                            isFirst = idx == 0,
                            isLast = idx == commonApps.lastIndex,
                            onCheckedChange = { target ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTogglePackageEnabled(app.packageName, target)
                            }
                        )
                    }
                }

                if (otherApps.isNotEmpty()) {
                    item(key = "other_apps_header") {
                        Spacer(modifier = Modifier.height(18.dp))
                        SettingsSectionHeader(title = "其他应用")
                    }
                    itemsIndexed(
                        items = otherApps,
                        key = { _, app -> "other_${app.packageName}" }
                    ) { idx, app ->
                        val enabled = settings.isNotificationAppEnabled(app.packageName)
                        NotificationAppSwitchRow(
                            app = app,
                            checked = enabled,
                            isFirst = idx == 0,
                            isLast = idx == otherApps.lastIndex,
                            onCheckedChange = { target ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTogglePackageEnabled(app.packageName, target)
                            }
                        )
                    }
                }

                if (uninstalledApps.isNotEmpty()) {
                    item(key = "uninstalled_apps_header") {
                        Spacer(modifier = Modifier.height(18.dp))
                        SettingsSectionHeader(title = "已卸载或残留配置")
                    }
                    itemsIndexed(
                        items = uninstalledApps,
                        key = { _, app -> "uninstalled_${app.packageName}" }
                    ) { idx, app ->
                        UninstalledAppRow(
                            app = app,
                            isFirst = idx == 0,
                            isLast = idx == uninstalledApps.lastIndex,
                            onRemove = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRemoveResidualPackage(app.packageName)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationAppSwitchRow(
    app: MonitoredAppEntry,
    checked: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val isDark = isSystemInDarkTheme()
    val fallbackBg = SettingsBadgePalette.neutralSurface(isDark)
    val iconShape = AppleCorners.SettingsIconShape
    val iconBorder = SettingsBadgePalette.subtleBorder(isDark)

    // 仅对当前可视项异步解码应用图标，并命中固定容量 LruCache(80)
    val loadedIcon by produceState<ImageBitmap?>(
        initialValue = NotificationAppIconCache.get(app.packageName),
        key1 = app.packageName
    ) {
        if (value == null) {
            val decoded = withContext(Dispatchers.IO) {
                loadNormalizedAppIcon(context, app.packageName)
            }
            if (decoded != null) {
                NotificationAppIconCache.put(app.packageName, decoded)
                value = decoded
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .groupedVirtualCardRow(isFirst = isFirst, isLast = isLast)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .settingsRowClick { onCheckedChange(!checked) }
                .padding(AppleCorners.SettingsRowPadding)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                val iconBitmap = loadedIcon
                if (iconBitmap != null) {
                    Box(
                        modifier = Modifier
                            .size(AppleCorners.SettingsIconSize)
                            .border(width = 0.5.dp, color = iconBorder, shape = iconShape)
                    ) {
                        Image(
                            bitmap = iconBitmap,
                            contentDescription = app.label,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clipAppleContinuous(AppleCorners.SettingsIconCorner)
                        )
                    }
                } else {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(AppleCorners.SettingsIconSize)
                            .clipAppleContinuous(AppleCorners.SettingsIconCorner)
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
        if (!isLast) {
            AppleInsetDivider(
                startIndent = AppleCorners.SettingsDividerIndent,
                endIndent = AppleCorners.SettingsRowPadding
            )
        }
    }
}

@Composable
private fun UninstalledAppRow(
    app: MonitoredAppEntry,
    isFirst: Boolean,
    isLast: Boolean,
    onRemove: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val fallbackBg = SettingsBadgePalette.neutralSurface(isDark)
    val redAccent = SettingsBadgePalette.red(isDark)
    val tagBg = SettingsBadgePalette.pillSurface(isDark)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .groupedVirtualCardRow(isFirst = isFirst, isLast = isLast)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppleCorners.SettingsRowPadding)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(AppleCorners.SettingsIconSize)
                        .clipAppleContinuous(AppleCorners.SettingsIconCorner)
                        .background(fallbackBg)
                ) {
                    Icon(
                        imageVector = AppIcons.Apps,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        androidx.compose.material3.Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(AppleCorners.PillShape)
                                .background(tagBg)
                                .padding(horizontal = 6.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "已卸载",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    if (app.label != app.packageName) {
                        androidx.compose.material3.Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .clip(AppleCorners.PillShape)
                    .background(redAccent.copy(alpha = if (isDark) 0.18f else 0.11f))
                    .appleBounceClick(pressedScale = 0.92f) { onRemove() }
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "移除",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = redAccent,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
        if (!isLast) {
            AppleInsetDivider(
                startIndent = AppleCorners.SettingsDividerIndent,
                endIndent = AppleCorners.SettingsRowPadding
            )
        }
    }
}

private fun loadMonitoredAppEntries(
    context: Context,
    commonPackages: Set<String>,
    excludedPackages: Set<String>,
    includedPackages: Set<String>,
    historyRecords: List<NotificationHistoryRecord>
): List<MonitoredAppEntry> {
    val pm = context.packageManager
    val selfPkg = context.packageName
    val launcherIntent = Intent(Intent.ACTION_MAIN, null).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
    }
    val resolveList = runCatching { pm.queryIntentActivities(launcherIntent, 0) }.getOrDefault(emptyList())
    val seen = linkedMapOf<String, MonitoredAppEntry>()
    val collator = Collator.getInstance(Locale.CHINA)

    // 1. 桌面可启动应用（含全部系统短信 App 与 5G 消息通道，首屏零图标解码）
    for (info in resolveList) {
        val pkg = info.activityInfo?.packageName?.trim().orEmpty()
        if (pkg.isEmpty() || pkg == selfPkg) continue
        if (pkg in seen) continue
        val label = runCatching { info.loadLabel(pm)?.toString()?.trim().orEmpty() }
            .getOrDefault("")
            .ifBlank { pkg }
        seen[pkg] = MonitoredAppEntry(
            packageName = pkg,
            label = label,
            isCommonExpress = pkg in commonPackages,
            isUninstalled = false
        )
    }

    // 2. 合并无桌面图标的通知来源（含系统短信/历史来源）以及已配置但未在桌面显示的包名（含已卸载残留）
    val historyLabels = historyRecords.associate { it.packageName to it.appLabel }
    val customIncludedExtras = includedPackages - commonPackages
    val candidateExtras = linkedSetOf<String>().apply {
        addAll(commonPackages)
        addAll(excludedPackages)
        addAll(customIncludedExtras)
        historyRecords.forEach { add(it.packageName) }
    }
    for (rawPkg in candidateExtras) {
        val pkg = rawPkg.trim()
        if (pkg.isEmpty() || pkg == selfPkg || pkg in seen) continue
        val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
        if (appInfo != null) {
            val label = runCatching { pm.getApplicationLabel(appInfo)?.toString()?.trim().orEmpty() }
                .getOrDefault("")
                .ifBlank { historyLabels[pkg].orEmpty().ifBlank { pkg } }
            seen[pkg] = MonitoredAppEntry(
                packageName = pkg,
                label = label,
                isCommonExpress = pkg in commonPackages,
                isUninstalled = false
            )
        } else if (pkg in excludedPackages || pkg in customIncludedExtras) {
            // 仅把实际留在排除/自定义白名单里的已卸载包名展示出来，支持跨模式一键彻底移除
            val fallbackLabel = historyLabels[pkg].orEmpty().ifBlank { pkg }
            seen[pkg] = MonitoredAppEntry(
                packageName = pkg,
                label = fallbackLabel,
                isCommonExpress = false,
                isUninstalled = true
            )
        }
    }

    return seen.values.sortedWith { a, b ->
        collator.compare(a.label, b.label)
    }
}

private fun loadNormalizedAppIcon(context: Context, packageName: String): ImageBitmap? {
    return runCatching {
        val drawable = context.packageManager.getApplicationIcon(packageName)
        drawable.toScaledImageBitmap(96)
    }.getOrNull()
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
