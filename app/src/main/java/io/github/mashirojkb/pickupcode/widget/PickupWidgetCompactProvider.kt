package io.github.mashirojkb.pickupcode.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

/**
 * 4×2 左右分栏紧凑桌面小组件 Provider（Apple HIG Medium Split-View）：
 * - 严格锁定 4×2 尺寸（targetCellWidth=4, targetCellHeight=2, minWidth=296dp, minHeight=110dp, resizeMode=none）；
 * - 复用 PickupWidgetProvider 的统一左右分栏与同快递房合并渲染管线（isCompact = true），
 *   左栏严格最多 2 列品牌快捷入口，右栏同快递房合并为 14dp 同心 Inset Grouped 卡片，与 4×4 及主应用实时双向同步。
 */
class PickupWidgetCompactProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        PickupWidgetProvider.widgetRefreshScope.launch {
            try {
                PickupWidgetProvider.widgetUpdateMutex.withLock {
                    val snapshot = loadWidgetSnapshot(appContext)
                    for (appWidgetId in appWidgetIds) {
                        PickupWidgetProvider.updateAppWidgetWithSnapshot(
                            context = appContext,
                            appWidgetManager = appWidgetManager,
                            appWidgetId = appWidgetId,
                            snapshot = snapshot,
                            pendingCount = snapshot.totalPendingCount,
                            isCompact = true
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
        PickupWidgetProvider.widgetRefreshScope.launch {
            try {
                PickupWidgetProvider.widgetUpdateMutex.withLock {
                    val snapshot = loadWidgetSnapshot(appContext)
                    PickupWidgetProvider.updateAppWidgetWithSnapshot(
                        context = appContext,
                        appWidgetManager = appWidgetManager,
                        appWidgetId = appWidgetId,
                        snapshot = snapshot,
                        pendingCount = snapshot.totalPendingCount,
                        isCompact = true
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
