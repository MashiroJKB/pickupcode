package io.github.mashirojkb.pickupcode.data.parser

import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode

/**
 * 取件码「二级位置」（柜号 / 货架 / 分区）提取、一级快递房去重与两级自然排序工具：
 * - 纯函数解析，直接基于已存 `rawMessage` / `stationRawName` 实时生效，无需变更 Room Schema；
 * - 自动剥离与一级快递房名/关键词重复的位置词，避免出现「2号柜 → 2号柜 579633」；
 * - 两级排序严格遵循：二级位置（1–9 数值自然序 → A–Z → 其他功能区 → 无二级位置固定归尾）→ 现有取件码排序。
 */
object SubLocationExtractor {

    private val CHINESE_NUM_MAP = mapOf(
        "一" to "1", "二" to "2", "两" to "2", "三" to "3", "四" to "4", "五" to "5",
        "六" to "6", "七" to "7", "八" to "8", "九" to "9", "十" to "10",
        "十一" to "11", "十二" to "12", "十三" to "13", "十四" to "14", "十五" to "15",
        "十六" to "16", "十七" to "17", "十八" to "18", "十九" to "19", "二十" to "20"
    )

    private val CHINESE_SUB_NUM_REGEX = Regex(
        """(?<![一二三四五六七八九十])(二十|十[一二三四五六七八九]|[一二三四五六七八九十两])\s*(号(?:丰巢柜|快递柜|自提柜|智能柜|柜|格|机|箱|货架|架|窗口|排|区|棚))"""
    )

    private val URL_REGEX = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
    private val PHONE_REGEX = Regex("""(?<![A-Za-z0-9-])(?:\+?86[-\s]?)?1[3-9]\d[\d\*＊]{7,9}(?:[-转#]\d{2,6})?(?![A-Za-z0-9-])""")
    private val TIME_DATE_REGEX = Regex("""\d{1,2}:\d{2}|\d{1,2}月\d{1,2}日|20\d{2}[-/.]\d{1,2}[-/.]\d{1,2}""")

    // P1: 数字 + 号 + 柜/货架/窗口/机/箱/格/排/区（如 2号柜、2号丰巢柜、3号货架、1号窗口）
    private val NUMERIC_UNIT_REGEX = Regex(
        """(?<![A-Za-z0-9-])(\d{1,3})\s*号\s*(丰巢柜|快递柜|自提柜|智能柜|柜|货架|架|窗口|机|箱|格|排|区)(?![A-Za-z0-9])"""
    )

    // P2: 字母(+可选1~2位数字) + 可选号 + 区/柜/货架/排（如 A区、B2区、A1柜、B2号柜、C货架）
    private val ALPHA_UNIT_REGEX = Regex(
        """(?<![A-Za-z0-9-])([A-Za-z]\d{0,2})\s*(?:号)?\s*(丰巢柜|快递柜|自提柜|智能柜|柜|货架|架|区|排)(?![A-Za-z0-9-])"""
    )

    // P3: 反向写法（如 丰巢柜#2、快递柜2、柜2、货架A、A区反向“区A”）
    private val REVERSE_UNIT_REGEX = Regex(
        """(丰巢柜|快递柜|自提柜|智能柜|货架|柜|区)\s*[#＃第]?\s*([A-Za-z]?\d{1,3}|[A-Za-z])(?!\s*(?:号?(?:楼|栋|单元|室|门|街|路)))(?![A-Za-z0-9-])"""
    )

    // P4: 明确功能区/方位分区（仅当不属于一级快递房名时生效）
    private val NAMED_ZONE_REGEX = Regex(
        """(超大件区|大件区|生鲜区|冷链区|冷冻区|冷藏区|重件区|地堆区|异形区|东区|西区|南区|北区|东柜|西柜|南柜|北柜|主柜|副柜|大柜|中柜|小柜)"""
    )

    private fun normalizeText(input: String): String {
        if (input.isBlank()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    in '０'..'９' -> ('0'.code + (ch.code - '０'.code)).toChar()
                    in 'Ａ'..'Ｚ' -> ('A'.code + (ch.code - 'Ａ'.code)).toChar()
                    in 'ａ'..'ｚ' -> ('a'.code + (ch.code - 'ａ'.code)).toChar()
                    '－' -> '-'
                    '＃' -> '#'
                    else -> ch
                }
            )
        }
        return CHINESE_SUB_NUM_REGEX.replace(sb.toString()) { m ->
            val digit = CHINESE_NUM_MAP[m.groupValues[1]] ?: m.groupValues[1]
            "$digit${m.groupValues[2]}"
        }
    }

    private fun canonicalUnit(rawUnit: String): String = when (rawUnit) {
        "丰巢柜", "快递柜", "自提柜", "智能柜", "柜" -> "柜"
        "货架", "架" -> "货架"
        else -> rawUnit
    }

    private fun stripNoise(text: String, code: String): String {
        var cleaned = URL_REGEX.replace(text, " ")
        cleaned = PHONE_REGEX.replace(cleaned, " ")
        cleaned = TIME_DATE_REGEX.replace(cleaned, " ")
        val trimmedCode = code.trim()
        if (trimmedCode.length >= 2) {
            cleaned = cleaned.replace(trimmedCode, " ", ignoreCase = true)
        }
        return cleaned
    }

    private fun normalizeCompareKey(text: String): String =
        normalizeText(text)
            .replace(Regex("""[\s\-_#·•,，。:：()（）\[\]【】]"""), "")
            .uppercase()

    /**
     * 判断候选二级位置是否与一级快递房名称或关键词重复：
     * - 例如快递房名为「2号快递柜」或关键词含「2号柜」时，「2号柜」应去重；
     * - 快递房名为「1号快递房」时，「2号柜」与之不同，正常保留；
     * - 取件码自身已含该前缀（如「大件区-12」）时去重。
     */
    internal fun isDuplicateWithStationOrCode(
        candidate: String,
        code: String,
        stationDisplayName: String,
        stationKeywords: List<String>
    ): Boolean {
        val candKey = normalizeCompareKey(candidate)
        if (candKey.isEmpty()) return true

        val codeKey = normalizeCompareKey(code)
        if (codeKey.isNotEmpty() && codeKey.startsWith(candKey)) return true

        // 构造候选的等价展开形态（如 2号柜 -> 同时视为 2号快递柜 / 2号丰巢柜 等）
        val numCabinetMatch = Regex("""^(\d{1,3})号柜$""").matchEntire(candKey)
        val candVariants = buildSet {
            add(candKey)
            if (numCabinetMatch != null) {
                val n = numCabinetMatch.groupValues[1]
                add("${n}号快递柜")
                add("${n}号丰巢柜")
                add("${n}号自提柜")
                add("${n}号智能柜")
            }
        }

        val stationKeys = buildList {
            val disp = normalizeCompareKey(stationDisplayName)
            if (disp.isNotEmpty()) add(disp)
            stationKeywords.forEach { kw ->
                val k = normalizeCompareKey(kw)
                if (k.length >= 2) add(k)
            }
        }

        for (stKey in stationKeys) {
            if (candVariants.any { v -> stKey == v || stKey.contains(v) }) {
                return true
            }
        }
        return false
    }

    /**
     * 从文本中移除已精确命中一级快递房的关键词片段，避免「2号快递房」等一级名称干扰后续正则
     */
    private fun maskStationLabelInText(
        text: String,
        stationDisplayName: String,
        stationKeywords: List<String>
    ): String {
        val tokens = (listOf(stationDisplayName) + stationKeywords)
            .map { normalizeText(it).trim() }
            .filter { it.length >= 2 }
            .distinct()
            .sortedByDescending { it.length }
        var masked = text
        for (tok in tokens) {
            // 不抹除泛化词（如单独的「丰巢」「菜鸟」「快递柜」），否则会破坏「丰巢2号柜」「2号快递柜」的单位
            if (tok in GENERIC_STATION_WORDS) continue
            masked = masked.replace(tok, " ", ignoreCase = true)
        }
        return masked
    }

    private val GENERIC_STATION_WORDS = setOf(
        "丰巢", "丰巢柜", "丰巢快递柜", "菜鸟", "菜鸟驿站", "兔喜", "兔喜生活",
        "妈妈驿站", "快递柜", "快递房", "驿站", "代收点", "服务站", "服务点",
        "拼多多驿站", "拼多多服务站", "多多买菜", "多多代收", "速递易", "近邻宝", "云柜"
    )

    private fun extractFromNormalizedText(
        text: String,
        code: String,
        stationDisplayName: String,
        stationKeywords: List<String>
    ): String {
        if (text.isBlank()) return ""
        val cleaned = stripNoise(maskStationLabelInText(text, stationDisplayName, stationKeywords), code)

        // P1: 数字 + 号 + 单位（如 2号柜、3号货架、1号窗口）
        for (m in NUMERIC_UNIT_REGEX.findAll(cleaned)) {
            val num = m.groupValues[1].trimStart('0').ifEmpty { "0" }
            val unit = canonicalUnit(m.groupValues[2])
            val candidate = "${num}号$unit"
            if (candidate.length <= 6 && !isDuplicateWithStationOrCode(candidate, code, stationDisplayName, stationKeywords)) {
                return candidate
            }
        }

        // P2: 字母(+数字) + 单位（如 A区、B2柜、C货架）
        for (m in ALPHA_UNIT_REGEX.findAll(cleaned)) {
            val prefix = m.groupValues[1].uppercase()
            val unit = canonicalUnit(m.groupValues[2])
            val candidate = "$prefix$unit"
            if (candidate.length <= 6 && !isDuplicateWithStationOrCode(candidate, code, stationDisplayName, stationKeywords)) {
                return candidate
            }
        }

        // P3: 反向写法（如 丰巢柜#2 -> 2号柜，货架A -> A货架）
        for (m in REVERSE_UNIT_REGEX.findAll(cleaned)) {
            val unit = canonicalUnit(m.groupValues[1])
            val token = m.groupValues[2].uppercase()
            val candidate = if (token.all { it in '0'..'9' }) {
                "${token.trimStart('0').ifEmpty { "0" }}号$unit"
            } else {
                "$token$unit"
            }
            if (candidate.length <= 6 && !isDuplicateWithStationOrCode(candidate, code, stationDisplayName, stationKeywords)) {
                return candidate
            }
        }

        // P4: 明确功能区 / 方位区（如 大件区、冷链区、东柜）
        for (m in NAMED_ZONE_REGEX.findAll(cleaned)) {
            val candidate = m.groupValues[1]
            if (candidate.length <= 6 && !isDuplicateWithStationOrCode(candidate, code, stationDisplayName, stationKeywords)) {
                return candidate
            }
        }

        return ""
    }

    /**
     * 提取单条取件记录的二级位置前缀（如 "2号柜" / "A区" / "大件区"），无法识别或与一级快递房重复时返回 ""。
     */
    fun extract(
        item: PickupItemEntity,
        stationDisplayName: String,
        stationKeywords: List<String> = emptyList()
    ): String {
        val rawNorm = normalizeText(item.rawMessage)
        val fromRaw = extractFromNormalizedText(rawNorm, item.code, stationDisplayName, stationKeywords)
        if (fromRaw.isNotEmpty()) return fromRaw

        val stationRawNorm = normalizeText(item.stationRawName)
        if (stationRawNorm.isNotEmpty()) {
            return extractFromNormalizedText(stationRawNorm, item.code, stationDisplayName, stationKeywords)
        }
        return ""
    }

    /**
     * 组合二级位置与取件码的纯文本展示形式（无二级位置时原样返回取件码）
     */
    fun formatDisplayCode(subLocation: String, code: String): String {
        val cleanSub = subLocation.trim()
        return if (cleanSub.isEmpty()) code else "$cleanSub $code"
    }

    /**
     * 比较两个二级位置：
     * - 有二级位置排在无二级位置之前（无二级位置统一固定归尾）；
     * - 两者均有二级位置时采用自然排序：1–9 数值优先 → A–Z 字母序 → 中文功能区。
     */
    fun compareSubLocations(subA: String, subB: String): Int {
        val aEmpty = subA.isBlank()
        val bEmpty = subB.isBlank()
        if (aEmpty && bEmpty) return 0
        if (aEmpty) return 1
        if (bEmpty) return -1
        return PickupItemEntity.compareCodesNaturally(subA, subB)
    }

    /**
     * 统一排序入口（供首页卡片、桌面小组件、分享长图三端复用）：
     * - `showSubLocation == false`：保持现有 `PickupItemEntity.sortItems` 逻辑不变；
     * - `showSubLocation == true`：先按二级位置两级自然排序，再在同一二级位置内按 `sortMode` 排序。
     */
    fun sortItemsForDisplay(
        items: List<PickupItemEntity>,
        sortMode: PickupSortMode,
        showSubLocation: Boolean,
        stationDisplayName: String,
        stationKeywords: List<String> = emptyList()
    ): List<PickupItemEntity> {
        if (items.size <= 1) return items
        if (!showSubLocation) {
            return PickupItemEntity.sortItems(items, sortMode)
        }
        val subLocMap = HashMap<Long, String>(items.size)
        val fallbackSubLocs = IdentityHashMapWrapper(items, stationDisplayName, stationKeywords, subLocMap)
        val secondaryComparator = when (sortMode) {
            PickupSortMode.NAME_ASC -> PickupItemEntity.NaturalCodeComparator
            PickupSortMode.ARRIVAL_TIME -> PickupItemEntity.ArrivalTimeComparator
        }
        return items.sortedWith { a, b ->
            val subA = fallbackSubLocs.get(a)
            val subB = fallbackSubLocs.get(b)
            val subCmp = compareSubLocations(subA, subB)
            if (subCmp != 0) subCmp else secondaryComparator.compare(a, b)
        }
    }

    private class IdentityHashMapWrapper(
        items: List<PickupItemEntity>,
        stationDisplayName: String,
        stationKeywords: List<String>,
        private val byId: HashMap<Long, String>
    ) {
        private val byIdentity = java.util.IdentityHashMap<PickupItemEntity, String>(items.size)

        init {
            for (item in items) {
                val sub = extract(item, stationDisplayName, stationKeywords)
                if (item.id != 0L) {
                    byId[item.id] = sub
                }
                byIdentity[item] = sub
            }
        }

        fun get(item: PickupItemEntity): String =
            byIdentity[item] ?: (if (item.id != 0L) byId[item.id] else null) ?: ""
    }
}
