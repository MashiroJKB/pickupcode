package io.github.mashirojkb.pickupcode.data.local

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Room 数据库 Schema 导出与迁移契约单测：
 * 确保 app/schemas/ 下始终存在已导出的版本 Schema JSON，防止字段误删或破坏性迁移回退。
 */
class PickupDatabaseMigrationTest {

    @Test
    fun exportedSchemaV1ExistsAndMatchesPickupItemsContract() {
        val candidates = listOf(
            File("schemas/io.github.mashirojkb.pickupcode.data.local.PickupDatabase/1.json"),
            File("app/schemas/io.github.mashirojkb.pickupcode.data.local.PickupDatabase/1.json")
        )
        val schemaFile = candidates.firstOrNull { it.exists() }
        assertTrue(
            "Room Schema 1.json 未导出，请确认 ksp room.schemaLocation 与 exportSchema = true 配置生效",
            schemaFile != null
        )

        val root = JSONObject(schemaFile!!.readText(Charsets.UTF_8))
        val db = root.getJSONObject("database")
        assertEquals(1, db.getInt("version"))

        val entities = db.getJSONArray("entities")
        assertEquals(1, entities.length())
        val pickupEntity = entities.getJSONObject(0)
        assertEquals("pickup_items", pickupEntity.getString("tableName"))

        val fieldNames = mutableSetOf<String>()
        val fields = pickupEntity.getJSONArray("fields")
        for (i in 0 until fields.length()) {
            fieldNames.add(fields.getJSONObject(i).getString("columnName"))
        }
        val expectedColumns = setOf(
            "id", "code", "station_number", "station_raw_name", "express_company",
            "product_name", "is_custom_remark", "raw_message", "source",
            "sender_or_package", "is_picked_up", "picked_up_at", "created_at", "updated_at"
        )
        assertTrue("缺少核心列: ${expectedColumns - fieldNames}", fieldNames.containsAll(expectedColumns))
    }

    @Test
    fun migrationRegistryIsNonDestructive() {
        // 确保 Migration 注册表存在且无异常，后续升版本时按序追加 Migration(from, to)
        val migrations = PickupDatabase.ALL_MIGRATIONS
        assertTrue(migrations.all { it.endVersion > it.startVersion })
    }
}
