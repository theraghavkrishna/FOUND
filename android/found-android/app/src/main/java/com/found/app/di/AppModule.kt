package com.found.app.di

import android.content.Context
import androidx.room.Room
import com.found.app.data.local.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FoundDatabase {
        return Room.databaseBuilder(
            context,
            FoundDatabase::class.java,
            "found_database.db"
        ).build()
    }

    @Provides fun provideDeviceProfileDao(db: FoundDatabase): DeviceProfileDao = db.deviceProfileDao()
    @Provides fun provideObjectCustodyDao(db: FoundDatabase): ObjectCustodyDao = db.objectCustodyDao()
    @Provides fun provideMemoryEventDao(db: FoundDatabase): MemoryEventDao = db.memoryEventDao()
    @Provides fun provideChecklistDao(db: FoundDatabase): ChecklistDao = db.checklistDao()
}
