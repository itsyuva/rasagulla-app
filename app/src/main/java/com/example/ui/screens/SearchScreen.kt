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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.Episode
import com.example.model.Show
import com.example.ui.components.QualityBadge
import com.example.ui.components.RasagullaThumbnail
import com.example.ui.components.tvFocusGlow
import com.example.viewmodel.RasagullaViewModel

@Composable
fun SearchScreen(
    viewModel: RasagullaViewModel,
    onOpenShow: (Show) -> Unit,
    onPlayMovie: (Show) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    modifier: Modifier = Modifier
) {
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val episodeResults by viewModel.searchEpisodeResults.collectAsStateWithLifecycle()
    val allShows by viewModel.shows.collectAsStateWithLifecycle()
    val tmdbArtworkMap by viewModel.tmdbArtworkByShow.collectAsStateWithLifecycle()

    val searchInputFocusRequester = remember { FocusRequester() }
    val firstResultFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(60L)
        runCatching { searchInputFocusRequester.requestFocus() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .testTag("search_screen")
    ) {
        Text(
            text = stringResource(R.string.tab_search),
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
        )

        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.updateSearchQuery(it) },
            placeholder = {
                Text(
                    text = stringResource(R.string.search_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.updateSearchQuery("") },
                        modifier = Modifier
                            .size(48.dp)
                            .tvFocusGlow(shape = CircleShape, focusedScale = 1.08f)
                            .testTag("search_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.White,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .focusRequester(searchInputFocusRequester)
                .focusProperties { down = firstResultFocusRequester }
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.DirectionDown) {
                        runCatching { firstResultFocusRequester.requestFocus() }.isSuccess
                    } else false
                }
                .tvFocusGlow(shape = RoundedCornerShape(14.dp), focusedScale = 1.01f, includeChildFocus = true)
                .testTag("search_input")
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (query.isBlank()) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = "Popular Shows",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
                itemsIndexed(allShows, key = { idx, show -> "${show.id}#$idx" }) { idx, show ->
                    val tmdbKey = viewModel.tmdbCacheKey(show.title)
                    val tmdbUrl = tmdbArtworkMap[tmdbKey]?.let { it.backdropUrl ?: it.posterUrl }.orEmpty()
                    SearchResultRow(
                        item = show,
                        tmdbArtworkUrl = tmdbUrl,
                        onRequestTmdb = { viewModel.requestTmdbArtworkForShow(show.title) },
                        onClick = { onOpenShow(show) },
                        modifier = if (idx == 0) Modifier.focusRequester(firstResultFocusRequester) else Modifier
                    )
                }
            }
        } else if (results.isEmpty() && episodeResults.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "No matches for \"$query\"",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(R.string.search_empty_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (results.isNotEmpty()) {
                    item {
                        Text(
                            text = "Shows, Custom Library & Movies",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    itemsIndexed(results, key = { idx, item -> "${item.id}#$idx" }) { idx, item ->
                        val tmdbKey = viewModel.tmdbCacheKey(item.title)
                        val tmdbUrl = tmdbArtworkMap[tmdbKey]?.let { it.backdropUrl ?: it.posterUrl }.orEmpty()
                        SearchResultRow(
                            item = item,
                            tmdbArtworkUrl = tmdbUrl,
                            onRequestTmdb = { viewModel.requestTmdbArtworkForShow(item.title) },
                            onClick = {
                                if (item.isMovie) onPlayMovie(item) else onOpenShow(item)
                            },
                            modifier = if (idx == 0) Modifier.focusRequester(firstResultFocusRequester) else Modifier
                        )
                    }
                }
                if (episodeResults.isNotEmpty()) {
                    item {
                        Text(
                            text = "Matching Episodes",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    itemsIndexed(episodeResults, key = { idx, ep -> "${ep.url}#$idx" }) { idx, ep ->
                        val showName = ep.showTitle.ifBlank { ep.title }
                        val tmdbKey = viewModel.tmdbCacheKey(showName)
                        val tmdbUrl = tmdbArtworkMap[tmdbKey]?.let { it.backdropUrl ?: it.posterUrl }.orEmpty()
                        SearchEpisodeRow(
                            episode = ep,
                            tmdbArtworkUrl = tmdbUrl,
                            onRequestTmdb = { viewModel.requestTmdbArtworkForShow(showName) },
                            onClick = { onPlayEpisode(ep) },
                            modifier = if (results.isEmpty() && idx == 0) Modifier.focusRequester(firstResultFocusRequester) else Modifier
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    item: Show,
    tmdbArtworkUrl: String,
    onRequestTmdb: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("search_result_${item.id}")
            .tvFocusGlow(shape = MaterialTheme.shapes.medium, focusedScale = 1.015f)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RasagullaThumbnail(
                primaryUrl = item.posterUrl,
                tmdbArtworkUrl = tmdbArtworkUrl,
                title = item.title,
                channel = item.channel,
                onRequestTmdb = onRequestTmdb,
                contentDescription = item.title,
                modifier = Modifier
                    .width(96.dp)
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                QualityBadge(
                    text = if (item.isMovie) (item.qualityTag ?: "MOVIE") else if (item.isCustom) "CUSTOM" else item.channel,
                    accent = item.isMovie || item.isLive || item.isCustom
                )
            }
        }
    }
}

@Composable
private fun SearchEpisodeRow(
    episode: Episode,
    tmdbArtworkUrl: String,
    onRequestTmdb: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("search_episode_${episode.id}")
            .tvFocusGlow(shape = MaterialTheme.shapes.medium, focusedScale = 1.015f)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RasagullaThumbnail(
                primaryUrl = episode.thumbnailUrl,
                tmdbArtworkUrl = tmdbArtworkUrl,
                title = episode.showTitle.ifBlank { episode.title },
                channel = episode.channelBadge,
                episodeDateBadge = episode.dateLabel,
                onRequestTmdb = onRequestTmdb,
                contentDescription = episode.title,
                modifier = Modifier
                    .width(96.dp)
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = listOf(episode.showTitle, episode.dateLabel).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
