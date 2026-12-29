package io.github.mashirojkb.pickupcode.data.backup

import io.github.mashirojkb.pickupcode.data.local.AppSettings
import io.github.mashirojkb.pickupcode.data.local.HomeSectionType
import io.github.mashirojkb.pickupcode.data.local.LiveUpdateMode
import io.github.mashirojkb.pickupcode.data.local.PickupItemEntity
import io.github.mashirojkb.pickupcode.data.local.PickupSortMode
import io.github.mashirojkb.pickupcode.data.local.ProcessedSourceEntity
import io.github.mashirojkb.pickupcode.data.local.SettingsDataStore
import io.github.mashirojkb.pickupcode.data.local.StationRule
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.time.ZoneId
import java.time.ZonedDateTime

class LocalBackupManagerTest {

    @Test
    fun defaultBackupFileNameMatchesExpectedPattern() {
        val epoch = ZonedDateTime.of(2026, 12, 20, 14, 0, 0, 0, ZoneId.of("Asia/Shanghai"))
            .toInstant()
            .toEpochMilli()
        assertEquals(
            "pickupcode-backup-20261220.json",
            LocalBackupManager.defaultBackupFileName(epoch, ZoneId.of("Asia/Shanghai"))
        )
    }

    @Test
    fun serializeAndParseRoundTripPreservesAllDataAndNewColumns() {
        val settings = AppSettings(
            pickupSortMode = PickupSortMode.ARRIVAL_TIME,
            enableStationCollapse = false,
            showWidgetProductRemark = false,
            liveUpdateMode = LiveUpdateMode.ALWAYS_ON,
            liveUpdateStartMinute = 18 * 60,
            liveUpdateEndMinute = 21 * 60 + 30,
            liveUpdateLockscreenPersistent = false,
            excludeFromRecents = true,
            overdueAlertEnabled = true,
            overdueAlertDays = 5,
            homeSectionOrder = listOf(
                HomeSectionType.PICKUP_LIST,
                HomeSectionType.IDENTITY_CODES,
                HomeSectionType.HISTORY_PACKAGES
            ),
            stationRules = listOf(
                StationRule(1, "东门驿站", listOf("东门驿站", "东门"), 1),
                StationRule(2, "南门快递柜", listOf("南门快递柜"), 2)
            ),
            excludedCodeTokens = listOf("24-101", "88-99")
        )
        val items = listOf(
            PickupItemEntity(
                id = 10L,
                code = "12-3-4567",
                stationNumber = 1,
                stationRawName = "东门驿站",
                subLocation = "A区",
                productName = "数据线",
                isCustomRemark = true,
                rawMessage = "【测试驿站】取件码12-3-4567",
                source = PickupItemEntity.SOURCE_SMS,
                originalCode = "12-3-4567",
                sourceFingerprint = "abcdef1234567890abcdef1234567890",
                isPickedUp = false,
                createdAt = 1_734_000_000_000L
            ),
            PickupItemEntity(
                id = 11L,
                code = "88-1-2026",
                stationNumber = 2,
                stationRawName = "南门快递柜",
                productName = "笔记本",
                isCustomRemark = false,
                rawMessage = "【测试柜】取件码88-1-2026",
                source = PickupItemEntity.SOURCE_NOTIFICATION,
                isPickedUp = true,
                pickedUpAt = 1_734_010_000_000L,
                createdAt = 1_734_005_000_000L
            )
        )

        val json = LocalBackupManager.serialize(
            settings = settings,
            items = items,
            activeIconKey = "MONDRIAN",
            exportedAtMillis = 1_734_020_000_000L
        )
        val parsed = LocalBackupManager.parseStrict(json).getOrThrow()
        assertEquals(LocalBackupManager.CURRENT_SCHEMA_VERSION, parsed.schemaVersion)
        assertEquals(2, parsed.stationRules.size)
        assertEquals("东门驿站", parsed.stationRules[0].displayName)
        assertEquals(listOf("24-101", "88-99"), parsed.excludedTokens)
        assertEquals("MONDRIAN", parsed.preferences.activeIconKey)
        assertEquals(PickupSortMode.ARRIVAL_TIME, parsed.preferences.pickupSortMode)
        assertFalse(parsed.preferences.enableStationCollapse)
        assertEquals(LiveUpdateMode.ALWAYS_ON, parsed.preferences.liveUpdateMode)
        assertEquals(5, parsed.preferences.overdueAlertDays)
        assertTrue(parsed.preferences.excludeFromRecents)
        assertEquals(2, parsed.pickupItems.size)
        assertEquals("12-3-4567", parsed.pickupItems[0].code)
        assertEquals("A区", parsed.pickupItems[0].subLocation)
        assertEquals("abcdef1234567890abcdef1234567890", parsed.pickupItems[0].sourceFingerprint)
        assertEquals("数据线", parsed.pickupItems[0].productName)
        assertTrue(parsed.pickupItems[1].isPickedUp)
        assertEquals(1_734_010_000_000L, parsed.pickupItems[1].pickedUpAt)
    }

    @Test
    fun parseStrictRejectsIncompleteMissingArraysWrongTypesAndCorruptItems() {
        assertNull(LocalBackupManager.parse("not json"))
        assertNull(LocalBackupManager.parse("""{"schemaVersion": 999}"""))
        assertNull(LocalBackupManager.parse("""{"schemaVersion": 0}"""))

        // 审查第 1 项核心复现：仅含 schemaVersion 必须被拒收，不能清空现有数据
        val minimalOnlyVersion = LocalBackupManager.parseStrict("""{"schemaVersion": 1}""")
        assertTrue(minimalOnlyVersion.isFailure)
        assertTrue(minimalOnlyVersion.exceptionOrNull()?.message.orEmpty().contains("stationRules"))

        // 数组类型错误必须拒收
        val wrongType = LocalBackupManager.parseStrict(
            """{"schemaVersion":1,"stationRules":"bad","excludedTokens":[],"preferences":{},"pickupItems":[]}"""
        )
        assertTrue(wrongType.isFailure)
        assertTrue(wrongType.exceptionOrNull()?.message.orEmpty().contains("stationRules"))

        // 含一条坏记录（空 code）必须整份拒收，不能静默跳过
        val badItem = LocalBackupManager.parseStrict(
            """{"schemaVersion":1,"stationRules":[],"excludedTokens":[],"preferences":{},"pickupItems":[{"code":"1-2-3045"},{"code":"   "}]}"""
        )
        assertTrue(badItem.isFailure)
        assertTrue(badItem.exceptionOrNull()?.message.orEmpty().contains("pickupItems[1]"))

        // 重复 stationNumber 必须拒收
        val dupRule = LocalBackupManager.parseStrict(
            """{"schemaVersion":1,"stationRules":[{"stationNumber":1,"displayName":"A","keywords":[]},{"stationNumber":1,"displayName":"B","keywords":[]}],"excludedTokens":[],"preferences":{},"pickupItems":[]}"""
        )
        assertTrue(dupRule.isFailure)
        assertTrue(dupRule.exceptionOrNull()?.message.orEmpty().contains("stationRules[1]"))
    }

    @Test
    fun parseStrictAcceptsValidEmptyBackupAndPreservesEmptyStationRules() {
        val validEmpty = """{"schemaVersion":1,"stationRules":[],"excludedTokens":[],"preferences":{},"pickupItems":[]}"""
        val parsed = LocalBackupManager.parseStrict(validEmpty).getOrThrow()
        assertNotNull(parsed)
        assertTrue("合法空规则列表必须保持为空，不能擅自恢复默认 8 个快递房", parsed.stationRules.isEmpty())
        assertTrue(parsed.pickupItems.isEmpty())
        assertTrue(parsed.excludedTokens.isEmpty())
    }

    @Test
    fun parseStrictMigratesLegacySubLocationTagFromRawMessage() {
        val legacyJson = """
            {
              "schemaVersion": 1,
              "stationRules": [],
              "excludedTokens": [],
              "preferences": {},
              "pickupItems": [
                {
                  "code": "1-2-3045",
                  "stationNumber": 1,
                  "rawMessage": "[SUB_LOC:2号柜]\n【驿站】取件码1-2-3045",
                  "source": "SMS",
                  "createdAt": 1734000000000
                }
              ]
            }
        """.trimIndent()
        val parsed = LocalBackupManager.parseStrict(legacyJson).getOrThrow()
        assertEquals(1, parsed.pickupItems.size)
        val item = parsed.pickupItems.first()
        assertEquals("2号柜", item.subLocation)
        assertEquals("【驿站】取件码1-2-3045", item.rawMessage)
        assertTrue(item.sourceFingerprint.isNotEmpty())
    }

    @Test
    fun restoreRollsBackDatabaseWhenSettingsWriteFails() = runBlocking {
        val dbState = mutableListOf("old-parcel-1", "old-parcel-2")
        val snapshot = dbState.toList()
        var rolledBack = false

        val result = runCatching {
            LocalBackupManager.executeRestoreWithRollback(
                writeDatabase = {
                    dbState.clear()
                    dbState.add("new-parcel-99")
                },
                writeSettings = {
                    throw IllegalStateException("simulated datastore io failure")
                },
                rollbackDatabase = {
                    rolledBack = true
                    dbState.clear()
                    dbState.addAll(snapshot)
                }
            )
        }

        assertTrue(result.isFailure)
        assertTrue("DataStore 写失败时必须回滚 Room", rolledBack)
        assertEquals(listOf("old-parcel-1", "old-parcel-2"), dbState)
    }

    @Test
    fun serializeV2RoundTripPreservesActiveProcessedSourcesAndFiltersExpired() {
        val now = System.currentTimeMillis()
        val activeSource = ProcessedSourceEntity(
            fingerprint = "fp_active_1234567890abcdef",
            kind = ProcessedSourceEntity.KIND_DISMISSED_PARCEL,
            createdAt = now - 60_000L,
            expiresAt = now + ProcessedSourceEntity.DEFAULT_TTL_MILLIS
        )
        val expiredSource = ProcessedSourceEntity(
            fingerprint = "fp_expired_abcdef1234567890",
            kind = ProcessedSourceEntity.KIND_DONE_SIGNAL,
            createdAt = now - 20L * 24L * 60L * 60L * 1000L,
            expiresAt = now - 1000L
        )

        val json = LocalBackupManager.serialize(
            settings = AppSettings(stationRules = emptyList()),
            items = emptyList(),
            exportedAtMillis = now,
            processedSources = listOf(activeSource, expiredSource)
        )
        val parsed = LocalBackupManager.parseStrict(json).getOrThrow()
        assertEquals(2, parsed.schemaVersion)
        assertTrue(parsed.hasProcessedSources)
        assertEquals(1, parsed.processedSources.size)
        assertEquals(activeSource.fingerprint, parsed.processedSources.first().fingerprint)
        assertEquals(activeSource.kind, parsed.processedSources.first().kind)
    }

    @Test
    fun readUtf8WithLimitRejectsOversizedBackupStream() {
        val oversized = ByteArray(1024 + 1) { 'a'.code.toByte() }
        val res = runCatching {
            LocalBackupManager.readUtf8WithLimit(
                input = ByteArrayInputStream(oversized),
                maxBytes = 1024
            )
        }
        assertTrue(res.isFailure)
        assertTrue(res.exceptionOrNull()?.message.orEmpty().contains("过大"))
    }

    @Test
    fun executeRestoreWithRollbackCompletesSuspendRollbackWhenCoroutineCancelled() = runBlocking {
        val dbState = mutableListOf("old-1", "old-2")
        val snapshot = dbState.toList()
        var journalWritten = false
        var journalCleared = false

        val job = launch {
            LocalBackupManager.executeRestoreWithRollback(
                persistJournal = { journalWritten = true },
                writeDatabase = {
                    dbState.clear()
                    dbState.add("new-1")
                },
                writeSettings = {
                    throw CancellationException("simulated Activity scope cancelled mid-restore")
                },
                rollbackDatabase = {
                    // 可取消挂起点：若回滚未在 NonCancellable 中执行，此处会立即抛出 CancellationException 导致回滚中断
                    yield()
                    dbState.clear()
                    dbState.addAll(snapshot)
                },
                clearJournal = { journalCleared = true }
            )
        }
        job.join()

        assertTrue(journalWritten)
        assertTrue("成功回滚后应清理临时保险副本", journalCleared)
        assertEquals("协程取消时旧数据库必须完整回滚", listOf("old-1", "old-2"), dbState)
    }

    @Test
    fun executeRestoreRetainsJournalAndSuppressedErrorWhenRollbackAlsoFails() = runBlocking {
        var journalCleared = false
        val err = runCatching {
            LocalBackupManager.executeRestoreWithRollback(
                persistJournal = {},
                writeDatabase = {},
                writeSettings = { throw IllegalStateException("settings write failed") },
                rollbackDatabase = { throw IllegalStateException("db rollback failed") },
                clearJournal = { journalCleared = true }
            )
        }.exceptionOrNull()

        assertNotNull(err)
        assertFalse("回滚失败时必须保留磁盘保险副本供冷启动补偿", journalCleared)
        val msg = err!!.message.orEmpty()
        assertTrue("异常消息必须保留原错误: $msg", msg.contains("settings write failed"))
        assertTrue("异常消息必须保留回滚错误: $msg", msg.contains("db rollback failed"))
        val causeChain = generateSequence(err) { it.cause }.mapNotNull { it.message }.toList()
        assertTrue("异常链必须保留原始原因: $causeChain", causeChain.any { it == "settings write failed" })
    }

    @Test
    fun parseStrictRecoversOriginalCodeForLegacyEditedRecord() {
        val ts = 1_760_000_000_000L
        val rawSms = "【菜鸟驿站】您的包裹已到1号快递房，取件码1-2-3045，请及时领取。"
        val legacyJson = """
            {
              "schemaVersion": 1,
              "stationRules": [],
              "excludedTokens": [],
              "preferences": {},
              "pickupItems": [
                {
                  "code": "1-2-3046",
                  "stationNumber": 1,
                  "rawMessage": "$rawSms",
                  "source": "SMS",
                  "createdAt": $ts
                }
              ]
            }
        """.trimIndent()
        val parsed = LocalBackupManager.parseStrict(legacyJson).getOrThrow()
        assertFalse(parsed.hasProcessedSources)
        val item = parsed.pickupItems.single()
        assertEquals("1-2-3046", item.code)
        assertEquals("1-2-3045", item.originalCode)
        assertEquals(
            ProcessedSourceEntity.computeParcelSourceFingerprint(rawSms, ts, "1-2-3045"),
            item.sourceFingerprint
        )
    }

    @Test
    fun max100StationRulesExportAndImportRoundTripSucceeds() {
        val rules100 = (1..SettingsDataStore.MAX_STATION_NUMBER).map { n ->
            StationRule(n, "${n}号快递房", listOf("${n}号快递房"), n.takeIf { it in 1..20 })
        }
        val json = LocalBackupManager.serialize(
            settings = AppSettings(stationRules = rules100),
            items = listOf(
                PickupItemEntity(code = "9-9-100", stationNumber = 100, rawMessage = "100号快递房", createdAt = 1_760_000_000_000L)
            )
        )
        val parsed = LocalBackupManager.parseStrict(json).getOrThrow()
        assertEquals(100, parsed.stationRules.size)
        assertEquals(100, parsed.pickupItems.single().stationNumber)
    }

    @Test
    fun encodeUtf8WithinLimitAcceptsExactBoundaryAndRejectsOneByteOver() {
        val exact = "a".repeat(1024)
        val encoded = LocalBackupManager.encodeUtf8WithinLimit(exact, maxBytes = 1024)
        assertEquals(1024, encoded.size)

        val oneOver = "a".repeat(1025)
        val err = runCatching {
            LocalBackupManager.encodeUtf8WithinLimit(oneOver, maxBytes = 1024)
        }.exceptionOrNull()
        assertNotNull(err)
        assertTrue(err!!.message.orEmpty().contains("过大"))
    }

    @Test
    fun committedRestoreJournalNeverRollsBackEvenWhenCleanupFails() = runBlocking {
        val dir = java.nio.file.Files.createTempDirectory("pickupcode_journal_commit_test").toFile()
        try {
            val journalFile = java.io.File(dir, "restore_rollback_journal.json")
            val oldJson = LocalBackupManager.serialize(
                settings = AppSettings(stationRules = listOf(StationRule(1, "旧驿站", listOf("旧")))),
                items = listOf(PickupItemEntity(code = "OLD-1", stationNumber = 1, rawMessage = "旧包裹"))
            )
            var currentDb = mutableListOf("OLD-1")

            // 模拟清理阶段抛出异常（或 File.delete() 返回 false 导致日志本体残留）
            LocalBackupManager.executeRestoreWithRollback(
                persistJournal = {
                    LocalBackupManager.writeRestoreJournalAtomic(journalFile, oldJson)
                },
                writeDatabase = {
                    currentDb = mutableListOf("NEW-1")
                },
                writeSettings = {},
                rollbackDatabase = {
                    currentDb = mutableListOf("OLD-1")
                },
                markJournalCommitted = {
                    LocalBackupManager.markRestoreJournalCommittedAtomic(journalFile)
                },
                clearJournal = {
                    throw IllegalStateException("simulated journal delete failure")
                }
            )

            assertTrue("模拟清理失败后日志文件仍残留在磁盘", journalFile.exists())
            assertEquals(RestoreJournalStatus.COMMITTED, LocalBackupManager.inspectRestoreJournalStatus(journalFile))

            // 模拟下次冷启动自愈检查：检测到 COMMITTED 标记，只能清理不能回滚！
            var rollbackInvoked = false
            val outcome = LocalBackupManager.recoverJournalFile(journalFile) {
                rollbackInvoked = true
                currentDb = mutableListOf("OLD-1")
            }
            assertFalse("已提交恢复绝不能在下次启动被回滚", rollbackInvoked)
            assertFalse(outcome.rolledBack)
            assertTrue(outcome.cleanedCommittedOnly)
            assertEquals(listOf("NEW-1"), currentDb)
            assertFalse("冷启动应清理残留日志文件", journalFile.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun corruptedPreparingJournalIsPreservedAndNotDeleted() = runBlocking {
        val dir = java.nio.file.Files.createTempDirectory("pickupcode_journal_corrupt_test").toFile()
        try {
            val journalFile = java.io.File(dir, "restore_rollback_journal.json")
            journalFile.writeText("{corrupted-json-without-end", Charsets.UTF_8)

            var rollbackInvoked = false
            val outcome = LocalBackupManager.recoverJournalFile(journalFile) {
                rollbackInvoked = true
            }
            assertFalse(rollbackInvoked)
            assertFalse(outcome.rolledBack)
            assertTrue("无法解析的回滚日志必须保留原件", outcome.preservedUnreadableJournal)
            assertNotNull(outcome.errorReason)
            assertTrue("原日志文件绝不能被静默删除", journalFile.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun outOfRangeStation101InLegacyBackupNormalizesToUnclassifiedAndRoundTrips() {
        val legacyJsonWith101 = """
            {
              "schemaVersion": 2,
              "stationRules": [
                {"stationNumber": 1, "displayName": "1号房", "keywords": ["1号房"]},
                {"stationNumber": 101, "displayName": "101号越界房", "keywords": ["101号"]}
              ],
              "excludedTokens": [],
              "preferences": {},
              "pickupItems": [
                {"code": "1-1-101", "stationNumber": 101, "rawMessage": "101号越界件", "source": "MANUAL"}
              ],
              "processedSources": []
            }
        """.trimIndent()

        val parsed = LocalBackupManager.parseStrict(legacyJsonWith101).getOrThrow()
        assertEquals(1, parsed.stationRules.size)
        assertEquals(0, parsed.pickupItems.single().stationNumber)
        assertEquals(2, parsed.normalizedOutOfRangeCount)

        // 即使内存中存在历史 101 号记录，serialize 导出后自身解析也能正常导回
        val exported = LocalBackupManager.serialize(
            settings = AppSettings(stationRules = listOf(StationRule(101, "101号房", listOf("101")))),
            items = listOf(PickupItemEntity(code = "2-2-202", stationNumber = 101, rawMessage = "越界件"))
        )
        val reParsed = LocalBackupManager.parseStrict(exported).getOrThrow()
        assertTrue(reParsed.stationRules.isEmpty())
        assertEquals(0, reParsed.pickupItems.single().stationNumber)
    }
}
