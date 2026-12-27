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
    fun migrationRegistryCoversV1ToV2NonDestructively() {
        val migrations = PickupDatabase.ALL_MIGRATIONS
        assertTrue(migrations.all { it.endVersion > it.startVersion })
        assertTrue(
            "必须注册非破坏性 MIGRATION_1_2",
            migrations.any { it.startVersion == 1 && it.endVersion == 2 }
        )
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
