package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.WebIndexEntity
import com.example.data.model.TranslationLanguageInfo
import com.example.data.prefs.UserPreferences
import com.example.engine.PtBrLanguageEngine
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.LeitorWordScrollableTabs
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.WebCaptureUiState
import com.google.mlkit.nl.translate.TranslateLanguage

@Composable
fun WebCaptureScreen(
    state: WebCaptureUiState,
    savedIndices: List<WebIndexEntity>,
    languages: List<TranslationLanguageInfo>,
    preferences: UserPreferences,
    onSelectTab: (Int) -> Unit,
    onUpdateUrl: (String) -> Unit,
    onUpdateBookTitle: (String) -> Unit,
    onCapture: () -> Unit,
    onToggleChapterLink: (Int) -> Unit,
    onCaptureSelectedChapters: () -> Unit,
    onSaveIndex: () -> Unit,
    onLoadIndex: (WebIndexEntity) -> Unit,
    onDeleteIndex: (Long) -> Unit,
    onUpdateOptions: (Boolean?, String?, Boolean?, String?, Boolean?) -> Unit,
    onSaveToLibrary: () -> Unit,
    onExportDocx: (Uri) -> Unit,
    onSetUserAgent: (String) -> Unit,
    onSetTimeout: (Int) -> Unit,
    onSetFollowRedirects: (Boolean) -> Unit,
    onOpenReader: () -> Unit,
    onBack: () -> Unit
) {
    val tabs = listOf(
        "Livro e capítulos",
        "Tradução",
        "Saída",
        "Prévia completa",
        "Avançado"
    )

    val exportDocxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        )
    ) { uri ->
        if (uri != null) onExportDocx(uri)
    }

    AdaptivePageContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("web_capture_screen")
        ) {
            SectionHeader(
                title = "Capturar site",
                subtitle = "Extração ética de páginas e capítulos públicos autorizados (5 abas)",
                onBack = onBack
            )

            LeitorWordScrollableTabs(
                tabs = tabs,
                selectedIndex = state.selectedTab,
                onSelectTab = onSelectTab,
                testTagPrefix = "web_capture"
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (state.selectedTab) {
                    // ABA 0: Livro e capítulos
                    0 -> {
                        item {
                            InfoBannerCard(
                                icon = Icons.Default.GppGood,
                                title = "Política de captura ética e autorizada",
                                body = "O LeitorWord captura apenas conteúdo público e visível. Não contorna DRM, logins, paywalls, captchas ou bloqueios HTTP (401/403/451)."
                            )
                        }
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = state.bookTitleInput,
                                        onValueChange = onUpdateBookTitle,
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Título do livro / coleção (opcional)") },
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = state.urlInput,
                                        onValueChange = onUpdateUrl,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("web_capture_url_input"),
                                        label = { Text("URL pública da página ou índice (HTTPS)") },
                                        placeholder = { Text("https://pt.wikipedia.org/wiki/...") },
                                        leadingIcon = { Icon(Icons.Default.Language, contentDescription = null) },
                                        singleLine = true
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Button(
                                            onClick = onCapture,
                                            enabled = !state.isFetching && state.urlInput.isNotBlank(),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 50.dp)
                                                .testTag("web_capture_fetch_button")
                                        ) {
                                            if (state.isFetching) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(18.dp),
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.onPrimary
                                                )
                                            } else {
                                                Text("Capturar página")
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = onSaveIndex,
                                            enabled = state.urlInput.isNotBlank(),
                                            modifier = Modifier
                                                .heightIn(min = 50.dp)
                                                .testTag("web_capture_save_index_button")
                                        ) {
                                            Icon(Icons.Default.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Salvar índice")
                                        }
                                    }
                                }
                            }
                        }

                        if (state.blockedReason != null) {
                            item {
                                InfoBannerCard(
                                    icon = Icons.Default.Shield,
                                    title = "Página protegida — captura recusada",
                                    body = state.blockedReason,
                                    accentColor = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                        if (state.errorMessage != null) {
                            item {
                                InfoBannerCard(
                                    icon = Icons.Default.Language,
                                    title = "Erro ao acessar página",
                                    body = state.errorMessage,
                                    accentColor = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }

                        if (state.discoveredLinks.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Capítulos/links públicos (${state.discoveredLinks.count { it.selected }} selecionados)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Button(
                                        onClick = onCaptureSelectedChapters,
                                        enabled = !state.isFetching && state.discoveredLinks.any { it.selected },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Capturar selecionados")
                                    }
                                }
                            }
                            itemsIndexed(state.discoveredLinks) { idx, link ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = link.selected,
                                            onCheckedChange = { onToggleChapterLink(idx) }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = link.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = link.url,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (savedIndices.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Índices salvos localmente (${savedIndices.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            items(savedIndices, key = { it.id }) { idxEntity ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(idxEntity.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(idxEntity.baseUrl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        OutlinedButton(
                                            onClick = { onLoadIndex(idxEntity) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) { Text("Carregar") }
                                        IconButton(onClick = { onDeleteIndex(idxEntity.id) }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remover índice", tint = MaterialTheme.colorScheme.tertiary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ABA 1: Tradução
                    1 -> {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Traduzir automaticamente para PT-BR ao salvar", style = MaterialTheme.typography.titleSmall)
                                            Text("Enfileira tradução on-device ML Kit em segundo plano (somente se o modelo local estiver baixado).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = state.autoTranslatePtBr,
                                            onCheckedChange = { onUpdateOptions(it, null, null, null, null) }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Aplicar glossário PT-BR da biblioteca", style = MaterialTheme.typography.bodyMedium)
                                            Text("Protege nomes próprios e termos cadastrados no Tradutor → Glossário.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = state.applyGlossary,
                                            onCheckedChange = { onUpdateOptions(null, null, it, null, null) }
                                        )
                                    }
                                    Text("Idioma de origem da página", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        languages.filter { it.code != TranslateLanguage.PORTUGUESE }.forEach { lang ->
                                            FilterChip(
                                                selected = state.sourceLangCode == lang.code,
                                                onClick = { onUpdateOptions(null, lang.code, null, null, null) },
                                                label = { Text(if (lang.isDownloaded) "${lang.displayName} ✓" else lang.displayName) }
                                            )
                                        }
                                    }
                                    InfoBannerCard(
                                        icon = Icons.Default.Translate,
                                        title = "Destino exclusivo: Português Brasileiro (PT-BR)",
                                        body = "O texto original capturado permanece sempre intacto no banco local."
                                    )
                                }
                            }
                        }
                    }

                    // ABA 2: Saída
                    2 -> {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedTextField(
                                        value = state.outputFolderTag,
                                        onValueChange = { onUpdateOptions(null, null, null, it, null) },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Pasta / tag na Minha Biblioteca") },
                                        singleLine = true
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Revisão conservadora PT-BR ao salvar", style = MaterialTheme.typography.bodyMedium)
                                            Text("Corrige mojibake e espaços mantendo o texto original preservado.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Switch(
                                            checked = state.autoRecoverPtBr,
                                            onCheckedChange = { onUpdateOptions(null, null, null, null, it) }
                                        )
                                    }
                                    Button(
                                        onClick = onSaveToLibrary,
                                        enabled = state.capturedPreview.isNotBlank(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("web_capture_save_button")
                                    ) {
                                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Salvar captura na Biblioteca")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val name = state.bookTitleInput.ifBlank { state.capturedTitle }.ifBlank { "captura_web" }
                                                .replace(Regex("[^A-Za-z0-9À-ÿ _-]"), "").trim().ifBlank { "captura_web" }
                                            exportDocxLauncher.launch("$name.docx")
                                        },
                                        enabled = state.capturedPreview.isNotBlank(),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                    ) {
                                        Icon(Icons.Default.SaveAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Exportar captura direto para DOCX (SAF)")
                                    }
                                    if (state.savedDocumentId != null) {
                                        OutlinedButton(
                                            onClick = onOpenReader,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                        ) {
                                            Text("Abrir documento salvo no Leitor")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ABA 3: Prévia completa
                    3 -> {
                        if (state.capturedPreview.isBlank()) {
                            item {
                                InfoBannerCard(
                                    icon = Icons.Default.Language,
                                    title = "Nenhuma prévia capturada",
                                    body = "Vá para a aba 'Livro e capítulos', informe uma URL pública autorizada e toque em Capturar página."
                                )
                            }
                        } else {
                            item {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill(text = "${PtBrLanguageEngine.countWords(state.capturedPreview)} palavras")
                                    StatusPill(text = "${state.capturedBlocks.size} blocos")
                                }
                            }
                            item {
                                Text(
                                    text = state.bookTitleInput.ifBlank { state.capturedTitle },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            val previewParagraphs = state.capturedPreview.split("\n\n").filter { it.isNotBlank() }
                            itemsIndexed(previewParagraphs) { idx, para ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                                ) {
                                    Text(
                                        text = para,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                    }

                    // ABA 4: Avançado
                    4 -> {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("Parâmetros avançados de requisição HTTP", style = MaterialTheme.typography.titleSmall)
                                    OutlinedTextField(
                                        value = preferences.webUserAgent,
                                        onValueChange = onSetUserAgent,
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("User-Agent HTTP") },
                                        singleLine = true
                                    )
                                    Text(
                                        text = "Timeout de conexão/leitura: ${preferences.webTimeoutSeconds}s",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Slider(
                                        value = preferences.webTimeoutSeconds.toFloat(),
                                        onValueChange = { onSetTimeout(it.toInt()) },
                                        valueRange = 5f..60f
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Seguir redirecionamentos HTTP", style = MaterialTheme.typography.bodyMedium)
                                        Switch(
                                            checked = preferences.webFollowRedirects,
                                            onCheckedChange = onSetFollowRedirects
                                        )
                                    }
                                    if (state.httpDiagnosticLog.isNotBlank()) {
                                        InfoBannerCard(
                                            icon = Icons.Default.GppGood,
                                            title = "Último log de captura",
                                            body = state.httpDiagnosticLog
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
}
