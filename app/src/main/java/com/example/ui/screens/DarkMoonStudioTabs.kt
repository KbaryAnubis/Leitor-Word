package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.db.DarkMoonWorkEntity
import com.example.data.db.DocumentEntity
import com.example.data.model.DarkMoonPreset
import com.example.data.prefs.UserPreferences
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.viewmodel.DarkMoonUiState
import java.io.File

private val WORK_STATUSES = listOf("EM_ANDAMENTO", "REVISAO", "CONCLUIDO", "ARQUIVADO")
private val CHAPTER_STATUSES = listOf("RASCUNHO", "CAPTURADO", "REVISADO", "TRADUZIDO", "FINALIZADO")
private val COVER_STYLES = listOf(
    "AMETHYST" to "Ametista",
    "OBSIDIAN" to "Obsidiana",
    "CRIMSON" to "Carmesim"
)

@Composable
internal fun DarkMoonSearchTab(
    state: DarkMoonUiState,
    works: List<DarkMoonWorkEntity>,
    libraryDocuments: List<DocumentEntity>,
    onSearchQueryChange: (String) -> Unit,
    onCreateWork: (String, String, String) -> Unit,
    onImportFromLibrary: (DocumentEntity) -> Unit,
    onSelectWork: (DarkMoonWorkEntity) -> Unit,
    onDeleteWork: (Long) -> Unit,
    onJumpToInfo: () -> Unit
) {
    var quickTitle by remember { mutableStateOf("") }
    var quickAuthor by remember { mutableStateOf("") }
    var quickCollection by remember { mutableStateOf("Geral") }
    var showLibraryPicker by remember { mutableStateOf(false) }

    val filtered = remember(works, state.searchQuery) {
        val q = state.searchQuery.trim().lowercase()
        if (q.isBlank()) works
        else works.filter {
            it.title.lowercase().contains(q) ||
                it.author.lowercase().contains(q) ||
                it.collectionName.lowercase().contains(q) ||
                it.tags.lowercase().contains(q)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pesquisar obras Dark Moon",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    label = { Text("Buscar por título, autor, coleção ou tag") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dark_moon_search_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showLibraryPicker = !showLibraryPicker },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dark_moon_toggle_import_library")
                    ) {
                        Icon(Icons.Filled.LibraryAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (showLibraryPicker) "Ocultar biblioteca" else "Importar da biblioteca")
                    }
                }
            }
        }

        if (showLibraryPicker) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Importar livro da Minha Biblioteca (${libraryDocuments.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (libraryDocuments.isEmpty()) {
                        Text(
                            text = "Nenhum documento na biblioteca local ainda. Importe livros ou capture um site primeiro.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        libraryDocuments.take(8).forEach { doc ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onImportFromLibrary(doc)
                                        showLibraryPicker = false
                                    }
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${doc.sourceFormat} • ${doc.pageCount} pág. • Pasta: ${doc.folderTag}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(Icons.Filled.Add, contentDescription = "Importar", tint = MaterialTheme.colorScheme.primary)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Nova obra no catálogo Dark Moon",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedTextField(
                    value = quickTitle,
                    onValueChange = { quickTitle = it },
                    label = { Text("Título da obra") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dark_moon_new_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quickAuthor,
                        onValueChange = { quickAuthor = it },
                        label = { Text("Autor") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = quickCollection,
                        onValueChange = { quickCollection = it },
                        label = { Text("Coleção") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        onCreateWork(quickTitle, quickAuthor, quickCollection)
                        quickTitle = ""
                        quickAuthor = ""
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dark_moon_create_work_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Criar obra Dark Moon")
                }
            }
        }

        Text(
            text = "Catálogo cadastrado (${filtered.size})",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.secondary
        )

        if (filtered.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Text(
                    text = "Nenhuma obra encontrada. Crie uma obra nova acima ou importe um documento da biblioteca.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            filtered.forEach { work ->
                val isSelected = work.id == state.selectedWorkId
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelectWork(work)
                            onJumpToInfo()
                        }
                        .testTag("dark_moon_work_card_${work.id}"),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        else MaterialTheme.colorScheme.surfaceContainer
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (work.coverImagePath.isNotBlank() && File(work.coverImagePath).exists()) {
                            AsyncImage(
                                model = File(work.coverImagePath),
                                contentDescription = "Capa de ${work.title}",
                                modifier = Modifier
                                    .size(width = 48.dp, height = 72.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.size(width = 48.dp, height = 72.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.Book,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = work.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${work.author.ifBlank { "Autor não informado" }} • ${work.collectionName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Status: ${work.status} • Idioma: ${work.language}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(onClick = { onDeleteWork(work.id) }) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Excluir obra",
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DarkMoonCoverPngTab(
    state: DarkMoonUiState,
    onSetCoverStyle: (String) -> Unit,
    onGenerateCoverPng: () -> Unit,
    onLaunchPhotoPicker: () -> Unit,
    onLaunchExportCoverPng: () -> Unit
) {
    val hasCoverFile = state.coverImagePath.isNotBlank() && File(state.coverImagePath).exists()
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.selectedWorkId == null) {
            DarkMoonNoSelectionBanner()
            return
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Capa PNG — ${state.editTitle.ifBlank { "Obra ativa" }}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.fillMaxWidth()
                )
                if (hasCoverFile) {
                    AsyncImage(
                        model = File(state.coverImagePath),
                        contentDescription = "Pré-visualização da capa PNG",
                        modifier = Modifier
                            .height(260.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                    Text(
                        text = "Arquivo PNG local: ${File(state.coverImagePath).length() / 1024} KB (900×1350 ou importada)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(16.dp)
                        ) {
                            Icon(
                                Icons.Filled.Image,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Nenhuma capa PNG vinculada ainda.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Gere uma capa nativa 900×1350 PNG ou importe uma imagem da galeria.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    text = "Estilo da capa gerada",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    COVER_STYLES.forEach { (key, label) ->
                        FilterChip(
                            selected = state.coverStyle == key,
                            onClick = { onSetCoverStyle(key) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("dark_moon_cover_style_${key.lowercase()}")
                        )
                    }
                }

                Button(
                    onClick = onGenerateCoverPng,
                    enabled = !state.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dark_moon_generate_cover_button")
                ) {
                    if (state.isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("Gerar capa PNG (900×1350)")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onLaunchPhotoPicker,
                        enabled = !state.isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dark_moon_import_cover_button")
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Importar galeria")
                    }
                    OutlinedButton(
                        onClick = onLaunchExportCoverPng,
                        enabled = hasCoverFile && !state.isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dark_moon_export_cover_button")
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Salvar PNG")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DarkMoonInfoTab(
    state: DarkMoonUiState,
    preferences: UserPreferences,
    onUpdateFields: (
        title: String?, author: String?, collection: String?, status: String?,
        language: String?, genre: String?, tags: String?, synopsis: String?,
        sourceUrl: String?, notes: String?
    ) -> Unit,
    onSaveMetadata: () -> Unit,
    onSetDarkMoonEnabled: (Boolean) -> Unit,
    onSetPreset: (DarkMoonPreset) -> Unit,
    onSetScreenDim: (Float) -> Unit,
    onSetWarmFilter: (Float) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetLineHeight: (Float) -> Unit,
    onSetMonospace: (Boolean) -> Unit
) {
    var expandVisualComfort by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (state.selectedWorkId != null) "Metadados da obra selecionada" else "Nova obra (salve para cadastrar)",
                    style = MaterialTheme.typography.titleMedium
                )
                OutlinedTextField(
                    value = state.editTitle,
                    onValueChange = { onUpdateFields(it, null, null, null, null, null, null, null, null, null) },
                    label = { Text("Título") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dark_moon_info_title")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.editAuthor,
                        onValueChange = { onUpdateFields(null, it, null, null, null, null, null, null, null, null) },
                        label = { Text("Autor") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.editCollection,
                        onValueChange = { onUpdateFields(null, null, it, null, null, null, null, null, null, null) },
                        label = { Text("Coleção") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(text = "Status editorial", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    WORK_STATUSES.forEach { st ->
                        FilterChip(
                            selected = state.editStatus == st,
                            onClick = { onUpdateFields(null, null, null, st, null, null, null, null, null, null) },
                            label = { Text(st) }
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = state.editLanguage,
                        onValueChange = { onUpdateFields(null, null, null, null, it, null, null, null, null, null) },
                        label = { Text("Idioma") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = state.editGenre,
                        onValueChange = { onUpdateFields(null, null, null, null, null, it, null, null, null, null) },
                        label = { Text("Gênero") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = state.editTags,
                    onValueChange = { onUpdateFields(null, null, null, null, null, null, it, null, null, null) },
                    label = { Text("Tags (separadas por vírgula)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.editSourceUrl,
                    onValueChange = { onUpdateFields(null, null, null, null, null, null, null, null, it, null) },
                    label = { Text("URL / Origem de referência") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.editSynopsis,
                    onValueChange = { onUpdateFields(null, null, null, null, null, null, null, it, null, null) },
                    label = { Text("Sinopse") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = state.editNotes,
                    onValueChange = { onUpdateFields(null, null, null, null, null, null, null, null, null, it) },
                    label = { Text("Notas editoriais / observações") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = onSaveMetadata,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dark_moon_save_info_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Salvar informações da obra")
                }
            }
        }

        // Preserva integralmente os controles visuais Dark Moon OLED criados no Android
        DarkMoonVisualComfortCard(
            preferences = preferences,
            expanded = expandVisualComfort,
            onToggleExpanded = { expandVisualComfort = !expandVisualComfort },
            onSetDarkMoonEnabled = onSetDarkMoonEnabled,
            onSetPreset = onSetPreset,
            onSetScreenDim = onSetScreenDim,
            onSetWarmFilter = onSetWarmFilter,
            onSetFontSize = onSetFontSize,
            onSetLineHeight = onSetLineHeight,
            onSetMonospace = onSetMonospace
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DarkMoonChaptersTab(
    state: DarkMoonUiState,
    onNewChapterTitleChange: (String) -> Unit,
    onNewChapterContentChange: (String) -> Unit,
    onAddChapter: () -> Unit,
    onUpdateChapterStatus: (String, String) -> Unit,
    onMoveChapter: (String, Boolean) -> Unit,
    onDeleteChapter: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.selectedWorkId == null) {
            DarkMoonNoSelectionBanner()
            return
        }
        val finalizedCount = state.chapters.count { it.status == "FINALIZADO" || it.status == "TRADUZIDO" }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = state.editTitle.ifBlank { "Obra ativa" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${state.chapters.size} capítulo(s) • $finalizedCount traduzido(s)/finalizado(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Adicionar capítulo", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = state.newChapterTitle,
                    onValueChange = onNewChapterTitleChange,
                    label = { Text("Título do capítulo") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dark_moon_new_chapter_title")
                )
                OutlinedTextField(
                    value = state.newChapterContent,
                    onValueChange = onNewChapterContentChange,
                    label = { Text("Conteúdo do capítulo") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = onAddChapter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dark_moon_add_chapter_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Adicionar capítulo à obra")
                }
            }
        }

        state.chapters.forEachIndexed { idx, chapter ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${idx + 1}. ${chapter.title}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${chapter.content.length} caracteres",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { onMoveChapter(chapter.id, true) },
                                enabled = idx > 0
                            ) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = "Subir capítulo")
                            }
                            IconButton(
                                onClick = { onMoveChapter(chapter.id, false) },
                                enabled = idx < state.chapters.lastIndex
                            ) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = "Descer capítulo")
                            }
                            IconButton(onClick = { onDeleteChapter(chapter.id) }) {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = "Remover capítulo",
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }

                    if (chapter.content.isNotBlank()) {
                        Text(
                            text = chapter.content.take(180) + if (chapter.content.length > 180) "…" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CHAPTER_STATUSES.forEach { st ->
                            FilterChip(
                                selected = chapter.status == st,
                                onClick = { onUpdateChapterStatus(chapter.id, st) },
                                label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DarkMoonDocxTab(
    state: DarkMoonUiState,
    onSetDocxOptions: (includeCover: Boolean, includeSynopsis: Boolean) -> Unit,
    onLaunchExportDocx: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.selectedWorkId == null) {
            DarkMoonNoSelectionBanner()
            return
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Gerar DOCX Dark Moon (Compactação Máxima Sem Perdas)",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Obra: ${state.editTitle} • ${state.chapters.size} capítulo(s) • " +
                        if (state.coverImagePath.isNotBlank()) "Capa PNG pronta" else "Sem capa PNG",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Embutir capa PNG no início do DOCX", modifier = Modifier.weight(1f))
                    Switch(
                        checked = state.docxIncludeCover,
                        onCheckedChange = { onSetDocxOptions(it, state.docxIncludeSynopsis) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Incluir página de sinopse e metadados", modifier = Modifier.weight(1f))
                    Switch(
                        checked = state.docxIncludeSynopsis,
                        onCheckedChange = { onSetDocxOptions(state.docxIncludeCover, it) }
                    )
                }

                Text(
                    text = "Usa a formatação configurada em Exportar DOCX (fonte, corpo, margens e DEFLATE nível 9 com verificação OOXML automática).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = onLaunchExportDocx,
                    enabled = !state.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dark_moon_export_docx_button")
                ) {
                    Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Gerar e salvar DOCX Dark Moon")
                }
            }
        }
    }
}

@Composable
internal fun DarkMoonGenerateFilesTab(
    state: DarkMoonUiState,
    onExportFormat: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.selectedWorkId == null) {
            DarkMoonNoSelectionBanner()
            return
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Gerar arquivos da obra — ${state.editTitle}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Exporte a obra ativa em formatos portáveis ou no pacote completo compactado com manifesto SHA-256.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Button(
                    onClick = { onExportFormat("ZIP") },
                    enabled = !state.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dark_moon_export_zip_button")
                ) {
                    Icon(Icons.Filled.FolderZip, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pacote completo (.zip: DOCX + TXT + MD + HTML + Capa + SHA-256)")
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onExportFormat("TXT") },
                        enabled = !state.isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dark_moon_export_txt_button")
                    ) {
                        Text("TXT UTF-8")
                    }
                    OutlinedButton(
                        onClick = { onExportFormat("MD") },
                        enabled = !state.isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dark_moon_export_md_button")
                    ) {
                        Text("Markdown (.md)")
                    }
                }
                OutlinedButton(
                    onClick = { onExportFormat("HTML") },
                    enabled = !state.isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dark_moon_export_html_button")
                ) {
                    Text("HTML Estilizado Dark Moon (.html)")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DarkMoonCollectionTab(
    state: DarkMoonUiState,
    works: List<DarkMoonWorkEntity>,
    onSelectCollectionFilter: (String) -> Unit,
    onOpenWork: (DarkMoonWorkEntity) -> Unit
) {
    val collections = remember(works) {
        listOf("TODAS") + works.map { it.collectionName.ifBlank { "Geral" } }.distinct().sorted()
    }
    val grouped = remember(works, state.selectedCollectionFilter) {
        val base = if (state.selectedCollectionFilter == "TODAS") works
        else works.filter { it.collectionName.ifBlank { "Geral" } == state.selectedCollectionFilter }
        base.groupBy { it.collectionName.ifBlank { "Geral" } }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.CollectionsBookmark, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Coleções Dark Moon (${collections.size - 1} coleção/ões)",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    collections.forEach { col ->
                        FilterChip(
                            selected = state.selectedCollectionFilter == col,
                            onClick = { onSelectCollectionFilter(col) },
                            label = { Text(col) }
                        )
                    }
                }
            }
        }

        if (grouped.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
            ) {
                Text(
                    text = "Nenhuma obra nesta coleção ainda. Cadastre ou importe obras na aba Pesquisa.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            grouped.forEach { (colName, items) ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val withCover = items.count { it.coverImagePath.isNotBlank() && File(it.coverImagePath).exists() }
                        Text(
                            text = "$colName — ${items.size} obra(s) ($withCover com capa PNG)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        items.forEach { w ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenWork(w) }
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(w.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "${w.author.ifBlank { "Sem autor" }} • ${w.status}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Abrir",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DarkMoonNoSelectionBanner() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Text(
            text = "Selecione ou crie uma obra na aba Pesquisa (ou importe um livro da Minha Biblioteca) para usar esta aba.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
internal fun DarkMoonVisualComfortCard(
    preferences: UserPreferences,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onSetDarkMoonEnabled: (Boolean) -> Unit,
    onSetPreset: (DarkMoonPreset) -> Unit,
    onSetScreenDim: (Float) -> Unit,
    onSetWarmFilter: (Float) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetLineHeight: (Float) -> Unit,
    onSetMonospace: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleExpanded() },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tema Dark Moon OLED & Conforto Visual",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (expanded) "Toque para recolher presets OLED e tipografia"
                        else "Preset: ${preferences.darkMoonPreset.label} • Fonte: ${preferences.readerFontSizeSp.toInt()}sp (toque para ajustar)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = preferences.darkMoonEnabled,
                    onCheckedChange = onSetDarkMoonEnabled,
                    modifier = Modifier.testTag("dark_moon_master_switch")
                )
            }

            if (expanded) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DarkMoonPreset.entries.forEach { preset ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSetDarkMoonEnabled(true)
                                onSetPreset(preset)
                            }
                            .padding(vertical = 4.dp)
                            .testTag("dark_moon_preset_${preset.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = preferences.darkMoonPreset == preset,
                            onClick = {
                                onSetDarkMoonEnabled(true)
                                onSetPreset(preset)
                            }
                        )
                        Column(modifier = Modifier.padding(start = 6.dp)) {
                            Text(preset.label, style = MaterialTheme.typography.titleSmall)
                            Text(
                                preset.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Text(
                    "Atenuação extra de brilho: ${(preferences.screenDimAmount * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Slider(value = preferences.screenDimAmount, onValueChange = onSetScreenDim, valueRange = 0f..0.45f)

                Text(
                    "Filtro quente noturno: ${(preferences.warmFilterAmount * 100).toInt()}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Slider(value = preferences.warmFilterAmount, onValueChange = onSetWarmFilter, valueRange = 0f..0.35f)

                Text(
                    "Tamanho da fonte no Leitor: ${preferences.readerFontSizeSp.toInt()} sp",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Slider(value = preferences.readerFontSizeSp, onValueChange = onSetFontSize, valueRange = 13f..28f)

                Text(
                    "Espaçamento entre linhas: ${"%.1f".format(preferences.readerLineHeightMultiplier)}x",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Slider(value = preferences.readerLineHeightMultiplier, onValueChange = onSetLineHeight, valueRange = 1.2f..2.2f)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Fonte monoespaçada (inspeção técnica)", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = preferences.readerMonospaceMode, onCheckedChange = onSetMonospace)
                }

                Text(
                    text = "Prévia: O modo Dark Moon reduz o ofuscamento durante revisões PT-BR e leitura prolongada.",
                    fontFamily = if (preferences.readerMonospaceMode) JetBrainsMonoFontFamily else PlusJakartaFontFamily,
                    fontSize = preferences.readerFontSizeSp.sp,
                    lineHeight = (preferences.readerFontSizeSp * preferences.readerLineHeightMultiplier).sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }
    }
}
