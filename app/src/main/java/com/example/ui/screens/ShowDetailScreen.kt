package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.Episode
import com.example.ui.components.EpisodeSkeletonRow
import com.example.ui.components.LivePulseBadge
import com.example.ui.components.QualityBadge
import com.example.ui.components.RasagullaThumbnail
import com.example.ui.components.WatchedEmeraldDot
import com.example.ui.components.tvFocusGlow
import com.example.ui.theme.JuicyGlassBorder
import com.example.ui.theme.JuicyGlassSurface
import com.example.viewmodel.RasagullaViewModel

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
    val watchedUrls by viewModel.watchedEpisodeUrls.collectAsStateWithLifecycle()
    val emptySeasonIds by viewModel.emptySeasonIds.collectAsStateWithLifecycle()
    val tmdbArtworkMap by viewModel.tmdbArtworkByShow.collectAsStateWithLifecycle()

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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("show_detail_screen"),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 10.5f)
            ) {
                RasagullaThumbnail(
                    primaryUrl = currentShow.posterUrl,
                    tmdbArtworkUrl = showTmdbUrl,
                    title = currentShow.title,
                    channel = currentShow.channel,
                    showEditorialTitle = false,
                    onRequestTmdb = { viewModel.requestTmdbArtworkForShow(currentShow.title) },
                    contentDescription = currentShow.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.55f),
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
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("detail_back_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = Color.White,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = { viewModel.refreshCurrentShow() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("detail_refresh_button")
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.Black.copy(alpha = 0.55f)
                        ) {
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
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = currentShow.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val firstEpisode = episodes.firstOrNull()
                Button(
                    onClick = { firstEpisode?.let(onPlayEpisode) },
                    enabled = firstEpisode != null,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_play_latest_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (currentShow.isLive) stringResource(R.string.watch_live_now) else "Play Latest",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = { viewModel.toggleWatchlist(currentShow) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (isSaved) MaterialTheme.colorScheme.secondary else JuicyGlassBorder
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("detail_watchlist_button")
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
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

        if (currentShow.seasons.isNotEmpty() && !currentShow.isCustom) {
            item {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(currentShow.seasons, key = { it.id }) { season ->
                        val selected = season.id == selectedSeason?.id
                        val isEmptySeason = emptySeasonIds.contains(season.id)
                        FilterChip(
                            selected = selected,
                            enabled = !isEmptySeason,
                            onClick = { viewModel.selectSeason(season) },
                            label = {
                                Text(
                                    text = if (isEmptySeason) "${season.label} (Empty)" else season.label,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                                containerColor = JuicyGlassSurface,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.section_episodes),
                    style = MaterialTheme.typography.titleLarge,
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
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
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
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Button(
                        onClick = { viewModel.refreshCurrentShow() },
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
            items(episodes, key = { it.url }) { episode ->
                EpisodeListRow(
                    episode = episode,
                    showChannel = currentShow.channel,
                    tmdbBackdropUrl = showTmdbUrl,
                    fallbackPosterUrl = currentShow.posterUrl,
                    onRequestTmdb = { viewModel.requestTmdbArtworkForShow(currentShow.title) },
                    isWatched = watchedUrls.contains(episode.url),
                    onClick = { onPlayEpisode(episode) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            if (!nextPageUrl.isNullOrBlank()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.loadOlderEpisodes() },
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("episode_row_${episode.id}")
            .tvFocusGlow(shape = MaterialTheme.shapes.medium, focusedScale = 1.015f)
            .focusable()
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
                    text = if (episode.channelBadge.isNotBlank()) "${episode.channelBadge} • JW / Plyr Auto-Failover" else "Tap to stream HD",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
