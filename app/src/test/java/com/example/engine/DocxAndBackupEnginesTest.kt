package com.example.engine

import com.example.data.db.DocumentEntity
import com.example.data.db.ProcessingJobEntity
import com.example.data.model.DocumentBlock
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

class DocxAndBackupEnginesTest {

    @Test
    fun `exporta DOCX com compactacao maxima sem perdas e rele titulos tabulacoes quebras e tabelas`() {
        val exporter = DocxExporterEngine()

        val blocks = listOf(
            DocumentBlock(type = "heading1", text = "Capítulo 1 — Introdução PT-BR"),
            DocumentBlock(type = "paragraph", text = "Coluna A\tColuna B\nSegunda linha do parágrafo."),
            DocumentBlock(
                type = "table",
                rows = listOf(
                    listOf("Item", "Quantidade"),
                    listOf("Livros", "12")
                )
            )
        )

        val out = ByteArrayOutputStream()
        val report = exporter.exportToStream(
            outputName = "teste_r28.docx",
            options = DocxExporterEngine.ExportOptions(
                title = "Teste R28",
                blocks = blocks,
                fallbackPlainText = "",
                losslessMaxCompression = true
            ),
            outputStream = out
        )

        assertTrue(report.compressedBytes > 0)
        assertTrue(report.compressedBytes < report.rawBytes)
        assertEquals(2, report.paragraphCount)
        assertEquals(1, report.tableCount)

        val parsed = DocumentParserEngine.parseDocxBytesStandalone(out.toByteArray(), "Teste R28")
        assertTrue(parsed.blocks.any { it.type == "heading1" && it.text.contains("Introdução PT-BR") })
        assertTrue(parsed.blocks.any { it.type == "paragraph" && it.text.contains("\t") && it.text.contains("\n") })
        val table = parsed.blocks.firstOrNull { it.type == "table" }
        assertTrue(table != null && table.rows.size == 2 && table.rows[1][0] == "Livros")
    }

    @Test
    fun `backup SHA-256 valida arquivos integros e bloqueia ZIP adulterado`() {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val engine = BackupIntegrityEngine(moshi)

        val docs = listOf(
            DocumentEntity(
                id = 1L,
                title = "Dom Casmurro",
                sourceFormat = "EPUB",
                originalText = "Uma noite destas, vindo da cidade para o Engenho Novo...",
                wordCount = 10
            )
        )
        val jobs = listOf(
            ProcessingJobEntity(
                id = 2L,
                type = "OCR_PDF",
                title = "OCR PDF • Livro",
                status = "PAUSED",
                checkpointIndex = 4
            )
        )

        val zipOut = ByteArrayOutputStream()
        val exported = engine.exportBackup(docs, jobs, zipOut)
        assertEquals(1, exported.manifest.documentCount)

        val (validResult, payload) = engine.readAndVerifyBackup(ByteArrayInputStream(zipOut.toByteArray()))
        assertTrue(validResult.isValid)
        assertEquals(1, payload?.first?.size)
        assertEquals(4, payload?.second?.first()?.checkpointIndex)

        // Adulterar documents.json mantendo o mesmo manifest.json para testar rejeição SHA-256
        val tamperedZip = tamperZipEntry(zipOut.toByteArray(), "documents.json", "[]".toByteArray())
        val (invalidResult, rejectedPayload) = engine.readAndVerifyBackup(ByteArrayInputStream(tamperedZip))
        assertFalse(invalidResult.isValid)
        assertTrue(invalidResult.message.contains("SHA-256"))
        assertTrue(rejectedPayload == null)
    }

    @Test
    fun `decodifica TXT Windows-1252 brasileiro sem corromper acentos`() {
        val win1252Bytes = "Coração, ação e revisão PT-BR.".toByteArray(Charset.forName("windows-1252"))
        val decoded = DocumentParserEngine.decodeSmartCharset(win1252Bytes)
        assertEquals("Coração, ação e revisão PT-BR.", decoded)
    }

    @Test
    fun `chave SHA-256 da memoria de traducao eh deterministica e isola idioma de origem`() {
        val keyEn1 = LocalTranslatorEngine.computeCacheKey("en", "  Hello world  ")
        val keyEn2 = LocalTranslatorEngine.computeCacheKey("en", "Hello world")
        val keyEs = LocalTranslatorEngine.computeCacheKey("es", "Hello world")
        assertEquals(64, keyEn1.length)
        assertEquals(keyEn1, keyEn2)
        assertFalse(keyEn1 == keyEs)
    }

    private fun tamperZipEntry(originalZip: ByteArray, entryToTamper: String, newBytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        ZipInputStream(ByteArrayInputStream(originalZip)).use { zis ->
            ZipOutputStream(out).use { zos ->
                var entry = zis.nextEntry
                while (entry != null) {
                    zos.putNextEntry(ZipEntry(entry.name))
                    if (entry.name == entryToTamper) {
                        zos.write(newBytes)
                    } else {
                        zos.write(zis.readBytes())
                    }
                    zos.closeEntry()
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        return out.toByteArray()
    }
}
