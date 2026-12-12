package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.db.DocumentEntity
import com.example.data.model.DocumentBlock
import com.example.data.model.DocumentContentViewMode
import com.example.data.model.DocumentFormat
import com.example.data.prefs.UserPreferences
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.viewmodel.PdfVisualState
import java.io.File

@Composable
fun ReaderScreen(
    document: DocumentEntity?,
    allDocuments: List<DocumentEntity>,
    blocks: List<DocumentBlock>,
    viewMode: DocumentContentViewMode,
    preferences: UserPreferences,
    pdfVisualState: PdfVisualState,
    onSelectDocument: (Long) -> Unit,
    onSetViewMode: (DocumentContentViewMode) -> Unit,
    onLoadPdfPage: (String, Int) -> Unit,
    onChangeFontSize: (Float) -> Unit,
    onToggleDarkMoon: (Boolean) -> Unit,
    onSaveReadingPosition: (Long, Int, Int) -> Unit,
    onImportClick: () -> Unit,
    onOpenTranslate: () -> Unit,
    onOpenRecover: (DocumentEntity) -> Unit,
    onOpenExportDocx: () -> Unit,
    onOpenOcr: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var showPdfVisual by remember(document?.id) { mutableStateOf(false) }
    var readingChunkIndex by remember(document?.id) {
        mutableStateOf((document?.readingPageIndex ?: 0).coerceAtLeast(0))
    }

    LaunchedEffect(showPdfVisual, document?.id) {
        if (showPdfVisual && document != null && document.sourceFormat == DocumentFormat.PDF.name) {
            onLoadPdfPage(document.sourceUri, document.readingPageIndex)
        }
    }

    AdaptivePageContainer {
        Column(modifier = Modifier.fillMaxSize()) {
            SectionHeader(
                title = document?.title ?: "Leitor",
                subtitle = if (document != null) {
                    "${document.sourceFormat} • ${document.wordCount} palavras • ${document.pageCount} pág."
                } else {
                    "PDF, DOCX, EPUB, TXT, HTML e resultados de OCR"
                },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onChangeFontSize(preferences.readerFontSizeSp - 1.5f) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reader_font_decrease")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Diminuir fonte")
                        }
                        IconButton(
                            onClick = { onChangeFontSize(preferences.readerFontSizeSp + 1.5f) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reader_font_increase")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Aumentar fonte")
                        }
                        IconButton(
                            onClick = { onToggleDarkMoon(!preferences.darkMoonEnabled) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("reader_dark_moon_toggle")
                        ) {
                            Icon(
                                imageVector = Icons.Default.NightlightRound,
                                contentDescription = "Alternar Dark Moon",
                                tint = if (preferences.darkMoonEnabled) MaterialTheme.colorScheme.tertiary
                                else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            )

            if (document == null) {
                Box(modifier = Modifier.padding(16.dp)) {
                    EmptyStatePanel(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        title = "Nenhum documento aberto",
                        description = "Importe um livro ou documento via Storage Access Framework para iniciar a leitura com preservação do original, revisão PT-BR e tradução local.",
                        actionLabel = "Abrir / Importar arquivo",
                        onAction = onImportClick,
                        actionTestTag = "reader_empty_import_button"
                    )
                }
                return@Column
            }

            // Seletor rápido de documentos se houver mais de 1
            if (allDocuments.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allDocuments.take(10).forEach { item ->
                        FilterChip(
                            selected = item.id == document.id,
                            onClick = { onSelectDocument(item.id) },
                            label = {
                                Text(
                                    text = item.title,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.width(120.dp)
                                )
                            }
                        )
                    }
                }
            }

            // Modos de visualização: Original | Revisado PT-BR | Traduzido PT-BR | PDF Visual
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DocumentContentViewMode.entries.forEach { mode ->
                    val enabled = when (mode) {
                        DocumentContentViewMode.ORIGINAL -> true
                        DocumentContentViewMode.REVISED -> document.revisedText.isNotBlank()
                        DocumentContentViewMode.TRANSLATED, DocumentContentViewMode.COMPARE ->
                            document.translatedText.isNotBlank()
                    }
                    FilterChip(
                        selected = !showPdfVisual && viewMode == mode,
                        onClick = {
                            showPdfVisual = false
                            onSetViewMode(mode)
                        },
                        enabled = enabled,
                        label = { Text(mode.label) },
                        modifier = Modifier.testTag("reader_mode_${mode.name.lowercase()}")
                    )
                }

                if (document.sourceFormat == DocumentFormat.PDF.name && document.sourceUri.isNotBlank()) {
                    FilterChip(
                        selected = showPdfVisual,
                        onClick = { showPdfVisual = !showPdfVisual },
                        label = { Text("Página PDF") },
                        leadingIcon = {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("reader_pdf_visual_toggle")
                    )
                }
            }

            // Barra de ações contextuais do documento
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenTranslate,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Traduzir PT-BR")
                }
                OutlinedButton(
                    onClick = { onOpenRecover(document) },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (document.pendingDoubtfulCount > 0) "Revisar (${document.pendingDoubtfulCount})"
                        else "Revisar PT-BR"
                    )
                }
                OutlinedButton(
                    onClick = onOpenExportDocx,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Exportar DOCX")
                }
            }

            if (document.isScannedPdf && document.originalText.length < 120) {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    InfoBannerCard(
                        icon = Icons.Default.Warning,
                        title = "PDF digitalizado detectado",
                        body = "Este PDF tem pouco ou nenhum texto selecionável. Use a visualização 'Página PDF' ou execute OCR local PT-BR na aba OCR.",
                        accentColor = MaterialTheme.colorScheme.tertiary
                    )
                }
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
                    Button(
                        onClick = onOpenOcr,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Ir para OCR local de PDF")
                    }
                }
            }

            if (showPdfVisual) {
                PdfVisualRendererPane(
                    pdfState = pdfVisualState,
                    onPrev = {
                        if (pdfVisualState.currentPage > 0) {
                            onLoadPdfPage(document.sourceUri, pdfVisualState.currentPage - 1)
                        }
                    },
                    onNext = {
                        if (pdfVisualState.currentPage + 1 < pdfVisualState.totalPages) {
                            onLoadPdfPage(document.sourceUri, pdfVisualState.currentPage + 1)
                        }
                    }
                )
            } else {
                // Pesquisa dentro do documento
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("reader_search_input"),
                    placeholder = { Text("Pesquisar dentro do documento...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )

                val fontFamily = if (preferences.readerMonospaceMode) JetBrainsMonoFontFamily else PlusJakartaFontFamily
                val bodySize = preferences.readerFontSizeSp.sp
                val lineHeight = (preferences.readerFontSizeSp * preferences.readerLineHeightMultiplier).sp

                if (viewMode == DocumentContentViewMode.COMPARE && document.translatedText.isNotBlank()) {
                    val origParas = remember(document.id, document.originalText, document.revisedText) {
                        (document.revisedText.ifBlank { document.originalText })
                            .split("\n\n")
                            .filter { it.isNotBlank() }
                    }
                    val transParas = remember(document.id, document.translatedText) {
                        document.translatedText.split("\n\n").filter { it.isNotBlank() }
                    }
                    val totalPairs = maxOf(origParas.size, transParas.size)
                    val filteredIndices = remember(origParas, transParas, searchQuery) {
                        (0 until totalPairs).filter { idx ->
                            if (searchQuery.isBlank()) true
                            else origParas.getOrNull(idx).orEmpty().contains(searchQuery, ignoreCase = true) ||
                                transParas.getOrNull(idx).orEmpty().contains(searchQuery, ignoreCase = true)
                        }
                    }

                    SelectionContainer {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("reader_compare_list"),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredIndices) { idx ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        StatusPill(text = "Parágrafo ${idx + 1}")
                                        Text(
                                            text = "Original:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = origParas.getOrNull(idx).orEmpty(),
                                            fontFamily = fontFamily,
                                            fontSize = (preferences.readerFontSizeSp - 1f).coerceAtLeast(13f).sp,
                                            lineHeight = lineHeight,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "Tradução PT-BR:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = transParas.getOrNull(idx).orEmpty(),
                                            fontFamily = fontFamily,
                                            fontSize = bodySize,
                                            lineHeight = lineHeight,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val displayBlocks = remember(document, blocks, viewMode, searchQuery) {
                        val baseBlocks = when (viewMode) {
                            DocumentContentViewMode.ORIGINAL -> {
                                if (blocks.isNotEmpty()) blocks
                                else listOf(DocumentBlock(type = "paragraph", text = document.originalText))
                            }
                            DocumentContentViewMode.REVISED -> {
                                val text = document.revisedText.ifBlank { document.originalText }
                                text.split("\n\n").filter { it.isNotBlank() }
                                    .map { DocumentBlock(type = "paragraph", text = it) }
                            }
                            DocumentContentViewMode.TRANSLATED, DocumentContentViewMode.COMPARE -> {
                                val text = document.translatedText
                                text.split("\n\n").filter { it.isNotBlank() }
                                    .map { DocumentBlock(type = "paragraph", text = it) }
                            }
                        }
                        if (searchQuery.isBlank()) baseBlocks
                        else baseBlocks.filter { b ->
                            b.text.contains(searchQuery, ignoreCase = true) ||
                                b.rows.any { row -> row.any { it.contains(searchQuery, ignoreCase = true) } }
                        }
                    }

                    // Carregamento progressivo em blocos (40 parágrafos por seção) para documentos com milhares de páginas
                    val chunkSize = 40
                    val totalChunks = ((displayBlocks.size - 1) / chunkSize + 1).coerceAtLeast(1)
                    val safeChunk = readingChunkIndex.coerceIn(0, totalChunks - 1)
                    val visibleBlocks = remember(displayBlocks, safeChunk) {
                        val from = safeChunk * chunkSize
                        val to = (from + chunkSize).coerceAtMost(displayBlocks.size)
                        if (from < to) displayBlocks.subList(from, to) else emptyList()
                    }

                    if (searchQuery.isNotBlank()) {
                        Text(
                            text = "${displayBlocks.size} bloco(s) correspondente(s) a \"$searchQuery\"",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                        )
                    }

                    if (totalChunks > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val prev = (safeChunk - 1).coerceAtLeast(0)
                                    readingChunkIndex = prev
                                    onSaveReadingPosition(document.id, 0, prev)
                                },
                                enabled = safeChunk > 0,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Seção anterior")
                                Text("Anterior")
                            }
                            StatusPill(text = "Seção ${safeChunk + 1} / $totalChunks")
                            OutlinedButton(
                                onClick = {
                                    val next = (safeChunk + 1).coerceAtMost(totalChunks - 1)
                                    readingChunkIndex = next
                                    onSaveReadingPosition(document.id, 0, next)
                                },
                                enabled = safeChunk + 1 < totalChunks,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Próxima")
                                Icon(Icons.Default.ChevronRight, contentDescription = "Próxima seção")
                            }
                        }
                    }

                    SelectionContainer {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .testTag("reader_content_list"),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(visibleBlocks) { block ->
                                when (block.type) {
                                    "heading1" -> Text(
                                        text = block.text,
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontSize = (preferences.readerFontSizeSp + 5f).sp
                                        ),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    "heading2" -> Text(
                                        text = block.text,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontSize = (preferences.readerFontSizeSp + 2.5f).sp
                                        ),
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    "table" -> ReaderTableBlock(rows = block.rows)
                                    "image" -> {
                                        val path = block.imagePath
                                        if (!path.isNullOrBlank() && File(path).exists()) {
                                            AsyncImage(
                                                model = File(path),
                                                contentDescription = "Imagem embutida do documento",
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 320.dp)
                                                    .clip(RoundedCornerShape(12.dp)),
                                                contentScale = ContentScale.Fit
                                            )
                                        }
                                    }
                                    else -> Text(
                                        text = block.text,
                                        fontFamily = fontFamily,
                                        fontSize = bodySize,
                                        lineHeight = lineHeight,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReaderTableBlock(rows: List<List<String>>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(8.dp)
        ) {
            rows.forEachIndexed { rowIdx, row ->
                Row(
                    modifier = Modifier
                        .background(
                            if (rowIdx == 0) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.surfaceContainerLow
                        )
                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    row.forEach { cell ->
                        Text(
                            text = cell,
                            style = if (rowIdx == 0) MaterialTheme.typography.labelLarge
                            else MaterialTheme.typography.bodySmall,
                            fontWeight = if (rowIdx == 0) FontWeight.SemiBold else FontWeight.Normal,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .width(140.dp)
                                .padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfVisualRendererPane(
    pdfState: PdfVisualState,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onPrev,
                enabled = pdfState.currentPage > 0 && !pdfState.isLoading,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Página anterior")
                Text("Anterior")
            }
            StatusPill(text = "Página ${pdfState.currentPage + 1} / ${pdfState.totalPages}")
            OutlinedButton(
                onClick = onNext,
                enabled = pdfState.currentPage + 1 < pdfState.totalPages && !pdfState.isLoading,
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("Próxima")
                Icon(Icons.Default.ChevronRight, contentDescription = "Próxima página")
            }
        }

        Surface(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                when {
                    pdfState.isLoading -> CircularProgressIndicator()
                    pdfState.error != null -> Text(
                        text = pdfState.error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(20.dp)
                    )
                    pdfState.bitmap != null -> Image(
                        bitmap = pdfState.bitmap.asImageBitmap(),
                        contentDescription = "Página ${pdfState.currentPage + 1} do PDF",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }
    }
}
