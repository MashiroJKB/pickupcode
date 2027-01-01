package io.github.mashirojkb.pickupcode.data.local

import android.content.Context
import io.github.mashirojkb.pickupcode.data.parser.PickupRulesRegistry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * 单条本机留存的疑似快递历史通知记录（100% 纯离线私有存储，不上传、不随备份导出无关隐私）
 */
data class NotificationHistoryRecord(
    val id: String,
    val packageName: String,
    val appLabel: String,
    val text: String,
    val postTime: Long,
    val extractedCodes: List<String> = emptyList(),
    val firstPostTime: Long = postTime
)

/**
 * 疑似快递/含数字历史通知的纯离线轻量存储：
 * - 仅留存近 7 天内最多 300 条疑似快递通知，自动过滤验证码、银行账单与普通闲聊；
 * - 原子写盘（tmp -> rename），与 Room 数据库解耦、零 Schema 迁移风险，随时支持一键清空。
 */
object NotificationHistoryStore {

    private const val FILE_NAME = "notification_history_v1.json"
    internal const val MAX_RECORDS = 300
    internal const val RETENTION_MILLIS = 7L * 24L * 60L * 60L * 1000L
    private const val DEDUP_WINDOW_MILLIS = 5L * 60L * 1000L
    private const val MAX_TEXT_LENGTH = 800

    private val lock = Any()
    @Volatile
    private var loaded = false
    private val _recordsFlow = MutableStateFlow<List<NotificationHistoryRecord>>(emptyList())
    val recordsFlow: StateFlow<List<NotificationHistoryRecord>> = _recordsFlow.asStateFlow()

    private val DONE_HINTS = listOf("已取", "已签收", "取件成功", "已取出", "已出库")

    private val FINANCIAL_AND_AUTH_REJECT_KEYWORDS = listOf(
        "储蓄卡", "借记卡", "银行卡", "消费人民币", "消费了", "支出人民币", "刷卡消费",
        "扣款", "扣费", "到账", "收款", "入账", "转入", "转出", "转账",
        "余额", "可用余额", "账户余额", "支付宝到账", "微信支付", "微信收款", "收钱码",
        "付款成功", "支付成功", "账单金额", "还款日",
        "提现", "充值成功", "花呗", "借呗", "白条", "微粒贷",
        "新私信", "条私信", "条新消息", "赞了你", "回复了你", "关注了你", "评论了你", "@了你"
    )

    private val SOCIAL_OR_FINANCE_PHRASE_REJECT_REGEX = Regex(
        """(?:新增(?:了)?\s*\d+\s*位?粉丝|粉丝(?:关注|数|突破|增长)|正在直播|主播开播了|开播了|进入了?直播间|给你点了?\s*\d*\s*个?赞|收获了?\s*\d+\s*个?赞|分期还款|账单分期|基金收益|股票涨跌)"""
    )

    internal val ENGLISH_OTP_AUTH_REGEX = Regex(
        """\b(?:verification\s+code|verify\s+code|security\s+code|auth(?:entication)?\s+code|login\s+code|passcode|one[- ]?time\s+(?:password|code|passcode)|otp|2fa|mfa)\b""",
        RegexOption.IGNORE_CASE
    )

    private val AUTH_CONFLICT_WITH_LOCKER_KEYWORDS = listOf(
        "登录", "注册", "支付", "交易", "修改", "变更", "更换", "换绑", "绑定", "解绑",
        "注销", "找回", "实名", "授权", "手机号", "手机号码", "账号", "账户",
        "请勿泄露", "切勿泄露", "不要告诉", "切勿告知", "谨防诈骗",
        "密码", "安全码", "身份验证",
        "银行", "储蓄卡", "借记卡", "信用卡", "余额", "消费", "收款", "到账", "转账"
    )

    private val LOCKER_DEVICE_KEYWORDS = listOf(
        "丰巢", "速递易", "中邮速递易", "快递柜", "智能柜", "自提柜", "开柜", "开箱"
    )

    private val LOCKER_ACTION_KEYWORDS = listOf(
        "已存入", "已投入", "已投递", "已放入", "已放至", "已存放", "已到", "待取", "开柜", "开箱", "请凭", "凭"
    )

    private val RELIABLE_DONE_CONTEXT_KEYWORDS = listOf(
        "包裹", "快件", "快递", "驿站", "快递柜", "智能柜", "自提柜", "代收点",
        "快递房", "快递超市", "服务点", "服务站", "货架", "丰巢", "菜鸟", "兔喜",
        "顺丰", "取件码", "取货码", "提货码", "自提码", "开柜码", "开箱码"
    )

    private val EXPLICIT_ARRIVAL_ACTION_KEYWORDS = (
        PickupRulesRegistry.EXPLICIT_CODE_LABEL_KEYWORDS +
            PickupRulesRegistry.ARRIVAL_ACTION_KEYWORDS +
            listOf("已入站", "已到站", "已到达", "已存", "已放入", "已放至")
        ).distinct()

    private val EXPLICIT_LOCATION_OR_LOCKER_KEYWORDS = (
        PickupRulesRegistry.LOCATION_UNIT_KEYWORDS.filterNot { it == "快递" } +
            listOf(
                "菜鸟驿站", "丰巢", "兔喜", "速递易", "中邮速递易", "妈妈驿站",
                "小兵驿站", "近邻宝", "熊猫快收", "驿收发", "蓝店", "多多代收",
                "拼多多驿站", "顺丰柜", "快递超市"
            )
        ).distinct()

    private val FINANCIAL_AMOUNT_REGEX = Regex("""(?:\d+(?:\.\d+)?\s*元|[¥￥]\s*\d+(?:\.\d+)?)""")

    @Volatile
    internal var diskWriteCountForTest: Int = 0

    internal fun resetMemoryCacheForTest() {
        synchronized(lock) {
            _recordsFlow.value = emptyList()
            loaded = false
            diskWriteCountForTest = 0
        }
    }

    /**
     * 严格判定是否为明确快递柜开柜/取件验证码：
     * - 任何账号/手机号修改、绑定、登录、支付、请勿泄露等认证动作一律硬拒绝；
     * - 普通「验证码」必须同时具备快递柜实体与明确到件/开柜动作语义，杜绝误判。
     */
    internal fun isExplicitLockerVerificationCode(text: String): Boolean {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return false
        if (AUTH_CONFLICT_WITH_LOCKER_KEYWORDS.any { cleaned.contains(it, ignoreCase = true) }) {
            return false
        }
        if (ENGLISH_OTP_AUTH_REGEX.containsMatchIn(cleaned)) {
            return false
        }
        if (PickupRulesRegistry.LOCKER_VERIFY_EXPLICIT_PHRASES.any { cleaned.contains(it, ignoreCase = true) }) {
            return true
        }
        return cleaned.contains("验证码") &&
            LOCKER_DEVICE_KEYWORDS.any { cleaned.contains(it, ignoreCase = true) } &&
            LOCKER_ACTION_KEYWORDS.any { cleaned.contains(it, ignoreCase = true) }
    }

    private fun hasExplicitParcelArrivalCue(cleaned: String): Boolean {
        val hasExplicitCodeLabel = PickupRulesRegistry.EXPLICIT_CODE_LABEL_KEYWORDS.any {
            cleaned.contains(it, ignoreCase = true)
        }
        if (hasExplicitCodeLabel) return true
        val hasAction = EXPLICIT_ARRIVAL_ACTION_KEYWORDS.any { cleaned.contains(it, ignoreCase = true) }
        val hasLocation = EXPLICIT_LOCATION_OR_LOCKER_KEYWORDS.any { cleaned.contains(it, ignoreCase = true) }
        return hasAction && hasLocation
    }

    /**
     * 隐私与非快递硬拦截（优先于所有放行分支，包括已提取码与常见应用包名）：
     * - 拦截登录/注册/支付/修改手机号等中英文验证码、金融交易/余额/收款/账单以及明确社交私信通知；
     * - 避免把「龙口粉丝」「红薯粉丝」「直播间专拍」等商品名误判为社交/金融消息。
     */
    internal fun isSensitiveNonParcelNotification(text: String): Boolean {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return true
        if (isExplicitLockerVerificationCode(cleaned)) return false

        if (ENGLISH_OTP_AUTH_REGEX.containsMatchIn(cleaned)) {
            return true
        }
        if (PickupRulesRegistry.VERIFICATION_STRICT_KEYWORDS.any { cleaned.contains(it, ignoreCase = true) }) {
            return true
        }
        if (cleaned.contains("验证码")) {
            return true
        }
        if (FINANCIAL_AND_AUTH_REJECT_KEYWORDS.any { cleaned.contains(it, ignoreCase = true) }) {
            return true
        }
        if (FINANCIAL_AMOUNT_REGEX.containsMatchIn(cleaned) &&
            (cleaned.contains("尾号") || cleaned.contains("卡") || cleaned.contains("支付") || cleaned.contains("账"))
        ) {
            return true
        }
        if (!hasExplicitParcelArrivalCue(cleaned) && SOCIAL_OR_FINANCE_PHRASE_REJECT_REGEX.containsMatchIn(cleaned)) {
            return true
        }
        return false
    }

    internal fun isReliableDoneSignal(text: String): Boolean {
        val cleaned = text.trim()
        if (cleaned.length < 4 || isSensitiveNonParcelNotification(cleaned)) return false
        val hasDoneHint = DONE_HINTS.any { cleaned.contains(it, ignoreCase = true) }
        if (!hasDoneHint) return false
        return RELIABLE_DONE_CONTEXT_KEYWORDS.any { cleaned.contains(it, ignoreCase = true) }
    }

    internal fun hasExplicitArrivalActionAndLocation(text: String): Boolean {
        val cleaned = text.trim()
        if (cleaned.length < 4 || isSensitiveNonParcelNotification(cleaned)) return false
        val hasAction = EXPLICIT_ARRIVAL_ACTION_KEYWORDS.any { cleaned.contains(it, ignoreCase = true) }
        val hasLocation = EXPLICIT_LOCATION_OR_LOCKER_KEYWORDS.any { cleaned.contains(it, ignoreCase = true) }
        val hasDigitOrExplicitLabel = cleaned.any { it.isDigit() } ||
            PickupRulesRegistry.EXPLICIT_CODE_LABEL_KEYWORDS.any { cleaned.contains(it, ignoreCase = true) }
        return hasAction && hasLocation && hasDigitOrExplicitLabel
    }

    /**
     * 判断通知文本是否允许写入本机历史通知缓存：
     * 1. 最优先拦截登录/支付认证与金融交易/社交私信等敏感非快递语义（区分快递柜开柜验证码）；
     * 2. 仅允许三类真实快递相关通知：已提取有效取件码、可靠签收信号、明确到件动作+明确取件地点；
     * 3. 品牌名、数字、“尾号”或常见应用包名单独出现时一律不保存。
     */
    internal fun shouldCacheNotification(
        packageName: String,
        text: String,
        isCommonExpressPackage: Boolean,
        extractedCodes: List<String> = emptyList()
    ): Boolean {
        val cleaned = text.trim()
        if (cleaned.length < 4) return false
        if (isSensitiveNonParcelNotification(cleaned)) return false
        if (extractedCodes.isNotEmpty()) return true
        if (isReliableDoneSignal(cleaned)) return true
        return hasExplicitArrivalActionAndLocation(cleaned)
    }

    fun ensureLoaded(
        context: Context,
        nowMillis: Long = System.currentTimeMillis()
    ): List<NotificationHistoryRecord> {
        val appContext = context.applicationContext
        val file = File(appContext.filesDir, FILE_NAME)
        synchronized(lock) {
            val base = if (!loaded) {
                loaded = true
                readFromFile(file)
            } else {
                _recordsFlow.value
            }
            val pruned = pruneAndSort(base, nowMillis)
            if (pruned != base || _recordsFlow.value != pruned) {
                _recordsFlow.value = pruned
                if (pruned != base) {
                    writeToFile(file, pruned)
                }
            }
            return _recordsFlow.value
        }
    }

    fun record(
        context: Context,
        packageName: String,
        appLabel: String,
        text: String,
        postTime: Long,
        extractedCodes: List<String> = emptyList()
    ) {
        val appContext = context.applicationContext
        val cleanText = text.trim().take(MAX_TEXT_LENGTH)
        if (cleanText.isEmpty() || packageName.isBlank()) return
        val now = System.currentTimeMillis()
        val effectiveTime = postTime.takeIf { it > 0L } ?: now
        val safeLabel = appLabel.trim().ifBlank { packageName }

        synchronized(lock) {
            val current = ensureLoaded(appContext)
            val updated = upsertRecord(
                existing = current,
                incoming = NotificationHistoryRecord(
                    id = UUID.randomUUID().toString(),
                    packageName = packageName.trim(),
                    appLabel = safeLabel,
                    text = cleanText,
                    postTime = effectiveTime,
                    extractedCodes = extractedCodes.distinct()
                ),
                nowMillis = now
            )
            _recordsFlow.value = updated
            writeToFile(File(appContext.filesDir, FILE_NAME), updated)
        }
    }

    fun updateExtractedCodes(
        context: Context,
        recordId: String,
        extractedCodes: List<String>
    ) {
        batchUpdateExtractedCodes(context, mapOf(recordId to extractedCodes))
    }

    /**
     * 批量合并重扫结果：在锁内以最新内存/磁盘列表为准一次性合并并仅写盘一次，
     * 既避免逐条重写整份 JSON，又不会覆盖重扫期间并发新到的通知记录。
     */
    fun batchUpdateExtractedCodes(
        context: Context,
        updates: Map<String, List<String>>,
        nowMillis: Long = System.currentTimeMillis()
    ): Int {
        if (updates.isEmpty()) return 0
        val appContext = context.applicationContext
        synchronized(lock) {
            val current = ensureLoaded(appContext, nowMillis)
            var changedCount = 0
            val updated = current.map { item ->
                val incomingCodes = updates[item.id]
                if (incomingCodes != null) {
                    val cleanCodes = incomingCodes.distinct()
                    if (item.extractedCodes != cleanCodes) {
                        changedCount++
                        item.copy(extractedCodes = cleanCodes)
                    } else {
                        item
                    }
                } else {
                    item
                }
            }
            if (changedCount > 0) {
                val pruned = pruneAndSort(updated, nowMillis)
                _recordsFlow.value = pruned
                writeToFile(File(appContext.filesDir, FILE_NAME), pruned)
            }
            return changedCount
        }
    }

    /**
     * 可靠清空历史通知：确认主文件与临时文件均已删除或原本不存在后才清空内存状态并返回 true；
     * 若因权限/只读目录删除失败，保留当前内存与磁盘状态并返回 false，交由上层提示重试。
     */
    fun clearAll(context: Context): Boolean {
        val appContext = context.applicationContext
        val mainFile = File(appContext.filesDir, FILE_NAME)
        val tmpFile = File(appContext.filesDir, "$FILE_NAME.tmp")
        synchronized(lock) {
            val mainRemoved = !mainFile.exists() || runCatching { mainFile.delete() }.getOrDefault(false)
            val tmpRemoved = !tmpFile.exists() || runCatching { tmpFile.delete() }.getOrDefault(false)
            val clearedOnDisk = mainRemoved && tmpRemoved && !mainFile.exists() && !tmpFile.exists()
            if (clearedOnDisk) {
                _recordsFlow.value = emptyList()
                loaded = true
                return true
            }
            return false
        }
    }

    internal fun upsertRecord(
        existing: List<NotificationHistoryRecord>,
        incoming: NotificationHistoryRecord,
        nowMillis: Long
    ): List<NotificationHistoryRecord> {
        val mutable = existing.toMutableList()
        val dupIndex = mutable.indexOfFirst { item ->
            item.packageName == incoming.packageName &&
                item.text == incoming.text &&
                (kotlin.math.abs(item.postTime - incoming.postTime) <= DEDUP_WINDOW_MILLIS ||
                    kotlin.math.abs(item.firstPostTime - incoming.firstPostTime) <= DEDUP_WINDOW_MILLIS)
        }
        if (dupIndex >= 0) {
            val old = mutable[dupIndex]
            val mergedCodes = (old.extractedCodes + incoming.extractedCodes).distinct()
            mutable[dupIndex] = old.copy(
                appLabel = incoming.appLabel.ifBlank { old.appLabel },
                postTime = maxOf(old.postTime, incoming.postTime),
                firstPostTime = minOf(old.firstPostTime, incoming.firstPostTime),
                extractedCodes = mergedCodes
            )
        } else {
            mutable.add(incoming)
        }
        return pruneAndSort(mutable, nowMillis)
    }

    internal fun pruneAndSort(
        records: List<NotificationHistoryRecord>,
        nowMillis: Long
    ): List<NotificationHistoryRecord> {
        val cutoff = nowMillis - RETENTION_MILLIS
        return records
            .filter {
                it.postTime >= cutoff &&
                    it.text.isNotBlank() &&
                    it.packageName.isNotBlank() &&
                    shouldCacheNotification(
                        packageName = it.packageName,
                        text = it.text,
                        isCommonExpressPackage = false,
                        extractedCodes = it.extractedCodes
                    )
            }
            .sortedByDescending { it.postTime }
            .take(MAX_RECORDS)
    }

    internal fun serializeToJson(records: List<NotificationHistoryRecord>): String {
        val arr = JSONArray()
        records.forEach { r ->
            val obj = JSONObject()
            obj.put("id", r.id)
            obj.put("packageName", r.packageName)
            obj.put("appLabel", r.appLabel)
            obj.put("text", r.text)
            obj.put("postTime", r.postTime)
            obj.put("firstPostTime", r.firstPostTime)
            val codesArr = JSONArray()
            r.extractedCodes.forEach { codesArr.put(it) }
            obj.put("extractedCodes", codesArr)
            arr.put(obj)
        }
        return arr.toString()
    }

    internal fun parseFromJson(raw: String): List<NotificationHistoryRecord> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val pkg = obj.optString("packageName").trim()
                    val text = obj.optString("text").trim()
                    if (pkg.isEmpty() || text.isEmpty()) continue
                    val codesArr = obj.optJSONArray("extractedCodes")
                    val codes = buildList {
                        if (codesArr != null) {
                            for (j in 0 until codesArr.length()) {
                                val c = codesArr.optString(j).trim()
                                if (c.isNotEmpty()) add(c)
                            }
                        }
                    }
                    val lastTime = obj.optLong("postTime", 0L)
                    val firstTime = obj.optLong("firstPostTime", 0L).takeIf { it > 0L } ?: lastTime
                    add(
                        NotificationHistoryRecord(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            packageName = pkg,
                            appLabel = obj.optString("appLabel").ifBlank { pkg },
                            text = text,
                            postTime = lastTime,
                            extractedCodes = codes,
                            firstPostTime = minOf(firstTime, lastTime)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun readFromFile(file: File): List<NotificationHistoryRecord> {
        if (!file.exists()) return emptyList()
        return runCatching { parseFromJson(file.readText(Charsets.UTF_8)) }.getOrDefault(emptyList())
    }

    private fun writeToFile(file: File, records: List<NotificationHistoryRecord>): Boolean {
        return runCatching {
            val parent = file.parentFile
            if (parent != null && !parent.exists()) parent.mkdirs()
            val payload = serializeToJson(records)
            val tmp = File(file.parentFile, "$FILE_NAME.tmp")
            tmp.writeText(payload, Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(payload, Charsets.UTF_8)
                tmp.delete()
            }
            diskWriteCountForTest++
            true
        }.getOrDefault(false)
    }
}
