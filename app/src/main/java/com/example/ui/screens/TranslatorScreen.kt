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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PlayArrow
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
import com.example.data.db.ProcessingJobEntity
import com.example.data.model.JobStatus
import com.example.data.model.JobType
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.TranslatorUiState

@Composable
fun TranslatorScreen(
    state: TranslatorUiState,
    documents: List<DocumentEntity>,
    allJobs: List<ProcessingJobEntity>,
    translationCacheCount: Int,
    wifiOnlyDownload: Boolean,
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
    onRefreshModels: () -> Unit
) {
    val imageTranslatePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onOcrImageAndTranslate(uri)
    }

    val interruptedTranslations = allJobs.filter {
        it.type == JobType.TRANSLATE_DOC.name &&
            (it.status == JobStatus.PAUSED.name || it.status == JobStatus.FAILED.name)
    }
    AdaptivePageContainer {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("translator_screen_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "Tradutor On-Device PT-BR",
                    subtitle = "Motor local ML Kit Translate (substitui Ollama do PC). Destino exclusivo: Português Brasileiro."
                )
            }

            item {
                InfoBannerCard(
                    icon = Icons.Default.CloudOff,
                    title = "Tradução estritamente local — zero simulação",
                    body = "Os modelos de idioma exigem um download único explícito pelo usuário (~30 MB cada). Depois de baixados, a tradução ocorre 100% offline, preservando original, números, URLs, siglas e parágrafos. Se o modelo não estiver baixado, o app recusa traduzir em vez de simular ou acionar nuvem."
                )
            }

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

            // Recuperação de traduções interrompidas / pausadas
            if (interruptedTranslations.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Recuperar traduções interrompidas (${interruptedTranslations.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            interruptedTranslations.take(3).forEach { job ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = job.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Checkpoint salvo: parágrafo ${job.checkpointIndex}/${job.progressTotal}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = { onResumeJob(job.id) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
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

            // Bloco 1: Tradução rápida de texto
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
                            text = "Idioma de origem → Português (PT-BR)",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.languages.drop(1).forEach { lang ->
                                FilterChip(
                                    selected = state.selectedSourceLang == lang.code,
                                    onClick = { onSelectSourceLang(lang.code) },
                                    label = {
                                        Text(
                                            if (lang.isDownloaded) "${lang.displayName} ✓"
                                            else lang.displayName
                                        )
                                    }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = state.inputText,
                            onValueChange = onUpdateInputText,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 120.dp)
                                .testTag("translator_text_input"),
                            label = { Text("Texto original (será preservado)") },
                            placeholder = { Text("Cole aqui um trecho em inglês, espanhol, francês, etc...") },
                            maxLines = 8
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    imageTranslatePicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !state.isTranslating,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("translator_image_ocr_button")
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Imagem / Captura")
                            }
                            OutlinedButton(
                                onClick = onDetectLanguage,
                                enabled = !state.isTranslating,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("translator_detect_button")
                            ) {
                                Icon(Icons.Default.FindInPage, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Detectar")
                            }
                        }

                        Button(
                            onClick = onTranslateQuickText,
                            enabled = !state.isTranslating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("translator_run_button")
                        ) {
                            if (state.isTranslating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Traduzir offline PT-BR")
                            }
                        }

                        if (state.statusMessage.isNotBlank()) {
                            Text(
                                text = state.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        if (state.translatedText.isNotBlank()) {
                            Text(
                                text = "Resultado PT-BR (revise termos técnicos e nomes próprios):",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Text(
                                    text = state.translatedText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bloco 2: Traduzir documentos da Biblioteca em segundo plano com checkpoints
            if (documents.isNotEmpty()) {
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
                            Text(
                                text = "Traduzir documento da biblioteca (segundo plano)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Preserva o texto original e salva o progresso parágrafo por parágrafo no banco Room.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            documents.take(8).forEach { doc ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = doc.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${doc.wordCount} palavras" +
                                                if (doc.translatedText.isNotBlank()) " • Já traduzido" else "",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = { onEnqueueDocTranslation(doc) },
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Traduzir")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bloco 3: Gerenciador transparente de modelos locais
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Modelos locais (ML Kit)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            OutlinedButton(
                                onClick = onRefreshModels,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("Atualizar")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Memória local de traduções: $translationCacheCount trecho(s)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            if (translationCacheCount > 0) {
                                OutlinedButton(
                                    onClick = onClearTranslationCache,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Text("Limpar cache")
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Baixar modelos apenas no Wi-Fi",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Switch(
                                checked = wifiOnlyDownload,
                                onCheckedChange = onSetWifiOnly,
                                modifier = Modifier.testTag("translator_wifi_only_switch")
                            )
                        }

                        state.languages.forEach { lang ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lang.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    StatusPill(
                                        text = when {
                                            lang.isDownloading -> "Baixando..."
                                            lang.isDownloaded -> "Instalado offline"
                                            else -> "Não instalado"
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Modelo instalado",
                                            tint = EmeraldSuccess,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        IconButton(
                                            onClick = { onDeleteModel(lang.code) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("delete_model_${lang.code}")
                                        ) {
                                            Icon(
                                                Icons.Default.DeleteOutline,
                                                contentDescription = "Remover modelo ${lang.displayName}",
                                                tint = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = { onDownloadModel(lang.code) },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("download_model_${lang.code}")
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Baixar")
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
