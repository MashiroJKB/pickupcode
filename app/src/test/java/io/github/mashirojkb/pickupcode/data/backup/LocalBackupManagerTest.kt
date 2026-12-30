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
import org.junit.Assert.assertNotEquals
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

    @Test
    fun commitMarkerFailureRollsBackBothDatabaseAndSettings() = runBlocking {
        val dir = java.nio.file.Files.createTempDirectory("pickupcode_commit_fail_test").toFile()
        try {
            val journalFile = java.io.File(dir, "restore_rollback_journal.json")
            val oldJson = LocalBackupManager.serialize(
                settings = AppSettings(stationRules = listOf(StationRule(1, "旧驿站", listOf("旧")))),
                items = listOf(PickupItemEntity(code = "OLD-1", stationNumber = 1, rawMessage = "旧包裹"))
            )
            var dbState = "old-db"
            var prefsState = "old-prefs"

            // 模拟写库与写设置均成功，但写 COMMITTED 标记失败 -> Room 与 Settings 必须双双回滚到旧状态
            val err = runCatching {
                LocalBackupManager.executeRestoreWithRollback(
                    persistJournal = { LocalBackupManager.writeRestoreJournalAtomic(journalFile, oldJson) },
                    writeDatabase = { dbState = "new-db" },
                    writeSettings = { prefsState = "new-prefs" },
                    rollbackDatabase = { dbState = "old-db" },
                    rollbackSettings = { prefsState = "old-prefs" },
                    markJournalCommitted = { throw IllegalStateException("marker unwritable") },
                    clearJournal = { LocalBackupManager.clearRestoreJournalFiles(journalFile) }
                )
            }.exceptionOrNull()

            assertNotNull(err)
            assertEquals("old-db", dbState)
            assertEquals("old-prefs", prefsState)

            // 模拟回滚设置同时失败 -> 必须保留 PREPARING 日志供冷启动补偿且抛合并异常
            var dbState2 = "old-db"
            var prefsState2 = "old-prefs"
            val journal2 = java.io.File(dir, "restore_rollback_journal_2.json")
            val err2 = runCatching {
                LocalBackupManager.executeRestoreWithRollback(
                    persistJournal = { LocalBackupManager.writeRestoreJournalAtomic(journal2, oldJson) },
                    writeDatabase = { dbState2 = "new-db" },
                    writeSettings = { prefsState2 = "new-prefs" },
                    rollbackDatabase = { dbState2 = "old-db" },
                    rollbackSettings = { throw IllegalStateException("prefs rollback failed") },
                    markJournalCommitted = { throw IllegalStateException("marker unwritable") },
                    clearJournal = { LocalBackupManager.clearRestoreJournalFiles(journal2) }
                )
            }.exceptionOrNull()
            assertNotNull(err2)
            assertTrue(err2!!.message.orEmpty().contains("prefs rollback failed"))
            assertEquals(RestoreJournalStatus.PREPARING, LocalBackupManager.inspectRestoreJournalStatus(journal2))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun secondRestoreCannotDowngradePreviouslyCommittedJournalToPreparing() = runBlocking {
        val dir = java.nio.file.Files.createTempDirectory("pickupcode_second_restore_test").toFile()
        try {
            val journalFile = java.io.File(dir, "restore_rollback_journal.json")
            val oldJson = LocalBackupManager.serialize(
                settings = AppSettings(stationRules = listOf(StationRule(1, "第一次旧站", listOf("旧")))),
                items = listOf(PickupItemEntity(code = "FIRST-OLD", stationNumber = 1, rawMessage = "第一次旧件"))
            )
            val tx1 = LocalBackupManager.writeRestoreJournalAtomic(journalFile, oldJson)
            LocalBackupManager.markRestoreJournalCommittedAtomic(journalFile, tx1)
            assertEquals(RestoreJournalStatus.COMMITTED, LocalBackupManager.inspectRestoreJournalStatus(journalFile))

            // 模拟临时文件不可创建（占坑同名目录），第二次恢复尝试写新快照必须失败且绝不能让第一次已提交日志变成 PREPARING
            val blockingTmp = java.io.File(dir, "${journalFile.name}.tmp")
            assertTrue(blockingTmp.mkdirs())
            val secondErr = runCatching {
                LocalBackupManager.writeRestoreJournalAtomic(journalFile, oldJson)
            }.exceptionOrNull()
            assertNotNull(secondErr)
            assertNotEquals(RestoreJournalStatus.PREPARING, LocalBackupManager.inspectRestoreJournalStatus(journalFile))

            // 冷启动检查绝不能触发回滚第一次已提交的数据
            var rolledBack = false
            val outcome = LocalBackupManager.recoverJournalFile(journalFile) {
                rolledBack = true
            }
            assertFalse("第二次恢复失败绝不能复活第一次的旧快照", rolledBack)
            assertFalse(outcome.rolledBack)
            assertFalse(outcome.stillPreparing)
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun startupRecoveryFailureMarksStillPreparingToKeepWriteLock() = runBlocking {
        val dir = java.nio.file.Files.createTempDirectory("pickupcode_recovery_lock_test").toFile()
        try {
            val journalFile = java.io.File(dir, "restore_rollback_journal.json")
            val oldJson = LocalBackupManager.serialize(
                settings = AppSettings(),
                items = listOf(PickupItemEntity(code = "OLD-9", stationNumber = 1, rawMessage = "旧件"))
            )
            LocalBackupManager.writeRestoreJournalAtomic(journalFile, oldJson)
            assertEquals(RestoreJournalStatus.PREPARING, LocalBackupManager.inspectRestoreJournalStatus(journalFile))

            // 模拟回滚设置失败 -> 返回 stillPreparing = true 且磁盘保持 PREPARING，上层据此锁定新写入
            val outcome = LocalBackupManager.recoverJournalFile(journalFile) {
                throw IllegalStateException("simulated datastore write error")
            }
            assertFalse(outcome.rolledBack)
            assertTrue(outcome.stillPreparing)
            assertTrue(outcome.errorReason.orEmpty().contains("simulated datastore write error"))
            assertEquals(RestoreJournalStatus.PREPARING, LocalBackupManager.inspectRestoreJournalStatus(journalFile))
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun parseStrictRepairsNonEmptyLegacyV404FingerprintExtendsDismissedTtlAndInfersV407AutoArchive() {
        val now = System.currentTimeMillis()
        val ts = now - 10L * 24L * 60L * 60L * 1000L
        val rawSms = "【1号房】您的包裹已到1号房，取件码1-2-3045，请及时取件"
        val wrongV404Fp = ProcessedSourceEntity.computeParcelSourceFingerprint(rawSms, ts, "1-2-3046")
        val correctFp = ProcessedSourceEntity.computeParcelSourceFingerprint(rawSms, ts, "1-2-3045")
        val dismissedFp = "0123456789abcdef0123456789abcdef"
        val doneFp = "fedcba9876543210fedcba9876543210"
        val shortExpiresAt = now + 7L * 24L * 60L * 60L * 1000L

        val legacyV2Json = """
            {
              "schemaVersion": 2,
              "exportedAtMillis": $now,
              "stationRules": [],
              "excludedTokens": [],
              "preferences": {},
              "pickupItems": [
                {
                  "code": "1-2-3046",
                  "stationNumber": 1,
                  "rawMessage": "$rawSms",
                  "source": "SMS",
                  "originalCode": "1-2-3046",
                  "sourceFingerprint": "$wrongV404Fp",
                  "isPickedUp": false,
                  "createdAt": $ts,
                  "updatedAt": $ts
                },
                {
                  "code": "8-8-8080",
                  "stationNumber": 1,
                  "rawMessage": "【1号房】您的包裹已到1号房，取件码8-8-8080",
                  "source": "SMS",
                  "isPickedUp": true,
                  "pickedUpAt": $ts,
                  "createdAt": $ts,
                  "updatedAt": $ts
                },
                {
                  "code": "7-7-7070",
                  "stationNumber": 1,
                  "rawMessage": "【1号房】您的包裹已到1号房，取件码7-7-7070",
                  "source": "SMS",
                  "isPickedUp": true,
                  "isAutoArchived": false,
                  "pickedUpAt": $ts,
                  "createdAt": $ts,
                  "updatedAt": $ts
                }
              ],
              "processedSources": [
                {
                  "fingerprint": "$dismissedFp",
                  "kind": "DISMISSED_PARCEL",
                  "createdAt": $ts,
                  "expiresAt": $shortExpiresAt
                },
                {
                  "fingerprint": "$doneFp",
                  "kind": "DONE_SIGNAL",
                  "createdAt": $ts,
                  "expiresAt": $shortExpiresAt
                }
              ]
            }
        """.trimIndent()

        val parsed = LocalBackupManager.parseStrict(legacyV2Json).getOrThrow()

        // 1. 非空但错算的 v4.0.4 originalCode / sourceFingerprint 被保守修正，展示码 1-2-3046 保留
        val edited = parsed.pickupItems[0]
        assertEquals("1-2-3046", edited.code)
        assertEquals("1-2-3045", edited.originalCode)
        assertEquals(correctFp, edited.sourceFingerprint)

        // 2. 缺 isAutoArchived 且三时间戳相等的 v4.0.7 SMS 已取件被保守识别为自动归档；显式 false 保持 false
        assertTrue(parsed.pickupItems[1].isAutoArchived)
        assertFalse(parsed.pickupItems[2].isAutoArchived)

        // 3. DISMISSED_PARCEL 自动延长为长期有效，DONE_SIGNAL 保留原短期过期
        val srcMap = parsed.processedSources.associateBy { it.fingerprint }
        assertEquals(ProcessedSourceEntity.DISMISSED_PARCEL_PERMANENT_EXPIRES_AT, srcMap[dismissedFp]!!.expiresAt)
        assertEquals(shortExpiresAt, srcMap[doneFp]!!.expiresAt)
    }

    @Test
    fun `planMergeRestore deduplicates items preserves custom remarks reconciles status and avoids conflicting tombstones`() {
        val now = 1_790_000_000_000L
        val existingPending = PickupItemEntity(
            id = 10L,
            code = "1-2-3045",
            normalizedCode = "1-2-3045",
            stationNumber = 0,
            productName = "猫粮",
            isCustomRemark = true,
            rawMessage = "【1号房】取件码1-2-3045",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = "fp_existing_1",
            isPickedUp = false,
            createdAt = now - 3_600_000L,
            updatedAt = now - 3_000_000L
        )
        val existingAutoArchive = PickupItemEntity(
            id = 11L,
            code = "2-3-4056",
            normalizedCode = "2-3-4056",
            stationNumber = 2,
            rawMessage = "【2号房】取件码2-3-4056",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = "fp_auto_archive",
            isPickedUp = true,
            pickedUpAt = now - 5_000_000L,
            isAutoArchived = true,
            createdAt = now - 5_000_000L,
            updatedAt = now - 5_000_000L
        )
        val backupUpdated1 = existingPending.copy(
            id = 0L,
            stationNumber = 3,
            productName = "自动抓取商品",
            isCustomRemark = false,
            isPickedUp = true,
            pickedUpAt = now - 1_000_000L,
            isAutoArchived = false,
            updatedAt = now - 1_000_000L
        )
        val backupPendingForArchive = existingAutoArchive.copy(
            id = 0L,
            isPickedUp = false,
            pickedUpAt = null,
            isAutoArchived = false,
            updatedAt = now - 500_000L
        )
        val backupBrandNew = PickupItemEntity(
            id = 0L,
            code = "9-9-9099",
            normalizedCode = "9-9-9099",
            stationNumber = 1,
            rawMessage = "【1号房】取件码9-9-9099",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = "fp_new_item",
            isPickedUp = false,
            createdAt = now - 2_000_000L,
            updatedAt = now - 2_000_000L
        )
        val conflictingDismissed = ProcessedSourceEntity(
            fingerprint = "fp_new_item",
            kind = ProcessedSourceEntity.KIND_DISMISSED_PARCEL,
            createdAt = now - 2_000_000L,
            expiresAt = ProcessedSourceEntity.DISMISSED_PARCEL_PERMANENT_EXPIRES_AT
        )
        val validDismissed = ProcessedSourceEntity(
            fingerprint = "fp_deleted_elsewhere",
            kind = ProcessedSourceEntity.KIND_DISMISSED_PARCEL,
            createdAt = now - 2_000_000L,
            expiresAt = ProcessedSourceEntity.DISMISSED_PARCEL_PERMANENT_EXPIRES_AT
        )
        val payload = LocalBackupPayload(
            schemaVersion = LocalBackupManager.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = now,
            stationRules = SettingsDataStore.defaultStationRules(3),
            excludedTokens = emptyList(),
            preferences = LocalBackupPreferences(
                remarkPresets = listOf("生鲜", "猫粮"),
                hasExplicitRemarkPresets = true
            ),
            pickupItems = listOf(backupUpdated1, backupPendingForArchive, backupBrandNew),
            processedSources = listOf(conflictingDismissed, validDismissed),
            hasProcessedSources = true
        )

        val plan = LocalBackupManager.planMergeRestore(
            currentItems = listOf(existingPending, existingAutoArchive),
            currentSources = emptyList(),
            payload = payload,
            nowMillis = now
        )

        // 1. 仅新增 1 条全新记录
        assertEquals(1, plan.itemsToInsert.size)
        assertEquals("9-9-9099", plan.itemsToInsert.single().code)

        // 2. 两条既有记录均得到合理合并更新：
        // - id=10：补齐站点 3、采用人工已取状态，但绝不覆盖用户手工填写的「猫粮」备注
        // - id=11：推定自动归档遇到待取记录时恢复为待取
        val updatedMap = plan.itemsToUpdate.associateBy { it.id }
        val merged10 = updatedMap[10L]!!
        assertEquals(3, merged10.stationNumber)
        assertEquals("猫粮", merged10.productName)
        assertTrue(merged10.isCustomRemark)
        assertTrue(merged10.isPickedUp)

        val merged11 = updatedMap[11L]!!
        assertFalse(merged11.isPickedUp)
        assertFalse(merged11.isAutoArchived)

        // 3. 过滤掉与新合入活跃包裹冲突的 DISMISSED 墓碑，仅保留有效墓碑
        assertEquals(listOf("fp_deleted_elsewhere"), plan.sourcesToUpsert.map { it.fingerprint })

        // 4. remarkPresets 随备份 JSON 完整往返保留
        val serialized = LocalBackupManager.serialize(
            settings = AppSettings(remarkPresets = listOf("生鲜", "猫粮")),
            items = emptyList(),
            exportedAtMillis = now
        )
        val reparsed = LocalBackupManager.parseStrict(serialized).getOrThrow()
        assertTrue(reparsed.preferences.hasExplicitRemarkPresets)
        assertEquals(listOf("生鲜", "猫粮"), reparsed.preferences.remarkPresets)
    }

    @Test
    fun planMergeRestoreClearsLocalDismissedTombstonesConflictingWithMergedItems() {
        val now = 1_790_000_000_000L
        val deletedFp = "fp_deleted_locally_then_restored"
        val unrelatedFp = "fp_still_deleted_unrelated"
        val localSources = listOf(
            ProcessedSourceEntity(
                fingerprint = deletedFp,
                kind = ProcessedSourceEntity.KIND_DISMISSED_PARCEL,
                createdAt = now - 3_600_000L,
                expiresAt = ProcessedSourceEntity.DISMISSED_PARCEL_PERMANENT_EXPIRES_AT
            ),
            ProcessedSourceEntity(
                fingerprint = unrelatedFp,
                kind = ProcessedSourceEntity.KIND_DISMISSED_PARCEL,
                createdAt = now - 3_600_000L,
                expiresAt = ProcessedSourceEntity.DISMISSED_PARCEL_PERMANENT_EXPIRES_AT
            )
        )
        val restoredItem = PickupItemEntity(
            code = "5-6-7890",
            stationNumber = 1,
            rawMessage = "【1号房】取件码5-6-7890",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = deletedFp,
            createdAt = now - 3_600_000L
        )
        val payload = LocalBackupPayload(
            schemaVersion = LocalBackupManager.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = now,
            stationRules = emptyList(),
            excludedTokens = emptyList(),
            preferences = LocalBackupPreferences(),
            pickupItems = listOf(restoredItem),
            processedSources = emptyList(),
            hasProcessedSources = true
        )

        val plan = LocalBackupManager.planMergeRestore(
            currentItems = emptyList(),
            currentSources = localSources,
            payload = payload,
            nowMillis = now
        )
        assertEquals(1, plan.itemsToInsert.size)
        assertEquals(listOf(deletedFp), plan.dismissedFingerprintsToDelete)
        assertTrue(plan.sourcesToUpsert.none { it.fingerprint == deletedFp })
    }

    @Test
    fun resolveRulesForBackupRestorePreservesReferencedStationsAndAvoidsDuplicateNames() {
        val currentRules = listOf(
            StationRule(1, "1号驿站", listOf("1号驿站")),
            StationRule(9, "北门9号房", listOf("北门9号房", "北门"))
        )
        val backupRules = listOf(
            StationRule(1, "1号驿站", listOf("1号驿站")),
            StationRule(2, "南门2号房", listOf("南门2号房")),
            StationRule(3, "北门9号房", listOf("北门"))
        )

        val resolved = SettingsDataStore.resolveRulesForBackupRestore(
            backupRules = backupRules.take(2),
            currentRules = currentRules,
            preserveReferencedStationNumbers = setOf(1, 9)
        )
        assertEquals(setOf(1, 2, 9), resolved.map { it.stationNumber }.toSet())

        val missing = SettingsDataStore.resolveMissingRulesForMerge(currentRules, backupRules)
        assertEquals(listOf(2), missing.map { it.stationNumber })
    }

    @Test
    fun planMergeRestoreProtectsLocalCustomRemarkAdoptsNewerManualCodeEditAndGuardsZeroCreatedAt() {
        val now = 1_790_000_000_000L
        val fp = "fp_same_source_edit_test_12345678"
        val localItem = PickupItemEntity(
            id = 42L,
            code = "1-2-3045",
            normalizedCode = "1-2-3045",
            originalCode = "1-2-3045",
            stationNumber = 1,
            productName = "牛奶",
            isCustomRemark = true,
            rawMessage = "【1号房】取件码1-2-3045",
            source = PickupItemEntity.SOURCE_SMS,
            sourceFingerprint = fp,
            createdAt = now - 86_400_000L,
            updatedAt = now - 60_000L
        )
        val backupEdited = localItem.copy(
            id = 0L,
            code = "1-2-3046",
            normalizedCode = "1-2-3046",
            productName = "饼干",
            isCustomRemark = true,
            createdAt = 0L,
            updatedAt = now
        )
        val payload = LocalBackupPayload(
            schemaVersion = LocalBackupManager.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = now,
            stationRules = emptyList(),
            excludedTokens = emptyList(),
            preferences = LocalBackupPreferences(),
            pickupItems = listOf(backupEdited),
            processedSources = emptyList(),
            hasProcessedSources = true
        )

        val plan = LocalBackupManager.planMergeRestore(
            currentItems = listOf(localItem),
            currentSources = emptyList(),
            payload = payload,
            nowMillis = now
        )
        val updated = plan.itemsToUpdate.single()
        assertEquals("两边都有人工备注时必须保护本机备注不被覆盖", "牛奶", updated.productName)
        assertEquals("同来源且本机未改码时应保留备份较新的手动改码", "1-2-3046", updated.code)
        assertEquals("1-2-3046", updated.normalizedCode)
        assertEquals("createdAt == 0L 不得把有效创建时间拉回 1970 年", localItem.createdAt, updated.createdAt)
    }

    @Test
    fun planMergeRestoreHandlesLargeBackupInLinearTime() {
        val now = 1_790_000_000_000L
        val uniqueItems = (1..5000).map { i ->
            val code = "A-${i / 100}-${1000 + i}"
            PickupItemEntity(
                code = code,
                normalizedCode = code,
                stationNumber = (i % 5) + 1,
                rawMessage = "sms $i",
                source = PickupItemEntity.SOURCE_SMS,
                originalCode = code,
                sourceFingerprint = "fp_unique_${i.toString().padStart(20, '0')}",
                createdAt = now - i * 1_000L
            )
        }
        val payload = LocalBackupPayload(
            schemaVersion = LocalBackupManager.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = now,
            stationRules = emptyList(),
            excludedTokens = emptyList(),
            preferences = LocalBackupPreferences(),
            pickupItems = uniqueItems,
            processedSources = emptyList(),
            hasProcessedSources = true
        )
        val startMs = System.currentTimeMillis()
        val plan = LocalBackupManager.planMergeRestore(emptyList(), emptyList(), payload, nowMillis = now)
        val elapsedMs = System.currentTimeMillis() - startMs
        assertEquals(5000, plan.itemsToInsert.size)
        assertTrue("索引化合并 5000 条记录应远快于 O(N^2)，实际耗时 ${elapsedMs}ms", elapsedMs < 2000L)
    }
}
