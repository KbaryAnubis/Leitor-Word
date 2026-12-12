package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class OcrPageCheckpoint(
    val pageIndex: Int,
    val totalPages: Int,
    val pageText: String,
    val usedNativeText: Boolean = false,
    val pageError: String? = null
)

/**
 * Equivalente Android de ocr_extra.py e OCR de PDF de pdf_core.py.
 * Motor 100% local on-device via Google ML Kit Text Recognition (alfabeto latino / PT-BR) + PdfRenderer nativo.
 * - Controle estrito de RAM: reamostragem (inSampleSize) de fotos muito grandes e bitmap.recycle() por página.
 * - Suporte a PDFs mistos (texto nativo + páginas digitalizadas/imagens).
 * - Tolerância a falhas: páginas inválidas/corrompidas são isoladas sem abortar o documento inteiro.
 */
class LocalOcrEngine(private val context: Context) {

    suspend fun recognizeImageUri(uri: Uri, maxDimensionPx: Int = 2048): String =
        withContext(Dispatchers.IO) {
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            var sampledBitmap: Bitmap? = null
            try {
                sampledBitmap = decodeSampledBitmap(uri, maxDimensionPx)
                val image = if (sampledBitmap != null) {
                    InputImage.fromBitmap(sampledBitmap, 0)
                } else {
                    InputImage.fromFilePath(context, uri)
                }
                val result = recognizer.process(image).await()
                formatOcrResult(result.textBlocks.map { it.text })
            } finally {
                sampledBitmap?.recycle()
                recognizer.close()
            }
        }

    suspend fun recognizeBitmap(bitmap: Bitmap): String = withContext(Dispatchers.IO) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = recognizer.process(image).await()
            formatOcrResult(result.textBlocks.map { it.text })
        } finally {
            recognizer.close()
        }
    }

    /**
     * Executa OCR local página a página de um PDF digitalizado ou misto usando PdfRenderer + ML Kit.
     * - Quando [hybridKeepNativeText] = true, páginas com texto nativo denso são preservadas diretamente
     *   e páginas digitalizadas/com imagens passam pelo OCR local.
     * - Suporta retomada a partir de [startPageIndex], cancelamento/pausa e recuperação de páginas inválidas.
     */
    suspend fun recognizePdfWithCheckpoints(
        uri: Uri,
        startPageIndex: Int = 0,
        endPageExclusive: Int? = null,
        hybridKeepNativeText: Boolean = true,
        shouldStop: suspend () -> Boolean,
        onPageRecognized: suspend (OcrPageCheckpoint) -> Unit
    ): Int = withContext(Dispatchers.IO) {
        val pfd = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IllegalStateException("Não foi possível acessar o PDF via Storage Access Framework.")
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        var processedPages = 0

        // Opcionalmente abre PDFBox em modo somente-leitura para detectar texto nativo em PDFs mistos
        val nativePdfDoc: PDDocument? = if (hybridKeepNativeText) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    PDDocument.load(stream).takeIf { !it.isEncrypted }
                }
            }.getOrNull()
        } else null

        try {
            pfd.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    val total = renderer.pageCount
                    if (total == 0) return@withContext 0
                    val safeStart = startPageIndex.coerceIn(0, total)
                    val safeEnd = (endPageExclusive ?: total).coerceIn(safeStart, total)

                    for (pageIdx in safeStart until safeEnd) {
                        if (shouldStop()) break

                        // 1. Em modo misto, verificar se a página já tem texto nativo suficiente
                        val nativeText = if (nativePdfDoc != null && pageIdx < nativePdfDoc.numberOfPages) {
                            runCatching {
                                PDFTextStripper().apply {
                                    sortByPosition = true
                                    startPage = pageIdx + 1
                                    endPage = pageIdx + 1
                                }.getText(nativePdfDoc).orEmpty().trim()
                            }.getOrDefault("")
                        } else ""

                        if (hybridKeepNativeText && nativeText.length >= 80) {
                            processedPages++
                            onPageRecognized(
                                OcrPageCheckpoint(
                                    pageIndex = pageIdx,
                                    totalPages = total,
                                    pageText = nativeText,
                                    usedNativeText = true
                                )
                            )
                            continue
                        }

                        // 2. Renderizar página com limite seguro de memória e executar ML Kit local
                        var pageError: String? = null
                        val ocrText = runCatching {
                            val bitmap = renderer.openPage(pageIdx).use { page ->
                                val targetW = 1500
                                val scale = targetW.toFloat() / page.width.coerceAtLeast(1)
                                val w = targetW.coerceIn(640, 2048)
                                val h = (page.height * scale).toInt().coerceIn(640, 2800)
                                Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                                    eraseColor(Color.WHITE)
                                    page.render(this, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)
                                }
                            }
                            try {
                                val input = InputImage.fromBitmap(bitmap, 0)
                                val recognized = recognizer.process(input).await()
                                formatOcrResult(recognized.textBlocks.map { it.text })
                            } finally {
                                bitmap.recycle()
                            }
                        }.getOrElse { err ->
                            pageError = err.localizedMessage ?: "página inválida"
                            ""
                        }

                        // Combinar eventual texto nativo curto + OCR quando for página mista
                        val combinedText = when {
                            nativeText.isNotBlank() && ocrText.isNotBlank() && !ocrText.contains(nativeText.take(30)) ->
                                "$nativeText\n\n$ocrText"
                            ocrText.isNotBlank() -> ocrText
                            nativeText.isNotBlank() -> nativeText
                            pageError != null -> "[Página ${pageIdx + 1} ignorada por erro de leitura: $pageError]"
                            else -> "[Página sem texto reconhecível]"
                        }

                        processedPages++
                        onPageRecognized(
                            OcrPageCheckpoint(
                                pageIndex = pageIdx,
                                totalPages = total,
                                pageText = combinedText,
                                usedNativeText = false,
                                pageError = pageError
                            )
                        )
                    }
                }
            }
        } finally {
            runCatching { nativePdfDoc?.close() }
            recognizer.close()
        }
        processedPages
    }

    private fun decodeSampledBitmap(uri: Uri, maxDimensionPx: Int): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            while ((bounds.outWidth / sampleSize) > maxDimensionPx ||
                (bounds.outHeight / sampleSize) > maxDimensionPx
            ) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }.getOrNull()
    }

    private fun formatOcrResult(blocks: List<String>): String {
        return blocks
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
    }
}
