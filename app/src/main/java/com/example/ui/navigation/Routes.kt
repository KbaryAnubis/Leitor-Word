package com.example.ui.navigation

object Routes {
    // 5 entradas principais da barra inferior (Mais abre o painel inferior)
    const val HOME = "home"
    const val READER = "reader"
    const val OCR = "ocr"
    const val TRANSLATOR = "translator"

    // 8 seções acessíveis via "Mais" (preservando todas as 10+ seções da R28)
    const val WEB_CAPTURE = "web_capture"
    const val IMPORT_BOOKS = "import_books"
    const val RECOVER_FIX = "recover_fix"
    const val LIBRARY = "library"
    const val EXPORT_DOCX = "export_docx"
    const val DARK_MOON = "dark_moon"
    const val PROCESSING = "processing"
    const val SETTINGS = "settings"

    val moreRoutes: Set<String> = setOf(
        WEB_CAPTURE,
        IMPORT_BOOKS,
        RECOVER_FIX,
        LIBRARY,
        EXPORT_DOCX,
        DARK_MOON,
        PROCESSING,
        SETTINGS
    )
}
