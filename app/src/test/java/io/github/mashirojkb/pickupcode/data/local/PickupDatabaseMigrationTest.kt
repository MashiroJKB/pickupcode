package io.github.mashirojkb.pickupcode.data.local

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Room 数据库 Schema 导出与迁移契约单测：
 * 确保 app/schemas/ 下始终存在已导出的 v1 与 v2 Schema JSON，且 v2 索引覆盖高频去重查询。
 */
class PickupDatabaseMigrationTest {

    @Test
    fun exportedSchemaV1AndV2ExistAndMatchContract() {
        val schemaV1 = resolveSchemaFile("1.json")
        val rootV1 = JSONObject(schemaV1.readText(Charsets.UTF_8))
        assertEquals(1, rootV1.getJSONObject("database").getInt("version"))

        val schemaV2 = resolveSchemaFile("2.json")
        val rootV2 = JSONObject(schemaV2.readText(Charsets.UTF_8))
        val dbV2 = rootV2.getJSONObject("database")
        assertEquals(2, dbV2.getInt("version"))

        val entities = dbV2.getJSONArray("entities")
        assertEquals(2, entities.length())

        val entityByTable = (0 until entities.length())
            .map { entities.getJSONObject(it) }
            .associateBy { it.getString("tableName") }

        val pickupEntity = entityByTable["pickup_items"]
        assertTrue("缺少 pickup_items 表定义", pickupEntity != null)
        val fieldNames = mutableSetOf<String>()
        val fields = pickupEntity!!.getJSONArray("fields")
        for (i in 0 until fields.length()) {
            fieldNames.add(fields.getJSONObject(i).getString("columnName"))
        }
        val expectedColumns = setOf(
            "id", "code", "normalized_code", "station_number", "station_raw_name",
            "sub_location", "express_company", "product_name", "is_custom_remark",
            "raw_message", "source", "sender_or_package", "original_code",
            "source_fingerprint", "is_picked_up", "picked_up_at", "created_at", "updated_at"
        )
        assertTrue("缺少核心列: ${expectedColumns - fieldNames}", fieldNames.containsAll(expectedColumns))

        // 验证第 8 项高频去重索引已在 Schema v2 注册
        val indexNames = mutableSetOf<String>()
        val indices = pickupEntity.getJSONArray("indices")
        for (i in 0 until indices.length()) {
            indexNames.add(indices.getJSONObject(i).getString("name"))
        }
        assertTrue(
            "缺少 (normalized_code, created_at) 索引",
            "index_pickup_items_normalized_code_created_at" in indexNames
        )
        assertTrue(
            "缺少 source_fingerprint 索引",
            "index_pickup_items_source_fingerprint" in indexNames
        )

        val processedEntity = entityByTable["processed_sources"]
        assertTrue("缺少 processed_sources 墓碑表定义", processedEntity != null)
    }

    @Test
    fun migrationRegistryCoversV1ToV3NonDestructively() {
        val migrations = PickupDatabase.ALL_MIGRATIONS
        assertTrue(migrations.all { it.endVersion > it.startVersion })
        assertTrue(
            "必须注册非破坏性 MIGRATION_1_2",
            migrations.any { it.startVersion == 1 && it.endVersion == 2 }
        )
        assertTrue(
            "必须注册非破坏性 MIGRATION_2_3",
            migrations.any { it.startVersion == 2 && it.endVersion == 3 }
        )
    }

    @Test
    fun exportedSchemaV3ContainsIsAutoArchivedColumn() {
        val schemaV3 = resolveSchemaFile("3.json")
        val rootV3 = JSONObject(schemaV3.readText(Charsets.UTF_8))
        val dbV3 = rootV3.getJSONObject("database")
        assertEquals(3, dbV3.getInt("version"))

        val entities = dbV3.getJSONArray("entities")
        val pickupEntity = (0 until entities.length())
            .map { entities.getJSONObject(it) }
            .first { it.getString("tableName") == "pickup_items" }
        val fields = pickupEntity.getJSONArray("fields")
        val columnNames = (0 until fields.length())
            .map { fields.getJSONObject(it).getString("columnName") }
            .toSet()
        assertTrue("Schema v3 缺少 is_auto_archived 列", "is_auto_archived" in columnNames)
    }

    @Test
    fun legacyV1EditedRecordResolvesOriginalCodeAndHandlesMultiCodeSafely() {
        val ts = 1_760_000_000_000L
        // 场景 A：单信单码，v1 中用户已把 1-2-3045 改为 1-2-3046 -> 应还原 originalCode = 1-2-3045
        val singleSms = "【1号快递房】您的包裹已到，取件码1-2-3045，请及时取件"
        val resolvedSingle = PickupDatabase.resolveLegacyRecordsForV2(
            listOf(
                PickupDatabase.LegacyMigrationRow(
                    id = 1L,
                    code = "1-2-3046",
                    rawMessage = singleSms,
                    source = PickupItemEntity.SOURCE_SMS,
                    createdAt = ts
                )
            )
        ).single()
        assertEquals("1-2-3046", resolvedSingle.normalizedCode)
        assertEquals("1-2-3045", resolvedSingle.originalCode)
        assertEquals(
            ProcessedSourceEntity.computeParcelSourceFingerprint(singleSms, ts, "1-2-3045"),
            resolvedSingle.sourceFingerprint
        )

        // 场景 B：一信多码，其中一条未改、另一条被改码 -> 确定性 1:1 还原被改那条的原始码
        val multiSms = "【菜鸟驿站】您有2个包裹，取件码11-1-1001、11-1-1002，请凭码领取"
        val resolvedMulti = PickupDatabase.resolveLegacyRecordsForV2(
            listOf(
                PickupDatabase.LegacyMigrationRow(10L, "11-1-1001", multiSms, PickupItemEntity.SOURCE_SMS, ts),
                PickupDatabase.LegacyMigrationRow(11L, "11-1-9999", multiSms, PickupItemEntity.SOURCE_SMS, ts)
            )
        ).associateBy { it.id }
        assertEquals("11-1-1001", resolvedMulti[10L]!!.originalCode)
        assertEquals("11-1-1002", resolvedMulti[11L]!!.originalCode)
    }

    private fun resolveSchemaFile(fileName: String): File {
        val candidates = listOf(
            File("schemas/io.github.mashirojkb.pickupcode.data.local.PickupDatabase/$fileName"),
            File("app/schemas/io.github.mashirojkb.pickupcode.data.local.PickupDatabase/$fileName")
        )
        val schemaFile = candidates.firstOrNull { it.exists() }
        assertTrue(
            "Room Schema $fileName 未导出，请确认 ksp room.schemaLocation 与 exportSchema = true 配置生效",
            schemaFile != null
        )
        return schemaFile!!
    }
}
