package io.github.mashirojkb.pickupcode.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.mashirojkb.pickupcode.data.backup.RecoveryWriteBlockedException
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.parser.ParsedPickupResult
import io.github.mashirojkb.pickupcode.data.repository.AllTimeSmsScanResult
import io.github.mashirojkb.pickupcode.data.repository.PickupRepository
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PendingScreenshotAssignState(
    val items: List<ParsedPickupResult>,
    val sourceImageUri: Uri,
    val tempFilePath: String? = null
)

data class AllTimeSmsScanUiState(
    val isScanning: Boolean = false,
    val scannedMessages: Int = 0,
    val totalMessages: Int = 0,
    val addedHistoryCount: Int = 0,
    val addedPendingCount: Int = 0,
    val finishedResult: AllTimeSmsScanResult? = null
)

class PickupViewModel(
    private val repository: PickupRepository,
    private val settingsDataStore: SettingsDataStore,
    private val workScopeOverride: CoroutineScope? = null
) : ViewModel() {

    private val activeScope: CoroutineScope
        get() = workScopeOverride ?: viewModelScope

    private val _isItemsLoaded = MutableStateFlow(false)
    val isItemsLoaded: StateFlow<Boolean> = _isItemsLoaded.asStateFlow()

    private val _isSettingsLoaded = MutableStateFlow(false)
    val isSettingsLoaded: StateFlow<Boolean> = _isSettingsLoaded.asStateFlow()

    val itemsState: StateFlow<List<PickupItemEntity>> = repository.allItemsFlow
        .onEach { list ->
            _isItemsLoaded.value = true
            val pendingIdSet = list.asSequence().filter { !it.isPickedUp }.map { it.id }.toSet()
            val currentSelected = _selectedItemIds.value
            if (currentSelected.any { it !in pendingIdSet }) {
                _selectedItemIds.value = currentSelected.intersect(pendingIdSet)
            }
        }
        .stateIn(
            scope = activeScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val settingsState: StateFlow<AppSettings> = repository.settingsFlow
        .onEach { _isSettingsLoaded.value = true }
        .stateIn(
            scope = activeScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings()
        )

    // 多选勾选的记录 ID 集合
    private val _selectedItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedItemIds: StateFlow<Set<Long>> = _selectedItemIds.asStateFlow()

    // 本地截图 OCR 识别状态（用于按钮加载态与防重复触发）
    private val _isRecognizingScreenshot = MutableStateFlow(false)
    val isRecognizingScreenshot: StateFlow<Boolean> = _isRecognizingScreenshot.asStateFlow()

    // 局部截图无驿站名时待用户统一/逐条指定目标快递房的状态
    private val _pendingScreenshotAssign = MutableStateFlow<PendingScreenshotAssignState?>(null)
    val pendingScreenshotAssign: StateFlow<PendingScreenshotAssignState?> = _pendingScreenshotAssign.asStateFlow()

    // 系统 Toast 瞬态提示事件流（所有临时反馈统一通过原生 Toast 展示，避免悬浮胶囊遮挡界面）
    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 16)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    @Volatile
    internal var isSmsScanRunning: Boolean = false
        private set
    private var lastSmsScanCompletedAtMs: Long = 0L

    private val _allTimeSmsScanState = MutableStateFlow(AllTimeSmsScanUiState())
    val allTimeSmsScanState: StateFlow<AllTimeSmsScanUiState> = _allTimeSmsScanState.asStateFlow()
    private var allTimeSmsScanJob: Job? = null
    @Volatile
    private var isAwaitingScanDialogDismissReset: Boolean = false

    fun showToast(message: String) {
        if (message.isNotBlank()) {
            _toastEvents.tryEmit(message)
        }
    }

    private fun launchWriteGuarded(
        silentOnRecoveryBlocked: Boolean = false,
        onRecoveryBlocked: (() -> Unit)? = null,
        block: suspend CoroutineScope.() -> Unit
    ): Job = activeScope.launch {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: RecoveryWriteBlockedException) {
            onRecoveryBlocked?.invoke()
            if (!silentOnRecoveryBlocked) {
                showToast(RECOVERY_WRITE_BLOCKED_TOAST)
            }
        }
    }

    /**
     * 每次打开应用（冷启动与热启动）自动扫描最近 7 天短信，自动排除已取快递
     */
    fun scanRecentSmsOnAppOpen(context: Context) {
        val now = System.currentTimeMillis()
        if (isSmsScanRunning || now - lastSmsScanCompletedAtMs < 1200L) return
        val appContext = context.applicationContext ?: context
        isSmsScanRunning = true
        activeScope.launch {
            try {
                val count = repository.scanRecentSmsInbox(appContext)
                lastSmsScanCompletedAtMs = System.currentTimeMillis()
                if (count > 0) {
                    showToast("已自动同步 $count 条新取件码")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: RecoveryWriteBlockedException) {
                // 处于启动恢复失败锁定态时静默跳过自动扫短信，避免打断或崩掉保护弹窗
            } finally {
                isSmsScanRunning = false
            }
        }
    }

    /**
     * 切换单条记录的勾选状态（支持多选，不自动沉底）
     */
    fun toggleSelectItem(item: PickupItemEntity) {
        val current = _selectedItemIds.value.toMutableSet()
        if (item.id in current) {
            current.remove(item.id)
        } else {
            current.add(item.id)
        }
        _selectedItemIds.value = current
    }

    /**
     * 一键全选或取消全选所有待取快递
     */
    fun toggleSelectAllPending() {
        val pendingIds = itemsState.value.asSequence()
            .filter { !it.isPickedUp }
            .map { it.id }
            .toSet()
        if (pendingIds.isEmpty()) {
            _selectedItemIds.value = emptySet()
            return
        }
        val current = _selectedItemIds.value
        _selectedItemIds.value = if (pendingIds.all { it in current }) {
            emptySet()
        } else {
            pendingIds
        }
    }

    fun clearSelection() {
        _selectedItemIds.value = emptySet()
    }

    /**
     * 按快照 ID 静默批量标记已取（供勾选确认/一键已取在退场动画结束后落库使用）
     */
    fun markItemIdsPickedUpSilent(itemIds: List<Long>): List<PickupItemEntity> {
        if (itemIds.isEmpty()) return emptyList()
        val idSet = itemIds.toSet()
        val pendingById = itemsState.value.asSequence()
            .filter { !it.isPickedUp && it.id in idSet }
            .associateBy { it.id }
        val itemsToConfirm = itemIds.mapNotNull { pendingById[it] }
        _selectedItemIds.value = _selectedItemIds.value - idSet
        if (itemsToConfirm.isEmpty()) return emptyList()
        val idsToConfirm = itemsToConfirm.map { it.id }
        launchWriteGuarded {
            repository.confirmPickedUpBatch(idsToConfirm)
        }
        return itemsToConfirm
    }

    private suspend fun syncPendingPurchasesAfterPickedUp(pickedUpParcels: List<PickupItemEntity>) {
        if (pickedUpParcels.isEmpty()) return
        val pickedIds = pickedUpParcels.map { it.id }.toSet()
        val remainingPendingIds = itemsState.value
            .asSequence()
            .filter { !it.isPickedUp && it.id !in pickedIds }
            .map { it.id }
            .toSet()
        settingsDataStore.completePendingPurchasesForParcels(
            pickedUpParcels = pickedUpParcels,
            remainingPendingParcelIds = remainingPendingIds
        )
    }

    /**
     * 点击底部「确认已取」按钮：静默标记已取并返回本次核销条目列表（配套 Sonner 批量撤销浮窗）
     */
    fun confirmSelectedPickedUpSilent(): List<PickupItemEntity> {
        val pendingById = itemsState.value.asSequence()
            .filter { !it.isPickedUp }
            .associateBy { it.id }
        val itemsToConfirm = _selectedItemIds.value.mapNotNull { pendingById[it] }
        _selectedItemIds.value = emptySet()
        if (itemsToConfirm.isEmpty()) return emptyList()

        val idsToConfirm = itemsToConfirm.map { it.id }
        launchWriteGuarded {
            repository.confirmPickedUpBatch(idsToConfirm)
            syncPendingPurchasesAfterPickedUp(itemsToConfirm)
        }
        return itemsToConfirm
    }

    /**
     * 点击底部「确认已取」按钮：标记已取并通过系统 Toast 提示（可在历史包裹中恢复）
     */
    fun confirmSelectedPickedUp() {
        val itemsToConfirm = confirmSelectedPickedUpSilent()
        if (itemsToConfirm.isEmpty()) return
        showToast("已标为已取 ${itemsToConfirm.size} 件，可在历史包裹中恢复")
    }

    /**
     * 长按单条取件码直接标记为已取，并通过系统 Toast 提示
     */
    fun markSingleItemPickedUp(item: PickupItemEntity) {
        _selectedItemIds.value = _selectedItemIds.value - item.id
        launchWriteGuarded {
            repository.confirmPickedUpBatch(listOf(item.id))
            syncPendingPurchasesAfterPickedUp(listOf(item))
            showToast("已将 ${item.code} 标为已取，可在历史包裹中恢复")
        }
    }

    /**
     * 首页左滑核销 / 长辈模式大按钮 / 到站大字模式：静默核销（配套 Sonner 撤销浮窗）
     */
    fun quickMarkSingleItemPickedUpSilent(item: PickupItemEntity) {
        _selectedItemIds.value = _selectedItemIds.value - item.id
        launchWriteGuarded {
            repository.confirmPickedUpBatch(listOf(item.id))
            syncPendingPurchasesAfterPickedUp(listOf(item))
        }
    }

    /**
     * 撤销条批量恢复单条或多条包裹至待取列表
     */
    fun undoPickedUpBatchSilent(itemIds: List<Long>) {
        if (itemIds.isEmpty()) return
        launchWriteGuarded {
            repository.undoPickedUpBatch(itemIds)
            settingsDataStore.restorePendingPurchasesForParcels(itemIds)
        }
    }

    /**
     * 撤销条恢复单条包裹
     */
    fun undoSinglePickedUpSilent(item: PickupItemEntity) {
        undoPickedUpBatchSilent(listOf(item.id))
    }

    /**
     * 同快递房一键全部已取：静默核销并返回本次核销的条目列表（配套 Sonner 批量撤销浮窗）
     */
    fun markStationItemsPickedUpSilent(stationItems: List<PickupItemEntity>): List<PickupItemEntity> {
        val itemsToConfirm = stationItems.filter { !it.isPickedUp }
        if (itemsToConfirm.isEmpty()) return emptyList()

        val idsToConfirm = itemsToConfirm.map { it.id }
        _selectedItemIds.value = _selectedItemIds.value - idsToConfirm.toSet()
        launchWriteGuarded {
            repository.confirmPickedUpBatch(idsToConfirm)
            syncPendingPurchasesAfterPickedUp(itemsToConfirm)
        }
        return itemsToConfirm
    }

    /**
     * 同快递房一键全部已取，并通过系统 Toast 提示
     */
    fun markStationItemsPickedUp(stationDisplayName: String, stationItems: List<PickupItemEntity>) {
        val itemsToConfirm = markStationItemsPickedUpSilent(stationItems)
        if (itemsToConfirm.isEmpty()) return
        showToast("已将「$stationDisplayName」全部 ${itemsToConfirm.size} 件标为已取")
    }

    /**
     * 从「历史包裹」中将单条已取快递恢复回待取列表
     */
    fun restorePickedUpItem(item: PickupItemEntity) {
        launchWriteGuarded {
            repository.undoPickedUpBatch(listOf(item.id))
            settingsDataStore.restorePendingPurchasesForParcels(listOf(item.id))
            showToast("已将 ${item.code} 恢复至待取列表")
        }
    }

    fun moveUnclassifiedItemsToStation(
        items: List<PickupItemEntity>,
        targetStationNumber: Int
    ) {
        if (items.isEmpty() || targetStationNumber <= 0) return
        launchWriteGuarded {
            val moved = repository.moveItemsToStation(
                itemIds = items.map { it.id },
                targetStationNumber = targetStationNumber
            )
            val label = settingsState.value.stationRules
                .firstOrNull { it.stationNumber == targetStationNumber }
                ?.displayName ?: "${targetStationNumber}号快递房"
            if (moved > 0) {
                val msg = if (items.size == 1) {
                    "已将 ${items.first().code} 移至「$label」"
                } else {
                    "已将 $moved 件待分类快递移至「$label」"
                }
                showToast(msg)
            } else {
                showToast("目标快递房已有相同取件码，未重复移动")
            }
        }
    }

    fun updateProductRemark(
        itemId: Long,
        productName: String,
        linkedPendingPurchaseId: String? = null
    ) {
        launchWriteGuarded {
            val trimmed = productName.trim()
            repository.updateProductRemark(itemId, trimmed)
            if (!linkedPendingPurchaseId.isNullOrBlank()) {
                settingsDataStore.linkParcelToPendingPurchase(linkedPendingPurchaseId, itemId)
            }
            showToast(if (trimmed.isEmpty()) "已清空商品备注" else "已保存商品备注：$trimmed")
        }
    }

    fun addRemarkPreset(rawPreset: String) {
        val cleaned = io.github.mashirojkb.pickupcode.data.local.SettingsDataStore.normalizeRemarkPreset(rawPreset)
        if (cleaned == null) {
            showToast("请输入 1~10 字快捷词")
            return
        }
        viewModelScope.launch {
            val added = settingsDataStore.addRemarkPreset(cleaned)
            if (added) {
                showToast("已添加快捷填入词：$cleaned")
            } else {
                showToast("已存在或已达上限")
            }
        }
    }

    fun removeRemarkPreset(preset: String) {
        val target = preset.trim()
        if (target.isEmpty()) return
        viewModelScope.launch {
            settingsDataStore.removeRemarkPreset(target)
            showToast("已移除快捷填入词：$target")
        }
    }

    fun resetRemarkPresets() {
        viewModelScope.launch {
            settingsDataStore.resetRemarkPresets()
            showToast("已恢复默认快捷填入词")
        }
    }

    /**
     * 在详情/编辑弹窗中统一保存取件码、归属快递房与商品备注变更（单次合并提示，避免连续 Toast 冲突）
     */
    fun saveItemDetailChanges(
        itemId: Long,
        code: String,
        codeChanged: Boolean,
        stationNumber: Int,
        stationChanged: Boolean,
        productRemark: String,
        remarkChanged: Boolean,
        subLocation: String = "",
        subLocationChanged: Boolean = false,
        linkedPendingPurchaseId: String? = null
    ) {
        launchWriteGuarded {
            val cleanCode = code.trim().uppercase()
            val trimmedRemark = productRemark.trim()
            val trimmedSubLocation = subLocation.trim()
            val outcome = repository.saveItemDetailChanges(
                itemId = itemId,
                code = cleanCode,
                codeChanged = codeChanged,
                stationNumber = stationNumber,
                stationChanged = stationChanged,
                productRemark = trimmedRemark,
                remarkChanged = remarkChanged,
                subLocation = trimmedSubLocation,
                subLocationChanged = subLocationChanged
            )
            if (outcome == PickupRepository.DetailUpdateOutcome.DUPLICATE_CONFLICT) {
                showToast("该快递房已存在取件码 $cleanCode")
                return@launchWriteGuarded
            }
            if (outcome == PickupRepository.DetailUpdateOutcome.NOT_FOUND) return@launchWriteGuarded
            if (!linkedPendingPurchaseId.isNullOrBlank()) {
                settingsDataStore.linkParcelToPendingPurchase(linkedPendingPurchaseId, itemId)
            }

            val label = if (stationNumber > 0) {
                val rule = settingsState.value.stationRules.firstOrNull { it.stationNumber == stationNumber }
                rule?.displayName ?: "${stationNumber}号快递房"
            } else {
                "待分类快递房"
            }

            val changedCount = listOf(
                codeChanged && cleanCode.isNotEmpty(),
                stationChanged,
                remarkChanged,
                subLocationChanged
            ).count { it }
            when {
                changedCount > 1 -> showToast("已保存修改")
                codeChanged && cleanCode.isNotEmpty() -> showToast("已更新取件码：$cleanCode")
                stationChanged -> showToast("已归入 $label")
                subLocationChanged -> showToast(
                    if (trimmedSubLocation.isEmpty()) "已清空二级位置" else "已保存二级位置：$trimmedSubLocation"
                )
                remarkChanged -> showToast(
                    if (trimmedRemark.isEmpty()) "已清空商品备注" else "已保存商品备注：$trimmedRemark"
                )
            }
        }
    }

    /**
     * 扫描手机内所有时间的历史短信（7 天前归入历史包裹，近 7 天放入待取，不自动新建快递房）
     */
    fun startAllTimeSmsScan(context: Context, includeDismissed: Boolean) {
        if (_allTimeSmsScanState.value.isScanning) return
        val appContext = context.applicationContext ?: context
        isAwaitingScanDialogDismissReset = false
        _allTimeSmsScanState.value = AllTimeSmsScanUiState(isScanning = true)
        var lastAddedHistory = 0
        var lastAddedPending = 0
        allTimeSmsScanJob = activeScope.launch {
            try {
                val result = repository.scanAllTimeSmsInbox(
                    context = appContext,
                    includeDismissed = includeDismissed,
                    onProgress = { progress ->
                        lastAddedHistory = progress.addedHistoryCount
                        lastAddedPending = progress.addedPendingCount
                        _allTimeSmsScanState.value = AllTimeSmsScanUiState(
                            isScanning = true,
                            scannedMessages = progress.scannedMessages,
                            totalMessages = progress.totalMessages,
                            addedHistoryCount = progress.addedHistoryCount,
                            addedPendingCount = progress.addedPendingCount,
                            finishedResult = null
                        )
                    }
                )
                if (result.permissionDenied) {
                    _allTimeSmsScanState.value = AllTimeSmsScanUiState()
                    showToast("请先授予读取短信权限")
                    return@launch
                }
                if (result.totalAdded > 0) {
                    io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider.notifyWidgetDataChangedSuspend(appContext)
                }
                if (result.addedPendingCount > 0) {
                    runCatching {
                        io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.syncLiveUpdateSync(appContext)
                    }
                    runCatching {
                        io.github.mashirojkb.pickupcode.service.StationClosingReminderManager.syncClosingReminderSync(appContext)
                    }
                }
                _allTimeSmsScanState.value = AllTimeSmsScanUiState(
                    isScanning = false,
                    scannedMessages = result.scannedMessages,
                    totalMessages = result.totalMessages,
                    addedHistoryCount = result.addedHistoryCount,
                    addedPendingCount = result.addedPendingCount,
                    finishedResult = result
                )
            } catch (e: CancellationException) {
                val partialHistory = lastAddedHistory
                val partialPending = lastAddedPending
                val partialTotal = partialHistory + partialPending
                if (!isAwaitingScanDialogDismissReset) {
                    _allTimeSmsScanState.value = AllTimeSmsScanUiState()
                }
                if (partialTotal > 0) {
                    withContext(NonCancellable + kotlinx.coroutines.Dispatchers.IO) {
                        runCatching {
                            io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider.notifyWidgetDataChangedSuspend(appContext)
                        }
                        if (partialPending > 0) {
                            runCatching {
                                io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.syncLiveUpdateSync(appContext)
                            }
                            runCatching {
                                io.github.mashirojkb.pickupcode.service.StationClosingReminderManager.syncClosingReminderSync(appContext)
                            }
                        }
                    }
                    val partialMsg = when {
                        partialHistory > 0 && partialPending > 0 ->
                            "已取消扫描，保留已写入的 $partialHistory 条历史与 $partialPending 条待取"
                        partialHistory > 0 ->
                            "已取消扫描，保留已写入的 $partialHistory 条历史包裹"
                        else ->
                            "已取消扫描，保留已写入的 $partialPending 条待取快递"
                    }
                    showToast(partialMsg)
                }
                throw e
            } catch (_: RecoveryWriteBlockedException) {
                _allTimeSmsScanState.value = AllTimeSmsScanUiState()
                showToast(RECOVERY_WRITE_BLOCKED_TOAST)
            } catch (_: Exception) {
                _allTimeSmsScanState.value = AllTimeSmsScanUiState()
                showToast("历史短信扫描失败，请稍后重试")
            } finally {
                allTimeSmsScanJob = null
            }
        }
    }

    /**
     * 立即中止后台全量扫描任务，但保持当前 UI 状态冻结至弹窗退场动画完成（防止闪回确认页）。
     */
    fun stopAllTimeSmsScanJob() {
        isAwaitingScanDialogDismissReset = true
        val job = allTimeSmsScanJob
        allTimeSmsScanJob = null
        job?.cancel()
    }

    fun cancelAllTimeSmsScan() {
        isAwaitingScanDialogDismissReset = false
        val job = allTimeSmsScanJob
        allTimeSmsScanJob = null
        job?.cancel()
        _allTimeSmsScanState.value = AllTimeSmsScanUiState()
    }

    fun dismissAllTimeSmsScanResult() {
        if (_allTimeSmsScanState.value.isScanning) return
        _allTimeSmsScanState.value = AllTimeSmsScanUiState()
    }

    /**
     * 清空全部已取历史包裹
     */
    fun clearAllPickedUpHistory() {
        launchWriteGuarded {
            val deleted = repository.clearAllPickedUpHistory()
            if (deleted > 0) {
                showToast("已清空 $deleted 条历史包裹")
            } else {
                showToast("暂无历史包裹可清空")
            }
        }
    }

    fun deleteItem(item: PickupItemEntity) {
        launchWriteGuarded {
            _selectedItemIds.value = _selectedItemIds.value - item.id
            repository.deleteItem(item.id)
            showToast("已删除取件码 ${item.code}")
        }
    }

    /**
     * 批量删除当前选中的待取件记录
     */
    fun deleteSelectedItems() {
        val pendingIds = itemsState.value.asSequence().filter { !it.isPickedUp }.map { it.id }.toSet()
        val idsToDelete = _selectedItemIds.value.filter { it in pendingIds }
        if (idsToDelete.isEmpty()) {
            _selectedItemIds.value = emptySet()
            return
        }

        _selectedItemIds.value = emptySet()
        launchWriteGuarded {
            repository.deleteItemsBatch(idsToDelete)
            showToast("已删除 ${idsToDelete.size} 条取件码")
        }
    }

    private fun formatNoNewIngestFeedback(
        report: PickupRepository.IngestMessageReport,
        isScreenshot: Boolean
    ): String = io.github.mashirojkb.pickupcode.util.SharedTextExtractor.formatIngestFeedback(
        report = report,
        isScreenshot = isScreenshot
    )

    fun pasteAndParseSms(
        rawText: String,
        preferredStationNumber: Int? = null
    ) {
        launchWriteGuarded {
            val report = repository.ingestRawMessageReport(
                rawText = rawText,
                source = PickupItemEntity.SOURCE_MANUAL,
                senderOrPackage = "clipboard",
                preferredStationNumber = preferredStationNumber
            )
            showToast(formatNoNewIngestFeedback(report, isScreenshot = false))
        }
    }

    /**
     * 处理从其他 App 通过系统「分享文本」发来的短信/文本：
     * - 仅解析取件码入库并弹 Toast（规则口令需在「设置 → 识别与规则」手动导入，防止误覆盖配置）；
     * - 若完全未识别出有效取件码，则回调打开「粘贴短信」弹窗并预填原文。
     */
    fun ingestSharedText(
        rawText: String,
        onNeedManualEdit: (String) -> Unit = {}
    ) {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty()) {
            showToast("未识别到有效取件码")
            return
        }
        launchWriteGuarded {
            val report = repository.ingestRawMessageReport(
                rawText = cleaned,
                source = PickupItemEntity.SOURCE_MANUAL,
                senderOrPackage = "shared_text"
            )
            showToast(formatNoNewIngestFeedback(report, isScreenshot = false))
            if (report.addedOrUpdatedCount == 0 && report.recognizedCount == 0) {
                onNeedManualEdit(cleaned)
            }
        }
    }

    fun recognizeScreenshotAndIngest(
        context: Context,
        imageUri: Uri,
        preferredStationNumber: Int? = null,
        tempFilePath: String? = null,
        onFinished: (addedCount: Int, recognizedText: String) -> Unit = { _, _ -> }
    ) {
        if (_isRecognizingScreenshot.value) {
            showToast("正在离线识别截图，请稍候…")
            return
        }
        val appContext = context.applicationContext
        viewModelScope.launch {
            _isRecognizingScreenshot.value = true
            try {
                val ocrResult = ScreenshotOcrHelper.recognizeFromUri(appContext, imageUri)
                val recognizedText = ocrResult.text.trim()
                if (recognizedText.isEmpty()) {
                    showToast("未在截图中识别到文字内容")
                    onFinished(0, "")
                    return@launch
                }
                val (preparedItems, stationRules) = repository.prepareScreenshotParsedItems(
                    rawText = recognizedText,
                    preferredStationNumber = preferredStationNumber,
                    ocrLines = ocrResult.lines
                )
                if (preparedItems.isEmpty()) {
                    showToast("未在截图中识别到有效取件码")
                    onFinished(0, recognizedText)
                    return@launch
                }
                val hasUnclassified = preparedItems.any { it.stationNumber == 0 }
                if (preferredStationNumber == null && hasUnclassified && stationRules.size >= 2) {
                    _pendingScreenshotAssign.value = PendingScreenshotAssignState(
                        items = preparedItems,
                        sourceImageUri = imageUri,
                        tempFilePath = tempFilePath
                    )
                    onFinished(-1, recognizedText)
                    return@launch
                }
                val report = repository.ingestPreparedScreenshotItemsReport(
                    items = preparedItems,
                    forcePreferredStation = preferredStationNumber != null
                )
                if (report.addedOrUpdatedCount > 0) {
                    showToast("截图识别成功：提取 ${report.addedOrUpdatedCount} 个取件码")
                } else {
                    showToast(formatNoNewIngestFeedback(report, isScreenshot = true))
                }
                onFinished(report.addedOrUpdatedCount, recognizedText)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: RecoveryWriteBlockedException) {
                showToast(RECOVERY_WRITE_BLOCKED_TOAST)
                onFinished(0, "")
            } catch (_: Exception) {
                showToast("截图识别失败，请换一张清晰截图重试")
                onFinished(0, "")
            } finally {
                _isRecognizingScreenshot.value = false
            }
        }
    }

    fun confirmScreenshotStationAssign(
        assignedItems: List<ParsedPickupResult>,
        onCompleted: (addedCount: Int) -> Unit = {}
    ) {
        _pendingScreenshotAssign.value = null
        launchWriteGuarded(onRecoveryBlocked = { onCompleted(0) }) {
            val count = repository.ingestPreparedScreenshotItems(
                items = assignedItems,
                forcePreferredStation = true
            )
            if (count > 0) {
                showToast("截图识别成功：提取 $count 个取件码")
            } else {
                showToast("未在截图中识别到新的有效取件码")
            }
            onCompleted(count)
        }
    }

    fun dismissScreenshotStationAssign() {
        _pendingScreenshotAssign.value = null
    }

    fun addManualPickupCode(
        code: String,
        stationNumber: Int,
        productName: String,
        subLocation: String = "",
        linkedPendingPurchaseId: String? = null
    ) {
        val cleanCode = code.trim().uppercase()
        if (cleanCode.isEmpty()) return
        launchWriteGuarded {
            val (added, parcelId) = repository.addManualPickupCodeWithId(
                code = cleanCode,
                stationNumber = stationNumber,
                productName = productName,
                subLocation = subLocation
            )
            if (parcelId > 0L && !linkedPendingPurchaseId.isNullOrBlank()) {
                settingsDataStore.linkParcelToPendingPurchase(linkedPendingPurchaseId, parcelId)
            }
            showToast(
                if (added) "已添加取件码 $cleanCode" else "取件码 $cleanCode 已在待取列表中"
            )
        }
    }

    fun addPendingPurchase(title: String, silent: Boolean = false) {
        viewModelScope.launch {
            val added = settingsDataStore.addPendingPurchase(title)
            if (added != null && !silent) {
                showToast("已记入待到货：${added.title}")
            }
        }
    }

    fun updatePendingPurchaseTitle(id: String, newTitle: String) {
        viewModelScope.launch {
            val updated = settingsDataStore.updatePendingPurchaseTitle(id, newTitle)
            if (updated) {
                showToast("已更新待到货商品")
            }
        }
    }

    fun deletePendingPurchaseSilent(
        id: String,
        onRemoved: (io.github.mashirojkb.pickupcode.data.local.PendingPurchaseItem) -> Unit = {}
    ) {
        viewModelScope.launch {
            val removed = settingsDataStore.deletePendingPurchase(id)
            if (removed != null) {
                onRemoved(removed)
            }
        }
    }

    fun restorePendingPurchase(item: io.github.mashirojkb.pickupcode.data.local.PendingPurchaseItem) {
        viewModelScope.launch {
            settingsDataStore.restorePendingPurchase(item)
        }
    }

    fun setShowPendingPurchasesOnHome(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowPendingPurchasesOnHome(enabled)
            showToast(if (enabled) "已显示待到货清单" else "已隐藏待到货清单")
        }
    }

    fun markStationCountPrompted() {
        viewModelScope.launch {
            settingsDataStore.setStationCountPrompted(true)
        }
    }

    fun configureInitialStationCount(count: Int) {
        val safeCount = count.coerceIn(1, 20)
        launchWriteGuarded {
            settingsDataStore.configureStationRulesByCount(safeCount)
            repository.reapplyStationRules()
            showToast("已配置 $safeCount 个快递房识别规则")
        }
    }

    fun applyStationRulesPreset(presetName: String, rules: List<io.github.mashirojkb.pickupcode.data.local.StationRule>) {
        launchWriteGuarded {
            settingsDataStore.configureStationRulesPreset(rules)
            repository.reapplyStationRules()
            showToast("已套用「$presetName」")
        }
    }

    fun setShowCainiaoAppIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowCainiaoAppIdentityBanner(enabled)
            showToast(
                if (enabled) "已开启：菜鸟APP" else "已关闭：菜鸟APP"
            )
        }
    }

    fun setShowCainiaoIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowCainiaoIdentityBanner(enabled)
            showToast(
                if (enabled) "已开启：菜鸟身份码" else "已关闭：菜鸟身份码"
            )
        }
    }

    fun setShowTaobaoIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowTaobaoIdentityBanner(enabled)
            showToast(
                if (enabled) "已开启：淘宝身份码" else "已关闭：淘宝身份码"
            )
        }
    }

    fun setShowPinduoduoIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowPinduoduoIdentityBanner(enabled)
            showToast(
                if (enabled) "已开启：拼多多待取件" else "已关闭：拼多多待取件"
            )
        }
    }

    fun setShowJdIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowJdIdentityBanner(enabled)
            showToast(
                if (enabled) "已开启：京东身份码" else "已关闭：京东身份码"
            )
        }
    }

    fun setShowJdOrderIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowJdOrderIdentityBanner(enabled)
            showToast(
                if (enabled) "已开启：京东订单" else "已关闭：京东订单"
            )
        }
    }

    fun setShowDouyinIdentityBanner(enabled: Boolean) {
        setIdentityCodeEnabled(io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType.DOUYIN, enabled)
    }

    fun setIdentityCodeEnabled(
        type: io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType,
        enabled: Boolean
    ) {
        viewModelScope.launch {
            settingsDataStore.setIdentityCodeEnabled(type, enabled)
            showToast(if (enabled) "已开启：${type.title}" else "已关闭：${type.title}")
        }
    }

    fun reorderHomeSections(orderedSections: List<io.github.mashirojkb.pickupcode.data.local.HomeSectionType>) {
        viewModelScope.launch {
            settingsDataStore.setHomeSectionOrder(orderedSections)
        }
    }

    fun setAppLanguage(
        context: Context,
        language: io.github.mashirojkb.pickupcode.util.AppLanguage
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            settingsDataStore.setAppLanguage(language)
            io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider.notifyWidgetDataChanged(appContext)
            io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.syncLiveUpdateAsync(appContext)
            io.github.mashirojkb.pickupcode.util.AppShortcutsManager.syncDynamicShortcuts(
                context = appContext,
                selectedIds = settingsState.value.appShortcutIds,
                useOriginalBrandIcons = settingsState.value.useOriginalBrandIcons
            )
            showToast("已切换语言为：${language.displayName}")
        }
    }

    fun resetIdentityCodeOrder() {
        viewModelScope.launch {
            settingsDataStore.setIdentityCodeOrder(
                io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType.entries
            )
            showToast("已恢复身份码默认排序")
        }
    }

    fun setEnableStationCollapse(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setEnableStationCollapse(enabled)
            showToast(if (enabled) "已开启：收起快递房" else "已关闭：收起快递房")
        }
    }

    fun setEnableStationMarkAll(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setEnableStationMarkAll(enabled)
            showToast(if (enabled) "已开启：快递房一键已取" else "已关闭：快递房一键已取")
        }
    }

    fun setShowProductRemark(enabled: Boolean) {
        setProductRemarkDisplayMode(
            if (enabled) io.github.mashirojkb.pickupcode.data.local.ProductRemarkDisplayMode.ALWAYS
            else io.github.mashirojkb.pickupcode.data.local.ProductRemarkDisplayMode.HIDDEN
        )
    }

    fun setProductRemarkDisplayMode(mode: io.github.mashirojkb.pickupcode.data.local.ProductRemarkDisplayMode) {
        viewModelScope.launch {
            settingsDataStore.setProductRemarkDisplayMode(mode)
            showToast("商品备注已设为：${mode.displayName}")
        }
    }

    fun setShowWidgetProductRemark(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowWidgetProductRemark(enabled)
            showToast(if (enabled) "已开启：桌面组件显示商品备注" else "已关闭：桌面组件显示商品备注")
        }
    }

    fun setUseOriginalBrandIcons(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setUseOriginalBrandIcons(enabled)
            showToast(if (enabled) "已开启：使用原生图标" else "已关闭：使用原生图标")
        }
    }

    fun setAutoDeleteScreenshotAfterOcr(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setAutoDeleteScreenshotAfterOcr(enabled)
            showToast(if (enabled) "已开启：识别后自动删除原图" else "已关闭：识别后自动删除原图")
        }
    }

    fun setSeasonalThemeEnabled(enabled: Boolean, themeTitle: String = "限时主题") {
        viewModelScope.launch {
            settingsDataStore.setSeasonalThemeEnabled(enabled)
            showToast(if (enabled) "已开启：$themeTitle" else "已关闭：$themeTitle")
        }
    }

    fun setSeasonalThemePreference(
        preference: io.github.mashirojkb.pickupcode.ui.components.SeasonalThemePreference
    ) {
        viewModelScope.launch {
            settingsDataStore.setSeasonalThemePreference(preference)
            showToast("外观主题已切换为：${preference.displayName}")
        }
    }

    fun setDailyRandomAppIcon(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setDailyRandomAppIcon(
                enabled = enabled,
                todayDate = io.github.mashirojkb.pickupcode.util.AppIconManager.currentLocalDateKey()
            )
            showToast(
                if (enabled) "已开启每日随机轮换，明日起打开应用时自动换新图标"
                else "已关闭：每日随机轮换图标"
            )
        }
    }

    fun markDailyIconRotatedToday(
        dateKey: String = io.github.mashirojkb.pickupcode.util.AppIconManager.currentLocalDateKey()
    ) {
        viewModelScope.launch {
            settingsDataStore.markDailyIconRotated(dateKey)
        }
    }

    fun markNotificationAccessPrompted() {
        viewModelScope.launch {
            settingsDataStore.setNotificationAccessPrompted(true)
        }
    }

    fun markPostNotificationsPrompted() {
        viewModelScope.launch {
            settingsDataStore.setPostNotificationsPrompted(true)
        }
    }

    fun markWidgetOnboardingPrompted() {
        viewModelScope.launch {
            settingsDataStore.setWidgetOnboardingPrompted(true)
        }
    }

    fun ensureFirstLaunchTimestampRecorded() {
        viewModelScope.launch {
            settingsDataStore.ensureFirstLaunchTimestampRecorded()
        }
    }

    fun setSubLocationGlobal(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setSubLocationGlobal(enabled)
            showToast(if (enabled) "已全部开启二级位置显示" else "已全部关闭二级位置显示")
        }
    }

    fun setPrioritizeSubLocationSort(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setPrioritizeSubLocationSort(enabled)
            showToast(if (enabled) "已开启：优先按二级位置排序" else "已关闭：优先按二级位置排序")
        }
    }

    fun setSubLocationForStation(stationNumber: Int, enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setSubLocationForStation(stationNumber, enabled)
        }
    }

    fun addCustomSubLocationRule(pattern: String, stationNumber: Int?, isRegex: Boolean) {
        viewModelScope.launch {
            val ok = settingsDataStore.addCustomSubLocationRule(pattern, stationNumber, isRegex)
            showToast(
                when {
                    ok -> "已添加二级位置规则"
                    isRegex && runCatching { Regex(pattern.trim()) }.isFailure -> "正则表达式格式有误"
                    else -> "该规则已存在或为空"
                }
            )
        }
    }

    fun removeCustomSubLocationRule(ruleId: String) {
        viewModelScope.launch {
            settingsDataStore.removeCustomSubLocationRule(ruleId)
        }
    }

    fun setClosingReminderEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            settingsDataStore.setClosingReminderEnabled(enabled)
            io.github.mashirojkb.pickupcode.service.StationClosingReminderManager.syncClosingReminderSync(appContext)
            showToast(if (enabled) "已开启打烊前提醒" else "已关闭打烊前提醒")
        }
    }

    fun setClosingReminderLeadMinutes(context: Context, leadMinutes: Int) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            settingsDataStore.setClosingReminderLeadMinutes(leadMinutes)
            io.github.mashirojkb.pickupcode.service.StationClosingReminderManager.syncClosingReminderSync(appContext)
        }
    }

    fun setGlobalBusinessHours(context: Context, hours: io.github.mashirojkb.pickupcode.data.local.StationBusinessHours) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            settingsDataStore.setGlobalBusinessHours(hours)
            io.github.mashirojkb.pickupcode.service.StationClosingReminderManager.syncClosingReminderSync(appContext)
            showToast("已保存营业时间段")
        }
    }

    fun setPerStationBusinessHoursEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            settingsDataStore.setPerStationBusinessHoursEnabled(enabled)
            io.github.mashirojkb.pickupcode.service.StationClosingReminderManager.syncClosingReminderSync(appContext)
            showToast(if (enabled) "已开启按快递房单独设置" else "已切回统一使用全局营业时间")
        }
    }

    fun setStationCustomBusinessHours(
        context: Context,
        stationNumber: Int,
        hours: io.github.mashirojkb.pickupcode.data.local.StationBusinessHours?
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            settingsDataStore.setStationCustomBusinessHours(stationNumber, hours)
            io.github.mashirojkb.pickupcode.service.StationClosingReminderManager.syncClosingReminderSync(appContext)
            showToast(if (hours != null && hours.enabled) "已保存独立营业时间段" else "已恢复跟随全局营业时间")
        }
    }

    fun setLargeFontPickupModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setLargeFontPickupModeEnabled(enabled)
            showToast(if (enabled) "已开启到站取件大字模式" else "已关闭到站取件大字模式")
        }
    }

    fun setElderModeEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            settingsDataStore.setElderModeEnabled(enabled)
            io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider.notifyWidgetDataChanged(appContext)
            showToast(if (enabled) "已开启长辈模式" else "已关闭长辈模式")
        }
    }

    fun setSwipeToMarkPickedUpEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setSwipeToMarkPickedUpEnabled(enabled)
        }
    }

    private fun isIslandTerminology(context: Context): Boolean {
        val canPromote = io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
            .canPostPromotedNotifications(context)
        return io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager
            .detectLiveUpdateRomStatus(canPostPromotedNotifications = canPromote)
            .useIslandTerminology
    }

    fun setLiveUpdateEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            settingsDataStore.setLiveUpdateEnabled(enabled)
            io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.syncLiveUpdateSync(appContext)
            val name = if (isIslandTerminology(appContext)) "灵动岛提醒" else "实况通知"
            showToast(if (enabled) "已开启$name" else "已关闭$name")
        }
    }

    fun setLiveUpdateMode(context: Context, mode: io.github.mashirojkb.pickupcode.data.local.LiveUpdateMode) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            settingsDataStore.setLiveUpdateMode(mode)
            io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.syncLiveUpdateSync(appContext)
            showToast("已切换为：${mode.displayName}")
        }
    }

    fun setLiveUpdateSchedule(context: Context, startMinute: Int, endMinute: Int) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            settingsDataStore.setLiveUpdateSchedule(startMinute, endMinute)
            io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.syncLiveUpdateSync(appContext)
            val startText = io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.formatMinuteOfDay(startMinute)
            val endText = io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.formatMinuteOfDay(endMinute)
            showToast("显示时段已更新：$startText ～ $endText")
        }
    }

    fun setLiveUpdateLockscreenPersistent(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            settingsDataStore.setLiveUpdateLockscreenPersistent(enabled)
            io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.syncLiveUpdateSync(appContext)
            showToast(if (enabled) "已开启锁屏常驻显示" else "已关闭锁屏常驻显示")
        }
    }

    fun setExcludeFromRecents(context: Context, exclude: Boolean) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            settingsDataStore.setExcludeFromRecents(exclude)
            io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.applyExcludeFromRecents(appContext, exclude)
            showToast(if (exclude) "已在最近任务中隐藏" else "已恢复最近任务显示")
        }
    }

    fun setAutoStartConfirmed(confirmed: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setAutoStartConfirmed(confirmed)
        }
    }

    fun setOverdueAlertEnabled(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            settingsDataStore.setOverdueAlertEnabled(enabled)
            io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.syncLiveUpdateSync(appContext)
            io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider.notifyWidgetDataChanged(appContext)
            showToast(if (enabled) "已开启超期滞留预警" else "已关闭超期滞留预警")
        }
    }

    fun setOverdueAlertDays(context: Context, days: Int) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            settingsDataStore.setOverdueAlertDays(days)
            io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.syncLiveUpdateSync(appContext)
            io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider.notifyWidgetDataChanged(appContext)
            showToast("超期提醒阈值已设为 $days 天")
        }
    }

    fun setAutoAddNewStation(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setAutoAddNewStation(enabled)
            showToast(if (enabled) "已开启自动添加新快递房" else "已关闭自动添加新快递房")
        }
    }

    fun setAutoReadClipboardOnLaunch(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setAutoReadClipboardOnLaunch(enabled)
            showToast(if (enabled) "已开启打开时识别剪贴板" else "已关闭打开时识别剪贴板")
        }
    }

    @Volatile
    private var lastProcessedClipboardFingerprint: String = ""

    fun tryAutoIngestClipboardText(rawText: String) {
        val cleaned = rawText.trim()
        if (cleaned.isEmpty() || cleaned.length > 2000) return
        val fingerprint = computeClipboardFingerprint(cleaned)
        if (fingerprint.isEmpty() || fingerprint == lastProcessedClipboardFingerprint) return
        lastProcessedClipboardFingerprint = fingerprint

        launchWriteGuarded {
            val currentSettings = repository.settingsFlow.first()
            if (!currentSettings.autoReadClipboardOnLaunch) return@launchWriteGuarded
            val report = repository.ingestRawMessageReport(
                rawText = cleaned,
                source = PickupItemEntity.SOURCE_CLIPBOARD,
                senderOrPackage = "clipboard_auto",
                preloadedSettings = currentSettings
            )
            if (report.addedOrUpdatedCount > 0) {
                showToast("已从剪贴板识别 ${report.addedOrUpdatedCount} 个取件码")
            }
        }
    }

    private fun computeClipboardFingerprint(text: String): String {
        return runCatching {
            val digest = java.security.MessageDigest.getInstance("SHA-256")
                .digest(text.toByteArray(Charsets.UTF_8))
            digest.joinToString("") { "%02x".format(it) }
        }.getOrDefault("")
    }

    val notificationHistory: StateFlow<List<io.github.mashirojkb.pickupcode.data.local.NotificationHistoryRecord>> =
        io.github.mashirojkb.pickupcode.data.local.NotificationHistoryStore.recordsFlow

    fun ensureNotificationHistoryLoaded(context: Context) {
        val appContext = context.applicationContext
        activeScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            io.github.mashirojkb.pickupcode.data.local.NotificationHistoryStore.ensureLoaded(appContext)
        }
    }

    fun setNotificationListenAllApps(context: Context? = null, allApps: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setNotificationListenAllApps(
                allApps = allApps,
                defaultIncludedPackages = io.github.mashirojkb.pickupcode.service.PickupNotificationListenerService
                    .resolveCommonPackages(context)
            )
            showToast(if (allApps) "已切换为监听全部应用通知" else "已切换为仅监听常见应用")
        }
    }

    fun setNotificationPackageEnabled(packageName: String, enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setNotificationPackageEnabled(packageName, enabled)
        }
    }

    fun removeResidualNotificationPackage(packageName: String) {
        viewModelScope.launch {
            settingsDataStore.removeResidualNotificationPackage(packageName)
            showToast("已移除残留配置")
        }
    }

    fun rescanActiveNotifications(context: Context) {
        val appContext = context.applicationContext
        launchWriteGuarded {
            val result = io.github.mashirojkb.pickupcode.service.PickupNotificationListenerService
                .rescanActiveNotifications(appContext)
            if (!result.serviceConnected) {
                showToast("通知监听服务连接中，请稍后再试")
            } else if (result.addedOrUpdatedCount > 0) {
                showToast("已扫描当前通知栏，新增 ${result.addedOrUpdatedCount} 个取件码")
            } else {
                showToast("已扫描当前通知栏，暂无新的取件码")
            }
        }
    }

    fun rescanNotificationHistory(context: Context) {
        val appContext = context.applicationContext
        launchWriteGuarded {
            val summary = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val currentSettings = repository.settingsFlow.first()
                val loadedRecords = io.github.mashirojkb.pickupcode.data.local.NotificationHistoryStore
                    .ensureLoaded(appContext)
                if (loadedRecords.isEmpty()) {
                    return@withContext 0 to 0
                }
                val selfPkg = runCatching { appContext.packageName }.getOrDefault("")
                // 批量重扫默认遵守当前「监听应用」配置
                val eligibleRecords = loadedRecords.filter { record ->
                    io.github.mashirojkb.pickupcode.service.PickupNotificationListenerService
                        .isPackageAllowedForSettings(
                            pkg = record.packageName,
                            settings = currentSettings,
                            selfPackageName = selfPkg
                        )
                }
                if (eligibleRecords.isEmpty()) {
                    return@withContext 0 to -1
                }
                val orderedRecords = eligibleRecords.sortedBy { it.firstPostTime }
                val codeUpdates = LinkedHashMap<String, List<String>>()
                var totalAddedOrUpdated = 0
                for (record in orderedRecords) {
                    val parsedResults = io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser.parse(
                        rawText = record.text,
                        stationRules = currentSettings.stationRules,
                        excludedCodeTokens = currentSettings.excludedCodeTokens
                    )
                    val report = repository.ingestRawMessageReport(
                        rawText = record.text,
                        source = PickupItemEntity.SOURCE_NOTIFICATION,
                        senderOrPackage = record.packageName,
                        messageTimestamp = record.firstPostTime,
                        preloadedStationRules = currentSettings.stationRules,
                        preloadedExcludedTokens = currentSettings.excludedCodeTokens,
                        preloadedSettings = currentSettings,
                        preParsedResults = parsedResults
                    )
                    if (report.effectiveCodes != record.extractedCodes) {
                        codeUpdates[record.id] = report.effectiveCodes
                    }
                    totalAddedOrUpdated += report.addedOrUpdatedCount
                }
                if (codeUpdates.isNotEmpty()) {
                    io.github.mashirojkb.pickupcode.data.local.NotificationHistoryStore
                        .batchUpdateExtractedCodes(appContext, codeUpdates)
                }
                if (totalAddedOrUpdated > 0) {
                    runCatching {
                        io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider.notifyWidgetDataChangedSuspend(appContext)
                        io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.syncLiveUpdateSync(
                            appContext,
                            newParcelArrived = true
                        )
                        io.github.mashirojkb.pickupcode.service.StationClosingReminderManager.syncClosingReminderSync(appContext)
                    }
                }
                totalAddedOrUpdated to orderedRecords.size
            }
            val (addedOrUpdated, scannedCount) = summary
            when {
                scannedCount == 0 -> showToast("暂无可重扫的历史通知记录")
                scannedCount < 0 -> showToast("当前筛选范围内暂无可重扫的历史通知")
                addedOrUpdated > 0 ->
                    showToast("重扫完成，新增 ${addedOrUpdated} 个取件码")
                else ->
                    showToast("已重扫 ${scannedCount} 条历史通知，暂无新增取件码")
            }
        }
    }

    fun rescanSingleNotificationRecord(
        context: Context,
        record: io.github.mashirojkb.pickupcode.data.local.NotificationHistoryRecord
    ) {
        val appContext = context.applicationContext
        launchWriteGuarded {
            val report = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val currentSettings = repository.settingsFlow.first()
                val parsedResults = io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser.parse(
                    rawText = record.text,
                    stationRules = currentSettings.stationRules,
                    excludedCodeTokens = currentSettings.excludedCodeTokens
                )
                val ingestReport = repository.ingestRawMessageReport(
                    rawText = record.text,
                    source = PickupItemEntity.SOURCE_NOTIFICATION,
                    senderOrPackage = record.packageName,
                    messageTimestamp = record.firstPostTime,
                    preloadedStationRules = currentSettings.stationRules,
                    preloadedExcludedTokens = currentSettings.excludedCodeTokens,
                    preloadedSettings = currentSettings,
                    preParsedResults = parsedResults
                )
                io.github.mashirojkb.pickupcode.data.local.NotificationHistoryStore.updateExtractedCodes(
                    context = appContext,
                    recordId = record.id,
                    extractedCodes = ingestReport.effectiveCodes
                )
                if (ingestReport.addedOrUpdatedCount > 0) {
                    runCatching {
                        io.github.mashirojkb.pickupcode.widget.PickupWidgetProvider.notifyWidgetDataChangedSuspend(appContext)
                        io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.syncLiveUpdateSync(
                            appContext,
                            newParcelArrived = true
                        )
                        io.github.mashirojkb.pickupcode.service.StationClosingReminderManager.syncClosingReminderSync(appContext)
                    }
                }
                ingestReport
            }
            if (report.addedOrUpdatedCount > 0) {
                showToast("已从历史通知提取 ${report.addedOrUpdatedCount} 个取件码")
            } else {
                showToast(formatNoNewIngestFeedback(report, isScreenshot = false))
            }
        }
    }

    fun clearNotificationHistory(context: Context) {
        val appContext = context.applicationContext
        activeScope.launch {
            val cleared = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                io.github.mashirojkb.pickupcode.data.local.NotificationHistoryStore.clearAll(appContext)
            }
            if (cleared) {
                showToast("已清空历史通知记录")
            } else {
                showToast("清空历史通知记录失败，请重试")
            }
        }
    }

    fun splitStationRule(
        sourceStationNumber: Int,
        sourceRemainingKeywords: List<String>,
        newStationName: String,
        newStationKeywords: List<String>
    ) {
        launchWriteGuarded {
            val newNum = settingsDataStore.splitStationRule(
                sourceStationNumber = sourceStationNumber,
                sourceRemainingKeywords = sourceRemainingKeywords,
                newStationName = newStationName,
                newStationKeywords = newStationKeywords
            )
            if (newNum > 0) {
                repository.reapplyStationRules()
                val label = newStationName.trim().ifEmpty { newStationKeywords.firstOrNull().orEmpty() }
                showToast("已拆出「$label」并重新归类")
            } else {
                showToast("请至少填写一个差异化关键词")
            }
        }
    }

    fun setAppShortcutIds(context: Context, ids: List<String>) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val normalized = io.github.mashirojkb.pickupcode.util.AppShortcutsManager.normalizeShortcutIds(ids)
            settingsDataStore.setAppShortcutIds(normalized)
            io.github.mashirojkb.pickupcode.util.AppShortcutsManager.syncDynamicShortcuts(
                context = appContext,
                selectedIds = normalized,
                useOriginalBrandIcons = settingsState.value.useOriginalBrandIcons
            )
            showToast("已更新桌面快捷方式")
        }
    }

    fun exportStationRulesTokenText(): String =
        settingsDataStore.exportStationRulesToken(settingsState.value.stationRules)

    fun toggleLiveUpdateManualPreview(
        context: Context,
        currentlyActive: Boolean,
        onCompleted: (Boolean) -> Unit = {}
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val isIsland = isIslandTerminology(appContext)
            val name = if (isIsland) "灵动岛" else "实况通知"
            if (currentlyActive) {
                io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.stopManualPreview(appContext)
                showToast("已收起$name")
                onCompleted(false)
            } else {
                val pendingCount = itemsState.value.count { !it.isPickedUp }
                if (pendingCount <= 0) {
                    showToast("当前暂无待取快递")
                    onCompleted(false)
                    return@launch
                }
                if (!io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.hasPostNotificationsPermission(appContext)) {
                    showToast("请先开启通知权限")
                    onCompleted(false)
                    return@launch
                }
                val shown = io.github.mashirojkb.pickupcode.service.PickupLiveUpdateManager.triggerManualShowNow(appContext)
                if (shown) {
                    showToast(if (isIsland) "已上岛显示" else "已显示实况通知")
                } else {
                    showToast("无法显示，请检查通知权限")
                }
                onCompleted(shown)
            }
        }
    }

    fun reorderIdentityCodes(orderedTypes: List<io.github.mashirojkb.pickupcode.ui.components.IdentityCodeType>) {
        viewModelScope.launch {
            settingsDataStore.setIdentityCodeOrder(orderedTypes)
        }
    }

    fun setPickupSortMode(mode: io.github.mashirojkb.pickupcode.data.local.PickupSortMode) {
        viewModelScope.launch {
            settingsDataStore.setPickupSortMode(mode)
            showToast("已切换为：${mode.displayName}")
        }
    }

    fun exportStationRulesToClipboard(context: Context) {
        val rules = settingsState.value.stationRules
        val token = settingsDataStore.exportStationRulesToken(rules)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("取件码识别规则", token))
        showToast("已复制规则口令，可直接分享给他人导入")
    }

    fun importStationRulesFromText(rawText: String) {
        launchWriteGuarded {
            val count = try {
                repository.importStationRulesTokenAtomically(rawText)
            } catch (e: CancellationException) {
                throw e
            } catch (e: RecoveryWriteBlockedException) {
                throw e
            } catch (e: PickupRepository.RuleImportRollbackFailedException) {
                showToast("导入识别规则失败且恢复原规则异常，请核对快递房列表")
                return@launchWriteGuarded
            } catch (_: Throwable) {
                showToast("导入识别规则失败，已保留原规则")
                return@launchWriteGuarded
            }
            if (count > 0) {
                showToast("成功导入 $count 个快递房识别规则")
            } else {
                showToast("未识别到有效的识别规则口令")
            }
        }
    }

    fun addStationRule(displayName: String, badgeNumber: Int?, keywords: List<String>) {
        launchWriteGuarded {
            val num = settingsDataStore.addStationRule(displayName, badgeNumber, keywords)
            if (num <= 0) {
                showToast("快递房数量已达上限（100 个）")
                return@launchWriteGuarded
            }
            repository.reapplyStationRules()
            val trimmedName = displayName.trim().ifEmpty { "${num}号快递房" }
            showToast("已添加 $trimmedName")
        }
    }

    fun reorderStationRules(orderedRules: List<io.github.mashirojkb.pickupcode.data.local.StationRule>) {
        viewModelScope.launch {
            settingsDataStore.reorderStationRules(orderedRules)
        }
    }

    fun deleteStationRule(stationNumber: Int) {
        launchWriteGuarded {
            val name = settingsState.value.stationRules
                .firstOrNull { it.stationNumber == stationNumber }
                ?.displayName
                ?: "${stationNumber}号快递房"
            settingsDataStore.removeStationRule(stationNumber)
            repository.reapplyStationRules()
            showToast("已删除 $name 规则")
        }
    }

    fun addStationKeyword(stationNumber: Int, keyword: String) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return
        val existingKeywords = settingsState.value.stationRules
            .firstOrNull { it.stationNumber == stationNumber }
            ?.keywords
            .orEmpty()
        if (existingKeywords.any { it.equals(trimmed, ignoreCase = true) }) {
            showToast("关键词「$trimmed」已存在")
            return
        }
        launchWriteGuarded {
            settingsDataStore.addKeywordToStation(stationNumber, trimmed)
            repository.reapplyStationRules()
            val name = settingsState.value.stationRules
                .firstOrNull { it.stationNumber == stationNumber }
                ?.displayName
                ?: "${stationNumber}号快递房"
            showToast("已将「$trimmed」添加至 $name")
        }
    }

    fun removeStationKeyword(stationNumber: Int, keyword: String) {
        launchWriteGuarded {
            settingsDataStore.removeKeywordFromStation(stationNumber, keyword)
            repository.reapplyStationRules()
            showToast("已移除关键词「$keyword」")
        }
    }

    fun updateStationRuleInfo(
        stationNumber: Int,
        displayName: String,
        badgeNumber: Int?,
        keywords: List<String>,
        pendingNewKeyword: String = ""
    ) {
        launchWriteGuarded {
            val extra = pendingNewKeyword.trim()
            val mergedKeywords = if (extra.isNotEmpty() && keywords.none { it.equals(extra, ignoreCase = true) }) {
                keywords + extra
            } else {
                keywords
            }
            settingsDataStore.updateStationRule(stationNumber, displayName, badgeNumber, mergedKeywords)
            repository.reapplyStationRules()
            showToast("已保存规则修改")
        }
    }

    fun addExcludedCodeToken(rawToken: String) {
        val cleaned = SettingsDataStore.normalizeExcludedToken(rawToken)
        if (cleaned.isEmpty()) {
            showToast("请输入需要屏蔽的门牌或编号")
            return
        }
        launchWriteGuarded {
            val added = settingsDataStore.addExcludedCodeToken(cleaned)
            if (!added) {
                showToast("屏蔽词「$cleaned」已存在")
                return@launchWriteGuarded
            }
            val purged = repository.purgePendingItemsMatchingExcludedToken(cleaned)
            if (purged > 0) {
                showToast("已屏蔽「$cleaned」，并清理 $purged 条误识别记录")
            } else {
                showToast("已添加屏蔽词「$cleaned」")
            }
        }
    }

    fun removeExcludedCodeToken(token: String) {
        viewModelScope.launch {
            settingsDataStore.removeExcludedCodeToken(token)
            showToast("已移除屏蔽词「$token」")
        }
    }

    fun resetStationRules() {
        launchWriteGuarded {
            settingsDataStore.resetStationRulesToDefault()
            repository.reapplyStationRules()
            showToast("已恢复默认识别规则")
        }
    }

    companion object {
        internal const val RECOVERY_WRITE_BLOCKED_TOAST = "存在待处理的备份恢复快照，请先完成或放弃恢复"
    }

    class Factory(
        private val repository: PickupRepository,
        private val settingsDataStore: SettingsDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PickupViewModel(repository, settingsDataStore) as T
        }
    }
}
