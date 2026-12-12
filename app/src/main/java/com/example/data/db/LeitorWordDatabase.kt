package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DocumentEntity::class,
        ProcessingJobEntity::class,
        BackupRecordEntity::class,
        TranslationCacheEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class LeitorWordDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
    abstract fun processingJobDao(): ProcessingJobDao
    abstract fun backupRecordDao(): BackupRecordDao
    abstract fun translationCacheDao(): TranslationCacheDao

    companion object {
        @Volatile
        private var INSTANCE: LeitorWordDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `translation_cache` (
                        `cacheKey` TEXT NOT NULL,
                        `sourceLangCode` TEXT NOT NULL,
                        `sourceText` TEXT NOT NULL,
                        `translatedPtBr` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`cacheKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): LeitorWordDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LeitorWordDatabase::class.java,
                    "leitorword_r28_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
