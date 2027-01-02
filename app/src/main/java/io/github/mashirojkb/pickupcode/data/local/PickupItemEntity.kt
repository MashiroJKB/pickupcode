package io.github.mashirojkb.pickupcode.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 取件码本地数据库实体
 */
@Entity(
    tableName = "pickup_items",
    indices = [
        Index(value = ["code", "station_number", "created_at"]),
        Index(value = ["is_picked_up", "created_at"]),
        Index(value = ["normalized_code", "created_at"]),
        Index(value = ["source_fingerprint"])
    ]
)
data class PickupItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,

    @ColumnInfo(name = "code")
    val code: String,

    /** 规范化大写去空白取件码（用于等值索引查找，消除 UPPER(code) 全表扫描） */
    @ColumnInfo(name = "normalized_code", defaultValue = "")
    val normalizedCode: String = code.trim().uppercase(),

    /** 1~100 代表自定义快递房编号；0 代表 ？待分类 */
    @ColumnInfo(name = "station_number")
    val stationNumber: Int = 0,

    /** 原始识别到的驿站/快递房文本 */
    @ColumnInfo(name = "station_raw_name")
    val stationRawName: String = "",

    /** 独立存储的二级位置（柜体/货架/分区等），避免写回 raw_message 破坏去重 */
    @ColumnInfo(name = "sub_location", defaultValue = "")
    val subLocation: String = "",

    /** 预留字段（已不再展示快递品牌别名） */
    @ColumnInfo(name = "express_company")
    val expressCompany: String = "",

    /** 商品名称（用户点击备注或从短信中提取） */
    @ColumnInfo(name = "product_name")
    val productName: String = "",

    /** 是否由用户手动编辑过商品名称 */
    @ColumnInfo(name = "is_custom_remark")
    val isCustomRemark: Boolean = false,

    /** 原始短信全文（点击卡片右侧竖点按钮弹窗核对） */
    @ColumnInfo(name = "raw_message")
    val rawMessage: String,

    /** 消息来源："SMS" | "NOTIFICATION" | "MANUAL" */
    @ColumnInfo(name = "source")
    val source: String = SOURCE_SMS,

    /** 短信发送方号码 */
    @ColumnInfo(name = "sender_or_package")
    val senderOrPackage: String = "",

    /** 首次识别入库时的不可变原始取件码（用户修改取件码后仍可追踪来源） */
    @ColumnInfo(name = "original_code", defaultValue = "")
    val originalCode: String = "",

    /** 不可变来源消息指纹（SHA-256 截断 32 位，用于防改码/合并/删历史后重扫复活） */
    @ColumnInfo(name = "source_fingerprint", defaultValue = "")
    val sourceFingerprint: String = "",

    /** 是否已确认取件（已取件记录永久保存在本地历史包裹中，自动扫描短信时跳过已取记录） */
    @ColumnInfo(name = "is_picked_up")
    val isPickedUp: Boolean = false,

    /** 确认已取件的时间戳 */
    @ColumnInfo(name = "picked_up_at")
    val pickedUpAt: Long? = null,

    /** 是否为全量历史扫描按 7 天规则推定归档（区别于用户手动/自动核销） */
    @ColumnInfo(name = "is_auto_archived", defaultValue = "0")
    val isAutoArchived: Boolean = false,

    /** 记录创建/短信接收时间戳 */
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),

    /** 最后更新时间戳（默认与 createdAt 一致，避免历史测试/新建记录出现 updatedAt 远超 createdAt 的时间漂移） */
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = createdAt
) {
    companion object {
        const val SOURCE_SMS = "SMS"
        const val SOURCE_NOTIFICATION = "NOTIFICATION"
        const val SOURCE_MANUAL = "MANUAL"
        const val SOURCE_CLIPBOARD = "CLIPBOARD"
        const val STATION_MANUAL_LOCK_TAG = "[MANUAL_STATION]"
        const val STATION_PENDING_CONFLICT_TAG = "[PENDING_STATION_CONFLICT]"
        const val STATION_PENDING_MISSING_RULE_TAG = "[PENDING_MISSING_RULE]"

        fun isPendingStationConflict(item: PickupItemEntity): Boolean =
            item.senderOrPackage.contains(STATION_PENDING_CONFLICT_TAG) ||
                item.stationRawName.contains(STATION_PENDING_CONFLICT_TAG)

        fun isPendingMissingRule(item: PickupItemEntity): Boolean =
            item.senderOrPackage.contains(STATION_PENDING_MISSING_RULE_TAG) ||
                item.stationRawName.contains(STATION_PENDING_MISSING_RULE_TAG)

        fun hasPendingStationConfirmation(item: PickupItemEntity): Boolean =
            isPendingStationConflict(item) || isPendingMissingRule(item)

        fun hasPendingStationConfirmation(stationRawName: String): Boolean =
            stationRawName.contains(STATION_PENDING_CONFLICT_TAG) ||
                stationRawName.contains(STATION_PENDING_MISSING_RULE_TAG)

        fun stripInternalStationTags(text: String): String =
            text
                .replace(STATION_MANUAL_LOCK_TAG, "")
                .replace(STATION_PENDING_CONFLICT_TAG, "")
                .replace(STATION_PENDING_MISSING_RULE_TAG, "")
                .trim()

        fun encodePendingStationSender(senderOrPackage: String, tag: String): String {
            val clean = stripInternalStationTags(senderOrPackage)
            return if (clean.isEmpty()) tag else "$clean|$tag"
        }

        private sealed interface NaturalSortToken : Comparable<NaturalSortToken> {
            val typeRank: Int

            data class Number(val normalizedDigits: String) : NaturalSortToken {
                override val typeRank: Int = 0
                override fun compareTo(other: NaturalSortToken): Int {
                    if (other !is Number) return typeRank.compareTo(other.typeRank)
                    val lenCmp = normalizedDigits.length.compareTo(other.normalizedDigits.length)
                    if (lenCmp != 0) return lenCmp
                    return normalizedDigits.compareTo(other.normalizedDigits)
                }
            }

            data class Letter(val upperText: String) : NaturalSortToken {
                override val typeRank: Int = 1
                override fun compareTo(other: NaturalSortToken): Int {
                    if (other !is Letter) return typeRank.compareTo(other.typeRank)
                    return upperText.compareTo(other.upperText)
                }
            }

            data class Other(val text: String) : NaturalSortToken {
                override val typeRank: Int = 2
                override fun compareTo(other: NaturalSortToken): Int {
                    if (other !is Other) return typeRank.compareTo(other.typeRank)
                    return text.compareTo(other.text)
                }
            }
        }

        private fun normalizeAsciiForSort(ch: Char): Char = when (ch) {
            in '０'..'９' -> ('0'.code + (ch.code - '０'.code)).toChar()
            in 'Ａ'..'Ｚ' -> ('A'.code + (ch.code - 'Ａ'.code)).toChar()
            in 'ａ'..'ｚ' -> ('a'.code + (ch.code - 'ａ'.code)).toChar()
            else -> ch
        }

        private fun isCodeSortSeparator(ch: Char): Boolean =
            ch.isWhitespace() || ch == '-' || ch == '_' || ch == '.' || ch == '/' ||
                ch == '—' || ch == '–' || ch == '·' || ch == '－'

        private fun tokenizeCodeForSort(code: String): List<NaturalSortToken> {
            val tokens = ArrayList<NaturalSortToken>()
            var index = 0
            val length = code.length
            while (index < length) {
                val ch = normalizeAsciiForSort(code[index])
                if (isCodeSortSeparator(ch)) {
                    index++
                    continue
                }
                when {
                    ch in '0'..'9' -> {
                        val sb = StringBuilder()
                        while (index < length) {
                            val c = normalizeAsciiForSort(code[index])
                            if (c !in '0'..'9') break
                            sb.append(c)
                            index++
                        }
                        val normalized = sb.toString().trimStart('0').ifEmpty { "0" }
                        tokens.add(NaturalSortToken.Number(normalized))
                    }
                    ch in 'A'..'Z' || ch in 'a'..'z' -> {
                        val sb = StringBuilder()
                        while (index < length) {
                            val c = normalizeAsciiForSort(code[index])
                            if (c !in 'A'..'Z' && c !in 'a'..'z') break
                            sb.append(c.uppercaseChar())
                            index++
                        }
                        tokens.add(NaturalSortToken.Letter(sb.toString()))
                    }
                    else -> {
                        val sb = StringBuilder()
                        while (index < length) {
                            val c = normalizeAsciiForSort(code[index])
                            if (isCodeSortSeparator(c) || c in '0'..'9' || c in 'A'..'Z' || c in 'a'..'z') {
                                break
                            }
                            sb.append(c)
                            index++
                        }
                        tokens.add(NaturalSortToken.Other(sb.toString()))
                    }
                }
            }
            return tokens
        }

        fun compareCodesNaturally(codeA: String, codeB: String): Int {
            val tokensA = tokenizeCodeForSort(codeA)
            val tokensB = tokenizeCodeForSort(codeB)
            val minSize = minOf(tokensA.size, tokensB.size)
            for (i in 0 until minSize) {
                val cmp = tokensA[i].compareTo(tokensB[i])
                if (cmp != 0) return cmp
            }
            if (tokensA.size != tokensB.size) {
                return tokensA.size.compareTo(tokensB.size)
            }
            val ignoreCaseCmp = codeA.compareTo(codeB, ignoreCase = true)
            if (ignoreCaseCmp != 0) return ignoreCaseCmp
            return codeA.compareTo(codeB)
        }

        val NaturalCodeComparator: Comparator<PickupItemEntity> = Comparator { a, b ->
            compareCodesNaturally(a.code, b.code)
        }

        val ArrivalTimeComparator: Comparator<PickupItemEntity> =
            compareByDescending<PickupItemEntity> { it.createdAt }
                .thenByDescending { it.id }

        fun sortItems(
            items: List<PickupItemEntity>,
            sortMode: PickupSortMode
        ): List<PickupItemEntity> {
            if (items.size <= 1) return items
            return when (sortMode) {
                PickupSortMode.NAME_ASC -> items.sortedWith(NaturalCodeComparator)
                PickupSortMode.ARRIVAL_TIME -> items.sortedWith(ArrivalTimeComparator)
            }
        }

        fun stationCircleSymbolFor(number: Int): String = when (number) {
            in 1..20 -> (0x2460 + number - 1).toChar().toString() // ① ~ ⑳
            in 21..100 -> "#$number"
            else -> "？"
        }
    }
}
