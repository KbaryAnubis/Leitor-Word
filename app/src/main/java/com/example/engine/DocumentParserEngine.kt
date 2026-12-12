package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.DocumentBlock
import com.example.data.model.DocumentFormat
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.util.UUID
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

data class ParsedDocumentResult(
    val title: String,
    val format: DocumentFormat,
    val plainText: String,
    val blocks: List<DocumentBlock>,
    val pageCount: Int = 1,
    val isScannedPdf: Boolean = false,
    val warningMessage: String? = null
)

/**
 * Equivalente Android de engine.py e pdf_core.py.
 * Lê PDF (PDFBox + PdfRenderer), DOCX (OOXML), EPUB (sem contorno de DRM), HTML, TXT e ZIP via SAF.
 */
class DocumentParserEngine(private val context: Context) {

    suspend fun parseUri(
        uri: Uri,
        pdfStartPageOneBased: Int? = null,
        pdfEndPageOneBased: Int? = null
    ): List<ParsedDocumentResult> = withContext(Dispatchers.IO) {
        val displayName = resolveDisplayName(uri) ?: "Documento"
        val ext = displayName.substringAfterLast('.', "").lowercase()
        val mime = context.contentResolver.getType(uri).orEmpty().lowercase()

        val format = when {
            ext == "pdf" || mime.contains("pdf") -> DocumentFormat.PDF
            ext == "docx" || mime.contains("wordprocessingml") -> DocumentFormat.DOCX
            ext == "epub" || mime.contains("epub") -> DocumentFormat.EPUB
            ext == "html" || ext == "htm" || mime.contains("html") -> DocumentFormat.HTML
            ext == "zip" || mime.contains("zip") -> DocumentFormat.ZIP_IMPORT
            else -> DocumentFormat.TXT
        }

        if (format == DocumentFormat.ZIP_IMPORT) {
            return@withContext parseZipBatch(uri, displayName)
        }

        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Não foi possível abrir o arquivo selecionado.")

        val title = displayName.substringBeforeLast('.').ifBlank { displayName }
        listOf(parseBytes(bytes, title, format, pdfStartPageOneBased, pdfEndPageOneBased))
    }

    fun parseBytes(
        bytes: ByteArray,
        title: String,
        format: DocumentFormat,
        pdfStartPageOneBased: Int? = null,
        pdfEndPageOneBased: Int? = null
    ): ParsedDocumentResult {
        return when (format) {
            DocumentFormat.PDF -> parsePdfBytes(bytes, title, pdfStartPageOneBased, pdfEndPageOneBased)
            DocumentFormat.DOCX -> parseDocxBytes(bytes, title)
            DocumentFormat.EPUB -> parseEpubBytes(bytes, title)
            DocumentFormat.HTML, DocumentFormat.WEB -> parseHtmlBytes(bytes, title, format)
            DocumentFormat.TXT, DocumentFormat.OCR_IMAGE, DocumentFormat.ZIP_IMPORT -> parseTxtBytes(bytes, title)
        }
    }

    private fun parsePdfBytes(
        bytes: ByteArray,
        title: String,
        startPageOneBased: Int? = null,
        endPageOneBased: Int? = null
    ): ParsedDocumentResult {
        return try {
            PDDocument.load(ByteArrayInputStream(bytes)).use { document ->
                if (document.isEncrypted) {
                    throw SecurityException(
                        "Este PDF possui proteção/DRM por senha. O LeitorWord não contorna criptografia ou DRM."
                    )
                }
                val totalPages = document.numberOfPages.coerceAtLeast(1)
                val safeStart = (startPageOneBased ?: 1).coerceIn(1, totalPages)
                val safeEnd = (endPageOneBased ?: totalPages).coerceIn(safeStart, totalPages)
                val selectedPagesCount = (safeEnd - safeStart + 1).coerceAtLeast(1)

                val stripper = PDFTextStripper().apply {
                    sortByPosition = true
                    startPage = safeStart
                    endPage = safeEnd
                }
                val extracted = stripper.getText(document).orEmpty().trim()
                val avgCharsPerPage = extracted.length / selectedPagesCount
                val isScanned = extracted.isBlank() || avgCharsPerPage < 25

                val suffix = if (safeStart > 1 || safeEnd < totalPages) " (págs. $safeStart–$safeEnd)" else ""
                val resolvedTitle = "$title$suffix"
                val blocks = buildBlocksFromPlainText(resolvedTitle, extracted)
                val warning = if (isScanned) {
                    "PDF aparenta ser digitalizado ou misto (pouco texto selecionável). Use a aba OCR para reconhecimento local PT-BR."
                } else null

                ParsedDocumentResult(
                    title = resolvedTitle,
                    format = DocumentFormat.PDF,
                    plainText = extracted,
                    blocks = blocks,
                    pageCount = selectedPagesCount,
                    isScannedPdf = isScanned,
                    warningMessage = warning
                )
            }
        } catch (se: SecurityException) {
            throw se
        } catch (e: Exception) {
            throw IllegalStateException("Falha ao ler PDF: ${e.localizedMessage ?: "formato incompatível"}", e)
        }
    }

    fun parseDocxBytes(
        bytes: ByteArray,
        title: String,
        mediaOutputDir: File? = null
    ): ParsedDocumentResult {
        val targetMediaDir = mediaOutputDir ?: File(context.filesDir, "extracted_media")
        return parseDocxBytesStandalone(bytes, title, targetMediaDir)
    }

    private fun parseEpubBytes(bytes: ByteArray, title: String): ParsedDocumentResult {
        val entries = linkedMapOf<String, ByteArray>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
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

        // Política anti-contorno de DRM: detectar META-INF/encryption.xml
        val encryptionXml = entries["META-INF/encryption.xml"]?.toString(Charsets.UTF_8).orEmpty()
        if (encryptionXml.contains("EncryptedData", ignoreCase = true) &&
            !encryptionXml.contains("font", ignoreCase = true)
        ) {
            throw SecurityException(
                "EPUB protegido por DRM detectado (META-INF/encryption.xml). O LeitorWord não contorna DRM."
            )
        }

        val htmlEntries = entries
            .filterKeys {
                val lower = it.lowercase()
                (lower.endsWith(".xhtml") || lower.endsWith(".html") || lower.endsWith(".htm")) &&
                    !lower.contains("nav.") && !lower.contains("toc.")
            }
            .toSortedMap()

        if (htmlEntries.isEmpty()) {
            throw IllegalStateException("Nenhum conteúdo XHTML/HTML legível encontrado neste EPUB.")
        }

        val blocks = mutableListOf<DocumentBlock>()
        var extractedTitle = title
        htmlEntries.values.forEach { chapterBytes ->
            val doc = Jsoup.parse(decodeSmartCharset(chapterBytes))
            if (extractedTitle == title && doc.title().isNotBlank()) {
                extractedTitle = doc.title().trim()
            }
            blocks += extractBlocksFromJsoup(doc.body())
        }

        val plain = blocksToPlainText(blocks)
        return ParsedDocumentResult(
            title = extractedTitle,
            format = DocumentFormat.EPUB,
            plainText = plain,
            blocks = blocks,
            pageCount = htmlEntries.size.coerceAtLeast(1)
        )
    }

    fun parseHtmlBytes(bytes: ByteArray, title: String, format: DocumentFormat): ParsedDocumentResult {
        val html = decodeSmartCharset(bytes)
        val doc = Jsoup.parse(html)
        doc.select("script, style, noscript, iframe, svg").remove()
        val resolvedTitle = doc.title().trim().ifBlank { title }
        val blocks = extractBlocksFromJsoup(doc.body())
        val plain = blocksToPlainText(blocks)
        return ParsedDocumentResult(
            title = resolvedTitle,
            format = format,
            plainText = plain,
            blocks = blocks,
            pageCount = (plain.length / 2200).coerceAtLeast(1)
        )
    }

    private fun parseTxtBytes(bytes: ByteArray, title: String): ParsedDocumentResult {
        val text = decodeSmartCharset(bytes)
        val blocks = buildBlocksFromPlainText(title, text)
        return ParsedDocumentResult(
            title = title,
            format = DocumentFormat.TXT,
            plainText = text,
            blocks = blocks,
            pageCount = (text.length / 2200).coerceAtLeast(1)
        )
    }

    private fun parseZipBatch(uri: Uri, zipDisplayName: String): List<ParsedDocumentResult> {
        val results = mutableListOf<ParsedDocumentResult>()
        val supported = setOf("pdf", "docx", "epub", "txt", "html", "htm")

        context.contentResolver.openInputStream(uri)?.use { stream ->
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val safeName = entry.name.replace('\\', '/')
                    if (!entry.isDirectory && !safeName.contains("..") && !safeName.startsWith("__MACOSX")) {
                        val fileName = safeName.substringAfterLast('/')
                        val ext = fileName.substringAfterLast('.', "").lowercase()
                        if (ext in supported) {
                            val itemBytes = readZipEntryBounded(zis, maxBytes = 25 * 1024 * 1024)
                            val itemTitle = fileName.substringBeforeLast('.').ifBlank { zipDisplayName }
                            val format = DocumentFormat.fromExtension(ext)
                            runCatching {
                                results += parseBytes(itemBytes, itemTitle, format)
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }
        if (results.isEmpty()) {
            throw IllegalStateException("Nenhum documento compatível (PDF, DOCX, EPUB, TXT, HTML) encontrado no ZIP.")
        }
        return results
    }

    private fun readZipEntryBounded(zis: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = zis.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) {
                throw IllegalStateException("Arquivo dentro do ZIP excede o limite de segurança de 25 MB.")
            }
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    /**
     * Renderiza uma página de PDF usando android.graphics.pdf.PdfRenderer nativo (para Leitor visual e OCR).
     */
    suspend fun renderPdfPageBitmap(uri: Uri, pageIndex: Int, targetWidthPx: Int = 1440): Pair<Bitmap, Int>? =
        withContext(Dispatchers.IO) {
            val pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return@withContext null
            pfd.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    val count = renderer.pageCount
                    if (count <= 0) return@withContext null
                    val safeIndex = pageIndex.coerceIn(0, count - 1)
                    renderer.openPage(safeIndex).use { page ->
                        val scale = targetWidthPx.toFloat() / page.width.coerceAtLeast(1)
                        val width = targetWidthPx.coerceIn(480, 2200)
                        val height = (page.height * scale).toInt().coerceIn(480, 3200)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap to count
                    }
                }
            }
        }

    fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')
    }

    companion object {
        fun parseDocxBytesStandalone(
            bytes: ByteArray,
            title: String,
            mediaOutputDir: File? = null
        ): ParsedDocumentResult {
            val entries = linkedMapOf<String, ByteArray>()
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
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
            val documentXml = entries["word/document.xml"]
                ?: throw IllegalStateException("Arquivo DOCX inválido: word/document.xml ausente.")
            val relMap = parseDocxRelationships(entries["word/_rels/document.xml.rels"])
            val extractedImages = mutableMapOf<String, String>()
            if (mediaOutputDir != null) {
                mediaOutputDir.mkdirs()
                relMap.forEach { (rId, target) ->
                    val normalizedPath = if (target.startsWith("word/")) target else "word/${target.trimStart('/')}"
                    val mediaBytes = entries[normalizedPath]
                    if (mediaBytes != null && normalizedPath.contains("media/")) {
                        val ext = normalizedPath.substringAfterLast('.', "png")
                        val destFile = File(mediaOutputDir, "${UUID.randomUUID()}.$ext")
                        destFile.writeBytes(mediaBytes)
                        extractedImages[rId] = destFile.absolutePath
                    }
                }
            }
            val blocks = parseWordDocumentXml(documentXml, extractedImages)
            val plain = blocksToPlainText(blocks)
            return ParsedDocumentResult(
                title = title,
                format = DocumentFormat.DOCX,
                plainText = plain,
                blocks = blocks,
                pageCount = (plain.length / 2200).coerceAtLeast(1)
            )
        }

        private fun parseDocxRelationships(relsBytes: ByteArray?): Map<String, String> {
            if (relsBytes == null) return emptyMap()
            val result = mutableMapOf<String, String>()
            val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(relsBytes))
            val nodes = doc.getElementsByTagName("Relationship")
            for (i in 0 until nodes.length) {
                val el = nodes.item(i) as? Element ?: continue
                val id = el.getAttribute("Id")
                val target = el.getAttribute("Target")
                if (id.isNotBlank() && target.isNotBlank()) {
                    result[id] = target
                }
            }
            return result
        }

        private fun parseWordDocumentXml(
            xmlBytes: ByteArray,
            extractedImages: Map<String, String>
        ): List<DocumentBlock> {
            val blocks = mutableListOf<DocumentBlock>()
            val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            val doc = factory.newDocumentBuilder().parse(ByteArrayInputStream(xmlBytes))
            val bodyNodes = doc.getElementsByTagNameNS("*", "body")
            val body = if (bodyNodes.length > 0) bodyNodes.item(0) else doc.documentElement
            val children = body.childNodes

            for (i in 0 until children.length) {
                val node = children.item(i)
                if (node.nodeType != Node.ELEMENT_NODE) continue
                val localName = node.localName ?: node.nodeName.substringAfter(':')
                when (localName) {
                    "p" -> {
                        val el = node as Element
                        var style = ""
                        val pStyles = el.getElementsByTagNameNS("*", "pStyle")
                        if (pStyles.length > 0) {
                            val stEl = pStyles.item(0) as? Element
                            style = stEl?.getAttributeNS("*", "val")
                                ?.ifBlank { stEl.getAttribute("w:val") }
                                .orEmpty()
                        }

                        val blips = el.getElementsByTagNameNS("*", "blip")
                        for (b in 0 until blips.length) {
                            val blipEl = blips.item(b) as? Element ?: continue
                            val rId = blipEl.getAttributeNS("*", "embed")
                                .ifBlank { blipEl.getAttribute("r:embed") }
                            val path = extractedImages[rId]
                            if (!path.isNullOrBlank()) {
                                blocks += DocumentBlock(type = "image", imagePath = path)
                            }
                        }

                        val text = extractParagraphText(el)
                        if (text.isNotBlank()) {
                            val styleLower = style.lowercase()
                            val type = when {
                                styleLower.contains("heading1") || styleLower.contains("titulo1") || styleLower == "title" -> "heading1"
                                styleLower.contains("heading") || styleLower.contains("titulo") -> "heading2"
                                else -> "paragraph"
                            }
                            blocks += DocumentBlock(type = type, text = text)
                        }
                    }
                    "tbl" -> {
                        val tblEl = node as Element
                        val rows = mutableListOf<List<String>>()
                        val trNodes = tblEl.getElementsByTagNameNS("*", "tr")
                        for (r in 0 until trNodes.length) {
                            val trEl = trNodes.item(r) as? Element ?: continue
                            val cells = mutableListOf<String>()
                            val tcNodes = trEl.getElementsByTagNameNS("*", "tc")
                            for (c in 0 until tcNodes.length) {
                                val tcEl = tcNodes.item(c) as? Element ?: continue
                                cells += extractParagraphText(tcEl).trim()
                            }
                            if (cells.isNotEmpty()) rows += cells
                        }
                        if (rows.isNotEmpty()) {
                            blocks += DocumentBlock(type = "table", rows = rows)
                        }
                    }
                }
            }
            return blocks
        }

        private fun extractParagraphText(node: Node): String {
            val sb = StringBuilder()
            fun walk(current: Node) {
                if (current.nodeType == Node.ELEMENT_NODE) {
                    val name = current.localName ?: current.nodeName.substringAfter(':')
                    when (name) {
                        "t" -> {
                            sb.append(current.textContent.orEmpty())
                            return
                        }
                        "tab" -> {
                            sb.append('\t')
                            return
                        }
                        "br" -> {
                            sb.append('\n')
                            return
                        }
                    }
                }
                val children = current.childNodes
                for (i in 0 until children.length) {
                    walk(children.item(i))
                }
            }
            walk(node)
            return sb.toString()
        }

        fun decodeSmartCharset(bytes: ByteArray): String {
            if (bytes.size >= 3 &&
                bytes[0] == 0xEF.toByte() &&
                bytes[1] == 0xBB.toByte() &&
                bytes[2] == 0xBF.toByte()
            ) {
                return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
            }
            return try {
                val decoder = Charsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                decoder.decode(ByteBuffer.wrap(bytes)).toString()
            } catch (_: Exception) {
                String(bytes, Charset.forName("windows-1252"))
            }
        }

        fun extractBlocksFromJsoup(root: org.jsoup.nodes.Element?): List<DocumentBlock> {
            if (root == null) return emptyList()
            val blocks = mutableListOf<DocumentBlock>()
            val elements = root.select("h1, h2, h3, h4, p, li, table, pre")
            for (el in elements) {
                if (el.parents().any { it.tagName() == "table" } && el.tagName() != "table") continue
                when (el.tagName()) {
                    "h1" -> el.text().trim().takeIf { it.isNotEmpty() }?.let {
                        blocks += DocumentBlock(type = "heading1", text = it)
                    }
                    "h2", "h3", "h4" -> el.text().trim().takeIf { it.isNotEmpty() }?.let {
                        blocks += DocumentBlock(type = "heading2", text = it)
                    }
                    "table" -> {
                        val rows = el.select("tr").map { row ->
                            row.select("th, td").map { it.text().trim() }
                        }.filter { it.isNotEmpty() }
                        if (rows.isNotEmpty()) {
                            blocks += DocumentBlock(type = "table", rows = rows)
                        }
                    }
                    "li" -> el.text().trim().takeIf { it.isNotEmpty() }?.let {
                        blocks += DocumentBlock(type = "paragraph", text = "• $it")
                    }
                    else -> el.text().trim().takeIf { it.isNotEmpty() }?.let {
                        blocks += DocumentBlock(type = "paragraph", text = it)
                    }
                }
            }
            if (blocks.isEmpty()) {
                val fallback = root.text().trim()
                if (fallback.isNotEmpty()) {
                    blocks += DocumentBlock(type = "paragraph", text = fallback)
                }
            }
            return blocks
        }

        fun buildBlocksFromPlainText(title: String, text: String): List<DocumentBlock> {
            val blocks = mutableListOf<DocumentBlock>()
            if (title.isNotBlank()) {
                blocks += DocumentBlock(type = "heading1", text = title)
            }
            text.replace("\r\n", "\n")
                .split(Regex("\n{2,}"))
                .map { it.trimEnd() }
                .filter { it.isNotBlank() }
                .forEach { para ->
                    blocks += DocumentBlock(type = "paragraph", text = para)
                }
            return blocks
        }

        fun blocksToPlainText(blocks: List<DocumentBlock>): String {
            return blocks.mapNotNull { block ->
                when (block.type) {
                    "heading1", "heading2", "paragraph" -> block.text.takeIf { it.isNotBlank() }
                    "table" -> block.rows.joinToString("\n") { it.joinToString("\t") }
                    "image" -> "[Imagem preservada: ${block.imagePath?.substringAfterLast('/') ?: "mídia"}]"
                    else -> block.text.takeIf { it.isNotBlank() }
                }
            }.joinToString("\n\n")
        }
    }
}
