package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.db.DarkMoonWorkEntity
import com.example.data.db.DocumentEntity
import com.example.data.model.DarkMoonPreset
import com.example.data.model.DocxFormattingConfig
import com.example.data.prefs.UserPreferences
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.LeitorWordScrollableTabs
import com.example.ui.components.SectionHeader
import com.example.ui.viewmodel.DarkMoonUiState

private val DARK_MOON_TABS = listOf(
    "Pesquisa",
    "Capa PNG",
    "Informações",
    "Capítulos/status",
    "DOCX",
    "Gerar arquivos",
    "Coleção"
)

@Composable
fun DarkMoonScreen(
    state: DarkMoonUiState,
    works: List<DarkMoonWorkEntity>,
    libraryDocuments: List<DocumentEntity>,
    preferences: UserPreferences,
    docxFormatting: DocxFormattingConfig,
    onSelectTab: (Int) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectCollectionFilter: (String) -> Unit,
    onCreateWork: (String, String, String) -> Unit,
    onImportFromLibrary: (DocumentEntity) -> Unit,
    onSelectWork: (DarkMoonWorkEntity) -> Unit,
    onDeleteWork: (Long) -> Unit,
    onSetCoverStyle: (String) -> Unit,
    onGenerateCoverPng: () -> Unit,
    onImportCoverFromGallery: (Uri) -> Unit,
    onExportCoverPng: (Uri) -> Unit,
    onUpdateMetadataFields: (
        title: String?, author: String?, collection: String?, status: String?,
        language: String?, genre: String?, tags: String?, synopsis: String?,
        sourceUrl: String?, notes: String?
    ) -> Unit,
    onSaveMetadata: () -> Unit,
    onNewChapterTitleChange: (String) -> Unit,
    onNewChapterContentChange: (String) -> Unit,
    onAddChapter: () -> Unit,
    onUpdateChapterStatus: (String, String) -> Unit,
    onMoveChapter: (String, Boolean) -> Unit,
    onDeleteChapter: (String) -> Unit,
    onSetDocxOptions: (Boolean, Boolean) -> Unit,
    onExportWorkDocx: (Uri, DocxFormattingConfig) -> Unit,
    onExportWorkFile: (String, Uri) -> Unit,
    onSetDarkMoonEnabled: (Boolean) -> Unit,
    onSetPreset: (DarkMoonPreset) -> Unit,
    onSetScreenDim: (Float) -> Unit,
    onSetWarmFilter: (Float) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetLineHeight: (Float) -> Unit,
    onSetMonospace: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    var pendingFileFormat by remember { mutableStateOf("TXT") }

    val safeFileBase = remember(state.editTitle) {
        state.editTitle.ifBlank { "obra_dark_moon" }
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .take(40)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onImportCoverFromGallery(uri)
    }

    val exportCoverLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) onExportCoverPng(uri)
    }

    val exportDocxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
        )
    ) { uri ->
        if (uri != null) onExportWorkDocx(uri, docxFormatting)
    }

    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) onExportWorkFile(pendingFileFormat, uri)
    }

    val exportHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        if (uri != null) onExportWorkFile("HTML", uri)
    }

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onExportWorkFile("ZIP", uri)
    }

    AdaptivePageContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("dark_moon_screen")
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                SectionHeader(
                    title = "Dark Moon",
                    subtitle = "Estúdio completo (7 abas): catálogo, capa PNG, capítulos, DOCX, arquivos, coleções e conforto OLED",
                    onBack = onBack
                )
            }

            LeitorWordScrollableTabs(
                tabs = DARK_MOON_TABS,
                selectedIndex = state.selectedTab,
                onSelectTab = onSelectTab,
                testTagPrefix = "dark_moon"
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.lastActionStatus.isNotBlank()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = state.lastActionStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }

                item {
                    when (state.selectedTab) {
                        0 -> DarkMoonSearchTab(
                            state = state,
                            works = works,
                            libraryDocuments = libraryDocuments,
                            onSearchQueryChange = onSearchQueryChange,
                            onCreateWork = onCreateWork,
                            onImportFromLibrary = onImportFromLibrary,
                            onSelectWork = onSelectWork,
                            onDeleteWork = onDeleteWork,
                            onJumpToInfo = { onSelectTab(2) }
                        )

                        1 -> DarkMoonCoverPngTab(
                            state = state,
                            onSetCoverStyle = onSetCoverStyle,
                            onGenerateCoverPng = onGenerateCoverPng,
                            onLaunchPhotoPicker = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onLaunchExportCoverPng = {
                                exportCoverLauncher.launch("${safeFileBase}_capa.png")
                            }
                        )

                        2 -> DarkMoonInfoTab(
                            state = state,
                            preferences = preferences,
                            onUpdateFields = onUpdateMetadataFields,
                            onSaveMetadata = onSaveMetadata,
                            onSetDarkMoonEnabled = onSetDarkMoonEnabled,
                            onSetPreset = onSetPreset,
                            onSetScreenDim = onSetScreenDim,
                            onSetWarmFilter = onSetWarmFilter,
                            onSetFontSize = onSetFontSize,
                            onSetLineHeight = onSetLineHeight,
                            onSetMonospace = onSetMonospace
                        )

                        3 -> DarkMoonChaptersTab(
                            state = state,
                            onNewChapterTitleChange = onNewChapterTitleChange,
                            onNewChapterContentChange = onNewChapterContentChange,
                            onAddChapter = onAddChapter,
                            onUpdateChapterStatus = onUpdateChapterStatus,
                            onMoveChapter = onMoveChapter,
                            onDeleteChapter = onDeleteChapter
                        )

                        4 -> DarkMoonDocxTab(
                            state = state,
                            onSetDocxOptions = onSetDocxOptions,
                            onLaunchExportDocx = {
                                exportDocxLauncher.launch("${safeFileBase}_darkmoon.docx")
                            }
                        )

                        5 -> DarkMoonGenerateFilesTab(
                            state = state,
                            onExportFormat = { fmt ->
                                pendingFileFormat = fmt
                                when (fmt) {
                                    "TXT" -> exportTxtLauncher.launch("${safeFileBase}.txt")
                                    "MD" -> exportTxtLauncher.launch("${safeFileBase}.md")
                                    "HTML" -> exportHtmlLauncher.launch("${safeFileBase}.html")
                                    else -> exportZipLauncher.launch("${safeFileBase}_pacote_darkmoon.zip")
                                }
                            }
                        )

                        else -> DarkMoonCollectionTab(
                            state = state,
                            works = works,
                            onSelectCollectionFilter = onSelectCollectionFilter,
                            onOpenWork = { work ->
                                onSelectWork(work)
                                onSelectTab(2)
                            }
                        )
                    }
                }
            }
        }
    }
}
