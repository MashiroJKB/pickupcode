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

        // 超过 7 天回扫窗口后留足余量（14 天）自动清理，避免长期膨胀
        const val DEFAULT_TTL_MILLIS = 14L * 24L * 60L * 60L * 1000L

        fun normalizeCode(code: String): String = code.trim().uppercase()

        fun computeParcelSourceFingerprint(
            rawMessage: String,
            createdAt: Long,
            originalCode: String
        ): String {
            val cleanRaw = SubLocationExtractor.stripManualSubLocationTag(rawMessage).trim()
            val normCode = normalizeCode(originalCode)
            if (cleanRaw.isEmpty() || normCode.isEmpty() || createdAt <= 0L) return ""
            return sha256Hex32("parcel|v1|$createdAt|$normCode|$cleanRaw")
        }

        fun computeDoneSignalFingerprint(
            rawMessage: String,
            messageTimestamp: Long
        ): String {
            val cleanRaw = rawMessage.trim()
            if (cleanRaw.isEmpty() || messageTimestamp <= 0L) return ""
            return sha256Hex32("done|v1|$messageTimestamp|$cleanRaw")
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
