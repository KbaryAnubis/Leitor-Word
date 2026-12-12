package com.example.data.model

import com.squareup.moshi.JsonClass

enum class DocumentFormat(val label: String, val extensions: List<String>) {
    PDF("PDF", listOf("pdf")),
    DOCX("DOCX", listOf("docx")),
    EPUB("EPUB", listOf("epub")),
    TXT("TXT", listOf("txt")),
    HTML("HTML", listOf("html", "htm")),
    WEB("WEB", listOf("web")),
    OCR_IMAGE("OCR Imagem", listOf("png", "jpg", "jpeg", "webp")),
    ZIP_IMPORT("ZIP", listOf("zip"));

    companion object {
        fun fromExtension(ext: String): DocumentFormat {
            val clean = ext.lowercase().trimStart('.')
            return entries.firstOrNull { clean in it.extensions } ?: TXT
        }
    }
}

enum class DocumentContentViewMode(val label: String) {
    ORIGINAL("Original"),
    REVISED("Revisado PT-BR"),
    TRANSLATED("Traduzido PT-BR"),
    COMPARE("Original × PT-BR")
}

enum class DarkMoonPreset(val label: String, val subtitle: String) {
    DEEP_VOID("Abismo OLED", "Preto absoluto #040308 para economia máxima de brilho"),
    AMETHYST_NIGHT("Noite Ametista", "Preto arroxeado clássico do LeitorWord 4.0"),
    CRIMSON_ECLIPSE("Eclipse Carmesim", "Fundo escuro profundo com detalhes sutis em vermelho")
}

enum class JobType(val label: String) {
    OCR_IMAGE("OCR local (Imagem)"),
    OCR_PDF("OCR local (PDF)"),
    TRANSLATE_DOC("Tradução local PT-BR"),
    EXPORT_DOCX("Exportação DOCX"),
    IMPORT_BATCH("Importação em lote"),
    WEB_CAPTURE("Captura de site"),
    RECOVER_FIX("Recuperação e revisão PT-BR")
}

enum class JobStatus(val label: String) {
    QUEUED("Na fila"),
    RUNNING("Em andamento"),
    PAUSED("Pausado"),
    COMPLETED("Concluído"),
    FAILED("Falhou"),
    CANCELLED("Cancelado")
}

@JsonClass(generateAdapter = true)
data class DocumentBlock(
    val type: String, // "heading1", "heading2", "paragraph", "table", "image"
    val text: String = "",
    val rows: List<List<String>> = emptyList(),
    val imagePath: String? = null
)

@JsonClass(generateAdapter = true)
data class DoubtfulCase(
    val id: String,
    val paragraphIndex: Int,
    val category: String,
    val originalSnippet: String,
    val suggestedSnippet: String,
    val reason: String,
    val resolution: String = "PENDING" // PENDING, ACCEPTED, KEPT_ORIGINAL
)

@JsonClass(generateAdapter = true)
data class BackupManifest(
    val formatVersion: Int = 1,
    val appVersion: String = "4.0.28",
    val createdAt: Long,
    val documentCount: Int,
    val jobCount: Int,
    val documentsSha256: String,
    val jobsSha256: String
)

data class BackupVerificationResult(
    val isValid: Boolean,
    val message: String,
    val manifest: BackupManifest? = null,
    val restoredDocuments: Int = 0,
    val restoredJobs: Int = 0
)

data class TranslationLanguageInfo(
    val code: String,
    val displayName: String,
    val isDownloaded: Boolean = false,
    val isDownloading: Boolean = false
)

data class DocxExportReport(
    val outputName: String,
    val paragraphCount: Int,
    val tableCount: Int,
    val imageCount: Int,
    val rawBytes: Long,
    val compressedBytes: Long,
    val losslessMaxCompression: Boolean,
    val verifiedOoxml: Boolean = true,
    val verificationNote: String = "Estrutura OOXML validada ([Content_Types].xml e word/document.xml)."
) {
    val compressionPercent: Int
        get() = if (rawBytes > 0L) {
            (((rawBytes - compressedBytes).coerceAtLeast(0L) * 100) / rawBytes).toInt()
        } else 0
}

data class DocxFormattingConfig(
    val fontFamily: String = "Calibri",
    val fontSizePt: Int = 11,
    val lineSpacingMultiplier: Float = 1.15f,
    val marginPreset: String = "NORMAL", // NORMAL, ESTREITA, LARGA
    val headingColorHex: String = "3C1E70",
    val includeTitlePage: Boolean = false
)

data class ArchiveCompressionReport(
    val outputName: String,
    val originalBytes: Long,
    val compressedBytes: Long,
    val entryCount: Int,
    val validArchive: Boolean,
    val detail: String
) {
    val savedPercent: Int
        get() = if (originalBytes > 0L) {
            (((originalBytes - compressedBytes).coerceAtLeast(0L) * 100) / originalBytes).toInt()
        } else 0
}

@JsonClass(generateAdapter = true)
data class WebChapterLink(
    val title: String,
    val url: String,
    val selected: Boolean = true
)

@JsonClass(generateAdapter = true)
data class DarkMoonChapter(
    val id: String,
    val title: String,
    val content: String = "",
    val status: String = "RASCUNHO" // RASCUNHO, CAPTURADO, REVISADO, TRADUZIDO, FINALIZADO
)

data class DiagnosticCheckItem(
    val name: String,
    val passed: Boolean,
    val detail: String
)

