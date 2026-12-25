package io.github.mashirojkb.pickupcode.data.local

import org.json.JSONObject
import java.time.DayOfWeek

/**
 * 单日营业时段配置（周一=1 .. 周日=7）
 */
data class DayBusinessSchedule(
    val isOpen: Boolean = true,
    val openMinute: Int = DEFAULT_OPEN_MINUTE,
    val closeMinute: Int = DEFAULT_CLOSE_MINUTE
) {
    fun normalized(): DayBusinessSchedule = copy(
        openMinute = openMinute.coerceIn(0, 1439),
        closeMinute = closeMinute.coerceIn(0, 1439)
    )

    companion object {
        const val DEFAULT_OPEN_MINUTE = 9 * 60
        const val DEFAULT_CLOSE_MINUTE = 21 * 60
    }
}

/**
 * 快递房按星期一～星期日细化的营业时间段配置（支持快捷模板与向后兼容 JSON 序列化）
 */
data class StationBusinessHours(
    val enabled: Boolean = false,
    val days: Map<Int, DayBusinessSchedule> = defaultDays()
) {
    fun scheduleFor(dayOfWeek: DayOfWeek): DayBusinessSchedule =
        days[dayOfWeek.value] ?: DayBusinessSchedule()

    fun isOpenOn(dayOfWeek: DayOfWeek): Boolean = scheduleFor(dayOfWeek).isOpen

    fun withDay(dayOfWeek: DayOfWeek, schedule: DayBusinessSchedule): StationBusinessHours {
        val next = days.toMutableMap()
        next[dayOfWeek.value] = schedule.normalized()
        return copy(days = next)
    }

    fun toJsonObject(): JSONObject {
        val obj = JSONObject()
        obj.put("enabled", enabled)
        val daysObj = JSONObject()
        for (dow in 1..7) {
            val s = (days[dow] ?: DayBusinessSchedule()).normalized()
            daysObj.put(
                dow.toString(),
                JSONObject().apply {
                    put("isOpen", s.isOpen)
                    put("openMinute", s.openMinute)
                    put("closeMinute", s.closeMinute)
                }
            )
        }
        obj.put("days", daysObj)
        return obj
    }

    fun toJsonString(): String = toJsonObject().toString()

    companion object {
        fun defaultDays(
            openMinute: Int = DayBusinessSchedule.DEFAULT_OPEN_MINUTE,
            closeMinute: Int = DayBusinessSchedule.DEFAULT_CLOSE_MINUTE
        ): Map<Int, DayBusinessSchedule> = (1..7).associateWith {
            DayBusinessSchedule(isOpen = true, openMinute = openMinute, closeMinute = closeMinute)
        }

        fun defaultGlobal(): StationBusinessHours = StationBusinessHours(
            enabled = true,
            days = defaultDays()
        )

        fun everyDay(
            openMinute: Int,
            closeMinute: Int,
            enabled: Boolean = true
        ): StationBusinessHours = StationBusinessHours(
            enabled = enabled,
            days = defaultDays(openMinute, closeMinute)
        )

        fun weekdayAndWeekend(
            weekdayOpen: Int,
            weekdayClose: Int,
            weekendOpen: Int,
            weekendClose: Int,
            weekendOpenFlag: Boolean = true,
            enabled: Boolean = true
        ): StationBusinessHours {
            val map = (1..7).associateWith { dow ->
                if (dow <= 5) {
                    DayBusinessSchedule(true, weekdayOpen, weekdayClose).normalized()
                } else {
                    DayBusinessSchedule(weekendOpenFlag, weekendOpen, weekendClose).normalized()
                }
            }
            return StationBusinessHours(enabled = enabled, days = map)
        }

        fun fromJsonObject(obj: JSONObject?): StationBusinessHours? {
            if (obj == null) return null
            return runCatching {
                val enabled = obj.optBoolean("enabled", false)
                val daysObj = obj.optJSONObject("days")
                val map = (1..7).associateWith { dow ->
                    val dObj = daysObj?.optJSONObject(dow.toString())
                    if (dObj != null) {
                        DayBusinessSchedule(
                            isOpen = dObj.optBoolean("isOpen", true),
                            openMinute = dObj.optInt("openMinute", DayBusinessSchedule.DEFAULT_OPEN_MINUTE),
                            closeMinute = dObj.optInt("closeMinute", DayBusinessSchedule.DEFAULT_CLOSE_MINUTE)
                        ).normalized()
                    } else {
                        DayBusinessSchedule()
                    }
                }
                StationBusinessHours(enabled = enabled, days = map)
            }.getOrNull()
        }

        fun fromJsonString(raw: String?): StationBusinessHours? {
            if (raw.isNullOrBlank()) return null
            return runCatching { fromJsonObject(JSONObject(raw)) }.getOrNull()
        }
    }
}
