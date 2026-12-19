package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ClusterNode
import com.example.model.Episode
import com.example.model.FailoverTelemetryState
import com.example.model.StreamExtractionStage
import com.example.model.StreamSource
import com.example.ui.components.SpriteLoop
import com.example.ui.components.SpritePlaybackMode
import com.example.ui.components.tvFocusGlow
import com.example.ui.theme.FailoverAmber
import com.example.ui.theme.JuicyGlassBorder
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.RasagullaIcons
import com.example.ui.theme.TabularNumTextStyle
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
internal fun StagedExtractionHud(
    title: String,
    stage: StreamExtractionStage,
    isStalled: Boolean,
    onTryBackup: () -> Unit,
    onOpenBrowser: () -> Unit,
    modifier: Modifier = Modifier
) {
    val steps = listOf(
        StreamExtractionStage.FETCHING_PAGE to "Fetching episode page",
        StreamExtractionStage.RESOLVING_PRIMARY to "Resolving primary HD stream",
        StreamExtractionStage.SWITCHING_BACKUP to "Switching to backup player"
    )
    val activeIdx = steps.indexOfFirst { it.first == stage }.coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xE60B0C16),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier
            .padding(horizontal = 24.dp)
            .widthIn(min = 280.dp, max = 420.dp)
            .testTag("staged_extraction_hud")
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = if (isStalled) "Primary stream is taking longer than expected" else "Preparing HD Stream",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(title, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.68f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                steps.forEachIndexed { idx, (_, label) ->
                    val isDone = idx < activeIdx
                    val isCurrent = idx == activeIdx
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        when {
                            isDone -> Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = LiveEmerald, modifier = Modifier.size(18.dp))
                            isCurrent -> CircularProgressIndicator(color = if (isStalled) FailoverAmber else MaterialTheme.colorScheme.primary, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            else -> Box(Modifier.size(18.dp).padding(5.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.24f)))
                        }
                        Text(label, style = MaterialTheme.typography.labelLarge, color = when { isDone -> LiveEmerald; isCurrent -> Color.White; else -> Color.White.copy(alpha = 0.42f) })
                    }
                }
            }
            if (isStalled) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onTryBackup,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FailoverAmber, contentColor = Color(0xFF1A1000)),
                        modifier = Modifier.weight(1f).height(44.dp).tvFocusGlow(shape = RoundedCornerShape(12.dp)).testTag("player_try_backup_source_button")
                    ) {
                        Icon(RasagullaIcons.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Try Backup Source", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onOpenBrowser,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, JuicyGlassBorder),
                        modifier = Modifier.height(44.dp).tvFocusGlow(shape = RoundedCornerShape(12.dp)).testTag("player_stalled_browser_button")
                    ) {
                        Icon(RasagullaIcons.OpenInBrowser, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
internal fun UpNextBingeCard(
    nextEpisode: Episode,
    cameoNode: ClusterNode,
    countdownSeconds: Int,
    onPlayNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val primaryGlow = Color(cameoNode.primaryGlowHex)
    val secondaryGlow = Color(cameoNode.secondaryGlowHex)
    val sweepFraction = (countdownSeconds / 10f).coerceIn(0f, 1f)
    val playNowFocusRequester = remember(nextEpisode.url) { FocusRequester() }

    LaunchedEffect(nextEpisode.url) {
        delay(80L)
        runCatching { playNowFocusRequester.requestFocus() }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xEB0A0B14),
        border = BorderStroke(1.dp, primaryGlow.copy(alpha = 0.55f)),
        modifier = Modifier.widthIn(min = 290.dp, max = 360.dp).testTag("up_next_binge_card")
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(modifier = Modifier.size(width = 70.dp, height = 92.dp), contentAlignment = Alignment.BottomCenter) {
                SpriteLoop(
                    spriteResId = cameoNode.spriteResId,
                    mode = SpritePlaybackMode.FOCUSED_9FPS,
                    primaryGlowColor = primaryGlow,
                    secondaryGlowColor = secondaryGlow,
                    compactCameo = true,
                    showFloorRimGlow = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.up_next_label), style = MaterialTheme.typography.labelSmall, color = primaryGlow)
                    Box(modifier = Modifier.size(30.dp), contentAlignment = Alignment.Center) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(Color.White.copy(alpha = 0.16f), 0f, 360f, false, style = Stroke(3.dp.toPx()))
                            drawArc(primaryGlow, -90f, 360f * sweepFraction, false, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                        }
                        Text("${countdownSeconds}s", style = MaterialTheme.typography.labelSmall.merge(TabularNumTextStyle), color = Color.White)
                    }
                }
                Text(nextEpisode.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onPlayNow,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(44.dp).focusRequester(playNowFocusRequester).tvFocusGlow(shape = RoundedCornerShape(10.dp)).testTag("up_next_play_now_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.play_now), style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, JuicyGlassBorder),
                        modifier = Modifier.height(44.dp).tvFocusGlow(shape = RoundedCornerShape(10.dp)).testTag("up_next_dismiss_button")
                    ) {
                        Text(stringResource(R.string.dismiss), style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
internal fun FailoverTelemetryPill(state: FailoverTelemetryState, modifier: Modifier = Modifier) {
    val visible = state != FailoverTelemetryState.HIDDEN
    val isLocked = state == FailoverTelemetryState.LOCKED
    val pulseTransition = rememberInfiniteTransition(label = "failover_amber_pulse")
    val amberAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(550), repeatMode = RepeatMode.Reverse),
        label = "amber_dot_alpha"
    )
    AnimatedVisibility(visible = visible, enter = fadeIn(tween(220)), exit = fadeOut(tween(320)), modifier = modifier) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xCC0A0A12),
            border = BorderStroke(1.dp, if (isLocked) LiveEmerald.copy(alpha = 0.45f) else FailoverAmber.copy(alpha = 0.45f)),
            modifier = Modifier.testTag("failover_telemetry_pill")
        ) {
            Row(modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(8.dp).clip(CircleShape).background(if (isLocked) LiveEmerald else FailoverAmber.copy(alpha = amberAlpha)))
                Text(if (isLocked) "Stream locked" else "Switching backup feed", style = MaterialTheme.typography.labelMedium, color = Color.White)
            }
        }
    }
}

@Composable
internal fun StreamStatsOverlay(
    currentSource: StreamSource,
    activeResolutionLabel: String,
    currentPosMs: Long,
    bufferedPosMs: Long,
    modifier: Modifier = Modifier
) {
    val bufferAheadSec = (bufferedPosMs - currentPosMs).coerceAtLeast(0L) / 1000f
    val bufferColor = if (bufferAheadSec >= 6f) LiveEmerald else FailoverAmber
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xD4070B14),
        border = BorderStroke(1.dp, Color(0x5238BDF8)),
        modifier = modifier.widthIn(min = 210.dp, max = 290.dp).testTag("player_stream_stats_overlay")
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("STREAM STATS", style = MaterialTheme.typography.labelSmall, color = Color(0xFF38BDF8))
            StatRow("Source", currentSource.label.take(24))
            StatRow("Resolution", activeResolutionLabel.ifBlank { currentSource.quality })
            StatRow("Buffer", String.format(Locale.US, "%.1fs ahead", bufferAheadSec), bufferColor, tabular = true)
            StatRow("Transport", if (currentSource.isDirectVideo) "Direct Native CDN" else "Sandboxed Embed", LiveEmerald)
        }
    }
}

@Composable
private fun StatRow(label: String, value: String, valueColor: Color = Color.White, tabular: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.7f))
        Text(
            text = value,
            style = if (tabular) MaterialTheme.typography.labelSmall.merge(TabularNumTextStyle) else MaterialTheme.typography.labelSmall,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun BurnInDimOverlay(onWake: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(onClick = onWake)
            .testTag("player_burnin_dim_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(shape = RoundedCornerShape(999.dp), color = Color(0xCC0A0B14), border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))) {
            Text(
                text = "Paused • Screen dimmed to protect display • Press any key to wake",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.82f),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }
    }
}

internal fun formatSleepCountdown(remainingMs: Long): String {
    val totalSecs = (remainingMs / 1000L).coerceAtLeast(0L)
    return "${(totalSecs / 60L).toString().padStart(2, '0')}:${(totalSecs % 60L).toString().padStart(2, '0')}"
}

internal fun formatPlayerTime(ms: Long): String {
    val totalSecs = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSecs / 3600L
    val mins = (totalSecs % 3600L) / 60L
    val secs = totalSecs % 60L
    return if (hours > 0L) "$hours:${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
    else "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
}

internal fun Modifier.safeDpadNav(up: FocusRequester? = null, down: FocusRequester? = null): Modifier =
    this.onPreviewKeyEvent { keyEvent ->
        if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (keyEvent.key) {
            Key.DirectionUp -> up != null && runCatching { up.requestFocus() }.isSuccess
            Key.DirectionDown -> down != null && runCatching { down.requestFocus() }.isSuccess
            else -> false
        }
    }
