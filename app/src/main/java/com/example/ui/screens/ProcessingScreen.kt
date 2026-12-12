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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Queue
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.db.BackupRecordEntity
import com.example.data.db.DarkMoonAuditEntity
import com.example.data.db.DocumentEntity
import com.example.data.db.ProcessingJobEntity
import com.example.data.model.BackupVerificationResult
import com.example.data.model.JobStatus
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.LeitorWordScrollableTabs
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.ProcessingUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PROCESSING_TABS = listOf(
    "Operação",
    "Histórico",
    "Backups",
    "Auditoria Dark Moon",
    "Fila de livros"
)

@Composable
fun ProcessingScreen(
    state: ProcessingUiState,
    jobs: List<ProcessingJobEntity>,
    documents: List<DocumentEntity>,
    backupRecords: List<BackupRecordEntity>,
    lastBackupVerification: BackupVerificationResult?,
    darkMoonAudits: List<DarkMoonAuditEntity>,
    onSelectTab: (Int) -> Unit,
    onPause: (Long) -> Unit,
    onResume: (Long) -> Unit,
    onCancel: (Long) -> Unit,
    onMoveJob: (Long, Boolean) -> Unit,
    onEnqueueDocTranslation: (DocumentEntity) -> Unit,
    onOpenResultDocument: (Long) -> Unit,
    onClearFinished: () -> Unit,
    onExportBackup: (Uri) -> Unit,
    onRestoreBackup: (Uri) -> Unit,
    onClearDarkMoonAudits: () -> Unit,
    onBack: () -> Unit
) {
    val activeJobs = remember(jobs) {
        jobs.filter { it.status in setOf("QUEUED", "RUNNING", "PAUSED") }
    }
    val finishedJobs = remember(jobs) {
        jobs.filter { it.status in setOf("COMPLETED", "FAILED", "CANCELLED") }
    }
    val dateFmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onRestoreBackup(uri) }

    AdaptivePageContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("processing_screen")
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                SectionHeader(
                    title = "Processamento",
                    subtitle = "Operação em segundo plano, histórico, backups SHA-256, auditoria Dark Moon e fila (5 abas)",
                    onBack = onBack
                )
            }

            LeitorWordScrollableTabs(
                tabs = PROCESSING_TABS,
                selectedIndex = state.selectedTab,
                onSelectTab = onSelectTab,
                testTagPrefix = "processing"
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (state.selectedTab) {
                    // Aba 0: Operação
                    0 -> {
                        item {
                            InfoBannerCard(
                                icon = Icons.Default.Info,
                                title = "Execução real em segundo plano (Android 14 / 15+)",
                                body = "OCR de PDF, tradução local PT-BR e importação em lote salvam checkpoints no banco Room a cada página/parágrafo. Caso o sistema aplique cota de bateria ou dataSync, retome exatamente do último checkpoint salvo."
                            )
                        }
                        if (activeJobs.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    icon = Icons.Default.Sync,
                                    title = "Nenhuma operação ativa",
                                    description = "Inicie OCR de PDF, tradução de documento ou importação em lote para acompanhar o progresso ao vivo aqui."
                                )
                            }
                        } else {
                            items(activeJobs, key = { it.id }) { job ->
                                ProcessingJobCard(
                                    job = job,
                                    onPause = { onPause(job.id) },
                                    onResume = { onResume(job.id) },
                                    onCancel = { onCancel(job.id) },
                                    onOpenResult = onOpenResultDocument
                                )
                            }
                        }
                    }

                    // Aba 1: Histórico
                    1 -> {
                        if (finishedJobs.isNotEmpty()) {
                            item {
                                OutlinedButton(
                                    onClick = onClearFinished,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("processing_clear_history_button")
                                ) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Limpar histórico finalizado (${finishedJobs.size})")
                                }
                            }
                            items(finishedJobs, key = { it.id }) { job ->
                                ProcessingJobCard(
                                    job = job,
                                    onPause = { onPause(job.id) },
                                    onResume = { onResume(job.id) },
                                    onCancel = { onCancel(job.id) },
                                    onOpenResult = onOpenResultDocument
                                )
                            }
                        } else {
                            item {
                                EmptyStatePanel(
                                    icon = Icons.Default.History,
                                    title = "Histórico vazio",
                                    description = "Tarefas concluídas, canceladas ou com erro ficarão registradas aqui."
                                )
                            }
                        }
                    }

                    // Aba 2: Backups
                    2 -> {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Backup e restauro verificados (SHA-256)",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Exporta documentos e histórico de checkpoints em .zip assinado com manifesto SHA-256. No restauro, a integridade é validada antes de gravar no Room.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = {
                                                exportBackupLauncher.launch("leitorword_backup_${System.currentTimeMillis() / 1000}.zip")
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("processing_export_backup_button")
                                        ) {
                                            Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Exportar")
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                restoreBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("processing_restore_backup_button")
                                        ) {
                                            Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Restaurar")
                                        }
                                    }
                                    if (lastBackupVerification != null) {
                                        InfoBannerCard(
                                            icon = if (lastBackupVerification.isValid) Icons.Default.CheckCircle else Icons.Default.Warning,
                                            title = if (lastBackupVerification.isValid) "Integridade SHA-256 validada" else "Falha na validação",
                                            body = lastBackupVerification.message,
                                            accentColor = if (lastBackupVerification.isValid) EmeraldSuccess else MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                            }
                        }

                        if (backupRecords.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    icon = Icons.Default.Backup,
                                    title = "Nenhum backup registrado ainda",
                                    description = "Use o botão Exportar acima para gerar seu primeiro backup verificado."
                                )
                            }
                        } else {
                            items(backupRecords, key = { it.id }) { rec ->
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
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${rec.operation} • ${rec.fileName}",
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "SHA-256: ${rec.sha256Checksum.take(16)}… • ${rec.documentCount} doc(s) • ${dateFmt.format(Date(rec.createdAt))}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        StatusPill(
                                            text = if (rec.verified) "OK" else "FALHA",
                                            containerColor = if (rec.verified) EmeraldSuccess.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.tertiaryContainer,
                                            contentColor = if (rec.verified) EmeraldSuccess
                                            else MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Aba 3: Auditoria Dark Moon
                    3 -> {
                        if (darkMoonAudits.isNotEmpty()) {
                            item {
                                OutlinedButton(
                                    onClick = onClearDarkMoonAudits,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("processing_clear_darkmoon_audit_button")
                                ) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Limpar auditoria Dark Moon (${darkMoonAudits.size})")
                                }
                            }
                            items(darkMoonAudits, key = { it.id }) { audit ->
                                val isOk = audit.status == "OK"
                                val isErr = audit.status == "ERRO"
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isErr -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                                            isOk -> EmeraldSuccess.copy(alpha = 0.35f)
                                            else -> MaterialTheme.colorScheme.outlineVariant
                                        }
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${audit.action} — ${audit.workTitle}",
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            StatusPill(
                                                text = audit.status,
                                                containerColor = when {
                                                    isOk -> EmeraldSuccess.copy(alpha = 0.18f)
                                                    isErr -> MaterialTheme.colorScheme.tertiaryContainer
                                                    else -> MaterialTheme.colorScheme.primaryContainer
                                                },
                                                contentColor = when {
                                                    isOk -> EmeraldSuccess
                                                    isErr -> MaterialTheme.colorScheme.onTertiaryContainer
                                                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                                                }
                                            )
                                        }
                                        Text(
                                            text = audit.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = dateFmt.format(Date(audit.createdAt)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        } else {
                            item {
                                EmptyStatePanel(
                                    icon = Icons.Default.NightlightRound,
                                    title = "Sem eventos de auditoria Dark Moon",
                                    description = "Criação de obras, capas PNG, atualizações de capítulos e exportações DOCX/ZIP no Estúdio Dark Moon aparecem auditadas aqui."
                                )
                            }
                        }
                    }

                    // Aba 4: Fila de livros
                    else -> {
                        item {
                            Text(
                                text = "Prioridade da fila ativa (${activeJobs.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (activeJobs.isEmpty()) {
                            item {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                                ) {
                                    Text(
                                        text = "Nenhum livro na fila ativa no momento. Você pode enfileirar livros da biblioteca abaixo para tradução PT-BR offline em lote.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(activeJobs, key = { _, j -> j.id }) { index, job ->
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "#${index + 1} • ${job.title}",
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${job.status} • ${job.progressCurrent}/${job.progressTotal}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        Row {
                                            IconButton(
                                                onClick = { onMoveJob(job.id, true) },
                                                enabled = index > 0
                                            ) {
                                                Icon(Icons.Default.ArrowUpward, contentDescription = "Aumentar prioridade")
                                            }
                                            IconButton(
                                                onClick = { onMoveJob(job.id, false) },
                                                enabled = index < activeJobs.lastIndex
                                            ) {
                                                Icon(Icons.Default.ArrowDownward, contentDescription = "Reduzir prioridade")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "Enfileirar livros da biblioteca (${documents.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                        if (documents.isEmpty()) {
                            item {
                                EmptyStatePanel(
                                    icon = Icons.Default.Queue,
                                    title = "Biblioteca sem livros para enfileirar",
                                    description = "Importe livros primeiro para organizar e processar a fila."
                                )
                            }
                        } else {
                            items(documents.take(10), key = { "queue_doc_${it.id}" }) { doc ->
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
                                                text = "${doc.sourceFormat} • ${doc.wordCount} palavras",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = { onEnqueueDocTranslation(doc) },
                                            modifier = Modifier.heightIn(min = 48.dp)
                                        ) {
                                            Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Traduzir")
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
private fun ProcessingJobCard(
    job: ProcessingJobEntity,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onOpenResult: (Long) -> Unit
) {
    val statusEnum = runCatching { JobStatus.valueOf(job.status) }.getOrDefault(JobStatus.QUEUED)
    val progress = if (job.progressTotal > 0) {
        (job.progressCurrent.toFloat() / job.progressTotal.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("job_card_${job.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(
            1.dp,
            when (statusEnum) {
                JobStatus.FAILED, JobStatus.CANCELLED -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                JobStatus.COMPLETED -> EmeraldSuccess.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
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
                Text(
                    text = job.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                StatusPill(
                    text = statusEnum.label,
                    containerColor = when (statusEnum) {
                        JobStatus.COMPLETED -> EmeraldSuccess.copy(alpha = 0.18f)
                        JobStatus.FAILED, JobStatus.CANCELLED -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = when (statusEnum) {
                        JobStatus.COMPLETED -> EmeraldSuccess
                        JobStatus.FAILED, JobStatus.CANCELLED -> MaterialTheme.colorScheme.onTertiaryContainer
                        else -> MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }

            Text(
                text = job.statusDetail.ifBlank { "Checkpoint #${job.checkpointIndex}" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (!job.errorMessage.isNullOrBlank()) {
                Text(
                    text = job.errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }

            if (statusEnum in setOf(JobStatus.QUEUED, JobStatus.RUNNING, JobStatus.PAUSED)) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Text(
                    text = "Progresso: ${job.progressCurrent}/${job.progressTotal} • Checkpoint salvo: ${job.checkpointIndex}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (statusEnum == JobStatus.PAUSED) {
                        Button(
                            onClick = onResume,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Retomar")
                        }
                    } else {
                        OutlinedButton(
                            onClick = onPause,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Pausar")
                        }
                    }
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Icon(
                            Icons.Default.Cancel,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Cancelar")
                    }
                }
            }

            if (statusEnum == JobStatus.COMPLETED && job.resultDocumentId != null) {
                Button(
                    onClick = { onOpenResult(job.resultDocumentId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text("Abrir resultado no Leitor")
                }
            }
        }
    }
}
