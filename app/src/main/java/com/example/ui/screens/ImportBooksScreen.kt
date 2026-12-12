package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.SectionHeader

@Composable
fun ImportBooksScreen(
    totalDocuments: Int,
    onImportUris: (List<Uri>) -> Unit,
    onImportPdfPageRange: (Uri, Int?, Int?) -> Unit,
    onImportFolderTree: (Uri) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenProcessing: () -> Unit,
    onBack: () -> Unit
) {
    var pdfStartPage by remember { mutableStateOf("1") }
    var pdfEndPage by remember { mutableStateOf("") }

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
        if (uri != null) onImportUris(listOf(uri))
    }

    val pdfRangePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportPdfPageRange(
                uri,
                pdfStartPage.toIntOrNull(),
                pdfEndPage.toIntOrNull()
            )
        }
    }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) onImportUris(uris)
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { treeUri ->
        if (treeUri != null) onImportFolderTree(treeUri)
    }

    AdaptivePageContainer {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("import_books_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "Importar livros e arquivos",
                    subtitle = "Storage Access Framework (SAF) • $totalDocuments documento(s) na biblioteca",
                    onBack = onBack
                )
            }

            item {
                InfoBannerCard(
                    icon = Icons.Default.Security,
                    title = "Sem permissões amplas de armazenamento",
                    body = "Usa exclusivamente ACTION_OPEN_DOCUMENT e ACTION_OPEN_DOCUMENT_TREE com permissões persistentes concedidas pelo sistema, sem solicitar MANAGE_EXTERNAL_STORAGE. EPUBs/PDFs protegidos por DRM são identificados e não são contornados."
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Formatos suportados localmente",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "• PDF (texto nativo via PDFBox + seleção de páginas + renderização PdfRenderer)\n" +
                                "• DOCX (títulos, parágrafos, tabulações, quebras, tabelas e imagens embutidas)\n" +
                                "• EPUB (sem DRM, capítulos e tabelas preservados)\n" +
                                "• TXT (detecção automática UTF-8 / Windows-1252 para PT-BR)\n" +
                                "• HTML (extração limpa de títulos, parágrafos, listas e tabelas)\n" +
                                "• ZIP (importação em lote com proteção contra Zip Slip)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = { singlePicker.launch(supportedMimes) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("import_single_button")
                        ) {
                            Icon(Icons.Default.FileOpen, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Importar um arquivo (SAF)")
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
                            onClick = { folderPicker.launch(null) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("import_folder_button")
                        ) {
                            Icon(Icons.Default.FolderOpen, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Importar pasta inteira (SAF Tree)")
                        }
                    }
                }
            }

            // Seleção explícita de páginas para PDFs extensos
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Seleção de páginas de PDF (ideal para livros grandes)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Defina o intervalo de páginas desejado para economizar memória RAM ao importar PDFs com centenas ou milhares de páginas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = pdfStartPage,
                                onValueChange = { pdfStartPage = it.filter { c -> c.isDigit() } },
                                modifier = Modifier.weight(1f),
                                label = { Text("Página inicial") },
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = pdfEndPage,
                                onValueChange = { pdfEndPage = it.filter { c -> c.isDigit() } },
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
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Selecionar PDF e importar intervalo")
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onOpenLibrary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Abrir Minha biblioteca")
                }
            }

            item {
                OutlinedButton(
                    onClick = onOpenProcessing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Acompanhar fila de importação")
                }
            }
        }
    }
}
