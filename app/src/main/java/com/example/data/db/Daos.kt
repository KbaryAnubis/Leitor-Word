package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents ORDER BY updatedAt DESC")
    fun observeAllDocuments(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    fun observeDocumentById(id: Long): Flow<DocumentEntity?>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getDocumentById(id: Long): DocumentEntity?

    @Query("SELECT * FROM documents ORDER BY updatedAt DESC")
    suspend fun getAllDocumentsSnapshot(): List<DocumentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(document: DocumentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(documents: List<DocumentEntity>)

    @Update
    suspend fun updateDocument(document: DocumentEntity)

    @Query("UPDATE documents SET isFavorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET readingScrollOffset = :offset, readingPageIndex = :page, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateReadingPosition(
        id: Long,
        offset: Int,
        page: Int,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ProcessingJobDao {
    @Query("SELECT * FROM processing_jobs ORDER BY updatedAt DESC")
    fun observeAllJobs(): Flow<List<ProcessingJobEntity>>

    @Query("SELECT * FROM processing_jobs WHERE status IN ('QUEUED', 'RUNNING', 'PAUSED') ORDER BY updatedAt DESC")
    fun observeActiveJobs(): Flow<List<ProcessingJobEntity>>

    @Query("SELECT * FROM processing_jobs WHERE id = :id LIMIT 1")
    suspend fun getJobById(id: Long): ProcessingJobEntity?

    @Query("SELECT * FROM processing_jobs ORDER BY updatedAt DESC")
    suspend fun getAllJobsSnapshot(): List<ProcessingJobEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJob(job: ProcessingJobEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(jobs: List<ProcessingJobEntity>)

    @Update
    suspend fun updateJob(job: ProcessingJobEntity)

    @Query(
        """
        UPDATE processing_jobs
        SET status = :status,
            progressCurrent = :current,
            progressTotal = :total,
            checkpointIndex = :checkpoint,
            partialOutput = :partialOutput,
            statusDetail = :detail,
            updatedAt = :updatedAt
        WHERE id = :id
        """
    )
    suspend fun updateProgressAndCheckpoint(
        id: Long,
        status: String,
        current: Int,
        total: Int,
        checkpoint: Int,
        partialOutput: String,
        detail: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("UPDATE processing_jobs SET status = :status, statusDetail = :detail, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(
        id: Long,
        status: String,
        detail: String,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM processing_jobs WHERE status IN ('COMPLETED', 'FAILED', 'CANCELLED')")
    suspend fun clearFinishedJobs()

    @Query("DELETE FROM processing_jobs WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface BackupRecordDao {
    @Query("SELECT * FROM backup_records ORDER BY createdAt DESC")
    fun observeAllBackups(): Flow<List<BackupRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: BackupRecordEntity): Long
}

@Dao
interface TranslationCacheDao {
    @Query("SELECT * FROM translation_cache WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getByKey(cacheKey: String): TranslationCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: TranslationCacheEntity)

    @Query("SELECT COUNT(*) FROM translation_cache")
    fun observeEntryCount(): Flow<Int>

    @Query("DELETE FROM translation_cache")
    suspend fun clearAll()
}
