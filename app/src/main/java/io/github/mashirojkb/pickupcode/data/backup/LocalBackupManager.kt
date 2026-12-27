package io.github.mashirojkb.pickupcode.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import io.github.mashirojkb.pickupcode.PickupApplication
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.HomeSectionType
import io.github.mashirojkb.pickupcode.data.local.LiveUpdateMode
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.ProcessedSourceEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationBusinessHours
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.CustomSubLocationRule
import io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor
import io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.util.AppIconManager
import io.github.mashirojkb.pickupcode.util.AppIconStyle
import io.github.mashirojkb.pickupcode.util.AppLanguage
import io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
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
    val pickupItems: List<PickupItemEntity>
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
    val refreshWarnings: List<String> = emptyList()
)

/**
 * 零存储权限本地全量 JSON 备份与恢复管理器（基于系统 SAF CreateDocument / OpenDocument）。
 * - 严格按版本校验根对象、必需数组及每条记录，拒绝不完整或损坏文件；
 * - 保留合法空规则/空包裹列表，覆盖前支持对比预览；
 * - Room 与 DataStore 串行写入并在失败时自动回滚快照，避免分裂状态。
 */
object LocalBackupManager {

    const val CURRENT_SCHEMA_VERSION = 1
    private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd")

    fun defaultBackupFileName(
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val dateStr = Instant.ofEpochMilli(nowMillis).atZone(zoneId).toLocalDate().format(DATE_FORMATTER)
        return "pickupcode-backup-$dateStr.json"
    }

    fun serialize(
        settings: AppSettings,
        items: List<PickupItemEntity>,
        activeIconKey: String = AppIconStyle.HARA.name,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject()
        root.put("schemaVersion", CURRENT_SCHEMA_VERSION)
        root.put("exportedAtMillis", exportedAtMillis)

        val rulesArr = JSONArray()
        for (rule in settings.stationRules) {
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
            val obj = JSONObject().apply {
                put("code", item.code)
                put("stationNumber", item.stationNumber)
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

        return root.toString(2)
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
            for (i in 0 until rulesArr.length()) {
                val obj = rulesArr.opt(i) as? JSONObject
                    ?: error("stationRules[$i] 必须是对象")
                val num = requireIntInRange(obj, "stationNumber", 1..100, "stationRules[$i]")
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
                    requireIntInRange(obj, "stationNumber", 0..100, "pickupItems[$i]")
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
                val originalCode = (optionalString(obj, "originalCode", "pickupItems[$i]") ?: "")
                    .trim()
                    .uppercase()
                    .ifEmpty { normCode }
                val explicitFp = (optionalString(obj, "sourceFingerprint", "pickupItems[$i]") ?: "").trim()
                val fingerprint = explicitFp.ifEmpty {
                    if (source == PickupItemEntity.SOURCE_SMS || source == PickupItemEntity.SOURCE_NOTIFICATION) {
                        ProcessedSourceEntity.computeParcelSourceFingerprint(
                            rawMessage = cleanRawMessage,
                            createdAt = createdAt,
                            originalCode = originalCode
                        )
                    } else {
                        ""
                    }
                }

                items.add(
                    PickupItemEntity(
                        id = 0L,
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
                        originalCode = originalCode,
                        sourceFingerprint = fingerprint,
                        isPickedUp = isPickedUp,
                        pickedUpAt = pickedUpAt,
                        createdAt = createdAt,
                        updatedAt = updatedAt
                    )
                )
            }

            // 严格保留合法的空规则列表，绝不擅自替换为默认 8 个快递房
            LocalBackupPayload(
                schemaVersion = schemaVersion,
                exportedAtMillis = exportedAt,
                stationRules = rules,
                excludedTokens = excluded.distinct(),
                preferences = prefs,
                pickupItems = items
            )
        }
    }

    fun parse(rawJson: String): LocalBackupPayload? = parseStrict(rawJson).getOrNull()

    /**
     * 原子化恢复协调器（核心可测试函数）：
     * 1. 先执行 Room 写入；
     * 2. 再执行 DataStore 写入；
     * 3. 若 DataStore 写入失败，立即用快照回滚 Room，杜绝“新包裹配旧规则”分裂状态。
     */
    internal suspend fun executeRestoreWithRollback(
        writeDatabase: suspend () -> Unit,
        writeSettings: suspend () -> Unit,
        rollbackDatabase: suspend () -> Unit
    ) {
        writeDatabase()
        try {
            writeSettings()
        } catch (settingsErr: Throwable) {
            runCatching { rollbackDatabase() }
            throw settingsErr
        }
    }

    suspend fun exportToUri(context: Context, targetUri: Uri): Result<BackupRestoreSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val app = context.applicationContext as PickupApplication
                val settings = app.settingsDataStore.settingsFlow.first()
                val items = app.database.pickupDao().getAllItemsSnapshot()
                val activeIcon = AppIconManager.getActiveIconStyle(app).name
                val json = serialize(settings = settings, items = items, activeIconKey = activeIcon)
                app.contentResolver.openOutputStream(targetUri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                    out.flush()
                } ?: error("无法写入目标文件")
                BackupRestoreSummary(
                    itemCount = items.size,
                    ruleCount = settings.stationRules.size,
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
                val rawJson = app.contentResolver.openInputStream(sourceUri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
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
     * - Room 提交后若 DataStore 写入失败则自动回滚 Room 快照；
     * - 图标、桌面组件与实况通知刷新隔离容错，失败返回告警不破坏已落库数据。
     */
    suspend fun applyRestorePayload(
        context: Context,
        payload: LocalBackupPayload
    ): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val app = context.applicationContext as PickupApplication
            app.repository.withIngestLock {
                val dao = app.database.pickupDao()
                val previousItems = dao.getAllItemsSnapshot()
                val previousSources = dao.getAllProcessedSourcesSnapshot()

                executeRestoreWithRollback(
                    writeDatabase = {
                        app.database.withTransaction {
                            dao.deleteAllItems()
                            dao.deleteAllProcessedSources()
                            if (payload.pickupItems.isNotEmpty()) {
                                dao.insertAll(payload.pickupItems)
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
                    }
                )
            }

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
                PickupWidgetProvider.notifyWidgetDataChangedSync(app)
            }.onFailure {
                warnings.add("桌面组件刷新失败")
            }
            runCatching {
                PickupLiveUpdateManager.syncLiveUpdateSync(app)
            }.onFailure {
                warnings.add("通知刷新失败")
            }

            BackupRestoreSummary(
                itemCount = payload.pickupItems.size,
                ruleCount = payload.stationRules.size,
                excludedTokenCount = payload.excludedTokens.size,
                refreshWarnings = warnings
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

    private fun requireIntInRange(obj: JSONObject, key: String, range: IntRange, path: String): Int {
        if (!obj.has(key) || obj.isNull(key)) {
            error("$path.$key 缺失")
        }
        val num = (obj.opt(key) as? Number)?.let { n ->
            val d = n.toDouble()
            if (d == d.toInt().toDouble()) n.toInt() else null
        } ?: error("$path.$key 必须是整数")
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
