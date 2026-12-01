package com.found.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        DeviceProfileEntity::class,
        ObjectCustodyEntity::class,
        MemoryEventEntity::class,
        ChecklistProgressEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class FoundDatabase : RoomDatabase() {
    abstract fun deviceProfileDao(): DeviceProfileDao
    abstract fun objectCustodyDao(): ObjectCustodyDao
    abstract fun memoryEventDao(): MemoryEventDao
    abstract fun checklistDao(): ChecklistDao
}
