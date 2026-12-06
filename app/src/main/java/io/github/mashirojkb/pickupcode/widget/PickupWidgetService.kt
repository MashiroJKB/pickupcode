package io.github.mashirojkb.pickupcode.widget

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.os.Build
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.core.content.ContextCompat
import io.github.mashirojkb.pickupcode.PickupApplication
import io.github.mashirojkb.pickupcode.R
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext

internal enum class WidgetRowPosition {
    SINGLE,
    GROUP_TOP,
    GROUP_MIDDLE,
    GROUP_BOTTOM
}

/**
 * 与主界面 Color.kt `stationAccentColor` 完全一致的 8 组快递房色板索引：
 * 0 = 待分类琥珀黄；1..7 = 蓝/绿/橙/靛/青/紫/红循环映射
 */
internal fun resolveWidgetStationColorBucket(badgeOrStationNumber: Int): Int {
    if (badgeOrStationNumber <= 0) return 0
    return (badgeOrStationNumber - 1) % 7 + 1
}

internal data class WidgetDisplayRow(
    val id: Long,
    val stationHeaderText: String,
    val code: String,
    val productName: String,
    val groupCount: Int = 1,
    val position: WidgetRowPosition = WidgetRowPosition.SINGLE,
    val colorBucket: Int = 1
) {
    val stableCollectionId: Long
        get() = (id shl 5) or ((colorBucket and 0x7).toLong() shl 2) or position.ordinal.toLong()
}

internal data class WidgetSnapshot(
    val totalPendingCount: Int,
    val rows: List<WidgetDisplayRow>,
    val showCainiaoApp: Boolean = true,
    val showCainiao: Boolean = false,
    val showTaobao: Boolean = true,
    val showPinduoduo: Boolean = true,
    val showJd: Boolean = true,
    val showDouyin: Boolean = true,
    val identityCodeOrder: List<IdentityCodeType> = IdentityCodeType.entries
) {
    fun enabledIdentityTypes(): List<IdentityCodeType> =
        SettingsDataStore.normalizeIdentityCodeOrder(identityCodeOrder).filter { type ->
            when (type) {
                IdentityCodeType.CAINIAO_APP -> showCainiaoApp
                IdentityCodeType.CAINIAO -> showCainiao
                IdentityCodeType.TAOBAO -> showTaobao
                IdentityCodeType.PINDUODUO -> showPinduoduo
                IdentityCodeType.JD -> showJd
                IdentityCodeType.DOUYIN -> showDouyin
            }
        }
}

private const val MAX_WIDGET_ROWS = 100

/**
 * 将按快递房分好组的待取包裹转换为桌面小组件无缝合并卡片行列表：
 * - 单件快递房使用 SINGLE（四角圆角独立卡）
 * - 多件快递房首行使用 GROUP_TOP（展示快递房标题与件数徽章 + 首条取件码）
 * - 中间行使用 GROUP_MIDDLE，末行使用 GROUP_BOTTOM（底部圆角封口）
 * - 若命中 maxRows 截断上限，自动将最后一条可见行收敛为 SINGLE 或 GROUP_BOTTOM 避免开底
 */
internal fun buildGroupedWidgetRows(
    groupedStations: List<Pair<String, List<PickupItemEntity>>>,
    maxRows: Int = MAX_WIDGET_ROWS,
    colorKeyResolver: (PickupItemEntity) -> Int = { it.stationNumber }
): List<WidgetDisplayRow> {
    if (maxRows <= 0) return emptyList()
    val result = mutableListOf<WidgetDisplayRow>()
    for ((stationLabel, sortedItems) in groupedStations) {
        if (sortedItems.isEmpty()) continue
        val remaining = maxRows - result.size
        if (remaining <= 0) break

        val totalGroupCount = sortedItems.size
        val visibleItems = if (sortedItems.size > remaining) {
            sortedItems.take(remaining)
        } else {
            sortedItems
        }
        val visibleCount = visibleItems.size
        val groupColorBucket = resolveWidgetStationColorBucket(colorKeyResolver(visibleItems.first()))
        for (index in visibleItems.indices) {
            val item = visibleItems[index]
            val position = when {
                visibleCount == 1 -> WidgetRowPosition.SINGLE
                index == 0 -> WidgetRowPosition.GROUP_TOP
                index == visibleCount - 1 -> WidgetRowPosition.GROUP_BOTTOM
                else -> WidgetRowPosition.GROUP_MIDDLE
            }
            result.add(
                WidgetDisplayRow(
                    id = item.id,
                    stationHeaderText = stationLabel,
                    code = item.code,
                    productName = item.productName,
                    groupCount = totalGroupCount,
                    position = position,
                    colorBucket = groupColorBucket
                )
            )
        }
    }
    return result
}

internal suspend fun loadWidgetSnapshot(context: Context): WidgetSnapshot =
    withContext(Dispatchers.IO) {
        val app = context.applicationContext as? PickupApplication
            ?: return@withContext WidgetSnapshot(0, emptyList())
        try {
            val allItems = app.repository.allItemsFlow.first().filter { !it.isPickedUp }
            val totalCount = allItems.size
            val settings = app.repository.settingsFlow.first()
            val rulesByNum = settings.stationRules.associateBy { it.stationNumber }
            val orderMap = settings.stationRules.mapIndexed { idx, r -> r.stationNumber to idx }.toMap()

            val sortedGroups = allItems
                .groupBy { it.stationNumber }
                .entries
                .sortedBy { (stationNum, _) ->
                    if (stationNum == 0) -1
                    else orderMap[stationNum] ?: (1000 + stationNum)
                }
                .map { (stationNum, groupItems) ->
                    val rule = rulesByNum[stationNum]
                    val stationLabel = if (stationNum > 0) {
                        rule?.displayName ?: "${stationNum}号快递房"
                    } else {
                        "待分类快递房"
                    }
                    stationLabel to PickupItemEntity.sortItems(
                        items = groupItems,
                        sortMode = settings.pickupSortMode
                    )
                }

            val rows = buildGroupedWidgetRows(
                groupedStations = sortedGroups,
                maxRows = MAX_WIDGET_ROWS,
                colorKeyResolver = { item ->
                    if (item.stationNumber > 0) item.stationNumber else 0
                }
            )
            WidgetSnapshot(
                totalPendingCount = totalCount,
                rows = rows,
                showCainiaoApp = settings.showCainiaoAppIdentityBanner,
                showCainiao = settings.showCainiaoIdentityBanner,
                showTaobao = settings.showTaobaoIdentityBanner,
                showPinduoduo = settings.showPinduoduoIdentityBanner,
                showJd = settings.showJdIdentityBanner,
                showDouyin = settings.showDouyinIdentityBanner,
                identityCodeOrder = settings.identityCodeOrder
            )
        } catch (_: Exception) {
            WidgetSnapshot(0, emptyList())
        }
    }

/**
 * 为桌面小组件 RemoteViews 文本施加跨进程可序列化的 StyleSpan(Typeface.BOLD)：
 * 搭配 XML `textFontWeight` 双重保障，确保在各厂商桌面与第三方系统自定义字体下仍与 APP 主界面加粗视觉一致。
 */
internal fun boldWidgetText(text: String): CharSequence {
    if (text.isEmpty()) return text
    return SpannableString(text).apply {
        setSpan(StyleSpan(Typeface.BOLD), 0, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
}

internal fun buildWidgetItemRemoteViews(
    context: Context,
    row: WidgetDisplayRow
): RemoteViews {
    val layoutRes = when (row.position) {
        WidgetRowPosition.SINGLE -> R.layout.widget_pickup_item
        WidgetRowPosition.GROUP_TOP -> R.layout.widget_pickup_item_group_top
        WidgetRowPosition.GROUP_MIDDLE -> R.layout.widget_pickup_item_group_middle
        WidgetRowPosition.GROUP_BOTTOM -> R.layout.widget_pickup_item_group_bottom
    }
    val views = RemoteViews(context.packageName, layoutRes)
    val bucket = row.colorBucket.coerceIn(0, 7)

    // 1:1 复刻 APP 主界面 StationGroupCard 的双层嵌套液态玻璃（三段微染外卡 + 左微染右纯白磨砂内卡）
    when (row.position) {
        WidgetRowPosition.SINGLE -> {
            views.setInt(R.id.widget_item_card_container, "setBackgroundResource", widgetSingleBgRes(bucket))
        }
        WidgetRowPosition.GROUP_TOP -> {
            views.setInt(R.id.widget_item_root, "setBackgroundResource", widgetGroupTopBgRes(bucket))
        }
        WidgetRowPosition.GROUP_MIDDLE -> {
            views.setInt(R.id.widget_item_root, "setBackgroundResource", widgetGroupMiddleBgRes(bucket))
        }
        WidgetRowPosition.GROUP_BOTTOM -> {
            views.setInt(R.id.widget_item_card_container, "setBackgroundResource", widgetGroupBottomBgRes(bucket))
        }
    }
    views.setInt(R.id.widget_item_inner_card, "setBackgroundResource", widgetInnerItemBgRes(bucket))

    if (row.position == WidgetRowPosition.SINGLE || row.position == WidgetRowPosition.GROUP_TOP) {
        val countPillBgRes = widgetCountPillBgRes(bucket)
        val countPillTextColorRes = widgetCountPillTextColorRes(bucket)

        views.setInt(R.id.widget_item_group_count, "setBackgroundResource", countPillBgRes)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColor(R.id.widget_item_group_count, "setTextColor", countPillTextColorRes)
        } else {
            views.setTextColor(R.id.widget_item_group_count, ContextCompat.getColor(context, countPillTextColorRes))
        }

        // 与 APP 主界面 StationGroupCard 统一：高对比主文字色 + 加粗快递房名称，由右侧彩色胶囊承载色标
        views.setTextViewText(R.id.widget_item_station, boldWidgetText(row.stationHeaderText))
        views.setTextViewTextSize(R.id.widget_item_station, TypedValue.COMPLEX_UNIT_DIP, 13f)
        views.setTextViewText(R.id.widget_item_group_count, boldWidgetText("${row.groupCount} 件"))
        views.setTextViewTextSize(R.id.widget_item_group_count, TypedValue.COMPLEX_UNIT_DIP, 11f)
    }

    val codeFontSizeDp = when {
        row.code.length >= 14 -> 14.5f
        row.code.length >= 11 -> 16f
        else -> 17.5f
    }
    views.setTextViewText(R.id.widget_item_code, boldWidgetText(row.code))
    views.setTextViewTextSize(R.id.widget_item_code, TypedValue.COMPLEX_UNIT_DIP, codeFontSizeDp)
    views.setTextViewText(R.id.widget_item_btn_done, boldWidgetText("已取"))
    views.setTextViewTextSize(R.id.widget_item_btn_done, TypedValue.COMPLEX_UNIT_DIP, 11f)

    if (row.productName.isNotBlank()) {
        views.setTextViewText(R.id.widget_item_product, row.productName.trim())
        views.setTextViewTextSize(R.id.widget_item_product, TypedValue.COMPLEX_UNIT_DIP, 11f)
        views.setViewVisibility(R.id.widget_item_product, View.VISIBLE)
    } else {
        views.setViewVisibility(R.id.widget_item_product, View.GONE)
    }

    // 点击整行打开主应用
    val openFillIn = Intent().apply {
        putExtra(PickupWidgetProvider.EXTRA_ITEM_ID, row.id)
        putExtra(PickupWidgetProvider.EXTRA_MARK_DONE, false)
    }
    views.setOnClickFillInIntent(R.id.widget_item_root, openFillIn)

    // 点击右侧「已取」按钮直接在桌面完成取件
    val doneFillIn = Intent().apply {
        putExtra(PickupWidgetProvider.EXTRA_ITEM_ID, row.id)
        putExtra(PickupWidgetProvider.EXTRA_MARK_DONE, true)
    }
    views.setOnClickFillInIntent(R.id.widget_item_btn_done, doneFillIn)

    return views
}

private fun widgetSingleBgRes(bucket: Int): Int = when (bucket) {
    0 -> R.drawable.widget_row_bg_c0
    1 -> R.drawable.widget_row_bg_c1
    2 -> R.drawable.widget_row_bg_c2
    3 -> R.drawable.widget_row_bg_c3
    4 -> R.drawable.widget_row_bg_c4
    5 -> R.drawable.widget_row_bg_c5
    6 -> R.drawable.widget_row_bg_c6
    else -> R.drawable.widget_row_bg_c7
}

private fun widgetGroupTopBgRes(bucket: Int): Int = when (bucket) {
    0 -> R.drawable.widget_group_top_bg_c0
    1 -> R.drawable.widget_group_top_bg_c1
    2 -> R.drawable.widget_group_top_bg_c2
    3 -> R.drawable.widget_group_top_bg_c3
    4 -> R.drawable.widget_group_top_bg_c4
    5 -> R.drawable.widget_group_top_bg_c5
    6 -> R.drawable.widget_group_top_bg_c6
    else -> R.drawable.widget_group_top_bg_c7
}

private fun widgetGroupMiddleBgRes(bucket: Int): Int = when (bucket) {
    0 -> R.drawable.widget_group_middle_bg_c0
    1 -> R.drawable.widget_group_middle_bg_c1
    2 -> R.drawable.widget_group_middle_bg_c2
    3 -> R.drawable.widget_group_middle_bg_c3
    4 -> R.drawable.widget_group_middle_bg_c4
    5 -> R.drawable.widget_group_middle_bg_c5
    6 -> R.drawable.widget_group_middle_bg_c6
    else -> R.drawable.widget_group_middle_bg_c7
}

private fun widgetGroupBottomBgRes(bucket: Int): Int = when (bucket) {
    0 -> R.drawable.widget_group_bottom_bg_c0
    1 -> R.drawable.widget_group_bottom_bg_c1
    2 -> R.drawable.widget_group_bottom_bg_c2
    3 -> R.drawable.widget_group_bottom_bg_c3
    4 -> R.drawable.widget_group_bottom_bg_c4
    5 -> R.drawable.widget_group_bottom_bg_c5
    6 -> R.drawable.widget_group_bottom_bg_c6
    else -> R.drawable.widget_group_bottom_bg_c7
}

private fun widgetInnerItemBgRes(bucket: Int): Int = when (bucket) {
    0 -> R.drawable.widget_inner_item_bg_c0
    1 -> R.drawable.widget_inner_item_bg_c1
    2 -> R.drawable.widget_inner_item_bg_c2
    3 -> R.drawable.widget_inner_item_bg_c3
    4 -> R.drawable.widget_inner_item_bg_c4
    5 -> R.drawable.widget_inner_item_bg_c5
    6 -> R.drawable.widget_inner_item_bg_c6
    else -> R.drawable.widget_inner_item_bg_c7
}

private fun widgetCountPillTextColorRes(bucket: Int): Int = when (bucket) {
    0, 2, 3, 5 -> R.color.widget_pill_on_bright
    else -> android.R.color.white
}

private fun widgetCountPillBgRes(bucket: Int): Int = when (bucket) {
    0 -> R.drawable.widget_count_pill_bg_c0
    1 -> R.drawable.widget_count_pill_bg_c1
    2 -> R.drawable.widget_count_pill_bg_c2
    3 -> R.drawable.widget_count_pill_bg_c3
    4 -> R.drawable.widget_count_pill_bg_c4
    5 -> R.drawable.widget_count_pill_bg_c5
    6 -> R.drawable.widget_count_pill_bg_c6
    else -> R.drawable.widget_count_pill_bg_c7
}

class PickupWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return PickupRemoteViewsFactory(applicationContext)
    }
}

private class PickupRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var rows: List<WidgetDisplayRow> = emptyList()

    override fun onCreate() {
        loadData()
    }

    override fun onDataSetChanged() {
        loadData()
    }

    private fun loadData() {
        rows = runBlocking(Dispatchers.IO) {
            loadWidgetSnapshot(context).rows
        }
    }

    override fun onDestroy() {
        rows = emptyList()
    }

    override fun getCount(): Int = rows.size

    override fun getViewAt(position: Int): RemoteViews? {
        val row = rows.getOrNull(position) ?: return null
        return buildWidgetItemRemoteViews(context, row)
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = WidgetRowPosition.entries.size

    override fun getItemId(position: Int): Long =
        rows.getOrNull(position)?.stableCollectionId ?: position.toLong()

    override fun hasStableIds(): Boolean = true
}
