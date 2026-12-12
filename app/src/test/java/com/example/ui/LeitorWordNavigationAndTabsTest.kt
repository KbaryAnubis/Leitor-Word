package com.example.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class LeitorWordNavigationAndTabsTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun openMoreDestination(itemTag: String, expectedScreenTag: String) {
        composeRule.onNodeWithTag("nav_item_more").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("more_bottom_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag(itemTag).performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag(expectedScreenTag).assertIsDisplayed()
    }

    private fun verifyAllTabs(prefix: String, tabCount: Int) {
        composeRule.onNodeWithTag("${prefix}_tab_row").assertIsDisplayed()
        for (i in 0 until tabCount) {
            val tabTag = "${prefix}_tab_$i"
            composeRule.onNodeWithTag(tabTag).performScrollTo().performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithTag(tabTag).assertIsSelected()
        }
    }

    @Test
    fun `navega pela barra inferior em Inicio Leitor OCR e Tradutor com todas as 4 abas`() {
        composeRule.waitForIdle()

        // 1. Barra inferior sempre visível e Início carregado
        composeRule.onNodeWithTag("bottom_navigation_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("home_screen_list").assertIsDisplayed()

        // 2. Leitor
        composeRule.onNodeWithTag("nav_item_reader").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Nenhum documento aberto").assertIsDisplayed()

        // 3. OCR
        composeRule.onNodeWithTag("nav_item_ocr").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("ocr_screen_list").assertIsDisplayed()

        // 4. Tradutor (4 abas internas: Livro e capítulos, Idioma e modelo, Resultado, Glossário)
        composeRule.onNodeWithTag("nav_item_translator").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("translator_screen_list").assertIsDisplayed()
        verifyAllTabs("translator", 4)
    }

    @Test
    fun `navega por Capturar site Importar livros Recuperar Biblioteca Exportar Processamento e Configuracoes em todas as abas`() {
        composeRule.waitForIdle()

        // Capturar site (5 abas)
        openMoreDestination("more_item_web_capture", "web_capture_screen")
        verifyAllTabs("web_capture", 5)

        // Importar livros (5 abas)
        openMoreDestination("more_item_import_books", "import_books_screen")
        verifyAllTabs("import_books", 5)

        // Recuperar e corrigir (3 abas)
        openMoreDestination("more_item_recover_fix", "recover_fix_screen")
        verifyAllTabs("recover_fix", 3)

        // Minha biblioteca (2 abas)
        openMoreDestination("more_item_library", "library_tab_row")
        verifyAllTabs("library", 2)

        // Exportar DOCX (4 abas)
        openMoreDestination("more_item_export_docx", "export_docx_screen")
        verifyAllTabs("export_docx", 4)

        // Processamento (5 abas: Operação, Histórico, Backups, Auditoria Dark Moon, Fila de livros)
        openMoreDestination("more_item_processing", "processing_screen")
        verifyAllTabs("processing", 5)

        // Configurações (4 abas: Navegador, Armazenamento, Ajuda, Diagnóstico)
        openMoreDestination("more_item_settings", "settings_screen")
        verifyAllTabs("settings", 4)
    }

    @Test
    fun `dark moon navega pelas 7 abas cria obra real e preserva controle visual OLED`() {
        composeRule.waitForIdle()

        openMoreDestination("more_item_dark_moon", "dark_moon_screen")

        // Verifica as 7 abas sem obra ativa primeiro (Pesquisa, Capa PNG, Informações, Capítulos/status, DOCX, Gerar arquivos, Coleção)
        verifyAllTabs("dark_moon", 7)

        // Volta para aba 0 (Pesquisa), cria uma obra real no Room e navega novamente pelas 7 abas
        composeRule.onNodeWithTag("dark_moon_tab_0").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dark_moon_new_title_input").performScrollTo().performTextInput("Crônica Dark Moon")
        composeRule.onNodeWithTag("dark_moon_create_work_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Aba 1 (Capa PNG)
        composeRule.onNodeWithTag("dark_moon_tab_1").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dark_moon_generate_cover_button").assertIsDisplayed()

        // Aba 2 (Informações + Controle OLED preservado)
        composeRule.onNodeWithTag("dark_moon_tab_2").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dark_moon_save_info_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("dark_moon_master_switch").performScrollTo().assertIsDisplayed()

        // Aba 3 (Capítulos/status)
        composeRule.onNodeWithTag("dark_moon_tab_3").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dark_moon_add_chapter_button").performScrollTo().assertIsDisplayed()

        // Aba 4 (DOCX)
        composeRule.onNodeWithTag("dark_moon_tab_4").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dark_moon_export_docx_button").performScrollTo().assertIsDisplayed()

        // Aba 5 (Gerar arquivos)
        composeRule.onNodeWithTag("dark_moon_tab_5").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dark_moon_export_zip_button").performScrollTo().assertIsDisplayed()

        // Aba 6 (Coleção)
        composeRule.onNodeWithTag("dark_moon_tab_6").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dark_moon_tab_6").assertIsSelected()
    }
}
