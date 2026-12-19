package com.example.ui.app

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.MainActivity
import com.example.model.AppMeta
import com.example.model.OtaReleaseInfo
import com.example.model.OtaUiState
import com.example.ui.components.tvFocusGlow
import com.example.ui.theme.JuicyGlassBorder
import com.example.ui.theme.JuicyGlassSurface
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.RasagullaIcons
import kotlinx.coroutines.delay

@Composable
internal fun OtaUpdateModal(
    pendingRelease: OtaReleaseInfo,
    otaState: OtaUiState,
    onDismiss: () -> Unit,
    onUpdateNow: () -> Unit
) {
    val updateNowFocusRequester = remember(pendingRelease.version) { FocusRequester() }
    val cleanNewVer = pendingRelease.version.removePrefix("v").removePrefix("V")
    val cleanCurrentVer = AppMeta.APP_VERSION.removePrefix("v").removePrefix("V")
    val conciseNotes = remember(pendingRelease.releaseNotes) {
        pendingRelease.releaseNotes
            .replace(MainActivity.RELEASE_NOTE_MARKDOWN_REGEX, "")
            .replace(MainActivity.RELEASE_NOTE_NEWLINES_REGEX, "\n\n")
            .trim()
            .take(360)
            .ifBlank { "Improved streaming speed, TamilDhool & TamilSiragu playback, and Android TV stability." }
    }

    LaunchedEffect(pendingRelease.version) {
        delay(80L)
        runCatching { updateNowFocusRequester.requestFocus() }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xF50B0F1A),
            border = BorderStroke(1.dp, Color(0x5738BDF8)),
            shadowElevation = 24.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 500.dp)
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.Escape) {
                        onDismiss()
                        true
                    } else false
                }
                .testTag("ota_update_modal")
        ) {
            Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(10.dp).background(LiveEmerald, CircleShape))
                    Text("NEW RELEASE READY", style = MaterialTheme.typography.labelMedium, color = Color(0xFF38BDF8))
                }
                Text("Update Available — v$cleanNewVer", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                Surface(shape = RoundedCornerShape(12.dp), color = JuicyGlassSurface, border = BorderStroke(1.dp, JuicyGlassBorder)) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Current: v$cleanCurrentVer", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.72f))
                        Text("→", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.5f))
                        Text("New: v$cleanNewVer", style = MaterialTheme.typography.labelLarge, color = LiveEmerald)
                    }
                }
                Text(conciseNotes, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.84f), maxLines = 6)
                if (otaState.downloading) {
                    LinearProgressIndicator(
                        progress = { (otaState.downloadProgress / 100f).coerceIn(0f, 1f) },
                        color = LiveEmerald,
                        trackColor = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier.fillMaxWidth().height(6.dp)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, JuicyGlassBorder),
                        modifier = Modifier.height(48.dp).tvFocusGlow(shape = RoundedCornerShape(14.dp)).testTag("ota_banner_dismiss_button")
                    ) {
                        Text("Later", color = Color.White)
                    }
                    Button(
                        onClick = onUpdateNow,
                        enabled = !otaState.downloading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = LiveEmerald, contentColor = Color(0xFF001F12)),
                        modifier = Modifier.weight(1f).height(48.dp).focusRequester(updateNowFocusRequester).tvFocusGlow(shape = RoundedCornerShape(14.dp)).testTag("ota_banner_update_now_button")
                    ) {
                        Icon(RasagullaIcons.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (otaState.downloading) "Downloading ${otaState.downloadProgress}%…" else "Update Now", maxLines = 1)
                    }
                }
            }
        }
    }
}
