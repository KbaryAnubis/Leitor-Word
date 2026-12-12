package com.example.data.repository

import com.example.data.db.BackupRecordDao
import com.example.data.db.BackupRecordEntity
import com.example.data.db.DarkMoonAuditDao
import com.example.data.db.DarkMoonAuditEntity
import com.example.data.db.DarkMoonWorkDao
import com.example.data.db.DarkMoonWorkEntity
import com.example.data.db.DocumentDao
import com.example.data.db.DocumentEntity
import com.example.data.db.DocumentSnapshotDao
import com.example.data.db.DocumentSnapshotEntity
import com.example.data.db.GlossaryDao
import com.example.data.db.GlossaryTermEntity
import com.example.data.db.ProcessingJobDao
import com.example.data.db.ProcessingJobEntity
import com.example.data.db.TranslationCacheDao
import com.example.data.db.TranslationCacheEntity
import com.example.data.db.WebIndexDao
import com.example.data.db.WebIndexEntity
import com.example.data.model.DarkMoonChapter
import com.example.data.model.DocumentBlock
import com.example.data.model.DoubtfulCase
import com.example.data.model.WebChapterLink
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow

class LeitorWordRepository(
    private val documentDao: DocumentDao,
    private val jobDao: ProcessingJobDao,
    private val backupDao: BackupRecordDao,
    private val translationCacheDao: TranslationCacheDao,
    private val glossaryDao: GlossaryDao,
    private val snapshotDao: DocumentSnapshotDao,
    private val webIndexDao: WebIndexDao,
    private val darkMoonWorkDao: DarkMoonWorkDao,
    private val darkMoonAuditDao: DarkMoonAuditDao
) {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val blockListType = Types.newParameterizedType(List::class.java, DocumentBlock::class.java)
    private val blockListAdapter = moshi.adapter<List<DocumentBlock>>(blockListType)

    private val doubtfulListType = Types.newParameterizedType(List::class.java, DoubtfulCase::class.java)
    private val doubtfulListAdapter = moshi.adapter<List<DoubtfulCase>>(doubtfulListType)

    private val webChapterListType = Types.newParameterizedType(List::class.java, WebChapterLink::class.java)
    private val webChapterListAdapter = moshi.adapter<List<WebChapterLink>>(webChapterListType)

    private val darkMoonChapterListType = Types.newParameterizedType(List::class.java, DarkMoonChapter::class.java)
    private val darkMoonChapterListAdapter = moshi.adapter<List<DarkMoonChapter>>(darkMoonChapterListType)

    val allDocuments: Flow<List<DocumentEntity>> = documentDao.observeAllDocuments()
    val allJobs: Flow<List<ProcessingJobEntity>> = jobDao.observeAllJobs()
    val activeJobs: Flow<List<ProcessingJobEntity>> = jobDao.observeActiveJobs()
    val allBackups: Flow<List<BackupRecordEntity>> = backupDao.observeAllBackups()
    val translationCacheCount: Flow<Int> = translationCacheDao.observeEntryCount()
    val allGlossaryTerms: Flow<List<GlossaryTermEntity>> = glossaryDao.observeAllTerms()
    val recentSnapshots: Flow<List<DocumentSnapshotEntity>> = snapshotDao.observeRecentSnapshots()
    val allWebIndices: Flow<List<WebIndexEntity>> = webIndexDao.observeAllIndices()
    val allDarkMoonWorks: Flow<List<DarkMoonWorkEntity>> = darkMoonWorkDao.observeAllWorks()
    val allDarkMoonAudits: Flow<List<DarkMoonAuditEntity>> = darkMoonAuditDao.observeAllAudits()

    suspend fun lookupCachedTranslation(cacheKey: String): String? =
        translationCacheDao.getByKey(cacheKey)?.translatedPtBr

    suspend fun saveCachedTranslation(
        cacheKey: String,
        sourceLangCode: String,
        sourceText: String,
        translatedPtBr: String
    ) {
        translationCacheDao.upsert(
            TranslationCacheEntity(
                cacheKey = cacheKey,
                sourceLangCode = sourceLangCode,
                sourceText = sourceText,
                translatedPtBr = translatedPtBr
            )
        )
    }

    suspend fun clearTranslationCache() = translationCacheDao.clearAll()

    // Glossário PT-BR
    suspend fun getGlossarySnapshot(): List<GlossaryTermEntity> = glossaryDao.getAllTermsSnapshot()
    suspend fun saveGlossaryTerm(term: GlossaryTermEntity): Long = glossaryDao.upsert(term)
    suspend fun deleteGlossaryTerm(id: Long) = glossaryDao.deleteById(id)

    // Snapshots / versões anteriores de documentos
    fun observeDocumentSnapshots(docId: Long): Flow<List<DocumentSnapshotEntity>> =
        snapshotDao.observeForDocument(docId)

    suspend fun saveDocumentSnapshot(doc: DocumentEntity, label: String): Long =
        snapshotDao.insert(
            DocumentSnapshotEntity(
                documentId = doc.id,
                label = label,
                originalText = doc.originalText,
                revisedText = doc.revisedText,
                translatedText = doc.translatedText
            )
        )

    suspend fun deleteDocumentSnapshot(id: Long) = snapshotDao.deleteById(id)

    // Índices web salvos
    suspend fun saveWebIndex(index: WebIndexEntity): Long = webIndexDao.upsert(index)
    suspend fun deleteWebIndex(id: Long) = webIndexDao.deleteById(id)

    // Dark Moon (Obras + Auditoria)
    suspend fun getDarkMoonWork(id: Long): DarkMoonWorkEntity? = darkMoonWorkDao.getById(id)
    suspend fun saveDarkMoonWork(work: DarkMoonWorkEntity): Long = darkMoonWorkDao.upsert(work)
    suspend fun updateDarkMoonWork(work: DarkMoonWorkEntity) = darkMoonWorkDao.update(work)
    suspend fun deleteDarkMoonWork(id: Long) = darkMoonWorkDao.deleteById(id)

    suspend fun recordDarkMoonAudit(
        workId: Long?,
        workTitle: String,
        action: String,
        status: String,
        detail: String
    ): Long = darkMoonAuditDao.insert(
        DarkMoonAuditEntity(
            workId = workId,
            workTitle = workTitle,
            action = action,
            status = status,
            detail = detail
        )
    )

    suspend fun clearDarkMoonAudits() = darkMoonAuditDao.clearAll()

    fun observeDocument(id: Long): Flow<DocumentEntity?> = documentDao.observeDocumentById(id)

    suspend fun getDocument(id: Long): DocumentEntity? = documentDao.getDocumentById(id)

    suspend fun getAllDocumentsSnapshot(): List<DocumentEntity> = documentDao.getAllDocumentsSnapshot()

    suspend fun saveDocument(document: DocumentEntity): Long = documentDao.insertDocument(document)

    suspend fun updateDocument(document: DocumentEntity) = documentDao.updateDocument(document)

    suspend fun deleteDocument(id: Long) = documentDao.deleteById(id)

    suspend fun setFavorite(id: Long, isFavorite: Boolean) = documentDao.setFavorite(id, isFavorite)

    suspend fun updateReadingPosition(id: Long, offset: Int, page: Int) =
        documentDao.updateReadingPosition(id, offset, page)

    suspend fun getJob(id: Long): ProcessingJobEntity? = jobDao.getJobById(id)

    suspend fun getAllJobsSnapshot(): List<ProcessingJobEntity> = jobDao.getAllJobsSnapshot()

    suspend fun insertJob(job: ProcessingJobEntity): Long = jobDao.insertJob(job)

    suspend fun updateJob(job: ProcessingJobEntity) = jobDao.updateJob(job)

    suspend fun updateJobQueueOrder(id: Long, order: Int) = jobDao.updateQueueOrder(id, order)

    suspend fun updateJobProgress(
        id: Long,
        status: String,
        current: Int,
        total: Int,
        checkpoint: Int,
        partialOutput: String,
        detail: String
    ) = jobDao.updateProgressAndCheckpoint(id, status, current, total, checkpoint, partialOutput, detail)

    suspend fun updateJobStatus(id: Long, status: String, detail: String) =
        jobDao.updateStatus(id, status, detail)

    suspend fun clearFinishedJobs() = jobDao.clearFinishedJobs()

    suspend fun deleteJob(id: Long) = jobDao.deleteById(id)

    suspend fun insertBackupRecord(record: BackupRecordEntity): Long = backupDao.insertRecord(record)

    suspend fun restoreSnapshot(documents: List<DocumentEntity>, jobs: List<ProcessingJobEntity>) {
        documentDao.insertAll(documents)
        jobDao.insertAll(jobs)
    }

    fun encodeBlocks(blocks: List<DocumentBlock>): String =
        runCatching { blockListAdapter.toJson(blocks) }.getOrDefault("[]")

    fun decodeBlocks(json: String): List<DocumentBlock> =
        runCatching { blockListAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())

    fun encodeDoubtfulCases(cases: List<DoubtfulCase>): String =
        runCatching { doubtfulListAdapter.toJson(cases) }.getOrDefault("[]")

    fun decodeDoubtfulCases(json: String): List<DoubtfulCase> =
        runCatching { doubtfulListAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())

    fun encodeWebChapters(chapters: List<WebChapterLink>): String =
        runCatching { webChapterListAdapter.toJson(chapters) }.getOrDefault("[]")

    fun decodeWebChapters(json: String): List<WebChapterLink> =
        runCatching { webChapterListAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())

    fun encodeDarkMoonChapters(chapters: List<DarkMoonChapter>): String =
        runCatching { darkMoonChapterListAdapter.toJson(chapters) }.getOrDefault("[]")

    fun decodeDarkMoonChapters(json: String): List<DarkMoonChapter> =
        runCatching { darkMoonChapterListAdapter.fromJson(json).orEmpty() }.getOrDefault(emptyList())
}

