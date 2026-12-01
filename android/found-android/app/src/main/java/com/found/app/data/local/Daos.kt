package com.found.app.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceProfileDao {
    @Query("SELECT * FROM device_profiles ORDER BY isActive DESC, createdAtMillis DESC")
    fun observeAll(): Flow<List<DeviceProfileEntity>>

    @Query("SELECT * FROM device_profiles WHERE isActive = 1 LIMIT 1")
    suspend fun getActive(): DeviceProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(device: DeviceProfileEntity)

    @Query("UPDATE device_profiles SET isActive = (id = :deviceId)")
    suspend fun setActiveDevice(deviceId: String)

    @Query("UPDATE device_profiles SET name = :newName WHERE id = :deviceId")
    suspend fun rename(deviceId: String, newName: String)

    @Query("DELETE FROM device_profiles WHERE id = :deviceId")
    suspend fun deleteById(deviceId: String)
}

@Dao
interface ObjectCustodyDao {
    @Query("SELECT * FROM object_custody")
    fun observeAll(): Flow<List<ObjectCustodyEntity>>

    @Query("SELECT * FROM object_custody")
    suspend fun getAllOnce(): List<ObjectCustodyEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ObjectCustodyEntity>)

    @Query("DELETE FROM object_custody")
    suspend fun clearAll()
}

@Dao
interface MemoryEventDao {
    @Query("SELECT * FROM memory_events ORDER BY timestampMillis DESC LIMIT 200")
    fun observeRecent(): Flow<List<MemoryEventEntity>>

    @Query("SELECT * FROM memory_events ORDER BY timestampMillis DESC LIMIT 50")
    suspend fun getRecentOnce(): List<MemoryEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: MemoryEventEntity)

    @Query("DELETE FROM memory_events")
    suspend fun clearAll()
}

@Dao
interface ChecklistDao {
    @Query("SELECT * FROM checklist_progress")
    fun observeAll(): Flow<List<ChecklistProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ChecklistProgressEntity)

    @Query("DELETE FROM checklist_progress")
    suspend fun clearAll()
}
