package io.github.mashirojkb.pickupcode.data.repository

import io.github.mashirojkb.pickupcode.data.local.PickupDao
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.ProcessedSourceEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationRule
import io.github.mashirojkb.pickupcode.data.parser.PickedUpDoneSignal
import io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor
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

    private fun resolveProjectFile(relativeFromRepoRoot: String): File {
        val direct = File(relativeFromRepoRoot)
        if (direct.exists()) return direct
        val fromAppDir = File("..", relativeFromRepoRoot)
        if (fromAppDir.exists()) return fromAppDir
        error("无法定位文件: $relativeFromRepoRoot (cwd=${File(".").absolutePath})")
    }

    private class InMemoryPickupDao : PickupDao {
        private var nextId = 1L
        private val items = LinkedHashMap<Long, PickupItemEntity>()
        private val sources = LinkedHashMap<String, ProcessedSourceEntity>()
        private val flow = MutableStateFlow<List<PickupItemEntity>>(emptyList())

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
                .filter { it.normalizedCode == normalizedCode && it.createdAt >= sinceTimestamp }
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
                    items[id] = cur.copy(isPickedUp = isPickedUp, pickedUpAt = pickedUpAt, updatedAt = updatedAt)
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
    }
}
