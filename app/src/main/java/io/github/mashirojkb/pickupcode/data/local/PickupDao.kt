package io.github.mashirojkb.pickupcode.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PickupDao {

    @Query(
        """
        SELECT * FROM pickup_items
        ORDER BY created_at DESC, id DESC
        """
    )
    fun observeAllItems(): Flow<List<PickupItemEntity>>

    @Query(
        """
        SELECT * FROM pickup_items
        ORDER BY created_at DESC, id DESC
        """
    )
    suspend fun getAllItemsSnapshot(): List<PickupItemEntity>

    @Query(
        """
        SELECT * FROM pickup_items
        WHERE is_picked_up = 0
        ORDER BY created_at DESC, id DESC
        """
    )
    suspend fun getPendingItemsSnapshot(): List<PickupItemEntity>

    @Query(
        """
        SELECT * FROM pickup_items
        WHERE is_picked_up = 1
        ORDER BY created_at DESC, id DESC
        """
    )
    suspend fun getPickedUpItemsSnapshot(): List<PickupItemEntity>

    @Query("SELECT * FROM pickup_items WHERE id = :id LIMIT 1")
    suspend fun findById(id: Long): PickupItemEntity?

    @Query("SELECT * FROM pickup_items WHERE id IN (:ids)")
    suspend fun findByIds(ids: List<Long>): List<PickupItemEntity>

    @Query(
        """
        SELECT * FROM pickup_items
        WHERE source_fingerprint = :fingerprint
        LIMIT 1
        """
    )
    suspend fun findBySourceFingerprint(fingerprint: String): PickupItemEntity?

    @Query(
        """
        SELECT * FROM pickup_items
        WHERE normalized_code = :normalizedCode
          AND (created_at >= :sinceTimestamp OR (is_picked_up = 0 AND updated_at >= :sinceTimestamp))
        ORDER BY created_at DESC
        """
    )
    suspend fun findRecentByCode(normalizedCode: String, sinceTimestamp: Long): List<PickupItemEntity>

    @Query(
        """
        SELECT * FROM pickup_items
        WHERE normalized_code = :normalizedCode
          AND (
              (created_at BETWEEN :minTimestamp AND :maxTimestamp)
              OR (is_picked_up = 0 AND updated_at BETWEEN :minTimestamp AND :maxTimestamp)
          )
        ORDER BY created_at DESC
        """
    )
    suspend fun findByCodeInWindow(
        normalizedCode: String,
        minTimestamp: Long,
        maxTimestamp: Long
    ): List<PickupItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PickupItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PickupItemEntity>)

    @Update
    suspend fun update(item: PickupItemEntity)

    @Query(
        """
        UPDATE pickup_items
        SET is_picked_up = :isPickedUp,
            picked_up_at = :pickedUpAt,
            is_auto_archived = 0,
            updated_at = :updatedAt
        WHERE id IN (:ids)
        """
    )
    suspend fun updatePickedUpStatusBatch(
        ids: List<Long>,
        isPickedUp: Boolean,
        pickedUpAt: Long?,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query(
        """
        UPDATE pickup_items
        SET product_name = :productName,
            is_custom_remark = :isCustomRemark,
            updated_at = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateProductName(
        id: Long,
        productName: String,
        isCustomRemark: Boolean = true,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM pickup_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM pickup_items WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM pickup_items WHERE is_picked_up = 1")
    suspend fun deleteAllPickedUp(): Int

    @Query("DELETE FROM pickup_items")
    suspend fun deleteAllItems(): Int

    // ─── 轻量化来源防回流与签收去重墓碑表 ───────────────────────────────────────

    @Query("SELECT * FROM processed_sources WHERE fingerprint = :fingerprint LIMIT 1")
    suspend fun findProcessedSource(fingerprint: String): ProcessedSourceEntity?

    @Query("SELECT * FROM processed_sources")
    suspend fun getAllProcessedSourcesSnapshot(): List<ProcessedSourceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProcessedSource(source: ProcessedSourceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProcessedSources(sources: List<ProcessedSourceEntity>)

    @Query("DELETE FROM processed_sources WHERE fingerprint = :fingerprint")
    suspend fun deleteProcessedSourceByFingerprint(fingerprint: String): Int

    @Query("DELETE FROM processed_sources WHERE expires_at <= :nowMillis")
    suspend fun pruneExpiredProcessedSources(nowMillis: Long): Int

    @Query("DELETE FROM processed_sources")
    suspend fun deleteAllProcessedSources(): Int

    /**
     * 一次性旧数据补丁：将旧版遗留的 14 天短期 DISMISSED_PARCEL 墓碑延长为长期有效期，
     * 仅作用于 DISMISSED_PARCEL，保留签收去重类墓碑的 14 天过期策略。
     */
    @Query(
        """
        UPDATE processed_sources
        SET expires_at = :permanentExpiresAt
        WHERE kind = :kind AND expires_at < :permanentExpiresAt
        """
    )
    suspend fun extendDismissedParcelTombstonesToPermanent(
        kind: String,
        permanentExpiresAt: Long
    ): Int

    /**
     * 一次性旧数据补丁：按严苛三时间戳完全一致特征（SMS + 已取 + picked_up_at == created_at == updated_at）
     * 保守识别 v4.0.7 旧版历史扫描推定归档记录，避免重复升待取。
     */
    @Query(
        """
        UPDATE pickup_items
        SET is_auto_archived = 1
        WHERE source = :smsSource
          AND is_picked_up = 1
          AND is_auto_archived = 0
          AND picked_up_at IS NOT NULL
          AND created_at > 0
          AND picked_up_at = created_at
          AND updated_at = created_at
        """
    )
    suspend fun markLegacyAutoArchivedSmsItems(smsSource: String): Int
}
