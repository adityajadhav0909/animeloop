package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnimeSeries
import com.example.data.LibraryEntry
import com.example.data.LibraryStatus
import com.example.ui.components.AnimeArtwork
import com.example.ui.components.CloudErrorBanner
import com.example.ui.components.GenreTagPill
import com.example.ui.components.InlineLoadingBar
import com.example.ui.components.LoadingStateCard
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopPurple
import com.example.ui.theme.LoopRose
import com.example.ui.theme.LoopSurface
import com.example.ui.theme.LoopSurfaceHighest
import com.example.ui.theme.LoopSurfaceRaised
import com.example.ui.theme.LoopTextMuted
import com.example.ui.theme.LoopTextSecondary
import com.example.ui.theme.LoopVoid

private enum class LibraryTab(val label: String) {
    WATCHING("Watching"),
    COMPLETED("Completed"),
    PLAN("Plan to Watch"),
    HOLD("On Hold"),
    DROPPED("Dropped"),
    FAVORITES("Favourites")
}

@Composable
fun LibraryScreen(
    library: List<LibraryEntry>,
    catalog: List<AnimeSeries>,
    onAnimeClick: (AnimeSeries) -> Unit,
    onChangeStatus: (AnimeSeries, LibraryStatus) -> Unit,
    onToggleFavorite: (AnimeSeries) -> Unit,
    onRemove: (String) -> Unit,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    onDismissError: () -> Unit = {},
    onBrowseAnime: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(LibraryTab.WATCHING) }

    val filtered = remember(library, activeTab) {
        when (activeTab) {
            LibraryTab.WATCHING -> library.filter { it.status == LibraryStatus.WATCHING.wireValue }
            LibraryTab.COMPLETED -> library.filter { it.status == LibraryStatus.COMPLETED.wireValue }
            LibraryTab.PLAN -> library.filter { it.status == LibraryStatus.PLAN_TO_WATCH.wireValue }
            LibraryTab.HOLD -> library.filter { it.status == LibraryStatus.ON_HOLD.wireValue }
            LibraryTab.DROPPED -> library.filter { it.status == LibraryStatus.DROPPED.wireValue }
            LibraryTab.FAVORITES -> library.filter { it.favorite }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(LoopVoid),
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Rounded.Bookmarks, contentDescription = null, tint = LoopOrange, modifier = Modifier.size(28.dp))
                    Text("My List", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${library.size} saved titles • Synced to your Google account",
                    style = MaterialTheme.typography.bodySmall,
                    color = LoopTextSecondary
                )
            }
        }

        if (isLoading && library.isNotEmpty()) {
            item {
                InlineLoadingBar(modifier = Modifier.padding(horizontal = 16.dp))
            }
        }

        if (errorMessage != null) {
            item {
                CloudErrorBanner(
                    message = errorMessage,
                    onRetry = onRetry,
                    onDismiss = onDismissError,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(LibraryTab.entries) { tab ->
                    val count = when (tab) {
                        LibraryTab.WATCHING -> library.count { it.status == LibraryStatus.WATCHING.wireValue }
                        LibraryTab.COMPLETED -> library.count { it.status == LibraryStatus.COMPLETED.wireValue }
                        LibraryTab.PLAN -> library.count { it.status == LibraryStatus.PLAN_TO_WATCH.wireValue }
                        LibraryTab.HOLD -> library.count { it.status == LibraryStatus.ON_HOLD.wireValue }
                        LibraryTab.DROPPED -> library.count { it.status == LibraryStatus.DROPPED.wireValue }
                        LibraryTab.FAVORITES -> library.count { it.favorite }
                    }
                    GenreTagPill(
                        label = if (count > 0) "${tab.label} ($count)" else tab.label,
                        selected = activeTab == tab,
                        accent = if (tab == LibraryTab.FAVORITES) LoopRose else LoopOrange,
                        onClick = { activeTab = tab },
                        modifier = Modifier.testTag("library_tab_${tab.name.lowercase()}")
                    )
                }
            }
        }

        if (isLoading && library.isEmpty()) {
            item {
                LoadingStateCard(
                    label = "Syncing your watchlist...",
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        } else if (filtered.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (activeTab == LibraryTab.FAVORITES) Icons.Rounded.FavoriteBorder else Icons.Rounded.Bookmarks,
                        contentDescription = null,
                        tint = LoopTextMuted,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "No anime in ${activeTab.label}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Open any series and tap Watchlist or the heart icon to organize your personal library.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LoopTextMuted
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onBrowseAnime,
                        colors = ButtonDefaults.buttonColors(containerColor = LoopOrange, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("library_browse_button")
                    ) {
                        Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Browse Anime", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        } else {
            items(filtered, key = { "${activeTab}_${it.animeId}" }) { entry ->
                val resolvedAnime = catalog.firstOrNull { it.id == entry.animeId } ?: AnimeSeries(
                    id = entry.animeId,
                    titleEn = entry.animeTitle,
                    titleJp = entry.animeTitle,
                    posterKey = entry.posterKey,
                    bannerKey = entry.posterKey,
                    posterUrl = entry.posterUrl,
                    genres = entry.genres,
                    totalEpisodes = entry.totalEpisodes
                )
                LibraryEntryCard(
                    entry = entry,
                    onClick = { onAnimeClick(resolvedAnime) },
                    onChangeStatus = { onChangeStatus(resolvedAnime, it) },
                    onToggleFavorite = { onToggleFavorite(resolvedAnime) },
                    onRemove = { onRemove(entry.animeId) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun LibraryEntryCard(
    entry: LibraryEntry,
    onClick: () -> Unit,
    onChangeStatus: (LibraryStatus) -> Unit,
    onToggleFavorite: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuOpen by remember { mutableStateOf(false) }
    val progress = if (entry.totalEpisodes > 0L) {
        (entry.episodesWatched.toFloat() / entry.totalEpisodes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        onClick = onClick,
        color = LoopSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
            .testTag("library_item_${entry.animeId}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AnimeArtwork(
                drawableKey = entry.posterKey,
                remoteUrl = entry.posterUrl,
                contentDescription = entry.animeTitle,
                modifier = Modifier
                    .width(70.dp)
                    .height(94.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = entry.animeTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.genres.take(2).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = LoopPurple,
                    maxLines = 1
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = LibraryStatus.fromWire(entry.status).label,
                        style = MaterialTheme.typography.labelSmall,
                        color = LoopOrange
                    )
                    Text(
                        text = "${entry.episodesWatched} / ${entry.totalEpisodes} EP",
                        style = MaterialTheme.typography.labelSmall,
                        color = LoopTextMuted
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = LoopOrange,
                    trackColor = LoopSurfaceHighest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(100.dp))
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (entry.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favourite",
                        tint = if (entry.favorite) LoopRose else LoopTextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.testTag("library_menu_${entry.animeId}")
                    ) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Move status", tint = LoopTextSecondary, modifier = Modifier.size(20.dp))
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        modifier = Modifier.background(LoopSurfaceRaised)
                    ) {
                        LibraryStatus.entries.forEach { st ->
                            DropdownMenuItem(
                                text = { Text("Move to ${st.label}", color = Color.White) },
                                onClick = {
                                    menuOpen = false
                                    onChangeStatus(st)
                                }
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = LoopRose, modifier = Modifier.size(18.dp))
                                    Text("Remove from List", color = LoopRose)
                                }
                            },
                            onClick = {
                                menuOpen = false
                                onRemove()
                            },
                            modifier = Modifier.testTag("library_remove_${entry.animeId}")
                        )
                    }
                }
            }
        }
    }
}
