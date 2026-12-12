package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.NightlightRound
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.navigation.Routes

private data class MoreMenuItem(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentRed: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreBottomSheet(
    activeJobsCount: Int,
    darkMoonEnabled: Boolean,
    onDismiss: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val items = listOf(
        MoreMenuItem(
            route = Routes.WEB_CAPTURE,
            title = "Capturar site",
            subtitle = "5 abas • capítulos públicos, tradução, saída, prévia e avançado",
            icon = Icons.Default.Language
        ),
        MoreMenuItem(
            route = Routes.IMPORT_BOOKS,
            title = "Importar livros",
            subtitle = "5 abas • SAF/lote/pastas, processamento, tradução, saída e prévia",
            icon = Icons.Default.FolderCopy
        ),
        MoreMenuItem(
            route = Routes.RECOVER_FIX,
            title = "Recuperar e corrigir",
            subtitle = "3 abas • livro, auditoria de casos duvidosos e comparação/snapshots",
            icon = Icons.Default.AutoFixHigh
        ),
        MoreMenuItem(
            route = Routes.LIBRARY,
            title = "Minha biblioteca",
            subtitle = "2 abas • catálogo/capítulos, leitura e edição com snapshot",
            icon = Icons.Default.LibraryBooks
        ),
        MoreMenuItem(
            route = Routes.EXPORT_DOCX,
            title = "Exportar DOCX",
            subtitle = "4 abas • conteúdo, formatação, resultado OOXML e compactar arquivo",
            icon = Icons.Default.SaveAlt
        ),
        MoreMenuItem(
            route = Routes.DARK_MOON,
            title = "Dark Moon",
            subtitle = if (darkMoonEnabled) "7 abas + OLED ativo • pesquisa, capa PNG, capítulos, DOCX e coleções"
            else "7 abas • estúdio editorial, capa PNG, DOCX, arquivos, coleções e OLED",
            icon = Icons.Default.NightlightRound,
            accentRed = darkMoonEnabled
        ),
        MoreMenuItem(
            route = Routes.PROCESSING,
            title = "Processamento",
            subtitle = if (activeJobsCount > 0) "5 abas • $activeJobsCount tarefa(s) ativa(s), backups e auditoria Dark Moon"
            else "5 abas • operação, histórico, backups SHA-256, auditoria e fila",
            icon = Icons.Default.Sync,
            accentRed = activeJobsCount > 0
        ),
        MoreMenuItem(
            route = Routes.SETTINGS,
            title = "Configurações",
            subtitle = "4 abas • navegador, armazenamento, ajuda e diagnóstico",
            icon = Icons.Default.Settings
        )
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
                .testTag("more_bottom_sheet"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Mais ferramentas",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Todas as seções do LeitorWord 4.0",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("more_sheet_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Fechar painel Mais")
                }
            }

            items.forEach { item ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 64.dp)
                        .clickable {
                            onDismiss()
                            onNavigate(item.route)
                        }
                        .testTag("more_item_${item.route}"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        1.dp,
                        if (item.accentRed) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = if (item.accentRed) MaterialTheme.colorScheme.tertiary
                            else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
