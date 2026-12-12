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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.TranslationLanguageInfo
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.LeitorWordScrollableTabs
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.ImportBooksUiState
import com.google.mlkit.nl.translate.TranslateLanguage

@Composable
fun ImportBooksScreen(
    state: ImportBooksUiState,
    totalDocuments: Int,
    languages: List<TranslationLanguageInfo>,
    onSelectTab: (Int) -> Unit,
    onUpdateState: ((ImportBooksUiState) -> ImportBooksUiState) -> Unit,
    onImportUris: (List<Uri>) -> Unit,
    onImportPdfPageRange: (Uri, Int?, Int?) -> Unit,
    onImportFolderTree: (Uri) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenProcessing: () -> Unit,
    onBack: () -> Unit
) {
    val tabs = listOf(
        "Arquivos",
        "Processamento",
        "Tradução",
        "Saída",
        "Prévia e resultado"
    )

    val supportedMimes = arrayOf(
        "application/pdf",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
        "application/epub+zip",
        "text/plain",
        "text/html",
        "application/zip",
        "application/octet-stream"
    )

    val singlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportUris(listOf(uri))
            onSelectTab(4)
        }
    }

    val pdfRangePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportPdfPageRange(
                uri,
                state.pdfStartPage.toIntOrNull(),
                state.pdfEndPage.toIntOrNull()
            )
            onSelectTab(4)
        }
    }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            onImportUris(uris)
            onSelectTab(4)
        }
    }

    val folderTreePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) {
            onImportFolderTree(treeUri)
            onSelectTab(4)
        }
    }

    AdaptivePageContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("import_books_screen")
        ) {
            SectionHeader(
                title = "Importar livros",
                subtitle = "SAF nativo sem MANAGE_EXTERNAL_STORAGE (5 abas)",
                onBack = onBack
            )

            LeitorWordScrollableTabs(
                tabs = tabs,
                selectedIndex = state.selectedTab,
                onSelectTab = onSelectTab,
                testTagPrefix = "import_books"
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (state.selectedTab) {
                    // ABA 0: Arquivos
                    0 -> {
                        item {
                            InfoBannerCard(
                                icon = Icons.Default.Info,
                                title = "Formatos suportados localmente",
                                body = "PDF (texto + visual + intervalo de páginas), DOCX (títulos, parágrafos, tabulações, tabelas e imagens), EPUB (sem contorno de DRM), TXT (UTF-8 / Windows-1252), HTML e pacotes ZIP."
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
                                    Text("Seleção de arquivos (SAF)", style = MaterialTheme.typography.titleMedium)
                                    Button(
                                        onClick = { singlePicker.launch(supportedMimes) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("import_single_button")
                                    ) {
                                        Icon(Icons.Default.FileOpen, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Importar arquivo único")
                                    }
                                    OutlinedButton(
                                        onClick = { multiPicker.launch(supportedMimes) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("import_batch_button")
                                    ) {
                                        Icon(Icons.Default.FolderCopy, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Importação em lote (vários arquivos)")
                                    }
                                    OutlinedButton(
                                        onClick = { folderTreePicker.launch(null) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .testTag("import_folder_tree_button")
                                    ) {
                                        Icon(Icons.Default.CreateNewFolder, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text("Importar pasta inteira (SAF)")
                                    }
                                }
                            }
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
                                    Text("Importar PDF com seleção de páginas", style = MaterialTheme.typography.titleSmall)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = state.pdfStartPage,
                                            onValueChange = { v -> onUpdateState { it.copy(pdfStartPage = v.filter { c -> c.isDigit() }) } },
                                            modifier = Modifier.weight(1f),
                                            label = { Text("Página inicial") },
                                            singleLine = true
                                        )
                                        OutlinedTextField(
                                            value = state.pdfEndPage,
                                            onValueChange = { v -> onUpdateState { it.copy(pdfEndPage = v.filter { c -> c.isDigit() }) } },
                                            modifier = Modifier.weight(1f),
                                            label = { Text("Página final (opc.)") },
                                            singleLine = true
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { pdfRangePicker.launch(arrayOf("application/pdf")) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("import_pdf_range_button")
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Escolher PDF e importar intervalo")
                                    }
                                }
                            }
                        }
                    }

                    // ABA 1: Processamento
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
                                    Text("Regras de processamento na importação", style = MaterialTheme.typography.titleSmall)
                                    ImportToggleRow(
                                        title = "Revisão conservadora PT-BR automática",
                                        subtitle = "Repara mojibake e hifenização de PDF/OCR sem alterar o texto original salvo.",
                                        checked = state.autoRecoverPtBr,
                                        onCheckedChange = { v -> onUpdateState { it.copy(autoRecoverPtBr = v) } }
                                    )
                                    ImportToggleRow(
                                        title = "Detectar PDFs digitalizados para OCR",
                                        subtitle = "Sinaliza PDFs sem camada de texto para envio rápido ao OCR local ML Kit.",
                                        checked = state.autoOcrScannedPdf,
                                        onCheckedChange = { v -> onUpdateState { it.copy(autoOcrScannedPdf = v) } }
                                    )
                                    ImportToggleRow(
                                        title = "Modo híbrido para PDFs mistos",
                                        subtitle = "Preserva páginas com texto nativo e aplica OCR apenas nas páginas com imagem.",
                                        checked = state.hybridMixedPdfMode,
                                        onCheckedChange = { v -> onUpdateState { it.copy(hybridMixedPdfMode = v) } }
                                    )
                                }
                            }
                        }
                    }

                    // ABA 2: Tradução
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
                                    ImportToggleRow(
                                        title = "Enfileirar tradução offline PT-BR após importar",
                                        subtitle = "Usa modelos locais ML Kit já baixados. Não utiliza nuvem automaticamente.",
                                        checked = state.autoTranslateAfterImport,
                                        onCheckedChange = { v -> onUpdateState { it.copy(autoTranslateAfterImport = v) } }
                                    )
                                    Text("Idioma de origem padrão dos livros importados", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        languages.filter { it.code != TranslateLanguage.PORTUGUESE }.forEach { lang ->
                                            FilterChip(
                                                selected = state.translateSourceLang == lang.code,
                                                onClick = { onUpdateState { it.copy(translateSourceLang = lang.code) } },
                                                label = { Text(if (lang.isDownloaded) "${lang.displayName} ✓" else lang.displayName) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ABA 3: Saída
                    3 -> {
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
                                        onValueChange = { v -> onUpdateState { it.copy(outputFolderTag = v) } },
                                        modifier = Modifier.fillMaxWidth(),
                                        label = { Text("Pasta / etiqueta de destino na biblioteca") },
                                        singleLine = true
                                    )
                                    ImportToggleRow(
                                        title = "Preservar sempre texto original intacto",
                                        subtitle = "Política R28: revisões e traduções são gravadas em colunas separadas no Room.",
                                        checked = state.preserveOriginalAlways,
                                        onCheckedChange = { v -> onUpdateState { it.copy(preserveOriginalAlways = v) } }
                                    )
                                }
                            }
                        }
                    }

                    // ABA 4: Prévia e resultado
                    4 -> {
                        item {
                            InfoBannerCard(
                                icon = Icons.Default.CheckCircle,
                                title = "Biblioteca local: $totalDocuments documento(s)",
                                body = state.lastImportSummary.ifBlank {
                                    "Importações únicas são abertas direto no Leitor; lotes e pastas rodam via WorkManager com checkpoints persistentes."
                                },
                                accentColor = EmeraldSuccess
                            )
                        }
                        if (state.lastImportedTitles.isNotEmpty()) {
                            items(state.lastImportedTitles) { title ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                                ) {
                                    Text(
                                        text = "✓ $title",
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onOpenLibrary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) { Text("Minha biblioteca") }
                                OutlinedButton(
                                    onClick = onOpenProcessing,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                ) { Text("Ver fila / jobs") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImportToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
