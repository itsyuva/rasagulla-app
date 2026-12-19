package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.exoplayer.ExoPlayer
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.tvFocusGlow
import com.example.ui.theme.JuicyGlassSurface
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.RasagullaIcons
import com.example.ui.theme.TabularNumTextStyle

@Composable
internal fun PlayerScrubberBar(
    isActivelyPlaying: Boolean,
    effectiveIsLive: Boolean,
    isMovieStream: Boolean,
    isScrubberFocused: Boolean,
    hasQuickSwitchRow: Boolean,
    hasQuickDrawerContent: Boolean,
    hasEpisodesForDrawer: Boolean,
    activeResolutionLabel: String,
    currentPosMs: Long,
    bufferedPosMs: Long,
    totalDurMs: Long,
    activeExoPlayer: ExoPlayer?,
    scrubberFocusRequester: FocusRequester,
    topBarPrimaryFocusRequester: FocusRequester,
    playerSourceRowFocusRequester: FocusRequester,
    onScrubberFocusChanged: (Boolean) -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekRelative: (Long) -> Unit,
    onSeekAbsolute: (Long) -> Unit,
    onRevealHud: () -> Unit,
    onOpenQuickDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))))
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isScrubberFocused) Color.White else MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(40.dp)
                    .tvFocusGlow(shape = CircleShape)
                    .clickable(onClick = onTogglePlayPause)
                    .testTag("player_play_pause_badge")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isActivelyPlaying) RasagullaIcons.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isActivelyPlaying) "Pause" else "Play",
                        tint = if (isScrubberFocused) Color.Black else Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            if (effectiveIsLive) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .focusRequester(scrubberFocusRequester)
                        .onFocusChanged { onScrubberFocusChanged(it.isFocused) }
                        .tvFocusGlow(shape = RoundedCornerShape(10.dp), focusedScale = 1.02f)
                        .focusable()
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (keyEvent.key) {
                                Key.DirectionUp -> {
                                    onRevealHud()
                                    runCatching { topBarPrimaryFocusRequester.requestFocus() }.isSuccess
                                }
                                Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                    onTogglePlayPause()
                                    true
                                }
                                else -> false
                            }
                        }
                        .padding(horizontal = 14.dp)
                        .testTag("player_live_progress_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LivePulseBadge(label = "LIVE")
                        Text(
                            text = if (activeResolutionLabel.isNotBlank()) "Live Broadcast • $activeResolutionLabel" else "Live HD Broadcast",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                    Text("Press ▲ for Controls", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                }
            } else {
                val safeDuration = totalDurMs.coerceAtLeast(1L)
                val playedFraction = (currentPosMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
                val bufferedFraction = (bufferedPosMs.toFloat() / safeDuration.toFloat()).coerceIn(playedFraction, 1f)
                val accentColor = MaterialTheme.colorScheme.primary

                Text(
                    text = formatPlayerTime(currentPosMs),
                    style = MaterialTheme.typography.labelMedium.merge(TabularNumTextStyle),
                    color = Color.White,
                    modifier = Modifier.testTag("player_current_time")
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .focusRequester(scrubberFocusRequester)
                        .onFocusChanged { onScrubberFocusChanged(it.isFocused) }
                        .tvFocusGlow(shape = RoundedCornerShape(12.dp), focusedScale = 1.015f)
                        .focusable()
                        .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (keyEvent.key) {
                                Key.DirectionLeft -> {
                                    onSeekRelative(-10_000L)
                                    onRevealHud()
                                    true
                                }
                                Key.DirectionRight -> {
                                    onSeekRelative(10_000L)
                                    onRevealHud()
                                    true
                                }
                                Key.DirectionUp -> {
                                    onRevealHud()
                                    val targetUp = if (hasQuickSwitchRow) playerSourceRowFocusRequester else topBarPrimaryFocusRequester
                                    runCatching { targetUp.requestFocus() }.isSuccess
                                }
                                Key.DirectionDown -> {
                                    onOpenQuickDrawer()
                                    true
                                }
                                Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                    onTogglePlayPause()
                                    true
                                }
                                else -> false
                            }
                        }
                        .pointerInput(activeExoPlayer, totalDurMs) {
                            detectTapGestures { offset ->
                                if (activeExoPlayer != null && totalDurMs > 0L && size.width > 0) {
                                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    onSeekAbsolute((totalDurMs * frac).toLong())
                                    onRevealHud()
                                }
                            }
                        }
                        .pointerInput(activeExoPlayer, totalDurMs) {
                            detectHorizontalDragGestures { change, _ ->
                                if (activeExoPlayer != null && totalDurMs > 0L && size.width > 0) {
                                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    onSeekAbsolute((totalDurMs * frac).toLong())
                                    onRevealHud()
                                }
                            }
                        }
                        .padding(horizontal = 8.dp)
                        .testTag("player_progress_scrubber"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val trackHeight = if (isScrubberFocused) 7.dp.toPx() else 5.dp.toPx()
                        val centerY = size.height / 2f
                        val trackTop = centerY - trackHeight / 2f
                        val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)

                        drawRoundRect(Color.White.copy(alpha = 0.24f), Offset(0f, trackTop), Size(size.width, trackHeight), corner)
                        if (bufferedFraction > 0f) {
                            drawRoundRect(Color.White.copy(alpha = 0.48f), Offset(0f, trackTop), Size(size.width * bufferedFraction, trackHeight), corner)
                        }
                        val playedWidth = (size.width * playedFraction).coerceAtLeast(0f)
                        if (playedWidth > 0f) {
                            drawRoundRect(accentColor, Offset(0f, trackTop), Size(playedWidth, trackHeight), corner)
                        }
                        val thumbRadius = if (isScrubberFocused) 10.dp.toPx() else 7.dp.toPx()
                        val thumbX = playedWidth.coerceIn(thumbRadius, (size.width - thumbRadius).coerceAtLeast(thumbRadius))
                        if (isScrubberFocused) {
                            drawCircle(Color.White.copy(alpha = 0.32f), thumbRadius + 5.dp.toPx(), Offset(thumbX, centerY))
                        }
                        drawCircle(Color.White, thumbRadius, Offset(thumbX, centerY))
                    }
                }

                Text(
                    text = formatPlayerTime(totalDurMs),
                    style = MaterialTheme.typography.labelMedium.merge(TabularNumTextStyle),
                    color = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.testTag("player_total_duration")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (effectiveIsLive) "OK Play/Pause • ▲ Controls • ▼ Sources" else "◀ ▶ Seek ±10s • OK Play/Pause • ▲ Controls • ▼ Episodes & Sources",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (activeResolutionLabel.isNotBlank()) {
                    Text(activeResolutionLabel, style = MaterialTheme.typography.labelSmall, color = LiveEmerald)
                }
                if (hasQuickDrawerContent) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = JuicyGlassSurface,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                        modifier = Modifier
                            .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenQuickDrawer)
                            .testTag("player_open_quick_drawer_pill")
                    ) {
                        Text(
                            text = if (hasEpisodesForDrawer && !effectiveIsLive && !isMovieStream) "▼ Episodes & Sources" else "▼ Sources",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}
