package io.github.mashirojkb.pickupcode.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.withLock

/**
 * 4×1 极简快捷跳转桌面小组件 Provider：
 * - 默认 4×1 尺寸，支持横向自由缩放至 2×1 / 3×1（minResizeWidth=110dp, resizeMode=horizontal），高度锁定单行；
 * - 仅保留用户在「身份码/取件码」设置中启用的平台跳转图标并实时同步排序，按当前宽度自适应图标大小与间距，点击空白区域打开主应用。
 */
class PickupWidgetShortcutProvider : AppWidgetProvider() {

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
                        PickupWidgetProvider.updateShortcutWidgetWithSnapshot(
                            context = appContext,
                            appWidgetManager = appWidgetManager,
                            appWidgetId = appWidgetId,
                            snapshot = snapshot,
                            options = appWidgetManager.getAppWidgetOptions(appWidgetId)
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
                    PickupWidgetProvider.updateShortcutWidgetWithSnapshot(
                        context = appContext,
                        appWidgetManager = appWidgetManager,
                        appWidgetId = appWidgetId,
                        snapshot = snapshot,
                        options = newOptions
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
