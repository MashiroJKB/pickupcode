package io.github.mashirojkb.pickupcode.data.parser

import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.util.OcrRecognizedLine

/**
 * 单条解析出的取件记录结果
 */
data class ParsedPickupResult(
    val code: String,
    val stationNumber: Int,
    val stationRawName: String,
    val productName: String,
    val rawMessage: String,
    val isOverdueReminder: Boolean = false,
    val courierName: String = "",
    val segmentText: String = "",
    val segmentDiscriminator: String = ""
)

/**
 * 自动建站候选驿站信息
 */
data class NewStationCandidate(
    val displayName: String,
    val keywords: List<String>
)

enum class ParseDiagnoseStatus {
    EMPTY_INPUT,
    TOO_SHORT,
    FILTERED_VERIFICATION,
    FILTERED_IN_TRANSIT,
    FILTERED_MARKETING_OR_DONE,
    MISSING_PICKUP_KEYWORD,
    NO_CODE_FOUND,
    MATCHED
}

/**
 * 识别规则模拟测试的只读诊断结果（支持三段流水线可解释追溯）
 */
data class RuleTestDiagnostic(
    val status: ParseDiagnoseStatus,
    val codes: List<String> = emptyList(),
    val stationNumber: Int = 0,
    val stationDisplayName: String = "待分类快递房",
    val matchedKeyword: String = "",
    val matchedByBuiltinRegex: Boolean = false,
    val productName: String = "",
    val suggestedKeywords: List<String> = emptyList(),
    val reasonText: String = "",
    val pipelineStage: String = "",
    val matchedPositiveRule: String = "",
    val blockedNegativeRule: String = "",
    val contextScore: Int = 0,
    val detectedNewStationName: String = ""
)

/**
 * 智能取件码解析引擎（三级流水线：负向硬拦截层 -> 显式标签层 -> 弱语境形态层）
 */
object PickupMessageParser {

    // ===== Stage 1：负向硬拦截层词典 =====

    private val EXCLUDE_VERIFICATION_STRICT_KEYWORDS = PickupRulesRegistry.VERIFICATION_STRICT_KEYWORDS
    private val EXCLUDE_VERIFICATION_SOFT_KEYWORDS = PickupRulesRegistry.VERIFICATION_SOFT_KEYWORDS
    private val LOCKER_OPEN_VERIFY_CONTEXT_KEYWORDS = PickupRulesRegistry.LOCKER_VERIFY_CONTEXT_KEYWORDS
    private val LOCKER_OPEN_VERIFY_EXPLICIT_PHRASES = PickupRulesRegistry.LOCKER_VERIFY_EXPLICIT_PHRASES

    // 已完成 / 营销干扰词（注：滞留/超时提醒不再一刀切拦截，而是带标记进入二次去重）
    private val EXCLUDE_DONE_KEYWORDS = listOf(
        "已签收", "已出库", "已代收完成", "已取件", "已被取走", "已取走", "已取出", "取件成功", "已完成取件"
    )
    private val EXCLUDE_MARKETING_KEYWORDS = listOf(
        "退换货", "优惠券", "直播间", "直播中", "满减活动", "大促", "领券"
    )

    // 纯在途 / 派件状态词（无显式取件标签时拦截）
    private val IN_TRANSIT_KEYWORDS = listOf(
        "正在派件", "即将送达", "派送中", "已发货", "已揽收", "已发出", "预计今日送达", "正在为您派送", "已由快递员揽收"
    )

    // 滞留 / 超时提醒特征词（命中时标为 isOverdueReminder = true，由仓库二次去重合并）
    private val OVERDUE_REMINDER_KEYWORDS = listOf(
        "超时收费", "即将超时", "已超时", "滞留", "逾期未取", "保管期满", "免费保管即将到期", "尽快取走以免收费"
    )

    // ===== Stage 2 / Stage 3：正向标签与主流驿站/高校预设词典 =====

    private val EXPLICIT_CODE_LABEL_KEYWORDS = PickupRulesRegistry.EXPLICIT_CODE_LABEL_KEYWORDS
    private val KNOWN_STATION_BRAND_KEYWORDS = PickupRulesRegistry.KNOWN_STATION_BRAND_KEYWORDS
    private val ARRIVAL_ACTION_KEYWORDS = PickupRulesRegistry.ARRIVAL_ACTION_KEYWORDS
    private val LOCATION_UNIT_KEYWORDS = PickupRulesRegistry.LOCATION_UNIT_KEYWORDS
    private val STRONG_PICKUP_KEYWORDS = PickupRulesRegistry.STRONG_PICKUP_KEYWORDS

    private const val WEAK_CONTEXT_SCORE_THRESHOLD = 45

    // ===== 干扰数字掩码正则（6 类负向数字拦截） =====

    // 完整日期+时间（优先于 TIME_RANGE_REGEX / DATE_REGEX 执行，覆盖带秒与 OCR 丢空格黏连如 2026-11-0711:24:52 / 11-0711:24）
    private val DATE_TIME_REGEX = Regex(
        """(?<![A-Za-z0-9-])(?:(?:20\d{2}[-/.年](?:0?[1-9]|1[0-2])[-/.月](?:0?[1-9]|[12]\d|3[01])日?|(?:0?[1-9]|1[0-2])[-/.月](?:0?[1-9]|[12]\d|3[01])日?)\s*(?:[01]?\d|2[0-3]):[0-5]\d(?::[0-5]\d)?)(?!\d)"""
    )
    private val TIME_RANGE_REGEX = Regex("""(?<![A-Za-z0-9-])\d{1,2}:\d{2}(?::\d{2})?(?:\s*[-~至到]\s*\d{1,2}:\d{2}(?::\d{2})?)?(?!\d)""")
    private val DATE_REGEX = Regex("""(?<![A-Za-z0-9-])(?:20\d{2}[-/.年](?:0?[1-9]|1[0-2])[-/.月](?:0?[1-9]|[12]\d|3[01])日?|\d{1,2}月\d{1,2}日|(?:0?[1-9]|1[0-2])/(?:0?[1-9]|[12]\d|3[01]))(?!\d)""")
    private val PRIVACY_EXT_PHONE_REGEX = Regex("""(?<![A-Za-z0-9-])(?:\+?86[-\s]?)?1[3-9]\d{9}[-转#]\d{2,6}(?![A-Za-z0-9-])""")
    private val PRIVACY_SHORT_EXT_REGEX = Regex("""(?:分机号?|分机|转接|转|#)\s*[:：]?\s*\d{3,6}(?![A-Za-z0-9-])""")
    private val MASKED_PHONE_REGEX = Regex("""(?<![A-Za-z0-9-])(?:\+?86[-\s]?)?1[3-9]\d[\*＊]{2,6}\d{2,4}(?![A-Za-z0-9-])""")
    private val PHONE_REGEX = Regex("""(?<![A-Za-z0-9-])(?:(?:\+?86[-\s]?)?1[3-9]\d{9}|0\d{2,3}-?\d{7,8}|(?:400|800)-?\d{3}-?\d{4}|100\d{2})(?![A-Za-z0-9-])""")
    // 95xxx 客服热线需带电话/客服/致电等前缀，避免误杀 95 开头的 5 位取件尾号（如 95012）
    private val SERVICE_HOTLINE_95_REGEX = Regex(
        """(?:客服(?:电话|热线)?|热线|电话|致电|拨打|咨询|详询|投诉|联系|服务电话|官方电话)\s*[:：]?\s*95\d{3,5}(?![A-Za-z0-9-])"""
    )
    private val TAIL_NUMBER_REGEX = Regex(
        """(?:(?:快递|运)?单号(?:的)?(?:后[四五六456]位|尾号)|手机尾号|尾号|后[四五六456]位)\s*[:：为是]?\s*[A-Za-z0-9]{4,6}(?![A-Za-z0-9])"""
    )
    // 凭快递单号/运单号/单号后4/5/6位查询取件信息（仅当短信无常规取件码时兜底，带「单号后X位」前缀展示）
    private val WAYBILL_TAIL_QUERY_REGEX = Regex(
        """(?:凭|请凭|持|出示|报|按|用)?\s*(?:快递单号|运单号|快递号|单号)(?:的)?(?:后|末尾|尾号)\s*([四五六456])?\s*位?\s*[:：为是]?\s*([A-Za-z0-9]{4,6})(?![A-Za-z0-9])"""
    )
    private val WAYBILL_TAIL_QUERY_CONTEXT_REGEX = Regex(
        """(?:查询取件信息|查询取件|查取件|查件|取件信息|取件|取货|自提|包裹|快件|快递|驿站|代收点|服务点|服务站|已到达|已到站|已入库|待取)"""
    )
    private val DURATION_DAYS_REGEX = Regex("""(?:已入站|已到站|已存放|入库|滞留|保管)\s*\d{1,3}\s*(?:天|小时)|(?<![A-Za-z0-9-])\d{1,3}\s*(?:天前|小时前|分钟前)""")
    private val QUANTITY_REGEX = Regex(
        """(?<![A-Za-z0-9-])\d+(?:\.\d+)?\s*(?:元|kg(?![A-Za-z])|克|件|个|袋|箱|小时|天|折|号快递房|号快递点|号快递站|号快递超市|号快递中心|号菜鸟驿站|号菜鸟|号代收点|号服务点|号服务站|号站点|号房|号驿站|号站|号柜|号格|号机|号货架|号窗口|号门|号店|号库|号楼|栋|层|室|单元)"""
    )
    private val ADDRESS_HYPHEN_SUFFIX_REGEX = Regex(
        """(?<![A-Za-z0-9-])[A-Za-z]?\d{1,4}(?:-\d{1,4}){1,2}\s*(?:号铺|号店|号楼|号房|号院|号门|号网点|号驿站|号|室|铺|商铺|门面|门市|底商|单元|栋|幢|座|层|楼|巷|弄|路|驿站|快递|网点)"""
    )
    private val ADDRESS_HYPHEN_PREFIX_REGEX = Regex(
        """(?:地址\s*[:：]?\s*[\u4e00-\u9fa5]{0,12}|(?:路|街|巷|弄|道|小区|花园|家园|公寓|大厦|广场|商城|市场|商业街|步行街|苑|园|村|期|栋|幢|座|号楼|单元|门面|底商|商铺|铺面|南门|北门|东门|西门|门口|旁边|对面|楼下|院内)[\u4e00-\u9fa5]{0,4})\s*([A-Za-z]?\d{1,4}(?:-\d{1,4}){1,2})(?![A-Za-z0-9-])"""
    )
    // 拦截标准 ISO 日期（2026-11-07）及 OCR 丢空格导致日期与小时/时分黏连的伪三段码（2026-11-0711 / 2026-11-071124）
    private val ISO_DATE_TOKEN_REGEX = Regex(
        """^20[2-3]\d-(?:0?[1-9]|1[0-2])-(?:0?[1-9]|[12]\d|3[01])(?:(?:[01]\d|2[0-3])(?:[0-5]\d)?)?$"""
    )

    // 中文数字柜号/货架号归一（一~二十 + 号柜/格/机/货架/房/驿站）
    private val CHINESE_CABINET_NUM_REGEX = Regex(
        """(?<![一二三四五六七八九十])(二十|十[一二三四五六七八九]|[一二三四五六七八九十])\s*(号(?:快递房|快递站|快递点|快递超市|快递中心|菜鸟驿站|驿站|快递柜|丰巢柜|服务站|货架|柜|格|机|箱|房|站))"""
    )

    // 标签后紧邻连字符规范化（修复「【取件码-15-5-6002】」「取件码-B9-8205」漏抓）
    private val LABEL_HYPHEN_SEPARATOR_REGEX = Regex(
        """(取件码|提货码|取货码|提件码|领件码|领取码|自提码|提取码|核销码|凭证码|身份码|开柜码|开箱码|开门码|货架码|货架号|货位号|取件编号|取件号|包裹码|取件密码|取货密码|开箱密码|开柜密码|提货密码|自提密码|凭密码|凭码|编号)\s*(?:为|是)?\s*[-—–]+"""
    )

    // 大字号 OCR 右扩首字黏连清洗（如「取件码3 347-3-1315」->「取件码 347-3-1315」、「取件码B B9-8205」->「取件码 B9-8205」）
    private val OCR_ADHESION_AFTER_LABEL_REGEX = Regex(
        """(取件码|提货码|取货码|自提码|货架码|货架号|开柜码)\s*([A-Za-z0-9])\s+(\2[A-Za-z0-9]{0,4}-[A-Za-z0-9\-]{2,14})"""
    )
    private val OCR_ADHESION_STANDALONE_REGEX = Regex(
        """(?<![A-Za-z0-9-])([A-Za-z0-9])\s+(\1[A-Za-z0-9]{0,4}-\d{1,4}(?:-\d{1,6})?)(?![A-Za-z0-9-])"""
    )

    // 复合中文区域码（大件区-12、冷链-05、生鲜B08、灯条A-15、货架3层2排）
    private val COMPOSITE_AREA_CODE_REGEX = Regex(
        """(?:大件区|特大件|超大件|大件|重件区|冷链区|冷链|生鲜区|生鲜|冷冻区|冷冻|冷藏区|冷藏|灯条区|灯条|地堆区|地堆|异形区|异形件)(?:[-—–\s]?[A-Za-z]{0,2}-?\d{1,5}[A-Za-z]?)|货架\d{1,3}层\d{1,3}排|货架[A-Za-z]-?\d{1,5}"""
    )

    // 货架-层-号 横杠格式取件码（共享自 PickupRulesRegistry：覆盖四段式/三段含中间字母/二段式）
    private val HYPHENATED_CODE_REGEX = PickupRulesRegistry.HYPHENATED_CODE_REGEX

    // 紧跟在取件码/开箱密码关键词后的单码或多码片段（兼容冒号、连字符、各类括号/引号『』【】「」“”‘’[]()、空格及「N号柜」前置定位）
    private val CONTEXTUAL_BLOCK_REGEX = Regex(
        """(?:激活)?(?:取件码|提货码|取货码|提件码|领件码|领取码|自提码|提取码|核销码|凭证码|身份码|取件编号|取件号|货架码|货架号|货位号|包裹码|开箱码|开柜码|开门码|取件密码|取货密码|开箱密码|开柜密码|提货密码|自提密码|开柜验证码|开箱验证码|取件验证码|验证码取件|凭密码|密码|凭码|编号|凭)\s*(?:为|是)?\s*[:：\-—–\s『』「」【】\[\]()（）"“”'‘’]*?(?:\d{1,2}\s*号(?:柜|格|机|箱|货架)\s*[:：\-—–\s]*)?([A-Za-z0-9\-、,，;；/或及和与【】「」『』"“”'‘’（）()\[\] \t]{3,96})(?=[^A-Za-z0-9\-]|$)"""
    )

    // 拆分多码连接符与成对括号/引号分隔符
    private val MULTI_CODE_SPLIT_REGEX = Regex("""(?:\s*[、,，;；/【】「」『』"“”'‘’（）()\[\]]\s*|\s+(?:或|及|和|与)\s+|\s+)""")

    // 单个候选取件码合法性校验（共享自 PickupRulesRegistry：四段/三段含中间字母/二段/连写不拆断/4~8位纯数字）
    private val SINGLE_CODE_TOKEN_REGEX = PickupRulesRegistry.SINGLE_CODE_TOKEN_REGEX

    // 拼多多驿站 / 智能灯条服务站：非传统货架码的「到店输入 / 亮灯取货」数字码提取
    private val SMART_LIGHT_INPUT_CODE_REGEX = Regex(
        """(?:到店输入|输入尾号|凭尾号|输入取货号|输入取件号|输入)\s*[:：]?\s*([A-Za-z0-9]{4,8})(?=\s*(?:或|/|扫码|亮灯|取货|取件|自提|领取|即可|，|,|。|$))"""
    )
    private val SMART_LIGHT_STATION_CONTEXT_REGEX = Regex(
        """(?:亮灯取货|亮灯取件|扫码亮灯|拼多多服务站|拼多多驿站|多多代收点|多多买菜)"""
    )
    private val SMART_LIGHT_TAIL_CODE_REGEX = Regex(
        """尾号\s*[:：为是]?\s*(\d{4,6})\s*(?:的)?(?:包裹|快件|快递)"""
    )

    // 内置快递房号兜底正则（支持 1~20 及中文数字一~二十）
    private val STATION_NUMBER_TOKEN = """(?:(?<!\d)(?:20|1\d|[1-9])(?!\d)|(?<![一二三四五六七八九十])(?:二十|十[一二三四五六七八九]|[一二三四五六七八九十]))"""
    private val BUILTIN_STATION_REGEX_LIST = listOf(
        Regex("""($STATION_NUMBER_TOKEN)\s*(?:号|#)\s*(?:快递房|快递站|快递点|快递超市|快递中心|菜鸟驿站|妈妈驿站|兔喜驿站|兔喜超市|兔喜生活|拼多多服务站|拼多多驿站|驿站|快递柜|丰巢柜|丰巢|近邻宝|熊猫快收|速递易|代收点|服务点|服务站|站点|菜鸟|兔喜|窗口|库房|超市|房|站|柜|点|门|店|库)"""),
        Regex("""(?:快递房|快递站|快递点|快递超市|快递中心|菜鸟驿站|妈妈驿站|驿站|快递柜|货架房|服务站)\s*#?($STATION_NUMBER_TOKEN)\s*号?""")
    )

    // 商品名称提取正则
    private val PRODUCT_NAME_PATTERNS = listOf(
        Regex("""(?:您购买的|购买的|选购的|订单商品)\s*[【「"“（(]([^】」"”）)\n]{2,36})[】」"”）)]"""),
        Regex("""(?:商品名称|商品名|物品名称)\s*[:：]\s*([^\n，,。；;【】]{2,30})""")
    )

    // 驿站位置关键词提取正则（用于推荐关键词、自动建新驿站、手动规则拆分）
    private val SUGGEST_LOCATION_REGEX = Regex(
        """(?:已到达|已到|已放至|已存放至|已存放|存放于|暂存至|送至|地址\s*[:：]?|请到|请至|到|至|在)\s*([\u4e00-\u9fa5A-Za-z0-9#\-]{2,18}?(?:快递房|快递站|快递点|快递超市|快递中心|菜鸟驿站|妈妈驿站|兔喜驿站|兔喜超市|兔喜生活|拼多多服务站|拼多多驿站|小兵驿站|熊猫快收|快宝驿站|邻里驿站|小蜜蜂驿站|递易校园|校园菜鸟|驿站|快递柜|丰巢柜|丰巢|近邻宝|速递易|驿收发|代收点|服务点|服务站|自提点|自提柜|站点|号房|号柜|蜂箱|云柜|蓝店|超市))"""
    )
    private val SUGGEST_BRACKET_SIGNATURE_REGEX = Regex("""【([^】\n]{2,16})】""")
    private val SUGGEST_GENERIC_STOPWORDS = setOf(
        "取件码", "提货码", "取货码", "自提码", "快递", "包裹", "驿站", "快递柜", "快递房",
        "快递点", "快递站", "代收点", "服务点", "服务站", "通知", "提醒", "温馨提示", "物流通知", "短信提醒",
        "订单物流", "物流提醒", "快递通知"
    )
    // 不可单独作为自动建新驿站名称的泛化词（必须带地点/编号等具体限定才自动建站）
    private val AUTO_STATION_GENERIC_ONLY = setOf(
        "菜鸟驿站", "菜鸟", "丰巢", "丰巢快递柜", "快递柜", "快递驿站", "驿站", "代收点", "服务站", "服务点",
        "兔喜生活", "兔喜", "妈妈驿站", "近邻宝", "速递易", "中邮速递易", "熊猫快收", "快宝驿站",
        "小兵驿站", "邻里驿站", "驿收发", "蓝店", "多多代收点", "多多买菜", "拼多多驿站", "拼多多服务站",
        "顺丰速运", "中通快递", "圆通速递", "申通快递", "韵达快递", "极兔速递", "京东快递", "中国邮政", "淘宝", "拼多多", "抖音"
    )
    private val AUTO_STATION_VALID_SUFFIX_REGEX = Regex(
        """(?:快递房|快递站|快递点|快递超市|快递中心|菜鸟驿站|妈妈驿站|兔喜驿站|兔喜生活|拼多多服务站|拼多多驿站|小兵驿站|熊猫快收|快宝驿站|邻里驿站|小蜜蜂驿站|驿站|快递柜|丰巢柜|丰巢|近邻宝|速递易|代收点|服务点|服务站|自提点|自提柜|号房|号柜|蜂箱|云柜|店)$"""
    )

    // ===== App 物流截图专用正则 =====

    private val WAYBILL_NUMBER_REGEX = PickupRulesRegistry.WAYBILL_NUMBER_REGEX

    private val SCREENSHOT_HISTORY_DIVIDER_REGEX = Regex(
        """(?:近[一二三四五六七两\d]+(?:周|天|个月)|近期|历史|全部)\s*(?:已取出|已取件|已取|已签收|已完成)|^(?:已取出快递|已取件记录|历史包裹|历史取件|已签收包裹|已完成订单)$|^(?:运输中|派送中|待发货)\s*[·•・:：]\s*\d+$"""
    )

    private val SCREENSHOT_PACKAGE_CARD_END_REGEX = Regex(
        """^(?:身份码取件|去取件|扫码取件|找人代取|确认已取|通知站长取件|联系驿站|一键取件|×?\s*包裹已经取走\??|代收点(?:\s+代收点)?\s*[>›»]?)$"""
    )

    private val SCREENSHOT_CARD_HEADER_REGEX = Regex(
        """^(?:代收点|菜鸟驿站|丰巢|兔喜生活|妈妈驿站)\s+.*(?:[>›»]|店|驿站|号房|快递房|代收点|服务站)$"""
    )

    private val SCREENSHOT_PLATFORM_ONLY_REGEX = Regex(
        """^(?:拼多多|淘宝|天猫|京东|抖音|抖音电商|唯品会|闲鱼|小红书|得物|苏宁|苏宁易购|快手|美团|考拉|亚马逊|1688|微信|聚划算|百亿补贴|天猫超市)$""",
        RegexOption.IGNORE_CASE
    )
    private val SCREENSHOT_PLATFORM_PREFIX_REGEX = Regex(
        """^(?:聚划算|百亿补贴|天猫超市|拼多多|淘宝|天猫|京东|抖音|抖音电商|唯品会|闲鱼|小红书|得物|苏宁|苏宁易购|快手|美团)\s*[|｜/·•・:\s]+"""
    )

    private val SCREENSHOT_SINGLE_CHAR_UI_STOPWORDS = setOf(
        '收', '寄', '取', '件', '查', '全', '去', '看', '点', '号', '房', '站', '码',
        '新', '旧', '热', '多', '少', '无', '有', '是', '否', '开', '关', '在', '到',
        '已', '未', '待', '中', '共', '第', '个', '条', '元', '天', '我', '你', '他',
        '的', '了', '和', '或', '与', '及', '请', '可', '按', '扫', '发', '店'
    )

    private val SCREENSHOT_CODE_LABEL_ONLY_REGEX = Regex(
        """^(?:取件码|提货码|取货码|领取码|自提码|提取码|取件编号|开箱密码|开柜码|取件密码|提货密码|货架码|货架号)\s*[:：]?$"""
    )

    private val SCREENSHOT_STATUS_BAR_REGEX = Regex(
        """^(?:\d{1,2}:\d{2}(?::\d{2})?|\d+(?:\.\d+)?\s*[KMGT]?B/s|[45]G|VPN|HD|Wi-?Fi|\d{1,3}%?|[•·….\-_/\s]+)$""",
        RegexOption.IGNORE_CASE
    )

    private val SCREENSHOT_WEAK_CONTEXT_KEYWORDS = PickupRulesRegistry.WEAK_PARCEL_CONTEXT_KEYWORDS

    // 局部裁切截图独立成行的 2–4 段货架取件码（含中间字母异形码如 1023-a-66 与 OCR 空格断横线）
    private val SCREENSHOT_STANDALONE_TRIPLE_CODE_REGEX = Regex(
        """^(?:[A-Za-z]?\d{1,3}-[A-Za-z0-9]{1,3}-\d{1,3}-\d{1,6}|[A-Za-z0-9]{1,5}-[A-Za-z0-9]{1,4}-[A-Za-z0-9]{1,6})$"""
    )
    private val SCREENSHOT_STANDALONE_DUAL_CODE_REGEX = Regex(
        """^(?:[A-Za-z]?\d{1,4}-[A-Za-z0-9]{2,6}|[A-Za-z]-\d{3,6})$"""
    )
    private val SCREENSHOT_SPACED_TRIPLE_CODE_REGEX = Regex(
        """^([A-Za-z]?\d{1,3})\s+(\d{1,3})\s+(\d{2,6})$"""
    )
    private val SCREENSHOT_ANONYMOUS_TAIL_PARCEL_REGEX = Regex(
        """(?:手机尾号|尾号|后四位)\s*[:：为是]?\s*\d{4,6}\s*(?:的)?(?:包裹|快件|快递)"""
    )
    private val SCREENSHOT_COURIER_BRAND_NAMES = PickupRulesRegistry.COURIER_BRAND_NAMES

    private val SCREENSHOT_NON_PRODUCT_KEYWORDS = listOf(
        "取快递", "投诉反馈", "未展示", "添加快递", "支持退换货", "退换货", "导航", "电话",
        "全选", "找人代取", "确认已取", "包裹已经取走", "通知站长", "身份码", "个人中心", "我的快递", "待取快递", "待取包裹",
        "个快递待取", "件待取", "手机尾号", "尾号", "的快递", "已到站", "已入库", "今日入站", "昨日入站", "已入站", "已放至", "已存放",
        "已到达", "营业时间", "扫码取件", "身份码取件", "去取件", "一键取件", "一键核销", "查看物流",
        "物流详情", "复制单号", "复制取件码", "联系驿站", "联系快递", "联系客服", "打电话",
        "到站包裹", "查包裹", "寄退包裹", "包裹管理", "去寄件", "叫闪送", "扫一扫", "取包裹", "寄包裹",
        "蜂鸟跑腿", "美团跑腿", "达达快送", "顺丰同城",
        "裹酱", "笔笔返", "同城闪送", "可能是大重件", "大重件", "待发货", "菜鸟速递", "当前在代收点", "收货地址",
        "快递柜", "代收点", "服务点", "服务站", "亮灯取货", "亮灯取件", "扫码亮灯", "到店输入", "驿站", "号房", "快递房", "菜鸟裹裹", "菜鸟APP",
        "多多买菜", "极兔速递", "极兔快递", "中通快递", "圆通速递", "圆通快递", "申通快递",
        "韵达快递", "顺丰速运", "顺丰快递", "京东快递", "京东物流", "中国邮政", "邮政EMS",
        "德邦快递", "百世快递", "兔喜生活", "兔喜快递", "丰巢", "近邻宝", "妈妈驿站",
        "熊猫快收", "速递易", "取件码", "提货码", "取货码", "自提码", "运单号", "快递单号",
        "单号", "请凭", "请及时", "温馨提示", "查看更多", "点击查看", "已取出", "已签收",
        "已出库", "已取件", "派送中", "运输中", "揽收", "签收", "核销", "预计", "免费保管",
        "超时", "滞留", "代收", "自提", "货架", "实付款", "合计", "下单时间", "付款时间",
        "准时送达", "按预计时间", "如有疑问", "物流电话", "号码保护", "虚拟号码", "隐私号", "隐私小号", "取件出示虚拟号",
        "无理由退货", "无理由退换", "退货包运费", "退货宝", "极速退款", "运费险", "假一赔", "先用后付",
        "坏果包赔", "晚发赔", "晚必赔", "晚到必赔", "破损包退", "价保", "您的快件", "您的包裹", "联系快递员", "去评价",
        "再来一单", "申请售后", "确认收货", "延长收货", "我要催单", "催促配送", "加入购物车", "猜你喜欢",
        "为你推荐", "看了又看", "更多推荐", "热销推荐", "精选推荐", "相关推荐",
        "还剩", "自动确认", "小时自动", "仓库已发货", "卖家已发货", "承诺", "今天送达", "明日送达",
        "好评率", "小时退款", "实付价", "价格明细", "商品总价", "平台优惠", "红包已抵", "优惠解析",
        "订单信息", "订单保障", "交易快照", "旧物回收", "旧衣回收", "超时享", "服务已结束", "保障中", "实景找件",
        "畅通", "周一至周日", "查看商品", "查看订单", "商品详情", "续费", "直播中", "送至", "送货至", "地图", "展开地图",
        "联系物流客服", "包裹内商品", "已放入代收点", "你可能还喜欢", "你可能还会喜欢", "管家", "去回收", "待领取"
    )

    private val SCREENSHOT_INLINE_BADGE_REGEX = Regex(
        """【(?:自营|包邮|百亿补贴|官方|正品|旗舰|京东自营|天猫超市|小时达|次日达|新品|热销|爆款|秒杀|品牌|严选|精选|特惠|聚划算)】"""
    )

    private val SCREENSHOT_PRODUCT_SECTION_ANCHORS = PickupRulesRegistry.SCREENSHOT_PRODUCT_SECTION_ANCHORS
    private val SCREENSHOT_MAP_DETAIL_INDICATOR_REGEX = Regex("""(?:展开地图|联系物流客服|已放入代收点)""")
    private val SCREENSHOT_VIEW_PRODUCT_ANCHOR_REGEX = Regex("""(?:查看商品|查看订单|商品详情)""")
    private val SCREENSHOT_CAINIAO_DETAIL_INDICATOR_REGEX = Regex("""(?:查看商品|当前在代收点|实景找件|旧物回收)""")
    private val SCREENSHOT_CALL_PHONE_ANCHOR_REGEX = Regex("""(?:打电话|联系驿站)""")
    private val SCREENSHOT_STORE_HEADER_REGEX = Regex(
        """^[\u4e00-\u9fa5A-Za-z0-9·()（）\s]{2,26}(?:自营店|旗舰店|专卖店|专营店|官方店|官方旗舰|专柜店|折扣店|生活馆|优选店|小店|商行|百货|旗舰|超市)(?:\s+直播中)?\s*[>›»]?$"""
    )
    private val SCREENSHOT_QUANTITY_MARKER_REGEX = Regex(
        """(?:(?<![A-Za-z0-9])[x×X]\s*[1-9]\d{0,2}\b|共\s*[1-9]\d{0,2}\s*件|数量\s*[:：]?\s*[1-9]\d{0,2})"""
    )
    private val SCREENSHOT_SERVICE_TAG_REGEX = Regex(
        """(?:7天无理由|七天无理由|无理由退换?货?|退货包运费|退货宝|极速退款|运费险|假一赔[四十]|坏果包赔|先用后付|破损包退|15天价保)"""
    )
    private val SCREENSHOT_PRICE_MARKER_REGEX = Regex("""[¥￥]\s*\d+(?:\.\d{1,2})?""")
    private val SCREENSHOT_RECOMMENDATION_DIVIDER_REGEX = PickupRulesRegistry.SCREENSHOT_RECOMMENDATION_DIVIDER_REGEX
    private val SCREENSHOT_RECIPIENT_MASKED_PHONE_REGEX = Regex(
        """(?:(?:\+?86[-\s]?)?1[3-9]\d[\*＊]{2,6}\d{2,4}|(?:\+?86[-\s]?)?1[3-9]\d{9}[-转#]\d{2,6}|\d{3}[\*＊]{3,6}\d{2,4}|号码保护|虚拟号码|隐私号|隐私小号|取件出示虚拟号)"""
    )
    private val SCREENSHOT_ADDRESS_LINE_REGEX = Regex(
        """^(?:(?:收|送至)\s+)?[\u4e00-\u9fa5A-Za-z0-9#\-（）()\s]{4,44}(?:省|市|区|县|镇|街道|大道|路|巷|弄|小区|花园|家园|公寓|大厦|广场|校区|大学|学院|宿舍|寝室|教学楼|实验楼|家属院|园区|梅园|兰园|竹园|菊园|桃园|杏园|松园|枫园|桂园|号楼|栋|幢|单元|室)[\u4e00-\u9fa5A-Za-z0-9#\-（）()\s.…]{0,16}$"""
    )
    private val SCREENSHOT_PROVINCE_CITY_PREFIX_REGEX = Regex(
        """[\u4e00-\u9fa5]{2,8}(?:省|市)[\u4e00-\u9fa5]{2,8}(?:市|区|县)"""
    )
    private val SCREENSHOT_PURE_SPEC_LINE_REGEX = Regex(
        """^(?:颜色|尺码|规格|款式|型号|版本|套餐|口味|容量)\s*[:：]"""
    )

    // ===== 内部流水线诊断结构 =====

    private data class NegativeCheckResult(
        val blocked: Boolean,
        val status: ParseDiagnoseStatus = ParseDiagnoseStatus.MATCHED,
        val blockedRule: String = "",
        val reason: String = ""
    )

    private data class CodeExtractionResult(
        val codes: List<String>,
        val stage: String,
        val positiveRule: String,
        val contextScore: Int
    )

    // ===== 公开接口 =====

    /**
     * 判断文本是否通过前置过滤（Stage 1 负向硬拦截 + 基础特征检查）
     */
    fun passesPreFilter(rawText: String): Boolean {
        val text = rawText.trim()
        if (text.length < 6) return false
        if (checkNegativeFilter(text).blocked) return false
        return STRONG_PICKUP_KEYWORDS.any { text.contains(it, ignoreCase = true) }
    }

    /**
     * 解析原始短信/通知文本，返回 0 ~ N 条拆分后的取件记录（支持多柜号+多码成对拆分与滞留标记）
     */
    fun parse(
        rawText: String,
        stationRules: List<StationRule>,
        excludedCodeTokens: List<String> = emptyList()
    ): List<ParsedPickupResult> {
        val text = rawText.trim()
        if (text.length < 6) return emptyList()
        if (checkNegativeFilter(text).blocked) return emptyList()
        if (STRONG_PICKUP_KEYWORDS.none { text.contains(it, ignoreCase = true) }) return emptyList()

        val combinedExclusions = buildEffectiveExclusions(stationRules, excludedCodeTokens)
        val isOverdueReminder = OVERDUE_REMINDER_KEYWORDS.any { text.contains(it, ignoreCase = true) }
        val globalProductName = extractProductName(text)
        val (globalStationNumber, globalStationRawName) = matchStation(text, stationRules)

        // 优先尝试「多柜号 + 多码成对拆分」（适用于微信转发多行代取文本或分号分隔的多柜号文本）
        val pairedResults = tryParseMultiStationPairedSegments(
            fullText = text,
            stationRules = stationRules,
            combinedExclusions = combinedExclusions,
            globalStationNumber = globalStationNumber,
            globalStationRawName = globalStationRawName,
            globalProductName = globalProductName,
            isOverdueReminder = isOverdueReminder
        )
        if (pairedResults != null) {
            return pairedResults
        }

        val extraction = extractPickupCodesWithTrace(text, combinedExclusions)
        if (extraction.codes.isEmpty()) return emptyList()

        return extraction.codes.map { code ->
            ParsedPickupResult(
                code = code,
                stationNumber = globalStationNumber,
                stationRawName = globalStationRawName,
                productName = globalProductName,
                rawMessage = text,
                isOverdueReminder = isOverdueReminder
            )
        }
    }

    /**
     * 剪贴板 / 手动粘贴专用宽松解析器：
     * - 先跑标准短信解析；
     * - 若未命中（如用户直接粘贴「AB-12」「A-683 东山快递」「66-3-3009」等简短内容），跳过短信防误报高门槛宽松提取。
     */
    fun parseManualPaste(
        rawText: String,
        stationRules: List<StationRule>,
        excludedCodeTokens: List<String> = emptyList()
    ): List<ParsedPickupResult> {
        val text = rawText.trim()
        if (text.length < 3) return emptyList()

        val standard = parse(text, stationRules, excludedCodeTokens)
        if (standard.isNotEmpty()) return standard

        // 明确登录/支付/认证验证码与金融消费账单绝不走宽松裸码兜底（精确豁免快递柜开柜验证码）
        if (io.github.mashirojkb.pickupcode.data.local.NotificationHistoryStore.isSensitiveNonParcelNotification(text)) {
            return emptyList()
        }

        val combinedExclusions = buildEffectiveExclusions(stationRules, excludedCodeTokens)
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val results = linkedMapOf<String, ParsedPickupResult>()
        val (globalStationNum, globalStationRaw) = matchStation(text, stationRules)

        for (line in lines) {
            val normalizedLine = normalizeChineseCabinetNumbers(normalizeFullWidthCodeChars(line))
            val sanitized = sanitizeNoiseForManualPaste(normalizedLine, combinedExclusions)
            val lineCodes = linkedSetOf<String>()

            // 1. 复合区域码
            for (m in COMPOSITE_AREA_CODE_REGEX.findAll(sanitized)) {
                lineCodes.add(m.value.trim().uppercase())
            }
            // 2. 显式/横杠码（仅在清洗掉日期/时间/电话/门牌后的安全文本中提取）
            lineCodes.addAll(extractPickupCodes(sanitized, combinedExclusions))
            // 3. 宽松拆词，仅在整行属于纯码或明确多码列表（不含英文/自然语言普通正文句子）时启用纯数字裸码兜底
            if (lineCodes.isEmpty() && canRunLooseTokenFallback(sanitized)) {
                for (token in sanitized.split(MULTI_CODE_SPLIT_REGEX)) {
                    val cleaned = cleanCodeToken(token)
                    val upper = cleaned.uppercase()
                    if (upper.isNotEmpty() && isValidManualLooseToken(cleaned)) {
                        lineCodes.add(upper)
                    }
                }
            }

            if (lineCodes.isEmpty()) continue
            val (lineStation, lineStationRaw) = matchStation(line, stationRules)
            val finalStation = if (lineStation > 0) lineStation else globalStationNum
            val finalStationRaw = if (lineStation > 0) lineStationRaw else globalStationRaw
            val explicitProduct = extractProductName(line)

            for (code in lineCodes) {
                val key = "${code.uppercase()}|$finalStation"
                results.putIfAbsent(
                    key,
                    ParsedPickupResult(
                        code = code,
                        stationNumber = finalStation,
                        stationRawName = finalStationRaw,
                        productName = explicitProduct,
                        rawMessage = text,
                        segmentText = line
                    )
                )
            }
        }
        return attachSameCodeSegmentDiscriminators(results.values.toList())
    }


    /**
     * 面向 App 物流截图的专用多包裹解析器（支持可选归一化 Y 坐标行列表）：
     * 1. 菜鸟包裹详情页顶部商品栏高优先级锚点（y < 0.22）与代收点/驿站名强过滤；
     * 2. 大字号右扩首字黏连清洗；
     * 3. 多包裹按卡片 Y 轴间隙与卡片头尾分桶，防跨卡片串备注；
     * 4. 商品名统一经 ProductTitleCleaner 归一清洗（50+ 促销词剥离 + 尾部截断去重）。
     */
    fun parseScreenshot(
        rawText: String,
        stationRules: List<StationRule>,
        excludedCodeTokens: List<String> = emptyList(),
        ocrLines: List<OcrRecognizedLine> = emptyList()
    ): List<ParsedPickupResult> {
        val trimmed = rawText.trim()
        if (trimmed.length < 4 && ocrLines.isEmpty()) return emptyList()

        val combinedExclusions = buildEffectiveExclusions(stationRules, excludedCodeTokens)
        val sourceLines: List<OcrRecognizedLine> = if (ocrLines.isNotEmpty()) {
            ocrLines.mapNotNull { entry ->
                val cleanedLine = cleanOcrOversizedPrefixAdhesion(entry.text.trim())
                if (cleanedLine.isEmpty()) null else entry.copy(text = cleanedLine)
            }
        } else {
            trimmed.lines()
                .map { cleanOcrOversizedPrefixAdhesion(it.trim()) }
                .filter { it.isNotEmpty() }
                .map { OcrRecognizedLine(text = it) }
        }

        // 0. 截图 OCR 左对齐跨行无缝拼词（如 "2\n号房" -> "2号房"、"菜鸟\n驿站" -> "菜鸟驿站"、"2\n号柜" -> "2号柜"）
        val stitchedOcrLines = stitchBrokenStationLines(sourceLines)

        // 1. 截断底部「已取出/历史包裹」与推荐流分区，剔除状态栏与验证码行
        val activeOcrLines = mutableListOf<OcrRecognizedLine>()
        for (entry in stitchedOcrLines) {
            val line = entry.text
            if (SCREENSHOT_HISTORY_DIVIDER_REGEX.containsMatchIn(line)) break
            if (SCREENSHOT_RECOMMENDATION_DIVIDER_REGEX.matches(line)) break
            if (SCREENSHOT_STATUS_BAR_REGEX.matches(line)) continue
            if (isBlockedVerificationText(line)) continue
            activeOcrLines.add(entry)
        }
        if (activeOcrLines.isEmpty()) return emptyList()
        val activeLines = activeOcrLines.map { it.text }
        val hasScreenshotParcelContext = activeLines.any { line ->
            STRONG_PICKUP_KEYWORDS.any { line.contains(it, ignoreCase = true) } ||
                SCREENSHOT_WEAK_CONTEXT_KEYWORDS.any { line.contains(it, ignoreCase = true) }
        }

        // 2. 预计算每行的驿站匹配与取件码命中（兼容跨行排布与局部裁切弱语境独立货架码）
        val lineStations = activeLines.map { line -> matchStation(line, stationRules) }
        val lineCodes = MutableList<List<String>>(activeLines.size) { emptyList() }
        val consumedAsCrossLineCode = BooleanArray(activeLines.size)

        for (i in activeLines.indices) {
            if (consumedAsCrossLineCode[i]) continue
            val line = activeLines[i]
            val localContext = hasScreenshotParcelContext || hasNearbyScreenshotContext(activeLines, i)
            val extracted = extractPickupCodesFromScreenshotLine(
                line = line,
                excludedCodeTokens = combinedExclusions,
                hasScreenshotParcelContext = localContext
            )
            if (extracted.isNotEmpty()) {
                lineCodes[i] = extracted
                continue
            }
            if (SCREENSHOT_CODE_LABEL_ONLY_REGEX.matches(line) && i + 1 < activeLines.size) {
                val mergedPair = "$line ${activeLines[i + 1]}"
                val crossExtracted = extractPickupCodesFromScreenshotLine(
                    line = mergedPair,
                    excludedCodeTokens = combinedExclusions,
                    hasScreenshotParcelContext = true
                )
                if (crossExtracted.isNotEmpty()) {
                    lineCodes[i + 1] = crossExtracted
                    consumedAsCrossLineCode[i + 1] = true
                }
            }
        }

        val codeLineIndices = lineCodes.indices.filter { lineCodes[it].isNotEmpty() }
        if (codeLineIndices.isEmpty()) {
            val cleanedWhole = activeLines.joinToString("\n")
            val fallbackCodes = extractPickupCodes(
                WAYBILL_NUMBER_REGEX.replace(cleanedWhole, " "),
                combinedExclusions
            )
            if (fallbackCodes.isEmpty()) return emptyList()
            val (fallbackStation, fallbackRaw) = matchStation(cleanedWhole, stationRules)
            val fallbackProduct = extractProductName(cleanedWhole)
            return fallbackCodes.map { code ->
                ParsedPickupResult(
                    code = code,
                    stationNumber = fallbackStation,
                    stationRawName = fallbackRaw,
                    productName = fallbackProduct,
                    rawMessage = cleanedWhole
                )
            }
        }

        val cleanedFullText = activeLines.joinToString("\n")
        val allFoundCodesUpper = codeLineIndices.flatMap { lineCodes[it] }.map { it.uppercase() }.toSet()
        val isSinglePackagePage = allFoundCodesUpper.size == 1

        // 单包裹详情页：优先「包裹内商品」区段卡（微信小店等）-> 菜鸟详情页顶部浮层 -> 全页五重强锚点引擎
        val anchoredSinglePackageProduct = if (isSinglePackagePage) {
            extractProductSectionCardProduct(
                activeOcrLines = activeOcrLines,
                lineStations = lineStations,
                allCodesUpper = allFoundCodesUpper
            ).ifBlank {
                extractCainiaoDetailTopOverlayProduct(
                    activeOcrLines = activeOcrLines,
                    lineStations = lineStations,
                    allCodesUpper = allFoundCodesUpper
                )
            }.ifBlank {
                extractAnchoredOrderCardProduct(
                    activeLines = activeLines,
                    lineStations = lineStations,
                    allCodesUpper = allFoundCodesUpper,
                    activeOcrLines = activeOcrLines
                )
            }
        } else {
            ""
        }

        // 多包裹场景：按卡片起止边界、独立取件码起点与 Y 轴显著空隙分桶，防止跨卡片串备注
        val cardBuckets = buildScreenshotCardBuckets(activeOcrLines, codeLineIndices.toSet())
        val usedProductLines = mutableSetOf<Int>()
        val resultsByCode = linkedMapOf<String, ParsedPickupResult>()

        for (posIdx in codeLineIndices.indices) {
            val lineIdx = codeLineIndices[posIdx]
            val prevCodeLineIdx = if (posIdx > 0) codeLineIndices[posIdx - 1] else -1
            val nextCodeLineIdx = if (posIdx + 1 < codeLineIndices.size) codeLineIndices[posIdx + 1] else activeLines.size

            val bucket = cardBuckets.firstOrNull { lineIdx in it }
            val bucketStart = bucket?.first ?: 0
            val bucketEndExclusive = (bucket?.last ?: activeLines.lastIndex) + 1

            val (stationNum, stationRaw) = resolveScreenshotStationForLine(
                lineIdx = lineIdx,
                nextCodeLineIdx = nextCodeLineIdx,
                lineStations = lineStations
            )

            val rawWindowStart = findPackageWindowStart(
                lineIdx = lineIdx,
                prevCodeLineIdx = prevCodeLineIdx,
                lineStations = lineStations
            )
            val rawWindowEnd = findPackageWindowEnd(
                activeLines = activeLines,
                lineIdx = lineIdx,
                nextCodeLineIdx = nextCodeLineIdx,
                lineStations = lineStations
            )
            // 多包裹时严格受限于所属卡片桶边界
            val windowStart = if (!isSinglePackagePage) maxOf(rawWindowStart, bucketStart) else rawWindowStart
            val windowEnd = if (!isSinglePackagePage) minOf(rawWindowEnd, bucketEndExclusive) else rawWindowEnd

            val windowLines = if (windowStart < windowEnd) activeLines.subList(windowStart, windowEnd) else emptyList()
            val windowCourierName = extractScreenshotCourierName(windowLines)
            val isAnonymousTailParcel = windowLines.any { SCREENSHOT_ANONYMOUS_TAIL_PARCEL_REGEX.containsMatchIn(it) }

            val extractedProduct = anchoredSinglePackageProduct.ifBlank {
                extractScreenshotProductInWindow(
                    activeLines = activeLines,
                    windowStart = windowStart,
                    windowEnd = windowEnd,
                    codeLineIdx = lineIdx,
                    lineStations = lineStations,
                    allCodesUpper = allFoundCodesUpper,
                    usedProductLines = usedProductLines
                )
            }
            // 无驿站名的局部裁切匿名尾号包裹（如「手机尾号5787的包裹」+「韵达快递 | 已入站1天」）且无商品名时，用快递公司名称填充备注
            val packageProduct = extractedProduct.ifBlank {
                if (stationNum == 0 && isAnonymousTailParcel && windowCourierName.isNotBlank()) windowCourierName else ""
            }

            val windowSegmentText = windowLines.joinToString("\n").ifBlank { activeLines[lineIdx] }
            for (code in lineCodes[lineIdx]) {
                val codeKey = code.uppercase()
                val existingSameCode = resultsByCode[codeKey]
                val effectiveKey = if (
                    existingSameCode != null &&
                    existingSameCode.stationNumber > 0 &&
                    stationNum > 0 &&
                    existingSameCode.stationNumber != stationNum
                ) {
                    "$codeKey|$stationNum"
                } else {
                    codeKey
                }
                val existing = resultsByCode[effectiveKey]
                if (existing == null) {
                    resultsByCode[effectiveKey] = ParsedPickupResult(
                        code = code,
                        stationNumber = stationNum,
                        stationRawName = stationRaw,
                        productName = packageProduct,
                        rawMessage = cleanedFullText,
                        courierName = windowCourierName,
                        segmentText = windowSegmentText
                    )
                } else {
                    val bestStationNum = if (existing.stationNumber > 0) existing.stationNumber else stationNum
                    val bestStationRaw = if (existing.stationNumber > 0) existing.stationRawName else stationRaw
                    val bestProduct = existing.productName.ifBlank { packageProduct }
                    val bestCourier = existing.courierName.ifBlank { windowCourierName }
                    val bestSegment = existing.segmentText.ifBlank { windowSegmentText }
                    resultsByCode[effectiveKey] = existing.copy(
                        stationNumber = bestStationNum,
                        stationRawName = bestStationRaw,
                        productName = bestProduct,
                        courierName = bestCourier,
                        segmentText = bestSegment
                    )
                }
            }
        }

        return attachSameCodeSegmentDiscriminators(resultsByCode.values.toList())
    }

    /**
     * 清洗大字号右扩导致的孤立首字黏连（如「取件码3 347-3-1315」->「取件码 347-3-1315」）
     */
    internal fun cleanOcrOversizedPrefixAdhesion(line: String): String {
        var working = OCR_ADHESION_AFTER_LABEL_REGEX.replace(line) { m ->
            "${m.groupValues[1]} ${m.groupValues[3]}"
        }
        working = OCR_ADHESION_STANDALONE_REGEX.replace(working) { m ->
            m.groupValues[2]
        }
        return working
    }

    /**
     * 截图 OCR 跨行断词无缝拼接（如行尾 "2" + 下一行首 "号房" -> "2号房"，"菜鸟" + "驿站" -> "菜鸟驿站"）
     */
    private val BROKEN_LINE_TAIL_DIGIT_OR_PREFIX_REGEX = Regex("""(?:^|.*[^\d])(\d{1,2}|[一二三四五六七八九十]|菜鸟|兔喜|妈妈|快宝|丰巢|多多)$""")
    private val BROKEN_LINE_HEAD_STATION_UNIT_REGEX = Regex("""^(号房|号快递房|号快递站|号驿站|号柜|号主机|驿站|快递房|生活|代收点|服务站)""")

    internal fun stitchBrokenStationLines(lines: List<OcrRecognizedLine>): List<OcrRecognizedLine> {
        if (lines.size < 2) return lines
        val result = ArrayList<OcrRecognizedLine>(lines.size)
        var i = 0
        while (i < lines.size) {
            val cur = lines[i]
            if (i + 1 < lines.size) {
                val next = lines[i + 1]
                val curText = cur.text.trim()
                val nextText = next.text.trim()
                val closeY = cur.centerYRatio < 0f || next.centerYRatio < 0f ||
                    kotlin.math.abs(next.centerYRatio - cur.centerYRatio) <= maxOf(cur.heightRatio, next.heightRatio, 0.02f) * 2.5f
                if (closeY &&
                    BROKEN_LINE_TAIL_DIGIT_OR_PREFIX_REGEX.containsMatchIn(curText) &&
                    BROKEN_LINE_HEAD_STATION_UNIT_REGEX.containsMatchIn(nextText)
                ) {
                    result.add(
                        cur.copy(
                            text = curText + nextText,
                            heightRatio = maxOf(cur.heightRatio, next.heightRatio)
                        )
                    )
                    i += 2
                    continue
                }
            }
            result.add(cur)
            i++
        }
        return result
    }

    /**
     * 微信小店 / 电商物流详情页下方「包裹内商品 / 订单商品 / 商品信息」独立商品卡片高优先级提取：
     * - 精准定位「包裹内商品」等区段标题行下方窗口，遇到「你可能还喜欢」等推荐流立即截断；
     * - 借助 OcrRecognizedLine.maxRightRatio 跳过完全落在左侧商品缩略图内的包装印刷字（如 PILOT/P500/单支装）；
     * - 仅返回最干净的商品主标题（自动排除右侧价格、下方 SKU 规格行与 7天无理由等售后标签）。
     */
    private fun extractProductSectionCardProduct(
        activeOcrLines: List<OcrRecognizedLine>,
        lineStations: List<Pair<Int, String>>,
        allCodesUpper: Set<String>
    ): String {
        val activeLines = activeOcrLines.map { it.text }
        val sectionIdx = activeLines.indexOfFirst { SCREENSHOT_PRODUCT_SECTION_ANCHORS.matches(it.trim()) }
        if (sectionIdx < 0) return ""

        val dividerIdx = activeLines.indexOfFirst { idxLine ->
            SCREENSHOT_RECOMMENDATION_DIVIDER_REGEX.matches(idxLine.trim())
        }.takeIf { it > sectionIdx } ?: activeLines.size
        val windowEnd = minOf(dividerIdx, sectionIdx + 8)

        var fallbackCandidate = ""
        for (i in (sectionIdx + 1) until windowEnd) {
            val entry = activeOcrLines[i]
            val rawLine = entry.text.trim()
            if (rawLine.isEmpty()) continue
            if (SCREENSHOT_RECOMMENDATION_DIVIDER_REGEX.matches(rawLine)) break
            // 物理级跳过完全落在左侧商品缩略图框内的包装印刷小字（rightRatio <= 0.285）
            if (entry.maxRightRatio > 0f && entry.maxRightRatio <= 0.285f) continue
            if (lineStations[i].first > 0) continue
            if (SCREENSHOT_SERVICE_TAG_REGEX.containsMatchIn(rawLine)) continue
            if (isLikelyRecipientAddressLine(activeLines, i)) continue
            if (isLikelyStationOrPickupPointLine(activeLines, i, lineStations)) continue

            val hasPrice = SCREENSHOT_PRICE_MARKER_REGEX.containsMatchIn(rawLine)
            val hasQty = SCREENSHOT_QUANTITY_MARKER_REGEX.containsMatchIn(rawLine)
            val cleaned = extractCleanScreenshotProductLine(
                rawLine = rawLine,
                allCodesUpper = allCodesUpper,
                isRecipientAddressLine = false,
                allowInlineQuantityStrip = true
            )
            if (cleaned.isBlank()) continue

            // 主标题行在微信小店等详情页通常直接位于最上方或同行右侧带 ¥ 价格；遇到明显 SKU 规格行（含 x1 数量）仅作兜底
            if (hasPrice && !hasQty) {
                return cleaned
            }
            if (!hasQty && !SCREENSHOT_PURE_SPEC_LINE_REGEX.containsMatchIn(rawLine)) {
                return cleaned
            }
            if (fallbackCandidate.isBlank()) {
                fallbackCandidate = cleaned
            }
        }
        return fallbackCandidate
    }

    /**
     * 菜鸟包裹详情页顶部浮层商品标题高优先级提取：
     * 命中详情页特征（查看商品 / 当前在代收点 / 待取件+运单号 / 打电话）时，
     * 优先在顶部浮层区（y < 0.22 或查看商品锚点上方 1~3 行）提取并清洗商品标题。
     * 注意：若页面为带地图（展开地图/联系物流客服）或含下方「包裹内商品」区的微信小店页且无「查看商品」锚点，
     * 严禁扫描顶部 y < 0.20 地图区域以免把地图 POI 门店名误作商品备注。
     */
    private fun extractCainiaoDetailTopOverlayProduct(
        activeOcrLines: List<OcrRecognizedLine>,
        lineStations: List<Pair<Int, String>>,
        allCodesUpper: Set<String>
    ): String {
        val activeLines = activeOcrLines.map { it.text }
        val hasViewProduct = activeLines.any { SCREENSHOT_VIEW_PRODUCT_ANCHOR_REGEX.containsMatchIn(it) }
        val hasMapOrProductSection = activeLines.any {
            SCREENSHOT_PRODUCT_SECTION_ANCHORS.matches(it.trim()) ||
                SCREENSHOT_MAP_DETAIL_INDICATOR_REGEX.containsMatchIn(it)
        }
        if (hasMapOrProductSection && !hasViewProduct) return ""
        val hasDetailFeature = hasViewProduct ||
            activeLines.any { SCREENSHOT_CAINIAO_DETAIL_INDICATOR_REGEX.containsMatchIn(it) } ||
            (activeLines.any { it.contains("待取件") } && activeLines.any { WAYBILL_NUMBER_REGEX.containsMatchIn(it) }) ||
            activeLines.any { SCREENSHOT_CALL_PHONE_ANCHOR_REGEX.containsMatchIn(it) }
        if (!hasDetailFeature) return ""

        val viewProductIdx = activeLines.indexOfFirst { SCREENSHOT_VIEW_PRODUCT_ANCHOR_REGEX.containsMatchIn(it) }
        if (viewProductIdx > 0) {
            // 优先在「查看商品」锚点上方 1~3 行查找顶部浮层商品标题（兼容中间夹杂「管家」/缩略图噪声）
            for (i in (viewProductIdx - 1) downTo maxOf(0, viewProductIdx - 3)) {
                val yRatio = activeOcrLines[i].centerYRatio
                if (yRatio >= 0f && yRatio > 0.24f) continue
                if (lineStations[i].first > 0) continue
                if (isLikelyStationOrPickupPointLine(activeLines, i, lineStations)) continue
                val cleaned = extractCleanScreenshotProductLine(
                    rawLine = activeLines[i],
                    allCodesUpper = allCodesUpper,
                    isRecipientAddressLine = isLikelyRecipientAddressLine(activeLines, i),
                    allowInlineQuantityStrip = true
                )
                if (cleaned.isNotBlank()) return cleaned
            }
        }

        // 若「查看商品」被裁掉但存在归一化顶部坐标（y < 0.20），检查顶部浮层区前 3 行
        val hasCoords = activeOcrLines.any { it.centerYRatio >= 0f }
        if (hasCoords) {
            for (i in activeOcrLines.indices) {
                val entry = activeOcrLines[i]
                if (entry.centerYRatio < 0f || entry.centerYRatio >= 0.20f) continue
                if (lineStations[i].first > 0) continue
                if (isLikelyStationOrPickupPointLine(activeLines, i, lineStations)) continue
                val cleaned = extractCleanScreenshotProductLine(
                    rawLine = entry.text,
                    allCodesUpper = allCodesUpper,
                    isRecipientAddressLine = isLikelyRecipientAddressLine(activeLines, i),
                    allowInlineQuantityStrip = true
                )
                if (cleaned.isNotBlank()) return cleaned
            }
        }
        return ""
    }

    /**
     * 按卡片边界（卡片头/卡片底按钮/独立新码行起点/Y 轴显著间隙）将多包裹截图行分桶
     */
    private fun buildScreenshotCardBuckets(
        lines: List<OcrRecognizedLine>,
        codeLineIndices: Set<Int> = emptySet()
    ): List<IntRange> {
        if (lines.isEmpty()) return emptyList()
        val validHeights = lines.map { it.heightRatio }.filter { it > 0.004f }.sorted()
        val medianHeight = if (validHeights.isNotEmpty()) validHeights[validHeights.size / 2] else 0f
        val yGapThreshold = if (medianHeight > 0f) maxOf(medianHeight * 2.6f, 0.055f) else Float.MAX_VALUE

        val buckets = mutableListOf<IntRange>()
        var start = 0
        var seenCodeInCurrentBucket = 0 in codeLineIndices
        for (i in 1 until lines.size) {
            val prev = lines[i - 1]
            val cur = lines[i]
            val prevEndedCard = SCREENSHOT_PACKAGE_CARD_END_REGEX.matches(prev.text)
            val curStartsCard = SCREENSHOT_CARD_HEADER_REGEX.matches(cur.text)
            val curIsNextIndependentCode = seenCodeInCurrentBucket && i in codeLineIndices &&
                (ProductTitleCleaner.isLogisticsOrActionNoiseLine(prev.text) ||
                    SCREENSHOT_ANONYMOUS_TAIL_PARCEL_REGEX.containsMatchIn(prev.text) ||
                    SCREENSHOT_COURIER_BRAND_NAMES.any { prev.text.contains(it) })
            val bigYGap = prev.centerYRatio >= 0f && cur.centerYRatio >= 0f &&
                (cur.centerYRatio - prev.centerYRatio) > yGapThreshold

            if (prevEndedCard || curStartsCard || curIsNextIndependentCode || bigYGap) {
                if (start <= i - 1) {
                    buckets.add(start..(i - 1))
                }
                start = i
                seenCodeInCurrentBucket = i in codeLineIndices
            } else if (i in codeLineIndices) {
                seenCodeInCurrentBucket = true
            }
        }
        if (start <= lines.lastIndex) {
            buckets.add(start..lines.lastIndex)
        }
        return buckets
    }

    private fun hasNearbyScreenshotContext(activeLines: List<String>, index: Int): Boolean {
        val from = maxOf(0, index - 3)
        val to = minOf(activeLines.lastIndex, index + 3)
        for (i in from..to) {
            val line = activeLines[i]
            if (STRONG_PICKUP_KEYWORDS.any { line.contains(it, ignoreCase = true) } ||
                SCREENSHOT_WEAK_CONTEXT_KEYWORDS.any { line.contains(it, ignoreCase = true) }
            ) {
                return true
            }
        }
        return false
    }

    private fun extractScreenshotCourierName(windowLines: List<String>): String {
        for (line in windowLines) {
            val hit = SCREENSHOT_COURIER_BRAND_NAMES.firstOrNull { line.contains(it, ignoreCase = true) }
            if (hit != null) return hit
        }
        return ""
    }

    private fun extractPickupCodesFromScreenshotLine(
        line: String,
        excludedCodeTokens: List<String>,
        hasScreenshotParcelContext: Boolean = true
    ): List<String> {
        val hasExplicitCodeWord = line.contains("取件码") || line.contains("提货码") || line.contains("取货码") || line.contains("领取码")
        if (!hasExplicitCodeWord && SCREENSHOT_RECIPIENT_MASKED_PHONE_REGEX.containsMatchIn(line)) {
            return emptyList()
        }
        val normalized = normalizeFullWidthCodeChars(cleanOcrOversizedPrefixAdhesion(line.trim()))
        val withoutWaybills = WAYBILL_NUMBER_REGEX.replace(normalized, " ")
        val standard = extractPickupCodes(withoutWaybills, excludedCodeTokens)
        if (standard.isNotEmpty()) return standard

        // 局部裁切截图宽松补抓：独立成行的 2–3 段货架码（或 OCR 将短横线识成空格的 3 段货架码）
        val exactExcludedUpper = excludedCodeTokens
            .map { normalizeFullWidthCodeChars(it.trim()).uppercase() }
            .filter { it.isNotEmpty() }
            .toSet()
        val compactTrim = normalized.trim()
        if (SCREENSHOT_STANDALONE_TRIPLE_CODE_REGEX.matches(compactTrim)) {
            val upper = compactTrim.uppercase()
            if (upper !in exactExcludedUpper && isValidPickupCodeToken(compactTrim)) {
                return listOf(upper)
            }
        }
        if (hasScreenshotParcelContext) {
            if (SCREENSHOT_STANDALONE_DUAL_CODE_REGEX.matches(compactTrim)) {
                val upper = compactTrim.uppercase()
                if (upper !in exactExcludedUpper && isValidPickupCodeToken(compactTrim)) {
                    return listOf(upper)
                }
            }
            val spacedTriple = SCREENSHOT_SPACED_TRIPLE_CODE_REGEX.matchEntire(compactTrim)
            if (spacedTriple != null) {
                val reconstructed = "${spacedTriple.groupValues[1]}-${spacedTriple.groupValues[2]}-${spacedTriple.groupValues[3]}"
                val upper = reconstructed.uppercase()
                if (upper !in exactExcludedUpper && isValidPickupCodeToken(reconstructed)) {
                    return listOf(upper)
                }
            }
        }
        return emptyList()
    }

    private fun resolveScreenshotStationForLine(
        lineIdx: Int,
        nextCodeLineIdx: Int,
        lineStations: List<Pair<Int, String>>
    ): Pair<Int, String> {
        if (lineStations[lineIdx].first > 0) return lineStations[lineIdx]
        // 优先检查取件码下方 1–2 行地址区（高权重）
        val forwardLimit = minOf(nextCodeLineIdx, lineIdx + 3)
        for (i in lineIdx + 1 until forwardLimit) {
            if (lineStations[i].first > 0) return lineStations[i]
        }
        // 其次向上回溯物流正文与顶栏
        for (i in lineIdx - 1 downTo 0) {
            if (lineStations[i].first > 0) return lineStations[i]
        }
        return 0 to ""
    }

    private fun findPackageWindowStart(
        lineIdx: Int,
        prevCodeLineIdx: Int,
        lineStations: List<Pair<Int, String>>
    ): Int {
        val minStart = maxOf(prevCodeLineIdx + 1, lineIdx - 2)
        var start = lineIdx
        for (i in lineIdx - 1 downTo minStart) {
            if (lineStations[i].first > 0) break
            start = i
        }
        return start
    }

    private fun findPackageWindowEnd(
        activeLines: List<String>,
        lineIdx: Int,
        nextCodeLineIdx: Int,
        lineStations: List<Pair<Int, String>>
    ): Int {
        val maxEnd = minOf(nextCodeLineIdx, lineIdx + 4)
        var end = lineIdx + 1
        for (i in lineIdx + 1 until maxEnd) {
            if (lineStations[i].first > 0 && i > lineIdx + 1) break
            if (SCREENSHOT_PACKAGE_CARD_END_REGEX.matches(activeLines[i])) break
            end = i + 1
        }
        return end
    }

    private fun extractScreenshotProductInWindow(
        activeLines: List<String>,
        windowStart: Int,
        windowEnd: Int,
        codeLineIdx: Int,
        lineStations: List<Pair<Int, String>>,
        allCodesUpper: Set<String>,
        usedProductLines: MutableSet<Int>
    ): String {
        if (windowStart >= windowEnd) return ""
        val windowText = activeLines.subList(windowStart, windowEnd).joinToString("\n")
        val explicit = extractProductName(windowText)
        if (explicit.isNotBlank()) return explicit

        val candidateIndices = buildList {
            for (i in (codeLineIdx + 1) until windowEnd) add(i)
            for (i in (codeLineIdx - 1) downTo windowStart) add(i)
        }
        for (idx in candidateIndices) {
            if (idx in usedProductLines) continue
            if (lineStations[idx].first > 0) continue
            if (isLikelyStationOrPickupPointLine(activeLines, idx, lineStations)) continue
            val allowSingleCjk = idx in (codeLineIdx + 1)..(codeLineIdx + 2)
            val candidate = extractCleanScreenshotProductLine(
                rawLine = activeLines[idx],
                allCodesUpper = allCodesUpper,
                isRecipientAddressLine = isLikelyRecipientAddressLine(activeLines, idx),
                allowSingleCjkChar = allowSingleCjk
            )
            if (candidate.isNotBlank()) {
                usedProductLines.add(idx)
                return candidate
            }
        }
        return ""
    }

    private fun extractAnchoredOrderCardProduct(
        activeLines: List<String>,
        lineStations: List<Pair<Int, String>>,
        allCodesUpper: Set<String>,
        activeOcrLines: List<OcrRecognizedLine> = emptyList()
    ): String {
        val searchLimit = activeLines.indexOfFirst { SCREENSHOT_RECOMMENDATION_DIVIDER_REGEX.matches(it) }
            .takeIf { it >= 0 } ?: activeLines.size

        var cardBottomLimit = searchLimit
        var seenCardUpperAnchor = false
        for (i in 0 until searchLimit) {
            val line = activeLines[i]
            if (SCREENSHOT_STORE_HEADER_REGEX.matches(line) ||
                SCREENSHOT_PRODUCT_SECTION_ANCHORS.matches(line.trim()) ||
                SCREENSHOT_PRICE_MARKER_REGEX.containsMatchIn(line) ||
                SCREENSHOT_QUANTITY_MARKER_REGEX.containsMatchIn(line) ||
                SCREENSHOT_VIEW_PRODUCT_ANCHOR_REGEX.containsMatchIn(line)
            ) {
                seenCardUpperAnchor = true
            }
            if (seenCardUpperAnchor && SCREENSHOT_SERVICE_TAG_REGEX.containsMatchIn(line)) {
                cardBottomLimit = minOf(searchLimit, i + 1)
                break
            }
        }

        val viewProductAnchorIndices = mutableSetOf<Int>()
        val storeHeaderIndices = mutableSetOf<Int>()
        val productSectionIndices = mutableSetOf<Int>()
        val quantityLineIndices = mutableSetOf<Int>()
        val serviceTagIndices = mutableSetOf<Int>()
        val priceLineIndices = mutableSetOf<Int>()

        for (i in 0 until cardBottomLimit) {
            val line = activeLines[i]
            if (SCREENSHOT_VIEW_PRODUCT_ANCHOR_REGEX.containsMatchIn(line)) viewProductAnchorIndices.add(i)
            if (SCREENSHOT_STORE_HEADER_REGEX.matches(line)) storeHeaderIndices.add(i)
            if (SCREENSHOT_PRODUCT_SECTION_ANCHORS.matches(line.trim())) productSectionIndices.add(i)
            if (SCREENSHOT_QUANTITY_MARKER_REGEX.containsMatchIn(line)) quantityLineIndices.add(i)
            if (SCREENSHOT_SERVICE_TAG_REGEX.containsMatchIn(line)) serviceTagIndices.add(i)
            if (SCREENSHOT_PRICE_MARKER_REGEX.containsMatchIn(line)) priceLineIndices.add(i)
        }

        if (viewProductAnchorIndices.isEmpty() &&
            storeHeaderIndices.isEmpty() &&
            productSectionIndices.isEmpty() &&
            quantityLineIndices.isEmpty() &&
            serviceTagIndices.isEmpty() &&
            priceLineIndices.isEmpty()
        ) {
            return ""
        }

        var bestCandidate = ""
        var bestScore = 0
        var bestIndex = -1

        for (i in 0 until cardBottomLimit) {
            if (lineStations[i].first > 0) continue
            if (i in storeHeaderIndices || i in productSectionIndices || i in serviceTagIndices || i in viewProductAnchorIndices) continue
            val ocrLine = activeOcrLines.getOrNull(i)
            if (ocrLine != null && ocrLine.maxRightRatio > 0f && ocrLine.maxRightRatio <= 0.285f) continue
            val rawLine = activeLines[i]
            if (isLikelyRecipientAddressLine(activeLines, i)) continue
            if (isLikelyStationOrPickupPointLine(activeLines, i, lineStations)) continue

            val cleaned = extractCleanScreenshotProductLine(
                rawLine = rawLine,
                allCodesUpper = allCodesUpper,
                isRecipientAddressLine = false,
                allowInlineQuantityStrip = true
            )
            if (cleaned.isBlank()) continue

            var score = 0
            if ((i + 1) in viewProductAnchorIndices) score += 95
            else if ((i + 2) in viewProductAnchorIndices) score += 75

            if ((i - 1) in productSectionIndices) score += 85
            else if ((i - 2) in productSectionIndices) score += 65

            if ((i - 1) in storeHeaderIndices) score += 65
            else if ((i - 2) in storeHeaderIndices) score += 50
            else if ((i - 3) in storeHeaderIndices) score += 30

            if (i in priceLineIndices) score += 70
            else if ((i + 1) in priceLineIndices) score += 35
            else if ((i + 2) in priceLineIndices) score += 20

            if ((i + 1) in quantityLineIndices) score += 60
            else if ((i + 2) in quantityLineIndices) score += 45
            else if ((i + 3) in quantityLineIndices) score += 30

            if ((i + 2) in serviceTagIndices) score += 40
            else if ((i + 1) in serviceTagIndices) score += 25
            else if ((i + 3) in serviceTagIndices) score += 35
            else if ((i + 4) in serviceTagIndices) score += 25

            if (SCREENSHOT_INLINE_BADGE_REGEX.containsMatchIn(rawLine)) score += 25
            if (i in quantityLineIndices) score -= 35
            if (SCREENSHOT_PURE_SPEC_LINE_REGEX.containsMatchIn(rawLine)) score -= 40
            if (rawLine.startsWith("【") && i in quantityLineIndices) score -= 20

            if (score >= 30 && score > bestScore) {
                bestScore = score
                bestCandidate = cleaned
                bestIndex = i
            }
        }

        // 若最佳行已带省略号截断（如微信小店「日本PILOT百乐P500金标… ¥6.50」），视为单行主标题，不再拼接下方 SKU 规格行
        val bestRawWithoutPrice = if (bestIndex >= 0) {
            SCREENSHOT_PRICE_MARKER_REGEX.replace(activeLines[bestIndex], "").trim()
        } else {
            ""
        }
        val bestIsEllipsisTruncatedTitle = bestRawWithoutPrice.endsWith("…") || bestRawWithoutPrice.endsWith("...")
        if (bestIndex >= 0 && !bestIsEllipsisTruncatedTitle && bestCandidate.length in 2..44) {
            for (offset in 1..2) {
                val nextIdx = bestIndex + offset
                if (nextIdx >= cardBottomLimit) break
                val nextOcr = activeOcrLines.getOrNull(nextIdx)
                if (nextOcr != null && nextOcr.maxRightRatio > 0f && nextOcr.maxRightRatio <= 0.285f) continue
                val nextRaw = activeLines[nextIdx]
                if (nextIdx in viewProductAnchorIndices ||
                    nextIdx in storeHeaderIndices ||
                    nextIdx in productSectionIndices ||
                    nextIdx in quantityLineIndices ||
                    nextIdx in serviceTagIndices ||
                    nextIdx in priceLineIndices ||
                    lineStations[nextIdx].first > 0 ||
                    nextRaw.startsWith("【") ||
                    nextRaw.startsWith("[") ||
                    nextRaw.contains('；') ||
                    nextRaw.contains(';') ||
                    isLikelyRecipientAddressLine(activeLines, nextIdx) ||
                    isLikelyStationOrPickupPointLine(activeLines, nextIdx, lineStations)
                ) {
                    break
                }
                val strippedNextRaw = nextRaw.replace(Regex("""^[A-Za-z0-9]{3,14}\s+(?=[\u4e00-\u9fa5])"""), "")
                val nextClean = extractCleanScreenshotProductLine(
                    rawLine = strippedNextRaw,
                    allCodesUpper = allCodesUpper,
                    isRecipientAddressLine = false,
                    allowInlineQuantityStrip = false
                )
                if (nextClean.isBlank()) break
                if (!bestCandidate.endsWith(nextClean)) {
                    bestCandidate = ProductTitleCleaner.stripTruncatedDuplicateTail(
                        (bestCandidate + nextClean).take(48).trimEnd('.', '…', ' ', '，', ',')
                    )
                }
                if (bestCandidate.length >= 44) break
            }
        }

        return bestCandidate
    }

    /**
     * 强过滤代收点/驿站/门店名行：
     * - 命中已配置 stationRules；
     * - 位于「打电话」或省市区地址行正上方 1~2 行；
     * - 以「店/驿站/快递房/代收点/服务站/丰巢/快递柜/号房」等结尾的站点名。
     */
    private fun isLikelyStationOrPickupPointLine(
        activeLines: List<String>,
        index: Int,
        lineStations: List<Pair<Int, String>>
    ): Boolean {
        if (lineStations.getOrNull(index)?.first ?: 0 > 0) return true
        val line = activeLines[index]
        if (ProductTitleCleaner.isStationOrPickupPointName(line)) return true
        val next1 = activeLines.getOrNull(index + 1).orEmpty()
        val next2 = activeLines.getOrNull(index + 2).orEmpty()
        if (SCREENSHOT_CALL_PHONE_ANCHOR_REGEX.containsMatchIn(line)) return true
        if (next1.isNotEmpty() && (
                SCREENSHOT_CALL_PHONE_ANCHOR_REGEX.containsMatchIn(next1) ||
                    SCREENSHOT_PROVINCE_CITY_PREFIX_REGEX.containsMatchIn(next1) ||
                    SCREENSHOT_ADDRESS_LINE_REGEX.matches(next1)
                )
        ) {
            return true
        }
        if (next2.isNotEmpty() && SCREENSHOT_CALL_PHONE_ANCHOR_REGEX.containsMatchIn(next2) &&
            (SCREENSHOT_PROVINCE_CITY_PREFIX_REGEX.containsMatchIn(next1) || next1.contains("营业") || next1.contains("畅通"))
        ) {
            return true
        }
        return false
    }

    private fun isLikelyRecipientAddressLine(activeLines: List<String>, index: Int): Boolean {
        val line = activeLines[index]
        if (SCREENSHOT_RECIPIENT_MASKED_PHONE_REGEX.containsMatchIn(line)) return true
        if (SCREENSHOT_ADDRESS_LINE_REGEX.matches(line)) return true
        if (SCREENSHOT_PROVINCE_CITY_PREFIX_REGEX.containsMatchIn(line)) return true
        val nextLine = activeLines.getOrNull(index + 1).orEmpty()
        if (nextLine.isNotEmpty() && SCREENSHOT_RECIPIENT_MASKED_PHONE_REGEX.containsMatchIn(nextLine)) {
            return true
        }
        return false
    }

    private fun extractCleanScreenshotProductLine(
        rawLine: String,
        allCodesUpper: Set<String>,
        isRecipientAddressLine: Boolean = false,
        allowInlineQuantityStrip: Boolean = false,
        allowSingleCjkChar: Boolean = false
    ): String {
        val trimmed = rawLine.trim()
        val minLength = if (allowSingleCjkChar) 1 else 2
        if (trimmed.length < minLength) return ""
        if (isRecipientAddressLine) return ""
        if (SCREENSHOT_STATUS_BAR_REGEX.matches(trimmed)) return ""
        if (SCREENSHOT_PLATFORM_ONLY_REGEX.matches(trimmed)) return ""
        if (SCREENSHOT_STORE_HEADER_REGEX.matches(trimmed)) return ""
        if (SCREENSHOT_RECIPIENT_MASKED_PHONE_REGEX.containsMatchIn(trimmed)) return ""
        if (WAYBILL_NUMBER_REGEX.containsMatchIn(trimmed)) return ""
        if (TIME_RANGE_REGEX.containsMatchIn(trimmed) || PHONE_REGEX.containsMatchIn(trimmed)) return ""
        if (TAIL_NUMBER_REGEX.containsMatchIn(trimmed)) return ""
        if (ProductTitleCleaner.isLogisticsOrActionNoiseLine(trimmed)) return ""
        if (ProductTitleCleaner.isStationOrPickupPointName(trimmed)) return ""

        var working = trimmed
        if (allowInlineQuantityStrip) {
            working = SCREENSHOT_QUANTITY_MARKER_REGEX.replace(working, " ").trim()
        }
        if (allCodesUpper.any { working.contains(it, ignoreCase = true) }) return ""

        // 先通过 ProductTitleCleaner 完成全角归一、50+ 促销/平台前缀循环剥离与尾部截断去噪
        val preCleaned = ProductTitleCleaner.clean(working, allowSingleCjkChar = allowSingleCjkChar)
        if (preCleaned.length < minLength) return ""
        if (SCREENSHOT_PLATFORM_ONLY_REGEX.matches(preCleaned)) return ""
        if (SCREENSHOT_NON_PRODUCT_KEYWORDS.any { preCleaned.contains(it, ignoreCase = true) }) return ""
        if (ProductTitleCleaner.isStationOrPickupPointName(preCleaned)) return ""

        val cleaned = SCREENSHOT_PLATFORM_PREFIX_REGEX.replace(preCleaned, "").trim()
        if (cleaned.length < minLength) return ""
        val cjkCount = cleaned.count { ch -> ch in '\u4e00'..'\u9fff' }
        if (allowSingleCjkChar && cleaned.length == 1) {
            val ch = cleaned[0]
            if (ch !in '\u4e00'..'\u9fff' || ch in SCREENSHOT_SINGLE_CHAR_UI_STOPWORDS) return ""
            return cleaned
        }
        if (cleaned.length < 2 || cjkCount < 2) return ""
        if (cleaned.startsWith("￥") || cleaned.startsWith("¥")) return ""
        if (Regex("""^(?:共\s*)?\d+(?:\.\d+)?\s*(?:元|件|个|袋|盒|包|瓶|斤|克|kg)$""", RegexOption.IGNORE_CASE).matches(cleaned)) {
            return ""
        }
        return cleaned
    }

    // ===== Stage 1 / 2 / 3 核心实现 =====

    private fun isBlockedVerificationText(text: String): Boolean {
        val hasParcelContext = KNOWN_STATION_BRAND_KEYWORDS.any { text.contains(it, ignoreCase = true) } ||
            EXPLICIT_CODE_LABEL_KEYWORDS.any { text.contains(it, ignoreCase = true) } ||
            text.contains("包裹") || text.contains("快件") || text.contains("快递") || text.contains("驿站")
        if (EXCLUDE_VERIFICATION_STRICT_KEYWORDS.any { text.contains(it, ignoreCase = true) }) {
            // 仅当无明确快递/驿站/包裹语境时一票否决（避免正常快递短信末尾附「回T退订」或「丰巢」文案误杀）
            val isExplicitNonParcelStrict = listOf("登录验证码", "注册验证码", "支付验证码", "短信验证码", "登录密码", "支付密码", "交易密码", "贷款", "信用卡", "账单", "还款").any {
                text.contains(it, ignoreCase = true)
            }
            if (isExplicitNonParcelStrict || !hasParcelContext) {
                return true
            }
        }
        val softHit = EXCLUDE_VERIFICATION_SOFT_KEYWORDS.firstOrNull { text.contains(it, ignoreCase = true) }
            ?: return false
        if (softHit == "验证码") {
            val isExplicitLockerVerify =
                LOCKER_OPEN_VERIFY_CONTEXT_KEYWORDS.any { text.contains(it, ignoreCase = true) } &&
                    LOCKER_OPEN_VERIFY_EXPLICIT_PHRASES.any { text.contains(it, ignoreCase = true) }
            if (isExplicitLockerVerify &&
                !text.contains("登录") && !text.contains("支付") &&
                !text.contains("账单") && !text.contains("还款") && !text.contains("退款")
            ) {
                return false
            }
        }
        return true
    }

    private fun checkNegativeFilter(text: String): NegativeCheckResult {
        if (isBlockedVerificationText(text)) {
            val hit = EXCLUDE_VERIFICATION_STRICT_KEYWORDS.firstOrNull { text.contains(it, ignoreCase = true) }
                ?: EXCLUDE_VERIFICATION_SOFT_KEYWORDS.firstOrNull { text.contains(it, ignoreCase = true) }
                ?: "验证码"
            return NegativeCheckResult(
                blocked = true,
                status = ParseDiagnoseStatus.FILTERED_VERIFICATION,
                blockedRule = "验证码/安全拦截（$hit）",
                reason = "命中验证码或安全敏感词「$hit」，已自动拦截"
            )
        }
        val doneHit = EXCLUDE_DONE_KEYWORDS.firstOrNull { text.contains(it, ignoreCase = true) }
        if (doneHit != null) {
            return NegativeCheckResult(
                blocked = true,
                status = ParseDiagnoseStatus.FILTERED_MARKETING_OR_DONE,
                blockedRule = "已完成状态拦截（$doneHit）",
                reason = "命中已签收/已取件状态词「$doneHit」，已自动忽略"
            )
        }
        val marketingHit = EXCLUDE_MARKETING_KEYWORDS.firstOrNull { text.contains(it, ignoreCase = true) }
        if (marketingHit != null) {
            return NegativeCheckResult(
                blocked = true,
                status = ParseDiagnoseStatus.FILTERED_MARKETING_OR_DONE,
                blockedRule = "营销推广拦截（$marketingHit）",
                reason = "命中营销推广词「$marketingHit」，已自动忽略"
            )
        }
        val inTransitHit = IN_TRANSIT_KEYWORDS.firstOrNull { text.contains(it, ignoreCase = true) }
        if (inTransitHit != null) {
            val hasExplicitPickupTag = EXPLICIT_CODE_LABEL_KEYWORDS.any { text.contains(it, ignoreCase = true) } ||
                text.contains("已到达") || text.contains("已放至") || text.contains("已入库") || text.contains("待取件")
            if (!hasExplicitPickupTag) {
                return NegativeCheckResult(
                    blocked = true,
                    status = ParseDiagnoseStatus.FILTERED_IN_TRANSIT,
                    blockedRule = "纯在途/派件拦截（$inTransitHit）",
                    reason = "仅含在途/派件状态「$inTransitHit」且无取件码标签，已自动拦截"
                )
            }
        }
        return NegativeCheckResult(blocked = false)
    }

    private fun computeWeakContextScore(text: String): Int {
        var score = 0
        if (EXPLICIT_CODE_LABEL_KEYWORDS.any { text.contains(it, ignoreCase = true) }) score += 50
        if (KNOWN_STATION_BRAND_KEYWORDS.any { text.contains(it, ignoreCase = true) }) score += 35
        if (ARRIVAL_ACTION_KEYWORDS.any { text.contains(it, ignoreCase = true) }) score += 25
        if (LOCATION_UNIT_KEYWORDS.any { text.contains(it, ignoreCase = true) }) score += 25
        return score.coerceAtMost(100)
    }

    /**
     * 多柜号 + 多码成对拆分：当文本中多个分段（按换行/分号）各自包含独立取件码与驿站/柜号时，按段独立配对防止串位。
     */
    private fun tryParseMultiStationPairedSegments(
        fullText: String,
        stationRules: List<StationRule>,
        combinedExclusions: List<String>,
        globalStationNumber: Int,
        globalStationRawName: String,
        globalProductName: String,
        isOverdueReminder: Boolean
    ): List<ParsedPickupResult>? {
        val segments = fullText.split(Regex("""[\n;；]+"""))
            .map { it.trim() }
            .filter { it.length >= 4 }
        if (segments.size < 2) return null

        val segParsed = mutableListOf<Triple<List<String>, Pair<Int, String>, String>>()
        val distinctMatchedStations = mutableSetOf<Int>()
        var segmentsWithStation = 0

        for (seg in segments) {
            val segCodes = extractPickupCodes(seg, combinedExclusions)
            if (segCodes.isEmpty()) continue
            val segStation = matchStation(seg, stationRules)
            if (segStation.first > 0) {
                segmentsWithStation++
                distinctMatchedStations.add(segStation.first)
            }
            segParsed.add(Triple(segCodes, segStation, seg))
        }

        // 仅当至少 2 个独立段都有码且存在多个不同驿站（避免普通多行单站短信被过度拆分）时启用成对拆分
        if (segParsed.size < 2 || distinctMatchedStations.size < 2) {
            return null
        }

        val out = mutableListOf<ParsedPickupResult>()
        val seenCodeStation = hashSetOf<String>()
        for ((codes, st, seg) in segParsed) {
            val finalStNum = if (st.first > 0) st.first else globalStationNumber
            val finalStRaw = if (st.first > 0) st.second else globalStationRawName
            val segProd = extractProductName(seg).ifBlank { globalProductName }
            for (code in codes) {
                val dedupKey = "${code.uppercase()}|$finalStNum"
                if (seenCodeStation.add(dedupKey)) {
                    out.add(
                        ParsedPickupResult(
                            code = code,
                            stationNumber = finalStNum,
                            stationRawName = finalStRaw,
                            productName = segProd,
                            rawMessage = fullText,
                            isOverdueReminder = isOverdueReminder,
                            segmentText = seg
                        )
                    )
                }
            }
        }
        return attachSameCodeSegmentDiscriminators(out).takeIf { it.isNotEmpty() }
    }

    private val SEGMENT_WS_REGEX = Regex("""\s+""")

    private fun attachSameCodeSegmentDiscriminators(
        items: List<ParsedPickupResult>
    ): List<ParsedPickupResult> {
        if (items.size < 2) return items
        val codeCounts = items.groupingBy { it.code.trim().uppercase() }.eachCount()
        if (codeCounts.values.none { it > 1 }) return items
        val seenNormSegCounts = HashMap<String, Int>()
        return items.map { item ->
            val normCode = item.code.trim().uppercase()
            if ((codeCounts[normCode] ?: 0) <= 1) {
                item
            } else {
                val normSeg = normalizeFullWidthCodeChars(item.segmentText.ifBlank { item.stationRawName })
                    .trim()
                    .replace(SEGMENT_WS_REGEX, " ")
                    .lowercase()
                val baseDisc = normSeg.ifEmpty { "seg" }
                val dupKey = "$normCode|$baseDisc"
                val occurrence = seenNormSegCounts.getOrDefault(dupKey, 0)
                seenNormSegCounts[dupKey] = occurrence + 1
                val disc = if (occurrence == 0) baseDisc else "$baseDisc#$occurrence"
                item.copy(segmentDiscriminator = disc)
            }
        }
    }

    private fun buildEffectiveExclusions(
        stationRules: List<StationRule>,
        excludedCodeTokens: List<String>
    ): List<String> {
        val merged = linkedSetOf<String>()
        excludedCodeTokens.forEach { raw ->
            val cleaned = normalizeFullWidthCodeChars(raw.trim())
            if (cleaned.isNotEmpty()) merged.add(cleaned)
        }
        stationRules.forEach { rule ->
            rule.keywords.forEach { kw ->
                val cleaned = normalizeFullWidthCodeChars(kw.trim())
                if (cleaned.contains('-') && cleaned.any { it.isDigit() }) {
                    merged.add(cleaned)
                }
            }
        }
        return merged.toList()
    }

    /**
     * 全局提取短信中的所有取件码
     */
    fun extractPickupCodes(
        rawText: String,
        excludedCodeTokens: List<String> = emptyList()
    ): List<String> = extractPickupCodesWithTrace(rawText, excludedCodeTokens).codes

    private fun extractPickupCodesWithTrace(
        rawText: String,
        excludedCodeTokens: List<String> = emptyList()
    ): CodeExtractionResult {
        var sanitized = normalizeFullWidthCodeChars(rawText)
        sanitized = cleanOcrOversizedPrefixAdhesion(sanitized)
        sanitized = normalizeChineseCabinetNumbers(sanitized)
        // 修复 Bug 3：将「取件码-15-5-6002」等标签后连字符规范为空格分隔
        sanitized = LABEL_HYPHEN_SEPARATOR_REGEX.replace(sanitized) { m -> "${m.groupValues[1]} " }

        val normalizedExclusions = excludedCodeTokens
            .map { normalizeFullWidthCodeChars(it.trim()) }
            .filter { it.isNotEmpty() }
            .sortedByDescending { it.length }
        val exactExcludedUpper = normalizedExclusions.map { it.uppercase() }.toSet()

        for (excluded in normalizedExclusions) {
            sanitized = maskLiteralSafely(sanitized, excluded)
        }

        // 先在数量词掩码之前提取中文复合区域码（如「大件区-12」「冷链-05」「生鲜B08」「灯条A-15」「货架3层2排」）
        val compositeCodes = linkedSetOf<String>()
        for (m in COMPOSITE_AREA_CODE_REGEX.findAll(sanitized)) {
            val cleaned = m.value.trim().replace(Regex("""\s+"""), "")
            val upper = cleaned.uppercase()
            if (upper !in exactExcludedUpper) {
                compositeCodes.add(upper)
            }
        }

        sanitized = PickupRulesRegistry.WAYBILL_NUMBER_REGEX.replace(sanitized, " ")
        sanitized = DATE_TIME_REGEX.replace(sanitized, " ")
        sanitized = TIME_RANGE_REGEX.replace(sanitized, " ")
        sanitized = DATE_REGEX.replace(sanitized, " ")
        sanitized = PRIVACY_EXT_PHONE_REGEX.replace(sanitized, " ")
        sanitized = PRIVACY_SHORT_EXT_REGEX.replace(sanitized, " ")
        sanitized = MASKED_PHONE_REGEX.replace(sanitized, " ")
        sanitized = PickupRulesRegistry.PHONE_WITH_INQUIRY_REGEX.replace(sanitized, " ")
        sanitized = PHONE_REGEX.replace(sanitized, " ")
        sanitized = SERVICE_HOTLINE_95_REGEX.replace(sanitized, " ")
        val sanitizedBeforeTailMask = sanitized
        sanitized = TAIL_NUMBER_REGEX.replace(sanitized, " ")
        sanitized = PickupRulesRegistry.LOCKER_SLOT_FALSE_CODE_REGEX.replace(sanitized, " ")
        sanitized = PickupRulesRegistry.DISTANCE_OR_BUILDING_FALSE_CODE_REGEX.replace(sanitized, " ")
        sanitized = PickupRulesRegistry.DURATION_PRICE_QTY_FALSE_CODE_REGEX.replace(sanitized, " ")
        sanitized = DURATION_DAYS_REGEX.replace(sanitized, " ")
        sanitized = ADDRESS_HYPHEN_SUFFIX_REGEX.replace(sanitized, " ")
        sanitized = maskAddressPrefixedHyphenCodes(sanitized)
        sanitized = QUANTITY_REGEX.replace(sanitized, " ")

        val extractedCodes = linkedSetOf<String>()
        var stage = "未命中"
        var positiveRule = ""
        val contextScore = computeWeakContextScore(rawText)

        // Stage 2：显式标签层（高置信度）
        for (blockMatch in CONTEXTUAL_BLOCK_REGEX.findAll(sanitized)) {
            val blockText = blockMatch.groupValues[1].trim()
            val candidateTokens = blockText.split(MULTI_CODE_SPLIT_REGEX)
            for (rawToken in candidateTokens) {
                val cleaned = cleanCodeToken(rawToken)
                val upper = cleaned.uppercase()
                if (upper !in exactExcludedUpper && isValidPickupCodeToken(cleaned)) {
                    extractedCodes.add(upper)
                }
            }
        }
        if (extractedCodes.isNotEmpty()) {
            stage = "显式标签层"
            positiveRule = "显式取件码关键词提取"
        }

        // 显式复合区域码补充
        if (extractedCodes.isEmpty() && compositeCodes.isNotEmpty()) {
            extractedCodes.addAll(compositeCodes)
            stage = "显式标签层"
            positiveRule = "中文复合区域码识别"
        }

        // Stage 3：弱语境形态层（货架横杠码 / 拼多多亮灯尾号）
        if (extractedCodes.isEmpty()) {
            val allowWeakFallback = contextScore >= WEAK_CONTEXT_SCORE_THRESHOLD ||
                HYPHENATED_CODE_REGEX.containsMatchIn(sanitized)
            if (allowWeakFallback) {
                for (hyphenMatch in HYPHENATED_CODE_REGEX.findAll(sanitized)) {
                    val candidate = cleanCodeToken(hyphenMatch.value)
                    val upper = candidate.uppercase()
                    if (upper !in exactExcludedUpper && isValidPickupCodeToken(candidate)) {
                        extractedCodes.add(upper)
                    }
                }
                if (extractedCodes.isNotEmpty()) {
                    stage = "弱语境形态层"
                    positiveRule = "货架横杠码形态兜底（语境分 $contextScore）"
                }
            }
        }

        if (extractedCodes.isEmpty()) {
            for (inputMatch in SMART_LIGHT_INPUT_CODE_REGEX.findAll(sanitized)) {
                val candidate = cleanCodeToken(inputMatch.groupValues[1])
                val upper = candidate.uppercase()
                if (upper !in exactExcludedUpper && isValidPickupCodeToken(candidate)) {
                    extractedCodes.add(upper)
                }
            }
            if (extractedCodes.isNotEmpty()) {
                stage = "显式标签层"
                positiveRule = "服务站到店输入码识别"
            }
        }
        if (extractedCodes.isEmpty() && SMART_LIGHT_STATION_CONTEXT_REGEX.containsMatchIn(sanitizedBeforeTailMask)) {
            for (tailMatch in SMART_LIGHT_TAIL_CODE_REGEX.findAll(sanitizedBeforeTailMask)) {
                val candidate = cleanCodeToken(tailMatch.groupValues[1])
                val upper = candidate.uppercase()
                if (upper !in exactExcludedUpper && isValidPickupCodeToken(candidate)) {
                    extractedCodes.add(upper)
                }
            }
            if (extractedCodes.isNotEmpty()) {
                stage = "弱语境形态层"
                positiveRule = "拼多多亮灯取货尾号识别（语境分 $contextScore）"
            }
        }

        // 兜底：「凭快递单号后四/五/六位 xxxxx 查询取件信息」类无传统货架码短信（仅无常规取件码时触发，带清晰前缀）
        if (extractedCodes.isEmpty() && WAYBILL_TAIL_QUERY_CONTEXT_REGEX.containsMatchIn(rawText)) {
            for (tailQuery in WAYBILL_TAIL_QUERY_REGEX.findAll(sanitizedBeforeTailMask)) {
                val explicitDigitsWord = tailQuery.groupValues[1]
                val rawTail = cleanCodeToken(tailQuery.groupValues[2])
                val upperTail = rawTail.uppercase()
                if (rawTail.length !in 4..6) continue
                if (rawTail.count { it.isDigit() } < 2) continue
                if (upperTail in exactExcludedUpper) continue
                val digitCountLabel = when (explicitDigitsWord) {
                    "四", "4" -> 4
                    "五", "5" -> 5
                    "六", "6" -> 6
                    else -> rawTail.length
                }
                val formatted = "单号后${digitCountLabel}位 $upperTail"
                if (formatted.uppercase() !in exactExcludedUpper) {
                    extractedCodes.add(formatted)
                }
            }
            if (extractedCodes.isNotEmpty()) {
                stage = "显式标签层"
                positiveRule = "快递单号后位查询取件兜底识别"
            }
        }

        return CodeExtractionResult(
            codes = extractedCodes.toList(),
            stage = stage,
            positiveRule = positiveRule,
            contextScore = contextScore
        )
    }

    internal fun normalizeChineseCabinetNumbers(text: String): String {
        return CHINESE_CABINET_NUM_REGEX.replace(text) { m ->
            val digit = parseStationDigit(m.groupValues[1])
            if (digit > 0) "${digit}${m.groupValues[2]}" else m.value
        }
    }

    private fun cleanCodeToken(rawToken: String): String {
        return rawToken.trim().trim(
            ':', '：', '.', '。', ',', '，', '、', ';', '；',
            '-', '—', '–',
            '[', ']', '【', '】', '「', '」', '『', '』', '(', ')', '（', '）', '"', '“', '”', '\'', '‘', '’'
        )
    }

    private val MANUAL_PASTE_SINGLE_TIME_REGEX = Regex("""(?<!\d)\d{1,2}:\d{2}(?::\d{2})?(?!\d)""")
    private val MANUAL_PASTE_LANDLINE_REGEX = Regex("""(?<!\d)(?:0\d{2,3}-?\d{7,8}|[48]00-?\d{3}-?\d{4})(?!\d)""")
    private val MANUAL_PASTE_HYPHEN_ADDRESS_REGEX = Regex("""(?<![A-Za-z0-9-])\d{1,4}(?:-\d{1,4}){1,2}\s*(?:室|号室|号房|户|单元|栋|幢|号楼|楼|层|号门|号铺|号院)""")
    private val MANUAL_PASTE_ENGLISH_WORD_REGEX = Regex("""\b[A-Za-z]{2,}\b""")
    private val MANUAL_PASTE_CJK_REGEX = Regex("""[\u4E00-\u9FFF]""")

    private fun canRunLooseTokenFallback(sanitizedLine: String): Boolean {
        if (MANUAL_PASTE_CJK_REGEX.containsMatchIn(sanitizedLine)) {
            return false
        }
        val englishWords = MANUAL_PASTE_ENGLISH_WORD_REGEX.findAll(sanitizedLine)
            .map { it.value }
            .filterNot { token ->
                // 放行极短区域/货架字母前缀（如 "AB"）
                token.length <= 2 && token.all { it.isUpperCase() }
            }
            .toList()
        if (englishWords.size >= 2) {
            return false
        }
        val tokens = sanitizedLine.split(MULTI_CODE_SPLIT_REGEX)
            .map { cleanCodeToken(it) }
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return false
        return tokens.all { isValidManualLooseToken(it) }
    }

    private fun sanitizeNoiseForManualPaste(
        text: String,
        excludedCodeTokens: List<String>
    ): String {
        var sanitized = text
        for (excluded in excludedCodeTokens) {
            sanitized = maskLiteralSafely(sanitized, excluded)
        }
        sanitized = DATE_TIME_REGEX.replace(sanitized, " ")
        sanitized = TIME_RANGE_REGEX.replace(sanitized, " ")
        sanitized = MANUAL_PASTE_SINGLE_TIME_REGEX.replace(sanitized, " ")
        sanitized = DATE_REGEX.replace(sanitized, " ")
        sanitized = MANUAL_PASTE_LANDLINE_REGEX.replace(sanitized, " ")
        sanitized = PHONE_REGEX.replace(sanitized, " ")
        sanitized = MANUAL_PASTE_HYPHEN_ADDRESS_REGEX.replace(sanitized, " ")
        sanitized = PickupRulesRegistry.DISTANCE_OR_BUILDING_FALSE_CODE_REGEX.replace(sanitized, " ")
        return sanitized
    }

    private fun isValidManualLooseToken(token: String): Boolean {
        if (token.length !in 3..18) return false
        if (ISO_DATE_TOKEN_REGEX.matches(token)) return false
        if (token.length == 11 && token.startsWith("1") && token.all { it.isDigit() }) return false
        if (SINGLE_CODE_TOKEN_REGEX.matches(token) && token.count { it.isDigit() } >= 2) return true
        // 允许极短手动输入如 A-12 / A12
        return Regex("""^[A-Za-z]{1,3}-?\d{2,6}$""").matches(token)
    }

    private fun maskLiteralSafely(text: String, excluded: String): String {
        if (excluded.isEmpty()) return text
        val escaped = Regex.escape(excluded)
        val prefixBoundary = if (excluded.first().isLetterOrDigit()) "(?<![A-Za-z0-9-])" else ""
        val suffixBoundary = if (excluded.last().isLetterOrDigit()) "(?![A-Za-z0-9-])" else ""
        return Regex(prefixBoundary + escaped + suffixBoundary, RegexOption.IGNORE_CASE).replace(text, " ")
    }

    private fun maskAddressPrefixedHyphenCodes(text: String): String {
        return ADDRESS_HYPHEN_PREFIX_REGEX.replace(text) { match ->
            val whole = match.value
            val codeGroup = match.groups[1] ?: return@replace whole
            val relStart = codeGroup.range.first - match.range.first
            val relEnd = codeGroup.range.last - match.range.first + 1
            if (relStart in 0..whole.length && relEnd in relStart..whole.length) {
                whole.substring(0, relStart) + " " + whole.substring(relEnd)
            } else {
                whole
            }
        }
    }

    private fun normalizeFullWidthCodeChars(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val mapped = when (ch) {
                in '０'..'９' -> ('0'.code + (ch.code - '０'.code)).toChar()
                in 'Ａ'..'Ｚ' -> ('A'.code + (ch.code - 'Ａ'.code)).toChar()
                in 'ａ'..'ｚ' -> ('a'.code + (ch.code - 'ａ'.code)).toChar()
                '－', '—', '–', '−' -> '-'
                else -> ch
            }
            sb.append(mapped)
        }
        return sb.toString()
    }

    private fun isValidPickupCodeToken(token: String): Boolean {
        if (token.length < 4 || token.length > 18) return false
        if (!SINGLE_CODE_TOKEN_REGEX.matches(token)) return false
        val digitCount = token.count { it.isDigit() }
        if (digitCount < 2) return false
        if (token.length == 11 && token.startsWith("1") && token.all { it.isDigit() }) return false
        if (ISO_DATE_TOKEN_REGEX.matches(token)) return false
        return true
    }

    /**
     * 匹配快递房编号：优先匹配用户配置的识别规则关键词（按词长降序），再走内置号房正则（仅限已存在的快递房）
     */
    fun matchStation(
        text: String,
        stationRules: List<StationRule>
    ): Pair<Int, String> {
        val normalizedText = normalizeFullWidthCodeChars(text)
        val activeNumbers = stationRules.map { it.stationNumber }.toSet()

        val keywordPairs = stationRules
            .filter { it.stationNumber in 1..100 }
            .flatMap { rule ->
                rule.keywords
                    .map { normalizeFullWidthCodeChars(it.trim()) }
                    .filter { it.isNotEmpty() }
                    .map { kw -> kw to rule.stationNumber }
            }
            .sortedByDescending { it.first.length }

        for ((keyword, stationNum) in keywordPairs) {
            if (containsKeywordSafely(normalizedText, keyword)) {
                return stationNum to keyword
            }
        }

        for (regex in BUILTIN_STATION_REGEX_LIST) {
            val match = regex.find(normalizedText)
            if (match != null) {
                val numToken = match.groupValues[1]
                val parsedNum = parseStationDigit(numToken)
                val targetStation = stationRules.firstOrNull { it.badgeNumber == parsedNum }?.stationNumber
                    ?: parsedNum.takeIf { it in activeNumbers }
                if (targetStation != null) {
                    return targetStation to match.value
                }
            }
        }

        return 0 to ""
    }

    private fun containsKeywordSafely(text: String, keyword: String): Boolean {
        if (keyword.isEmpty()) return false
        val startsWithDigit = keyword.first().isDigit()
        val endsWithDigit = keyword.last().isDigit()
        val startsWithSmallChineseDigit = keyword.first() in "一二三四五六七八九"
        var startIndex = 0
        while (startIndex <= text.length - keyword.length) {
            val idx = text.indexOf(keyword, startIndex = startIndex, ignoreCase = true)
            if (idx < 0) return false
            val endIdx = idx + keyword.length
            val prefixOk = when {
                startsWithDigit -> idx == 0 || !text[idx - 1].isDigit()
                startsWithSmallChineseDigit -> idx == 0 || text[idx - 1] != '十'
                else -> true
            }
            val suffixOk = !endsWithDigit || endIdx >= text.length || !text[endIdx].isDigit()
            if (prefixOk && suffixOk) {
                return true
            }
            startIndex = idx + 1
        }
        return false
    }

    private fun parseStationDigit(token: String): Int {
        val trimmed = token.trim()
        trimmed.toIntOrNull()?.let { return it }
        return when (trimmed) {
            "一" -> 1
            "二" -> 2
            "三" -> 3
            "四" -> 4
            "五" -> 5
            "六" -> 6
            "七" -> 7
            "八" -> 8
            "九" -> 9
            "十" -> 10
            "十一" -> 11
            "十二" -> 12
            "十三" -> 13
            "十四" -> 14
            "十五" -> 15
            "十六" -> 16
            "十七" -> 17
            "十八" -> 18
            "十九" -> 19
            "二十" -> 20
            else -> 0
        }
    }

    /**
     * 提取明确的商品名称（统一经 ProductTitleCleaner 清洗）
     */
    fun extractProductName(fullText: String): String {
        for (pattern in PRODUCT_NAME_PATTERNS) {
            val match = pattern.find(fullText)
            if (match != null) {
                val rawCandidate = match.groupValues[1].trim()
                if (rawCandidate.length >= 2 && !rawCandidate.contains("取件码") && !rawCandidate.contains("提货码")) {
                    val cleaned = ProductTitleCleaner.clean(rawCandidate)
                    if (cleaned.length >= 2) {
                        return cleaned.take(30)
                    }
                }
            }
        }
        return ""
    }

    /**
     * 从短信文本中提取候选驿站位置关键词（供待分类归类、模拟测试与规则拆分使用）
     */
    fun suggestStationKeywords(rawText: String): List<String> {
        val text = normalizeFullWidthCodeChars(rawText.trim())
        if (text.isEmpty()) return emptyList()
        val extractedCodes = extractPickupCodes(text).map { it.uppercase() }.toSet()
        val candidates = linkedSetOf<String>()

        fun addCandidate(raw: String) {
            val cleaned = raw.trim().trim(
                '，', ',', '。', '.', '；', ';', '：', ':', '、', '！', '!',
                '【', '】', '（', '）', '(', ')', '「', '」', '"', '“', '”'
            )
            if (cleaned.length !in 2..16) return
            if (cleaned in SUGGEST_GENERIC_STOPWORDS) return
            if (cleaned.uppercase() in extractedCodes) return
            if (cleaned.all { it.isDigit() || it == '-' }) return
            if (PHONE_REGEX.matches(cleaned)) return
            candidates.add(cleaned)
        }

        for (match in SUGGEST_LOCATION_REGEX.findAll(text)) {
            val phrase = match.groupValues[1].trim()
            addCandidate(phrase)
            for (builtin in BUILTIN_STATION_REGEX_LIST) {
                builtin.find(phrase)?.value?.let { addCandidate(it) }
            }
        }
        for (builtin in BUILTIN_STATION_REGEX_LIST) {
            for (match in builtin.findAll(text)) {
                addCandidate(match.value)
            }
        }
        for (match in SUGGEST_BRACKET_SIGNATURE_REGEX.findAll(text)) {
            addCandidate(match.groupValues[1])
        }

        return candidates.take(4)
    }

    /**
     * 自动建站候选识别：提取不在已有规则中的明确新驿站/快递柜名称（拒绝纯泛化词）。
     */
    fun extractNewStationCandidate(
        rawText: String,
        existingRules: List<StationRule>
    ): NewStationCandidate? {
        val text = normalizeFullWidthCodeChars(rawText.trim())
        if (text.length < 6) return null
        val existingLower = existingRules
            .flatMap { listOf(it.displayName) + it.keywords }
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toSet()

        val candidates = linkedSetOf<String>()
        for (match in SUGGEST_LOCATION_REGEX.findAll(text)) {
            candidates.add(match.groupValues[1].trim())
        }
        for (match in SUGGEST_BRACKET_SIGNATURE_REGEX.findAll(text)) {
            val sig = match.groupValues[1].trim()
            if (AUTO_STATION_VALID_SUFFIX_REGEX.containsMatchIn(sig)) {
                candidates.add(sig)
            }
        }

        val chosen = candidates.firstOrNull { raw ->
            val cleaned = raw.trim('，', ',', '。', '.', '：', ':', '（', '）', '(', ')', ' ')
            cleaned.length in 3..14 &&
                cleaned !in SUGGEST_GENERIC_STOPWORDS &&
                cleaned !in AUTO_STATION_GENERIC_ONLY &&
                AUTO_STATION_VALID_SUFFIX_REGEX.containsMatchIn(cleaned) &&
                cleaned.lowercase() !in existingLower &&
                !cleaned.all { it.isDigit() || it == '-' }
        }?.trim('，', ',', '。', '.', '：', ':', '（', '）', '(', ')', ' ') ?: return null

        return NewStationCandidate(
            displayName = chosen,
            keywords = listOf(chosen)
        )
    }

    /**
     * 供「误合并快递房手动规则拆分」使用：从同一分组内已有包裹原文中提取差异化位置片段，排除已有宽泛关键词。
     */
    fun extractSplitKeywordCandidates(
        rawMessages: List<String>,
        existingKeywords: List<String>
    ): List<String> {
        val existingSet = existingKeywords.map { it.trim().lowercase() }.toSet()
        val freq = linkedMapOf<String, Int>()
        for (msg in rawMessages) {
            if (msg.isBlank()) continue
            val suggestions = suggestStationKeywords(msg)
            for (kw in suggestions) {
                val lower = kw.lowercase()
                if (lower in existingSet) continue
                if (kw in SUGGEST_GENERIC_STOPWORDS) continue
                freq[kw] = (freq[kw] ?: 0) + 1
            }
        }
        return freq.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenByDescending { it.key.length })
            .map { it.key }
            .take(10)
    }

    /**
     * 只读识别规则模拟测试（三段流水线可解释输出）
     */
    fun diagnose(
        rawText: String,
        stationRules: List<StationRule>,
        excludedCodeTokens: List<String> = emptyList()
    ): RuleTestDiagnostic {
        val text = rawText.trim()
        if (text.isEmpty()) {
            return RuleTestDiagnostic(
                status = ParseDiagnoseStatus.EMPTY_INPUT,
                pipelineStage = "等待输入",
                reasonText = "粘贴或输入一条短信，实时查看识别依据与归类结果"
            )
        }
        if (text.length < 6) {
            return RuleTestDiagnostic(
                status = ParseDiagnoseStatus.TOO_SHORT,
                pipelineStage = "负向硬拦截",
                blockedNegativeRule = "长度不足（< 6 字）",
                reasonText = "文本过短（至少需要 6 个字符）"
            )
        }

        val neg = checkNegativeFilter(text)
        if (neg.blocked) {
            return RuleTestDiagnostic(
                status = neg.status,
                pipelineStage = "负向硬拦截",
                blockedNegativeRule = neg.blockedRule,
                reasonText = neg.reason
            )
        }

        val contextScore = computeWeakContextScore(text)
        if (STRONG_PICKUP_KEYWORDS.none { text.contains(it, ignoreCase = true) }) {
            return RuleTestDiagnostic(
                status = ParseDiagnoseStatus.MISSING_PICKUP_KEYWORD,
                pipelineStage = "弱语境校验",
                blockedNegativeRule = "缺少快递/取件特征词",
                contextScore = contextScore,
                reasonText = "未包含取件码、驿站、快递、号房等强特征词"
            )
        }

        val combinedExclusions = buildEffectiveExclusions(stationRules, excludedCodeTokens)
        val extraction = extractPickupCodesWithTrace(text, combinedExclusions)
        if (extraction.codes.isEmpty()) {
            return RuleTestDiagnostic(
                status = ParseDiagnoseStatus.NO_CODE_FOUND,
                pipelineStage = "码值提取",
                blockedNegativeRule = "未提取到合法取件码",
                contextScore = extraction.contextScore,
                reasonText = "已通过特征词校验，但未提取到合法取件码格式"
            )
        }

        val normalizedText = normalizeFullWidthCodeChars(text)
        val activeNumbers = stationRules.map { it.stationNumber }.toSet()
        val rulesByNum = stationRules.associateBy { it.stationNumber }

        val customHit = stationRules
            .filter { it.stationNumber in 1..100 }
            .flatMap { rule ->
                rule.keywords
                    .map { normalizeFullWidthCodeChars(it.trim()) }
                    .filter { it.isNotEmpty() }
                    .map { kw -> kw to rule.stationNumber }
            }
            .sortedByDescending { it.first.length }
            .firstOrNull { (keyword, _) -> containsKeywordSafely(normalizedText, keyword) }

        var stationNumber = 0
        var matchedKeyword = ""
        var matchedByBuiltin = false

        if (customHit != null) {
            stationNumber = customHit.second
            matchedKeyword = customHit.first
        } else {
            for (regex in BUILTIN_STATION_REGEX_LIST) {
                val match = regex.find(normalizedText)
                if (match != null) {
                    val parsedNum = parseStationDigit(match.groupValues[1])
                    val targetStation = stationRules.firstOrNull { it.badgeNumber == parsedNum }?.stationNumber
                        ?: parsedNum.takeIf { it in activeNumbers }
                    if (targetStation != null) {
                        stationNumber = targetStation
                        matchedKeyword = match.value
                        matchedByBuiltin = true
                        break
                    }
                }
            }
        }

        val stationDisplayName = if (stationNumber > 0) {
            rulesByNum[stationNumber]?.displayName ?: "${stationNumber}号快递房"
        } else {
            "待分类快递房"
        }
        val productName = extractProductName(text)
        val suggested = if (stationNumber == 0) suggestStationKeywords(text) else emptyList()
        val detectedNewStation = if (stationNumber == 0) {
            extractNewStationCandidate(text, stationRules)?.displayName.orEmpty()
        } else {
            ""
        }
        val stationReason = when {
            stationNumber > 0 && !matchedByBuiltin ->
                "命中「$stationDisplayName」关键词「$matchedKeyword」"
            stationNumber > 0 && matchedByBuiltin ->
                "命中「$stationDisplayName」内置号房规则「$matchedKeyword」"
            detectedNewStation.isNotEmpty() ->
                "未命中已有规则，开启自动建站时将新建「$detectedNewStation」"
            else ->
                "未命中任何关键词，将归入「待分类快递房」"
        }

        return RuleTestDiagnostic(
            status = ParseDiagnoseStatus.MATCHED,
            codes = extraction.codes,
            stationNumber = stationNumber,
            stationDisplayName = stationDisplayName,
            matchedKeyword = matchedKeyword,
            matchedByBuiltinRegex = matchedByBuiltin,
            productName = productName,
            suggestedKeywords = suggested,
            reasonText = "${extraction.stage}（${extraction.positiveRule}）· $stationReason",
            pipelineStage = extraction.stage,
            matchedPositiveRule = extraction.positiveRule,
            contextScore = extraction.contextScore,
            detectedNewStationName = detectedNewStation
        )
    }
}
