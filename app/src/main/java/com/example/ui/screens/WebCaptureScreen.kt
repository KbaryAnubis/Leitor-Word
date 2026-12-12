package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.SectionHeader
import com.example.ui.viewmodel.WebCaptureUiState

@Composable
fun WebCaptureScreen(
    state: WebCaptureUiState,
    onUpdateUrl: (String) -> Unit,
    onCapture: () -> Unit,
    onSaveToLibrary: () -> Unit,
    onOpenReader: () -> Unit,
    onBack: () -> Unit
) {
    AdaptivePageContainer {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("web_capture_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "Capturar site",
                    subtitle = "Extração de conteúdo visível em páginas públicas autorizadas",
                    onBack = onBack
                )
            }

            item {
                InfoBannerCard(
                    icon = Icons.Default.GppGood,
                    title = "Política de captura ética e autorizada",
                    body = "O LeitorWord captura apenas texto público e visível. Não contorna DRM, logins, paywalls, captchas ou bloqueios HTTP (401/403/451)."
                )
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = state.urlInput,
                            onValueChange = onUpdateUrl,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("web_capture_url_input"),
                            label = { Text("Endereço público (HTTPS)") },
                            placeholder = { Text("https://pt.wikipedia.org/wiki/...") },
                            leadingIcon = { Icon(Icons.Default.Language, contentDescription = null) },
                            singleLine = true
                        )

                        Button(
                            onClick = onCapture,
                            enabled = !state.isFetching && state.urlInput.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("web_capture_fetch_button")
                        ) {
                            if (state.isFetching) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text("Capturar conteúdo público")
                            }
                        }
                    }
                }
            }

            if (state.blockedReason != null) {
                item {
                    InfoBannerCard(
                        icon = Icons.Default.Shield,
                        title = "Página protegida — captura recusada",
                        body = state.blockedReason,
                        accentColor = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            if (state.errorMessage != null) {
                item {
                    InfoBannerCard(
                        icon = Icons.Default.Language,
                        title = "Erro ao acessar página",
                        body = state.errorMessage,
                        accentColor = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            if (state.capturedPreview.isNotBlank()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = state.capturedTitle.ifBlank { "Conteúdo capturado" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = state.capturedPreview.take(1600) +
                                    if (state.capturedPreview.length > 1600) "\n\n[... prévia truncada; texto completo será salvo na biblioteca]" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onSaveToLibrary,
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("web_capture_save_button")
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Salvar na biblioteca")
                                }
                                if (state.savedDocumentId != null) {
                                    OutlinedButton(
                                        onClick = onOpenReader,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Abrir no Leitor")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
