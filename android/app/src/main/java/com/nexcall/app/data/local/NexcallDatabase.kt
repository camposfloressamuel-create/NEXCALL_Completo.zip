package com.nexcall.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PhoneNumberEntity::class,
        PhoneReportEntity::class,
        CallHistoryEntity::class,
        BlockedNumberEntity::class,
        TrustedNumberEntity::class,
        BusinessEntity::class,
        SearchHistoryEntity::class,
        AppSettingsEntity::class,
        CachedReputationEntity::class,
        SyncQueueEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class NexcallDatabase : RoomDatabase() {
    abstract fun phoneNumberDao(): PhoneNumberDao
    abstract fun phoneReportDao(): PhoneReportDao
    abstract fun callHistoryDao(): CallHistoryDao
    abstract fun blockedNumberDao(): BlockedNumberDao
    abstract fun trustedNumberDao(): TrustedNumberDao
    abstract fun businessDao(): BusinessDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun appSettingsDao(): AppSettingsDao
    abstract fun cachedReputationDao(): CachedReputationDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        private const val DB_NAME = "nexcall_local.db"

        // Base preparada para futuras migraciones incrementales sin pérdida de datos locales
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Reservado para futuras columnas de expansión regional
            }
        }

        @Volatile
        private var instance: NexcallDatabase? = null

        fun getInstance(context: Context): NexcallDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    NexcallDatabase::class.java,
                    DB_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
