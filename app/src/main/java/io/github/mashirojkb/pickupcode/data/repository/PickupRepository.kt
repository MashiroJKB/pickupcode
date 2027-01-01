package io.github.mashirojkb.pickupcode.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Telephony
import androidx.core.content.ContextCompat
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.PickupDao
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.ProcessedSourceEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.ParsedPickupResult
import io.github.mashirojkb.pickupcode.data.parser.PickedUpDoneSignal
import io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser
import io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor
import io.github.mashirojkb.pickupcode.util.OcrRecognizedLine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.abs

data class AllTimeSmsScanProgress(
    val scannedMessages: Int,
    val totalMessages: Int,
    val addedHistoryCount: Int,
    val addedPendingCount: Int
)

data class AllTimeSmsScanResult(
    val scannedMessages: Int,
    val totalMessages: Int,
    val addedHistoryCount: Int,
    val addedPendingCount: Int,
    val permissionDenied: Boolean = false,
    val failedMessages: Int = 0,
    val isComplete: Boolean = true,
    val errorMessage: String? = null
) {
    val totalAdded: Int get() = addedHistoryCount + addedPendingCount
}

internal data class HistoryScanRawMessage(
    val rawText: String,
    val senderOrPackage: String,
    val messageTimestamp: Long
)

internal data class HistorySmsIngestOutcome(
    val addedHistoryCount: Int = 0,
    val addedPendingCount: Int = 0,
    val newlyCreatedAutoArchivedIds: List<Long> = emptyList(),
    val promotedOrAbsorbedAutoArchivedIds: List<Long> = emptyList()
)

internal class AllTimeScanBatchCounter {
    var addedHistoryCount: Int = 0
        private set
    var addedPendingCount: Int = 0
        private set
    private val batchCreatedAutoArchivedIds = HashSet<Long>()

    fun record(outcome: HistorySmsIngestOutcome): Boolean {
        batchCreatedAutoArchivedIds.addAll(outcome.newlyCreatedAutoArchivedIds)
        for (id in outcome.promotedOrAbsorbedAutoArchivedIds) {
            if (batchCreatedAutoArchivedIds.remove(id)) {
                addedHistoryCount = (addedHistoryCount - 1).coerceAtLeast(0)
            }
        }
        addedHistoryCount += outcome.addedHistoryCount
        addedPendingCount += outcome.addedPendingCount
        return outcome.addedHistoryCount > 0 || outcome.addedPendingCount > 0 || outcome.promotedOrAbsorbedAutoArchivedIds.isNotEmpty()
    }
}

/**
 * 核心数据仓库
 *
 * 负责：
 * 1. 短信读取与监听（默认扫描最近 7 天短信）
 * 2. 自动排除已取快递与已删除来源墓碑，防止回扫复活旧件
 * 3. 提供多选确认已取与撤销恢复接口、严格防歧义自动核销与原子自动建站
 */
class PickupRepository(
    private val pickupDao: PickupDao,
    private val settingsDataStore: SettingsDataStore,
    private val runInDbTransaction: (suspend (suspend () -> Unit) -> Unit)? = null,
    private val awaitStartupRecovery: suspend () -> Unit = {},
    private val ensureWriteAllowed: () -> Unit = {}
) {
    private val ingestMutex = Mutex()

    private suspend fun executeInTransaction(block: suspend () -> Unit) {
        val tx = runInDbTransaction
        if (tx != null) {
            tx(block)
        } else {
            block()
        }
    }

    val allItemsFlow: Flow<List<PickupItemEntity>> = pickupDao.observeAllItems()
    val settingsFlow: Flow<AppSettings> = settingsDataStore.settingsFlow

    /**
     * 供本地备份恢复等全局写操作与入库管线串行化，同时在启动恢复失败锁定态拦截新写库。
     * 获取互斥锁后再次校验写入状态，防止恢复期间排队等待的写任务在恢复回滚失败后继续提交。
     */
    suspend fun <T> withIngestLock(block: suspend () -> T): T {
        awaitStartupRecovery()
        ensureWriteAllowed()
        return ingestMutex.withLock {
            ensureWriteAllowed()
            block()
        }
    }

    private suspend inline fun <T> withWriteLock(crossinline block: suspend () -> T): T {
        awaitStartupRecovery()
        ensureWriteAllowed()
        return ingestMutex.withLock {
            ensureWriteAllowed()
            block()
        }
    }

    /**
     * 供只读备份导出使用：等待启动恢复完成，但即使处于恢复失败写入保护态也允许导出当前数据脱困。
     */
    internal suspend fun <T> withReadLockAllowingRecoveryLocked(block: suspend () -> T): T {
        awaitStartupRecovery()
        return ingestMutex.withLock { block() }
    }

    /**
     * 仅供冷启动自愈恢复内部持锁使用，避免与 startupRecoveryDeferred 形成自锁。
     */
    internal suspend fun <T> withIngestLockForStartupRecovery(block: suspend () -> T): T =
        ingestMutex.withLock { block() }

    /**
     * 截图 OCR 预解析（不立即写库）：
     * - 完成规则匹配与原子自动建站；
     * - 当局部截图无驿站名且用户仅配置了 1 个快递房时，直接自动归入该唯一快递房；
     * - 当用户配置了多个快递房且仍存在无驿站名条目时，交由上层展示目标快递房确认弹窗或兜底归类。
     */
    suspend fun prepareScreenshotParsedItems(
        rawText: String,
        preferredStationNumber: Int? = null,
        ocrLines: List<OcrRecognizedLine> = emptyList()
    ): Pair<List<ParsedPickupResult>, List<StationRule>> = withContext(Dispatchers.IO) {
        awaitStartupRecovery()
        ensureWriteAllowed()
        val settingsSnapshot = settingsDataStore.settingsFlow.first()
        var stationRules = settingsSnapshot.stationRules
        val excludedCodeTokens = settingsSnapshot.excludedCodeTokens

        val parsedList = PickupMessageParser.parseScreenshot(
            rawText = rawText,
            stationRules = stationRules,
            excludedCodeTokens = excludedCodeTokens,
            ocrLines = ocrLines
        )
        if (parsedList.isEmpty()) return@withContext emptyList<ParsedPickupResult>() to stationRules

        val stationResolvedList = if (preferredStationNumber == null && settingsSnapshot.autoAddNewStation) {
            withWriteLock {
                val latestRules = settingsDataStore.settingsFlow.first().stationRules
                val (resolved, updatedRules) = resolveAutoLearnStations(parsedList, latestRules)
                stationRules = updatedRules
                resolved
            }
        } else {
            parsedList
        }

        val finalList = when {
            preferredStationNumber != null -> stationResolvedList.map { parsed ->
                parsed.copy(
                    stationNumber = preferredStationNumber.coerceIn(0, 100),
                    stationRawName = PickupItemEntity.STATION_MANUAL_LOCK_TAG
                )
            }
            stationRules.size == 1 -> {
                val onlyStation = stationRules.first()
                stationResolvedList.map { parsed ->
                    if (parsed.stationNumber > 0) parsed
                    else parsed.copy(
                        stationNumber = onlyStation.stationNumber,
                        stationRawName = onlyStation.displayName
                    )
                }
            }
            else -> stationResolvedList
        }

        finalList to stationRules
    }

    data class IngestMessageReport(
        val recognizedCount: Int = 0,
        val addedOrUpdatedCount: Int = 0,
        val existingPendingCount: Int = 0,
        val skippedPickedUpOrDismissedCount: Int = 0,
        val autoMarkedDoneCount: Int = 0
    )

    /**
     * 将已完成目标快递房确认（或预解析）的截图取件码批量写入本地数据库，并返回精细分类统计。
     */
    suspend fun ingestPreparedScreenshotItemsReport(
        items: List<ParsedPickupResult>,
        messageTimestamp: Long = System.currentTimeMillis(),
        forcePreferredStation: Boolean = false
    ): IngestMessageReport = withContext(Dispatchers.IO) {
        awaitStartupRecovery()
        ensureWriteAllowed()
        if (items.isEmpty()) return@withContext IngestMessageReport()
        val effectiveItems = if (forcePreferredStation) {
            items.map { parsed ->
                if (parsed.stationNumber > 0) {
                    parsed.copy(stationRawName = PickupItemEntity.STATION_MANUAL_LOCK_TAG)
                } else {
                    parsed
                }
            }
        } else {
            items
        }
        persistParsedPickupResultsReport(
            effectiveParsedList = effectiveItems,
            source = PickupItemEntity.SOURCE_MANUAL,
            effectiveSender = "screenshot_ocr",
            messageTimestamp = messageTimestamp,
            forcePreferredStation = forcePreferredStation,
            allowOverwriteAutoRemark = true
        )
    }

    /**
     * 将已完成目标快递房确认（或预解析）的截图取件码批量写入本地数据库
     */
    suspend fun ingestPreparedScreenshotItems(
        items: List<ParsedPickupResult>,
        messageTimestamp: Long = System.currentTimeMillis(),
        forcePreferredStation: Boolean = false
    ): Int = ingestPreparedScreenshotItemsReport(
        items = items,
        messageTimestamp = messageTimestamp,
        forcePreferredStation = forcePreferredStation
    ).addedOrUpdatedCount

    /**
     * 解析并入库一条原始短信/通知，返回精细分类统计（识别数、新增/更新数、已在待取数、已取/已删跳过数）。
     */
    suspend fun ingestRawMessageReport(
        rawText: String,
        source: String,
        senderOrPackage: String = "",
        messageTimestamp: Long = System.currentTimeMillis(),
        preferredStationNumber: Int? = null,
        preloadedStationRules: List<StationRule>? = null,
        preloadedExcludedTokens: List<String>? = null,
        ocrLines: List<OcrRecognizedLine> = emptyList(),
        preloadedSettings: AppSettings? = null,
        onStationRulesUpdated: ((List<StationRule>) -> Unit)? = null,
        preParsedResults: List<ParsedPickupResult>? = null
    ): IngestMessageReport = withContext(Dispatchers.IO) {
        awaitStartupRecovery()
        ensureWriteAllowed()
        val initialSettingsSnapshot = preloadedSettings ?: settingsDataStore.settingsFlow.first()
        val initialStationRules = preloadedStationRules ?: initialSettingsSnapshot.stationRules
        val initialExcludedCodeTokens = preloadedExcludedTokens ?: initialSettingsSnapshot.excludedCodeTokens

        // 1. 锁外仅执行纯 CPU 文本解析（不触发任何 DataStore 写入），若调用方已预解析则直接复用
        val hasCandidateDoneSignal = initialSettingsSnapshot.autoMarkPickedUpOnDoneNotification &&
            (source == PickupItemEntity.SOURCE_SMS || source == PickupItemEntity.SOURCE_NOTIFICATION) &&
            PickupMessageParser.parsePickedUpDoneSignal(
                rawText = rawText,
                stationRules = initialStationRules,
                excludedCodeTokens = initialExcludedCodeTokens
            ) != null

        val preParsed = if (preParsedResults != null) {
            preParsedResults
        } else {
            when {
                senderOrPackage == "screenshot_ocr" -> PickupMessageParser.parseScreenshot(
                    rawText = rawText,
                    stationRules = initialStationRules,
                    excludedCodeTokens = initialExcludedCodeTokens,
                    ocrLines = ocrLines
                )
                source == PickupItemEntity.SOURCE_MANUAL && senderOrPackage in MANUAL_USER_TEXT_SENDERS ->
                    PickupMessageParser.parseManualPaste(
                        rawText = rawText,
                        stationRules = initialStationRules,
                        excludedCodeTokens = initialExcludedCodeTokens
                    )
                else -> PickupMessageParser.parse(
                    rawText = rawText,
                    stationRules = initialStationRules,
                    excludedCodeTokens = initialExcludedCodeTokens
                )
            }
        }
        if (preParsed.isEmpty() && !hasCandidateDoneSignal) return@withContext IngestMessageReport()

        // 2. 持入库写锁后再核对最新站点规则、执行自动建站与落库，杜绝并发恢复备份期间站号被重分配导致错分
        ingestMutex.withLock {
            ensureWriteAllowed()
            val liveSettings = runCatching { settingsDataStore.settingsFlow.first() }.getOrNull()
            val lockedSettings = liveSettings ?: initialSettingsSnapshot
            var stationRules = liveSettings?.stationRules ?: initialStationRules
            val excludedCodeTokens = liveSettings?.excludedCodeTokens ?: initialExcludedCodeTokens

            // 可选：已取 / 已签收通知自动核销（持锁后用最新站点规则校验，防并发恢复竞态）
            if (lockedSettings.autoMarkPickedUpOnDoneNotification &&
                (source == PickupItemEntity.SOURCE_SMS || source == PickupItemEntity.SOURCE_NOTIFICATION)
            ) {
                val doneSignal = PickupMessageParser.parsePickedUpDoneSignal(
                    rawText = rawText,
                    stationRules = stationRules,
                    excludedCodeTokens = excludedCodeTokens
                )
                if (doneSignal != null) {
                    val autoMarkedCount = applyPickedUpDoneSignalLocked(
                        rawText = rawText,
                        signal = doneSignal,
                        messageTimestamp = messageTimestamp
                    )
                    if (autoMarkedCount > 0) {
                        return@withLock IngestMessageReport(
                            recognizedCount = autoMarkedCount,
                            addedOrUpdatedCount = 0,
                            autoMarkedDoneCount = autoMarkedCount
                        )
                    }
                }
            }

            if (preParsed.isEmpty()) return@withLock IngestMessageReport()

            // 持锁后按最新站点规则重新核对每一条待入库结果的归属站号，防止锁外快照因备份恢复过期
            val rematchedList = if (preferredStationNumber == null && liveSettings != null) {
                preParsed.map { parsed ->
                    val (matchedNum, matchedRaw) = PickupMessageParser.matchStation(
                        text = parsed.rawMessage,
                        stationRules = stationRules
                    )
                    parsed.copy(
                        stationNumber = matchedNum,
                        stationRawName = matchedRaw
                    )
                }
            } else {
                preParsed
            }

            // 可选：自动添加新驿站（持锁内原子查重与落盘；满 100 站时归入待分类）
            val stationResolvedList = if (preferredStationNumber == null && lockedSettings.autoAddNewStation) {
                val (resolved, updatedRules) = resolveAutoLearnStations(rematchedList, stationRules)
                if (updatedRules !== stationRules) {
                    stationRules = updatedRules
                    onStationRulesUpdated?.invoke(updatedRules)
                }
                resolved
            } else {
                rematchedList
            }

            val effectiveParsedList = if (preferredStationNumber != null) {
                stationResolvedList.map { parsed ->
                    parsed.copy(
                        stationNumber = preferredStationNumber.coerceIn(0, 100),
                        stationRawName = PickupItemEntity.STATION_MANUAL_LOCK_TAG
                    )
                }
            } else {
                stationResolvedList
            }
            val effectiveSender = if (
                preferredStationNumber != null &&
                source == PickupItemEntity.SOURCE_MANUAL &&
                senderOrPackage != "screenshot_ocr"
            ) {
                "user"
            } else {
                senderOrPackage
            }

            persistParsedPickupResultsLocked(
                effectiveParsedList = effectiveParsedList,
                source = source,
                effectiveSender = effectiveSender,
                messageTimestamp = messageTimestamp,
                forcePreferredStation = preferredStationNumber != null,
                allowOverwriteAutoRemark = senderOrPackage == "screenshot_ocr"
            )
        }
    }

    /**
     * 解析并入库一条原始短信/通知，自动排除已取快递与墓碑来源，返回新增或合并更新的记录数。
     * 支持传入 [preloadedSettings] 消除批量扫描短信时的 N+1 次 DataStore 读取；
     * 若本条消息触发自动建站变更了规则，将通过 [onStationRulesUpdated] 回调同步更新批扫快照。
     */
    suspend fun ingestRawMessage(
        rawText: String,
        source: String,
        senderOrPackage: String = "",
        messageTimestamp: Long = System.currentTimeMillis(),
        preferredStationNumber: Int? = null,
        preloadedStationRules: List<StationRule>? = null,
        preloadedExcludedTokens: List<String>? = null,
        ocrLines: List<OcrRecognizedLine> = emptyList(),
        preloadedSettings: AppSettings? = null,
        onStationRulesUpdated: ((List<StationRule>) -> Unit)? = null
    ): Int = ingestRawMessageReport(
        rawText = rawText,
        source = source,
        senderOrPackage = senderOrPackage,
        messageTimestamp = messageTimestamp,
        preferredStationNumber = preferredStationNumber,
        preloadedStationRules = preloadedStationRules,
        preloadedExcludedTokens = preloadedExcludedTokens,
        ocrLines = ocrLines,
        preloadedSettings = preloadedSettings,
        onStationRulesUpdated = onStationRulesUpdated
    ).let { it.addedOrUpdatedCount + it.autoMarkedDoneCount }

    private suspend fun resolveAutoLearnStations(
        parsedList: List<ParsedPickupResult>,
        initialRules: List<StationRule>
    ): Pair<List<ParsedPickupResult>, List<StationRule>> {
        var currentRules = initialRules
        val resolved = parsedList.map { parsed ->
            if (parsed.stationNumber > 0) {
                parsed
            } else {
                // 先用当前最新规则复检一次（可能已在同批上一条消息中建好站）
                val freshMatch = PickupMessageParser.matchStation(parsed.rawMessage, currentRules)
                if (freshMatch.first > 0) {
                    parsed.copy(
                        stationNumber = freshMatch.first,
                        stationRawName = freshMatch.second
                    )
                } else {
                    val candidate = PickupMessageParser.extractNewStationCandidate(parsed.rawMessage, currentRules)
                    if (candidate != null) {
                        val (rule, latestRules) = settingsDataStore.findOrCreateStationForAutoLearn(
                            candidateName = candidate.displayName,
                            candidateKeywords = candidate.keywords
                        )
                        currentRules = latestRules
                        if (rule != null && rule.stationNumber in 1..SettingsDataStore.MAX_STATION_NUMBER) {
                            parsed.copy(
                                stationNumber = rule.stationNumber,
                                stationRawName = rule.displayName
                            )
                        } else {
                            // 1..100 编号耗尽时保持 stationNumber = 0（待分类快递房），绝不生成越界 101 号站
                            parsed.copy(stationNumber = 0)
                        }
                    } else {
                        parsed
                    }
                }
            }
        }
        return resolved to currentRules
    }

    private suspend fun persistParsedPickupResultsReport(
        effectiveParsedList: List<ParsedPickupResult>,
        source: String,
        effectiveSender: String,
        messageTimestamp: Long,
        forcePreferredStation: Boolean,
        allowOverwriteAutoRemark: Boolean
    ): IngestMessageReport = ingestMutex.withLock {
        ensureWriteAllowed()
        persistParsedPickupResultsLocked(
            effectiveParsedList = effectiveParsedList,
            source = source,
            effectiveSender = effectiveSender,
            messageTimestamp = messageTimestamp,
            forcePreferredStation = forcePreferredStation,
            allowOverwriteAutoRemark = allowOverwriteAutoRemark
        )
    }

    private suspend fun persistParsedPickupResultsLocked(
        effectiveParsedList: List<ParsedPickupResult>,
        source: String,
        effectiveSender: String,
        messageTimestamp: Long,
        forcePreferredStation: Boolean,
        allowOverwriteAutoRemark: Boolean
    ): IngestMessageReport {
        var affectedCount = 0
        var existingPendingCount = 0
        var skippedPickedUpOrDismissedCount = 0
        val now = System.currentTimeMillis()
        val windowStart = minOf(messageTimestamp, now) - RETENTION_SEVEN_DAYS_MILLIS
        val isAutoSource = source == PickupItemEntity.SOURCE_SMS || source == PickupItemEntity.SOURCE_NOTIFICATION

        for (parsed in effectiveParsedList) {
            val normCode = ProcessedSourceEntity.normalizeCode(parsed.code)
            val sourceFingerprint = if (isAutoSource) {
                ProcessedSourceEntity.computeParcelSourceFingerprint(
                    rawMessage = parsed.rawMessage,
                    createdAt = messageTimestamp,
                    originalCode = normCode
                )
            } else {
                ""
            }

            // 1. 来源墓碑检查：已清空历史或手动删除过的短信/通知来源，在回扫窗口内直接跳过，不再复活
            if (sourceFingerprint.isNotEmpty()) {
                val tombstone = pickupDao.findProcessedSource(sourceFingerprint)
                if (tombstone != null && tombstone.kind == ProcessedSourceEntity.KIND_DISMISSED_PARCEL) {
                    skippedPickedUpOrDismissedCount++
                    continue
                }
            }

            // 2. 不可变来源指纹命中：用户改码、改二级位置或跨来源合并后重扫原短信，直接命中原记录，绝不插回旧码
            val matchedByFingerprint = if (sourceFingerprint.isNotEmpty()) {
                pickupDao.findBySourceFingerprint(sourceFingerprint)
            } else {
                null
            }

            val recentCandidates = if (matchedByFingerprint == null) {
                pickupDao.findRecentByCode(
                    normalizedCode = normCode,
                    sinceTimestamp = windowStart
                )
            } else {
                emptyList()
            }
            val matchedExisting = matchedByFingerprint ?: resolveDuplicateMatch(
                recentCandidates = recentCandidates,
                parsedStationNumber = parsed.stationNumber,
                messageTimestamp = messageTimestamp
            )

            if (matchedExisting != null) {
                // 若命中的是 7 天前历史扫描推定归档的旧记录，且当前收到近 7 天内同码催取/提醒，
                // 说明该件尚未取走，在单一事务内同步登记第二来源指纹并升级恢复为待取
                if (matchedExisting.isPickedUp && matchedExisting.isAutoArchived) {
                    val promoted = mergeExistingItemFields(
                        existing = matchedExisting.copy(
                            isPickedUp = false,
                            pickedUpAt = null,
                            isAutoArchived = false,
                            createdAt = minOf(matchedExisting.createdAt, messageTimestamp),
                            updatedAt = maxOf(matchedExisting.updatedAt, messageTimestamp)
                        ),
                        parsed = parsed,
                        source = source,
                        sourceFingerprint = sourceFingerprint,
                        normCode = normCode,
                        messageTimestamp = messageTimestamp,
                        forcePreferredStation = forcePreferredStation,
                        allowOverwriteAutoRemark = allowOverwriteAutoRemark
                    )
                    executeInTransaction {
                        recordSecondarySourceFingerprintIfNeeded(
                            sourceFingerprint = sourceFingerprint,
                            existing = matchedExisting,
                            messageTimestamp = messageTimestamp
                        )
                        pickupDao.update(promoted)
                    }
                    affectedCount++
                    continue
                }

                // 核心规则：若该取件码已被标记为「已取件」且本次短信并非取件后的新包裹，自动跳过排除；
                // 同时将本次新命中的自动来源指纹（如通知/不同时间戳的同件短信）登记为长期防回流墓碑，
                // 避免用户后续清空历史后第二条来源消息回流复活。
                if (matchedExisting.isPickedUp) {
                    executeInTransaction {
                        recordSecondarySourceFingerprintIfNeeded(
                            sourceFingerprint = sourceFingerprint,
                            existing = matchedExisting,
                            messageTimestamp = messageTimestamp
                        )
                    }
                    skippedPickedUpOrDismissedCount++
                    continue
                }

                val redundantAutoArchives = findRedundantAutoArchivesToAbsorb(
                    candidates = recentCandidates,
                    primaryPending = matchedExisting,
                    parsedStationNumber = parsed.stationNumber,
                    messageTimestamp = messageTimestamp
                )
                val earliestArchiveCreatedAt = redundantAutoArchives.minOfOrNull { it.createdAt }
                val baseForMerge = if (earliestArchiveCreatedAt != null && earliestArchiveCreatedAt < matchedExisting.createdAt) {
                    matchedExisting.copy(createdAt = earliestArchiveCreatedAt)
                } else {
                    matchedExisting
                }

                val merged = mergeExistingItemFields(
                    existing = baseForMerge,
                    parsed = parsed,
                    source = source,
                    sourceFingerprint = sourceFingerprint,
                    normCode = normCode,
                    messageTimestamp = messageTimestamp,
                    forcePreferredStation = forcePreferredStation,
                    allowOverwriteAutoRemark = allowOverwriteAutoRemark
                )
                executeInTransaction {
                    // 将第二来源指纹、多余推定归档吸收与待取件更新放入同一事务，杜绝失败留下孤立墓碑
                    recordSecondarySourceFingerprintIfNeeded(
                        sourceFingerprint = sourceFingerprint,
                        existing = matchedExisting,
                        messageTimestamp = messageTimestamp
                    )
                    for (archive in redundantAutoArchives) {
                        recordSecondarySourceFingerprintIfNeeded(
                            sourceFingerprint = archive.sourceFingerprint,
                            existing = matchedExisting,
                            messageTimestamp = archive.createdAt
                        )
                        pickupDao.deleteById(archive.id)
                    }
                    if (merged != matchedExisting) {
                        pickupDao.update(merged)
                    }
                }
                if (merged != matchedExisting || redundantAutoArchives.isNotEmpty()) {
                    affectedCount++
                } else {
                    existingPendingCount++
                }
            } else {
                pickupDao.insert(
                    PickupItemEntity(
                        code = parsed.code,
                        normalizedCode = normCode,
                        stationNumber = parsed.stationNumber,
                        stationRawName = parsed.stationRawName,
                        subLocation = "",
                        expressCompany = parsed.courierName,
                        productName = parsed.productName,
                        isCustomRemark = false,
                        rawMessage = parsed.rawMessage,
                        source = source,
                        senderOrPackage = effectiveSender,
                        originalCode = normCode,
                        sourceFingerprint = sourceFingerprint,
                        isPickedUp = false,
                        pickedUpAt = null,
                        createdAt = messageTimestamp,
                        updatedAt = messageTimestamp
                    )
                )
                affectedCount++
            }
        }
        return IngestMessageReport(
            recognizedCount = effectiveParsedList.size,
            addedOrUpdatedCount = affectedCount,
            existingPendingCount = existingPendingCount,
            skippedPickedUpOrDismissedCount = skippedPickedUpOrDismissedCount
        )
    }

    private fun findRedundantAutoArchivesToAbsorb(
        candidates: List<PickupItemEntity>,
        primaryPending: PickupItemEntity,
        parsedStationNumber: Int,
        messageTimestamp: Long
    ): List<PickupItemEntity> {
        if (candidates.isEmpty() || primaryPending.isPickedUp) return emptyList()
        if (primaryPending.stationNumber > 0 && parsedStationNumber > 0 && primaryPending.stationNumber != parsedStationNumber) {
            return emptyList()
        }
        val windowCandidates = candidates.filter {
            abs(messageTimestamp - it.createdAt) < RETENTION_SEVEN_DAYS_MILLIS || it.id == primaryPending.id
        }
        val distinctExplicitStations = buildSet {
            if (primaryPending.stationNumber > 0) add(primaryPending.stationNumber)
            windowCandidates.forEach { if (it.stationNumber > 0) add(it.stationNumber) }
        }
        // 无站点提醒面对多个不同明确站点时禁止跨站吸收任何历史记录
        if (parsedStationNumber == 0 && distinctExplicitStations.size > 1) {
            return emptyList()
        }
        val targetStation = when {
            primaryPending.stationNumber > 0 -> primaryPending.stationNumber
            parsedStationNumber > 0 -> parsedStationNumber
            else -> 0
        }
        return candidates.filter { other ->
            other.id != primaryPending.id &&
                other.isPickedUp &&
                other.isAutoArchived &&
                abs(messageTimestamp - other.createdAt) < RETENTION_SEVEN_DAYS_MILLIS &&
                when {
                    targetStation > 0 -> other.stationNumber == targetStation || other.stationNumber == 0
                    else -> distinctExplicitStations.size <= 1
                }
        }
    }

    private suspend fun recordSecondarySourceFingerprintIfNeeded(
        sourceFingerprint: String,
        existing: PickupItemEntity,
        messageTimestamp: Long
    ) {
        if (sourceFingerprint.isEmpty()) return
        if (existing.sourceFingerprint.isNotEmpty() && sourceFingerprint == existing.sourceFingerprint) return
        if (existing.sourceFingerprint.isEmpty() && !existing.isPickedUp) return
        pickupDao.insertProcessedSource(
            ProcessedSourceEntity(
                fingerprint = sourceFingerprint,
                kind = ProcessedSourceEntity.KIND_DISMISSED_PARCEL,
                createdAt = messageTimestamp,
                expiresAt = ProcessedSourceEntity.DISMISSED_PARCEL_PERMANENT_EXPIRES_AT
            )
        )
    }

    private fun mergeExistingItemFields(
        existing: PickupItemEntity,
        parsed: ParsedPickupResult,
        source: String,
        sourceFingerprint: String,
        normCode: String,
        messageTimestamp: Long = 0L,
        forcePreferredStation: Boolean,
        allowOverwriteAutoRemark: Boolean
    ): PickupItemEntity {
        val baseUpdated = mergeExistingWithParsed(
            existing = existing,
            parsedStationNumber = parsed.stationNumber,
            parsedStationRawName = parsed.stationRawName,
            parsedProductName = parsed.productName,
            parsedExpressCompany = parsed.courierName,
            parsedRawMessage = parsed.rawMessage,
            parsedSource = source,
            forcePreferredStation = forcePreferredStation,
            allowOverwriteAutoRemark = allowOverwriteAutoRemark
        )
        var next = baseUpdated
        if (messageTimestamp > 0L && !next.isPickedUp) {
            val earliestCreated = if (next.createdAt > 0L) minOf(next.createdAt, messageTimestamp) else messageTimestamp
            val latestActive = maxOf(existing.updatedAt, messageTimestamp)
            if (next.createdAt != earliestCreated || next.updatedAt != latestActive) {
                next = next.copy(
                    createdAt = earliestCreated,
                    updatedAt = latestActive
                )
            }
        }
        if (next.sourceFingerprint.isEmpty() && sourceFingerprint.isNotEmpty()) {
            next = next.copy(sourceFingerprint = sourceFingerprint)
        }
        if (next.originalCode.isEmpty() && normCode.isNotEmpty()) {
            next = next.copy(originalCode = normCode)
        }
        val normalizedCurrentCode = ProcessedSourceEntity.normalizeCode(next.code)
        if (next.normalizedCode != normalizedCurrentCode) {
            next = next.copy(normalizedCode = normalizedCurrentCode)
        }
        return next
    }

    /**
     * 保守、严格防歧义的「已取 / 已签收」自动核销：
     * 1. 仅使用 getPendingItemsSnapshot()，不加载全量历史表；
     * 2. 按「事件+取件码」和「10 分钟跨渠道正文+取件码」分别去重，彻底区分：
     *    - 已核销（禁止重放或撤销后从另一渠道差数秒再次误核销）；
     *    - 跨房同码歧义（写入歧义封存，防止用户手动核销一件后重扫原短信误核销剩下那件）；
     *    - 尚未到件或旧签收（不写封存，等待后续新证据）；
     * 3. 核销更新与处理标记在同一 Room 事务中原子提交。
     */
    internal suspend fun applyPickedUpDoneSignal(
        rawText: String,
        signal: PickedUpDoneSignal,
        messageTimestamp: Long
    ): Int = ingestMutex.withLock {
        ensureWriteAllowed()
        applyPickedUpDoneSignalLocked(
            rawText = rawText,
            signal = signal,
            messageTimestamp = messageTimestamp
        )
    }

    private suspend fun applyPickedUpDoneSignalLocked(
        rawText: String,
        signal: PickedUpDoneSignal,
        messageTimestamp: Long
    ): Int {
        if (signal.codes.isEmpty()) return 0
        val now = System.currentTimeMillis()
        val eventTimestamp = if (messageTimestamp > 0L) minOf(messageTimestamp, now) else now

        // 兼容旧版 v1 整条签收指纹
        val legacyDoneFp = ProcessedSourceEntity.computeDoneSignalFingerprint(
            rawMessage = rawText,
            messageTimestamp = messageTimestamp
        )
        if (legacyDoneFp.isNotEmpty()) {
            val legacyDone = pickupDao.findProcessedSource(legacyDoneFp)
            if (legacyDone != null &&
                legacyDone.kind == ProcessedSourceEntity.KIND_DONE_SIGNAL &&
                legacyDone.expiresAt > now
            ) {
                return 0
            }
        }

        val uniqueCodes = signal.codes
            .map { ProcessedSourceEntity.normalizeCode(it) }
            .filter { it.isNotEmpty() }
            .distinct()
        if (uniqueCodes.isEmpty()) return 0

        val eligibleCodes = mutableListOf<String>()
        for (code in uniqueCodes) {
            val codeFp = ProcessedSourceEntity.computeDoneSignalCodeFingerprint(
                rawMessage = rawText,
                messageTimestamp = messageTimestamp,
                code = code
            )
            if (codeFp.isNotEmpty()) {
                val existingByCode = pickupDao.findProcessedSource(codeFp)
                if (existingByCode != null &&
                    (existingByCode.kind == ProcessedSourceEntity.KIND_DONE_SIGNAL ||
                        existingByCode.kind == ProcessedSourceEntity.KIND_DONE_SIGNAL_AMBIGUOUS) &&
                    existingByCode.expiresAt > now
                ) {
                    continue
                }
            }
            val channelFp = ProcessedSourceEntity.computeDoneSignalChannelFingerprint(
                rawMessage = rawText,
                code = code
            )
            if (channelFp.isNotEmpty()) {
                val existingByChannel = pickupDao.findProcessedSource(channelFp)
                if (existingByChannel != null &&
                    (existingByChannel.kind == ProcessedSourceEntity.KIND_DONE_SIGNAL_CHANNEL ||
                        existingByChannel.kind == ProcessedSourceEntity.KIND_DONE_SIGNAL_AMBIGUOUS) &&
                    existingByChannel.expiresAt > now &&
                    abs(eventTimestamp - existingByChannel.createdAt) <= ProcessedSourceEntity.DONE_SIGNAL_CROSS_CHANNEL_WINDOW_MILLIS
                ) {
                    continue
                }
            }
            eligibleCodes.add(code)
        }
        if (eligibleCodes.isEmpty()) return 0

        val pendingItems = pickupDao.getPendingItemsSnapshot()
        if (pendingItems.isEmpty()) return 0

        val decision = evaluateAutoMarkPickedUp(
            pendingItems = pendingItems,
            signal = signal.copy(codes = eligibleCodes),
            messageTimestamp = messageTimestamp
        )
        if (decision.matchedIdsByCode.isEmpty() && decision.ambiguousCodes.isEmpty()) {
            return 0
        }

        val targetIds = decision.matchedIdsByCode.values.distinct()
        val expiresAt = maxOf(eventTimestamp, now) + ProcessedSourceEntity.DEFAULT_TTL_MILLIS
        val recordsToInsert = buildList {
            for (code in decision.matchedIdsByCode.keys) {
                val codeFp = ProcessedSourceEntity.computeDoneSignalCodeFingerprint(rawText, messageTimestamp, code)
                if (codeFp.isNotEmpty()) {
                    add(
                        ProcessedSourceEntity(
                            fingerprint = codeFp,
                            kind = ProcessedSourceEntity.KIND_DONE_SIGNAL,
                            createdAt = eventTimestamp,
                            expiresAt = expiresAt
                        )
                    )
                }
                val channelFp = ProcessedSourceEntity.computeDoneSignalChannelFingerprint(rawText, code)
                if (channelFp.isNotEmpty()) {
                    add(
                        ProcessedSourceEntity(
                            fingerprint = channelFp,
                            kind = ProcessedSourceEntity.KIND_DONE_SIGNAL_CHANNEL,
                            createdAt = eventTimestamp,
                            expiresAt = expiresAt
                        )
                    )
                }
            }
            for (code in decision.ambiguousCodes) {
                val codeFp = ProcessedSourceEntity.computeDoneSignalCodeFingerprint(rawText, messageTimestamp, code)
                if (codeFp.isNotEmpty()) {
                    add(
                        ProcessedSourceEntity(
                            fingerprint = codeFp,
                            kind = ProcessedSourceEntity.KIND_DONE_SIGNAL_AMBIGUOUS,
                            createdAt = eventTimestamp,
                            expiresAt = expiresAt
                        )
                    )
                }
                val channelFp = ProcessedSourceEntity.computeDoneSignalChannelFingerprint(rawText, code)
                if (channelFp.isNotEmpty()) {
                    add(
                        ProcessedSourceEntity(
                            fingerprint = channelFp,
                            kind = ProcessedSourceEntity.KIND_DONE_SIGNAL_AMBIGUOUS,
                            createdAt = eventTimestamp,
                            expiresAt = expiresAt
                        )
                    )
                }
            }
        }

        executeInTransaction {
            if (targetIds.isNotEmpty()) {
                pickupDao.updatePickedUpStatusBatch(
                    ids = targetIds,
                    isPickedUp = true,
                    pickedUpAt = eventTimestamp,
                    updatedAt = now
                )
            }
            if (recordsToInsert.isNotEmpty()) {
                pickupDao.insertProcessedSources(recordsToInsert)
            }
        }
        return targetIds.size
    }

    private fun mergeExistingWithParsed(
        existing: PickupItemEntity,
        parsedStationNumber: Int,
        parsedStationRawName: String,
        parsedProductName: String,
        parsedExpressCompany: String = "",
        parsedRawMessage: String,
        parsedSource: String = PickupItemEntity.SOURCE_SMS,
        forcePreferredStation: Boolean = false,
        allowOverwriteAutoRemark: Boolean = false
    ): PickupItemEntity = mergeExistingRecordWithParsed(
        existing = existing,
        parsedStationNumber = parsedStationNumber,
        parsedStationRawName = parsedStationRawName,
        parsedProductName = parsedProductName,
        parsedExpressCompany = parsedExpressCompany,
        parsedRawMessage = parsedRawMessage,
        parsedSource = parsedSource,
        forcePreferredStation = forcePreferredStation,
        allowOverwriteAutoRemark = allowOverwriteAutoRemark
    )

    /**
     * 扫描系统收件箱最近 7 天的历史短信（历史已取件记录永久保存，不再误删真实记录）
     */
    suspend fun scanRecentSmsInbox(
        context: Context,
        daysOverride: Int? = null
    ): Int = withContext(Dispatchers.IO) {
        awaitStartupRecovery()
        ensureWriteAllowed()
        val now = System.currentTimeMillis()

        val hasSmsPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasSmsPermission) return@withContext 0

        val scanDays = daysOverride ?: SettingsDataStore.DEFAULT_SMS_SCAN_DAYS
        val sinceTimestamp = now - scanDays * 24L * 60L * 60L * 1000L
        var cachedSettings = settingsDataStore.settingsFlow.first()

        var totalAffected = 0
        totalAffected += scanSmsProvider(
            context = context,
            sinceTimestamp = sinceTimestamp,
            now = now,
            getSettings = { cachedSettings },
            onStationRulesUpdated = { updatedRules ->
                cachedSettings = cachedSettings.copy(stationRules = updatedRules)
            }
        )
        totalAffected += scanMmsProvider(
            context = context,
            sinceTimestamp = sinceTimestamp,
            now = now,
            getSettings = { cachedSettings },
            onStationRulesUpdated = { updatedRules ->
                cachedSettings = cachedSettings.copy(stationRules = updatedRules)
            }
        )

        ingestMutex.withLock {
            ensureWriteAllowed()
            pickupDao.pruneExpiredProcessedSources(now)
        }

        totalAffected
    }

    /**
     * 扫描手机内所有时间的历史短信与彩信以补全历史包裹统计：
     * - 按 7 天分流：7 天前的老短信直接按短信原时间归入「历史包裹（已取）」，近 7 天新发现的放入「待取」；
     * - 绝不触发自动新建快递房，仅匹配现有快递房规则（未匹配归入待分类，仍保留原驿站名供搜索）；
     * - [includeDismissed] 为 false 时尊重已删/清空墓碑，为 true 时允许从短信重新补录已删记录并清理旧墓碑；
     * - 任何已在库中的记录均按不可变指纹与前后 7 天窗口严格去重，绝不重复记账。
     */
    suspend fun scanAllTimeSmsInbox(
        context: Context,
        includeDismissed: Boolean = false,
        onProgress: ((AllTimeSmsScanProgress) -> Unit)? = null
    ): AllTimeSmsScanResult = withContext(Dispatchers.IO) {
        awaitStartupRecovery()
        ensureWriteAllowed()
        val now = System.currentTimeMillis()
        val hasSmsPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasSmsPermission) {
            return@withContext AllTimeSmsScanResult(
                scannedMessages = 0,
                totalMessages = 0,
                addedHistoryCount = 0,
                addedPendingCount = 0,
                permissionDenied = true
            )
        }

        val sevenDaysCutoff = now - RETENTION_SEVEN_DAYS_MILLIS
        val settingsSnapshot = settingsDataStore.settingsFlow.first()

        val smsProjection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )
        val smsSortOrder = "${Telephony.Sms.DATE} ASC"
        val nonOutgoingSelection = "${Telephony.Sms.TYPE} NOT IN (2, 3, 4, 5, 6)"
        var smsQueryError: String? = null
        val smsCursor = try {
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                smsProjection,
                nonOutgoingSelection,
                null,
                smsSortOrder
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            smsQueryError = e.message ?: e.javaClass.simpleName
            null
        } ?: try {
            val fallback = context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                smsProjection,
                null,
                null,
                smsSortOrder
            )
            if (fallback != null) smsQueryError = null
            fallback
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            smsQueryError = e.message ?: e.javaClass.simpleName
            null
        }

        var scannedMessages = 0
        val batchCounter = AllTimeScanBatchCounter()
        var failedMessages = 0
        var isComplete = true
        var errorMessage: String? = null
        var totalMessages = 0

        fun emitProgress(force: Boolean = false) {
            if (onProgress == null) return
            if (force || scannedMessages == totalMessages || scannedMessages % 20 == 0) {
                onProgress(
                    AllTimeSmsScanProgress(
                        scannedMessages = scannedMessages,
                        totalMessages = maxOf(totalMessages, scannedMessages),
                        addedHistoryCount = batchCounter.addedHistoryCount,
                        addedPendingCount = batchCounter.addedPendingCount
                    )
                )
            }
        }

        // 从打开 smsCursor 起即纳入 try-finally，避免 mmsCount / emitProgress 期间取消或抛错导致 CursorWindow 泄漏
        var abortedByPersistenceError = false
        try {
            val smsCount = smsCursor?.count?.coerceAtLeast(0) ?: 0
            val mmsCount = try {
                context.contentResolver.query(
                    Telephony.Mms.Inbox.CONTENT_URI,
                    arrayOf(Telephony.Mms._ID),
                    null,
                    null,
                    null
                )?.use { it.count.coerceAtLeast(0) } ?: 0
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                0
            }
            totalMessages = smsCount + mmsCount
            emitProgress(force = true)

            if (smsCursor == null) {
                isComplete = false
                errorMessage = smsQueryError?.let { "无法读取系统短信：$it" } ?: "无法访问系统短信收件箱"
            } else {
                val addressIdx = smsCursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = smsCursor.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = smsCursor.getColumnIndex(Telephony.Sms.DATE)

                while (true) {
                    currentCoroutineContext().ensureActive()
                    val hasNext = try {
                        smsCursor.moveToNext()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        isComplete = false
                        errorMessage = "读取系统短信中断：${e.message ?: e.javaClass.simpleName}"
                        false
                    }
                    if (!hasNext) break

                    var hadAddition = false
                    try {
                        val address = if (addressIdx >= 0) smsCursor.getString(addressIdx).orEmpty() else ""
                        val body = if (bodyIdx >= 0) smsCursor.getString(bodyIdx).orEmpty() else ""
                        val rawDate = if (dateIdx >= 0) smsCursor.getLong(dateIdx) else now
                        val date = normalizeProviderTimestampMillis(rawDate, now)

                        if (body.isNotBlank()) {
                            val outcome = ingestHistoryScanMessage(
                                rawText = body,
                                senderOrPackage = address,
                                messageTimestamp = date,
                                sevenDaysCutoff = sevenDaysCutoff,
                                now = now,
                                settingsSnapshot = settingsSnapshot,
                                includeDismissed = includeDismissed
                            )
                            if (batchCounter.record(outcome)) {
                                hadAddition = true
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: HistoryMessageParseException) {
                        // 单条坏消息解析异常：跳过并计数，继续扫描后续短信
                        failedMessages++
                    } catch (e: Exception) {
                        // 数据库写入或持久层异常：立即中止扫描并汇报不完整状态
                        isComplete = false
                        abortedByPersistenceError = true
                        errorMessage = "保存扫描结果失败：${e.message ?: e.javaClass.simpleName}"
                        break
                    }
                    scannedMessages++
                    emitProgress(force = hadAddition)
                }
            }
        } finally {
            runCatching { smsCursor?.close() }
        }

        if (!abortedByPersistenceError) {
            val mmsProjection = arrayOf(
                Telephony.Mms._ID,
                Telephony.Mms.DATE,
                Telephony.Mms.SUBJECT
            )
            val mmsSortOrder = "${Telephony.Mms.DATE} ASC"
            val mmsCursor = try {
                context.contentResolver.query(
                    Telephony.Mms.Inbox.CONTENT_URI,
                    mmsProjection,
                    null,
                    null,
                    mmsSortOrder
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // 部分定制 ROM 不开放 MMS ContentProvider，不视为 SMS 主链路失败
                null
            }
            if (mmsCursor != null) {
                try {
                    val idIdx = mmsCursor.getColumnIndex(Telephony.Mms._ID)
                    val dateIdx = mmsCursor.getColumnIndex(Telephony.Mms.DATE)
                    val subjectIdx = mmsCursor.getColumnIndex(Telephony.Mms.SUBJECT)

                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val hasNext = try {
                            mmsCursor.moveToNext()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            isComplete = false
                            errorMessage = errorMessage ?: "读取彩信中断：${e.message ?: e.javaClass.simpleName}"
                            false
                        }
                        if (!hasNext) break

                        var hadAddition = false
                        try {
                            if (idIdx >= 0) {
                                val mmsId = mmsCursor.getLong(idIdx)
                                val rawDate = if (dateIdx >= 0) mmsCursor.getLong(dateIdx) else now
                                val timestampMs = normalizeProviderTimestampMillis(rawDate, now)
                                val subject = if (subjectIdx >= 0) mmsCursor.getString(subjectIdx).orEmpty().trim() else ""
                                val bodyText = readMmsPlainTextParts(context, mmsId)
                                val combined = listOf(subject, bodyText)
                                    .filter { it.isNotBlank() }
                                    .joinToString("\n")
                                if (combined.isNotBlank()) {
                                    val outcome = ingestHistoryScanMessage(
                                        rawText = combined,
                                        senderOrPackage = "MMS",
                                        messageTimestamp = timestampMs,
                                        sevenDaysCutoff = sevenDaysCutoff,
                                        now = now,
                                        settingsSnapshot = settingsSnapshot,
                                        includeDismissed = includeDismissed
                                    )
                                    if (batchCounter.record(outcome)) {
                                        hadAddition = true
                                    }
                                }
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: HistoryMessageParseException) {
                            failedMessages++
                        } catch (e: Exception) {
                            isComplete = false
                            errorMessage = "保存彩信扫描结果失败：${e.message ?: e.javaClass.simpleName}"
                            break
                        }
                        scannedMessages++
                        emitProgress(force = hadAddition)
                    }
                } finally {
                    runCatching { mmsCursor.close() }
                }
            }
        }

        if (isComplete) {
            runCatching {
                ingestMutex.withLock {
                    ensureWriteAllowed()
                    pickupDao.pruneExpiredProcessedSources(now)
                }
            }
        }

        val finalTotal = maxOf(totalMessages, scannedMessages)
        onProgress?.invoke(
            AllTimeSmsScanProgress(
                scannedMessages = scannedMessages,
                totalMessages = finalTotal,
                addedHistoryCount = batchCounter.addedHistoryCount,
                addedPendingCount = batchCounter.addedPendingCount
            )
        )

        AllTimeSmsScanResult(
            scannedMessages = scannedMessages,
            totalMessages = finalTotal,
            addedHistoryCount = batchCounter.addedHistoryCount,
            addedPendingCount = batchCounter.addedPendingCount,
            permissionDenied = false,
            failedMessages = failedMessages,
            isComplete = isComplete,
            errorMessage = errorMessage
        )
    }

    /**
     * 供 JVM 单元测试验证异常隔离、单条跳过、持久化中止与进度回调的核心批次扫描器（与生产共用 AllTimeScanBatchCounter）。
     */
    internal suspend fun scanAllTimeMessagesBatch(
        messages: List<HistoryScanRawMessage>,
        sevenDaysCutoff: Long,
        now: Long,
        settingsSnapshot: AppSettings,
        includeDismissed: Boolean,
        parserOverride: ((String, List<StationRule>, List<String>) -> List<ParsedPickupResult>)? = null,
        onProgress: ((AllTimeSmsScanProgress) -> Unit)? = null
    ): AllTimeSmsScanResult {
        val totalMessages = messages.size
        var scannedMessages = 0
        val batchCounter = AllTimeScanBatchCounter()
        var failedMessages = 0
        var isComplete = true
        var errorMessage: String? = null

        for (msg in messages) {
            currentCoroutineContext().ensureActive()
            var hadAddition = false
            try {
                if (msg.rawText.isNotBlank()) {
                    val outcome = ingestHistoryScanMessage(
                        rawText = msg.rawText,
                        senderOrPackage = msg.senderOrPackage,
                        messageTimestamp = msg.messageTimestamp,
                        sevenDaysCutoff = sevenDaysCutoff,
                        now = now,
                        settingsSnapshot = settingsSnapshot,
                        includeDismissed = includeDismissed,
                        parserOverride = parserOverride
                    )
                    if (batchCounter.record(outcome)) {
                        hadAddition = true
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: HistoryMessageParseException) {
                failedMessages++
            } catch (e: Exception) {
                isComplete = false
                errorMessage = "保存扫描结果失败：${e.message ?: e.javaClass.simpleName}"
                break
            }
            scannedMessages++
            if (onProgress != null && (hadAddition || scannedMessages == totalMessages || scannedMessages % 20 == 0)) {
                onProgress(
                    AllTimeSmsScanProgress(
                        scannedMessages = scannedMessages,
                        totalMessages = totalMessages,
                        addedHistoryCount = batchCounter.addedHistoryCount,
                        addedPendingCount = batchCounter.addedPendingCount
                    )
                )
            }
        }

        return AllTimeSmsScanResult(
            scannedMessages = scannedMessages,
            totalMessages = totalMessages,
            addedHistoryCount = batchCounter.addedHistoryCount,
            addedPendingCount = batchCounter.addedPendingCount,
            permissionDenied = false,
            failedMessages = failedMessages,
            isComplete = isComplete,
            errorMessage = errorMessage
        )
    }

    private class HistoryMessageParseException(cause: Throwable) : Exception(cause)

    /**
     * 全量历史扫描单条消息处理核心（供真实扫描与 JVM 单测直接复用）：
     * - 7 天前（messageTimestamp < sevenDaysCutoff）：按短信原时间推定归档为历史已取件（isAutoArchived = true），跳过自动核销与自动建站；
     * - 近 7 天内（messageTimestamp >= sevenDaysCutoff）：允许按设置执行保守自动核销，不自动建站；
     *   若同窗命中 7 天前推定归档记录（如 8 天前到件 + 6 天前催取），将其平滑升级恢复为待取件，保证正反扫描顺序完全一致；
     * - 合并已有记录时共用第二来源指纹登记逻辑，删除后不会因第二条催取短信复活；
     * - 明确区分解析异常（HistoryMessageParseException，单条跳过）与持久层异常（直接上抛中止）。
     */
    internal suspend fun ingestHistoryScanMessage(
        rawText: String,
        senderOrPackage: String,
        messageTimestamp: Long,
        sevenDaysCutoff: Long,
        now: Long,
        settingsSnapshot: AppSettings,
        includeDismissed: Boolean,
        parserOverride: ((String, List<StationRule>, List<String>) -> List<ParsedPickupResult>)? = null
    ): HistorySmsIngestOutcome {
        val archiveAsHistory = messageTimestamp < sevenDaysCutoff
        val stationRules = settingsSnapshot.stationRules
        val excludedCodeTokens = settingsSnapshot.excludedCodeTokens

        // 仅近 7 天内的短信允许在开启开关时触发已取自动核销；7 天前的旧签收短信绝不干扰现有待取件
        if (!archiveAsHistory && settingsSnapshot.autoMarkPickedUpOnDoneNotification) {
            val doneSignal = try {
                PickupMessageParser.parsePickedUpDoneSignal(
                    rawText = rawText,
                    stationRules = stationRules,
                    excludedCodeTokens = excludedCodeTokens
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw HistoryMessageParseException(e)
            }
            if (doneSignal != null) {
                val autoMarkedCount = applyPickedUpDoneSignal(
                    rawText = rawText,
                    signal = doneSignal,
                    messageTimestamp = messageTimestamp
                )
                if (autoMarkedCount > 0) {
                    return HistorySmsIngestOutcome()
                }
            }
        }

        // 严禁自动新建快递房：仅按当前已配置的 stationRules 匹配，未匹配的一律保持 stationNumber = 0
        val parsedList = try {
            if (parserOverride != null) {
                parserOverride(rawText, stationRules, excludedCodeTokens)
            } else {
                PickupMessageParser.parse(
                    rawText = rawText,
                    stationRules = stationRules,
                    excludedCodeTokens = excludedCodeTokens
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw HistoryMessageParseException(e)
        }
        if (parsedList.isEmpty()) return HistorySmsIngestOutcome()

        return ingestMutex.withLock {
            ensureWriteAllowed()
            var addedHistory = 0
            var addedPending = 0
            val newlyCreatedAutoArchivedIds = mutableListOf<Long>()
            val promotedOrAbsorbedAutoArchivedIds = mutableListOf<Long>()
            val windowMin = (messageTimestamp - RETENTION_SEVEN_DAYS_MILLIS).coerceAtLeast(0L)
            val windowMax = messageTimestamp + RETENTION_SEVEN_DAYS_MILLIS

            for (parsed in parsedList) {
                val normCode = ProcessedSourceEntity.normalizeCode(parsed.code)
                val sourceFingerprint = ProcessedSourceEntity.computeParcelSourceFingerprint(
                    rawMessage = parsed.rawMessage,
                    createdAt = messageTimestamp,
                    originalCode = normCode
                )

                // 1. 来源墓碑检查：默认尊重已删/清空记录；用户勾选「重新导入已删除/清空的记录」时跳过拦截
                var hadDismissedTombstone = false
                if (sourceFingerprint.isNotEmpty()) {
                    val tombstone = pickupDao.findProcessedSource(sourceFingerprint)
                    if (tombstone != null && tombstone.kind == ProcessedSourceEntity.KIND_DISMISSED_PARCEL) {
                        if (!includeDismissed) {
                            continue
                        }
                        hadDismissedTombstone = true
                    }
                }

                // 2. 不可变来源指纹精确去重
                val matchedByFingerprint = if (sourceFingerprint.isNotEmpty()) {
                    pickupDao.findBySourceFingerprint(sourceFingerprint)
                } else {
                    null
                }

                // 3. 前后 7 天窗口同码去重（待取件支持按最近活跃时间连续衔接跨 7 天催取；真实已核销仍按 60s 复用旧码）
                val windowCandidates = if (matchedByFingerprint == null) {
                    pickupDao.findByCodeInWindow(
                        normalizedCode = normCode,
                        minTimestamp = windowMin,
                        maxTimestamp = windowMax
                    )
                } else {
                    emptyList()
                }
                val matchedExisting = matchedByFingerprint ?: if (archiveAsHistory) {
                    resolveDuplicateMatchForHistoryArchive(
                        windowCandidates = windowCandidates,
                        parsedStationNumber = parsed.stationNumber,
                        messageTimestamp = messageTimestamp
                    )
                } else {
                    resolveDuplicateMatch(
                        recentCandidates = windowCandidates,
                        parsedStationNumber = parsed.stationNumber,
                        messageTimestamp = messageTimestamp
                    )
                }

                if (matchedExisting != null) {
                    val isPrimarySourceMatch =
                        matchedExisting.sourceFingerprint.isEmpty() ||
                            sourceFingerprint == matchedExisting.sourceFingerprint

                    // 跨 7 天分界一致性：近 7 天短信命中了 7 天前推定归档记录（如 8 天前到件 + 6 天前催取），
                    // 在同一事务内登记第二来源指纹并升级恢复为待取；作为第二来源合并时绝不误删刚写入的防复活墓碑
                    if (!archiveAsHistory && matchedExisting.isPickedUp && matchedExisting.isAutoArchived) {
                        val promoted = mergeExistingItemFields(
                            existing = matchedExisting.copy(
                                isPickedUp = false,
                                pickedUpAt = null,
                                isAutoArchived = false,
                                createdAt = minOf(matchedExisting.createdAt, messageTimestamp),
                                updatedAt = maxOf(matchedExisting.updatedAt, messageTimestamp)
                            ),
                            parsed = parsed,
                            source = PickupItemEntity.SOURCE_SMS,
                            sourceFingerprint = sourceFingerprint,
                            normCode = normCode,
                            messageTimestamp = messageTimestamp,
                            forcePreferredStation = false,
                            allowOverwriteAutoRemark = false
                        )
                        executeInTransaction {
                            recordSecondarySourceFingerprintIfNeeded(
                                sourceFingerprint = sourceFingerprint,
                                existing = matchedExisting,
                                messageTimestamp = messageTimestamp
                            )
                            pickupDao.update(promoted)
                            if (hadDismissedTombstone && sourceFingerprint.isNotEmpty() && isPrimarySourceMatch) {
                                pickupDao.deleteProcessedSourceByFingerprint(sourceFingerprint)
                            }
                        }
                        addedPending++
                        promotedOrAbsorbedAutoArchivedIds.add(matchedExisting.id)
                        continue
                    }

                    if (archiveAsHistory || matchedExisting.isPickedUp) {
                        // 在同一事务内同步登记第二来源指纹并合并缺失字段（若是 7 天前旧短信补合近 7 天待取件，同步回填更早到件时间）
                        val mergedPending = if (archiveAsHistory && !matchedExisting.isPickedUp) {
                            mergeExistingItemFields(
                                existing = matchedExisting,
                                parsed = parsed,
                                source = PickupItemEntity.SOURCE_SMS,
                                sourceFingerprint = sourceFingerprint,
                                normCode = normCode,
                                messageTimestamp = messageTimestamp,
                                forcePreferredStation = false,
                                allowOverwriteAutoRemark = false
                            )
                        } else {
                            matchedExisting
                        }
                        executeInTransaction {
                            recordSecondarySourceFingerprintIfNeeded(
                                sourceFingerprint = sourceFingerprint,
                                existing = matchedExisting,
                                messageTimestamp = messageTimestamp
                            )
                            if (mergedPending != matchedExisting) {
                                pickupDao.update(mergedPending)
                            }
                        }
                        continue
                    }

                    // 近 7 天内已存在的待取件：在同一事务中登记第二来源指纹、吸收被桥接的同窗推定归档并更新待取件
                    val redundantAutoArchives = findRedundantAutoArchivesToAbsorb(
                        candidates = windowCandidates,
                        primaryPending = matchedExisting,
                        parsedStationNumber = parsed.stationNumber,
                        messageTimestamp = messageTimestamp
                    )
                    val earliestArchiveCreatedAt = redundantAutoArchives.minOfOrNull { it.createdAt }
                    val baseForMerge = if (earliestArchiveCreatedAt != null && earliestArchiveCreatedAt < matchedExisting.createdAt) {
                        matchedExisting.copy(createdAt = earliestArchiveCreatedAt)
                    } else {
                        matchedExisting
                    }
                    val merged = mergeExistingItemFields(
                        existing = baseForMerge,
                        parsed = parsed,
                        source = PickupItemEntity.SOURCE_SMS,
                        sourceFingerprint = sourceFingerprint,
                        normCode = normCode,
                        messageTimestamp = messageTimestamp,
                        forcePreferredStation = false,
                        allowOverwriteAutoRemark = false
                    )
                    executeInTransaction {
                        recordSecondarySourceFingerprintIfNeeded(
                            sourceFingerprint = sourceFingerprint,
                            existing = matchedExisting,
                            messageTimestamp = messageTimestamp
                        )
                        for (archive in redundantAutoArchives) {
                            recordSecondarySourceFingerprintIfNeeded(
                                sourceFingerprint = archive.sourceFingerprint,
                                existing = matchedExisting,
                                messageTimestamp = archive.createdAt
                            )
                            pickupDao.deleteById(archive.id)
                        }
                        if (merged != matchedExisting) {
                            pickupDao.update(merged)
                        }
                    }
                    for (archive in redundantAutoArchives) {
                        promotedOrAbsorbedAutoArchivedIds.add(archive.id)
                    }
                    continue
                }

                // 4. 新发现记录入库：7 天前以短信原时间推定归档为历史包裹，近 7 天作为待取件入库
                if (archiveAsHistory) {
                    var insertedId = 0L
                    executeInTransaction {
                        insertedId = pickupDao.insert(
                            PickupItemEntity(
                                code = parsed.code,
                                normalizedCode = normCode,
                                stationNumber = parsed.stationNumber,
                                stationRawName = parsed.stationRawName,
                                subLocation = "",
                                expressCompany = parsed.courierName,
                                productName = parsed.productName,
                                isCustomRemark = false,
                                rawMessage = parsed.rawMessage,
                                source = PickupItemEntity.SOURCE_SMS,
                                senderOrPackage = senderOrPackage,
                                originalCode = normCode,
                                sourceFingerprint = sourceFingerprint,
                                isPickedUp = true,
                                pickedUpAt = messageTimestamp,
                                isAutoArchived = true,
                                createdAt = messageTimestamp,
                                updatedAt = messageTimestamp
                            )
                        )
                        if (hadDismissedTombstone && sourceFingerprint.isNotEmpty()) {
                            pickupDao.deleteProcessedSourceByFingerprint(sourceFingerprint)
                        }
                    }
                    if (insertedId > 0L) {
                        newlyCreatedAutoArchivedIds.add(insertedId)
                    }
                    addedHistory++
                } else {
                    executeInTransaction {
                        pickupDao.insert(
                            PickupItemEntity(
                                code = parsed.code,
                                normalizedCode = normCode,
                                stationNumber = parsed.stationNumber,
                                stationRawName = parsed.stationRawName,
                                subLocation = "",
                                expressCompany = parsed.courierName,
                                productName = parsed.productName,
                                isCustomRemark = false,
                                rawMessage = parsed.rawMessage,
                                source = PickupItemEntity.SOURCE_SMS,
                                senderOrPackage = senderOrPackage,
                                originalCode = normCode,
                                sourceFingerprint = sourceFingerprint,
                                isPickedUp = false,
                                pickedUpAt = null,
                                isAutoArchived = false,
                                createdAt = messageTimestamp,
                                updatedAt = messageTimestamp
                            )
                        )
                        if (hadDismissedTombstone && sourceFingerprint.isNotEmpty()) {
                            pickupDao.deleteProcessedSourceByFingerprint(sourceFingerprint)
                        }
                    }
                    addedPending++
                }
            }

            HistorySmsIngestOutcome(
                addedHistoryCount = addedHistory,
                addedPendingCount = addedPending,
                newlyCreatedAutoArchivedIds = newlyCreatedAutoArchivedIds,
                promotedOrAbsorbedAutoArchivedIds = promotedOrAbsorbedAutoArchivedIds
            )
        }
    }

    /**
     * 扫描系统 SMS 表：优先扫描 content://sms 中所有非发件/草稿类型，失败时回退标准 content://sms/inbox。
     */
    private suspend fun scanSmsProvider(
        context: Context,
        sinceTimestamp: Long,
        now: Long,
        getSettings: () -> AppSettings,
        onStationRulesUpdated: (List<StationRule>) -> Unit
    ): Int {
        val projection = arrayOf(
            Telephony.Sms._ID,
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )
        val sortOrder = "${Telephony.Sms.DATE} ASC"
        val nonOutgoingSelection = "${Telephony.Sms.DATE} >= ? AND ${Telephony.Sms.TYPE} NOT IN (2, 3, 4, 5, 6)"
        val inboxSelection = "${Telephony.Sms.DATE} >= ?"
        val selectionArgs = arrayOf(sinceTimestamp.toString())

        val cursor = try {
            context.contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                projection,
                nonOutgoingSelection,
                selectionArgs,
                sortOrder
            )
        } catch (_: Exception) {
            null
        } ?: try {
            context.contentResolver.query(
                Telephony.Sms.Inbox.CONTENT_URI,
                projection,
                inboxSelection,
                selectionArgs,
                sortOrder
            )
        } catch (_: Exception) {
            null
        } ?: return 0

        var totalAffected = 0
        try {
            cursor.use { c ->
                val addressIdx = c.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = c.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = c.getColumnIndex(Telephony.Sms.DATE)

                while (c.moveToNext()) {
                    val address = if (addressIdx >= 0) c.getString(addressIdx).orEmpty() else ""
                    val body = if (bodyIdx >= 0) c.getString(bodyIdx).orEmpty() else ""
                    val rawDate = if (dateIdx >= 0) c.getLong(dateIdx) else now
                    val date = normalizeProviderTimestampMillis(rawDate, now)

                    if (body.isNotBlank()) {
                        val snap = getSettings()
                        totalAffected += ingestRawMessage(
                            rawText = body,
                            source = PickupItemEntity.SOURCE_SMS,
                            senderOrPackage = address,
                            messageTimestamp = date,
                            preloadedStationRules = snap.stationRules,
                            preloadedExcludedTokens = snap.excludedCodeTokens,
                            preloadedSettings = snap,
                            onStationRulesUpdated = onStationRulesUpdated
                        )
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 忽略特定定制 ROM ContentProvider 异常
        }
        return totalAffected
    }

    /**
     * 补充扫描系统 MMS 收件箱（content://mms/inbox + content://mms/part）
     */
    private suspend fun scanMmsProvider(
        context: Context,
        sinceTimestamp: Long,
        now: Long,
        getSettings: () -> AppSettings,
        onStationRulesUpdated: (List<StationRule>) -> Unit
    ): Int {
        var totalAffected = 0
        val sinceSeconds = sinceTimestamp / 1000L
        val mmsProjection = arrayOf(
            Telephony.Mms._ID,
            Telephony.Mms.DATE,
            Telephony.Mms.SUBJECT
        )
        val mmsSelection = "${Telephony.Mms.DATE} >= ?"
        val mmsSelectionArgs = arrayOf(sinceSeconds.toString())
        val mmsSortOrder = "${Telephony.Mms.DATE} ASC"

        try {
            context.contentResolver.query(
                Telephony.Mms.Inbox.CONTENT_URI,
                mmsProjection,
                mmsSelection,
                mmsSelectionArgs,
                mmsSortOrder
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(Telephony.Mms._ID)
                val dateIdx = cursor.getColumnIndex(Telephony.Mms.DATE)
                val subjectIdx = cursor.getColumnIndex(Telephony.Mms.SUBJECT)

                while (cursor.moveToNext()) {
                    if (idIdx < 0) continue
                    val mmsId = cursor.getLong(idIdx)
                    val rawDate = if (dateIdx >= 0) cursor.getLong(dateIdx) else now
                    val timestampMs = normalizeProviderTimestampMillis(rawDate, now)
                    val subject = if (subjectIdx >= 0) cursor.getString(subjectIdx).orEmpty().trim() else ""
                    val bodyText = readMmsPlainTextParts(context, mmsId)
                    val combined = listOf(subject, bodyText)
                        .filter { it.isNotBlank() }
                        .joinToString("\n")
                    if (combined.isNotBlank()) {
                        val snap = getSettings()
                        totalAffected += ingestRawMessage(
                            rawText = combined,
                            source = PickupItemEntity.SOURCE_SMS,
                            senderOrPackage = "MMS",
                            messageTimestamp = timestampMs,
                            preloadedStationRules = snap.stationRules,
                            preloadedExcludedTokens = snap.excludedCodeTokens,
                            preloadedSettings = snap,
                            onStationRulesUpdated = onStationRulesUpdated
                        )
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 忽略特定定制 ROM 不支持 MMS 查询的异常
        }
        return totalAffected
    }

    private fun readMmsPlainTextParts(context: Context, mmsId: Long): String {
        val parts = mutableListOf<String>()
        val partUri = Uri.parse("content://mms/part")
        val projection = arrayOf("_id", "ct", "text", "_data")
        try {
            context.contentResolver.query(
                partUri,
                projection,
                "mid = ?",
                arrayOf(mmsId.toString()),
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex("_id")
                val ctIdx = cursor.getColumnIndex("ct")
                val textIdx = cursor.getColumnIndex("text")
                val dataIdx = cursor.getColumnIndex("_data")

                while (cursor.moveToNext()) {
                    val contentType = if (ctIdx >= 0) cursor.getString(ctIdx).orEmpty().lowercase() else ""
                    if (contentType != "text/plain" && !contentType.startsWith("text/plain;")) {
                        continue
                    }
                    val inlineText = if (textIdx >= 0) cursor.getString(textIdx).orEmpty().trim() else ""
                    if (inlineText.isNotEmpty()) {
                        parts.add(inlineText)
                    } else if (idIdx >= 0 && dataIdx >= 0 && !cursor.getString(dataIdx).isNullOrBlank()) {
                        val partId = cursor.getLong(idIdx)
                        val streamText = readMmsPartStreamUtf8(context, partId)
                        if (streamText.isNotEmpty()) {
                            parts.add(streamText)
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
        return parts.joinToString("\n")
    }

    private fun readMmsPartStreamUtf8(context: Context, partId: Long): String {
        return try {
            val uri = Uri.parse("content://mms/part/$partId")
            context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val chunk = ByteArray(1024)
                var totalRead = 0
                while (totalRead < MAX_MMS_TEXT_PART_BYTES) {
                    val toRead = minOf(chunk.size, MAX_MMS_TEXT_PART_BYTES - totalRead)
                    val read = input.read(chunk, 0, toRead)
                    if (read <= 0) break
                    out.write(chunk, 0, read)
                    totalRead += read
                }
                if (totalRead > 0) out.toString(Charsets.UTF_8.name()).trim() else ""
            }.orEmpty()
        } catch (_: Exception) {
            ""
        }
    }

    /**
     * 重新应用当前识别规则到所有未取件记录（当用户修改了识别规则或增删了快递房时自动重分类）
     */
    suspend fun reapplyStationRules() = withContext(Dispatchers.IO) {
        withWriteLock {
            reapplyStationRulesLocked()
        }
    }

    /**
     * 在同一恢复写锁保护下原子导入识别规则口令并重新归类待取包裹：
     * - 恢复锁定态直接抛出 RecoveryWriteBlockedException，绝不改写 DataStore；
     * - 全部包裹重归类更新在同一个 Room 事务内执行，任一条失败即整体回滚；
     * - 若事务失败，在 NonCancellable 中恢复旧规则 JSON 并显式检查恢复结果（恢复失败附带抛出，不吞异常）。
     */
    suspend fun importStationRulesTokenAtomically(rawText: String): Int = withContext(Dispatchers.IO) {
        val parsed = SettingsDataStore.parseStationRulesTokenStrict(rawText) ?: return@withContext 0
        if (parsed.isEmpty()) return@withContext 0
        withWriteLock {
            val previousRawJson = settingsDataStore.captureStationRulesRawJson()
            val importedCount = settingsDataStore.importStationRulesToken(rawText)
            if (importedCount <= 0) return@withWriteLock 0
            try {
                reapplyStationRulesLocked()
                importedCount
            } catch (err: Throwable) {
                withContext(kotlinx.coroutines.NonCancellable) {
                    try {
                        settingsDataStore.restoreStationRulesRawJson(previousRawJson)
                    } catch (rollbackErr: Throwable) {
                        err.addSuppressed(rollbackErr)
                    }
                }
                throw err
            }
        }
    }

    private suspend fun reapplyStationRulesLocked() {
        val settings = settingsDataStore.settingsFlow.first()
        val activeNumbers = settings.stationRules.map { it.stationNumber }.toSet()
        val pendingItems = pickupDao.getPendingItemsSnapshot()
        val now = System.currentTimeMillis()
        val updates = ArrayList<PickupItemEntity>()
        for (item in pendingItems) {
            val isManualStationLocked = item.stationRawName == PickupItemEntity.STATION_MANUAL_LOCK_TAG ||
                (item.source == PickupItemEntity.SOURCE_MANUAL && item.senderOrPackage == "user")
            if (isManualStationLocked) {
                if (item.stationNumber > 0 && item.stationNumber !in activeNumbers) {
                    updates.add(
                        item.copy(
                            stationNumber = 0,
                            stationRawName = "",
                            updatedAt = now
                        )
                    )
                }
                continue
            }
            val (matchedNum, matchedRaw) = PickupMessageParser.matchStation(
                text = item.rawMessage,
                stationRules = settings.stationRules
            )
            val newStation = if (matchedNum in activeNumbers) matchedNum else 0
            val newRawName = if (newStation > 0) matchedRaw else ""
            if (newStation != item.stationNumber || newRawName != item.stationRawName) {
                updates.add(
                    item.copy(
                        stationNumber = newStation,
                        stationRawName = newRawName,
                        updatedAt = now
                    )
                )
            }
        }
        if (updates.isNotEmpty()) {
            executeInTransaction {
                for (updated in updates) {
                    pickupDao.update(updated)
                }
            }
        }
    }

    /**
     * 新增误识别屏蔽词后，顺手清理当前待取列表中由短信解析命中该屏蔽词的误识别记录（不删除用户手动录入项）
     */
    suspend fun purgePendingItemsMatchingExcludedToken(token: String): Int = withContext(Dispatchers.IO) {
        val cleaned = SettingsDataStore.normalizeExcludedToken(token).uppercase()
        if (cleaned.isEmpty()) return@withContext 0
        withWriteLock {
            val pendingItems = pickupDao.getPendingItemsSnapshot()
            val toDelete = pendingItems.filter { item ->
                (item.source == PickupItemEntity.SOURCE_SMS ||
                    item.source == PickupItemEntity.SOURCE_NOTIFICATION) &&
                    ProcessedSourceEntity.normalizeCode(item.code) == cleaned
            }
            if (toDelete.isNotEmpty()) {
                pickupDao.deleteByIds(toDelete.map { it.id })
            }
            toDelete.size
        }
    }

    /**
     * 批量确认已取件（确认后从待取列表中消失，并永久保存至本地历史包裹）
     */
    suspend fun confirmPickedUpBatch(ids: List<Long>) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        withWriteLock {
            val now = System.currentTimeMillis()
            pickupDao.updatePickedUpStatusBatch(
                ids = ids,
                isPickedUp = true,
                pickedUpAt = now,
                updatedAt = now
            )
        }
    }

    /**
     * 撤销已取件操作，立即恢复到待取列表
     */
    suspend fun undoPickedUpBatch(ids: List<Long>) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        withWriteLock {
            val now = System.currentTimeMillis()
            pickupDao.updatePickedUpStatusBatch(
                ids = ids,
                isPickedUp = false,
                pickedUpAt = null,
                updatedAt = now
            )
        }
    }

    /**
     * 手动备注或修改商品名称（清空备注也保持 isCustomRemark = true，防止下次扫描短信重新回填）
     */
    suspend fun updateProductRemark(itemId: Long, productName: String) = withContext(Dispatchers.IO) {
        val cleaned = productName.trim()
        withWriteLock {
            pickupDao.updateProductName(
                id = itemId,
                productName = cleaned,
                isCustomRemark = true,
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    /**
     * 批量将待分类快递移至指定快递房（带同快递房重码冲突保护，并标记 STATION_MANUAL_LOCK_TAG 防止后续重扫掉回待分类）
     */
    suspend fun moveItemsToStation(itemIds: List<Long>, targetStationNumber: Int): Int = withContext(Dispatchers.IO) {
        if (itemIds.isEmpty() || targetStationNumber <= 0) return@withContext 0
        val safeStation = targetStationNumber.coerceIn(1, 100)
        val now = System.currentTimeMillis()
        withWriteLock {
            var movedCount = 0
            for (id in itemIds) {
                val current = pickupDao.findById(id) ?: continue
                if (current.isPickedUp || current.stationNumber == safeStation) continue
                val recentCandidates = pickupDao.findRecentByCode(
                    normalizedCode = ProcessedSourceEntity.normalizeCode(current.code),
                    sinceTimestamp = now - RETENTION_SEVEN_DAYS_MILLIS
                )
                val conflict = recentCandidates.any { other ->
                    other.id != current.id &&
                        !other.isPickedUp &&
                        other.stationNumber == safeStation
                }
                if (conflict) {
                    continue
                }
                pickupDao.update(
                    current.copy(
                        stationNumber = safeStation,
                        stationRawName = PickupItemEntity.STATION_MANUAL_LOCK_TAG,
                        updatedAt = now
                    )
                )
                movedCount++
            }
            movedCount
        }
    }

    /**
     * 在详情/编辑弹窗中原子更新取件码、归属快递房、商品备注与独立二级位置：
     * - 二级位置写入独立 subLocation 列，绝不再篡改 rawMessage；
     * - 保持 originalCode 与 sourceFingerprint 不可变，修改取件码后重扫原短信不会插回旧码。
     */
    suspend fun saveItemDetailChanges(
        itemId: Long,
        code: String,
        codeChanged: Boolean,
        stationNumber: Int,
        stationChanged: Boolean,
        productRemark: String,
        remarkChanged: Boolean,
        subLocation: String = "",
        subLocationChanged: Boolean = false
    ): DetailUpdateOutcome = withContext(Dispatchers.IO) {
        val cleanCode = ProcessedSourceEntity.normalizeCode(code)
        val safeStation = stationNumber.coerceIn(0, 100)
        val cleanRemark = productRemark.trim()
        val cleanSubLocation = subLocation.trim().replace("]", "").take(24)
        val now = System.currentTimeMillis()

        withWriteLock {
            val current = pickupDao.findById(itemId) ?: return@withWriteLock DetailUpdateOutcome.NOT_FOUND
            val targetCode = if (codeChanged && cleanCode.isNotEmpty()) cleanCode else current.code
            val targetNormCode = ProcessedSourceEntity.normalizeCode(targetCode)
            val targetStation = if (stationChanged) safeStation else current.stationNumber

            if (!current.isPickedUp && (codeChanged || stationChanged)) {
                val recentCandidates = pickupDao.findRecentByCode(
                    normalizedCode = targetNormCode,
                    sinceTimestamp = now - RETENTION_SEVEN_DAYS_MILLIS
                )
                val conflict = recentCandidates.any { other ->
                    other.id != itemId &&
                        !other.isPickedUp &&
                        other.stationNumber == targetStation
                }
                if (conflict) {
                    return@withWriteLock DetailUpdateOutcome.DUPLICATE_CONFLICT
                }
            }

            // 若旧记录仍残留历史 [SUB_LOC:...] 标签，顺手剥离干净并迁入独立 subLocation 列
            val cleanRaw = SubLocationExtractor.stripManualSubLocationTag(current.rawMessage)
            val preservedOriginalCode = current.originalCode.ifEmpty { ProcessedSourceEntity.normalizeCode(current.code) }
            val preservedFingerprint = current.sourceFingerprint.ifEmpty {
                if (current.source == PickupItemEntity.SOURCE_SMS ||
                    current.source == PickupItemEntity.SOURCE_NOTIFICATION
                ) {
                    ProcessedSourceEntity.computeParcelSourceFingerprint(
                        rawMessage = cleanRaw,
                        createdAt = current.createdAt,
                        originalCode = preservedOriginalCode
                    )
                } else {
                    ""
                }
            }
            val targetSubLocation = if (subLocationChanged) {
                cleanSubLocation
            } else {
                SubLocationExtractor.resolveManualSubLocation(current)
            }

            val updated = current.copy(
                code = targetCode,
                normalizedCode = targetNormCode,
                stationNumber = targetStation,
                stationRawName = if (stationChanged) PickupItemEntity.STATION_MANUAL_LOCK_TAG else current.stationRawName,
                subLocation = targetSubLocation,
                productName = if (remarkChanged) cleanRemark else current.productName,
                isCustomRemark = if (remarkChanged) true else current.isCustomRemark,
                rawMessage = cleanRaw,
                originalCode = preservedOriginalCode,
                sourceFingerprint = preservedFingerprint,
                updatedAt = now
            )
            if (updated != current) {
                pickupDao.update(updated)
            }
            DetailUpdateOutcome.UPDATED
        }
    }

    /**
     * 手动新增一条取件码记录（若同一快递房已存在未取同码则原地合并备注与独立二级位置并返回 false）
     */
    suspend fun addManualPickupCode(
        code: String,
        stationNumber: Int,
        productName: String,
        subLocation: String = ""
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanCode = ProcessedSourceEntity.normalizeCode(code)
        if (cleanCode.isEmpty()) return@withContext false
        val safeStation = stationNumber.coerceIn(0, 100)
        val cleanProduct = productName.trim()
        val cleanSubLoc = subLocation.trim().replace("]", "").take(24)
        val now = System.currentTimeMillis()
        withWriteLock {
            val recentCandidates = pickupDao.findRecentByCode(
                normalizedCode = cleanCode,
                sinceTimestamp = now - RETENTION_SEVEN_DAYS_MILLIS
            )
            val existingPending = recentCandidates.firstOrNull { candidate ->
                !candidate.isPickedUp && candidate.stationNumber == safeStation
            }
            if (existingPending != null) {
                var updated = existingPending
                if (cleanProduct.isNotEmpty() && updated.productName != cleanProduct) {
                    updated = updated.copy(productName = cleanProduct, isCustomRemark = true, updatedAt = now)
                }
                if (cleanSubLoc.isNotEmpty() && updated.subLocation != cleanSubLoc) {
                    updated = updated.copy(
                        subLocation = cleanSubLoc,
                        rawMessage = SubLocationExtractor.stripManualSubLocationTag(updated.rawMessage),
                        updatedAt = now
                    )
                }
                if (updated != existingPending) {
                    pickupDao.update(updated)
                }
                return@withWriteLock false
            }

            pickupDao.insert(
                PickupItemEntity(
                    code = cleanCode,
                    normalizedCode = cleanCode,
                    stationNumber = safeStation,
                    stationRawName = PickupItemEntity.STATION_MANUAL_LOCK_TAG,
                    subLocation = cleanSubLoc,
                    expressCompany = "",
                    productName = cleanProduct,
                    isCustomRemark = cleanProduct.isNotEmpty(),
                    rawMessage = "",
                    source = PickupItemEntity.SOURCE_MANUAL,
                    senderOrPackage = "user",
                    originalCode = cleanCode,
                    sourceFingerprint = "",
                    isPickedUp = false,
                    createdAt = now,
                    updatedAt = now
                )
            )
            true
        }
    }

    suspend fun deleteItem(id: Long) = withContext(Dispatchers.IO) {
        withWriteLock {
            val existing = pickupDao.findById(id)
            executeInTransaction {
                if (existing != null) {
                    recordDismissedParcelSources(listOf(existing), System.currentTimeMillis())
                }
                pickupDao.deleteById(id)
            }
        }
    }

    suspend fun deleteItemsBatch(ids: List<Long>) = withContext(Dispatchers.IO) {
        if (ids.isEmpty()) return@withContext
        withWriteLock {
            val existing = pickupDao.findByIds(ids)
            executeInTransaction {
                if (existing.isNotEmpty()) {
                    recordDismissedParcelSources(existing, System.currentTimeMillis())
                }
                pickupDao.deleteByIds(ids)
            }
        }
    }

    suspend fun clearAllPickedUpHistory(): Int = withContext(Dispatchers.IO) {
        withWriteLock {
            val pickedUpItems = pickupDao.getPickedUpItemsSnapshot()
            var deletedCount = 0
            executeInTransaction {
                if (pickedUpItems.isNotEmpty()) {
                    recordDismissedParcelSources(pickedUpItems, System.currentTimeMillis())
                }
                deletedCount = pickupDao.deleteAllPickedUp()
            }
            deletedCount
        }
    }

    private suspend fun recordDismissedParcelSources(items: List<PickupItemEntity>, nowMillis: Long) {
        val sources = items.mapNotNull { item ->
            // 只要记录带有有效自动来源指纹（含手动录入后与短信合并的记录），删除或清空历史时一律保存防回流墓碑
            val fingerprint = item.sourceFingerprint.ifEmpty {
                if (item.source == PickupItemEntity.SOURCE_SMS ||
                    item.source == PickupItemEntity.SOURCE_NOTIFICATION
                ) {
                    ProcessedSourceEntity.computeParcelSourceFingerprint(
                        rawMessage = item.rawMessage,
                        createdAt = item.createdAt,
                        originalCode = item.originalCode.ifEmpty { item.code }
                    )
                } else {
                    ""
                }
            }
            if (fingerprint.isEmpty()) return@mapNotNull null
            ProcessedSourceEntity(
                fingerprint = fingerprint,
                kind = ProcessedSourceEntity.KIND_DISMISSED_PARCEL,
                createdAt = item.createdAt,
                expiresAt = ProcessedSourceEntity.DISMISSED_PARCEL_PERMANENT_EXPIRES_AT
            )
        }
        if (sources.isNotEmpty()) {
            pickupDao.insertProcessedSources(sources)
        }
    }

    enum class DetailUpdateOutcome {
        UPDATED,
        DUPLICATE_CONFLICT,
        NOT_FOUND
    }

    companion object {
        // 严格 7 天内去重窗口（满 7 天后即便取件码相同也视为新包裹正常录入；历史已取记录永久保存在本地数据库）
        const val RETENTION_SEVEN_DAYS_MILLIS = 7L * 24L * 60L * 60L * 1000L
        // 待取件连续催取链的最大活跃跨度护栏（14 天），防止长期未取后用户仅编辑备注时误吸收同码新包裹
        private const val MAX_PENDING_REMINDER_CHAIN_MILLIS = 14L * 24L * 60L * 60L * 1000L
        internal const val PICKED_UP_REUSE_GRACE_MILLIS = 60_000L
        internal const val DONE_SIGNAL_CLOCK_SKEW_MILLIS = 60_000L
        private const val MAX_MMS_TEXT_PART_BYTES = 8 * 1024

        internal data class AutoMarkDecision(
            val matchedIdsByCode: Map<String, Long>,
            val ambiguousCodes: Set<String>
        )

        /**
         * 保守自动核销匹配器（纯函数，可直接用于 JVM 单测）：
         * - 无取件码的签收消息一律不自动核销；
         * - 严格过滤消息时间之前（含 60s 时钟抖动容差）才存在的待取件，防止重放昨日签收核销今天的新包裹；
         * - 区分「唯一命中」「存在歧义（记录封存禁止重扫误核销）」「暂无候选（尚未到件，不封存）」。
         */
        internal fun evaluateAutoMarkPickedUp(
            pendingItems: List<PickupItemEntity>,
            signal: PickedUpDoneSignal,
            messageTimestamp: Long
        ): AutoMarkDecision {
            if (signal.codes.isEmpty() || pendingItems.isEmpty()) {
                return AutoMarkDecision(emptyMap(), emptySet())
            }

            val eligibleByTime = pendingItems.filter { item ->
                !item.isPickedUp && item.createdAt <= messageTimestamp + DONE_SIGNAL_CLOCK_SKEW_MILLIS
            }
            if (eligibleByTime.isEmpty()) {
                return AutoMarkDecision(emptyMap(), emptySet())
            }

            val matchedByCode = linkedMapOf<String, Long>()
            val ambiguousCodes = linkedSetOf<String>()
            val uniqueCodes = signal.codes
                .map { ProcessedSourceEntity.normalizeCode(it) }
                .filter { it.isNotEmpty() }
                .distinct()

            for (code in uniqueCodes) {
                val codeMatches = eligibleByTime.filter { item ->
                    val itemNorm = item.normalizedCode.ifEmpty { ProcessedSourceEntity.normalizeCode(item.code) }
                    itemNorm == code
                }
                if (codeMatches.isEmpty()) continue

                if (signal.stationNumber > 0) {
                    val exactStation = codeMatches.filter { it.stationNumber == signal.stationNumber }
                    when {
                        exactStation.size == 1 -> matchedByCode[code] = exactStation.first().id
                        exactStation.size > 1 -> ambiguousCodes.add(code)
                        else -> {
                            val unclassified = codeMatches.filter { it.stationNumber == 0 }
                            when {
                                unclassified.size == 1 -> matchedByCode[code] = unclassified.first().id
                                unclassified.size > 1 -> ambiguousCodes.add(code)
                            }
                        }
                    }
                } else {
                    when {
                        codeMatches.size == 1 -> matchedByCode[code] = codeMatches.first().id
                        codeMatches.size > 1 -> ambiguousCodes.add(code)
                    }
                }
            }
            return AutoMarkDecision(matchedByCode, ambiguousCodes)
        }

        internal fun selectAutoMarkPickedUpIds(
            pendingItems: List<PickupItemEntity>,
            signal: PickedUpDoneSignal,
            messageTimestamp: Long
        ): List<Long> = evaluateAutoMarkPickedUp(pendingItems, signal, messageTimestamp)
            .matchedIdsByCode
            .values
            .distinct()

        internal fun mergeExistingRecordWithParsed(
            existing: PickupItemEntity,
            parsedStationNumber: Int,
            parsedStationRawName: String,
            parsedProductName: String,
            parsedExpressCompany: String = "",
            parsedRawMessage: String,
            parsedSource: String = PickupItemEntity.SOURCE_SMS,
            forcePreferredStation: Boolean = false,
            allowOverwriteAutoRemark: Boolean = false
        ): PickupItemEntity {
            val isManualStationLocked = existing.stationRawName == PickupItemEntity.STATION_MANUAL_LOCK_TAG ||
                (existing.source == PickupItemEntity.SOURCE_MANUAL && existing.senderOrPackage == "user")

            val finalStationNumber = when {
                forcePreferredStation -> parsedStationNumber
                isManualStationLocked -> existing.stationNumber
                existing.stationNumber > 0 -> existing.stationNumber
                parsedStationNumber > 0 -> parsedStationNumber
                else -> 0
            }

            val finalStationRawName = when {
                forcePreferredStation -> PickupItemEntity.STATION_MANUAL_LOCK_TAG
                isManualStationLocked -> existing.stationRawName
                else -> existing.stationRawName.ifBlank { parsedStationRawName }
            }

            val finalProductName = when {
                existing.isCustomRemark -> existing.productName
                allowOverwriteAutoRemark && parsedProductName.isNotBlank() -> parsedProductName
                existing.productName.isNotBlank() -> existing.productName
                else -> parsedProductName
            }

            val finalExpressCompany = existing.expressCompany.ifBlank { parsedExpressCompany.trim() }

            val finalRawMessage = mergeRawMessages(
                existingRaw = existing.rawMessage,
                parsedRaw = parsedRawMessage,
                existingSource = existing.source,
                parsedSource = parsedSource
            )

            // 通知与短信重合时统一以 SMS 为主来源（保留短信权威性），其余维持原来源
            val finalSource = if (
                existing.source == PickupItemEntity.SOURCE_NOTIFICATION &&
                parsedSource == PickupItemEntity.SOURCE_SMS
            ) {
                PickupItemEntity.SOURCE_SMS
            } else {
                existing.source
            }

            val hasChanged = finalStationNumber != existing.stationNumber ||
                finalStationRawName != existing.stationRawName ||
                finalProductName != existing.productName ||
                finalExpressCompany != existing.expressCompany ||
                finalRawMessage != existing.rawMessage ||
                finalSource != existing.source

            return if (hasChanged) {
                existing.copy(
                    stationNumber = finalStationNumber,
                    stationRawName = finalStationRawName,
                    productName = finalProductName,
                    expressCompany = finalExpressCompany,
                    rawMessage = finalRawMessage,
                    source = finalSource,
                    updatedAt = System.currentTimeMillis()
                )
            } else {
                existing
            }
        }

        internal fun mergeRawMessages(
            existingRaw: String,
            parsedRaw: String,
            existingSource: String,
            parsedSource: String
        ): String {
            val oldText = existingRaw.trim()
            val newText = parsedRaw.trim()
            if (newText.isEmpty()) return existingRaw
            if (oldText.isEmpty()) return newText
            if (oldText.contains(newText)) return existingRaw
            if (newText.contains(oldText)) return newText

            val isCrossSmsAndNotification =
                (existingSource == PickupItemEntity.SOURCE_SMS && parsedSource == PickupItemEntity.SOURCE_NOTIFICATION) ||
                    (existingSource == PickupItemEntity.SOURCE_NOTIFICATION && parsedSource == PickupItemEntity.SOURCE_SMS)
            if (!isCrossSmsAndNotification) {
                return existingRaw
            }

            val combined = if (existingSource == PickupItemEntity.SOURCE_SMS) {
                "$oldText\n\n【通知】$newText"
            } else {
                "$newText\n\n【通知】$oldText"
            }
            return combined.take(1200)
        }

        internal fun resolveDuplicateMatch(
            recentCandidates: List<PickupItemEntity>,
            parsedStationNumber: Int,
            messageTimestamp: Long
        ): PickupItemEntity? {
            fun withinSevenDaysOfCreated(existing: PickupItemEntity): Boolean =
                abs(messageTimestamp - existing.createdAt) < RETENTION_SEVEN_DAYS_MILLIS

            fun withinSevenDaysOfPendingActivity(existing: PickupItemEntity): Boolean {
                val boundedUpdatedAt = existing.updatedAt.coerceIn(
                    existing.createdAt,
                    existing.createdAt + MAX_PENDING_REMINDER_CHAIN_MILLIS
                )
                return messageTimestamp > existing.createdAt - RETENTION_SEVEN_DAYS_MILLIS &&
                    messageTimestamp < boundedUpdatedAt + RETENTION_SEVEN_DAYS_MILLIS
            }

            fun stationMatches(existing: PickupItemEntity): Boolean =
                existing.stationNumber == parsedStationNumber ||
                    existing.stationNumber == 0 ||
                    parsedStationNumber == 0

            // 无站点提醒遇到多个不同明确站点的同窗候选时存在跨站歧义：保留原记录、不静默猜测归属
            if (parsedStationNumber == 0) {
                val explicitStationsInWindow = recentCandidates.asSequence()
                    .filter { existing ->
                        existing.stationNumber > 0 && when {
                            !existing.isPickedUp -> withinSevenDaysOfPendingActivity(existing)
                            existing.isAutoArchived -> withinSevenDaysOfCreated(existing)
                            else -> withinSevenDaysOfCreated(existing) &&
                                shouldSkipPickedUpDuplicate(messageTimestamp, existing.pickedUpAt)
                        }
                    }
                    .map { it.stationNumber }
                    .toSet()
                if (explicitStationsInWindow.size > 1) return null
            }

            // 1. 真实已核销（isAutoArchived == false）且仍在 60s 复用宽限内：优先阻断防重复入库
            val blockingRealPickedUp = recentCandidates.firstOrNull { existing ->
                withinSevenDaysOfCreated(existing) &&
                    existing.isPickedUp &&
                    !existing.isAutoArchived &&
                    stationMatches(existing) &&
                    shouldSkipPickedUpDuplicate(messageTimestamp, existing.pickedUpAt)
            }
            if (blockingRealPickedUp != null) return blockingRealPickedUp

            // 2. 未取件优先按活跃时间区间 [createdAt, updatedAt] 衔接连续跨 7 天催取
            val activePending = recentCandidates.firstOrNull { existing ->
                !existing.isPickedUp &&
                    withinSevenDaysOfPendingActivity(existing) &&
                    stationMatches(existing)
            }
            if (activePending != null) return activePending

            // 3. 最后匹配 7 天前历史推定归档（由调用方平滑升级为待取）
            return recentCandidates.firstOrNull { existing ->
                withinSevenDaysOfCreated(existing) &&
                    existing.isPickedUp &&
                    existing.isAutoArchived &&
                    stationMatches(existing)
            }
        }

        /**
         * 历史归档扫描专用去重：
         * 7 天前的历史短信取件时间未知，归档时借用到件时间作为 pickedUpAt；
         * 因此同一驿站（或待分类）在 7 天窗口内的同取件码短信（如到件短信 + 次日催取提醒，或与待取件的活跃时间窗衔接）
         * 一律合并为同一件，避免被普通 60s 宽限规则误判为“取件后新包裹”而重复统计。
         */
        internal fun resolveDuplicateMatchForHistoryArchive(
            windowCandidates: List<PickupItemEntity>,
            parsedStationNumber: Int,
            messageTimestamp: Long
        ): PickupItemEntity? {
            fun withinWindow(existing: PickupItemEntity): Boolean = if (!existing.isPickedUp) {
                val boundedUpdatedAt = existing.updatedAt.coerceIn(
                    existing.createdAt,
                    existing.createdAt + MAX_PENDING_REMINDER_CHAIN_MILLIS
                )
                messageTimestamp > existing.createdAt - RETENTION_SEVEN_DAYS_MILLIS &&
                    messageTimestamp < boundedUpdatedAt + RETENTION_SEVEN_DAYS_MILLIS
            } else {
                abs(messageTimestamp - existing.createdAt) < RETENTION_SEVEN_DAYS_MILLIS
            }

            if (parsedStationNumber == 0) {
                val explicitStationsInWindow = windowCandidates.asSequence()
                    .filter { it.stationNumber > 0 && withinWindow(it) }
                    .map { it.stationNumber }
                    .toSet()
                if (explicitStationsInWindow.size > 1) return null
            }

            return windowCandidates.firstOrNull { existing ->
                val stationMatches = existing.stationNumber == parsedStationNumber ||
                    existing.stationNumber == 0 ||
                    parsedStationNumber == 0
                withinWindow(existing) && stationMatches
            }
        }

        internal fun shouldSkipPickedUpDuplicate(
            messageTimestamp: Long,
            pickedUpAt: Long?
        ): Boolean {
            if (pickedUpAt == null) return true
            return messageTimestamp <= pickedUpAt + PICKED_UP_REUSE_GRACE_MILLIS
        }

        private val MANUAL_USER_TEXT_SENDERS = setOf("clipboard", "process_text", "shared_text")

        internal fun normalizeProviderTimestampMillis(
            rawTimestamp: Long,
            fallbackNowMillis: Long
        ): Long {
            return when {
                rawTimestamp <= 0L -> fallbackNowMillis
                rawTimestamp < 10_000_000_000L -> rawTimestamp * 1000L
                else -> rawTimestamp
            }
        }
    }
}
