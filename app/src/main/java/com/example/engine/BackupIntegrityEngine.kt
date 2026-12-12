package com.example.engine

import com.example.data.db.DocumentEntity
import com.example.data.db.ProcessingJobEntity
import com.example.data.model.BackupManifest
import com.example.data.model.BackupVerificationResult
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Backup e restauro local em ZIP com verificação criptográfica SHA-256 por arquivo de payload.
 */
class BackupIntegrityEngine(private val moshi: Moshi) {

    private val docsType = Types.newParameterizedType(List::class.java, DocumentEntity::class.java)
    private val docsAdapter = moshi.adapter<List<DocumentEntity>>(docsType)

    private val jobsType = Types.newParameterizedType(List::class.java, ProcessingJobEntity::class.java)
    private val jobsAdapter = moshi.adapter<List<ProcessingJobEntity>>(jobsType)

    private val manifestAdapter = moshi.adapter(BackupManifest::class.java)

    data class ExportBackupOutcome(
        val manifest: BackupManifest,
        val archiveSha256: String,
        val totalBytes: Long
    )

    fun exportBackup(
        documents: List<DocumentEntity>,
        jobs: List<ProcessingJobEntity>,
        outputStream: OutputStream
    ): ExportBackupOutcome {
        val docsJson = docsAdapter.toJson(documents).toByteArray(Charsets.UTF_8)
        val jobsJson = jobsAdapter.toJson(jobs).toByteArray(Charsets.UTF_8)

        val docsHash = sha256Hex(docsJson)
        val jobsHash = sha256Hex(jobsJson)

        val manifest = BackupManifest(
            formatVersion = 1,
            appVersion = "4.0.28",
            createdAt = System.currentTimeMillis(),
            documentCount = documents.size,
            jobCount = jobs.size,
            documentsSha256 = docsHash,
            jobsSha256 = jobsHash
        )
        val manifestJson = manifestAdapter.toJson(manifest).toByteArray(Charsets.UTF_8)

        val zipBuffer = ByteArrayOutputStream()
        ZipOutputStream(zipBuffer).use { zos ->
            zos.setLevel(Deflater.BEST_COMPRESSION)
            writeEntry(zos, "manifest.json", manifestJson)
            writeEntry(zos, "documents.json", docsJson)
            writeEntry(zos, "jobs.json", jobsJson)
        }

        val zipBytes = zipBuffer.toByteArray()
        outputStream.write(zipBytes)
        outputStream.flush()

        return ExportBackupOutcome(
            manifest = manifest,
            archiveSha256 = sha256Hex(zipBytes),
            totalBytes = zipBytes.size.toLong()
        )
    }

    fun readAndVerifyBackup(
        inputStream: InputStream
    ): Pair<BackupVerificationResult, Pair<List<DocumentEntity>, List<ProcessingJobEntity>>?> {
        val entries = mutableMapOf<String, ByteArray>()
        try {
            ZipInputStream(inputStream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val safeName = entry.name.replace('\\', '/')
                    if (!entry.isDirectory && !safeName.contains("..")) {
                        entries[safeName] = zis.readBytes()
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } catch (e: Exception) {
            return BackupVerificationResult(
                isValid = false,
                message = "Arquivo de backup corrompido ou formato ZIP inválido: ${e.localizedMessage}"
            ) to null
        }

        val manifestBytes = entries["manifest.json"]
            ?: return BackupVerificationResult(false, "Backup inválido: manifest.json ausente.") to null
        val docsBytes = entries["documents.json"]
            ?: return BackupVerificationResult(false, "Backup inválido: documents.json ausente.") to null
        val jobsBytes = entries["jobs.json"]
            ?: return BackupVerificationResult(false, "Backup inválido: jobs.json ausente.") to null

        val manifest = runCatching {
            manifestAdapter.fromJson(manifestBytes.toString(Charsets.UTF_8))
        }.getOrNull() ?: return BackupVerificationResult(false, "manifest.json corrompido.") to null

        val actualDocsHash = sha256Hex(docsBytes)
        val actualJobsHash = sha256Hex(jobsBytes)

        if (!actualDocsHash.equals(manifest.documentsSha256, ignoreCase = true)) {
            return BackupVerificationResult(
                isValid = false,
                message = "Falha de integridade SHA-256 em documents.json! Restauro bloqueado para proteger seus dados.",
                manifest = manifest
            ) to null
        }

        if (!actualJobsHash.equals(manifest.jobsSha256, ignoreCase = true)) {
            return BackupVerificationResult(
                isValid = false,
                message = "Falha de integridade SHA-256 em jobs.json! Restauro bloqueado para proteger seus dados.",
                manifest = manifest
            ) to null
        }

        val docs = runCatching {
            docsAdapter.fromJson(docsBytes.toString(Charsets.UTF_8)).orEmpty()
        }.getOrElse {
            return BackupVerificationResult(false, "Erro ao desserializar documentos do backup.") to null
        }

        val jobs = runCatching {
            jobsAdapter.fromJson(jobsBytes.toString(Charsets.UTF_8)).orEmpty()
        }.getOrElse {
            return BackupVerificationResult(false, "Erro ao desserializar histórico de tarefas do backup.") to null
        }

        return BackupVerificationResult(
            isValid = true,
            message = "Integridade SHA-256 verificada com sucesso (${docs.size} documentos, ${jobs.size} tarefas).",
            manifest = manifest,
            restoredDocuments = docs.size,
            restoredJobs = jobs.size
        ) to (docs to jobs)
    }

    private fun writeEntry(zos: ZipOutputStream, name: String, data: ByteArray) {
        zos.putNextEntry(ZipEntry(name))
        zos.write(data)
        zos.closeEntry()
    }

    companion object {
        fun sha256Hex(bytes: ByteArray): String {
            val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
            return digest.joinToString("") { "%02x".format(it) }
        }
    }
}
