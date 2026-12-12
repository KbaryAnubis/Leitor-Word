package com.example.engine

import com.example.data.model.DocumentBlock
import com.example.data.model.DocumentFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.util.concurrent.TimeUnit

sealed class WebCaptureOutcome {
    data class Success(
        val title: String,
        val url: String,
        val plainText: String,
        val blocks: List<DocumentBlock>
    ) : WebCaptureOutcome()

    data class BlockedOrProtected(val reason: String) : WebCaptureOutcome()
    data class Error(val message: String) : WebCaptureOutcome()
}

/**
 * Captura exclusivamente conteúdo público e visível de páginas web autorizadas.
 * Política estrita:
 * - Nunca contorna login, paywall, captcha, DRM ou restrições HTTP (401/403/451).
 */
class AuthorizedWebCaptureEngine {

    private val client = OkHttpClient.Builder()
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

    suspend fun capturePublicPage(rawUrl: String): WebCaptureOutcome = withContext(Dispatchers.IO) {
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

        try {
            val request = Request.Builder()
                .url(normalizedUrl)
                .header("User-Agent", "LeitorWord-Android/4.0 (PublicAuthorizedReader)")
                .header("Accept", "text/html,application/xhtml+xml,text/plain")
                .build()

            client.newCall(request).execute().use { response ->
                when (response.code) {
                    401, 403, 407 -> return@withContext WebCaptureOutcome.BlockedOrProtected(
                        "Acesso negado pelo servidor (HTTP ${response.code}). Esta página exige autenticação ou autorização; o LeitorWord não contorna logins ou bloqueios."
                    )
                    429 -> return@withContext WebCaptureOutcome.BlockedOrProtected(
                        "O site limitou requisições temporariamente (HTTP 429). Tente novamente mais tarde."
                    )
                    451 -> return@withContext WebCaptureOutcome.BlockedOrProtected(
                        "Conteúdo indisponível por restrição legal ou regional (HTTP 451)."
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
                doc.select("script, style, noscript, nav, footer, aside, form, iframe, svg, button").remove()

                val title = doc.title().trim().ifBlank { normalizedUrl }
                val mainRegion = doc.selectFirst("article, main, [role=main]") ?: doc.body()
                val blocks = DocumentParserEngine.extractBlocksFromJsoup(mainRegion)
                val plainText = DocumentParserEngine.blocksToPlainText(blocks)

                if (plainText.isBlank()) {
                    return@withContext WebCaptureOutcome.Error(
                        "Nenhum texto visível público encontrado (a página pode depender de login ou renderização protegida)."
                    )
                }

                WebCaptureOutcome.Success(
                    title = title,
                    url = normalizedUrl,
                    plainText = plainText,
                    blocks = blocks
                )
            }
        } catch (e: Exception) {
            WebCaptureOutcome.Error(
                "Não foi possível conectar ao site: ${e.localizedMessage ?: "verifique a URL e a conexão."}"
            )
        }
    }
}
