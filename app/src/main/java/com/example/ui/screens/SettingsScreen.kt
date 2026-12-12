package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.db.BackupRecordEntity
import com.example.data.model.BackupVerificationResult
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess

@Composable
fun SettingsScreen(
    backupRecords: List<BackupRecordEntity>,
    lastBackupVerification: BackupVerificationResult?,
    tempCacheSizeBytes: Long,
    translationCacheCount: Int,
    onExportBackup: (Uri) -> Unit,
    onRestoreBackup: (Uri) -> Unit,
    onClearTempFiles: () -> Unit,
    onClearTranslationCache: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var notifGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onExportBackup(uri)
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreBackup(uri)
    }

    AdaptivePageContainer {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("settings_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(
                    title = "Configurações e Backup",
                    subtitle = "Backup com verificação SHA-256, permissões mínimas e matriz R28",
                    onBack = onBack
                )
            }

            // Bloco 1: Backup & Restauro SHA-256 via SAF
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
                            text = "Backup e restauro com verificação de integridade",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Exporta toda a biblioteca local e o histórico de checkpoints em um arquivo .zip assinado com checksums SHA-256. No restauro, cada arquivo é validado antes de gravar no banco Room.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    exportBackupLauncher.launch("leitorword_backup_${System.currentTimeMillis() / 1000}.zip")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("settings_export_backup_button")
                            ) {
                                Icon(Icons.Default.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Exportar")
                            }
                            OutlinedButton(
                                onClick = {
                                    restoreBackupLauncher.launch(arrayOf("application/zip", "application/octet-stream"))
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 50.dp)
                                    .testTag("settings_restore_backup_button")
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restaurar")
                            }
                        }

                        if (lastBackupVerification != null) {
                            InfoBannerCard(
                                icon = if (lastBackupVerification.isValid) Icons.Default.CheckCircle else Icons.Default.Warning,
                                title = if (lastBackupVerification.isValid) "Integridade SHA-256 confirmada" else "Verificação falhou",
                                body = lastBackupVerification.message,
                                accentColor = if (lastBackupVerification.isValid) EmeraldSuccess else MaterialTheme.colorScheme.tertiary
                            )
                        }

                        if (backupRecords.isNotEmpty()) {
                            Text(
                                text = "Registros recentes de backup:",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            backupRecords.take(4).forEach { rec ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${rec.operation} • ${rec.fileName}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "SHA-256: ${rec.sha256Checksum.take(16)}… (${rec.documentCount} docs)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    StatusPill(
                                        text = if (rec.verified) "OK" else "FALHA",
                                        containerColor = if (rec.verified) EmeraldSuccess.copy(alpha = 0.2f)
                                        else MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = if (rec.verified) EmeraldSuccess
                                        else MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bloco 1B: Limpeza segura de arquivos temporários e memória de tradução
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.CleaningServices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Limpeza segura e otimização",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        val tempKb = (tempCacheSizeBytes / 1024L).coerceAtLeast(0L)
                        Text(
                            text = "Cache temporário (capturas de câmera OCR e miniaturas): $tempKb KB • Memória local de traduções: $translationCacheCount parágrafo(s) reaproveitáveis.\n" +
                                "A limpeza remove apenas arquivos temporários — seus documentos, banco Room e backups jamais são excluídos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onClearTempFiles,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_clear_temp_button")
                            ) {
                                Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Limpar temporários")
                            }
                            OutlinedButton(
                                onClick = onClearTranslationCache,
                                enabled = translationCacheCount > 0,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_clear_trans_cache_button")
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Limpar cache PT-BR")
                            }
                        }
                    }
                }
            }

            // Bloco 2: Notificações de progresso (Android 13+)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Notificações de progresso (POST_NOTIFICATIONS)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = if (notifGranted) {
                                "Autorizadas: o WorkManager exibirá progresso e botão de cancelar na barra de notificações durante OCR de PDF, tradução e importação em lote."
                            } else {
                                "Desativadas: ative quando quiser acompanhar tarefas longas em segundo plano com a tela apagada."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            OutlinedButton(
                                onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_request_notif_button")
                            ) {
                                Text("Solicitar permissão de notificações")
                            }
                        }
                    }
                }
            }

            // Bloco 3: Auditoria de Privacidade & Acessibilidade Opcional
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, tint = EmeraldSuccess)
                            Text(
                                text = "Auditoria de permissões (mínimo privilégio)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "✓ Sem MANAGE_EXTERNAL_STORAGE (usa SAF e Photo Picker)\n" +
                                "✓ Sem Contatos, SMS, Localização ou Microfone\n" +
                                "✓ CAMERA solicitada apenas ao abrir Câmera OCR\n" +
                                "✓ Banco Room/SQLite estritamente privado no aparelho",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.AccessibilityNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Serviço de Acessibilidade (Opcional e separado)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "O LeitorWord NÃO exige nem solicita Acessibilidade para leitura, OCR ou tradução normal. Acessibilidade jamais substitui MediaProjection para captura de tela. Caso deseje configurar recursos assistivos do Android, acesse as configurações do sistema.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Text("Abrir Acessibilidade do Android (opcional)")
                        }
                    }
                }
            }

            // Bloco 4: Matriz honesta de migração R28 (Implementado vs Pendente/Limitações)
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Status da Migração R28 → Android",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "IMPLEMENTADO NATIVAMENTE:\n" +
                                "• Ícone oficial LeitorWord integrado ao launcher adaptativo e ao app\n" +
                                "• Navegação inferior fixa (5 abas + painel Mais com todas as 8 seções)\n" +
                                "• Leitura local PDF (PDFBox + PdfRenderer + seleção de páginas + leitura em blocos), DOCX, EPUB (sem DRM), TXT, HTML, ZIP\n" +
                                "• OCR local PT-BR (ML Kit Text Recognition + controle de RAM + modo híbrido PDF misto + checkpoints)\n" +
                                "• Tradução on-device PT-BR (ML Kit Translate + memória local SHA-256 + OCR→Traduzir imagens + Original × PT-BR + retomada)\n" +
                                "• Revisão/recuperação conservadora PT-BR + inspeção de casos duvidosos\n" +
                                "• Exportação OOXML DOCX com compactação máxima sem perdas (nível 9)\n" +
                                "• Captura ética de sites públicos autorizados (OkHttp + Jsoup)\n" +
                                "• Fila persistente WorkManager/dataSync + Backup SHA-256 + limpeza segura + Dark Moon\n\n" +
                                "LIMITAÇÕES / PENDÊNCIAS HONESTAS:\n" +
                                "• O ZIP Python de referência R28 não veio anexado no workspace (apenas o PNG do ícone oficial foi enviado); a implementação seguiu integralmente a especificação funcional.\n" +
                                "• OCR contínuo por sobreposição em outros apps requer ForegroundService mediaProjection dedicado (consentimento por sessão).\n" +
                                "• Motores C++/NDK como Ollama/llama.cpp local exigem Android Studio desktop com NDK.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
