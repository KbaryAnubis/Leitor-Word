package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import com.example.AppContainer
import com.example.data.db.DarkMoonWorkEntity
import com.example.data.db.DocumentEntity
import com.example.data.model.DarkMoonChapter
import com.example.data.model.DocxFormattingConfig
import com.example.engine.DarkMoonEngine
import com.example.engine.DocxExporterEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Controlador modular do Estúdio Dark Moon (7 abas: Pesquisa, Capa PNG, Informações,
 * Capítulos/status, DOCX, Gerar arquivos e Coleção), mantendo LeitorWordViewModel enxuto.
 */
class DarkMoonController(
    private val appContext: Context,
    private val container: AppContainer,
    private val scope: CoroutineScope,
    private val emitMessage: (String) -> Unit
) {
    private val repo = container.repository

    private val _state = MutableStateFlow(DarkMoonUiState())
    val state: StateFlow<DarkMoonUiState> = _state.asStateFlow()

    fun setTab(index: Int) = _state.update { it.copy(selectedTab = index.coerceIn(0, 6)) }
    fun setSearchQuery(q: String) = _state.update { it.copy(searchQuery = q) }
    fun setCollectionFilter(c: String) = _state.update { it.copy(selectedCollectionFilter = c) }
    fun setCoverStyle(style: String) = _state.update { it.copy(coverStyle = style) }
    fun setNewChapterTitle(v: String) = _state.update { it.copy(newChapterTitle = v) }
    fun setNewChapterContent(v: String) = _state.update { it.copy(newChapterContent = v) }
    fun setDocxOptions(includeCover: Boolean, includeSynopsis: Boolean) = _state.update {
        it.copy(docxIncludeCover = includeCover, docxIncludeSynopsis = includeSynopsis)
    }

    fun updateMetadataFields(
        title: String? = null,
        author: String? = null,
        collection: String? = null,
        status: String? = null,
        language: String? = null,
        genre: String? = null,
        tags: String? = null,
        synopsis: String? = null,
        sourceUrl: String? = null,
        notes: String? = null
    ) {
        _state.update { s ->
            s.copy(
                editTitle = title ?: s.editTitle,
                editAuthor = author ?: s.editAuthor,
                editCollection = collection ?: s.editCollection,
                editStatus = status ?: s.editStatus,
                editLanguage = language ?: s.editLanguage,
                editGenre = genre ?: s.editGenre,
                editTags = tags ?: s.editTags,
                editSynopsis = synopsis ?: s.editSynopsis,
                editSourceUrl = sourceUrl ?: s.editSourceUrl,
                editNotes = notes ?: s.editNotes
            )
        }
    }

    fun selectWork(work: DarkMoonWorkEntity) {
        val chapters = repo.decodeDarkMoonChapters(work.chaptersJson)
        _state.update {
            it.copy(
                selectedWorkId = work.id,
                editTitle = work.title,
                editAuthor = work.author,
                editCollection = work.collectionName,
                editStatus = work.status,
                editLanguage = work.language,
                editGenre = work.genre,
                editTags = work.tags,
                editSynopsis = work.synopsis,
                editSourceUrl = work.sourceUrl,
                editNotes = work.notes,
                coverImagePath = work.coverImagePath,
                chapters = chapters,
                lastActionStatus = "Obra '${work.title}' carregada (${chapters.size} capítulo(s))."
            )
        }
    }

    fun createNewWork(title: String, author: String = "", collection: String = "Geral") {
        val cleanTitle = title.trim().ifBlank { "Nova Obra Dark Moon" }
        scope.launch {
            val entity = DarkMoonWorkEntity(
                title = cleanTitle,
                author = author.trim(),
                collectionName = collection.trim().ifBlank { "Geral" },
                chaptersJson = repo.encodeDarkMoonChapters(
                    listOf(
                        DarkMoonChapter(
                            id = UUID.randomUUID().toString(),
                            title = "Capítulo 1",
                            content = "",
                            status = "RASCUNHO"
                        )
                    )
                )
            )
            val id = repo.saveDarkMoonWork(entity)
            val saved = repo.getDarkMoonWork(id) ?: entity.copy(id = id)
            selectWork(saved)
            repo.recordDarkMoonAudit(id, saved.title, "CRIAR_OBRA", "OK", "Obra criada na coleção '${saved.collectionName}'.")
            emitMessage("Obra Dark Moon '${saved.title}' criada.")
        }
    }

    fun importDocumentAsWork(doc: DocumentEntity) {
        scope.launch {
            val blocks = repo.decodeBlocks(doc.blocksJson)
            val chapters = mutableListOf<DarkMoonChapter>()
            var currentTitle = "Capítulo 1"
            val currentBody = StringBuilder()

            fun flush() {
                val txt = currentBody.toString().trim()
                if (txt.isNotBlank()) {
                    chapters += DarkMoonChapter(
                        id = UUID.randomUUID().toString(),
                        title = currentTitle,
                        content = txt,
                        status = if (doc.translatedText.isNotBlank()) "TRADUZIDO" else "CAPTURADO"
                    )
                    currentBody.clear()
                }
            }

            if (doc.translatedText.isNotBlank()) {
                chapters += DarkMoonChapter(
                    id = UUID.randomUUID().toString(),
                    title = "${doc.title} (PT-BR)",
                    content = doc.translatedText,
                    status = "TRADUZIDO"
                )
            } else if (blocks.isNotEmpty()) {
                for (b in blocks) {
                    if (b.type == "heading1" || b.type == "heading2") {
                        flush()
                        currentTitle = b.text.ifBlank { "Capítulo ${chapters.size + 1}" }
                    } else if (b.text.isNotBlank()) {
                        if (currentBody.isNotEmpty()) currentBody.append("\n\n")
                        currentBody.append(b.text)
                    }
                }
                flush()
            }
            if (chapters.isEmpty()) {
                chapters += DarkMoonChapter(
                    id = UUID.randomUUID().toString(),
                    title = "Capítulo 1",
                    content = doc.revisedText.ifBlank { doc.originalText },
                    status = "CAPTURADO"
                )
            }

            val work = DarkMoonWorkEntity(
                title = doc.title,
                collectionName = doc.folderTag.ifBlank { "Geral" },
                sourceUrl = doc.sourceUri,
                linkedDocumentId = doc.id,
                chaptersJson = repo.encodeDarkMoonChapters(chapters)
            )
            val id = repo.saveDarkMoonWork(work)
            val saved = repo.getDarkMoonWork(id) ?: work.copy(id = id)
            selectWork(saved)
            repo.recordDarkMoonAudit(
                id,
                saved.title,
                "IMPORTAR_BIBLIOTECA",
                "OK",
                "Importado da biblioteca com ${chapters.size} capítulo(s)."
            )
            emitMessage("Documento '${doc.title}' importado para o Dark Moon.")
        }
    }

    fun saveWorkMetadata() {
        val s = _state.value
        val id = s.selectedWorkId
        if (id == null) {
            createNewWork(s.editTitle, s.editAuthor, s.editCollection)
            return
        }
        scope.launch {
            val existing = repo.getDarkMoonWork(id) ?: return@launch
            val updated = existing.copy(
                title = s.editTitle.trim().ifBlank { existing.title },
                author = s.editAuthor.trim(),
                collectionName = s.editCollection.trim().ifBlank { "Geral" },
                status = s.editStatus,
                language = s.editLanguage.trim().ifBlank { "pt-BR" },
                genre = s.editGenre.trim(),
                tags = s.editTags.trim(),
                synopsis = s.editSynopsis.trim(),
                sourceUrl = s.editSourceUrl.trim(),
                notes = s.editNotes.trim(),
                coverImagePath = s.coverImagePath,
                chaptersJson = repo.encodeDarkMoonChapters(s.chapters),
                updatedAt = System.currentTimeMillis()
            )
            repo.updateDarkMoonWork(updated)
            repo.recordDarkMoonAudit(id, updated.title, "SALVAR_INFO", "OK", "Metadados atualizados (coleção: ${updated.collectionName}, status: ${updated.status}).")
            _state.update { it.copy(lastActionStatus = "Informações salvas para '${updated.title}'.") }
            emitMessage("Informações da obra salvas.")
        }
    }

    fun deleteWork(id: Long) {
        scope.launch {
            val existing = repo.getDarkMoonWork(id)
            repo.deleteDarkMoonWork(id)
            if (_state.value.selectedWorkId == id) {
                _state.update { DarkMoonUiState(selectedTab = it.selectedTab) }
            }
            if (existing != null) {
                repo.recordDarkMoonAudit(null, existing.title, "EXCLUIR_OBRA", "ALERTA", "Obra removida do catálogo Dark Moon.")
            }
            emitMessage("Obra removida do Dark Moon.")
        }
    }

    fun generateCoverPng() {
        val s = _state.value
        val workId = s.selectedWorkId ?: run {
            emitMessage("Selecione ou crie uma obra Dark Moon primeiro.")
            return
        }
        scope.launch {
            _state.update { it.copy(isBusy = true) }
            runCatching {
                container.darkMoonEngine.generateCoverPng(
                    workId = workId,
                    title = s.editTitle.ifBlank { "Obra Dark Moon" },
                    author = s.editAuthor,
                    collectionName = s.editCollection,
                    style = s.coverStyle
                )
            }.onSuccess { file ->
                val existing = repo.getDarkMoonWork(workId)
                if (existing != null) {
                    repo.updateDarkMoonWork(existing.copy(coverImagePath = file.absolutePath, updatedAt = System.currentTimeMillis()))
                }
                _state.update {
                    it.copy(
                        isBusy = false,
                        coverImagePath = file.absolutePath,
                        lastActionStatus = "Capa PNG gerada (${file.length() / 1024} KB, estilo ${s.coverStyle})."
                    )
                }
                repo.recordDarkMoonAudit(workId, s.editTitle, "GERAR_CAPA_PNG", "OK", "Capa 900x1350 PNG gerada (${file.length() / 1024} KB).")
                emitMessage("Capa PNG Dark Moon gerada com sucesso.")
            }.onFailure { err ->
                _state.update { it.copy(isBusy = false, lastActionStatus = "Erro ao gerar capa: ${err.localizedMessage}") }
                repo.recordDarkMoonAudit(workId, s.editTitle, "GERAR_CAPA_PNG", "ERRO", err.localizedMessage ?: "Falha na geração")
                emitMessage("Erro ao gerar capa PNG: ${err.localizedMessage}")
            }
        }
    }

    fun importCoverFromGallery(uri: Uri) {
        val s = _state.value
        val workId = s.selectedWorkId ?: run {
            emitMessage("Selecione ou crie uma obra Dark Moon primeiro.")
            return
        }
        scope.launch {
            _state.update { it.copy(isBusy = true) }
            runCatching {
                container.darkMoonEngine.importCoverFromUri(workId, uri)
            }.onSuccess { file ->
                val existing = repo.getDarkMoonWork(workId)
                if (existing != null) {
                    repo.updateDarkMoonWork(existing.copy(coverImagePath = file.absolutePath, updatedAt = System.currentTimeMillis()))
                }
                _state.update {
                    it.copy(
                        isBusy = false,
                        coverImagePath = file.absolutePath,
                        lastActionStatus = "Capa PNG importada da galeria (${file.length() / 1024} KB)."
                    )
                }
                repo.recordDarkMoonAudit(workId, s.editTitle, "IMPORTAR_CAPA_PNG", "OK", "Imagem convertida para PNG local (${file.length() / 1024} KB).")
                emitMessage("Capa PNG importada para a obra.")
            }.onFailure { err ->
                _state.update { it.copy(isBusy = false) }
                emitMessage("Erro ao importar capa: ${err.localizedMessage}")
            }
        }
    }

    fun exportCoverPng(destUri: Uri) {
        val s = _state.value
        if (s.coverImagePath.isBlank()) {
            emitMessage("Gere ou importe uma capa PNG antes de exportar.")
            return
        }
        scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(destUri)?.use { os ->
                        container.darkMoonEngine.exportCoverPngToStream(s.coverImagePath, os)
                    } ?: throw IllegalStateException("Não foi possível gravar PNG via SAF.")
                }
            }.onSuccess { bytes ->
                repo.recordDarkMoonAudit(s.selectedWorkId, s.editTitle, "EXPORTAR_CAPA_PNG", "OK", "Capa PNG exportada via SAF (${bytes / 1024} KB).")
                _state.update { it.copy(lastActionStatus = "Capa PNG exportada (${bytes / 1024} KB).") }
                emitMessage("Capa PNG salva com sucesso.")
            }.onFailure { err ->
                emitMessage("Erro ao exportar capa PNG: ${err.localizedMessage}")
            }
        }
    }

    fun addChapter() {
        val s = _state.value
        val workId = s.selectedWorkId ?: run {
            emitMessage("Selecione ou crie uma obra antes de adicionar capítulos.")
            return
        }
        val title = s.newChapterTitle.trim().ifBlank { "Capítulo ${s.chapters.size + 1}" }
        val updatedList = s.chapters + DarkMoonChapter(
            id = UUID.randomUUID().toString(),
            title = title,
            content = s.newChapterContent.trim(),
            status = if (s.newChapterContent.isBlank()) "RASCUNHO" else "CAPTURADO"
        )
        persistChapters(workId, s.editTitle, updatedList, "Capítulo '$title' adicionado.")
        _state.update { it.copy(newChapterTitle = "", newChapterContent = "") }
    }

    fun updateChapterStatus(chapterId: String, newStatus: String) {
        val s = _state.value
        val workId = s.selectedWorkId ?: return
        val updatedList = s.chapters.map { if (it.id == chapterId) it.copy(status = newStatus) else it }
        persistChapters(workId, s.editTitle, updatedList, "Status atualizado para $newStatus.")
    }

    fun moveChapter(chapterId: String, moveUp: Boolean) {
        val s = _state.value
        val workId = s.selectedWorkId ?: return
        val list = s.chapters.toMutableList()
        val idx = list.indexOfFirst { it.id == chapterId }
        if (idx < 0) return
        val target = if (moveUp) idx - 1 else idx + 1
        if (target !in list.indices) return
        val item = list.removeAt(idx)
        list.add(target, item)
        persistChapters(workId, s.editTitle, list, "Ordem dos capítulos atualizada.")
    }

    fun deleteChapter(chapterId: String) {
        val s = _state.value
        val workId = s.selectedWorkId ?: return
        val updatedList = s.chapters.filterNot { it.id == chapterId }
        persistChapters(workId, s.editTitle, updatedList, "Capítulo removido.")
    }

    private fun persistChapters(workId: Long, workTitle: String, chapters: List<DarkMoonChapter>, msg: String) {
        _state.update { it.copy(chapters = chapters, lastActionStatus = msg) }
        scope.launch {
            val existing = repo.getDarkMoonWork(workId) ?: return@launch
            repo.updateDarkMoonWork(
                existing.copy(
                    chaptersJson = repo.encodeDarkMoonChapters(chapters),
                    updatedAt = System.currentTimeMillis()
                )
            )
            repo.recordDarkMoonAudit(workId, workTitle, "ATUALIZAR_CAPITULOS", "OK", "$msg Total: ${chapters.size} capítulo(s).")
        }
    }

    fun exportWorkDocx(destUri: Uri, formatting: DocxFormattingConfig) {
        val s = _state.value
        val workId = s.selectedWorkId ?: run {
            emitMessage("Selecione uma obra Dark Moon primeiro.")
            return
        }
        scope.launch {
            _state.update { it.copy(isBusy = true) }
            runCatching {
                val work = repo.getDarkMoonWork(workId) ?: throw IllegalStateException("Obra não encontrada.")
                val blocks = DarkMoonEngine.buildDarkMoonBlocks(
                    work = work,
                    chapters = s.chapters,
                    includeCover = s.docxIncludeCover,
                    includeSynopsis = s.docxIncludeSynopsis
                )
                val outName = container.parserEngine.resolveDisplayName(destUri) ?: "${work.title}.docx"
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(destUri)?.use { os ->
                        container.docxExporter.exportToStream(
                            outputName = outName,
                            options = DocxExporterEngine.ExportOptions(
                                title = work.title,
                                blocks = blocks,
                                fallbackPlainText = DarkMoonEngine.buildPlainText(work, s.chapters),
                                losslessMaxCompression = true,
                                includeTables = true,
                                includeImages = s.docxIncludeCover,
                                formatting = formatting
                            ),
                            outputStream = os
                        )
                    } ?: throw IllegalStateException("Não foi possível abrir destino SAF.")
                }
            }.onSuccess { report ->
                repo.recordDarkMoonAudit(
                    workId,
                    s.editTitle,
                    "GERAR_DOCX",
                    if (report.verifiedOoxml) "OK" else "ALERTA",
                    "DOCX '${report.outputName}' (${report.compressedBytes / 1024} KB, -${report.compressionPercent}% sem perdas). ${report.verificationNote}"
                )
                _state.update {
                    it.copy(
                        isBusy = false,
                        lastActionStatus = "DOCX Dark Moon salvo: ${report.outputName} (${report.paragraphCount} parág., ${report.imageCount} capa/img)."
                    )
                }
                emitMessage("DOCX Dark Moon gerado com compactação máxima sem perdas.")
            }.onFailure { err ->
                _state.update { it.copy(isBusy = false, lastActionStatus = "Erro DOCX: ${err.localizedMessage}") }
                repo.recordDarkMoonAudit(workId, s.editTitle, "GERAR_DOCX", "ERRO", err.localizedMessage ?: "Falha na geração")
                emitMessage("Erro ao gerar DOCX Dark Moon: ${err.localizedMessage}")
            }
        }
    }

    fun exportWorkFile(format: String, destUri: Uri) {
        val s = _state.value
        val workId = s.selectedWorkId ?: run {
            emitMessage("Selecione uma obra Dark Moon primeiro.")
            return
        }
        scope.launch {
            _state.update { it.copy(isBusy = true) }
            runCatching {
                val work = repo.getDarkMoonWork(workId) ?: throw IllegalStateException("Obra não encontrada.")
                withContext(Dispatchers.IO) {
                    appContext.contentResolver.openOutputStream(destUri)?.use { os ->
                        when (format.uppercase()) {
                            "TXT" -> {
                                val data = DarkMoonEngine.buildPlainText(work, s.chapters).toByteArray(Charsets.UTF_8)
                                os.write(data)
                                os.flush()
                                "${data.size} bytes (TXT UTF-8)"
                            }
                            "MD" -> {
                                val data = DarkMoonEngine.buildMarkdown(work, s.chapters).toByteArray(Charsets.UTF_8)
                                os.write(data)
                                os.flush()
                                "${data.size} bytes (Markdown UTF-8)"
                            }
                            "HTML" -> {
                                val data = DarkMoonEngine.buildHtml(work, s.chapters).toByteArray(Charsets.UTF_8)
                                os.write(data)
                                os.flush()
                                "${data.size} bytes (HTML Dark Moon)"
                            }
                            else -> {
                                val (size, sha) = DarkMoonEngine.exportWorkPackageZip(work, s.chapters, container.docxExporter, os)
                                "${size / 1024} KB (Pacote ZIP completo • SHA-256 ${sha.take(14)}…)"
                            }
                        }
                    } ?: throw IllegalStateException("Não foi possível gravar arquivo via SAF.")
                }
            }.onSuccess { detail ->
                repo.recordDarkMoonAudit(workId, s.editTitle, "GERAR_${format.uppercase()}", "OK", "Arquivo gerado: $detail")
                _state.update { it.copy(isBusy = false, lastActionStatus = "Arquivo $format gerado: $detail") }
                emitMessage("Arquivo $format Dark Moon gerado com sucesso.")
            }.onFailure { err ->
                _state.update { it.copy(isBusy = false, lastActionStatus = "Erro ao gerar $format: ${err.localizedMessage}") }
                repo.recordDarkMoonAudit(workId, s.editTitle, "GERAR_${format.uppercase()}", "ERRO", err.localizedMessage ?: "Falha")
                emitMessage("Erro ao gerar arquivo $format: ${err.localizedMessage}")
            }
        }
    }
}
