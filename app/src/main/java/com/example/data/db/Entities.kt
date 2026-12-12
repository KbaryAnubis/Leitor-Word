package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val sourceUri: String = "",
    val sourceFormat: String = "TXT",
    val originalText: String = "",
    val revisedText: String = "",
    val translatedText: String = "",
    val translatedSourceLang: String = "",
    val blocksJson: String = "[]",
    val doubtfulCasesJson: String = "[]",
    val pendingDoubtfulCount: Int = 0,
    val wordCount: Int = 0,
    val pageCount: Int = 1,
    val isScannedPdf: Boolean = false,
    val isFavorite: Boolean = false,
    val readingScrollOffset: Int = 0,
    val readingPageIndex: Int = 0,
    val folderTag: String = "Geral",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "processing_jobs")
data class ProcessingJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val workUuid: String = "",
    val type: String,
    val title: String,
    val status: String = "QUEUED",
    val progressCurrent: Int = 0,
    val progressTotal: Int = 100,
    val checkpointIndex: Int = 0,
    val partialOutput: String = "",
    val payloadJson: String = "{}",
    val resultDocumentId: Long? = null,
    val statusDetail: String = "",
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "backup_records")
data class BackupRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val fileName: String,
    val uriString: String,
    val sha256Checksum: String,
    val documentCount: Int,
    val sizeBytes: Long,
    val verified: Boolean,
    val operation: String, // "EXPORT" or "RESTORE"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "translation_cache")
data class TranslationCacheEntity(
    @PrimaryKey val cacheKey: String,
    val sourceLangCode: String,
    val sourceText: String,
    val translatedPtBr: String,
    val createdAt: Long = System.currentTimeMillis()
)
