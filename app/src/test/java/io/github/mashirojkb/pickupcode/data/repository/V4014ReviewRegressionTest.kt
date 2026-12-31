package io.github.mashirojkb.pickupcode.data.repository

import android.content.Context
import android.content.ContextWrapper
import io.github.mashirojkb.pickupcode.data.backup.LocalBackupManager
import io.github.mashirojkb.pickupcode.data.backup.RecoveryWriteBlockedException
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.NotificationHistoryRecord
import io.github.mashirojkb.pickupcode.data.local.NotificationHistoryStore
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.ProcessedSourceEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.repository.ReviewFixesRegressionTest.InMemoryPickupDao
import io.github.mashirojkb.pickupcode.service.PickupNotificationListenerService
import io.github.mashirojkb.pickupcode.ui.PickupViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * PickupCode v4.0.14 第六轮代码审查全部 10 项问题完整回归测试（v4.0.15）：
 * - P1-1: 通知隐私/非包裹过滤（4 类反例 + 3 类正例 + 旧缓存清洗）
 * - P1-2: 旧备份缺失通知范围字段时不覆盖本机配置
 * - P1-3: 同码多站合并 6 种排列顺序严格一致 + 二次导入幂等
 * - P1-4: 跨设备合并站号映射（同名异号复用 + 同号异站分配空闲号，覆盖保留/应用设置两模式）
 * - P1-5: 分享/划词不再导入规则口令 + 写锁拦截截图自动建站与原子导入回滚
 * - P2-6: 自动核销开启时首次重扫历史通知即按时间升序一次核销，计数拆分
 * - P2-7: 批量重扫默认遵守当前监听应用排除名单
 * - P2-8: 划词与分享入口均能直接识别纯分段码 `1-2-3045`，同时拦截登录验证码/电话/时间/门牌
 * - P2-9: 清空失败返回 false 且不清空内存 + 同进程跨 7 天实时过期淘汰
 * - P2-10: 300 条历史通知批量重扫全程后台 IO 且仅写盘 1 次
 */
class V4014ReviewRegressionTest {

    private val baseNow = 1_760_000_000_000L
    private val oneDay = 86_400_000L

    private lateinit var tempDir: File

    @Before
    fun setUp() {
        NotificationHistoryStore.resetMemoryCacheForTest()
        tempDir = Files.createTempDirectory("pickupcode_v4015_review_test").toFile()
    }

    @After
    fun tearDown() {
        NotificationHistoryStore.resetMemoryCacheForTest()
        tempDir.deleteRecursively()
    }

    private fun fakeContext(filesDir: File = tempDir): Context = object : ContextWrapper(null) {
        override fun getApplicationContext(): Context = this
        override fun getFilesDir(): File = filesDir
        override fun getPackageName(): String = "io.github.mashirojkb.pickupcode"
    }

    private fun allocateDummySettingsDataStore(): SettingsDataStore {
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe")
            .apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        return alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore
    }

    private fun createViewModelWithSettings(
        dao: InMemoryPickupDao,
        settings: AppSettings,
        scope: CoroutineScope,
        ensureWriteAllowed: () -> Unit = {}
    ): Pair<PickupViewModel, PickupRepository> {
        val dummySettings = allocateDummySettingsDataStore()
        // 覆写 dummySettings 的 settingsFlow 字段是不安全的（它是 val），直接通过子类代理不现实；
        // 但 ViewModel.settingsState 依赖 settingsDataStore.settingsFlow，我们可用真实 DataStore 或反射注入。
        val flowField = SettingsDataStore::class.java.getDeclaredField("settingsFlow")
            .apply { isAccessible = true }
        flowField.set(dummySettings, MutableStateFlow(settings))
        val repo = PickupRepository(
            pickupDao = dao,
            settingsDataStore = dummySettings,
            runInDbTransaction = dao::runAtomicTransaction,
            ensureWriteAllowed = ensureWriteAllowed
        )
        val vm = PickupViewModel(
            repository = repo,
            settingsDataStore = dummySettings,
            workScopeOverride = scope
        )
        return vm to repo
    }

    private suspend fun waitUntil(timeoutMs: Long = 3000L, predicate: suspend () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(20)
        }
    }

    // ─── P1-1: 登录验证码、银行交易、收款与私信计数绝不进入通知历史 + 旧缓存清洗 ───

    @Test
    fun p1_1_rejectsOtpBankingPaymentAndChatCountNotifications() {
        val negativeCases = listOf(
            "com.cainiao.wireless" to "【菜鸟驿站】您的登录验证码为 482910，请勿泄露。",
            "com.example.bank" to "尾号1234的储蓄卡消费人民币198元，余额3800元。",
            "com.eg.android.AlipayGphone" to "支付宝到账 320.00 元",
            "tv.danmaku.bili" to "你有 3 条新私信"
        )
        for ((pkg, text) in negativeCases) {
            assertFalse(
                "不应放行进入通知处理: $pkg / $text",
                PickupNotificationListenerService.shouldProcessNotificationText(pkg, text)
            )
            assertFalse(
                "不应写入历史通知缓存: $pkg / $text",
                NotificationHistoryStore.shouldCacheNotification(
                    packageName = pkg,
                    text = text,
                    isCommonExpressPackage = pkg in PickupNotificationListenerService.ALLOWED_PACKAGES,
                    extractedCodes = emptyList()
                )
            )
            assertFalse(
                "即使提取出伪数字码也不得绕过敏感拦截: $pkg / $text",
                NotificationHistoryStore.shouldCacheNotification(
                    packageName = pkg,
                    text = text,
                    isCommonExpressPackage = true,
                    extractedCodes = listOf("482910")
                )
            )
        }

        // 三类正例：真实到件、快递柜开柜验证码、可靠签收信号均允许缓存
        assertTrue(
            NotificationHistoryStore.shouldCacheNotification(
                packageName = "com.cainiao.wireless",
                text = "【菜鸟驿站】您的包裹已存放至东门菜鸟驿站，取件码 18-3-2045",
                isCommonExpressPackage = true,
                extractedCodes = listOf("18-3-2045")
            )
        )
        assertTrue(
            NotificationHistoryStore.shouldCacheNotification(
                packageName = "com.fcbox.hivebox",
                text = "【丰巢】您的包裹已存入丰巢智能柜，请凭开柜验证码 482910 取件",
                isCommonExpressPackage = true,
                extractedCodes = listOf("482910")
            )
        )
        assertTrue(
            NotificationHistoryStore.shouldCacheNotification(
                packageName = "com.cainiao.wireless",
                text = "【菜鸟驿站】您尾号 18-3-2045 的包裹已在东门驿站取件成功",
                isCommonExpressPackage = true,
                extractedCodes = emptyList()
            )
        )
        // 有明确到件动作与明确取件地点（即使未先抽到码）允许待复核缓存
        assertTrue(
            NotificationHistoryStore.shouldCacheNotification(
                packageName = "com.example.campus",
                text = "您的包裹已存放在西门快递房3排货架，请凭尾号8821领取",
                isCommonExpressPackage = false,
                extractedCodes = emptyList()
            )
        )

        // 旧缓存文件里残留的 4 条非快递噪声在加载时自动按新规则清洗并落盘
        val ctx = fakeContext()
        val dirtyRecords = negativeCases.mapIndexed { idx, (pkg, text) ->
            NotificationHistoryRecord(
                id = "dirty-$idx",
                packageName = pkg,
                appLabel = pkg,
                text = text,
                postTime = baseNow - 60_000L
            )
        } + NotificationHistoryRecord(
            id = "good-1",
            packageName = "com.cainiao.wireless",
            appLabel = "菜鸟",
            text = "【菜鸟驿站】您的包裹已存放至东门驿站，取件码 18-3-2045",
            postTime = baseNow - 30_000L,
            extractedCodes = listOf("18-3-2045")
        )
        val file = File(tempDir, "notification_history_v1.json")
        file.writeText(NotificationHistoryStore.serializeToJson(dirtyRecords), Charsets.UTF_8)
        NotificationHistoryStore.resetMemoryCacheForTest()

        val loaded = NotificationHistoryStore.ensureLoaded(ctx, nowMillis = baseNow)
        assertEquals(listOf("good-1"), loaded.map { it.id })
        val diskAfterClean = NotificationHistoryStore.parseFromJson(file.readText(Charsets.UTF_8))
        assertEquals(listOf("good-1"), diskAfterClean.map { it.id })
    }

    // ─── P1-2: 旧备份缺失通知范围字段时不覆盖本机监听配置 ───────────────────────

    @Test
    fun p1_2_legacyBackupWithoutNotificationScopeFieldsDoesNotFlagExplicitScope() {
        val rawJson = LocalBackupManager.serialize(
            settings = AppSettings(
                notificationListenAllApps = true,
                excludedNotificationPackages = setOf("com.noisy.app")
            ),
            items = emptyList(),
            exportedAtMillis = baseNow
        )
        val modernPayload = LocalBackupManager.parseStrict(rawJson).getOrThrow()
        assertTrue("新备份应标记显式包含通知监听范围", modernPayload.preferences.hasExplicitNotificationScope)
        assertEquals(setOf("com.noisy.app"), modernPayload.preferences.excludedNotificationPackages)

        val legacyObj = JSONObject(rawJson)
        val prefsObj = legacyObj.getJSONObject("preferences")
        prefsObj.remove("notificationListenAllApps")
        prefsObj.remove("excludedNotificationPackages")
        prefsObj.remove("includedNotificationPackages")

        val legacyPayload = LocalBackupManager.parseStrict(legacyObj.toString()).getOrThrow()
        assertFalse("缺失字段的旧备份不应覆盖本机通知监听范围", legacyPayload.preferences.hasExplicitNotificationScope)
    }

    // ─── P1-3: 同一份备份 6 种排列顺序合并结果严格一致且二次导入幂等 ───────────────

    @Test
    fun p1_3_mergeRestoreIsOrderIndependentAcrossAllSixPermutations() {
        val msg0 = "【菜鸟驿站】凭取件码 1-2-3045 到站取件，请尽快领取。"
        val msg1 = "【菜鸟驿站】凭取件码 1-2-3045 到1号房取件。"
        val msg2 = "【菜鸟驿站】凭取件码 1-2-3045 到2号房取件。"
        val item0 = PickupItemEntity(
            code = "1-2-3045",
            stationNumber = 0,
            stationRawName = "",
            productName = "未分站",
            isCustomRemark = true,
            rawMessage = msg0,
            createdAt = baseNow - 2 * oneDay,
            updatedAt = baseNow - 2 * oneDay,
            originalCode = "1-2-3045",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = ProcessedSourceEntity.computeParcelSourceFingerprint(msg0, baseNow - 2 * oneDay, "1-2-3045")
        )
        val item1 = PickupItemEntity(
            code = "1-2-3045",
            stationNumber = 1,
            stationRawName = "1号房",
            rawMessage = msg1,
            createdAt = baseNow - oneDay,
            updatedAt = baseNow - oneDay,
            originalCode = "1-2-3045",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = ProcessedSourceEntity.computeParcelSourceFingerprint(msg1, baseNow - oneDay, "1-2-3045")
        )
        val item2 = PickupItemEntity(
            code = "1-2-3045",
            stationNumber = 2,
            stationRawName = "2号房",
            rawMessage = msg2,
            createdAt = baseNow,
            updatedAt = baseNow,
            originalCode = "1-2-3045",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = ProcessedSourceEntity.computeParcelSourceFingerprint(msg2, baseNow, "1-2-3045")
        )

        val permutations = listOf(
            listOf(item0, item1, item2),
            listOf(item0, item2, item1),
            listOf(item1, item0, item2),
            listOf(item1, item2, item0),
            listOf(item2, item0, item1),
            listOf(item2, item1, item0)
        )

        for ((permIdx, order) in permutations.withIndex()) {
            val payload = LocalBackupManager.parseStrict(
                LocalBackupManager.serialize(AppSettings(), order, exportedAtMillis = baseNow)
            ).getOrThrow()
            val plan = LocalBackupManager.planMergeRestore(
                currentItems = emptyList(),
                currentSources = emptyList(),
                payload = payload,
                nowMillis = baseNow
            )
            assertEquals("排列 #$permIdx 必须保留全部 3 件包裹", 3, plan.itemsToInsert.size)
            assertEquals(
                "排列 #$permIdx 站号集合必须为 {0, 1, 2}",
                setOf(0, 1, 2),
                plan.itemsToInsert.map { it.stationNumber }.toSet()
            )
            val remarkHolders = plan.itemsToInsert.filter { it.productName == "未分站" }
            assertEquals("排列 #$permIdx 手写备注必须只属于 1 条记录", 1, remarkHolders.size)
            assertEquals("排列 #$permIdx 手写备注不得换站", 0, remarkHolders.first().stationNumber)

            // 幂等复导入：再次合并同一份备份不应新增或篡改任何记录
            val persisted = plan.itemsToInsert.mapIndexed { i, it -> it.copy(id = (i + 1).toLong()) }
            val secondPlan = LocalBackupManager.planMergeRestore(
                currentItems = persisted,
                currentSources = plan.sourcesToUpsert,
                payload = payload,
                nowMillis = baseNow
            )
            assertTrue("排列 #$permIdx 二次导入不应新增记录", secondPlan.itemsToInsert.isEmpty())
            assertTrue("排列 #$permIdx 二次导入不应篡改记录", secondPlan.itemsToUpdate.isEmpty())
        }
    }

    // ─── P1-4: 跨设备合并站号映射（同名异号复用 + 同号异站重分配，两模式全覆盖） ───

    @Test
    fun p1_4_crossDeviceMergeMapsSameNameDifferentNumberAndSameNumberDifferentStation() {
        // 场景 A：保留本机设置 + 同名异号（本机 1 号东门驿站 vs 备份 9 号东门驿站）
        val localEast = StationRule(stationNumber = 1, displayName = "东门驿站", keywords = listOf("东门驿站"))
        val backupEastAs9 = StationRule(stationNumber = 9, displayName = "东门驿站", keywords = listOf("东门驿站"))
        val rawMsgA = "【东门驿站】凭取件码 5-1-2088 取件"
        val backupItem9 = PickupItemEntity(
            code = "5-1-2088",
            stationNumber = 9,
            stationRawName = "东门驿站",
            rawMessage = rawMsgA,
            createdAt = baseNow,
            originalCode = "5-1-2088",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = ProcessedSourceEntity.computeParcelSourceFingerprint(rawMsgA, baseNow, "5-1-2088")
        )
        val payloadA = LocalBackupManager.parseStrict(
            LocalBackupManager.serialize(
                settings = AppSettings(stationRules = listOf(backupEastAs9)),
                items = listOf(backupItem9),
                exportedAtMillis = baseNow
            )
        ).getOrThrow()
        val planA = LocalBackupManager.planMergeRestore(
            currentItems = emptyList(),
            currentSources = emptyList(),
            payload = payloadA,
            nowMillis = baseNow,
            currentStationRules = listOf(localEast),
            applySettingsOnMerge = false
        )
        assertEquals(1, planA.itemsToInsert.size)
        val mappedStationA = planA.itemsToInsert.first().stationNumber
        assertEquals("同名异号应重映射至本机 1 号东门驿站", 1, mappedStationA)
        val ruleA = planA.mergedStationRules?.firstOrNull { it.stationNumber == mappedStationA }
        assertNotNull("合并后包裹站号必须在规则表内可查到", ruleA)
        assertEquals("东门驿站", ruleA?.displayName)

        // 场景 B：保留本机设置 + 同号异站（本机 1 号东门驿站 vs 备份 1 号西门驿站，同码不同指纹相差一天）
        val backupWestAs1 = StationRule(stationNumber = 1, displayName = "西门驿站", keywords = listOf("西门驿站"))
        val localMsg = "【东门驿站】取件码 6-6-1001"
        val backupMsg = "【西门驿站】取件码 6-6-1001"
        val localParcel = PickupItemEntity(
            id = 10L,
            code = "6-6-1001",
            stationNumber = 1,
            stationRawName = "东门驿站",
            rawMessage = localMsg,
            createdAt = baseNow - oneDay,
            originalCode = "6-6-1001",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = ProcessedSourceEntity.computeParcelSourceFingerprint(localMsg, baseNow - oneDay, "6-6-1001")
        )
        val backupParcel = PickupItemEntity(
            code = "6-6-1001",
            stationNumber = 1,
            stationRawName = "西门驿站",
            rawMessage = backupMsg,
            createdAt = baseNow,
            originalCode = "6-6-1001",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = ProcessedSourceEntity.computeParcelSourceFingerprint(backupMsg, baseNow, "6-6-1001")
        )
        val payloadB = LocalBackupManager.parseStrict(
            LocalBackupManager.serialize(
                settings = AppSettings(stationRules = listOf(backupWestAs1)),
                items = listOf(backupParcel),
                exportedAtMillis = baseNow
            )
        ).getOrThrow()
        val planB = LocalBackupManager.planMergeRestore(
            currentItems = listOf(localParcel),
            currentSources = emptyList(),
            payload = payloadB,
            nowMillis = baseNow,
            currentStationRules = listOf(localEast),
            applySettingsOnMerge = false
        )
        assertEquals("同号异站绝不能把西门驿站包裹错合并到东门驿站", 1, planB.itemsToInsert.size)
        assertTrue(planB.itemsToUpdate.isEmpty())
        val westStationNum = planB.itemsToInsert.first().stationNumber
        assertEquals("西门驿站应分配空闲 2 号", 2, westStationNum)
        val mergedRulesB = planB.mergedStationRules.orEmpty()
        assertEquals("东门驿站", mergedRulesB.firstOrNull { it.stationNumber == 1 }?.displayName)
        assertEquals("西门驿站", mergedRulesB.firstOrNull { it.stationNumber == 2 }?.displayName)

        // 场景 C：应用备份设置（applySettingsOnMerge = true）下同号异站，本机 1 号东门驿站重编号为 2 号不丢站
        val planC = LocalBackupManager.planMergeRestore(
            currentItems = listOf(localParcel),
            currentSources = emptyList(),
            payload = payloadB,
            nowMillis = baseNow,
            currentStationRules = listOf(localEast),
            applySettingsOnMerge = true
        )
        assertEquals(1, planC.itemsToInsert.size)
        assertEquals(1, planC.itemsToInsert.first().stationNumber)
        assertEquals(1, planC.itemsToUpdate.size)
        assertEquals(2, planC.itemsToUpdate.first().stationNumber)
        val mergedRulesC = planC.mergedStationRules.orEmpty()
        assertEquals("西门驿站", mergedRulesC.firstOrNull { it.stationNumber == 1 }?.displayName)
        assertEquals("东门驿站", mergedRulesC.firstOrNull { it.stationNumber == 2 }?.displayName)
    }

    // ─── P1-5: 恢复写锁拦截截图自动建站与规则口令原子导入 ──────────────────────

    @Test
    fun p1_5_recoveryLockBlocksScreenshotAutoLearnAndAtomicRuleImport() = runBlocking {
        val dao = InMemoryPickupDao()
        val settings = AppSettings(
            stationRules = listOf(StationRule(1, "1号驿站", listOf("1号驿站"))),
            autoAddNewStation = true
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val (_, lockedRepo) = createViewModelWithSettings(
                dao = dao,
                settings = settings,
                scope = scope,
                ensureWriteAllowed = { throw RecoveryWriteBlockedException("locked") }
            )

            // 恢复锁定态下，截图预解析不得触碰自动建站写设置
            val prepResult = runCatching {
                lockedRepo.prepareScreenshotParsedItems("【新开星辰驿站】取件码 9-8-7654")
            }
            assertTrue(
                "恢复锁定态下截图预解析必须抛出 RecoveryWriteBlockedException",
                prepResult.exceptionOrNull() is RecoveryWriteBlockedException
            )

            // 恢复锁定态下，原子规则口令导入必须先被写锁拦截，不触碰 DataStore
            val ruleToken = "【取件码识别规则】[{\"stationNumber\":1,\"displayName\":\"覆盖站\",\"keywords\":[\"覆盖站\"]}]"
            val importResult = runCatching {
                lockedRepo.importStationRulesTokenAtomically(ruleToken)
            }
            assertTrue(
                "恢复锁定态下规则口令导入必须先被写锁阻断",
                importResult.exceptionOrNull() is RecoveryWriteBlockedException
            )
        } finally {
            scope.cancel()
        }
    }

    // ─── P2-6 & P2-7 & P2-10: 首次重扫升序一次核销、遵守排除名单、300条单次写盘 ───

    @Test
    fun p2_6_rescanHistoryCompletesAutoDoneOnFirstPassInChronologicalOrder() = runBlocking {
        val ctx = fakeContext()
        val dao = InMemoryPickupDao()
        val settings = AppSettings(
            stationRules = listOf(StationRule(1, "东门驿站", listOf("东门驿站"))),
            autoMarkPickedUpOnDoneNotification = true,
            notificationListenAllApps = true
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val (vm, _) = createViewModelWithSettings(dao, settings, scope)
            val recentNow = System.currentTimeMillis()
            val arrivalTime = recentNow - 5 * 60_000L
            val doneTime = recentNow - 3 * 60_000L
            NotificationHistoryStore.record(
                context = ctx,
                packageName = "com.cainiao.wireless",
                appLabel = "菜鸟",
                text = "【东门驿站】您的包裹已到东门驿站，取件码 1-2-3045",
                postTime = arrivalTime,
                extractedCodes = listOf("1-2-3045")
            )
            NotificationHistoryStore.record(
                context = ctx,
                packageName = "com.cainiao.wireless",
                appLabel = "菜鸟",
                text = "【东门驿站】您的包裹取件码 1-2-3045 已取件成功",
                postTime = doneTime,
                extractedCodes = emptyList()
            )
            // 界面列表保持倒序（签收在前、到件在后）
            val displayed = NotificationHistoryStore.ensureLoaded(ctx, nowMillis = recentNow)
            assertEquals(doneTime, displayed.first().postTime)

            vm.rescanNotificationHistory(ctx)
            waitUntil { dao.getAllItemsSnapshot().any { it.isPickedUp } }

            val afterFirst = dao.getAllItemsSnapshot()
            assertEquals("首次重扫后应有 1 条记录", 1, afterFirst.size)
            assertTrue("首次重扫结束后包裹即应为已签收状态", afterFirst.first().isPickedUp)

            // 二次重扫不应改变状态或重复建单
            vm.rescanNotificationHistory(ctx)
            delay(100)
            val afterSecond = dao.getAllItemsSnapshot()
            assertEquals(1, afterSecond.size)
            assertTrue(afterSecond.first().isPickedUp)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun p2_7_batchRescanHistoryRespectsExcludedPackages() = runBlocking {
        val ctx = fakeContext()
        val dao = InMemoryPickupDao()
        val settings = AppSettings(
            stationRules = listOf(StationRule(1, "东门驿站", listOf("东门驿站"))),
            notificationListenAllApps = true,
            excludedNotificationPackages = setOf("com.cainiao.wireless")
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val (vm, _) = createViewModelWithSettings(dao, settings, scope)
            val recentNow = System.currentTimeMillis()
            NotificationHistoryStore.record(
                context = ctx,
                packageName = "com.cainiao.wireless",
                appLabel = "菜鸟",
                text = "【东门驿站】您的包裹已到东门驿站，取件码 9-1-2034",
                postTime = recentNow - 60_000L,
                extractedCodes = listOf("9-1-2034")
            )
            NotificationHistoryStore.record(
                context = ctx,
                packageName = "com.sf.activity",
                appLabel = "顺丰速运",
                text = "【东门驿站】您的包裹已到东门驿站，取件码 8-2-3045",
                postTime = recentNow - 30_000L,
                extractedCodes = listOf("8-2-3045")
            )
            assertEquals(2, NotificationHistoryStore.ensureLoaded(ctx, nowMillis = recentNow).size)
            vm.rescanNotificationHistory(ctx)
            waitUntil { dao.getAllItemsSnapshot().any { it.code == "8-2-3045" } }
            delay(100)
            val codes = dao.getAllItemsSnapshot().map { it.code }
            assertEquals("批量重扫只应提取未排除应用的通知，跳过已排除的菜鸟", listOf("8-2-3045"), codes)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun p2_10_batchRescanOf300RecordsWritesDiskAtMostOnce() = runBlocking {
        val ctx = fakeContext()
        val dao = InMemoryPickupDao()
        val settings = AppSettings(
            stationRules = listOf(StationRule(1, "东门驿站", listOf("东门驿站"))),
            notificationListenAllApps = true
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val (vm, _) = createViewModelWithSettings(dao, settings, scope)
            val recentNow = System.currentTimeMillis()
            val bulkRecords = (1..300).map { idx ->
                val code = "1-${idx % 9 + 1}-${1000 + idx}"
                NotificationHistoryRecord(
                    id = "rec-$idx",
                    packageName = "com.cainiao.wireless",
                    appLabel = "菜鸟",
                    text = "【东门驿站】您的包裹已存放至东门驿站，取件码 $code",
                    postTime = recentNow - (301 - idx) * 1000L,
                    extractedCodes = emptyList() // 故意留空，强制 300 条全部产生 extractedCodes 变更
                )
            }
            File(tempDir, "notification_history_v1.json")
                .writeText(NotificationHistoryStore.serializeToJson(bulkRecords), Charsets.UTF_8)
            NotificationHistoryStore.resetMemoryCacheForTest()
            NotificationHistoryStore.ensureLoaded(ctx, nowMillis = recentNow)
            NotificationHistoryStore.diskWriteCountForTest = 0

            vm.rescanNotificationHistory(ctx)
            waitUntil(timeoutMs = 5000L) { NotificationHistoryStore.diskWriteCountForTest >= 1 }
            delay(150)

            assertEquals("300 条全部变更时批量重扫必须合并为单次写盘", 1, NotificationHistoryStore.diskWriteCountForTest)
            assertEquals(300, dao.getAllItemsSnapshot().size)
        } finally {
            scope.cancel()
        }
    }

    // ─── P2-8: 划词与分享均可直接识别纯分段码，且拦截验证码/电话/时间/门牌 ────────

    @Test
    fun p2_8_processTextAndSharedTextRecognizeBareSegmentedCodeAndRejectFalsePositives() = runBlocking {
        val dao = InMemoryPickupDao()
        val settings = AppSettings()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val (_, repo) = createViewModelWithSettings(dao, settings, scope)

            val processReport = repo.ingestRawMessageReport(
                rawText = "1-2-3045",
                source = PickupItemEntity.SOURCE_MANUAL,
                senderOrPackage = "process_text",
                preloadedSettings = settings
            )
            assertEquals("划词入口应直接识别纯分段码 1-2-3045", 1, processReport.addedOrUpdatedCount)

            val shareReport = repo.ingestRawMessageReport(
                rawText = "8-9-4056",
                source = PickupItemEntity.SOURCE_MANUAL,
                senderOrPackage = "shared_text",
                preloadedSettings = settings
            )
            assertEquals("分享入口应直接识别纯分段码 8-9-4056", 1, shareReport.addedOrUpdatedCount)

            val falseInputs = listOf(
                "登录验证码 482910",
                "【某平台】您的登录验证码为 482910，请勿泄露",
                "13800138000",
                "021-88886666",
                "11:24:52",
                "2026-11-07 11:24:52",
                "21栋104室",
                "3-2-501室"
            )
            for (bad in falseInputs) {
                for (sender in listOf("process_text", "shared_text")) {
                    val badReport = repo.ingestRawMessageReport(
                        rawText = bad,
                        source = PickupItemEntity.SOURCE_MANUAL,
                        senderOrPackage = sender,
                        preloadedSettings = settings
                    )
                    assertEquals("入口 $sender 不应误提取反例: $bad", 0, badReport.recognizedCount)
                }
            }
        } finally {
            scope.cancel()
        }
    }

    // ─── P2-9: 清空失败返回 false 保留内存 + 同进程跨 7 天边界实时过期淘汰 ──────

    @Test
    fun p2_9_clearAllReportsFailureWhenDiskDeleteBlockedAndPrunesExpiredInSameProcess() {
        val ctx = fakeContext()
        val recentNow = System.currentTimeMillis()
        val nearExpiryTime = recentNow - NotificationHistoryStore.RETENTION_MILLIS + 60_000L
        NotificationHistoryStore.record(
            context = ctx,
            packageName = "com.cainiao.wireless",
            appLabel = "菜鸟",
            text = "【东门驿站】您的包裹已存放至东门驿站，取件码 2-3-4567",
            postTime = nearExpiryTime,
            extractedCodes = listOf("2-3-4567")
        )
        assertEquals(1, NotificationHistoryStore.ensureLoaded(ctx, nowMillis = recentNow).size)

        // 用非空子目录占据 .tmp 路径模拟无法删除（跨 Windows/Linux 稳定复现 File.delete() == false）
        val blockerTmpDir = File(tempDir, "notification_history_v1.json.tmp")
        blockerTmpDir.mkdirs()
        File(blockerTmpDir, "lock.txt").writeText("busy")
        assertFalse("删除失败时 clearAll 必须返回 false", NotificationHistoryStore.clearAll(ctx))
        assertEquals("删除失败时不得清空内存列表", 1, NotificationHistoryStore.recordsFlow.value.size)

        // 解除阻塞后，同进程跨过 7 天过期边界再次 ensureLoaded 必须实时淘汰并同步落盘
        blockerTmpDir.deleteRecursively()
        val afterExpiry = NotificationHistoryStore.ensureLoaded(ctx, nowMillis = recentNow + 120_000L)
        assertTrue("跨 7 天边界同进程再次读取必须实时淘汰过期记录", afterExpiry.isEmpty())
        val diskAfterExpiry = NotificationHistoryStore.parseFromJson(
            File(tempDir, "notification_history_v1.json").readText(Charsets.UTF_8)
        )
        assertTrue("过期淘汰结果应同步持久化", diskAfterExpiry.isEmpty())

        // 再次正常清空应返回 true 且磁盘文件不存在
        assertTrue(NotificationHistoryStore.clearAll(ctx))
        assertFalse(File(tempDir, "notification_history_v1.json").exists())
    }
}
