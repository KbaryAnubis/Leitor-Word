package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.DocumentEntity
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill

@Composable
fun LibraryScreen(
    documents: List<DocumentEntity>,
    onOpenDocument: (Long) -> Unit,
    onToggleFavorite: (DocumentEntity) -> Unit,
    onDeleteDocument: (Long) -> Unit,
    onImportClick: () -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("TODOS") }
    var favoritesOnly by remember { mutableStateOf(false) }

    val formats = listOf("TODOS", "PDF", "DOCX", "EPUB", "TXT", "HTML", "WEB", "OCR_IMAGE")
    val filtered = remember(documents, query, selectedFilter, favoritesOnly) {
        documents.filter { doc ->
            val matchQuery = query.isBlank() ||
                doc.title.contains(query, ignoreCase = true) ||
                doc.originalText.contains(query, ignoreCase = true) ||
                doc.folderTag.contains(query, ignoreCase = true)
            val matchFormat = selectedFilter == "TODOS" || doc.sourceFormat == selectedFilter
            val matchFav = !favoritesOnly || doc.isFavorite
            matchQuery && matchFormat && matchFav
        }
    }

    AdaptivePageContainer {
        Column(modifier = Modifier.fillMaxSize()) {
            SectionHeader(
                title = "Minha biblioteca",
                subtitle = "${filtered.size} de ${documents.size} documento(s) salvos localmente (Room/SQLite)",
                onBack = onBack
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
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
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                    label = { Text("Favoritos") },
                    leadingIcon = {
                        Icon(
                            if (favoritesOnly) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
                formats.forEach { fmt ->
                    FilterChip(
                        selected = selectedFilter == fmt,
                        onClick = { selectedFilter = fmt },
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
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenDocument(doc.id) }
                                .testTag("library_doc_${doc.id}"),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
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
                                            text = "${doc.wordCount} pal.",
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (doc.translatedText.isNotBlank()) {
                                            StatusPill(text = "PT-BR")
                                        }
                                        if (doc.pendingDoubtfulCount > 0) {
                                            StatusPill(
                                                text = "${doc.pendingDoubtfulCount} duvid.",
                                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = { onToggleFavorite(doc) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (doc.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = "Alternar favorito",
                                        tint = if (doc.isFavorite) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteDocument(doc.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Excluir documento",
                                        tint = MaterialTheme.colorScheme.tertiary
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
