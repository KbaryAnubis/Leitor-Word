package com.example.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LeitorWordDatabaseMigrationTest {

    private lateinit var context: Context
    private val testDbName = "leitorword_migration_test.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(testDbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(testDbName)
    }

    @Test
    fun `migra banco real da versao 1 para 3 preservando documentos jobs e backups e habilitando todas as tabelas v3`() = runBlocking {
        // 1. Cria banco SQLite real exatamente no schema da versão 1 (sem translation_cache, sem queueOrder e sem tabelas v3)
        val v1Helper = object : SQLiteOpenHelper(context, testDbName, null, 1) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `documents` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `sourceUri` TEXT NOT NULL,
                        `sourceFormat` TEXT NOT NULL,
                        `originalText` TEXT NOT NULL,
                        `revisedText` TEXT NOT NULL,
                        `translatedText` TEXT NOT NULL,
                        `translatedSourceLang` TEXT NOT NULL,
                        `blocksJson` TEXT NOT NULL,
                        `doubtfulCasesJson` TEXT NOT NULL,
                        `pendingDoubtfulCount` INTEGER NOT NULL,
                        `wordCount` INTEGER NOT NULL,
                        `pageCount` INTEGER NOT NULL,
                        `isScannedPdf` INTEGER NOT NULL,
                        `isFavorite` INTEGER NOT NULL,
                        `readingScrollOffset` INTEGER NOT NULL,
                        `readingPageIndex` INTEGER NOT NULL,
                        `folderTag` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `processing_jobs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `workUuid` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `progressCurrent` INTEGER NOT NULL,
                        `progressTotal` INTEGER NOT NULL,
                        `checkpointIndex` INTEGER NOT NULL,
                        `partialOutput` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL,
                        `resultDocumentId` INTEGER,
                        `statusDetail` TEXT NOT NULL,
                        `errorMessage` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `backup_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `fileName` TEXT NOT NULL,
                        `uriString` TEXT NOT NULL,
                        `sha256Checksum` TEXT NOT NULL,
                        `documentCount` INTEGER NOT NULL,
                        `sizeBytes` INTEGER NOT NULL,
                        `verified` INTEGER NOT NULL,
                        `operation` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `documents` (
                        `id`, `title`, `sourceUri`, `sourceFormat`, `originalText`, `revisedText`,
                        `translatedText`, `translatedSourceLang`, `blocksJson`, `doubtfulCasesJson`,
                        `pendingDoubtfulCount`, `wordCount`, `pageCount`, `isScannedPdf`, `isFavorite`,
                        `readingScrollOffset`, `readingPageIndex`, `folderTag`, `createdAt`, `updatedAt`
                    ) VALUES (
                        10, 'Memórias Póstumas', 'content://test/doc10', 'EPUB', 'Texto original preservado',
                        'Texto revisado PT-BR', '', '', '[]', '[]', 0, 4, 12, 0, 1, 120, 2, 'Clássicos', 1000, 2000
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `processing_jobs` (
                        `id`, `workUuid`, `type`, `title`, `status`, `progressCurrent`, `progressTotal`,
                        `checkpointIndex`, `partialOutput`, `payloadJson`, `resultDocumentId`,
                        `statusDetail`, `errorMessage`, `createdAt`, `updatedAt`
                    ) VALUES (
                        20, 'uuid-20', 'OCR_PDF', 'OCR Livro Antigo', 'PAUSED', 5, 10, 5, 'Parcial', '{}',
                        NULL, 'Pausado na página 5', NULL, 1000, 2000
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `backup_records` (
                        `id`, `fileName`, `uriString`, `sha256Checksum`, `documentCount`,
                        `sizeBytes`, `verified`, `operation`, `createdAt`
                    ) VALUES (
                        30, 'backup_v1.zip', 'content://test/b30', 'abcdef123456', 1, 4096, 1, 'EXPORT', 1500
                    )
                    """.trimIndent()
                )
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        v1Helper.writableDatabase.close()
        v1Helper.close()

        // 2. Abre o mesmo arquivo via Room v3 com MIGRATION_1_2 e MIGRATION_2_3 (executa validação completa de schema do Room)
        val roomDb = Room.databaseBuilder(context, LeitorWordDatabase::class.java, testDbName)
            .addMigrations(LeitorWordDatabase.MIGRATION_1_2, LeitorWordDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            // Verifica que os dados v1 sobreviveram intactos
            val doc = roomDb.documentDao().getDocumentById(10L)
            assertNotNull("Documento v1 deve sobreviver à migração v1→v3", doc)
            assertEquals("Memórias Póstumas", doc!!.title)
            assertEquals("Texto original preservado", doc.originalText)
            assertTrue(doc.isFavorite)
            assertEquals("Clássicos", doc.folderTag)

            val job = roomDb.processingJobDao().getJobById(20L)
            assertNotNull("Job v1 deve sobreviver à migração v1→v3", job)
            assertEquals(5, job!!.checkpointIndex)
            assertEquals(0, job.queueOrder)

            val backups = roomDb.backupRecordDao().observeAllBackups().first()
            assertEquals(1, backups.size)
            assertEquals("backup_v1.zip", backups.first().fileName)

            // Verifica operações reais nas tabelas criadas na v2 e v3
            roomDb.translationCacheDao().upsert(
                TranslationCacheEntity("hash-1", "en", "Hello", "Olá", 3000L)
            )
            assertEquals("Olá", roomDb.translationCacheDao().getByKey("hash-1")?.translatedPtBr)

            val glossaryId = roomDb.glossaryDao().upsert(
                GlossaryTermEntity(sourceTerm = "Dark Moon", targetPtBr = "Dark Moon", lockExactTerm = true)
            )
            assertTrue(glossaryId > 0)
            assertEquals(1, roomDb.glossaryDao().getAllTermsSnapshot().size)

            roomDb.documentSnapshotDao().insert(
                DocumentSnapshotEntity(
                    documentId = 10L,
                    label = "Antes da revisão",
                    originalText = doc.originalText,
                    revisedText = doc.revisedText,
                    translatedText = ""
                )
            )
            assertEquals(1, roomDb.documentSnapshotDao().observeRecentSnapshots().first().size)

            roomDb.webIndexDao().upsert(
                WebIndexEntity(title = "Índice Teste", baseUrl = "https://exemplo.org/livro", capturedCount = 3)
            )
            assertEquals(1, roomDb.webIndexDao().observeAllIndices().first().size)

            val workId = roomDb.darkMoonWorkDao().upsert(
                DarkMoonWorkEntity(title = "Obra Dark Moon", author = "Autor", collectionName = "Série A")
            )
            assertTrue(workId > 0)
            roomDb.darkMoonAuditDao().insert(
                DarkMoonAuditEntity(workId = workId, workTitle = "Obra Dark Moon", action = "CRIAR_OBRA", status = "OK", detail = "Teste")
            )
            assertEquals(1, roomDb.darkMoonWorkDao().observeAllWorks().first().size)
            assertEquals(1, roomDb.darkMoonAuditDao().observeAllAudits().first().size)

            // Verifica reordenação da fila usando nova coluna queueOrder
            roomDb.processingJobDao().updateQueueOrder(20L, 3)
            assertEquals(3, roomDb.processingJobDao().getJobById(20L)?.queueOrder)
        } finally {
            roomDb.close()
        }
    }

    @Test
    fun `migra banco real da versao 2 para 3 preservando cache de traducao e dados existentes`() = runBlocking {
        // Cria banco diretamente na versão 2 (com translation_cache, sem queueOrder/tabelas v3)
        val v2Helper = object : SQLiteOpenHelper(context, testDbName, null, 2) {
            override fun onCreate(db: SQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `documents` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL, `sourceUri` TEXT NOT NULL, `sourceFormat` TEXT NOT NULL,
                        `originalText` TEXT NOT NULL, `revisedText` TEXT NOT NULL, `translatedText` TEXT NOT NULL,
                        `translatedSourceLang` TEXT NOT NULL, `blocksJson` TEXT NOT NULL, `doubtfulCasesJson` TEXT NOT NULL,
                        `pendingDoubtfulCount` INTEGER NOT NULL, `wordCount` INTEGER NOT NULL, `pageCount` INTEGER NOT NULL,
                        `isScannedPdf` INTEGER NOT NULL, `isFavorite` INTEGER NOT NULL, `readingScrollOffset` INTEGER NOT NULL,
                        `readingPageIndex` INTEGER NOT NULL, `folderTag` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `processing_jobs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `workUuid` TEXT NOT NULL, `type` TEXT NOT NULL,
                        `title` TEXT NOT NULL, `status` TEXT NOT NULL, `progressCurrent` INTEGER NOT NULL,
                        `progressTotal` INTEGER NOT NULL, `checkpointIndex` INTEGER NOT NULL, `partialOutput` TEXT NOT NULL,
                        `payloadJson` TEXT NOT NULL, `resultDocumentId` INTEGER, `statusDetail` TEXT NOT NULL,
                        `errorMessage` TEXT, `createdAt` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `backup_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `fileName` TEXT NOT NULL, `uriString` TEXT NOT NULL,
                        `sha256Checksum` TEXT NOT NULL, `documentCount` INTEGER NOT NULL, `sizeBytes` INTEGER NOT NULL,
                        `verified` INTEGER NOT NULL, `operation` TEXT NOT NULL, `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `translation_cache` (
                        `cacheKey` TEXT NOT NULL, `sourceLangCode` TEXT NOT NULL, `sourceText` TEXT NOT NULL,
                        `translatedPtBr` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`cacheKey`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "INSERT INTO `translation_cache` VALUES ('k-v2', 'en', 'Book', 'Livro', 5000)"
                )
            }

            override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }
        v2Helper.writableDatabase.close()
        v2Helper.close()

        val roomDb = Room.databaseBuilder(context, LeitorWordDatabase::class.java, testDbName)
            .addMigrations(LeitorWordDatabase.MIGRATION_1_2, LeitorWordDatabase.MIGRATION_2_3)
            .allowMainThreadQueries()
            .build()

        try {
            val cached = roomDb.translationCacheDao().getByKey("k-v2")
            assertNotNull("Cache de tradução v2 deve permanecer intacto após migração v2→v3", cached)
            assertEquals("Livro", cached!!.translatedPtBr)
        } finally {
            roomDb.close()
        }
    }
}
