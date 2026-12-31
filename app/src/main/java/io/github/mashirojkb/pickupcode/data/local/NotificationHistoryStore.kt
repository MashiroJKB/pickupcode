package io.github.mashirojkb.pickupcode.data.local

import android.content.Context
import io.github.mashirojkb.pickupcode.data.parser.PickupRulesRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * 单条本机留存的疑似快递历史通知记录（100% 纯离线私有存储，不上传、不随备份导出无关隐私）
 */
data class NotificationHistoryRecord(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val text: String,
    val postTime: Long,
    val extractedCodes: List<String> = emptyList()
)

/**
 * 疑似快递/含数字历史通知的纯离线轻量存储：
 * - 仅留存近 7 天内最多 300 条疑似快递通知，自动过滤验证码、银行账单与普通闲聊；
 * - 原子写盘（tmp -> rename），与 Room 数据库解耦、零 Schema 迁移风险，随时支持一键清空。
 */
object NotificationHistoryStore {

    private const val FILE_NAME = "notification_history_v1.json"
    internal const val MAX_RECORDS = 300
    internal const val RETENTION_MILLIS = 7L * 24L * 60L * 60L * 1000L
    private const val DEDUP_WINDOW_MILLIS = 5L * 60L * 1000L
    private const val MAX_TEXT_LENGTH = 800

    private val lock = Any()
    @Volatile
    private var loaded = false
    private val _recordsFlow = MutableStateFlow<List<NotificationHistoryRecord>>(emptyList())
    val recordsFlow: StateFlow<List<NotificationHistoryRecord>> = _recordsFlow.asStateFlow()

    private val DONE_HINTS = listOf("已取", "已签收", "取件成功", "已取出", "已出库")

    /**
     * 判断通知文本是否属于「疑似快递/含数字」可缓存记录：
     * - 一律排除空白、登录/支付验证码与金融敏感信息；
     * - 常见快递/电商包名：含数字或已取提示即保留；
     * - 通用第三方应用：必须同时具备快递/取件语境关键词（或已成功提取出取件码），杜绝缓存无关日常聊天。
     */
    internal fun shouldCacheNotification(
        packageName: String,
        text: String,
        isCommonExpressPackage: Boolean,
        extractedCodes: List<String> = emptyList()
    ): Boolean {
        val cleaned = text.trim()
        if (cleaned.length < 4) return false
        if (extractedCodes.isNotEmpty()) return true

        val hasDigit = cleaned.any { it.isDigit() }
        val hasDoneHint = DONE_HINTS.any { cleaned.contains(it, ignoreCase = true) }
        if (!hasDigit && !hasDoneHint) return false

        val hasStrictNonParcel = PickupRulesRegistry.VERIFICATION_STRICT_KEYWORDS.any {
            cleaned.contains(it, ignoreCase = true)
        }
        val hasParcelContext = PickupRulesRegistry.STRONG_PICKUP_KEYWORDS.any {
            cleaned.contains(it, ignoreCase = true)
        } || PickupRulesRegistry.WEAK_PARCEL_CONTEXT_KEYWORDS.any {
            cleaned.contains(it, ignoreCase = true)
        }
        if (hasStrictNonParcel && !hasParcelContext) return false

        return if (isCommonExpressPackage) {
            true
        } else {
            hasParcelContext
        }
    }

    fun ensureLoaded(context: Context): List<NotificationHistoryRecord> {
        if (loaded) return _recordsFlow.value
        synchronized(lock) {
            if (!loaded) {
                val now = System.currentTimeMillis()
                val disk = readFromFile(File(context.applicationContext.filesDir, FILE_NAME))
                val pruned = pruneAndSort(disk, now)
                _recordsFlow.value = pruned
                loaded = true
                if (pruned.size != disk.size) {
                    writeToFile(File(context.applicationContext.filesDir, FILE_NAME), pruned)
                }
            }
            return _recordsFlow.value
        }
    }

    fun record(
        context: Context,
        packageName: String,
        appLabel: String,
        text: String,
        postTime: Long,
        extractedCodes: List<String> = emptyList()
    ) {
        val appContext = context.applicationContext
        val cleanText = text.trim().take(MAX_TEXT_LENGTH)
        if (cleanText.isEmpty() || packageName.isBlank()) return
        val now = System.currentTimeMillis()
        val effectiveTime = postTime.takeIf { it > 0L } ?: now
        val safeLabel = appLabel.trim().ifBlank { packageName }

        synchronized(lock) {
            val current = ensureLoaded(appContext)
            val updated = upsertRecord(
                existing = current,
                incoming = NotificationHistoryRecord(
                    id = UUID.randomUUID().toString(),
                    packageName = packageName.trim(),
                    appLabel = safeLabel,
                    text = cleanText,
                    postTime = effectiveTime,
                    extractedCodes = extractedCodes.distinct()
                ),
                nowMillis = now
            )
            _recordsFlow.value = updated
            writeToFile(File(appContext.filesDir, FILE_NAME), updated)
        }
    }

    fun updateExtractedCodes(
        context: Context,
        recordId: String,
        extractedCodes: List<String>
    ) {
        val appContext = context.applicationContext
        synchronized(lock) {
            val current = ensureLoaded(appContext)
            val cleanCodes = extractedCodes.distinct()
            var changed = false
            val updated = current.map { item ->
                if (item.id == recordId && item.extractedCodes != cleanCodes) {
                    changed = true
                    item.copy(extractedCodes = cleanCodes)
                } else {
                    item
                }
            }
            if (changed) {
                _recordsFlow.value = updated
                writeToFile(File(appContext.filesDir, FILE_NAME), updated)
            }
        }
    }

    fun clearAll(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            _recordsFlow.value = emptyList()
            loaded = true
            runCatching { File(appContext.filesDir, FILE_NAME).delete() }
        }
    }

    internal fun upsertRecord(
        existing: List<NotificationHistoryRecord>,
        incoming: NotificationHistoryRecord,
        nowMillis: Long
    ): List<NotificationHistoryRecord> {
        val mutable = existing.toMutableList()
        val dupIndex = mutable.indexOfFirst { item ->
            item.packageName == incoming.packageName &&
                item.text == incoming.text &&
                kotlin.math.abs(item.postTime - incoming.postTime) <= DEDUP_WINDOW_MILLIS
        }
        if (dupIndex >= 0) {
            val old = mutable[dupIndex]
            val mergedCodes = (old.extractedCodes + incoming.extractedCodes).distinct()
            mutable[dupIndex] = old.copy(
                appLabel = incoming.appLabel.ifBlank { old.appLabel },
                postTime = maxOf(old.postTime, incoming.postTime),
                extractedCodes = mergedCodes
            )
        } else {
            mutable.add(incoming)
        }
        return pruneAndSort(mutable, nowMillis)
    }

    internal fun pruneAndSort(
        records: List<NotificationHistoryRecord>,
        nowMillis: Long
    ): List<NotificationHistoryRecord> {
        val cutoff = nowMillis - RETENTION_MILLIS
        return records
            .filter { it.postTime >= cutoff && it.text.isNotBlank() && it.packageName.isNotBlank() }
            .sortedByDescending { it.postTime }
            .take(MAX_RECORDS)
    }

    internal fun serializeToJson(records: List<NotificationHistoryRecord>): String {
        val arr = JSONArray()
        records.forEach { r ->
            val obj = JSONObject()
            obj.put("id", r.id)
            obj.put("packageName", r.packageName)
            obj.put("appLabel", r.appLabel)
            obj.put("text", r.text)
            obj.put("postTime", r.postTime)
            val codesArr = JSONArray()
            r.extractedCodes.forEach { codesArr.put(it) }
            obj.put("extractedCodes", codesArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    internal fun parseFromJson(raw: String): List<NotificationHistoryRecord> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val pkg = obj.optString("packageName").trim()
                    val text = obj.optString("text").trim()
                    if (pkg.isEmpty() || text.isEmpty()) continue
                    val codesArr = obj.optJSONArray("extractedCodes")
                    val codes = buildList {
                        if (codesArr != null) {
                            for (j in 0 until codesArr.length()) {
                                val c = codesArr.optString(j).trim()
                                if (c.isNotEmpty()) add(c)
                            }
                        }
                    }
                    add(
                        NotificationHistoryRecord(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            packageName = pkg,
                            appLabel = obj.optString("appLabel").ifBlank { pkg },
                            text = text,
                            postTime = obj.optLong("postTime", 0L),
                            extractedCodes = codes
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun readFromFile(file: File): List<NotificationHistoryRecord> {
        if (!file.exists()) return emptyList()
        return runCatching { parseFromJson(file.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
    }

    private fun writeToFile(file: File, records: List<NotificationHistoryRecord>) {
        runCatching {
            val parent = file.parentFile
            if (parent != null && !parent.exists()) parent.mkdirs()
            val tmp = File(file.parentFile, "$FILE_NAME.tmp")
            tmp.writeText(serializeToJson(records), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(serializeToJson(records), Charsets.UTF_8)
                tmp.delete()
            }
        }
    }
}
