package io.github.mashirojkb.pickupcode.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.mashirojkb.pickupcode.data.backup.LocalBackupPayload
import io.github.mashirojkb.pickupcode.data.parser.CustomSubLocationRule
import io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor
import io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType
import io.github.mashirojkb.pickupcode.util.AppLanguage
import io.github.mashirojkb.pickupcode.util.AppLocalizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pickup_settings")

/**
 * 单个快递房的映射规则配置
 * - stationNumber: 内部唯一标识编号 (1~20)
 * - badgeNumber: 显示在最前面的圆圈序号 (1~20 对应 ①~⑳；null 代表留空，渲染为实心等大圆)
 * - displayName: 快递房显示名称
 * - keywords: 匹配关键词列表
 */
data class StationRule(
    val stationNumber: Int,
    val displayName: String,
    val keywords: List<String>,
    val badgeNumber: Int? = stationNumber,
    val customBusinessHours: StationBusinessHours? = null
) {
    val circleSymbol: String
        get() = badgeNumber?.takeIf { it in 1..20 }?.let {
            PickupItemEntity.stationCircleSymbolFor(it)
        } ?: "●"
}

/**
 * 同一快递房内取件码的排序方式
 */
enum class PickupSortMode(
    val key: String,
    val displayName: String
) {
    NAME_ASC(
        key = "name_asc",
        displayName = "名称（A~Z）"
    ),
    ARRIVAL_TIME(
        key = "arrival_time",
        displayName = "到站时间"
    );

    companion object {
        fun fromKey(raw: String?): PickupSortMode =
            entries.firstOrNull { it.key == raw } ?: NAME_ASC
    }
}

/**
 * 首页商品备注显示方式（三档）
 */
enum class ProductRemarkDisplayMode(
    val key: String,
    val displayName: String
) {
    ALWAYS(
        key = "always",
        displayName = "始终显示"
    ),
    ONLY_WHEN_PRESENT(
        key = "only_when_present",
        displayName = "仅有备注时显示"
    ),
    HIDDEN(
        key = "hidden",
        displayName = "全部隐藏"
    );

    companion object {
        fun fromKey(raw: String?, fallbackLegacyEnabled: Boolean = true): ProductRemarkDisplayMode {
            val cleaned = raw?.trim().orEmpty()
            if (cleaned.isNotEmpty()) {
                entries.firstOrNull { it.key.equals(cleaned, ignoreCase = true) }?.let { return it }
            }
            return if (fallbackLegacyEnabled) ALWAYS else HIDDEN
        }
    }
}

/**
 * 实况通知（Android 16 Live Updates）触发模式
 */
enum class LiveUpdateMode(
    val key: String,
    val displayName: String
) {
    SCHEDULED(
        key = "scheduled",
        displayName = "每日定时"
    ),
    ALWAYS_ON(
        key = "always_on",
        displayName = "有件常驻"
    );

    companion object {
        fun fromKey(raw: String?): LiveUpdateMode =
            entries.firstOrNull { it.key == raw } ?: SCHEDULED
    }
}

/**
 * 首页三大核心模块的展示顺序枚举（支持设置页长按拖动排序）
 */
enum class HomeSectionType(
    val key: String,
    val displayName: String,
    val subtitle: String
) {
    IDENTITY_CODES(
        key = "identity_codes",
        displayName = "首页平台入口",
        subtitle = "快捷直达菜鸟/淘宝/拼多多/京东/抖音"
    ),
    PICKUP_LIST(
        key = "pickup_list",
        displayName = "取件码区域",
        subtitle = "按快递房分组的待取包裹列表"
    ),
    PENDING_PURCHASES(
        key = "pending_purchases",
        displayName = "待到货清单",
        subtitle = "记录最近网购待到货商品，到件后一键填入备注"
    ),
    HISTORY_PACKAGES(
        key = "history_packages",
        displayName = "历史包裹",
        subtitle = "永久保存的已取件记录入口"
    );

    companion object {
        val DEFAULT_ORDER: List<HomeSectionType> = listOf(
            IDENTITY_CODES,
            PENDING_PURCHASES,
            PICKUP_LIST,
            HISTORY_PACKAGES
        )

        fun parseOrder(raw: String?): List<HomeSectionType> {
            if (raw.isNullOrBlank()) return DEFAULT_ORDER
            val byKey = entries.associateBy { it.key }
            val parsed = raw.split(",")
                .mapNotNull { byKey[it.trim()] }
                .distinct()
                .toMutableList()
            val missing = DEFAULT_ORDER.filterNot { it in parsed }
            for (section in missing) {
                if (section == PENDING_PURCHASES) {
                    val pickupIdx = parsed.indexOf(PICKUP_LIST)
                    if (pickupIdx >= 0) {
                        parsed.add(pickupIdx, section)
                    } else {
                        parsed.add(section)
                    }
                } else {
                    parsed.add(section)
                }
            }
            return parsed
        }

        fun serializeOrder(order: List<HomeSectionType>): String {
            val normalized = order.distinct() + DEFAULT_ORDER.filterNot { it in order }
            return normalized.joinToString(",") { it.key }
        }
    }
}

/**
 * 应用全局设置快照
 * - stationCountPrompted: 新安装时是否已询问过快递房数量
 * - notificationAccessPrompted: 是否已在首次引导中询问过通知读取权限
 * - showCainiaoAppIdentityBanner: 是否开启「菜鸟APP」快捷入口（默认开启）
 * - showCainiaoIdentityBanner: 是否开启「菜鸟身份码」Banner（默认关闭）
 * - showTaobaoIdentityBanner: 是否开启「淘宝身份码」Banner（默认开启）
 * - showPinduoduoIdCodeIdentityBanner: 是否开启「拼多多身份码」Banner（默认关闭）
 * - showPinduoduoIdentityBanner: 是否开启「拼多多待取件」Banner（默认开启）
 * - showJdIdentityBanner: 是否开启「京东身份码」Banner（默认开启）
 * - showJdOrderIdentityBanner: 是否开启「京东订单」Banner（默认关闭）
 * - showDouyinIdentityBanner: 是否开启「抖音订单」Banner（默认开启）
 * - useOriginalBrandIcons: 是否关闭菜鸟/京东图标右下角区分角标并共用原图标（默认关闭，即默认显示角标）
 * - homeSectionOrder: 首页「身份码/取件码」「取件码区域」「历史包裹」模块展示顺序
 */
data class AppSettings(
    val stationCountPrompted: Boolean = false,
    val notificationAccessPrompted: Boolean = false,
    val postNotificationsPrompted: Boolean = false,
    val widgetOnboardingPrompted: Boolean = false,
    val firstLaunchTimestamp: Long = 0L,
    val showCainiaoAppIdentityBanner: Boolean = true,
    val showCainiaoIdentityBanner: Boolean = false,
    val showTaobaoIdentityBanner: Boolean = true,
    val showTaobaoOrderIdentityBanner: Boolean = false,
    val showPinduoduoIdCodeIdentityBanner: Boolean = false,
    val showPinduoduoIdentityBanner: Boolean = true,
    val showPinduoduoOrderIdentityBanner: Boolean = false,
    val showJdIdentityBanner: Boolean = true,
    val showJdOrderIdentityBanner: Boolean = false,
    val showDouyinIdentityBanner: Boolean = true,
    val showXiaohongshuIdentityBanner: Boolean = false,
    val showDewuIdentityBanner: Boolean = false,
    val showVipshopIdentityBanner: Boolean = false,
    val showBilibiliIdentityBanner: Boolean = false,
    val showKuaishouIdentityBanner: Boolean = false,
    val showMeituanIdentityBanner: Boolean = false,
    val showAlibaba1688IdentityBanner: Boolean = false,
    val showTaobaoShangouIdentityBanner: Boolean = false,
    val identityCodeOrder: List<IdentityCodeType> = IdentityCodeType.entries,
    val pickupSortMode: PickupSortMode = PickupSortMode.NAME_ASC,
    val enableStationCollapse: Boolean = true,
    val enableStationMarkAll: Boolean = true,
    val showProductRemark: Boolean = true,
    val productRemarkDisplayMode: ProductRemarkDisplayMode = if (showProductRemark) {
        ProductRemarkDisplayMode.ALWAYS
    } else {
        ProductRemarkDisplayMode.HIDDEN
    },
    val showWidgetProductRemark: Boolean = true,
    val useOriginalBrandIcons: Boolean = false,
    val autoDeleteScreenshotAfterOcr: Boolean = true,
    val seasonalThemeEnabled: Boolean = true,
    val seasonalThemePreference: io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference =
        if (seasonalThemeEnabled) io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.AUTO
        else io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.OFF,
    val dailyRandomAppIcon: Boolean = true,
    val lastDailyIconRotateDate: String = "",
    val dailyIconShuffleQueue: List<String> = emptyList(),
    val liveUpdateEnabled: Boolean = true,
    val liveUpdateMode: LiveUpdateMode = LiveUpdateMode.SCHEDULED,
    val liveUpdateStartMinute: Int = SettingsDataStore.DEFAULT_LIVE_UPDATE_START_MINUTE,
    val liveUpdateEndMinute: Int = SettingsDataStore.DEFAULT_LIVE_UPDATE_END_MINUTE,
    val liveUpdateDismissedWindowKey: String = "",
    val liveUpdateManualPinned: Boolean = false,
    val liveUpdateLockscreenPersistent: Boolean = true,
    val excludeFromRecents: Boolean = false,
    val autoStartConfirmed: Boolean = false,
    val overdueAlertEnabled: Boolean = true,
    val overdueAlertDays: Int = 3,
    val autoAddNewStation: Boolean = true,
    val autoReadClipboardOnLaunch: Boolean = true,
    val notificationListenAllApps: Boolean = true,
    val excludedNotificationPackages: Set<String> = emptySet(),
    val includedNotificationPackages: Set<String> = emptySet(),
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
    val appShortcutIds: List<String> = io.github.mashirojkb.pickupcode.util.AppShortcutsManager.defaultShortcutIds(),
    val homeSectionOrder: List<HomeSectionType> = HomeSectionType.DEFAULT_ORDER,
    val stationRules: List<StationRule> = SettingsDataStore.defaultStationRules(),
    val excludedCodeTokens: List<String> = emptyList(),
    val remarkPresets: List<String> = SettingsDataStore.DEFAULT_REMARK_PRESETS,
    val showPendingPurchasesOnHome: Boolean = true,
    val pendingPurchases: List<PendingPurchaseItem> = emptyList()
) {
    val activePendingPurchases: List<PendingPurchaseItem>
        get() = pendingPurchases.filter { it.isActive }
    fun isIdentityCodeEnabled(type: IdentityCodeType): Boolean = when (type) {
        IdentityCodeType.CAINIAO_APP -> showCainiaoAppIdentityBanner
        IdentityCodeType.CAINIAO -> showCainiaoIdentityBanner
        IdentityCodeType.TAOBAO -> showTaobaoIdentityBanner
        IdentityCodeType.TAOBAO_ORDER -> showTaobaoOrderIdentityBanner
        IdentityCodeType.PINDUODUO_ID_CODE -> showPinduoduoIdCodeIdentityBanner
        IdentityCodeType.PINDUODUO -> showPinduoduoIdentityBanner
        IdentityCodeType.PINDUODUO_ORDER -> showPinduoduoOrderIdentityBanner
        IdentityCodeType.JD -> showJdIdentityBanner
        IdentityCodeType.JD_ORDER -> showJdOrderIdentityBanner
        IdentityCodeType.DOUYIN -> showDouyinIdentityBanner
        IdentityCodeType.XIAOHONGSHU -> showXiaohongshuIdentityBanner
        IdentityCodeType.DEWU -> showDewuIdentityBanner
        IdentityCodeType.VIPSHOP -> showVipshopIdentityBanner
        IdentityCodeType.BILIBILI -> showBilibiliIdentityBanner
        IdentityCodeType.KUAISHOU -> showKuaishouIdentityBanner
        IdentityCodeType.MEITUAN -> showMeituanIdentityBanner
        IdentityCodeType.ALIBABA_1688 -> showAlibaba1688IdentityBanner
        IdentityCodeType.TAOBAO_SHANGOU -> showTaobaoShangouIdentityBanner
    }

    fun enabledIdentityTypes(): List<IdentityCodeType> =
        SettingsDataStore.normalizeIdentityCodeOrder(identityCodeOrder)
            .filter(::isIdentityCodeEnabled)

    fun isSubLocationEnabledForStation(stationNumber: Int): Boolean =
        subLocationStationOverrides[stationNumber] ?: showSubLocationGlobal

    fun isNotificationAppEnabled(packageName: String): Boolean {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return false
        return if (notificationListenAllApps) {
            pkg !in excludedNotificationPackages
        } else {
            pkg in includedNotificationPackages
        }
    }

    fun effectiveBusinessHoursForStation(stationNumber: Int): StationBusinessHours {
        if (!perStationBusinessHoursEnabled) return globalBusinessHours
        val rule = stationRules.firstOrNull { it.stationNumber == stationNumber }
        val custom = rule?.customBusinessHours
        return if (custom != null && custom.enabled) custom else globalBusinessHours
    }
}

class SettingsDataStore(private val context: Context) {

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val rulesJson = prefs[KEY_STATION_RULES_JSON]
        val stationCountPrompted = prefs[KEY_STATION_COUNT_PROMPTED] ?: (rulesJson != null)
        val notificationAccessPrompted = prefs[KEY_NOTIFICATION_ACCESS_PROMPTED] ?: false
        val postNotificationsPrompted = prefs[KEY_POST_NOTIFICATIONS_PROMPTED] ?: false
        // 老用户覆盖升级（stationCountPrompted 已为 true）默认不再弹出首次小组件引导
        val widgetOnboardingPrompted = prefs[KEY_WIDGET_ONBOARDING_PROMPTED] ?: stationCountPrompted
        val firstLaunchTimestamp = prefs[KEY_FIRST_LAUNCH_TIMESTAMP] ?: 0L
        val showCainiaoApp = prefs[KEY_SHOW_CAINIAO_APP_IDENTITY] ?: true
        val showCainiao = prefs[KEY_SHOW_CAINIAO_IDENTITY] ?: false
        val showTaobao = prefs[KEY_SHOW_TAOBAO_IDENTITY] ?: true
        val showTaobaoOrder = prefs[KEY_SHOW_TAOBAO_ORDER_IDENTITY] ?: false
        val showPinduoduoIdCode = prefs[KEY_SHOW_PINDUODUO_ID_CODE_IDENTITY] ?: false
        val showPinduoduo = prefs[KEY_SHOW_PINDUODUO_IDENTITY] ?: true
        val showPinduoduoOrder = prefs[KEY_SHOW_PINDUODUO_ORDER_IDENTITY] ?: false
        val showJd = prefs[KEY_SHOW_JD_IDENTITY] ?: true
        val showJdOrder = prefs[KEY_SHOW_JD_ORDER_IDENTITY] ?: false
        val showDouyin = prefs[KEY_SHOW_DOUYIN_IDENTITY] ?: true
        val showXiaohongshu = prefs[KEY_SHOW_XIAOHONGSHU_IDENTITY] ?: false
        val showDewu = prefs[KEY_SHOW_DEWU_IDENTITY] ?: false
        val showVipshop = prefs[KEY_SHOW_VIPSHOP_IDENTITY] ?: false
        val showBilibili = prefs[KEY_SHOW_BILIBILI_IDENTITY] ?: false
        val showKuaishou = prefs[KEY_SHOW_KUAISHOU_IDENTITY] ?: false
        val showMeituan = prefs[KEY_SHOW_MEITUAN_IDENTITY] ?: false
        val showAlibaba1688 = prefs[KEY_SHOW_ALIBABA_1688_IDENTITY] ?: false
        val showTaobaoShangou = prefs[KEY_SHOW_TAOBAO_SHANGOU_IDENTITY] ?: false
        val identityCodeOrder = parseIdentityCodeOrder(prefs[KEY_IDENTITY_CODE_ORDER])
        val pickupSortMode = PickupSortMode.fromKey(prefs[KEY_PICKUP_SORT_MODE])
        val enableStationCollapse = prefs[KEY_ENABLE_STATION_COLLAPSE] ?: true
        val enableStationMarkAll = prefs[KEY_ENABLE_STATION_MARK_ALL] ?: true
        val legacyShowProductRemark = prefs[KEY_SHOW_PRODUCT_REMARK] ?: true
        val productRemarkDisplayMode = ProductRemarkDisplayMode.fromKey(
            raw = prefs[KEY_PRODUCT_REMARK_DISPLAY_MODE],
            fallbackLegacyEnabled = legacyShowProductRemark
        )
        val showProductRemark = productRemarkDisplayMode != ProductRemarkDisplayMode.HIDDEN
        val showWidgetProductRemark = prefs[KEY_SHOW_WIDGET_PRODUCT_REMARK] ?: true
        val useOriginalBrandIcons = prefs[KEY_USE_ORIGINAL_BRAND_ICONS] ?: false
        val autoDeleteScreenshotAfterOcr = prefs[KEY_AUTO_DELETE_SCREENSHOT_AFTER_OCR] ?: true
        val legacySeasonalEnabled = prefs[KEY_SEASONAL_THEME_ENABLED]
            ?: prefs[KEY_NEW_YEAR_THEME_ENABLED]
            ?: true
        val seasonalThemePreference = io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.fromKey(
            raw = prefs[KEY_SEASONAL_THEME_MODE],
            fallbackLegacyEnabled = legacySeasonalEnabled
        )
        val seasonalThemeEnabled = seasonalThemePreference != io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.OFF
        val dailyRandomAppIcon = prefs[KEY_DAILY_RANDOM_APP_ICON] ?: true
        val lastDailyIconRotateDate = prefs[KEY_LAST_DAILY_ICON_ROTATE_DATE].orEmpty()
        val dailyIconShuffleQueue = prefs[KEY_DAILY_ICON_SHUFFLE_QUEUE]
            .orEmpty()
            .split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val liveUpdateEnabled = prefs[KEY_LIVE_UPDATE_ENABLED] ?: true
        val liveUpdateMode = LiveUpdateMode.fromKey(prefs[KEY_LIVE_UPDATE_MODE])
        val liveUpdateStartMinute = (prefs[KEY_LIVE_UPDATE_START_MINUTE] ?: DEFAULT_LIVE_UPDATE_START_MINUTE).coerceIn(0, 1439)
        val liveUpdateEndMinute = (prefs[KEY_LIVE_UPDATE_END_MINUTE] ?: DEFAULT_LIVE_UPDATE_END_MINUTE).coerceIn(0, 1439)
        val liveUpdateDismissedWindowKey = prefs[KEY_LIVE_UPDATE_DISMISSED_WINDOW_KEY].orEmpty()
        val liveUpdateManualPinned = prefs[KEY_LIVE_UPDATE_MANUAL_PINNED] ?: false
        val liveUpdateLockscreenPersistent = prefs[KEY_LIVE_UPDATE_LOCKSCREEN_PERSISTENT] ?: true
        val excludeFromRecents = prefs[KEY_EXCLUDE_FROM_RECENTS] ?: false
        val autoStartConfirmed = prefs[KEY_AUTO_START_CONFIRMED] ?: false
        val overdueAlertEnabled = prefs[KEY_OVERDUE_ALERT_ENABLED] ?: true
        val overdueAlertDays = (prefs[KEY_OVERDUE_ALERT_DAYS] ?: DEFAULT_OVERDUE_ALERT_DAYS).coerceIn(1, 7)
        val autoAddNewStation = prefs[KEY_AUTO_ADD_NEW_STATION] ?: true
        val autoReadClipboardOnLaunch = prefs[KEY_AUTO_READ_CLIPBOARD_ON_LAUNCH] ?: true
        val notificationListenAllApps = prefs[KEY_NOTIFICATION_LISTEN_ALL_APPS] ?: true
        val excludedNotificationPackages = parsePackageSet(prefs[KEY_EXCLUDED_NOTIFICATION_PACKAGES])
        val includedNotificationPackages = parsePackageSet(prefs[KEY_INCLUDED_NOTIFICATION_PACKAGES])
        val showSubLocationGlobal = prefs[KEY_SHOW_SUB_LOCATION_GLOBAL] ?: true
        val prioritizeSubLocationSort = prefs[KEY_PRIORITIZE_SUB_LOCATION_SORT] ?: true
        val subLocationStationOverrides = parseSubLocationOverrides(prefs[KEY_SUB_LOCATION_OVERRIDES])
        val customSubLocationRules = parseCustomSubLocationRulesJson(prefs[KEY_CUSTOM_SUB_LOCATION_RULES_JSON])
        val closingReminderEnabled = prefs[KEY_CLOSING_REMINDER_ENABLED] ?: false
        val closingReminderLeadMinutes = normalizeClosingLeadMinutes(prefs[KEY_CLOSING_REMINDER_LEAD_MINUTES] ?: 60)
        val globalBusinessHours = StationBusinessHours.fromJsonString(prefs[KEY_GLOBAL_BUSINESS_HOURS_JSON])
            ?: StationBusinessHours.defaultGlobal()
        val perStationBusinessHoursEnabled = prefs[KEY_PER_STATION_BUSINESS_HOURS_ENABLED] ?: false
        val largeFontPickupModeEnabled = prefs[KEY_LARGE_FONT_PICKUP_MODE_ENABLED] ?: true
        val elderModeEnabled = prefs[KEY_ELDER_MODE_ENABLED] ?: false
        val swipeToMarkPickedUpEnabled = prefs[KEY_SWIPE_TO_MARK_PICKED_UP_ENABLED] ?: true
        val appLanguage = AppLanguage.fromKey(prefs[KEY_APP_LANGUAGE])
        val appShortcutIds = parseAppShortcutIds(prefs[KEY_APP_SHORTCUT_IDS])
        val homeSectionOrder = HomeSectionType.parseOrder(prefs[KEY_HOME_SECTION_ORDER])
        val stationRules = if (rulesJson.isNullOrBlank()) {
            defaultStationRules()
        } else {
            parseStationRulesJson(rulesJson)
        }
        val excludedCodeTokens = parseExcludedCodeTokensJson(prefs[KEY_EXCLUDED_CODE_TOKENS_JSON])
        val remarkPresets = parseRemarkPresetsJson(prefs[KEY_REMARK_PRESETS_JSON])
        val showPendingPurchasesOnHome = prefs[KEY_SHOW_PENDING_PURCHASES_ON_HOME] ?: true
        val pendingPurchases = PendingPurchaseItem.parseJson(prefs[KEY_PENDING_PURCHASES_JSON])

        AppSettings(
            stationCountPrompted = stationCountPrompted,
            notificationAccessPrompted = notificationAccessPrompted,
            postNotificationsPrompted = postNotificationsPrompted,
            widgetOnboardingPrompted = widgetOnboardingPrompted,
            firstLaunchTimestamp = firstLaunchTimestamp,
            showCainiaoAppIdentityBanner = showCainiaoApp,
            showCainiaoIdentityBanner = showCainiao,
            showTaobaoIdentityBanner = showTaobao,
            showTaobaoOrderIdentityBanner = showTaobaoOrder,
            showPinduoduoIdCodeIdentityBanner = showPinduoduoIdCode,
            showPinduoduoIdentityBanner = showPinduoduo,
            showPinduoduoOrderIdentityBanner = showPinduoduoOrder,
            showJdIdentityBanner = showJd,
            showJdOrderIdentityBanner = showJdOrder,
            showDouyinIdentityBanner = showDouyin,
            showXiaohongshuIdentityBanner = showXiaohongshu,
            showDewuIdentityBanner = showDewu,
            showVipshopIdentityBanner = showVipshop,
            showBilibiliIdentityBanner = showBilibili,
            showKuaishouIdentityBanner = showKuaishou,
            showMeituanIdentityBanner = showMeituan,
            showAlibaba1688IdentityBanner = showAlibaba1688,
            showTaobaoShangouIdentityBanner = showTaobaoShangou,
            identityCodeOrder = identityCodeOrder,
            pickupSortMode = pickupSortMode,
            enableStationCollapse = enableStationCollapse,
            enableStationMarkAll = enableStationMarkAll,
            showProductRemark = showProductRemark,
            productRemarkDisplayMode = productRemarkDisplayMode,
            showWidgetProductRemark = showWidgetProductRemark,
            useOriginalBrandIcons = useOriginalBrandIcons,
            autoDeleteScreenshotAfterOcr = autoDeleteScreenshotAfterOcr,
            seasonalThemeEnabled = seasonalThemeEnabled,
            seasonalThemePreference = seasonalThemePreference,
            dailyRandomAppIcon = dailyRandomAppIcon,
            lastDailyIconRotateDate = lastDailyIconRotateDate,
            dailyIconShuffleQueue = dailyIconShuffleQueue,
            liveUpdateEnabled = liveUpdateEnabled,
            liveUpdateMode = liveUpdateMode,
            liveUpdateStartMinute = liveUpdateStartMinute,
            liveUpdateEndMinute = liveUpdateEndMinute,
            liveUpdateDismissedWindowKey = liveUpdateDismissedWindowKey,
            liveUpdateManualPinned = liveUpdateManualPinned,
            liveUpdateLockscreenPersistent = liveUpdateLockscreenPersistent,
            excludeFromRecents = excludeFromRecents,
            autoStartConfirmed = autoStartConfirmed,
            overdueAlertEnabled = overdueAlertEnabled,
            overdueAlertDays = overdueAlertDays,
            autoAddNewStation = autoAddNewStation,
            autoReadClipboardOnLaunch = autoReadClipboardOnLaunch,
            notificationListenAllApps = notificationListenAllApps,
            excludedNotificationPackages = excludedNotificationPackages,
            includedNotificationPackages = includedNotificationPackages,
            showSubLocationGlobal = showSubLocationGlobal,
            prioritizeSubLocationSort = prioritizeSubLocationSort,
            subLocationStationOverrides = subLocationStationOverrides,
            customSubLocationRules = customSubLocationRules,
            closingReminderEnabled = closingReminderEnabled,
            closingReminderLeadMinutes = closingReminderLeadMinutes,
            globalBusinessHours = globalBusinessHours,
            perStationBusinessHoursEnabled = perStationBusinessHoursEnabled,
            largeFontPickupModeEnabled = largeFontPickupModeEnabled,
            elderModeEnabled = elderModeEnabled,
            swipeToMarkPickedUpEnabled = swipeToMarkPickedUpEnabled,
            appLanguage = appLanguage,
            appShortcutIds = appShortcutIds,
            homeSectionOrder = homeSectionOrder,
            stationRules = stationRules,
            excludedCodeTokens = excludedCodeTokens,
            remarkPresets = remarkPresets,
            showPendingPurchasesOnHome = showPendingPurchasesOnHome,
            pendingPurchases = pendingPurchases
        )
    }

    suspend fun setStationCountPrompted(prompted: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_STATION_COUNT_PROMPTED] = prompted
            if (prompted && prefs[KEY_WIDGET_ONBOARDING_PROMPTED] == null) {
                prefs[KEY_WIDGET_ONBOARDING_PROMPTED] = false
            }
        }
    }

    suspend fun setNotificationAccessPrompted(prompted: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_NOTIFICATION_ACCESS_PROMPTED] = prompted
        }
    }

    suspend fun setPostNotificationsPrompted(prompted: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_POST_NOTIFICATIONS_PROMPTED] = prompted
        }
    }

    suspend fun setWidgetOnboardingPrompted(prompted: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_WIDGET_ONBOARDING_PROMPTED] = prompted
        }
    }

    suspend fun ensureFirstLaunchTimestampRecorded(nowMillis: Long = System.currentTimeMillis()) {
        context.dataStore.edit { prefs ->
            if ((prefs[KEY_FIRST_LAUNCH_TIMESTAMP] ?: 0L) <= 0L) {
                prefs[KEY_FIRST_LAUNCH_TIMESTAMP] = nowMillis
            }
        }
    }

    suspend fun setSubLocationGlobal(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_SUB_LOCATION_GLOBAL] = enabled
            prefs[KEY_SUB_LOCATION_OVERRIDES] = "{}"
        }
    }

    suspend fun setPrioritizeSubLocationSort(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PRIORITIZE_SUB_LOCATION_SORT] = enabled
        }
    }

    suspend fun setSubLocationForStation(stationNumber: Int, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = parseSubLocationOverrides(prefs[KEY_SUB_LOCATION_OVERRIDES]).toMutableMap()
            current[stationNumber] = enabled
            prefs[KEY_SUB_LOCATION_OVERRIDES] = serializeSubLocationOverrides(current)
        }
    }

    suspend fun addCustomSubLocationRule(pattern: String, stationNumber: Int?, isRegex: Boolean): Boolean {
        val maxLen = if (isRegex) SubLocationExtractor.MAX_CUSTOM_REGEX_LENGTH else 64
        val cleanPattern = pattern.trim()
        if (cleanPattern.isEmpty() || cleanPattern.length > maxLen) return false
        if (isRegex && !SubLocationExtractor.isSafeCustomRegex(cleanPattern)) return false
        var added = false
        context.dataStore.edit { prefs ->
            val current = parseCustomSubLocationRulesJson(prefs[KEY_CUSTOM_SUB_LOCATION_RULES_JSON])
            val duplicate = current.any {
                it.pattern.equals(cleanPattern, ignoreCase = true) &&
                    it.stationNumber == stationNumber &&
                    it.isRegex == isRegex
            }
            if (!duplicate) {
                val newRule = CustomSubLocationRule(
                    id = "sub_${System.currentTimeMillis()}_${current.size}",
                    pattern = cleanPattern,
                    stationNumber = stationNumber,
                    isRegex = isRegex
                )
                prefs[KEY_CUSTOM_SUB_LOCATION_RULES_JSON] = serializeCustomSubLocationRulesJson(current + newRule)
                added = true
            }
        }
        return added
    }

    suspend fun removeCustomSubLocationRule(ruleId: String) {
        context.dataStore.edit { prefs ->
            val current = parseCustomSubLocationRulesJson(prefs[KEY_CUSTOM_SUB_LOCATION_RULES_JSON])
            prefs[KEY_CUSTOM_SUB_LOCATION_RULES_JSON] = serializeCustomSubLocationRulesJson(
                current.filterNot { it.id == ruleId }
            )
        }
    }

    suspend fun setClosingReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CLOSING_REMINDER_ENABLED] = enabled
        }
    }

    suspend fun setClosingReminderLeadMinutes(leadMinutes: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CLOSING_REMINDER_LEAD_MINUTES] = normalizeClosingLeadMinutes(leadMinutes)
        }
    }

    suspend fun setGlobalBusinessHours(hours: StationBusinessHours) {
        context.dataStore.edit { prefs ->
            prefs[KEY_GLOBAL_BUSINESS_HOURS_JSON] = hours.toJsonString()
        }
    }

    suspend fun setPerStationBusinessHoursEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PER_STATION_BUSINESS_HOURS_ENABLED] = enabled
        }
    }

    suspend fun setStationCustomBusinessHours(stationNumber: Int, hours: StationBusinessHours?) {
        context.dataStore.edit { prefs ->
            val currentRules = prefs[KEY_STATION_RULES_JSON]
                ?.let { parseStationRulesJson(it) }
                ?: defaultStationRules()
            val updated = currentRules.map { rule ->
                if (rule.stationNumber == stationNumber) {
                    rule.copy(customBusinessHours = hours)
                } else {
                    rule
                }
            }
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(updated)
        }
    }

    suspend fun setLargeFontPickupModeEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LARGE_FONT_PICKUP_MODE_ENABLED] = enabled
        }
    }

    suspend fun setElderModeEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ELDER_MODE_ENABLED] = enabled
        }
    }

    suspend fun setSwipeToMarkPickedUpEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SWIPE_TO_MARK_PICKED_UP_ENABLED] = enabled
        }
    }

    suspend fun setLiveUpdateEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LIVE_UPDATE_ENABLED] = enabled
            if (!enabled) {
                prefs[KEY_LIVE_UPDATE_MANUAL_PINNED] = false
            } else {
                prefs[KEY_LIVE_UPDATE_DISMISSED_WINDOW_KEY] = ""
            }
        }
    }

    suspend fun setLiveUpdateMode(mode: LiveUpdateMode) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LIVE_UPDATE_MODE] = mode.key
            prefs[KEY_LIVE_UPDATE_DISMISSED_WINDOW_KEY] = ""
            if (mode == LiveUpdateMode.ALWAYS_ON) {
                prefs[KEY_LIVE_UPDATE_MANUAL_PINNED] = false
            }
        }
    }

    suspend fun setLiveUpdateSchedule(startMinute: Int, endMinute: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LIVE_UPDATE_START_MINUTE] = startMinute.coerceIn(0, 1439)
            prefs[KEY_LIVE_UPDATE_END_MINUTE] = endMinute.coerceIn(0, 1439)
            prefs[KEY_LIVE_UPDATE_DISMISSED_WINDOW_KEY] = ""
        }
    }

    suspend fun setLiveUpdateDismissedWindowKey(windowKey: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LIVE_UPDATE_DISMISSED_WINDOW_KEY] = windowKey
        }
    }

    suspend fun setLiveUpdateManualPinned(pinned: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LIVE_UPDATE_MANUAL_PINNED] = pinned
        }
    }

    suspend fun setLiveUpdateLockscreenPersistent(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LIVE_UPDATE_LOCKSCREEN_PERSISTENT] = enabled
        }
    }

    suspend fun setExcludeFromRecents(exclude: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_EXCLUDE_FROM_RECENTS] = exclude
        }
    }

    suspend fun setAutoStartConfirmed(confirmed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AUTO_START_CONFIRMED] = confirmed
        }
    }

    suspend fun setOverdueAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_OVERDUE_ALERT_ENABLED] = enabled
        }
    }

    suspend fun setOverdueAlertDays(days: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_OVERDUE_ALERT_DAYS] = days.coerceIn(1, 7)
        }
    }

    suspend fun setAutoAddNewStation(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AUTO_ADD_NEW_STATION] = enabled
        }
    }

    suspend fun setAutoReadClipboardOnLaunch(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AUTO_READ_CLIPBOARD_ON_LAUNCH] = enabled
        }
    }

    suspend fun setShowPendingPurchasesOnHome(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_PENDING_PURCHASES_ON_HOME] = enabled
        }
    }

    suspend fun addPendingPurchase(
        rawTitle: String,
        nowMillis: Long = System.currentTimeMillis()
    ): PendingPurchaseItem? {
        val cleanTitle = PendingPurchaseItem.normalizeTitle(rawTitle) ?: return null
        var result: PendingPurchaseItem? = null
        context.dataStore.edit { prefs ->
            val current = PendingPurchaseItem.parseJson(prefs[KEY_PENDING_PURCHASES_JSON], nowMillis)
            val existingActive = current.firstOrNull { it.isActive && it.title.equals(cleanTitle, ignoreCase = true) }
            val updated = if (existingActive != null) {
                val bumped = existingActive.copy(createdAt = nowMillis)
                result = bumped
                listOf(bumped) + current.filterNot { it.id == existingActive.id }
            } else {
                val created = PendingPurchaseItem(
                    id = PendingPurchaseItem.newId(),
                    title = cleanTitle,
                    createdAt = nowMillis
                )
                result = created
                listOf(created) + current
            }
            prefs[KEY_PENDING_PURCHASES_JSON] = PendingPurchaseItem.serializeJson(updated, nowMillis)
        }
        return result
    }

    suspend fun updatePendingPurchaseTitle(
        id: String,
        rawTitle: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val cleanTitle = PendingPurchaseItem.normalizeTitle(rawTitle) ?: return false
        var updatedAny = false
        context.dataStore.edit { prefs ->
            val current = PendingPurchaseItem.parseJson(prefs[KEY_PENDING_PURCHASES_JSON], nowMillis)
            val next = current.map { item ->
                if (item.id == id) {
                    updatedAny = true
                    item.copy(title = cleanTitle)
                } else {
                    item
                }
            }
            if (updatedAny) {
                prefs[KEY_PENDING_PURCHASES_JSON] = PendingPurchaseItem.serializeJson(next, nowMillis)
            }
        }
        return updatedAny
    }

    suspend fun deletePendingPurchase(
        id: String,
        nowMillis: Long = System.currentTimeMillis()
    ): PendingPurchaseItem? {
        var removed: PendingPurchaseItem? = null
        context.dataStore.edit { prefs ->
            val current = PendingPurchaseItem.parseJson(prefs[KEY_PENDING_PURCHASES_JSON], nowMillis)
            removed = current.firstOrNull { it.id == id }
            if (removed != null) {
                prefs[KEY_PENDING_PURCHASES_JSON] = PendingPurchaseItem.serializeJson(
                    current.filterNot { it.id == id },
                    nowMillis
                )
            }
        }
        return removed
    }

    suspend fun restorePendingPurchase(
        item: PendingPurchaseItem,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        context.dataStore.edit { prefs ->
            val current = PendingPurchaseItem.parseJson(prefs[KEY_PENDING_PURCHASES_JSON], nowMillis)
            val restored = item.copy(completedAt = null)
            val next = listOf(restored) + current.filterNot { it.id == item.id }
            prefs[KEY_PENDING_PURCHASES_JSON] = PendingPurchaseItem.serializeJson(next, nowMillis)
        }
    }

    suspend fun linkParcelToPendingPurchase(
        purchaseId: String,
        parcelId: Long,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (purchaseId.isBlank() || parcelId <= 0L) return
        context.dataStore.edit { prefs ->
            val current = PendingPurchaseItem.parseJson(prefs[KEY_PENDING_PURCHASES_JSON], nowMillis)
            var changed = false
            val next = current.map { item ->
                if (item.id == purchaseId) {
                    changed = true
                    item.copy(
                        linkedParcelIds = (item.linkedParcelIds + parcelId).distinct(),
                        completedAt = null
                    )
                } else {
                    item
                }
            }
            if (changed) {
                prefs[KEY_PENDING_PURCHASES_JSON] = PendingPurchaseItem.serializeJson(next, nowMillis)
            }
        }
    }

    suspend fun completePendingPurchasesForParcels(
        pickedUpParcels: List<PickupItemEntity>,
        remainingPendingParcelIds: Set<Long>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (pickedUpParcels.isEmpty()) return
        val pickedIds = pickedUpParcels.map { it.id }.filter { it > 0L }.toSet()
        val pickedByRemarkLower = linkedMapOf<String, MutableList<Long>>()
        for (parcel in pickedUpParcels) {
            val cleanRemark = parcel.productName.trim().lowercase()
            if (cleanRemark.isNotEmpty() && parcel.id > 0L) {
                pickedByRemarkLower.getOrPut(cleanRemark) { mutableListOf() }.add(parcel.id)
            }
        }
        context.dataStore.edit { prefs ->
            val current = PendingPurchaseItem.parseJson(prefs[KEY_PENDING_PURCHASES_JSON], nowMillis)
            var changed = false
            val next = current.map { item ->
                if (!item.isActive) return@map item
                val hitLinked = item.linkedParcelIds.any { it in pickedIds }
                if (hitLinked) {
                    val allLinkedDone = item.linkedParcelIds.none { it in remainingPendingParcelIds }
                    if (allLinkedDone) {
                        changed = true
                        item.copy(completedAt = nowMillis)
                    } else {
                        item
                    }
                } else if (item.linkedParcelIds.isEmpty()) {
                    val matchedIds = pickedByRemarkLower[item.title.trim().lowercase()].orEmpty()
                    if (matchedIds.isNotEmpty()) {
                        changed = true
                        item.copy(
                            linkedParcelIds = matchedIds.distinct(),
                            completedAt = nowMillis
                        )
                    } else {
                        item
                    }
                } else {
                    item
                }
            }
            if (changed) {
                prefs[KEY_PENDING_PURCHASES_JSON] = PendingPurchaseItem.serializeJson(next, nowMillis)
            }
        }
    }

    suspend fun restorePendingPurchasesForParcels(
        restoredParcelIds: List<Long>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val targetIds = restoredParcelIds.filter { it > 0L }.toSet()
        if (targetIds.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = PendingPurchaseItem.parseJson(prefs[KEY_PENDING_PURCHASES_JSON], nowMillis)
            var changed = false
            val next = current.map { item ->
                if (item.completedAt != null && item.linkedParcelIds.any { it in targetIds }) {
                    changed = true
                    item.copy(completedAt = null)
                } else {
                    item
                }
            }
            if (changed) {
                prefs[KEY_PENDING_PURCHASES_JSON] = PendingPurchaseItem.serializeJson(next, nowMillis)
            }
        }
    }

    suspend fun mergePendingPurchasesFromBackup(
        backupItems: List<PendingPurchaseItem>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (backupItems.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = PendingPurchaseItem.parseJson(prefs[KEY_PENDING_PURCHASES_JSON], nowMillis)
            val merged = PendingPurchaseItem.mergeLists(current, backupItems, nowMillis)
            prefs[KEY_PENDING_PURCHASES_JSON] = PendingPurchaseItem.serializeJson(merged, nowMillis)
        }
    }

    suspend fun removeResidualNotificationPackage(packageName: String) {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return
        context.dataStore.edit { prefs ->
            val excluded = parsePackageSet(prefs[KEY_EXCLUDED_NOTIFICATION_PACKAGES]).toMutableSet()
            val included = parsePackageSet(prefs[KEY_INCLUDED_NOTIFICATION_PACKAGES]).toMutableSet()
            if (excluded.remove(pkg)) {
                prefs[KEY_EXCLUDED_NOTIFICATION_PACKAGES] = serializePackageSet(excluded)
            }
            if (included.remove(pkg)) {
                prefs[KEY_INCLUDED_NOTIFICATION_PACKAGES] = serializePackageSet(included)
            }
        }
    }

    suspend fun setNotificationListenAllApps(
        allApps: Boolean,
        defaultIncludedPackages: Set<String> = emptySet()
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_NOTIFICATION_LISTEN_ALL_APPS] = allApps
            if (allApps) {
                prefs[KEY_EXCLUDED_NOTIFICATION_PACKAGES] = ""
            } else {
                prefs[KEY_INCLUDED_NOTIFICATION_PACKAGES] = serializePackageSet(defaultIncludedPackages)
            }
        }
    }

    suspend fun setNotificationPackageEnabled(
        packageName: String,
        enabled: Boolean
    ) {
        val pkg = packageName.trim()
        if (pkg.isEmpty()) return
        context.dataStore.edit { prefs ->
            val listenAll = prefs[KEY_NOTIFICATION_LISTEN_ALL_APPS] ?: true
            if (listenAll) {
                val excluded = parsePackageSet(prefs[KEY_EXCLUDED_NOTIFICATION_PACKAGES]).toMutableSet()
                if (enabled) excluded.remove(pkg) else excluded.add(pkg)
                prefs[KEY_EXCLUDED_NOTIFICATION_PACKAGES] = serializePackageSet(excluded)
            } else {
                val included = parsePackageSet(prefs[KEY_INCLUDED_NOTIFICATION_PACKAGES]).toMutableSet()
                if (enabled) included.add(pkg) else included.remove(pkg)
                prefs[KEY_INCLUDED_NOTIFICATION_PACKAGES] = serializePackageSet(included)
            }
        }
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        AppLocalizer.saveCachedLanguage(context, language)
        context.dataStore.edit { prefs ->
            prefs[KEY_APP_LANGUAGE] = language.key
        }
    }

    /**
     * 手动规则拆分：更新原快递房关键词并新增独立快递房规则（解决宽泛词导致多快递房误合并）
     */
    suspend fun splitStationRule(
        sourceStationNumber: Int,
        sourceRemainingKeywords: List<String>,
        newStationName: String,
        newStationKeywords: List<String>
    ): Int {
        val cleanNewKeywords = newStationKeywords.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        if (cleanNewKeywords.isEmpty()) return 0
        var assignedNum = 0
        context.dataStore.edit { prefs ->
            val currentRules = prefs[KEY_STATION_RULES_JSON]
                ?.let { parseStationRulesJson(it) }
                ?: defaultStationRules()
            val usedNumbers = currentRules.map { it.stationNumber }.toSet()
            assignedNum = (1..100).firstOrNull { it !in usedNumbers } ?: return@edit
            val finalNewName = newStationName.trim().ifEmpty { cleanNewKeywords.first() }
            val cleanSourceRemaining = sourceRemainingKeywords.map { it.trim() }.filter { it.isNotEmpty() }.distinct()

            val updatedSourceList = currentRules.map { rule ->
                if (rule.stationNumber == sourceStationNumber) {
                    rule.copy(keywords = cleanSourceRemaining)
                } else {
                    rule
                }
            }
            val newRule = StationRule(
                stationNumber = assignedNum,
                displayName = finalNewName,
                keywords = cleanNewKeywords,
                badgeNumber = null
            )
            val sourceIdx = updatedSourceList.indexOfFirst { it.stationNumber == sourceStationNumber }
            val finalList = if (sourceIdx >= 0) {
                updatedSourceList.toMutableList().apply { add(sourceIdx + 1, newRule) }
            } else {
                updatedSourceList + newRule
            }
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(finalList)
        }
        return assignedNum
    }

    suspend fun setAppShortcutIds(ids: List<String>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_APP_SHORTCUT_IDS] = serializeAppShortcutIds(ids)
        }
    }

    suspend fun captureRawPreferencesSnapshot(): Preferences =
        context.dataStore.data.first()

    suspend fun restoreRawPreferencesSnapshot(snapshot: Preferences) {
        context.dataStore.edit { prefs ->
            prefs.clear()
            snapshot.asMap().forEach { (key, value) ->
                @Suppress("UNCHECKED_CAST")
                prefs[key as Preferences.Key<Any>] = value
            }
        }
        val restoredLang = AppLanguage.fromKey(snapshot[KEY_APP_LANGUAGE])
        AppLocalizer.saveCachedLanguage(context, restoredLang)
    }

    suspend fun isV409DataRepairApplied(): Boolean =
        context.dataStore.data.first()[KEY_V409_DATA_REPAIR_APPLIED] == true

    suspend fun markV409DataRepairApplied() {
        context.dataStore.edit { prefs ->
            prefs[KEY_V409_DATA_REPAIR_APPLIED] = true
        }
    }

    suspend fun restoreFromBackup(
        payload: LocalBackupPayload,
        preserveReferencedStationNumbers: Set<Int> = emptySet(),
        overrideStationRules: List<StationRule>? = null
    ): Int {
        val p = payload.preferences
        var effectiveRuleCount = payload.stationRules.size
        context.dataStore.edit { prefs ->
            val currentJson = prefs[KEY_STATION_RULES_JSON]
            val currentRules = if (currentJson.isNullOrBlank()) {
                defaultStationRules()
            } else {
                parseStationRulesJson(currentJson)
            }
            val effectiveRules = overrideStationRules ?: resolveRulesForBackupRestore(
                backupRules = payload.stationRules,
                currentRules = currentRules,
                preserveReferencedStationNumbers = preserveReferencedStationNumbers
            )
            effectiveRuleCount = effectiveRules.size
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(effectiveRules)
            prefs[KEY_STATION_COUNT_PROMPTED] = true
            prefs[KEY_WIDGET_ONBOARDING_PROMPTED] = true
            prefs[KEY_EXCLUDED_CODE_TOKENS_JSON] = serializeExcludedCodeTokensJson(payload.excludedTokens)
            prefs[KEY_DAILY_RANDOM_APP_ICON] = p.dailyRandomAppIcon
            prefs[KEY_PICKUP_SORT_MODE] = p.pickupSortMode.key
            prefs[KEY_ENABLE_STATION_COLLAPSE] = p.enableStationCollapse
            prefs[KEY_ENABLE_STATION_MARK_ALL] = p.enableStationMarkAll
            prefs[KEY_SHOW_PRODUCT_REMARK] = p.productRemarkDisplayMode != ProductRemarkDisplayMode.HIDDEN
            prefs[KEY_PRODUCT_REMARK_DISPLAY_MODE] = p.productRemarkDisplayMode.key
            prefs[KEY_SHOW_WIDGET_PRODUCT_REMARK] = p.showWidgetProductRemark
            prefs[KEY_USE_ORIGINAL_BRAND_ICONS] = p.useOriginalBrandIcons
            prefs[KEY_AUTO_DELETE_SCREENSHOT_AFTER_OCR] = p.autoDeleteScreenshotAfterOcr
            prefs[KEY_SEASONAL_THEME_MODE] = p.seasonalThemePreference.key
            prefs[KEY_SEASONAL_THEME_ENABLED] =
                p.seasonalThemePreference != io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.OFF
            prefs[KEY_NEW_YEAR_THEME_ENABLED] =
                p.seasonalThemePreference != io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.OFF
            prefs[KEY_LIVE_UPDATE_ENABLED] = p.liveUpdateEnabled
            prefs[KEY_LIVE_UPDATE_MODE] = p.liveUpdateMode.key
            prefs[KEY_LIVE_UPDATE_START_MINUTE] = p.liveUpdateStartMinute.coerceIn(0, 1439)
            prefs[KEY_LIVE_UPDATE_END_MINUTE] = p.liveUpdateEndMinute.coerceIn(0, 1439)
            prefs[KEY_LIVE_UPDATE_LOCKSCREEN_PERSISTENT] = p.liveUpdateLockscreenPersistent
            prefs[KEY_EXCLUDE_FROM_RECENTS] = p.excludeFromRecents
            prefs[KEY_OVERDUE_ALERT_ENABLED] = p.overdueAlertEnabled
            prefs[KEY_OVERDUE_ALERT_DAYS] = p.overdueAlertDays.coerceIn(1, 7)
            prefs[KEY_AUTO_ADD_NEW_STATION] = p.autoAddNewStation
            if (p.hasExplicitAutoReadClipboardOnLaunch) {
                prefs[KEY_AUTO_READ_CLIPBOARD_ON_LAUNCH] = p.autoReadClipboardOnLaunch
            }
            // 旧备份缺失通知监听范围字段时，保留本机当前配置，不静默重置为「全部应用」或清空排除列表
            if (p.hasExplicitNotificationScope) {
                prefs[KEY_NOTIFICATION_LISTEN_ALL_APPS] = p.notificationListenAllApps
                prefs[KEY_EXCLUDED_NOTIFICATION_PACKAGES] = serializePackageSet(p.excludedNotificationPackages)
                prefs[KEY_INCLUDED_NOTIFICATION_PACKAGES] = serializePackageSet(p.includedNotificationPackages)
            }
            prefs[KEY_SHOW_SUB_LOCATION_GLOBAL] = p.showSubLocationGlobal
            prefs[KEY_PRIORITIZE_SUB_LOCATION_SORT] = p.prioritizeSubLocationSort
            prefs[KEY_SUB_LOCATION_OVERRIDES] = serializeSubLocationOverrides(p.subLocationStationOverrides)
            prefs[KEY_CUSTOM_SUB_LOCATION_RULES_JSON] = serializeCustomSubLocationRulesJson(p.customSubLocationRules)
            prefs[KEY_CLOSING_REMINDER_ENABLED] = p.closingReminderEnabled
            prefs[KEY_CLOSING_REMINDER_LEAD_MINUTES] = normalizeClosingLeadMinutes(p.closingReminderLeadMinutes)
            prefs[KEY_GLOBAL_BUSINESS_HOURS_JSON] = p.globalBusinessHours.toJsonString()
            prefs[KEY_PER_STATION_BUSINESS_HOURS_ENABLED] = p.perStationBusinessHoursEnabled
            prefs[KEY_LARGE_FONT_PICKUP_MODE_ENABLED] = p.largeFontPickupModeEnabled
            prefs[KEY_ELDER_MODE_ENABLED] = p.elderModeEnabled
            prefs[KEY_SWIPE_TO_MARK_PICKED_UP_ENABLED] = p.swipeToMarkPickedUpEnabled
            prefs[KEY_APP_LANGUAGE] = p.appLanguage.key
            AppLocalizer.saveCachedLanguage(context, p.appLanguage)
            prefs[KEY_HOME_SECTION_ORDER] = HomeSectionType.serializeOrder(p.homeSectionOrder)
            prefs[KEY_IDENTITY_CODE_ORDER] = serializeIdentityCodeOrder(p.identityCodeOrder)
            prefs[KEY_APP_SHORTCUT_IDS] = serializeAppShortcutIds(p.appShortcutIds)
            if (p.hasExplicitEnabledIdentityCodes || p.enabledIdentityCodes.isNotEmpty()) {
                IdentityCodeType.entries.forEach { type ->
                    prefs[identityBannerPrefKey(type)] = type.name in p.enabledIdentityCodes
                }
            }
            if (p.hasExplicitRemarkPresets) {
                prefs[KEY_REMARK_PRESETS_JSON] = serializeRemarkPresetsJson(p.remarkPresets)
            }
            if (p.hasExplicitShowPendingPurchasesOnHome) {
                prefs[KEY_SHOW_PENDING_PURCHASES_ON_HOME] = p.showPendingPurchasesOnHome
            }
            if (p.hasExplicitPendingPurchases) {
                val mergedPurchases = if (overrideStationRules != null) {
                    val currentPurchases = PendingPurchaseItem.parseJson(prefs[KEY_PENDING_PURCHASES_JSON])
                    PendingPurchaseItem.mergeLists(currentPurchases, p.pendingPurchases)
                } else {
                    p.pendingPurchases
                }
                prefs[KEY_PENDING_PURCHASES_JSON] = PendingPurchaseItem.serializeJson(mergedPurchases)
            }
        }
        return effectiveRuleCount
    }

    suspend fun replaceStationRulesForMerge(mergedRules: List<StationRule>): Int {
        if (mergedRules.isEmpty()) return 0
        context.dataStore.edit { prefs ->
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(mergedRules)
            prefs[KEY_STATION_COUNT_PROMPTED] = true
        }
        return mergedRules.size
    }

    /**
     * 合并恢复且未勾选「应用备份设置」时：保留本机现有设置，仅按站点编号补齐备份中缺失的快递房规则，
     * 避免备份中的新站点包裹落为无名称占位符；同时跳过与本机规则重名的跨设备异号重复规则。
     */
    suspend fun mergeMissingStationRulesFromBackup(backupRules: List<StationRule>): Int {
        if (backupRules.isEmpty()) return 0
        var addedCount = 0
        context.dataStore.edit { prefs ->
            val currentJson = prefs[KEY_STATION_RULES_JSON]
            val currentRules = if (currentJson.isNullOrBlank()) {
                defaultStationRules()
            } else {
                parseStationRulesJson(currentJson)
            }
            val toAppend = resolveMissingRulesForMerge(currentRules, backupRules)
            if (toAppend.isNotEmpty()) {
                addedCount = toAppend.size
                prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(currentRules + toAppend)
                prefs[KEY_STATION_COUNT_PROMPTED] = true
            }
        }
        return addedCount
    }

    /**
     * 将短商品备注（1..10 字）收录至常用备注预设顶部，最多保留 14 项；长商品名不污染预设。
     */
    suspend fun recordRemarkPreset(rawRemark: String) {
        val cleaned = normalizeRemarkPreset(rawRemark) ?: return
        context.dataStore.edit { prefs ->
            val current = parseRemarkPresetsJson(prefs[KEY_REMARK_PRESETS_JSON])
            val updated = buildList {
                add(cleaned)
                current.forEach { existing ->
                    if (!existing.equals(cleaned, ignoreCase = true) && size < MAX_REMARK_PRESETS) {
                        add(existing)
                    }
                }
            }
            prefs[KEY_REMARK_PRESETS_JSON] = serializeRemarkPresetsJson(updated)
        }
    }

    /**
     * 手动添加单条常用快捷填入词（1..10 字，最多保留 14 项，去重不重复追加）。
     */
    suspend fun addRemarkPreset(rawRemark: String): Boolean {
        val cleaned = normalizeRemarkPreset(rawRemark) ?: return false
        var added = false
        context.dataStore.edit { prefs ->
            val current = parseRemarkPresetsJson(prefs[KEY_REMARK_PRESETS_JSON])
            if (current.any { it.equals(cleaned, ignoreCase = true) } || current.size >= MAX_REMARK_PRESETS) {
                return@edit
            }
            val updated = current + cleaned
            prefs[KEY_REMARK_PRESETS_JSON] = serializeRemarkPresetsJson(updated)
            added = true
        }
        return added
    }

    /**
     * 恢复默认快捷填入词列表（生鲜/水果/零食/日用品/药品/衣服/书籍/文件）。
     */
    suspend fun resetRemarkPresets() {
        context.dataStore.edit { prefs ->
            prefs[KEY_REMARK_PRESETS_JSON] = serializeRemarkPresetsJson(DEFAULT_REMARK_PRESETS)
        }
    }

    /**
     * 移除单条常用商品备注预设（支持清空，不会回弹默认值）。
     */
    suspend fun removeRemarkPreset(preset: String) {
        val target = preset.trim()
        if (target.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = parseRemarkPresetsJson(prefs[KEY_REMARK_PRESETS_JSON])
            val updated = current.filterNot { it.equals(target, ignoreCase = true) }
            prefs[KEY_REMARK_PRESETS_JSON] = serializeRemarkPresetsJson(updated)
        }
    }

    /**
     * 根据用户首次安装时输入的快递房数量生成对应识别规则
     */
    suspend fun configureStationRulesByCount(count: Int) {
        val safeCount = count.coerceIn(1, 20)
        val rules = defaultStationRules(safeCount)
        context.dataStore.edit { prefs ->
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(rules)
            prefs[KEY_STATION_COUNT_PROMPTED] = true
            if (prefs[KEY_WIDGET_ONBOARDING_PROMPTED] == null) {
                prefs[KEY_WIDGET_ONBOARDING_PROMPTED] = false
            }
        }
    }

    suspend fun configureStationRulesPreset(rules: List<StationRule>) {
        if (rules.isEmpty()) return
        context.dataStore.edit { prefs ->
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(rules)
            prefs[KEY_STATION_COUNT_PROMPTED] = true
            if (prefs[KEY_WIDGET_ONBOARDING_PROMPTED] == null) {
                prefs[KEY_WIDGET_ONBOARDING_PROMPTED] = false
            }
        }
    }

    suspend fun setShowCainiaoAppIdentityBanner(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_CAINIAO_APP_IDENTITY] = enabled
        }
    }

    suspend fun setShowCainiaoIdentityBanner(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_CAINIAO_IDENTITY] = enabled
        }
    }

    suspend fun setShowTaobaoIdentityBanner(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_TAOBAO_IDENTITY] = enabled
        }
    }

    suspend fun setShowPinduoduoIdentityBanner(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_PINDUODUO_IDENTITY] = enabled
        }
    }

    suspend fun setShowJdIdentityBanner(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_JD_IDENTITY] = enabled
        }
    }

    suspend fun setShowJdOrderIdentityBanner(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_JD_ORDER_IDENTITY] = enabled
        }
    }

    suspend fun setShowDouyinIdentityBanner(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_DOUYIN_IDENTITY] = enabled
        }
    }

    suspend fun setIdentityCodeEnabled(type: IdentityCodeType, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[identityBannerPrefKey(type)] = enabled
        }
    }

    suspend fun setHomeSectionOrder(order: List<HomeSectionType>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_HOME_SECTION_ORDER] = HomeSectionType.serializeOrder(order)
        }
    }

    suspend fun setIdentityCodeOrder(order: List<IdentityCodeType>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_IDENTITY_CODE_ORDER] = serializeIdentityCodeOrder(order)
        }
    }

    suspend fun setPickupSortMode(mode: PickupSortMode) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PICKUP_SORT_MODE] = mode.key
        }
    }

    suspend fun setEnableStationCollapse(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ENABLE_STATION_COLLAPSE] = enabled
        }
    }

    suspend fun setEnableStationMarkAll(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ENABLE_STATION_MARK_ALL] = enabled
        }
    }

    suspend fun setShowProductRemark(enabled: Boolean) {
        setProductRemarkDisplayMode(
            if (enabled) ProductRemarkDisplayMode.ALWAYS else ProductRemarkDisplayMode.HIDDEN
        )
    }

    suspend fun setProductRemarkDisplayMode(mode: ProductRemarkDisplayMode) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PRODUCT_REMARK_DISPLAY_MODE] = mode.key
            prefs[KEY_SHOW_PRODUCT_REMARK] = mode != ProductRemarkDisplayMode.HIDDEN
        }
    }

    suspend fun setShowWidgetProductRemark(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHOW_WIDGET_PRODUCT_REMARK] = enabled
        }
    }

    suspend fun setUseOriginalBrandIcons(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_USE_ORIGINAL_BRAND_ICONS] = enabled
        }
    }

    suspend fun setAutoDeleteScreenshotAfterOcr(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AUTO_DELETE_SCREENSHOT_AFTER_OCR] = enabled
        }
    }

    suspend fun setSeasonalThemeEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val targetMode = if (enabled) {
                io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.AUTO
            } else {
                io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.OFF
            }
            prefs[KEY_SEASONAL_THEME_MODE] = targetMode.key
            prefs[KEY_SEASONAL_THEME_ENABLED] = enabled
            prefs[KEY_NEW_YEAR_THEME_ENABLED] = enabled
        }
    }

    suspend fun setSeasonalThemePreference(
        preference: io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference
    ) {
        context.dataStore.edit { prefs ->
            val enabled = preference != io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference.OFF
            prefs[KEY_SEASONAL_THEME_MODE] = preference.key
            prefs[KEY_SEASONAL_THEME_ENABLED] = enabled
            prefs[KEY_NEW_YEAR_THEME_ENABLED] = enabled
        }
    }

    suspend fun setDailyRandomAppIcon(enabled: Boolean, todayDate: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DAILY_RANDOM_APP_ICON] = enabled
            if (enabled && todayDate.isNotBlank()) {
                prefs[KEY_LAST_DAILY_ICON_ROTATE_DATE] = todayDate
            }
        }
    }

    suspend fun markDailyIconRotated(
        todayDate: String,
        remainingShuffleQueueSlotIds: List<String>? = null
    ) {
        if (todayDate.isBlank()) return
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_DAILY_ICON_ROTATE_DATE] = todayDate
            if (remainingShuffleQueueSlotIds != null) {
                prefs[KEY_DAILY_ICON_SHUFFLE_QUEUE] = remainingShuffleQueueSlotIds.joinToString(",")
            }
        }
    }

    /**
     * 用户手动切换到某款图标时，同步将其从本轮剩余洗牌袋移除，防止短期内自动轮换再次撞上
     */
    suspend fun consumeIconFromDailyShuffleQueue(slotId: String) {
        val clean = slotId.trim()
        if (clean.isEmpty()) return
        context.dataStore.edit { prefs ->
            val raw = prefs[KEY_DAILY_ICON_SHUFFLE_QUEUE].orEmpty()
            if (raw.isNotEmpty()) {
                val filtered = raw.split(',')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() && it != clean }
                prefs[KEY_DAILY_ICON_SHUFFLE_QUEUE] = filtered.joinToString(",")
            }
        }
    }

    suspend fun updateStationRule(
        stationNumber: Int,
        displayName: String,
        badgeNumber: Int?,
        keywords: List<String>
    ) {
        context.dataStore.edit { prefs ->
            val currentRules = prefs[KEY_STATION_RULES_JSON]
                ?.let { parseStationRulesJson(it) }
                ?: defaultStationRules()
            val cleanedKeywords = keywords
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
            val validBadge = badgeNumber?.takeIf { it in 1..20 }
            val updated = currentRules.map { rule ->
                if (rule.stationNumber == stationNumber) {
                    rule.copy(
                        displayName = displayName.trim().ifEmpty { "${stationNumber}号快递房" },
                        badgeNumber = validBadge,
                        keywords = cleanedKeywords
                    )
                } else {
                    rule
                }
            }
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(updated)
        }
    }

    /**
     * 保存拖拽排序后的识别规则顺序
     */
    suspend fun reorderStationRules(orderedRules: List<StationRule>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(orderedRules)
        }
    }

    /**
     * 专供短信/通知/截图自动建站使用的原子查找或创建方法：
     * 在同一次 DataStore 事务中基于最新规则列表复检候选名与关键词，
     * 命中已有站点时直接复用编号，彻底杜绝批扫或并发消息为同一新驿站重复建站。
     */
    suspend fun findOrCreateStationForAutoLearn(
        candidateName: String,
        candidateKeywords: List<String>
    ): Pair<StationRule?, List<StationRule>> {
        val trimmedName = candidateName.trim()
        val cleanedKeywords = candidateKeywords
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
        var resolvedRule: StationRule? = null
        var latestRules: List<StationRule> = emptyList()

        context.dataStore.edit { prefs ->
            val currentRules = prefs[KEY_STATION_RULES_JSON]
                ?.let { parseStationRulesJson(it) }
                ?: defaultStationRules()

            val existing = findMatchingRuleForAutoLearn(
                currentRules = currentRules,
                candidateName = trimmedName,
                candidateKeywords = cleanedKeywords
            )
            if (existing != null) {
                resolvedRule = existing
                latestRules = currentRules
                return@edit
            }

            val assignedNum = allocateNextStationNumber(currentRules)
            if (assignedNum == null) {
                // 已达 1..100 编号上限，不再分配 101 越界编号，交由上层归入待分类快递房
                resolvedRule = null
                latestRules = currentRules
                return@edit
            }
            val finalName = trimmedName.ifEmpty { "${assignedNum}号快递房" }
            val mergedKeywords = when {
                cleanedKeywords.isNotEmpty() -> cleanedKeywords
                trimmedName.isNotEmpty() -> listOf(finalName)
                else -> defaultKeywordsForNumber(assignedNum)
            }
            val created = StationRule(
                stationNumber = assignedNum,
                displayName = finalName,
                keywords = mergedKeywords,
                badgeNumber = null
            )
            val updated = currentRules + created
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(updated)
            resolvedRule = created
            latestRules = updated
        }

        return resolvedRule to latestRules
    }

    /**
     * 新增快递房规则（追加至末尾，支持自定义序号或留空实心圆；达到 100 个上限时返回 0）
     */
    suspend fun addStationRule(
        customName: String,
        badgeNumber: Int?,
        initialKeywords: List<String>
    ): Int {
        var assignedNum = 0
        context.dataStore.edit { prefs ->
            val currentRules = prefs[KEY_STATION_RULES_JSON]
                ?.let { parseStationRulesJson(it) }
                ?: defaultStationRules()
            val usedNumbers = currentRules.map { it.stationNumber }.toSet()
            val nextNum = if (badgeNumber != null && badgeNumber in 1..20 && badgeNumber !in usedNumbers) {
                badgeNumber
            } else {
                allocateNextStationNumber(currentRules)
            }
            if (nextNum == null) {
                assignedNum = 0
                return@edit
            }
            assignedNum = nextNum

            val trimmedCustomName = customName.trim()
            val finalName = trimmedCustomName.ifEmpty { "${assignedNum}号快递房" }
            val validBadge = badgeNumber?.takeIf { it in 1..20 }
            val extractedNameNum = NAME_NUMBER_PREFIX_REGEX
                .find(trimmedCustomName)
                ?.groupValues
                ?.getOrNull(1)
                ?.toIntOrNull()
                ?.takeIf { it in 1..20 }
            val cleanedInitial = initialKeywords.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            val mergedKeywords = when {
                cleanedInitial.isNotEmpty() -> cleanedInitial
                validBadge != null -> (listOf(finalName) + defaultKeywordsForNumber(validBadge)).distinct()
                extractedNameNum != null -> (listOf(finalName) + defaultKeywordsForNumber(extractedNameNum)).distinct()
                trimmedCustomName.isNotEmpty() -> listOf(finalName)
                else -> defaultKeywordsForNumber(assignedNum)
            }

            val updated = currentRules + StationRule(
                stationNumber = assignedNum,
                displayName = finalName,
                keywords = mergedKeywords,
                badgeNumber = validBadge
            )

            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(updated)
        }
        return assignedNum
    }

    /**
     * 删除指定快递房规则
     */
    suspend fun removeStationRule(stationNumber: Int) {
        context.dataStore.edit { prefs ->
            val currentRules = prefs[KEY_STATION_RULES_JSON]
                ?.let { parseStationRulesJson(it) }
                ?: defaultStationRules()
            val updated = currentRules.filterNot { it.stationNumber == stationNumber }
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(updated)
        }
    }

    suspend fun addKeywordToStation(stationNumber: Int, keyword: String) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return
        context.dataStore.edit { prefs ->
            val currentRules = prefs[KEY_STATION_RULES_JSON]
                ?.let { parseStationRulesJson(it) }
                ?: defaultStationRules()
            val updated = currentRules.map { rule ->
                if (rule.stationNumber == stationNumber) {
                    val newKeywords = (rule.keywords + trimmed).distinct()
                    rule.copy(keywords = newKeywords)
                } else {
                    rule
                }
            }
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(updated)
        }
    }

    suspend fun removeKeywordFromStation(stationNumber: Int, keyword: String) {
        context.dataStore.edit { prefs ->
            val currentRules = prefs[KEY_STATION_RULES_JSON]
                ?.let { parseStationRulesJson(it) }
                ?: defaultStationRules()
            val updated = currentRules.map { rule ->
                if (rule.stationNumber == stationNumber) {
                    rule.copy(keywords = rule.keywords.filterNot { it.equals(keyword, ignoreCase = true) })
                } else {
                    rule
                }
            }
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(updated)
        }
    }

    suspend fun addExcludedCodeToken(rawToken: String): Boolean {
        val cleaned = normalizeExcludedToken(rawToken)
        if (cleaned.isEmpty()) return false
        var added = false
        context.dataStore.edit { prefs ->
            val current = parseExcludedCodeTokensJson(prefs[KEY_EXCLUDED_CODE_TOKENS_JSON])
            if (current.none { it.equals(cleaned, ignoreCase = true) }) {
                prefs[KEY_EXCLUDED_CODE_TOKENS_JSON] = serializeExcludedCodeTokensJson(current + cleaned)
                added = true
            }
        }
        return added
    }

    suspend fun removeExcludedCodeToken(token: String) {
        context.dataStore.edit { prefs ->
            val current = parseExcludedCodeTokensJson(prefs[KEY_EXCLUDED_CODE_TOKENS_JSON])
            val updated = current.filterNot { it.equals(token, ignoreCase = true) }
            prefs[KEY_EXCLUDED_CODE_TOKENS_JSON] = serializeExcludedCodeTokensJson(updated)
        }
    }

    suspend fun resetStationRulesToDefault() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_STATION_RULES_JSON)
            prefs[KEY_STATION_COUNT_PROMPTED] = true
        }
    }

    /**
     * 导出当前识别规则为纯文本口令，方便复制分享给他人导入
     */
    fun exportStationRulesToken(rules: List<StationRule>): String {
        val json = serializeStationRulesJson(rules)
        return "【取件码识别规则】$json"
    }

    internal suspend fun captureStationRulesRawJson(): String? =
        context.dataStore.data.first()[KEY_STATION_RULES_JSON]

    internal suspend fun restoreStationRulesRawJson(rawJson: String?) {
        context.dataStore.edit { prefs ->
            if (rawJson == null) {
                prefs.remove(KEY_STATION_RULES_JSON)
            } else {
                prefs[KEY_STATION_RULES_JSON] = rawJson
            }
        }
    }

    /**
     * 从剪贴板或纯文本口令导入识别规则，返回成功导入的快递房数量（失败返回 0）
     */
    suspend fun importStationRulesToken(rawText: String): Int {
        val parsed = parseStationRulesTokenStrict(rawText) ?: return 0

        context.dataStore.edit { prefs ->
            prefs[KEY_STATION_RULES_JSON] = serializeStationRulesJson(parsed)
        }
        return parsed.size
    }

    companion object {
        const val DEFAULT_SMS_SCAN_DAYS = 7
        const val DEFAULT_LIVE_UPDATE_START_MINUTE = 17 * 60 + 30
        const val DEFAULT_LIVE_UPDATE_END_MINUTE = 22 * 60
        const val DEFAULT_OVERDUE_ALERT_DAYS = 3

        private val KEY_STATION_COUNT_PROMPTED = booleanPreferencesKey("station_count_prompted")
        private val KEY_NOTIFICATION_ACCESS_PROMPTED = booleanPreferencesKey("notification_access_prompted_v1")
        private val KEY_POST_NOTIFICATIONS_PROMPTED = booleanPreferencesKey("post_notifications_prompted_v1")
        private val KEY_WIDGET_ONBOARDING_PROMPTED = booleanPreferencesKey("widget_onboarding_prompted_v1")
        private val KEY_FIRST_LAUNCH_TIMESTAMP = longPreferencesKey("first_launch_timestamp_v1")
        private val KEY_SHOW_CAINIAO_APP_IDENTITY = booleanPreferencesKey("show_cainiao_app_identity_banner")
        private val KEY_SHOW_CAINIAO_IDENTITY = booleanPreferencesKey("show_cainiao_identity_banner")
        private val KEY_SHOW_TAOBAO_IDENTITY = booleanPreferencesKey("show_taobao_identity_banner")
        private val KEY_SHOW_TAOBAO_ORDER_IDENTITY = booleanPreferencesKey("show_taobao_order_identity_banner")
        private val KEY_SHOW_PINDUODUO_ID_CODE_IDENTITY = booleanPreferencesKey("show_pinduoduo_id_code_identity_banner")
        private val KEY_SHOW_PINDUODUO_IDENTITY = booleanPreferencesKey("show_pinduoduo_identity_banner")
        private val KEY_SHOW_PINDUODUO_ORDER_IDENTITY = booleanPreferencesKey("show_pinduoduo_order_identity_banner")
        private val KEY_SHOW_JD_IDENTITY = booleanPreferencesKey("show_jd_identity_banner")
        private val KEY_SHOW_JD_ORDER_IDENTITY = booleanPreferencesKey("show_jd_order_identity_banner")
        private val KEY_SHOW_DOUYIN_IDENTITY = booleanPreferencesKey("show_douyin_identity_banner")
        private val KEY_SHOW_XIAOHONGSHU_IDENTITY = booleanPreferencesKey("show_xiaohongshu_identity_banner")
        private val KEY_SHOW_DEWU_IDENTITY = booleanPreferencesKey("show_dewu_identity_banner")
        private val KEY_SHOW_VIPSHOP_IDENTITY = booleanPreferencesKey("show_vipshop_identity_banner")
        private val KEY_SHOW_BILIBILI_IDENTITY = booleanPreferencesKey("show_bilibili_identity_banner")
        private val KEY_SHOW_KUAISHOU_IDENTITY = booleanPreferencesKey("show_kuaishou_identity_banner")
        private val KEY_SHOW_MEITUAN_IDENTITY = booleanPreferencesKey("show_meituan_identity_banner")
        private val KEY_SHOW_ALIBABA_1688_IDENTITY = booleanPreferencesKey("show_alibaba_1688_identity_banner")
        private val KEY_SHOW_TAOBAO_SHANGOU_IDENTITY = booleanPreferencesKey("show_taobao_shangou_identity_banner")

        private fun identityBannerPrefKey(type: IdentityCodeType): Preferences.Key<Boolean> = when (type) {
            IdentityCodeType.CAINIAO_APP -> KEY_SHOW_CAINIAO_APP_IDENTITY
            IdentityCodeType.CAINIAO -> KEY_SHOW_CAINIAO_IDENTITY
            IdentityCodeType.TAOBAO -> KEY_SHOW_TAOBAO_IDENTITY
            IdentityCodeType.TAOBAO_ORDER -> KEY_SHOW_TAOBAO_ORDER_IDENTITY
            IdentityCodeType.PINDUODUO_ID_CODE -> KEY_SHOW_PINDUODUO_ID_CODE_IDENTITY
            IdentityCodeType.PINDUODUO -> KEY_SHOW_PINDUODUO_IDENTITY
            IdentityCodeType.PINDUODUO_ORDER -> KEY_SHOW_PINDUODUO_ORDER_IDENTITY
            IdentityCodeType.JD -> KEY_SHOW_JD_IDENTITY
            IdentityCodeType.JD_ORDER -> KEY_SHOW_JD_ORDER_IDENTITY
            IdentityCodeType.DOUYIN -> KEY_SHOW_DOUYIN_IDENTITY
            IdentityCodeType.XIAOHONGSHU -> KEY_SHOW_XIAOHONGSHU_IDENTITY
            IdentityCodeType.DEWU -> KEY_SHOW_DEWU_IDENTITY
            IdentityCodeType.VIPSHOP -> KEY_SHOW_VIPSHOP_IDENTITY
            IdentityCodeType.BILIBILI -> KEY_SHOW_BILIBILI_IDENTITY
            IdentityCodeType.KUAISHOU -> KEY_SHOW_KUAISHOU_IDENTITY
            IdentityCodeType.MEITUAN -> KEY_SHOW_MEITUAN_IDENTITY
            IdentityCodeType.ALIBABA_1688 -> KEY_SHOW_ALIBABA_1688_IDENTITY
            IdentityCodeType.TAOBAO_SHANGOU -> KEY_SHOW_TAOBAO_SHANGOU_IDENTITY
        }
        private val KEY_IDENTITY_CODE_ORDER = stringPreferencesKey("identity_code_order_v1")
        private val KEY_HOME_SECTION_ORDER = stringPreferencesKey("home_section_order_v1")
        private val KEY_PICKUP_SORT_MODE = stringPreferencesKey("pickup_sort_mode_v1")
        private val KEY_ENABLE_STATION_COLLAPSE = booleanPreferencesKey("enable_station_collapse")
        private val KEY_ENABLE_STATION_MARK_ALL = booleanPreferencesKey("enable_station_mark_all")
        private val KEY_SHOW_PRODUCT_REMARK = booleanPreferencesKey("show_product_remark_v1")
        private val KEY_PRODUCT_REMARK_DISPLAY_MODE = stringPreferencesKey("product_remark_display_mode_v1")
        private val KEY_SHOW_WIDGET_PRODUCT_REMARK = booleanPreferencesKey("show_widget_product_remark")
        private val KEY_USE_ORIGINAL_BRAND_ICONS = booleanPreferencesKey("use_original_brand_icons")
        private val KEY_AUTO_DELETE_SCREENSHOT_AFTER_OCR = booleanPreferencesKey("auto_delete_screenshot_after_ocr_v1")
        private val KEY_NEW_YEAR_THEME_ENABLED = booleanPreferencesKey("new_year_theme_enabled_v1")
        private val KEY_SEASONAL_THEME_ENABLED = booleanPreferencesKey("seasonal_theme_enabled_v1")
        private val KEY_SEASONAL_THEME_MODE = stringPreferencesKey("seasonal_theme_mode_v1")
        private val KEY_DAILY_RANDOM_APP_ICON = booleanPreferencesKey("daily_random_app_icon_v1")
        private val KEY_LAST_DAILY_ICON_ROTATE_DATE = stringPreferencesKey("last_daily_icon_rotate_date_v1")
        private val KEY_DAILY_ICON_SHUFFLE_QUEUE = stringPreferencesKey("daily_icon_shuffle_queue_v1")
        private val KEY_V409_DATA_REPAIR_APPLIED = booleanPreferencesKey("v409_data_repair_applied_v1")
        private val KEY_LIVE_UPDATE_ENABLED = booleanPreferencesKey("live_update_enabled_v1")
        private val KEY_LIVE_UPDATE_MODE = stringPreferencesKey("live_update_mode_v1")
        private val KEY_LIVE_UPDATE_START_MINUTE = intPreferencesKey("live_update_start_minute_v1")
        private val KEY_LIVE_UPDATE_END_MINUTE = intPreferencesKey("live_update_end_minute_v1")
        private val KEY_LIVE_UPDATE_DISMISSED_WINDOW_KEY = stringPreferencesKey("live_update_dismissed_window_key_v1")
        private val KEY_LIVE_UPDATE_MANUAL_PINNED = booleanPreferencesKey("live_update_manual_pinned_v1")
        private val KEY_LIVE_UPDATE_LOCKSCREEN_PERSISTENT = booleanPreferencesKey("live_update_lockscreen_persistent_v1")
        private val KEY_EXCLUDE_FROM_RECENTS = booleanPreferencesKey("exclude_from_recents_v1")
        private val KEY_AUTO_START_CONFIRMED = booleanPreferencesKey("auto_start_confirmed_v1")
        private val KEY_OVERDUE_ALERT_ENABLED = booleanPreferencesKey("overdue_alert_enabled_v1")
        private val KEY_OVERDUE_ALERT_DAYS = intPreferencesKey("overdue_alert_days_v1")
        private val KEY_AUTO_ADD_NEW_STATION = booleanPreferencesKey("auto_add_new_station_v1")
        private val KEY_AUTO_READ_CLIPBOARD_ON_LAUNCH = booleanPreferencesKey("auto_read_clipboard_on_launch_v1")
        private val KEY_NOTIFICATION_LISTEN_ALL_APPS = booleanPreferencesKey("notification_listen_all_apps_v1")
        private val KEY_EXCLUDED_NOTIFICATION_PACKAGES = stringPreferencesKey("excluded_notification_packages_v1")
        private val KEY_INCLUDED_NOTIFICATION_PACKAGES = stringPreferencesKey("included_notification_packages_v1")
        private val KEY_SHOW_SUB_LOCATION_GLOBAL = booleanPreferencesKey("show_sub_location_global_v1")
        private val KEY_PRIORITIZE_SUB_LOCATION_SORT = booleanPreferencesKey("prioritize_sub_location_sort_v1")
        private val KEY_SHOW_PENDING_PURCHASES_ON_HOME = booleanPreferencesKey("show_pending_purchases_on_home_v1")
        private val KEY_PENDING_PURCHASES_JSON = stringPreferencesKey("pending_purchases_json_v1")

        internal fun parsePackageSet(raw: String?): Set<String> {
            if (raw.isNullOrBlank()) return emptySet()
            return raw.split(',', '\n')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
        }

        internal fun serializePackageSet(packages: Set<String>): String =
            packages.map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
                .sorted()
                .joinToString(",")
        private val KEY_SUB_LOCATION_OVERRIDES = stringPreferencesKey("sub_location_overrides_v1")
        private val KEY_CUSTOM_SUB_LOCATION_RULES_JSON = stringPreferencesKey("custom_sub_location_rules_json_v1")
        private val KEY_CLOSING_REMINDER_ENABLED = booleanPreferencesKey("closing_reminder_enabled_v1")
        private val KEY_CLOSING_REMINDER_LEAD_MINUTES = intPreferencesKey("closing_reminder_lead_minutes_v1")
        private val KEY_GLOBAL_BUSINESS_HOURS_JSON = stringPreferencesKey("global_business_hours_json_v1")
        private val KEY_PER_STATION_BUSINESS_HOURS_ENABLED = booleanPreferencesKey("per_station_business_hours_enabled_v1")
        private val KEY_LARGE_FONT_PICKUP_MODE_ENABLED = booleanPreferencesKey("large_font_pickup_mode_enabled_v1")
        private val KEY_ELDER_MODE_ENABLED = booleanPreferencesKey("elder_mode_enabled_v1")
        private val KEY_SWIPE_TO_MARK_PICKED_UP_ENABLED = booleanPreferencesKey("swipe_to_mark_picked_up_enabled_v1")
        private val KEY_APP_LANGUAGE = stringPreferencesKey("app_language_v1")
        private val KEY_APP_SHORTCUT_IDS = stringPreferencesKey("app_shortcut_ids_v1")
        private val KEY_STATION_RULES_JSON = stringPreferencesKey("station_rules_json_v4")
        private val KEY_EXCLUDED_CODE_TOKENS_JSON = stringPreferencesKey("excluded_code_tokens_json_v1")
        private val KEY_REMARK_PRESETS_JSON = stringPreferencesKey("remark_presets_json_v1")

        const val MAX_REMARK_PRESETS: Int = 14
        const val MAX_REMARK_PRESET_LENGTH: Int = 10

        val DEFAULT_REMARK_PRESETS: List<String> = listOf(
            "生鲜", "水果", "零食", "日用品", "药品", "衣服", "书籍", "文件"
        )

        internal fun normalizeRemarkPreset(raw: String): String? {
            val cleaned = raw.replace('\r', ' ').replace('\n', ' ').trim()
            if (cleaned.isEmpty() || cleaned.length > MAX_REMARK_PRESET_LENGTH) return null
            return cleaned
        }

        internal fun serializeRemarkPresetsJson(presets: List<String>): String {
            val array = JSONArray()
            val seen = hashSetOf<String>()
            presets.forEach { raw ->
                val cleaned = normalizeRemarkPreset(raw) ?: return@forEach
                if (seen.add(cleaned.lowercase()) && array.length() < MAX_REMARK_PRESETS) {
                    array.put(cleaned)
                }
            }
            return array.toString()
        }

        internal fun parseRemarkPresetsJson(raw: String?): List<String> {
            if (raw == null) return DEFAULT_REMARK_PRESETS
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return emptyList()
            return try {
                val array = JSONArray(trimmed)
                val result = mutableListOf<String>()
                val seen = hashSetOf<String>()
                for (i in 0 until array.length()) {
                    val cleaned = normalizeRemarkPreset(array.optString(i).orEmpty()) ?: continue
                    if (seen.add(cleaned.lowercase()) && result.size < MAX_REMARK_PRESETS) {
                        result.add(cleaned)
                    }
                }
                result
            } catch (_: Exception) {
                DEFAULT_REMARK_PRESETS
            }
        }

        internal fun normalizeExcludedToken(raw: String): String {
            val cleaned = raw.replace('\r', ' ').replace('\n', ' ').trim()
            if (cleaned.isEmpty()) return ""
            val sb = StringBuilder(cleaned.length)
            for (ch in cleaned) {
                val mapped = when (ch) {
                    in '０'..'９' -> ('0'.code + (ch.code - '０'.code)).toChar()
                    in 'Ａ'..'Ｚ' -> ('A'.code + (ch.code - 'Ａ'.code)).toChar()
                    in 'ａ'..'ｚ' -> ('a'.code + (ch.code - 'ａ'.code)).toChar()
                    '－' -> '-'
                    else -> ch
                }
                sb.append(mapped)
            }
            return sb.toString().take(32)
        }

        internal fun serializeExcludedCodeTokensJson(tokens: List<String>): String {
            val seen = hashSetOf<String>()
            val cleanedList = mutableListOf<String>()
            tokens.forEach { raw ->
                val cleaned = normalizeExcludedToken(raw)
                if (cleaned.isNotEmpty() && seen.add(cleaned.uppercase())) {
                    cleanedList.add(cleaned)
                }
            }
            return cleanedList.joinToString("\n")
        }

        internal fun parseExcludedCodeTokensJson(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return emptyList()
            val trimmed = raw.trim()
            if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
                return try {
                    val array = JSONArray(trimmed)
                    val result = mutableListOf<String>()
                    val seen = hashSetOf<String>()
                    for (i in 0 until array.length()) {
                        val cleaned = normalizeExcludedToken(array.optString(i).orEmpty())
                        if (cleaned.isNotEmpty() && seen.add(cleaned.uppercase())) {
                            result.add(cleaned)
                        }
                    }
                    result
                } catch (_: Exception) {
                    emptyList()
                }
            }
            val result = mutableListOf<String>()
            val seen = hashSetOf<String>()
            trimmed.split("\n").forEach { line ->
                val cleaned = normalizeExcludedToken(line)
                if (cleaned.isNotEmpty() && seen.add(cleaned.uppercase())) {
                    result.add(cleaned)
                }
            }
            return result
        }

        private val IDENTITY_CODE_SIBLING_MAP: Map<IdentityCodeType, IdentityCodeType> = mapOf(
            IdentityCodeType.CAINIAO to IdentityCodeType.CAINIAO_APP,
            IdentityCodeType.CAINIAO_APP to IdentityCodeType.CAINIAO,
            IdentityCodeType.TAOBAO_ORDER to IdentityCodeType.TAOBAO,
            IdentityCodeType.TAOBAO to IdentityCodeType.TAOBAO_ORDER,
            IdentityCodeType.PINDUODUO_ID_CODE to IdentityCodeType.PINDUODUO,
            IdentityCodeType.PINDUODUO_ORDER to IdentityCodeType.PINDUODUO,
            IdentityCodeType.PINDUODUO to IdentityCodeType.PINDUODUO_ORDER,
            IdentityCodeType.JD_ORDER to IdentityCodeType.JD,
            IdentityCodeType.JD to IdentityCodeType.JD_ORDER
        )

        internal fun normalizeIdentityCodeOrder(order: List<IdentityCodeType>): List<IdentityCodeType> {
            val result = order.distinct().toMutableList()
            val missing = IdentityCodeType.entries.filterNot { it in result }
            for (item in missing) {
                val sibling = IDENTITY_CODE_SIBLING_MAP[item]
                val siblingIdx = if (sibling != null) result.indexOf(sibling) else -1
                if (sibling != null && siblingIdx >= 0) {
                    val insertIdx = if (item.ordinal < sibling.ordinal) siblingIdx else siblingIdx + 1
                    result.add(insertIdx, item)
                } else {
                    result.add(item)
                }
            }
            return result
        }

        internal fun parseIdentityCodeOrder(raw: String?): List<IdentityCodeType> {
            if (raw.isNullOrBlank()) return IdentityCodeType.entries
            val byName = IdentityCodeType.entries.associateBy { it.name }
            val parsed = raw.split(",")
                .mapNotNull { byName[it.trim()] }
            return normalizeIdentityCodeOrder(parsed)
        }

        internal fun serializeIdentityCodeOrder(order: List<IdentityCodeType>): String =
            normalizeIdentityCodeOrder(order).joinToString(",") { it.name }

        internal fun parseAppShortcutIds(raw: String?): List<String> {
            if (raw == null) {
                return io.github.mashirojkb.pickupcode.util.AppShortcutsManager.defaultShortcutIds()
            }
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed == io.github.mashirojkb.pickupcode.util.AppShortcutsManager.EMPTY_SHORTCUTS_SENTINEL) {
                return emptyList()
            }
            return trimmed.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        }

        internal fun serializeAppShortcutIds(ids: List<String>): String {
            val cleaned = ids.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            return if (cleaned.isEmpty()) {
                io.github.mashirojkb.pickupcode.util.AppShortcutsManager.EMPTY_SHORTCUTS_SENTINEL
            } else {
                cleaned.joinToString(",")
            }
        }

        internal fun normalizeClosingLeadMinutes(minutes: Int): Int =
            minutes.coerceIn(5, 240)

        internal fun serializeCustomSubLocationRulesJson(rules: List<CustomSubLocationRule>): String {
            if (rules.isEmpty()) return "[]"
            val arr = JSONArray()
            for (r in rules) {
                val clean = r.pattern.trim()
                if (clean.isEmpty()) continue
                arr.put(
                    JSONObject().apply {
                        put("id", r.id)
                        put("pattern", clean)
                        if (r.stationNumber != null) put("stationNumber", r.stationNumber)
                        else put("stationNumber", JSONObject.NULL)
                        put("isRegex", r.isRegex)
                    }
                )
            }
            return arr.toString()
        }

        internal fun parseCustomSubLocationRulesJson(raw: String?): List<CustomSubLocationRule> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                val out = mutableListOf<CustomSubLocationRule>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val pattern = obj.optString("pattern", "").trim()
                    if (pattern.isEmpty()) continue
                    val id = obj.optString("id", "").trim().ifEmpty { "sub_$i" }
                    val stationNum = if (obj.has("stationNumber") && !obj.isNull("stationNumber")) {
                        obj.optInt("stationNumber", -1).takeIf { it in 0..100 }
                    } else {
                        null
                    }
                    val isRegex = obj.optBoolean("isRegex", false)
                    out.add(CustomSubLocationRule(id = id, pattern = pattern, stationNumber = stationNum, isRegex = isRegex))
                }
                out
            }.getOrDefault(emptyList())
        }

        internal fun parseSubLocationOverrides(raw: String?): Map<Int, Boolean> {
            if (raw.isNullOrBlank()) return emptyMap()
            return try {
                val obj = JSONObject(raw)
                val result = LinkedHashMap<Int, Boolean>()
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val num = key.toIntOrNull()
                    if (num != null && num in 0..100) {
                        result[num] = obj.optBoolean(key, false)
                    }
                }
                result
            } catch (_: Exception) {
                emptyMap()
            }
        }

        internal fun serializeSubLocationOverrides(overrides: Map<Int, Boolean>): String {
            if (overrides.isEmpty()) return "{}"
            val obj = JSONObject()
            overrides.entries
                .filter { it.key in 0..100 }
                .sortedBy { it.key }
                .forEach { (stationNum, enabled) ->
                    obj.put(stationNum.toString(), enabled)
                }
            return obj.toString()
        }

        private val CHINESE_NUMERALS = mapOf(
            1 to "一",
            2 to "二",
            3 to "三",
            4 to "四",
            5 to "五",
            6 to "六",
            7 to "七",
            8 to "八",
            9 to "九",
            10 to "十",
            11 to "十一",
            12 to "十二",
            13 to "十三",
            14 to "十四",
            15 to "十五",
            16 to "十六",
            17 to "十七",
            18 to "十八",
            19 to "十九",
            20 to "二十"
        )

        fun defaultKeywordsForNumber(num: Int): List<String> {
            val cn = CHINESE_NUMERALS[num]
            return buildList {
                add("${num}号快递房")
                add("${num}号房")
                add("${num}号驿站")
                add("${num}号快递点")
                add("${num}号快递站")
                add("${num}号快递超市")
                add("${num}号菜鸟驿站")
                add("${num}号菜鸟")
                add("${num}号代收点")
                add("${num}号服务点")
                add("${num}号站点")
                add("${num}号站")
                add("${num}号快递柜")
                add("${num}号柜")
                add("${num}号丰巢")
                add("${num}号兔喜")
                if (cn != null) {
                    add("${cn}号快递房")
                    add("${cn}号房")
                    add("${cn}号驿站")
                    add("${cn}号快递点")
                    add("${cn}号快递站")
                }
            }
        }

        fun defaultStationRules(count: Int = 8): List<StationRule> {
            val safeCount = count.coerceIn(1, 20)
            return (1..safeCount).map { num ->
                StationRule(
                    stationNumber = num,
                    displayName = "${num}号快递房",
                    keywords = defaultKeywordsForNumber(num),
                    badgeNumber = num
                )
            }
        }

        fun campusPresetStationRules(): List<StationRule> = defaultStationRules(8)

        fun communityPresetStationRules(): List<StationRule> = listOf(
            StationRule(
                stationNumber = 1,
                displayName = "菜鸟驿站",
                keywords = listOf("菜鸟驿站", "菜鸟", "驿站"),
                badgeNumber = 1
            ),
            StationRule(
                stationNumber = 2,
                displayName = "丰巢快递柜",
                keywords = listOf("丰巢", "丰巢柜", "丰巢快递柜", "快递柜"),
                badgeNumber = 2
            ),
            StationRule(
                stationNumber = 3,
                displayName = "兔喜生活",
                keywords = listOf("兔喜生活", "兔喜", "兔喜快递超市"),
                badgeNumber = 3
            ),
            StationRule(
                stationNumber = 4,
                displayName = "拼多多驿站",
                keywords = listOf("拼多多驿站", "多多买菜", "多多代收", "拼多多服务站"),
                badgeNumber = 4
            ),
            StationRule(
                stationNumber = 5,
                displayName = "妈妈驿站 / 其他",
                keywords = listOf(
                    "妈妈驿站", "中邮速递易", "速递易", "近邻宝", "递易校园", "小兵驿站",
                    "熊猫快收", "快宝驿站", "驿收发", "蓝店", "邻里驿站", "蜂箱", "小蜜蜂驿站", "云柜"
                ),
                badgeNumber = 5
            )
        )

        private fun serializeStationRulesJson(rules: List<StationRule>): String {
            val array = JSONArray()
            for (rule in rules) {
                val obj = JSONObject()
                obj.put("stationNumber", rule.stationNumber)
                obj.put("displayName", rule.displayName)
                if (rule.badgeNumber != null) {
                    obj.put("badgeNumber", rule.badgeNumber)
                } else {
                    obj.put("badgeNumber", JSONObject.NULL)
                }
                val kwArray = JSONArray()
                rule.keywords.forEach { kwArray.put(it) }
                obj.put("keywords", kwArray)
                if (rule.customBusinessHours != null) {
                    obj.put("customBusinessHours", rule.customBusinessHours.toJsonObject())
                }
                array.put(obj)
            }
            return array.toString()
        }

        /**
         * 严格解析识别规则口令文本：不合法或无有效规则时返回 null（绝不误覆盖为默认规则）
         */
        fun parseStationRulesTokenStrict(rawText: String): List<StationRule>? {
            val trimmed = rawText.trim()
            val startIdx = trimmed.indexOf('[')
            val endIdx = trimmed.lastIndexOf(']')
            if (startIdx < 0 || endIdx <= startIdx) return null
            val jsonPart = trimmed.substring(startIdx, endIdx + 1)
            return parseStationRulesJsonOrNull(jsonPart)?.takeIf { it.isNotEmpty() }
        }

        private fun parseStationRulesJsonOrNull(json: String): List<StationRule>? {
            return try {
                val parsedList = mutableListOf<StationRule>()
                val seenNumbers = hashSetOf<Int>()
                val array = JSONArray(json)
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: return null
                    val num = obj.optInt("stationNumber", 0)
                    if (num in 1..100 && seenNumbers.add(num)) {
                        val name = obj.optString("displayName", "").trim().ifEmpty { "${num}号快递房" }
                        val badgeNumber = if (obj.has("badgeNumber")) {
                            if (obj.isNull("badgeNumber")) null
                            else obj.optInt("badgeNumber", num).takeIf { it in 1..20 }
                        } else {
                            num.takeIf { it in 1..20 }
                        }
                        val kwArray = obj.optJSONArray("keywords")
                        val kws = mutableListOf<String>()
                        if (kwArray != null) {
                            for (j in 0 until kwArray.length()) {
                                val kw = kwArray.optString(j)?.trim().orEmpty()
                                if (kw.isNotEmpty()) kws.add(kw)
                            }
                        }
                        val customHours = StationBusinessHours.fromJsonObject(obj.optJSONObject("customBusinessHours"))
                        parsedList.add(
                            StationRule(
                                stationNumber = num,
                                displayName = name,
                                keywords = kws.distinct(),
                                badgeNumber = badgeNumber,
                                customBusinessHours = customHours
                            )
                        )
                    }
                }
                // 保持用户拖拽排序后的顺序，不再强制按 stationNumber 排序
                parsedList
            } catch (_: Exception) {
                null
            }
        }

        const val MAX_STATION_NUMBER = 100
        private val WHITESPACE_REGEX = Regex("""\s+""")
        private val NAME_NUMBER_PREFIX_REGEX = Regex("""^(\d{1,2})号""")

        internal fun resolveRulesForBackupRestore(
            backupRules: List<StationRule>,
            currentRules: List<StationRule>,
            preserveReferencedStationNumbers: Set<Int>
        ): List<StationRule> {
            if (preserveReferencedStationNumbers.isEmpty()) return backupRules
            val backupNums = backupRules.mapTo(hashSetOf()) { it.stationNumber }
            val preserved = currentRules.filter { rule ->
                rule.stationNumber in preserveReferencedStationNumbers &&
                    rule.stationNumber in 1..MAX_STATION_NUMBER &&
                    rule.stationNumber !in backupNums
            }
            return if (preserved.isEmpty()) backupRules else backupRules + preserved
        }

        internal fun resolveMissingRulesForMerge(
            currentRules: List<StationRule>,
            backupRules: List<StationRule>
        ): List<StationRule> {
            val existingNums = currentRules.mapTo(hashSetOf()) { it.stationNumber }
            val existingNames = currentRules
                .map { it.displayName.trim().lowercase().replace(WHITESPACE_REGEX, "") }
                .filter { it.isNotEmpty() }
                .toHashSet()
            val result = mutableListOf<StationRule>()
            for (rule in backupRules) {
                if (rule.stationNumber !in 1..MAX_STATION_NUMBER) continue
                if (rule.stationNumber in existingNums) continue
                val normName = rule.displayName.trim().lowercase().replace(WHITESPACE_REGEX, "")
                if (normName.isNotEmpty() && normName in existingNames) continue
                existingNums.add(rule.stationNumber)
                if (normName.isNotEmpty()) existingNames.add(normName)
                result.add(rule)
            }
            return result
        }

        internal fun allocateNextStationNumber(currentRules: List<StationRule>): Int? {
            val usedNumbers = currentRules.map { it.stationNumber }.toSet()
            return (1..MAX_STATION_NUMBER).firstOrNull { it !in usedNumbers }
        }

        internal fun findMatchingRuleForAutoLearn(
            currentRules: List<StationRule>,
            candidateName: String,
            candidateKeywords: List<String>
        ): StationRule? {
            val cleanName = candidateName.trim()
            if (cleanName.isNotEmpty()) {
                val matched = io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser
                    .matchStation(cleanName, currentRules)
                if (matched.first > 0) {
                    currentRules.firstOrNull { it.stationNumber == matched.first }?.let { return it }
                }
                val normName = cleanName.lowercase().replace(WHITESPACE_REGEX, "")
                currentRules.firstOrNull { rule ->
                    rule.displayName.trim().lowercase().replace(WHITESPACE_REGEX, "") == normName
                }?.let { return it }
            }
            val normCandidateKws = candidateKeywords
                .map { it.trim().lowercase().replace(WHITESPACE_REGEX, "") }
                .filter { it.isNotEmpty() }
                .toSet()
            if (normCandidateKws.isNotEmpty()) {
                currentRules.firstOrNull { rule ->
                    val ruleTokens = buildSet {
                        add(rule.displayName.trim().lowercase().replace(WHITESPACE_REGEX, ""))
                        rule.keywords.forEach { kw ->
                            add(kw.trim().lowercase().replace(WHITESPACE_REGEX, ""))
                        }
                    }
                    normCandidateKws.any { it in ruleTokens }
                }?.let { return it }
            }
            return null
        }

        private fun parseStationRulesJson(json: String): List<StationRule> {
            return parseStationRulesJsonOrNull(json) ?: defaultStationRules()
        }
    }
}
