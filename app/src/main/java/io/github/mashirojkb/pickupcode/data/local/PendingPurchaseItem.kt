package io.github.mashirojkb.pickupcode.data.local

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * 首页「待到货清单（在途备忘）」条目：
 * - linkedParcelIds 支持一单拆多件（关联的所有待取包裹均核销后自动软完成）；
 * - completedAt 非空表示已随取件消隐，保留 7 天以支持 Sonner 撤销与历史包裹恢复，过期自动清理。
 */
data class PendingPurchaseItem(
    val id: String,
    val title: String,
    val createdAt: Long,
    val linkedParcelIds: List<Long> = emptyList(),
    val completedAt: Long? = null
) {
    val isActive: Boolean
        get() = completedAt == null

    companion object {
        const val MAX_TITLE_LENGTH = 40
        const val MAX_ACTIVE_ITEMS = 50
        const val MAX_TOTAL_ITEMS = 80
        const val COMPLETED_RETENTION_MILLIS = 7L * 24L * 60L * 60L * 1000L

        fun newId(): String = UUID.randomUUID().toString().replace("-", "").take(12)

        fun normalizeTitle(raw: String): String? {
            val cleaned = raw
                .replace('\r', ' ')
                .replace('\n', ' ')
                .trim()
                .replace(Regex("""\s+"""), " ")
                .take(MAX_TITLE_LENGTH)
                .trim()
            return cleaned.takeIf { it.isNotEmpty() }
        }

        fun pruneAndNormalize(
            items: List<PendingPurchaseItem>,
            nowMillis: Long = System.currentTimeMillis()
        ): List<PendingPurchaseItem> {
            val cutoff = nowMillis - COMPLETED_RETENTION_MILLIS
            val seenIds = hashSetOf<String>()
            val active = mutableListOf<PendingPurchaseItem>()
            val completed = mutableListOf<PendingPurchaseItem>()
            for (raw in items) {
                val cleanTitle = normalizeTitle(raw.title) ?: continue
                val cleanId = raw.id.trim().ifEmpty { newId() }
                if (!seenIds.add(cleanId)) continue
                val cleanLinked = raw.linkedParcelIds.filter { it > 0L }.distinct()
                val completedAt = raw.completedAt?.takeIf { it > 0L }
                if (completedAt != null && completedAt < cutoff) continue
                val normalized = raw.copy(
                    id = cleanId,
                    title = cleanTitle,
                    createdAt = raw.createdAt.takeIf { it > 0L } ?: nowMillis,
                    linkedParcelIds = cleanLinked,
                    completedAt = completedAt
                )
                if (completedAt == null) {
                    active.add(normalized)
                } else {
                    completed.add(normalized)
                }
            }
            val sortedActive = active
                .sortedByDescending { it.createdAt }
                .take(MAX_ACTIVE_ITEMS)
            val remainingSlots = (MAX_TOTAL_ITEMS - sortedActive.size).coerceAtLeast(0)
            val sortedCompleted = completed
                .sortedByDescending { it.completedAt ?: 0L }
                .take(remainingSlots)
            return sortedActive + sortedCompleted
        }

        fun mergeLists(
            current: List<PendingPurchaseItem>,
            incoming: List<PendingPurchaseItem>,
            nowMillis: Long = System.currentTimeMillis()
        ): List<PendingPurchaseItem> {
            val mergedById = LinkedHashMap<String, PendingPurchaseItem>()
            for (item in pruneAndNormalize(current, nowMillis)) {
                mergedById[item.id] = item
            }
            val activeTitles = mergedById.values
                .filter { it.isActive }
                .mapTo(hashSetOf()) { it.title.lowercase() }

            for (item in pruneAndNormalize(incoming, nowMillis)) {
                val existing = mergedById[item.id]
                if (existing != null) {
                    val combinedLinked = (existing.linkedParcelIds + item.linkedParcelIds).distinct()
                    val mergedCompletedAt = when {
                        existing.isActive || item.isActive -> null
                        else -> maxOf(existing.completedAt ?: 0L, item.completedAt ?: 0L).takeIf { it > 0L }
                    }
                    mergedById[item.id] = existing.copy(
                        createdAt = minOf(existing.createdAt, item.createdAt),
                        linkedParcelIds = combinedLinked,
                        completedAt = mergedCompletedAt
                    )
                } else if (item.isActive && item.title.lowercase() in activeTitles) {
                    continue
                } else {
                    mergedById[item.id] = item
                    if (item.isActive) activeTitles.add(item.title.lowercase())
                }
            }
            return pruneAndNormalize(mergedById.values.toList(), nowMillis)
        }

        fun serializeJson(
            items: List<PendingPurchaseItem>,
            nowMillis: Long = System.currentTimeMillis()
        ): String {
            val normalized = pruneAndNormalize(items, nowMillis)
            val array = JSONArray()
            for (item in normalized) {
                val linkedArr = JSONArray()
                item.linkedParcelIds.forEach { linkedArr.put(it) }
                val obj = JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("createdAt", item.createdAt)
                    put("linkedParcelIds", linkedArr)
                    if (item.completedAt != null) {
                        put("completedAt", item.completedAt)
                    } else {
                        put("completedAt", JSONObject.NULL)
                    }
                }
                array.put(obj)
            }
            return array.toString()
        }

        fun parseJson(
            raw: String?,
            nowMillis: Long = System.currentTimeMillis()
        ): List<PendingPurchaseItem> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val array = JSONArray(raw.trim())
                val parsed = mutableListOf<PendingPurchaseItem>()
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val title = normalizeTitle(obj.optString("title", "")) ?: continue
                    val id = obj.optString("id", "").trim().ifEmpty { newId() }
                    val createdAt = obj.optLong("createdAt", nowMillis).takeIf { it > 0L } ?: nowMillis
                    val linked = mutableListOf<Long>()
                    val linkedArr = obj.optJSONArray("linkedParcelIds")
                    if (linkedArr != null) {
                        for (j in 0 until linkedArr.length()) {
                            val pid = linkedArr.optLong(j, -1L)
                            if (pid > 0L) linked.add(pid)
                        }
                    }
                    val completedAt = if (obj.has("completedAt") && !obj.isNull("completedAt")) {
                        obj.optLong("completedAt", -1L).takeIf { it > 0L }
                    } else {
                        null
                    }
                    parsed.add(
                        PendingPurchaseItem(
                            id = id,
                            title = title,
                            createdAt = createdAt,
                            linkedParcelIds = linked.distinct(),
                            completedAt = completedAt
                        )
                    )
                }
                pruneAndNormalize(parsed, nowMillis)
            }.getOrDefault(emptyList())
        }
    }
}
