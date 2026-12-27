package io.github.mashirojkb.pickupcode.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor

@Database(
    entities = [PickupItemEntity::class, ProcessedSourceEntity::class],
    version = 2,
    exportSchema = true
)
abstract class PickupDatabase : RoomDatabase() {

    abstract fun pickupDao(): PickupDao

    companion object {
        private const val DATABASE_NAME = "pickup_code_local.db"

        /**
         * 非破坏性迁移 v1 -> v2：
         * 1. 新增 normalized_code、sub_location、original_code、source_fingerprint 四列；
         * 2. 回填历史记录的规范化取件码、剥离旧 [SUB_LOC:...] 到独立 sub_location 列、并计算短信/通知来源指纹；
         * 3. 创建 (normalized_code, created_at) 与 (source_fingerprint) 索引消除高频全表扫描；
         * 4. 创建轻量化 processed_sources 墓碑表（不存短信原文），防止删历史或重复签收通知回流误操作。
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `pickup_items` ADD COLUMN `normalized_code` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `pickup_items` ADD COLUMN `sub_location` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `pickup_items` ADD COLUMN `original_code` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `pickup_items` ADD COLUMN `source_fingerprint` TEXT NOT NULL DEFAULT ''")

                val cursor = db.query(
                    "SELECT `id`, `code`, `raw_message`, `source`, `created_at` FROM `pickup_items`"
                )
                cursor.use { c ->
                    while (c.moveToNext()) {
                        val id = c.getLong(0)
                        val code = c.getString(1).orEmpty()
                        val rawMessage = c.getString(2).orEmpty()
                        val source = c.getString(3).orEmpty()
                        val createdAt = c.getLong(4)

                        val normalizedCode = ProcessedSourceEntity.normalizeCode(code)
                        val extractedSubLoc = SubLocationExtractor.extractManualSubLocation(rawMessage)
                        val cleanRawMessage = if (extractedSubLoc.isNotEmpty()) {
                            SubLocationExtractor.stripManualSubLocationTag(rawMessage)
                        } else {
                            rawMessage
                        }
                        val fingerprint = if (
                            source == PickupItemEntity.SOURCE_SMS ||
                            source == PickupItemEntity.SOURCE_NOTIFICATION
                        ) {
                            ProcessedSourceEntity.computeParcelSourceFingerprint(
                                rawMessage = cleanRawMessage,
                                createdAt = createdAt,
                                originalCode = normalizedCode
                            )
                        } else {
                            ""
                        }

                        db.execSQL(
                            """
                            UPDATE `pickup_items`
                            SET `normalized_code` = ?,
                                `sub_location` = ?,
                                `raw_message` = ?,
                                `original_code` = ?,
                                `source_fingerprint` = ?
                            WHERE `id` = ?
                            """.trimIndent(),
                            arrayOf<Any>(
                                normalizedCode,
                                extractedSubLoc,
                                cleanRawMessage,
                                normalizedCode,
                                fingerprint,
                                id
                            )
                        )
                    }
                }

                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_pickup_items_normalized_code_created_at` ON `pickup_items` (`normalized_code`, `created_at`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_pickup_items_source_fingerprint` ON `pickup_items` (`source_fingerprint`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `processed_sources` (
                        `fingerprint` TEXT NOT NULL,
                        `kind` TEXT NOT NULL,
                        `created_at` INTEGER NOT NULL,
                        `expires_at` INTEGER NOT NULL,
                        PRIMARY KEY(`fingerprint`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_processed_sources_expires_at` ON `processed_sources` (`expires_at`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_processed_sources_kind_expires_at` ON `processed_sources` (`kind`, `expires_at`)"
                )
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2)

        @Volatile
        private var instance: PickupDatabase? = null

        fun getInstance(context: Context): PickupDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    PickupDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
