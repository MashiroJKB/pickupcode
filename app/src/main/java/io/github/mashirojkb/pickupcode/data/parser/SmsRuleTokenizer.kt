package io.github.mashirojkb.pickupcode.data.parser

import io.github.mashirojkb.pickupcode.data.local.StationRule

/**
 * Phase 3.1：纯本地短信词块切分与规则合并工具
 * - 按中文标点、括号签名（【…】）、空白及地址/号房/驿站边界切分可点选词块；
 * - 自动过滤纯标点与单字虚词，保留关键驿站名、地址词、门牌/号段与候选取件码词块；
 * - 100% 离线纯函数，便于实时诊断预览与单元测试回归。
 */
object SmsRuleTokenizer {

    enum class TokenMark {
        NONE,
        STATION_KEYWORD,
        EXCLUDED_TOKEN
    }

    private val SIGNATURE_REGEX = Regex("""[【\[]([^】\]]{2,24})[】\]]""")
    private val PRIMARY_SPLIT_REGEX = Regex("""[\s,，。！？!?；;：:、（）()“”"'‘’<>《》「」『』|/\\]+""")

    // 在长句中按常见边界词（提示动词、驿站后缀、门牌/号房后缀、英文数字码）二次细切
    private val CLAUSE_DELIMITER_REGEX = Regex(
        """(?:请凭|凭取件码|凭取货码|凭提货码|取件码|取货码|提货码|提件码|领件码|开箱码|开柜码|自提码|身份码|包裹已到|快件已到|快递已到|已到达|已到站|已入站|已入库|已存放至|已放至|已存至|前往|到店|到|在|位于|地址|联系|客服|详询|电话|如有疑问|请及时|请尽快|取件|领取|自提|扫码|尾号|手机尾号)"""
    )

    private val SUB_ENTITY_REGEX = Regex(
        """[A-Za-z]?\d{1,4}-[A-Za-z0-9]{1,4}(?:-[A-Za-z0-9]{1,6}){0,2}|""" +
            """(?<![A-Za-z0-9])(?:[A-Za-z]{1,2}\d{3,8}|\d{1,3}[A-Za-z]{1,2}\d{2,6}|\d{4,12})(?![A-Za-z0-9])|""" +
            """(?:\d{1,3}|[一二三四五六七八九十]+)[号组]?(?:快递房|号房|驿站|快递柜|智能柜|自提柜|丰巢柜|主机|副柜|柜|号楼|栋|幢|单元|层|楼|室|号门面|号商铺|号铺|米)|""" +
            """[A-Za-z][区栋座楼排架]|""" +
            """[\u4e00-\u9fa5A-Za-z0-9]{2,14}(?:驿站|快递房|号房|快递服务点|快递服务中心|服务中心|快递超市|代收点|自提点|自提柜|快递柜|智能柜|丰巢|兔喜生活|兔喜|妈妈驿站|快宝驿站|近邻宝|速递易|递易智能|小兵驿站|熊猫快收|多多买菜|菜鸟|超市|门面|商铺|门店|花园|小区|宿舍|家属区|公寓|广场|大厦|园区)"""
    )

    private val SINGLE_STOP_CHARS = setOf(
        "的", "了", "已", "在", "请", "到", "您", "凭", "至", "于", "与", "和", "为",
        "有", "可", "及", "等", "或", "被", "将", "把", "由", "从", "去", "来", "取",
        "领", "件", "个", "条", "号", "区", "栋", "米", "点", "站", "房", "中", "内",
        "里", "上", "下", "前", "后", "左", "右", "这", "那", "其", "之", "也", "都",
        "就", "还", "并", "且", "但", "而", "若", "如", "按", "对", "向", "给", "用",
        "以", "使", "让", "很", "更", "最", "非", "不", "无", "未", "再", "又", "刚",
        "正", "询", "扫", "码", "时", "分", "秒", "天", "日", "月", "年", "元"
    )

    private val NOISE_TOKENS = setOf(
        "您的包裹", "您的快件", "您的快递", "快递包裹", "尽快领取", "及时取件",
        "取货二维码", "线上查询更方便", "扫码取件", "祝您生活愉快", "回T退订",
        "超时未取", "请及时领取", "免费保管", "感谢使用", "取件通知"
    )

    private val PURE_PUNCT_REGEX = Regex("""^[\p{P}\p{S}\s]+$""")

    /**
     * 将任意快递短信纯本地切分为适合用户点击标注的词块列表（按出现顺序去重）
     */
    fun tokenize(rawSms: String, maxTokens: Int = 48): List<String> {
        val text = rawSms.trim()
        if (text.isEmpty()) return emptyList()

        val result = ArrayList<String>()
        val seenLower = HashSet<String>()

        fun addToken(candidate: String) {
            if (result.size >= maxTokens) return
            val cleaned = candidate
                .trim()
                .trim('【', '】', '[', ']', '(', ')', '（', '）', '「', '」', '『', '』', '“', '”', '"', '\'', '：', ':', '，', ',', '。', '！', '!', '？', '?', '、', '；', ';')
            if (cleaned.isEmpty() || cleaned.length > 24) return
            if (PURE_PUNCT_REGEX.matches(cleaned)) return
            if (cleaned.length == 1 && cleaned in SINGLE_STOP_CHARS) return
            if (cleaned.length == 1 && !cleaned[0].isDigit() && !cleaned[0].isLetter()) return
            if (cleaned.length == 1) return
            if (cleaned in NOISE_TOKENS) return
            val key = cleaned.lowercase()
            if (seenLower.add(key)) {
                result.add(cleaned)
            }
        }

        // 1. 优先提取【…】签名词块
        for (match in SIGNATURE_REGEX.findAll(text)) {
            addToken(match.groupValues[1])
        }

        // 2. 按主标点与空白拆段，并对每段做细粒度实体/边界切分
        val coarseParts = PRIMARY_SPLIT_REGEX.split(text)
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        for (part in coarseParts) {
            if (result.size >= maxTokens) break
            // 先按常见提示短语切割成子短语
            val subClauses = CLAUSE_DELIMITER_REGEX.split(part)
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            for (clause in subClauses) {
                if (result.size >= maxTokens) break
                // 抽取子句中的关键实体/号段/门牌/驿站短语
                val entities = SUB_ENTITY_REGEX.findAll(clause).map { it.value.trim() }.toList()
                if (entities.isEmpty()) {
                    addToken(clause)
                } else {
                    // 若整句本身精炼（<= 10 字）且不同于唯一子实体，也可保留
                    if (clause.length in 2..10 && entities.size > 1) {
                        addToken(clause)
                    }
                    entities.forEach { entity ->
                        addToken(entity)
                        // 若实体同时包含前缀地点与末尾「X号房/X号柜/X栋」，拆分末尾短词便于精准建规则
                        val trailingNumUnit = Regex("""(\d{1,3}[号组]?(?:房|柜|楼|栋|驿站|主机))$""").find(entity)
                        if (trailingNumUnit != null && trailingNumUnit.value.length < entity.length) {
                            val prefix = entity.substring(0, trailingNumUnit.range.first).trim()
                            if (prefix.length >= 2) addToken(prefix)
                            addToken(trailingNumUnit.value)
                        }
                    }
                }
            }
        }

        return result
    }

    /**
     * 不区分大小写去重合并关键词或屏蔽词
     */
    fun mergeUniqueTokens(existing: List<String>, added: List<String>): List<String> {
        val merged = ArrayList<String>(existing.size + added.size)
        val seen = HashSet<String>()
        for (raw in existing + added) {
            val cleaned = raw.trim()
            if (cleaned.isEmpty()) continue
            if (seen.add(cleaned.lowercase())) {
                merged.add(cleaned)
            }
        }
        return merged
    }

    /**
     * 构造用于实时 diagnose 预览的临时规则快照（不落盘）
     */
    fun buildPreviewRulesAndExclusions(
        baseRules: List<StationRule>,
        baseExcludedTokens: List<String>,
        targetStationNumber: Int?,
        newStationName: String,
        markedStationKeywords: List<String>,
        markedExcludedTokens: List<String>
    ): Pair<List<StationRule>, List<String>> {
        val mergedExcluded = mergeUniqueTokens(baseExcludedTokens, markedExcludedTokens)
        if (markedStationKeywords.isEmpty()) {
            return baseRules to mergedExcluded
        }
        val updatedRules = if (targetStationNumber != null && baseRules.any { it.stationNumber == targetStationNumber }) {
            baseRules.map { rule ->
                if (rule.stationNumber == targetStationNumber) {
                    rule.copy(keywords = mergeUniqueTokens(rule.keywords, markedStationKeywords))
                } else {
                    rule
                }
            }
        } else {
            val nextNum = (baseRules.maxOfOrNull { it.stationNumber } ?: 0) + 1
            val previewName = newStationName.trim().ifEmpty {
                markedStationKeywords.firstOrNull()?.take(12) ?: "${nextNum}号快递房"
            }
            baseRules + StationRule(
                stationNumber = nextNum,
                displayName = previewName,
                keywords = mergeUniqueTokens(emptyList(), markedStationKeywords)
            )
        }
        return updatedRules to mergedExcluded
    }
}
