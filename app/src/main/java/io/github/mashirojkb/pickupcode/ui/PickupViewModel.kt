package io.github.mashirojkb.pickupcode.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.repository.PickupRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PickupViewModel(
    private val repository: PickupRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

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
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val settingsState: StateFlow<AppSettings> = repository.settingsFlow
        .onEach { _isSettingsLoaded.value = true }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings()
        )

    // 多选勾选的记录 ID 集合
    private val _selectedItemIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedItemIds: StateFlow<Set<Long>> = _selectedItemIds.asStateFlow()

    // 确认已取后 3 秒内可撤销的记录 ID 列表
    private val _undoableItemIds = MutableStateFlow<List<Long>>(emptyList())
    val undoableItemIds: StateFlow<List<Long>> = _undoableItemIds.asStateFlow()

    private val _capsuleToastMessage = MutableStateFlow<String?>(null)
    val capsuleToastMessage: StateFlow<String?> = _capsuleToastMessage.asStateFlow()

    private val _isRefreshingSms = MutableStateFlow(false)
    val isRefreshingSms: StateFlow<Boolean> = _isRefreshingSms.asStateFlow()

    private var toastJob: Job? = null
    private var undoTimerJob: Job? = null
    private var undoGeneration: Long = 0L
    private var isSmsScanRunning: Boolean = false
    private var lastSmsScanCompletedAtMs: Long = 0L

    fun showCapsuleToast(message: String) {
        toastJob?.cancel()
        toastJob = viewModelScope.launch {
            _capsuleToastMessage.value = message
            delay(2500L)
            _capsuleToastMessage.value = null
        }
    }

    /**
     * 立即收起顶部轻提示胶囊（如连续下拉刷新时避免旧提示遮挡扫描胶囊）
     */
    fun clearCapsuleToast() {
        toastJob?.cancel()
        toastJob = null
        _capsuleToastMessage.value = null
    }

    /**
     * 每次打开应用（冷启动与热启动）自动扫描最近 7 天短信，自动排除已取快递
     */
    fun scanRecentSmsOnAppOpen(context: Context) {
        val now = System.currentTimeMillis()
        if (isSmsScanRunning || now - lastSmsScanCompletedAtMs < 1200L) return
        isSmsScanRunning = true
        viewModelScope.launch {
            try {
                val count = repository.scanRecentSmsInbox(context)
                lastSmsScanCompletedAtMs = System.currentTimeMillis()
                if (count > 0) {
                    showCapsuleToast("已自动同步 $count 条新取件码")
                }
            } finally {
                isSmsScanRunning = false
            }
        }
    }

    /**
     * 首页下拉手动刷新：重新扫描最近 7 天短信并给出明确胶囊反馈
     */
    fun refreshSmsManually(context: Context) {
        if (_isRefreshingSms.value) return
        clearCapsuleToast()
        viewModelScope.launch {
            _isRefreshingSms.value = true
            isSmsScanRunning = true
            val startedAt = System.currentTimeMillis()
            try {
                val count = repository.scanRecentSmsInbox(context)
                lastSmsScanCompletedAtMs = System.currentTimeMillis()
                val elapsed = System.currentTimeMillis() - startedAt
                if (elapsed < 420L) {
                    delay(420L - elapsed)
                }
                if (count > 0) {
                    showCapsuleToast("已同步 $count 条新取件码")
                } else {
                    showCapsuleToast("已是最新，暂无新取件码")
                }
            } finally {
                isSmsScanRunning = false
                _isRefreshingSms.value = false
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
     * 点击底部中间「确认已取」按钮：
     * 勾选的快递立即消失，并在相同位置显示 3 秒内可点击的「撤销」按钮
     */
    fun confirmSelectedPickedUp() {
        val pendingIds = itemsState.value.asSequence().filter { !it.isPickedUp }.map { it.id }.toSet()
        val idsToConfirm = _selectedItemIds.value.filter { it in pendingIds }
        if (idsToConfirm.isEmpty()) {
            _selectedItemIds.value = emptySet()
            return
        }

        _selectedItemIds.value = emptySet()
        val generation = ++undoGeneration
        undoTimerJob?.cancel()
        _undoableItemIds.value = emptyList()

        viewModelScope.launch {
            repository.confirmPickedUpBatch(idsToConfirm)
            if (undoGeneration != generation) return@launch
            _undoableItemIds.value = idsToConfirm
            undoTimerJob?.cancel()
            undoTimerJob = viewModelScope.launch {
                delay(3000L)
                if (undoGeneration == generation) {
                    _undoableItemIds.value = emptyList()
                }
            }
        }
    }

    /**
     * 长按单条取件码直接标记为已取（同样支持 3 秒底部撤销）
     */
    fun markSingleItemPickedUp(item: PickupItemEntity) {
        _selectedItemIds.value = _selectedItemIds.value - item.id
        val generation = ++undoGeneration
        undoTimerJob?.cancel()
        _undoableItemIds.value = emptyList()

        viewModelScope.launch {
            repository.confirmPickedUpBatch(listOf(item.id))
            if (undoGeneration != generation) return@launch
            _undoableItemIds.value = listOf(item.id)
            undoTimerJob?.cancel()
            undoTimerJob = viewModelScope.launch {
                delay(3000L)
                if (undoGeneration == generation) {
                    _undoableItemIds.value = emptyList()
                }
            }
        }
    }

    /**
     * 同快递房一键全部已取（复用 3 秒底部「撤销已取」防误操作）
     */
    fun markStationItemsPickedUp(stationDisplayName: String, stationItems: List<PickupItemEntity>) {
        val idsToConfirm = stationItems.asSequence()
            .filter { !it.isPickedUp }
            .map { it.id }
            .toList()
        if (idsToConfirm.isEmpty()) return

        val idSet = idsToConfirm.toSet()
        _selectedItemIds.value = _selectedItemIds.value - idSet
        val generation = ++undoGeneration
        undoTimerJob?.cancel()
        _undoableItemIds.value = emptyList()

        viewModelScope.launch {
            repository.confirmPickedUpBatch(idsToConfirm)
            showCapsuleToast("已将「$stationDisplayName」全部 ${idsToConfirm.size} 件标为已取")
            if (undoGeneration != generation) return@launch
            _undoableItemIds.value = idsToConfirm
            undoTimerJob?.cancel()
            undoTimerJob = viewModelScope.launch {
                delay(3000L)
                if (undoGeneration == generation) {
                    _undoableItemIds.value = emptyList()
                }
            }
        }
    }

    /**
     * 3 秒内点击底部中间「撤销」按钮：恢复刚刚确认已取的快递
     */
    fun undoRecentPickedUp() {
        val idsToRestore = _undoableItemIds.value
        if (idsToRestore.isEmpty()) return

        undoGeneration++
        undoTimerJob?.cancel()
        _undoableItemIds.value = emptyList()

        viewModelScope.launch {
            repository.undoPickedUpBatch(idsToRestore)
            showCapsuleToast("已撤销，恢复 ${idsToRestore.size} 件待取快递")
        }
    }

    /**
     * 从「历史包裹」中将单条已取快递恢复回待取列表
     */
    fun restorePickedUpItem(item: PickupItemEntity) {
        viewModelScope.launch {
            repository.undoPickedUpBatch(listOf(item.id))
            showCapsuleToast("已将 ${item.code} 恢复至待取列表")
        }
    }

    fun updateProductRemark(itemId: Long, productName: String) {
        viewModelScope.launch {
            repository.updateProductRemark(itemId, productName)
            showCapsuleToast(if (productName.isBlank()) "已清空商品备注" else "已备注商品：${productName.trim()}")
        }
    }

    fun updateStationNumber(itemId: Long, stationNumber: Int) {
        updateStationNumberAndRememberKeyword(itemId, stationNumber, keywordToRemember = null)
    }

    /**
     * 修改取件码归属快递房，并可选同时记住驿站关键词并立即重算其余未分类包裹
     */
    fun updateStationNumberAndRememberKeyword(
        itemId: Long,
        stationNumber: Int,
        keywordToRemember: String?
    ) {
        viewModelScope.launch {
            repository.updateStationNumber(itemId, stationNumber)
            val label = if (stationNumber > 0) {
                val rule = settingsState.value.stationRules.firstOrNull { it.stationNumber == stationNumber }
                rule?.displayName ?: "${stationNumber}号快递房"
            } else {
                "待分类快递房"
            }
            val trimmedKw = keywordToRemember?.trim().orEmpty()
            if (stationNumber > 0 && trimmedKw.isNotEmpty()) {
                val existingKeywords = settingsState.value.stationRules
                    .firstOrNull { it.stationNumber == stationNumber }
                    ?.keywords
                    .orEmpty()
                if (existingKeywords.none { it.equals(trimmedKw, ignoreCase = true) }) {
                    settingsDataStore.addKeywordToStation(stationNumber, trimmedKw)
                    repository.reapplyStationRules()
                    showCapsuleToast("已归入 $label 并记住关键词「$trimmedKw」")
                    return@launch
                }
            }
            showCapsuleToast("已归入 $label")
        }
    }

    /**
     * 清空全部已取历史包裹
     */
    fun clearAllPickedUpHistory() {
        undoGeneration++
        undoTimerJob?.cancel()
        _undoableItemIds.value = emptyList()
        viewModelScope.launch {
            val deleted = repository.clearAllPickedUpHistory()
            if (deleted > 0) {
                showCapsuleToast("已清空 $deleted 条历史包裹")
            } else {
                showCapsuleToast("暂无历史包裹可清空")
            }
        }
    }

    fun deleteItem(item: PickupItemEntity) {
        viewModelScope.launch {
            _selectedItemIds.value = _selectedItemIds.value - item.id
            _undoableItemIds.value = _undoableItemIds.value.filterNot { it == item.id }
            repository.deleteItem(item.id)
            showCapsuleToast("已删除取件码 ${item.code}")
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

        val deleteSet = idsToDelete.toSet()
        _selectedItemIds.value = emptySet()
        _undoableItemIds.value = _undoableItemIds.value.filterNot { it in deleteSet }
        viewModelScope.launch {
            repository.deleteItemsBatch(idsToDelete)
            showCapsuleToast("已删除 ${idsToDelete.size} 条取件码")
        }
    }

    fun pasteAndParseSms(
        rawText: String,
        preferredStationNumber: Int? = null
    ) {
        viewModelScope.launch {
            val count = repository.ingestRawMessage(
                rawText = rawText,
                source = PickupItemEntity.SOURCE_MANUAL,
                senderOrPackage = "clipboard",
                preferredStationNumber = preferredStationNumber
            )
            if (count > 0) {
                showCapsuleToast("智能解析成功：提取 $count 个取件码")
            } else {
                showCapsuleToast("未识别到新的有效取件码")
            }
        }
    }

    fun addManualPickupCode(code: String, stationNumber: Int, productName: String) {
        val cleanCode = code.trim().uppercase()
        if (cleanCode.isEmpty()) return
        viewModelScope.launch {
            val added = repository.addManualPickupCode(
                code = cleanCode,
                stationNumber = stationNumber,
                productName = productName
            )
            showCapsuleToast(
                if (added) "已添加取件码 $cleanCode" else "取件码 $cleanCode 已在待取列表中"
            )
        }
    }

    fun markStationCountPrompted() {
        viewModelScope.launch {
            settingsDataStore.setStationCountPrompted(true)
        }
    }

    fun configureInitialStationCount(count: Int) {
        val safeCount = count.coerceIn(1, 20)
        viewModelScope.launch {
            settingsDataStore.configureStationRulesByCount(safeCount)
            repository.reapplyStationRules()
            showCapsuleToast("已配置 $safeCount 个快递房识别规则")
        }
    }

    fun setShowCainiaoAppIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowCainiaoAppIdentityBanner(enabled)
            showCapsuleToast(
                if (enabled) "已开启：菜鸟APP" else "已关闭：菜鸟APP"
            )
        }
    }

    fun setShowCainiaoIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowCainiaoIdentityBanner(enabled)
            showCapsuleToast(
                if (enabled) "已开启：菜鸟身份码" else "已关闭：菜鸟身份码"
            )
        }
    }

    fun setShowTaobaoIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowTaobaoIdentityBanner(enabled)
            showCapsuleToast(
                if (enabled) "已开启：淘宝身份码" else "已关闭：淘宝身份码"
            )
        }
    }

    fun setShowPinduoduoIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowPinduoduoIdentityBanner(enabled)
            showCapsuleToast(
                if (enabled) "已开启：拼多多取件码" else "已关闭：拼多多取件码"
            )
        }
    }

    fun setShowJdIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowJdIdentityBanner(enabled)
            showCapsuleToast(
                if (enabled) "已开启：京东身份码" else "已关闭：京东身份码"
            )
        }
    }

    fun setShowDouyinIdentityBanner(enabled: Boolean) {
        viewModelScope.launch {
            settingsDataStore.setShowDouyinIdentityBanner(enabled)
            showCapsuleToast(
                if (enabled) "已开启：抖音订单" else "已关闭：抖音订单"
            )
        }
    }

    fun reorderHomeSections(orderedSections: List<io.github.mashirojkb.pickupcode.data.local.HomeSectionType>) {
        viewModelScope.launch {
            settingsDataStore.setHomeSectionOrder(orderedSections)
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
            showCapsuleToast("已切换为：${mode.displayName}")
        }
    }

    fun reorderStationPickupCodes(reorderedItemIds: List<Long>) {
        val activePendingIds = itemsState.value.asSequence()
            .filter { !it.isPickedUp }
            .map { it.id }
            .toSet()
        viewModelScope.launch {
            settingsDataStore.updateManualPickupOrderForStation(
                reorderedStationIds = reorderedItemIds,
                activePendingIds = activePendingIds
            )
        }
    }

    fun exportStationRulesToClipboard(context: Context) {
        val rules = settingsState.value.stationRules
        val token = settingsDataStore.exportStationRulesToken(rules)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("取件码识别规则", token))
        showCapsuleToast("已复制规则口令，可直接分享给同学")
    }

    fun importStationRulesFromText(rawText: String) {
        viewModelScope.launch {
            val count = settingsDataStore.importStationRulesToken(rawText)
            if (count > 0) {
                repository.reapplyStationRules()
                showCapsuleToast("成功导入 $count 个快递房识别规则")
            } else {
                showCapsuleToast("未识别到有效的识别规则口令")
            }
        }
    }

    fun addStationRule(displayName: String, badgeNumber: Int?, keywords: List<String>) {
        viewModelScope.launch {
            val num = settingsDataStore.addStationRule(displayName, badgeNumber, keywords)
            repository.reapplyStationRules()
            val trimmedName = displayName.trim().ifEmpty { "${num}号快递房" }
            showCapsuleToast("已添加 $trimmedName")
        }
    }

    fun reorderStationRules(orderedRules: List<io.github.mashirojkb.pickupcode.data.local.StationRule>) {
        viewModelScope.launch {
            settingsDataStore.reorderStationRules(orderedRules)
        }
    }

    fun deleteStationRule(stationNumber: Int) {
        viewModelScope.launch {
            val name = settingsState.value.stationRules
                .firstOrNull { it.stationNumber == stationNumber }
                ?.displayName
                ?: "${stationNumber}号快递房"
            settingsDataStore.removeStationRule(stationNumber)
            repository.reapplyStationRules()
            showCapsuleToast("已删除 $name 规则")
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
            showCapsuleToast("关键词「$trimmed」已存在")
            return
        }
        viewModelScope.launch {
            settingsDataStore.addKeywordToStation(stationNumber, trimmed)
            repository.reapplyStationRules()
            val name = settingsState.value.stationRules
                .firstOrNull { it.stationNumber == stationNumber }
                ?.displayName
                ?: "${stationNumber}号快递房"
            showCapsuleToast("已将「$trimmed」添加至 $name")
        }
    }

    fun removeStationKeyword(stationNumber: Int, keyword: String) {
        viewModelScope.launch {
            settingsDataStore.removeKeywordFromStation(stationNumber, keyword)
            repository.reapplyStationRules()
            showCapsuleToast("已移除关键词「$keyword」")
        }
    }

    fun updateStationRuleInfo(
        stationNumber: Int,
        displayName: String,
        badgeNumber: Int?,
        keywords: List<String>,
        pendingNewKeyword: String = ""
    ) {
        viewModelScope.launch {
            val extra = pendingNewKeyword.trim()
            val mergedKeywords = if (extra.isNotEmpty() && keywords.none { it.equals(extra, ignoreCase = true) }) {
                keywords + extra
            } else {
                keywords
            }
            settingsDataStore.updateStationRule(stationNumber, displayName, badgeNumber, mergedKeywords)
            repository.reapplyStationRules()
            showCapsuleToast("已保存规则修改")
        }
    }

    fun resetStationRules() {
        viewModelScope.launch {
            settingsDataStore.resetStationRulesToDefault()
            repository.reapplyStationRules()
            showCapsuleToast("已恢复默认识别规则")
        }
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
