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
        TranslationCacheEntity::class,
        GlossaryTermEntity::class,
        DocumentSnapshotEntity::class,
        WebIndexEntity::class,
        DarkMoonWorkEntity::class,
        DarkMoonAuditEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class LeitorWordDatabase : RoomDatabase() {
    abstract fun documentDao(): DocumentDao
    abstract fun processingJobDao(): ProcessingJobDao
    abstract fun backupRecordDao(): BackupRecordDao
    abstract fun translationCacheDao(): TranslationCacheDao
    abstract fun glossaryDao(): GlossaryDao
    abstract fun documentSnapshotDao(): DocumentSnapshotDao
    abstract fun webIndexDao(): WebIndexDao
    abstract fun darkMoonWorkDao(): DarkMoonWorkDao
    abstract fun darkMoonAuditDao(): DarkMoonAuditDao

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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `processing_jobs` ADD COLUMN `queueOrder` INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `glossary_terms` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sourceTerm` TEXT NOT NULL,
                        `targetPtBr` TEXT NOT NULL,
                        `sourceLang` TEXT NOT NULL,
                        `caseSensitive` INTEGER NOT NULL,
                        `lockExactTerm` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `document_snapshots` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `documentId` INTEGER NOT NULL,
                        `label` TEXT NOT NULL,
                        `originalText` TEXT NOT NULL,
                        `revisedText` TEXT NOT NULL,
                        `translatedText` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `web_indices` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `baseUrl` TEXT NOT NULL,
                        `chaptersJson` TEXT NOT NULL,
                        `capturedCount` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `dark_moon_works` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `author` TEXT NOT NULL,
                        `collectionName` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `language` TEXT NOT NULL,
                        `genre` TEXT NOT NULL,
                        `tags` TEXT NOT NULL,
                        `synopsis` TEXT NOT NULL,
                        `sourceUrl` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `coverImagePath` TEXT NOT NULL,
                        `linkedDocumentId` INTEGER,
                        `chaptersJson` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `dark_moon_audits` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `workId` INTEGER,
                        `workTitle` TEXT NOT NULL,
                        `action` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `detail` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

