package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.Episode
import com.example.model.StreamSource
import com.example.model.TvSourceProvider
import com.example.ui.components.RasagullaThumbnail
import com.example.ui.components.StreamSourceRow
import com.example.ui.components.WatchedEmeraldDot
import com.example.ui.components.tvFocusGlow
import com.example.ui.components.tvRailCenterOnFocus
import com.example.ui.theme.JuicyGlassBorder
import com.example.ui.theme.JuicyGlassSurface
import com.example.ui.theme.LiveEmerald
import kotlinx.coroutines.delay

internal enum class QuickDrawerTab {
    EPISODES,
    SOURCES
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ServerPickerSheet(
    streams: List<StreamSource>,
    selectedIndex: Int,
    showTechnicalDetails: Boolean,
    onDismiss: () -> Unit,
    onSelectStream: (Int, StreamSource) -> Unit
) {
    val activeServerRowFocus = remember(selectedIndex) { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(80L)
        runCatching { activeServerRowFocus.requestFocus() }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF0C0C14),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.Escape) {
                        onDismiss()
                        true
                    } else false
                }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(stringResource(R.string.select_stream_title), style = MaterialTheme.typography.titleLarge, color = Color.White)
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                itemsIndexed(streams, key = { idx, src -> "${src.url}#$idx" }) { index, source ->
                    StreamSourceRow(
                        source = source,
                        index = index,
                        showTechnicalDetails = showTechnicalDetails,
                        isSelected = index == selectedIndex,
                        onClick = { onSelectStream(index, source) },
                        modifier = Modifier
                            .then(if (index == selectedIndex) Modifier.focusRequester(activeServerRowFocus) else Modifier)
                            .testTag("stream_option_$index")
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
internal fun InPlayerQuickDrawer(
    activeTab: QuickDrawerTab,
    episodes: List<Episode>,
    currentEpisodeUrl: String,
    showTitle: String,
    showTmdbUrl: String,
    fallbackPosterUrl: String,
    watchedUrls: Set<String>,
    progressByUrl: Map<String, Float>,
    streams: List<StreamSource>,
    selectedStreamIndex: Int,
    selectedTvSource: TvSourceProvider,
    showProviderSwitcher: Boolean,
    showTechnicalDetails: Boolean,
    primaryTabFocusRequester: FocusRequester,
    onSelectTab: (QuickDrawerTab) -> Unit,
    onClose: () -> Unit,
    onFocusEpisode: (Episode) -> Unit,
    onSelectEpisode: (Episode) -> Unit,
    onSelectStream: (Int, StreamSource) -> Unit,
    onSelectProvider: (TvSourceProvider) -> Unit,
    modifier: Modifier = Modifier
) {
    val episodeStripState = rememberLazyListState()
    val hasEpisodes = episodes.isNotEmpty()
    val effectiveTab = if (activeTab == QuickDrawerTab.EPISODES && !hasEpisodes) QuickDrawerTab.SOURCES else activeTab

    Surface(
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = Color(0xEB090B14),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = modifier.fillMaxWidth().navigationBarsPadding().testTag("player_quick_drawer")
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (hasEpisodes) {
                        val selected = effectiveTab == QuickDrawerTab.EPISODES
                        DrawerTabChip("Episodes (${episodes.size})", selected, onClose, { onSelectTab(QuickDrawerTab.EPISODES) }, Modifier.focusRequester(primaryTabFocusRequester).testTag("quick_drawer_tab_episodes"))
                    }
                    val sourcesSelected = effectiveTab == QuickDrawerTab.SOURCES
                    DrawerTabChip(
                        "Sources & Quality (${streams.size})",
                        sourcesSelected,
                        onClose,
                        { onSelectTab(QuickDrawerTab.SOURCES) },
                        Modifier.then(if (!hasEpisodes) Modifier.focusRequester(primaryTabFocusRequester) else Modifier).testTag("quick_drawer_tab_sources")
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = JuicyGlassSurface,
                    border = BorderStroke(1.dp, JuicyGlassBorder),
                    modifier = Modifier
                        .onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown && it.key == Key.DirectionUp) { onClose(); true } else false }
                        .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                        .clickable(onClick = onClose)
                        .testTag("quick_drawer_close_button")
                ) {
                    Text("▲ Hide", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f), modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp))
                }
            }

            if (effectiveTab == QuickDrawerTab.EPISODES && hasEpisodes) {
                LazyRow(state = episodeStripState, horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
                    itemsIndexed(episodes, key = { idx, ep -> "drawer_ep_${ep.url}#$idx" }) { idx, ep ->
                        DrawerEpisodeCard(
                            ep = ep,
                            idx = idx,
                            isPlaying = ep.url == currentEpisodeUrl,
                            isWatched = watchedUrls.contains(ep.url),
                            progress = progressByUrl[ep.url] ?: 0f,
                            showTitle = showTitle,
                            showTmdbUrl = showTmdbUrl,
                            fallbackPosterUrl = fallbackPosterUrl,
                            listState = episodeStripState,
                            onFocus = { onFocusEpisode(ep) },
                            onClick = { onSelectEpisode(ep) }
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (showProviderSwitcher) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Provider", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.65f))
                            TvSourceProvider.entries.forEach { provider ->
                                val isActiveProvider = provider == selectedTvSource
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isActiveProvider) LiveEmerald.copy(alpha = 0.24f) else JuicyGlassSurface,
                                    border = BorderStroke(1.dp, if (isActiveProvider) LiveEmerald else JuicyGlassBorder),
                                    modifier = Modifier.tvFocusGlow(shape = RoundedCornerShape(999.dp)).clickable { onSelectProvider(provider) }.testTag("quick_drawer_provider_${provider.id}")
                                ) {
                                    Text(provider.shortLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (isActiveProvider) FontWeight.Bold else FontWeight.Medium), color = Color.White, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                }
                            }
                        }
                    }
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().heightIn(max = 175.dp)) {
                        itemsIndexed(streams, key = { idx, src -> "drawer_src_${src.url}#$idx" }) { idx, source ->
                            StreamSourceRow(
                                source = source,
                                index = idx,
                                showTechnicalDetails = showTechnicalDetails,
                                isSelected = idx == selectedStreamIndex,
                                onClick = { onSelectStream(idx, source) },
                                modifier = Modifier.testTag("quick_drawer_stream_$idx")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerTabChip(label: String, selected: Boolean, onClose: () -> Unit, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (selected) Color.White else JuicyGlassSurface,
        border = BorderStroke(1.dp, if (selected) Color.White else JuicyGlassBorder),
        modifier = modifier
            .onPreviewKeyEvent { if (it.type == KeyEventType.KeyDown && it.key == Key.DirectionUp) { onClose(); true } else false }
            .tvFocusGlow(shape = RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold), color = if (selected) Color.Black else Color.White, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
    }
}

@Composable
private fun DrawerEpisodeCard(
    ep: Episode,
    idx: Int,
    isPlaying: Boolean,
    isWatched: Boolean,
    progress: Float,
    showTitle: String,
    showTmdbUrl: String,
    fallbackPosterUrl: String,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onFocus: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = if (isPlaying) Color(0xFF1A1F33) else Color(0xFF10131F)),
        border = BorderStroke(if (isPlaying) 1.5.dp else 1.dp, if (isPlaying) LiveEmerald else JuicyGlassBorder),
        modifier = Modifier
            .width(204.dp)
            .tvRailCenterOnFocus(listState = listState, index = idx, onFocused = onFocus)
            .tvFocusGlow(shape = RoundedCornerShape(12.dp), focusedScale = 1.04f)
            .clickable(onClick = onClick)
            .testTag("quick_drawer_episode_$idx")
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color(0xFF0A0C14))) {
                RasagullaThumbnail(
                    primaryUrl = ep.thumbnailUrl,
                    title = ep.showTitle.ifBlank { showTitle },
                    modifier = Modifier.fillMaxSize(),
                    channel = ep.channelBadge,
                    tmdbArtworkUrl = showTmdbUrl,
                    fallbackPosterUrl = fallbackPosterUrl,
                    episodeDateBadge = ep.dateLabel,
                    contentDescription = ep.title
                )
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f)))))
                if (isPlaying) {
                    Surface(shape = RoundedCornerShape(999.dp), color = LiveEmerald, modifier = Modifier.align(Alignment.TopStart).padding(7.dp)) {
                        Text("PLAYING", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.Black, modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp))
                    }
                } else if (isWatched) {
                    Surface(shape = RoundedCornerShape(999.dp), color = Color.Black.copy(alpha = 0.72f), modifier = Modifier.align(Alignment.TopStart).padding(7.dp)) {
                        WatchedEmeraldDot(modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp))
                    }
                }
                if (ep.dateLabel.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(6.dp), color = Color.Black.copy(alpha = 0.75f), modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)) {
                        Text(ep.dateLabel, style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                if (progress > 0.02f) {
                    LinearProgressIndicator(progress = { progress }, color = if (isPlaying) LiveEmerald else MaterialTheme.colorScheme.primary, trackColor = Color.White.copy(alpha = 0.22f), modifier = Modifier.fillMaxWidth().height(3.dp).align(Alignment.BottomCenter))
                }
            }
            Text(ep.title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Medium), color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp))
        }
    }
}
