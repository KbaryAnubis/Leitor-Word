package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.db.ProcessingJobEntity
import com.example.data.model.JobStatus
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess

@Composable
fun ProcessingScreen(
    jobs: List<ProcessingJobEntity>,
    onPause: (Long) -> Unit,
    onResume: (Long) -> Unit,
    onCancel: (Long) -> Unit,
    onOpenResultDocument: (Long) -> Unit,
    onClearFinished: () -> Unit,
    onBack: () -> Unit
) {
    AdaptivePageContainer {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("processing_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "Processamento e Fila",
                    subtitle = "WorkManager + ForegroundService (dataSync) com checkpoints persistentes no Room",
                    onBack = onBack,
                    trailing = {
                        if (jobs.any { it.status in setOf("COMPLETED", "FAILED", "CANCELLED") }) {
                            OutlinedButton(
                                onClick = onClearFinished,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Limpar")
                            }
                        }
                    }
                )
            }

            item {
                InfoBannerCard(
                    icon = Icons.Default.Info,
                    title = "Limites reais de segundo plano (Android 14 / 15+)",
                    body = "Tarefas de OCR de PDF, tradução local e importação em lote salvam checkpoints por página/parágrafo no Room e exibem notificação de progresso com cancelamento. O Android 15+ impõe cotas de tempo a serviços dataSync e políticas de bateria; caso o sistema encerre o processo, retome exatamente do último checkpoint salvo."
                )
            }

            if (jobs.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Default.Sync,
                        title = "Nenhuma tarefa na fila",
                        description = "Quando você iniciar OCR de PDF digitalizado, tradução de documento em segundo plano ou importação em lote, o progresso e os checkpoints aparecerão aqui."
                    )
                }
            } else {
                items(jobs, key = { it.id }) { job ->
                    ProcessingJobCard(
                        job = job,
                        onPause = { onPause(job.id) },
                        onResume = { onResume(job.id) },
                        onCancel = { onCancel(job.id) },
                        onOpenResult = { docId -> onOpenResultDocument(docId) }
                    )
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
