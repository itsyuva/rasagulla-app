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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.CustomLibraryShow
import com.example.model.Episode
import com.example.model.WatchHistoryItem
import com.example.model.WatchlistItem
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.HoldQuickPlayController
import com.example.ui.components.HoldQuickPlayRingOverlay
import com.example.ui.components.QualityBadge
import com.example.ui.components.RasagullaThumbnail
import com.example.ui.components.holdQuickPlayGesture
import com.example.ui.components.rememberHoldQuickPlayController
import com.example.ui.components.tvFocusGlow
import com.example.ui.theme.JuicyGlassBorder
import com.example.ui.theme.JuicyGlassSurface
import com.example.ui.theme.RasagullaIcons
import com.example.viewmodel.RasagullaViewModel

@Composable
fun LibraryScreen(
    viewModel: RasagullaViewModel,
    onResumeHistory: (WatchHistoryItem) -> Unit,
    onOpenWatchlistItem: (WatchlistItem) -> Unit,
    onOpenCustomShow: (String) -> Unit,
    onPlayEpisode: (Episode) -> Unit,
    modifier: Modifier = Modifier
) {
    val customLibrary by viewModel.customLibrary.collectAsStateWithLifecycle()
    val isSyncingAll by viewModel.isSyncingAllCustom.collectAsStateWithLifecycle()
    val syncingIds by viewModel.syncingCustomIds.collectAsStateWithLifecycle()
    val watchHistory by viewModel.watchHistory.collectAsStateWithLifecycle()
    val watchlist by viewModel.watchlist.collectAsStateWithLifecycle()
    val hasCompletedHoldOk by viewModel.hasCompletedHoldOk.collectAsStateWithLifecycle()
    val tmdbArtworkMap by viewModel.tmdbArtworkByShow.collectAsStateWithLifecycle()

    val holdController = rememberHoldQuickPlayController()
    var renamingShow by remember { mutableStateOf<CustomLibraryShow?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    val addLinksFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(60L)
        runCatching { addLinksFocusRequester.requestFocus() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("library_screen")
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header + Action Row (+ Add Show Links & Sync All)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.tab_library),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { viewModel.openAddLinksDialog() },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .focusRequester(addLinksFocusRequester)
                                .tvFocusGlow(shape = RoundedCornerShape(14.dp))
                                .testTag("library_add_links_button")
                        ) {
                            Icon(RasagullaIcons.AddLink, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.add_show_links))
                        }

                        if (customLibrary.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { viewModel.syncAllCustomShows() },
                                enabled = !isSyncingAll,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, JuicyGlassBorder),
                                modifier = Modifier
                                    .height(48.dp)
                                    .tvFocusGlow(shape = RoundedCornerShape(14.dp))
                                    .testTag("library_sync_all_button")
                            ) {
                                Icon(
                                    RasagullaIcons.Sync,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isSyncingAll) "Syncing..." else stringResource(R.string.sync_all),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            // SEPARATE CUSTOM LIBRARY SECTION
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.section_custom_library),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    QualityBadge(text = "${customLibrary.size} SHOWS", accent = true)
                }
            }

            if (customLibrary.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = JuicyGlassSurface,
                        border = BorderStroke(1.dp, JuicyGlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Extract any TamilDhool or compatible show URL",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Tap + Add Show Links to build your own separate Custom Library with automatic cover art, channel badges, pagination, and Hold-OK Quick-Play.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(customLibrary, key = { idx, customShow -> "${customShow.id}#$idx" }) { _, customShow ->
                    val tmdbKey = viewModel.tmdbCacheKey(customShow.title)
                    val tmdbArt = tmdbArtworkMap[tmdbKey]
                    val tmdbUrl = tmdbArt?.backdropUrl ?: tmdbArt?.posterUrl ?: ""
                    CustomLibraryShowRow(
                        customShow = customShow,
                        isSyncing = syncingIds.contains(customShow.id),
                        showHoldHint = !hasCompletedHoldOk,
                        tmdbArtworkUrl = tmdbUrl,
                        onRequestTmdb = { viewModel.requestTmdbArtworkForShow(customShow.title) },
                        holdController = holdController,
                        onOpen = { onOpenCustomShow(customShow.id) },
                        onQuickPlay = {
                            viewModel.markHoldOkCompleted()
                            viewModel.quickPlayCustomShow(
                                customShow = customShow,
                                onPlayEpisode = onPlayEpisode,
                                onFallbackOpen = { onOpenCustomShow(customShow.id) }
                            )
                        },
                        onRename = {
                            renamingShow = customShow
                            renameDraft = customShow.title
                        },
                        onRefresh = { viewModel.refreshCustomShow(customShow.id) },
                        onDelete = { viewModel.deleteCustomShow(customShow.id) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }

            // Continue Watching
            if (watchHistory.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = stringResource(R.string.section_continue_watching),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(watchHistory, key = { idx, item -> "${item.episodeUrl}#$idx" }) { _, item ->
                                val showName = item.showTitle.ifBlank { item.title }
                                val tmdbKey = viewModel.tmdbCacheKey(showName)
                                val tmdbArt = tmdbArtworkMap[tmdbKey]
                                val tmdbUrl = tmdbArt?.backdropUrl ?: tmdbArt?.posterUrl ?: ""
                                ContinueWatchingCard(
                                    item = item,
                                    onResume = { onResumeHistory(item) },
                                    onRemove = { viewModel.removeHistoryItem(item.episodeUrl) },
                                    tmdbArtworkUrl = tmdbUrl,
                                    onRequestTmdb = { viewModel.requestTmdbArtworkForShow(showName) }
                                )
                            }
                        }
                    }
                }
            }

            // My Saved List
            if (watchlist.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.section_watchlist),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
                itemsIndexed(watchlist, key = { idx, item -> "${item.id}#$idx" }) { _, item ->
                    val tmdbKey = viewModel.tmdbCacheKey(item.title)
                    val tmdbArt = tmdbArtworkMap[tmdbKey]
                    val tmdbUrl = tmdbArt?.backdropUrl ?: tmdbArt?.posterUrl ?: ""
                    WatchlistRow(
                        item = item,
                        tmdbArtworkUrl = tmdbUrl,
                        onRequestTmdb = { viewModel.requestTmdbArtworkForShow(item.title) },
                        onClick = { onOpenWatchlistItem(item) },
                        onRemove = { viewModel.removeFromWatchlist(item.id) },
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            }
        }

        HoldQuickPlayRingOverlay(
            controller = holdController,
            modifier = Modifier.align(Alignment.Center)
        )

        val targetRename = renamingShow
        if (targetRename != null) {
            val renameInputFocus = remember(targetRename.id) { FocusRequester() }
            LaunchedEffect(targetRename.id) {
                kotlinx.coroutines.delay(60L)
                runCatching { renameInputFocus.requestFocus() }
            }
            AlertDialog(
                onDismissRequest = { renamingShow = null },
                containerColor = Color(0xF50B0C14),
                modifier = Modifier.onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type == KeyEventType.KeyDown && keyEvent.key == Key.Escape) {
                        renamingShow = null
                        true
                    } else false
                },
                title = {
                    Text(
                        text = "Rename Custom Show",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                },
                text = {
                    OutlinedTextField(
                        value = renameDraft,
                        onValueChange = { renameDraft = it },
                        singleLine = true,
                        label = { Text("Show Title") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = JuicyGlassBorder,
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(renameInputFocus)
                            .tvFocusGlow(shape = RoundedCornerShape(12.dp), focusedScale = 1.01f, includeChildFocus = true)
                            .testTag("rename_custom_show_input")
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (renameDraft.isNotBlank()) {
                                viewModel.renameCustomShow(targetRename.id, renameDraft)
                            }
                            renamingShow = null
                        },
                        modifier = Modifier
                            .height(44.dp)
                            .tvFocusGlow(shape = RoundedCornerShape(12.dp))
                            .testTag("rename_custom_show_confirm")
                    ) {
                        Text("Save")
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { renamingShow = null },
                        modifier = Modifier
                            .height(44.dp)
                            .tvFocusGlow(shape = RoundedCornerShape(12.dp))
                    ) {
                        Text("Cancel", color = Color.White.copy(alpha = 0.8f))
                    }
                }
            )
        }
    }
}

@Composable
private fun CustomLibraryShowRow(
    customShow: CustomLibraryShow,
    isSyncing: Boolean,
    showHoldHint: Boolean,
    tmdbArtworkUrl: String,
    onRequestTmdb: () -> Unit,
    holdController: HoldQuickPlayController,
    onOpen: () -> Unit,
    onQuickPlay: () -> Unit,
    onRename: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("custom_show_${customShow.id}")
            .tvFocusGlow(shape = RoundedCornerShape(16.dp), focusedScale = 1.015f)
            .focusable()
            .holdQuickPlayGesture(
                controller = holdController,
                onShortClick = onOpen,
                onQuickPlay = onQuickPlay
            ),
        shape = RoundedCornerShape(16.dp),
        color = JuicyGlassSurface,
        border = BorderStroke(1.dp, JuicyGlassBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            RasagullaThumbnail(
                primaryUrl = customShow.coverArtwork,
                tmdbArtworkUrl = tmdbArtworkUrl,
                fallbackPosterUrl = customShow.episodes.firstOrNull()?.thumbnailUrl.orEmpty(),
                title = customShow.title,
                channel = customShow.channel,
                onRequestTmdb = onRequestTmdb,
                contentDescription = customShow.title,
                modifier = Modifier
                    .width(96.dp)
                    .aspectRatio(16f / 10f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.08f))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = customShow.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${customShow.channel} • ${customShow.episodes.size} episodes",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF38BDF8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isSyncing || showHoldHint) {
                    Text(
                        text = if (isSyncing) "Syncing latest episodes..." else "Hold OK 1.2s to Quick-Play",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }
            IconButton(
                onClick = onRename,
                modifier = Modifier
                    .size(48.dp)
                    .tvFocusGlow(shape = CircleShape, focusedScale = 1.08f)
                    .testTag("custom_rename_${customShow.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Rename custom show",
                    tint = Color(0xFF38BDF8)
                )
            }
            IconButton(
                onClick = onRefresh,
                enabled = !isSyncing,
                modifier = Modifier
                    .size(48.dp)
                    .tvFocusGlow(shape = CircleShape, focusedScale = 1.08f)
                    .testTag("custom_refresh_${customShow.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Refresh custom show",
                    tint = Color.White
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(48.dp)
                    .tvFocusGlow(shape = CircleShape, focusedScale = 1.08f)
                    .testTag("custom_delete_${customShow.id}")
            ) {
                Icon(
                    imageVector = RasagullaIcons.DeleteOutline,
                    contentDescription = "Delete custom show",
                    tint = Color(0xFFF87171)
                )
            }
        }
    }
}

@Composable
private fun WatchlistRow(
    item: WatchlistItem,
    tmdbArtworkUrl: String,
    onRequestTmdb: () -> Unit,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("watchlist_item_${item.id}")
            .tvFocusGlow(shape = MaterialTheme.shapes.medium, focusedScale = 1.015f)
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
            RasagullaThumbnail(
                primaryUrl = item.thumbnailUrl,
                tmdbArtworkUrl = tmdbArtworkUrl,
                title = item.title,
                channel = if (item.isMovie) "Tamil Cinema" else item.subtitle,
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
                    color = Color.White,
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
                QualityBadge(text = if (item.isMovie) "MOVIE" else "SHOW", accent = item.isMovie)
            }
            IconButton(
                onClick = onRemove,
                modifier = Modifier
                    .size(48.dp)
                    .tvFocusGlow(shape = CircleShape, focusedScale = 1.08f)
                    .testTag("remove_watchlist_${item.id}")
            ) {
                Icon(
                    imageVector = RasagullaIcons.BookmarkRemove,
                    contentDescription = "Remove from watchlist",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
