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
    val queueOrder: Int = 0,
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

@JsonClass(generateAdapter = true)
@Entity(tableName = "glossary_terms")
data class GlossaryTermEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sourceTerm: String,
    val targetPtBr: String,
    val sourceLang: String = "ALL",
    val caseSensitive: Boolean = false,
    val lockExactTerm: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "document_snapshots")
data class DocumentSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val documentId: Long,
    val label: String,
    val originalText: String,
    val revisedText: String,
    val translatedText: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "web_indices")
data class WebIndexEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val baseUrl: String,
    val chaptersJson: String = "[]",
    val capturedCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "dark_moon_works")
data class DarkMoonWorkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val author: String = "",
    val collectionName: String = "Geral",
    val status: String = "EM_ANDAMENTO", // EM_ANDAMENTO, REVISAO, CONCLUIDO, ARQUIVADO
    val language: String = "pt-BR",
    val genre: String = "",
    val tags: String = "",
    val synopsis: String = "",
    val sourceUrl: String = "",
    val notes: String = "",
    val coverImagePath: String = "",
    val linkedDocumentId: Long? = null,
    val chaptersJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "dark_moon_audits")
data class DarkMoonAuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val workId: Long? = null,
    val workTitle: String,
    val action: String,
    val status: String, // OK, ALERTA, ERRO
    val detail: String,
    val createdAt: Long = System.currentTimeMillis()
)

