package com.nexcall.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PhoneNumberDao {
    @Query("SELECT * FROM phone_numbers WHERE normalizedNumber = :normalized LIMIT 1")
    suspend fun getByNumber(normalized: String): PhoneNumberEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: PhoneNumberEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<PhoneNumberEntity>)

    @Query("DELETE FROM phone_numbers WHERE updatedAt < :olderThan")
    suspend fun pruneOld(olderThan: Long)

    @Query("DELETE FROM phone_numbers")
    suspend fun clearAll()
}

@Dao
interface PhoneReportDao {
    @Query("SELECT * FROM phone_reports WHERE normalizedNumber = :normalized AND status != 'CANCELLED' ORDER BY createdAt DESC")
    suspend fun getByNumber(normalized: String): List<PhoneReportEntity>

    @Query("SELECT * FROM phone_reports WHERE isOwnReport = 1 ORDER BY createdAt DESC")
    fun observeOwnReports(): Flow<List<PhoneReportEntity>>

    @Query("SELECT COUNT(*) FROM phone_reports WHERE status != 'CANCELLED'")
    fun observeTotalReportsCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(report: PhoneReportEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(reports: List<PhoneReportEntity>)

    @Query("UPDATE phone_reports SET status = 'CANCELLED', updatedAt = :now WHERE id = :reportId")
    suspend fun cancelReport(reportId: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE phone_reports SET syncStatus = :syncStatus, updatedAt = :now WHERE id = :reportId")
    suspend fun updateSyncStatus(reportId: String, syncStatus: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM phone_reports WHERE isOwnReport = 0")
    suspend fun clearCachedExternalReports()
}

@Dao
interface CallHistoryDao {
    @Query("SELECT * FROM call_history ORDER BY timestamp DESC LIMIT 200")
    fun observeAll(): Flow<List<CallHistoryEntity>>

    @Query("SELECT COUNT(*) FROM call_history")
    fun observeIdentifiedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM call_history WHERE riskScore >= 40 OR screeningAction IN ('WARNED','SILENCED','BLOCKED')")
    fun observeSuspiciousCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM call_history WHERE screeningAction = 'BLOCKED'")
    fun observeBlockedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CallHistoryEntity): Long

    @Query("DELETE FROM call_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM call_history")
    suspend fun clearAll()
}

@Dao
interface BlockedNumberDao {
    @Query("SELECT * FROM blocked_numbers ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BlockedNumberEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM blocked_numbers WHERE normalizedNumber = :normalized)")
    suspend fun isBlocked(normalized: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BlockedNumberEntity)

    @Query("DELETE FROM blocked_numbers WHERE normalizedNumber = :normalized")
    suspend fun delete(normalized: String)
}

@Dao
interface TrustedNumberDao {
    @Query("SELECT * FROM trusted_numbers ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<TrustedNumberEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM trusted_numbers WHERE normalizedNumber = :normalized)")
    suspend fun isTrusted(normalized: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: TrustedNumberEntity)

    @Query("DELETE FROM trusted_numbers WHERE normalizedNumber = :normalized")
    suspend fun delete(normalized: String)
}

@Dao
interface BusinessDao {
    @Query("SELECT * FROM businesses ORDER BY CASE WHEN verificationStatus = 'VERIFIED' THEN 0 ELSE 1 END, tradeName ASC")
    fun observeAll(): Flow<List<BusinessEntity>>

    @Query("SELECT * FROM businesses WHERE normalizedNumber = :normalized LIMIT 1")
    suspend fun getByNumber(normalized: String): BusinessEntity?

    @Query("SELECT * FROM businesses WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): BusinessEntity?

    @Query("SELECT * FROM businesses WHERE tradeName LIKE '%' || :query || '%' OR normalizedNumber LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' ORDER BY tradeName ASC")
    suspend fun search(query: String): List<BusinessEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: BusinessEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<BusinessEntity>)
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 25")
    fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE `key` = :key LIMIT 1")
    suspend fun get(key: String): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(entity: AppSettingsEntity)
}

@Dao
interface CachedReputationDao {
    @Query("SELECT * FROM cached_reputation WHERE normalizedNumber = :normalized AND expiresAt > :now LIMIT 1")
    suspend fun getValid(normalized: String, now: Long = System.currentTimeMillis()): CachedReputationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedReputationEntity)

    @Query("DELETE FROM cached_reputation WHERE expiresAt <= :now")
    suspend fun purgeExpired(now: Long = System.currentTimeMillis())

    @Query("DELETE FROM cached_reputation")
    suspend fun clearAll()
}

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM sync_queue WHERE status IN ('PENDING', 'FAILED') AND retryCount < 5 ORDER BY createdAt ASC LIMIT 50")
    suspend fun getPendingItems(): List<SyncQueueEntity>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE status IN ('PENDING', 'FAILED')")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM sync_queue WHERE status IN ('PENDING', 'FAILED')")
    suspend fun getPendingCountNow(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun enqueue(item: SyncQueueEntity): Long

    @Query("UPDATE sync_queue SET status = :status, retryCount = :retryCount, lastError = :error, updatedAt = :now WHERE id = :id")
    suspend fun updateStatus(
        id: Long,
        status: String,
        retryCount: Int,
        error: String?,
        now: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM sync_queue WHERE status = 'DONE'")
    suspend fun purgeCompleted()
}
