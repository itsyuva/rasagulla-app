package com.example.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.ui.graphics.graphicsLayer
import com.example.ui.theme.RasagullaIcons
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.model.CatchUpEpisodeItem
import com.example.model.PlaybackUxHelpers
import com.example.model.Show
import com.example.model.StreamSource
import com.example.model.WatchHistoryItem
import com.example.ui.theme.JuicyGlassBorder
import com.example.ui.theme.JuicyGlassSurface
import com.example.ui.theme.LiveEmerald

/**
 * Tactile micro-haptic helper safe on both Android phones (10ms switch, 25ms clapperboard snap)
 * and Android TV devices without a hardware vibrator.
 */
@Suppress("DEPRECATION")
fun performRasagullaHaptic(context: Context, durationMs: Long) {
    runCatching {
        val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        if (vibrator?.hasVibrator() == true) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
                )
            } else {
                vibrator.vibrate(durationMs)
            }
        }
    }
}

/**
 * Netflix / Apple TV-style unmistakable D-pad white-glow focus ring, smooth lift,
 * and automatic BringIntoView scrolling so focused elements are never clipped on TV.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.tvFocusGlow(
    shape: Shape = RoundedCornerShape(16.dp),
    focusedScale: Float = 1.05f,
    includeChildFocus: Boolean = false
): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val coroutineScope = rememberCoroutineScope()
    val scaleState = animateFloatAsState(
        targetValue = if (focused) focusedScale else 1f,
        animationSpec = tween(durationMillis = 150),
        label = "tv_focus_scale"
    )
    this
        .bringIntoViewRequester(bringIntoViewRequester)
        .zIndex(if (focused) 20f else 0f)
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
        .onFocusChanged { focusState ->
            val nowFocused = if (includeChildFocus) focusState.hasFocus else focusState.isFocused
            focused = nowFocused
            if (nowFocused) {
                coroutineScope.launch {
                    try {
                        bringIntoViewRequester.bringIntoView()
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (_: Throwable) {
                        // Ignore detached-node bringIntoView calls
                    }
                }
            }
        }
        .then(
            if (focused) {
                Modifier
                    .shadow(
                        elevation = 16.dp,
                        shape = shape,
                        ambientColor = Color.White.copy(alpha = 0.34f),
                        spotColor = Color.White.copy(alpha = 0.40f)
                    )
                    .border(2.5.dp, Color.White.copy(alpha = 0.96f), shape)
            } else {
                Modifier
            }
        )
}

/**
 * Smoothly centers the focused card inside a horizontal TV LazyRow rail so users
 * always see both preceding and upcoming cards instead of hugging the screen edge.
 */
fun Modifier.tvRailCenterOnFocus(
    listState: LazyListState,
    index: Int,
    onFocused: (() -> Unit)? = null
): Modifier = composed {
    val coroutineScope = rememberCoroutineScope()
    this.onFocusChanged { focusState ->
        if (focusState.hasFocus) {
            onFocused?.invoke()
            coroutineScope.launch {
                val layoutInfo = listState.layoutInfo
                val viewportWidth = layoutInfo.viewportEndOffset - layoutInfo.viewportStartOffset
                if (viewportWidth > 0) {
                    val itemWidth = layoutInfo.visibleItemsInfo
                        .firstOrNull { it.index == index }
                        ?.size
                        ?: layoutInfo.visibleItemsInfo.firstOrNull()?.size
                        ?: (viewportWidth / 4)
                    val centeredOffset = -((viewportWidth - itemWidth) / 2).coerceAtLeast(0)
                    runCatching {
                        listState.animateScrollToItem(index = index, scrollOffset = centeredOffset)
                    }
                }
            }
        }
    }
}

/**
 * 3-Tier Resilient Thumbnail Waterfall (ZERO standing character sprites on cards):
 * Tier 1: primaryUrl (valid scraped show/episode/movie thumbnail)
 * Tier 2: tmdbArtworkUrl (TMDB v3 backdrop/poster) or fallbackPosterUrl (parent show backdrop)
 * Tier 3: Apple TV Editorial Fallback Card (channel-tinted mesh gradient + frosted sheen + tight-tracked title)
 * Optional episodeDateBadge renders a dark vignette + crisp glass date badge when an episode falls back.
 */
@Composable
fun RasagullaThumbnail(
    primaryUrl: String,
    title: String,
    modifier: Modifier = Modifier,
    channel: String = "",
    tmdbArtworkUrl: String = "",
    fallbackPosterUrl: String = "",
    episodeDateBadge: String = "",
    showEditorialTitle: Boolean = true,
    onRequestTmdb: (() -> Unit)? = null,
    contentDescription: String? = title
) {
    val cleanPrimary = primaryUrl.trim()
    val cleanTmdb = tmdbArtworkUrl.trim()
    val cleanFallback = fallbackPosterUrl.trim()

    val candidates = remember(cleanPrimary, cleanTmdb, cleanFallback) {
        buildList {
            if (cleanPrimary.isNotBlank()) add(cleanPrimary to false)
            if (cleanTmdb.isNotBlank() && cleanTmdb != cleanPrimary) add(cleanTmdb to true)
            if (cleanFallback.isNotBlank() && cleanFallback != cleanPrimary && cleanFallback != cleanTmdb) {
                add(cleanFallback to true)
            }
        }
    }

    var attemptIdx by remember(cleanPrimary, cleanTmdb, cleanFallback) { mutableIntStateOf(0) }
    val activePair = candidates.getOrNull(attemptIdx)
    val isUsingFallbackArtwork = activePair == null || activePair.second

    LaunchedEffect(cleanPrimary, cleanTmdb, attemptIdx, title) {
        if (onRequestTmdb != null && cleanTmdb.isBlank() && (cleanPrimary.isBlank() || attemptIdx > 0)) {
            onRequestTmdb()
        }
    }

    Box(modifier = modifier) {
        if (activePair == null) {
            AppleTvEditorialCard(
                title = title,
                channel = channel,
                showTitle = showEditorialTitle,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val useTopCrop = cleanTmdb.isNotBlank() && activePair.first == cleanTmdb
            SubcomposeAsyncImage(
                model = activePair.first,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                alignment = if (useTopCrop) Alignment.TopCenter else Alignment.Center,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    AppleTvEditorialCard(
                        title = title,
                        channel = channel,
                        showTitle = showEditorialTitle,
                        modifier = Modifier.fillMaxSize()
                    )
                },
                error = {
                    LaunchedEffect(attemptIdx, activePair.first) {
                        if (cleanTmdb.isBlank()) {
                            onRequestTmdb?.invoke()
                        }
                        if (attemptIdx < candidates.size) {
                            attemptIdx += 1
                        }
                    }
                    AppleTvEditorialCard(
                        title = title,
                        channel = channel,
                        showTitle = showEditorialTitle,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            )
        }

        // Episode fallback treatment: subtle dark vignette + crisp episode date/number glass badge
        if (isUsingFallbackArtwork && episodeDateBadge.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.68f)
                            )
                        )
                    )
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xBF0B0D16),
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.24f)),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
            ) {
                Text(
                    text = episodeDateBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color.White.copy(alpha = 0.94f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

/**
 * Tier 3 Apple TV Editorial Fallback:
 * Channel-tinted dark mesh gradient + diagonal frosted glass sheen + bold tight-tracked SF Pro/Inter show name.
 */
@Composable
fun AppleTvEditorialCard(
    title: String,
    channel: String,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true
) {
    val lower = channel.lowercase()
    val palette = remember(lower) {
        when {
            lower.contains("vijay") -> Triple(Color(0xFF101638), Color(0xFF232C6E), Color(0xFF7A5312))
            lower.contains("zee") -> Triple(Color(0xFF2B0B1B), Color(0xFF561330), Color(0xFF34124D))
            lower.contains("sony") -> Triple(Color(0xFF091B3A), Color(0xFF0E3C7D), Color(0xFF0A4F7A))
            lower.contains("cinema") || lower.contains("movie") -> Triple(Color(0xFF261909), Color(0xFF593A0C), Color(0xFF0A3948))
            else -> Triple(Color(0xFF07241D), Color(0xFF0C483A), Color(0xFF0B324A))
        }
    }

    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    colors = listOf(palette.first, palette.second, Color(0xFF06070D)),
                    start = Offset(0f, 0f),
                    end = Offset(600f, 420f)
                )
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        palette.third.copy(alpha = 0.56f),
                        Color.Transparent
                    ),
                    center = Offset(420f, 60f),
                    radius = 480f
                )
            )
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.11f),
                        Color.White.copy(alpha = 0.03f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.42f)
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(520f, 380f)
                )
            ),
        contentAlignment = Alignment.CenterStart
    ) {
        if (showTitle) {
            Text(
                text = title.ifBlank { "Rasagulla HD" },
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 28.sp,
                    lineHeight = 31.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.03).sp
                ),
                color = Color.White.copy(alpha = 0.96f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Start,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 18.dp, top = 22.dp, bottom = 8.dp)
            )
        }
    }
}

/**
 * Smooth diagonal light-sweep shimmer brush for dark OLED skeleton cards.
 */
@Composable
fun rememberShimmerBrush(): Brush {
    val transition = rememberInfiniteTransition(label = "rasagulla_shimmer")
    val translateX by transition.animateFloat(
        initialValue = -320f,
        targetValue = 960f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_sweep_x"
    )
    return Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.05f),
            Color.White.copy(alpha = 0.16f),
            Color.White.copy(alpha = 0.05f)
        ),
        start = Offset(translateX, 0f),
        end = Offset(translateX + 260f, 180f)
    )
}

/**
 * Sweeping shimmer skeleton row matching EpisodeListRow while loading episodes on Mobile.
 */
@Composable
fun EpisodeSkeletonRow(modifier: Modifier = Modifier) {
    val shimmer = rememberShimmerBrush()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("episode_skeleton_row"),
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
                    .background(shimmer)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(86.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(shimmer)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmer)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.58f)
                        .height(11.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmer)
                )
            }
        }
    }
}

/**
 * Sweeping 16:9 shimmer placeholder matching TvEpisodeRailCard on Android TV ShowDetail.
 */
@Composable
fun TvEpisodeShimmerCard(modifier: Modifier = Modifier) {
    val shimmer = rememberShimmerBrush()
    Card(
        modifier = modifier
            .width(232.dp)
            .testTag("tv_episode_shimmer_card"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF101320)),
        border = BorderStroke(1.dp, JuicyGlassBorder)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(shimmer)
            )
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(74.dp)
                        .height(9.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(shimmer)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.86f)
                        .height(13.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmer)
                )
            }
        }
    }
}

/**
 * Sweeping 2:3 movie poster shimmer card for Home & MoviesScreen loading states.
 */
@Composable
fun MoviePosterShimmerCard(modifier: Modifier = Modifier) {
    val shimmer = rememberShimmerBrush()
    Card(
        modifier = modifier.testTag("movie_poster_shimmer_card"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .background(shimmer)
            )
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.82f)
                        .height(13.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmer)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(shimmer)
                )
            }
        }
    }
}

@Composable
fun NewEpisodeBadge(
    label: String = "NEW",
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = LiveEmerald.copy(alpha = 0.24f),
        border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.85f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            NewEpisodePulseDot(sizeDp = 6f)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
fun WatchedEmeraldDot(
    modifier: Modifier = Modifier,
    showLabel: Boolean = true
) {
    Row(
        modifier = modifier.testTag("watched_emerald_indicator"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(LiveEmerald)
        )
        if (showLabel) {
            Text(
                text = "Watched",
                style = MaterialTheme.typography.labelSmall,
                color = LiveEmerald
            )
        }
    }
}

@Composable
fun NewEpisodePulseDot(
    modifier: Modifier = Modifier,
    sizeDp: Float = 8f
) {
    val transition = rememberInfiniteTransition(label = "new_ep_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.42f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820),
            repeatMode = RepeatMode.Reverse
        ),
        label = "new_ep_alpha"
    )
    Box(
        modifier = modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(LiveEmerald.copy(alpha = alpha))
    )
}

@Composable
fun LivePulseBadge(
    label: String,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "live_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.primary
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = alpha))
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}

@Composable
fun QualityBadge(
    text: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = if (accent) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.92f)
        },
        border = BorderStroke(
            width = 0.8.dp,
            color = if (accent) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outline
            }
        )
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (accent) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

/**
 * Clean Apple TV Show Card:
 * Strictly ONE channel pill (top-left) and ONE show title (bottom-left).
 * Uses 3-Tier TMDB + Editorial Waterfall (zero standing character sprites on cards).
 */
@Composable
fun ShowCard(
    show: Show,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tmdbArtworkUrl: String = "",
    onRequestTmdb: (() -> Unit)? = null,
    enableOwnFocusAndClick: Boolean = true,
    hasNewEpisode: Boolean = false
) {
    Card(
        modifier = modifier
            .testTag("show_card_${show.id}")
            .then(
                if (enableOwnFocusAndClick) {
                    Modifier
                        .tvFocusGlow(shape = MaterialTheme.shapes.medium)
                        .clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0A0B12)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color(0xFF090A12))
        ) {
            val hasDirectOrTmdbArt = show.posterUrl.isNotBlank() || tmdbArtworkUrl.isNotBlank()
            RasagullaThumbnail(
                primaryUrl = show.posterUrl,
                tmdbArtworkUrl = tmdbArtworkUrl,
                title = show.title,
                channel = show.channel,
                showEditorialTitle = true,
                onRequestTmdb = onRequestTmdb,
                contentDescription = show.title,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.16f),
                                Color.Transparent,
                                Color.Black.copy(alpha = if (hasDirectOrTmdbArt) 0.82f else 0.45f)
                            )
                        )
                    )
            )
            // Strictly ONE channel pill (top-left)
            if (show.isLive) {
                LivePulseBadge(
                    label = show.badge ?: "LIVE",
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xB3090A12),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = show.channel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
            if (hasNewEpisode && !show.isLive) {
                NewEpisodeBadge(
                    label = "NEW",
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                )
            }
            // Show bottom-left title over loaded artwork; when editorial fallback is active, the large center-left title is already rendered cleanly
            if (hasDirectOrTmdbArt) {
                Text(
                    text = show.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.025).sp
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )
            }
        }
    }
}

@Composable
fun CatchUpEpisodeCard(
    item: CatchUpEpisodeItem,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    tmdbArtworkUrl: String = "",
    onRequestTmdb: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .width(244.dp)
            .testTag("catchup_card_${item.show.id}")
            .tvFocusGlow(shape = MaterialTheme.shapes.medium)
            .clickable(onClick = onPlay),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E101A)),
        border = BorderStroke(1.dp, LiveEmerald.copy(alpha = 0.42f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color(0xFF0A0B12))
            ) {
                RasagullaThumbnail(
                    primaryUrl = item.episode.thumbnailUrl,
                    tmdbArtworkUrl = tmdbArtworkUrl,
                    fallbackPosterUrl = item.show.posterUrl,
                    title = item.show.title,
                    channel = item.show.channel,
                    episodeDateBadge = item.episode.dateLabel,
                    showEditorialTitle = false,
                    onRequestTmdb = onRequestTmdb,
                    contentDescription = item.episode.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.32f),
                                    Color.Black.copy(alpha = 0.14f),
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
                NewEpisodeBadge(
                    label = item.reasonLabel,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                )
                if (item.episode.dateLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xB8090A12),
                        border = BorderStroke(0.7.dp, Color.White.copy(alpha = 0.22f)),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Text(
                            text = item.episode.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.92f),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play ${item.episode.title}",
                            tint = Color.Black,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.show.title,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = LiveEmerald,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.episode.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MoviePosterCard(
    movie: Show,
    isSaved: Boolean,
    onPlayClick: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .testTag("movie_card_${movie.id}")
            .tvFocusGlow(shape = MaterialTheme.shapes.medium)
            .clickable(onClick = onPlayClick),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                RasagullaThumbnail(
                    primaryUrl = movie.posterUrl,
                    title = movie.title,
                    channel = "Tamil Cinema",
                    contentDescription = movie.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.72f)
                                )
                            )
                        )
                )
                if (!movie.qualityTag.isNullOrBlank()) {
                    QualityBadge(
                        text = movie.qualityTag,
                        accent = true,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    )
                }
                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .size(48.dp)
                        .tvFocusGlow(shape = CircleShape, focusedScale = 1.08f)
                        .testTag("movie_save_${movie.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.55f)
                    ) {
                        Icon(
                            imageVector = if (isSaved) RasagullaIcons.Bookmark else RasagullaIcons.BookmarkBorder,
                            contentDescription = if (isSaved) "Remove from watchlist" else "Save to watchlist",
                            tint = if (isSaved) MaterialTheme.colorScheme.secondary else Color.White,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(18.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play ${movie.title}",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)) {
                Text(
                    text = movie.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = movie.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ContinueWatchingCard(
    item: WatchHistoryItem,
    onResume: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    tmdbArtworkUrl: String = "",
    onRequestTmdb: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .width(230.dp)
            .testTag("continue_card_${item.id}")
            .tvFocusGlow(shape = MaterialTheme.shapes.medium)
            .clickable(onClick = onResume),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                RasagullaThumbnail(
                    primaryUrl = item.thumbnailUrl,
                    tmdbArtworkUrl = tmdbArtworkUrl,
                    title = item.showTitle.ifBlank { item.title },
                    channel = item.showTitle,
                    showEditorialTitle = false,
                    onRequestTmdb = onRequestTmdb,
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                )
                if (item.isCompleted) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    ) {
                        WatchedEmeraldDot(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(48.dp)
                        .tvFocusGlow(shape = CircleShape, focusedScale = 1.08f)
                        .testTag("remove_history_${item.id}")
                ) {
                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.6f)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Remove from continue watching",
                            tint = Color.White,
                            modifier = Modifier
                                .padding(5.dp)
                                .size(15.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Resume ${item.title}",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { item.progressFraction.coerceAtLeast(0.05f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .align(Alignment.BottomCenter),
                    color = if (item.isCompleted) LiveEmerald else MaterialTheme.colorScheme.primary,
                    trackColor = Color.White.copy(alpha = 0.25f)
                )
            }
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.showTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun StreamSourceRow(
    source: StreamSource,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    showTechnicalDetails: Boolean = false
) {
    val displayTitle = if (showTechnicalDetails) {
        source.label
    } else {
        PlaybackUxHelpers.formatFriendlyStreamTitle(source, index)
    }
    val displaySubtitle = if (showTechnicalDetails) {
        val latency = PlaybackUxHelpers.extractLatencyMs(source)?.let { " • ${it}ms" }.orEmpty()
        if (source.isDirectVideo) "${source.engineLabel}$latency" else "External Browser Fallback"
    } else {
        PlaybackUxHelpers.formatFriendlyStreamSubtitle(source)
    }
    val badgeText = PlaybackUxHelpers.formatFriendlySpeedBadge(source)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .tvFocusGlow(shape = MaterialTheme.shapes.medium, focusedScale = 1.015f)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (source.isDirectVideo) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                } else {
                    MaterialTheme.colorScheme.secondaryContainer
                },
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (source.isDirectVideo) RasagullaIcons.LiveTv else RasagullaIcons.OpenInBrowser,
                        contentDescription = null,
                        tint = if (source.isDirectVideo) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.secondary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = displaySubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            QualityBadge(text = badgeText, accent = source.isDirectVideo)
        }
    }
}
