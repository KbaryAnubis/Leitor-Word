package com.example.engine

import com.example.data.model.DoubtfulCase
import java.util.UUID

data class PtBrRecoveryResult(
    val originalText: String,
    val revisedText: String,
    val fixesApplied: List<String>,
    val doubtfulCases: List<DoubtfulCase>
)

data class ProtectedParagraph(
    val maskedText: String,
    val placeholders: Map<String, String>
)

/**
 * Equivalente Android de language_br.py e das rotinas conservadoras de recuperação/revisão de operations.py.
 * Política estrita:
 * - Revisão exclusiva para PT-BR sem substituição indiscriminada de vocabulário nem invenção de texto.
 * - Sempre preserva o original intacto.
 * - Casos ambíguos são reportados como DoubtfulCase para inspeção manual (Aceitar vs Manter Original).
 */
object PtBrLanguageEngine {

    private val mojibakeMap = linkedMapOf(
        "Ã¡" to "á", "Ã " to "à", "Ã¢" to "â", "Ã£" to "ã", "Ã¤" to "ä",
        "Ã©" to "é", "Ã¨" to "è", "Ãª" to "ê", "Ã«" to "ë",
        "Ã­" to "í", "Ã¬" to "ì", "Ã®" to "î", "Ã¯" to "ï",
        "Ã³" to "ó", "Ã²" to "ò", "Ã´" to "ô", "Ãµ" to "õ", "Ã¶" to "ö",
        "Ãº" to "ú", "Ã¹" to "ù", "Ã»" to "û", "Ã¼" to "ü",
        "Ã§" to "ç", "Ã±" to "ñ",
        "Ã\u0081" to "Á", "Ã\u0080" to "À", "Ã\u0082" to "Â", "Ã\u0083" to "Ã",
        "Ã\u0089" to "É", "Ã\u008A" to "Ê", "Ã\u008D" to "Í",
        "Ã\u0093" to "Ó", "Ã\u0094" to "Ô", "Ã\u0095" to "Õ",
        "Ã\u009A" to "Ú", "Ã\u0087" to "Ç",
        "â€”" to "—", "â€“" to "–", "â€œ" to "“", "â€\u009D" to "”",
        "â€˜" to "‘", "â€™" to "’", "â€¦" to "…", "Âº" to "º", "Âª" to "ª",
        "Â°" to "°", "Â§" to "§", "Â " to " "
    )

    private val preservedHyphenPrefixes = setOf(
        "pré", "pós", "pró", "ex", "vice", "sub", "anti", "auto", "co", "bem",
        "mal", "guarda", "beija", "porta", "meio", "recém", "além", "aquém", "sem"
    )

    private val ocrBrokenHyphenRegex = Regex("""([A-Za-zÀ-ÖØ-öø-ÿ]{2,})-\r?\n([a-zà-öø-ÿ]{2,})""")
    private val digitInsideWordRegex = Regex("""\b([A-Za-zÀ-ÖØ-öø-ÿ]+[0158][A-Za-zÀ-ÖØ-öø-ÿ]+|[01][a-zà-öø-ÿ]{2,})\b""")
    private val multipleSpacesRegex = Regex("""[ ]{2,}""")
    private val tokenProtectionRegex = Regex(
        """(https?://\S+|www\.\S+|[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}|R\$\s?\d+(?:[.,]\d+)*|\d{1,2}/\d{1,2}/\d{2,4}|\b\d+(?:[.,]\d+)*%?\b|\[[A-Z0-9_:-]{2,}\]|\b[A-Z]{2,}(?:-[A-Z0-9]+)*\b)"""
    )

    fun recoverAndReviewPtBr(original: String): PtBrRecoveryResult {
        if (original.isBlank()) {
            return PtBrRecoveryResult(original, original, emptyList(), emptyList())
        }

        val fixesApplied = mutableListOf<String>()
        var working = original.replace("\r\n", "\n").replace("\r", "\n")

        // 1. Remover caracteres de controle inválidos preservando \n e \t
        val withoutControl = working.filter { ch ->
            ch == '\n' || ch == '\t' || (!ch.isISOControl() && ch != '\u00AD' && ch != '\uFEFF')
        }
        if (withoutControl != working) {
            fixesApplied += "Removidos caracteres de controle ocultos / hífens invisíveis"
            working = withoutControl
        }

        // 2. Reparar mojibake UTF-8/Latin-1 comum em arquivos PT-BR
        var mojibakeCount = 0
        for ((broken, fixed) in mojibakeMap) {
            if (working.contains(broken)) {
                val occurrences = working.windowed(broken.length).count { it == broken }
                mojibakeCount += occurrences
                working = working.replace(broken, fixed)
            }
        }
        if (mojibakeCount > 0) {
            fixesApplied += "Corrigidas $mojibakeCount ocorrências de codificação (mojibake UTF-8/Latin-1)"
        }

        // 3. Unir hifenização de quebra de linha típica de PDF/OCR sem alterar palavras compostas legítimas
        var hyphenMerges = 0
        working = ocrBrokenHyphenRegex.replace(working) { match ->
            val left = match.groupValues[1]
            val right = match.groupValues[2]
            if (left.lowercase() in preservedHyphenPrefixes) {
                "$left-$right"
            } else {
                hyphenMerges++
                "$left$right"
            }
        }
        if (hyphenMerges > 0) {
            fixesApplied += "Unidas $hyphenMerges palavras hifenizadas por quebra de linha de OCR/PDF"
        }

        // 4. Normalizar espaços duplicados preservando tabulações (\t) e quebras de parágrafo
        val normalizedLines = working.split("\n").map { line ->
            multipleSpacesRegex.replace(line.trimEnd(), " ")
        }
        val normalized = normalizedLines.joinToString("\n").replace(Regex("\n{4,}"), "\n\n\n")
        if (normalized != working) {
            fixesApplied += "Normalizados espaços excedentes preservando tabulações e parágrafos"
            working = normalized
        }

        // 5. Inspecionar casos duvidosos SEM substituí-los silenciosamente
        val doubtfulCases = detectDoubtfulCases(working)

        return PtBrRecoveryResult(
            originalText = original,
            revisedText = working,
            fixesApplied = fixesApplied,
            doubtfulCases = doubtfulCases
        )
    }

    fun detectDoubtfulCases(text: String): List<DoubtfulCase> {
        val cases = mutableListOf<DoubtfulCase>()
        val paragraphs = text.split(Regex("\n{2,}"))

        paragraphs.forEachIndexed { pIndex, paragraph ->
            val trimmed = paragraph.trim()
            if (trimmed.isEmpty()) return@forEachIndexed

            // A. Caractere de substituição de codificação quebrada
            if (trimmed.contains('\uFFFD')) {
                cases += DoubtfulCase(
                    id = UUID.randomUUID().toString(),
                    paragraphIndex = pIndex,
                    category = "Codificação corrompida",
                    originalSnippet = trimmed.take(140),
                    suggestedSnippet = trimmed.take(140),
                    reason = "Contém caractere inválido (). Verifique o arquivo original; o texto não foi inventado."
                )
            }

            // B. Dígitos misturados dentro de palavras (erro clássico de OCR: 0/O, 1/i/l, 5/S, 8/B)
            digitInsideWordRegex.findAll(trimmed).take(5).forEach { match ->
                val token = match.value
                val candidate = buildString(token.length) {
                    token.forEachIndexed { idx, ch ->
                        when (ch) {
                            '0' -> append('o')
                            '5' -> append('s')
                            '8' -> append('b')
                            '1' -> {
                                val prev = token.getOrNull(idx - 1)?.lowercaseChar()
                                val next = token.getOrNull(idx + 1)?.lowercaseChar()
                                // '1' no início antes de vogal costuma ser 'l'; entre consoantes ou após 'l' costuma ser 'i'
                                val suggestL = idx == 0 && next != null && next in "aeiouáéíóúâêôãõ"
                                append(if (suggestL && prev != 'l') 'l' else 'i')
                            }
                            else -> append(ch)
                        }
                    }
                }
                cases += DoubtfulCase(
                    id = UUID.randomUUID().toString(),
                    paragraphIndex = pIndex,
                    category = "Ambiguidade de OCR",
                    originalSnippet = token,
                    suggestedSnippet = candidate,
                    reason = "Possível confusão entre dígito e letra no OCR. Confirme se não é um código/sigla."
                )
            }

            // C. Aspas ou parênteses desbalanceados no parágrafo
            val openParen = trimmed.count { it == '(' }
            val closeParen = trimmed.count { it == ')' }
            if (openParen != closeParen) {
                cases += DoubtfulCase(
                    id = UUID.randomUUID().toString(),
                    paragraphIndex = pIndex,
                    category = "Pontuação desbalanceada",
                    originalSnippet = trimmed.take(140),
                    suggestedSnippet = trimmed.take(140),
                    reason = "Parênteses abertos ($openParen) diferem de fechados ($closeParen) — possível corte de página/OCR."
                )
            }

            // D. Espaço antes de pontuação final (sinal de artefato de OCR/PDF)
            if (Regex("""[A-Za-zÀ-ÖØ-öø-ÿ]\s+[.,;:!?]""").containsMatchIn(trimmed)) {
                val fixed = trimmed.replace(Regex("""([A-Za-zÀ-ÖØ-öø-ÿ])\s+([.,;:!?])"""), "$1$2")
                cases += DoubtfulCase(
                    id = UUID.randomUUID().toString(),
                    paragraphIndex = pIndex,
                    category = "Espaço antes de pontuação",
                    originalSnippet = trimmed.take(140),
                    suggestedSnippet = fixed.take(140),
                    reason = "Espaço incomum antes de pontuação detectado."
                )
            }
        }
        return cases
    }

    /**
     * Aplica a decisão explícita do usuário (ACEITAR ou MANTER ORIGINAL) para um caso duvidoso.
     */
    fun applyDoubtfulResolution(
        revisedText: String,
        cases: List<DoubtfulCase>,
        caseId: String,
        acceptSuggestion: Boolean
    ): Pair<String, List<DoubtfulCase>> {
        val target = cases.firstOrNull { it.id == caseId } ?: return revisedText to cases
        var updatedText = revisedText
        if (acceptSuggestion && target.originalSnippet != target.suggestedSnippet) {
            val paragraphs = revisedText.split("\n\n").toMutableList()
            if (target.paragraphIndex in paragraphs.indices) {
                paragraphs[target.paragraphIndex] = paragraphs[target.paragraphIndex]
                    .replaceFirst(target.originalSnippet, target.suggestedSnippet)
                updatedText = paragraphs.joinToString("\n\n")
            } else {
                updatedText = revisedText.replaceFirst(target.originalSnippet, target.suggestedSnippet)
            }
        }
        val updatedCases = cases.map { item ->
            if (item.id == caseId) {
                item.copy(resolution = if (acceptSuggestion) "ACCEPTED" else "KEPT_ORIGINAL")
            } else item
        }
        return updatedText to updatedCases
    }

    /**
     * Protege números, datas, moedas, URLs, e-mails e siglas antes da tradução local por parágrafo.
     */
    fun protectStructuredTokens(paragraph: String): ProtectedParagraph {
        val placeholders = linkedMapOf<String, String>()
        var index = 0
        val masked = tokenProtectionRegex.replace(paragraph) { match ->
            val key = "LWTOKEN${index}X"
            placeholders[key] = match.value
            index++
            key
        }
        return ProtectedParagraph(maskedText = masked, placeholders = placeholders)
    }

    fun restoreStructuredTokens(translated: String, placeholders: Map<String, String>): String {
        var result = translated
        for ((key, originalValue) in placeholders) {
            // ML Kit pode inserir espaço ou alterar maiúscula no placeholder; restauramos com segurança
            val flexible = Regex(Regex.escape(key), RegexOption.IGNORE_CASE)
            result = flexible.replace(result, Regex.escapeReplacement(originalValue))
        }
        return result
    }

    fun countWords(text: String): Int {
        if (text.isBlank()) return 0
        return text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
    }

    /**
     * Aplica termos de glossário PT-BR configurados pelo usuário com controle de maiúsculas/minúsculas
     * e proteção de termos exatos (nomes próprios, técnicas, títulos).
     */
    fun applyGlossaryRules(
        text: String,
        sourceLang: String,
        terms: List<com.example.data.db.GlossaryTermEntity>
    ): String {
        if (text.isBlank() || terms.isEmpty()) return text
        var result = text
        val applicable = terms
            .filter { it.sourceTerm.isNotBlank() && (it.sourceLang == "ALL" || it.sourceLang.equals(sourceLang, ignoreCase = true)) }
            .sortedByDescending { it.sourceTerm.length }

        for (term in applicable) {
            val replacement = if (term.lockExactTerm) term.sourceTerm else term.targetPtBr.ifBlank { term.sourceTerm }
            val options = if (term.caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            val pattern = Regex("""(?<!\p{L})${Regex.escape(term.sourceTerm)}(?!\p{L})""", options)
            result = pattern.replace(result, Regex.escapeReplacement(replacement))
        }
        return result
    }

    /**
     * Mascara termos do glossário antes do ML Kit Translate para que nunca sejam distorcidos pelo tradutor,
     * restaurando o equivalente PT-BR (ou o termo original travado) após a tradução.
     */
    fun protectGlossaryTerms(
        paragraph: String,
        sourceLang: String,
        terms: List<com.example.data.db.GlossaryTermEntity>
    ): ProtectedParagraph {
        val base = protectStructuredTokens(paragraph)
        if (terms.isEmpty()) return base
        val placeholders = LinkedHashMap(base.placeholders)
        var masked = base.maskedText
        var gIdx = 0
        val applicable = terms
            .filter { it.sourceTerm.isNotBlank() && (it.sourceLang == "ALL" || it.sourceLang.equals(sourceLang, ignoreCase = true)) }
            .sortedByDescending { it.sourceTerm.length }

        for (term in applicable) {
            val replacement = if (term.lockExactTerm) term.sourceTerm else term.targetPtBr.ifBlank { term.sourceTerm }
            val options = if (term.caseSensitive) emptySet() else setOf(RegexOption.IGNORE_CASE)
            val pattern = Regex("""(?<!\p{L})${Regex.escape(term.sourceTerm)}(?!\p{L})""", options)
            if (pattern.containsMatchIn(masked)) {
                val key = "LWGLOSS${gIdx}X"
                placeholders[key] = replacement
                gIdx++
                masked = pattern.replace(masked, key)
            }
        }
        return ProtectedParagraph(maskedText = masked, placeholders = placeholders)
    }
}

