package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.ActiveJobNonBlockingBanner
import com.example.ui.navigation.Routes
import com.example.ui.screens.DarkMoonScreen
import com.example.ui.screens.ExportDocxScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ImportBooksScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.MoreBottomSheet
import com.example.ui.screens.OcrScreen
import com.example.ui.screens.ProcessingScreen
import com.example.ui.screens.ReaderScreen
import com.example.ui.screens.RecoverFixScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TranslatorScreen
import com.example.ui.screens.WebCaptureScreen
import com.example.ui.theme.LeitorWordTheme
import com.example.ui.viewmodel.LeitorWordViewModel

private data class PrimaryNavItem(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isMore: Boolean = false
)

@Composable
fun LeitorWordApp(viewModel: LeitorWordViewModel) {
    val documents by viewModel.documents.collectAsStateWithLifecycle()
    val selectedDocument by viewModel.selectedDocument.collectAsStateWithLifecycle()
    val allJobs by viewModel.allJobs.collectAsStateWithLifecycle()
    val activeJobs by viewModel.activeJobs.collectAsStateWithLifecycle()
    val backups by viewModel.backupRecords.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val readerViewMode by viewModel.readerViewMode.collectAsStateWithLifecycle()
    val pdfVisualState by viewModel.pdfVisualState.collectAsStateWithLifecycle()
    val ocrState by viewModel.ocrState.collectAsStateWithLifecycle()
    val translatorState by viewModel.translatorState.collectAsStateWithLifecycle()
    val webCaptureState by viewModel.webCaptureState.collectAsStateWithLifecycle()
    val importState by viewModel.importState.collectAsStateWithLifecycle()
    val recoverState by viewModel.recoverState.collectAsStateWithLifecycle()
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()
    val exportDocxState by viewModel.exportDocxState.collectAsStateWithLifecycle()
    val darkMoonState by viewModel.darkMoon.state.collectAsStateWithLifecycle()
    val processingState by viewModel.processingState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val glossaryTerms by viewModel.glossaryTerms.collectAsStateWithLifecycle()
    val recentSnapshots by viewModel.recentSnapshots.collectAsStateWithLifecycle()
    val webIndices by viewModel.webIndices.collectAsStateWithLifecycle()
    val darkMoonWorks by viewModel.darkMoonWorks.collectAsStateWithLifecycle()
    val darkMoonAudits by viewModel.darkMoonAudits.collectAsStateWithLifecycle()
    val lastBackupVerification by viewModel.lastBackupVerification.collectAsStateWithLifecycle()
    val translationCacheCount by viewModel.translationCacheCount.collectAsStateWithLifecycle()
    val tempCacheSizeBytes by viewModel.tempCacheSizeBytes.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

    var showMoreSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Seletor SAF rápido acessível a partir de Início / Leitor
    val quickImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.importSingleOrMultipleUris(uris, openFirstInReader = true)
            if (uris.size == 1) {
                navController.navigate(Routes.READER) {
                    launchSingleTop = true
                }
            }
        }
    }

    val supportedMimes = remember {
        arrayOf(
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/epub+zip",
            "text/plain",
            "text/html",
            "application/zip",
            "application/octet-stream"
        )
    }

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val primaryItems = remember {
        listOf(
            PrimaryNavItem(Routes.HOME, "Início", Icons.Filled.Home, Icons.Outlined.Home),
            PrimaryNavItem(
                Routes.READER,
                "Leitor",
                Icons.AutoMirrored.Filled.MenuBook,
                Icons.AutoMirrored.Outlined.MenuBook
            ),
            PrimaryNavItem(Routes.OCR, "OCR", Icons.Filled.DocumentScanner, Icons.Outlined.DocumentScanner),
            PrimaryNavItem(Routes.TRANSLATOR, "Tradutor", Icons.Filled.Translate, Icons.Outlined.Translate),
            PrimaryNavItem("more", "Mais", Icons.Filled.MoreHoriz, Icons.Outlined.MoreHoriz, isMore = true)
        )
    }

    val isInMoreSection = currentRoute in Routes.moreRoutes

    LeitorWordTheme(
        darkMoonEnabled = prefs.darkMoonEnabled,
        darkMoonPreset = prefs.darkMoonPreset
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            val useNavigationRail = maxWidth >= 840.dp

            val navHostContent: @Composable (Modifier) -> Unit = { contentModifier ->
                Column(modifier = contentModifier) {
                    ActiveJobNonBlockingBanner(
                        activeJobs = activeJobs,
                        onPause = viewModel::pauseJob,
                        onResume = viewModel::resumeJob,
                        onCancel = viewModel::cancelJob,
                        onOpenProcessing = { navController.navigate(Routes.PROCESSING) { launchSingleTop = true } }
                    )

                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                documents = documents,
                                activeJobs = activeJobs,
                                translationLanguages = translatorState.languages,
                                darkMoonEnabled = prefs.darkMoonEnabled,
                                onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                                onOpenDocument = { id ->
                                    viewModel.selectDocument(id)
                                    navigateTopLevel(Routes.READER)
                                },
                                onQuickImportClick = { quickImportLauncher.launch(supportedMimes) }
                            )
                        }

                        composable(Routes.READER) {
                            val blocks = remember(selectedDocument?.id, selectedDocument?.blocksJson) {
                                selectedDocument?.let { viewModel.decodeBlocks(it) }.orEmpty()
                            }
                            ReaderScreen(
                                document = selectedDocument,
                                allDocuments = documents,
                                blocks = blocks,
                                viewMode = readerViewMode,
                                preferences = prefs,
                                pdfVisualState = pdfVisualState,
                                onSelectDocument = viewModel::selectDocument,
                                onSetViewMode = viewModel::setReaderViewMode,
                                onLoadPdfPage = viewModel::loadPdfVisualPage,
                                onChangeFontSize = viewModel::setReaderFontSize,
                                onToggleDarkMoon = viewModel::setDarkMoonEnabled,
                                onSaveReadingPosition = viewModel::saveReadingPosition,
                                onImportClick = { quickImportLauncher.launch(supportedMimes) },
                                onOpenTranslate = { navigateTopLevel(Routes.TRANSLATOR) },
                                onOpenRecover = { doc ->
                                    viewModel.loadDocumentForRecovery(doc)
                                    navController.navigate(Routes.RECOVER_FIX) { launchSingleTop = true }
                                },
                                onOpenExportDocx = {
                                    navController.navigate(Routes.EXPORT_DOCX) { launchSingleTop = true }
                                },
                                onOpenOcr = { navigateTopLevel(Routes.OCR) }
                            )
                        }

                        composable(Routes.OCR) {
                            OcrScreen(
                                ocrState = ocrState,
                                onCreateCameraUri = viewModel::createCameraCaptureUri,
                                onRunImageOcr = viewModel::runLocalImageOcr,
                                onSaveOcrResult = viewModel::saveOcrResultToLibrary,
                                onSendToTranslator = {
                                    viewModel.sendOcrResultToTranslator()
                                    navigateTopLevel(Routes.TRANSLATOR)
                                },
                                onSelectPdfForOcr = viewModel::selectPdfForOcr,
                                onUpdatePdfRange = viewModel::updateOcrPdfPageRange,
                                onSetHybridMixedMode = viewModel::setOcrHybridMode,
                                onEnqueuePdfOcr = viewModel::enqueueSelectedPdfOcr,
                                onOpenProcessing = { navController.navigate(Routes.PROCESSING) { launchSingleTop = true } },
                                onOpenReader = { navigateTopLevel(Routes.READER) }
                            )
                        }

                        composable(Routes.TRANSLATOR) {
                            TranslatorScreen(
                                state = translatorState,
                                documents = documents,
                                allJobs = allJobs,
                                glossaryTerms = glossaryTerms,
                                translationCacheCount = translationCacheCount,
                                wifiOnlyDownload = prefs.wifiOnlyModelDownload,
                                onSelectTab = viewModel::setTranslatorTab,
                                onSetWifiOnly = viewModel::setWifiOnlyModelDownload,
                                onSelectSourceLang = viewModel::setTranslatorSourceLang,
                                onUpdateInputText = viewModel::setTranslatorInputText,
                                onDetectLanguage = viewModel::detectSourceLanguageLocally,
                                onOcrImageAndTranslate = viewModel::ocrImageAndTranslate,
                                onDownloadModel = viewModel::downloadTranslationModel,
                                onDeleteModel = viewModel::deleteTranslationModel,
                                onTranslateQuickText = viewModel::translateQuickTextOffline,
                                onEnqueueDocTranslation = viewModel::enqueueDocumentTranslation,
                                onResumeJob = viewModel::resumeJob,
                                onClearTranslationCache = viewModel::clearTranslationCache,
                                onRefreshModels = viewModel::refreshTranslationModels,
                                onSetCompareMode = viewModel::setTranslatorCompareMode,
                                onSaveQuickTranslation = viewModel::saveQuickTranslationToLibrary,
                                onUpdateGlossaryDraft = viewModel::updateGlossaryDraft,
                                onAddGlossaryTerm = viewModel::addGlossaryTerm,
                                onDeleteGlossaryTerm = viewModel::deleteGlossaryTerm
                            )
                        }

                        composable(Routes.WEB_CAPTURE) {
                            WebCaptureScreen(
                                state = webCaptureState,
                                savedIndices = webIndices,
                                languages = translatorState.languages,
                                preferences = prefs,
                                onSelectTab = viewModel::setWebCaptureTab,
                                onUpdateUrl = viewModel::updateWebUrl,
                                onUpdateBookTitle = viewModel::updateWebBookTitle,
                                onCapture = viewModel::capturePublicWebsite,
                                onToggleChapterLink = viewModel::toggleWebChapterLink,
                                onCaptureSelectedChapters = viewModel::captureSelectedWebChapters,
                                onSaveIndex = viewModel::saveCurrentWebIndex,
                                onLoadIndex = viewModel::loadWebIndex,
                                onDeleteIndex = viewModel::deleteWebIndex,
                                onUpdateOptions = viewModel::updateWebCaptureOptions,
                                onSaveToLibrary = viewModel::saveCapturedWebsiteToLibrary,
                                onExportDocx = viewModel::exportCapturedToDocx,
                                onSetUserAgent = viewModel::setWebUserAgent,
                                onSetTimeout = viewModel::setWebTimeoutSeconds,
                                onSetFollowRedirects = viewModel::setWebFollowRedirects,
                                onOpenReader = { navigateTopLevel(Routes.READER) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.IMPORT_BOOKS) {
                            ImportBooksScreen(
                                state = importState,
                                totalDocuments = documents.size,
                                languages = translatorState.languages,
                                onSelectTab = viewModel::setImportTab,
                                onUpdateState = viewModel::updateImportState,
                                onImportUris = { uris -> viewModel.importSingleOrMultipleUris(uris) },
                                onImportPdfPageRange = { uri, start, end ->
                                    viewModel.importSinglePdfWithPageRange(uri, start, end)
                                    navigateTopLevel(Routes.READER)
                                },
                                onImportFolderTree = viewModel::importFolderTree,
                                onOpenLibrary = { navController.navigate(Routes.LIBRARY) { launchSingleTop = true } },
                                onOpenProcessing = { navController.navigate(Routes.PROCESSING) { launchSingleTop = true } },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.RECOVER_FIX) {
                            RecoverFixScreen(
                                state = recoverState,
                                documents = documents,
                                snapshots = recentSnapshots,
                                onSelectTab = viewModel::setRecoverTab,
                                onSelectDocument = viewModel::loadDocumentForRecovery,
                                onUpdateRawText = viewModel::updateRecoverRawText,
                                onUpdateOptions = viewModel::updateRecoverOptions,
                                onRunRecovery = viewModel::runPtBrRecovery,
                                onResolveCase = viewModel::resolveDoubtfulCase,
                                onSaveResult = viewModel::saveRecoveryResultToDocument,
                                onRestoreSnapshot = viewModel::restoreDocumentSnapshot,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.LIBRARY) {
                            LibraryScreen(
                                state = libraryState,
                                documents = documents,
                                decodeBlocks = viewModel::decodeBlocks,
                                onSelectTab = viewModel::setLibraryTab,
                                onUpdateFilters = viewModel::updateLibraryFilters,
                                onSelectBook = viewModel::selectLibraryBook,
                                onUpdateEditFields = viewModel::updateLibraryEditFields,
                                onSaveEdits = viewModel::saveLibraryBookEdits,
                                onOpenInReader = { id ->
                                    viewModel.selectDocument(id)
                                    navigateTopLevel(Routes.READER)
                                },
                                onSendToDarkMoon = { doc ->
                                    viewModel.darkMoon.importDocumentAsWork(doc)
                                    navController.navigate(Routes.DARK_MOON) { launchSingleTop = true }
                                },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onDeleteDocument = viewModel::deleteDocument,
                                onImportClick = { navController.navigate(Routes.IMPORT_BOOKS) { launchSingleTop = true } },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.EXPORT_DOCX) {
                            ExportDocxScreen(
                                state = exportDocxState,
                                documents = documents,
                                selectedDocument = selectedDocument,
                                losslessMaxCompression = prefs.docxLosslessMaxCompression,
                                onSelectTab = viewModel::setExportDocxTab,
                                onUpdateState = viewModel::updateExportDocxState,
                                onSelectDocument = viewModel::selectDocument,
                                onSetLosslessMax = viewModel::setDocxLosslessMaxCompression,
                                onExportDocx = viewModel::exportDocumentToDocx,
                                onPickCompressSource = viewModel::setPendingCompressSource,
                                onCompressToDestination = viewModel::recompressArchiveToDestination,
                                onImportClick = { navController.navigate(Routes.IMPORT_BOOKS) { launchSingleTop = true } },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.DARK_MOON) {
                            DarkMoonScreen(
                                state = darkMoonState,
                                works = darkMoonWorks,
                                libraryDocuments = documents,
                                preferences = prefs,
                                docxFormatting = exportDocxState.formatting,
                                onSelectTab = viewModel.darkMoon::setTab,
                                onSearchQueryChange = viewModel.darkMoon::setSearchQuery,
                                onSelectCollectionFilter = viewModel.darkMoon::setCollectionFilter,
                                onCreateWork = viewModel.darkMoon::createNewWork,
                                onImportFromLibrary = viewModel.darkMoon::importDocumentAsWork,
                                onSelectWork = viewModel.darkMoon::selectWork,
                                onDeleteWork = viewModel.darkMoon::deleteWork,
                                onSetCoverStyle = viewModel.darkMoon::setCoverStyle,
                                onGenerateCoverPng = viewModel.darkMoon::generateCoverPng,
                                onImportCoverFromGallery = viewModel.darkMoon::importCoverFromGallery,
                                onExportCoverPng = viewModel.darkMoon::exportCoverPng,
                                onUpdateMetadataFields = viewModel.darkMoon::updateMetadataFields,
                                onSaveMetadata = viewModel.darkMoon::saveWorkMetadata,
                                onNewChapterTitleChange = viewModel.darkMoon::setNewChapterTitle,
                                onNewChapterContentChange = viewModel.darkMoon::setNewChapterContent,
                                onAddChapter = viewModel.darkMoon::addChapter,
                                onUpdateChapterStatus = viewModel.darkMoon::updateChapterStatus,
                                onMoveChapter = viewModel.darkMoon::moveChapter,
                                onDeleteChapter = viewModel.darkMoon::deleteChapter,
                                onSetDocxOptions = viewModel.darkMoon::setDocxOptions,
                                onExportWorkDocx = viewModel.darkMoon::exportWorkDocx,
                                onExportWorkFile = viewModel.darkMoon::exportWorkFile,
                                onSetDarkMoonEnabled = viewModel::setDarkMoonEnabled,
                                onSetPreset = viewModel::setDarkMoonPreset,
                                onSetScreenDim = viewModel::setScreenDimAmount,
                                onSetWarmFilter = viewModel::setWarmFilterAmount,
                                onSetFontSize = viewModel::setReaderFontSize,
                                onSetLineHeight = viewModel::setReaderLineHeight,
                                onSetMonospace = viewModel::setReaderMonospace,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.PROCESSING) {
                            ProcessingScreen(
                                state = processingState,
                                jobs = allJobs,
                                documents = documents,
                                backupRecords = backups,
                                lastBackupVerification = lastBackupVerification,
                                darkMoonAudits = darkMoonAudits,
                                onSelectTab = viewModel::setProcessingTab,
                                onPause = viewModel::pauseJob,
                                onResume = viewModel::resumeJob,
                                onCancel = viewModel::cancelJob,
                                onMoveJob = viewModel::moveJobInQueue,
                                onEnqueueDocTranslation = viewModel::enqueueDocumentTranslation,
                                onOpenResultDocument = { docId ->
                                    viewModel.selectDocument(docId)
                                    navigateTopLevel(Routes.READER)
                                },
                                onClearFinished = viewModel::clearFinishedJobs,
                                onExportBackup = viewModel::exportVerifiedBackup,
                                onRestoreBackup = viewModel::restoreVerifiedBackup,
                                onClearDarkMoonAudits = viewModel::clearDarkMoonAudits,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Routes.SETTINGS) {
                            LaunchedEffect(Unit) { viewModel.refreshTempCacheSize() }
                            SettingsScreen(
                                state = settingsState,
                                preferences = prefs,
                                documentsCount = documents.size,
                                glossaryCount = glossaryTerms.size,
                                snapshotsCount = recentSnapshots.size,
                                darkMoonWorksCount = darkMoonWorks.size,
                                backupRecords = backups,
                                lastBackupVerification = lastBackupVerification,
                                tempCacheSizeBytes = tempCacheSizeBytes,
                                translationCacheCount = translationCacheCount,
                                onSelectTab = viewModel::setSettingsTab,
                                onSetWebUserAgent = viewModel::setWebUserAgent,
                                onSetWebTimeout = viewModel::setWebTimeoutSeconds,
                                onSetWebFollowRedirects = viewModel::setWebFollowRedirects,
                                onSetWifiOnlyDownload = viewModel::setWifiOnlyModelDownload,
                                onExportBackup = viewModel::exportVerifiedBackup,
                                onRestoreBackup = viewModel::restoreVerifiedBackup,
                                onClearTempFiles = viewModel::clearTemporaryFilesSafely,
                                onClearTranslationCache = viewModel::clearTranslationCache,
                                onRunDiagnostics = viewModel::runSelfDiagnostics,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }

            if (useNavigationRail) {
                // Layout adaptativo para tablets / telas horizontais largas (>= 840dp)
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                    ) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            primaryItems.forEach { item ->
                                val selected = if (item.isMore) isInMoreSection || showMoreSheet
                                else currentRoute == item.id
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = {
                                        if (item.isMore) showMoreSheet = true
                                        else navigateTopLevel(item.id)
                                    },
                                    icon = {
                                        NavItemIcon(item, selected, activeJobs.size)
                                    },
                                    label = { Text(item.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("nav_item_${item.id}")
                                )
                            }
                        }
                        navHostContent(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .imePadding()
                        )
                    }
                }
            } else {
                // Layout principal vertical: barra INFERIOR sempre visível imediatamente acima da barra do sistema
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                    ),
                    bottomBar = {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 6.dp,
                            windowInsets = WindowInsets.navigationBars,
                            modifier = Modifier.testTag("bottom_navigation_bar")
                        ) {
                            primaryItems.forEach { item ->
                                val selected = if (item.isMore) isInMoreSection || showMoreSheet
                                else currentRoute == item.id
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (item.isMore) showMoreSheet = true
                                        else navigateTopLevel(item.id)
                                    },
                                    icon = {
                                        NavItemIcon(item, selected, activeJobs.size)
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("nav_item_${item.id}")
                                )
                            }
                        }
                    }
                ) { innerPadding ->
                    navHostContent(
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                            .imePadding()
                    )
                }
            }

            if (showMoreSheet) {
                MoreBottomSheet(
                    activeJobsCount = activeJobs.size,
                    darkMoonEnabled = prefs.darkMoonEnabled,
                    onDismiss = { showMoreSheet = false },
                    onNavigate = { targetRoute ->
                        navController.navigate(targetRoute) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            // Camada visual não-interativa do Dark Moon (atenuação de brilho + filtro quente)
            if (prefs.darkMoonEnabled && (prefs.screenDimAmount > 0.01f || prefs.warmFilterAmount > 0.01f)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = prefs.screenDimAmount))
                        .background(Color(0xFFFF9800).copy(alpha = prefs.warmFilterAmount * 0.45f))
                )
            }
        }
    }
}

@Composable
private fun NavItemIcon(
    item: PrimaryNavItem,
    selected: Boolean,
    activeJobsCount: Int
) {
    val icon = if (selected) item.selectedIcon else item.unselectedIcon
    if (item.isMore && activeJobsCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                ) {
                    Text("$activeJobsCount")
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = item.label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = item.label)
    }
}
