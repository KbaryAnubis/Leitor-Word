package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.DocumentEntity
import com.example.data.db.GlossaryTermEntity
import com.example.data.db.ProcessingJobEntity
import com.example.data.model.JobStatus
import com.example.data.model.JobType
import com.example.data.model.TranslationLanguageInfo
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.LeitorWordScrollableTabs
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.TranslatorUiState
import com.google.mlkit.nl.translate.TranslateLanguage

@Composable
fun TranslatorScreen(
    state: TranslatorUiState,
    documents: List<DocumentEntity>,
    allJobs: List<ProcessingJobEntity>,
    glossaryTerms: List<GlossaryTermEntity>,
    translationCacheCount: Int,
    wifiOnlyDownload: Boolean,
    onSelectTab: (Int) -> Unit,
    onSetWifiOnly: (Boolean) -> Unit,
    onSelectSourceLang: (String) -> Unit,
    onUpdateInputText: (String) -> Unit,
    onDetectLanguage: () -> Unit,
    onOcrImageAndTranslate: (Uri) -> Unit,
    onDownloadModel: (String) -> Unit,
    onDeleteModel: (String) -> Unit,
    onTranslateQuickText: () -> Unit,
    onEnqueueDocTranslation: (DocumentEntity) -> Unit,
    onResumeJob: (Long) -> Unit,
    onClearTranslationCache: () -> Unit,
    onRefreshModels: () -> Unit,
    onSetCompareMode: (Boolean) -> Unit,
    onSaveQuickTranslation: () -> Unit,
    onUpdateGlossaryDraft: (String?, String?, String?, Boolean?, Boolean?) -> Unit,
    onAddGlossaryTerm: () -> Unit,
    onDeleteGlossaryTerm: (Long) -> Unit
) {
    val tabs = listOf(
        "Livro e capítulos",
        "Idioma e modelo",
        "Resultado",
        "Glossário"
    )

    val imageTranslatePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onOcrImageAndTranslate(uri)
            onSelectTab(2)
        }
    }

    val interruptedTranslations = allJobs.filter {
        it.type == JobType.TRANSLATE_DOC.name &&
            (it.status == JobStatus.PAUSED.name || it.status == JobStatus.FAILED.name)
    }

    AdaptivePageContainer {
        Column(modifier = Modifier.fillMaxSize()) {
            SectionHeader(
                title = "Tradutor On-Device PT-BR",
                subtitle = "Motor local ML Kit Translate + Glossário PT-BR + Memória SHA-256 (4 abas)"
            )

            LeitorWordScrollableTabs(
                tabs = tabs,
                selectedIndex = state.selectedTab,
                onSelectTab = onSelectTab,
                testTagPrefix = "translator"
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("translator_screen_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (state.missingModelNotice != null) {
                    item {
                        InfoBannerCard(
                            icon = Icons.Default.Warning,
                            title = "Modelo local necessário",
                            body = state.missingModelNotice,
                            accentColor = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                when (state.selectedTab) {
                    // ABA 0: Livro e capítulos
                    0 -> {
                        if (interruptedTranslations.isNotEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text("Recuperar traduções interrompidas", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
                                        interruptedTranslations.forEach { job ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(job.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text("Checkpoint parágrafo ${job.checkpointIndex}/${job.progressTotal}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Button(onClick = { onResumeJob(job.id) }, modifier = Modifier.heightIn(min = 48.dp)) {
                                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Retomar")
                                                }
                                            }
                                        }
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
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text("Traduzir trecho ou imagem/captura (offline)", style = MaterialTheme.typography.titleMedium)
                                    OutlinedTextField(
                                        value = state.inputText,
                                        onValueChange = onUpdateInputText,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 120.dp)
                                            .testTag("translator_input_field"),
                                        label = { Text("Texto original (preservado intacto)") },
                                        placeholder = { Text("Cole aqui ou importe uma imagem/captura abaixo...") },
                                        maxLines = 7
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = onDetectLanguage,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("translator_detect_button")
                                        ) {
                                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Detectar")
                                        }
                                        Button(
                                            onClick = {
                                                onTranslateQuickText()
                                                onSelectTab(2)
                                            },
                                            enabled = !state.isTranslating,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("translator_run_button")
                                        ) {
                                            if (state.isTranslating) {
                                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                                            } else {
                                                Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Traduzir PT-BR")
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            imageTranslatePicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = !state.isTranslating,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("translator_image_ocr_button")
                                    ) {
                                        Icon(Icons.Default.ImageSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Traduzir imagem ou captura (OCR → PT-BR)")
                                    }
                                }
                            }
                        }

                        if (documents.isNotEmpty()) {
                            item {
                                Text("Traduzir livro completo da biblioteca (WorkManager + checkpoints)", style = MaterialTheme.typography.titleMedium)
                            }
                            items(documents.take(15), key = { it.id }) { doc ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(doc.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${doc.wordCount} palavras • ${if (doc.translatedText.isNotBlank()) "Já possui versão PT-BR" else "Ainda não traduzido"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Button(
                                            onClick = { onEnqueueDocTranslation(doc) },
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("translate_doc_${doc.id}")
                                        ) { Text("Traduzir") }
                                    }
                                }
                            }
                        }
                    }

                    // ABA 1: Idioma e modelo
                    1 -> {
                        item {
                            InfoBannerCard(
                                icon = Icons.Default.Translate,
                                title = "Motor offline on-device (sem nuvem automática)",
                                body = "Baixe explicitamente o modelo de Português (PT-BR) e o idioma de origem (~30 MB cada). Após o download, todas as traduções rodam 100% offline usando também os ${glossaryTerms.size} termos do seu glossário."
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
                                    Text("Idioma de origem ativo", style = MaterialTheme.typography.titleSmall)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        state.languages
                                            .filter { it.code != TranslateLanguage.PORTUGUESE }
                                            .forEach { lang ->
                                                FilterChip(
                                                    selected = state.selectedSourceLang == lang.code,
                                                    onClick = { onSelectSourceLang(lang.code) },
                                                    label = { Text(if (lang.isDownloaded) "${lang.displayName} ✓" else lang.displayName) }
                                                )
                                            }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Baixar modelos somente no Wi-Fi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Switch(checked = wifiOnlyDownload, onCheckedChange = onSetWifiOnly)
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Memória de traduções (SHA-256)", style = MaterialTheme.typography.titleSmall)
                                            Text("$translationCacheCount parágrafo(s) salvos localmente.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        if (translationCacheCount > 0) {
                                            OutlinedButton(onClick = onClearTranslationCache, modifier = Modifier.heightIn(min = 48.dp)) {
                                                Text("Limpar")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Gerenciador de modelos offline", style = MaterialTheme.typography.titleMedium)
                                IconButton(onClick = onRefreshModels, modifier = Modifier.size(48.dp)) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Atualizar status dos modelos")
                                }
                            }
                        }
                        items(state.languages, key = { it.code }) { lang ->
                            ModelStatusRow(
                                lang = lang,
                                onDownload = { onDownloadModel(lang.code) },
                                onDelete = { onDeleteModel(lang.code) }
                            )
                        }
                    }

                    // ABA 2: Resultado
                    2 -> {
                        if (state.statusMessage.isNotBlank()) {
                            item {
                                InfoBannerCard(
                                    icon = Icons.Default.CheckCircle,
                                    title = "Status da tradução",
                                    body = state.statusMessage,
                                    accentColor = EmeraldSuccess
                                )
                            }
                        }
                        if (state.translatedText.isBlank()) {
                            item {
                                InfoBannerCard(
                                    icon = Icons.Default.Translate,
                                    title = "Nenhum resultado gerado ainda",
                                    body = "Execute uma tradução de texto ou imagem na aba 'Livro e capítulos' (após baixar os modelos locais em 'Idioma e modelo')."
                                )
                            }
                        } else {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilterChip(
                                        selected = state.showCompareMode,
                                        onClick = { onSetCompareMode(!state.showCompareMode) },
                                        label = { Text("Original × PT-BR") },
                                        leadingIcon = { Icon(Icons.Default.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    )
                                    Button(
                                        onClick = onSaveQuickTranslation,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                    ) {
                                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Salvar na biblioteca")
                                    }
                                }
                            }
                            if (state.showCompareMode) {
                                val origParas = state.inputText.split("\n\n").filter { it.isNotBlank() }
                                val transParas = state.translatedText.split("\n\n").filter { it.isNotBlank() }
                                val total = maxOf(origParas.size, transParas.size)
                                itemsIndexed((0 until total).toList()) { _, idx ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text("ORIGINAL #${idx + 1}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                            Text(origParas.getOrNull(idx).orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text("PT-BR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            Text(transParas.getOrNull(idx).orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                }
                            } else {
                                item {
                                    Card(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(16.dp),
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Text(
                                            text = state.translatedText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ABA 3: Glossário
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
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Adicionar termo ao Glossário PT-BR", style = MaterialTheme.typography.titleMedium)
                                    Text("Termos cadastrados são protegidos antes do motor ML Kit e substituídos exatamente conforme definido aqui.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    OutlinedTextField(
                                        value = state.newGlossarySource,
                                        onValueChange = { onUpdateGlossaryDraft(it, null, null, null, null) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("glossary_source_input"),
                                        label = { Text("Termo original (ex.: Dark Moon, Sect Master)") },
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = if (state.newGlossaryLockExact) state.newGlossarySource else state.newGlossaryTarget,
                                        onValueChange = { onUpdateGlossaryDraft(null, it, null, null, null) },
                                        enabled = !state.newGlossaryLockExact,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("glossary_target_input"),
                                        label = { Text("Tradução oficial em PT-BR") },
                                        singleLine = true
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Manter termo exatamente igual (nome próprio)", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = state.newGlossaryLockExact,
                                            onCheckedChange = { onUpdateGlossaryDraft(null, null, null, null, it) }
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Diferenciar maiúsculas/minúsculas", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = state.newGlossaryCaseSensitive,
                                            onCheckedChange = { onUpdateGlossaryDraft(null, null, null, it, null) }
                                        )
                                    }
                                    Button(
                                        onClick = onAddGlossaryTerm,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 50.dp)
                                            .testTag("glossary_add_button")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Salvar termo no Glossário")
                                    }
                                }
                            }
                        }

                        item {
                            Text("Termos ativos (${glossaryTerms.size})", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                        }

                        if (glossaryTerms.isEmpty()) {
                            item {
                                InfoBannerCard(
                                    icon = Icons.Default.Translate,
                                    title = "Glossário vazio",
                                    body = "Cadastre nomes de personagens, locais ou termos recorrentes para manter consistência absoluta nas traduções PT-BR."
                                )
                            }
                        } else {
                            items(glossaryTerms, key = { it.id }) { term ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${term.sourceTerm} → ${term.targetPtBr}", style = MaterialTheme.typography.titleSmall)
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                StatusPill(text = term.sourceLang)
                                                if (term.lockExactTerm) StatusPill(text = "Travado")
                                                if (term.caseSensitive) StatusPill(text = "Aa")
                                            }
                                        }
                                        IconButton(onClick = { onDeleteGlossaryTerm(term.id) }, modifier = Modifier.size(48.dp)) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Excluir termo", tint = MaterialTheme.colorScheme.tertiary)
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
private fun ModelStatusRow(
    lang: TranslationLanguageInfo,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("model_row_${lang.code}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            1.dp,
            if (lang.isDownloaded) EmeraldSuccess.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(lang.displayName, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                StatusPill(
                    text = when {
                        lang.isDownloading -> "Baixando..."
                        lang.isDownloaded -> "Offline pronto"
                        else -> "Download necessário"
                    },
                    containerColor = if (lang.isDownloaded) EmeraldSuccess.copy(alpha = 0.18f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (lang.isDownloaded) EmeraldSuccess
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (lang.isDownloading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else if (lang.isDownloaded) {
                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "Remover modelo ${lang.displayName}", tint = MaterialTheme.colorScheme.tertiary)
                }
            } else {
                OutlinedButton(
                    onClick = onDownload,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("download_model_${lang.code}")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Baixar")
                }
            }
        }
    }
}
