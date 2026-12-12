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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.DocumentEntity
import com.example.data.model.DocumentContentViewMode
import com.example.data.model.DocxFormattingConfig
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.LeitorWordScrollableTabs
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.ExportDocxUiState

@Composable
fun ExportDocxScreen(
    state: ExportDocxUiState,
    documents: List<DocumentEntity>,
    selectedDocument: DocumentEntity?,
    losslessMaxCompression: Boolean,
    onSelectTab: (Int) -> Unit,
    onUpdateState: ((ExportDocxUiState) -> ExportDocxUiState) -> Unit,
    onSelectDocument: (Long) -> Unit,
    onSetLosslessMax: (Boolean) -> Unit,
    onExportDocx: (DocumentEntity, DocumentContentViewMode, Boolean, Boolean, Boolean, Uri, DocxFormattingConfig) -> Unit,
    onPickCompressSource: (Uri) -> Unit,
    onCompressToDestination: (Uri) -> Unit,
    onImportClick: () -> Unit,
    onBack: () -> Unit
) {
    val tabs = listOf(
        "Conteúdo",
        "Formatação",
        "Resultado",
        "Compactar arquivo"
    )
    val activeDoc = selectedDocument ?: documents.firstOrNull()

    val createDocxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        )
    ) { uri ->
        if (uri != null && activeDoc != null) {
            onExportDocx(
                activeDoc,
                state.sourceMode,
                losslessMaxCompression,
                state.includeTables,
                state.includeImages,
                uri,
                state.formatting
            )
        }
    }

    val pickArchiveToCompress = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onPickCompressSource(uri)
    }

    val saveCompressedArchive = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) onCompressToDestination(uri)
    }

    AdaptivePageContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("export_docx_screen")
        ) {
            SectionHeader(
                title = "Exportar DOCX",
                subtitle = "OOXML nativo com compactação máxima sem perdas (4 abas)",
                onBack = onBack
            )

            LeitorWordScrollableTabs(
                tabs = tabs,
                selectedIndex = state.selectedTab,
                onSelectTab = onSelectTab,
                testTagPrefix = "export_docx"
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (state.selectedTab) {
                    // ABA 0: Conteúdo
                    0 -> {
                        if (activeDoc == null) {
                            item {
                                EmptyStatePanel(
                                    icon = Icons.Default.SaveAlt,
                                    title = "Nenhum documento disponível",
                                    description = "Importe ou capture um documento primeiro para exportá-lo em formato DOCX preservando títulos, parágrafos, tabulações, tabelas e imagens.",
                                    actionLabel = "Importar arquivo",
                                    onAction = onImportClick
                                )
                            }
                        } else {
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
                                        Text("Documento de origem", style = MaterialTheme.typography.titleSmall)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            documents.take(12).forEach { doc ->
                                                FilterChip(
                                                    selected = doc.id == activeDoc.id,
                                                    onClick = { onSelectDocument(doc.id) },
                                                    label = {
                                                        Text(
                                                            text = doc.title,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.width(130.dp)
                                                        )
                                                    }
                                                )
                                            }
                                        }

                                        Text("Versão do texto a exportar", style = MaterialTheme.typography.titleSmall)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf(
                                                DocumentContentViewMode.ORIGINAL,
                                                DocumentContentViewMode.REVISED,
                                                DocumentContentViewMode.TRANSLATED
                                            ).forEach { mode ->
                                                val available = when (mode) {
                                                    DocumentContentViewMode.ORIGINAL -> true
                                                    DocumentContentViewMode.REVISED -> activeDoc.revisedText.isNotBlank()
                                                    DocumentContentViewMode.TRANSLATED -> activeDoc.translatedText.isNotBlank()
                                                    DocumentContentViewMode.COMPARE -> false
                                                }
                                                FilterChip(
                                                    selected = state.sourceMode == mode,
                                                    onClick = { onUpdateState { it.copy(sourceMode = mode) } },
                                                    enabled = available,
                                                    label = { Text(mode.label) }
                                                )
                                            }
                                        }

                                        ExportToggleRow(
                                            title = "Compactação máxima sem perdas permanente (DEFLATE nível 9)",
                                            subtitle = "Padrão ativo: comprime XML OOXML ao máximo sem recomprimir imagens com perdas",
                                            checked = losslessMaxCompression,
                                            onCheckedChange = onSetLosslessMax
                                        )
                                        ExportToggleRow(
                                            title = "Preservar tabelas estruturadas",
                                            subtitle = "Mantém linhas e colunas em <w:tbl> com bordas",
                                            checked = state.includeTables,
                                            onCheckedChange = { v -> onUpdateState { it.copy(includeTables = v) } }
                                        )
                                        ExportToggleRow(
                                            title = "Preservar imagens embutidas (sem perdas)",
                                            subtitle = "Inclui mídia PNG/JPEG original extraída de documentos DOCX",
                                            checked = state.includeImages,
                                            onCheckedChange = { v -> onUpdateState { it.copy(includeImages = v) } }
                                        )

                                        Button(
                                            onClick = {
                                                val sanitized = activeDoc.title
                                                    .replace(Regex("[^A-Za-z0-9À-ÿ _-]"), "")
                                                    .trim()
                                                    .ifBlank { "documento_leitorword" }
                                                createDocxLauncher.launch("$sanitized.docx")
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 52.dp)
                                                .testTag("export_docx_create_button")
                                        ) {
                                            Icon(Icons.Default.SaveAlt, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Escolher destino e salvar DOCX (SAF)")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // ABA 1: Formatação
                    1 -> {
                        val fmt = state.formatting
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
                                    Text("Família tipográfica do DOCX", style = MaterialTheme.typography.titleSmall)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf("Calibri", "Georgia", "Times New Roman", "Arial").forEach { family ->
                                            FilterChip(
                                                selected = fmt.fontFamily == family,
                                                onClick = { onUpdateState { it.copy(formatting = it.formatting.copy(fontFamily = family)) } },
                                                label = { Text(family) }
                                            )
                                        }
                                    }

                                    Text("Tamanho do corpo: ${fmt.fontSizePt} pt", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                    Slider(
                                        value = fmt.fontSizePt.toFloat(),
                                        onValueChange = { v -> onUpdateState { it.copy(formatting = it.formatting.copy(fontSizePt = v.toInt())) } },
                                        valueRange = 9f..20f
                                    )

                                    Text("Espaçamento entre linhas: ${"%.2f".format(fmt.lineSpacingMultiplier)}x", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                    Slider(
                                        value = fmt.lineSpacingMultiplier,
                                        onValueChange = { v -> onUpdateState { it.copy(formatting = it.formatting.copy(lineSpacingMultiplier = v)) } },
                                        valueRange = 1.0f..2.0f
                                    )

                                    Text("Margens da página A4", style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("ESTREITA" to "Estreita", "NORMAL" to "Normal", "LARGA" to "Larga").forEach { (code, label) ->
                                            FilterChip(
                                                selected = fmt.marginPreset == code,
                                                onClick = { onUpdateState { it.copy(formatting = it.formatting.copy(marginPreset = code)) } },
                                                label = { Text(label) }
                                            )
                                        }
                                    }

                                    Text("Cor dos títulos (Heading1 / Heading2)", style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf(
                                            "3C1E70" to "Roxo",
                                            "991B1B" to "Carmesim",
                                            "111827" to "Preto",
                                            "1E3A8A" to "Azul"
                                        ).forEach { (hex, label) ->
                                            FilterChip(
                                                selected = fmt.headingColorHex == hex,
                                                onClick = { onUpdateState { it.copy(formatting = it.formatting.copy(headingColorHex = hex)) } },
                                                label = { Text(label) }
                                            )
                                        }
                                    }

                                    ExportToggleRow(
                                        title = "Incluir folha de rosto com quebra de página",
                                        subtitle = "Insere título principal e quebra <w:br w:type=\"page\"/> antes do corpo",
                                        checked = fmt.includeTitlePage,
                                        onCheckedChange = { v -> onUpdateState { it.copy(formatting = it.formatting.copy(includeTitlePage = v)) } }
                                    )
                                }
                            }
                        }
                    }

                    // ABA 2: Resultado
                    2 -> {
                        val report = state.lastReport
                        if (report == null) {
                            item {
                                InfoBannerCard(
                                    icon = Icons.Default.Verified,
                                    title = "Nenhuma exportação executada nesta sessão",
                                    body = "Configure o documento em 'Conteúdo' e 'Formatação' e salve seu arquivo DOCX para visualizar o relatório de compactação e integridade OOXML."
                                )
                            }
                        } else {
                            item {
                                InfoBannerCard(
                                    icon = if (report.verifiedOoxml) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    title = "DOCX salvo: ${report.outputName}",
                                    body = "Parágrafos/títulos: ${report.paragraphCount} • Tabelas: ${report.tableCount} • Imagens: ${report.imageCount}\n" +
                                        "Bruto: ${report.rawBytes} bytes → Final: ${report.compressedBytes} bytes (${report.compressionPercent}% de redução sem perdas).\n" +
                                        "Verificação: ${report.verificationNote}",
                                    accentColor = if (report.verifiedOoxml) EmeraldSuccess else MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }

                    // ABA 3: Compactar arquivo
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
                                    Text("Compactador máximo sem perdas (DEFLATE nível 9)", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "Recompacta arquivos .docx, .epub ou .zip existentes reduzindo o tamanho sem alterar conteúdo, formatação ou qualidade das imagens embutidas.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            pickArchiveToCompress.launch(
                                                arrayOf(
                                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                                    "application/epub+zip",
                                                    "application/zip",
                                                    "application/octet-stream"
                                                )
                                            )
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("export_pick_compress_source")
                                    ) {
                                        Icon(Icons.Default.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (state.pendingCompressName.isBlank()) "1. Selecionar DOCX / EPUB / ZIP"
                                            else "Origem: ${state.pendingCompressName}"
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            val suggested = "compactado_${state.pendingCompressName.ifBlank { "arquivo.docx" }}"
                                            saveCompressedArchive.launch(suggested)
                                        },
                                        enabled = state.pendingCompressUri != null && !state.isCompressing,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("export_run_compress_button")
                                    ) {
                                        if (state.isCompressing) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                        } else {
                                            Icon(Icons.Default.Compress, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("2. Compactar e salvar destino (SAF)")
                                        }
                                    }
                                }
                            }
                        }

                        val comp = state.lastCompressionReport
                        if (comp != null) {
                            item {
                                InfoBannerCard(
                                    icon = if (comp.validArchive) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    title = "Arquivo compactado: ${comp.outputName}",
                                    body = "${comp.originalBytes} bytes → ${comp.compressedBytes} bytes (${comp.savedPercent}% reduzido)\n${comp.detail}",
                                    accentColor = if (comp.validArchive) EmeraldSuccess else MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportToggleRow(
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
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
