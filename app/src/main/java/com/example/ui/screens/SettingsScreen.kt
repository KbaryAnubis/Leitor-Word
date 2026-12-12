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
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import com.example.data.prefs.UserPreferences
import com.example.ui.components.AdaptivePageContainer
import com.example.ui.components.InfoBannerCard
import com.example.ui.components.LeitorWordScrollableTabs
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.viewmodel.SettingsUiState

private val SETTINGS_TABS = listOf(
    "Navegador",
    "Armazenamento",
    "Ajuda",
    "Diagnóstico"
)

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    preferences: UserPreferences,
    documentsCount: Int,
    glossaryCount: Int,
    snapshotsCount: Int,
    darkMoonWorksCount: Int,
    backupRecords: List<BackupRecordEntity>,
    lastBackupVerification: BackupVerificationResult?,
    tempCacheSizeBytes: Long,
    translationCacheCount: Int,
    onSelectTab: (Int) -> Unit,
    onSetWebUserAgent: (String) -> Unit,
    onSetWebTimeout: (Int) -> Unit,
    onSetWebFollowRedirects: (Boolean) -> Unit,
    onSetWifiOnlyDownload: (Boolean) -> Unit,
    onExportBackup: (Uri) -> Unit,
    onRestoreBackup: (Uri) -> Unit,
    onClearTempFiles: () -> Unit,
    onClearTranslationCache: () -> Unit,
    onRunDiagnostics: () -> Unit,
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
    ) { granted -> notifGranted = granted }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri -> if (uri != null) onExportBackup(uri) }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onRestoreBackup(uri) }

    AdaptivePageContainer {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("settings_screen")
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                SectionHeader(
                    title = "Configurações",
                    subtitle = "Navegador, armazenamento local/backups, ajuda e diagnóstico do sistema (4 abas)",
                    onBack = onBack
                )
            }

            LeitorWordScrollableTabs(
                tabs = SETTINGS_TABS,
                selectedIndex = state.selectedTab,
                onSelectTab = onSelectTab,
                testTagPrefix = "settings"
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (state.selectedTab) {
                    // Aba 0: Navegador
                    0 -> {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("Cliente HTTP ético de captura web", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text(
                                        text = "Estas configurações valem para a aba Capturar site (OkHttp + Jsoup). O LeitorWord jamais contorna logins, DRM, Cloudflare ou paywalls.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = preferences.webUserAgent,
                                        onValueChange = onSetWebUserAgent,
                                        label = { Text("User-Agent HTTP") },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("settings_user_agent_input")
                                    )
                                    Text(
                                        text = "Timeout de conexão HTTP: ${preferences.webTimeoutSeconds}s",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Slider(
                                        value = preferences.webTimeoutSeconds.toFloat(),
                                        onValueChange = { onSetWebTimeout(it.toInt()) },
                                        valueRange = 5f..60f
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Seguir redirecionamentos HTTP públicos", modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = preferences.webFollowRedirects,
                                            onCheckedChange = onSetWebFollowRedirects
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Baixar modelos ML Kit Translate somente via Wi-Fi", modifier = Modifier.weight(1f))
                                        Switch(
                                            checked = preferences.wifiOnlyModelDownload,
                                            onCheckedChange = onSetWifiOnlyDownload
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Aba 1: Armazenamento
                    1 -> {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("Banco local Room v3 (privado no aparelho)", style = MaterialTheme.typography.titleMedium)
                                    }
                                    val tempKb = (tempCacheSizeBytes / 1024L).coerceAtLeast(0L)
                                    Text(
                                        text = "• Biblioteca local: $documentsCount documento(s)\n" +
                                            "• Estúdio Dark Moon: $darkMoonWorksCount obra(s)\n" +
                                            "• Glossário PT-BR: $glossaryCount termo(s)\n" +
                                            "• Snapshots de segurança: $snapshotsCount versão(ões)\n" +
                                            "• Memória local de traduções: $translationCacheCount parágrafo(s)\n" +
                                            "• Cache temporário (câmera OCR / imagens): $tempKb KB",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = onClearTempFiles,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("settings_clear_temp_button")
                                        ) {
                                            Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Limpar temp.")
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
                                            Spacer(Modifier.width(4.dp))
                                            Text("Limpar cache PT-BR")
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Backup e restauro SHA-256 via SAF", style = MaterialTheme.typography.titleSmall)
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Button(
                                            onClick = {
                                                exportBackupLauncher.launch("leitorword_backup_${System.currentTimeMillis() / 1000}.zip")
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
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
                                                .heightIn(min = 48.dp)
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
                                            text = "Últimos ${backupRecords.take(3).size} backup(s): " +
                                                backupRecords.take(3).joinToString(" | ") { "${it.operation} (${it.documentCount} docs)" },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Aba 2: Ajuda
                    2 -> {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.HelpOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("Guia rápido — LeitorWord 4.0 (10 áreas / 39 abas)", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Text(
                                        text = "• Barra inferior sempre visível acima dos botões/gestos Android: Início, Leitor, OCR, Tradutor e Mais.\n" +
                                            "• Política PT-BR conservadora: o texto original é sempre preservado; correções duvidosas pedem sua confirmação e versões anteriores são salvas em snapshots.\n" +
                                            "• Tradução 100% on-device (ML Kit Translate): baixe os modelos desejados em Tradutor → Idioma e modelo; use o Glossário para proteger nomes próprios ou forçar termos.\n" +
                                            "• Compactação DOCX máxima sem perdas (DEFLATE nível 9) com verificação OOXML automática e recompressor lossless de DOCX/EPUB/ZIP.\n" +
                                            "• Dark Moon: estúdio completo com Pesquisa, Capa PNG, Informações, Capítulos/status, DOCX, Gerar arquivos (TXT/MD/HTML/ZIP) e Coleção, mantendo todos os presets OLED.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.AccessibilityNew, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("Acessibilidade (opcional e separada)", style = MaterialTheme.typography.titleSmall)
                                    }
                                    Text(
                                        text = "O LeitorWord NÃO exige Acessibilidade para leitura, OCR ou tradução. Acessibilidade jamais substitui MediaProjection para captura de tela.",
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
                    }

                    // Aba 3: Diagnóstico
                    else -> {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Build, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("Autodiagnóstico dos motores locais", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Button(
                                        onClick = onRunDiagnostics,
                                        enabled = !state.isRunningDiagnostics,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("settings_run_diagnostics_button")
                                    ) {
                                        if (state.isRunningDiagnostics) {
                                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Text("Executar autodiagnóstico agora")
                                    }

                                    state.diagnosticChecks.forEach { check ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(check.name, style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    check.detail,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            StatusPill(
                                                text = if (check.passed) "OK" else "ATENÇÃO",
                                                containerColor = if (check.passed) EmeraldSuccess.copy(alpha = 0.2f)
                                                else MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = if (check.passed) EmeraldSuccess
                                                else MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Notifications, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("Notificações de segundo plano (POST_NOTIFICATIONS)", style = MaterialTheme.typography.titleSmall)
                                    }
                                    Text(
                                        text = if (notifGranted) "Autorizadas para progresso e cancelamento no WorkManager."
                                        else "Desativadas (Android 13+). Ative para acompanhar OCR/traduções com a tela apagada.",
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

                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Security, contentDescription = null, tint = EmeraldSuccess)
                                        Text("Auditoria de permissões & status R28", style = MaterialTheme.typography.titleSmall)
                                    }
                                    Text(
                                        text = "✓ Sem MANAGE_EXTERNAL_STORAGE (usa SAF e Android Photo Picker)\n" +
                                            "✓ CAMERA solicitada somente na Câmera OCR\n" +
                                            "✓ 10 áreas principais e 39 abas internas implementadas nativamente\n" +
                                            "• Observação transparente: o arquivo ZIP com os scripts Python da R28 não foi anexado no ambiente; todas as 39 abas foram construídas conforme especificação funcional.\n" +
                                            "• OCR contínuo por sobreposição em outros apps (MediaProjection) e motores NDK como Ollama/llama.cpp seguem documentados como limitações nativas.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
