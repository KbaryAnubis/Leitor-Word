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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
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
import com.example.data.model.DocumentContentViewMode
import com.example.data.model.DocxExportReport
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.EmeraldSuccess

@Composable
fun ExportDocxScreen(
    documents: List<DocumentEntity>,
    selectedDocument: DocumentEntity?,
    losslessMaxCompression: Boolean,
    lastReport: DocxExportReport?,
    onSelectDocument: (Long) -> Unit,
    onSetLosslessMax: (Boolean) -> Unit,
    onExportDocx: (DocumentEntity, DocumentContentViewMode, Boolean, Boolean, Boolean, Uri) -> Unit,
    onImportClick: () -> Unit,
    onBack: () -> Unit
) {
    var sourceMode by remember { mutableStateOf(DocumentContentViewMode.REVISED) }
    var includeTables by remember { mutableStateOf(true) }
    var includeImages by remember { mutableStateOf(true) }

    val activeDoc = selectedDocument ?: documents.firstOrNull()

    val createDocxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        )
    ) { uri ->
        if (uri != null && activeDoc != null) {
            onExportDocx(
                activeDoc,
                sourceMode,
                losslessMaxCompression,
                includeTables,
                includeImages,
                uri
            )
        }
    }

    AdaptivePageContainer {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("export_docx_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "Exportar DOCX",
                    subtitle = "OOXML nativo com compactação máxima sem perdas (DEFLATE nível 9)",
                    onBack = onBack
                )
            }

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
                return@LazyColumn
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Documento de origem",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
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

                        Text(
                            text = "Versão do texto a exportar",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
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
                                    selected = sourceMode == mode,
                                    onClick = { sourceMode = mode },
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
                            checked = includeTables,
                            onCheckedChange = { includeTables = it }
                        )
                        ExportToggleRow(
                            title = "Preservar imagens embutidas (sem perdas)",
                            subtitle = "Inclui mídia PNG/JPEG original extraída de documentos DOCX",
                            checked = includeImages,
                            onCheckedChange = { includeImages = it }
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

            if (lastReport != null) {
                item {
                    InfoBannerCard(
                        icon = Icons.Default.CheckCircle,
                        title = "DOCX salvo: ${lastReport.outputName}",
                        body = "Parágrafos/títulos: ${lastReport.paragraphCount} • Tabelas: ${lastReport.tableCount} • Imagens: ${lastReport.imageCount}\n" +
                            "Bruto: ${lastReport.rawBytes} bytes → Final: ${lastReport.compressedBytes} bytes (${lastReport.compressionPercent}% de redução sem perdas).",
                        accentColor = EmeraldSuccess
                    )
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
