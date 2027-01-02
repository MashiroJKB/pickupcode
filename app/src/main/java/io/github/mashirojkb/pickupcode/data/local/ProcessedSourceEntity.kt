package io.github.mashirojkb.pickupcode.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor
import java.security.MessageDigest

/**
 * 轻量化已处理来源墓碑表：
 * - 仅保存不可逆 SHA-256 指纹与过期时间戳，绝不额外保留短信正文；
 * - [KIND_DISMISSED_PARCEL]：记录已删除/已清空历史的短信或通知包裹指纹，阻止 7 天内回扫时重新复活；
 *   指纹包含 originalCode，同一条短信含多码时互不干扰，且驿站复用同码的新短信（时间戳不同）可正常入库；
 * - [KIND_DONE_SIGNAL]：记录已触发过自动核销的签收消息指纹，避免重复投递或用户手动撤销后再次误核销。
 */
@Entity(
    tableName = "processed_sources",
    indices = [
        Index(value = ["expires_at"]),
        Index(value = ["kind", "expires_at"])
    ]
)
data class ProcessedSourceEntity(
    @PrimaryKey
    @ColumnInfo(name = "fingerprint")
    val fingerprint: String,

    @ColumnInfo(name = "kind")
    val kind: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "expires_at")
    val expiresAt: Long
) {
    companion object {
        const val KIND_DISMISSED_PARCEL = "DISMISSED_PARCEL"
        const val KIND_DONE_SIGNAL = "DONE_SIGNAL"
        const val KIND_DONE_SIGNAL_AMBIGUOUS = "DONE_SIGNAL_AMBIGUOUS"
        const val KIND_DONE_SIGNAL_CHANNEL = "DONE_SIGNAL_CHANNEL"

        // 短期签收防重墓碑保留 14 天后自动清理，避免长期膨胀
        const val DEFAULT_TTL_MILLIS = 14L * 24L * 60L * 60L * 1000L

        // 用户主动删除/清空的历史与待取件排除墓碑采用长期有效期，避免全量扫描在 15 天后重新导回已删记录
        // 仅当用户显式勾选「重新导入已删除/清空的记录」时跳过并清除对应墓碑
        const val DISMISSED_PARCEL_PERMANENT_EXPIRES_AT = Long.MAX_VALUE / 2L

        // 短信广播（发件时间）与收件箱扫描（入库时间）的跨渠道关联时间窗（10 分钟）：
        // 既避免撤销后因双渠道时间戳相差数秒被再次误核销，又保留未来同码新包裹正常使用。
        const val DONE_SIGNAL_CROSS_CHANNEL_WINDOW_MILLIS = 10L * 60L * 1000L

        private val WHITESPACE_COLLAPSE_REGEX = Regex("""\s+""")

        fun normalizeCode(code: String): String = code.trim().uppercase()

        fun normalizeDoneMessageBody(rawMessage: String): String =
            rawMessage.trim().replace(WHITESPACE_COLLAPSE_REGEX, " ")

        fun computeParcelSourceFingerprint(
            rawMessage: String,
            createdAt: Long,
            originalCode: String,
            segmentDiscriminator: String = ""
        ): String {
            val cleanRaw = SubLocationExtractor.stripManualSubLocationTag(rawMessage).trim()
            val normCode = normalizeCode(originalCode)
            if (cleanRaw.isEmpty() || normCode.isEmpty() || createdAt <= 0L) return ""
            val cleanDisc = segmentDiscriminator.trim()
            if (cleanDisc.isEmpty()) {
                return sha256Hex32("parcel|v1|$createdAt|$normCode|$cleanRaw")
            }
            return sha256Hex32("parcel|v2|$createdAt|$normCode|$cleanDisc|$cleanRaw")
        }

        fun computeDoneSignalFingerprint(
            rawMessage: String,
            messageTimestamp: Long
        ): String {
            val cleanRaw = rawMessage.trim()
            if (cleanRaw.isEmpty() || messageTimestamp <= 0L) return ""
            return sha256Hex32("done|v1|$messageTimestamp|$cleanRaw")
        }

        /**
         * 按「签收事件 + 单个规范取件码」生成隔离指纹，用于精准区分单条多码签收中
         * 各个取件码的处理结果（已核销 / 跨房歧义封存 / 尚未到件）。
         */
        fun computeDoneSignalCodeFingerprint(
            rawMessage: String,
            messageTimestamp: Long,
            code: String
        ): String {
            val cleanRaw = normalizeDoneMessageBody(rawMessage)
            val normCode = normalizeCode(code)
            if (cleanRaw.isEmpty() || normCode.isEmpty() || messageTimestamp <= 0L) return ""
            return sha256Hex32("done_code|v2|$messageTimestamp|$normCode|$cleanRaw")
        }

        /**
         * 跨渠道（短信广播 vs 收件箱扫描）关联指纹：不含精确毫秒时间戳，
         * 配合 [DONE_SIGNAL_CROSS_CHANNEL_WINDOW_MILLIS] 防止同文签收因双渠道时间差几秒重复核销。
         */
        fun computeDoneSignalChannelFingerprint(
            rawMessage: String,
            code: String
        ): String {
            val cleanRaw = normalizeDoneMessageBody(rawMessage)
            val normCode = normalizeCode(code)
            if (cleanRaw.isEmpty() || normCode.isEmpty()) return ""
            return sha256Hex32("done_chan|v2|$normCode|$cleanRaw")
        }

        private fun sha256Hex32(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(input.toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(32)
            for (i in 0 until 16) {
                val b = digest[i].toInt() and 0xFF
                sb.append(HEX_CHARS[b ushr 4])
                sb.append(HEX_CHARS[b and 0x0F])
            }
            return sb.toString()
        }

        private val HEX_CHARS = charArrayOf(
            '0', '1', '2', '3', '4', '5', '6', '7',
            '8', '9', 'a', 'b', 'c', 'd', 'e', 'f'
        )
    }
}
