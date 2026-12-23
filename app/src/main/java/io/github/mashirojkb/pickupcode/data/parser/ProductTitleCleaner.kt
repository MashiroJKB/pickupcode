package io.github.mashirojkb.pickupcode.data.parser

/**
 * 纯本地商品标题归一与清洗器（参考开源电商标题归一思路，零联网）。
 *
 * 职责：
 * 1. 全角符号与空白归一（｜ -> |，【】 -> []）；
 * 2. 循环剥离 50+ 常见平台/频道/促销标签前缀与角标；
 * 3. 清除末尾省略号与单行截断导致的末尾重复残片（如「新养道零乳糖牛奶全脂型全脂」->「新养道零乳糖牛奶全脂型」）；
 * 4. 严格隔离物流状态行、操作按钮行及代收点/驿站门店名。
 */
object ProductTitleCleaner {

    /**
     * 内置纯本地促销 / 平台 / 频道噪点词表（按长度降序，避免短词截断长词）
     */
    private val PROMO_AND_PLATFORM_TAGS: List<String> = listOf(
        "官方旗舰店", "直播间专享", "顺丰冷链包邮", "官方立减", "品牌直营", "品牌自营",
        "官方补贴", "品牌直降", "限时秒杀", "限时直降", "跨店满减", "买一送一",
        "拍一发二", "第2件半价", "第二件半价", "假一赔十", "顺丰包邮", "正品保障",
        "官方正品", "直播专享", "天猫超市", "天猫国际", "京东自营", "京东超市",
        "京东秒杀", "多多买菜", "多多视频", "抖音商城", "抖音超值购", "抖音电商",
        "百亿补贴", "天天特卖", "苏宁易购", "官方旗舰", "旗舰店", "聚划算",
        "淘金币", "小红书", "唯品会", "拼多多", "88VIP", "小时达", "次日达",
        "当日达", "到手价", "超值购", "淘宝", "天猫", "京东", "抖音", "得物",
        "快手", "美团", "闲鱼", "苏宁", "考拉", "亚马逊", "1688", "微信",
        "PLUS", "自营", "包邮", "满减", "券后", "预售", "现货", "新品",
        "热销", "爆款", "秒杀", "立减", "严选", "精选", "特惠", "官方", "正品"
    ).sortedByDescending { it.length }

    private val PROMO_TAG_PATTERN: String = PROMO_AND_PLATFORM_TAGS.joinToString("|") { Regex.escape(it) }

    // 匹配句首「促销/平台标签 + 分隔符（| / - · : 空格）」
    private val LEADING_TAG_WITH_SEP_REGEX = Regex(
        """^(?:$PROMO_TAG_PATTERN)\s*(?:[|/\-—·•・:：]+|\s+)""",
        RegexOption.IGNORE_CASE
    )

    // 匹配句首方括号营销角标（如 [百亿补贴] [自营] [官方立减] 等，长度 1~12）
    private val LEADING_BRACKET_TAG_REGEX = Regex(
        """^\[([^\]]{1,12})\]\s*"""
    )

    // 匹配行首混入缩略图水印碎片 + 内联角标（如 "TWS 5 [自营]降噪无线蓝牙耳机" -> "降噪无线蓝牙耳机"）
    private val INLINE_PROMO_BRACKET_REGEX = Regex(
        """\[(?:$PROMO_TAG_PATTERN)\]""",
        RegexOption.IGNORE_CASE
    )

    // 匹配行尾粘连的价格、折叠箭头、按钮/盖章水印
    private val TRAILING_NOISE_REGEX = Regex(
        """(?:\s*(?:[\^∧∨v>›»]\s*)?[¥￥]\s*\d+(?:\.\d{1,2})?|\s+(?:超时享|保障中|管家|直播中|查看商品|查看订单|去取件|身份码取件|找人代取|确认已取).*|\s*[\^∧∨>›»]\s*)$"""
    )

    // 物流状态、运单、按钮与同城跑腿等严格排除行
    private val LOGISTICS_OR_ACTION_LINE_PATTERNS: List<Regex> = listOf(
        Regex("""^(?:可能是大重件|大重件|确认已取|找人代取|去取件|身份码取件|扫码取件|一键取件|打电话|联系驿站|实景找件|查看商品|查看订单|商品详情|待取件|已入站|今日入站|昨日入站|蜂鸟跑腿|美团跑腿|达达快送|顺丰同城|同城闪送|闪送)\s*[>›»]?$"""),
        Regex("""(?:顺丰速运|顺丰快递|中通快递|圆通速递|圆通快递|申通快递|韵达快递|极兔速递|极兔快递|京东快递|京东物流|菜鸟速递|中国邮政|邮政EMS|德邦快递|百世快递)\s*[|｜/·•・\s]+(?:今日入站|昨日入站|已入站|已到站|已签收|派送中|运输中|待取件)"""),
        Regex("""(?:包裹已经取走|包裹已取走|确认已取|找人代取|通知站长取件|扫码亮灯|亮灯取货)"""),
        Regex("""^(?:今日入站|昨日入站|已入站\d*天?|已到站\d*天?|待取件|派送中|运输中|待发货)\s*[·•・\d]*$""")
    )

    // 代收点 / 驿站 / 门店名强过滤尾缀（清洗前导标签和尾随箭头后匹配）
    private val STATION_POINT_SUFFIX_REGEX = Regex(
        """(?:菜鸟驿站|妈妈驿站|兔喜生活|兔喜快递超市|兔喜驿站|小兵驿站|熊猫快收|快宝驿站|邻里驿站|小蜜蜂驿站|拼多多服务站|拼多多驿站|多多代收点|快递超市|快递中心|快递服务站|快递服务点|快递房|快递柜|快递点|快递站|丰巢柜|丰巢|速递易|近邻宝|驿收发|自提柜|自提点|代收点|服务站|服务点|驿站|号房|号柜|蜂箱|云柜|蓝店|店)$"""
    )

    private val LEADING_STATION_LABEL_REGEX = Regex(
        """^(?:代收点|菜鸟驿站|驿站|快递柜|丰巢)\s+"""
    )

    private val PURE_PLATFORM_ONLY_REGEX = Regex(
        """^(?:$PROMO_TAG_PATTERN)$""",
        RegexOption.IGNORE_CASE
    )

    /**
     * 符号归一：全角竖线、方括号、全角空格及连续空白归一
     */
    fun normalize(raw: String): String {
        if (raw.isEmpty()) return ""
        val sb = StringBuilder(raw.length)
        var lastWasSpace = false
        for (ch in raw) {
            val mapped = when (ch) {
                '｜' -> '|'
                '【' -> '['
                '】' -> ']'
                '\u3000', '\u00A0', '\t' -> ' '
                else -> ch
            }
            if (mapped == ' ') {
                if (!lastWasSpace) {
                    sb.append(' ')
                    lastWasSpace = true
                }
            } else {
                sb.append(mapped)
                lastWasSpace = false
            }
        }
        return sb.toString().trim()
    }

    /**
     * 判断文本行是否为物流状态行或卡片操作按钮行（绝不作为商品备注）
     */
    fun isLogisticsOrActionNoiseLine(rawLine: String): Boolean {
        val normalized = normalize(rawLine)
        if (normalized.isEmpty()) return true
        if (PURE_PLATFORM_ONLY_REGEX.matches(normalized)) return true
        return LOGISTICS_OR_ACTION_LINE_PATTERNS.any { it.containsMatchIn(normalized) }
    }

    /**
     * 判断文本行是否为代收点 / 驿站 / 门店名（绝不作为商品备注）
     */
    fun isStationOrPickupPointName(rawLine: String): Boolean {
        val normalized = normalize(rawLine)
            .trimEnd('>', '›', '»', ' ', '.', '…')
            .trim()
        if (normalized.isEmpty()) return false
        val body = LEADING_STATION_LABEL_REGEX.replace(normalized, "").trim()
        if (body.isEmpty()) return true
        // 门店/驿站短行（<= 24 字）以典型站点/门店后缀结尾直接判定为站点名
        if (body.length <= 24 && STATION_POINT_SUFFIX_REGEX.containsMatchIn(body)) {
            return true
        }
        // 如「XX东门7号房菜鸟...」截断形式
        if (body.length <= 24 && (body.contains("菜鸟") || body.contains("驿站") || body.contains("代收点") || body.contains("号房") || body.contains("快递房") || body.contains("丰巢"))) {
            return true
        }
        return false
    }

    /**
     * 清洗并归一商品标题
     */
    fun clean(rawTitle: String, allowSingleCjkChar: Boolean = false): String {
        var working = normalize(rawTitle)
        if (working.isEmpty()) return ""
        if (isLogisticsOrActionNoiseLine(working)) return ""

        // 剥离行尾粘连价格/水印/操作按钮
        working = TRAILING_NOISE_REGEX.replace(working, "").trim()
        if (working.isEmpty()) return ""

        // 若句首混入商品缩略图水印短字 + [自营]/[百亿补贴] 等角标，直接从角标后开始截取
        val inlineMatch = INLINE_PROMO_BRACKET_REGEX.find(working)
        if (inlineMatch != null && inlineMatch.range.first in 1..12) {
            val afterBadge = working.substring(inlineMatch.range.last + 1).trim()
            if (afterBadge.length >= 2) {
                working = afterBadge
            }
        }

        // 循环剥离句首结构化平台/促销标签前缀与营销方括号角标
        var guard = 0
        while (guard++ < 6 && working.isNotEmpty()) {
            var changed = false

            val bracketMatch = LEADING_BRACKET_TAG_REGEX.find(working)
            if (bracketMatch != null) {
                val inside = bracketMatch.groupValues[1].trim()
                val rest = working.substring(bracketMatch.range.last + 1).trim()
                // 仅当方括号后仍有实质商品名时剥离句首角标（兼容 [百亿补贴] [自营] [买一送一] 等）
                if (rest.length >= 2 && (isPromoBracketContent(inside) || inside.length <= 8)) {
                    working = rest
                    changed = true
                }
            }

            val tagMatch = LEADING_TAG_WITH_SEP_REGEX.find(working)
            if (tagMatch != null) {
                val rest = working.substring(tagMatch.range.last + 1).trim()
                if (rest.length >= if (allowSingleCjkChar) 1 else 2) {
                    working = rest
                    changed = true
                }
            }

            if (!changed) break
        }

        // 清除前后残留分隔符与末尾省略号
        working = working
            .trim('·', '•', '・', '|', '/', '-', '—', ':', '：', '(', ')', '（', '）', '[', ']', '>', '›', '»')
            .trimEnd('.', '…', '。', ' ', '\t', ',', '，')
            .trim()

        if (working.isEmpty()) return ""
        if (PURE_PLATFORM_ONLY_REGEX.matches(working)) return ""

        // 截断尾部重复残片去噪（如「新养道零乳糖牛奶全脂型全脂」->「新养道零乳糖牛奶全脂型」）
        working = stripTruncatedDuplicateTail(working)

        if (working.length > 48) {
            working = working.take(48).trimEnd('.', '…', ' ', '，', ',')
        }
        return working
    }

    private fun isPromoBracketContent(content: String): Boolean {
        if (content.isEmpty()) return false
        return PROMO_AND_PLATFORM_TAGS.any { tag ->
            content.contains(tag, ignoreCase = true)
        }
    }

    /**
     * 列表单行截断导致末尾残留 2–4 字且该短语已在前文主干中非相邻出现时，剔除尾部残片。
     * 例：「新养道零乳糖牛奶全脂型全脂」-> 前文「新养道零乳糖牛奶全脂型」已含「全脂」（且后隔「型」），剔除末尾「全脂」。
     */
    internal fun stripTruncatedDuplicateTail(title: String): String {
        if (title.length < 6) return title
        for (tailLen in 4 downTo 2) {
            if (title.length - tailLen < 4) continue
            val tail = title.substring(title.length - tailLen)
            // 仅处理纯中文或字母构成的截断残片，避免误删带数字的规格（如 "500ml" / "2盒"）
            if (!tail.all { it in '\u4e00'..'\u9fff' || it in 'A'..'Z' || it in 'a'..'z' }) continue
            val prefix = title.substring(0, title.length - tailLen)
            val prevIdx = prefix.lastIndexOf(tail, ignoreCase = true)
            // 要求前文确有出现且并非紧挨着的重叠叠词（中间至少隔 1 个字符）
            if (prevIdx >= 0 && prevIdx + tailLen < prefix.length) {
                return prefix.trimEnd(' ', '-', '/', '·', '•')
            }
        }
        return title
    }
}
