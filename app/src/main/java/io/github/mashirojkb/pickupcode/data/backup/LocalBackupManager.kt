package io.github.mashirojkb.pickupcode.data.backup

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import io.github.mashirojkb.pickupcode.PickupApplication
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.HomeSectionType
import io.github.mashirojkb.pickupcode.data.local.LiveUpdateMode
import io.github.mashirojkb.pickupcode.data.local.PickupDatabase
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.ProcessedSourceEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationBusinessHours
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.CustomSubLocationRule
import io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.service.StationClosingReminderManager
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.util.AppIconManager
import io.github.mashirojkb.pickupcode.util.AppIconStyle
import io.github.mashirojkb.pickupcode.util.AppLanguage
import io.github.mashirojkb.pickupcode.util.AppShortcutsManager
import io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class LocalBackupPreferences(
    val activeIconKey: String = AppIconStyle.HARA.name,
    val dailyRandomAppIcon: Boolean = false,
    val pickupSortMode: PickupSortMode = PickupSortMode.NAME_ASC,
    val enableStationCollapse: Boolean = true,
    val enableStationMarkAll: Boolean = true,
    val showWidgetProductRemark: Boolean = true,
    val useOriginalBrandIcons: Boolean = false,
    val autoDeleteScreenshotAfterOcr: Boolean = false,
    val christmasThemeEnabled: Boolean = true,
    val liveUpdateEnabled: Boolean = true,
    val liveUpdateMode: LiveUpdateMode = LiveUpdateMode.SCHEDULED,
    val liveUpdateStartMinute: Int = SettingsDataStore.DEFAULT_LIVE_UPDATE_START_MINUTE,
    val liveUpdateEndMinute: Int = SettingsDataStore.DEFAULT_LIVE_UPDATE_END_MINUTE,
    val liveUpdateLockscreenPersistent: Boolean = true,
    val excludeFromRecents: Boolean = false,
    val overdueAlertEnabled: Boolean = true,
    val overdueAlertDays: Int = 3,
    val autoAddNewStation: Boolean = true,
    val autoMarkPickedUpOnDoneNotification: Boolean = false,
    val includeSmsAppNotifications: Boolean = false,
    val showSubLocationGlobal: Boolean = false,
    val subLocationStationOverrides: Map<Int, Boolean> = emptyMap(),
    val customSubLocationRules: List<CustomSubLocationRule> = emptyList(),
    val closingReminderEnabled: Boolean = false,
    val closingReminderLeadMinutes: Int = 60,
    val globalBusinessHours: StationBusinessHours = StationBusinessHours.defaultGlobal(),
    val perStationBusinessHoursEnabled: Boolean = false,
    val largeFontPickupModeEnabled: Boolean = true,
    val elderModeEnabled: Boolean = false,
    val swipeToMarkPickedUpEnabled: Boolean = true,
    val appLanguage: AppLanguage = AppLanguage.ZH_CN,
    val homeSectionOrder: List<HomeSectionType> = HomeSectionType.DEFAULT_ORDER,
    val identityCodeOrder: List<IdentityCodeType> = IdentityCodeType.entries,
    val enabledIdentityCodes: Set<String> = emptySet(),
    val hasExplicitEnabledIdentityCodes: Boolean = false,
    val appShortcutIds: List<String> = emptyList()
)

data class LocalBackupPayload(
    val schemaVersion: Int,
    val exportedAtMillis: Long,
    val stationRules: List<StationRule>,
    val excludedTokens: List<String>,
    val preferences: LocalBackupPreferences,
    val pickupItems: List<PickupItemEntity>,
    val processedSources: List<ProcessedSourceEntity> = emptyList(),
    val hasProcessedSources: Boolean = false,
    val normalizedOutOfRangeCount: Int = 0
)

data class BackupRestorePreview(
    val payload: LocalBackupPayload,
    val currentPendingCount: Int,
    val currentPickedUpCount: Int,
    val currentRuleCount: Int,
    val backupPendingCount: Int,
    val backupPickedUpCount: Int,
    val backupRuleCount: Int
)

data class BackupRestoreSummary(
    val itemCount: Int,
    val ruleCount: Int,
    val excludedTokenCount: Int,
    val refreshWarnings: List<String> = emptyList(),
    val normalizedOutOfRangeCount: Int = 0
)

internal enum class RestoreJournalStatus {
    NONE,
    PREPARING,
    COMMITTED
}

internal data class JournalRecoveryOutcome(
    val rolledBack: Boolean,
    val cleanedCommittedOnly: Boolean = false,
    val preservedUnreadableJournal: Boolean = false,
    val errorReason: String? = null
)

/**
 * 零存储权限本地全量 JSON 备份与恢复管理器（基于系统 SAF CreateDocument / OpenDocument）。
 * - schemaVersion = 2 附带未过期防重墓碑记录（processedSources），并完全向下兼容 v1 旧备份；
 * - 严格按版本校验根对象、必需数组及每条记录，限制读取体积防 OOM，拒绝不完整或损坏文件；
 * - 覆盖前落盘临时保险副本并在 NonCancellable 区间内原子写入/回滚，彻底防止协程取消或进程异常中断导致数据分裂。
 */
object LocalBackupManager {

    const val CURRENT_SCHEMA_VERSION = 2
    const val MAX_BACKUP_FILE_BYTES = 50 * 1024 * 1024
    private const val RESTORE_JOURNAL_FILE_NAME = "restore_rollback_journal.json"
    private const val RESTORE_JOURNAL_COMMITTED_MARKER_NAME = "restore_rollback_journal.committed"
    private val ALLOWED_PROCESSED_KINDS = setOf(
        ProcessedSourceEntity.KIND_DISMISSED_PARCEL,
        ProcessedSourceEntity.KIND_DONE_SIGNAL,
        ProcessedSourceEntity.KIND_DONE_SIGNAL_AMBIGUOUS,
        ProcessedSourceEntity.KIND_DONE_SIGNAL_CHANNEL
    )
    private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd")

    fun defaultBackupFileName(
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val dateStr = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate().format(DATE_FORMATTER)
        return "pickupcode-backup-$dateStr.json"
    }

    /**
     * 带字节上限的 UTF-8 读取，避免选中超大非备份文件触发 OOM。
     */
    internal fun readUtf8WithLimit(
        input: InputStream,
        maxBytes: Int = MAX_BACKUP_FILE_BYTES
    ): String {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > maxBytes) {
                error("备份文件过大（超过 ${maxBytes / (1024 * 1024)} MB），请确认选择了正确的 JSON 备份文件")
            }
            out.write(buffer, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    /**
     * 校验待导出 UTF-8 载荷字节数不超过导入上限，确保导出的备份一定能被自身读回。
     */
    internal fun encodeUtf8WithinLimit(
        json: String,
        maxBytes: Int = MAX_BACKUP_FILE_BYTES
    ): ByteArray {
        val bytes = json.toByteArray(Charsets.UTF_8)
        if (bytes.size > maxBytes) {
            error("导出数据过大（${bytes.size / (1024 * 1024)} MB，超过上限 ${maxBytes / (1024 * 1024)} MB），请先清理部分历史记录后再导出")
        }
        return bytes
    }

    /**
     * 内部恢复日志专用无上限读取策略：严禁因旧库体量超过导入上限而误删唯一回滚副本。
     */
    internal fun readUtf8Unbounded(input: InputStream): String {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            out.write(buffer, 0, read)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    fun serialize(
        settings: AppSettings,
        items: List<PickupItemEntity>,
        activeIconKey: String = AppIconStyle.HARA.name,
        exportedAtMillis: Long = System.currentTimeMillis(),
        processedSources: List<ProcessedSourceEntity> = emptyList()
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", CURRENT_SCHEMA_VERSION)
        root.put("exportedAtMillis", exportedAtMillis)

        val rulesArr = JSONArray()
        for (rule in settings.stationRules) {
            if (rule.stationNumber !in 1..100) continue
            val obj = JSONObject()
            obj.put("stationNumber", rule.stationNumber)
            obj.put("displayName", rule.displayName)
            if (rule.badgeNumber != null) {
                obj.put("badgeNumber", rule.badgeNumber)
            } else {
                obj.put("badgeNumber", JSONObject.NULL)
            }
            val kwArr = JSONArray()
            rule.keywords.forEach { kwArr.put(it) }
            obj.put("keywords", kwArr)
            if (rule.customBusinessHours != null) {
                obj.put("customBusinessHours", rule.customBusinessHours.toJsonObject())
            }
            rulesArr.put(obj)
        }
        root.put("stationRules", rulesArr)

        val excludedArr = JSONArray()
        settings.excludedCodeTokens.forEach { excludedArr.put(it) }
        root.put("excludedTokens", excludedArr)

        val prefsObj = JSONObject().apply {
            put("activeIconKey", activeIconKey)
            put("dailyRandomAppIcon", settings.dailyRandomAppIcon)
            put("pickupSortMode", settings.pickupSortMode.key)
            put("enableStationCollapse", settings.enableStationCollapse)
            put("enableStationMarkAll", settings.enableStationMarkAll)
            put("showWidgetProductRemark", settings.showWidgetProductRemark)
            put("useOriginalBrandIcons", settings.useOriginalBrandIcons)
            put("autoDeleteScreenshotAfterOcr", settings.autoDeleteScreenshotAfterOcr)
            put("christmasThemeEnabled", settings.christmasThemeEnabled)
            put("liveUpdateEnabled", settings.liveUpdateEnabled)
            put("liveUpdateMode", settings.liveUpdateMode.key)
            put("liveUpdateStartMinute", settings.liveUpdateStartMinute)
            put("liveUpdateEndMinute", settings.liveUpdateEndMinute)
            put("liveUpdateLockscreenPersistent", settings.liveUpdateLockscreenPersistent)
            put("excludeFromRecents", settings.excludeFromRecents)
            put("overdueAlertEnabled", settings.overdueAlertEnabled)
            put("overdueAlertDays", settings.overdueAlertDays)
            put("autoAddNewStation", settings.autoAddNewStation)
            put("autoMarkPickedUpOnDoneNotification", settings.autoMarkPickedUpOnDoneNotification)
            put("includeSmsAppNotifications", settings.includeSmsAppNotifications)
            put("showSubLocationGlobal", settings.showSubLocationGlobal)
            val subLocObj = JSONObject()
            settings.subLocationStationOverrides.forEach { (stationNum, enabled) ->
                if (stationNum in 0..100) subLocObj.put(stationNum.toString(), enabled)
            }
            put("subLocationStationOverrides", subLocObj)
            put("customSubLocationRules", JSONArray(SettingsDataStore.serializeCustomSubLocationRulesJson(settings.customSubLocationRules)))
            put("closingReminderEnabled", settings.closingReminderEnabled)
            put("closingReminderLeadMinutes", settings.closingReminderLeadMinutes)
            put("globalBusinessHours", settings.globalBusinessHours.toJsonObject())
            put("perStationBusinessHoursEnabled", settings.perStationBusinessHoursEnabled)
            put("largeFontPickupModeEnabled", settings.largeFontPickupModeEnabled)
            put("elderModeEnabled", settings.elderModeEnabled)
            put("swipeToMarkPickedUpEnabled", settings.swipeToMarkPickedUpEnabled)
            put("appLanguage", settings.appLanguage.key)
            put("homeSectionOrder", HomeSectionType.serializeOrder(settings.homeSectionOrder))
            put("identityCodeOrder", SettingsDataStore.serializeIdentityCodeOrder(settings.identityCodeOrder))
            val enabledCodes = JSONArray()
            IdentityCodeType.entries.filter { settings.isIdentityCodeEnabled(it) }.forEach {
                enabledCodes.put(it.name)
            }
            put("enabledIdentityCodes", enabledCodes)
            val shortcutArr = JSONArray()
            settings.appShortcutIds.forEach { shortcutArr.put(it) }
            put("appShortcutIds", shortcutArr)
        }
        root.put("preferences", prefsObj)

        val itemsArr = JSONArray()
        for (item in items) {
            val safeStationNumber = if (item.stationNumber in 0..100) item.stationNumber else 0
            val obj = JSONObject().apply {
                put("code", item.code)
                put("stationNumber", safeStationNumber)
                put("stationRawName", item.stationRawName)
                put("subLocation", SubLocationExtractor.resolveManualSubLocation(item))
                put("expressCompany", item.expressCompany)
                put("productName", item.productName)
                put("isCustomRemark", item.isCustomRemark)
                put("rawMessage", SubLocationExtractor.stripManualSubLocationTag(item.rawMessage))
                put("source", item.source)
                put("senderOrPackage", item.senderOrPackage)
                put("originalCode", item.originalCode.ifEmpty { ProcessedSourceEntity.normalizeCode(item.code) })
                put("sourceFingerprint", item.sourceFingerprint)
                put("isPickedUp", item.isPickedUp)
                if (item.isAutoArchived) {
                    put("isAutoArchived", true)
                }
                if (item.pickedUpAt != null) {
                    put("pickedUpAt", item.pickedUpAt)
                } else {
                    put("pickedUpAt", JSONObject.NULL)
                }
                put("createdAt", item.createdAt)
                put("updatedAt", item.updatedAt)
            }
            itemsArr.put(obj)
        }
        root.put("pickupItems", itemsArr)

        val sourcesArr = JSONArray()
        for (src in processedSources) {
            if (src.fingerprint.isBlank() || src.expiresAt <= exportedAtMillis) continue
            val obj = JSONObject().apply {
                put("fingerprint", src.fingerprint)
                put("kind", src.kind)
                put("createdAt", src.createdAt)
                put("expiresAt", src.expiresAt)
            }
            sourcesArr.put(obj)
        }
        root.put("processedSources", sourcesArr)

        // 使用紧凑 JSON（去缩进空白），可缩减约 30% 文件体积并显著降低导出/导入内存峰值
        return root.toString()
    }

    /**
     * 严格解析并校验备份 JSON，缺少必需字段、字段类型不匹配或任一条记录损坏均返回失败原因。
     */
    fun parseStrict(rawJson: String): Result<LocalBackupPayload> {
        return runCatching {
            val trimmed = rawJson.trim()
            if (trimmed.isEmpty()) error("备份文件为空")
            val root = try {
                JSONObject(trimmed)
            } catch (_: Exception) {
                error("备份文件不是有效的 JSON 对象")
            }

            val rawVersion = root.opt("schemaVersion")
            val schemaVersion = (rawVersion as? Number)?.let { n ->
                val d = n.toDouble()
                if (d == d.toInt().toDouble()) n.toInt() else null
            } ?: error("缺少或无效的 schemaVersion 字段")
            if (schemaVersion !in 1..CURRENT_SCHEMA_VERSION) {
                error("不支持的备份版本（schemaVersion=$schemaVersion）")
            }

            val exportedAtRaw = root.opt("exportedAtMillis")
            val exportedAt = when (exportedAtRaw) {
                null, JSONObject.NULL -> 0L
                is Number -> exportedAtRaw.toLong().coerceAtLeast(0L)
                else -> error("exportedAtMillis 字段类型无效")
            }

            val rulesArr = requireJsonArray(root, "stationRules")
            val excludedArr = requireJsonArray(root, "excludedTokens")
            val prefsObj = requireJsonObject(root, "preferences")
            val itemsArr = requireJsonArray(root, "pickupItems")

            val rules = mutableListOf<StationRule>()
            val seenNums = hashSetOf<Int>()
            var normalizedOutOfRangeCount = 0
            for (i in 0 until rulesArr.length()) {
                val obj = rulesArr.opt(i) as? JSONObject
                    ?: error("stationRules[$i] 必须是对象")
                val rawNum = requireInt(obj, "stationNumber", "stationRules[$i]")
                if (rawNum <= 0) {
                    error("stationRules[$i].stationNumber 超出有效范围（$rawNum）")
                }
                if (rawNum > 100) {
                    // 兼容旧版超 100 站点备份：忽略越界站点定义，归入待分类计数
                    normalizedOutOfRangeCount++
                    continue
                }
                val num = rawNum
                if (!seenNums.add(num)) {
                    error("stationRules[$i] 存在重复快递房编号 $num")
                }
                val rawName = optionalString(obj, "displayName", "stationRules[$i]") ?: ""
                val name = rawName.trim().ifEmpty { "${num}号快递房" }
                val badge = if (obj.has("badgeNumber") && !obj.isNull("badgeNumber")) {
                    requireIntInRange(obj, "badgeNumber", 1..20, "stationRules[$i]")
                } else {
                    if (obj.has("badgeNumber")) null else num.takeIf { it in 1..20 }
                }
                val kws = mutableListOf<String>()
                if (obj.has("keywords") && !obj.isNull("keywords")) {
                    val kwArr = obj.opt("keywords") as? JSONArray
                        ?: error("stationRules[$i].keywords 必须是数组")
                    for (j in 0 until kwArr.length()) {
                        val kwRaw = kwArr.opt(j) as? String
                            ?: error("stationRules[$i].keywords[$j] 必须是字符串")
                        val kw = kwRaw.trim()
                        if (kw.isNotEmpty()) kws.add(kw)
                    }
                }
                val customHoursRaw = obj.opt("customBusinessHours")
                val customHours = when (customHoursRaw) {
                    null, JSONObject.NULL -> null
                    is JSONObject -> StationBusinessHours.fromJsonObject(customHoursRaw)
                    else -> error("stationRules[$i].customBusinessHours 类型无效")
                }
                rules.add(StationRule(num, name, kws.distinct(), badge, customHours))
            }

            val excluded = mutableListOf<String>()
            for (i in 0 until excludedArr.length()) {
                val rawTok = excludedArr.opt(i) as? String
                    ?: error("excludedTokens[$i] 必须是字符串")
                val tok = SettingsDataStore.normalizeExcludedToken(rawTok)
                if (tok.isNotEmpty()) excluded.add(tok)
            }

            val hasExplicitEnabledCodes = prefsObj.has("enabledIdentityCodes") && !prefsObj.isNull("enabledIdentityCodes")
            val enabledCodes = linkedSetOf<String>()
            if (hasExplicitEnabledCodes) {
                val enabledArr = prefsObj.opt("enabledIdentityCodes") as? JSONArray
                    ?: error("preferences.enabledIdentityCodes 必须是数组")
                for (i in 0 until enabledArr.length()) {
                    val key = (enabledArr.opt(i) as? String)
                        ?: error("preferences.enabledIdentityCodes[$i] 必须是字符串")
                    val trimmedKey = key.trim()
                    if (trimmedKey.isNotEmpty()) enabledCodes.add(trimmedKey)
                }
            }

            val shortcutIds = if (prefsObj.has("appShortcutIds") && !prefsObj.isNull("appShortcutIds")) {
                val shortcutArr = prefsObj.opt("appShortcutIds") as? JSONArray
                    ?: error("preferences.appShortcutIds 必须是数组")
                val parsed = mutableListOf<String>()
                for (i in 0 until shortcutArr.length()) {
                    val id = (shortcutArr.opt(i) as? String)
                        ?: error("preferences.appShortcutIds[$i] 必须是字符串")
                    val trimmedId = id.trim()
                    if (trimmedId.isNotEmpty()) parsed.add(trimmedId)
                }
                parsed
            } else {
                io.github.mashirojkb.pickupcode.util.AppShortcutsManager.defaultShortcutIds()
            }

            val subLocOverrides = LinkedHashMap<Int, Boolean>()
            if (prefsObj.has("subLocationStationOverrides") && !prefsObj.isNull("subLocationStationOverrides")) {
                val subLocObj = prefsObj.opt("subLocationStationOverrides") as? JSONObject
                    ?: error("preferences.subLocationStationOverrides 必须是对象")
                val keys = subLocObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val num = key.toIntOrNull()
                    val flag = subLocObj.opt(key) as? Boolean
                        ?: error("preferences.subLocationStationOverrides.$key 必须是布尔值")
                    if (num != null && num in 0..100) {
                        subLocOverrides[num] = flag
                    }
                }
            }

            val customSubLocRules = if (prefsObj.has("customSubLocationRules") && !prefsObj.isNull("customSubLocationRules")) {
                val customArr = prefsObj.opt("customSubLocationRules") as? JSONArray
                    ?: error("preferences.customSubLocationRules 必须是数组")
                SettingsDataStore.parseCustomSubLocationRulesJson(customArr.toString())
            } else {
                emptyList()
            }

            val globalHours = if (prefsObj.has("globalBusinessHours") && !prefsObj.isNull("globalBusinessHours")) {
                val hoursObj = prefsObj.opt("globalBusinessHours") as? JSONObject
                    ?: error("preferences.globalBusinessHours 必须是对象")
                StationBusinessHours.fromJsonObject(hoursObj) ?: StationBusinessHours.defaultGlobal()
            } else {
                StationBusinessHours.defaultGlobal()
            }

            val prefs = LocalBackupPreferences(
                activeIconKey = optionalString(prefsObj, "activeIconKey", "preferences") ?: AppIconStyle.HARA.name,
                dailyRandomAppIcon = optionalBoolean(prefsObj, "dailyRandomAppIcon", "preferences") ?: false,
                pickupSortMode = PickupSortMode.fromKey(optionalString(prefsObj, "pickupSortMode", "preferences") ?: ""),
                enableStationCollapse = optionalBoolean(prefsObj, "enableStationCollapse", "preferences") ?: true,
                enableStationMarkAll = optionalBoolean(prefsObj, "enableStationMarkAll", "preferences") ?: true,
                showWidgetProductRemark = optionalBoolean(prefsObj, "showWidgetProductRemark", "preferences") ?: true,
                useOriginalBrandIcons = optionalBoolean(prefsObj, "useOriginalBrandIcons", "preferences") ?: false,
                autoDeleteScreenshotAfterOcr = optionalBoolean(prefsObj, "autoDeleteScreenshotAfterOcr", "preferences") ?: false,
                christmasThemeEnabled = optionalBoolean(prefsObj, "christmasThemeEnabled", "preferences") ?: true,
                liveUpdateEnabled = optionalBoolean(prefsObj, "liveUpdateEnabled", "preferences") ?: true,
                liveUpdateMode = LiveUpdateMode.fromKey(optionalString(prefsObj, "liveUpdateMode", "preferences") ?: ""),
                liveUpdateStartMinute = (optionalInt(prefsObj, "liveUpdateStartMinute", "preferences")
                    ?: SettingsDataStore.DEFAULT_LIVE_UPDATE_START_MINUTE).coerceIn(0, 1439),
                liveUpdateEndMinute = (optionalInt(prefsObj, "liveUpdateEndMinute", "preferences")
                    ?: SettingsDataStore.DEFAULT_LIVE_UPDATE_END_MINUTE).coerceIn(0, 1439),
                liveUpdateLockscreenPersistent = optionalBoolean(prefsObj, "liveUpdateLockscreenPersistent", "preferences") ?: true,
                excludeFromRecents = optionalBoolean(prefsObj, "excludeFromRecents", "preferences") ?: false,
                overdueAlertEnabled = optionalBoolean(prefsObj, "overdueAlertEnabled", "preferences") ?: true,
                overdueAlertDays = (optionalInt(prefsObj, "overdueAlertDays", "preferences") ?: 3).coerceIn(1, 7),
                autoAddNewStation = optionalBoolean(prefsObj, "autoAddNewStation", "preferences") ?: true,
                autoMarkPickedUpOnDoneNotification = optionalBoolean(prefsObj, "autoMarkPickedUpOnDoneNotification", "preferences") ?: false,
                includeSmsAppNotifications = optionalBoolean(prefsObj, "includeSmsAppNotifications", "preferences") ?: false,
                showSubLocationGlobal = optionalBoolean(prefsObj, "showSubLocationGlobal", "preferences") ?: false,
                subLocationStationOverrides = subLocOverrides,
                customSubLocationRules = customSubLocRules,
                closingReminderEnabled = optionalBoolean(prefsObj, "closingReminderEnabled", "preferences") ?: false,
                closingReminderLeadMinutes = SettingsDataStore.normalizeClosingLeadMinutes(
                    optionalInt(prefsObj, "closingReminderLeadMinutes", "preferences") ?: 60
                ),
                globalBusinessHours = globalHours,
                perStationBusinessHoursEnabled = optionalBoolean(prefsObj, "perStationBusinessHoursEnabled", "preferences")
                    ?: rules.any { it.customBusinessHours?.enabled == true },
                largeFontPickupModeEnabled = optionalBoolean(prefsObj, "largeFontPickupModeEnabled", "preferences") ?: true,
                elderModeEnabled = optionalBoolean(prefsObj, "elderModeEnabled", "preferences") ?: false,
                swipeToMarkPickedUpEnabled = optionalBoolean(prefsObj, "swipeToMarkPickedUpEnabled", "preferences") ?: true,
                appLanguage = AppLanguage.fromKey(optionalString(prefsObj, "appLanguage", "preferences") ?: ""),
                homeSectionOrder = HomeSectionType.parseOrder(optionalString(prefsObj, "homeSectionOrder", "preferences") ?: ""),
                identityCodeOrder = SettingsDataStore.parseIdentityCodeOrder(optionalString(prefsObj, "identityCodeOrder", "preferences") ?: ""),
                enabledIdentityCodes = enabledCodes,
                hasExplicitEnabledIdentityCodes = hasExplicitEnabledCodes,
                appShortcutIds = shortcutIds
            )

            val items = mutableListOf<PickupItemEntity>()
            val now = System.currentTimeMillis()
            for (i in 0 until itemsArr.length()) {
                val obj = itemsArr.opt(i) as? JSONObject
                    ?: error("pickupItems[$i] 必须是对象")
                val rawCode = obj.opt("code") as? String
                    ?: error("pickupItems[$i].code 缺失或类型无效")
                val code = rawCode.trim()
                if (code.isEmpty()) {
                    error("pickupItems[$i].code 不能为空")
                }
                val stationNumber = if (obj.has("stationNumber") && !obj.isNull("stationNumber")) {
                    val rawStation = requireInt(obj, "stationNumber", "pickupItems[$i]")
                    when {
                        rawStation < 0 -> error("pickupItems[$i].stationNumber 超出有效范围（$rawStation）")
                        rawStation > 100 -> {
                            // 兼容历史遗留 101+ 越界站点包裹：优雅转为 0（待分类）并统计数量
                            normalizedOutOfRangeCount++
                            0
                        }
                        else -> rawStation
                    }
                } else {
                    0
                }
                val rawMessageValue = optionalString(obj, "rawMessage", "pickupItems[$i]") ?: ""
                val explicitSubLoc = (optionalString(obj, "subLocation", "pickupItems[$i]") ?: "").trim()
                val legacySubLoc = SubLocationExtractor.extractManualSubLocation(rawMessageValue)
                val finalSubLoc = explicitSubLoc.ifEmpty { legacySubLoc }.replace("]", "").take(24)
                val cleanRawMessage = if (legacySubLoc.isNotEmpty()) {
                    SubLocationExtractor.stripManualSubLocationTag(rawMessageValue)
                } else {
                    rawMessageValue
                }
                val source = optionalString(obj, "source", "pickupItems[$i]") ?: PickupItemEntity.SOURCE_MANUAL
                val isPickedUp = optionalBoolean(obj, "isPickedUp", "pickupItems[$i]") ?: false
                val isAutoArchived = optionalBoolean(obj, "isAutoArchived", "pickupItems[$i]") ?: false
                val pickedUpAt = if (obj.has("pickedUpAt") && !obj.isNull("pickedUpAt")) {
                    val v = (obj.opt("pickedUpAt") as? Number)?.toLong()
                        ?: error("pickupItems[$i].pickedUpAt 类型无效")
                    v.takeIf { it > 0L }
                } else {
                    null
                }
                val createdAt = optionalLong(obj, "createdAt", "pickupItems[$i]") ?: now
                val updatedAt = optionalLong(obj, "updatedAt", "pickupItems[$i]") ?: createdAt
                val normCode = ProcessedSourceEntity.normalizeCode(code)
                val explicitOriginal = (optionalString(obj, "originalCode", "pickupItems[$i]") ?: "")
                    .trim()
                    .uppercase()
                val explicitFp = (optionalString(obj, "sourceFingerprint", "pickupItems[$i]") ?: "").trim()

                items.add(
                    PickupItemEntity(
                        id = i.toLong() + 1L,
                        code = code,
                        normalizedCode = normCode,
                        stationNumber = stationNumber,
                        stationRawName = optionalString(obj, "stationRawName", "pickupItems[$i]") ?: "",
                        subLocation = finalSubLoc,
                        expressCompany = optionalString(obj, "expressCompany", "pickupItems[$i]") ?: "",
                        productName = optionalString(obj, "productName", "pickupItems[$i]") ?: "",
                        isCustomRemark = optionalBoolean(obj, "isCustomRemark", "pickupItems[$i]") ?: false,
                        rawMessage = cleanRawMessage,
                        source = source,
                        senderOrPackage = optionalString(obj, "senderOrPackage", "pickupItems[$i]") ?: "",
                        originalCode = explicitOriginal,
                        sourceFingerprint = explicitFp,
                        isPickedUp = isPickedUp,
                        pickedUpAt = pickedUpAt,
                        isAutoArchived = isAutoArchived && isPickedUp,
                        createdAt = createdAt,
                        updatedAt = updatedAt
                    )
                )
            }

            // 对缺少显式 originalCode / sourceFingerprint 的旧备份条目，复用 v1->v2 兼容逻辑安全还原原始码与指纹
            val legacyCandidates = items.filter { it.originalCode.isEmpty() || (it.sourceFingerprint.isEmpty() && (it.source == PickupItemEntity.SOURCE_SMS || it.source == PickupItemEntity.SOURCE_NOTIFICATION)) }
            val legacyResolvedById = if (legacyCandidates.isNotEmpty()) {
                PickupDatabase.resolveLegacyRecordsForV2(
                    legacyCandidates.map {
                        PickupDatabase.LegacyMigrationRow(
                            id = it.id,
                            code = it.code,
                            rawMessage = it.rawMessage,
                            source = it.source,
                            createdAt = it.createdAt
                        )
                    }
                ).associateBy { it.id }
            } else {
                emptyMap()
            }

            val finalizedItems = items.map { item ->
                val resolved = legacyResolvedById[item.id]
                val finalOrig = item.originalCode.ifEmpty { resolved?.originalCode ?: item.normalizedCode }
                val finalFp = item.sourceFingerprint.ifEmpty {
                    if (resolved != null && item.originalCode.isEmpty()) {
                        resolved.sourceFingerprint
                    } else if (item.source == PickupItemEntity.SOURCE_SMS || item.source == PickupItemEntity.SOURCE_NOTIFICATION) {
                        ProcessedSourceEntity.computeParcelSourceFingerprint(
                            rawMessage = item.rawMessage,
                            createdAt = item.createdAt,
                            originalCode = finalOrig
                        )
                    } else {
                        ""
                    }
                }
                item.copy(
                    id = 0L,
                    originalCode = finalOrig,
                    sourceFingerprint = finalFp
                )
            }

            // 解析未过期防重墓碑记录（v2 必含，v1 可选向下兼容）
            val hasProcessedSources = root.has("processedSources") && !root.isNull("processedSources")
            val parsedProcessedSources = mutableListOf<ProcessedSourceEntity>()
            if (hasProcessedSources) {
                val srcArr = root.opt("processedSources") as? JSONArray
                    ?: error("processedSources 必须是数组")
                val seenFps = hashSetOf<String>()
                for (i in 0 until srcArr.length()) {
                    val obj = srcArr.opt(i) as? JSONObject
                        ?: error("processedSources[$i] 必须是对象")
                    val fp = (optionalString(obj, "fingerprint", "processedSources[$i]") ?: "").trim()
                    if (fp.isEmpty()) error("processedSources[$i].fingerprint 不能为空")
                    val kind = (optionalString(obj, "kind", "processedSources[$i]") ?: "").trim()
                    if (kind !in ALLOWED_PROCESSED_KINDS) {
                        error("processedSources[$i].kind 不受支持（$kind）")
                    }
                    val createdAt = optionalLong(obj, "createdAt", "processedSources[$i]")
                        ?: error("processedSources[$i].createdAt 缺失")
                    val expiresAt = optionalLong(obj, "expiresAt", "processedSources[$i]")
                        ?: error("processedSources[$i].expiresAt 缺失")
                    if (expiresAt > now && seenFps.add(fp)) {
                        parsedProcessedSources.add(
                            ProcessedSourceEntity(
                                fingerprint = fp,
                                kind = kind,
                                createdAt = createdAt,
                                expiresAt = expiresAt
                            )
                        )
                    }
                }
            } else if (schemaVersion >= 2) {
                error("缺少必需字段 processedSources")
            }

            // 严格保留合法的空规则列表，绝不擅自替换为默认 8 个快递房
            LocalBackupPayload(
                schemaVersion = schemaVersion,
                exportedAtMillis = exportedAt,
                stationRules = rules,
                excludedTokens = excluded.distinct(),
                preferences = prefs,
                pickupItems = finalizedItems,
                processedSources = parsedProcessedSources,
                hasProcessedSources = hasProcessedSources,
                normalizedOutOfRangeCount = normalizedOutOfRangeCount
            )
        }
    }

    fun parse(rawJson: String): LocalBackupPayload? = parseStrict(rawJson).getOrNull()

    /**
     * 两阶段原子化恢复协调器（核心可测试函数）：
     * 1. 落盘回滚快照日志（PREPARING）并确保其完整可读，随后再覆写 Room 与 DataStore；
     * 2. 两份存储全部写入完成后，先可靠持久化 COMMITTED 标记，再尽力清理日志与标记；
     *    即使清理抛异常或 File.delete() 返回 false，下次启动看到 COMMITTED 标记也只会清理文件，绝不回滚已提交数据；
     * 3. 若 DataStore 写入失败，立即在 NonCancellable 区间回滚 Room 并可靠标记/清理日志；
     *    若回滚同时失败则保留 PREPARING 日志供下次冷启动补偿，并保留原错与回滚错信息。
     */
    internal suspend fun executeRestoreWithRollback(
        writeDatabase: suspend () -> Unit,
        writeSettings: suspend () -> Unit,
        rollbackDatabase: suspend () -> Unit,
        persistJournal: (suspend () -> Unit)? = null,
        markJournalCommitted: (suspend () -> Unit)? = null,
        clearJournal: (suspend () -> Unit)? = null
    ) {
        withContext(NonCancellable) {
            persistJournal?.invoke()
            var dbWritten = false
            try {
                writeDatabase()
                dbWritten = true
                writeSettings()
                // 先可靠标记已提交，再清理文件；即便后续清理抛错/失败，冷启动也不会撤回已提交恢复
                markJournalCommitted?.invoke()
                runCatching { clearJournal?.invoke() }
            } catch (primaryErr: Throwable) {
                if (dbWritten) {
                    try {
                        rollbackDatabase()
                        // 回滚已完整恢复旧数据：标记无需再次回滚后再尽力清理
                        runCatching { markJournalCommitted?.invoke() }
                        runCatching { clearJournal?.invoke() }
                    } catch (rollbackErr: Throwable) {
                        // 回滚也失败时保留 PREPARING 磁盘保险副本，待下次冷启动自动补偿；
                        // 同时合并原错与回滚错信息，防止协程跨边界 stacktrace recovery 复制异常时丢失 suppressed 列表。
                        primaryErr.addSuppressed(rollbackErr)
                        if (primaryErr is kotlinx.coroutines.CancellationException) {
                            throw primaryErr
                        }
                        val combined = IllegalStateException(
                            "${primaryErr.message ?: "恢复失败"}（回滚同时失败：${rollbackErr.message ?: rollbackErr.javaClass.simpleName}）",
                            primaryErr
                        )
                        combined.addSuppressed(rollbackErr)
                        throw combined
                    }
                } else {
                    runCatching { markJournalCommitted?.invoke() }
                    runCatching { clearJournal?.invoke() }
                }
                throw primaryErr
            }
        }
    }

    private fun openTruncatingOutputStream(contentResolver: ContentResolver, targetUri: Uri): OutputStream? {
        return try {
            contentResolver.openOutputStream(targetUri, "wt")
        } catch (_: UnsupportedOperationException) {
            contentResolver.openOutputStream(targetUri, "w")
        } catch (_: IllegalArgumentException) {
            contentResolver.openOutputStream(targetUri, "w")
        } catch (_: FileNotFoundException) {
            contentResolver.openOutputStream(targetUri, "w")
        }
    }

    private fun journalFile(context: Context): File =
        File(context.applicationContext.filesDir, RESTORE_JOURNAL_FILE_NAME)

    private fun journalCommittedMarkerFile(journal: File): File =
        File(journal.parentFile, RESTORE_JOURNAL_COMMITTED_MARKER_NAME)

    internal fun writeRestoreJournalAtomic(file: File, jsonContent: String) {
        val parent = file.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()
        // 写入新的 PREPARING 日志前必须先清除任何残留 COMMITTED 标记
        val marker = journalCommittedMarkerFile(file)
        if (marker.exists() && !marker.delete()) {
            error("无法清除旧的恢复提交标记，已中止本次覆盖恢复")
        }
        val tmp = File(parent, "${file.name}.tmp")
        tmp.writeText(jsonContent, Charsets.UTF_8)
        if (!tmp.renameTo(file)) {
            file.writeText(jsonContent, Charsets.UTF_8)
            runCatching { tmp.delete() }
        }
        // 覆盖数据库前立即校验回滚快照已落盘且可读可解析
        val verifyRaw = file.inputStream().use { readUtf8Unbounded(it) }
        parseStrict(verifyRaw).getOrThrow()
    }

    internal fun markRestoreJournalCommittedAtomic(journal: File) {
        val parent = journal.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()
        val marker = journalCommittedMarkerFile(journal)
        val tmp = File(parent, "${marker.name}.tmp")
        tmp.writeText("COMMITTED\n", Charsets.UTF_8)
        if (!tmp.renameTo(marker)) {
            marker.writeText("COMMITTED\n", Charsets.UTF_8)
            runCatching { tmp.delete() }
        }
    }

    internal fun inspectRestoreJournalStatus(journal: File): RestoreJournalStatus {
        val marker = journalCommittedMarkerFile(journal)
        if (marker.exists()) return RestoreJournalStatus.COMMITTED
        if (journal.exists() && journal.isFile) return RestoreJournalStatus.PREPARING
        return RestoreJournalStatus.NONE
    }

    /**
     * 清理日志与提交标记：先删日志本体再删 COMMITTED 标记。
     * 若日志本体 delete() 返回 false，刻意保留 COMMITTED 标记以防下次冷启动误回滚。
     */
    internal fun clearRestoreJournalFiles(journal: File): Boolean {
        val marker = journalCommittedMarkerFile(journal)
        val journalDeleted = !journal.exists() || journal.delete()
        if (!journalDeleted) {
            return false
        }
        return !marker.exists() || marker.delete()
    }

    /**
     * 可单测的恢复日志冷启动协调器：
     * - COMMITTED：只清理文件，绝不回滚；
     * - PREPARING：无上限读取并严格解析；无法读取/解析时保留原件绝不删除；
     *   成功回滚后同步标记提交并清理文件。
     */
    internal suspend fun recoverJournalFile(
        journal: File,
        applyRollback: suspend (LocalBackupPayload) -> Unit
    ): JournalRecoveryOutcome {
        return when (inspectRestoreJournalStatus(journal)) {
            RestoreJournalStatus.NONE -> JournalRecoveryOutcome(rolledBack = false)
            RestoreJournalStatus.COMMITTED -> {
                runCatching { clearRestoreJournalFiles(journal) }
                JournalRecoveryOutcome(rolledBack = false, cleanedCommittedOnly = true)
            }
            RestoreJournalStatus.PREPARING -> {
                val parsedResult = runCatching {
                    val raw = journal.inputStream().use { readUtf8Unbounded(it) }
                    parseStrict(raw).getOrThrow()
                }
                val payload = parsedResult.getOrElse { err ->
                    // 严禁删除无法读取或解析失败的回滚日志，保留原件并汇报原因
                    return JournalRecoveryOutcome(
                        rolledBack = false,
                        preservedUnreadableJournal = true,
                        errorReason = err.message ?: err.javaClass.simpleName
                    )
                }
                val rollbackResult = runCatching {
                    withContext(NonCancellable) {
                        applyRollback(payload)
                        // 回滚完成后先写 COMMITTED 标记再删文件，防止删文件失败导致下次启动重复回滚
                        runCatching { markRestoreJournalCommittedAtomic(journal) }
                        runCatching { clearRestoreJournalFiles(journal) }
                    }
                }
                rollbackResult.fold(
                    onSuccess = { JournalRecoveryOutcome(rolledBack = true) },
                    onFailure = { err ->
                        JournalRecoveryOutcome(
                            rolledBack = false,
                            errorReason = err.message ?: err.javaClass.simpleName
                        )
                    }
                )
            }
        }
    }

    private suspend fun syncExternalStateAfterRestore(
        app: PickupApplication,
        payload: LocalBackupPayload
    ): List<String> {
        val warnings = mutableListOf<String>()
        runCatching {
            val targetIcon = AppIconManager.resolveStyleByBackupKey(payload.preferences.activeIconKey)
            if (targetIcon != null && targetIcon != AppIconManager.getActiveIconStyle(app)) {
                AppIconManager.switchAppIcon(app, targetIcon)
            }
        }.onFailure {
            warnings.add("应用图标刷新失败")
        }
        runCatching {
            PickupLiveUpdateManager.applyExcludeFromRecents(app, payload.preferences.excludeFromRecents)
        }.onFailure {
            warnings.add("后台任务卡设置刷新失败")
        }
        runCatching {
            PickupWidgetProvider.notifyWidgetDataChangedSuspend(app)
        }.onFailure {
            warnings.add("桌面组件刷新失败")
        }
        runCatching {
            PickupLiveUpdateManager.syncLiveUpdateSync(app)
        }.onFailure {
            warnings.add("通知刷新失败")
        }
        runCatching {
            StationClosingReminderManager.syncClosingReminderSync(app)
        }.onFailure {
            warnings.add("打烊提醒刷新失败")
        }
        runCatching {
            AppShortcutsManager.syncDynamicShortcuts(
                context = app,
                selectedIds = payload.preferences.appShortcutIds,
                useOriginalBrandIcons = payload.preferences.useOriginalBrandIcons
            )
        }.onFailure {
            warnings.add("快捷方式刷新失败")
        }
        return warnings
    }

    /**
     * 冷启动自愈检查：若上次恢复写入中途发生进程被杀或异常断电导致 PREPARING 临时保险副本残留，
     * 自动按该副本还原旧数据库与旧设置、刷新外围系统状态后再清理副本；
     * 若检测到 COMMITTED 残留副本则仅清理文件，绝不撤回已提交的恢复。
     */
    suspend fun recoverInterruptedRestoreIfNeeded(context: Context): Boolean = withContext(Dispatchers.IO) {
        val app = context.applicationContext as? PickupApplication ?: return@withContext false
        val file = journalFile(app)
        var restoredPayload: LocalBackupPayload? = null
        val outcome = recoverJournalFile(file) { payload ->
            app.repository.withIngestLockForStartupRecovery {
                val dao = app.database.pickupDao()
                app.database.withTransaction {
                    dao.deleteAllItems()
                    dao.deleteAllProcessedSources()
                    if (payload.pickupItems.isNotEmpty()) {
                        dao.insertAll(payload.pickupItems)
                    }
                    if (payload.processedSources.isNotEmpty()) {
                        dao.insertProcessedSources(payload.processedSources)
                    }
                }
                app.settingsDataStore.restoreFromBackup(payload)
            }
            restoredPayload = payload
        }
        val payloadToSync = restoredPayload
        if (outcome.rolledBack && payloadToSync != null) {
            syncExternalStateAfterRestore(app, payloadToSync)
        }
        outcome.rolledBack
    }

    suspend fun exportToUri(context: Context, targetUri: Uri): Result<BackupRestoreSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val app = context.applicationContext as PickupApplication
                val now = System.currentTimeMillis()
                val (settings, items, sources) = app.repository.withIngestLock {
                    val dao = app.database.pickupDao()
                    val currentSettings = app.settingsDataStore.settingsFlow.first()
                    val currentItems = dao.getAllItemsSnapshot()
                    val activeSources = dao.getAllProcessedSourcesSnapshot().filter { it.expiresAt > now }
                    Triple(currentSettings, currentItems, activeSources)
                }
                val activeIcon = AppIconManager.getActiveIconStyle(app).name
                val json = serialize(
                    settings = settings,
                    items = items,
                    activeIconKey = activeIcon,
                    exportedAtMillis = now,
                    processedSources = sources
                )
                // 在打开目标文件截断写入前校验 UTF-8 字节数，确保导出的备份一定不超过导入上限
                val encodedBytes = encodeUtf8WithinLimit(json, MAX_BACKUP_FILE_BYTES)
                openTruncatingOutputStream(app.contentResolver, targetUri)?.use { out ->
                    out.write(encodedBytes)
                    out.flush()
                } ?: error("无法写入目标文件")
                BackupRestoreSummary(
                    itemCount = items.size,
                    ruleCount = settings.stationRules.count { it.stationNumber in 1..100 },
                    excludedTokenCount = settings.excludedCodeTokens.size
                )
            }
        }

    /**
     * 仅读取、严格校验并对比当前数据与备份数据（零写入），供导入前确认弹窗展示。
     */
    suspend fun previewFromUri(context: Context, sourceUri: Uri): Result<BackupRestorePreview> =
        withContext(Dispatchers.IO) {
            runCatching {
                val app = context.applicationContext as PickupApplication
                app.awaitStartupRecovery()
                val rawJson = app.contentResolver.openInputStream(sourceUri)?.use { input ->
                    readUtf8WithLimit(input, MAX_BACKUP_FILE_BYTES)
                } ?: error("无法读取备份文件")
                val payload = parseStrict(rawJson).getOrThrow()

                val currentItems = app.database.pickupDao().getAllItemsSnapshot()
                val currentSettings = app.settingsDataStore.settingsFlow.first()
                BackupRestorePreview(
                    payload = payload,
                    currentPendingCount = currentItems.count { !it.isPickedUp },
                    currentPickedUpCount = currentItems.count { it.isPickedUp },
                    currentRuleCount = currentSettings.stationRules.size,
                    backupPendingCount = payload.pickupItems.count { !it.isPickedUp },
                    backupPickedUpCount = payload.pickupItems.count { it.isPickedUp },
                    backupRuleCount = payload.stationRules.size
                )
            }
        }

    /**
     * 用户确认后执行串行覆盖恢复：
     * - 持有 repository 入库互斥锁，阻止恢复期间短信/通知并发写库；
     * - 写库前原子落盘临时保险副本（PREPARING），NonCancellable 区间内串行提交 Room + DataStore；
     * - 两份存储全部成功后先可靠写入 COMMITTED 标记再清理文件，避免清理失败导致下次启动误回滚；
     * - 图标、桌面组件、实况通知、打烊提醒与快捷方式刷新隔离容错，失败返回告警不破坏已落库数据。
     */
    suspend fun applyRestorePayload(
        context: Context,
        payload: LocalBackupPayload
    ): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val app = context.applicationContext as PickupApplication
            val file = journalFile(app)
            app.repository.withIngestLock {
                val dao = app.database.pickupDao()
                val now = System.currentTimeMillis()
                val previousSettings = app.settingsDataStore.settingsFlow.first()
                val previousItems = dao.getAllItemsSnapshot()
                val previousSources = dao.getAllProcessedSourcesSnapshot().filter { it.expiresAt > now }
                val previousIconKey = AppIconManager.getActiveIconStyle(app).name
                val journalJson = serialize(
                    settings = previousSettings,
                    items = previousItems,
                    activeIconKey = previousIconKey,
                    exportedAtMillis = now,
                    processedSources = previousSources
                )

                executeRestoreWithRollback(
                    persistJournal = {
                        writeRestoreJournalAtomic(file, journalJson)
                    },
                    writeDatabase = {
                        app.database.withTransaction {
                            dao.deleteAllItems()
                            dao.deleteAllProcessedSources()
                            if (payload.pickupItems.isNotEmpty()) {
                                dao.insertAll(payload.pickupItems)
                            }
                            if (payload.processedSources.isNotEmpty()) {
                                dao.insertProcessedSources(payload.processedSources)
                            }
                        }
                    },
                    writeSettings = {
                        app.settingsDataStore.restoreFromBackup(payload)
                    },
                    rollbackDatabase = {
                        app.database.withTransaction {
                            dao.deleteAllItems()
                            dao.deleteAllProcessedSources()
                            if (previousItems.isNotEmpty()) {
                                dao.insertAll(previousItems)
                            }
                            if (previousSources.isNotEmpty()) {
                                dao.insertProcessedSources(previousSources)
                            }
                        }
                    },
                    markJournalCommitted = {
                        markRestoreJournalCommittedAtomic(file)
                    },
                    clearJournal = {
                        clearRestoreJournalFiles(file)
                    }
                )
            }

            val warnings = syncExternalStateAfterRestore(app, payload).toMutableList()
            if (payload.normalizedOutOfRangeCount > 0) {
                warnings.add("已将 ${payload.normalizedOutOfRangeCount} 处越界快递房记录归入待分类")
            }

            BackupRestoreSummary(
                itemCount = payload.pickupItems.size,
                ruleCount = payload.stationRules.size,
                excludedTokenCount = payload.excludedTokens.size,
                refreshWarnings = warnings,
                normalizedOutOfRangeCount = payload.normalizedOutOfRangeCount
            )
        }
    }

    suspend fun importFromUri(context: Context, sourceUri: Uri): Result<BackupRestoreSummary> =
        withContext(Dispatchers.IO) {
            previewFromUri(context, sourceUri).fold(
                onSuccess = { preview -> applyRestorePayload(context, preview.payload) },
                onFailure = { err -> Result.failure(err) }
            )
        }

    private fun requireJsonArray(obj: JSONObject, key: String): JSONArray {
        if (!obj.has(key) || obj.isNull(key)) {
            error("缺少必需字段 $key")
        }
        return obj.opt(key) as? JSONArray ?: error("字段 $key 必须是数组")
    }

    private fun requireJsonObject(obj: JSONObject, key: String): JSONObject {
        if (!obj.has(key) || obj.isNull(key)) {
            error("缺少必需字段 $key")
        }
        return obj.opt(key) as? JSONObject ?: error("字段 $key 必须是对象")
    }

    private fun requireInt(obj: JSONObject, key: String, path: String): Int {
        if (!obj.has(key) || obj.isNull(key)) {
            error("$path.$key 缺失")
        }
        return (obj.opt(key) as? Number)?.let { n ->
            val d = n.toDouble()
            if (d == d.toInt().toDouble()) n.toInt() else null
        } ?: error("$path.$key 必须是整数")
    }

    private fun requireIntInRange(obj: JSONObject, key: String, range: IntRange, path: String): Int {
        val num = requireInt(obj, key, path)
        if (num !in range) {
            error("$path.$key 超出有效范围（$num）")
        }
        return num
    }

    private fun optionalString(obj: JSONObject, key: String, path: String): String? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return obj.opt(key) as? String ?: error("$path.$key 必须是字符串")
    }

    private fun optionalBoolean(obj: JSONObject, key: String, path: String): Boolean? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return obj.opt(key) as? Boolean ?: error("$path.$key 必须是布尔值")
    }

    private fun optionalInt(obj: JSONObject, key: String, path: String): Int? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val n = obj.opt(key) as? Number ?: error("$path.$key 必须是整数")
        val d = n.toDouble()
        if (d != d.toInt().toDouble()) error("$path.$key 必须是整数")
        return n.toInt()
    }

    private fun optionalLong(obj: JSONObject, key: String, path: String): Long? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val n = obj.opt(key) as? Number ?: error("$path.$key 必须是时间戳整数")
        return n.toLong()
    }
}
