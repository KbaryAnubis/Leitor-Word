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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.DocumentEntity
import com.example.data.db.DocumentSnapshotEntity
import com.example.data.model.DoubtfulCase
import com.example.engine.PtBrLanguageEngine
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.LeitorWordScrollableTabs
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.RecoverFixUiState

@Composable
fun RecoverFixScreen(
    state: RecoverFixUiState,
    documents: List<DocumentEntity>,
    snapshots: List<DocumentSnapshotEntity>,
    onSelectTab: (Int) -> Unit,
    onSelectDocument: (DocumentEntity) -> Unit,
    onUpdateRawText: (String) -> Unit,
    onUpdateOptions: (Boolean, Boolean, Boolean) -> Unit,
    onRunRecovery: () -> Unit,
    onResolveCase: (String, Boolean) -> Unit,
    onSaveResult: () -> Unit,
    onRestoreSnapshot: (DocumentSnapshotEntity) -> Unit,
    onBack: () -> Unit
) {
    val tabs = listOf("Livro", "Auditoria", "Comparação")
    val docSnapshots = if (state.selectedDocumentId != null) {
        snapshots.filter { it.documentId == state.selectedDocumentId }
    } else snapshots

    AdaptivePageContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("recover_fix_screen")
        ) {
            SectionHeader(
                title = "Recuperar e corrigir (PT-BR)",
                subtitle = "Reparo conservador, auditoria, comparação e versões anteriores (3 abas)",
                onBack = onBack
            )

            LeitorWordScrollableTabs(
                tabs = tabs,
                selectedIndex = state.selectedTab,
                onSelectTab = onSelectTab,
                testTagPrefix = "recover_fix"
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (state.selectedTab) {
                    // ABA 0: Livro
                    0 -> {
                        item {
                            InfoBannerCard(
                                icon = Icons.Default.Verified,
                                title = "Política conservadora PT-BR (R28)",
                                body = "Repara mojibake UTF-8/Latin-1, quebras de hifenização de OCR/PDF e espaços excedentes sem substituir vocabulário indiscriminadamente. Ao salvar, um snapshot da versão anterior é arquivado automaticamente."
                            )
                        }
                        if (documents.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Carregar livro da biblioteca:",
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
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Regras ativas de recuperação", style = MaterialTheme.typography.titleSmall)
                                    RecoverToggle("Reparar mojibake UTF-8 / Latin-1", state.fixMojibake) {
                                        onUpdateOptions(it, state.fixHyphenation, state.fixExtraSpaces)
                                    }
                                    RecoverToggle("Unir hifenização quebrada de OCR/PDF", state.fixHyphenation) {
                                        onUpdateOptions(state.fixMojibake, it, state.fixExtraSpaces)
                                    }
                                    RecoverToggle("Normalizar espaços excedentes", state.fixExtraSpaces) {
                                        onUpdateOptions(state.fixMojibake, state.fixHyphenation, it)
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
                                label = { Text("Texto original (ou selecione um livro acima)") },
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
                                    onClick = {
                                        onRunRecovery()
                                        onSelectTab(1)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .testTag("recover_run_button")
                                ) {
                                    Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Analisar e auditar PT-BR")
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
                    }

                    // ABA 1: Auditoria
                    1 -> {
                        val result = state.result
                        if (result == null) {
                            item {
                                InfoBannerCard(
                                    icon = Icons.Default.AutoFixHigh,
                                    title = "Nenhuma auditoria executada ainda",
                                    body = "Selecione um livro ou cole texto na aba 'Livro' e toque em 'Analisar e auditar PT-BR'."
                                )
                            }
                        } else {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Métricas de integridade e reparos", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            StatusPill(text = "${PtBrLanguageEngine.countWords(state.rawInputText)} pal. orig.")
                                            StatusPill(text = "${PtBrLanguageEngine.countWords(state.workingRevisedText)} pal. rev.")
                                            StatusPill(
                                                text = "${result.fixesApplied.size} reparo(s)",
                                                containerColor = EmeraldSuccess.copy(alpha = 0.2f),
                                                contentColor = EmeraldSuccess
                                            )
                                        }
                                        if (result.fixesApplied.isEmpty()) {
                                            Text("Nenhum reparo automático necessário — texto estruturalmente íntegro.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        } else {
                                            result.fixesApplied.forEach { fix ->
                                                Text("• $fix", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                            }
                                        }
                                        if (state.workingRevisedText.isNotBlank()) {
                                            Button(
                                                onClick = onSaveResult,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = 48.dp)
                                            ) {
                                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Salvar revisão (arquivando versão anterior)")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (state.cases.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Casos duvidosos (${state.cases.count { it.resolution == "PENDING" }} pendente(s))",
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

                    // ABA 2: Comparação (Original × Revisado + Restauração de versões anteriores)
                    2 -> {
                        if (state.rawInputText.isBlank() && state.workingRevisedText.isBlank()) {
                            item {
                                InfoBannerCard(
                                    icon = Icons.Default.History,
                                    title = "Sem texto carregado para comparação",
                                    body = "Execute uma análise na aba 'Livro' para comparar Original × Revisado PT-BR parágrafo por parágrafo."
                                )
                            }
                        } else {
                            val origParas = state.rawInputText.split("\n\n").filter { it.isNotBlank() }
                            val revParas = state.workingRevisedText.ifBlank { state.rawInputText }.split("\n\n").filter { it.isNotBlank() }
                            val maxCount = maxOf(origParas.size, revParas.size).coerceAtMost(50)

                            item {
                                Text(
                                    text = "Comparação Original × Revisado PT-BR ($maxCount parágrafo(s))",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            itemsIndexed((0 until maxCount).toList()) { _, idx ->
                                val orig = origParas.getOrNull(idx).orEmpty()
                                val rev = revParas.getOrNull(idx).orEmpty()
                                val changed = orig != rev
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    border = BorderStroke(
                                        1.dp,
                                        if (changed) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                        else MaterialTheme.colorScheme.outlineVariant
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Parágrafo ${idx + 1}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                                            if (changed) StatusPill(text = "Alterado")
                                        }
                                        Text("ORIGINAL: $orig", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("REVISADO PT-BR: $rev", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                }
                            }
                        }

                        if (docSnapshots.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Versões anteriores salvas (${docSnapshots.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            items(docSnapshots, key = { it.id }) { snap ->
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
                                            Text(snap.label, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                "${PtBrLanguageEngine.countWords(snap.revisedText.ifBlank { snap.originalText })} palavras salvas",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onRestoreSnapshot(snap) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Restaurar")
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
}

@Composable
private fun RecoverToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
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

            Text(item.reason, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Original: ${item.originalSnippet}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Medium)
            if (item.suggestedSnippet != item.originalSnippet) {
                Text("Sugestão: ${item.suggestedSnippet}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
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
