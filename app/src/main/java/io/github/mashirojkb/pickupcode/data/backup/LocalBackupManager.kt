package io.github.mashirojkb.pickupcode.data.backup

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import io.github.mashirojkb.pickupcode.PickupApplication
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.HomeSectionType
import io.github.mashirojkb.pickupcode.data.local.LiveUpdateMode
import io.github.mashirojkb.pickupcode.data.local.PendingPurchaseItem
import io.github.mashirojkb.pickupcode.data.local.PickupDatabase
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.ProcessedSourceEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationBusinessHours
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.CustomSubLocationRule
import io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser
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
import java.util.UUID
import kotlin.math.abs

data class LocalBackupPreferences(
    val activeIconKey: String = AppIconStyle.HARA.name,
    val dailyRandomAppIcon: Boolean = true,
    val pickupSortMode: PickupSortMode = PickupSortMode.NAME_ASC,
    val enableStationCollapse: Boolean = true,
    val enableStationMarkAll: Boolean = true,
    val showProductRemark: Boolean = true,
    val productRemarkDisplayMode: io.github.mashirojkb.pickupcode.data.local.ProductRemarkDisplayMode =
        if (showProductRemark) io.github.mashirojkb.pickupcode.data.local.ProductRemarkDisplayMode.ALWAYS
        else io.github.mashirojkb.pickupcode.data.local.ProductRemarkDisplayMode.HIDDEN,
    val showWidgetProductRemark: Boolean = true,
    val useOriginalBrandIcons: Boolean = false,
    val autoDeleteScreenshotAfterOcr: Boolean = true,
    val seasonalThemeEnabled: Boolean = true,
    val seasonalThemePreference: io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference =
        if (seasonalThemeEnabled) io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.AUTO
        else io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.OFF,
    val liveUpdateEnabled: Boolean = true,
    val liveUpdateMode: LiveUpdateMode = LiveUpdateMode.SCHEDULED,
    val liveUpdateStartMinute: Int = SettingsDataStore.DEFAULT_LIVE_UPDATE_START_MINUTE,
    val liveUpdateEndMinute: Int = SettingsDataStore.DEFAULT_LIVE_UPDATE_END_MINUTE,
    val liveUpdateLockscreenPersistent: Boolean = true,
    val excludeFromRecents: Boolean = false,
    val overdueAlertEnabled: Boolean = true,
    val overdueAlertDays: Int = 3,
    val autoAddNewStation: Boolean = true,
    val autoReadClipboardOnLaunch: Boolean = true,
    val hasExplicitAutoReadClipboardOnLaunch: Boolean = false,
    val notificationListenAllApps: Boolean = true,
    val excludedNotificationPackages: Set<String> = emptySet(),
    val includedNotificationPackages: Set<String> = emptySet(),
    val hasExplicitNotificationScope: Boolean = false,
    val showSubLocationGlobal: Boolean = true,
    val prioritizeSubLocationSort: Boolean = true,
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
    val appShortcutIds: List<String> = emptyList(),
    val remarkPresets: List<String> = SettingsDataStore.DEFAULT_REMARK_PRESETS,
    val hasExplicitRemarkPresets: Boolean = false,
    val showPendingPurchasesOnHome: Boolean = true,
    val hasExplicitShowPendingPurchasesOnHome: Boolean = false,
    val pendingPurchases: List<PendingPurchaseItem> = emptyList(),
    val hasExplicitPendingPurchases: Boolean = false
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

enum class BackupRestoreMode {
    OVERWRITE,
    MERGE
}

data class BackupRestoreOptions(
    val mode: BackupRestoreMode = BackupRestoreMode.OVERWRITE,
    val applySettingsOnMerge: Boolean = false
)

internal enum class UnclassifiedReason {
    NORMAL,
    STATION_NUMBER_CONFLICT,
    MISSING_SOURCE_RULE
}

internal data class BackupMergePlan(
    val itemsToInsert: List<PickupItemEntity>,
    val itemsToUpdate: List<PickupItemEntity>,
    val skippedItemCount: Int,
    val sourcesToUpsert: List<ProcessedSourceEntity>,
    val dismissedFingerprintsToDelete: List<String> = emptyList(),
    val mergedStationRules: List<StationRule>? = null,
    val backupStationMapping: Map<Int, Int> = emptyMap(),
    val currentStationMapping: Map<Int, Int> = emptyMap(),
    val pendingStationConfirmCount: Int = 0
)

data class BackupRestoreSummary(
    val itemCount: Int,
    val ruleCount: Int,
    val excludedTokenCount: Int,
    val refreshWarnings: List<String> = emptyList(),
    val normalizedOutOfRangeCount: Int = 0,
    val mode: BackupRestoreMode = BackupRestoreMode.OVERWRITE,
    val mergedAddedCount: Int = 0,
    val mergedUpdatedCount: Int = 0,
    val mergedSkippedCount: Int = 0,
    val pendingStationConfirmCount: Int = 0
)

enum class StartupRecoveryStatus {
    IDLE,
    RECOVERED,
    FAILED_LOCKED
}

data class StartupRecoveryReport(
    val status: StartupRecoveryStatus,
    val errorReason: String? = null
)

class RecoveryWriteBlockedException(reason: String) : IllegalStateException(reason)

internal enum class RestoreJournalStatus {
    NONE,
    PREPARING,
    COMMITTED
}

internal data class JournalRecoveryOutcome(
    val rolledBack: Boolean,
    val cleanedCommittedOnly: Boolean = false,
    val preservedUnreadableJournal: Boolean = false,
    val stillPreparing: Boolean = false,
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
    internal const val RESTORE_JOURNAL_TX_ID_KEY = "restoreJournalTxId"
    private val LEGACY_IGNORED_PROCESSED_KINDS = setOf(
        ProcessedSourceEntity.KIND_DONE_SIGNAL,
        ProcessedSourceEntity.KIND_DONE_SIGNAL_AMBIGUOUS,
        ProcessedSourceEntity.KIND_DONE_SIGNAL_CHANNEL
    )
    private val LEGACY_DONE_TEXT_REGEX = Regex("""(已取件|已签收|已被签收|签收成功|取件完成|已领取|已代收签收)""")
    private val ALLOWED_PROCESSED_KINDS = setOf(
        ProcessedSourceEntity.KIND_DISMISSED_PARCEL
    ) + LEGACY_IGNORED_PROCESSED_KINDS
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
            val effectiveRemarkMode = if (
                !settings.showProductRemark &&
                settings.productRemarkDisplayMode == io.github.mashirojkb.pickupcode.data.local.ProductRemarkDisplayMode.ALWAYS
            ) {
                io.github.mashirojkb.pickupcode.data.local.ProductRemarkDisplayMode.HIDDEN
            } else {
                settings.productRemarkDisplayMode
            }
            put("showProductRemark", effectiveRemarkMode != io.github.mashirojkb.pickupcode.data.local.ProductRemarkDisplayMode.HIDDEN)
            put("productRemarkDisplayMode", effectiveRemarkMode.key)
            put("showWidgetProductRemark", settings.showWidgetProductRemark)
            put("useOriginalBrandIcons", settings.useOriginalBrandIcons)
            put("autoDeleteScreenshotAfterOcr", settings.autoDeleteScreenshotAfterOcr)
            val effectiveSeasonalPref = if (
                !settings.seasonalThemeEnabled &&
                settings.seasonalThemePreference == io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.AUTO
            ) {
                io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.OFF
            } else {
                settings.seasonalThemePreference
            }
            put("seasonalThemeEnabled", effectiveSeasonalPref != io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.OFF)
            put("seasonalThemeMode", effectiveSeasonalPref.key)
            put("liveUpdateEnabled", settings.liveUpdateEnabled)
            put("liveUpdateMode", settings.liveUpdateMode.key)
            put("liveUpdateStartMinute", settings.liveUpdateStartMinute)
            put("liveUpdateEndMinute", settings.liveUpdateEndMinute)
            put("liveUpdateLockscreenPersistent", settings.liveUpdateLockscreenPersistent)
            put("excludeFromRecents", settings.excludeFromRecents)
            put("overdueAlertEnabled", settings.overdueAlertEnabled)
            put("overdueAlertDays", settings.overdueAlertDays)
            put("autoAddNewStation", settings.autoAddNewStation)
            put("autoReadClipboardOnLaunch", settings.autoReadClipboardOnLaunch)
            put("notificationListenAllApps", settings.notificationListenAllApps)
            put("excludedNotificationPackages", JSONArray(settings.excludedNotificationPackages.sorted()))
            put("includedNotificationPackages", JSONArray(settings.includedNotificationPackages.sorted()))
            put("showSubLocationGlobal", settings.showSubLocationGlobal)
            put("prioritizeSubLocationSort", settings.prioritizeSubLocationSort)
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
            val remarkPresetsArr = JSONArray()
            settings.remarkPresets.forEach { remarkPresetsArr.put(it) }
            put("remarkPresets", remarkPresetsArr)
            put("showPendingPurchasesOnHome", settings.showPendingPurchasesOnHome)
            put(
                "pendingPurchases",
                JSONArray(PendingPurchaseItem.serializeJson(settings.pendingPurchases, exportedAtMillis))
            )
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
                put("isAutoArchived", item.isAutoArchived && item.isPickedUp)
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
            if (src.kind in LEGACY_IGNORED_PROCESSED_KINDS) continue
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

            val hasExplicitRemarkPresets = prefsObj.has("remarkPresets") && !prefsObj.isNull("remarkPresets")
            val remarkPresets = if (hasExplicitRemarkPresets) {
                val presetArr = prefsObj.opt("remarkPresets") as? JSONArray
                    ?: error("preferences.remarkPresets 必须是数组")
                val parsed = mutableListOf<String>()
                for (i in 0 until presetArr.length()) {
                    val rawPreset = presetArr.opt(i) as? String
                        ?: error("preferences.remarkPresets[$i] 必须是字符串")
                    SettingsDataStore.normalizeRemarkPreset(rawPreset)?.let { parsed.add(it) }
                }
                parsed.distinctBy { it.lowercase() }.take(SettingsDataStore.MAX_REMARK_PRESETS)
            } else {
                SettingsDataStore.DEFAULT_REMARK_PRESETS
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

            fun parseOptionalPackageArray(key: String): Set<String> {
                if (!prefsObj.has(key) || prefsObj.isNull(key)) return emptySet()
                val arr = prefsObj.opt(key) as? JSONArray
                    ?: error("preferences.$key 必须是数组")
                val out = linkedSetOf<String>()
                for (i in 0 until arr.length()) {
                    val v = (arr.opt(i) as? String)?.trim().orEmpty()
                    if (v.isNotEmpty()) out.add(v)
                }
                return out
            }
            val excludedNotifPkgs = parseOptionalPackageArray("excludedNotificationPackages")
            val includedNotifPkgs = parseOptionalPackageArray("includedNotificationPackages")
            val hasExplicitNotificationScope =
                (prefsObj.has("notificationListenAllApps") && !prefsObj.isNull("notificationListenAllApps")) ||
                    (prefsObj.has("excludedNotificationPackages") && !prefsObj.isNull("excludedNotificationPackages")) ||
                    (prefsObj.has("includedNotificationPackages") && !prefsObj.isNull("includedNotificationPackages"))

            val hasExplicitShowPendingPurchasesOnHome =
                prefsObj.has("showPendingPurchasesOnHome") && !prefsObj.isNull("showPendingPurchasesOnHome")
            val showPendingPurchasesOnHome =
                optionalBoolean(prefsObj, "showPendingPurchasesOnHome", "preferences") ?: true
            val hasExplicitPendingPurchases =
                prefsObj.has("pendingPurchases") && !prefsObj.isNull("pendingPurchases")
            val pendingPurchases = if (hasExplicitPendingPurchases) {
                val purchasesArr = prefsObj.opt("pendingPurchases") as? JSONArray
                    ?: error("preferences.pendingPurchases 必须是数组")
                PendingPurchaseItem.parseJson(purchasesArr.toString())
            } else {
                emptyList()
            }
            val hasExplicitAutoReadClipboardOnLaunch =
                prefsObj.has("autoReadClipboardOnLaunch") && !prefsObj.isNull("autoReadClipboardOnLaunch")

            val prefs = LocalBackupPreferences(
                activeIconKey = optionalString(prefsObj, "activeIconKey", "preferences") ?: AppIconStyle.HARA.name,
                dailyRandomAppIcon = optionalBoolean(prefsObj, "dailyRandomAppIcon", "preferences") ?: false,
                pickupSortMode = PickupSortMode.fromKey(optionalString(prefsObj, "pickupSortMode", "preferences") ?: ""),
                enableStationCollapse = optionalBoolean(prefsObj, "enableStationCollapse", "preferences") ?: true,
                enableStationMarkAll = optionalBoolean(prefsObj, "enableStationMarkAll", "preferences") ?: true,
                showProductRemark = optionalBoolean(prefsObj, "showProductRemark", "preferences") ?: true,
                productRemarkDisplayMode = io.github.mashirojkb.pickupcode.data.local.ProductRemarkDisplayMode.fromKey(
                    raw = optionalString(prefsObj, "productRemarkDisplayMode", "preferences"),
                    fallbackLegacyEnabled = optionalBoolean(prefsObj, "showProductRemark", "preferences") ?: true
                ),
                showWidgetProductRemark = optionalBoolean(prefsObj, "showWidgetProductRemark", "preferences") ?: true,
                useOriginalBrandIcons = optionalBoolean(prefsObj, "useOriginalBrandIcons", "preferences") ?: false,
                autoDeleteScreenshotAfterOcr = optionalBoolean(prefsObj, "autoDeleteScreenshotAfterOcr", "preferences") ?: false,
                // 兼容历史备份中的旧字段 christmasThemeEnabled / newYearThemeEnabled / seasonalThemeEnabled（平滑兼容，不报错）
                seasonalThemeEnabled = io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.fromKey(
                    raw = optionalString(prefsObj, "seasonalThemeMode", "preferences"),
                    fallbackLegacyEnabled = optionalBoolean(prefsObj, "seasonalThemeEnabled", "preferences")
                        ?: optionalBoolean(prefsObj, "newYearThemeEnabled", "preferences")
                        ?: true
                ) != io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.OFF,
                seasonalThemePreference = io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.fromKey(
                    raw = optionalString(prefsObj, "seasonalThemeMode", "preferences"),
                    fallbackLegacyEnabled = optionalBoolean(prefsObj, "seasonalThemeEnabled", "preferences")
                        ?: optionalBoolean(prefsObj, "newYearThemeEnabled", "preferences")
                        ?: true
                ),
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
                autoReadClipboardOnLaunch = optionalBoolean(prefsObj, "autoReadClipboardOnLaunch", "preferences") ?: true,
                hasExplicitAutoReadClipboardOnLaunch = hasExplicitAutoReadClipboardOnLaunch,
                notificationListenAllApps = optionalBoolean(prefsObj, "notificationListenAllApps", "preferences") ?: true,
                excludedNotificationPackages = excludedNotifPkgs,
                includedNotificationPackages = includedNotifPkgs,
                hasExplicitNotificationScope = hasExplicitNotificationScope,
                showSubLocationGlobal = optionalBoolean(prefsObj, "showSubLocationGlobal", "preferences") ?: false,
                prioritizeSubLocationSort = optionalBoolean(prefsObj, "prioritizeSubLocationSort", "preferences") ?: false,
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
                appShortcutIds = shortcutIds,
                remarkPresets = remarkPresets,
                hasExplicitRemarkPresets = hasExplicitRemarkPresets,
                showPendingPurchasesOnHome = showPendingPurchasesOnHome,
                hasExplicitShowPendingPurchasesOnHome = hasExplicitShowPendingPurchasesOnHome,
                pendingPurchases = pendingPurchases,
                hasExplicitPendingPurchases = hasExplicitPendingPurchases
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
                val explicitAutoArchived = optionalBoolean(obj, "isAutoArchived", "pickupItems[$i]")
                val pickedUpAt = if (obj.has("pickedUpAt") && !obj.isNull("pickedUpAt")) {
                    val v = (obj.opt("pickedUpAt") as? Number)?.toLong()
                        ?: error("pickupItems[$i].pickedUpAt 类型无效")
                    v.takeIf { it > 0L }
                } else {
                    null
                }
                val createdAt = optionalLong(obj, "createdAt", "pickupItems[$i]") ?: now
                val updatedAt = optionalLong(obj, "updatedAt", "pickupItems[$i]") ?: createdAt
                // 仅当旧版 JSON 缺少显式 isAutoArchived 字段时，按严苛三时间戳完全一致 + SMS 非签收原文保守识别 v4.0.7 自动归档
                val inferredAutoArchived = explicitAutoArchived ?: (
                    isPickedUp &&
                        source == PickupItemEntity.SOURCE_SMS &&
                        pickedUpAt != null &&
                        createdAt > 0L &&
                        pickedUpAt == createdAt &&
                        updatedAt == createdAt &&
                        cleanRawMessage.isNotBlank() &&
                        !LEGACY_DONE_TEXT_REGEX.containsMatchIn(cleanRawMessage)
                    )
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
                        isAutoArchived = inferredAutoArchived && isPickedUp,
                        createdAt = createdAt,
                        updatedAt = updatedAt
                    )
                )
            }

            // 复用与数据库迁移一致的保守修复逻辑：既补全缺字段的 v1 旧备份，也修正 v4.0.4 旧算法错算的非空 originalCode/sourceFingerprint
            val v404RepairsById = PickupDatabase.resolveLegacyV404FingerprintRepairs(
                items.map {
                    PickupDatabase.LegacyV404FingerprintRow(
                        id = it.id,
                        code = it.code,
                        normalizedCode = it.normalizedCode,
                        rawMessage = it.rawMessage,
                        source = it.source,
                        createdAt = it.createdAt,
                        originalCode = it.originalCode,
                        sourceFingerprint = it.sourceFingerprint
                    )
                }
            )

            val finalizedItems = items.map { item ->
                val repair = v404RepairsById[item.id]
                val finalOrig = repair?.originalCode
                    ?: item.originalCode.ifEmpty { item.normalizedCode }
                val finalFp = repair?.sourceFingerprint
                    ?: item.sourceFingerprint.ifEmpty {
                        if (item.source == PickupItemEntity.SOURCE_SMS || item.source == PickupItemEntity.SOURCE_NOTIFICATION) {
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

            // 解析未过期防重墓碑记录（v2 必含，v1 可选向下兼容）；
            // 旧备份中仍未过期的 DISMISSED_PARCEL 统一升级为长期有效期，保留签收去重类短期 TTL。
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
                    // v4.0.17 下线自动核销，导入旧版备份时静默忽略残留的 KIND_DONE_SIGNAL* 墓碑记录
                    if (kind in LEGACY_IGNORED_PROCESSED_KINDS) continue
                    if (expiresAt > now && seenFps.add(fp)) {
                        val effectiveExpiresAt = if (kind == ProcessedSourceEntity.KIND_DISMISSED_PARCEL) {
                            maxOf(expiresAt, ProcessedSourceEntity.DISMISSED_PARCEL_PERMANENT_EXPIRES_AT)
                        } else {
                            expiresAt
                        }
                        parsedProcessedSources.add(
                            ProcessedSourceEntity(
                                fingerprint = fp,
                                kind = kind,
                                createdAt = createdAt,
                                expiresAt = effectiveExpiresAt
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
     * 1. 落盘带独立事务编号的回滚快照日志（PREPARING）并校验完整可读，随后再覆写 Room 与 DataStore；
     * 2. 两份存储全部写入完成后，先可靠持久化绑定同事务编号的 COMMITTED 标记，再尽力清理日志与标记；
     * 3. 若 DataStore 写入或 COMMITTED 标记写入任一失败，立即在 NonCancellable 区间同步回滚 Room 与 DataStore
     *    （覆盖全部被改写偏好键）；仅当两份旧状态均回滚成功后才结束日志，任一回滚失败均保留 PREPARING 快照供冷启动补偿。
     */
    internal suspend fun executeRestoreWithRollback(
        writeDatabase: suspend () -> Unit,
        writeSettings: suspend () -> Unit,
        rollbackDatabase: suspend () -> Unit,
        rollbackSettings: suspend () -> Unit = {},
        persistJournal: (suspend () -> Unit)? = null,
        markJournalCommitted: (suspend () -> Unit)? = null,
        clearJournal: (suspend () -> Unit)? = null
    ) {
        withContext(NonCancellable) {
            persistJournal?.invoke()
            var dbWritten = false
            var settingsWritten = false
            try {
                writeDatabase()
                dbWritten = true
                writeSettings()
                settingsWritten = true
                // 先可靠标记已提交，再清理文件；若此处标记失败，将进入 catch 同时回滚 Room 与 Settings
                markJournalCommitted?.invoke()
                runCatching { clearJournal?.invoke() }
            } catch (primaryErr: Throwable) {
                val rollbackErrors = mutableListOf<Throwable>()
                if (settingsWritten) {
                    try {
                        rollbackSettings()
                    } catch (err: Throwable) {
                        rollbackErrors.add(err)
                    }
                }
                if (dbWritten) {
                    try {
                        rollbackDatabase()
                    } catch (err: Throwable) {
                        rollbackErrors.add(err)
                    }
                }

                if (rollbackErrors.isNotEmpty()) {
                    // 任一存储回滚失败：严格保留 PREPARING 磁盘快照供下次冷启动补偿，绝不结束或清理日志
                    rollbackErrors.forEach { primaryErr.addSuppressed(it) }
                    if (primaryErr is kotlinx.coroutines.CancellationException) {
                        throw primaryErr
                    }
                    val detail = rollbackErrors.joinToString("；") { it.message ?: it.javaClass.simpleName }
                    val combined = IllegalStateException(
                        "${primaryErr.message ?: "恢复失败"}（回滚同时失败：$detail）",
                        primaryErr
                    )
                    rollbackErrors.forEach { combined.addSuppressed(it) }
                    throw combined
                }

                // 两份存储均已确认回到旧状态（或根本尚未写库）：先尽力标记结束再清理日志
                runCatching { markJournalCommitted?.invoke() }
                runCatching { clearJournal?.invoke() }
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

    private fun extractJournalTxId(journal: File): String? {
        if (!journal.exists() || !journal.isFile) return null
        return runCatching {
            val raw = journal.inputStream().use { readUtf8Unbounded(it) }
            val root = JSONObject(raw)
            root.optString(RESTORE_JOURNAL_TX_ID_KEY, "").trim().ifEmpty { null }
        }.getOrNull()
    }

    /**
     * 写新快照前严格检查既有日志状态：
     * - 遇到 COMMITTED：先按「日志本体 → 标记」顺序清理，清理失败直接拒绝开始新恢复（绝不把旧已提交日志降级回 PREPARING）；
     * - 遇到 PREPARING：直接拒绝开始新恢复（必须先完成或显式放弃待处理回滚，绝不覆盖未决快照）；
     * - 为每次恢复绑定唯一 transactionId，落盘临时文件校验可读可解析后再原子切换。
     */
    internal fun writeRestoreJournalAtomic(
        file: File,
        jsonContent: String,
        txId: String = UUID.randomUUID().toString()
    ): String {
        val parent = file.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()

        when (inspectRestoreJournalStatus(file)) {
            RestoreJournalStatus.COMMITTED -> {
                if (!clearRestoreJournalFiles(file)) {
                    error("无法清理上次已提交的恢复日志，已拒绝开始新的覆盖恢复")
                }
            }
            RestoreJournalStatus.PREPARING -> {
                error("存在未完成的旧恢复快照，请先完成或放弃待处理恢复后再导入")
            }
            RestoreJournalStatus.NONE -> Unit
        }

        val taggedJson = JSONObject(jsonContent).apply {
            put(RESTORE_JOURNAL_TX_ID_KEY, txId)
        }.toString()

        val tmp = File(parent, "${file.name}.tmp")
        tmp.writeText(taggedJson, Charsets.UTF_8)
        // 先校验临时文件可读可解析，再原子替换目标日志，避免任何写盘失败污染既有状态
        val verifyTmpRaw = tmp.inputStream().use { readUtf8Unbounded(it) }
        parseStrict(verifyTmpRaw).getOrThrow()

        if (!tmp.renameTo(file)) {
            file.writeText(taggedJson, Charsets.UTF_8)
            runCatching { tmp.delete() }
            val verifyRaw = file.inputStream().use { readUtf8Unbounded(it) }
            parseStrict(verifyRaw).getOrThrow()
        }
        return txId
    }

    internal fun markRestoreJournalCommittedAtomic(
        journal: File,
        txId: String = extractJournalTxId(journal) ?: "COMMITTED"
    ) {
        val parent = journal.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()
        val marker = journalCommittedMarkerFile(journal)
        val tmp = File(parent, "${marker.name}.tmp")
        tmp.writeText("$txId\n", Charsets.UTF_8)
        if (!tmp.renameTo(marker)) {
            marker.writeText("$txId\n", Charsets.UTF_8)
            runCatching { tmp.delete() }
        }
    }

    internal fun inspectRestoreJournalStatus(journal: File): RestoreJournalStatus {
        val marker = journalCommittedMarkerFile(journal)
        val hasJournal = journal.exists() && journal.isFile
        val hasMarker = marker.exists() && marker.isFile
        if (!hasJournal) {
            return if (hasMarker) RestoreJournalStatus.COMMITTED else RestoreJournalStatus.NONE
        }
        if (!hasMarker) {
            return RestoreJournalStatus.PREPARING
        }
        val markerContent = runCatching { marker.readText(Charsets.UTF_8).trim() }.getOrDefault("")
        val journalTxId = extractJournalTxId(journal)
        val matches = if (journalTxId != null) {
            markerContent == journalTxId
        } else {
            markerContent == "COMMITTED"
        }
        return if (matches) RestoreJournalStatus.COMMITTED else RestoreJournalStatus.PREPARING
    }

    /**
     * 清理日志与提交标记：严格先删日志本体再删 COMMITTED 标记。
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
     * - PREPARING：无上限读取并严格解析；无法读取/解析时保留原件绝不删除，并标记 stillPreparing = true；
     *   回滚成功后必须确认磁盘不再处于 PREPARING（标记提交或清理至少成功一项），否则返回 stillPreparing = true 阻止放行新写入。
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
                    val txId = runCatching {
                        JSONObject(raw).optString(RESTORE_JOURNAL_TX_ID_KEY, "").trim().ifEmpty { null }
                    }.getOrNull()
                    parseStrict(raw).getOrThrow() to txId
                }
                val (payload, txId) = parsedResult.getOrElse { err ->
                    // 严禁删除无法读取或解析失败的回滚日志，保留原件并汇报原因，保持锁定保护态
                    return JournalRecoveryOutcome(
                        rolledBack = false,
                        preservedUnreadableJournal = true,
                        stillPreparing = true,
                        errorReason = err.message ?: err.javaClass.simpleName
                    )
                }
                val rollbackResult = runCatching {
                    withContext(NonCancellable) {
                        applyRollback(payload)
                        // 回滚完成后先写绑定同 txId 的 COMMITTED 标记再删文件
                        runCatching {
                            if (txId != null) {
                                markRestoreJournalCommittedAtomic(journal, txId)
                            } else {
                                markRestoreJournalCommittedAtomic(journal, "COMMITTED")
                            }
                        }
                        runCatching { clearRestoreJournalFiles(journal) }
                    }
                }
                rollbackResult.fold(
                    onSuccess = {
                        if (inspectRestoreJournalStatus(journal) == RestoreJournalStatus.PREPARING) {
                            JournalRecoveryOutcome(
                                rolledBack = false,
                                stillPreparing = true,
                                errorReason = "回滚已写入但无法结束磁盘恢复日志，已暂停新写入以防下次启动重复覆盖"
                            )
                        } else {
                            JournalRecoveryOutcome(rolledBack = true)
                        }
                    },
                    onFailure = { err ->
                        JournalRecoveryOutcome(
                            rolledBack = false,
                            stillPreparing = inspectRestoreJournalStatus(journal) == RestoreJournalStatus.PREPARING,
                            errorReason = err.message ?: err.javaClass.simpleName
                        )
                    }
                )
            }
        }
    }

    private suspend fun syncExternalStateAfterRestore(
        app: PickupApplication,
        payload: LocalBackupPayload,
        applySettings: Boolean = true
    ): List<String> {
        val warnings = mutableListOf<String>()
        if (applySettings) {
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
        if (applySettings) {
            runCatching {
                AppShortcutsManager.syncDynamicShortcuts(
                    context = app,
                    selectedIds = payload.preferences.appShortcutIds,
                    useOriginalBrandIcons = payload.preferences.useOriginalBrandIcons
                )
            }.onFailure {
                warnings.add("快捷方式刷新失败")
            }
        }
        return warnings
    }

    private const val MERGE_MATCH_WINDOW_MILLIS =
        io.github.mashirojkb.pickupcode.data.repository.PickupRepository.RETENTION_SEVEN_DAYS_MILLIS

    /**
     * 共享的弱匹配时间与同码复用判断（正序/逆序严格对称）：
     * - 同码记录创建时间相差须小于 7 天；
     * - 若任一方为真实已核销（isAutoArchived == false），且另一方到件时间晚于其核销时间 + 60s 宽限期，
     *   视为真实核销后的同码复用新件，绝不折叠合并。
     */
    internal fun canWeakMatchInMerge(a: PickupItemEntity, b: PickupItemEntity): Boolean {
        val codeA = a.normalizedCode.ifBlank { ProcessedSourceEntity.normalizeCode(a.code) }
        val codeB = b.normalizedCode.ifBlank { ProcessedSourceEntity.normalizeCode(b.code) }
        if (codeA.isEmpty() || codeA != codeB) return false
        if (a.createdAt > 0L && b.createdAt > 0L && abs(a.createdAt - b.createdAt) >= MERGE_MATCH_WINDOW_MILLIS) {
            return false
        }
        val grace = io.github.mashirojkb.pickupcode.data.repository.PickupRepository.PICKED_UP_REUSE_GRACE_MILLIS
        if (a.isPickedUp && !a.isAutoArchived) {
            val pickedAt = a.pickedUpAt
            if (pickedAt != null && b.createdAt > 0L && b.createdAt > pickedAt + grace) {
                return false
            }
        }
        if (b.isPickedUp && !b.isAutoArchived) {
            val pickedAt = b.pickedUpAt
            if (pickedAt != null && a.createdAt > 0L && a.createdAt > pickedAt + grace) {
                return false
            }
        }
        return true
    }

    /**
     * 持有入库锁期间执行恢复，并在失败后若磁盘仍残留 PREPARING 快照，立即发布锁定状态阻断后续同进程写入。
     */
    internal suspend fun <T> runRestoreWithFailureLockGuard(
        journalFile: File,
        onLockWritesRequired: (String) -> Unit,
        block: suspend () -> T
    ): T {
        return try {
            block()
        } catch (err: Throwable) {
            if (inspectRestoreJournalStatus(journalFile) == RestoreJournalStatus.PREPARING) {
                onLockWritesRequired(
                    err.message ?: "存在未完成的备份恢复快照，已暂停新写入以保护数据"
                )
            }
            throw err
        }
    }

    internal data class StationMergeResolution(
        val mergedRules: List<StationRule>,
        val backupToTargetStation: Map<Int, Int>,
        val currentToTargetStation: Map<Int, Int>,
        val conflictBackupStations: Set<Int> = emptySet(),
        val conflictCurrentStations: Set<Int> = emptySet()
    )

    internal fun resolveStationRulesAndMappingForMerge(
        currentRules: List<StationRule>,
        backupRules: List<StationRule>,
        currentItems: List<PickupItemEntity>,
        applySettingsOnMerge: Boolean
    ): StationMergeResolution {
        val whitespaceRegex = Regex("""\s+""")
        fun normToken(raw: String): String = raw.trim().lowercase().replace(whitespaceRegex, "")
        fun ruleSignature(rule: StationRule): Pair<String, Set<String>> {
            val name = normToken(rule.displayName)
            val kws = rule.keywords.map { normToken(it) }.filter { it.isNotEmpty() }.toSet()
            return name to kws
        }

        val currentNameCounts = currentRules
            .filter { it.stationNumber in 1..SettingsDataStore.MAX_STATION_NUMBER }
            .map { normToken(it.displayName) }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
        val backupNameCounts = backupRules
            .filter { it.stationNumber in 1..SettingsDataStore.MAX_STATION_NUMBER }
            .map { normToken(it.displayName) }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()

        if (!applySettingsOnMerge) {
            // 保留本机设置：优先按「站名 + 归一化关键词」完整规则签名精确复用（防止含重名站的同一备份反复合并膨胀）；
            // 其次仅在双侧站名均唯一时按名称复用；同备份不同站号保持独立绝不折叠。
            val finalRules = currentRules.toMutableList()
            val usedNumbers = currentRules.mapTo(hashSetOf()) { it.stationNumber }
            val uniqueTargetNameToNumber = linkedMapOf<String, Int>()
            val targetBySignature = linkedMapOf<Pair<String, Set<String>>, MutableList<StationRule>>()
            currentRules.forEach { rule ->
                if (rule.stationNumber in 1..SettingsDataStore.MAX_STATION_NUMBER) {
                    val norm = normToken(rule.displayName)
                    if (norm.isNotEmpty() && currentNameCounts[norm] == 1) {
                        uniqueTargetNameToNumber[norm] = rule.stationNumber
                    }
                    val sig = ruleSignature(rule)
                    if (sig.first.isNotEmpty() || sig.second.isNotEmpty()) {
                        targetBySignature.getOrPut(sig) { mutableListOf() }.add(rule)
                    }
                }
            }
            val claimedTargetNumbers = hashSetOf<Int>()
            val backupMap = linkedMapOf<Int, Int>()
            val conflictBackups = linkedSetOf<Int>()
            for (rule in backupRules) {
                if (rule.stationNumber !in 1..SettingsDataStore.MAX_STATION_NUMBER) continue
                val sig = ruleSignature(rule)
                val sigCandidates = targetBySignature[sig].orEmpty().filter { it.stationNumber !in claimedTargetNumbers }
                val exactSigMatch = sigCandidates.firstOrNull { it.stationNumber == rule.stationNumber }
                    ?: sigCandidates.firstOrNull()
                if (exactSigMatch != null) {
                    claimedTargetNumbers.add(exactSigMatch.stationNumber)
                    backupMap[rule.stationNumber] = exactSigMatch.stationNumber
                    continue
                }
                val norm = normToken(rule.displayName)
                val canReuseByName = norm.isNotEmpty() &&
                    backupNameCounts[norm] == 1 &&
                    currentNameCounts[norm] == 1
                val sameNameTarget = if (canReuseByName) uniqueTargetNameToNumber[norm]?.takeIf { it !in claimedTargetNumbers } else null
                if (sameNameTarget != null) {
                    claimedTargetNumbers.add(sameNameTarget)
                    backupMap[rule.stationNumber] = sameNameTarget
                    continue
                }
                if (rule.stationNumber !in usedNumbers) {
                    usedNumbers.add(rule.stationNumber)
                    finalRules.add(rule)
                    backupMap[rule.stationNumber] = rule.stationNumber
                } else {
                    val freeNum = (1..SettingsDataStore.MAX_STATION_NUMBER).firstOrNull { it !in usedNumbers }
                    if (freeNum != null) {
                        usedNumbers.add(freeNum)
                        finalRules.add(rule.copy(stationNumber = freeNum))
                        backupMap[rule.stationNumber] = freeNum
                    } else {
                        backupMap[rule.stationNumber] = 0
                        conflictBackups.add(rule.stationNumber)
                    }
                }
            }
            return StationMergeResolution(
                mergedRules = finalRules,
                backupToTargetStation = backupMap,
                currentToTargetStation = emptyMap(),
                conflictBackupStations = conflictBackups,
                conflictCurrentStations = emptySet()
            )
        } else {
            // 应用备份设置：备份站号为主，优先完整规则签名精确复用，其次双侧站名均唯一时按名称复用
            val finalRules = backupRules.toMutableList()
            val usedNumbers = backupRules.mapTo(hashSetOf()) { it.stationNumber }
            val uniqueTargetNameToNumber = linkedMapOf<String, Int>()
            val targetBySignature = linkedMapOf<Pair<String, Set<String>>, MutableList<StationRule>>()
            backupRules.forEach { rule ->
                if (rule.stationNumber in 1..SettingsDataStore.MAX_STATION_NUMBER) {
                    val norm = normToken(rule.displayName)
                    if (norm.isNotEmpty() && backupNameCounts[norm] == 1) {
                        uniqueTargetNameToNumber[norm] = rule.stationNumber
                    }
                    val sig = ruleSignature(rule)
                    if (sig.first.isNotEmpty() || sig.second.isNotEmpty()) {
                        targetBySignature.getOrPut(sig) { mutableListOf() }.add(rule)
                    }
                }
            }
            val referencedCurrentNums = currentItems
                .map { it.stationNumber }
                .filter { it in 1..SettingsDataStore.MAX_STATION_NUMBER }
                .toSet()
            val claimedTargetNumbers = hashSetOf<Int>()
            val currentMap = linkedMapOf<Int, Int>()
            val conflictCurrents = linkedSetOf<Int>()
            for (rule in currentRules) {
                if (rule.stationNumber !in 1..SettingsDataStore.MAX_STATION_NUMBER) continue
                val sig = ruleSignature(rule)
                val sigCandidates = targetBySignature[sig].orEmpty().filter { it.stationNumber !in claimedTargetNumbers }
                val exactSigMatch = sigCandidates.firstOrNull { it.stationNumber == rule.stationNumber }
                    ?: sigCandidates.firstOrNull()
                if (exactSigMatch != null) {
                    claimedTargetNumbers.add(exactSigMatch.stationNumber)
                    currentMap[rule.stationNumber] = exactSigMatch.stationNumber
                    continue
                }
                val norm = normToken(rule.displayName)
                val canReuseByName = norm.isNotEmpty() &&
                    currentNameCounts[norm] == 1 &&
                    backupNameCounts[norm] == 1
                val sameNameTarget = if (canReuseByName) uniqueTargetNameToNumber[norm]?.takeIf { it !in claimedTargetNumbers } else null
                if (sameNameTarget != null) {
                    claimedTargetNumbers.add(sameNameTarget)
                    currentMap[rule.stationNumber] = sameNameTarget
                    continue
                }
                if (rule.stationNumber !in referencedCurrentNums) continue
                if (rule.stationNumber !in usedNumbers) {
                    usedNumbers.add(rule.stationNumber)
                    finalRules.add(rule)
                    currentMap[rule.stationNumber] = rule.stationNumber
                } else {
                    val freeNum = (1..SettingsDataStore.MAX_STATION_NUMBER).firstOrNull { it !in usedNumbers }
                    if (freeNum != null) {
                        usedNumbers.add(freeNum)
                        finalRules.add(rule.copy(stationNumber = freeNum))
                        currentMap[rule.stationNumber] = freeNum
                    } else {
                        currentMap[rule.stationNumber] = 0
                        conflictCurrents.add(rule.stationNumber)
                    }
                }
            }
            return StationMergeResolution(
                mergedRules = finalRules,
                backupToTargetStation = emptyMap(),
                currentToTargetStation = currentMap,
                conflictBackupStations = emptySet(),
                conflictCurrentStations = conflictCurrents
            )
        }
    }

    /**
     * 纯函数合并规划器（可单测，索引化近似 O(N) 复杂度，严格顺序无关）：
     * - 当传入本机站点规则时，先构建跨设备站号映射表（仅双侧站名均唯一时复用、同备份不同站保持独立、
     *   站满冲突或源规则缺失时降级为待确认未分站并禁止同码弱匹配），杜绝折叠丢件与跨站错合；
     * - 通过 sourceFingerprint 哈希索引与 normalizedCode 分桶索引，避免大备份 O(N²) 全表扫描；
     * - 分三阶段处理（1. 指纹精确匹配 → 2. 站点明确记录同站归并 → 3. 结合全量候选集决定正常未分站项归属），
     *   任意排列顺序均产出完全一致的条数、站点、手写备注与幂等再导入结果；
     * - 真实已核销后的同码复用新件正序/逆序均严格保留为两条独立记录；
     * - 真实已核销状态不被修改备注等普通编辑撤销，推定自动归档遇待取则恢复待取；
     * - 本机用户手工备注绝不被覆盖；同来源较新手动改码可保留，createdAt 合并防护 0L；
     * - 被合并吸收的副来源指纹同步写入 sourcesToUpsert，冲突的 DISMISSED 墓碑列入 dismissedFingerprintsToDelete。
     */
    internal fun planMergeRestore(
        currentItems: List<PickupItemEntity>,
        currentSources: List<ProcessedSourceEntity>,
        payload: LocalBackupPayload,
        nowMillis: Long = System.currentTimeMillis(),
        currentStationRules: List<StationRule> = emptyList(),
        applySettingsOnMerge: Boolean = false
    ): BackupMergePlan {
        class MergeSlot(
            var item: PickupItemEntity,
            val isExisting: Boolean,
            var unclassifiedReason: UnclassifiedReason = UnclassifiedReason.NORMAL,
            var removed: Boolean = false
        )

        val stationResolution = if (currentStationRules.isNotEmpty()) {
            resolveStationRulesAndMappingForMerge(
                currentRules = currentStationRules,
                backupRules = payload.stationRules,
                currentItems = currentItems,
                applySettingsOnMerge = applySettingsOnMerge
            )
        } else {
            null
        }
        val backupRuleNamesByNumber = payload.stationRules.associate { it.stationNumber to it.displayName }
        val currentRuleNamesByNumber = currentStationRules.associate { it.stationNumber to it.displayName }
        val hasStationCrossCheck = stationResolution != null

        fun persistedUnclassifiedReasonOf(item: PickupItemEntity): UnclassifiedReason = when {
            item.stationNumber > 0 -> UnclassifiedReason.NORMAL
            PickupItemEntity.isPendingStationConflict(item) -> UnclassifiedReason.STATION_NUMBER_CONFLICT
            PickupItemEntity.isPendingMissingRule(item) -> UnclassifiedReason.MISSING_SOURCE_RULE
            else -> UnclassifiedReason.NORMAL
        }

        fun remapItemStation(
            item: PickupItemEntity,
            mapping: Map<Int, Int>,
            conflictStations: Set<Int>,
            sourceRuleNames: Map<Int, String>,
            checkMissingSourceRule: Boolean
        ): Pair<PickupItemEntity, UnclassifiedReason> {
            if (item.stationNumber <= 0) {
                return item to persistedUnclassifiedReasonOf(item)
            }
            val mappedNum = mapping[item.stationNumber]
            if (mappedNum != null) {
                val baseName = PickupItemEntity.stripInternalStationTags(item.stationRawName)
                    .ifBlank { sourceRuleNames[item.stationNumber].orEmpty() }
                val isConflict = item.stationNumber in conflictStations
                val reason = if (isConflict) {
                    UnclassifiedReason.STATION_NUMBER_CONFLICT
                } else {
                    UnclassifiedReason.NORMAL
                }
                val finalRawName = item.stationRawName.ifBlank { baseName }
                val finalSender = if (isConflict) {
                    PickupItemEntity.encodePendingStationSender(
                        senderOrPackage = item.senderOrPackage,
                        tag = PickupItemEntity.STATION_PENDING_CONFLICT_TAG
                    )
                } else {
                    item.senderOrPackage
                }
                val remapped = if (
                    mappedNum != item.stationNumber ||
                    finalRawName != item.stationRawName ||
                    finalSender != item.senderOrPackage
                ) {
                    item.copy(
                        stationNumber = mappedNum,
                        stationRawName = finalRawName,
                        senderOrPackage = finalSender
                    )
                } else {
                    item
                }
                return remapped to reason
            }
            // 跨设备合并中包裹引用了源规则表里缺失的站号（无论是否作为基准侧均双向校验）：
            // 禁止直接沿用对端同编号借站合并，降级为待确认未分站并持久化标记（保持 stationRawName 纯净）
            if (checkMissingSourceRule && item.stationNumber !in sourceRuleNames) {
                val taggedSender = PickupItemEntity.encodePendingStationSender(
                    senderOrPackage = item.senderOrPackage,
                    tag = PickupItemEntity.STATION_PENDING_MISSING_RULE_TAG
                )
                return item.copy(
                    stationNumber = 0,
                    senderOrPackage = taggedSender
                ) to UnclassifiedReason.MISSING_SOURCE_RULE
            }
            return item to UnclassifiedReason.NORMAL
        }

        val slots = ArrayList<MergeSlot>(currentItems.size + payload.pickupItems.size)
        val byFingerprint = HashMap<String, Int>(currentItems.size + payload.pickupItems.size)
        val byNormCode = HashMap<String, MutableList<Int>>(currentItems.size + payload.pickupItems.size)
        val updatedById = LinkedHashMap<Long, PickupItemEntity>()
        val absorbedSecondarySources = LinkedHashMap<String, ProcessedSourceEntity>()
        var skippedCount = 0

        fun normCodeOf(item: PickupItemEntity): String =
            item.normalizedCode.ifBlank { ProcessedSourceEntity.normalizeCode(item.code) }

        fun indexSlot(slotIdx: Int, item: PickupItemEntity) {
            if (item.sourceFingerprint.isNotBlank()) {
                byFingerprint[item.sourceFingerprint] = slotIdx
            }
            val norm = normCodeOf(item)
            if (norm.isNotEmpty()) {
                val bucket = byNormCode.getOrPut(norm) { ArrayList(2) }
                if (slotIdx !in bucket) {
                    bucket.add(slotIdx)
                }
            }
        }

        val currentMapping = stationResolution?.currentToTargetStation.orEmpty()
        val conflictCurrents = stationResolution?.conflictCurrentStations.orEmpty()
        for (originalItem in currentItems) {
            val (mappedItem, reason) = remapItemStation(
                item = originalItem,
                mapping = currentMapping,
                conflictStations = conflictCurrents,
                sourceRuleNames = currentRuleNamesByNumber,
                checkMissingSourceRule = hasStationCrossCheck
            )
            val idx = slots.size
            slots.add(MergeSlot(item = mappedItem, isExisting = true, unclassifiedReason = reason))
            indexSlot(idx, mappedItem)
            if (mappedItem != originalItem) {
                updatedById[mappedItem.id] = mappedItem
            }
        }

        val backupMapping = stationResolution?.backupToTargetStation.orEmpty()
        val conflictBackups = stationResolution?.conflictBackupStations.orEmpty()
        val mappedBackupEntries = payload.pickupItems.map { item ->
            remapItemStation(
                item = item,
                mapping = backupMapping,
                conflictStations = conflictBackups,
                sourceRuleNames = backupRuleNamesByNumber,
                checkMissingSourceRule = hasStationCrossCheck
            )
        }

        fun mergeRecord(
            existing: PickupItemEntity,
            incoming: PickupItemEntity,
            matchedByFingerprint: Boolean
        ): PickupItemEntity {
            val (mergedPickedUp, mergedPickedUpAt, mergedAutoArchived) = when {
                existing.isPickedUp && incoming.isPickedUp -> {
                    val autoArchived = existing.isAutoArchived && incoming.isAutoArchived
                    val bestPickedUpAt = maxOf(existing.pickedUpAt ?: 0L, incoming.pickedUpAt ?: 0L)
                        .takeIf { it > 0L }
                    Triple(true, bestPickedUpAt, autoArchived)
                }
                existing.isPickedUp && !incoming.isPickedUp -> {
                    if (existing.isAutoArchived) {
                        Triple(false, null, false)
                    } else {
                        // 真实已核销状态不因另一副本改备注等普通编辑（updatedAt 较新）而被撤销
                        Triple(true, existing.pickedUpAt, false)
                    }
                }
                !existing.isPickedUp && incoming.isPickedUp -> {
                    if (incoming.isAutoArchived) {
                        Triple(false, null, false)
                    } else {
                        Triple(true, incoming.pickedUpAt, false)
                    }
                }
                else -> Triple(false, null, false)
            }

            val (mergedProduct, mergedCustomRemark) = when {
                // 本机用户手工填写的备注绝不被覆盖
                existing.isCustomRemark -> existing.productName to true
                incoming.isCustomRemark && incoming.productName.isNotBlank() -> incoming.productName to true
                existing.productName.isBlank() && incoming.productName.isNotBlank() -> incoming.productName to false
                else -> existing.productName to existing.isCustomRemark
            }

            val sameOriginalIdentity = matchedByFingerprint ||
                (existing.originalCode.isNotEmpty() && existing.originalCode == incoming.originalCode)
            val existingNorm = normCodeOf(existing)
            val incomingNorm = normCodeOf(incoming)
            val shouldAdoptManualEditedCode = sameOriginalIdentity &&
                existing.originalCode.isNotEmpty() &&
                existingNorm == existing.originalCode &&
                incomingNorm.isNotEmpty() &&
                incomingNorm != incoming.originalCode &&
                incoming.updatedAt > existing.updatedAt

            val mergedCode = if (shouldAdoptManualEditedCode) incoming.code else existing.code
            val mergedNormCode = if (shouldAdoptManualEditedCode) incomingNorm else existing.normalizedCode

            val mergedStation = if (existing.stationNumber == 0 && incoming.stationNumber in 1..100) {
                incoming.stationNumber
            } else {
                existing.stationNumber
            }
            val mergedStationRaw = existing.stationRawName.ifBlank { incoming.stationRawName }
            val mergedSubLoc = existing.subLocation.ifBlank { incoming.subLocation }
            val mergedCompany = existing.expressCompany.ifBlank { incoming.expressCompany }
            val mergedRawMsg = existing.rawMessage.ifBlank { incoming.rawMessage }
            val mergedSender = existing.senderOrPackage.ifBlank { incoming.senderOrPackage }
            val mergedOrig = existing.originalCode.ifBlank { incoming.originalCode }
            val mergedFp = existing.sourceFingerprint.ifBlank { incoming.sourceFingerprint }
            val mergedCreatedAt = if (existing.createdAt > 0L && incoming.createdAt > 0L) {
                minOf(existing.createdAt, incoming.createdAt)
            } else {
                maxOf(existing.createdAt, incoming.createdAt)
            }

            return existing.copy(
                code = mergedCode,
                normalizedCode = mergedNormCode,
                stationNumber = mergedStation,
                stationRawName = mergedStationRaw,
                subLocation = mergedSubLoc,
                expressCompany = mergedCompany,
                productName = mergedProduct,
                isCustomRemark = mergedCustomRemark,
                rawMessage = mergedRawMsg,
                senderOrPackage = mergedSender,
                originalCode = mergedOrig,
                sourceFingerprint = mergedFp,
                isPickedUp = mergedPickedUp,
                pickedUpAt = mergedPickedUpAt,
                isAutoArchived = mergedAutoArchived,
                createdAt = mergedCreatedAt,
                updatedAt = maxOf(existing.updatedAt, incoming.updatedAt)
            )
        }

        fun recordAbsorbedSecondarySource(incoming: PickupItemEntity, merged: PickupItemEntity) {
            val incomingFp = incoming.sourceFingerprint
            val primaryFp = merged.sourceFingerprint
            if (incomingFp.isBlank() || primaryFp.isBlank() || incomingFp == primaryFp) return
            val createdAt = incoming.createdAt.takeIf { it > 0L } ?: nowMillis
            absorbedSecondarySources.putIfAbsent(
                incomingFp,
                ProcessedSourceEntity(
                    fingerprint = incomingFp,
                    kind = ProcessedSourceEntity.KIND_DISMISSED_PARCEL,
                    createdAt = createdAt,
                    expiresAt = ProcessedSourceEntity.DISMISSED_PARCEL_PERMANENT_EXPIRES_AT
                )
            )
        }

        fun mergeIntoSlot(slotIdx: Int, incoming: PickupItemEntity, matchedByFp: Boolean) {
            val slot = slots[slotIdx]
            val current = slot.item
            val merged = mergeRecord(current, incoming, matchedByFp)
            recordAbsorbedSecondarySource(incoming, merged)
            if (slot.isExisting) {
                if (merged != current) {
                    slot.item = merged
                    indexSlot(slotIdx, merged)
                    updatedById[merged.id] = merged
                } else {
                    skippedCount++
                }
            } else {
                val normalizedInsert = merged.copy(id = 0L)
                slot.item = normalizedInsert
                indexSlot(slotIdx, normalizedInsert)
                skippedCount++
            }
        }

        fun deterministicSortKey(item: PickupItemEntity): String =
            "${item.stationNumber.toString().padStart(3, '0')}|${item.createdAt.toString().padStart(15, '0')}|${item.updatedAt.toString().padStart(15, '0')}|${normCodeOf(item)}|${item.sourceFingerprint}|${item.productName}"

        // 阶段 1：来源指纹精确匹配（优先归并同指纹记录，完全顺序无关）
        val remainingAfterFp = ArrayList<Pair<PickupItemEntity, UnclassifiedReason>>(mappedBackupEntries.size)
        val sortedForPhase1 = mappedBackupEntries.sortedBy { deterministicSortKey(it.first) }
        for (entry in sortedForPhase1) {
            val backupItem = entry.first
            val fpHit = if (backupItem.sourceFingerprint.isNotBlank()) {
                byFingerprint[backupItem.sourceFingerprint]?.takeIf { !slots[it].removed }
            } else {
                null
            }
            if (fpHit != null) {
                mergeIntoSlot(fpHit, backupItem, matchedByFp = true)
            } else {
                remainingAfterFp.add(entry)
            }
        }

        // 阶段 2：先处理所有站点明确（stationNumber > 0）的记录，仅允许同站弱匹配，绝不提前吞并任何未分站项
        val explicitStationBackups = remainingAfterFp
            .filter { it.first.stationNumber > 0 }
            .sortedBy { deterministicSortKey(it.first) }
        val unclassifiedBackups = remainingAfterFp
            .filter { it.first.stationNumber <= 0 }
            .sortedBy { deterministicSortKey(it.first) }

        for ((backupItem, _) in explicitStationBackups) {
            // 同批次内可能出现相同指纹
            val fpHit = if (backupItem.sourceFingerprint.isNotBlank()) {
                byFingerprint[backupItem.sourceFingerprint]?.takeIf { !slots[it].removed }
            } else {
                null
            }
            if (fpHit != null) {
                mergeIntoSlot(fpHit, backupItem, matchedByFp = true)
                continue
            }
            val norm = normCodeOf(backupItem)
            val bucket = byNormCode[norm].orEmpty().filter { !slots[it].removed }
            val sameStationMatches = bucket.filter { idx ->
                val target = slots[idx].item
                target.stationNumber == backupItem.stationNumber && canWeakMatchInMerge(target, backupItem)
            }
            val matchIdx = when (sameStationMatches.size) {
                0 -> -1
                1 -> sameStationMatches.first()
                else -> sameStationMatches.minByOrNull { idx ->
                    abs(slots[idx].item.createdAt - backupItem.createdAt)
                } ?: -1
            }
            if (matchIdx >= 0) {
                mergeIntoSlot(matchIdx, backupItem, matchedByFp = false)
            } else {
                val normalizedInsert = backupItem.copy(id = 0L)
                val newIdx = slots.size
                slots.add(MergeSlot(item = normalizedInsert, isExisting = false))
                indexSlot(newIdx, normalizedInsert)
            }
        }

        // 阶段 3A：所有明确站点记录均已就位后，检查本机原有的「正常未分站」记录是否能唯一归入某个明确站点新记录
        // 编号冲突或源规则缺失导致的待确认项（unclassifiedReason != NORMAL）禁止弱匹配
        for (existingIdx in slots.indices) {
            val slot = slots[existingIdx]
            if (slot.removed || !slot.isExisting || slot.item.stationNumber != 0) continue
            if (slot.unclassifiedReason != UnclassifiedReason.NORMAL) continue
            val norm = normCodeOf(slot.item)
            val bucket = byNormCode[norm].orEmpty().filter { it != existingIdx && !slots[it].removed }
            val compatibleExplicit = bucket.filter { idx ->
                val candidate = slots[idx].item
                candidate.stationNumber > 0 && canWeakMatchInMerge(slot.item, candidate)
            }
            val distinctStations = compatibleExplicit.mapTo(hashSetOf()) { slots[it].item.stationNumber }
            // 仅当本机+备份全量明确候选全部指向唯一站点且目标为单一新记录时才吸收，跨站多候选保持独立
            if (distinctStations.size == 1 && compatibleExplicit.size == 1) {
                val targetIdx = compatibleExplicit.first()
                val targetSlot = slots[targetIdx]
                if (!targetSlot.isExisting) {
                    val merged = mergeRecord(slot.item, targetSlot.item, matchedByFingerprint = false)
                    recordAbsorbedSecondarySource(targetSlot.item, merged)
                    targetSlot.removed = true
                    if (merged != slot.item) {
                        slot.item = merged
                        indexSlot(existingIdx, merged)
                        updatedById[merged.id] = merged
                    }
                    skippedCount++
                }
            }
        }

        // 阶段 3B：最后结合全部候选集处理备份中的未分站记录；
        // - 编号冲突 / 源规则缺失（unclassifiedReason != NORMAL）：禁止任何弱匹配，原样保留原站名和独立记录；
        // - 正常未分站（NORMAL）：存在多个不同明确站点或目标为非正常未分站时保留独立记录。
        for ((backupItem, reason) in unclassifiedBackups) {
            val fpHit = if (backupItem.sourceFingerprint.isNotBlank()) {
                byFingerprint[backupItem.sourceFingerprint]?.takeIf { !slots[it].removed }
            } else {
                null
            }
            if (fpHit != null) {
                mergeIntoSlot(fpHit, backupItem, matchedByFp = true)
                continue
            }
            if (reason != UnclassifiedReason.NORMAL) {
                val normalizedInsert = backupItem.copy(id = 0L)
                val newIdx = slots.size
                slots.add(MergeSlot(item = normalizedInsert, isExisting = false, unclassifiedReason = reason))
                indexSlot(newIdx, normalizedInsert)
                continue
            }
            val norm = normCodeOf(backupItem)
            val bucket = byNormCode[norm].orEmpty().filter { !slots[it].removed }
            val validIndices = bucket.filter { idx ->
                val targetSlot = slots[idx]
                targetSlot.unclassifiedReason == UnclassifiedReason.NORMAL &&
                    canWeakMatchInMerge(targetSlot.item, backupItem)
            }
            val distinctStations = validIndices
                .map { slots[it].item.stationNumber }
                .filter { it > 0 }
                .toSet()

            if (distinctStations.size <= 1 && validIndices.size == 1) {
                mergeIntoSlot(validIndices.first(), backupItem, matchedByFp = false)
            } else {
                val normalizedInsert = backupItem.copy(id = 0L)
                val newIdx = slots.size
                slots.add(MergeSlot(item = normalizedInsert, isExisting = false, unclassifiedReason = UnclassifiedReason.NORMAL))
                indexSlot(newIdx, normalizedInsert)
            }
        }

        val pendingStationConfirmCount = slots.count { !it.removed && it.unclassifiedReason != UnclassifiedReason.NORMAL }

        val itemsToInsert = slots.asSequence()
            .filter { !it.removed && !it.isExisting }
            .map { it.item }
            .toList()

        val activeItemFingerprints = buildSet {
            slots.forEach { slot ->
                if (!slot.removed && slot.item.sourceFingerprint.isNotBlank()) {
                    add(slot.item.sourceFingerprint)
                }
            }
        }
        val currentSourceByFp = currentSources.associateBy { it.fingerprint }
        val mergedCandidateSources = LinkedHashMap<String, ProcessedSourceEntity>()
        fun offerCandidateSource(src: ProcessedSourceEntity) {
            if (src.expiresAt <= nowMillis || src.fingerprint.isBlank()) return
            if (src.kind == ProcessedSourceEntity.KIND_DISMISSED_PARCEL && src.fingerprint in activeItemFingerprints) {
                return
            }
            val prev = mergedCandidateSources[src.fingerprint]
            if (prev == null || src.expiresAt > prev.expiresAt) {
                mergedCandidateSources[src.fingerprint] = src
            }
        }
        payload.processedSources.forEach(::offerCandidateSource)
        absorbedSecondarySources.values.forEach(::offerCandidateSource)

        val sourcesToUpsert = mergedCandidateSources.values.filter { src ->
            val existingSrc = currentSourceByFp[src.fingerprint]
            existingSrc == null || src.expiresAt > existingSrc.expiresAt
        }

        val dismissedFingerprintsToDelete = currentSources.asSequence()
            .filter {
                it.kind == ProcessedSourceEntity.KIND_DISMISSED_PARCEL &&
                    it.fingerprint.isNotBlank() &&
                    it.fingerprint in activeItemFingerprints
            }
            .map { it.fingerprint }
            .distinct()
            .toList()

        return BackupMergePlan(
            itemsToInsert = itemsToInsert,
            itemsToUpdate = updatedById.values.toList(),
            skippedItemCount = skippedCount,
            sourcesToUpsert = sourcesToUpsert,
            dismissedFingerprintsToDelete = dismissedFingerprintsToDelete,
            mergedStationRules = stationResolution?.mergedRules,
            backupStationMapping = backupMapping,
            currentStationMapping = currentMapping,
            pendingStationConfirmCount = pendingStationConfirmCount
        )
    }

    /**
     * 冷启动自愈检查（返回完整三态报告）：
     * - IDLE：无日志或仅清理了已提交日志，可正常开放写入；
     * - RECOVERED：已完整回滚中断恢复并同步全部外围状态，可正常开放写入（调用方无需重复刷新外围通知）；
     * - FAILED_LOCKED：磁盘仍处于 PREPARING，上层必须阻断新写入并向用户提供重试/导出/放弃出口。
     */
    suspend fun recoverInterruptedRestoreReport(context: Context): StartupRecoveryReport =
        withContext(Dispatchers.IO) {
            val app = context.applicationContext as? PickupApplication
                ?: return@withContext StartupRecoveryReport(StartupRecoveryStatus.IDLE)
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
                return@withContext StartupRecoveryReport(StartupRecoveryStatus.RECOVERED)
            }
            if (outcome.stillPreparing) {
                return@withContext StartupRecoveryReport(
                    status = StartupRecoveryStatus.FAILED_LOCKED,
                    errorReason = outcome.errorReason ?: "存在未完成的备份恢复日志"
                )
            }
            StartupRecoveryReport(StartupRecoveryStatus.IDLE)
        }

    suspend fun recoverInterruptedRestoreIfNeeded(context: Context): Boolean =
        recoverInterruptedRestoreReport(context).status == StartupRecoveryStatus.RECOVERED

    /**
     * 供用户在恢复失败弹窗中显式选择「放弃旧快照继续使用」时调用：
     * 安全结束并清理磁盘恢复日志，随后解除写入保护态。
     */
    suspend fun abandonPendingRecoveryJournal(context: Context): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val app = context.applicationContext as PickupApplication
            val file = journalFile(app)
            app.repository.withIngestLockForStartupRecovery {
                val txId = extractJournalTxId(file) ?: "COMMITTED"
                runCatching { markRestoreJournalCommittedAtomic(file, txId) }
                clearRestoreJournalFiles(file)
                if (inspectRestoreJournalStatus(file) == RestoreJournalStatus.PREPARING) {
                    error("无法清理或标记旧恢复日志，请检查存储空间权限后重试")
                }
            }
        }
    }

    suspend fun exportToUri(context: Context, targetUri: Uri): Result<BackupRestoreSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val app = context.applicationContext as PickupApplication
                val now = System.currentTimeMillis()
                // 导出为只读操作：即使处于启动恢复失败的写入保护态，也允许用户先导出当前数据备份脱困
                val (settings, items, sources) = app.repository.withReadLockAllowingRecoveryLocked {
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
                app.ensureWriteAllowed()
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
     * - 写库前先核查并落盘绑定独立 transactionId 的临时保险副本（PREPARING），NonCancellable 区间内串行提交 Room + DataStore；
     * - 若设置写入或 COMMITTED 标记任一失败，同时回滚 Room 与 DataStore 全部原始偏好键；
     * - 图标、桌面组件、实况通知、打烊提醒与快捷方式刷新隔离容错，失败返回告警不破坏已落库数据。
     */
    suspend fun applyRestorePayload(
        context: Context,
        payload: LocalBackupPayload,
        options: BackupRestoreOptions = BackupRestoreOptions()
    ): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val app = context.applicationContext as PickupApplication
            val file = journalFile(app)
            val isMerge = options.mode == BackupRestoreMode.MERGE
            val applySettings = !isMerge || options.applySettingsOnMerge
            var mergedAdded = 0
            var mergedUpdated = 0
            var mergedSkipped = 0
            var pendingStationConfirmCount = 0
            var effectiveRuleCount = payload.stationRules.size
            var effectiveExcludedTokenCount = payload.excludedTokens.size

            app.repository.withIngestLock {
                val dao = app.database.pickupDao()
                val now = System.currentTimeMillis()
                val previousRawPrefs = app.settingsDataStore.captureRawPreferencesSnapshot()
                val previousSettings = app.settingsDataStore.settingsFlow.first()
                effectiveExcludedTokenCount = if (applySettings) {
                    payload.excludedTokens.size
                } else {
                    previousSettings.excludedCodeTokens.size
                }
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
                val mergePlan = if (isMerge) {
                    planMergeRestore(
                        currentItems = previousItems,
                        currentSources = previousSources,
                        payload = payload,
                        nowMillis = now,
                        currentStationRules = previousSettings.stationRules,
                        applySettingsOnMerge = applySettings
                    )
                } else {
                    null
                }
                val referencedStationNumbersAfterMerge: Set<Int> = if (mergePlan != null && applySettings) {
                    val updatedById = mergePlan.itemsToUpdate.associateBy { it.id }
                    buildSet {
                        previousItems.forEach { old ->
                            val effective = updatedById[old.id] ?: old
                            if (effective.stationNumber in 1..SettingsDataStore.MAX_STATION_NUMBER) {
                                add(effective.stationNumber)
                            }
                        }
                        mergePlan.itemsToInsert.forEach { inserted ->
                            if (inserted.stationNumber in 1..SettingsDataStore.MAX_STATION_NUMBER) {
                                add(inserted.stationNumber)
                            }
                        }
                    }
                } else {
                    emptySet()
                }

                var activeTxId = ""
                runRestoreWithFailureLockGuard(
                    journalFile = file,
                    onLockWritesRequired = { reason -> app.lockWritesAfterFailedRestore(reason) }
                ) {
                    executeRestoreWithRollback(
                        persistJournal = {
                            activeTxId = writeRestoreJournalAtomic(file, journalJson)
                        },
                        writeDatabase = {
                            app.database.withTransaction {
                                if (mergePlan != null) {
                                    if (mergePlan.itemsToInsert.isNotEmpty()) {
                                        dao.insertAll(mergePlan.itemsToInsert)
                                    }
                                    for (updated in mergePlan.itemsToUpdate) {
                                        dao.update(updated)
                                    }
                                    for (fp in mergePlan.dismissedFingerprintsToDelete) {
                                        dao.deleteProcessedSourceByFingerprint(fp)
                                    }
                                    if (mergePlan.sourcesToUpsert.isNotEmpty()) {
                                        dao.insertProcessedSources(mergePlan.sourcesToUpsert)
                                    }
                                    mergedAdded = mergePlan.itemsToInsert.size
                                    mergedUpdated = mergePlan.itemsToUpdate.size
                                    mergedSkipped = mergePlan.skippedItemCount
                                    pendingStationConfirmCount = mergePlan.pendingStationConfirmCount
                                } else {
                                    dao.deleteAllItems()
                                    dao.deleteAllProcessedSources()
                                    if (payload.pickupItems.isNotEmpty()) {
                                        dao.insertAll(payload.pickupItems)
                                    }
                                    if (payload.processedSources.isNotEmpty()) {
                                        dao.insertProcessedSources(payload.processedSources)
                                    }
                                }
                            }
                        },
                        writeSettings = {
                            if (applySettings) {
                                effectiveRuleCount = app.settingsDataStore.restoreFromBackup(
                                    payload = payload,
                                    preserveReferencedStationNumbers = referencedStationNumbersAfterMerge,
                                    overrideStationRules = mergePlan?.mergedStationRules
                                )
                            } else if (mergePlan?.mergedStationRules != null) {
                                effectiveRuleCount = app.settingsDataStore.replaceStationRulesForMerge(
                                    mergePlan.mergedStationRules
                                )
                                if (payload.preferences.hasExplicitPendingPurchases) {
                                    app.settingsDataStore.mergePendingPurchasesFromBackup(
                                        payload.preferences.pendingPurchases,
                                        now
                                    )
                                }
                            } else {
                                val appendedRules = app.settingsDataStore.mergeMissingStationRulesFromBackup(payload.stationRules)
                                effectiveRuleCount = previousSettings.stationRules.size + appendedRules
                                if (payload.preferences.hasExplicitPendingPurchases) {
                                    app.settingsDataStore.mergePendingPurchasesFromBackup(
                                        payload.preferences.pendingPurchases,
                                        now
                                    )
                                }
                            }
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
                        rollbackSettings = {
                            app.settingsDataStore.restoreRawPreferencesSnapshot(previousRawPrefs)
                        },
                        markJournalCommitted = {
                            markRestoreJournalCommittedAtomic(file, activeTxId)
                        },
                        clearJournal = {
                            clearRestoreJournalFiles(file)
                        }
                    )
                }
            }

            val warnings = syncExternalStateAfterRestore(
                app = app,
                payload = payload,
                applySettings = applySettings
            ).toMutableList()
            if (payload.normalizedOutOfRangeCount > 0) {
                warnings.add("已将 ${payload.normalizedOutOfRangeCount} 处越界快递房记录归入待分类")
            }
            if (pendingStationConfirmCount > 0) {
                warnings.add("另有 $pendingStationConfirmCount 件包裹站点待确认，已保留原站名")
            }

            BackupRestoreSummary(
                itemCount = if (isMerge) mergedAdded + mergedUpdated else payload.pickupItems.size,
                ruleCount = effectiveRuleCount,
                excludedTokenCount = effectiveExcludedTokenCount,
                refreshWarnings = warnings,
                normalizedOutOfRangeCount = payload.normalizedOutOfRangeCount,
                mode = options.mode,
                mergedAddedCount = mergedAdded,
                mergedUpdatedCount = mergedUpdated,
                mergedSkippedCount = mergedSkipped,
                pendingStationConfirmCount = pendingStationConfirmCount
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
