package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import com.example.data.db.DarkMoonWorkEntity
import com.example.data.model.DarkMoonChapter
import com.example.data.model.DocumentBlock
import com.example.data.model.DocxFormattingConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Motor nativo do estúdio Dark Moon:
 * - Gera capas PNG reais via Canvas (preto/roxo/carmesim) ou importa capa via Photo Picker.
 * - Monta blocos estruturados (capa + ficha + sinopse + capítulos) para exportação DOCX.
 * - Gera pacotes reais de entrega (.txt, .html, .md, .json ou pacote .zip completo com manifesto SHA-256).
 */
class DarkMoonEngine(private val context: Context) {

    private fun coversDir(): File = File(context.filesDir, "dark_moon_covers").apply { mkdirs() }

    suspend fun generateCoverPng(
        workId: Long,
        title: String,
        author: String,
        collectionName: String,
        style: String = "AMETHYST" // AMETHYST, OBSIDIAN, CRIMSON
    ): File = withContext(Dispatchers.IO) {
        val width = 900
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val (topColor, midColor, botColor, accentColor) = when (style.uppercase()) {
            "CRIMSON" -> listOf(
                Color.parseColor("#08040A"),
                Color.parseColor("#2A0C22"),
                Color.parseColor("#0B0408"),
                Color.parseColor("#FF4D6D")
            )
            "OBSIDIAN" -> listOf(
                Color.parseColor("#040308"),
                Color.parseColor("#161129"),
                Color.parseColor("#040308"),
                Color.parseColor("#C5A3FF")
            )
            else -> listOf(
                Color.parseColor("#090514"),
                Color.parseColor("#351869"),
                Color.parseColor("#0A0612"),
                Color.parseColor("#A970FF")
            )
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(topColor, midColor, botColor),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Moldura ornamental Dark Moon
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 6f
            color = accentColor
        }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 28f, 28f, borderPaint)

        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(120, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(68f, 68f, width - 68f, height - 68f), 20f, 20f, innerBorderPaint)

        // Lua crescente estilizada no topo
        val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawCircle(width / 2f, 220f, 72f, moonPaint)
        val cutoutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = midColor }
        canvas.drawCircle(width / 2f + 26f, 204f, 62f, cutoutPaint)

        // Tag da coleção
        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E0C8FF")
            textSize = 30f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.12f
        }
        canvas.drawText(collectionName.ifBlank { "COLEÇÃO DARK MOON" }.uppercase().take(30), width / 2f, 360f, tagPaint)

        // Título com quebra de linha automática
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 66f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val wrappedTitle = wrapText(title.ifBlank { "Obra Dark Moon" }, titlePaint, width - 190f).take(5)
        var y = 520f
        for (line in wrappedTitle) {
            canvas.drawText(line, width / 2f, y, titlePaint)
            y += 84f
        }

        // Linha divisória carmesim/roxa
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF4D6D")
            strokeWidth = 5f
        }
        canvas.drawLine(width * 0.3f, y + 36f, width * 0.7f, y + 36f, divPaint)

        // Autor
        val authorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#EAE3FF")
            textSize = 40f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(author.ifBlank { "Autor não informado" }.take(38), width / 2f, height - 210f, authorPaint)

        // Rodapé discreto
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, 200, 185, 240)
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("DARK MOON • LEITORWORD", width / 2f, height - 110f, footerPaint)

        val outFile = File(coversDir(), "cover_work_${workId}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bitmap.recycle()
        outFile
    }

    suspend fun importCoverFromUri(workId: Long, sourceUri: Uri): File = withContext(Dispatchers.IO) {
        val raw = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Não foi possível ler a imagem selecionada.")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sample = 1
        while (maxSide / sample > 1600) sample *= 2
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bmp = BitmapFactory.decodeByteArray(raw, 0, raw.size, decodeOpts)
            ?: throw IllegalStateException("Formato de imagem inválido para capa PNG.")

        val outFile = File(coversDir(), "cover_work_${workId}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        bmp.recycle()
        outFile
    }

    fun exportCoverPngToStream(coverPath: String, outputStream: OutputStream): Long {
        val file = File(coverPath)
        require(file.exists() && file.isFile) { "Nenhuma capa PNG gerada ou importada para esta obra." }
        val bytes = file.readBytes()
        outputStream.write(bytes)
        outputStream.flush()
        return bytes.size.toLong()
    }

    companion object {
        fun buildDarkMoonBlocks(
            work: DarkMoonWorkEntity,
            chapters: List<DarkMoonChapter>,
            includeCover: Boolean,
            includeSynopsis: Boolean
        ): List<DocumentBlock> {
            val blocks = mutableListOf<DocumentBlock>()
            if (includeCover && work.coverImagePath.isNotBlank() && File(work.coverImagePath).exists()) {
                blocks += DocumentBlock(type = "image", imagePath = work.coverImagePath)
            }
            blocks += DocumentBlock(type = "heading1", text = work.title)
            val metaLine = buildList {
                if (work.author.isNotBlank()) add("Autor: ${work.author}")
                if (work.collectionName.isNotBlank()) add("Coleção: ${work.collectionName}")
                if (work.genre.isNotBlank()) add("Gênero: ${work.genre}")
                add("Idioma: ${work.language}")
            }.joinToString(" • ")
            blocks += DocumentBlock(type = "paragraph", text = metaLine)

            if (includeSynopsis && work.synopsis.isNotBlank()) {
                blocks += DocumentBlock(type = "heading2", text = "Sinopse")
                blocks += DocumentBlock(type = "paragraph", text = work.synopsis)
            }

            chapters.forEachIndexed { idx, ch ->
                blocks += DocumentBlock(
                    type = "heading2",
                    text = ch.title.ifBlank { "Capítulo ${idx + 1}" }
                )
                ch.content.replace("\r\n", "\n").split("\n\n")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .forEach { para ->
                        blocks += DocumentBlock(type = "paragraph", text = para)
                    }
            }
            return blocks
        }

        fun buildPlainText(work: DarkMoonWorkEntity, chapters: List<DarkMoonChapter>): String = buildString {
            appendLine(work.title.uppercase())
            if (work.author.isNotBlank()) appendLine("Autor: ${work.author}")
            if (work.collectionName.isNotBlank()) appendLine("Coleção: ${work.collectionName}")
            if (work.genre.isNotBlank()) appendLine("Gênero: ${work.genre}")
            if (work.synopsis.isNotBlank()) {
                appendLine()
                appendLine("SINOPSE")
                appendLine(work.synopsis)
            }
            chapters.forEachIndexed { idx, ch ->
                appendLine()
                appendLine("=== ${ch.title.ifBlank { "Capítulo ${idx + 1}" }} [${ch.status}] ===")
                appendLine(ch.content)
            }
        }.trim()

        fun buildMarkdown(work: DarkMoonWorkEntity, chapters: List<DarkMoonChapter>): String = buildString {
            appendLine("# ${work.title}")
            if (work.author.isNotBlank()) appendLine("**Autor:** ${work.author}  ")
            if (work.collectionName.isNotBlank()) appendLine("**Coleção:** ${work.collectionName}  ")
            if (work.genre.isNotBlank()) appendLine("**Gênero:** ${work.genre}  ")
            if (work.tags.isNotBlank()) appendLine("**Tags:** ${work.tags}")
            if (work.synopsis.isNotBlank()) {
                appendLine()
                appendLine("## Sinopse")
                appendLine(work.synopsis)
            }
            chapters.forEachIndexed { idx, ch ->
                appendLine()
                appendLine("## ${ch.title.ifBlank { "Capítulo ${idx + 1}" }}")
                appendLine()
                appendLine(ch.content)
            }
        }.trim()

        fun buildHtml(work: DarkMoonWorkEntity, chapters: List<DarkMoonChapter>): String {
            fun esc(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            return buildString {
                appendLine("<!DOCTYPE html><html lang=\"pt-BR\"><head><meta charset=\"UTF-8\"/>")
                appendLine("<title>${esc(work.title)}</title>")
                appendLine("<style>body{background:#09070e;color:#f3eeff;font-family:Georgia,serif;max-width:760px;margin:2rem auto;padding:0 1rem;line-height:1.7}h1,h2{color:#c084fc}</style>")
                appendLine("</head><body>")
                appendLine("<h1>${esc(work.title)}</h1>")
                if (work.author.isNotBlank()) appendLine("<p><strong>Autor:</strong> ${esc(work.author)}</p>")
                if (work.synopsis.isNotBlank()) appendLine("<section><h2>Sinopse</h2><p>${esc(work.synopsis).replace("\n", "<br/>")}</p></section>")
                chapters.forEachIndexed { idx, ch ->
                    appendLine("<article><h2>${esc(ch.title.ifBlank { "Capítulo ${idx + 1}" })}</h2>")
                    ch.content.split("\n\n").filter { it.isNotBlank() }.forEach { para ->
                        appendLine("<p>${esc(para).replace("\n", "<br/>")}</p>")
                    }
                    appendLine("</article>")
                }
                appendLine("</body></html>")
            }
        }

        fun exportWorkPackageZip(
            work: DarkMoonWorkEntity,
            chapters: List<DarkMoonChapter>,
            docxExporter: DocxExporterEngine,
            outputStream: OutputStream
        ): Pair<Long, String> {
            val txtBytes = buildPlainText(work, chapters).toByteArray(Charsets.UTF_8)
            val mdBytes = buildMarkdown(work, chapters).toByteArray(Charsets.UTF_8)
            val htmlBytes = buildHtml(work, chapters).toByteArray(Charsets.UTF_8)
            val docxBuffer = ByteArrayOutputStream()
            val blocks = buildDarkMoonBlocks(work, chapters, includeCover = true, includeSynopsis = true)
            docxExporter.exportToStream(
                outputName = "${work.title}.docx",
                options = DocxExporterEngine.ExportOptions(
                    title = work.title,
                    blocks = blocks,
                    fallbackPlainText = buildPlainText(work, chapters),
                    losslessMaxCompression = true,
                    formatting = DocxFormattingConfig(includeTitlePage = true)
                ),
                outputStream = docxBuffer
            )
            val docxBytes = docxBuffer.toByteArray()

            val entries = linkedMapOf<String, ByteArray>(
                "obra.txt" to txtBytes,
                "obra.md" to mdBytes,
                "obra.html" to htmlBytes,
                "obra.docx" to docxBytes
            )
            val coverFile = work.coverImagePath.takeIf { it.isNotBlank() }?.let { File(it) }
            if (coverFile != null && coverFile.exists() && coverFile.isFile) {
                entries["capa.png"] = coverFile.readBytes()
            }

            val manifestText = buildString {
                appendLine("DARK MOON — MANIFESTO DE INTEGRIDADE SHA-256")
                appendLine("Obra: ${work.title}")
                appendLine("Autor: ${work.author}")
                appendLine("Coleção: ${work.collectionName}")
                appendLine("Capítulos: ${chapters.size}")
                appendLine()
                entries.forEach { (name, bytes) ->
                    appendLine("$name | ${bytes.size} bytes | SHA-256=${BackupIntegrityEngine.sha256Hex(bytes)}")
                }
            }
            entries["manifesto_sha256.txt"] = manifestText.toByteArray(Charsets.UTF_8)

            val zipBuffer = ByteArrayOutputStream()
            ZipOutputStream(zipBuffer).use { zos ->
                zos.setLevel(Deflater.BEST_COMPRESSION)
                entries.forEach { (name, data) ->
                    zos.putNextEntry(ZipEntry(name))
                    zos.write(data)
                    zos.closeEntry()
                }
            }
            val finalBytes = zipBuffer.toByteArray()
            val archiveSha = BackupIntegrityEngine.sha256Hex(finalBytes)
            outputStream.write(finalBytes)
            outputStream.flush()
            return finalBytes.size.toLong() to archiveSha
        }

        private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
            val words = text.split(Regex("\\s+")).filter { it.isNotBlank() }
            if (words.isEmpty()) return listOf(text)
            val lines = mutableListOf<String>()
            var current = StringBuilder()
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = StringBuilder(candidate)
                } else {
                    if (current.isNotEmpty()) lines += current.toString()
                    current = StringBuilder(word)
                }
            }
            if (current.isNotEmpty()) lines += current.toString()
            return lines
        }
    }
}
