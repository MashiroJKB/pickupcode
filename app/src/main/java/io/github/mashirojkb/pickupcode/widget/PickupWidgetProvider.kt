package io.github.mashirojkb.pickupcode.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import io.github.mashirojkb.pickupcode.MainActivity
import io.github.mashirojkb.pickupcode.PickupApplication
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.ui.components.TaobaoDeepLinkLauncher
import io.github.mashirojkb.pickupcode.ui.components.loadAppleRoundedIconBitmapForWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal data class WidgetBrandIconCache(
    val useOriginalBrandIcons: Boolean,
    val cainiaoApp: Bitmap,
    val cainiao: Bitmap,
    val taobao: Bitmap,
    val pinduoduo: Bitmap,
    val jd: Bitmap,
    val jdOrder: Bitmap,
    val douyin: Bitmap
) {
    fun isValid(): Boolean =
        !cainiaoApp.isRecycled &&
            !cainiao.isRecycled &&
            !taobao.isRecycled &&
            !pinduoduo.isRecycled &&
            !jd.isRecycled &&
            !jdOrder.isRecycled &&
            !douyin.isRecycled
}

internal data class SplitSidebarGridSpec(
    val columnsPerRow: Int,
    val iconSizeDp: Float,
    val horizontalGapDp: Float,
    val verticalGapDp: Float
)

internal data class ShortcutBarLayoutSpec(
    val iconSizeDp: Float,
    val horizontalPaddingDp: Float
)

/**
 * 桌面 Apple iOS 26 小组件 Provider（4×4 标准顶栏版，并与 4×2 左右分栏紧凑版共享同步刷新管线）：
 * - 4×4 严格锁定 targetCellWidth=4, targetCellHeight=4, minWidth/minHeight=296dp, resizeMode=none；
 * - 4×4 顶栏提供 Apple Squircle 品牌快捷入口，下方同快递房合并为 14dp 同心卡片并支持一键「已取」；
 * - 4×2 采用左右分栏布局（左栏最多 2 列品牌快捷入口 + 右栏同快递房合并卡片），双尺寸核销实时双向同步。
 */
class PickupWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        widgetRefreshScope.launch {
            try {
                widgetUpdateMutex.withLock {
                    val snapshot = loadWidgetSnapshot(appContext)
                    for (appWidgetId in appWidgetIds) {
                        updateAppWidgetWithSnapshot(
                            context = appContext,
                            appWidgetManager = appWidgetManager,
                            appWidgetId = appWidgetId,
                            snapshot = snapshot,
                            pendingCount = snapshot.totalPendingCount
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        widgetRefreshScope.launch {
            try {
                widgetUpdateMutex.withLock {
                    val snapshot = loadWidgetSnapshot(appContext)
                    updateAppWidgetWithSnapshot(
                        context = appContext,
                        appWidgetManager = appWidgetManager,
                        appWidgetId = appWidgetId,
                        snapshot = snapshot,
                        pendingCount = snapshot.totalPendingCount
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_LAUNCH_CAINIAO_APP -> {
                var hadFallbackToast = false
                TaobaoDeepLinkLauncher.launchIdentityCode(
                    context = context,
                    type = IdentityCodeType.CAINIAO_APP,
                    onFeedbackMessage = { msg ->
                        hadFallbackToast = true
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                )
                if (!hadFallbackToast) notifyWidgetDataChanged(context)
            }

            ACTION_LAUNCH_CAINIAO -> {
                var hadFallbackToast = false
                TaobaoDeepLinkLauncher.launchIdentityCode(
                    context = context,
                    type = IdentityCodeType.CAINIAO,
                    onFeedbackMessage = { msg ->
                        hadFallbackToast = true
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                )
                if (!hadFallbackToast) notifyWidgetDataChanged(context)
            }

            ACTION_LAUNCH_TAOBAO -> {
                var hadFallbackToast = false
                TaobaoDeepLinkLauncher.launchIdentityCode(
                    context = context,
                    type = IdentityCodeType.TAOBAO,
                    onFeedbackMessage = { msg ->
                        hadFallbackToast = true
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                )
                if (!hadFallbackToast) notifyWidgetDataChanged(context)
            }

            ACTION_LAUNCH_PINDUODUO -> {
                var hadFallbackToast = false
                TaobaoDeepLinkLauncher.launchIdentityCode(
                    context = context,
                    type = IdentityCodeType.PINDUODUO,
                    onFeedbackMessage = { msg ->
                        hadFallbackToast = true
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                )
                if (!hadFallbackToast) notifyWidgetDataChanged(context)
            }

            ACTION_LAUNCH_JD -> {
                var hadFallbackToast = false
                TaobaoDeepLinkLauncher.launchIdentityCode(
                    context = context,
                    type = IdentityCodeType.JD,
                    onFeedbackMessage = { msg ->
                        hadFallbackToast = true
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                )
                if (!hadFallbackToast) notifyWidgetDataChanged(context)
            }

            ACTION_LAUNCH_JD_ORDER -> {
                var hadFallbackToast = false
                TaobaoDeepLinkLauncher.launchIdentityCode(
                    context = context,
                    type = IdentityCodeType.JD_ORDER,
                    onFeedbackMessage = { msg ->
                        hadFallbackToast = true
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                )
                if (!hadFallbackToast) notifyWidgetDataChanged(context)
            }

            ACTION_LAUNCH_DOUYIN -> {
                var hadFallbackToast = false
                TaobaoDeepLinkLauncher.launchIdentityCode(
                    context = context,
                    type = IdentityCodeType.DOUYIN,
                    onFeedbackMessage = { msg ->
                        hadFallbackToast = true
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                )
                if (!hadFallbackToast) notifyWidgetDataChanged(context)
            }

            ACTION_ITEM_CLICK -> {
                val itemId = intent.getLongExtra(EXTRA_ITEM_ID, -1L)
                val isMarkDone = intent.getBooleanExtra(EXTRA_MARK_DONE, false)
                if (isMarkDone && itemId > 0L) {
                    val app = context.applicationContext as? PickupApplication ?: return
                    val pendingResult = goAsync()
                    widgetRefreshScope.launch {
                        try {
                            app.repository.confirmPickedUpBatch(listOf(itemId))
                            notifyWidgetDataChangedSync(context)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                } else {
                    val openIntent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TOP or
                            Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    try {
                        context.startActivity(openIntent)
                    } catch (_: Exception) {
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_LAUNCH_CAINIAO_APP = "io.github.mashirojkb.pickupcode.widget.ACTION_LAUNCH_CAINIAO_APP"
        const val ACTION_LAUNCH_CAINIAO = "io.github.mashirojkb.pickupcode.widget.ACTION_LAUNCH_CAINIAO"
        const val ACTION_LAUNCH_TAOBAO = "io.github.mashirojkb.pickupcode.widget.ACTION_LAUNCH_TAOBAO"
        const val ACTION_LAUNCH_PINDUODUO = "io.github.mashirojkb.pickupcode.widget.ACTION_LAUNCH_PINDUODUO"
        const val ACTION_LAUNCH_JD = "io.github.mashirojkb.pickupcode.widget.ACTION_LAUNCH_JD"
        const val ACTION_LAUNCH_JD_ORDER = "io.github.mashirojkb.pickupcode.widget.ACTION_LAUNCH_JD_ORDER"
        const val ACTION_LAUNCH_DOUYIN = "io.github.mashirojkb.pickupcode.widget.ACTION_LAUNCH_DOUYIN"
        const val ACTION_ITEM_CLICK = "io.github.mashirojkb.pickupcode.widget.ACTION_ITEM_CLICK"
        const val EXTRA_ITEM_ID = "extra_item_id"
        const val EXTRA_MARK_DONE = "extra_mark_done"

        internal val widgetRefreshScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        internal val widgetUpdateMutex = Mutex()
        private val iconCacheLock = Any()

        @Volatile
        private var cachedIcons: WidgetBrandIconCache? = null

        internal fun getCachedBrandIcons(
            context: Context,
            useOriginalBrandIcons: Boolean = false
        ): WidgetBrandIconCache {
            val existing = cachedIcons
            if (existing != null && existing.isValid() && existing.useOriginalBrandIcons == useOriginalBrandIcons) {
                return existing
            }
            return synchronized(iconCacheLock) {
                val doubleChecked = cachedIcons
                if (doubleChecked != null && doubleChecked.isValid() && doubleChecked.useOriginalBrandIcons == useOriginalBrandIcons) {
                    doubleChecked
                } else {
                    val appContext = context.applicationContext
                    WidgetBrandIconCache(
                        useOriginalBrandIcons = useOriginalBrandIcons,
                        cainiaoApp = loadAppleRoundedIconBitmapForWidget(appContext, IdentityCodeType.CAINIAO_APP, 144, useOriginalBrandIcons),
                        cainiao = loadAppleRoundedIconBitmapForWidget(appContext, IdentityCodeType.CAINIAO, 144, useOriginalBrandIcons),
                        taobao = loadAppleRoundedIconBitmapForWidget(appContext, IdentityCodeType.TAOBAO, 144, useOriginalBrandIcons),
                        pinduoduo = loadAppleRoundedIconBitmapForWidget(appContext, IdentityCodeType.PINDUODUO, 144, useOriginalBrandIcons),
                        jd = loadAppleRoundedIconBitmapForWidget(appContext, IdentityCodeType.JD, 144, useOriginalBrandIcons),
                        jdOrder = loadAppleRoundedIconBitmapForWidget(appContext, IdentityCodeType.JD_ORDER, 144, useOriginalBrandIcons),
                        douyin = loadAppleRoundedIconBitmapForWidget(appContext, IdentityCodeType.DOUYIN, 144, useOriginalBrandIcons)
                    ).also { cachedIcons = it }
                }
            }
        }

        internal fun resolveShortcutBinding(
            context: Context,
            type: IdentityCodeType,
            brandIcons: WidgetBrandIconCache
        ): Pair<Bitmap, PendingIntent> = when (type) {
            IdentityCodeType.CAINIAO_APP -> brandIcons.cainiaoApp to
                createDirectPackageLaunchOrFallbackPendingIntent(
                    context = context,
                    targetPackage = TaobaoDeepLinkLauncher.CAINIAO_APP_PACKAGE,
                    fallbackBroadcastAction = ACTION_LAUNCH_CAINIAO_APP,
                    requestCode = 100
                )
            IdentityCodeType.CAINIAO -> brandIcons.cainiao to
                createDirectLaunchOrFallbackPendingIntent(
                    context = context,
                    primaryUri = TaobaoDeepLinkLauncher.CAINIAO_IDENTITY_DEEPLINK,
                    fallbackUri = TaobaoDeepLinkLauncher.TAOBAO_IDENTITY_DEEPLINK,
                    targetPackage = TaobaoDeepLinkLauncher.TAOBAO_PACKAGE,
                    allowImplicitFallback = false,
                    fallbackBroadcastAction = ACTION_LAUNCH_CAINIAO,
                    requestCode = 301
                )
            IdentityCodeType.TAOBAO -> brandIcons.taobao to
                createDirectLaunchOrFallbackPendingIntent(
                    context = context,
                    primaryUri = TaobaoDeepLinkLauncher.TAOBAO_IDENTITY_DEEPLINK,
                    fallbackUri = TaobaoDeepLinkLauncher.CAINIAO_IDENTITY_DEEPLINK,
                    targetPackage = TaobaoDeepLinkLauncher.TAOBAO_PACKAGE,
                    allowImplicitFallback = false,
                    fallbackBroadcastAction = ACTION_LAUNCH_TAOBAO,
                    requestCode = 302
                )
            IdentityCodeType.PINDUODUO -> brandIcons.pinduoduo to
                createDirectLaunchOrFallbackPendingIntent(
                    context = context,
                    primaryUri = TaobaoDeepLinkLauncher.PINDUODUO_IDENTITY_DEEPLINK,
                    fallbackUri = null,
                    targetPackage = TaobaoDeepLinkLauncher.PINDUODUO_PACKAGE,
                    allowImplicitFallback = true,
                    fallbackBroadcastAction = ACTION_LAUNCH_PINDUODUO,
                    requestCode = 303
                )
            IdentityCodeType.JD -> brandIcons.jd to
                createDirectLaunchOrFallbackPendingIntent(
                    context = context,
                    primaryUri = TaobaoDeepLinkLauncher.JD_IDENTITY_DEEPLINK,
                    fallbackUri = null,
                    targetPackage = TaobaoDeepLinkLauncher.JD_PACKAGE,
                    allowImplicitFallback = true,
                    fallbackBroadcastAction = ACTION_LAUNCH_JD,
                    requestCode = 304
                )
            IdentityCodeType.JD_ORDER -> brandIcons.jdOrder to
                createDirectLaunchOrFallbackPendingIntent(
                    context = context,
                    primaryUri = TaobaoDeepLinkLauncher.JD_ORDER_DEEPLINK,
                    fallbackUri = null,
                    targetPackage = TaobaoDeepLinkLauncher.JD_PACKAGE,
                    allowImplicitFallback = true,
                    fallbackBroadcastAction = ACTION_LAUNCH_JD_ORDER,
                    requestCode = 306
                )
            IdentityCodeType.DOUYIN -> brandIcons.douyin to
                createDirectLaunchOrFallbackPendingIntent(
                    context = context,
                    primaryUri = TaobaoDeepLinkLauncher.DOUYIN_ORDER_DEEPLINK,
                    fallbackUri = null,
                    targetPackage = TaobaoDeepLinkLauncher.DOUYIN_PACKAGE,
                    allowImplicitFallback = true,
                    fallbackBroadcastAction = ACTION_LAUNCH_DOUYIN,
                    requestCode = 305
                )
        }

        internal fun createOpenAppPendingIntent(context: Context): PendingIntent {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            return PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        internal fun updateAppWidgetWithSnapshot(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            snapshot: WidgetSnapshot,
            pendingCount: Int,
            isCompact: Boolean = false
        ) {
            val brandIcons = getCachedBrandIcons(context, snapshot.useOriginalBrandIcons)
            val views = if (isCompact) {
                buildCompactWidgetRemoteViews(
                    context = context,
                    appWidgetId = appWidgetId,
                    snapshot = snapshot,
                    pendingCount = pendingCount,
                    brandIcons = brandIcons
                )
            } else {
                buildStandardWidgetRemoteViews(
                    context = context,
                    appWidgetId = appWidgetId,
                    snapshot = snapshot,
                    pendingCount = pendingCount,
                    brandIcons = brandIcons
                )
            }
            appWidgetManager.updateAppWidget(appWidgetId, views)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                @Suppress("DEPRECATION")
                appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetId, R.id.widget_list_view)
            }
        }

        internal fun updateShortcutWidgetWithSnapshot(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            snapshot: WidgetSnapshot,
            options: Bundle? = null
        ) {
            val brandIcons = getCachedBrandIcons(context, snapshot.useOriginalBrandIcons)
            val resolvedOptions = options ?: appWidgetManager.getAppWidgetOptions(appWidgetId)
            val widgetWidthDp = resolvedOptions?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
            val views = buildShortcutWidgetRemoteViews(
                context = context,
                snapshot = snapshot,
                brandIcons = brandIcons,
                widgetWidthDp = widgetWidthDp
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun buildShortcutWidgetRemoteViews(
            context: Context,
            snapshot: WidgetSnapshot,
            brandIcons: WidgetBrandIconCache,
            widgetWidthDp: Int
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_pickup_shortcut_bar)
            val openAppPendingIntent = createOpenAppPendingIntent(context)
            views.setOnClickPendingIntent(android.R.id.background, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_shortcut_empty, openAppPendingIntent)

            val orderedEnabledTypes = snapshot.enabledIdentityTypes()
            val slotPairs = listOf(
                R.id.widget_shortcut_slot_0 to R.id.widget_shortcut_icon_0,
                R.id.widget_shortcut_slot_1 to R.id.widget_shortcut_icon_1,
                R.id.widget_shortcut_slot_2 to R.id.widget_shortcut_icon_2,
                R.id.widget_shortcut_slot_3 to R.id.widget_shortcut_icon_3,
                R.id.widget_shortcut_slot_4 to R.id.widget_shortcut_icon_4,
                R.id.widget_shortcut_slot_5 to R.id.widget_shortcut_icon_5,
                R.id.widget_shortcut_slot_6 to R.id.widget_shortcut_icon_6
            )

            val layoutSpec = resolveShortcutBarLayout(
                enabledCount = orderedEnabledTypes.size,
                widgetWidthDp = widgetWidthDp
            )
            val density = context.resources.displayMetrics.density
            val hPadPx = (layoutSpec.horizontalPaddingDp * density).toInt()
            val vPadPx = (6f * density).toInt()
            views.setViewPadding(android.R.id.background, hPadPx, vPadPx, hPadPx, vPadPx)

            if (orderedEnabledTypes.isEmpty()) {
                for ((slotId, _) in slotPairs) {
                    views.setViewVisibility(slotId, View.GONE)
                }
                views.setViewVisibility(R.id.widget_shortcut_empty, View.VISIBLE)
                val emptyText = if (widgetWidthDp in 1..184) "开启快捷入口" else "前往设置开启快捷入口"
                views.setTextViewText(R.id.widget_shortcut_empty, emptyText)
                views.setTextViewTextSize(R.id.widget_shortcut_empty, TypedValue.COMPLEX_UNIT_DIP, 12.5f)
                return views
            }

            views.setViewVisibility(R.id.widget_shortcut_empty, View.GONE)

            for (index in slotPairs.indices) {
                val (slotId, iconId) = slotPairs[index]
                val type = orderedEnabledTypes.getOrNull(index)
                if (type == null) {
                    views.setViewVisibility(slotId, View.GONE)
                    continue
                }
                val (bitmap, pendingIntent) = resolveShortcutBinding(context, type, brandIcons)
                views.setViewVisibility(slotId, View.VISIBLE)
                views.setOnClickPendingIntent(slotId, openAppPendingIntent)
                views.setImageViewBitmap(iconId, bitmap)
                views.setOnClickPendingIntent(iconId, pendingIntent)
                views.setContentDescription(iconId, type.title)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setViewPadding(iconId, 0, 0, 0, 0)
                    views.setViewLayoutWidth(iconId, layoutSpec.iconSizeDp, TypedValue.COMPLEX_UNIT_DIP)
                    views.setViewLayoutHeight(iconId, layoutSpec.iconSizeDp, TypedValue.COMPLEX_UNIT_DIP)
                }
            }

            return views
        }

        private fun buildStandardWidgetRemoteViews(
            context: Context,
            appWidgetId: Int,
            snapshot: WidgetSnapshot,
            pendingCount: Int,
            brandIcons: WidgetBrandIconCache
        ): RemoteViews {
            val rows = snapshot.rows
            val views = RemoteViews(context.packageName, R.layout.widget_pickup_code)

            val orderedEnabledTypes = snapshot.enabledIdentityTypes()
            val enabledShortcutCount = orderedEnabledTypes.size

            views.setTextViewText(R.id.widget_title, boldWidgetText("取件码"))
            views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_DIP, 17f)
            val pendingLabel = if (enabledShortcutCount >= 4) "$pendingCount 件" else "待取 $pendingCount 件"
            views.setTextViewText(R.id.widget_pending_count, boldWidgetText(pendingLabel))
            views.setTextViewTextSize(R.id.widget_pending_count, TypedValue.COMPLEX_UNIT_DIP, 12f)
            views.setViewVisibility(
                R.id.widget_pending_count,
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && enabledShortcutCount >= 4) {
                    View.GONE
                } else {
                    View.VISIBLE
                }
            )
            views.setTextViewTextSize(R.id.widget_empty_view, TypedValue.COMPLEX_UNIT_DIP, 13f)

            val openAppPendingIntent = createOpenAppPendingIntent(context)
            views.setOnClickPendingIntent(android.R.id.background, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_header_bar, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_header_title_area, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_list_container, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_empty_view, openAppPendingIntent)

            val (iconSizeDp, iconGapDp, firstGapDp) = resolveWidgetShortcutLayout(enabledShortcutCount)
            var isFirstVisibleShortcut = true

            val shortcutSlotIds = listOf(
                R.id.widget_btn_cainiao_app,
                R.id.widget_btn_cainiao,
                R.id.widget_btn_taobao,
                R.id.widget_btn_pdd,
                R.id.widget_btn_jd,
                R.id.widget_btn_jd_order,
                R.id.widget_btn_douyin
            )
            for (slotIndex in shortcutSlotIds.indices) {
                val viewId = shortcutSlotIds[slotIndex]
                val type = orderedEnabledTypes.getOrNull(slotIndex)
                if (type == null) {
                    views.setViewVisibility(viewId, View.GONE)
                    continue
                }
                val (bitmap, pendingIntent) = resolveShortcutBinding(context, type, brandIcons)
                views.setViewVisibility(viewId, View.VISIBLE)
                views.setImageViewBitmap(viewId, bitmap)
                views.setOnClickPendingIntent(viewId, pendingIntent)
                views.setContentDescription(viewId, type.title)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    views.setViewLayoutWidth(viewId, iconSizeDp, TypedValue.COMPLEX_UNIT_DIP)
                    views.setViewLayoutHeight(viewId, iconSizeDp, TypedValue.COMPLEX_UNIT_DIP)
                    val marginStart = if (isFirstVisibleShortcut) firstGapDp else iconGapDp
                    views.setViewLayoutMargin(
                        viewId,
                        RemoteViews.MARGIN_START,
                        marginStart,
                        TypedValue.COMPLEX_UNIT_DIP
                    )
                }
                isFirstVisibleShortcut = false
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val itemsBuilder = RemoteViews.RemoteCollectionItems.Builder()
                    .setHasStableIds(true)
                    .setViewTypeCount(WidgetRowPosition.entries.size)
                for (row in rows) {
                    itemsBuilder.addItem(row.stableCollectionId, buildWidgetItemRemoteViews(context, row))
                }
                views.setRemoteAdapter(R.id.widget_list_view, itemsBuilder.build())
                views.setViewVisibility(
                    R.id.widget_list_view,
                    if (rows.isEmpty()) View.GONE else View.VISIBLE
                )
                views.setViewVisibility(
                    R.id.widget_empty_view,
                    if (rows.isEmpty()) View.VISIBLE else View.GONE
                )
            } else {
                val serviceIntent = Intent(context, PickupWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    putExtra(EXTRA_WIDGET_COMPACT, false)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
                @Suppress("DEPRECATION")
                views.setRemoteAdapter(R.id.widget_list_view, serviceIntent)
                views.setEmptyView(R.id.widget_list_view, R.id.widget_empty_view)
            }

            val itemClickIntent = Intent(context, PickupWidgetProvider::class.java).apply {
                action = ACTION_ITEM_CLICK
            }
            val itemClickPendingIntent = PendingIntent.getBroadcast(
                context,
                200,
                itemClickIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            views.setPendingIntentTemplate(R.id.widget_list_view, itemClickPendingIntent)

            return views
        }

        private fun buildCompactWidgetRemoteViews(
            context: Context,
            appWidgetId: Int,
            snapshot: WidgetSnapshot,
            pendingCount: Int,
            brandIcons: WidgetBrandIconCache
        ): RemoteViews {
            val rows = snapshot.rows
            val views = RemoteViews(context.packageName, R.layout.widget_pickup_code_compact)

            // 4×2 左栏统计文案（遵循 Apple HIG >= 11dp 最小可读字阶与等宽数字）
            views.setTextViewText(R.id.widget_title, boldWidgetText("取件码"))
            views.setTextViewTextSize(R.id.widget_title, TypedValue.COMPLEX_UNIT_DIP, 13f)
            views.setTextViewText(R.id.widget_pending_count, boldWidgetText(pendingCount.toString()))
            views.setTextViewTextSize(
                R.id.widget_pending_count,
                TypedValue.COMPLEX_UNIT_DIP,
                when {
                    pendingCount >= 100 -> 15f
                    pendingCount >= 10 -> 17f
                    else -> 19f
                }
            )
            val unitLabel = if (pendingCount >= 100) "件" else "件待取"
            views.setTextViewText(R.id.widget_pending_unit, boldWidgetText(unitLabel))
            views.setTextViewTextSize(R.id.widget_pending_unit, TypedValue.COMPLEX_UNIT_DIP, 11f)
            views.setTextViewTextSize(R.id.widget_empty_view, TypedValue.COMPLEX_UNIT_DIP, 12.5f)

            val openAppPendingIntent = createOpenAppPendingIntent(context)
            views.setOnClickPendingIntent(android.R.id.background, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_sidebar_panel, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_header_title_area, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_list_container, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_empty_view, openAppPendingIntent)

            // 4×2 左栏底部品牌快捷入口：严格最多 2 列（2×1 / 2×2 / 2×3），绝不挤占右侧取件码宽度
            val orderedEnabledTypes = snapshot.enabledIdentityTypes()
            val rowConfigs = listOf(
                R.id.widget_shortcut_row1 to listOf(R.id.widget_slot_0, R.id.widget_slot_1),
                R.id.widget_shortcut_row2 to listOf(R.id.widget_slot_2, R.id.widget_slot_3),
                R.id.widget_shortcut_row3 to listOf(R.id.widget_slot_4, R.id.widget_slot_5),
                R.id.widget_shortcut_row4 to listOf(R.id.widget_slot_6, R.id.widget_slot_7)
            )
            if (orderedEnabledTypes.isEmpty()) {
                views.setViewVisibility(R.id.widget_shortcut_grid, View.GONE)
            } else {
                views.setViewVisibility(R.id.widget_shortcut_grid, View.VISIBLE)
                val gridSpec = resolveCompactSidebarGrid(orderedEnabledTypes.size)
                for (rowIndex in rowConfigs.indices) {
                    val (rowViewId, slotIds) = rowConfigs[rowIndex]
                    val rowStart = rowIndex * gridSpec.columnsPerRow
                    val rowTypes = orderedEnabledTypes.drop(rowStart).take(gridSpec.columnsPerRow)
                    if (rowTypes.isEmpty()) {
                        views.setViewVisibility(rowViewId, View.GONE)
                        continue
                    }
                    views.setViewVisibility(rowViewId, View.VISIBLE)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && rowIndex > 0) {
                        views.setViewLayoutMargin(
                            rowViewId,
                            RemoteViews.MARGIN_TOP,
                            gridSpec.verticalGapDp,
                            TypedValue.COMPLEX_UNIT_DIP
                        )
                    }
                    for (colIndex in slotIds.indices) {
                        val slotViewId = slotIds[colIndex]
                        val type = rowTypes.getOrNull(colIndex)
                        if (type == null) {
                            views.setViewVisibility(slotViewId, View.GONE)
                            continue
                        }
                        val (bitmap, pendingIntent) = resolveShortcutBinding(context, type, brandIcons)
                        views.setViewVisibility(slotViewId, View.VISIBLE)
                        views.setImageViewBitmap(slotViewId, bitmap)
                        views.setOnClickPendingIntent(slotViewId, pendingIntent)
                        views.setContentDescription(slotViewId, type.title)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            views.setViewLayoutWidth(slotViewId, gridSpec.iconSizeDp, TypedValue.COMPLEX_UNIT_DIP)
                            views.setViewLayoutHeight(slotViewId, gridSpec.iconSizeDp, TypedValue.COMPLEX_UNIT_DIP)
                            if (colIndex > 0) {
                                views.setViewLayoutMargin(
                                    slotViewId,
                                    RemoteViews.MARGIN_START,
                                    gridSpec.horizontalGapDp,
                                    TypedValue.COMPLEX_UNIT_DIP
                                )
                            }
                        }
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val itemsBuilder = RemoteViews.RemoteCollectionItems.Builder()
                    .setHasStableIds(true)
                    .setViewTypeCount(WidgetRowPosition.entries.size)
                for (row in rows) {
                    itemsBuilder.addItem(row.stableCollectionId, buildCompactWidgetItemRemoteViews(context, row))
                }
                views.setRemoteAdapter(R.id.widget_list_view, itemsBuilder.build())
                views.setViewVisibility(
                    R.id.widget_list_view,
                    if (rows.isEmpty()) View.GONE else View.VISIBLE
                )
                views.setViewVisibility(
                    R.id.widget_empty_view,
                    if (rows.isEmpty()) View.VISIBLE else View.GONE
                )
            } else {
                val serviceIntent = Intent(context, PickupWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    putExtra(EXTRA_WIDGET_COMPACT, true)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
                @Suppress("DEPRECATION")
                views.setRemoteAdapter(R.id.widget_list_view, serviceIntent)
                views.setEmptyView(R.id.widget_list_view, R.id.widget_empty_view)
            }

            val itemClickIntent = Intent(context, PickupWidgetProvider::class.java).apply {
                action = ACTION_ITEM_CLICK
            }
            val itemClickPendingIntent = PendingIntent.getBroadcast(
                context,
                201,
                itemClickIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            views.setPendingIntentTemplate(R.id.widget_list_view, itemClickPendingIntent)

            return views
        }

        /**
         * 4×4 顶栏按当前启用的身份码入口数量返回自适应 (图标尺寸dp, 图标间距dp, 首图标左间距dp)
         */
        internal fun resolveWidgetShortcutLayout(enabledCount: Int): Triple<Float, Float, Float> =
            when {
                enabledCount >= 7 -> Triple(22f, 3f, 5f)
                enabledCount == 6 -> Triple(25f, 4f, 6f)
                enabledCount == 5 -> Triple(28f, 6f, 6f)
                enabledCount == 4 -> Triple(32f, 9f, 8f)
                else -> Triple(36f, 12f, 8f)
            }

        /**
         * 4×2 左栏（内容宽 62dp、内高 122dp+）最多 2 列品牌快捷入口自适应规格：
         * - 1~2 枚：2×1（28dp，横距 6dp）
         * - 3~4 枚：2×2（26dp，横距 6dp / 纵距 6dp）
         * - 5~6 枚：2×3（22dp，横距 6dp / 纵距 4.5dp，总高 75dp 零裁切）
         * - 7 枚：2×4（17dp，横距 6dp / 纵距 2.5dp，总高 75.5dp 零裁切）
         */
        internal fun resolveCompactSidebarGrid(enabledCount: Int): SplitSidebarGridSpec =
            when {
                enabledCount <= 2 -> SplitSidebarGridSpec(
                    columnsPerRow = 2,
                    iconSizeDp = 28f,
                    horizontalGapDp = 6f,
                    verticalGapDp = 0f
                )
                enabledCount <= 4 -> SplitSidebarGridSpec(
                    columnsPerRow = 2,
                    iconSizeDp = 26f,
                    horizontalGapDp = 6f,
                    verticalGapDp = 6f
                )
                enabledCount <= 6 -> SplitSidebarGridSpec(
                    columnsPerRow = 2,
                    iconSizeDp = 22f,
                    horizontalGapDp = 6f,
                    verticalGapDp = 4.5f
                )
                else -> SplitSidebarGridSpec(
                    columnsPerRow = 2,
                    iconSizeDp = 17f,
                    horizontalGapDp = 6f,
                    verticalGapDp = 2.5f
                )
            }

        /**
         * 4×1 快捷跳转栏（支持横向缩放至 2×1 / 3×1）自适应图标尺寸与外边距（dp）：
         * - 4×1（>=255dp）：左右内边距 10dp，1~4 枚 42dp / 5 枚 40dp / 6 枚 38dp / 7 枚 34dp
         * - 3×1（185~254dp）：左右内边距 8dp，按可用净宽自动微缩避免拥挤
         * - 2×1（<185dp）：左右内边距 6dp，2 枚保持 42dp、3~7 枚按净宽自适应零裁切
         */
        internal fun resolveShortcutBarLayout(
            enabledCount: Int,
            widgetWidthDp: Int = 296
        ): ShortcutBarLayoutSpec {
            val safeWidth = if (widgetWidthDp > 0) widgetWidthDp.toFloat() else 296f
            val horizontalPaddingDp = when {
                safeWidth < 185f -> 6f
                safeWidth < 255f -> 8f
                else -> 10f
            }
            val count = enabledCount.coerceAtLeast(1)
            val baseCap = when {
                count >= 7 -> 34f
                count == 6 -> 38f
                count == 5 -> 40f
                else -> 42f
            }
            val innerWidth = (safeWidth - horizontalPaddingDp * 2f).coerceAtLeast(48f)
            val minGapDp = if (count >= 5) 4f else 6f
            val maxFitPerIcon = (innerWidth - minGapDp * (count - 1)) / count
            val hardSlotMax = (innerWidth / count).coerceAtLeast(12f)
            val iconSizeDp = minOf(baseCap, maxFitPerIcon)
                .coerceAtLeast(minOf(18f, hardSlotMax))
                .coerceAtMost(42f)
            return ShortcutBarLayoutSpec(
                iconSizeDp = iconSizeDp,
                horizontalPaddingDp = horizontalPaddingDp
            )
        }

        private fun createDirectPackageLaunchOrFallbackPendingIntent(
            context: Context,
            targetPackage: String,
            fallbackBroadcastAction: String,
            requestCode: Int
        ): PendingIntent {
            val launchIntent = try {
                context.packageManager.getLaunchIntentForPackage(targetPackage)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } catch (_: Exception) {
                null
            }
            if (launchIntent != null) {
                return PendingIntent.getActivity(
                    context,
                    requestCode,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

            val broadcastIntent = Intent(context, PickupWidgetProvider::class.java).apply {
                action = fallbackBroadcastAction
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                broadcastIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun createDirectLaunchOrFallbackPendingIntent(
            context: Context,
            primaryUri: String,
            fallbackUri: String?,
            targetPackage: String,
            allowImplicitFallback: Boolean,
            fallbackBroadcastAction: String,
            requestCode: Int
        ): PendingIntent {
            val pm = context.packageManager
            val candidates = listOfNotNull(primaryUri, fallbackUri)
            for (uri in candidates) {
                val intent = TaobaoDeepLinkLauncher.buildDeepLinkIntent(
                    uriString = uri,
                    targetPackage = targetPackage
                )
                if (intent.resolveActivity(pm) != null) {
                    return PendingIntent.getActivity(
                        context,
                        requestCode,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }
            }
            if (allowImplicitFallback) {
                val implicitIntent = TaobaoDeepLinkLauncher.buildDeepLinkIntent(
                    uriString = primaryUri,
                    targetPackage = null
                )
                if (implicitIntent.resolveActivity(pm) != null) {
                    return PendingIntent.getActivity(
                        context,
                        requestCode,
                        implicitIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }
            }

            // 未安装目标 App 时通过广播弹出轻提示
            val broadcastIntent = Intent(context, PickupWidgetProvider::class.java).apply {
                action = fallbackBroadcastAction
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                broadcastIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        /**
         * 当本地取件码数据发生变化时，异步刷新所有桌面小组件（避免在主线程阻塞 120Hz 渲染）
         */
        fun notifyWidgetDataChanged(context: Context) {
            val appContext = context.applicationContext
            widgetRefreshScope.launch {
                notifyWidgetDataChangedSync(appContext)
            }
        }

        /**
         * 在后台线程同步刷新所有桌面小组件（串行化防乱序回写，且始终以最新快照计数为准保证顶栏与列表原子一致）
         */
        fun notifyWidgetDataChangedSync(context: Context) {
            try {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext)
                val standardComponent = ComponentName(appContext, PickupWidgetProvider::class.java)
                val compactComponent = ComponentName(appContext, PickupWidgetCompactProvider::class.java)
                val shortcutComponent = ComponentName(appContext, PickupWidgetShortcutProvider::class.java)
                val standardIds = manager.getAppWidgetIds(standardComponent) ?: intArrayOf()
                val compactIds = manager.getAppWidgetIds(compactComponent) ?: intArrayOf()
                val shortcutIds = manager.getAppWidgetIds(shortcutComponent) ?: intArrayOf()
                if (standardIds.isNotEmpty() || compactIds.isNotEmpty() || shortcutIds.isNotEmpty()) {
                    runBlocking(Dispatchers.IO) {
                        widgetUpdateMutex.withLock {
                            val snapshot = loadWidgetSnapshot(appContext)
                            val count = snapshot.totalPendingCount
                            for (id in standardIds) {
                                updateAppWidgetWithSnapshot(
                                    context = appContext,
                                    appWidgetManager = manager,
                                    appWidgetId = id,
                                    snapshot = snapshot,
                                    pendingCount = count
                                )
                            }
                            for (id in compactIds) {
                                updateAppWidgetWithSnapshot(
                                    context = appContext,
                                    appWidgetManager = manager,
                                    appWidgetId = id,
                                    snapshot = snapshot,
                                    pendingCount = count,
                                    isCompact = true
                                )
                            }
                            for (id in shortcutIds) {
                                updateShortcutWidgetWithSnapshot(
                                    context = appContext,
                                    appWidgetManager = manager,
                                    appWidgetId = id,
                                    snapshot = snapshot,
                                    options = manager.getAppWidgetOptions(id)
                                )
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }
    }
}
