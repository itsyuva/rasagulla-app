package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SleepTimerMode
import com.example.model.StreamSource
import com.example.model.TvSourceProvider
import com.example.model.VideoAspectMode
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.tvFocusGlow
import com.example.ui.theme.JuicyGlassBorder
import com.example.ui.theme.JuicyGlassSurface
import com.example.ui.theme.LiveEmerald
import com.example.ui.theme.RasagullaIcons
import com.example.ui.theme.TabularNumTextStyle

@Composable
internal fun PlayerTopBar(
    title: String,
    showTitle: String,
    currentSource: StreamSource?,
    activeResolutionLabel: String,
    effectiveIsLive: Boolean,
    isMovieStream: Boolean,
    hasQuickSwitchRow: Boolean,
    scrubberActive: Boolean,
    streams: List<StreamSource>,
    selectedIndex: Int,
    selectedTvSource: TvSourceProvider,
    showTechnicalDetails: Boolean = false,
    playbackSpeed: Float,
    sleepTimerMode: SleepTimerMode,
    sleepRemainingMs: Long,
    aspectMode: VideoAspectMode,
    backButtonFocusRequester: FocusRequester,
    topBarPrimaryFocusRequester: FocusRequester,
    playerSourceRowFocusRequester: FocusRequester,
    scrubberFocusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    onBack: () -> Unit,
    onJumpToLive: () -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleSleepTimer: () -> Unit,
    onCycleAspectMode: () -> Unit,
    onToggleOrientation: () -> Unit,
    onOpenServerSheet: () -> Unit,
    onSelectMovieServer: (Int) -> Unit,
    onSelectTvProvider: (TvSourceProvider) -> Unit,
    modifier: Modifier = Modifier
) {
    val row1DownTarget = when {
        hasQuickSwitchRow -> playerSourceRowFocusRequester
        scrubberActive -> scrubberFocusRequester
        else -> null
    }
    val row2UpTarget = if (currentSource?.isDirectVideo == true) topBarPrimaryFocusRequester else backButtonFocusRequester

    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.86f), Color.Black.copy(alpha = 0.35f), Color.Transparent)
                )
            )
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .onFocusChanged { onFocusChanged(it.hasFocus) },
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .focusRequester(backButtonFocusRequester)
                    .safeDpadNav(down = row1DownTarget)
                    .tvFocusGlow(shape = CircleShape)
                    .testTag("player_back_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.back), tint = Color.White)
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (effectiveIsLive) LivePulseBadge(label = "LIVE")
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val resSuffix = if (activeResolutionLabel.isNotBlank()) " • $activeResolutionLabel" else ""
                val subtitleText = currentSource?.let { src ->
                    if (showTechnicalDetails) {
                        "${src.label} • ${src.engineLabel}$resSuffix"
                    } else {
                        "${com.example.model.PlaybackUxHelpers.formatFriendlyStreamTitle(src, selectedIndex)}$resSuffix"
                    }
                } ?: showTitle
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (effectiveIsLive && currentSource?.isDirectVideo == true) {
                TopPillButton(
                    text = "Jump to Live",
                    containerColor = Color(0xCCEF4444),
                    borderColor = Color(0xFFFCA5A5).copy(alpha = 0.7f),
                    onClick = onJumpToLive,
                    modifier = Modifier
                        .focusRequester(topBarPrimaryFocusRequester)
                        .safeDpadNav(down = row1DownTarget)
                        .testTag("player_jump_to_live_button")
                )
            }

            if (currentSource?.isDirectVideo == true && !effectiveIsLive) {
                val speedLabel = when (playbackSpeed) {
                    1.25f -> "1.25x"
                    1.5f -> "1.5x"
                    else -> "1x"
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (playbackSpeed > 1f) MaterialTheme.colorScheme.primary.copy(alpha = 0.30f) else JuicyGlassSurface,
                    border = BorderStroke(1.dp, if (playbackSpeed > 1f) MaterialTheme.colorScheme.primary.copy(alpha = 0.72f) else JuicyGlassBorder),
                    modifier = Modifier
                        .height(38.dp)
                        .focusRequester(topBarPrimaryFocusRequester)
                        .safeDpadNav(down = row1DownTarget)
                        .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                        .clickable(onClick = onCycleSpeed)
                        .testTag("player_speed_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(RasagullaIcons.Speed, contentDescription = "Cycle Playback Speed", tint = Color.White, modifier = Modifier.size(15.dp))
                        Text(speedLabel, style = MaterialTheme.typography.labelMedium.merge(TabularNumTextStyle), color = Color.White)
                    }
                }
            }

            if (currentSource?.isDirectVideo == true) {
                val sleepActive = sleepTimerMode != SleepTimerMode.OFF
                val sleepText = when (sleepTimerMode) {
                    SleepTimerMode.OFF -> "Sleep"
                    SleepTimerMode.END_OF_EPISODE -> "End Ep"
                    else -> formatSleepCountdown(sleepRemainingMs)
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (sleepActive) LiveEmerald.copy(alpha = 0.22f) else JuicyGlassSurface,
                    border = BorderStroke(1.dp, if (sleepActive) LiveEmerald.copy(alpha = 0.65f) else JuicyGlassBorder),
                    modifier = Modifier
                        .height(38.dp)
                        .safeDpadNav(down = row1DownTarget)
                        .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                        .clickable(onClick = onCycleSleepTimer)
                        .testTag("player_sleep_timer_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(RasagullaIcons.Bedtime, contentDescription = "Cycle Sleep Timer", tint = if (sleepActive) LiveEmerald else Color.White, modifier = Modifier.size(15.dp))
                        Text(sleepText, style = MaterialTheme.typography.labelMedium.merge(TabularNumTextStyle), color = if (sleepActive) LiveEmerald else Color.White)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = JuicyGlassSurface,
                    border = BorderStroke(1.dp, JuicyGlassBorder),
                    modifier = Modifier
                        .height(38.dp)
                        .safeDpadNav(down = row1DownTarget)
                        .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                        .clickable(onClick = onCycleAspectMode)
                        .testTag("player_aspect_ratio_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(RasagullaIcons.AspectRatio, contentDescription = "Cycle Aspect Ratio", tint = Color.White, modifier = Modifier.size(16.dp))
                        Text(aspectMode.label, style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }

            IconButton(
                onClick = onToggleOrientation,
                modifier = Modifier
                    .size(48.dp)
                    .safeDpadNav(down = row1DownTarget)
                    .tvFocusGlow(shape = CircleShape)
                    .testTag("player_rotate_button")
            ) {
                Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.14f)) {
                    Icon(RasagullaIcons.ScreenRotation, contentDescription = "Toggle orientation", tint = Color.White, modifier = Modifier.padding(8.dp))
                }
            }

            if (streams.isNotEmpty()) {
                IconButton(
                    onClick = onOpenServerSheet,
                    modifier = Modifier
                        .size(48.dp)
                        .safeDpadNav(down = row1DownTarget)
                        .tvFocusGlow(shape = CircleShape)
                        .testTag("player_servers_button")
                ) {
                    Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.14f)) {
                        Icon(RasagullaIcons.Dns, contentDescription = stringResource(R.string.player_switch_server), tint = Color.White, modifier = Modifier.padding(8.dp))
                    }
                }
            }
        }

        if (hasQuickSwitchRow) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 52.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isMovieStream && streams.size > 1) {
                    val clamped = selectedIndex.coerceIn(0, (streams.size.coerceAtMost(4) - 1).coerceAtLeast(0))
                    streams.take(4).forEachIndexed { idx, _ ->
                        val isActive = idx == selectedIndex
                        TopPillButton(
                            text = "Server ${idx + 1}",
                            containerColor = if (isActive) LiveEmerald.copy(alpha = 0.28f) else JuicyGlassSurface,
                            borderColor = if (isActive) LiveEmerald.copy(alpha = 0.72f) else JuicyGlassBorder,
                            textColor = if (isActive) Color.White else Color.White.copy(alpha = 0.76f),
                            heightDp = 34,
                            onClick = { onSelectMovieServer(idx) },
                            modifier = Modifier
                                .then(if (idx == clamped) Modifier.focusRequester(playerSourceRowFocusRequester) else Modifier)
                                .safeDpadNav(up = row2UpTarget, down = if (scrubberActive) scrubberFocusRequester else null)
                                .testTag("player_movie_server_${idx + 1}")
                        )
                    }
                } else if (!isMovieStream) {
                    TvSourceProvider.entries.forEach { provider ->
                        val isActive = provider == selectedTvSource
                        TopPillButton(
                            text = provider.shortLabel,
                            containerColor = if (isActive) LiveEmerald.copy(alpha = 0.28f) else JuicyGlassSurface,
                            borderColor = if (isActive) LiveEmerald.copy(alpha = 0.72f) else JuicyGlassBorder,
                            textColor = if (isActive) Color.White else Color.White.copy(alpha = 0.76f),
                            heightDp = 34,
                            onClick = { onSelectTvProvider(provider) },
                            modifier = Modifier
                                .then(if (isActive) Modifier.focusRequester(playerSourceRowFocusRequester) else Modifier)
                                .safeDpadNav(up = row2UpTarget, down = if (scrubberActive) scrubberFocusRequester else null)
                                .testTag("player_tv_source_${provider.id}")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopPillButton(
    text: String,
    containerColor: Color,
    borderColor: Color,
    textColor: Color = Color.White,
    heightDp: Int = 38,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .height(heightDp.dp)
            .tvFocusGlow(shape = RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(text = text, style = MaterialTheme.typography.labelMedium, color = textColor)
        }
    }
}
