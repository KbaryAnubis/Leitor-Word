package com.example.worker

import android.content.Context
import android.net.Uri
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.db.ProcessingJobEntity
import com.example.data.model.JobStatus
import com.example.data.model.JobType
import com.example.data.repository.LeitorWordRepository
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Orquestrador de tarefas em segundo plano (equivalente à fila de pipeline.py).
 * Garante persistência no Room, retomada por checkpoint e controle de pausa/cancelamento.
 */
class JobOrchestrator(
    private val context: Context,
    private val repository: LeitorWordRepository
) {
    private val workManager: WorkManager get() = WorkManager.getInstance(context)

    suspend fun enqueuePdfOcr(
        uri: Uri,
        title: String,
        startPage: Int = 0,
        endPageExclusive: Int? = null,
        hybridKeepNativeText: Boolean = true
    ): Long {
        val payload = JSONObject().apply {
            put("uri", uri.toString())
            put("title", title)
            put("startPage", startPage)
            if (endPageExclusive != null) put("endPage", endPageExclusive)
            put("hybridKeepNativeText", hybridKeepNativeText)
        }
        val jobId = repository.insertJob(
            ProcessingJobEntity(
                type = JobType.OCR_PDF.name,
                title = "OCR PDF • $title",
                status = JobStatus.QUEUED.name,
                checkpointIndex = startPage,
                payloadJson = payload.toString(),
                statusDetail = "Aguardando início do OCR local PT-BR..."
            )
        )
        scheduleWorker(jobId)
        return jobId
    }

    suspend fun enqueueDocumentTranslation(
        documentId: Long,
        documentTitle: String,
        sourceLangCode: String
    ): Long {
        val payload = JSONObject().apply {
            put("documentId", documentId)
            put("sourceLang", sourceLangCode)
        }
        val jobId = repository.insertJob(
            ProcessingJobEntity(
                type = JobType.TRANSLATE_DOC.name,
                title = "Tradução PT-BR • $documentTitle",
                status = JobStatus.QUEUED.name,
                checkpointIndex = 0,
                payloadJson = payload.toString(),
                statusDetail = "Na fila para tradução local on-device..."
            )
        )
        scheduleWorker(jobId)
        return jobId
    }

    suspend fun enqueueBatchImport(uris: List<Uri>): Long {
        val jsonUris = JSONArray().apply {
            uris.forEach { put(it.toString()) }
        }
        val payload = JSONObject().apply {
            put("uris", jsonUris)
        }
        val jobId = repository.insertJob(
            ProcessingJobEntity(
                type = JobType.IMPORT_BATCH.name,
                title = "Importação em lote (${uris.size} arquivo(s))",
                status = JobStatus.QUEUED.name,
                progressTotal = uris.size.coerceAtLeast(1),
                checkpointIndex = 0,
                payloadJson = payload.toString(),
                statusDetail = "Preparando importação em lote..."
            )
        )
        scheduleWorker(jobId)
        return jobId
    }

    suspend fun pauseJob(jobId: Long) {
        val job = repository.getJob(jobId) ?: return
        repository.updateJobStatus(
            jobId,
            JobStatus.PAUSED.name,
            "Pausa solicitada — checkpoint salvo no passo ${job.checkpointIndex}."
        )
        if (job.workUuid.isNotBlank()) {
            runCatching { workManager.cancelWorkById(UUID.fromString(job.workUuid)) }
        }
    }

    suspend fun resumeJob(jobId: Long) {
        val job = repository.getJob(jobId) ?: return
        repository.updateJobStatus(
            jobId,
            JobStatus.QUEUED.name,
            "Retomando a partir do checkpoint ${job.checkpointIndex}..."
        )
        scheduleWorker(jobId)
    }

    suspend fun cancelJob(jobId: Long) {
        val job = repository.getJob(jobId) ?: return
        repository.updateJobStatus(jobId, JobStatus.CANCELLED.name, "Cancelado pelo usuário.")
        if (job.workUuid.isNotBlank()) {
            runCatching { workManager.cancelWorkById(UUID.fromString(job.workUuid)) }
        }
    }

    private suspend fun scheduleWorker(jobId: Long) {
        val request = OneTimeWorkRequestBuilder<ProcessingWorker>()
            .setInputData(Data.Builder().putLong(ProcessingWorker.KEY_JOB_ID, jobId).build())
            .addTag("leitorword_job_$jobId")
            .build()

        val existing = repository.getJob(jobId)
        if (existing != null) {
            repository.updateJob(
                existing.copy(
                    workUuid = request.id.toString(),
                    updatedAt = System.currentTimeMillis()
                )
            )
        }

        workManager.enqueueUniqueWork(
            "leitorword_unique_job_$jobId",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}
