package com.example.engine

import com.example.data.model.TranslationLanguageInfo
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

interface TranslationCacheStore {
    suspend fun lookup(cacheKey: String): String?
    suspend fun save(cacheKey: String, sourceLangCode: String, sourceText: String, translatedPtBr: String)
}

interface GlossaryProvider {
    suspend fun getGlossaryTerms(): List<com.example.data.db.GlossaryTermEntity>
}

sealed class TranslationOutcome {
    data class Success(
        val originalText: String,
        val translatedText: String,
        val sourceLanguageCode: String,
        val paragraphsTranslated: Int,
        val cacheHits: Int = 0
    ) : TranslationOutcome()

    data class ModelNotDownloaded(
        val missingLanguageCode: String,
        val missingLanguageName: String
    ) : TranslationOutcome()

    data class Error(val message: String) : TranslationOutcome()
}

/**
 * Motor de tradução 100% ON-DEVICE para PT-BR usando Google ML Kit Translate + Language ID.
 * Regras estritas da migração R28:
 * - Sem chamadas online automáticas e sem traduções simuladas.
 * - Exige download explícito do modelo local pelo usuário antes de traduzir.
 * - Preserva origem, números, URLs, siglas e integridade por parágrafo.
 * - Reaproveita traduções anteriores com segurança via cache local SHA-256 no Room.
 */
class LocalTranslatorEngine(
    private val cacheStore: TranslationCacheStore? = null,
    private val glossaryProvider: GlossaryProvider? = null
) {

    private val modelManager: RemoteModelManager by lazy { RemoteModelManager.getInstance() }

    val supportedSourceLanguages: List<Pair<String, String>> = listOf(
        TranslateLanguage.ENGLISH to "Inglês (EN)",
        TranslateLanguage.SPANISH to "Espanhol (ES)",
        TranslateLanguage.FRENCH to "Francês (FR)",
        TranslateLanguage.GERMAN to "Alemão (DE)",
        TranslateLanguage.ITALIAN to "Italiano (IT)",
        TranslateLanguage.JAPANESE to "Japonês (JA)",
        TranslateLanguage.CHINESE to "Chinês (ZH)",
        TranslateLanguage.KOREAN to "Coreano (KO)",
        TranslateLanguage.RUSSIAN to "Russo (RU)",
        TranslateLanguage.DUTCH to "Holandês (NL)",
        TranslateLanguage.POLISH to "Polonês (PL)",
        TranslateLanguage.ARABIC to "Árabe (AR)"
    )

    suspend fun getLanguageStatuses(): List<TranslationLanguageInfo> = withContext(Dispatchers.IO) {
        val downloadedCodes = runCatching {
            modelManager.getDownloadedModels(TranslateRemoteModel::class.java)
                .await()
                .map { it.language }
                .toSet()
        }.getOrDefault(emptySet())

        val ptModel = TranslationLanguageInfo(
            code = TranslateLanguage.PORTUGUESE,
            displayName = "Português (PT-BR — destino obrigatório)",
            isDownloaded = TranslateLanguage.PORTUGUESE in downloadedCodes
        )

        val sources = supportedSourceLanguages.map { (code, label) ->
            TranslationLanguageInfo(
                code = code,
                displayName = label,
                isDownloaded = code in downloadedCodes
            )
        }
        listOf(ptModel) + sources
    }

    suspend fun isPairReadyLocally(sourceLangCode: String): Pair<Boolean, String?> =
        withContext(Dispatchers.IO) {
            val downloaded = runCatching {
                modelManager.getDownloadedModels(TranslateRemoteModel::class.java)
                    .await()
                    .map { it.language }
                    .toSet()
            }.getOrDefault(emptySet())

            when {
                TranslateLanguage.PORTUGUESE !in downloaded ->
                    false to TranslateLanguage.PORTUGUESE
                sourceLangCode !in downloaded ->
                    false to sourceLangCode
                else -> true to null
            }
        }

    suspend fun downloadModelExplicitly(langCode: String, requireWifi: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val model = TranslateRemoteModel.Builder(langCode).build()
                val conditions = DownloadConditions.Builder().apply {
                    if (requireWifi) requireWifi()
                }.build()
                modelManager.download(model, conditions).await()
                Unit
            }
        }

    suspend fun deleteModelExplicitly(langCode: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val model = TranslateRemoteModel.Builder(langCode).build()
            modelManager.deleteDownloadedModel(model).await()
            Unit
        }
    }

    suspend fun detectLanguageLocally(sampleText: String): String? = withContext(Dispatchers.IO) {
        if (sampleText.isBlank()) return@withContext null
        val identifier = LanguageIdentification.getClient()
        try {
            val code = identifier.identifyLanguage(sampleText.take(1000)).await()
            if (code == "und") null else TranslateLanguage.fromLanguageTag(code)
        } catch (_: Exception) {
            null
        } finally {
            identifier.close()
        }
    }

    fun displayNameForCode(code: String): String {
        if (code == TranslateLanguage.PORTUGUESE) return "Português (PT-BR)"
        return supportedSourceLanguages.firstOrNull { it.first == code }?.second ?: code.uppercase()
    }

    /**
     * Traduz texto para Português (PT-BR) estritamente OFFLINE usando modelos já baixados no aparelho.
     * Reaproveita parágrafos idênticos do cache local SHA-256 quando disponíveis.
     * Suporta retomada por índice de parágrafo ([startParagraphIndex]) e pausa/cancelamento cooperativos.
     */
    suspend fun translateToPtBrOffline(
        originalText: String,
        sourceLangCode: String,
        startParagraphIndex: Int = 0,
        existingTranslatedParagraphs: List<String> = emptyList(),
        shouldStop: suspend () -> Boolean = { false },
        onParagraphDone: suspend (index: Int, total: Int, accumulatedText: String) -> Unit = { _, _, _ -> }
    ): TranslationOutcome = withContext(Dispatchers.IO) {
        if (originalText.isBlank()) {
            return@withContext TranslationOutcome.Error("Nenhum texto fornecido para tradução.")
        }

        if (sourceLangCode == TranslateLanguage.PORTUGUESE) {
            return@withContext TranslationOutcome.Success(
                originalText = originalText,
                translatedText = originalText,
                sourceLanguageCode = sourceLangCode,
                paragraphsTranslated = 0,
                cacheHits = 0
            )
        }

        val (ready, missingCode) = isPairReadyLocally(sourceLangCode)
        if (!ready && missingCode != null) {
            return@withContext TranslationOutcome.ModelNotDownloaded(
                missingLanguageCode = missingCode,
                missingLanguageName = displayNameForCode(missingCode)
            )
        }

        val options = TranslatorOptions.Builder()
            .setSourceLanguage(sourceLangCode)
            .setTargetLanguage(TranslateLanguage.PORTUGUESE)
            .build()
        val translator = Translation.getClient(options)

        try {
            val paragraphs = originalText.replace("\r\n", "\n").split("\n\n")
            val output = existingTranslatedParagraphs.toMutableList()
            val total = paragraphs.size
            var cacheHits = 0

            val glossaryTerms = glossaryProvider?.getGlossaryTerms().orEmpty()
            val glossaryFingerprint = if (glossaryTerms.isEmpty()) "" else {
                glossaryTerms.joinToString("|") { "${it.sourceTerm}=${it.targetPtBr}:${it.lockExactTerm}" }
            }

            for (idx in startParagraphIndex until total) {
                if (shouldStop()) break

                val para = paragraphs[idx]
                val translatedPara = if (para.isBlank()) {
                    ""
                } else {
                    val key = computeCacheKey(sourceLangCode, para + glossaryFingerprint)
                    val cached = cacheStore?.lookup(key)
                    if (cached != null) {
                        cacheHits++
                        cached
                    } else {
                        val protected = PtBrLanguageEngine.protectGlossaryTerms(para, sourceLangCode, glossaryTerms)
                        val rawTranslated = translator.translate(protected.maskedText).await()
                        val restored = PtBrLanguageEngine.restoreStructuredTokens(rawTranslated, protected.placeholders)
                        cacheStore?.save(key, sourceLangCode, para, restored)
                        restored
                    }
                }

                if (idx < output.size) output[idx] = translatedPara else output += translatedPara
                onParagraphDone(idx + 1, total, output.joinToString("\n\n"))
            }

            TranslationOutcome.Success(
                originalText = originalText,
                translatedText = output.joinToString("\n\n"),
                sourceLanguageCode = sourceLangCode,
                paragraphsTranslated = output.size,
                cacheHits = cacheHits
            )
        } catch (e: Exception) {
            TranslationOutcome.Error(
                "Falha na tradução on-device: ${e.localizedMessage ?: "verifique se o modelo local está íntegro."}"
            )
        } finally {
            translator.close()
        }
    }

    companion object {
        fun computeCacheKey(sourceLangCode: String, paragraph: String): String {
            val normalized = "$sourceLangCode|pt-BR|${paragraph.trim()}"
            return BackupIntegrityEngine.sha256Hex(normalized.toByteArray(Charsets.UTF_8))
        }
    }
}
