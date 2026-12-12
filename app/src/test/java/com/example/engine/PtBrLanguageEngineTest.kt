package com.example.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PtBrLanguageEngineTest {

    @Test
    fun `repara mojibake PT-BR preservando original intacto`() {
        val broken = "A educaÃ§Ã£o pÃºblica Ã© um direito de todos os cidadÃ£os."
        val result = PtBrLanguageEngine.recoverAndReviewPtBr(broken)

        assertEquals(broken, result.originalText)
        assertEquals("A educação pública é um direito de todos os cidadãos.", result.revisedText)
        assertTrue(result.fixesApplied.any { it.contains("mojibake", ignoreCase = true) })
    }

    @Test
    fun `une hifenizacao de quebra de linha OCR mas protege palavras compostas`() {
        val text = "O conheci-\nmento exige pré-\nrequisito e guarda-\nchuva."
        val result = PtBrLanguageEngine.recoverAndReviewPtBr(text)

        assertTrue(result.revisedText.contains("conhecimento"))
        assertTrue(result.revisedText.contains("pré-requisito"))
        assertTrue(result.revisedText.contains("guarda-chuva"))
    }

    @Test
    fun `detecta casos duvidosos de OCR sem alterar silenciosamente e permite aceitar ou manter original`() {
        val text = "O l1vro custou R$ 50,00 na livraria."
        val result = PtBrLanguageEngine.recoverAndReviewPtBr(text)

        assertTrue(result.revisedText.contains("l1vro"))
        val ocrCase = result.doubtfulCases.firstOrNull { it.originalSnippet == "l1vro" }
        assertTrue("Deveria sinalizar 'l1vro' como caso duvidoso", ocrCase != null)
        assertEquals("livro", ocrCase!!.suggestedSnippet)

        val (acceptedText, acceptedList) = PtBrLanguageEngine.applyDoubtfulResolution(
            revisedText = result.revisedText,
            cases = result.doubtfulCases,
            caseId = ocrCase.id,
            acceptSuggestion = true
        )
        assertTrue(acceptedText.contains("livro"))
        assertEquals("ACCEPTED", acceptedList.first { it.id == ocrCase.id }.resolution)

        val (keptText, keptList) = PtBrLanguageEngine.applyDoubtfulResolution(
            revisedText = result.revisedText,
            cases = result.doubtfulCases,
            caseId = ocrCase.id,
            acceptSuggestion = false
        )
        assertTrue(keptText.contains("l1vro"))
        assertEquals("KEPT_ORIGINAL", keptList.first { it.id == ocrCase.id }.resolution)
    }

    @Test
    fun `protege e restaura numeros moedas URLs e siglas durante traducao`() {
        val paragraph = "Visite https://exemplo.gov.br em 12/12/2026 com valor R$ 1.250,00 pela ABNT."
        val protected = PtBrLanguageEngine.protectStructuredTokens(paragraph)

        assertFalse(protected.maskedText.contains("https://exemplo.gov.br"))
        assertFalse(protected.maskedText.contains("R$ 1.250,00"))
        assertFalse(protected.maskedText.contains("ABNT"))

        val restored = PtBrLanguageEngine.restoreStructuredTokens(
            protected.maskedText,
            protected.placeholders
        )
        assertEquals(paragraph, restored)
    }
}
