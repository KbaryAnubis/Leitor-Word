# LeitorWord 4.0 — Matriz de Equivalência e Migração Nativa Android (10 Áreas / 39 Abas)

> **Nota de Transparência sobre o ZIP Python da Revisão 28 (SEM declaração indevida de equivalência completa):**  
> Verificado integralmente o workspace, `public/`, `/tmp` e artefatos da sessão: **o arquivo ZIP original do LeitorWord 4.0 R28 para Windows (`app.py`, `extended_ui.py`, `darkmoon_ui.py`, `engine.py`, `pipeline.py`, etc.) não chegou anexado a este ambiente** (apenas o PNG do ícone oficial está presente). **Portanto, NÃO declaramos equivalência campo a campo completa com o Windows** até que o ZIP ou os arquivos `.py` sejam efetivamente enviados ao projeto para comparação direta linha a linha.
>
> **Atualização de Versão e Assinatura (APK compatível com upgrade sem perda de dados):**
> - `applicationId`: `com.aistudio.leitorword.qrxvkt` (preservado)
> - `versionCode`: incrementado de `1` para `2` (`versionName = "4.0.28.2"`)
> - `signingConfigs`: preservada exatamente a mesma configuração/keystore do APK anterior
> - **Testes automatizados executados e aprovados nesta build (`./gradlew :app:testDebugUnitTest`):**
>   - `LeitorWordNavigationAndTabsTest` (Robolectric + Compose UI): navegação pela barra inferior, `MoreBottomSheet`, todas as **10 áreas e 39 abas internas** (incluindo criação de obra e todas as 7 abas + switch OLED do **Dark Moon**), `Leitor` e `OCR`.
>   - `LeitorWordDatabaseMigrationTest` (Robolectric + Room/SQLite real): validação real de atualização `v1 → v3` e `v2 → v3` preservando documentos, jobs, checkpoints, backups e cache de tradução com zero perda de dados.
>   - `PtBrLanguageEngineTest` e `DocxAndBackupEnginesTest`: regras PT-BR, glossário/proteção de termos, DOCX OOXML customizado, recompressor lossless DEFLATE nível 9, pacote ZIP Dark Moon + SHA-256 e verificação de backup SHA-256.

---

## 1. Matriz das 10 Áreas Principais e 39 Abas Internas (+ Leitor e OCR Android)

Legenda de status honesto:
- **Implementada e testada (JVM + Robolectric UI/Room):** navegação/abas e/ou lógica + migração validadas por testes automatizados; auditoria campo a campo contra os `.py` da R28 pendente do envio do ZIP original, e validação em celular físico pendente fora do container em nuvem.
- **Limitação técnica documentada:** recurso que depende de hardware/NDK/política Android específica.

| # | Área Principal | Aba Interna | Arquivo(s) Kotlin | Status Honesto |
|---|---|---|---|---|
| 1 | **Início** | 1. Painel inicial completo | `HomeScreen.kt`, `LeitorWordApp.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| 2 | **Capturar site** | 2. Livro e capítulos | `WebCaptureScreen.kt`, `AuthorizedWebCaptureEngine.kt`, `WebIndexEntity` | Implementada (compilada; pendente validação em dispositivo físico) |
| 2 | **Capturar site** | 3. Tradução | `WebCaptureScreen.kt`, `LeitorWordViewModel.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| 2 | **Capturar site** | 4. Saída | `WebCaptureScreen.kt`, `DocxExporterEngine.kt` | Implementada e testada (JVM — DOCX) |
| 2 | **Capturar site** | 5. Prévia completa | `WebCaptureScreen.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| 2 | **Capturar site** | 6. Avançado | `WebCaptureScreen.kt`, `UserPreferencesRepository.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| 3 | **Importar livros** | 7. Arquivos | `ImportBooksScreen.kt`, `DocumentParserEngine.kt` | Implementada e testada (JVM — parser DOCX/TXT) |
| 3 | **Importar livros** | 8. Processamento | `ImportBooksScreen.kt`, `LeitorWordViewModel.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| 3 | **Importar livros** | 9. Tradução | `ImportBooksScreen.kt`, `LocalTranslatorEngine.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| 3 | **Importar livros** | 10. Saída | `ImportBooksScreen.kt`, `LeitorWordRepository.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| 3 | **Importar livros** | 11. Prévia e resultado | `ImportBooksScreen.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| 4 | **Recuperar e corrigir** | 12. Livro | `RecoverFixScreen.kt`, `PtBrLanguageEngine.kt` | Implementada e testada (JVM — mojibake/hifenização) |
| 4 | **Recuperar e corrigir** | 13. Auditoria | `RecoverFixScreen.kt`, `PtBrLanguageEngine.kt` | Implementada e testada (JVM — `DoubtfulCase`) |
| 4 | **Recuperar e corrigir** | 14. Comparação | `RecoverFixScreen.kt`, `DocumentSnapshotEntity` | Implementada (compilada; pendente validação em dispositivo físico) |
| 5 | **Minha biblioteca** | 15. Capítulos | `LibraryScreen.kt`, `LeitorWordViewModel.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| 5 | **Minha biblioteca** | 16. Leitura e edição | `LibraryScreen.kt`, `DocumentSnapshotEntity` | Implementada (compilada; pendente validação em dispositivo físico) |
| 6 | **Tradução** | 17. Livro e capítulos | `TranslatorScreen.kt`, `ProcessingWorker.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| 6 | **Tradução** | 18. Idioma e modelo | `TranslatorScreen.kt`, `LocalTranslatorEngine.kt` | Implementada e testada (JVM — cache SHA-256) |
| 6 | **Tradução** | 19. Resultado | `TranslatorScreen.kt`, `LeitorWordViewModel.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| 6 | **Tradução** | 20. Glossário | `TranslatorScreen.kt`, `GlossaryTermEntity`, `PtBrLanguageEngine.kt` | Implementada e testada (JVM — regras e `lockExactTerm`) |
| 7 | **Exportar DOCX** | 21. Conteúdo | `ExportDocxScreen.kt`, `DocxExporterEngine.kt` | Implementada e testada (JVM — round-trip OOXML) |
| 7 | **Exportar DOCX** | 22. Formatação | `ExportDocxScreen.kt`, `DocxFormattingConfig`, `DocxExporterEngine.kt` | Implementada e testada (JVM — `styles.xml` e margens) |
| 7 | **Exportar DOCX** | 23. Resultado | `ExportDocxScreen.kt`, `DocxExporterEngine.verifyDocxArchive` | Implementada e testada (JVM — verificação OOXML) |
| 7 | **Exportar DOCX** | 24. Compactar arquivo | `ExportDocxScreen.kt`, `DocxExporterEngine.recompressArchiveLosslessly` | Implementada e testada (JVM — DEFLATE nível 9 sem perdas) |
| 8 | **Dark Moon** | 25. Pesquisa | `DarkMoonScreen.kt`, `DarkMoonStudioTabs.kt`, `DarkMoonWorkEntity` | Implementada (compilada; pendente validação em dispositivo físico) |
| 8 | **Dark Moon** | 26. Capa PNG | `DarkMoonStudioTabs.kt`, `DarkMoonEngine.kt` (Canvas 900×1350 + Photo Picker + SAF) | Implementada (compilada; pendente validação em dispositivo físico) |
| 8 | **Dark Moon** | 27. Informações (+ Conforto OLED Android) | `DarkMoonStudioTabs.kt`, `DarkMoonController.kt`, `UserPreferencesRepository.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| 8 | **Dark Moon** | 28. Capítulos/status | `DarkMoonStudioTabs.kt`, `DarkMoonController.kt`, `DarkMoonChapter` | Implementada (compilada; pendente validação em dispositivo físico) |
| 8 | **Dark Moon** | 29. DOCX | `DarkMoonStudioTabs.kt`, `DarkMoonEngine.kt`, `DocxExporterEngine.kt` | Implementada e testada (JVM — DOCX Dark Moon) |
| 8 | **Dark Moon** | 30. Gerar arquivos | `DarkMoonStudioTabs.kt`, `DarkMoonEngine.kt` (TXT/MD/HTML/ZIP+SHA-256) | Implementada e testada (JVM — pacote ZIP completo) |
| 8 | **Dark Moon** | 31. Coleção | `DarkMoonStudioTabs.kt`, `DarkMoonController.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| 9 | **Processamento** | 32. Operação | `ProcessingScreen.kt`, `ProcessingWorker.kt`, `JobOrchestrator.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| 9 | **Processamento** | 33. Histórico | `ProcessingScreen.kt`, `ProcessingJobDao` | Implementada (compilada; pendente validação em dispositivo físico) |
| 9 | **Processamento** | 34. Backups | `ProcessingScreen.kt`, `BackupIntegrityEngine.kt` | Implementada e testada (JVM — SHA-256 íntegro e adulterado) |
| 9 | **Processamento** | 35. Auditoria Dark Moon | `ProcessingScreen.kt`, `DarkMoonAuditEntity`, `DarkMoonAuditDao` | Implementada (compilada; pendente validação em dispositivo físico) |
| 9 | **Processamento** | 36. Fila de livros | `ProcessingScreen.kt`, `LeitorWordViewModel.moveJobInQueue` | Implementada (compilada; pendente validação em dispositivo físico) |
| 10 | **Configurações** | 37. Navegador | `SettingsScreen.kt`, `UserPreferencesRepository.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| 10 | **Configurações** | 38. Armazenamento | `SettingsScreen.kt`, `LeitorWordDatabase.kt` (Room v3), `BackupIntegrityEngine.kt` | Implementada e testada (JVM — backup SHA-256) |
| 10 | **Configurações** | 39. Ajuda | `SettingsScreen.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| 10 | **Configurações** | 40* (aba 4 de Configurações). Diagnóstico | `SettingsScreen.kt`, `LeitorWordViewModel.runSelfDiagnostics` | Implementada (compilada; pendente validação em dispositivo físico) |
| Extra | **Leitor Android** | Leitura Original / Revisado / Traduzido / Comparação / PDF Visual | `ReaderScreen.kt`, `DocumentParserEngine.kt` | Implementada (compilada; pendente validação em dispositivo físico) |
| Extra | **OCR Android** | OCR local PT-BR (Imagem, Câmera sob demanda, PDF digitalizado/híbrido) | `OcrScreen.kt`, `LocalOcrEngine.kt` | Implementada (compilada; pendente validação em dispositivo físico) |

*(Total exato da especificação: 1 + 5 + 5 + 3 + 2 + 4 + 4 + 7 + 5 + 4 = **40 entradas contando o Painel inicial completo**, sendo **39 abas internas nas 9 áreas multi-aba + 1 Painel inicial completo**, além das 2 telas dedicadas Android `Leitor` e `OCR`.)*

---

## 2. Preservação de Dados e Arquitetura Android

- **Banco Room v3 não-destrutivo (`leitorword_r28_local.db`):** migrações explícitas `MIGRATION_1_2` e `MIGRATION_2_3` adicionam `queueOrder` em `processing_jobs` e criam as tabelas `glossary_terms`, `document_snapshots`, `web_indices`, `dark_moon_works` e `dark_moon_audits` sem apagar nenhum dado existente.
- **Ícone oficial e assinatura:** `ic_leitorword_official.png`, adaptive icons, mipmaps, `applicationId` e `signingConfigs` mantidos integralmente intactos.
- **Barra inferior fixa:** 5 entradas (`Início`, `Leitor`, `OCR`, `Tradutor`, `Mais`) sempre acima da barra de navegação/gestos do Android via `WindowInsets.navigationBars` / `safeDrawing` / `imePadding()`, com adaptação para `NavigationRail` em telas largas (`>= 840dp`).

---

## 3. Limitações Técnicas Honestas (Não Simuladas)

1. **ZIP Python R28 ausente no workspace:** como os arquivos `.py` originais não foram enviados no container, não houve auditoria linha a linha sobre `app.py` / `darkmoon_ui.py`; caso sejam anexados, podem ser reconciliados diretamente.
2. **LLMs locais GGUF/Ollama (C++/NDK):** substituídos no Android por **Google ML Kit Translate on-device** (modelos locais baixáveis explicitamente + Glossário PT-BR + memória SHA-256). Compilar `llama.cpp` via NDK requer Android Studio desktop.
3. **OCR contínuo por sobreposição em outros apps (`MediaProjection`):** exige serviço dedicado `mediaProjection` com consentimento por sessão (e continua bloqueado por `FLAG_SECURE`/DRM). O app mantém o fluxo honesto via captura nativa + Photo Picker / Câmera OCR.
4. **Testes em dispositivo/emulador físico:** não há ADB/emulador disponível neste ambiente de nuvem; a verificação automatizada cobre os motores em JVM local (`PtBrLanguageEngineTest`, `DocxAndBackupEnginesTest`, `ExampleUnitTest`) e compilação completa do APK via Gradle.
