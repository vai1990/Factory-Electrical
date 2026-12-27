package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY name ASC")
    fun observeAll(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users")
    suspend fun getAll(): List<UserEntity>

    @Query("SELECT * FROM users WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun findByUsername(username: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(users: List<UserEntity>)

    @Query("UPDATE users SET lastActiveAt = :timestamp WHERE id = :userId")
    suspend fun updateLastActive(userId: String, timestamp: Long)
}

@Dao
interface EquipmentDao {
    @Query("SELECT * FROM equipment ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<EquipmentEntity>>

    @Query("SELECT * FROM equipment")
    suspend fun getAll(): List<EquipmentEntity>

    @Query("SELECT * FROM equipment WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): EquipmentEntity?

    @Query("SELECT * FROM equipment WHERE LOWER(assetCode) = LOWER(:assetCode) LIMIT 1")
    suspend fun findByAssetCode(assetCode: String): EquipmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: EquipmentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<EquipmentEntity>)
}

@Dao
interface FaultReportDao {
    @Query("SELECT * FROM fault_reports ORDER BY CASE WHEN priority = 'URGENT' AND status NOT IN ('REINSTALLED', 'SCRAPPED') THEN 0 ELSE 1 END, reportedAt DESC")
    fun observeAll(): Flow<List<FaultReportEntity>>

    @Query("SELECT * FROM fault_reports")
    suspend fun getAll(): List<FaultReportEntity>

    @Query("SELECT * FROM fault_reports WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): FaultReportEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(report: FaultReportEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(reports: List<FaultReportEntity>)

    @Query("UPDATE fault_reports SET isReadByElectrician = 1 WHERE isReadByElectrician = 0")
    suspend fun markAllReadByElectrician()

    @Query("UPDATE fault_reports SET isReadByElectrician = 1 WHERE id = :id")
    suspend fun markReadByElectrician(id: String)
}

@Dao
interface HistoryEventDao {
    @Query("SELECT * FROM history_events ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<HistoryEventEntity>>

    @Query("SELECT * FROM history_events WHERE equipmentId = :equipmentId ORDER BY timestamp DESC")
    fun observeForEquipment(equipmentId: String): Flow<List<HistoryEventEntity>>

    @Query("SELECT * FROM history_events")
    suspend fun getAll(): List<HistoryEventEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(event: HistoryEventEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(events: List<HistoryEventEntity>)
}

@Dao
interface TranslationCacheDao {
    @Query("SELECT * FROM translation_cache")
    suspend fun getAll(): List<TranslationCacheEntity>

    @Query("SELECT * FROM translation_cache WHERE targetLang = :lang")
    suspend fun getByLanguage(lang: String): List<TranslationCacheEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<TranslationCacheEntity>)

    @Query("DELETE FROM translation_cache")
    suspend fun clearAll()
}
