package io.github.mashirojkb.pickupcode.data.photo

/** 从待取代取列表归一化出的找件目标 */
data class PhotoFindTarget(
    val code: String,
    val tail: String,
    val shelfPrefix: String,
    val itemId: Long,
    val productName: String = ""
)

/** 单条命中：坐标基于原图像素 */
data class PhotoFindHit(
    val target: PhotoFindTarget,
    val photoIndex: Int,
    val box: List<Float>,
    val ocrText: String,
    val confidence: Float,
    val channel: String,
    val stage: String,
    val prefixConflict: Boolean = false
)

data class PhotoFindReport(
    val hits: List<PhotoFindHit>,
    val missing: List<PhotoFindTarget>,
    val elapsedMillis: Long
)

/**
 * 照片找件的纯文本层：只从 OCR 原文中读取字面存在的码，
 * 不切分连续数字、不插入横杠、不纠错。
 */
object PhotoFindTextUtil {

    data class LiteralCode(
        val full: String?,
        val tail: String,
        val raw: String
    )

    private val TAIL = Regex("""(?<![0-9A-Za-z])(\d{4})(?![0-9A-Za-z])""")
    private val FULL = Regex(
        """(?<![0-9A-Za-z])([0-9A-Za-z]{1,3})[-—–]([0-9]{1,2})[-—–](\d{3,5})(?![0-9A-Za-z])"""
    )
    /** 片区拍照的「最后一组大号数字」：3/4/5 位独立数字，6 位及以上连续数字不切分 */
    private val LARGE_DIGIT = Regex("""(?<![0-9A-Za-z])(\d{3,5})(?![0-9A-Za-z])""")
    private const val MAX_TAIL_CANDIDATES = 2

    fun normalizeAscii(input: String): String = buildString(input.length) {
        for (ch in input) {
            append(
                when (ch) {
                    in '０'..'９' -> ('0'.code + ch.code - '０'.code).toChar()
                    in 'Ａ'..'Ｚ' -> ('A'.code + ch.code - 'Ａ'.code).toChar()
                    in 'ａ'..'ｚ' -> ('a'.code + ch.code - 'ａ'.code).toChar()
                    '－', '—', '–' -> '-'
                    else -> ch
                }
            )
        }
    }

    fun literalCodes(text: String): List<LiteralCode> {
        val compact = normalizeAscii(text).replace(" ", "")
        val out = mutableListOf<LiteralCode>()
        val fullRanges = mutableListOf<IntRange>()
        for (m in FULL.findAll(compact)) {
            fullRanges += m.range
            val full = "${m.groupValues[1]}-${m.groupValues[2]}-${m.groupValues[3]}".uppercase()
            out += LiteralCode(full = full, tail = m.groupValues[3], raw = m.value)
        }
        for (m in TAIL.findAll(compact)) {
            // 已作为完整三段码一部分的尾段不重复计数
            if (fullRanges.any { m.range.first in it && m.range.last in it }) continue
            out += LiteralCode(full = null, tail = m.groupValues[1], raw = m.value)
        }
        return out
    }

    /**
     * 片区拍照匹配范围：只读取末尾「大号数字」——即 OCR 原文中最后一组独立数字，
     * 位数可为 3 / 4 / 5 位（不限死 4 位）。
     *
     * 关键约束：必须在保留空格的原文上匹配，不能先 replace(" ", "")，
     * 否则像 "0 9675" 会被拼成 "09675"，导致 9675 的左侧边界失效而漏检。
     * 末组优先；长面单行偶尔在真实大号尾码后面混入小号噪声数字
     * （实测 "0 9675 1125 ..."），因此仅当末组不是目标时回退倒数第二组，
     * 最多取最后两组，避免整行所有数字都参与匹配。
     * 6 位及以上连续数字因两侧边界约束整体不匹配，绝不主动切分。
     */
    fun lastLargeTails(text: String): List<String> =
        LARGE_DIGIT.findAll(normalizeAscii(text))
            .map { it.groupValues[1] }
            .toList()
            .takeLast(MAX_TAIL_CANDIDATES)
            .asReversed()

    fun firstFullPrefix(text: String): String? {
        val m = FULL.find(normalizeAscii(text).replace(" ", "")) ?: return null
        return "${m.groupValues[1]}-${m.groupValues[2]}".uppercase()
    }

    fun normalizeTargets(entries: List<Pair<Long, String>>): List<PhotoFindTarget> =
        entries.mapNotNull { (id, raw) ->
            val code = normalizeAscii(raw.trim()).uppercase()
            val full = FULL.find(code)
            val tail = full?.groupValues?.get(3)
                ?: LARGE_DIGIT.findAll(code).lastOrNull()?.groupValues?.get(1)
                ?: return@mapNotNull null
            val prefix = full?.let { "${it.groupValues[1]}-${it.groupValues[2]}".uppercase() }.orEmpty()
            PhotoFindTarget(code = code, tail = tail, shelfPrefix = prefix, itemId = id)
        }.distinctBy { it.tail }
}
