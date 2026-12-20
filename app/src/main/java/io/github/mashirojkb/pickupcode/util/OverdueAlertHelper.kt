package io.github.mashirojkb.pickupcode.util

import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity

/**
 * 纯本地包裹超期滞留计算工具（基于 createdAt，零联网）
 */
object OverdueAlertHelper {

    private const val MILLIS_PER_DAY = 86_400_000L

    fun computeArrivalAgeDays(
        createdAtMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (createdAtMillis <= 0L || nowMillis <= createdAtMillis) return 0
        return ((nowMillis - createdAtMillis) / MILLIS_PER_DAY).toInt().coerceAtLeast(0)
    }

    private val OVERDUE_TEXT_MARKERS = listOf("滞留", "即将超时", "超时收费", "已超时", "逾期未取", "保管期满")

    fun hasOverdueReminderInRawMessage(rawMessage: String): Boolean {
        if (rawMessage.isBlank()) return false
        return OVERDUE_TEXT_MARKERS.any { rawMessage.contains(it, ignoreCase = true) }
    }

    fun computeOverdueDays(
        item: PickupItemEntity,
        enabled: Boolean,
        thresholdDays: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (!enabled || item.isPickedUp) return 0
        val safeThreshold = thresholdDays.coerceIn(1, 14)
        val ageDays = computeArrivalAgeDays(item.createdAt, nowMillis)
        if (ageDays >= safeThreshold) return ageDays
        if (hasOverdueReminderInRawMessage(item.rawMessage)) {
            return maxOf(ageDays, 1)
        }
        return 0
    }

    fun countOverdueItems(
        pendingItems: List<PickupItemEntity>,
        enabled: Boolean,
        thresholdDays: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (!enabled) return 0
        return pendingItems.count { computeOverdueDays(it, true, thresholdDays, nowMillis) > 0 }
    }
}
