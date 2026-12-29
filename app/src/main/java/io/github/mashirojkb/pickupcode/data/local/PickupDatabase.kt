package io.github.mashirojkb.pickupcode.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.mashirojkb.pickupcode.data.parser.PickupMessageParser
import io.github.mashirojkb.pickupcode.data.parser.SubLocationExtractor

@Database(
    entities = [PickupItemEntity::class, ProcessedSourceEntity::class],
    version = 3,
    exportSchema = true
)
abstract class PickupDatabase : RoomDatabase() {

    abstract fun pickupDao(): PickupDao

    internal data class LegacyMigrationRow(
        val id: Long,
        val code: String,
        val rawMessage: String,
        val source: String,
        val createdAt: Long
    )

    internal data class LegacyMigrationResolved(
        val id: Long,
        val normalizedCode: String,
        val subLocation: String,
        val cleanRawMessage: String,
        val originalCode: String,
        val sourceFingerprint: String
    )

    internal data class LegacyV404FingerprintRow(
        val id: Long,
        val code: String,
        val normalizedCode: String,
        val rawMessage: String,
        val source: String,
        val createdAt: Long,
        val originalCode: String,
        val sourceFingerprint: String
    )

    internal data class LegacyV404FingerprintRepair(
        val id: Long,
        val normalizedCode: String,
        val originalCode: String,
        val sourceFingerprint: String
    )

    companion object {
        private const val DATABASE_NAME = "pickup_code_local.db"

        /**
         * 数据库迁移与旧版 JSON 导入共用的保守 v4.0.4 错算原始码/指纹修复器：
         * - 仅检查 SMS / NOTIFICATION 自动来源记录；
         * - 仅在能确认旧记录未正确还原原始码（originalCode 为空或等于当前展示码，且指纹为空或等于按展示码错算的旧指纹），
         *   同时从原文能唯一确定性解析出原始码时才修正 originalCode 与 sourceFingerprint；
         * - 绝不修改用户的展示 code，也绝不对多码歧义记录胡乱猜测。
         */
        internal fun resolveLegacyV404FingerprintRepairs(
            rows: List<LegacyV404FingerprintRow>
        ): Map<Long, LegacyV404FingerprintRepair> {
            val autoRows = rows.filter {
                it.source == PickupItemEntity.SOURCE_SMS || it.source == PickupItemEntity.SOURCE_NOTIFICATION
            }
            if (autoRows.isEmpty()) return emptyMap()

            val resolvedById = resolveLegacyRecordsForV2(
                autoRows.map {
                    LegacyMigrationRow(
                        id = it.id,
                        code = it.code,
                        rawMessage = it.rawMessage,
                        source = it.source,
                        createdAt = it.createdAt
                    )
                }
            ).associateBy { it.id }

            val repairs = LinkedHashMap<Long, LegacyV404FingerprintRepair>()
            for (row in autoRows) {
                val resolved = resolvedById[row.id] ?: continue
                val currentNorm = row.normalizedCode.ifEmpty { ProcessedSourceEntity.normalizeCode(row.code) }
                val looksLikeLegacyV404Row =
                    row.originalCode.isEmpty() || row.originalCode == currentNorm
                val needsOriginalFix = looksLikeLegacyV404Row &&
                    resolved.originalCode.isNotEmpty() &&
                    resolved.originalCode != row.originalCode
                val expectedFpForCurrentOriginal = ProcessedSourceEntity.computeParcelSourceFingerprint(
                    rawMessage = resolved.cleanRawMessage,
                    createdAt = row.createdAt,
                    originalCode = row.originalCode.ifEmpty { currentNorm }
                )
                val needsFingerprintFix = row.sourceFingerprint.isEmpty() ||
                    (looksLikeLegacyV404Row &&
                        resolved.sourceFingerprint.isNotEmpty() &&
                        row.sourceFingerprint == expectedFpForCurrentOriginal &&
                        resolved.sourceFingerprint != row.sourceFingerprint)

                if (needsOriginalFix || needsFingerprintFix) {
                    val newOrig = if (needsOriginalFix) resolved.originalCode else row.originalCode.ifEmpty { currentNorm }
                    val newFp = if (needsOriginalFix) {
                        resolved.sourceFingerprint
                    } else {
                        ProcessedSourceEntity.computeParcelSourceFingerprint(
                            rawMessage = resolved.cleanRawMessage,
                            createdAt = row.createdAt,
                            originalCode = newOrig
                        )
                    }
                    repairs[row.id] = LegacyV404FingerprintRepair(
                        id = row.id,
                        normalizedCode = currentNorm,
                        originalCode = newOrig,
                        sourceFingerprint = newFp
                    )
                }
            }
            return repairs
        }

        /**
         * v1 升级 v2 与旧版 JSON 备份导入共用的原始取件码与来源指纹兼容还原器：
         * - 若用户已在 v1 中修改过取件码，从短信/通知原文能唯一解析出原始码时还原 originalCode；
         * - 同一条多码短信按 (cleanRawMessage, createdAt) 分组做确定性 1:1 剩余匹配，无法唯一对应时绝不猜测。
         */
        internal fun resolveLegacyRecordsForV2(rows: List<LegacyMigrationRow>): List<LegacyMigrationResolved> {
            if (rows.isEmpty()) return emptyList()

            data class PreRow(
                val row: LegacyMigrationRow,
                val normalizedCode: String,
                val subLocation: String,
                val cleanRawMessage: String,
                val isAutoSource: Boolean
            )

            val preRows = rows.map { r ->
                val normCode = ProcessedSourceEntity.normalizeCode(r.code)
                val extractedSubLoc = SubLocationExtractor.extractManualSubLocation(r.rawMessage)
                val cleanRaw = if (extractedSubLoc.isNotEmpty()) {
                    SubLocationExtractor.stripManualSubLocationTag(r.rawMessage)
                } else {
                    r.rawMessage
                }
                val isAuto = r.source == PickupItemEntity.SOURCE_SMS ||
                    r.source == PickupItemEntity.SOURCE_NOTIFICATION
                PreRow(r, normCode, extractedSubLoc, cleanRaw, isAuto)
            }

            // 按 (cleanRawMessage, createdAt) 分组，支持一信多码精确配对，避免对多码短信误配
            val originalCodeById = HashMap<Long, String>(preRows.size)
            val autoGroups = preRows
                .filter { it.isAutoSource && it.cleanRawMessage.isNotBlank() }
                .groupBy { it.cleanRawMessage to it.row.createdAt }

            for ((groupKey, groupRows) in autoGroups) {
                val rawText = groupKey.first
                val parsedCodes = runCatching {
                    PickupMessageParser.parse(rawText = rawText, stationRules = emptyList())
                        .map { ProcessedSourceEntity.normalizeCode(it.code) }
                        .filter { it.isNotEmpty() }
                        .distinct()
                }.getOrDefault(emptyList())

                if (parsedCodes.isEmpty()) {
                    groupRows.forEach { originalCodeById[it.row.id] = it.normalizedCode }
                    continue
                }

                if (parsedCodes.size == 1 && groupRows.size == 1) {
                    // 单信单码：即便用户在 v1 改过展示码，也用原文唯一解析出的原始码还原 originalCode
                    originalCodeById[groupRows.first().row.id] = parsedCodes.first()
                    continue
                }

                val remainingCodes = parsedCodes.toMutableList()
                val unmatchedRows = mutableListOf<PreRow>()
                for (entry in groupRows) {
                    if (remainingCodes.remove(entry.normalizedCode)) {
                        originalCodeById[entry.row.id] = entry.normalizedCode
                    } else {
                        unmatchedRows.add(entry)
                    }
                }
                if (unmatchedRows.size == 1 && remainingCodes.size == 1) {
                    // 一信多码中仅剩 1 条被改码的记录与 1 个未配对原始码，确定性 1:1 配对
                    originalCodeById[unmatchedRows.first().row.id] = remainingCodes.first()
                } else {
                    // 无法唯一对应时绝不猜测，回退保留当前规范码
                    unmatchedRows.forEach { originalCodeById[it.row.id] = it.normalizedCode }
                }
            }

            return preRows.map { entry ->
                val resolvedOriginal = originalCodeById[entry.row.id] ?: entry.normalizedCode
                val fingerprint = if (entry.isAutoSource) {
                    ProcessedSourceEntity.computeParcelSourceFingerprint(
                        rawMessage = entry.cleanRawMessage,
                        createdAt = entry.row.createdAt,
                        originalCode = resolvedOriginal
                    )
                } else {
                    ""
                }
                LegacyMigrationResolved(
                    id = entry.row.id,
                    normalizedCode = entry.normalizedCode,
                    subLocation = entry.subLocation,
                    cleanRawMessage = entry.cleanRawMessage,
                    originalCode = resolvedOriginal,
                    sourceFingerprint = fingerprint
                )
            }
        }

        /**
         * 非破坏性迁移 v1 -> v2：
         * 1. 新增 normalized_code、sub_location、original_code、source_fingerprint 四列；
         * 2. 回填历史记录的规范化取件码、剥离旧 [SUB_LOC:...] 到独立 sub_location 列、并按原文安全还原 original_code 与来源指纹；
         * 3. 创建 (normalized_code, created_at) 与 (source_fingerprint) 索引消除高频全表扫描；
         * 4. 创建轻量化 processed_sources 墓碑表（不存短信原文），防止删历史或重复签收通知回流误操作。
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `pickup_items` ADD COLUMN `normalized_code` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `pickup_items` ADD COLUMN `sub_location` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `pickup_items` ADD COLUMN `original_code` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `pickup_items` ADD COLUMN `source_fingerprint` TEXT NOT NULL DEFAULT ''")

                val legacyRows = mutableListOf<LegacyMigrationRow>()
                val cursor = db.query(
                    "SELECT `id`, `code`, `raw_message`, `source`, `created_at` FROM `pickup_items`"
                )
                cursor.use { c ->
                    while (c.moveToNext()) {
                        legacyRows.add(
                            LegacyMigrationRow(
                                id = c.getLong(0),
                                code = c.getString(1).orEmpty(),
                                rawMessage = c.getString(2).orEmpty(),
                                source = c.getString(3).orEmpty(),
                                createdAt = c.getLong(4)
                            )
                        )
                    }
                }

                for (resolved in resolveLegacyRecordsForV2(legacyRows)) {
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
                            resolved.normalizedCode,
                            resolved.subLocation,
                            resolved.cleanRawMessage,
                            resolved.originalCode,
                            resolved.sourceFingerprint,
                            resolved.id
                        )
                    )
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

        /**
         * 非破坏性迁移 v2 -> v3：
         * 1. 新增 is_auto_archived 列，精准区分全量历史扫描的推定归档与用户真实核销；
         * 2. 补救 v4.0.4 已升级用户可能残留的旧算法错误 original_code / source_fingerprint
         *    （仅在确认旧记录未正确还原原始码且原文能唯一解析时修正，绝不改动用户修改后的展示码）；
         * 3. 将历史遗留的越界快递房编号（< 0 或 > 100，例如旧版 101 号）统一归一化为 0（待分类）。
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `pickup_items` ADD COLUMN `is_auto_archived` INTEGER NOT NULL DEFAULT 0")

                // 归一化历史遗留的越界站号（< 0 或 > 100 -> 0 待分类）
                db.execSQL("UPDATE `pickup_items` SET `station_number` = 0 WHERE `station_number` < 0 OR `station_number` > 100")

                val existingRows = mutableListOf<LegacyV404FingerprintRow>()
                val cursor = db.query(
                    """
                    SELECT `id`, `code`, `normalized_code`, `raw_message`, `source`, `created_at`, `original_code`, `source_fingerprint`
                    FROM `pickup_items`
                    WHERE `source` IN ('SMS', 'NOTIFICATION')
                    """.trimIndent()
                )
                cursor.use { c ->
                    while (c.moveToNext()) {
                        existingRows.add(
                            LegacyV404FingerprintRow(
                                id = c.getLong(0),
                                code = c.getString(1).orEmpty(),
                                normalizedCode = c.getString(2).orEmpty(),
                                rawMessage = c.getString(3).orEmpty(),
                                source = c.getString(4).orEmpty(),
                                createdAt = c.getLong(5),
                                originalCode = c.getString(6).orEmpty(),
                                sourceFingerprint = c.getString(7).orEmpty()
                            )
                        )
                    }
                }

                for (repair in resolveLegacyV404FingerprintRepairs(existingRows).values) {
                    db.execSQL(
                        """
                        UPDATE `pickup_items`
                        SET `normalized_code` = ?,
                            `original_code` = ?,
                            `source_fingerprint` = ?
                        WHERE `id` = ?
                        """.trimIndent(),
                        arrayOf<Any>(repair.normalizedCode, repair.originalCode, repair.sourceFingerprint, repair.id)
                    )
                }
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_2, MIGRATION_2_3)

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
