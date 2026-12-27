package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.UserEntity
import com.example.model.AppLanguage
import com.example.model.MergeSummary
import com.example.model.SyncState
import com.example.model.TranslationState
import com.example.model.UserRole
import com.example.ui.components.LanguageSwitcherPills
import com.example.ui.components.RoleBadge
import com.example.ui.formatTimestamp
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueBright
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.HazardRed
import com.example.ui.theme.HazardRedBright
import com.example.ui.theme.HazardRedContainer
import com.example.ui.theme.IndustrialBg
import com.example.ui.theme.IndustrialBorder
import com.example.ui.theme.IndustrialSurface
import com.example.ui.theme.IndustrialSurfaceElevated
import com.example.ui.theme.InfoCyan
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalAppStrings
import com.example.ui.theme.OperationalGreen
import com.example.ui.theme.OperationalGreenContainer
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    currentUser: UserEntity,
    language: AppLanguage,
    autoTranslateEnabled: Boolean,
    translationState: TranslationState,
    syncUrl: String,
    lastSyncedAt: Long,
    syncState: SyncState,
    lastMergeSummary: MergeSummary?,
    onLanguageChange: (AppLanguage) -> Unit,
    onAutoTranslateToggle: (Boolean) -> Unit,
    onTranslateNow: () -> Unit,
    onClearTranslationCache: () -> Unit,
    onExportJson: (android.net.Uri, Boolean) -> Unit,
    onImportJson: (android.net.Uri) -> Unit,
    onSaveSyncUrl: (String) -> Unit,
    onPushToCloud: () -> Unit,
    onPullAndMerge: () -> Unit,
    onLogout: () -> Unit
) {
    val strings = LocalAppStrings.current
    var includePhotos by remember { mutableStateOf(true) }
    var urlInput by remember(syncUrl) { mutableStateOf(syncUrl) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportJson(uri, includePhotos)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportJson(uri)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(IndustrialBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Active user card
        item(key = "profile") {
            val role = UserRole.fromCode(currentUser.role)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = IndustrialSurface,
                border = BorderStroke(1.dp, IndustrialBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (role == UserRole.ELECTRICIAN) ElectricBlueContainer else OperationalGreenContainer,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = currentUser.name.take(1).uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (role == UserRole.ELECTRICIAN) ElectricBlueBright else OperationalGreen
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(currentUser.name, style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RoleBadge(role)
                            Text(currentUser.department, style = MaterialTheme.typography.bodySmall, color = SlateTextSecondary)
                        }
                    }
                    OutlinedButton(
                        onClick = onLogout,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, HazardRed.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, null, modifier = Modifier.size(16.dp), tint = HazardRed)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.logout, color = HazardRed, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Language & AI Auto-Translation
        item(key = "language_ai") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = IndustrialSurface,
                border = BorderStroke(1.dp, IndustrialBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.AutoAwesome, null, tint = InfoCyan, modifier = Modifier.size(20.dp))
                        Text(strings.languageAndAiTitle, style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary)
                    }

                    LanguageSwitcherPills(
                        current = language,
                        onSelect = onLanguageChange,
                        compact = false,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.autoTranslateToggle,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTextSecondary,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Switch(
                            checked = autoTranslateEnabled,
                            onCheckedChange = onAutoTranslateToggle,
                            colors = SwitchDefaults.colors(checkedTrackColor = ElectricBlue)
                        )
                    }

                    when (translationState) {
                        is TranslationState.Translating -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = InfoCyan)
                                Text(
                                    "${strings.translatingStatus} (${translationState.count})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InfoCyan
                                )
                            }
                        }
                        is TranslationState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = HazardRedContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = translationState.message,
                                    modifier = Modifier.padding(10.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = HazardRedBright
                                )
                            }
                        }
                        is TranslationState.Ready -> {
                            if (translationState.translatedCount > 0) {
                                Text(
                                    text = "Translated ${translationState.translatedCount} entries into ${language.nativeLabel}.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OperationalGreen
                                )
                            }
                        }
                        else -> {}
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onTranslateNow,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.translateNow, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onClearTranslationCache,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, IndustrialBorder)
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, null, modifier = Modifier.size(16.dp), tint = SlateTextSecondary)
                            Spacer(Modifier.width(4.dp))
                            Text(strings.clearTranslationCache, color = SlateTextSecondary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Offline JSON Export & Smart Merge Import
        item(key = "json_backup") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = IndustrialSurface,
                border = BorderStroke(1.dp, IndustrialBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(strings.backupJsonTitle, style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            strings.includePhotosExport,
                            style = MaterialTheme.typography.bodySmall,
                            color = SlateTextSecondary
                        )
                        Switch(
                            checked = includePhotos,
                            onCheckedChange = { includePhotos = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = ElectricBlue)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                exportLauncher.launch("factory_electrical_$stamp.json")
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            modifier = Modifier.weight(1f).testTag("export_json_btn")
                        ) {
                            Icon(Icons.Outlined.Download, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(strings.exportJsonBtn, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, InfoCyan.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f).testTag("import_json_btn")
                        ) {
                            Icon(Icons.Outlined.UploadFile, null, modifier = Modifier.size(16.dp), tint = InfoCyan)
                            Spacer(Modifier.width(5.dp))
                            Text(strings.importJsonBtn, color = InfoCyan, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    if (lastMergeSummary != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = OperationalGreenContainer.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, OperationalGreen.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(strings.mergeResultTitle, style = MaterialTheme.typography.labelMedium, color = OperationalGreen, fontWeight = FontWeight.Bold)
                                Text(
                                    "Users +${lastMergeSummary.usersAdded} · Items +${lastMergeSummary.equipmentAdded} (~${lastMergeSummary.equipmentUpdated}) · Faults +${lastMergeSummary.faultsAdded} (~${lastMergeSummary.faultsUpdated}) · Events +${lastMergeSummary.historyAdded} · Photos +${lastMergeSummary.photosRestored}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateTextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sync URL Configuration
        item(key = "sync_url") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = IndustrialSurface,
                border = BorderStroke(1.dp, IndustrialBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Link, null, tint = ElectricBlueBright, modifier = Modifier.size(20.dp))
                            Text(strings.syncUrlTitle, style = MaterialTheme.typography.titleMedium, color = SlateTextPrimary)
                        }
                    }

                    Text(
                        text = "${strings.lastSyncedLabel}: ${if (lastSyncedAt > 0L) formatTimestamp(lastSyncedAt) else strings.neverSynced}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = SlateTextMuted
                    )

                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        placeholder = { Text(strings.syncUrlPlaceholder, color = SlateTextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricBlue,
                            unfocusedBorderColor = IndustrialBorder,
                            focusedContainerColor = IndustrialBg,
                            unfocusedContainerColor = IndustrialBg,
                            focusedTextColor = SlateTextPrimary,
                            unfocusedTextColor = SlateTextPrimary
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("sync_url_input")
                    )

                    OutlinedButton(
                        onClick = { onSaveSyncUrl(urlInput) },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, IndustrialBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Outlined.Save, null, modifier = Modifier.size(16.dp), tint = SlateTextPrimary)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.saveSyncUrl, color = SlateTextPrimary)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onPushToCloud,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue),
                            modifier = Modifier.weight(1f).testTag("push_cloud_btn")
                        ) {
                            Icon(Icons.Outlined.CloudUpload, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(strings.pushToCloud, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = onPullAndMerge,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, OperationalGreen.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f).testTag("pull_cloud_btn")
                        ) {
                            Icon(Icons.Outlined.CloudDownload, null, modifier = Modifier.size(16.dp), tint = OperationalGreen)
                            Spacer(Modifier.width(5.dp))
                            Text(strings.pullAndMerge, color = OperationalGreen, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    when (syncState) {
                        is SyncState.Working -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = ElectricBlueBright)
                                Text(syncState.label, style = MaterialTheme.typography.bodySmall, color = ElectricBlueBright)
                            }
                        }
                        is SyncState.Success -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = OperationalGreenContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(syncState.message, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall, color = OperationalGreen)
                            }
                        }
                        is SyncState.Error -> {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = HazardRedContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(syncState.message, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall, color = HazardRedBright)
                            }
                        }
                        else -> {}
                    }
                }
            }
        }
    }
}
