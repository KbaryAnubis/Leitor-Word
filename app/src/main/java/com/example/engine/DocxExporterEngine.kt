package com.example.engine

import com.example.data.model.ArchiveCompressionReport
import com.example.data.model.DocumentBlock
import com.example.data.model.DocxExportReport
import com.example.data.model.DocxFormattingConfig
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.Deflater
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Gerador OOXML (.docx) nativo em Kotlin sem dependências pesadas.
 * - Compactação máxima sem perdas (Deflater.BEST_COMPRESSION = nível 9) quando habilitada.
 * - Preserva títulos (Heading1/Heading2), parágrafos, quebras (<w:br/>), tabulações (<w:tab/>),
 *   tabelas (<w:tbl>) e imagens embutidas (bytes originais sem recompressão com perdas).
 * - Suporta formatação configurável (fonte, tamanho, espaçamento, margens, cor de título) e
 *   compactador sem perdas para arquivos DOCX/EPUB/ZIP existentes.
 */
class DocxExporterEngine {

    data class ExportOptions(
        val title: String,
        val blocks: List<DocumentBlock>,
        val fallbackPlainText: String,
        val losslessMaxCompression: Boolean = true,
        val includeTables: Boolean = true,
        val includeImages: Boolean = true,
        val formatting: DocxFormattingConfig = DocxFormattingConfig()
    )

    fun exportToStream(
        outputName: String,
        options: ExportOptions,
        outputStream: OutputStream
    ): DocxExportReport {
        val effectiveBlocks = if (options.blocks.isNotEmpty()) {
            options.blocks
        } else {
            DocumentParserEngine.buildBlocksFromPlainText(options.title, options.fallbackPlainText)
        }

        val mediaEntries = mutableListOf<Triple<String, String, ByteArray>>() // rId, mediaFileName, bytes
        var imageCounter = 0
        var tableCounter = 0
        var paragraphCounter = 0

        val bodyXml = StringBuilder()
        for (block in effectiveBlocks) {
            when (block.type) {
                "heading1" -> {
                    paragraphCounter++
                    bodyXml.append(buildParagraphXml(block.text, styleId = "Heading1"))
                }
                "heading2" -> {
                    paragraphCounter++
                    bodyXml.append(buildParagraphXml(block.text, styleId = "Heading2"))
                }
                "table" -> {
                    if (options.includeTables && block.rows.isNotEmpty()) {
                        tableCounter++
                        bodyXml.append(buildTableXml(block.rows))
                    }
                }
                "image" -> {
                    val path = block.imagePath
                    if (options.includeImages && !path.isNullOrBlank()) {
                        val file = File(path)
                        if (file.exists() && file.isFile) {
                            imageCounter++
                            val ext = file.extension.lowercase().ifBlank { "png" }
                            val safeExt = if (ext in setOf("png", "jpg", "jpeg")) ext else "png"
                            val rId = "rIdImg$imageCounter"
                            val mediaName = "image$imageCounter.$safeExt"
                            mediaEntries += Triple(rId, mediaName, file.readBytes())
                            bodyXml.append(buildInlineImageXml(rId, imageCounter))
                        }
                    }
                }
                else -> {
                    paragraphCounter++
                    bodyXml.append(buildParagraphXml(block.text, styleId = null))
                }
            }
        }

        if (options.formatting.includeTitlePage && options.title.isNotBlank()) {
            bodyXml.insert(0, buildParagraphXml(options.title, styleId = "Heading1") + "<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>")
            paragraphCounter++
        }

        val marginTwips = when (options.formatting.marginPreset.uppercase()) {
            "ESTREITA" -> 720
            "LARGA" -> 1800
            else -> 1440
        }

        val documentXml = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"
                        xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"
                        xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing"
                        xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"
                        xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">
              <w:body>
                $bodyXml
                <w:sectPr>
                  <w:pgSz w:w="11906" w:h="16838"/>
                  <w:pgMar w:top="$marginTwips" w:right="$marginTwips" w:bottom="$marginTwips" w:left="$marginTwips"/>
                </w:sectPr>
              </w:body>
            </w:document>
        """.trimIndent()

        val documentRels = buildDocumentRelsXml(mediaEntries)
        val contentTypes = buildContentTypesXml(mediaEntries)

        val parts = linkedMapOf<String, ByteArray>(
            "[Content_Types].xml" to contentTypes.toByteArray(Charsets.UTF_8),
            "_rels/.rels" to ROOT_RELS_XML.toByteArray(Charsets.UTF_8),
            "word/_rels/document.xml.rels" to documentRels.toByteArray(Charsets.UTF_8),
            "word/styles.xml" to buildStylesXml(options.formatting).toByteArray(Charsets.UTF_8),
            "word/document.xml" to documentXml.toByteArray(Charsets.UTF_8)
        )
        mediaEntries.forEach { (_, mediaName, bytes) ->
            parts["word/media/$mediaName"] = bytes
        }

        val rawBytesTotal = parts.values.sumOf { it.size.toLong() }
        val buffer = ByteArrayOutputStream()
        ZipOutputStream(buffer).use { zos ->
            zos.setLevel(
                if (options.losslessMaxCompression) Deflater.BEST_COMPRESSION
                else Deflater.DEFAULT_COMPRESSION
            )
            for ((entryName, data) in parts) {
                zos.putNextEntry(ZipEntry(entryName))
                zos.write(data)
                zos.closeEntry()
            }
        }

        val compressedBytes = buffer.toByteArray()
        val (verified, verificationNote) = verifyDocxArchive(compressedBytes)

        outputStream.write(compressedBytes)
        outputStream.flush()

        return DocxExportReport(
            outputName = outputName,
            paragraphCount = paragraphCounter,
            tableCount = tableCounter,
            imageCount = imageCounter,
            rawBytes = rawBytesTotal,
            compressedBytes = compressedBytes.size.toLong(),
            losslessMaxCompression = options.losslessMaxCompression,
            verifiedOoxml = verified,
            verificationNote = verificationNote
        )
    }

    fun verifyDocxArchive(bytes: ByteArray): Pair<Boolean, String> {
        return runCatching {
            val names = mutableSetOf<String>()
            ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    names += entry.name
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
            val required = setOf("[Content_Types].xml", "_rels/.rels", "word/document.xml", "word/styles.xml")
            val missing = required - names
            if (missing.isEmpty()) {
                true to "Arquivo OOXML íntegro (${names.size} partes verificadas)."
            } else {
                false to "Partes ausentes no OOXML: ${missing.joinToString()}"
            }
        }.getOrElse { err ->
            false to "Erro ao validar OOXML: ${err.localizedMessage}"
        }
    }

    /**
     * Recompacta qualquer arquivo DOCX, EPUB ou ZIP com nível máximo sem perdas (DEFLATE 9),
     * preservando integralmente todos os arquivos internos e verificando a integridade do ZIP resultante.
     */
    fun recompressArchiveLosslessly(
        outputName: String,
        inputStream: InputStream,
        outputStream: OutputStream
    ): ArchiveCompressionReport {
        val sourceBytes = inputStream.readBytes()
        val outBuffer = ByteArrayOutputStream()
        var entryCount = 0

        ZipInputStream(ByteArrayInputStream(sourceBytes)).use { zis ->
            ZipOutputStream(outBuffer).use { zos ->
                zos.setLevel(Deflater.BEST_COMPRESSION)
                var entry = zis.nextEntry
                while (entry != null) {
                    val safeName = entry.name
                    if (!safeName.contains("..") && !safeName.startsWith("/")) {
                        val entryBytes = zis.readBytes()
                        zos.putNextEntry(ZipEntry(safeName))
                        zos.write(entryBytes)
                        zos.closeEntry()
                        entryCount++
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }

        val resultBytes = outBuffer.toByteArray()
        val valid = entryCount > 0 && runCatching {
            ZipInputStream(ByteArrayInputStream(resultBytes)).use { zis ->
                var count = 0
                while (zis.nextEntry != null) {
                    count++
                    zis.closeEntry()
                }
                count == entryCount
            }
        }.getOrDefault(false)

        outputStream.write(resultBytes)
        outputStream.flush()

        return ArchiveCompressionReport(
            outputName = outputName,
            originalBytes = sourceBytes.size.toLong(),
            compressedBytes = resultBytes.size.toLong(),
            entryCount = entryCount,
            validArchive = valid,
            detail = if (valid) {
                "Compactação máxima sem perdas concluída ($entryCount itens validados)."
            } else {
                "Nenhum item ZIP compatível encontrado para compactação."
            }
        )
    }

    private fun buildStylesXml(fmt: DocxFormattingConfig): String {
        val safeFont = escapeXml(fmt.fontFamily.ifBlank { "Calibri" })
        val halfPtBody = (fmt.fontSizePt.coerceIn(9, 24) * 2)
        val halfPtH1 = ((fmt.fontSizePt + 5).coerceIn(14, 30) * 2)
        val halfPtH2 = ((fmt.fontSizePt + 2).coerceIn(12, 26) * 2)
        val lineVal = (fmt.lineSpacingMultiplier.coerceIn(1.0f, 2.5f) * 240).toInt()
        val safeHex = fmt.headingColorHex.filter { it.isLetterOrDigit() }.take(6).ifBlank { "3C1E70" }

        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
                <w:name w:val="Normal"/>
                <w:pPr><w:spacing w:line="$lineVal" w:lineRule="auto" w:after="120"/></w:pPr>
                <w:rPr>
                  <w:rFonts w:ascii="$safeFont" w:hAnsi="$safeFont"/>
                  <w:lang w:val="pt-BR"/>
                  <w:sz w:val="$halfPtBody"/>
                </w:rPr>
              </w:style>
              <w:style w:type="paragraph" w:styleId="Heading1">
                <w:name w:val="heading 1"/>
                <w:basedOn w:val="Normal"/>
                <w:rPr>
                  <w:rFonts w:ascii="$safeFont" w:hAnsi="$safeFont"/>
                  <w:b/>
                  <w:sz w:val="$halfPtH1"/>
                  <w:color w:val="$safeHex"/>
                </w:rPr>
              </w:style>
              <w:style w:type="paragraph" w:styleId="Heading2">
                <w:name w:val="heading 2"/>
                <w:basedOn w:val="Normal"/>
                <w:rPr>
                  <w:rFonts w:ascii="$safeFont" w:hAnsi="$safeFont"/>
                  <w:b/>
                  <w:sz w:val="$halfPtH2"/>
                  <w:color w:val="$safeHex"/>
                </w:rPr>
              </w:style>
            </w:styles>
        """.trimIndent()
    }

    private fun buildParagraphXml(text: String, styleId: String?): String {
        val sb = StringBuilder("<w:p>")
        if (styleId != null) {
            sb.append("<w:pPr><w:pStyle w:val=\"$styleId\"/></w:pPr>")
        }
        val lines = text.replace("\r\n", "\n").split("\n")
        lines.forEachIndexed { lineIndex, line ->
            if (lineIndex > 0) {
                sb.append("<w:r><w:br/></w:r>")
            }
            val segments = line.split("\t")
            segments.forEachIndexed { segIndex, segment ->
                if (segIndex > 0) {
                    sb.append("<w:r><w:tab/></w:r>")
                }
                if (segment.isNotEmpty()) {
                    sb.append("<w:r><w:t xml:space=\"preserve\">")
                    sb.append(escapeXml(segment))
                    sb.append("</w:t></w:r>")
                }
            }
        }
        sb.append("</w:p>")
        return sb.toString()
    }

    private fun buildTableXml(rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append("<w:tbl><w:tblPr><w:tblBorders>")
        listOf("top", "left", "bottom", "right", "insideH", "insideV").forEach { side ->
            sb.append("<w:$side w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"5B4B8A\"/>")
        }
        sb.append("</w:tblBorders></w:tblPr>")
        for (row in rows) {
            sb.append("<w:tr>")
            for (cell in row) {
                sb.append("<w:tc>")
                sb.append(buildParagraphXml(cell, styleId = null))
                sb.append("</w:tc>")
            }
            sb.append("</w:tr>")
        }
        sb.append("</w:tbl>")
        return sb.toString()
    }

    private fun buildInlineImageXml(rId: String, docPrId: Int): String {
        return """
            <w:p>
              <w:r>
                <w:drawing>
                  <wp:inline distT="0" distB="0" distL="0" distR="0">
                    <wp:extent cx="4572000" cy="3048000"/>
                    <wp:docPr id="$docPrId" name="Imagem$docPrId"/>
                    <a:graphic>
                      <a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">
                        <pic:pic>
                          <pic:nvPicPr>
                            <pic:cNvPr id="$docPrId" name="Imagem$docPrId"/>
                            <pic:cNvPicPr/>
                          </pic:nvPicPr>
                          <pic:blipFill>
                            <a:blip r:embed="$rId"/>
                            <a:stretch><a:fillRect/></a:stretch>
                          </pic:blipFill>
                          <pic:spPr>
                            <a:xfrm><a:off x="0" y="0"/><a:ext cx="4572000" cy="3048000"/></a:xfrm>
                            <a:prstGeom prst="rect"><a:avLst/></a:prstGeom>
                          </pic:spPr>
                        </pic:pic>
                      </a:graphicData>
                    </a:graphic>
                  </wp:inline>
                </w:drawing>
              </w:r>
            </w:p>
        """.trimIndent()
    }

    private fun buildDocumentRelsXml(mediaEntries: List<Triple<String, String, ByteArray>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">""")
        sb.append("""<Relationship Id="rIdStyles" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
        mediaEntries.forEach { (rId, mediaName, _) ->
            sb.append("""<Relationship Id="$rId" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/$mediaName"/>""")
        }
        sb.append("</Relationships>")
        return sb.toString()
    }

    private fun buildContentTypesXml(mediaEntries: List<Triple<String, String, ByteArray>>): String {
        val extraMediaTypes = buildString {
            if (mediaEntries.any { it.second.endsWith(".png") }) {
                append("""<Default Extension="png" ContentType="image/png"/>""")
            }
            if (mediaEntries.any { it.second.endsWith(".jpg") || it.second.endsWith(".jpeg") }) {
                append("""<Default Extension="jpg" ContentType="image/jpeg"/>""")
                append("""<Default Extension="jpeg" ContentType="image/jpeg"/>""")
            }
        }
        return """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
              <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
              <Default Extension="xml" ContentType="application/xml"/>
              $extraMediaTypes
              <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
              <Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>
            </Types>
        """.trimIndent()
    }

    private fun escapeXml(input: String): String = buildString(input.length) {
        for (ch in input) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(ch)
            }
        }
    }

    companion object {
        private val ROOT_RELS_XML = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
              <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
            </Relationships>
        """.trimIndent()

        private val STYLES_XML = """
            <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
            <w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
              <w:style w:type="paragraph" w:default="1" w:styleId="Normal">
                <w:name w:val="Normal"/>
                <w:rPr><w:lang w:val="pt-BR"/><w:sz w:val="22"/></w:rPr>
              </w:style>
              <w:style w:type="paragraph" w:styleId="Heading1">
                <w:name w:val="heading 1"/>
                <w:basedOn w:val="Normal"/>
                <w:rPr><w:b/><w:sz w:val="32"/><w:color w:val="3C1E70"/></w:rPr>
              </w:style>
              <w:style w:type="paragraph" w:styleId="Heading2">
                <w:name w:val="heading 2"/>
                <w:basedOn w:val="Normal"/>
                <w:rPr><w:b/><w:sz w:val="26"/><w:color w:val="5E35B1"/></w:rPr>
              </w:style>
            </w:styles>
        """.trimIndent()
    }
}
