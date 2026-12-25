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
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationBusinessHours
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.CustomSubLocationRule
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

data class BackupRestoreSummary(
    val itemCount: Int,
    val ruleCount: Int,
    val excludedTokenCount: Int
)

/**
 * 零存储权限本地全量 JSON 备份与恢复管理器（基于系统 SAF CreateDocument / OpenDocument）。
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
                put("expressCompany", item.expressCompany)
                put("productName", item.productName)
                put("isCustomRemark", item.isCustomRemark)
                put("rawMessage", item.rawMessage)
                put("source", item.source)
                put("senderOrPackage", item.senderOrPackage)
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

    fun parse(rawJson: String): LocalBackupPayload? {
        return runCatching {
            val root = JSONObject(rawJson)
            val schemaVersion = root.optInt("schemaVersion", -1)
            if (schemaVersion !in 1..CURRENT_SCHEMA_VERSION) return null
            val exportedAt = root.optLong("exportedAtMillis", 0L)

            val rules = mutableListOf<StationRule>()
            val seenNums = hashSetOf<Int>()
            val rulesArr = root.optJSONArray("stationRules")
            if (rulesArr != null) {
                for (i in 0 until rulesArr.length()) {
                    val obj = rulesArr.optJSONObject(i) ?: continue
                    val num = obj.optInt("stationNumber", 0)
                    if (num in 1..100 && seenNums.add(num)) {
                        val name = obj.optString("displayName", "").trim().ifEmpty { "${num}号快递房" }
                        val badge = if (obj.has("badgeNumber")) {
                            if (obj.isNull("badgeNumber")) null else obj.optInt("badgeNumber", num).takeIf { it in 1..20 }
                        } else {
                            num.takeIf { it in 1..20 }
                        }
                        val kws = mutableListOf<String>()
                        val kwArr = obj.optJSONArray("keywords")
                        if (kwArr != null) {
                            for (j in 0 until kwArr.length()) {
                                val kw = kwArr.optString(j, "").trim()
                                if (kw.isNotEmpty()) kws.add(kw)
                            }
                        }
                        val customHours = StationBusinessHours.fromJsonObject(obj.optJSONObject("customBusinessHours"))
                        rules.add(StationRule(num, name, kws.distinct(), badge, customHours))
                    }
                }
            }

            val excluded = mutableListOf<String>()
            val excludedArr = root.optJSONArray("excludedTokens")
            if (excludedArr != null) {
                for (i in 0 until excludedArr.length()) {
                    val tok = SettingsDataStore.normalizeExcludedToken(excludedArr.optString(i, ""))
                    if (tok.isNotEmpty()) excluded.add(tok)
                }
            }

            val prefsObj = root.optJSONObject("preferences") ?: JSONObject()
            val enabledCodes = linkedSetOf<String>()
            val enabledArr = prefsObj.optJSONArray("enabledIdentityCodes")
            if (enabledArr != null) {
                for (i in 0 until enabledArr.length()) {
                    val key = enabledArr.optString(i, "").trim()
                    if (key.isNotEmpty()) enabledCodes.add(key)
                }
            }
            val shortcutIds = if (prefsObj.has("appShortcutIds") && !prefsObj.isNull("appShortcutIds")) {
                val parsed = mutableListOf<String>()
                val shortcutArr = prefsObj.optJSONArray("appShortcutIds")
                if (shortcutArr != null) {
                    for (i in 0 until shortcutArr.length()) {
                        val id = shortcutArr.optString(i, "").trim()
                        if (id.isNotEmpty()) parsed.add(id)
                    }
                }
                parsed
            } else {
                io.github.mashirojkb.pickupcode.util.AppShortcutsManager.defaultShortcutIds()
            }

            val subLocOverrides = LinkedHashMap<Int, Boolean>()
            val subLocObj = prefsObj.optJSONObject("subLocationStationOverrides")
            if (subLocObj != null) {
                val keys = subLocObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val num = key.toIntOrNull()
                    if (num != null && num in 0..100) {
                        subLocOverrides[num] = subLocObj.optBoolean(key, false)
                    }
                }
            }

            val customSubLocRules = SettingsDataStore.parseCustomSubLocationRulesJson(
                prefsObj.optJSONArray("customSubLocationRules")?.toString()
            )
            val globalHours = StationBusinessHours.fromJsonObject(prefsObj.optJSONObject("globalBusinessHours"))
                ?: StationBusinessHours.defaultGlobal()

            val prefs = LocalBackupPreferences(
                activeIconKey = prefsObj.optString("activeIconKey", AppIconStyle.HARA.name),
                dailyRandomAppIcon = prefsObj.optBoolean("dailyRandomAppIcon", false),
                pickupSortMode = PickupSortMode.fromKey(prefsObj.optString("pickupSortMode", "")),
                enableStationCollapse = prefsObj.optBoolean("enableStationCollapse", true),
                enableStationMarkAll = prefsObj.optBoolean("enableStationMarkAll", true),
                showWidgetProductRemark = prefsObj.optBoolean("showWidgetProductRemark", true),
                useOriginalBrandIcons = prefsObj.optBoolean("useOriginalBrandIcons", false),
                autoDeleteScreenshotAfterOcr = prefsObj.optBoolean("autoDeleteScreenshotAfterOcr", false),
                christmasThemeEnabled = prefsObj.optBoolean("christmasThemeEnabled", true),
                liveUpdateEnabled = prefsObj.optBoolean("liveUpdateEnabled", true),
                liveUpdateMode = LiveUpdateMode.fromKey(prefsObj.optString("liveUpdateMode", "")),
                liveUpdateStartMinute = prefsObj.optInt("liveUpdateStartMinute", SettingsDataStore.DEFAULT_LIVE_UPDATE_START_MINUTE).coerceIn(0, 1439),
                liveUpdateEndMinute = prefsObj.optInt("liveUpdateEndMinute", SettingsDataStore.DEFAULT_LIVE_UPDATE_END_MINUTE).coerceIn(0, 1439),
                liveUpdateLockscreenPersistent = prefsObj.optBoolean("liveUpdateLockscreenPersistent", true),
                excludeFromRecents = prefsObj.optBoolean("excludeFromRecents", false),
                overdueAlertEnabled = prefsObj.optBoolean("overdueAlertEnabled", true),
                overdueAlertDays = prefsObj.optInt("overdueAlertDays", 3).coerceIn(1, 7),
                autoAddNewStation = prefsObj.optBoolean("autoAddNewStation", true),
                autoMarkPickedUpOnDoneNotification = prefsObj.optBoolean("autoMarkPickedUpOnDoneNotification", false),
                includeSmsAppNotifications = prefsObj.optBoolean("includeSmsAppNotifications", false),
                showSubLocationGlobal = prefsObj.optBoolean("showSubLocationGlobal", false),
                subLocationStationOverrides = subLocOverrides,
                customSubLocationRules = customSubLocRules,
                closingReminderEnabled = prefsObj.optBoolean("closingReminderEnabled", false),
                closingReminderLeadMinutes = SettingsDataStore.normalizeClosingLeadMinutes(
                    prefsObj.optInt("closingReminderLeadMinutes", 60)
                ),
                globalBusinessHours = globalHours,
                perStationBusinessHoursEnabled = if (prefsObj.has("perStationBusinessHoursEnabled")) {
                    prefsObj.optBoolean("perStationBusinessHoursEnabled", false)
                } else {
                    rules.any { it.customBusinessHours?.enabled == true }
                },
                largeFontPickupModeEnabled = prefsObj.optBoolean("largeFontPickupModeEnabled", true),
                elderModeEnabled = prefsObj.optBoolean("elderModeEnabled", false),
                swipeToMarkPickedUpEnabled = prefsObj.optBoolean("swipeToMarkPickedUpEnabled", true),
                appLanguage = AppLanguage.fromKey(prefsObj.optString("appLanguage", "")),
                homeSectionOrder = HomeSectionType.parseOrder(prefsObj.optString("homeSectionOrder", "")),
                identityCodeOrder = SettingsDataStore.parseIdentityCodeOrder(prefsObj.optString("identityCodeOrder", "")),
                enabledIdentityCodes = enabledCodes,
                appShortcutIds = shortcutIds
            )

            val items = mutableListOf<PickupItemEntity>()
            val itemsArr = root.optJSONArray("pickupItems")
            if (itemsArr != null) {
                val now = System.currentTimeMillis()
                for (i in 0 until itemsArr.length()) {
                    val obj = itemsArr.optJSONObject(i) ?: continue
                    val code = obj.optString("code", "").trim()
                    if (code.isEmpty()) continue
                    val pickedUpAt = if (obj.has("pickedUpAt") && !obj.isNull("pickedUpAt")) {
                        obj.optLong("pickedUpAt", 0L).takeIf { it > 0L }
                    } else {
                        null
                    }
                    items.add(
                        PickupItemEntity(
                            id = 0L,
                            code = code,
                            stationNumber = obj.optInt("stationNumber", 0).coerceIn(0, 100),
                            stationRawName = obj.optString("stationRawName", ""),
                            expressCompany = obj.optString("expressCompany", ""),
                            productName = obj.optString("productName", ""),
                            isCustomRemark = obj.optBoolean("isCustomRemark", false),
                            rawMessage = obj.optString("rawMessage", ""),
                            source = obj.optString("source", PickupItemEntity.SOURCE_MANUAL),
                            senderOrPackage = obj.optString("senderOrPackage", ""),
                            isPickedUp = obj.optBoolean("isPickedUp", false),
                            pickedUpAt = pickedUpAt,
                            createdAt = obj.optLong("createdAt", now),
                            updatedAt = obj.optLong("updatedAt", now)
                        )
                    )
                }
            }

            LocalBackupPayload(
                schemaVersion = schemaVersion,
                exportedAtMillis = exportedAt,
                stationRules = rules.ifEmpty { SettingsDataStore.defaultStationRules() },
                excludedTokens = excluded.distinct(),
                preferences = prefs,
                pickupItems = items
            )
        }.getOrNull()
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

    suspend fun importFromUri(context: Context, sourceUri: Uri): Result<BackupRestoreSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val app = context.applicationContext as PickupApplication
                val rawJson = app.contentResolver.openInputStream(sourceUri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                } ?: error("无法读取备份文件")
                val payload = parse(rawJson) ?: error("备份文件格式无效或版本不受支持")

                app.database.withTransaction {
                    val dao = app.database.pickupDao()
                    dao.deleteAllItems()
                    if (payload.pickupItems.isNotEmpty()) {
                        dao.insertAll(payload.pickupItems)
                    }
                }
                app.settingsDataStore.restoreFromBackup(payload)

                val targetIcon = AppIconManager.resolveStyleByBackupKey(payload.preferences.activeIconKey)
                if (targetIcon != null && targetIcon != AppIconManager.getActiveIconStyle(app)) {
                    AppIconManager.switchAppIcon(app, targetIcon)
                }

                PickupLiveUpdateManager.applyExcludeFromRecents(app, payload.preferences.excludeFromRecents)
                PickupWidgetProvider.notifyWidgetDataChangedSync(app)
                PickupLiveUpdateManager.syncLiveUpdateSync(app)

                BackupRestoreSummary(
                    itemCount = payload.pickupItems.size,
                    ruleCount = payload.stationRules.size,
                    excludedTokenCount = payload.excludedTokens.size
                )
            }
        }
}
