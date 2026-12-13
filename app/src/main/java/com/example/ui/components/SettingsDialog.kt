package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import com.example.ui.theme.RasagullaIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppMeta
import com.example.model.OtaUiState
import com.example.model.VideoAspectMode
import com.example.ui.theme.JuicyGlassBorder
import com.example.ui.theme.JuicyGlassSurface
import com.example.ui.theme.LiveEmerald

@Composable
fun SettingsDialog(
    otaState: OtaUiState,
    isSyncingCustom: Boolean,
    toastMessage: String?,
    defaultAspectMode: VideoAspectMode,
    autoNextEnabled: Boolean,
    showStreamStats: Boolean,
    tmdbCredential: String,
    isTestingTmdb: Boolean,
    tmdbTestResult: Pair<Boolean, String>?,
    onDismiss: () -> Unit,
    onRepoChange: (String) -> Unit,
    onManualUrlChange: (String) -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadAndInstall: (String) -> Unit,
    onResetOtaSource: () -> Unit,
    onSyncAllCustom: () -> Unit,
    onClearCache: () -> Unit,
    onCycleDefaultAspect: () -> Unit,
    onToggleAutoNext: () -> Unit,
    onToggleShowStreamStats: () -> Unit,
    onTmdbCredentialChange: (String) -> Unit,
    onTestTmdbConnection: (String) -> Unit,
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {}
) {
    var showManualInput by remember { mutableStateOf(otaState.manualUrl.isNotBlank()) }
    var repoText by remember(otaState.repo) { mutableStateOf(otaState.repo) }
    var manualUrlText by remember(otaState.manualUrl) { mutableStateOf(otaState.manualUrl) }
    var tmdbText by remember(tmdbCredential) { mutableStateOf(tmdbCredential) }
    val closeFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(80L)
        runCatching { closeFocusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            val isTwoColumn = maxWidth >= 720.dp

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xF5090A12),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                    .fillMaxWidth(if (isTwoColumn) 0.90f else 0.94f)
                    .widthIn(max = 980.dp)
                    .heightIn(max = if (isTwoColumn) 600.dp else 700.dp)
                    .onPreviewKeyEvent { keyEvent ->
                        if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.Escape) {
                            onDismiss()
                            true
                        } else false
                    }
                    .testTag("settings_dialog")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QualityBadge(text = "v${AppMeta.APP_VERSION}", accent = true)
                                Text(
                                    text = "Rasagulla Android TV & Mobile",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.68f)
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(48.dp)
                                .focusRequester(closeFocusRequester)
                                .tvFocusGlow(shape = CircleShape, focusedScale = 1.08f)
                                .testTag("settings_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Settings",
                                tint = Color.White
                            )
                        }
                    }

                    if (!toastMessage.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = LiveEmerald.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = toastMessage,
                                style = MaterialTheme.typography.labelLarge,
                                color = LiveEmerald,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                    if (isTwoColumn) {
                        // Two-Column Landscape & Android TV Grid
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_two_column_grid"),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OtaUpdatesSection(
                                    otaState = otaState,
                                    repoText = repoText,
                                    manualUrlText = manualUrlText,
                                    showManualInput = showManualInput,
                                    onRepoTextChange = {
                                        repoText = it
                                        onRepoChange(it)
                                    },
                                    onManualUrlTextChange = {
                                        manualUrlText = it
                                        onManualUrlChange(it)
                                    },
                                    onToggleManualInput = { showManualInput = !showManualInput },
                                    onCheckUpdates = onCheckUpdates,
                                    onDownloadAndInstall = onDownloadAndInstall,
                                    onReset = {
                                        onResetOtaSource()
                                        repoText = AppMeta.DEFAULT_OTA_REPO
                                        manualUrlText = ""
                                    }
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                PlaybackPreferencesSection(
                                    defaultAspectMode = defaultAspectMode,
                                    autoNextEnabled = autoNextEnabled,
                                    showStreamStats = showStreamStats,
                                    tmdbText = tmdbText,
                                    isTestingTmdb = isTestingTmdb,
                                    tmdbTestResult = tmdbTestResult,
                                    onTmdbTextChange = {
                                        tmdbText = it
                                        onTmdbCredentialChange(it)
                                    },
                                    onTestTmdb = { onTestTmdbConnection(tmdbText) },
                                    onCycleDefaultAspect = onCycleDefaultAspect,
                                    onToggleAutoNext = onToggleAutoNext,
                                    onToggleShowStreamStats = onToggleShowStreamStats
                                )
                                LibraryCacheUtilitiesSection(
                                    isSyncingCustom = isSyncingCustom,
                                    onSyncAllCustom = onSyncAllCustom,
                                    onClearCache = onClearCache,
                                    onExportBackup = onExportBackup,
                                    onImportBackup = onImportBackup
                                )
                            }
                        }
                    } else {
                        // Single-Column Mobile Portrait Stack
                        OtaUpdatesSection(
                            otaState = otaState,
                            repoText = repoText,
                            manualUrlText = manualUrlText,
                            showManualInput = showManualInput,
                            onRepoTextChange = {
                                repoText = it
                                onRepoChange(it)
                            },
                            onManualUrlTextChange = {
                                manualUrlText = it
                                onManualUrlChange(it)
                            },
                            onToggleManualInput = { showManualInput = !showManualInput },
                            onCheckUpdates = onCheckUpdates,
                            onDownloadAndInstall = onDownloadAndInstall,
                            onReset = {
                                onResetOtaSource()
                                repoText = AppMeta.DEFAULT_OTA_REPO
                                manualUrlText = ""
                            }
                        )

                        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                        PlaybackPreferencesSection(
                            defaultAspectMode = defaultAspectMode,
                            autoNextEnabled = autoNextEnabled,
                            showStreamStats = showStreamStats,
                            tmdbText = tmdbText,
                            isTestingTmdb = isTestingTmdb,
                            tmdbTestResult = tmdbTestResult,
                            onTmdbTextChange = {
                                tmdbText = it
                                onTmdbCredentialChange(it)
                            },
                            onTestTmdb = { onTestTmdbConnection(tmdbText) },
                            onCycleDefaultAspect = onCycleDefaultAspect,
                            onToggleAutoNext = onToggleAutoNext,
                            onToggleShowStreamStats = onToggleShowStreamStats
                        )

                        HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

                        LibraryCacheUtilitiesSection(
                            isSyncingCustom = isSyncingCustom,
                            onSyncAllCustom = onSyncAllCustom,
                            onClearCache = onClearCache,
                            onExportBackup = onExportBackup,
                            onImportBackup = onImportBackup
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OtaUpdatesSection(
    otaState: OtaUiState,
    repoText: String,
    manualUrlText: String,
    showManualInput: Boolean,
    onRepoTextChange: (String) -> Unit,
    onManualUrlTextChange: (String) -> Unit,
    onToggleManualInput: () -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadAndInstall: (String) -> Unit,
    onReset: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = RasagullaIcons.SystemUpdate,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = "App Updates (OTA)",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White
        )
    }

    OutlinedTextField(
        value = repoText,
        onValueChange = onRepoTextChange,
        label = { Text("GitHub Repository (owner/repo)") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = JuicyGlassBorder,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            focusedLabelColor = MaterialTheme.colorScheme.secondary,
            unfocusedLabelColor = Color.White.copy(alpha = 0.62f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .tvFocusGlow(shape = RoundedCornerShape(8.dp), focusedScale = 1.01f, includeChildFocus = true)
            .testTag("settings_ota_repo_input")
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            onClick = onCheckUpdates,
            enabled = !otaState.checking && !otaState.downloading,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White
            ),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .tvFocusGlow(shape = RoundedCornerShape(14.dp))
                .testTag("settings_check_updates_button")
        ) {
            if (otaState.checking) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Checking…")
            } else {
                Icon(RasagullaIcons.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Check for Updates")
            }
        }

        OutlinedButton(
            onClick = onReset,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, JuicyGlassBorder),
            modifier = Modifier
                .height(48.dp)
                .tvFocusGlow(shape = RoundedCornerShape(14.dp))
                .testTag("settings_reset_ota_button")
        ) {
            Icon(
                RasagullaIcons.RestartAlt,
                contentDescription = "Reset to Default Source",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Reset", color = Color.White)
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = JuicyGlassSurface,
        border = BorderStroke(1.dp, JuicyGlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = otaState.statusMessage,
                style = MaterialTheme.typography.labelLarge,
                color = if (otaState.latestRelease?.hasUpdate == true) LiveEmerald else Color.White
            )

            if (otaState.downloading) {
                LinearProgressIndicator(
                    progress = { (otaState.downloadProgress / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = Color.White.copy(alpha = 0.16f)
                )
            }

            val rel = otaState.latestRelease
            if (rel != null) {
                Text(
                    text = if (rel.hasUpdate) {
                        "Update Available • ${rel.displayLabel}"
                    } else {
                        "You're up to date • ${rel.displayLabel}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (rel.hasUpdate) LiveEmerald else Color.White.copy(alpha = 0.78f)
                )
                if (rel.releaseNotes.isNotBlank()) {
                    Text(
                        text = rel.releaseNotes.take(260),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.74f)
                    )
                }
                if (rel.apkDownloadUrl != null && rel.hasUpdate) {
                    Button(
                        onClick = { onDownloadAndInstall(rel.apkDownloadUrl) },
                        enabled = !otaState.downloading,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LiveEmerald,
                            contentColor = Color(0xFF001F12)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .tvFocusGlow(shape = RoundedCornerShape(12.dp))
                            .testTag("settings_install_update_button")
                    ) {
                        Icon(RasagullaIcons.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (otaState.downloading) {
                                "Downloading ${otaState.downloadProgress}%…"
                            } else {
                                "Update Now (v${rel.version.removePrefix("v").removePrefix("V")})"
                            },
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    TextButton(
        onClick = onToggleManualInput,
        modifier = Modifier
            .tvFocusGlow(shape = RoundedCornerShape(12.dp))
            .testTag("settings_manual_url_toggle")
    ) {
        Icon(RasagullaIcons.Link, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (showManualInput) "Hide Manual Update URL" else "Manual Update URL (Direct .apk)")
    }

    if (showManualInput) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = manualUrlText,
                onValueChange = onManualUrlTextChange,
                label = { Text("Direct .apk Download URL") },
                placeholder = { Text("https://.../Rasagulla.apk") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = JuicyGlassBorder,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedLabelColor = MaterialTheme.colorScheme.secondary,
                    unfocusedLabelColor = Color.White.copy(alpha = 0.62f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .tvFocusGlow(shape = RoundedCornerShape(8.dp), focusedScale = 1.01f, includeChildFocus = true)
                    .testTag("settings_manual_url_input")
            )

            OutlinedButton(
                onClick = { onDownloadAndInstall(manualUrlText) },
                enabled = manualUrlText.isNotBlank() && !otaState.downloading,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .tvFocusGlow(shape = RoundedCornerShape(14.dp))
                    .testTag("settings_install_manual_button")
            ) {
                Icon(
                    RasagullaIcons.CloudDownload,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Download & Install from Link",
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun PlaybackPreferencesSection(
    defaultAspectMode: VideoAspectMode,
    autoNextEnabled: Boolean,
    showStreamStats: Boolean,
    tmdbText: String,
    isTestingTmdb: Boolean,
    tmdbTestResult: Pair<Boolean, String>?,
    onTmdbTextChange: (String) -> Unit,
    onTestTmdb: () -> Unit,
    onCycleDefaultAspect: () -> Unit,
    onToggleAutoNext: () -> Unit,
    onToggleShowStreamStats: () -> Unit
) {
    var showTmdbValue by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = RasagullaIcons.Tune,
            contentDescription = null,
            tint = Color(0xFF38BDF8),
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = "Playback & Metadata",
            style = MaterialTheme.typography.titleMedium,
            color = Color.White
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = JuicyGlassSurface,
        border = BorderStroke(1.dp, JuicyGlassBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Default Aspect Ratio Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .tvFocusGlow(shape = RoundedCornerShape(12.dp), focusedScale = 1.015f)
                    .clickable(onClick = onCycleDefaultAspect)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("settings_aspect_ratio_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = RasagullaIcons.AspectRatio,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Default Aspect Ratio",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Text(
                            text = "Tap to cycle Fit, Fill, or Zoom",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.62f)
                        )
                    }
                }
                QualityBadge(text = defaultAspectMode.label.uppercase(), accent = true)
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            // Auto-Next Binge Toggle Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .tvFocusGlow(shape = RoundedCornerShape(12.dp), focusedScale = 1.015f)
                    .clickable(onClick = onToggleAutoNext)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("settings_autonext_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = RasagullaIcons.PlayCircleOutline,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Auto-Next Binge Engine",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Text(
                            text = "Show 10s Up Next countdown automatically",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.62f)
                        )
                    }
                }
                Switch(
                    checked = autoNextEnabled,
                    onCheckedChange = { onToggleAutoNext() },
                    modifier = Modifier.focusProperties { canFocus = false },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = LiveEmerald
                    )
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            // Show Stream Stats Overlay Toggle Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .tvFocusGlow(shape = RoundedCornerShape(12.dp), focusedScale = 1.015f)
                    .clickable(onClick = onToggleShowStreamStats)
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("settings_stream_stats_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = RasagullaIcons.Speed,
                        contentDescription = null,
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = "Show Stream Stats Overlay",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        Text(
                            text = "Active source, resolution, buffer health & direct mode",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.62f)
                        )
                    }
                }
                Switch(
                    checked = showStreamStats,
                    onCheckedChange = { onToggleShowStreamStats() },
                    modifier = Modifier.focusProperties { canFocus = false },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = LiveEmerald
                    )
                )
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            // TMDB v3 API Key / Read Access Token override
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = tmdbText,
                    onValueChange = onTmdbTextChange,
                    label = { Text("TMDB API Key / Read Token") },
                    placeholder = { Text("Optional TMDB v3 override") },
                    singleLine = true,
                    visualTransformation = if (showTmdbValue) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(
                            onClick = { showTmdbValue = !showTmdbValue },
                            modifier = Modifier
                                .size(48.dp)
                                .tvFocusGlow(shape = CircleShape, focusedScale = 1.08f)
                        ) {
                            Icon(
                                imageVector = if (showTmdbValue) RasagullaIcons.VisibilityOff else RasagullaIcons.Visibility,
                                contentDescription = if (showTmdbValue) "Hide token" else "Show token",
                                tint = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = JuicyGlassBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedLabelColor = Color(0xFF38BDF8),
                        unfocusedLabelColor = Color.White.copy(alpha = 0.62f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .tvFocusGlow(shape = RoundedCornerShape(8.dp), focusedScale = 1.01f, includeChildFocus = true)
                        .testTag("settings_tmdb_key_input")
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onTestTmdb,
                        enabled = !isTestingTmdb,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.55f)),
                        modifier = Modifier
                            .height(42.dp)
                            .tvFocusGlow(shape = RoundedCornerShape(12.dp))
                            .testTag("settings_test_tmdb_button")
                    ) {
                        if (isTestingTmdb) {
                            CircularProgressIndicator(
                                color = Color(0xFF38BDF8),
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Testing…", color = Color.White, style = MaterialTheme.typography.labelMedium)
                        } else {
                            Text("Test TMDB Connection", color = Color(0xFF38BDF8), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                if (tmdbTestResult != null) {
                    val (ok, msg) = tmdbTestResult
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (ok) LiveEmerald else Color(0xFFF87171),
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .testTag("settings_tmdb_test_status")
                    )
                }
                Text(
                    text = "Fetches high-res Tamil TV backdrops directly via HTTPS (cached 7 days).",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.54f)
                )
            }
        }
    }
}

@Composable
private fun LibraryCacheUtilitiesSection(
    isSyncingCustom: Boolean,
    onSyncAllCustom: () -> Unit,
    onClearCache: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit
) {
    Text(
        text = "Library & Cache Utilities",
        style = MaterialTheme.typography.titleMedium,
        color = Color.White
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onSyncAllCustom,
            enabled = !isSyncingCustom,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, JuicyGlassBorder),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .tvFocusGlow(shape = RoundedCornerShape(14.dp))
                .testTag("settings_sync_custom_button")
        ) {
            Icon(RasagullaIcons.Sync, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (isSyncingCustom) "Syncing…" else "Sync Library",
                color = Color.White,
                maxLines = 1
            )
        }

        OutlinedButton(
            onClick = onClearCache,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, JuicyGlassBorder),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .tvFocusGlow(shape = RoundedCornerShape(14.dp))
                .testTag("settings_clear_cache_button")
        ) {
            Icon(
                RasagullaIcons.CleaningServices,
                contentDescription = null,
                tint = Color(0xFF38BDF8),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Clear Cache",
                color = Color.White,
                maxLines = 1
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedButton(
            onClick = onExportBackup,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, JuicyGlassBorder),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .tvFocusGlow(shape = RoundedCornerShape(14.dp))
                .testTag("settings_export_backup_button")
        ) {
            Icon(
                RasagullaIcons.CloudDownload,
                contentDescription = null,
                tint = LiveEmerald,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Export JSON",
                color = Color.White,
                maxLines = 1
            )
        }

        OutlinedButton(
            onClick = onImportBackup,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, JuicyGlassBorder),
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .tvFocusGlow(shape = RoundedCornerShape(14.dp))
                .testTag("settings_import_backup_button")
        ) {
            Icon(
                RasagullaIcons.UploadFile,
                contentDescription = null,
                tint = Color(0xFF38BDF8),
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Import JSON",
                color = Color.White,
                maxLines = 1
            )
        }
    }
}
