package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.db.BackupRecordEntity
import com.example.data.db.DocumentEntity
import com.example.data.db.ProcessingJobEntity
import com.example.data.model.BackupVerificationResult
import com.example.data.model.DarkMoonPreset
import com.example.data.model.DocumentBlock
import com.example.data.model.DocumentContentViewMode
import com.example.data.model.DocumentFormat
import com.example.data.model.DocxExportReport
import com.example.data.model.DoubtfulCase
import com.example.data.model.TranslationLanguageInfo
import com.example.data.prefs.UserPreferences
import com.example.engine.DocumentParserEngine
import com.example.engine.DocxExporterEngine
import com.example.engine.PtBrLanguageEngine
import com.example.engine.PtBrRecoveryResult
import com.example.engine.TranslationOutcome
import com.example.engine.WebCaptureOutcome
import com.google.mlkit.nl.translate.TranslateLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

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
    val languages: List<TranslationLanguageInfo> = emptyList(),
    val selectedSourceLang: String = TranslateLanguage.ENGLISH,
    val inputText: String = "",
    val translatedText: String = "",
    val detectedLangCode: String? = null,
    val isTranslating: Boolean = false,
    val downloadingCodes: Set<String> = emptySet(),
    val missingModelNotice: String? = null,
    val statusMessage: String = ""
)

data class WebCaptureUiState(
    val urlInput: String = "",
    val isFetching: Boolean = false,
    val capturedTitle: String = "",
    val capturedPreview: String = "",
    val capturedBlocks: List<DocumentBlock> = emptyList(),
    val blockedReason: String? = null,
    val errorMessage: String? = null,
    val savedDocumentId: Long? = null
)

data class RecoverFixUiState(
    val selectedDocumentId: Long? = null,
    val rawInputText: String = "",
    val result: PtBrRecoveryResult? = null,
    val cases: List<DoubtfulCase> = emptyList(),
    val workingRevisedText: String = ""
)

data class PdfVisualState(
    val currentPage: Int = 0,
    val totalPages: Int = 1,
    val bitmap: Bitmap? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

class LeitorWordViewModel(
    private val appContext: Context,
    private val container: AppContainer
) : ViewModel() {

    private val repo = container.repository
    private val prefsRepo = container.preferences

    val documents: StateFlow<List<DocumentEntity>> = repo.allDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allJobs: StateFlow<List<ProcessingJobEntity>> = repo.allJobs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeJobs: StateFlow<List<ProcessingJobEntity>> = repo.activeJobs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val backupRecords: StateFlow<List<BackupRecordEntity>> = repo.allBackups
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val translationCacheCount: StateFlow<Int> = repo.translationCacheCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    private val _tempCacheSizeBytes = MutableStateFlow(0L)
    val tempCacheSizeBytes: StateFlow<Long> = _tempCacheSizeBytes.asStateFlow()

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    private val _selectedDocumentId = MutableStateFlow<Long?>(null)
    val selectedDocumentId: StateFlow<Long?> = _selectedDocumentId.asStateFlow()

    val selectedDocument: StateFlow<DocumentEntity?> =
        combine(documents, _selectedDocumentId) { list, id ->
            if (id != null) list.firstOrNull { it.id == id } ?: list.firstOrNull()
            else list.firstOrNull()
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val _readerViewMode = MutableStateFlow(DocumentContentViewMode.ORIGINAL)
    val readerViewMode: StateFlow<DocumentContentViewMode> = _readerViewMode.asStateFlow()

    private val _pdfVisualState = MutableStateFlow(PdfVisualState())
    val pdfVisualState: StateFlow<PdfVisualState> = _pdfVisualState.asStateFlow()

    private val _ocrState = MutableStateFlow(OcrUiState())
    val ocrState: StateFlow<OcrUiState> = _ocrState.asStateFlow()

    private val _translatorState = MutableStateFlow(TranslatorUiState())
    val translatorState: StateFlow<TranslatorUiState> = _translatorState.asStateFlow()

    private val _webCaptureState = MutableStateFlow(WebCaptureUiState())
    val webCaptureState: StateFlow<WebCaptureUiState> = _webCaptureState.asStateFlow()

    private val _recoverState = MutableStateFlow(RecoverFixUiState())
    val recoverState: StateFlow<RecoverFixUiState> = _recoverState.asStateFlow()

    private val _lastExportReport = MutableStateFlow<DocxExportReport?>(null)
    val lastExportReport: StateFlow<DocxExportReport?> = _lastExportReport.asStateFlow()

    private val _lastBackupVerification = MutableStateFlow<BackupVerificationResult?>(null)
    val lastBackupVerification: StateFlow<BackupVerificationResult?> = _lastBackupVerification.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        refreshTranslationModels()
        refreshTempCacheSize()
    }

    fun refreshTempCacheSize() {
        viewModelScope.launch(Dispatchers.IO) {
            val ocrDir = File(appContext.cacheDir, "ocr_camera")
            val coilDir = File(appContext.cacheDir, "image_cache")
            val bytes = directorySize(ocrDir) + directorySize(coilDir)
            _tempCacheSizeBytes.value = bytes
        }
    }

    fun clearTemporaryFilesSafely() {
        viewModelScope.launch {
            val freed = withContext(Dispatchers.IO) {
                var totalFreed = 0L
                listOf(
                    File(appContext.cacheDir, "ocr_camera"),
                    File(appContext.cacheDir, "image_cache")
                ).forEach { dir ->
                    if (dir.exists() && dir.isDirectory) {
                        dir.listFiles()?.forEach { file ->
                            val len = file.length()
                            if (file.deleteRecursively()) totalFreed += len
                        }
                    }
                }
                totalFreed
            }
            refreshTempCacheSize()
            emitMessage("Limpeza segura concluída (${freed / 1024} KB temporários removidos; documentos e backups preservados).")
        }
    }

    fun clearTranslationCache() {
        viewModelScope.launch {
            repo.clearTranslationCache()
            emitMessage("Cache de memória de traduções limpo.")
        }
    }

    private fun directorySize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    private fun emitMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    fun selectDocument(id: Long) {
        _selectedDocumentId.value = id
        _pdfVisualState.value = PdfVisualState()
    }

    fun setReaderViewMode(mode: DocumentContentViewMode) {
        _readerViewMode.value = mode
    }

    fun decodeBlocks(doc: DocumentEntity): List<DocumentBlock> = repo.decodeBlocks(doc.blocksJson)

    fun decodeDoubtfulCases(doc: DocumentEntity): List<DoubtfulCase> =
        repo.decodeDoubtfulCases(doc.doubtfulCasesJson)

    fun toggleFavorite(doc: DocumentEntity) {
        viewModelScope.launch {
            repo.setFavorite(doc.id, !doc.isFavorite)
        }
    }

    fun deleteDocument(id: Long) {
        viewModelScope.launch {
            repo.deleteDocument(id)
            if (_selectedDocumentId.value == id) _selectedDocumentId.value = null
            emitMessage("Documento removido da biblioteca.")
        }
    }

    fun saveReadingPosition(docId: Long, scrollOffset: Int, pageIndex: Int) {
        viewModelScope.launch {
            repo.updateReadingPosition(docId, scrollOffset, pageIndex)
        }
    }

    fun loadPdfVisualPage(uriString: String, pageIndex: Int) {
        if (uriString.isBlank()) {
            _pdfVisualState.value = PdfVisualState(
                error = "URI original do PDF indisponível (documento salvo apenas como texto)."
            )
            return
        }
        viewModelScope.launch {
            _pdfVisualState.update { it.copy(isLoading = true, error = null) }
            runCatching {
                container.parserEngine.renderPdfPageBitmap(Uri.parse(uriString), pageIndex)
            }.onSuccess { rendered ->
                if (rendered != null) {
                    _pdfVisualState.value = PdfVisualState(
                        currentPage = pageIndex.coerceIn(0, rendered.second - 1),
                        totalPages = rendered.second,
                        bitmap = rendered.first,
                        isLoading = false
                    )
                } else {
                    _pdfVisualState.value = PdfVisualState(
                        isLoading = false,
                        error = "Não foi possível abrir o PDF via SAF. Reimporte o arquivo caso a permissão tenha expirado."
                    )
                }
            }.onFailure { err ->
                _pdfVisualState.value = PdfVisualState(
                    isLoading = false,
                    error = "Erro ao renderizar página do PDF: ${err.localizedMessage}"
                )
            }
        }
    }

    // --- IMPORTAÇÃO VIA SAF (ÚNICO, LOTE OU PASTA TREE) ---

    fun persistUriPermission(uri: Uri) {
        runCatching {
            appContext.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    fun importSingleOrMultipleUris(uris: List<Uri>, openFirstInReader: Boolean = true) {
        if (uris.isEmpty()) return
        uris.forEach { persistUriPermission(it) }

        if (uris.size > 1) {
            viewModelScope.launch {
                container.jobOrchestrator.enqueueBatchImport(uris)
                emitMessage("Importação em lote de ${uris.size} arquivos enviada para a fila de processamento.")
            }
            return
        }

        val uri = uris.first()
        viewModelScope.launch {
            runCatching {
                container.parserEngine.parseUri(uri)
            }.onSuccess { parsedList ->
                var firstId: Long? = null
                parsedList.forEach { parsed ->
                    val recovery = PtBrLanguageEngine.recoverAndReviewPtBr(parsed.plainText)
                    val id = repo.saveDocument(
                        DocumentEntity(
                            title = parsed.title,
                            sourceUri = uri.toString(),
                            sourceFormat = parsed.format.name,
                            originalText = parsed.plainText,
                            revisedText = recovery.revisedText,
                            blocksJson = repo.encodeBlocks(parsed.blocks),
                            doubtfulCasesJson = repo.encodeDoubtfulCases(recovery.doubtfulCases),
                            pendingDoubtfulCount = recovery.doubtfulCases.size,
                            wordCount = PtBrLanguageEngine.countWords(parsed.plainText),
                            pageCount = parsed.pageCount,
                            isScannedPdf = parsed.isScannedPdf,
                            folderTag = "Importados"
                        )
                    )
                    if (firstId == null) firstId = id
                    parsed.warningMessage?.let { emitMessage(it) }
                }
                if (openFirstInReader && firstId != null) {
                    selectDocument(firstId!!)
                }
                emitMessage("${parsedList.size} documento(s) importado(s) com sucesso.")
            }.onFailure { err ->
                emitMessage("Falha na importação: ${err.localizedMessage ?: "arquivo incompatível"}")
            }
        }
    }

    fun importSinglePdfWithPageRange(uri: Uri, startPageOneBased: Int?, endPageOneBased: Int?) {
        persistUriPermission(uri)
        viewModelScope.launch {
            runCatching {
                container.parserEngine.parseUri(
                    uri = uri,
                    pdfStartPageOneBased = startPageOneBased,
                    pdfEndPageOneBased = endPageOneBased
                )
            }.onSuccess { parsedList ->
                var firstId: Long? = null
                parsedList.forEach { parsed ->
                    val recovery = PtBrLanguageEngine.recoverAndReviewPtBr(parsed.plainText)
                    val id = repo.saveDocument(
                        DocumentEntity(
                            title = parsed.title,
                            sourceUri = uri.toString(),
                            sourceFormat = parsed.format.name,
                            originalText = parsed.plainText,
                            revisedText = recovery.revisedText,
                            blocksJson = repo.encodeBlocks(parsed.blocks),
                            doubtfulCasesJson = repo.encodeDoubtfulCases(recovery.doubtfulCases),
                            pendingDoubtfulCount = recovery.doubtfulCases.size,
                            wordCount = PtBrLanguageEngine.countWords(parsed.plainText),
                            pageCount = parsed.pageCount,
                            isScannedPdf = parsed.isScannedPdf,
                            folderTag = "Importados"
                        )
                    )
                    if (firstId == null) firstId = id
                    parsed.warningMessage?.let { emitMessage(it) }
                }
                if (firstId != null) selectDocument(firstId!!)
                emitMessage("Intervalo de páginas importado com sucesso.")
            }.onFailure { err ->
                emitMessage("Falha ao importar intervalo PDF: ${err.localizedMessage ?: "arquivo incompatível"}")
            }
        }
    }

    fun importFolderTree(treeUri: Uri) {
        persistUriPermission(treeUri)
        viewModelScope.launch {
            val uris = withContext(Dispatchers.IO) {
                val root = DocumentFile.fromTreeUri(appContext, treeUri) ?: return@withContext emptyList()
                val supportedExt = setOf("pdf", "docx", "epub", "txt", "html", "htm", "zip")
                root.listFiles()
                    .filter { it.isFile }
                    .filter { file ->
                        val ext = file.name.orEmpty().substringAfterLast('.', "").lowercase()
                        ext in supportedExt
                    }
                    .map { it.uri }
            }
            if (uris.isEmpty()) {
                emitMessage("Nenhum arquivo compatível (PDF, DOCX, EPUB, TXT, HTML, ZIP) encontrado na pasta.")
            } else {
                container.jobOrchestrator.enqueueBatchImport(uris)
                emitMessage("Pasta enfileirada: ${uris.size} arquivo(s) em processamento.")
            }
        }
    }

    // --- OCR LOCAL PT-BR (IMAGEM, CÂMERA SOB DEMANDA E PDF DIGITALIZADO) ---

    fun createCameraCaptureUri(): Uri {
        val dir = File(appContext.cacheDir, "ocr_camera").apply { mkdirs() }
        val file = File(dir, "ocr_capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            appContext,
            "${appContext.packageName}.fileprovider",
            file
        )
    }

    fun runLocalImageOcr(uri: Uri, sourceLabel: String) {
        viewModelScope.launch {
            _ocrState.update {
                it.copy(
                    isRunning = true,
                    lastImageUri = uri,
                    statusMessage = "Executando OCR local PT-BR via ML Kit..."
                )
            }
            runCatching {
                container.ocrEngine.recognizeImageUri(uri)
            }.onSuccess { text ->
                if (text.isBlank()) {
                    _ocrState.update {
                        it.copy(
                            isRunning = false,
                            extractedText = "",
                            statusMessage = "Nenhum texto legível encontrado na imagem."
                        )
                    }
                } else {
                    _ocrState.update {
                        it.copy(
                            isRunning = false,
                            extractedText = text,
                            statusMessage = "OCR local concluído (${PtBrLanguageEngine.countWords(text)} palavras) — $sourceLabel."
                        )
                    }
                }
            }.onFailure { err ->
                _ocrState.update {
                    it.copy(
                        isRunning = false,
                        statusMessage = "Erro no OCR local: ${err.localizedMessage}"
                    )
                }
            }
        }
    }

    fun saveOcrResultToLibrary(customTitle: String) {
        val text = _ocrState.value.extractedText.trim()
        if (text.isBlank()) {
            emitMessage("Nenhum texto de OCR para salvar.")
            return
        }
        viewModelScope.launch {
            val title = customTitle.trim().ifBlank { "OCR PT-BR ${System.currentTimeMillis() % 10000}" }
            val recovery = PtBrLanguageEngine.recoverAndReviewPtBr(text)
            val blocks = DocumentParserEngine.buildBlocksFromPlainText(title, text)
            val id = repo.saveDocument(
                DocumentEntity(
                    title = title,
                    sourceUri = _ocrState.value.lastImageUri?.toString().orEmpty(),
                    sourceFormat = DocumentFormat.OCR_IMAGE.name,
                    originalText = text,
                    revisedText = recovery.revisedText,
                    blocksJson = repo.encodeBlocks(blocks),
                    doubtfulCasesJson = repo.encodeDoubtfulCases(recovery.doubtfulCases),
                    pendingDoubtfulCount = recovery.doubtfulCases.size,
                    wordCount = PtBrLanguageEngine.countWords(text),
                    pageCount = 1,
                    folderTag = "OCR"
                )
            )
            _ocrState.update { it.copy(lastSavedDocumentId = id) }
            selectDocument(id)
            emitMessage("Resultado do OCR salvo na biblioteca.")
        }
    }

    fun selectPdfForOcr(uri: Uri) {
        persistUriPermission(uri)
        val name = container.parserEngine.resolveDisplayName(uri) ?: "documento.pdf"
        _ocrState.update {
            it.copy(
                selectedPdfUri = uri,
                selectedPdfName = name,
                statusMessage = "PDF selecionado para OCR em segundo plano: $name"
            )
        }
    }

    fun updateOcrPdfPageRange(start: String, end: String) {
        _ocrState.update { it.copy(pdfStartPage = start.filter { c -> c.isDigit() }, pdfEndPage = end.filter { c -> c.isDigit() }) }
    }

    fun setOcrHybridMode(enabled: Boolean) {
        _ocrState.update { it.copy(hybridMixedPdfMode = enabled) }
    }

    fun sendOcrResultToTranslator() {
        val text = _ocrState.value.extractedText.trim()
        if (text.isBlank()) {
            emitMessage("Nenhum texto OCR disponível para enviar ao Tradutor.")
            return
        }
        _translatorState.update { it.copy(inputText = text, translatedText = "", missingModelNotice = null) }
        detectSourceLanguageLocally()
    }

    fun ocrImageAndTranslate(uri: Uri) {
        viewModelScope.launch {
            _translatorState.update {
                it.copy(
                    isTranslating = true,
                    missingModelNotice = null,
                    statusMessage = "Reconhecendo texto da imagem/captura localmente via ML Kit OCR..."
                )
            }
            val ocrText = runCatching { container.ocrEngine.recognizeImageUri(uri) }.getOrElse { err ->
                _translatorState.update {
                    it.copy(isTranslating = false, statusMessage = "Falha no OCR da imagem: ${err.localizedMessage}")
                }
                return@launch
            }
            if (ocrText.isBlank()) {
                _translatorState.update {
                    it.copy(isTranslating = false, statusMessage = "Nenhum texto legível encontrado na imagem.")
                }
                return@launch
            }
            val detected = container.translatorEngine.detectLanguageLocally(ocrText)
            val sourceLang = if (detected != null && detected != TranslateLanguage.PORTUGUESE) {
                detected
            } else {
                _translatorState.value.selectedSourceLang
            }
            _translatorState.update {
                it.copy(
                    inputText = ocrText,
                    detectedLangCode = detected,
                    selectedSourceLang = sourceLang,
                    statusMessage = if (detected == TranslateLanguage.PORTUGUESE) {
                        "Texto extraído já está em Português (PT-BR)."
                    } else {
                        "Texto extraído (${container.translatorEngine.displayNameForCode(sourceLang)}). Traduzindo offline para PT-BR..."
                    }
                )
            }
            if (detected == TranslateLanguage.PORTUGUESE) {
                _translatorState.update { it.copy(isTranslating = false, translatedText = ocrText) }
            } else {
                translateQuickTextOffline()
            }
        }
    }

    fun enqueueSelectedPdfOcr() {
        val state = _ocrState.value
        val uri = state.selectedPdfUri
        if (uri == null) {
            emitMessage("Selecione um arquivo PDF primeiro.")
            return
        }
        val startZeroBased = ((state.pdfStartPage.toIntOrNull() ?: 1) - 1).coerceAtLeast(0)
        val endExclusive = state.pdfEndPage.toIntOrNull()?.takeIf { it > startZeroBased }
        val title = state.selectedPdfName.substringBeforeLast('.').ifBlank { "PDF Digitalizado" }

        viewModelScope.launch {
            container.jobOrchestrator.enqueuePdfOcr(
                uri = uri,
                title = title,
                startPage = startZeroBased,
                endPageExclusive = endExclusive,
                hybridKeepNativeText = state.hybridMixedPdfMode
            )
            emitMessage("OCR de PDF enviado para segundo plano com checkpoints persistentes.")
        }
    }

    // --- TRADUÇÃO ON-DEVICE PT-BR (ML KIT TRANSLATE) ---

    fun refreshTranslationModels() {
        viewModelScope.launch {
            val statuses = container.translatorEngine.getLanguageStatuses()
            _translatorState.update { state ->
                state.copy(
                    languages = statuses.map { info ->
                        info.copy(isDownloading = info.code in state.downloadingCodes)
                    }
                )
            }
        }
    }

    fun setTranslatorSourceLang(code: String) {
        _translatorState.update { it.copy(selectedSourceLang = code, missingModelNotice = null) }
    }

    fun setTranslatorInputText(text: String) {
        _translatorState.update { it.copy(inputText = text) }
    }

    fun detectSourceLanguageLocally() {
        val text = _translatorState.value.inputText
        if (text.isBlank()) {
            emitMessage("Digite ou cole um texto para detectar o idioma localmente.")
            return
        }
        viewModelScope.launch {
            val detected = container.translatorEngine.detectLanguageLocally(text)
            if (detected == null) {
                emitMessage("Não foi possível identificar o idioma com confiança suficiente.")
            } else if (detected == TranslateLanguage.PORTUGUESE) {
                _translatorState.update {
                    it.copy(
                        detectedLangCode = detected,
                        statusMessage = "Idioma detectado localmente: Português (PT-BR). Nenhuma tradução necessária."
                    )
                }
            } else {
                _translatorState.update {
                    it.copy(
                        selectedSourceLang = detected,
                        detectedLangCode = detected,
                        statusMessage = "Idioma detectado localmente: ${container.translatorEngine.displayNameForCode(detected)}"
                    )
                }
            }
        }
    }

    fun downloadTranslationModel(langCode: String) {
        viewModelScope.launch {
            val wifiOnly = preferences.value.wifiOnlyModelDownload
            _translatorState.update {
                it.copy(
                    downloadingCodes = it.downloadingCodes + langCode,
                    statusMessage = "Baixando modelo offline de ${container.translatorEngine.displayNameForCode(langCode)}..."
                )
            }
            refreshTranslationModels()
            val result = container.translatorEngine.downloadModelExplicitly(langCode, wifiOnly)
            _translatorState.update { it.copy(downloadingCodes = it.downloadingCodes - langCode) }
            result.onSuccess {
                emitMessage("Modelo local ${container.translatorEngine.displayNameForCode(langCode)} pronto para uso offline.")
                _translatorState.update {
                    it.copy(
                        missingModelNotice = null,
                        statusMessage = "Download concluído. Tradução 100% local disponível."
                    )
                }
            }.onFailure { err ->
                val msg = "Falha ao baixar modelo: ${err.localizedMessage ?: "verifique sua conexão ou opção Somente Wi-Fi."}"
                emitMessage(msg)
                _translatorState.update { it.copy(statusMessage = msg) }
            }
            refreshTranslationModels()
        }
    }

    fun deleteTranslationModel(langCode: String) {
        viewModelScope.launch {
            container.translatorEngine.deleteModelExplicitly(langCode)
                .onSuccess {
                    emitMessage("Modelo local ${container.translatorEngine.displayNameForCode(langCode)} removido do aparelho.")
                }
                .onFailure { err ->
                    emitMessage("Erro ao remover modelo: ${err.localizedMessage}")
                }
            refreshTranslationModels()
        }
    }

    fun translateQuickTextOffline() {
        val state = _translatorState.value
        if (state.inputText.isBlank()) {
            emitMessage("Insira o texto que deseja traduzir para PT-BR.")
            return
        }
        viewModelScope.launch {
            _translatorState.update {
                it.copy(isTranslating = true, missingModelNotice = null, statusMessage = "Traduzindo localmente (on-device)...")
            }
            when (
                val outcome = container.translatorEngine.translateToPtBrOffline(
                    originalText = state.inputText,
                    sourceLangCode = state.selectedSourceLang
                )
            ) {
                is TranslationOutcome.Success -> {
                    val cacheMsg = if (outcome.cacheHits > 0) " • ${outcome.cacheHits} reaproveitado(s) do cache" else ""
                    _translatorState.update {
                        it.copy(
                            isTranslating = false,
                            translatedText = outcome.translatedText,
                            statusMessage = "Tradução on-device PT-BR concluída (${outcome.paragraphsTranslated} parágrafos$cacheMsg; original preservado)."
                        )
                    }
                }
                is TranslationOutcome.ModelNotDownloaded -> {
                    val notice = "Modelo offline de ${outcome.missingLanguageName} ainda não está baixado. " +
                        "O LeitorWord não simula traduções nem usa nuvem automaticamente. Baixe o modelo acima para traduzir."
                    _translatorState.update {
                        it.copy(
                            isTranslating = false,
                            missingModelNotice = notice,
                            statusMessage = notice
                        )
                    }
                }
                is TranslationOutcome.Error -> {
                    _translatorState.update {
                        it.copy(isTranslating = false, statusMessage = outcome.message)
                    }
                }
            }
        }
    }

    fun enqueueDocumentTranslation(doc: DocumentEntity) {
        val sourceLang = _translatorState.value.selectedSourceLang
        viewModelScope.launch {
            val (ready, missingCode) = container.translatorEngine.isPairReadyLocally(sourceLang)
            if (!ready && missingCode != null) {
                val missingName = container.translatorEngine.displayNameForCode(missingCode)
                val notice = "Baixe primeiro o modelo offline de $missingName no gerenciador de modelos para traduzir '${doc.title}'."
                _translatorState.update { it.copy(missingModelNotice = notice, statusMessage = notice) }
                emitMessage(notice)
                return@launch
            }
            container.jobOrchestrator.enqueueDocumentTranslation(doc.id, doc.title, sourceLang)
            emitMessage("Tradução offline de '${doc.title}' iniciada em segundo plano com checkpoints.")
        }
    }

    // --- CAPTURA AUTORIZADA DE SITES ---

    fun updateWebUrl(url: String) {
        _webCaptureState.update { it.copy(urlInput = url, blockedReason = null, errorMessage = null) }
    }

    fun capturePublicWebsite() {
        val url = _webCaptureState.value.urlInput
        viewModelScope.launch {
            _webCaptureState.update {
                it.copy(isFetching = true, blockedReason = null, errorMessage = null, savedDocumentId = null)
            }
            when (val outcome = container.webCaptureEngine.capturePublicPage(url)) {
                is WebCaptureOutcome.Success -> {
                    _webCaptureState.update {
                        it.copy(
                            isFetching = false,
                            capturedTitle = outcome.title,
                            capturedPreview = outcome.plainText,
                            capturedBlocks = outcome.blocks
                        )
                    }
                }
                is WebCaptureOutcome.BlockedOrProtected -> {
                    _webCaptureState.update {
                        it.copy(isFetching = false, blockedReason = outcome.reason)
                    }
                }
                is WebCaptureOutcome.Error -> {
                    _webCaptureState.update {
                        it.copy(isFetching = false, errorMessage = outcome.message)
                    }
                }
            }
        }
    }

    fun saveCapturedWebsiteToLibrary() {
        val state = _webCaptureState.value
        if (state.capturedPreview.isBlank()) return
        viewModelScope.launch {
            val recovery = PtBrLanguageEngine.recoverAndReviewPtBr(state.capturedPreview)
            val id = repo.saveDocument(
                DocumentEntity(
                    title = state.capturedTitle.ifBlank { "Página Capturada" },
                    sourceUri = state.urlInput.trim(),
                    sourceFormat = DocumentFormat.WEB.name,
                    originalText = state.capturedPreview,
                    revisedText = recovery.revisedText,
                    blocksJson = repo.encodeBlocks(state.capturedBlocks),
                    doubtfulCasesJson = repo.encodeDoubtfulCases(recovery.doubtfulCases),
                    pendingDoubtfulCount = recovery.doubtfulCases.size,
                    wordCount = PtBrLanguageEngine.countWords(state.capturedPreview),
                    pageCount = (state.capturedPreview.length / 2200).coerceAtLeast(1),
                    folderTag = "Web"
                )
            )
            _webCaptureState.update { it.copy(savedDocumentId = id) }
            selectDocument(id)
            emitMessage("Conteúdo público salvo na biblioteca.")
        }
    }

    // --- RECUPERAR E CORRIGIR PT-BR + INSPEÇÃO DE CASOS DUVIDOSOS ---

    fun loadDocumentForRecovery(doc: DocumentEntity) {
        val existingCases = repo.decodeDoubtfulCases(doc.doubtfulCasesJson)
        val result = PtBrLanguageEngine.recoverAndReviewPtBr(doc.originalText)
        val mergedCases = if (existingCases.isNotEmpty()) existingCases else result.doubtfulCases
        _recoverState.value = RecoverFixUiState(
            selectedDocumentId = doc.id,
            rawInputText = doc.originalText,
            result = result,
            cases = mergedCases,
            workingRevisedText = doc.revisedText.ifBlank { result.revisedText }
        )
    }

    fun updateRecoverRawText(text: String) {
        _recoverState.update { it.copy(selectedDocumentId = null, rawInputText = text) }
    }

    fun runPtBrRecovery() {
        val raw = _recoverState.value.rawInputText
        if (raw.isBlank()) {
            emitMessage("Selecione um documento ou cole texto para recuperar.")
            return
        }
        val result = PtBrLanguageEngine.recoverAndReviewPtBr(raw)
        _recoverState.update {
            it.copy(
                result = result,
                cases = result.doubtfulCases,
                workingRevisedText = result.revisedText
            )
        }
        emitMessage(
            "Revisão PT-BR concluída: ${result.fixesApplied.size} reparo(s), ${result.doubtfulCases.size} caso(s) duvidoso(s)."
        )
    }

    fun resolveDoubtfulCase(caseId: String, acceptSuggestion: Boolean) {
        val state = _recoverState.value
        val (newText, updatedCases) = PtBrLanguageEngine.applyDoubtfulResolution(
            revisedText = state.workingRevisedText,
            cases = state.cases,
            caseId = caseId,
            acceptSuggestion = acceptSuggestion
        )
        _recoverState.update {
            it.copy(workingRevisedText = newText, cases = updatedCases)
        }
        val docId = state.selectedDocumentId ?: return
        viewModelScope.launch {
            val doc = repo.getDocument(docId) ?: return@launch
            repo.updateDocument(
                doc.copy(
                    revisedText = newText,
                    doubtfulCasesJson = repo.encodeDoubtfulCases(updatedCases),
                    pendingDoubtfulCount = updatedCases.count { it.resolution == "PENDING" },
                    updatedAt = System.currentTimeMillis()
                )
            )
        }
    }

    fun saveRecoveryResultToDocument() {
        val state = _recoverState.value
        if (state.workingRevisedText.isBlank()) return
        viewModelScope.launch {
            val docId = state.selectedDocumentId
            if (docId != null) {
                val doc = repo.getDocument(docId) ?: return@launch
                repo.updateDocument(
                    doc.copy(
                        revisedText = state.workingRevisedText,
                        doubtfulCasesJson = repo.encodeDoubtfulCases(state.cases),
                        pendingDoubtfulCount = state.cases.count { it.resolution == "PENDING" },
                        updatedAt = System.currentTimeMillis()
                    )
                )
                emitMessage("Revisão PT-BR salva em '${doc.title}' (original preservado).")
            } else {
                val id = repo.saveDocument(
                    DocumentEntity(
                        title = "Texto Recuperado PT-BR",
                        sourceFormat = DocumentFormat.TXT.name,
                        originalText = state.rawInputText,
                        revisedText = state.workingRevisedText,
                        blocksJson = repo.encodeBlocks(
                            DocumentParserEngine.buildBlocksFromPlainText("Texto Recuperado PT-BR", state.workingRevisedText)
                        ),
                        doubtfulCasesJson = repo.encodeDoubtfulCases(state.cases),
                        pendingDoubtfulCount = state.cases.count { it.resolution == "PENDING" },
                        wordCount = PtBrLanguageEngine.countWords(state.workingRevisedText),
                        folderTag = "Recuperados"
                    )
                )
                selectDocument(id)
                emitMessage("Texto recuperado salvo como novo documento na biblioteca.")
            }
        }
    }

    // --- EXPORTAÇÃO DOCX COM COMPACTAÇÃO MÁXIMA SEM PERDAS ---

    fun exportDocumentToDocx(
        doc: DocumentEntity,
        sourceMode: DocumentContentViewMode,
        losslessMaxCompression: Boolean,
        includeTables: Boolean,
        includeImages: Boolean,
        destinationUri: Uri
    ) {
        viewModelScope.launch {
            val textToUse = when (sourceMode) {
                DocumentContentViewMode.ORIGINAL -> doc.originalText
                DocumentContentViewMode.REVISED -> doc.revisedText.ifBlank { doc.originalText }
                DocumentContentViewMode.TRANSLATED,
                DocumentContentViewMode.COMPARE -> doc.translatedText.ifBlank { doc.revisedText.ifBlank { doc.originalText } }
            }
            val blocks = if (sourceMode == DocumentContentViewMode.ORIGINAL) {
                repo.decodeBlocks(doc.blocksJson)
            } else {
                // Preserva tabelas e imagens existentes e atualiza parágrafos com o texto revisado/traduzido
                val existingSpecial = repo.decodeBlocks(doc.blocksJson)
                    .filter { it.type == "table" || it.type == "image" }
                DocumentParserEngine.buildBlocksFromPlainText(doc.title, textToUse) + existingSpecial
            }
            val outputName = container.parserEngine.resolveDisplayName(destinationUri) ?: "${doc.title}.docx"

            withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openOutputStream(destinationUri)?.use { os ->
                        container.docxExporter.exportToStream(
                            outputName = outputName,
                            options = DocxExporterEngine.ExportOptions(
                                title = doc.title,
                                blocks = blocks,
                                fallbackPlainText = textToUse,
                                losslessMaxCompression = losslessMaxCompression,
                                includeTables = includeTables,
                                includeImages = includeImages
                            ),
                            outputStream = os
                        )
                    } ?: throw IllegalStateException("Não foi possível abrir o destino via SAF.")
                }
            }.onSuccess { report ->
                _lastExportReport.value = report
                emitMessage("DOCX exportado com ${report.compressionPercent}% de compactação sem perdas.")
            }.onFailure { err ->
                emitMessage("Erro ao exportar DOCX: ${err.localizedMessage}")
            }
        }
    }

    // --- BACKUP & RESTAURO COM INTEGRIDADE SHA-256 ---

    fun exportVerifiedBackup(destinationUri: Uri) {
        viewModelScope.launch {
            val fileName = container.parserEngine.resolveDisplayName(destinationUri) ?: "leitorword_backup.zip"
            withContext(Dispatchers.IO) {
                runCatching {
                    val docs = repo.getAllDocumentsSnapshot()
                    val jobs = repo.getAllJobsSnapshot()
                    appContext.contentResolver.openOutputStream(destinationUri)?.use { os ->
                        container.backupEngine.exportBackup(docs, jobs, os)
                    } ?: throw IllegalStateException("Não foi possível gravar o arquivo de backup.")
                }
            }.onSuccess { outcome ->
                repo.insertBackupRecord(
                    BackupRecordEntity(
                        fileName = fileName,
                        uriString = destinationUri.toString(),
                        sha256Checksum = outcome.archiveSha256,
                        documentCount = outcome.manifest.documentCount,
                        sizeBytes = outcome.totalBytes,
                        verified = true,
                        operation = "EXPORT"
                    )
                )
                _lastBackupVerification.value = BackupVerificationResult(
                    isValid = true,
                    message = "Backup exportado com SHA-256 verificado (${outcome.manifest.documentCount} documentos).",
                    manifest = outcome.manifest,
                    restoredDocuments = outcome.manifest.documentCount,
                    restoredJobs = outcome.manifest.jobCount
                )
                emitMessage("Backup exportado com verificação SHA-256.")
            }.onFailure { err ->
                emitMessage("Erro ao exportar backup: ${err.localizedMessage}")
            }
        }
    }

    fun restoreVerifiedBackup(sourceUri: Uri) {
        viewModelScope.launch {
            val fileName = container.parserEngine.resolveDisplayName(sourceUri) ?: "backup.zip"
            val resultPair = withContext(Dispatchers.IO) {
                runCatching {
                    appContext.contentResolver.openInputStream(sourceUri)?.use { input ->
                        container.backupEngine.readAndVerifyBackup(input)
                    } ?: (BackupVerificationResult(false, "Não foi possível ler o arquivo de backup.") to null)
                }.getOrElse { err ->
                    BackupVerificationResult(false, "Erro na leitura: ${err.localizedMessage}") to null
                }
            }

            val verification = resultPair.first
            val payload = resultPair.second
            _lastBackupVerification.value = verification

            if (verification.isValid && payload != null) {
                repo.restoreSnapshot(payload.first, payload.second)
                repo.insertBackupRecord(
                    BackupRecordEntity(
                        fileName = fileName,
                        uriString = sourceUri.toString(),
                        sha256Checksum = verification.manifest?.documentsSha256.orEmpty(),
                        documentCount = payload.first.size,
                        sizeBytes = 0L,
                        verified = true,
                        operation = "RESTORE"
                    )
                )
                emitMessage("Restauro concluído com integridade SHA-256 validada.")
            } else {
                emitMessage(verification.message)
            }
        }
    }

    // --- FILA DE PROCESSAMENTO ---

    fun pauseJob(jobId: Long) {
        viewModelScope.launch { container.jobOrchestrator.pauseJob(jobId) }
    }

    fun resumeJob(jobId: Long) {
        viewModelScope.launch { container.jobOrchestrator.resumeJob(jobId) }
    }

    fun cancelJob(jobId: Long) {
        viewModelScope.launch { container.jobOrchestrator.cancelJob(jobId) }
    }

    fun clearFinishedJobs() {
        viewModelScope.launch {
            repo.clearFinishedJobs()
            emitMessage("Histórico de tarefas finalizadas limpo.")
        }
    }

    // --- PREFERÊNCIAS & DARK MOON ---

    fun setDarkMoonEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDarkMoonEnabled(enabled) }
    }

    fun setDarkMoonPreset(preset: DarkMoonPreset) {
        viewModelScope.launch { prefsRepo.setDarkMoonPreset(preset) }
    }

    fun setScreenDimAmount(amount: Float) {
        viewModelScope.launch { prefsRepo.setScreenDimAmount(amount) }
    }

    fun setWarmFilterAmount(amount: Float) {
        viewModelScope.launch { prefsRepo.setWarmFilterAmount(amount) }
    }

    fun setReaderFontSize(sizeSp: Float) {
        viewModelScope.launch { prefsRepo.setReaderFontSize(sizeSp) }
    }

    fun setReaderLineHeight(multiplier: Float) {
        viewModelScope.launch { prefsRepo.setReaderLineHeight(multiplier) }
    }

    fun setReaderMonospace(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setReaderMonospace(enabled) }
    }

    fun setWifiOnlyModelDownload(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setWifiOnlyModelDownload(enabled) }
    }

    fun setDocxLosslessMaxCompression(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDocxLosslessMaxCompression(enabled) }
    }

    class Factory(
        private val appContext: Context,
        private val container: AppContainer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LeitorWordViewModel(appContext, container) as T
        }
    }
}
