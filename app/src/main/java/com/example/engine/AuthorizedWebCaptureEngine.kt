package com.example.engine

import com.example.data.model.DocumentBlock
import com.example.data.model.WebChapterLink
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.net.URI
import java.util.concurrent.TimeUnit

sealed class WebCaptureOutcome {
    data class Success(
        val title: String,
        val url: String,
        val plainText: String,
        val blocks: List<DocumentBlock>,
        val discoveredLinks: List<WebChapterLink> = emptyList(),
        val httpCode: Int = 200,
        val elapsedMs: Long = 0L
    ) : WebCaptureOutcome()

    data class BlockedOrProtected(val reason: String, val httpCode: Int = 403) : WebCaptureOutcome()
    data class Error(val message: String) : WebCaptureOutcome()
}

/**
 * Captura exclusivamente conteúdo público e visível de páginas web autorizadas.
 * Política estrita:
 * - Nunca contorna login, paywall, captcha, DRM ou restrições HTTP (401/403/451).
 */
class AuthorizedWebCaptureEngine {

    private val baseClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val restrictionSignals = listOf(
        "cf-browser-verification",
        "challenge-platform",
        "g-recaptcha",
        "h-captcha",
        "paywall-wall",
        "subscriber-only",
        "conteudo-exclusivo-assinantes",
        "metered-paywall"
    )

    suspend fun capturePublicPage(
        rawUrl: String,
        userAgent: String = "LeitorWord-Android/4.0 (PublicAuthorizedReader)",
        timeoutSeconds: Int = 20,
        followRedirects: Boolean = true
    ): WebCaptureOutcome = withContext(Dispatchers.IO) {
        val normalizedUrl = rawUrl.trim().let { u ->
            when {
                u.startsWith("https://", ignoreCase = true) || u.startsWith("http://", ignoreCase = true) -> u
                u.isNotBlank() -> "https://$u"
                else -> ""
            }
        }
        if (normalizedUrl.isBlank()) {
            return@withContext WebCaptureOutcome.Error("Informe uma URL pública válida (https://...).")
        }

        val startMs = System.currentTimeMillis()
        try {
            val client = baseClient.newBuilder()
                .connectTimeout(timeoutSeconds.coerceIn(5, 60).toLong(), TimeUnit.SECONDS)
                .readTimeout(timeoutSeconds.coerceIn(5, 60).toLong(), TimeUnit.SECONDS)
                .followRedirects(followRedirects)
                .build()

            val request = Request.Builder()
                .url(normalizedUrl)
                .header("User-Agent", userAgent.ifBlank { "LeitorWord-Android/4.0 (PublicAuthorizedReader)" })
                .header("Accept", "text/html,application/xhtml+xml,text/plain")
                .build()

            client.newCall(request).execute().use { response ->
                val elapsed = System.currentTimeMillis() - startMs
                when (response.code) {
                    401, 403, 407 -> return@withContext WebCaptureOutcome.BlockedOrProtected(
                        "Acesso negado pelo servidor (HTTP ${response.code}). Esta página exige autenticação ou autorização; o LeitorWord não contorna logins ou bloqueios.",
                        httpCode = response.code
                    )
                    429 -> return@withContext WebCaptureOutcome.BlockedOrProtected(
                        "O site limitou requisições temporariamente (HTTP 429). Tente novamente mais tarde.",
                        httpCode = response.code
                    )
                    451 -> return@withContext WebCaptureOutcome.BlockedOrProtected(
                        "Conteúdo indisponível por restrição legal ou regional (HTTP 451).",
                        httpCode = response.code
                    )
                }

                if (!response.isSuccessful) {
                    return@withContext WebCaptureOutcome.Error("Servidor respondeu com HTTP ${response.code}.")
                }

                val html = response.body?.string().orEmpty()
                if (html.isBlank()) {
                    return@withContext WebCaptureOutcome.Error("A página retornou conteúdo vazio.")
                }

                val lowerHtml = html.lowercase()
                val detectedBarrier = restrictionSignals.firstOrNull { lowerHtml.contains(it) }
                if (detectedBarrier != null && html.length < 40_000) {
                    return@withContext WebCaptureOutcome.BlockedOrProtected(
                        "Detectada barreira de proteção/paywall/verificação ($detectedBarrier). O LeitorWord captura apenas páginas públicas visíveis sem contorno."
                    )
                }

                val doc = Jsoup.parse(html, normalizedUrl)
                val discoveredLinks = extractPublicChapterLinks(doc, normalizedUrl)

                doc.select("script, style, noscript, nav, footer, aside, form, iframe, svg, button").remove()

                val title = doc.title().trim().ifBlank { normalizedUrl }
                val mainRegion = doc.selectFirst("article, main, [role=main]") ?: doc.body()
                val blocks = DocumentParserEngine.extractBlocksFromJsoup(mainRegion)
                val plainText = DocumentParserEngine.blocksToPlainText(blocks)

                if (plainText.isBlank() && discoveredLinks.isEmpty()) {
                    return@withContext WebCaptureOutcome.Error(
                        "Nenhum texto visível público encontrado (a página pode depender de login ou renderização protegida)."
                    )
                }

                WebCaptureOutcome.Success(
                    title = title,
                    url = normalizedUrl,
                    plainText = plainText,
                    blocks = blocks,
                    discoveredLinks = discoveredLinks,
                    httpCode = response.code,
                    elapsedMs = elapsed
                )
            }
        } catch (e: Exception) {
            WebCaptureOutcome.Error(
                "Não foi possível conectar ao site: ${e.localizedMessage ?: "verifique a URL e a conexão."}"
            )
        }
    }

    private fun extractPublicChapterLinks(doc: org.jsoup.nodes.Document, baseUrl: String): List<WebChapterLink> {
        val baseHost = runCatching { URI(baseUrl).host?.lowercase() }.getOrNull() ?: return emptyList()
        val seen = linkedSetOf<String>()
        val links = mutableListOf<WebChapterLink>()

        for (anchor in doc.select("a[href]")) {
            val absUrl = anchor.absUrl("href").substringBefore("#").trim()
            val label = anchor.text().trim()
            if (absUrl.isBlank() || label.length < 3 || absUrl == baseUrl) continue
            val host = runCatching { URI(absUrl).host?.lowercase() }.getOrNull() ?: continue
            if (host != baseHost) continue
            if (absUrl in seen) continue

            val lowerLabel = label.lowercase()
            val lowerUrl = absUrl.lowercase()
            val looksLikeChapterOrSection =
                lowerLabel.contains("cap") || lowerLabel.contains("chap") ||
                    lowerLabel.contains("parte") || lowerLabel.contains("part") ||
                    lowerLabel.contains("prólogo") || lowerLabel.contains("epílogo") ||
                    lowerLabel.contains("vol") || lowerUrl.contains("chapter") ||
                    lowerUrl.contains("capitulo") || lowerUrl.contains("/wiki/")

            if (looksLikeChapterOrSection || links.size < 12) {
                seen += absUrl
                links += WebChapterLink(
                    title = label.take(80),
                    url = absUrl,
                    selected = looksLikeChapterOrSection
                )
            }
            if (links.size >= 30) break
        }
        return links
    }
}

