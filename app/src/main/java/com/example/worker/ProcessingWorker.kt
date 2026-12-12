package com.example.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.LeitorWordApplication
import com.example.R
import com.example.data.db.DocumentEntity
import com.example.data.model.DocumentFormat
import com.example.data.model.JobStatus
import com.example.data.model.JobType
import com.example.engine.DocumentParserEngine
import com.example.engine.PtBrLanguageEngine
import com.example.engine.TranslationOutcome
import org.json.JSONArray
import org.json.JSONObject

/**
 * Worker persistente para OCR de PDF digitalizado, tradução on-device PT-BR e importação em lote.
 * - Usa ForegroundService dataSync com notificação de progresso e ação de cancelamento.
 * - Persiste checkpoints no Room por página/parágrafo/arquivo para suportar pausa, retomada e reinício.
 * - Respeita limites do Android 15+ (sem alegar execução ininterrupta garantida).
 */
class ProcessingWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val jobId = inputData.getLong(KEY_JOB_ID, -1L)
        if (jobId <= 0L) return Result.failure()

        val app = applicationContext as? LeitorWordApplication ?: return Result.failure()
        val container = app.container
        val repo = container.repository

        val job = repo.getJob(jobId) ?: return Result.failure()
        if (job.status == JobStatus.CANCELLED.name || job.status == JobStatus.PAUSED.name) {
            return Result.success()
        }

        val notifId = (NOTIFICATION_BASE_ID + (jobId % 1000).toInt())
        runCatching {
            setForeground(createForegroundInfo(notifId, job.title, "Preparando processamento...", 0, 100))
        }

        repo.updateJobStatus(jobId, JobStatus.RUNNING.name, "Iniciando a partir do checkpoint ${job.checkpointIndex}...")

        return try {
            when (job.type) {
                JobType.OCR_PDF.name -> runPdfOcrJob(jobId, notifId, container)
                JobType.TRANSLATE_DOC.name -> runTranslateDocumentJob(jobId, notifId, container)
                JobType.IMPORT_BATCH.name -> runBatchImportJob(jobId, notifId, container)
                else -> {
                    repo.updateJobStatus(jobId, JobStatus.FAILED.name, "Tipo de tarefa não suportado pelo worker.")
                    Result.failure()
                }
            }
        } catch (e: Exception) {
            val latest = repo.getJob(jobId)
            if (isStopped || latest?.status == JobStatus.CANCELLED.name) {
                repo.updateJobStatus(jobId, JobStatus.CANCELLED.name, "Cancelado pelo usuário.")
                Result.success()
            } else if (latest?.status == JobStatus.PAUSED.name) {
                Result.success()
            } else {
                repo.updateJob(
                    (latest ?: job).copy(
                        status = JobStatus.FAILED.name,
                        statusDetail = "Erro durante o processamento",
                        errorMessage = e.localizedMessage ?: "Falha inesperada",
                        updatedAt = System.currentTimeMillis()
                    )
                )
                Result.failure()
            }
        }
    }

    private suspend fun runPdfOcrJob(
        jobId: Long,
        notifId: Int,
        container: com.example.AppContainer
    ): Result {
        val repo = container.repository
        val job = repo.getJob(jobId) ?: return Result.failure()
        val payload = JSONObject(job.payloadJson)
        val uriStr = payload.optString("uri")
        val title = payload.optString("title", job.title)
        val startPage = payload.optInt("startPage", 0)
        val endPage = payload.optInt("endPage", -1).takeIf { it > 0 }
        val hybridMixed = payload.optBoolean("hybridKeepNativeText", true)
        val resumeFrom = maxOf(startPage, job.checkpointIndex)

        val accumulated = StringBuilder(job.partialOutput)

        container.ocrEngine.recognizePdfWithCheckpoints(
            uri = Uri.parse(uriStr),
            startPageIndex = resumeFrom,
            endPageExclusive = endPage,
            hybridKeepNativeText = hybridMixed,
            shouldStop = {
                if (isStopped) return@recognizePdfWithCheckpoints true
                val latestStatus = repo.getJob(jobId)?.status
                latestStatus == JobStatus.PAUSED.name || latestStatus == JobStatus.CANCELLED.name
            },
            onPageRecognized = { checkpoint ->
                if (accumulated.isNotEmpty()) accumulated.append("\n\n")
                val modeTag = if (checkpoint.usedNativeText) "texto nativo" else "OCR PT-BR"
                accumulated.append("--- Página ${checkpoint.pageIndex + 1} ($modeTag) ---\n")
                accumulated.append(checkpoint.pageText.ifBlank { "[Página sem texto reconhecível]" })

                val nextCheckpoint = checkpoint.pageIndex + 1
                val detail = "Processando PDF ($modeTag): página $nextCheckpoint de ${checkpoint.totalPages}"
                repo.updateJobProgress(
                    id = jobId,
                    status = JobStatus.RUNNING.name,
                    current = nextCheckpoint,
                    total = checkpoint.totalPages,
                    checkpoint = nextCheckpoint,
                    partialOutput = accumulated.toString(),
                    detail = detail
                )
                runCatching {
                    setForeground(
                        createForegroundInfo(notifId, title, detail, nextCheckpoint, checkpoint.totalPages)
                    )
                }
            }
        )

        val latest = repo.getJob(jobId) ?: return Result.success()
        if (latest.status == JobStatus.PAUSED.name) {
            repo.updateJobStatus(jobId, JobStatus.PAUSED.name, "Pausado no checkpoint página ${latest.checkpointIndex}.")
            return Result.success()
        }
        if (isStopped || latest.status == JobStatus.CANCELLED.name) {
            repo.updateJobStatus(jobId, JobStatus.CANCELLED.name, "Cancelado pelo usuário.")
            return Result.success()
        }

        val finalText = accumulated.toString().trim()
        val recovery = PtBrLanguageEngine.recoverAndReviewPtBr(finalText)
        val blocks = DocumentParserEngine.buildBlocksFromPlainText(title, finalText)
        val docId = repo.saveDocument(
            DocumentEntity(
                title = "$title (OCR PT-BR)",
                sourceUri = uriStr,
                sourceFormat = DocumentFormat.PDF.name,
                originalText = finalText,
                revisedText = recovery.revisedText,
                blocksJson = repo.encodeBlocks(blocks),
                doubtfulCasesJson = repo.encodeDoubtfulCases(recovery.doubtfulCases),
                pendingDoubtfulCount = recovery.doubtfulCases.size,
                wordCount = PtBrLanguageEngine.countWords(finalText),
                pageCount = latest.progressTotal.coerceAtLeast(1),
                isScannedPdf = true,
                folderTag = "OCR"
            )
        )

        repo.updateJob(
            latest.copy(
                status = JobStatus.COMPLETED.name,
                progressCurrent = latest.progressTotal.coerceAtLeast(1),
                resultDocumentId = docId,
                statusDetail = "OCR concluído e salvo na biblioteca (${recovery.doubtfulCases.size} casos duvidosos para inspeção).",
                updatedAt = System.currentTimeMillis()
            )
        )
        return Result.success()
    }

    private suspend fun runTranslateDocumentJob(
        jobId: Long,
        notifId: Int,
        container: com.example.AppContainer
    ): Result {
        val repo = container.repository
        val job = repo.getJob(jobId) ?: return Result.failure()
        val payload = JSONObject(job.payloadJson)
        val docId = payload.optLong("documentId", -1L)
        val sourceLang = payload.optString("sourceLang", "en")

        val doc = repo.getDocument(docId)
            ?: return failJob(repo, job, "Documento não encontrado na biblioteca.")

        val sourceText = doc.revisedText.ifBlank { doc.originalText }
        val existingParagraphs = if (job.partialOutput.isBlank()) {
            emptyList()
        } else {
            job.partialOutput.split("\n\n")
        }

        val outcome = container.translatorEngine.translateToPtBrOffline(
            originalText = sourceText,
            sourceLangCode = sourceLang,
            startParagraphIndex = job.checkpointIndex,
            existingTranslatedParagraphs = existingParagraphs,
            shouldStop = {
                if (isStopped) return@translateToPtBrOffline true
                val status = repo.getJob(jobId)?.status
                status == JobStatus.PAUSED.name || status == JobStatus.CANCELLED.name
            },
            onParagraphDone = { doneCount, totalCount, accumulated ->
                val detail = "Traduzindo localmente para PT-BR: parágrafo $doneCount de $totalCount"
                repo.updateJobProgress(
                    id = jobId,
                    status = JobStatus.RUNNING.name,
                    current = doneCount,
                    total = totalCount,
                    checkpoint = doneCount,
                    partialOutput = accumulated,
                    detail = detail
                )
                runCatching {
                    setForeground(createForegroundInfo(notifId, doc.title, detail, doneCount, totalCount))
                }
            }
        )

        val latest = repo.getJob(jobId) ?: return Result.success()
        if (latest.status == JobStatus.PAUSED.name) {
            repo.updateJobStatus(jobId, JobStatus.PAUSED.name, "Pausado no parágrafo ${latest.checkpointIndex}.")
            return Result.success()
        }
        if (isStopped || latest.status == JobStatus.CANCELLED.name) {
            repo.updateJobStatus(jobId, JobStatus.CANCELLED.name, "Tradução cancelada pelo usuário.")
            return Result.success()
        }

        return when (outcome) {
            is TranslationOutcome.Success -> {
                val doubtful = PtBrLanguageEngine.detectDoubtfulCases(outcome.translatedText)
                val updatedDoc = doc.copy(
                    translatedText = outcome.translatedText,
                    translatedSourceLang = sourceLang,
                    doubtfulCasesJson = repo.encodeDoubtfulCases(doubtful),
                    pendingDoubtfulCount = doubtful.size,
                    updatedAt = System.currentTimeMillis()
                )
                repo.updateDocument(updatedDoc)
                val cacheInfo = if (outcome.cacheHits > 0) " • ${outcome.cacheHits} parágrafo(s) reaproveitado(s) do cache" else ""
                repo.updateJob(
                    latest.copy(
                        status = JobStatus.COMPLETED.name,
                        progressCurrent = latest.progressTotal.coerceAtLeast(1),
                        resultDocumentId = doc.id,
                        statusDetail = "Tradução on-device PT-BR concluída (original preservado$cacheInfo).",
                        updatedAt = System.currentTimeMillis()
                    )
                )
                Result.success()
            }
            is TranslationOutcome.ModelNotDownloaded -> {
                failJob(
                    repo,
                    latest,
                    "Modelo local de ${outcome.missingLanguageName} não está baixado. Baixe-o explicitamente na aba Tradutor."
                )
            }
            is TranslationOutcome.Error -> failJob(repo, latest, outcome.message)
        }
    }

    private suspend fun runBatchImportJob(
        jobId: Long,
        notifId: Int,
        container: com.example.AppContainer
    ): Result {
        val repo = container.repository
        val job = repo.getJob(jobId) ?: return Result.failure()
        val payload = JSONObject(job.payloadJson)
        val uriArray = payload.optJSONArray("uris") ?: JSONArray()
        val total = uriArray.length()
        if (total == 0) return failJob(repo, job, "Nenhum arquivo informado para importação em lote.")

        var importedCount = 0
        var lastDocId: Long? = null
        val warnings = mutableListOf<String>()

        for (i in job.checkpointIndex until total) {
            val latestStatus = repo.getJob(jobId)?.status
            if (isStopped || latestStatus == JobStatus.CANCELLED.name) {
                repo.updateJobStatus(jobId, JobStatus.CANCELLED.name, "Importação cancelada pelo usuário.")
                return Result.success()
            }
            if (latestStatus == JobStatus.PAUSED.name) {
                repo.updateJobStatus(jobId, JobStatus.PAUSED.name, "Importação pausada no arquivo $i de $total.")
                return Result.success()
            }

            val uriStr = uriArray.getString(i)
            val detail = "Importando arquivo ${i + 1} de $total..."
            runCatching {
                setForeground(createForegroundInfo(notifId, job.title, detail, i, total))
            }

            runCatching {
                val parsedList = container.parserEngine.parseUri(Uri.parse(uriStr))
                parsedList.forEach { parsed ->
                    val recovery = PtBrLanguageEngine.recoverAndReviewPtBr(parsed.plainText)
                    val id = repo.saveDocument(
                        DocumentEntity(
                            title = parsed.title,
                            sourceUri = uriStr,
                            sourceFormat = parsed.format.name,
                            originalText = parsed.plainText,
                            revisedText = recovery.revisedText,
                            blocksJson = repo.encodeBlocks(parsed.blocks),
                            doubtfulCasesJson = repo.encodeDoubtfulCases(recovery.doubtfulCases),
                            pendingDoubtfulCount = recovery.doubtfulCases.size,
                            wordCount = PtBrLanguageEngine.countWords(parsed.plainText),
                            pageCount = parsed.pageCount,
                            isScannedPdf = parsed.isScannedPdf,
                            folderTag = "Importados"
                        )
                    )
                    lastDocId = id
                    importedCount++
                    parsed.warningMessage?.let { warnings += "${parsed.title}: $it" }
                }
            }.onFailure { err ->
                warnings += err.localizedMessage ?: "Arquivo ${i + 1} incompatível ou protegido."
            }

            repo.updateJobProgress(
                id = jobId,
                status = JobStatus.RUNNING.name,
                current = i + 1,
                total = total,
                checkpoint = i + 1,
                partialOutput = "$importedCount",
                detail = "Processados ${i + 1} de $total arquivos ($importedCount importados)"
            )
        }

        val latest = repo.getJob(jobId) ?: return Result.success()
        val summary = buildString {
            append("Importação concluída: $importedCount documento(s) na biblioteca.")
            if (warnings.isNotEmpty()) append(" Avisos: ${warnings.take(2).joinToString(" | ")}")
        }
        repo.updateJob(
            latest.copy(
                status = JobStatus.COMPLETED.name,
                progressCurrent = total,
                progressTotal = total,
                resultDocumentId = lastDocId,
                statusDetail = summary,
                updatedAt = System.currentTimeMillis()
            )
        )
        return Result.success()
    }

    private suspend fun failJob(
        repo: com.example.data.repository.LeitorWordRepository,
        job: com.example.data.db.ProcessingJobEntity,
        message: String
    ): Result {
        repo.updateJob(
            job.copy(
                status = JobStatus.FAILED.name,
                statusDetail = message,
                errorMessage = message,
                updatedAt = System.currentTimeMillis()
            )
        )
        return Result.failure()
    }

    private fun createForegroundInfo(
        notificationId: Int,
        title: String,
        contentText: String,
        progress: Int,
        max: Int
    ): ForegroundInfo {
        ensureNotificationChannel(applicationContext)
        val cancelIntent = WorkManager.getInstance(applicationContext).createCancelPendingIntent(id)
        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("LeitorWord • $title")
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(max.coerceAtLeast(1), progress.coerceIn(0, max.coerceAtLeast(1)), max <= 0)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                applicationContext.getString(R.string.notif_action_cancel),
                cancelIntent
            )
            .build()

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(notificationId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(notificationId, notification)
        }
    }

    companion object {
        const val KEY_JOB_ID = "job_id"
        const val CHANNEL_ID = "leitorword_processing_channel"
        private const val NOTIFICATION_BASE_ID = 40280

        fun ensureNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notif_channel_processing_name),
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = context.getString(R.string.notif_channel_processing_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }
}
