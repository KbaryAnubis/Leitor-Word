package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.DocumentEntity
import com.example.data.db.ProcessingJobEntity
import com.example.data.model.TranslationLanguageInfo
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.navigation.Routes

@Composable
fun HomeScreen(
    documents: List<DocumentEntity>,
    activeJobs: List<ProcessingJobEntity>,
    translationLanguages: List<TranslationLanguageInfo>,
    darkMoonEnabled: Boolean,
    onNavigate: (String) -> Unit,
    onOpenDocument: (Long) -> Unit,
    onQuickImportClick: () -> Unit
) {
    val downloadedModelsCount = translationLanguages.count { it.isDownloaded }

    AdaptivePageContainer {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("home_screen_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                HeroHeaderCard(
                    docCount = documents.size,
                    downloadedModelsCount = downloadedModelsCount,
                    activeJobsCount = activeJobs.size,
                    darkMoonEnabled = darkMoonEnabled,
                    onToggleDarkMoonNav = { onNavigate(Routes.DARK_MOON) }
                )
            }

            item {
                Text(
                    text = "Acessos rápidos",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            icon = Icons.Default.FileOpen,
                            title = "Importar livros",
                            subtitle = "PDF, DOCX, EPUB, TXT, ZIP",
                            onClick = onQuickImportClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_import")
                        )
                        QuickActionTile(
                            icon = Icons.Default.DocumentScanner,
                            title = "OCR local PT-BR",
                            subtitle = "Imagem, Câmera e PDF",
                            onClick = { onNavigate(Routes.OCR) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_ocr")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            icon = Icons.Default.Translate,
                            title = "Tradutor PT-BR",
                            subtitle = "100% on-device offline",
                            onClick = { onNavigate(Routes.TRANSLATOR) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_translator")
                        )
                        QuickActionTile(
                            icon = Icons.Default.SaveAlt,
                            title = "Exportar DOCX",
                            subtitle = "Compactação sem perdas",
                            onClick = { onNavigate(Routes.EXPORT_DOCX) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_export")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            icon = Icons.Default.AutoFixHigh,
                            title = "Recuperar PT-BR",
                            subtitle = "Mojibake e casos duvidosos",
                            onClick = { onNavigate(Routes.RECOVER_FIX) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_recover")
                        )
                        QuickActionTile(
                            icon = Icons.Default.Language,
                            title = "Capturar site",
                            subtitle = "5 abas • páginas públicas",
                            onClick = { onNavigate(Routes.WEB_CAPTURE) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_web")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            icon = Icons.Default.NightlightRound,
                            title = "Estúdio Dark Moon",
                            subtitle = "7 abas • capa PNG e coleções",
                            onClick = { onNavigate(Routes.DARK_MOON) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_dark_moon")
                        )
                        QuickActionTile(
                            icon = Icons.Default.CloudDownload,
                            title = "Fila e Backups",
                            subtitle = "5 abas • SHA-256 e auditoria",
                            onClick = { onNavigate(Routes.PROCESSING) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_quick_processing")
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Documentos recentes",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (documents.isNotEmpty()) {
                        Text(
                            text = "Ver biblioteca",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable { onNavigate(Routes.LIBRARY) }
                                .padding(8.dp)
                                .testTag("home_see_library")
                        )
                    }
                }
            }

            if (documents.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.AutoMirrored.Filled.MenuBook,
                        title = "Sua biblioteca local está vazia",
                        description = "Importe arquivos PDF, DOCX, EPUB, TXT, HTML ou ZIP pelo Storage Access Framework, execute OCR local ou capture uma página pública autorizada.",
                        actionLabel = "Importar primeiro arquivo",
                        onAction = onQuickImportClick,
                        actionTestTag = "home_empty_import_button"
                    )
                }
            } else {
                items(documents.take(6), key = { it.id }) { doc ->
                    RecentDocumentRow(
                        doc = doc,
                        onClick = { onOpenDocument(doc.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroHeaderCard(
    docCount: Int,
    downloadedModelsCount: Int,
    activeJobsCount: Int,
    darkMoonEnabled: Boolean,
    onToggleDarkMoonNav: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_dark_moon_banner_1797107819315),
                contentDescription = "Ilustração do modo noturno Dark Moon",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x5509070E),
                                Color(0xEE09070E)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_leitorword_official),
                            contentDescription = "Logotipo oficial LeitorWord",
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                        Column {
                            Text(
                                text = "LeitorWord 4.0",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Edição Nativa Android • Política PT-BR",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (darkMoonEnabled) MaterialTheme.colorScheme.tertiaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                        modifier = Modifier
                            .clickable(onClick = onToggleDarkMoonNav)
                            .testTag("home_dark_moon_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.NightlightRound,
                                contentDescription = "Modo Dark Moon",
                                tint = if (darkMoonEnabled) MaterialTheme.colorScheme.tertiary
                                else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (darkMoonEnabled) "Dark Moon" else "Noturno",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetricBadge(
                        label = "Biblioteca",
                        value = "$docCount",
                        modifier = Modifier.weight(1f)
                    )
                    MetricBadge(
                        label = "Modelos locais",
                        value = "$downloadedModelsCount",
                        modifier = Modifier.weight(1f)
                    )
                    MetricBadge(
                        label = "Fila ativa",
                        value = "$activeJobsCount",
                        accentRed = activeJobsCount > 0,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricBadge(
    label: String,
    value: String,
    accentRed: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.9f),
        border = BorderStroke(
            1.dp,
            if (accentRed) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = if (accentRed) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .heightIn(min = 84.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentDocumentRow(
    doc: DocumentEntity,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("recent_doc_${doc.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Description,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(text = doc.sourceFormat)
                    StatusPill(
                        text = "${doc.wordCount} palavras",
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (doc.pendingDoubtfulCount > 0) {
                        StatusPill(
                            text = "${doc.pendingDoubtfulCount} duvidosos",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }
    }
}
