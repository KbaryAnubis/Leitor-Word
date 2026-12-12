package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.DocumentEntity
import com.example.data.model.DoubtfulCase
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.RecoverFixUiState

@Composable
fun RecoverFixScreen(
    state: RecoverFixUiState,
    documents: List<DocumentEntity>,
    onSelectDocument: (DocumentEntity) -> Unit,
    onUpdateRawText: (String) -> Unit,
    onRunRecovery: () -> Unit,
    onResolveCase: (String, Boolean) -> Unit,
    onSaveResult: () -> Unit,
    onBack: () -> Unit
) {
    AdaptivePageContainer {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("recover_fix_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "Recuperar e corrigir (PT-BR)",
                    subtitle = "Reparo conservador preservando original e inspecionando casos duvidosos",
                    onBack = onBack
                )
            }

            item {
                InfoBannerCard(
                    icon = Icons.Default.Verified,
                    title = "Política conservadora PT-BR (R28)",
                    body = "Repara mojibake UTF-8/Latin-1, quebras de hifenização de OCR/PDF e espaços excedentes sem substituir vocabulário indiscriminadamente nem inventar texto oculto. O original permanece sempre intacto."
                )
            }

            if (documents.isNotEmpty()) {
                item {
                    Text(
                        text = "Carregar documento da biblioteca:",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        documents.take(12).forEach { doc ->
                            FilterChip(
                                selected = state.selectedDocumentId == doc.id,
                                onClick = { onSelectDocument(doc) },
                                label = {
                                    Text(
                                        text = doc.title,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.width(120.dp)
                                    )
                                }
                            )
                        }
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = state.rawInputText,
                    onValueChange = onUpdateRawText,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 130.dp)
                        .testTag("recover_raw_input"),
                    label = { Text("Texto original (ou selecione um documento acima)") },
                    placeholder = { Text("Cole texto com acentuação quebrada (ex.: educaÃ§Ã£o), hifenização de PDF ou erros de OCR...") },
                    maxLines = 8
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onRunRecovery,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("recover_run_button")
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Analisar e recuperar PT-BR")
                    }
                    if (state.workingRevisedText.isNotBlank()) {
                        OutlinedButton(
                            onClick = onSaveResult,
                            modifier = Modifier
                                .heightIn(min = 50.dp)
                                .testTag("recover_save_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Salvar")
                        }
                    }
                }
            }

            val result = state.result
            if (result != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Relatório de reparos aplicados",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (result.fixesApplied.isEmpty()) {
                                Text(
                                    text = "Nenhum reparo automático necessário — texto estruturalmente íntegro.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                result.fixesApplied.forEach { fix ->
                                    Text(
                                        text = "• $fix",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Prévia do texto revisado PT-BR (original intacto)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = state.workingRevisedText.take(1500),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (state.cases.isNotEmpty()) {
                item {
                    Text(
                        text = "Inspeção de casos duvidosos (${state.cases.count { it.resolution == "PENDING" }} pendente(s))",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }

                items(state.cases, key = { it.id }) { itemCase ->
                    DoubtfulCaseCard(
                        item = itemCase,
                        onAccept = { onResolveCase(itemCase.id, true) },
                        onKeepOriginal = { onResolveCase(itemCase.id, false) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DoubtfulCaseCard(
    item: DoubtfulCase,
    onAccept: () -> Unit,
    onKeepOriginal: () -> Unit
) {
    val isPending = item.resolution == "PENDING"
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            1.dp,
            if (isPending) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = "${item.category} • Parágrafo ${item.paragraphIndex + 1}",
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                )
                StatusPill(
                    text = when (item.resolution) {
                        "ACCEPTED" -> "Ajuste aceito"
                        "KEPT_ORIGINAL" -> "Original mantido"
                        else -> "Pendente"
                    },
                    containerColor = when (item.resolution) {
                        "ACCEPTED" -> EmeraldSuccess.copy(alpha = 0.2f)
                        "KEPT_ORIGINAL" -> MaterialTheme.colorScheme.primaryContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    contentColor = when (item.resolution) {
                        "ACCEPTED" -> EmeraldSuccess
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                )
            }

            Text(
                text = item.reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "Original: ${item.originalSnippet}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (item.suggestedSnippet != item.originalSnippet) {
                Text(
                    text = "Sugestão: ${item.suggestedSnippet}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (item.suggestedSnippet != item.originalSnippet) {
                    Button(
                        onClick = onAccept,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("doubtful_accept_${item.id}")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Aceitar ajuste")
                    }
                }
                OutlinedButton(
                    onClick = onKeepOriginal,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("doubtful_keep_${item.id}")
                ) {
                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Manter original")
                }
            }
        }
    }
}
