package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.DocumentEntity
import com.example.data.model.DocumentBlock
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.LeitorWordScrollableTabs
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.LibraryUiState

@Composable
fun LibraryScreen(
    state: LibraryUiState,
    documents: List<DocumentEntity>,
    decodeBlocks: (DocumentEntity) -> List<DocumentBlock>,
    onSelectTab: (Int) -> Unit,
    onUpdateFilters: (String?, String?, Boolean?) -> Unit,
    onSelectBook: (DocumentEntity, Boolean) -> Unit,
    onUpdateEditFields: (String?, String?, String?) -> Unit,
    onSaveEdits: () -> Unit,
    onOpenInReader: (Long) -> Unit,
    onSendToDarkMoon: (DocumentEntity) -> Unit,
    onToggleFavorite: (DocumentEntity) -> Unit,
    onDeleteDocument: (Long) -> Unit,
    onImportClick: () -> Unit,
    onBack: () -> Unit
) {
    val tabs = listOf("Capítulos", "Leitura e edição")
    val formats = listOf("TODOS", "PDF", "DOCX", "EPUB", "TXT", "HTML", "WEB", "OCR_IMAGE")
    val filtered = remember(documents, state.searchQuery, state.selectedFormatFilter, state.favoritesOnly) {
        documents.filter { doc ->
            val matchQuery = state.searchQuery.isBlank() ||
                doc.title.contains(state.searchQuery, ignoreCase = true) ||
                doc.originalText.contains(state.searchQuery, ignoreCase = true) ||
                doc.folderTag.contains(state.searchQuery, ignoreCase = true)
            val matchFormat = state.selectedFormatFilter == "TODOS" || doc.sourceFormat == state.selectedFormatFilter
            val matchFav = !state.favoritesOnly || doc.isFavorite
            matchQuery && matchFormat && matchFav
        }
    }

    val selectedBook = remember(documents, state.selectedBookId) {
        documents.firstOrNull { it.id == state.selectedBookId } ?: documents.firstOrNull()
    }
    val selectedBookChapters = remember(selectedBook?.id, selectedBook?.blocksJson) {
        selectedBook?.let { decodeBlocks(it).filter { b -> b.type == "heading1" || b.type == "heading2" } }.orEmpty()
    }

    AdaptivePageContainer {
        Column(modifier = Modifier.fillMaxSize()) {
            SectionHeader(
                title = "Minha biblioteca",
                subtitle = "${filtered.size} de ${documents.size} livro(s) salvos localmente (2 abas)",
                onBack = onBack
            )

            LeitorWordScrollableTabs(
                tabs = tabs,
                selectedIndex = state.selectedTab,
                onSelectTab = onSelectTab,
                testTagPrefix = "library"
            )

            when (state.selectedTab) {
                // ABA 0: Capítulos (Catálogo + Índice de capítulos do livro selecionado)
                0 -> {
                    OutlinedTextField(
                        value = state.searchQuery,
                        onValueChange = { onUpdateFilters(it, null, null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .testTag("library_search_input"),
                        placeholder = { Text("Buscar por título, pasta ou texto...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = state.favoritesOnly,
                            onClick = { onUpdateFilters(null, null, !state.favoritesOnly) },
                            label = { Text("Favoritos") },
                            leadingIcon = {
                                Icon(
                                    if (state.favoritesOnly) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        )
                        formats.forEach { fmt ->
                            FilterChip(
                                selected = state.selectedFormatFilter == fmt,
                                onClick = { onUpdateFilters(null, fmt, null) },
                                label = { Text(fmt) }
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("library_list"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (filtered.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    icon = Icons.Default.LibraryBooks,
                                    title = if (documents.isEmpty()) "Biblioteca vazia" else "Nenhum resultado encontrado",
                                    description = if (documents.isEmpty()) {
                                        "Importe PDF, DOCX, EPUB, TXT, HTML ou ZIP para construir sua biblioteca privada."
                                    } else {
                                        "Tente limpar o filtro ou buscar por outra palavra-chave."
                                    },
                                    actionLabel = if (documents.isEmpty()) "Importar livros" else null,
                                    onAction = if (documents.isEmpty()) onImportClick else null
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { doc ->
                                val isSelected = selectedBook?.id == doc.id
                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectBook(doc, false) }
                                        .testTag("library_doc_${doc.id}"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh
                                        else MaterialTheme.colorScheme.surfaceContainer
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(
                                                    text = doc.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    StatusPill(text = doc.sourceFormat)
                                                    StatusPill(
                                                        text = doc.folderTag,
                                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                                        contentColor = MaterialTheme.colorScheme.secondary
                                                    )
                                                    StatusPill(
                                                        text = "${doc.wordCount} pal.",
                                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    if (doc.translatedText.isNotBlank()) StatusPill(text = "PT-BR")
                                                }
                                            }
                                            IconButton(onClick = { onToggleFavorite(doc) }, modifier = Modifier.size(48.dp)) {
                                                Icon(
                                                    imageVector = if (doc.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                                    contentDescription = "Alternar favorito",
                                                    tint = if (doc.isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { onDeleteDocument(doc.id) }, modifier = Modifier.size(48.dp)) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.tertiary)
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { onOpenInReader(doc.id) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 44.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Ler")
                                            }
                                            OutlinedButton(
                                                onClick = { onSelectBook(doc, true) },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 44.dp)
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Editar")
                                            }
                                            OutlinedButton(
                                                onClick = { onSendToDarkMoon(doc) },
                                                modifier = Modifier.heightIn(min = 44.dp)
                                            ) {
                                                Icon(Icons.Default.NightlightRound, contentDescription = "Enviar para Dark Moon", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            if (selectedBook != null && selectedBookChapters.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Sumário / capítulos detectados em '${selectedBook.title}' (${selectedBookChapters.size})",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                items(selectedBookChapters.take(25)) { heading ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectBook(selectedBook, true) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                                    ) {
                                        Text(
                                            text = "• ${heading.text}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // ABA 1: Leitura e edição
                1 -> {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (selectedBook == null) {
                            item {
                                EmptyStatePanel(
                                    icon = Icons.Default.Edit,
                                    title = "Nenhum livro selecionado",
                                    description = "Selecione um documento na aba 'Capítulos' para ler e editar seu texto, título e pasta.",
                                    actionLabel = "Ver capítulos",
                                    onAction = { onSelectTab(0) }
                                )
                            }
                        } else {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = onSaveEdits,
                                        enabled = state.isDirty,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("library_save_edit_button")
                                    ) {
                                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Salvar edição")
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenInReader(selectedBook.id) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Text("Abrir no Leitor")
                                    }
                                }
                            }
                            item {
                                OutlinedTextField(
                                    value = state.editTitle,
                                    onValueChange = { onUpdateEditFields(it, null, null) },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Título do livro") },
                                    singleLine = true
                                )
                            }
                            item {
                                OutlinedTextField(
                                    value = state.editFolderTag,
                                    onValueChange = { onUpdateEditFields(null, it, null) },
                                    modifier = Modifier.fillMaxWidth(),
                                    label = { Text("Pasta / coleção") },
                                    singleLine = true
                                )
                            }
                            item {
                                OutlinedTextField(
                                    value = state.editText,
                                    onValueChange = { onUpdateEditFields(null, null, it) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 260.dp)
                                        .testTag("library_edit_text_input"),
                                    label = { Text("Texto revisado (o original permanece preservado em snapshot)") }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
