package com.example.ui.viewmodel

import android.graphics.Bitmap
import android.net.Uri
import com.example.data.model.ArchiveCompressionReport
import com.example.data.model.DarkMoonChapter
import com.example.data.model.DiagnosticCheckItem
import com.example.data.model.DocumentBlock
import com.example.data.model.DocumentContentViewMode
import com.example.data.model.DocxExportReport
import com.example.data.model.DocxFormattingConfig
import com.example.data.model.DoubtfulCase
import com.example.data.model.TranslationLanguageInfo
import com.example.data.model.WebChapterLink
import com.example.engine.PtBrRecoveryResult
import com.google.mlkit.nl.translate.TranslateLanguage

data class OcrUiState(
    val isRunning: Boolean = false,
    val lastImageUri: Uri? = null,
    val extractedText: String = "",
    val statusMessage: String = "",
    val lastSavedDocumentId: Long? = null,
    val selectedPdfUri: Uri? = null,
    val selectedPdfName: String = "",
    val pdfStartPage: String = "1",
    val pdfEndPage: String = "",
    val hybridMixedPdfMode: Boolean = true
)

data class TranslatorUiState(
    val selectedTab: Int = 0, // 0: Livro e capítulos, 1: Idioma e modelo, 2: Resultado, 3: Glossário
    val languages: List<TranslationLanguageInfo> = emptyList(),
    val selectedSourceLang: String = TranslateLanguage.ENGLISH,
    val inputText: String = "",
    val translatedText: String = "",
    val detectedLangCode: String? = null,
    val isTranslating: Boolean = false,
    val downloadingCodes: Set<String> = emptySet(),
    val missingModelNotice: String? = null,
    val statusMessage: String = "",
    val selectedDocId: Long? = null,
    val showCompareMode: Boolean = false,
    val newGlossarySource: String = "",
    val newGlossaryTarget: String = "",
    val newGlossaryLang: String = "ALL",
    val newGlossaryCaseSensitive: Boolean = false,
    val newGlossaryLockExact: Boolean = false
)

data class WebCaptureUiState(
    val selectedTab: Int = 0, // 0: Livro e capítulos, 1: Tradução, 2: Saída, 3: Prévia completa, 4: Avançado
    val urlInput: String = "",
    val bookTitleInput: String = "",
    val isFetching: Boolean = false,
    val capturedTitle: String = "",
    val capturedPreview: String = "",
    val capturedBlocks: List<DocumentBlock> = emptyList(),
    val discoveredLinks: List<WebChapterLink> = emptyList(),
    val autoTranslatePtBr: Boolean = false,
    val sourceLangCode: String = TranslateLanguage.ENGLISH,
    val applyGlossary: Boolean = true,
    val outputFolderTag: String = "Web",
    val autoRecoverPtBr: Boolean = true,
    val httpDiagnosticLog: String = "",
    val blockedReason: String? = null,
    val errorMessage: String? = null,
    val savedDocumentId: Long? = null
)

data class ImportBooksUiState(
    val selectedTab: Int = 0, // 0: Arquivos, 1: Processamento, 2: Tradução, 3: Saída, 4: Prévia e resultado
    val pdfStartPage: String = "1",
    val pdfEndPage: String = "",
    val autoRecoverPtBr: Boolean = true,
    val autoOcrScannedPdf: Boolean = true,
    val hybridMixedPdfMode: Boolean = true,
    val autoTranslateAfterImport: Boolean = false,
    val translateSourceLang: String = TranslateLanguage.ENGLISH,
    val outputFolderTag: String = "Importados",
    val preserveOriginalAlways: Boolean = true,
    val lastImportedTitles: List<String> = emptyList(),
    val lastImportSummary: String = ""
)

data class RecoverFixUiState(
    val selectedTab: Int = 0, // 0: Livro, 1: Auditoria, 2: Comparação
    val selectedDocumentId: Long? = null,
    val rawInputText: String = "",
    val result: PtBrRecoveryResult? = null,
    val cases: List<DoubtfulCase> = emptyList(),
    val workingRevisedText: String = "",
    val fixMojibake: Boolean = true,
    val fixHyphenation: Boolean = true,
    val fixExtraSpaces: Boolean = true
)

data class LibraryUiState(
    val selectedTab: Int = 0, // 0: Capítulos, 1: Leitura e edição
    val searchQuery: String = "",
    val selectedFormatFilter: String = "TODOS",
    val favoritesOnly: Boolean = false,
    val selectedBookId: Long? = null,
    val selectedChapterIndex: Int = 0,
    val editTitle: String = "",
    val editFolderTag: String = "Geral",
    val editText: String = "",
    val isDirty: Boolean = false
)

data class ExportDocxUiState(
    val selectedTab: Int = 0, // 0: Conteúdo, 1: Formatação, 2: Resultado, 3: Compactar arquivo
    val sourceMode: DocumentContentViewMode = DocumentContentViewMode.REVISED,
    val includeTables: Boolean = true,
    val includeImages: Boolean = true,
    val formatting: DocxFormattingConfig = DocxFormattingConfig(),
    val lastReport: DocxExportReport? = null,
    val pendingCompressUri: Uri? = null,
    val pendingCompressName: String = "",
    val lastCompressionReport: ArchiveCompressionReport? = null,
    val isCompressing: Boolean = false
)

data class DarkMoonUiState(
    val selectedTab: Int = 0, // 0: Pesquisa, 1: Capa PNG, 2: Informações, 3: Capítulos/status, 4: DOCX, 5: Gerar arquivos, 6: Coleção
    val searchQuery: String = "",
    val selectedCollectionFilter: String = "TODAS",
    val selectedWorkId: Long? = null,
    val editTitle: String = "",
    val editAuthor: String = "",
    val editCollection: String = "Geral",
    val editStatus: String = "EM_ANDAMENTO",
    val editLanguage: String = "pt-BR",
    val editGenre: String = "",
    val editTags: String = "",
    val editSynopsis: String = "",
    val editSourceUrl: String = "",
    val editNotes: String = "",
    val coverImagePath: String = "",
    val coverStyle: String = "AMETHYST", // AMETHYST, OBSIDIAN, CRIMSON
    val chapters: List<DarkMoonChapter> = emptyList(),
    val newChapterTitle: String = "",
    val newChapterContent: String = "",
    val docxIncludeCover: Boolean = true,
    val docxIncludeSynopsis: Boolean = true,
    val lastActionStatus: String = "",
    val isBusy: Boolean = false
)

data class ProcessingUiState(
    val selectedTab: Int = 0 // 0: Operação, 1: Histórico, 2: Backups, 3: Auditoria Dark Moon, 4: Fila de livros
)

data class SettingsUiState(
    val selectedTab: Int = 0, // 0: Navegador, 1: Armazenamento, 2: Ajuda, 3: Diagnóstico
    val diagnosticChecks: List<DiagnosticCheckItem> = emptyList(),
    val isRunningDiagnostics: Boolean = false,
    val lastDiagnosticsTimestamp: Long? = null
)

data class PdfVisualState(
    val currentPage: Int = 0,
    val totalPages: Int = 1,
    val bitmap: Bitmap? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)
