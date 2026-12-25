package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnimeSeries
import com.example.data.Episode
import com.example.data.LibraryEntry
import com.example.data.LibraryStatus
import com.example.data.WatchHistoryEntry
import com.example.ui.components.AnimeArtwork
import com.example.ui.components.CloudErrorBanner
import com.example.ui.components.InlineLoadingBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.formatDuration
import com.example.ui.theme.LoopEmerald
import com.example.ui.theme.LoopGold
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopOrangeBright
import com.example.ui.theme.LoopPurple
import com.example.ui.theme.LoopRose
import com.example.ui.theme.LoopSurface
import com.example.ui.theme.LoopSurfaceRaised
import com.example.ui.theme.LoopTextMuted
import com.example.ui.theme.LoopTextSecondary
import com.example.ui.theme.LoopVoid
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimeDetailsScreen(
    anime: AnimeSeries,
    episodes: List<Episode>,
    libraryEntry: LibraryEntry?,
    watchHistory: List<WatchHistoryEntry>,
    onBack: () -> Unit,
    onWatchEpisode: (Episode) -> Unit,
    onSetLibraryStatus: (LibraryStatus) -> Unit,
    onRemoveFromLibrary: () -> Unit,
    onToggleFavorite: () -> Unit,
    onGenreClick: (String) -> Unit,
    isEpisodesLoading: Boolean = false,
    isUpdatingWatchlist: Boolean = false,
    errorMessage: String? = null,
    onRetryEpisodes: () -> Unit = {},
    onDismissError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }
    var showStatusMenu by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(LoopVoid)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Banner + Overlapping Poster
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                AnimeArtwork(
                    drawableKey = anime.bannerKey,
                    remoteUrl = anime.bannerUrl ?: anime.posterUrl,
                    contentDescription = anime.titleEn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp)
                        .background(
                            Brush.verticalGradient(
                                0f to LoopVoid.copy(alpha = 0.5f),
                                0.5f to LoopVoid.copy(alpha = 0.3f),
                                1f to LoopVoid
                            )
                        )
                )
                // Top Back + Favorite Buttons
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(color = LoopVoid.copy(alpha = 0.65f), shape = CircleShape) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("details_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    }
                    Surface(color = LoopVoid.copy(alpha = 0.65f), shape = CircleShape) {
                        IconButton(onClick = onToggleFavorite, modifier = Modifier.testTag("details_favorite_button")) {
                            Icon(
                                imageVector = if (libraryEntry?.favorite == true) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Toggle favourite",
                                tint = if (libraryEntry?.favorite == true) LoopRose else Color.White
                            )
                        }
                    }
                }

                // Poster + Primary Metadata
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 156.dp, start = 16.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    AnimeArtwork(
                        drawableKey = anime.posterKey,
                        remoteUrl = anime.posterUrl,
                        contentDescription = "${anime.titleEn} poster",
                        modifier = Modifier
                            .width(118.dp)
                            .aspectRatio(3f / 4f)
                            .clip(RoundedCornerShape(16.dp))
                            .border(2.dp, LoopOrange.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            color = if (anime.status == "Upcoming") LoopPurple else LoopOrange,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = anime.status.uppercase(Locale.ROOT),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = anime.titleEn,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = anime.titleJp,
                            style = MaterialTheme.typography.bodySmall,
                            color = LoopTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = LoopGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = String.format(Locale.US, "%.1f", anime.rating),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
                            }
                            Text("${anime.releaseYear}", style = MaterialTheme.typography.labelMedium, color = LoopTextSecondary)
                            Text("S${anime.seasonsCount}", style = MaterialTheme.typography.labelMedium, color = LoopPurple)
                        }
                    }
                }
            }
        }

        // Action Buttons Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { episodes.firstOrNull()?.let(onWatchEpisode) },
                    enabled = episodes.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = LoopOrange, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(52.dp)
                        .testTag("details_watch_now_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Watch Now", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }

                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { showStatusMenu = true },
                        enabled = !isUpdatingWatchlist,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, LoopPurple.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = LoopSurfaceRaised,
                            contentColor = if (libraryEntry != null) LoopOrangeBright else Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("details_watchlist_button")
                    ) {
                        if (isUpdatingWatchlist) {
                            CircularProgressIndicator(
                                color = LoopOrange,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = if (libraryEntry != null) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = libraryEntry?.let { LibraryStatus.fromWire(it.status).label } ?: "Watchlist",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(
                        expanded = showStatusMenu,
                        onDismissRequest = { showStatusMenu = false },
                        modifier = Modifier.background(LoopSurfaceRaised)
                    ) {
                        val currentStatus = libraryEntry?.let { LibraryStatus.fromWire(it.status) }
                        LibraryStatus.entries.forEach { st ->
                            val selected = currentStatus == st
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = st.label,
                                        color = if (selected) LoopOrangeBright else Color.White,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = if (selected) {
                                    {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = "Selected",
                                            tint = LoopOrangeBright,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    showStatusMenu = false
                                    onSetLibraryStatus(st)
                                },
                                modifier = Modifier.testTag("details_status_${st.wireValue.lowercase()}")
                            )
                        }
                        if (libraryEntry != null) {
                            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                            DropdownMenuItem(
                                text = {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = null,
                                            tint = LoopRose,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text("Remove from Watchlist", color = LoopRose)
                                    }
                                },
                                onClick = {
                                    showStatusMenu = false
                                    onRemoveFromLibrary()
                                },
                                modifier = Modifier.testTag("details_remove_watchlist_button")
                            )
                        }
                    }
                }
            }
        }

        if (errorMessage != null) {
            item {
                CloudErrorBanner(
                    message = errorMessage,
                    onRetry = onRetryEpisodes,
                    onDismiss = onDismissError,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Key Specs Grid
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                InfoStatBox("Studio", anime.studio, Modifier.weight(1.4f))
                InfoStatBox("Episodes", "${anime.totalEpisodes}", Modifier.weight(0.8f))
                InfoStatBox("Seasons", "${anime.seasonsCount}", Modifier.weight(0.8f))
            }
        }

        // Storyline & Genres
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Storyline", style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text(
                    text = anime.synopsis,
                    style = MaterialTheme.typography.bodyLarge,
                    color = LoopTextSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    anime.genres.forEach { genre ->
                        Surface(
                            onClick = { onGenreClick(genre) },
                            color = LoopPurple.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(100.dp),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(1.dp, LoopPurple.copy(alpha = 0.45f), RoundedCornerShape(100.dp))
                                .testTag("details_genre_${genre.lowercase(Locale.ROOT).replace(" ", "_")}")
                        ) {
                            Text(
                                text = genre,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
                if (anime.characters.isNotEmpty()) {
                    Text("Characters", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        anime.characters.forEach { ch ->
                            Surface(color = LoopSurface, shape = RoundedCornerShape(10.dp)) {
                                Text(
                                    text = ch,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LoopTextSecondary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Licensed Stream Disclosure
        item {
            Surface(
                color = LoopSurface,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .border(1.dp, LoopOrange.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            ) {
                Text(
                    text = "Streaming Preview: Episodes play authorized open-licensed Blender Foundation streams hosted over HTTPS.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LoopTextSecondary,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        // Episodes List
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(
                    title = "Episodes (${episodes.size})",
                    subtitle = if (isEpisodesLoading) "Checking cloud episode list..." else "Season 1 • Tap any episode to stream"
                )
                if (isEpisodesLoading) {
                    InlineLoadingBar(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }

        items(episodes, key = { it.id }) { ep ->
            val hist = watchHistory.firstOrNull { it.episodeId == ep.id }
            val progress = if (hist != null && hist.durationMs > 0L) {
                (hist.positionMs.toFloat() / hist.durationMs.toFloat()).coerceIn(0f, 1f)
            } else 0f
            EpisodeListRow(
                episode = ep,
                progress = progress,
                completed = hist?.completed == true,
                onClick = { onWatchEpisode(ep) },
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("details_episode_${ep.episodeNumber}")
            )
        }
    }
}

@Composable
private fun InfoStatBox(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = LoopSurface,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier.border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(12.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label.uppercase(Locale.ROOT), style = MaterialTheme.typography.labelSmall, color = LoopTextMuted)
            Spacer(Modifier.height(3.dp))
            Text(value, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun EpisodeListRow(
    episode: Episode,
    progress: Float,
    completed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = LoopSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(126.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(10.dp))
            ) {
                AnimeArtwork(
                    drawableKey = episode.thumbnailKey,
                    remoteUrl = episode.thumbnailUrl,
                    contentDescription = episode.title,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LoopVoid.copy(alpha = 0.28f))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(LoopOrange.copy(alpha = 0.9f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = Color.White, modifier = Modifier.size(22.dp))
                }
                if (progress > 0f) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(Color.White.copy(alpha = 0.2f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress)
                                .height(3.dp)
                                .background(LoopOrange)
                        )
                    }
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "EP ${episode.episodeNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LoopOrangeBright
                    )
                    Text(
                        text = formatDuration(episode.durationSeconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = LoopTextMuted
                    )
                    if (completed) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Completed", tint = LoopEmerald, modifier = Modifier.size(14.dp))
                    }
                }
                Text(
                    text = episode.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = episode.synopsis,
                    style = MaterialTheme.typography.bodySmall,
                    color = LoopTextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
