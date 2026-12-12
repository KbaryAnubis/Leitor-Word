package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.SectionHeader
import com.example.ui.viewmodel.OcrUiState

@Composable
fun OcrScreen(
    ocrState: OcrUiState,
    onCreateCameraUri: () -> Uri,
    onRunImageOcr: (Uri, String) -> Unit,
    onSaveOcrResult: (String) -> Unit,
    onSendToTranslator: () -> Unit,
    onSelectPdfForOcr: (Uri) -> Unit,
    onUpdatePdfRange: (String, String) -> Unit,
    onSetHybridMixedMode: (Boolean) -> Unit,
    onEnqueuePdfOcr: () -> Unit,
    onOpenProcessing: () -> Unit,
    onOpenReader: () -> Unit
) {
    val context = LocalContext.current
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var docTitle by remember { mutableStateOf("") }
    var cameraPermissionMessage by remember { mutableStateOf<String?>(null) }
    var mediaProjectionStatus by remember { mutableStateOf<String?>(null) }

    // 1. Photo Picker (Zero permissões de armazenamento)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onRunImageOcr(uri, "Photo Picker")
        }
    }

    // 2. Captura de câmera sob demanda
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val captured = pendingCameraUri
        if (success && captured != null) {
            onRunImageOcr(captured, "Câmera")
        }
    }

    // 3. Permissão CAMERA solicitada apenas ao clicar em Câmera OCR
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            cameraPermissionMessage = null
            val uri = onCreateCameraUri()
            pendingCameraUri = uri
            takePictureLauncher.launch(uri)
        } else {
            cameraPermissionMessage = "Permissão de câmera negada. Você ainda pode usar o Photo Picker para selecionar imagens sem permissão de câmera."
        }
    }

    // 4. SAF para PDF digitalizado
    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onSelectPdfForOcr(uri)
    }

    // 5. Consentimento explícito MediaProjection (sem afirmar que Acessibilidade o substitui)
    val mediaProjectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        mediaProjectionStatus = if (result.resultCode == android.app.Activity.RESULT_OK && result.data != null) {
            "Consentimento MediaProjection confirmado nesta sessão. A captura contínua sobre outros aplicativos exige um ForegroundService mediaProjection dedicado — nesta versão use a captura de tela do Android + 'Imagem (Photo Picker)' para OCR local imediato."
        } else {
            "Consentimento MediaProjection recusado pelo usuário. Nenhuma tela externa foi capturada."
        }
    }

    AdaptivePageContainer {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("ocr_screen_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "OCR Local PT-BR",
                    subtitle = "Google ML Kit Text Recognition (Alfabeto Latino / PT-BR) + PdfRenderer 100% no aparelho"
                )
            }

            item {
                InfoBannerCard(
                    icon = Icons.Default.VerifiedUser,
                    title = "Processamento 100% local e privado",
                    body = "Imagens e PDFs digitalizados são reconhecidos diretamente no dispositivo via ML Kit Latino. Nenhuma imagem é enviada à nuvem."
                )
            }

            // Bloco 1: Imagem & Câmera OCR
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
                        Text(
                            text = "Reconhecer imagem ou foto",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                enabled = !ocrState.isRunning,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("ocr_pick_image_button")
                            ) {
                                Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Imagem")
                            }

                            OutlinedButton(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.CAMERA
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        val uri = onCreateCameraUri()
                                        pendingCameraUri = uri
                                        takePictureLauncher.launch(uri)
                                    } else {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                },
                                enabled = !ocrState.isRunning,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 52.dp)
                                    .testTag("ocr_camera_button")
                            ) {
                                Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Câmera")
                            }
                        }

                        if (cameraPermissionMessage != null) {
                            Text(
                                text = cameraPermissionMessage!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }

                        if (ocrState.lastImageUri != null) {
                            AsyncImage(
                                model = ocrState.lastImageUri,
                                contentDescription = "Pré-visualização da imagem para OCR",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }

                        if (ocrState.isRunning) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                                Text(
                                    text = ocrState.statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        } else if (ocrState.statusMessage.isNotBlank()) {
                            Text(
                                text = ocrState.statusMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        if (ocrState.extractedText.isNotBlank()) {
                            OutlinedTextField(
                                value = docTitle,
                                onValueChange = { docTitle = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Título para salvar na biblioteca") },
                                placeholder = { Text("Ex.: Página escaneada") },
                                singleLine = true
                            )
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                                )
                            ) {
                                Text(
                                    text = ocrState.extractedText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onSaveOcrResult(docTitle) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("ocr_save_button")
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Salvar")
                                }
                                OutlinedButton(
                                    onClick = onSendToTranslator,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("ocr_send_to_translator_button")
                                ) {
                                    Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Traduzir")
                                }
                                if (ocrState.lastSavedDocumentId != null) {
                                    OutlinedButton(
                                        onClick = onOpenReader,
                                        modifier = Modifier.heightIn(min = 48.dp)
                                    ) {
                                        Text("Ler")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bloco 2: OCR de PDF digitalizado em segundo plano com checkpoints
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "OCR de PDF digitalizado (com checkpoints)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "Renderiza cada página localmente via Android PdfRenderer e aplica ML Kit PT-BR em segundo plano (WorkManager), permitindo pausar, retomar e sair do app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { pdfPickerLauncher.launch(arrayOf("application/pdf")) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("ocr_pick_pdf_button")
                        ) {
                            Icon(Icons.Default.DocumentScanner, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (ocrState.selectedPdfName.isBlank()) "Selecionar PDF (SAF)"
                                else "PDF: ${ocrState.selectedPdfName}"
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Modo PDF misto (texto + imagens)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Mantém texto nativo onde existir e aplica OCR nas páginas digitalizadas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = ocrState.hybridMixedPdfMode,
                                onCheckedChange = onSetHybridMixedMode,
                                modifier = Modifier.testTag("ocr_hybrid_pdf_switch")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = ocrState.pdfStartPage,
                                onValueChange = { onUpdatePdfRange(it, ocrState.pdfEndPage) },
                                modifier = Modifier.weight(1f),
                                label = { Text("Página inicial") },
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = ocrState.pdfEndPage,
                                onValueChange = { onUpdatePdfRange(ocrState.pdfStartPage, it) },
                                modifier = Modifier.weight(1f),
                                label = { Text("Página final (opc.)") },
                                singleLine = true
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onEnqueuePdfOcr,
                                enabled = ocrState.selectedPdfUri != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("ocr_start_pdf_job_button")
                            ) {
                                Text("Iniciar OCR em segundo plano")
                            }
                            OutlinedButton(
                                onClick = onOpenProcessing,
                                modifier = Modifier.heightIn(min = 50.dp)
                            ) {
                                Text("Ver fila")
                            }
                        }
                    }
                }
            }

            // Bloco 3: Transparência honesta sobre OCR de tela externa (MediaProjection)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Default.ScreenShare,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Text(
                                text = "OCR de tela de outro aplicativo (MediaProjection)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "No Android, ler a tela de outro app exige consentimento explícito por sessão via MediaProjection (e respeita janelas protegidas por FLAG_SECURE/DRM). Serviços de Acessibilidade NÃO substituem o consentimento MediaProjection.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
                                if (mgr != null) {
                                    mediaProjectionLauncher.launch(mgr.createScreenCaptureIntent())
                                } else {
                                    mediaProjectionStatus = "MediaProjection indisponível neste dispositivo."
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("ocr_mediaprojection_consent_button")
                        ) {
                            Text("Verificar consentimento MediaProjection")
                        }
                        if (mediaProjectionStatus != null) {
                            Text(
                                text = mediaProjectionStatus!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }
    }
}
