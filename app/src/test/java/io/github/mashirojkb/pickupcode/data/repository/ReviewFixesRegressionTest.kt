package io.github.mashirojkb.pickupcode.data.repository

import io.github.mashirojkb.pickupcode.data.backup.LocalBackupManager
import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.PickupDao
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.ProcessedSourceEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.PickedUpDoneSignal
import io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor
import io.github.mashirojkb.pickupcode.util.AppIconStyle
import io.github.mashirojkb.pickupcode.util.TempCaptureFileGuard
import io.github.mashirojkb.pickupcode.util.drawNextDailyIconFromShuffleBag
import kotlin.random.Random
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * PickupCode v4.0.4 代码审查 8 项问题全覆盖回归单测（P1 #2/#3/#4 + P2 #5/#6/#7/#8）。
 */
class ReviewFixesRegressionTest {
    private val reviewNow = 1_760_000_000_000L
    private val reviewDay = 86_400_000L
    private val reviewSms = "【菜鸟驿站】凭取件码 1-2-3045 到3号房取件，营业时间08:30-21:00。"

    private fun reviewItem(at: Long, raw: String = reviewSms) = PickupItemEntity(
        code = "1-2-3045", stationNumber = 3, rawMessage = raw, createdAt = at,
        originalCode = "1-2-3045", source = PickupItemEntity.SOURCE_SMS,
        sourceFingerprint = ProcessedSourceEntity.computeParcelSourceFingerprint(raw, at, "1-2-3045")
    )

    private fun reviewPayload(vararg rows: PickupItemEntity) =
        LocalBackupManager.parseStrict(
            LocalBackupManager.serialize(AppSettings(), rows.toList())
        ).getOrThrow()

    // 与上面的历史扫描测试共用内存 DAO，扫描显式传入设置，不访问 Android DataStore。
    private fun reviewRepository(dao: InMemoryPickupDao): PickupRepository {
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe")
            .apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        val settings = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore
        return PickupRepository(dao, settings, runInDbTransaction = dao::runAtomicTransaction)
    }

    @Test
    fun stationlessReminderMustNotDeleteOtherStationsHistory() = runBlocking {
        val dao = InMemoryPickupDao()
        val repo = reviewRepository(dao)
        suspend fun scan(daysAgo: Int, text: String) {
            repo.ingestHistoryScanMessage(
                text, "1000", reviewNow - daysAgo * reviewDay,
                reviewNow - 7 * reviewDay, reviewNow, AppSettings(), false
            )
        }
        scan(8, reviewSms.replace("3号房", "1号房"))
        scan(8, reviewSms.replace("3号房", "2号房"))
        scan(0, reviewSms)
        val before = dao.getPickedUpItemsSnapshot()
        assertEquals(setOf(1, 2), before.map { it.stationNumber }.toSet())
        scan(6, "【菜鸟驿站】凭取件码 1-2-3045 到站取件，请尽快领取。")
        val surviving = dao.getAllItemsSnapshot().map { it.id }.toSet()
        assertTrue("无站点短信不应删除其他明确站点的记录", before.all { it.id in surviving })
    }

    @Test
    fun mergingIntoEmptyDatabasePreservesCodeReuseAfterPickup() {
        val picked = reviewItem(reviewNow - 3 * reviewDay).copy(
            isPickedUp = true, pickedUpAt = reviewNow - 2 * reviewDay,
            updatedAt = reviewNow - 2 * reviewDay
        )
        val fresh = reviewItem(reviewNow)
        for (rows in listOf(listOf(picked, fresh), listOf(fresh, picked))) {
            val payload = reviewPayload(*rows.toTypedArray())
            assertEquals(2, payload.pickupItems.size)
            val plan = LocalBackupManager.planMergeRestore(emptyList(), emptyList(), payload)
            assertEquals(listOf(false, true), plan.itemsToInsert.map { it.isPickedUp }.sorted())
        }
    }

    @Test
    fun mergeMustNotAttachUnclassifiedRemarkToArbitraryStation() {
        val first = reviewItem(reviewNow - reviewDay, reviewSms.replace("3号房", "1号房"))
            .copy(id = 1, stationNumber = 1)
        val second = reviewItem(reviewNow - reviewDay, reviewSms.replace("3号房", "2号房"))
            .copy(id = 2, stationNumber = 2)
        val text = "【菜鸟驿站】凭取件码 1-2-3045 到站取件，请尽快领取。"
        val unknown = reviewItem(reviewNow, text).copy(
            stationNumber = 0, stationRawName = "", productName = "未分站", isCustomRemark = true
        )
        val payload = reviewPayload(unknown)
        for (current in listOf(listOf(first, second), listOf(second, first))) {
            val plan = LocalBackupManager.planMergeRestore(current, emptyList(), payload)
            assertTrue("有多个候选站点时不得静默改写任意一件的备注",
                plan.itemsToUpdate.none { it.productName == "未分站" })
        }
    }

    @Test
    fun deletingMergedParcelAlsoSuppressesReminderOnRescan() = runBlocking {
        val dao = InMemoryPickupDao()
        val repo = reviewRepository(dao)
        val original = reviewItem(reviewNow - reviewDay).copy(id = 17)
        val reminder = reviewSms + "请尽快领取"
        dao.insert(original)
        val plan = LocalBackupManager.planMergeRestore(
            listOf(original), emptyList(), reviewPayload(reviewItem(reviewNow, reminder))
        )
        dao.insertAll(plan.itemsToInsert)
        for (row in plan.itemsToUpdate) dao.update(row)
        dao.insertProcessedSources(plan.sourcesToUpsert)
        repo.deleteItemsBatch(dao.getAllItemsSnapshot().map { it.id })
        assertTrue(dao.getAllItemsSnapshot().isEmpty())
        repo.ingestHistoryScanMessage(
            reminder, "1000", reviewNow, reviewNow - 7 * reviewDay, reviewNow, AppSettings(), false
        )
        assertTrue("已删除的合并包裹不应因重扫催取短信而回流", dao.getAllItemsSnapshot().isEmpty())
    }

    @Test
    fun editingRemarkAloneShouldNotUndoConfirmedPickup() {
        val base = reviewItem(reviewNow - reviewDay)
        val picked = base.copy(
            id = 1, isPickedUp = true, pickedUpAt = reviewNow - 60_000, updatedAt = reviewNow - 60_000
        )
        val edited = base.copy(productName = "饼干", isCustomRemark = true, updatedAt = reviewNow)
        val plan = LocalBackupManager.planMergeRestore(listOf(picked), emptyList(), reviewPayload(edited))
        assertTrue("修改备注不足以证明用户撤销了核销", plan.itemsToUpdate.none { !it.isPickedUp })
    }


    // ─── P1 #2: 旧签收消息与同码歧义防误核销 ────────────────────────────────────

    @Test
    fun autoMarkSkipsYesterdayDoneSignalAndCodeLessSignal() {
        val today = 1_760_000_000_000L
        val yesterday = today - 24L * 60 * 60 * 1000L
        val pendingToday = listOf(
            PickupItemEntity(
                id = 1L,
                code = "3-1-1001",
                stationNumber = 3,
                rawMessage = "【3号房】取件码3-1-1001",
                createdAt = today
            )
        )

        // 场景 A：重放昨天的无码签收消息「3号房的包裹已被取走」→ 保持待取
        val resNoCode = PickupRepository.selectAutoMarkPickedUpIds(
            pendingItems = pendingToday,
            signal = PickedUpDoneSignal(codes = emptyList(), stationNumber = 3, matchedDoneKeyword = "已取走"),
            messageTimestamp = yesterday
        )
        assertTrue(resNoCode.isEmpty())

        // 场景 B：今天的无码签收消息同样保守跳过（需有明确唯一取件码）
        val resTodayNoCode = PickupRepository.selectAutoMarkPickedUpIds(
            pendingItems = pendingToday,
            signal = PickedUpDoneSignal(codes = emptyList(), stationNumber = 3, matchedDoneKeyword = "已取走"),
            messageTimestamp = today + 300_000L
        )
        assertTrue(resTodayNoCode.isEmpty())

        // 场景 C：重放昨天的含同码签收消息 → 因早于今天包裹创建时间，保持待取
        val resYesterdaySameCode = PickupRepository.selectAutoMarkPickedUpIds(
            pendingItems = pendingToday,
            signal = PickedUpDoneSignal(codes = listOf("3-1-1001"), stationNumber = 3, matchedDoneKeyword = "已取走"),
            messageTimestamp = yesterday
        )
        assertTrue(resYesterdaySameCode.isEmpty())
    }

    @Test
    fun autoMarkSkipsAmbiguousCrossStationSameCodeAndMatchesUniqueCode() {
        val t0 = 1_760_000_000_000L
        val tDone = t0 + 30 * 60 * 1000L
        val pending = listOf(
            PickupItemEntity(id = 10L, code = "1-2-3045", stationNumber = 1, rawMessage = "1号房", createdAt = t0),
            PickupItemEntity(id = 20L, code = "1-2-3045", stationNumber = 2, rawMessage = "2号房", createdAt = t0),
            PickupItemEntity(id = 30L, code = "8-9-0012", stationNumber = 2, rawMessage = "2号房", createdAt = t0)
        )

        // 1、2 号房都存在 1-2-3045，签收未写驿站 → 两件都保持待取
        val ambiguous = PickupRepository.selectAutoMarkPickedUpIds(
            pendingItems = pending,
            signal = PickedUpDoneSignal(codes = listOf("1-2-3045"), stationNumber = 0, matchedDoneKeyword = "已签收"),
            messageTimestamp = tDone
        )
        assertTrue(ambiguous.isEmpty())

        // 明确指定 1 号房 + 1-2-3045 → 仅精准核销 id=10
        val exactStation = PickupRepository.selectAutoMarkPickedUpIds(
            pendingItems = pending,
            signal = PickedUpDoneSignal(codes = listOf("1-2-3045"), stationNumber = 1, matchedDoneKeyword = "已签收"),
            messageTimestamp = tDone
        )
        assertEquals(listOf(10L), exactStation)

        // 一条签收消息包含多个不同取件码（其中一码唯一，一码跨站歧义）→ 只核销唯一无歧义项
        val multiCodes = PickupRepository.selectAutoMarkPickedUpIds(
            pendingItems = pending,
            signal = PickedUpDoneSignal(codes = listOf("1-2-3045", "8-9-0012"), stationNumber = 0, matchedDoneKeyword = "已签收"),
            messageTimestamp = tDone
        )
        assertEquals(listOf(30L), multiCodes)
    }

    // ─── P1 #3: 不再存在日常扫描误删真实记录的旧示例清理 SQL ─────────────────────

    @Test
    fun pickupDaoNoLongerExposesLegacyDemoDeleteSql() {
        val methodNames = PickupDao::class.java.declaredMethods.map { it.name }.toSet()
        assertFalse(
            "PickupDao 不应再保留会在日常扫描误删真实包裹的 deleteLegacyDemoItems",
            "deleteLegacyDemoItems" in methodNames
        )
    }

    // ─── P1 #4: 清单与 XML 彻底禁止系统云备份 ────────────────────────────────────

    @Test
    fun manifestAndXmlRulesDisableSystemCloudBackup() {
        val manifest = resolveProjectFile("app/src/main/AndroidManifest.xml").readText(Charsets.UTF_8)
        assertTrue("Manifest 必须设置 android:allowBackup=\"false\"", manifest.contains("""android:allowBackup="false""""))
        assertTrue("Manifest 必须声明 dataExtractionRules", manifest.contains("""android:dataExtractionRules="@xml/data_extraction_rules""""))
        assertTrue("Manifest 必须声明 fullBackupContent", manifest.contains("""android:fullBackupContent="@xml/backup_rules""""))

        val backupRules = resolveProjectFile("app/src/main/res/xml/backup_rules.xml").readText(Charsets.UTF_8)
        assertTrue(backupRules.contains("""<exclude domain="database" path="." />"""))
        assertTrue(backupRules.contains("""<exclude domain="sharedpref" path="." />"""))

        val extractionRules = resolveProjectFile("app/src/main/res/xml/data_extraction_rules.xml").readText(Charsets.UTF_8)
        assertTrue(extractionRules.contains("<cloud-backup>"))
        assertTrue(extractionRules.contains("""<exclude domain="database" path="." />"""))
    }

    // ─── P2 #5 & #7: 来源指纹墓碑、一信多码、改码与独立二级位置防回流 ────────────

    @Test
    fun sourceFingerprintDistinguishesMultiCodesAndReusedCodesWithoutStoringRawSms() {
        val sms = "【菜鸟驿站】您的包裹已到1号房，取件码1-2-3045、1-2-3046"
        val t1 = 1_760_000_000_000L
        val t2 = t1 + 3600_000L

        val fpA = ProcessedSourceEntity.computeParcelSourceFingerprint(sms, t1, "1-2-3045")
        val fpB = ProcessedSourceEntity.computeParcelSourceFingerprint(sms, t1, "1-2-3046")
        val fpReused = ProcessedSourceEntity.computeParcelSourceFingerprint(sms, t2, "1-2-3045")

        assertEquals(32, fpA.length)
        assertNotEquals("同一条短信的两个取件码必须有独立指纹", fpA, fpB)
        assertNotEquals("新短信复用旧取件码必须生成不同指纹", fpA, fpReused)
        assertFalse("指纹中绝不能包含短信明文", fpA.contains("菜鸟") || fpA.contains("3045"))
    }

    @Test
    fun subLocationColumnTakesPrecedenceAndLeavesRawMessageIntact() {
        val item = PickupItemEntity(
            code = "1-2-3046",
            stationNumber = 1,
            subLocation = "A区",
            rawMessage = "【1号房】凭取件码1-2-3045取件",
            source = PickupItemEntity.SOURCE_SMS
        )
        assertEquals("A区", SubLocationExtractor.resolveManualSubLocation(item))
        assertEquals(
            "A区",
            SubLocationExtractor.extract(item = item, stationDisplayName = "1号快递房", enabled = true)
        )
        assertFalse(item.rawMessage.contains("[SUB_LOC:"))
    }

    @Test
    fun clearHistoryAndEditCodeWithSubLocationPreventRescanDuplicatesInMemoryDao() = runBlocking {
        val dao = InMemoryPickupDao()
        val now = 1_760_000_000_000L
        val sms = "【菜鸟驿站】您的包裹已到1号房，凭取件码1-2-3045取件"
        val fp = ProcessedSourceEntity.computeParcelSourceFingerprint(sms, now, "1-2-3045")

        // 1. 模拟已取后清空历史写墓碑，再按指纹拦截重扫
        val id1 = dao.insert(
            PickupItemEntity(
                code = "1-2-3045",
                normalizedCode = "1-2-3045",
                stationNumber = 1,
                rawMessage = sms,
                source = PickupItemEntity.SOURCE_SMS,
                originalCode = "1-2-3045",
                sourceFingerprint = fp,
                isPickedUp = true,
                pickedUpAt = now + 60_000L,
                createdAt = now
            )
        )
        val picked = dao.getPickedUpItemsSnapshot()
        assertEquals(1, picked.size)
        dao.insertProcessedSource(
            ProcessedSourceEntity(
                fingerprint = fp,
                kind = ProcessedSourceEntity.KIND_DISMISSED_PARCEL,
                createdAt = now,
                expiresAt = now + ProcessedSourceEntity.DEFAULT_TTL_MILLIS
            )
        )
        dao.deleteAllPickedUp()
        assertTrue(dao.getAllItemsSnapshot().isEmpty())
        assertNotNull("清空历史后同指纹重扫必须被墓碑命中拦截", dao.findProcessedSource(fp))

        // 2. 模拟编辑取件码为 1-2-3046 + 设置二级位置 A区，按 source_fingerprint 仍命中同一行
        val sms2 = "【菜鸟驿站】您的包裹已到1号房，凭取件码2-3-5566取件"
        val t2 = now + 120_000L
        val fp2 = ProcessedSourceEntity.computeParcelSourceFingerprint(sms2, t2, "2-3-5566")
        val id2 = dao.insert(
            PickupItemEntity(
                code = "2-3-5566",
                normalizedCode = "2-3-5566",
                stationNumber = 1,
                rawMessage = sms2,
                source = PickupItemEntity.SOURCE_SMS,
                originalCode = "2-3-5566",
                sourceFingerprint = fp2,
                createdAt = t2
            )
        )
        val existing = dao.findById(id2)!!
        dao.update(
            existing.copy(
                code = "2-3-5567",
                normalizedCode = "2-3-5567",
                subLocation = "A区"
            )
        )
        val hitByFp = dao.findBySourceFingerprint(fp2)
        assertNotNull("改码与填二级位置后重扫必须按不可变 source_fingerprint 命中原记录", hitByFp)
        assertEquals("2-3-5567", hitByFp!!.code)
        assertEquals("A区", hitByFp.subLocation)
        assertEquals(sms2, hitByFp.rawMessage)
        assertTrue(id1 > 0L)
    }

    // ─── P2 #6: 批扫与并发自动建站原子查重 ──────────────────────────────────────

    @Test
    fun autoLearnStationMatcherReusesExistingStationAcrossBatchMessages() {
        val rulesAfterFirst = SettingsDataStore.defaultStationRules(8) + StationRule(
            stationNumber = 9,
            displayName = "星光花园驿站",
            keywords = listOf("星光花园驿站", "星光花园"),
            badgeNumber = null
        )

        val matchedByName = SettingsDataStore.findMatchingRuleForAutoLearn(
            currentRules = rulesAfterFirst,
            candidateName = "星光花园驿站",
            candidateKeywords = listOf("星光花园驿站")
        )
        assertNotNull(matchedByName)
        assertEquals(9, matchedByName!!.stationNumber)

        val matchedByKeyword = SettingsDataStore.findMatchingRuleForAutoLearn(
            currentRules = rulesAfterFirst,
            candidateName = "星光花园代收点",
            candidateKeywords = listOf("星光花园")
        )
        assertNotNull(matchedByKeyword)
        assertEquals(9, matchedByKeyword!!.stationNumber)
    }

    // ─── v4.0.5 P0/P1/P2 安全、防误核销、防回流与边界全覆盖回归 ───────────────────

    @Test
    fun tempCaptureFileGuardRejectsPathTraversalDirectoryAndInvalidToken() {
        val tempRoot = File.createTempFile("pickup_guard_test", "").apply {
            delete()
            mkdirs()
        }
        try {
            val cacheDir = File(tempRoot, "cache").apply { mkdirs() }
            val sharedDir = File(cacheDir, "shared_images").apply { mkdirs() }
            val dbDir = File(tempRoot, "databases").apply { mkdirs() }
            val dbFile = File(dbDir, "pickup_code_local.db").apply { writeText("secret_db") }
            val validImg = File(sharedDir, "qs_capture_1.png").apply { writeText("png") }

            val traversalPath = File(sharedDir, "../../databases/pickup_code_local.db").path
            assertFalse(
                "路径穿越必须被拒绝",
                io.github.mashirojkb.pickupcode.util.TempCaptureFileGuard.deleteTempCaptureFileSafely(cacheDir, traversalPath)
            )
            assertTrue("私有数据库文件必须安然无恙", dbFile.exists())

            assertFalse(
                "目录路径必须被拒绝",
                io.github.mashirojkb.pickupcode.util.TempCaptureFileGuard.deleteTempCaptureFileSafely(cacheDir, sharedDir.path)
            )
            assertTrue(sharedDir.exists())

            assertTrue(
                "shared_images 目录内普通文件允许删除",
                io.github.mashirojkb.pickupcode.util.TempCaptureFileGuard.deleteTempCaptureFileSafely(cacheDir, validImg.path)
            )
            assertFalse(validImg.exists())

            io.github.mashirojkb.pickupcode.util.TempCaptureFileGuard.clearForTest()
            val token = io.github.mashirojkb.pickupcode.util.TempCaptureFileGuard.register(validImg.absolutePath)
            assertEquals(validImg.absolutePath, io.github.mashirojkb.pickupcode.util.TempCaptureFileGuard.consume(token))
            assertEquals(null, io.github.mashirojkb.pickupcode.util.TempCaptureFileGuard.consume(token))
            assertEquals(null, io.github.mashirojkb.pickupcode.util.TempCaptureFileGuard.consume("forged-token"))
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun manifestTightensWidgetBroadcastExposureAndPreservesNoInternetRedline() {
        val manifest = resolveProjectFile("app/src/main/AndroidManifest.xml").readText(Charsets.UTF_8)
        assertFalse("零网络红线：严禁引入 INTERNET 权限", manifest.contains("android.permission.INTERNET"))
        assertFalse(
            "Manifest 不得再在 exported PickupWidgetProvider 中暴露 ACTION_ITEM_CLICK",
            manifest.contains("io.github.mashirojkb.pickupcode.widget.ACTION_ITEM_CLICK")
        )
        assertFalse(
            "Manifest 不得再暴露 ACTION_LAUNCH_IDENTITY",
            manifest.contains("io.github.mashirojkb.pickupcode.widget.ACTION_LAUNCH_IDENTITY")
        )
        assertTrue(
            "必须声明非导出的 PickupWidgetActionReceiver",
            manifest.contains("""android:name=".widget.PickupWidgetActionReceiver"""") &&
                manifest.contains("""android:exported="false"""")
        )
    }

    @Test
    fun ambiguousDoneSignalDoesNotReMarkRemainingParcelAndCrossChannelUndoStaysPending() = runBlocking {
        val dao = InMemoryPickupDao()
        val t0 = System.currentTimeMillis() - 60_000L
        val tDone = t0 + 30_000L

        val id1 = dao.insert(
            PickupItemEntity(
                code = "1-2-3045",
                normalizedCode = "1-2-3045",
                stationNumber = 1,
                rawMessage = "【1号房】取件码1-2-3045",
                source = PickupItemEntity.SOURCE_SMS,
                createdAt = t0
            )
        )
        val id2 = dao.insert(
            PickupItemEntity(
                code = "1-2-3045",
                normalizedCode = "1-2-3045",
                stationNumber = 2,
                rawMessage = "【2号房】取件码1-2-3045",
                source = PickupItemEntity.SOURCE_SMS,
                createdAt = t0
            )
        )

        val ambiguousSms = "【菜鸟】您的取件码1-2-3045包裹已签收"
        val ambiguousSignal = PickedUpDoneSignal(codes = listOf("1-2-3045"), stationNumber = 0, matchedDoneKeyword = "已签收")

        // 借助 InMemoryPickupDao 验证核心判定与歧义封存：通过真实 PickupRepository 实例（仅需调用 applyPickedUpDoneSignal）
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        val dummySettings = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore
        val repo = PickupRepository(pickupDao = dao, settingsDataStore = dummySettings)

        // 1. 首次收到无站点歧义签收 -> 两件保持待取，且写入歧义封存标记
        assertEquals(0, repo.applyPickedUpDoneSignal(ambiguousSms, ambiguousSignal, tDone))
        assertFalse(dao.findById(id1)!!.isPickedUp)
        assertFalse(dao.findById(id2)!!.isPickedUp)

        // 2. 用户手动核销 1 号房后，按原文+原时间戳重放同一歧义签收 -> 2 号房仍必须保持待取
        dao.updatePickedUpStatusBatch(listOf(id1), isPickedUp = true, pickedUpAt = tDone + 5_000L)
        assertEquals(0, repo.applyPickedUpDoneSignal(ambiguousSms, ambiguousSignal, tDone))
        assertFalse("重放旧歧义签收绝不能误核销剩下的 2 号房包裹", dao.findById(id2)!!.isPickedUp)

        // 3. 收到带明确站点「2号房」的新签收短信 -> 正常核销 2 号房
        val clearSms = "【2号房】您的取件码1-2-3045包裹已签收"
        val clearSignal = PickedUpDoneSignal(codes = listOf("1-2-3045"), stationNumber = 2, matchedDoneKeyword = "已签收")
        assertEquals(1, repo.applyPickedUpDoneSignal(clearSms, clearSignal, tDone + 10_000L))
        assertTrue(dao.findById(id2)!!.isPickedUp)

        // 4. 用户撤销 2 号房后，收件箱扫描到相差 1 秒的同正文签收短信 -> 10 分钟跨渠道窗内拦截，保持待取
        dao.updatePickedUpStatusBatch(listOf(id2), isPickedUp = false, pickedUpAt = null)
        assertEquals(0, repo.applyPickedUpDoneSignal(clearSms, clearSignal, tDone + 11_000L))
        assertFalse("撤销后 1 秒重扫同文签收应保持待取", dao.findById(id2)!!.isPickedUp)
    }

    @Test
    fun mergeExistingRecordPreservesExpressCompanyAndManualMergedDeleteRecordsTombstone() = runBlocking {
        val dao = InMemoryPickupDao()
        val now = System.currentTimeMillis()
        val smsText = "【3号房】您的顺丰包裹已到，取件码1-2-3045"
        val fp = ProcessedSourceEntity.computeParcelSourceFingerprint(smsText, now, "1-2-3045")

        val existing = PickupItemEntity(
            id = 1L,
            code = "1-2-3045",
            normalizedCode = "1-2-3045",
            stationNumber = 3,
            expressCompany = "顺丰速运",
            productName = "",
            rawMessage = smsText,
            source = PickupItemEntity.SOURCE_MANUAL,
            sourceFingerprint = fp,
            createdAt = now
        )
        val merged = PickupRepository.mergeExistingRecordWithParsed(
            existing = existing,
            parsedStationNumber = 3,
            parsedStationRawName = "3号房",
            parsedProductName = "键盘",
            parsedExpressCompany = "",
            parsedRawMessage = smsText,
            parsedSource = PickupItemEntity.SOURCE_SMS
        )
        assertEquals("合并备注时不得清空已有 expressCompany", "顺丰速运", merged.expressCompany)
        assertEquals("键盘", merged.productName)

        // 手动录入后合并了短信指纹的记录，删除时仍必须登记防回流墓碑
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        val dummySettings = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore
        val repo = PickupRepository(pickupDao = dao, settingsDataStore = dummySettings)

        val insertedId = dao.insert(merged)
        repo.deleteItem(insertedId)
        val tombstone = dao.findProcessedSource(fp)
        assertNotNull("手动+短信合并记录删除后必须保留墓碑指纹防止重扫回流", tombstone)
        assertEquals(ProcessedSourceEntity.KIND_DISMISSED_PARCEL, tombstone!!.kind)
    }

    @Test
    fun stationAllocationCapAt100CustomRegexSafetyAndCircleSymbols() {
        val full100 = (1..SettingsDataStore.MAX_STATION_NUMBER).map { n ->
            StationRule(n, "${n}号快递房", listOf("${n}号快递房"), null)
        }
        assertEquals(null, SettingsDataStore.allocateNextStationNumber(full100))

        assertTrue(SubLocationExtractor.isSafeCustomRegex("""(\d+号柜)"""))
        assertFalse(SubLocationExtractor.isSafeCustomRegex("""(.+)+"""))
        assertFalse(SubLocationExtractor.isSafeCustomRegex("""(a+)+"""))
        assertFalse(SubLocationExtractor.isSafeCustomRegex("a".repeat(81)))

        assertEquals("①", PickupItemEntity.stationCircleSymbolFor(1))
        assertEquals("⑳", PickupItemEntity.stationCircleSymbolFor(20))
        assertEquals("#21", PickupItemEntity.stationCircleSymbolFor(21))
        assertEquals("#100", PickupItemEntity.stationCircleSymbolFor(100))
        assertEquals("？", PickupItemEntity.stationCircleSymbolFor(0))
    }

    @Test
    fun allTimeHistoryScanSplitsAtSevenDaysAndNeverAutoCreatesStations() = runBlocking {
        val dao = InMemoryPickupDao()
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        val dummySettings = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore
        val repo = PickupRepository(pickupDao = dao, settingsDataStore = dummySettings)

        val now = 1_760_000_000_000L
        val sevenDaysCutoff = now - PickupRepository.RETENTION_SEVEN_DAYS_MILLIS
        val tenDaysAgo = now - 10L * 24L * 60L * 60L * 1000L
        val twoDaysAgo = now - 2L * 24L * 60L * 60L * 1000L
        val settings = AppSettings(
            stationRules = listOf(StationRule(1, "1号房", listOf("1号房"))),
            autoAddNewStation = true,
            autoMarkPickedUpOnDoneNotification = true
        )

        // 1. 10 天前老驿站短信（未在现有规则中）：不自动建站（stationNumber = 0），直接归入历史且 pickedUpAt == 短信原时间
        val oldUnknownSms = "【老校区南门菜鸟驿站】您的包裹已到站，凭取件码12-3-4056取件"
        val r1 = repo.ingestHistoryScanMessage(
            rawText = oldUnknownSms,
            senderOrPackage = "10690000",
            messageTimestamp = tenDaysAgo,
            sevenDaysCutoff = sevenDaysCutoff,
            now = now,
            settingsSnapshot = settings,
            includeDismissed = false
        )
        assertEquals(1, r1.addedHistoryCount)
        assertEquals(0, r1.addedPendingCount)
        val archived = dao.getPickedUpItemsSnapshot().single()
        assertEquals("12-3-4056", archived.code)
        assertEquals(0, archived.stationNumber)
        assertTrue(archived.isPickedUp)
        assertEquals(tenDaysAgo, archived.pickedUpAt)
        assertEquals(tenDaysAgo, archived.createdAt)

        // 2. 近 7 天短信：放入首页待取，匹配已有 1 号房
        val recentSms = "【1号房】您的包裹已到1号房，凭取件码8-1-2099取件"
        val r2 = repo.ingestHistoryScanMessage(
            rawText = recentSms,
            senderOrPackage = "10690001",
            messageTimestamp = twoDaysAgo,
            sevenDaysCutoff = sevenDaysCutoff,
            now = now,
            settingsSnapshot = settings,
            includeDismissed = false
        )
        assertEquals(0, r2.addedHistoryCount)
        assertEquals(1, r2.addedPendingCount)
        val pending = dao.getPendingItemsSnapshot().single()
        assertEquals("8-1-2099", pending.code)
        assertEquals(1, pending.stationNumber)
        assertFalse(pending.isPickedUp)
        assertEquals(null, pending.pickedUpAt)
    }

    @Test
    fun allTimeHistoryScanDeduplicatesReminderWithin7DaysButKeepsDifferentMonthsSameCode() = runBlocking {
        val dao = InMemoryPickupDao()
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        val dummySettings = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore
        val repo = PickupRepository(pickupDao = dao, settingsDataStore = dummySettings)

        val now = 1_760_000_000_000L
        val dayMs = 24L * 60L * 60L * 1000L
        val sevenDaysCutoff = now - PickupRepository.RETENTION_SEVEN_DAYS_MILLIS
        val settings = AppSettings(
            stationRules = listOf(StationRule(2, "2号房", listOf("2号房"))),
            autoAddNewStation = true
        )

        // 60 天前到件
        val t1 = now - 60L * dayMs
        val o1 = repo.ingestHistoryScanMessage(
            rawText = "【2号房】您的包裹已到2号房，凭取件码5-2-1001取件",
            senderOrPackage = "1069",
            messageTimestamp = t1,
            sevenDaysCutoff = sevenDaysCutoff,
            now = now,
            settingsSnapshot = settings,
            includeDismissed = false
        )
        assertEquals(1, o1.addedHistoryCount)

        // 59 天前次日催取提醒（同码同站，在 7 天窗口内）-> 必须去重不重复记账
        val t2 = now - 59L * dayMs
        val o2 = repo.ingestHistoryScanMessage(
            rawText = "【2号房】温馨提醒：您的包裹已存放1天，凭取件码5-2-1001尽快取件",
            senderOrPackage = "1069",
            messageTimestamp = t2,
            sevenDaysCutoff = sevenDaysCutoff,
            now = now,
            settingsSnapshot = settings,
            includeDismissed = false
        )
        assertEquals("同一旧包裹的次日催取短信不得重复统计", 0, o2.addedHistoryCount)

        // 20 天前另一件复用相同取件码的新旧包裹（间隔 40 天 > 7 天）-> 必须独立归档统计
        val t3 = now - 20L * dayMs
        val o3 = repo.ingestHistoryScanMessage(
            rawText = "【2号房】您的包裹已到2号房，凭取件码5-2-1001取件",
            senderOrPackage = "1069",
            messageTimestamp = t3,
            sevenDaysCutoff = sevenDaysCutoff,
            now = now,
            settingsSnapshot = settings,
            includeDismissed = false
        )
        assertEquals(1, o3.addedHistoryCount)
        assertEquals(2, dao.getPickedUpItemsSnapshot().size)
    }

    @Test
    fun allTimeHistoryScanIncludeDismissedToggleControlsTombstoneReimport() = runBlocking {
        val dao = InMemoryPickupDao()
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        val dummySettings = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore
        val repo = PickupRepository(pickupDao = dao, settingsDataStore = dummySettings)

        val now = 1_760_000_000_000L
        val dayMs = 24L * 60L * 60L * 1000L
        val sevenDaysCutoff = now - PickupRepository.RETENTION_SEVEN_DAYS_MILLIS
        val oldTs = now - 12L * dayMs
        val settings = AppSettings(
            stationRules = listOf(StationRule(1, "1号房", listOf("1号房")))
        )
        val sms = "【1号房】您的包裹已到1号房，凭取件码9-3-7788取件"
        val fp = ProcessedSourceEntity.computeParcelSourceFingerprint(sms, oldTs, "9-3-7788")

        // 先模拟用户清空过历史：存在防回流墓碑
        dao.insertProcessedSource(
            ProcessedSourceEntity(
                fingerprint = fp,
                kind = ProcessedSourceEntity.KIND_DISMISSED_PARCEL,
                createdAt = oldTs,
                expiresAt = now + ProcessedSourceEntity.DEFAULT_TTL_MILLIS
            )
        )

        // includeDismissed = false（默认）：跳过，不复活
        val skipped = repo.ingestHistoryScanMessage(
            rawText = sms,
            senderOrPackage = "1069",
            messageTimestamp = oldTs,
            sevenDaysCutoff = sevenDaysCutoff,
            now = now,
            settingsSnapshot = settings,
            includeDismissed = false
        )
        assertEquals(0, skipped.addedHistoryCount)
        assertTrue(dao.getAllItemsSnapshot().isEmpty())

        // includeDismissed = true：重新补录并清理旧墓碑
        val restored = repo.ingestHistoryScanMessage(
            rawText = sms,
            senderOrPackage = "1069",
            messageTimestamp = oldTs,
            sevenDaysCutoff = sevenDaysCutoff,
            now = now,
            settingsSnapshot = settings,
            includeDismissed = true
        )
        assertEquals(1, restored.addedHistoryCount)
        assertEquals(1, dao.getPickedUpItemsSnapshot().size)
        assertEquals(null, dao.findProcessedSource(fp))

        // 再次以 includeDismissed = true 重扫同一条：库里已有，绝不重复插入
        val duplicate = repo.ingestHistoryScanMessage(
            rawText = sms,
            senderOrPackage = "1069",
            messageTimestamp = oldTs,
            sevenDaysCutoff = sevenDaysCutoff,
            now = now,
            settingsSnapshot = settings,
            includeDismissed = true
        )
        assertEquals(0, duplicate.addedHistoryCount)
        assertEquals(1, dao.getPickedUpItemsSnapshot().size)
    }

    @Test
    fun dailyIconShuffleBagCoversAll63IconsAcrossThreeConsecutiveCyclesWithoutBoundaryCollision() {
        val rng = Random(20261229)
        var current = AppIconStyle.HARA
        var queue = emptyList<String>()
        val totalValid = AppIconStyle.entries.count { !it.deprecated }

        // 连续模拟 3 个完整 63 天周期（189 天）：第 0 天为初始 HARA，后续 188 次每日轮换
        val history = mutableListOf(current)
        repeat(totalValid * 3 - 1) {
            val (next, remaining) = drawNextDailyIconFromShuffleBag(
                current = current,
                savedQueueSlotIds = queue,
                random = rng
            )
            assertNotEquals("相邻两天绝不能抽到同一款图标", current, next)
            history.add(next)
            current = next
            queue = remaining
        }

        assertEquals(totalValid * 3, history.size)
        for (cycle in 0 until 3) {
            val group = history.subList(cycle * totalValid, (cycle + 1) * totalValid)
            assertEquals("第 ${cycle + 1} 轮 63 天必须完整覆盖全部 $totalValid 款且零重复", totalValid, group.toSet().size)
        }
    }

    @Test
    fun allTimeScanRecordsSecondSourceFingerprintAndKeepsDismissedTombstonePast14Days() = runBlocking {
        val dao = InMemoryPickupDao()
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        val dummySettings = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore
        val repo = PickupRepository(pickupDao = dao, settingsDataStore = dummySettings)

        val now = 1_760_000_000_000L
        val dayMs = 24L * 60L * 60L * 1000L
        val sevenDaysCutoff = now - PickupRepository.RETENTION_SEVEN_DAYS_MILLIS
        val settings = AppSettings(stationRules = listOf(StationRule(1, "1号房", listOf("1号房"))))

        // 场景 A：6 天前到件 + 5 天前同码催取 -> 合并为 1 条待取 -> 删除 -> 保持 includeDismissed=false 重扫不复活
        val arrivalTs = now - 6L * dayMs
        val reminderTs = now - 5L * dayMs
        val arrivalSms = "【1号房】您的包裹已到1号房，凭取件码4-1-2025取件"
        val reminderSms = "【1号房】温馨提醒：您的包裹已存放1天，凭取件码4-1-2025尽快取件"

        val r1 = repo.ingestHistoryScanMessage(arrivalSms, "1069", arrivalTs, sevenDaysCutoff, now, settings, false)
        val r2 = repo.ingestHistoryScanMessage(reminderSms, "1069", reminderTs, sevenDaysCutoff, now, settings, false)
        assertEquals(1, r1.addedPendingCount)
        assertEquals(0, r2.addedPendingCount)
        val pendingItem = dao.getPendingItemsSnapshot().single()

        repo.deleteItem(pendingItem.id)
        assertTrue(dao.getAllItemsSnapshot().isEmpty())

        val rescan1 = repo.ingestHistoryScanMessage(arrivalSms, "1069", arrivalTs, sevenDaysCutoff, now, settings, false)
        val rescan2 = repo.ingestHistoryScanMessage(reminderSms, "1069", reminderTs, sevenDaysCutoff, now, settings, false)
        assertEquals(0, rescan1.addedPendingCount)
        assertEquals("第二条催取短信必须被关联登记，删除后重扫不得复活", 0, rescan2.addedPendingCount)
        assertTrue(dao.getAllItemsSnapshot().isEmpty())

        // 场景 B：清空 90 天前的历史包裹，模拟第 15 天执行过期清理后再全量扫描 -> 长期墓碑依然拦住不复活
        val old90Ts = now - 90L * dayMs
        val oldSms = "【1号房】您的包裹已到1号房，凭取件码8-8-9090取件"
        repo.ingestHistoryScanMessage(oldSms, "1069", old90Ts, sevenDaysCutoff, now, settings, false)
        assertEquals(1, dao.getPickedUpItemsSnapshot().size)
        repo.clearAllPickedUpHistory()
        assertTrue(dao.getAllItemsSnapshot().isEmpty())

        val day15Later = now + 15L * dayMs
        dao.pruneExpiredProcessedSources(day15Later)
        val rescanOld = repo.ingestHistoryScanMessage(
            oldSms, "1069", old90Ts, day15Later - PickupRepository.RETENTION_SEVEN_DAYS_MILLIS, day15Later, settings, false
        )
        assertEquals("清空的历史记录 15 天后重扫不得复活", 0, rescanOld.addedHistoryCount)
        assertTrue(dao.getAllItemsSnapshot().isEmpty())
    }

    @Test
    fun allTimeScanSevenDayBoundaryIsOrderIndependentAndPreservesRealManualReuse() = runBlocking {
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        val dummySettings = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore

        val now = 1_760_000_000_000L
        val dayMs = 24L * 60L * 60L * 1000L
        val sevenDaysCutoff = now - PickupRepository.RETENTION_SEVEN_DAYS_MILLIS
        val settings = AppSettings(stationRules = listOf(StationRule(1, "1号房", listOf("1号房"))))

        val t8DaysAgo = now - 8L * dayMs
        val t6DaysAgo = now - 6L * dayMs
        val arrivalSms = "【1号房】您的包裹已到1号房，取件码3-2-1088"
        val reminderSms = "【1号房】提醒您及时领取取件码3-2-1088"

        // 顺序 A：按短信升序先扫 8 天前到件，再扫 6 天前催取
        val daoAsc = InMemoryPickupDao()
        val repoAsc = PickupRepository(pickupDao = daoAsc, settingsDataStore = dummySettings)
        val batchAsc = repoAsc.scanAllTimeMessagesBatch(
            messages = listOf(
                HistoryScanRawMessage(arrivalSms, "1069", t8DaysAgo),
                HistoryScanRawMessage(reminderSms, "1069", t6DaysAgo)
            ),
            sevenDaysCutoff = sevenDaysCutoff,
            now = now,
            settingsSnapshot = settings,
            includeDismissed = false
        )
        assertEquals(0, batchAsc.addedHistoryCount)
        assertEquals(1, batchAsc.addedPendingCount)
        assertEquals(1, daoAsc.getPendingItemsSnapshot().size)
        assertEquals(0, daoAsc.getPickedUpItemsSnapshot().size)

        // 顺序 B：先有 6 天前催取，再补扫 8 天前到件
        val daoDesc = InMemoryPickupDao()
        val repoDesc = PickupRepository(pickupDao = daoDesc, settingsDataStore = dummySettings)
        val batchDesc = repoDesc.scanAllTimeMessagesBatch(
            messages = listOf(
                HistoryScanRawMessage(reminderSms, "1069", t6DaysAgo),
                HistoryScanRawMessage(arrivalSms, "1069", t8DaysAgo)
            ),
            sevenDaysCutoff = sevenDaysCutoff,
            now = now,
            settingsSnapshot = settings,
            includeDismissed = false
        )
        assertEquals(0, batchDesc.addedHistoryCount)
        assertEquals(1, batchDesc.addedPendingCount)
        assertEquals(1, daoDesc.getPendingItemsSnapshot().size)
        assertEquals(0, daoDesc.getPickedUpItemsSnapshot().size)

        // 对照场景 C：用户 8 天前真实手动核销（isAutoArchived=false）后，6 天前新包裹复用旧码 -> 保留旧已取 + 新增待取
        val daoManual = InMemoryPickupDao()
        val repoManual = PickupRepository(pickupDao = daoManual, settingsDataStore = dummySettings)
        daoManual.insert(
            PickupItemEntity(
                code = "3-2-1088",
                normalizedCode = "3-2-1088",
                stationNumber = 1,
                rawMessage = arrivalSms,
                source = PickupItemEntity.SOURCE_SMS,
                isPickedUp = true,
                pickedUpAt = t8DaysAgo,
                isAutoArchived = false,
                createdAt = t8DaysAgo,
                updatedAt = t8DaysAgo
            )
        )
        val newParcelOutcome = repoManual.ingestHistoryScanMessage(
            rawText = reminderSms,
            senderOrPackage = "1069",
            messageTimestamp = t6DaysAgo,
            sevenDaysCutoff = sevenDaysCutoff,
            now = now,
            settingsSnapshot = settings,
            includeDismissed = false
        )
        assertEquals(1, newParcelOutcome.addedPendingCount)
        assertEquals(1, daoManual.getPickedUpItemsSnapshot().size)
        assertEquals(1, daoManual.getPendingItemsSnapshot().size)
    }

    @Test
    fun allTimeScanIsolatesParseErrorAbortsOnDbErrorAndPropagatesCancellation() = runBlocking {
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        val dummySettings = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore
        val now = 1_760_000_000_000L
        val dayMs = 24L * 60L * 60L * 1000L
        val sevenDaysCutoff = now - PickupRepository.RETENTION_SEVEN_DAYS_MILLIS
        val settings = AppSettings(stationRules = listOf(StationRule(1, "1号房", listOf("1号房"))))

        val messages = (1..10).map { i ->
            HistoryScanRawMessage(
                rawText = "【1号房】您的包裹已到1号房，取件码1-1-${1000 + i}",
                senderOrPackage = "1069",
                messageTimestamp = now - (10L + i) * dayMs
            )
        }

        // 1. 第 3 条单条解析异常：跳过并计数，其余 9 条正常入库且 isComplete = true
        val daoParse = InMemoryPickupDao()
        val repoParse = PickupRepository(pickupDao = daoParse, settingsDataStore = dummySettings)
        val parseRes = repoParse.scanAllTimeMessagesBatch(
            messages = messages,
            sevenDaysCutoff = sevenDaysCutoff,
            now = now,
            settingsSnapshot = settings,
            includeDismissed = false,
            parserOverride = { raw, rules, excluded ->
                if (raw.contains("1003")) throw IllegalArgumentException("simulated bad sms")
                io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser.parse(raw, rules, excluded)
            }
        )
        assertTrue(parseRes.isComplete)
        assertEquals(10, parseRes.scannedMessages)
        assertEquals(1, parseRes.failedMessages)
        assertEquals(9, parseRes.addedHistoryCount)

        // 2. 第 3 条持久化异常：立即中止扫描并汇报不完整状态与已入库数
        val daoFail = object : InMemoryPickupDao() {
            private var insertCount = 0
            override suspend fun insert(item: PickupItemEntity): Long {
                insertCount++
                if (insertCount == 3) throw IllegalStateException("disk full")
                return super.insert(item)
            }
        }
        val repoFail = PickupRepository(pickupDao = daoFail, settingsDataStore = dummySettings)
        val dbRes = repoFail.scanAllTimeMessagesBatch(
            messages = messages,
            sevenDaysCutoff = sevenDaysCutoff,
            now = now,
            settingsSnapshot = settings,
            includeDismissed = false
        )
        assertFalse("数据库失败时绝不能标记为已完成", dbRes.isComplete)
        assertNotNull(dbRes.errorMessage)
        assertTrue(dbRes.errorMessage!!.contains("disk full"))
        assertEquals(2, dbRes.addedHistoryCount)
        assertEquals(2, dbRes.scannedMessages)

        // 3. 中途协程取消：绝不吞掉 CancellationException
        val daoCancel = InMemoryPickupDao()
        val repoCancel = PickupRepository(pickupDao = daoCancel, settingsDataStore = dummySettings)
        val cancelled = runCatching {
            repoCancel.scanAllTimeMessagesBatch(
                messages = messages,
                sevenDaysCutoff = sevenDaysCutoff,
                now = now,
                settingsSnapshot = settings,
                includeDismissed = false,
                parserOverride = { raw, rules, excluded ->
                    if (raw.contains("1004")) throw kotlinx.coroutines.CancellationException("user cancelled")
                    io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser.parse(raw, rules, excluded)
                }
            )
        }.exceptionOrNull()
        assertTrue("取消必须原样抛出 CancellationException", cancelled is kotlinx.coroutines.CancellationException)
    }

    @Test
    fun tempCaptureFileGuardEvictsOldestTokenWithoutClearingInFlightTokens() {
        TempCaptureFileGuard.clearForTest()
        val tokens = (1..TempCaptureFileGuard.MAX_PENDING_TOKENS + 1).map { i ->
            TempCaptureFileGuard.register("/cache/shared_images/cap_$i.png")
        }
        assertEquals("满容时最旧的第 1 个 Token 应被淘汰", null, TempCaptureFileGuard.consume(tokens.first()))
        for (i in 1 until tokens.size) {
            assertEquals(
                "第 ${i + 1} 个在途 Token 不应被连带清空",
                "/cache/shared_images/cap_${i + 1}.png",
                TempCaptureFileGuard.consume(tokens[i])
            )
        }
        TempCaptureFileGuard.clearForTest()
    }

    @Test
    fun repositoryWaitsForStartupRecoveryBeforeAcceptingConcurrentWrites() = runBlocking {
        val dao = InMemoryPickupDao()
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        val dummySettings = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        val repo = PickupRepository(
            pickupDao = dao,
            settingsDataStore = dummySettings,
            awaitStartupRecovery = { gate.await() }
        )

        val order = java.util.Collections.synchronizedList(mutableListOf<String>())
        val concurrentWrite = async(kotlinx.coroutines.Dispatchers.Default) {
            repo.addManualPickupCode("9-9-9999", 1, "并发件")
            order.add("write")
        }
        kotlinx.coroutines.delay(50)
        assertTrue("启动恢复完成前并发写库必须被阻塞", order.isEmpty())

        repo.withIngestLockForStartupRecovery {
            order.add("recovery")
        }
        gate.complete(Unit)
        concurrentWrite.await()
        assertEquals(listOf("recovery", "write"), order)
    }

    @Test
    fun v409PromotionTransactionAtomicityAndIncludeDismissedSecondaryTombstoneRetention() = runBlocking {
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        val dummySettings = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore

        val now = 1_760_000_000_000L
        val dayMs = 24L * 60L * 60L * 1000L
        val sevenDaysCutoff = now - PickupRepository.RETENTION_SEVEN_DAYS_MILLIS
        val settings = AppSettings(stationRules = listOf(StationRule(1, "1号房", listOf("1号房"))))
        val t8 = now - 8L * dayMs
        val t6 = now - 6L * dayMs
        val arrivalSms = "【1号房】您的包裹已到1号房，取件码6-1-4091"
        val reminderSms = "【1号房】温馨提醒：凭取件码6-1-4091尽快取件"

        // 1. 事务失败回滚：模拟真实 Room 事务（异常时回滚 dao 内所有变更），升级失败后绝不残留孤立永久墓碑，重试可成功升级为待取
        val dao = InMemoryPickupDao()
        var failNextUpdate = false
        val transactionalDao = object : InMemoryPickupDao() {
            override suspend fun update(item: PickupItemEntity) {
                if (failNextUpdate) throw IllegalStateException("simulated update failure")
                super.update(item)
            }
        }
        val repoTx = PickupRepository(
            pickupDao = transactionalDao,
            settingsDataStore = dummySettings,
            runInDbTransaction = { block -> transactionalDao.runAtomicTransaction(block) }
        )
        repoTx.ingestHistoryScanMessage(arrivalSms, "1069", t8, sevenDaysCutoff, now, settings, false)
        assertEquals(1, transactionalDao.getPickedUpItemsSnapshot().size)

        failNextUpdate = true
        val err = runCatching {
            repoTx.ingestHistoryScanMessage(reminderSms, "1069", t6, sevenDaysCutoff, now, settings, false)
        }.exceptionOrNull()
        assertNotNull(err)
        val reminderFp = ProcessedSourceEntity.computeParcelSourceFingerprint(reminderSms, t6, "6-1-4091")
        assertEquals("更新失败回滚后不得残留第二来源孤立墓碑", null, transactionalDao.findProcessedSource(reminderFp))
        assertEquals(1, transactionalDao.getPickedUpItemsSnapshot().size)

        // 故障恢复后默认重扫（includeDismissed = false）能成功升级为 1 条待取
        failNextUpdate = false
        val retry = repoTx.ingestHistoryScanMessage(reminderSms, "1069", t6, sevenDaysCutoff, now, settings, false)
        assertEquals(1, retry.addedPendingCount)
        assertEquals(1, transactionalDao.getPendingItemsSnapshot().size)
        assertEquals(0, transactionalDao.getPickedUpItemsSnapshot().size)

        // 2. includeDismissed = true 升级旧推定归档时，第二来源防复活墓碑不得被误删
        val repo2 = PickupRepository(pickupDao = dao, settingsDataStore = dummySettings)
        repo2.ingestHistoryScanMessage(arrivalSms, "1069", t8, sevenDaysCutoff, now, settings, false)
        // 预先写入第二来源的旧墓碑，再以 includeDismissed = true 扫描第二来源催取短信
        dao.insertProcessedSource(
            ProcessedSourceEntity(
                fingerprint = reminderFp,
                kind = ProcessedSourceEntity.KIND_DISMISSED_PARCEL,
                createdAt = t6,
                expiresAt = ProcessedSourceEntity.DISMISSED_PARCEL_PERMANENT_EXPIRES_AT
            )
        )
        val promoted = repo2.ingestHistoryScanMessage(reminderSms, "1069", t6, sevenDaysCutoff, now, settings, true)
        assertEquals(1, promoted.addedPendingCount)
        assertNotNull("作为第二来源合并升级时必须保留防复活墓碑", dao.findProcessedSource(reminderFp))

        // 删除该待取后，常规重扫（includeDismissed = false）绝不会因第二来源短信复活
        val pendingId = dao.getPendingItemsSnapshot().single().id
        repo2.deleteItem(pendingId)
        val afterDelete = repo2.ingestHistoryScanMessage(reminderSms, "1069", t6, sevenDaysCutoff, now, settings, false)
        assertEquals(0, afterDelete.addedPendingCount)
        assertTrue(dao.getAllItemsSnapshot().isEmpty())
    }

    @Test
    fun v409PromotionOfLegacyAutoArchiveDoesNotSubtractNewBatchHistoryCount() = runBlocking {
        val dao = InMemoryPickupDao()
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        val dummySettings = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore
        val repo = PickupRepository(pickupDao = dao, settingsDataStore = dummySettings)

        val now = 1_760_000_000_000L
        val dayMs = 24L * 60L * 60L * 1000L
        val sevenDaysCutoff = now - PickupRepository.RETENTION_SEVEN_DAYS_MILLIS
        val settings = AppSettings(stationRules = listOf(StationRule(1, "1号房", listOf("1号房"))))

        // 预存一条上一批次已经归档的 8 天前记录 A
        val t8 = now - 8L * dayMs
        val smsA = "【1号房】您的包裹已到1号房，取件码5-5-1111"
        dao.insert(
            PickupItemEntity(
                code = "5-5-1111",
                normalizedCode = "5-5-1111",
                stationNumber = 1,
                rawMessage = smsA,
                source = PickupItemEntity.SOURCE_SMS,
                originalCode = "5-5-1111",
                sourceFingerprint = ProcessedSourceEntity.computeParcelSourceFingerprint(smsA, t8, "5-5-1111"),
                isPickedUp = true,
                pickedUpAt = t8,
                isAutoArchived = true,
                createdAt = t8,
                updatedAt = t8
            )
        )

        // 本批次输入：1 条 10 天前新历史短信 B + 1 条 5 天前催取短信（命中旧归档 A）
        val result = repo.scanAllTimeMessagesBatch(
            messages = listOf(
                HistoryScanRawMessage("【1号房】您的包裹已到1号房，取件码9-9-2222", "1069", now - 10L * dayMs),
                HistoryScanRawMessage("【1号房】催取提醒：取件码5-5-1111请尽快领取", "1069", now - 5L * dayMs)
            ),
            sevenDaysCutoff = sevenDaysCutoff,
            now = now,
            settingsSnapshot = settings,
            includeDismissed = false
        )
        assertEquals("升级旧批次归档记录不得误扣本批新增的历史件 B", 1, result.addedHistoryCount)
        assertEquals(1, result.addedPendingCount)
        assertEquals(1, dao.getPickedUpItemsSnapshot().size)
        assertEquals(1, dao.getPendingItemsSnapshot().size)
    }

    @Test
    fun v409ThreeChainedMessagesAcrossSevenDaysYieldIdenticalPendingItemInAnyOrder() = runBlocking {
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        val dummySettings = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore

        val now = 1_760_000_000_000L
        val dayMs = 24L * 60L * 60L * 1000L
        val sevenDaysCutoff = now - PickupRepository.RETENTION_SEVEN_DAYS_MILLIS
        val settings = AppSettings(stationRules = listOf(StationRule(1, "1号房", listOf("1号房"))))

        val m8 = HistoryScanRawMessage("【1号房】您的包裹已到1号房，取件码2-3-8888", "1069", now - 8L * dayMs)
        val m6 = HistoryScanRawMessage("【1号房】提醒：取件码2-3-8888待取", "1069", now - 6L * dayMs)
        val m0 = HistoryScanRawMessage("【1号房】再次提醒：取件码2-3-8888即将超期", "1069", now - 1_000L)

        val orders = listOf(
            "ascending" to listOf(m8, m6, m0),
            "descending" to listOf(m0, m6, m8),
            "realtime-then-scan" to listOf(m0, m8, m6)
        )
        for ((label, sequence) in orders) {
            val dao = InMemoryPickupDao()
            val repo = PickupRepository(pickupDao = dao, settingsDataStore = dummySettings)
            repo.scanAllTimeMessagesBatch(
                messages = sequence,
                sevenDaysCutoff = sevenDaysCutoff,
                now = now,
                settingsSnapshot = settings,
                includeDismissed = false
            )
            assertEquals("[$label] 应合并为唯一 1 条待取", 1, dao.getPendingItemsSnapshot().size)
            assertEquals("[$label] 不应残留多余历史记录", 0, dao.getPickedUpItemsSnapshot().size)
            assertEquals("[$label] 应保留首次到件时间", m8.messageTimestamp, dao.getPendingItemsSnapshot().single().createdAt)
        }
    }

    @Test
    fun v409WriteLockBlocksMutationsWhileAllowingReadOnlyBackupExport() = runBlocking {
        val dao = InMemoryPickupDao()
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        val dummySettings = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore
        val repo = PickupRepository(
            pickupDao = dao,
            settingsDataStore = dummySettings,
            ensureWriteAllowed = {
                throw io.github.mashirojkb.pickupcode.data.backup.RecoveryWriteBlockedException("locked")
            }
        )

        val writeErr = runCatching {
            repo.addManualPickupCode("1-2-3456", 1, "禁止写入")
        }.exceptionOrNull()
        assertTrue(writeErr is io.github.mashirojkb.pickupcode.data.backup.RecoveryWriteBlockedException)

        val exportReadResult = repo.withReadLockAllowingRecoveryLocked { "export-ok" }
        assertEquals("export-ok", exportReadResult)
    }

    @Test
    fun failedRestoreLocksInProcessQueuedWritesAndAllowsRecoveryRetry() = runBlocking {
        val dir = java.nio.file.Files.createTempDirectory("pickupcode_v4011_lock_integration").toFile()
        try {
            val journalFile = File(dir, "restore_rollback_journal.json")
            val dao = InMemoryPickupDao()
            val oldParcel = PickupItemEntity(
                code = "3-1-1234",
                stationNumber = 1,
                rawMessage = "【1号房】取件码3-1-1234",
                createdAt = reviewNow - reviewDay
            )
            dao.insert(oldParcel)
            val oldSnapshotJson = LocalBackupManager.serialize(
                settings = AppSettings(),
                items = dao.getAllItemsSnapshot(),
                exportedAtMillis = reviewNow
            )

            val writeLocked = java.util.concurrent.atomic.AtomicBoolean(false)
            val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
            val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
            val dummySettings = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore
            val repo = PickupRepository(
                pickupDao = dao,
                settingsDataStore = dummySettings,
                runInDbTransaction = dao::runAtomicTransaction,
                ensureWriteAllowed = {
                    if (writeLocked.get()) {
                        throw io.github.mashirojkb.pickupcode.data.backup.RecoveryWriteBlockedException("locked-after-restore-failure")
                    }
                }
            )

            val enteredRestoreLock = kotlinx.coroutines.CompletableDeferred<Unit>()
            val allowRestoreToFail = kotlinx.coroutines.CompletableDeferred<Unit>()

            // 阶段 1：启动恢复持锁并在持锁期间使设置写入与数据库回滚双双失败
            val restoreJob = async(kotlinx.coroutines.Dispatchers.Default) {
                runCatching {
                    repo.withIngestLock {
                        enteredRestoreLock.complete(Unit)
                        allowRestoreToFail.await()
                        LocalBackupManager.runRestoreWithFailureLockGuard(
                            journalFile = journalFile,
                            onLockWritesRequired = { writeLocked.set(true) }
                        ) {
                            LocalBackupManager.executeRestoreWithRollback(
                                persistJournal = { LocalBackupManager.writeRestoreJournalAtomic(journalFile, oldSnapshotJson) },
                                writeDatabase = { dao.deleteAllItems() },
                                writeSettings = { throw IllegalStateException("simulated settings failure") },
                                rollbackDatabase = { throw IllegalStateException("simulated db rollback failure") },
                                markJournalCommitted = { LocalBackupManager.markRestoreJournalCommittedAtomic(journalFile) },
                                clearJournal = { LocalBackupManager.clearRestoreJournalFiles(journalFile) }
                            )
                        }
                    }
                }
            }
            enteredRestoreLock.await()

            // 阶段 2：在恢复尚未失败前排队的同进程写库，通过外层检查但在 ingestMutex 等待
            val queuedWrite = async(kotlinx.coroutines.Dispatchers.Default) {
                runCatching { repo.addManualPickupCode("1-2-3045", 1, "排队写入") }
            }
            kotlinx.coroutines.delay(40)
            allowRestoreToFail.complete(Unit)

            val restoreResult = restoreJob.await()
            assertTrue("恢复与回滚双失败必须返回失败", restoreResult.isFailure)
            assertTrue("磁盘残留 PREPARING 时必须立刻进入同进程写锁定", writeLocked.get())

            val queuedResult = queuedWrite.await()
            assertTrue(
                "恢复期间排队的写操作在拿锁后必须被二次校验拦截",
                queuedResult.exceptionOrNull() is io.github.mashirojkb.pickupcode.data.backup.RecoveryWriteBlockedException
            )
            val newInProcessWrite = runCatching { repo.addManualPickupCode("1-2-3045", 1, "锁后新增") }
            assertTrue(
                "同进程后续写入必须立即被阻断",
                newInProcessWrite.exceptionOrNull() is io.github.mashirojkb.pickupcode.data.backup.RecoveryWriteBlockedException
            )
            assertTrue("绝不能有新包裹 1-2-3045 渗入数据库", dao.getAllItemsSnapshot().none { it.code == "1-2-3045" })

            // 阶段 3：模拟重启/弹窗重试恢复成功，解除锁定并允许恢复后正常写入
            val outcome = LocalBackupManager.recoverJournalFile(journalFile) { payload ->
                repo.withIngestLockForStartupRecovery {
                    dao.deleteAllItems()
                    dao.insertAll(payload.pickupItems)
                }
            }
            assertTrue("重试恢复应成功回滚旧快照", outcome.rolledBack)
            assertFalse(outcome.stillPreparing)
            writeLocked.set(false)
            assertEquals(listOf("3-1-1234"), dao.getAllItemsSnapshot().map { it.code })
            assertTrue("解除锁定后可恢复正常写入", repo.addManualPickupCode("1-2-3045", 1, "恢复后新增"))
            assertEquals(setOf("3-1-1234", "1-2-3045"), dao.getAllItemsSnapshot().map { it.code }.toSet())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun viewModelGuardedWritesDoNotCrashWhenRecoveryLocked() = runBlocking {
        val dao = InMemoryPickupDao()
        val unsafe = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe").apply { isAccessible = true }.get(null)
        val alloc = unsafe.javaClass.getMethod("allocateInstance", Class::class.java)
        val dummySettings = alloc.invoke(unsafe, SettingsDataStore::class.java) as SettingsDataStore
        class TestContextStub : android.content.ContextWrapper(null) {
            override fun getApplicationContext(): android.content.Context = this
        }
        val dummyContext = alloc.invoke(unsafe, TestContextStub::class.java) as android.content.Context

        // 注入空的 settingsFlow（避免 JVM 触碰真实 DataStore）
        val settingsFlowField = SettingsDataStore::class.java.getDeclaredField("settingsFlow")
            .apply { isAccessible = true }
        settingsFlowField.set(dummySettings, MutableStateFlow(AppSettings()))

        val uncaughtErrors = java.util.Collections.synchronizedList(mutableListOf<Throwable>())
        val testScope = kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() +
                kotlinx.coroutines.Dispatchers.Unconfined +
                kotlinx.coroutines.CoroutineExceptionHandler { _, err -> uncaughtErrors.add(err) }
        )
        val repo = PickupRepository(
            pickupDao = dao,
            settingsDataStore = dummySettings,
            ensureWriteAllowed = {
                throw io.github.mashirojkb.pickupcode.data.backup.RecoveryWriteBlockedException("locked-for-vm-test")
            }
        )
        val vm = io.github.mashirojkb.pickupcode.ui.PickupViewModel(
            repository = repo,
            settingsDataStore = dummySettings,
            workScopeOverride = testScope
        )
        val toasts = mutableListOf<String>()
        val collectJob = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined).launch {
            vm.toastEvents.collect { toasts.add(it) }
        }
        try {
            // 1. 启动自动扫短信遇到 FAILED_LOCKED：静默结束、不弹 Toast、不崩、isSmsScanRunning 必须复位为 false
            vm.scanRecentSmsOnAppOpen(dummyContext)
            kotlinx.coroutines.delay(50)
            assertTrue("自动扫短信不得抛出未捕获异常: $uncaughtErrors", uncaughtErrors.isEmpty())
            assertFalse("自动扫短信被锁拦截后必须复位 isSmsScanRunning", vm.isSmsScanRunning)
            assertTrue("自动扫短信被锁拦截应静默跳过不干扰保护弹窗", toasts.isEmpty())

            // 2. 用户触发写操作遇到 FAILED_LOCKED：不崩并弹出温和提示 Toast
            vm.addManualPickupCode("1-2-3045", 1, "牛奶")
            vm.startAllTimeSmsScan(dummyContext, includeDismissed = false)
            kotlinx.coroutines.delay(50)
            assertTrue("用户写操作不得抛出未捕获异常: $uncaughtErrors", uncaughtErrors.isEmpty())
            assertFalse("全量扫描被锁拦截后必须复位 isScanning", vm.allTimeSmsScanState.value.isScanning)
            assertTrue(
                "用户写操作被锁拦截后应弹出恢复提示 Toast: $toasts",
                toasts.any { it == io.github.mashirojkb.pickupcode.ui.PickupViewModel.RECOVERY_WRITE_BLOCKED_TOAST }
            )
        } finally {
            collectJob.cancel()
            testScope.coroutineContext[kotlinx.coroutines.Job]?.cancel()
        }
    }

    private fun resolveProjectFile(relativeFromRepoRoot: String): File {
        val direct = File(relativeFromRepoRoot)
        if (direct.exists()) return direct
        val fromAppDir = File("..", relativeFromRepoRoot)
        if (fromAppDir.exists()) return fromAppDir
        error("无法定位文件: $relativeFromRepoRoot (cwd=${File(".").absolutePath})")
    }

    internal open class InMemoryPickupDao : PickupDao {
        private var nextId = 1L
        private val items = LinkedHashMap<Long, PickupItemEntity>()
        private val sources = LinkedHashMap<String, ProcessedSourceEntity>()
        private val flow = MutableStateFlow<List<PickupItemEntity>>(emptyList())

        suspend fun runAtomicTransaction(block: suspend () -> Unit) {
            val savedItems = LinkedHashMap(items)
            val savedSources = LinkedHashMap(sources)
            val savedNextId = nextId
            try {
                block()
            } catch (t: Throwable) {
                items.clear()
                items.putAll(savedItems)
                sources.clear()
                sources.putAll(savedSources)
                nextId = savedNextId
                syncFlow()
                throw t
            }
        }

        private fun syncFlow() {
            flow.value = items.values.sortedWith(compareByDescending<PickupItemEntity> { it.createdAt }.thenByDescending { it.id })
        }

        override fun observeAllItems(): Flow<List<PickupItemEntity>> = flow
        override suspend fun getAllItemsSnapshot(): List<PickupItemEntity> = flow.value
        override suspend fun getPendingItemsSnapshot(): List<PickupItemEntity> = flow.value.filter { !it.isPickedUp }
        override suspend fun getPickedUpItemsSnapshot(): List<PickupItemEntity> = flow.value.filter { it.isPickedUp }
        override suspend fun findById(id: Long): PickupItemEntity? = items[id]
        override suspend fun findByIds(ids: List<Long>): List<PickupItemEntity> = ids.mapNotNull { items[it] }
        override suspend fun findBySourceFingerprint(fingerprint: String): PickupItemEntity? =
            items.values.firstOrNull { it.sourceFingerprint == fingerprint }

        override suspend fun findRecentByCode(normalizedCode: String, sinceTimestamp: Long): List<PickupItemEntity> =
            items.values
                .filter {
                    it.normalizedCode == normalizedCode &&
                        (it.createdAt >= sinceTimestamp || (!it.isPickedUp && it.updatedAt >= sinceTimestamp))
                }
                .sortedByDescending { it.createdAt }

        override suspend fun findByCodeInWindow(
            normalizedCode: String,
            minTimestamp: Long,
            maxTimestamp: Long
        ): List<PickupItemEntity> =
            items.values
                .filter {
                    it.normalizedCode == normalizedCode && (
                        it.createdAt in minTimestamp..maxTimestamp ||
                            (!it.isPickedUp && it.updatedAt in minTimestamp..maxTimestamp)
                        )
                }
                .sortedByDescending { it.createdAt }

        override suspend fun insert(item: PickupItemEntity): Long {
            val id = if (item.id > 0L) item.id else nextId++
            items[id] = item.copy(id = id)
            syncFlow()
            return id
        }

        override suspend fun insertAll(items: List<PickupItemEntity>) {
            items.forEach { insert(it) }
        }

        override suspend fun update(item: PickupItemEntity) {
            items[item.id] = item
            syncFlow()
        }

        override suspend fun updatePickedUpStatusBatch(
            ids: List<Long>,
            isPickedUp: Boolean,
            pickedUpAt: Long?,
            updatedAt: Long
        ) {
            ids.forEach { id ->
                items[id]?.let { cur ->
                    items[id] = cur.copy(
                        isPickedUp = isPickedUp,
                        pickedUpAt = pickedUpAt,
                        isAutoArchived = false,
                        updatedAt = updatedAt
                    )
                }
            }
            syncFlow()
        }

        override suspend fun updateProductName(id: Long, productName: String, isCustomRemark: Boolean, updatedAt: Long) {
            items[id]?.let { cur ->
                items[id] = cur.copy(productName = productName, isCustomRemark = isCustomRemark, updatedAt = updatedAt)
            }
            syncFlow()
        }

        override suspend fun deleteById(id: Long) {
            items.remove(id)
            syncFlow()
        }

        override suspend fun deleteByIds(ids: List<Long>) {
            ids.forEach { items.remove(it) }
            syncFlow()
        }

        override suspend fun deleteAllPickedUp(): Int {
            val ids = items.values.filter { it.isPickedUp }.map { it.id }
            ids.forEach { items.remove(it) }
            syncFlow()
            return ids.size
        }

        override suspend fun deleteAllItems(): Int {
            val size = items.size
            items.clear()
            syncFlow()
            return size
        }

        override suspend fun findProcessedSource(fingerprint: String): ProcessedSourceEntity? = sources[fingerprint]
        override suspend fun getAllProcessedSourcesSnapshot(): List<ProcessedSourceEntity> = sources.values.toList()
        override suspend fun insertProcessedSource(source: ProcessedSourceEntity) {
            sources[source.fingerprint] = source
        }

        override suspend fun insertProcessedSources(sources: List<ProcessedSourceEntity>) {
            sources.forEach { this.sources[it.fingerprint] = it }
        }

        override suspend fun deleteProcessedSourceByFingerprint(fingerprint: String): Int =
            if (sources.remove(fingerprint) != null) 1 else 0

        override suspend fun pruneExpiredProcessedSources(nowMillis: Long): Int {
            val expired = sources.values.filter { it.expiresAt <= nowMillis }.map { it.fingerprint }
            expired.forEach { sources.remove(it) }
            return expired.size
        }

        override suspend fun deleteAllProcessedSources(): Int {
            val size = sources.size
            sources.clear()
            return size
        }

        override suspend fun extendDismissedParcelTombstonesToPermanent(
            kind: String,
            permanentExpiresAt: Long
        ): Int {
            var count = 0
            sources.entries.forEach { entry ->
                if (entry.value.kind == kind && entry.value.expiresAt < permanentExpiresAt) {
                    entry.setValue(entry.value.copy(expiresAt = permanentExpiresAt))
                    count++
                }
            }
            return count
        }

        override suspend fun markLegacyAutoArchivedSmsItems(smsSource: String): Int {
            var count = 0
            items.entries.forEach { entry ->
                val v = entry.value
                if (v.source == smsSource &&
                    v.isPickedUp &&
                    !v.isAutoArchived &&
                    v.pickedUpAt != null &&
                    v.createdAt > 0L &&
                    v.pickedUpAt == v.createdAt &&
                    v.updatedAt == v.createdAt
                ) {
                    entry.setValue(v.copy(isAutoArchived = true))
                    count++
                }
            }
            if (count > 0) syncFlow()
            return count
        }
    }
}
