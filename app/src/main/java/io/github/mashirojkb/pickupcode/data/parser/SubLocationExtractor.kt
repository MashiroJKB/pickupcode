package io.github.mashirojkb.pickupcode.data.parser

import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode

/**
 * 用户自定义二级位置规则（Phase 4.2）：
 * - stationNumber == null 表示全局生效，非空表示仅对指定快递房生效；
 * - isRegex == false 时按关键词匹配并直接输出匹配到的词（若含分隔符后缀则提取后续片段）；
 * - isRegex == true 时按正则安全匹配（优先 group(1)，否则整段匹配值）。
 */
data class CustomSubLocationRule(
    val id: String,
    val pattern: String,
    val stationNumber: Int? = null,
    val isRegex: Boolean = false
)

/**
 * 取件码「二级位置」（柜体/主机 / 分区 / 货架 / 格口）提取、一级快递房去重、多层级合并与两级自然排序工具：
 * - 强开关门禁：仅当目标快递房已开启「二级位置显示」（enabled = true）时才执行提取；
 * - 兼容手动录入的 `[SUB_LOC:...]` 标记，无需变更 Room Schema；
 * - 多层级去重合并：同时命中主机与格口时合并为 `1号主机·13-02`，若快递房名已含 `1号主机` 则仅留 `13-02格口`；
 * - 两级排序严格遵循：二级位置（1–9 数值自然序 → A–Z → 其他功能区 → 无二级位置固定归尾）→ 现有取件码排序。
 */
object SubLocationExtractor {

    private const val MANUAL_SUB_LOC_PREFIX = "[SUB_LOC:"
    private const val MANUAL_SUB_LOC_SUFFIX = "]"
    const val MAX_CUSTOM_REGEX_LENGTH = 80
    private const val CUSTOM_REGEX_CACHE_CAPACITY = 32
    private val MANUAL_SUB_LOC_REGEX = Regex("""\[SUB_LOC:([^\]\n]{1,24})]""")
    private val NORMALIZE_COMPARE_KEY_REGEX = Regex("""[\s\-_#·•,，。:：()（）\[\]【】]""")
    private val NUM_CABINET_REGEX = Regex("""^(\d{1,3})号柜$""")
    private val NUM_HOST_REGEX = Regex("""^(\d{1,3})号主机$""")
    private val CUSTOM_SEP_AFTER_REGEX = Regex("""^([\u4e00-\u9fa5A-Za-z0-9\-]{1,12})""")
    // 拦截常见嵌套量词（如 (.+)+、(.*)*、(a+){2,}、(a|aa)+）避免自定义正则触发回溯卡顿
    private val NESTED_QUANTIFIER_REGEX = Regex("""\([^()]*[+*][^()]*\)\s*[+*{]""")
    private val REPEATED_QUANTIFIER_REGEX = Regex("""[+*]\s*[+*]""")
    private val BACKREFERENCE_REGEX = Regex("""\\[1-9]""")

    private val customRegexCacheLock = Any()
    private val customRegexCache = object : LinkedHashMap<String, Regex>(CUSTOM_REGEX_CACHE_CAPACITY + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Regex>?): Boolean {
            return size > CUSTOM_REGEX_CACHE_CAPACITY
        }
    }

    /**
     * 校验用户自定义正则表达式安全性：限制长度 <= 80、拒绝嵌套量词/反向引用并确认可编译。
     */
    fun isSafeCustomRegex(pattern: String): Boolean {
        val trimmed = pattern.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_CUSTOM_REGEX_LENGTH) return false
        if (NESTED_QUANTIFIER_REGEX.containsMatchIn(trimmed)) return false
        if (REPEATED_QUANTIFIER_REGEX.containsMatchIn(trimmed)) return false
        if (BACKREFERENCE_REGEX.containsMatchIn(trimmed)) return false
        return runCatching { Regex(trimmed, RegexOption.IGNORE_CASE) }.isSuccess
    }

    private fun getOrCompileCustomRegex(pattern: String): Regex? {
        if (!isSafeCustomRegex(pattern)) return null
        synchronized(customRegexCacheLock) {
            customRegexCache[pattern]?.let { return it }
        }
        val compiled = runCatching { Regex(pattern, RegexOption.IGNORE_CASE) }.getOrNull() ?: return null
        synchronized(customRegexCacheLock) {
            customRegexCache[pattern] = compiled
        }
        return compiled
    }

    private val CHINESE_NUM_MAP = mapOf(
        "一" to "1", "二" to "2", "两" to "2", "三" to "3", "四" to "4", "五" to "5",
        "六" to "6", "七" to "7", "八" to "8", "九" to "9", "十" to "10",
        "十一" to "11", "十二" to "12", "十三" to "13", "十四" to "14", "十五" to "15",
        "十六" to "16", "十七" to "17", "十八" to "18", "十九" to "19", "二十" to "20"
    )

    private val CHINESE_SUB_NUM_REGEX = Regex(
        """(?<![一二三四五六七八九十])(二十|十[一二三四五六七八九]|[一二三四五六七八九十两])\s*([号组]?(?:主机|副柜|主柜|丰巢柜|快递柜|自提柜|智能柜|生鲜柜|冷链柜|柜|格口|格|机|箱门|箱|货架|架|窗口|排|区|棚))"""
    )

    private val URL_REGEX = Regex("""https?://\S+""", RegexOption.IGNORE_CASE)
    private val PHONE_REGEX = Regex("""(?<![A-Za-z0-9-])(?:\+?86[-\s]?)?1[3-9]\d[\d\*＊]{7,9}(?:[-转#]\d{2,6})?(?![A-Za-z0-9-])""")
    private val TIME_DATE_REGEX = Regex("""\d{1,2}:\d{2}(?::\d{2})?|\d{1,2}月\d{1,2}日|20\d{2}[-/.年]\d{1,2}[-/.月]\d{1,2}日?""")

    // 优先级 1A：主机 / 副柜 / 主柜 / 智能柜 / 快递柜 / 丰巢柜 / 自提柜 / 生鲜柜 / 冷链柜 / 柜 & 方位柜
    private val HOST_OR_CABINET_REGEX = Regex(
        """(?<![A-Za-z0-9-])([A-Za-z]\d{0,2}|\d{1,3})\s*([号组])?\s*(主机|副柜|主柜|智能柜|快递柜|丰巢柜|自提柜|生鲜柜|冷链柜|柜)(?![A-Za-z0-9])"""
    )
    private val DIRECTION_CABINET_REGEX = Regex("""([东西南北中]门?柜)""")

    // 优先级 1B：分区 / 特殊功能区 / 货架 / 排 / 窗口 & 连字符/括号后缀（如 兔喜生活-2号柜、菜鸟驿站（A区）、丰巢-东门柜）
    private val ZONE_OR_SHELF_REGEX = Regex(
        """(?<![A-Za-z0-9-])([A-Za-z]\d{0,2}|\d{1,3}|[东西南北中])\s*(号)?\s*(区|货架|架|排|窗口)(?![A-Za-z0-9-])"""
    )
    private val SPECIAL_ZONE_REGEX = Regex(
        """(超大件区|大件区|重货区|重件区|生鲜区|冷链区|冷冻区|冷藏区|异形件?区|地堆区|自助区|人工区|主柜|副柜|大柜|中柜|小柜)"""
    )
    private val REVERSE_UNIT_REGEX = Regex(
        """(丰巢柜|快递柜|自提柜|智能柜|货架|柜|区)\s*[#＃第]?\s*([A-Za-z]?\d{1,3}|[A-Za-z])(?!\s*(?:号?(?:楼|栋|单元|室|门|街|路)))(?![A-Za-z0-9-])"""
    )
    private val HYPHEN_OR_BRACKET_SUFFIX_REGEX = Regex(
        """(?:(?<=[\u4e00-\u9fa5])[-—–]\s*|[(（]\s*)([A-Za-z0-9一二三四五六七八九十东西南北中]{1,6}(?:号?(?:主机|副柜|主柜|智能柜|快递柜|丰巢柜|自提柜|生鲜柜|冷链柜|门柜|柜|区|货架|架|排|窗口)))\s*[)）]?"""
    )

    // 优先级 2：格口 / 箱门（如 13-02格口、2号格口、A1柜门、8号箱）
    private val LOCKER_SLOT_REGEX = Regex(
        """(?<![A-Za-z0-9-])([A-Za-z0-9]{1,4}(?:-[A-Za-z0-9]{1,4})?)\s*(格口|号格口|号格|柜门|号箱|箱门)"""
    )

    private val GENERIC_STATION_WORDS = setOf(
        "丰巢", "丰巢柜", "丰巢快递柜", "菜鸟", "菜鸟驿站", "兔喜", "兔喜生活",
        "妈妈驿站", "快宝驿站", "快递柜", "快递房", "驿站", "代收点", "服务站", "服务点",
        "拼多多驿站", "拼多多服务站", "多多买菜", "多多代收", "速递易", "近邻宝", "云柜", "递易智能", "递易"
    )

    fun encodeManualSubLocationTag(subLocation: String): String {
        val clean = subLocation.trim().replace("]", "").take(24)
        return if (clean.isEmpty()) "" else "$MANUAL_SUB_LOC_PREFIX$clean$MANUAL_SUB_LOC_SUFFIX"
    }

    fun extractManualSubLocation(rawMessage: String): String {
        val m = MANUAL_SUB_LOC_REGEX.find(rawMessage) ?: return ""
        return m.groupValues[1].trim()
    }

    fun resolveManualSubLocation(item: PickupItemEntity): String {
        val columnValue = item.subLocation.trim()
        if (columnValue.isNotEmpty()) return columnValue
        return extractManualSubLocation(item.rawMessage)
    }

    fun stripManualSubLocationTag(rawMessage: String): String {
        return MANUAL_SUB_LOC_REGEX.replace(rawMessage, "").trim()
    }

    private fun normalizeText(input: String): String {
        if (input.isBlank()) return ""
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(
                when (ch) {
                    in '０'..'９' -> ('0'.code + (ch.code - '０'.code)).toChar()
                    in 'Ａ'..'Ｚ' -> ('A'.code + (ch.code - 'Ａ'.code)).toChar()
                    in 'ａ'..'ｚ' -> ('a'.code + (ch.code - 'ａ'.code)).toChar()
                    '－', '—', '–', '−' -> '-'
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
        cleaned = PickupRulesRegistry.WAYBILL_NUMBER_REGEX.replace(cleaned, " ")
        val trimmedCode = code.trim()
        if (trimmedCode.length >= 2) {
            cleaned = cleaned.replace(trimmedCode, " ", ignoreCase = true)
        }
        return cleaned
    }

    private fun normalizeCompareKey(text: String): String =
        normalizeText(text)
            .replace(NORMALIZE_COMPARE_KEY_REGEX, "")
            .uppercase()

    /**
     * 判断候选二级位置是否与一级快递房名称或关键词重复：
     * - 例如快递房名为「2号快递柜」或关键词含「2号柜」时，「2号柜」应去重；
     * - 快递房名为「极兔1号主机」时，「1号主机」应去重；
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

        val numCabinetMatch = NUM_CABINET_REGEX.matchEntire(candKey)
        val numHostMatch = NUM_HOST_REGEX.matchEntire(candKey)
        val candVariants = buildSet {
            add(candKey)
            if (numCabinetMatch != null) {
                val n = numCabinetMatch.groupValues[1]
                add("${n}号快递柜")
                add("${n}号丰巢柜")
                add("${n}号自提柜")
                add("${n}号智能柜")
            }
            if (numHostMatch != null) {
                val n = numHostMatch.groupValues[1]
                add("${n}号主机快递柜")
                add("${n}号主机柜")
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
            if (tok in GENERIC_STATION_WORDS) continue
            // 若命中复合名如「兔喜生活-2号柜」，保留连字符后的二级后缀供后续提取
            masked = masked.replace(tok, " ", ignoreCase = true)
        }
        return masked
    }

    private fun applyCustomRules(
        rawNorm: String,
        stationNumber: Int,
        code: String,
        stationDisplayName: String,
        stationKeywords: List<String>,
        customRules: List<CustomSubLocationRule>
    ): String {
        if (customRules.isEmpty()) return ""
        val applicable = customRules.filter { it.stationNumber == null || it.stationNumber == stationNumber }
            .sortedByDescending { if (it.stationNumber != null) 1 else 0 }
        for (rule in applicable) {
            val pat = rule.pattern.trim()
            if (pat.isEmpty()) continue
            val matched = if (rule.isRegex) {
                runCatching {
                    val compiled = getOrCompileCustomRegex(pat) ?: return@runCatching ""
                    val m = compiled.find(rawNorm)
                    if (m != null) {
                        val g1 = if (m.groupValues.size > 1) m.groupValues[1].trim() else ""
                        g1.ifEmpty { m.value.trim() }
                    } else {
                        ""
                    }
                }.getOrDefault("")
            } else {
                val normPat = normalizeText(pat)
                val idx = rawNorm.indexOf(normPat, ignoreCase = true)
                if (idx >= 0) {
                    // 支持「分隔符」写法（如以 "-" / "：" 结尾）时取后面连续位置词
                    if (normPat.endsWith("-") || normPat.endsWith(":") || normPat.endsWith("：")) {
                        val after = rawNorm.substring(idx + normPat.length).trim()
                        CUSTOM_SEP_AFTER_REGEX.find(after)?.groupValues?.get(1).orEmpty()
                    } else {
                        normPat
                    }
                } else {
                    ""
                }
            }
            val clean = matched.trim().take(16)
            if (clean.isNotEmpty() && !isDuplicateWithStationOrCode(clean, code, stationDisplayName, stationKeywords)) {
                return clean
            }
        }
        return ""
    }

    private fun extractFromNormalizedText(
        rawNorm: String,
        code: String,
        stationDisplayName: String,
        stationKeywords: List<String>
    ): String {
        if (rawNorm.isBlank()) return ""
        val cleaned = stripNoise(maskStationLabelInText(rawNorm, stationDisplayName, stationKeywords), code)

        // 先尝试从原始文本中捕获连字符/括号复合后缀（如 兔喜生活-2号柜、菜鸟驿站（A区）、丰巢-东门柜）
        var primaryHostOrCabinet = ""
        for (m in HYPHEN_OR_BRACKET_SUFFIX_REGEX.findAll(rawNorm)) {
            val rawSuffix = m.groupValues[1].trim()
            val normSuffix = normalizeCabinetSuffix(rawSuffix)
            if (normSuffix.isNotEmpty() && !isDuplicateWithStationOrCode(normSuffix, code, stationDisplayName, stationKeywords)) {
                primaryHostOrCabinet = normSuffix
                break
            }
        }

        // 优先级 1A：主机 / 副柜 / 主柜 / 各类快递柜
        if (primaryHostOrCabinet.isEmpty()) {
            for (m in HOST_OR_CABINET_REGEX.findAll(cleaned)) {
                val id = m.groupValues[1].uppercase().let { tok ->
                    if (tok.all { it in '0'..'9' }) tok.trimStart('0').ifEmpty { "0" } else tok
                }
                val marker = m.groupValues[2].ifEmpty { if (id.all { it in '0'..'9' }) "号" else "" }
                val rawUnit = m.groupValues[3]
                val unit = when (rawUnit) {
                    "主机", "副柜", "主柜", "生鲜柜", "冷链柜" -> rawUnit
                    else -> canonicalUnit(rawUnit)
                }
                val candidate = "$id$marker$unit"
                if (candidate.length <= 10 && !isDuplicateWithStationOrCode(candidate, code, stationDisplayName, stationKeywords)) {
                    primaryHostOrCabinet = candidate
                    break
                }
            }
        }

        if (primaryHostOrCabinet.isEmpty()) {
            for (m in DIRECTION_CABINET_REGEX.findAll(cleaned)) {
                val cand = m.groupValues[1]
                if (!isDuplicateWithStationOrCode(cand, code, stationDisplayName, stationKeywords)) {
                    primaryHostOrCabinet = cand
                    break
                }
            }
        }

        // 优先级 2：格口 / 箱门（支持与主机多层级合并）
        var slotPart = ""
        var slotNumberOnly = ""
        for (m in LOCKER_SLOT_REGEX.findAll(cleaned)) {
            val slotId = m.groupValues[1].uppercase()
            val slotUnit = m.groupValues[2]
            val fullSlot = "$slotId$slotUnit"
            if (fullSlot.length <= 12 && !isDuplicateWithStationOrCode(fullSlot, code, stationDisplayName, stationKeywords)) {
                slotPart = fullSlot
                slotNumberOnly = slotId
                break
            }
        }

        // 多层级去重合并：同时命中主机/柜体与格口时合并为「1号主机·13-02」；若主名已含主机则仅留「13-02格口」
        if (primaryHostOrCabinet.isNotEmpty() && slotNumberOnly.isNotEmpty()) {
            return "$primaryHostOrCabinet·$slotNumberOnly"
        }
        if (primaryHostOrCabinet.isNotEmpty()) {
            return primaryHostOrCabinet
        }
        if (slotPart.isNotEmpty()) {
            return slotPart
        }

        // 优先级 1B：分区 / 特殊功能区 / 货架 / 排 / 窗口
        for (m in ZONE_OR_SHELF_REGEX.findAll(cleaned)) {
            val prefix = m.groupValues[1].uppercase().let { tok ->
                if (tok.all { it in '0'..'9' }) tok.trimStart('0').ifEmpty { "0" } else tok
            }
            val unit = canonicalUnit(m.groupValues[3])
            val marker = m.groupValues[2].ifEmpty { if (prefix.all { it in '0'..'9' }) "号" else "" }
            val candidate = "$prefix$marker$unit"
            if (candidate.length <= 8 && !isDuplicateWithStationOrCode(candidate, code, stationDisplayName, stationKeywords)) {
                return candidate
            }
        }

        for (m in REVERSE_UNIT_REGEX.findAll(cleaned)) {
            val unit = canonicalUnit(m.groupValues[1])
            val token = m.groupValues[2].uppercase()
            val candidate = if (token.all { it in '0'..'9' }) {
                "${token.trimStart('0').ifEmpty { "0" }}号$unit"
            } else {
                "$token$unit"
            }
            if (candidate.length <= 8 && !isDuplicateWithStationOrCode(candidate, code, stationDisplayName, stationKeywords)) {
                return candidate
            }
        }

        for (m in SPECIAL_ZONE_REGEX.findAll(cleaned)) {
            val candidate = m.groupValues[1]
            if (candidate.length <= 8 && !isDuplicateWithStationOrCode(candidate, code, stationDisplayName, stationKeywords)) {
                return candidate
            }
        }

        return ""
    }

    private fun normalizeCabinetSuffix(raw: String): String {
        val norm = normalizeText(raw)
        val m = HOST_OR_CABINET_REGEX.matchEntire(norm)
        if (m != null) {
            val id = m.groupValues[1].uppercase().let { tok ->
                if (tok.all { it in '0'..'9' }) tok.trimStart('0').ifEmpty { "0" } else tok
            }
            val marker = m.groupValues[2].ifEmpty { if (id.all { it in '0'..'9' }) "号" else "" }
            val unit = when (m.groupValues[3]) {
                "主机", "副柜", "主柜", "生鲜柜", "冷链柜" -> m.groupValues[3]
                else -> canonicalUnit(m.groupValues[3])
            }
            return "$id$marker$unit"
        }
        return norm
    }

    /**
     * 提取单条取件记录的二级位置前缀（如 "2号柜" / "1号主机·13-02" / "13-02格口" / "A区"）：
     * - 强开关门禁：`enabled == false` 时直接返回 ""；
     * - 优先级：手动录入 `[SUB_LOC:...]` > 用户自定义二级位置规则 > 全量内置分层规则。
     */
    fun extract(
        item: PickupItemEntity,
        stationDisplayName: String,
        stationKeywords: List<String> = emptyList(),
        customRules: List<CustomSubLocationRule> = emptyList(),
        enabled: Boolean = true
    ): String {
        if (!enabled) return ""
        val manual = resolveManualSubLocation(item)
        if (manual.isNotEmpty()) return manual

        val rawNorm = normalizeText(stripManualSubLocationTag(item.rawMessage))
        val fromCustom = applyCustomRules(
            rawNorm = rawNorm,
            stationNumber = item.stationNumber,
            code = item.code,
            stationDisplayName = stationDisplayName,
            stationKeywords = stationKeywords,
            customRules = customRules
        )
        if (fromCustom.isNotEmpty()) return fromCustom

        val fromRaw = extractFromNormalizedText(rawNorm, item.code, stationDisplayName, stationKeywords)
        if (fromRaw.isNotEmpty()) return fromRaw

        val stationRawNorm = normalizeText(item.stationRawName)
        if (stationRawNorm.isNotEmpty() && stationRawNorm != PickupItemEntity.STATION_MANUAL_LOCK_TAG) {
            return extractFromNormalizedText(stationRawNorm, item.code, stationDisplayName, stationKeywords)
        }
        return ""
    }

    fun formatDisplayCode(subLocation: String, code: String): String {
        val cleanSub = subLocation.trim()
        return if (cleanSub.isEmpty()) code else "$cleanSub $code"
    }

    fun compareSubLocations(subA: String, subB: String): Int {
        val aEmpty = subA.isBlank()
        val bEmpty = subB.isBlank()
        if (aEmpty && bEmpty) return 0
        if (aEmpty) return 1
        if (bEmpty) return -1
        return PickupItemEntity.compareCodesNaturally(subA, subB)
    }

    fun sortItemsForDisplay(
        items: List<PickupItemEntity>,
        sortMode: PickupSortMode,
        showSubLocation: Boolean,
        stationDisplayName: String,
        stationKeywords: List<String> = emptyList(),
        customRules: List<CustomSubLocationRule> = emptyList(),
        prioritizeSubLocation: Boolean = showSubLocation
    ): List<PickupItemEntity> {
        if (items.size <= 1) return items
        if (!showSubLocation || !prioritizeSubLocation) {
            return PickupItemEntity.sortItems(items, sortMode)
        }
        val subLocMap = HashMap<Long, String>(items.size)
        val fallbackSubLocs = IdentityHashMapWrapper(items, stationDisplayName, stationKeywords, customRules, subLocMap)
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
        customRules: List<CustomSubLocationRule>,
        private val byId: HashMap<Long, String>
    ) {
        private val byIdentity = java.util.IdentityHashMap<PickupItemEntity, String>(items.size)

        init {
            for (item in items) {
                val sub = extract(item, stationDisplayName, stationKeywords, customRules, enabled = true)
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
