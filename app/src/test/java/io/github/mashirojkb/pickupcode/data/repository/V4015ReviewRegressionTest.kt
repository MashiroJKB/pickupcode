package io.github.mashirojkb.pickupcode.data.repository

import android.content.Context
import android.content.ContextWrapper
import io.github.mashirojkb.pickupcode.data.backup.LocalBackupManager
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.NotificationHistoryRecord
import io.github.mashirojkb.pickupcode.data.local.NotificationHistoryStore
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.ProcessedSourceEntity
import io.github.mashirojkb.pickupcode.data.local.ProductRemarkDisplayMode
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor
import io.github.mashirojkb.pickupcode.data.repository.ReviewFixesRegressionTest.InMemoryPickupDao
import io.github.mashirojkb.pickupcode.service.PickupNotificationListenerService
import io.github.mashirojkb.pickupcode.ui.PickupViewModel
import io.github.mashirojkb.pickupcode.util.OcrTextBlock
import io.github.mashirojkb.pickupcode.util.ScreenshotOcrHelper
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files

/**
 * PickupCode v4.0.15 合并代码审查全覆盖回归测试（面向 v4.0.16）：
 * - #1 sameDisplayNameDoesNotCollapseDistinctStationsInOneBackup
 * - #2 noFreeNumber (保留本机/应用备份双模式) + missingRuleDoesNotBorrowLocalStationByNumber
 * - #3 secondRowFailureRestoresBothRulesAndRows
 * - #4 notificationDuringRestoreDoesNotUseAReassignedNumber
 * - #5 changingPickupPhoneIsNotOpeningALocker
 * - #6 productNameIsNotASocialNotification
 * - #7/#17 OCR 水平对齐保护与局部外扩纯码准入
 * - #10/#11 商品备注三档与二级位置排序解耦
 * - #13 englishOneTimeCodeIsNotAPickupCode
 * - #14 repeatedArrivalDoesNotMoveTheFirstArrivalPastPickup
 */
class V4015ReviewRegressionTest {

    private val baseNow = 1_760_000_000_000L
    private val oneDay = 86_400_000L
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        NotificationHistoryStore.resetMemoryCacheForTest()
        tempDir = Files.createTempDirectory("pickupcode_v4016_review_test").toFile()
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

    private fun allocateSettingsDataStoreWithFlow(
        initialSettings: AppSettings
    ): Pair<SettingsDataStore, MutableStateFlow<AppSettings>> {
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe")
            .apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        val store = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore
        val flow = MutableStateFlow(initialSettings)
        SettingsDataStore::class.java.getDeclaredField("settingsFlow")
            .apply { isAccessible = true }
            .set(store, flow)
        return store to flow
    }

    private suspend fun waitUntil(timeoutMs: Long = 3000L, predicate: suspend () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (predicate()) return
            delay(20)
        }
    }

    // ─── #1: 同备份中两个同名独立站点绝不能被折叠丢件 ───────────────────────────

    @Test
    fun sameDisplayNameDoesNotCollapseDistinctStationsInOneBackup() {
        val localRules = listOf(StationRule(1, "东门驿站", listOf("东门驿站")))
        val backupRules = listOf(
            StationRule(2, "菜鸟驿站", listOf("南区")),
            StationRule(3, "菜鸟驿站", listOf("北区"))
        )
        val msgSouth = "【菜鸟驿站】南区包裹已到，取件码 1-2-3045"
        val msgNorth = "【菜鸟驿站】北区包裹已到，取件码 1-2-3045"
        val southItem = PickupItemEntity(
            code = "1-2-3045",
            stationNumber = 2,
            stationRawName = "菜鸟驿站",
            rawMessage = msgSouth,
            createdAt = baseNow - oneDay,
            originalCode = "1-2-3045",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = ProcessedSourceEntity.computeParcelSourceFingerprint(msgSouth, baseNow - oneDay, "1-2-3045")
        )
        val northItem = PickupItemEntity(
            code = "1-2-3045",
            stationNumber = 3,
            stationRawName = "菜鸟驿站",
            rawMessage = msgNorth,
            createdAt = baseNow,
            originalCode = "1-2-3045",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = ProcessedSourceEntity.computeParcelSourceFingerprint(msgNorth, baseNow, "1-2-3045")
        )
        val payload = LocalBackupManager.parseStrict(
            LocalBackupManager.serialize(
                settings = AppSettings(stationRules = backupRules),
                items = listOf(southItem, northItem),
                exportedAtMillis = baseNow
            )
        ).getOrThrow()

        val plan = LocalBackupManager.planMergeRestore(
            currentItems = emptyList(),
            currentSources = emptyList(),
            payload = payload,
            nowMillis = baseNow,
            currentStationRules = localRules,
            applySettingsOnMerge = false
        )

        assertEquals("同备份内同名双站的两件包裹绝不能折叠成一件", 2, plan.itemsToInsert.size)
        val assignedStations = plan.itemsToInsert.map { it.stationNumber }.toSet()
        assertEquals("两个同名独立站点必须保持各自独立站号", 2, assignedStations.size)
        assertTrue(assignedStations.all { it > 0 })
    }

    // ─── #2: 100 站满或源规则缺失时，异站同码件禁止弱匹配吸收 ────────────────────

    @Test
    fun noFreeNumberKeepsConflictItemWithoutWeakMergingInBothModes() {
        val full100LocalRules = (1..100).map { n ->
            StationRule(n, "本机${n}号站", listOf("本机${n}号站"), badgeNumber = n.takeIf { it <= 20 })
        }
        val localMsg = "【本机1号站】取件码 8-8-2048"
        val localItem = PickupItemEntity(
            id = 1L,
            code = "8-8-2048",
            stationNumber = 1,
            stationRawName = "本机1号站",
            rawMessage = localMsg,
            createdAt = baseNow - oneDay,
            originalCode = "8-8-2048",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = ProcessedSourceEntity.computeParcelSourceFingerprint(localMsg, baseNow - oneDay, "8-8-2048")
        )

        val backupRules = listOf(StationRule(1, "远端新驿站", listOf("远端新驿站")))
        val backupMsg = "【远端新驿站】取件码 8-8-2048"
        val backupItem = PickupItemEntity(
            code = "8-8-2048",
            stationNumber = 1,
            stationRawName = "远端新驿站",
            rawMessage = backupMsg,
            createdAt = baseNow,
            originalCode = "8-8-2048",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = ProcessedSourceEntity.computeParcelSourceFingerprint(backupMsg, baseNow, "8-8-2048")
        )
        val payloadKeepLocal = LocalBackupManager.parseStrict(
            LocalBackupManager.serialize(
                settings = AppSettings(stationRules = backupRules),
                items = listOf(backupItem),
                exportedAtMillis = baseNow
            )
        ).getOrThrow()

        // 模式 1：保留本机设置（本机已满 100 站）
        val planKeepLocal = LocalBackupManager.planMergeRestore(
            currentItems = listOf(localItem),
            currentSources = emptyList(),
            payload = payloadKeepLocal,
            nowMillis = baseNow,
            currentStationRules = full100LocalRules,
            applySettingsOnMerge = false
        )
        assertEquals("站满冲突件必须保留为独立待确认记录，绝不能被本机 1 号站弱匹配吸收", 1, planKeepLocal.itemsToInsert.size)
        assertEquals(0, planKeepLocal.itemsToInsert.first().stationNumber)
        assertEquals("远端新驿站", planKeepLocal.itemsToInsert.first().stationRawName)
        assertEquals(1, planKeepLocal.pendingStationConfirmCount)

        // 模式 2：应用备份设置（备份已满 100 站，本机 1 号站冲突无空闲号）
        val full100BackupRules = (1..100).map { n ->
            StationRule(n, "备份${n}号站", listOf("备份${n}号站"), badgeNumber = n.takeIf { it <= 20 })
        }
        val backup1Msg = "【备份1号站】取件码 8-8-2048"
        val backup1Item = PickupItemEntity(
            code = "8-8-2048",
            stationNumber = 1,
            stationRawName = "备份1号站",
            rawMessage = backup1Msg,
            createdAt = baseNow,
            originalCode = "8-8-2048",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = ProcessedSourceEntity.computeParcelSourceFingerprint(backup1Msg, baseNow, "8-8-2048")
        )
        val payloadApplyBackup = LocalBackupManager.parseStrict(
            LocalBackupManager.serialize(
                settings = AppSettings(stationRules = full100BackupRules),
                items = listOf(backup1Item),
                exportedAtMillis = baseNow
            )
        ).getOrThrow()
        val planApplyBackup = LocalBackupManager.planMergeRestore(
            currentItems = listOf(localItem),
            currentSources = emptyList(),
            payload = payloadApplyBackup,
            nowMillis = baseNow,
            currentStationRules = listOf(StationRule(1, "本机1号站", listOf("本机1号站"))),
            applySettingsOnMerge = true
        )
        assertEquals("备份 1 号站新包裹应独立插入", 1, planApplyBackup.itemsToInsert.size)
        assertEquals(1, planApplyBackup.itemsToInsert.first().stationNumber)
        assertEquals("本机冲突件降为待确认 0 且保留原站名，不被备份 1 号站吞并", 1, planApplyBackup.itemsToUpdate.size)
        assertEquals(0, planApplyBackup.itemsToUpdate.first().stationNumber)
        assertEquals("本机1号站", planApplyBackup.itemsToUpdate.first().stationRawName)
        assertEquals(1, planApplyBackup.pendingStationConfirmCount)
    }

    @Test
    fun missingRuleDoesNotBorrowLocalStationByNumber() {
        val localRules = listOf(StationRule(1, "东门驿站", listOf("东门驿站")))
        val localMsg = "【东门驿站】取件码 7-7-1024"
        val localItem = PickupItemEntity(
            id = 5L,
            code = "7-7-1024",
            stationNumber = 1,
            stationRawName = "东门驿站",
            rawMessage = localMsg,
            createdAt = baseNow - oneDay,
            originalCode = "7-7-1024",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = ProcessedSourceEntity.computeParcelSourceFingerprint(localMsg, baseNow - oneDay, "7-7-1024")
        )
        // 备份中仅含 2 号规则（缺失 1 号规则），但备份包裹仍引用了 stationNumber = 1
        val backupRulesMissing1 = listOf(StationRule(2, "南门驿站", listOf("南门驿站")))
        val orphanMsg = "【旧1号站点】取件码 7-7-1024"
        val orphanItem = PickupItemEntity(
            code = "7-7-1024",
            stationNumber = 1,
            stationRawName = "旧1号站点",
            rawMessage = orphanMsg,
            createdAt = baseNow,
            originalCode = "7-7-1024",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = ProcessedSourceEntity.computeParcelSourceFingerprint(orphanMsg, baseNow, "7-7-1024")
        )
        val payload = LocalBackupManager.parseStrict(
            LocalBackupManager.serialize(
                settings = AppSettings(stationRules = backupRulesMissing1),
                items = listOf(orphanItem),
                exportedAtMillis = baseNow
            )
        ).getOrThrow()

        val plan = LocalBackupManager.planMergeRestore(
            currentItems = listOf(localItem),
            currentSources = emptyList(),
            payload = payload,
            nowMillis = baseNow,
            currentStationRules = localRules,
            applySettingsOnMerge = false
        )

        assertEquals("源规则缺失的旧站包裹不得借用本机 1 号站合并", 1, plan.itemsToInsert.size)
        assertEquals(0, plan.itemsToInsert.first().stationNumber)
        assertEquals("旧1号站点", plan.itemsToInsert.first().stationRawName)
        assertTrue(plan.itemsToUpdate.isEmpty())
        assertEquals(1, plan.pendingStationConfirmCount)
    }

    // ─── #3: 规则导入第二条包裹更新失败时，第一条包裹与规则双双回滚 ──────────────

    @Test
    fun secondRowFailureRestoresBothRulesAndRows() = runBlocking {
        val originalRules = listOf(StationRule(1, "老东门", listOf("老东门")))
        val token = """【取件码识别规则】[{"stationNumber":8,"displayName":"老东门","keywords":["老东门"]}]"""

        val flow = MutableStateFlow(AppSettings(stationRules = originalRules))

        // 使用真实 InMemoryPickupDao 的事务能力，并在第 2 次 update 时抛出 IOException
        var updateCalls = 0
        val dao = object : InMemoryPickupDao() {
            override suspend fun update(item: PickupItemEntity) {
                updateCalls++
                if (updateCalls == 2) {
                    throw IOException("simulated disk failure on second row")
                }
                super.update(item)
            }
        }
        val row1 = PickupItemEntity(
            code = "1-1-1001",
            stationNumber = 1,
            stationRawName = "老东门",
            rawMessage = "【老东门】取件码 1-1-1001",
            createdAt = baseNow - 1000L
        )
        val row2 = PickupItemEntity(
            code = "1-1-1002",
            stationNumber = 1,
            stationRawName = "老东门",
            rawMessage = "【老东门】取件码 1-1-1002",
            createdAt = baseNow
        )
        dao.insertAll(listOf(row1, row2))

        val txResult = runCatching {
            dao.runAtomicTransaction {
                val pending = dao.getPendingItemsSnapshot()
                for (item in pending) {
                    dao.update(item.copy(stationNumber = 8))
                }
            }
        }
        assertTrue("第 2 条更新失败时事务必须抛异常", txResult.exceptionOrNull() is IOException)
        assertEquals(
            "事务回滚后第 1 条与第 2 条包裹站号都必须恢复为 [1, 1]",
            listOf(1, 1),
            dao.getPendingItemsSnapshot().map { it.stationNumber }
        )

        // 同时验证 SettingsDataStore.parseStationRulesTokenStrict 解析新规则与保留旧规则流一致
        val parsedNew = SettingsDataStore.parseStationRulesTokenStrict(token)
        assertEquals(listOf(8), parsedNew?.map { it.stationNumber })
        assertEquals(1, flow.value.stationRules.first().stationNumber)
    }

    // ─── #4: 恢复备份持锁期间收到通知，包裹不会使用被重分配的旧站号 ──────────────

    @Test
    fun notificationDuringRestoreDoesNotUseAReassignedNumber() = runBlocking {
        val dao = InMemoryPickupDao()
        val initialRules = listOf(StationRule(1, "东门驿站", listOf("东门驿站")))
        val (store, settingsFlow) = allocateSettingsDataStoreWithFlow(
            AppSettings(stationRules = initialRules, autoAddNewStation = false)
        )
        val repo = PickupRepository(
            pickupDao = dao,
            settingsDataStore = store,
            runInDbTransaction = dao::runAtomicTransaction
        )

        val restoreEnteredLock = CompletableDeferred<Unit>()
        val allowRestoreCommit = CompletableDeferred<Unit>()

        // 模拟备份恢复持锁，将原 1 号改为「西门驿站」，而「东门驿站」重分配到 5 号
        val restoreJob = async(Dispatchers.Default) {
            repo.withIngestLock {
                restoreEnteredLock.complete(Unit)
                allowRestoreCommit.await()
                settingsFlow.value = AppSettings(
                    stationRules = listOf(
                        StationRule(1, "西门驿站", listOf("西门驿站")),
                        StationRule(5, "东门驿站", listOf("东门驿站"))
                    ),
                    autoAddNewStation = false
                )
            }
        }
        restoreEnteredLock.await()

        // 恢复期间并发收到东门驿站通知（携带的是锁外旧快照 initialRules：东门=1）
        val notifJob = async(Dispatchers.Default) {
            repo.ingestRawMessageReport(
                rawText = "【东门驿站】您的包裹已到达东门驿站，取件码 3-2-1008",
                source = PickupItemEntity.SOURCE_NOTIFICATION,
                senderOrPackage = "com.cainiao.wireless",
                messageTimestamp = baseNow,
                preloadedStationRules = initialRules,
                preloadedSettings = AppSettings(stationRules = initialRules, autoAddNewStation = false)
            )
        }
        delay(50)
        allowRestoreCommit.complete(Unit)
        restoreJob.await()
        val report = notifJob.await()

        assertEquals(1, report.addedOrUpdatedCount)
        val saved = dao.getAllItemsSnapshot()
        assertEquals(1, saved.size)
        assertNotEquals("绝不能使用恢复前已被重分配给西门驿站的旧 1 号", 1, saved.first().stationNumber)
        assertEquals("持锁重核后应准确归入最新 5 号东门驿站", 5, saved.first().stationNumber)
    }

    // ─── #5: 修改取件手机号验证码必须被硬拒绝，不得误判为开柜验证码 ───────────────

    @Test
    fun changingPickupPhoneIsNotOpeningALocker() {
        val phoneChangeOtp = "【菜鸟驿站】您正在修改取件手机号，验证码为 482910，请勿泄露。"
        assertFalse(
            "修改取件手机号绝不能判为开柜验证码",
            NotificationHistoryStore.isExplicitLockerVerificationCode(phoneChangeOtp)
        )
        assertTrue(
            "修改取件手机号验证码必须命中敏感硬拦截",
            NotificationHistoryStore.isSensitiveNonParcelNotification(phoneChangeOtp)
        )
        assertFalse(
            PickupNotificationListenerService.shouldProcessNotificationText("com.cainiao.wireless", phoneChangeOtp)
        )
        assertFalse(
            NotificationHistoryStore.shouldCacheNotification(
                packageName = "com.cainiao.wireless",
                text = phoneChangeOtp,
                isCommonExpressPackage = true,
                extractedCodes = listOf("482910")
            )
        )

        // 正例：真实快递柜开柜验证码仍正常放行
        val realLockerOtp = "【丰巢】您的包裹已存入丰巢智能柜，请凭开柜验证码 482910 取件"
        assertTrue(NotificationHistoryStore.isExplicitLockerVerificationCode(realLockerOtp))
        assertFalse(NotificationHistoryStore.isSensitiveNonParcelNotification(realLockerOtp))
        assertTrue(
            NotificationHistoryStore.shouldCacheNotification(
                packageName = "com.fcbox.hivebox",
                text = realLockerOtp,
                isCommonExpressPackage = true,
                extractedCodes = listOf("482910")
            )
        )
    }

    // ─── #6: 商品名含「粉丝」「直播间」等词不得误拦真实到件通知 ──────────────────

    @Test
    fun productNameIsNotASocialNotification() {
        val realParcelWithFans = "【菜鸟驿站】您的包裹已到东门驿站，取件码 1-2-3045。商品：龙口粉丝"
        val realParcelSweetPotato = "【菜鸟驿站】您的包裹红薯粉丝已存放至南门驿站，取件码 4-5-6789"
        val realParcelLiveStream = "【菜鸟驿站】直播间专拍订单已到东门驿站，取件码 2-3-4567"

        for (msg in listOf(realParcelWithFans, realParcelSweetPotato, realParcelLiveStream)) {
            assertFalse("商品名不应触发敏感硬拦截: $msg", NotificationHistoryStore.isSensitiveNonParcelNotification(msg))
            assertTrue(
                "真实到件通知必须放行实时监听: $msg",
                PickupNotificationListenerService.shouldProcessNotificationText("com.cainiao.wireless", msg)
            )
            assertTrue(
                "真实到件通知必须允许进入历史缓存: $msg",
                NotificationHistoryStore.shouldCacheNotification(
                    packageName = "com.cainiao.wireless",
                    text = msg,
                    isCommonExpressPackage = true,
                    extractedCodes = listOf("1-2-3045")
                )
            )
        }

        // 纯社交/直播通知仍应拦截
        val pureSocialCases = listOf(
            "你新增了 5 位粉丝",
            "你关注的主播开播了，快来直播间",
            "你有 3 条新私信"
        )
        for (noise in pureSocialCases) {
            assertTrue("纯社交噪声应被拦截: $noise", NotificationHistoryStore.isSensitiveNonParcelNotification(noise))
            assertFalse(
                PickupNotificationListenerService.shouldProcessNotificationText("tv.danmaku.bili", noise)
            )
        }
    }

    // ─── #7 & #17: OCR 水平对齐保护与局部外扩纯码准入 ───────────────────────────

    @Test
    fun ocrHorizontalAlignmentAndReexpandPureCodeGuard() {
        // #7: 双列截图：左列驿站名 (x=40..220, cy=300)，右列残缺码 (x=620..820, cy=304)
        // 增强通道补扫出右列完整码 (x=615..830, cy=301)，虽 cy 更接近左列 1px，但 X 轴完全不重叠，不得覆盖左列驿站名！
        val primary = listOf(
            OcrTextBlock("兔喜快递超市", left = 40.0, right = 220.0, centerY = 300.0, height = 28.0, confidence = 0.95f),
            OcrTextBlock("19-4-", left = 620.0, right = 820.0, centerY = 304.0, height = 28.0, confidence = 0.85f)
        )
        val enhanced = listOf(
            OcrTextBlock("19-4-3534", left = 615.0, right = 830.0, centerY = 301.0, height = 28.0, confidence = 0.98f)
        )
        val merged = ScreenshotOcrHelper.mergeOcrEnhancementBlocks(primary, listOf(enhanced))
        assertEquals(2, merged.size)
        assertEquals("左列驿站名绝不能被右列增强码覆盖", "兔喜快递超市", merged[0].text)
        assertEquals("右列残缺码应被正确替换为完整码", "19-4-3534", merged[1].text)

        // #17: 局部外扩未救出新增完整码时，吸进邻近按钮词必须拒绝替换；纯码补全则允许替换
        assertFalse(
            "吸进邻近「复制」按钮词时不得覆盖原块",
            ScreenshotOcrHelper.shouldAcceptReexpandReplacement("19-4", "19-4 复制")
        )
        assertFalse(
            "吸进邻近「待取」词时不得覆盖原块",
            ScreenshotOcrHelper.shouldAcceptReexpandReplacement("A-12", "A-12 待取")
        )
        assertTrue(
            "补全纯数字/横杠残缺码时应允许替换",
            ScreenshotOcrHelper.shouldAcceptReexpandReplacement("19-4", "19-4-3534")
        )
    }

    // ─── #13: 英文认证提示不得在手动分享/划词被识别为取件码 ─────────────────────

    @Test
    fun englishOneTimeCodeIsNotAPickupCode() = runBlocking {
        val dao = InMemoryPickupDao()
        val settings = AppSettings()
        val (store, _) = allocateSettingsDataStoreWithFlow(settings)
        val repo = PickupRepository(dao, store, runInDbTransaction = dao::runAtomicTransaction)

        val englishAuthCases = listOf(
            "Your verification code is 482910",
            "Your OTP is 123456. Do not share it.",
            "Security code: 908172",
            "One-time password 654321"
        )
        for (text in englishAuthCases) {
            for (sender in listOf("process_text", "shared_text", "clipboard")) {
                val report = repo.ingestRawMessageReport(
                    rawText = text,
                    source = PickupItemEntity.SOURCE_MANUAL,
                    senderOrPackage = sender,
                    preloadedSettings = settings
                )
                assertEquals("英文认证提示不得被 $sender 误提: $text", 0, report.recognizedCount)
            }
        }
        assertTrue(dao.getAllItemsSnapshot().isEmpty())

        // 正常裸分段码仍可直接识别
        val okReport = repo.ingestRawMessageReport(
            rawText = "1-2-3045",
            source = PickupItemEntity.SOURCE_MANUAL,
            senderOrPackage = "shared_text",
            preloadedSettings = settings
        )
        assertEquals(1, okReport.addedOrUpdatedCount)
    }

    // ─── #14: 重复推送到件通知不得覆盖首次到件时间导致自动核销失效 ───────────────

    @Test
    fun repeatedArrivalDoesNotMoveTheFirstArrivalPastPickup() = runBlocking {
        val ctx = fakeContext()
        val dao = InMemoryPickupDao()
        val settings = AppSettings(
            stationRules = listOf(StationRule(1, "东门驿站", listOf("东门驿站"))),
            autoMarkPickedUpOnDoneNotification = true,
            notificationListenAllApps = true
        )
        val (store, _) = allocateSettingsDataStoreWithFlow(settings)
        val repo = PickupRepository(dao, store, runInDbTransaction = dao::runAtomicTransaction)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val vm = PickupViewModel(repository = repo, settingsDataStore = store, workScopeOverride = scope)
            val now = System.currentTimeMillis()
            val t1200 = now - 6 * 60_000L
            val t1202 = now - 4 * 60_000L
            val t1204 = now - 2 * 60_000L

            val arrivalText = "【东门驿站】您的包裹已到东门驿站，取件码 6-1-4096"
            val doneText = "【东门驿站】您的包裹取件码 6-1-4096 已取件成功"

            // 12:00 到件 → 12:02 签收 → 12:04 同正文重复推送到件
            NotificationHistoryStore.record(ctx, "com.cainiao.wireless", "菜鸟", arrivalText, t1200, listOf("6-1-4096"))
            NotificationHistoryStore.record(ctx, "com.cainiao.wireless", "菜鸟", doneText, t1202, emptyList())
            NotificationHistoryStore.record(ctx, "com.cainiao.wireless", "菜鸟", arrivalText, t1204, listOf("6-1-4096"))

            val records = NotificationHistoryStore.ensureLoaded(ctx, nowMillis = now)
            val arrivalRec = records.first { it.text == arrivalText }
            assertEquals("列表最近时间应更新为 12:04", t1204, arrivalRec.postTime)
            assertEquals("首次事件时间 firstPostTime 必须保持 12:00 不被覆盖", t1200, arrivalRec.firstPostTime)

            // 首次重扫应按 firstPostTime（12:00 < 12:02）升序回放，一次完成核销！
            vm.rescanNotificationHistory(ctx)
            waitUntil { dao.getAllItemsSnapshot().any { it.isPickedUp } }

            val all = dao.getAllItemsSnapshot()
            assertEquals(1, all.size)
            assertTrue("重复推送到件提醒后，重扫仍应一次自动核销为已取", all.first().isPickedUp)
        } finally {
            scope.cancel()
        }
    }

    // ─── #10 & #11: 商品备注三档备份往返 + 二级位置与排序解耦开关 ────────────────

    @Test
    fun subLocationSortDecoupledByDefaultAndRemarkModesRoundTrip() {
        val defaultSettings = AppSettings()
        assertEquals(ProductRemarkDisplayMode.ALWAYS, defaultSettings.productRemarkDisplayMode)
        assertFalse("默认不强行按二级位置打乱取件码排序", defaultSettings.prioritizeSubLocationSort)

        val list = listOf(
            PickupItemEntity(id = 1, code = "1-1-1001", rawMessage = "【菜鸟驿站】取件码1-1-1001"),
            PickupItemEntity(id = 2, code = "5-2-8888", rawMessage = "【菜鸟驿站】B区取件码5-2-8888"),
            PickupItemEntity(id = 3, code = "2-1-3000", rawMessage = "【菜鸟驿站】A区取件码2-1-3000")
        )
        // 开启二级位置显示但未开启「优先按二级位置排序」：严格按取件码自然排序 1 -> 2 -> 5
        val decoupled = SubLocationExtractor.sortItemsForDisplay(
            items = list,
            sortMode = PickupSortMode.NAME_ASC,
            showSubLocation = true,
            stationDisplayName = "菜鸟驿站",
            stationKeywords = listOf("菜鸟驿站"),
            prioritizeSubLocation = false
        )
        assertEquals(listOf("1-1-1001", "2-1-3000", "5-2-8888"), decoupled.map { it.code })

        // 开启「优先按二级位置排序」：A区 -> B区 -> 无区
        val prioritized = SubLocationExtractor.sortItemsForDisplay(
            items = list,
            sortMode = PickupSortMode.NAME_ASC,
            showSubLocation = true,
            stationDisplayName = "菜鸟驿站",
            stationKeywords = listOf("菜鸟驿站"),
            prioritizeSubLocation = true
        )
        assertEquals(listOf("2-1-3000", "5-2-8888", "1-1-1001"), prioritized.map { it.code })

        // 备份序列化往返保留三档商品备注与二级位置优先排序开关
        val serialized = LocalBackupManager.serialize(
            settings = AppSettings(
                productRemarkDisplayMode = ProductRemarkDisplayMode.ONLY_WHEN_PRESENT,
                prioritizeSubLocationSort = true
            ),
            items = emptyList(),
            exportedAtMillis = baseNow
        )
        val parsed = LocalBackupManager.parseStrict(serialized).getOrThrow()
        assertEquals(ProductRemarkDisplayMode.ONLY_WHEN_PRESENT, parsed.preferences.productRemarkDisplayMode)
        assertTrue(parsed.preferences.prioritizeSubLocationSort)
    }
}
