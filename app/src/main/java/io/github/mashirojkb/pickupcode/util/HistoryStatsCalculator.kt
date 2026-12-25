package io.github.mashirojkb.pickupcode.util

import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.StationRule
import java.util.Calendar
import java.util.TimeZone

/**
 * Phase 3.2：纯本地历史包裹月度统计与日历热力聚合引擎
 * - 基于 pickedUpAt（兜底 updatedAt / createdAt）按自然月聚合；
 * - 零联网零额外依赖，支持闰年 2 月、跨月翻阅、单日包裹明细与各快递房占比。
 */
data class HistoryMonthKey(
    val year: Int,
    val month: Int // 1..12
) {
    fun previous(): HistoryMonthKey {
        return if (month <= 1) HistoryMonthKey(year - 1, 12) else HistoryMonthKey(year, month - 1)
    }

    fun next(): HistoryMonthKey {
        return if (month >= 12) HistoryMonthKey(year + 1, 1) else HistoryMonthKey(year, month + 1)
    }

    fun daysInMonth(): Int {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /**
     * 当月 1 日在一周中的偏移量（0=周一, 1=周二, ..., 6=周日）
     */
    fun firstDayMondayOffset(timeZone: TimeZone = TimeZone.getDefault()): Int {
        val cal = Calendar.getInstance(timeZone).apply {
            clear()
            set(year, month - 1, 1)
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            Calendar.SUNDAY -> 6
            else -> 0
        }
    }

    operator fun compareTo(other: HistoryMonthKey): Int {
        if (year != other.year) return year.compareTo(other.year)
        return month.compareTo(other.month)
    }

    companion object {
        fun fromMillis(timestampMillis: Long, timeZone: TimeZone = TimeZone.getDefault()): HistoryMonthKey {
            val cal = Calendar.getInstance(timeZone).apply { timeInMillis = timestampMillis }
            return HistoryMonthKey(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1
            )
        }

        fun current(timeZone: TimeZone = TimeZone.getDefault()): HistoryMonthKey =
            fromMillis(System.currentTimeMillis(), timeZone)
    }
}

data class HistoryDayCell(
    val dayOfMonth: Int,
    val count: Int,
    val heatLevel: Int, // 0..4
    val items: List<PickupItemEntity>
)

data class HistoryStationStat(
    val stationNumber: Int,
    val displayName: String,
    val count: Int,
    val ratio: Float
)

data class HistoryMonthStats(
    val monthKey: HistoryMonthKey,
    val monthTotalCount: Int,
    val allTimeTotalCount: Int,
    val firstDayMondayOffset: Int,
    val days: List<HistoryDayCell>,
    val stationStats: List<HistoryStationStat>
)

object HistoryStatsCalculator {

    fun effectivePickedUpTimestamp(item: PickupItemEntity): Long {
        return item.pickedUpAt?.takeIf { it > 0L }
            ?: item.updatedAt.takeIf { it > 0L }
            ?: item.createdAt
    }

    fun heatLevelForCount(count: Int): Int {
        return when {
            count <= 0 -> 0
            count == 1 -> 1
            count == 2 -> 2
            count <= 4 -> 3
            else -> 4
        }
    }

    /**
     * 按自然月统计所有历史包裹的件数，供年月快速跳转选择器高亮显示有记录的月份
     */
    fun countByMonth(
        pickedUpItems: List<PickupItemEntity>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Map<HistoryMonthKey, Int> {
        if (pickedUpItems.isEmpty()) return emptyMap()
        val cal = Calendar.getInstance(timeZone)
        val counts = HashMap<HistoryMonthKey, Int>()
        for (item in pickedUpItems) {
            cal.timeInMillis = effectivePickedUpTimestamp(item)
            val key = HistoryMonthKey(
                year = cal.get(Calendar.YEAR),
                month = cal.get(Calendar.MONTH) + 1
            )
            counts[key] = (counts[key] ?: 0) + 1
        }
        return counts
    }

    /**
     * 按指定自然月筛选历史包裹（targetMonth == null 时返回全部）
     */
    fun filterByMonth(
        pickedUpItems: List<PickupItemEntity>,
        targetMonth: HistoryMonthKey?,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<PickupItemEntity> {
        if (targetMonth == null) return pickedUpItems
        val cal = Calendar.getInstance(timeZone)
        return pickedUpItems.filter { item ->
            cal.timeInMillis = effectivePickedUpTimestamp(item)
            cal.get(Calendar.YEAR) == targetMonth.year &&
                (cal.get(Calendar.MONTH) + 1) == targetMonth.month
        }
    }

    fun calculate(
        pickedUpItems: List<PickupItemEntity>,
        stationRules: List<StationRule>,
        targetMonth: HistoryMonthKey,
        timeZone: TimeZone = TimeZone.getDefault()
    ): HistoryMonthStats {
        val rulesByNum = stationRules.associateBy { it.stationNumber }
        val cal = Calendar.getInstance(timeZone)
        val dayBuckets = HashMap<Int, MutableList<PickupItemEntity>>()
        val monthItems = ArrayList<PickupItemEntity>()

        for (item in pickedUpItems) {
            val ts = effectivePickedUpTimestamp(item)
            cal.timeInMillis = ts
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH) + 1
            if (y == targetMonth.year && m == targetMonth.month) {
                val d = cal.get(Calendar.DAY_OF_MONTH)
                dayBuckets.getOrPut(d) { ArrayList() }.add(item)
                monthItems.add(item)
            }
        }

        val totalDays = targetMonth.daysInMonth()
        val days = (1..totalDays).map { day ->
            val dayItems = dayBuckets[day]
                ?.sortedByDescending { effectivePickedUpTimestamp(it) }
                .orEmpty()
            HistoryDayCell(
                dayOfMonth = day,
                count = dayItems.size,
                heatLevel = heatLevelForCount(dayItems.size),
                items = dayItems
            )
        }

        val monthTotal = monthItems.size
        val stationStats = if (monthTotal == 0) {
            emptyList()
        } else {
            monthItems
                .groupBy { it.stationNumber }
                .entries
                .map { (stationNum, list) ->
                    val name = if (stationNum > 0) {
                        rulesByNum[stationNum]?.displayName ?: "${stationNum}号快递房"
                    } else {
                        "待分类快递房"
                    }
                    HistoryStationStat(
                        stationNumber = stationNum,
                        displayName = name,
                        count = list.size,
                        ratio = list.size.toFloat() / monthTotal.toFloat()
                    )
                }
                .sortedWith(
                    compareByDescending<HistoryStationStat> { it.count }
                        .thenBy { if (it.stationNumber == 0) Int.MAX_VALUE else it.stationNumber }
                )
        }

        return HistoryMonthStats(
            monthKey = targetMonth,
            monthTotalCount = monthTotal,
            allTimeTotalCount = pickedUpItems.size,
            firstDayMondayOffset = targetMonth.firstDayMondayOffset(timeZone),
            days = days,
            stationStats = stationStats
        )
    }
}
