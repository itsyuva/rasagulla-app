package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import com.example.ui.theme.RasagullaIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.Episode
import com.example.model.Show
import com.example.model.ShowSeason
import com.example.model.TvSourceProvider
import com.example.ui.components.EpisodeSkeletonRow
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.QualityBadge
import com.example.ui.components.RasagullaThumbnail
import com.example.ui.components.WatchedEmeraldDot
import com.example.ui.components.tvFocusGlow
import com.example.ui.theme.JuicyGlassBorder
import com.example.ui.theme.JuicyGlassSurface
import com.example.ui.theme.LiveEmerald
import com.example.viewmodel.RasagullaViewModel
import kotlinx.coroutines.delay

@Composable
fun ShowDetailScreen(
    showId: String,
    viewModel: RasagullaViewModel,
    onBack: () -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(showId) {
        viewModel.openShow(showId)
    }

    val show by viewModel.selectedShow.collectAsStateWithLifecycle()
    val selectedSeason by viewModel.selectedSeason.collectAsStateWithLifecycle()
    val episodes by viewModel.episodes.collectAsStateWithLifecycle()
    val nextPageUrl by viewModel.nextPageUrl.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoadingEpisodes.collectAsStateWithLifecycle()
    val isLoadingOlder by viewModel.isLoadingOlderEpisodes.collectAsStateWithLifecycle()
    val error by viewModel.episodesError.collectAsStateWithLifecycle()
    val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val watchedUrls by viewModel.watchedEpisodeUrls.collectAsStateWithLifecycle()
    val emptySeasonIds by viewModel.emptySeasonIds.collectAsStateWithLifecycle()
    val tmdbArtworkMap by viewModel.tmdbArtworkByShow.collectAsStateWithLifecycle()
    val selectedTvSource by viewModel.selectedTvSource.collectAsStateWithLifecycle()

    val currentShow = show
    if (currentShow == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
        return
    }

    val isSaved = watchlist.any { it.id == currentShow.id }
    val showTmdbKey = viewModel.tmdbCacheKey(currentShow.title)
    val showTmdb = tmdbArtworkMap[showTmdbKey]
    val showTmdbUrl = showTmdb?.backdropUrl ?: showTmdb?.posterUrl ?: ""
    val progressByUrl = remember(watchHistory) {
        watchHistory.associate { h ->
            val ratio = if (h.durationMs > 0L) (h.positionMs.toFloat() / h.durationMs.toFloat()).coerceIn(0f, 1f) else 0f
            h.episodeUrl to ratio
        }
    }
    val resumeEpisode = remember(episodes, progressByUrl) {
        episodes.firstOrNull { ep ->
            val ratio = progressByUrl[ep.url] ?: 0f
            ratio in 0.03f..0.95f
        }
    }
    val primaryEpisode = resumeEpisode ?: episodes.firstOrNull()
    val primaryPlayLabel = when {
        currentShow.isLive -> stringResource(R.string.watch_live_now)
        resumeEpisode != null -> "Resume"
        else -> "Play Latest"
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.Escape) {
                    onBack()
                    true
                } else false
            }
            .testTag("show_detail_screen")
    ) {
        val isTvOrLandscape = maxWidth >= 700.dp || maxWidth > maxHeight

        if (isTvOrLandscape) {
            NetflixTvShowDetailLayout(
                currentShow = currentShow,
                showTmdbUrl = showTmdbUrl,
                selectedSeason = selectedSeason,
                selectedTvSource = selectedTvSource,
                episodes = episodes,
                nextPageUrl = nextPageUrl,
                isLoading = isLoading,
                isLoadingOlder = isLoadingOlder,
                error = error,
                isSaved = isSaved,
                primaryEpisode = primaryEpisode,
                primaryPlayLabel = primaryPlayLabel,
                watchedUrls = watchedUrls,
                progressByUrl = progressByUrl,
                emptySeasonIds = emptySeasonIds,
                onBack = onBack,
                onRefresh = { viewModel.refreshCurrentShow() },
                onToggleWatchlist = { viewModel.toggleWatchlist(currentShow) },
                onSelectSeason = { viewModel.selectSeason(it) },
                onSelectTvSource = { viewModel.selectTvSource(it) },
                onPlayEpisode = onPlayEpisode,
                onLoadOlder = { viewModel.loadOlderEpisodes() },
                onRequestTmdb = { viewModel.requestTmdbArtworkForShow(currentShow.title) }
            )
        } else {
            MobilePortraitShowDetailLayout(
                currentShow = currentShow,
                showTmdbUrl = showTmdbUrl,
                heroBannerHeight = (maxHeight * 0.31f).coerceIn(190.dp, 250.dp),
                selectedSeason = selectedSeason,
                selectedTvSource = selectedTvSource,
                episodes = episodes,
                nextPageUrl = nextPageUrl,
                isLoading = isLoading,
                isLoadingOlder = isLoadingOlder,
                error = error,
                isSaved = isSaved,
                primaryEpisode = primaryEpisode,
                primaryPlayLabel = primaryPlayLabel,
                watchedUrls = watchedUrls,
                progressByUrl = progressByUrl,
                emptySeasonIds = emptySeasonIds,
                onBack = onBack,
                onRefresh = { viewModel.refreshCurrentShow() },
                onToggleWatchlist = { viewModel.toggleWatchlist(currentShow) },
                onSelectSeason = { viewModel.selectSeason(it) },
                onSelectTvSource = { viewModel.selectTvSource(it) },
                onPlayEpisode = onPlayEpisode,
                onLoadOlder = { viewModel.loadOlderEpisodes() },
                onRequestTmdb = { viewModel.requestTmdbArtworkForShow(currentShow.title) }
            )
        }
    }
}

/**
 * Netflix TV Single-Viewport Show Detail (1920x1080 & Landscape):
 * - Zero full-screen poster bloat: upper-right ~65% backdrop with heavy OLED #000000 left & bottom vignettes.
 * - Upper-left info column (max 50% width): Back, channel/HD metadata, 2-line bold title, 2-line synopsis,
 *   high-contrast white Play Latest/Resume pill + Juicy Glass Watchlist + Refresh.
 * - Right-side vertical Season selector ("Season 04 — / Season 03 / ...").
 * - Lower ~45% viewport: immediately visible horizontal scrollable 16:9 Episode rail with deterministic focus.
 */
@Composable
private fun NetflixTvShowDetailLayout(
    currentShow: Show,
    showTmdbUrl: String,
    selectedSeason: ShowSeason?,
    selectedTvSource: TvSourceProvider,
    episodes: List<Episode>,
    nextPageUrl: String?,
    isLoading: Boolean,
    isLoadingOlder: Boolean,
    error: String?,
    isSaved: Boolean,
    primaryEpisode: Episode?,
    primaryPlayLabel: String,
    watchedUrls: Set<String>,
    progressByUrl: Map<String, Float>,
    emptySeasonIds: Set<String>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onSelectSeason: (ShowSeason) -> Unit,
    onSelectTvSource: (TvSourceProvider) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onLoadOlder: () -> Unit,
    onRequestTmdb: () -> Unit
) {
    val playFocusRequester = remember { FocusRequester() }
    val sourceSwitcherFocusRequester = remember { FocusRequester() }
    val episodeRailFocusRequester = remember { FocusRequester() }
    val seasonListFocusRequester = remember { FocusRequester() }
    val showSourceSwitcher = !currentShow.isCustom && !currentShow.isLive && !currentShow.isMovie
    val visibleSeasons = remember(currentShow.seasons, currentShow.isCustom) {
        if (!currentShow.isCustom && currentShow.seasons.isNotEmpty()) currentShow.seasons else emptyList()
    }

    LaunchedEffect(currentShow.id) {
        delay(60L)
        runCatching { playFocusRequester.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Upper-right ~65% soft backdrop with heavy left & bottom OLED #000000 vignettes
        Box(
            modifier = Modifier
                .fillMaxWidth(0.66f)
                .fillMaxHeight(0.74f)
                .align(Alignment.TopEnd)
        ) {
            RasagullaThumbnail(
                primaryUrl = currentShow.posterUrl,
                tmdbArtworkUrl = showTmdbUrl,
                title = currentShow.title,
                channel = currentShow.channel,
                showEditorialTitle = false,
                onRequestTmdb = onRequestTmdb,
                contentDescription = currentShow.title,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(0.84f)
            )
            // Heavy left vignette blending into solid #000000 behind text column
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color.Black,
                            0.24f to Color.Black.copy(alpha = 0.94f),
                            0.55f to Color.Black.copy(alpha = 0.45f),
                            1.0f to Color.Black.copy(alpha = 0.25f)
                        )
                    )
            )
            // Heavy bottom vignette melting seamlessly into #000000 behind episode rail
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.30f),
                            0.42f to Color.Transparent,
                            0.78f to Color.Black.copy(alpha = 0.86f),
                            1.0f to Color.Black
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 36.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // UPPER ~52%: Left Info Column + Right Vertical Netflix Season Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.54f),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.52f)
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Compact Top Meta Row: Back + Channel Badge + Quality + Episode Count
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = JuicyGlassSurface,
                            border = BorderStroke(1.dp, JuicyGlassBorder),
                            modifier = Modifier
                                .height(36.dp)
                                .focusProperties { down = playFocusRequester }
                                .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                .clickable(onClick = onBack)
                                .testTag("detail_back_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.back),
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Back",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                        }

                        if (currentShow.isLive) {
                            LivePulseBadge(label = currentShow.badge ?: "LIVE")
                        } else if (!currentShow.badge.isNullOrBlank()) {
                            QualityBadge(text = currentShow.badge, accent = true)
                        }
                        QualityBadge(text = currentShow.channel)
                        if (episodes.isNotEmpty()) {
                            Text(
                                text = "• ${episodes.size} Episodes",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }

                    // Bold Show Title (max 2 lines)
                    Text(
                        text = currentShow.title,
                        style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Black),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Concise 2-Line Synopsis
                    Text(
                        text = currentShow.subtitle.ifBlank {
                            "Stream full HD episodes of ${currentShow.title} from ${currentShow.channel} with instant season switching."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    // Action Pills: High-Contrast White Play Latest/Resume + Juicy Glass Watchlist + Refresh
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { primaryEpisode?.let(onPlayEpisode) },
                            enabled = primaryEpisode != null,
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black,
                                disabledContainerColor = Color.White.copy(alpha = 0.35f),
                                disabledContentColor = Color.Black.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .height(46.dp)
                                .focusRequester(playFocusRequester)
                                .focusProperties {
                                    down = if (showSourceSwitcher) sourceSwitcherFocusRequester else episodeRailFocusRequester
                                }
                                .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                .testTag("detail_play_latest_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = primaryPlayLabel,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSaved) Color.White.copy(alpha = 0.18f) else JuicyGlassSurface,
                            border = BorderStroke(
                                1.dp,
                                if (isSaved) Color.White.copy(alpha = 0.72f) else JuicyGlassBorder
                            ),
                            modifier = Modifier
                                .height(46.dp)
                                .focusProperties {
                                    down = if (showSourceSwitcher) sourceSwitcherFocusRequester else episodeRailFocusRequester
                                }
                                .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                .clickable(onClick = onToggleWatchlist)
                                .testTag("detail_watchlist_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (isSaved) RasagullaIcons.Bookmark else RasagullaIcons.BookmarkBorder,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (isSaved) stringResource(R.string.in_watchlist) else stringResource(R.string.add_watchlist),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = JuicyGlassSurface,
                            border = BorderStroke(1.dp, JuicyGlassBorder),
                            modifier = Modifier
                                .size(46.dp)
                                .focusProperties {
                                    down = if (showSourceSwitcher) sourceSwitcherFocusRequester else episodeRailFocusRequester
                                    if (visibleSeasons.isNotEmpty()) right = seasonListFocusRequester
                                }
                                .tvFocusGlow(shape = CircleShape)
                                .clickable(onClick = onRefresh)
                                .testTag("detail_refresh_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.refresh),
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // D-pad Focusable Multi-Source Switcher Pill (TamilDhool Primary | TamilSiragu | Backup)
                    if (showSourceSwitcher) {
                        TvSourceSwitcherPillBar(
                            selectedProvider = selectedTvSource,
                            onSelectProvider = onSelectTvSource,
                            focusRequester = sourceSwitcherFocusRequester,
                            upFocusRequester = playFocusRequester,
                            downFocusRequester = episodeRailFocusRequester
                        )
                    }
                }

                // Right-Side Netflix Vertical Season Selector ("Season 10 — / Season 9 / ...")
                if (visibleSeasons.isNotEmpty()) {
                    LazyColumn(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(top = 18.dp, bottom = 8.dp),
                        modifier = Modifier.width(190.dp)
                    ) {
                        itemsIndexed(visibleSeasons, key = { idx, s -> "${s.id}#$idx" }) { idx, season ->
                            val isSelected = season.id == selectedSeason?.id
                            val isEmptySeason = emptySeasonIds.contains(season.id)
                            val isLast = idx == visibleSeasons.lastIndex
                            val isFirst = idx == 0
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.Transparent,
                                modifier = Modifier
                                    .alpha(if (isEmptySeason) 0.32f else 1f)
                                    .then(if (isSelected || (selectedSeason == null && isFirst)) Modifier.focusRequester(seasonListFocusRequester) else Modifier)
                                    .focusProperties {
                                        left = playFocusRequester
                                        if (isLast) down = episodeRailFocusRequester
                                    }
                                    .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                    .then(
                                        if (!isEmptySeason) {
                                            Modifier.clickable { onSelectSeason(season) }
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .testTag("season_chip_${season.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = season.label,
                                        style = if (isSelected) {
                                            MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                        } else {
                                            MaterialTheme.typography.titleSmall
                                        },
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.45f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .width(20.dp)
                                                .height(2.5.dp)
                                                .background(Color.White, RoundedCornerShape(999.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // LOWER ~45%: Immediately Visible Horizontal Scrollable Episode Rail (Zero Vertical Bloat)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.46f),
                verticalArrangement = Arrangement.Bottom
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedSeason?.label ?: stringResource(R.string.section_episodes),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = if (isLoading) "Syncing..." else "${episodes.size} Available",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }

                when {
                    isLoading -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(5) {
                                Box(
                                    modifier = Modifier
                                        .width(228.dp)
                                        .height(176.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(JuicyGlassSurface)
                                )
                            }
                        }
                    }
                    !error.isNullOrBlank() -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(JuicyGlassSurface)
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = onRefresh,
                                modifier = Modifier
                                    .focusRequester(episodeRailFocusRequester)
                                    .focusProperties {
                                        up = if (showSourceSwitcher) sourceSwitcherFocusRequester else playFocusRequester
                                    }
                                    .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                                    .testTag("detail_retry_button")
                            ) {
                                Text(text = stringResource(R.string.retry))
                            }
                        }
                    }
                    episodes.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(JuicyGlassSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.no_episodes_found),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.65f)
                            )
                        }
                    }
                    else -> {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            itemsIndexed(episodes, key = { idx, ep -> "${ep.url}#$idx" }) { idx, episode ->
                                TvEpisodeRailCard(
                                    episode = episode,
                                    showChannel = currentShow.channel,
                                    tmdbBackdropUrl = showTmdbUrl,
                                    fallbackPosterUrl = currentShow.posterUrl,
                                    isWatched = watchedUrls.contains(episode.url),
                                    progressRatio = progressByUrl[episode.url] ?: 0f,
                                    onRequestTmdb = onRequestTmdb,
                                    onClick = { onPlayEpisode(episode) },
                                    modifier = Modifier
                                        .then(if (idx == 0) Modifier.focusRequester(episodeRailFocusRequester) else Modifier)
                                        .focusProperties {
                                            up = if (showSourceSwitcher) sourceSwitcherFocusRequester else playFocusRequester
                                        }
                                )
                            }

                            if (!nextPageUrl.isNullOrBlank()) {
                                item(key = "load_older_card") {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = JuicyGlassSurface,
                                        border = BorderStroke(1.dp, JuicyGlassBorder),
                                        modifier = Modifier
                                            .width(172.dp)
                                            .height(182.dp)
                                            .focusProperties {
                                                up = if (showSourceSwitcher) sourceSwitcherFocusRequester else playFocusRequester
                                            }
                                            .tvFocusGlow(shape = RoundedCornerShape(14.dp))
                                            .clickable(enabled = !isLoadingOlder, onClick = onLoadOlder)
                                            .testTag("load_older_episodes_button")
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            if (isLoadingOlder) {
                                                CircularProgressIndicator(
                                                    color = Color.White,
                                                    strokeWidth = 2.dp,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Rounded.Refresh,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = if (isLoadingOlder) "Loading..." else stringResource(R.string.load_older_episodes),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = Color.White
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
    }
}

@Composable
private fun TvEpisodeRailCard(
    episode: Episode,
    showChannel: String,
    tmdbBackdropUrl: String,
    fallbackPosterUrl: String,
    isWatched: Boolean,
    progressRatio: Float,
    onRequestTmdb: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .width(232.dp)
            .testTag("episode_row_${episode.id}")
            .tvFocusGlow(shape = RoundedCornerShape(14.dp), focusedScale = 1.05f)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = JuicyGlassSurface),
        border = BorderStroke(1.dp, JuicyGlassBorder)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color(0xFF0E111A))
            ) {
                RasagullaThumbnail(
                    primaryUrl = episode.thumbnailUrl,
                    tmdbArtworkUrl = tmdbBackdropUrl,
                    fallbackPosterUrl = fallbackPosterUrl,
                    title = episode.showTitle.ifBlank { episode.title },
                    channel = episode.channelBadge.ifBlank { showChannel },
                    episodeDateBadge = episode.dateLabel.ifBlank { if (episode.isLive) "LIVE" else "HD" },
                    onRequestTmdb = onRequestTmdb,
                    contentDescription = episode.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                            )
                        )
                )
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.64f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play episode",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                if (episode.isLive) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        LivePulseBadge(label = "LIVE")
                    }
                } else if (episode.dateLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = episode.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                if (progressRatio > 0.02f) {
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.22f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = episode.channelBadge.ifBlank { showChannel },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isWatched) {
                        WatchedEmeraldDot()
                    }
                }
            }
        }
    }
}

/**
 * Compact Mobile Portrait Show Detail:
 * - Compact hero banner capped at ~31vh (190..250dp) with bottom black fade.
 * - Immediately followed by Play Latest / Resume, Watchlist, Season pills, and 3-4 visible episodes above the fold.
 */
@Composable
private fun MobilePortraitShowDetailLayout(
    currentShow: Show,
    showTmdbUrl: String,
    heroBannerHeight: androidx.compose.ui.unit.Dp,
    selectedSeason: ShowSeason?,
    selectedTvSource: TvSourceProvider,
    episodes: List<Episode>,
    nextPageUrl: String?,
    isLoading: Boolean,
    isLoadingOlder: Boolean,
    error: String?,
    isSaved: Boolean,
    primaryEpisode: Episode?,
    primaryPlayLabel: String,
    watchedUrls: Set<String>,
    progressByUrl: Map<String, Float>,
    emptySeasonIds: Set<String>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onSelectSeason: (ShowSeason) -> Unit,
    onSelectTvSource: (TvSourceProvider) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    onLoadOlder: () -> Unit,
    onRequestTmdb: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(heroBannerHeight)
            ) {
                RasagullaThumbnail(
                    primaryUrl = currentShow.posterUrl,
                    tmdbArtworkUrl = showTmdbUrl,
                    title = currentShow.title,
                    channel = currentShow.channel,
                    showEditorialTitle = false,
                    onRequestTmdb = onRequestTmdb,
                    contentDescription = currentShow.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.48f),
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("detail_back_button")
                    ) {
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = Color.White,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("detail_refresh_button")
                    ) {
                        Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.55f)) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.refresh),
                                tint = Color.White,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (currentShow.isLive) {
                            LivePulseBadge(label = currentShow.badge ?: "LIVE")
                        } else if (!currentShow.badge.isNullOrBlank()) {
                            QualityBadge(text = currentShow.badge, accent = true)
                        }
                        QualityBadge(text = currentShow.channel)
                    }
                    Text(
                        text = currentShow.title,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { primaryEpisode?.let(onPlayEpisode) },
                    enabled = primaryEpisode != null,
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("detail_play_latest_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = primaryPlayLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }

                OutlinedButton(
                    onClick = onToggleWatchlist,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isSaved) MaterialTheme.colorScheme.secondary else JuicyGlassBorder
                    ),
                    modifier = Modifier
                        .height(46.dp)
                        .testTag("detail_watchlist_button")
                ) {
                    Icon(
                        imageVector = if (isSaved) RasagullaIcons.Bookmark else RasagullaIcons.BookmarkBorder,
                        contentDescription = null,
                        tint = if (isSaved) MaterialTheme.colorScheme.secondary else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isSaved) stringResource(R.string.in_watchlist) else stringResource(R.string.add_watchlist),
                        color = if (isSaved) MaterialTheme.colorScheme.secondary else Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        if (!currentShow.isCustom && !currentShow.isLive && !currentShow.isMovie) {
            item {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    TvSourceSwitcherPillBar(
                        selectedProvider = selectedTvSource,
                        onSelectProvider = onSelectTvSource
                    )
                }
            }
        }

        if (currentShow.seasons.isNotEmpty() && !currentShow.isCustom) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(currentShow.seasons, key = { idx, s -> "${s.id}#$idx" }) { _, season ->
                        val selected = season.id == selectedSeason?.id
                        val isEmptySeason = emptySeasonIds.contains(season.id)
                        FilterChip(
                            selected = selected,
                            enabled = !isEmptySeason,
                            onClick = { onSelectSeason(season) },
                            label = {
                                Text(
                                    text = if (isEmptySeason) "${season.label} (Empty)" else season.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Color.White,
                                selectedLabelColor = Color.Black,
                                containerColor = JuicyGlassSurface,
                                labelColor = Color.White.copy(alpha = 0.8f),
                                disabledContainerColor = Color.White.copy(alpha = 0.04f),
                                disabledLabelColor = Color.White.copy(alpha = 0.34f)
                            ),
                            modifier = Modifier
                                .alpha(if (isEmptySeason) 0.48f else 1f)
                                .testTag("season_chip_${season.id}")
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.section_episodes),
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                if (episodes.isNotEmpty()) {
                    Text(
                        text = "${episodes.size} available",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (isLoading) {
            items(5) {
                EpisodeSkeletonRow(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                )
            }
        } else if (!error.isNullOrBlank()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("detail_retry_button")
                    ) {
                        Text(text = stringResource(R.string.retry))
                    }
                }
            }
        } else if (episodes.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.no_episodes_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            itemsIndexed(episodes, key = { idx, ep -> "${ep.url}#$idx" }) { _, episode ->
                EpisodeListRow(
                    episode = episode,
                    showChannel = currentShow.channel,
                    tmdbBackdropUrl = showTmdbUrl,
                    fallbackPosterUrl = currentShow.posterUrl,
                    onRequestTmdb = onRequestTmdb,
                    isWatched = watchedUrls.contains(episode.url),
                    progressRatio = progressByUrl[episode.url] ?: 0f,
                    onClick = { onPlayEpisode(episode) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                )
            }

            if (!nextPageUrl.isNullOrBlank()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        OutlinedButton(
                            onClick = onLoadOlder,
                            enabled = !isLoadingOlder,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, JuicyGlassBorder),
                            modifier = Modifier.testTag("load_older_episodes_button")
                        ) {
                            if (isLoadingOlder) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                            }
                            Text(
                                text = if (isLoadingOlder) "Loading..." else stringResource(R.string.load_older_episodes),
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeListRow(
    episode: Episode,
    showChannel: String,
    tmdbBackdropUrl: String,
    fallbackPosterUrl: String,
    onRequestTmdb: () -> Unit,
    isWatched: Boolean,
    progressRatio: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("episode_row_${episode.id}")
            .tvFocusGlow(shape = MaterialTheme.shapes.medium, focusedScale = 1.02f)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = JuicyGlassSurface),
        border = BorderStroke(1.dp, JuicyGlassBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(124.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                RasagullaThumbnail(
                    primaryUrl = episode.thumbnailUrl,
                    tmdbArtworkUrl = tmdbBackdropUrl,
                    fallbackPosterUrl = fallbackPosterUrl,
                    title = episode.showTitle.ifBlank { episode.title },
                    channel = episode.channelBadge.ifBlank { showChannel },
                    episodeDateBadge = episode.dateLabel.ifBlank { if (episode.isLive) "LIVE" else "HD" },
                    onRequestTmdb = onRequestTmdb,
                    contentDescription = episode.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play episode",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (progressRatio > 0.02f) {
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.22f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .align(Alignment.BottomCenter)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (episode.isLive) {
                        LivePulseBadge(label = "LIVE")
                    } else if (episode.dateLabel.isNotBlank()) {
                        Text(
                            text = episode.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (isWatched) {
                        WatchedEmeraldDot()
                    }
                }
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (episode.channelBadge.isNotBlank()) "${episode.channelBadge} • 1080p HD" else "Tap to stream HD",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun TvSourceSwitcherPillBar(
    selectedProvider: TvSourceProvider,
    onSelectProvider: (TvSourceProvider) -> Unit,
    focusRequester: FocusRequester? = null,
    upFocusRequester: FocusRequester? = null,
    downFocusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = JuicyGlassSurface,
        border = BorderStroke(1.dp, JuicyGlassBorder),
        modifier = modifier.testTag("detail_source_switcher_bar")
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvSourceProvider.entries.forEach { provider ->
                val isSelected = provider == selectedProvider
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) LiveEmerald.copy(alpha = 0.28f) else Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) LiveEmerald.copy(alpha = 0.72f) else Color.Transparent
                    ),
                    modifier = Modifier
                        .height(36.dp)
                        .then(
                            if (isSelected && focusRequester != null) {
                                Modifier.focusRequester(focusRequester)
                            } else {
                                Modifier
                            }
                        )
                        .focusProperties {
                            if (upFocusRequester != null) up = upFocusRequester
                            if (downFocusRequester != null) down = downFocusRequester
                        }
                        .tvFocusGlow(shape = RoundedCornerShape(999.dp))
                        .clickable { onSelectProvider(provider) }
                        .testTag("detail_source_${provider.id}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = provider.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
