package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnimeCategory
import com.example.data.AnimeSeries
import com.example.data.LibraryEntry
import com.example.data.LibraryStatus
import com.example.data.WatchHistoryEntry
import com.example.ui.components.AnimeloopBrandMark
import com.example.ui.components.AnimeArtwork
import com.example.ui.components.AnimePosterCard
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.CloudErrorBanner
import com.example.ui.components.GenreTagPill
import com.example.ui.components.InlineLoadingBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LoopGold
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopOrangeBright
import com.example.ui.theme.LoopPurple
import com.example.ui.theme.LoopSurfaceRaised
import com.example.ui.theme.LoopTextSecondary
import com.example.ui.theme.LoopVoid
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun HomeScreen(
    catalog: List<AnimeSeries>,
    categories: List<AnimeCategory>,
    library: List<LibraryEntry>,
    history: List<WatchHistoryEntry>,
    onAnimeClick: (AnimeSeries) -> Unit,
    onWatchNow: (AnimeSeries) -> Unit,
    onToggleWatchlist: (AnimeSeries) -> Unit,
    onResumeHistory: (WatchHistoryEntry) -> Unit,
    onGenreClick: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenExplore: () -> Unit,
    isLoading: Boolean = false,
    mutatingAnimeIds: Set<String> = emptySet(),
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    onDismissError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val featured = remember(catalog) {
        catalog.filter { it.featured }.ifEmpty { catalog.take(3) }
    }
    val trending = remember(catalog) { catalog.sortedBy { if (it.trendingRank == 0L) 999L else it.trendingRank } }
    val popular = remember(catalog) { catalog.sortedByDescending { it.popularityScore } }
    val recentlyAdded = remember(catalog) {
        catalog.sortedWith(
            compareByDescending<AnimeSeries> { it.createdAt?.seconds ?: 0L }
                .thenByDescending { it.releaseYear }
        )
    }
    val mostWatched = remember(catalog) { catalog.sortedByDescending { it.watchCount } }
    val recommended = remember(catalog) { catalog.sortedByDescending { it.rating } }
    val upcoming = remember(catalog) { catalog.filter { it.status.equals("Upcoming", true) } }

    val pagerState = rememberPagerState(pageCount = { featured.size.coerceAtLeast(1) })
    LaunchedEffect(featured.size) {
        if (featured.size > 1) {
            while (true) {
                delay(5500L)
                val next = (pagerState.currentPage + 1) % featured.size
                pagerState.animateScrollToPage(next)
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(LoopVoid),
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(26.dp)
    ) {
        // Featured Carousel Banner + Floating Top Bar
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val item = featured[page]
                    val inLibrary = library.any { it.animeId == item.id }
                    FeaturedHeroCard(
                        anime = item,
                        inLibrary = inLibrary,
                        isUpdatingWatchlist = item.id in mutatingAnimeIds,
                        onPlay = { onWatchNow(item) },
                        onDetails = { onAnimeClick(item) },
                        onToggleList = { onToggleWatchlist(item) }
                    )
                }

                // Floating Brand Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimeloopBrandMark(markSize = 28.dp)
                    Surface(
                        color = LoopVoid.copy(alpha = 0.58f),
                        shape = CircleShape,
                        modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                    ) {
                        IconButton(
                            onClick = onOpenSearch,
                            modifier = Modifier.testTag("home_search_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search anime",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Carousel indicator dots
                if (featured.size > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        repeat(featured.size) { index ->
                            val selected = pagerState.currentPage == index
                            Box(
                                modifier = Modifier
                                    .height(5.dp)
                                    .width(if (selected) 22.dp else 7.dp)
                                    .clip(RoundedCornerShape(100.dp))
                                    .background(if (selected) LoopOrange else Color.White.copy(alpha = 0.35f))
                            )
                        }
                    }
                }
            }
        }

        if (isLoading) {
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

        // Continue Watching (real Firestore watch history)
        if (history.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(
                        title = "Continue Watching",
                        subtitle = "Pick up right where you left off"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(history.take(8), key = { it.episodeId }) { entry ->
                            val progress = if (entry.durationMs > 0L) {
                                entry.positionMs.toFloat() / entry.durationMs.toFloat()
                            } else 0.25f
                            ContinueWatchingCard(
                                animeTitle = entry.animeTitle,
                                episodeLabel = "S${entry.seasonNumber} E${entry.episodeNumber} • ${entry.episodeTitle}",
                                thumbnailKey = entry.thumbnailKey,
                                progress = progress,
                                onClick = { onResumeHistory(entry) }
                            )
                        }
                    }
                }
            }
        }

        // Quick Genre Chips
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Browse Genres",
                    actionLabel = "All 12",
                    onActionClick = onOpenExplore
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(categories, key = { it.id }) { cat ->
                        GenreTagPill(
                            label = cat.name,
                            selected = false,
                            accent = parseHexColor(cat.accentHex),
                            onClick = { onGenreClick(cat.name) }
                        )
                    }
                }
            }
        }

        // Trending Anime
        item {
            HorizontalAnimeRow(
                title = "Trending Now",
                subtitle = "Ranked by weekly loop momentum",
                items = trending,
                showRank = true,
                onAnimeClick = onAnimeClick
            )
        }

        // Popular Anime
        item {
            HorizontalAnimeRow(
                title = "Popular Hits",
                subtitle = "Community favorites across all genres",
                items = popular,
                onAnimeClick = onAnimeClick
            )
        }

        // Most Watched
        item {
            HorizontalAnimeRow(
                title = "Most Watched",
                subtitle = "All-time stream leaders",
                items = mostWatched,
                onAnimeClick = onAnimeClick
            )
        }

        // Recently Added
        item {
            HorizontalAnimeRow(
                title = "Recently Added",
                subtitle = "Freshly premiered series",
                items = recentlyAdded,
                badgeProvider = { if (it.releaseYear >= 2026L) "NEW" else null },
                onAnimeClick = onAnimeClick
            )
        }

        // Recommended For You
        item {
            HorizontalAnimeRow(
                title = "Recommended For You",
                subtitle = "Highest-rated picks tailored to your taste",
                items = recommended,
                onAnimeClick = onAnimeClick
            )
        }

        // Upcoming Releases
        if (upcoming.isNotEmpty()) {
            item {
                HorizontalAnimeRow(
                    title = "Upcoming Releases",
                    subtitle = "Add to Plan to Watch for premiere day",
                    items = upcoming,
                    badgeProvider = { "UPCOMING" },
                    onAnimeClick = onAnimeClick
                )
            }
        }
    }
}

@Composable
private fun FeaturedHeroCard(
    anime: AnimeSeries,
    inLibrary: Boolean,
    isUpdatingWatchlist: Boolean,
    onPlay: () -> Unit,
    onDetails: () -> Unit,
    onToggleList: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.84f)
            .clickable(onClick = onDetails)
    ) {
        AnimeArtwork(
            drawableKey = anime.bannerKey,
            remoteUrl = anime.bannerUrl ?: anime.posterUrl,
            contentDescription = anime.titleEn,
            modifier = Modifier.fillMaxSize()
        )
        // Top & bottom cinema vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to LoopVoid.copy(alpha = 0.72f),
                        0.28f to Color.Transparent,
                        0.55f to LoopVoid.copy(alpha = 0.45f),
                        1f to LoopVoid
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = LoopOrange,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "FEATURED",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Surface(
                    color = LoopPurple.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = anime.status.uppercase(Locale.ROOT),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Star, contentDescription = null, tint = LoopGold, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f", anime.rating),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
            Text(
                text = anime.titleEn,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${anime.genres.take(3).joinToString(" • ")}  •  ${anime.releaseYear}  •  ${anime.totalEpisodes} Ep",
                style = MaterialTheme.typography.bodySmall,
                color = LoopTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = anime.synopsis,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.78f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPlay,
                    colors = ButtonDefaults.buttonColors(containerColor = LoopOrange, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("hero_watch_now_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Watch Now", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = onToggleList,
                    enabled = !isUpdatingWatchlist,
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = LoopSurfaceRaised.copy(alpha = 0.65f),
                        contentColor = if (inLibrary) LoopOrangeBright else Color.White
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("hero_watchlist_button")
                ) {
                    if (isUpdatingWatchlist) {
                        CircularProgressIndicator(
                            color = LoopOrange,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (inLibrary) Icons.Rounded.BookmarkAdded else Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (inLibrary) "In List" else "Watchlist",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun HorizontalAnimeRow(
    title: String,
    subtitle: String? = null,
    items: List<AnimeSeries>,
    showRank: Boolean = false,
    badgeProvider: ((AnimeSeries) -> String?)? = null,
    onAnimeClick: (AnimeSeries) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionHeader(title = title, subtitle = subtitle)
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(items, key = { _, anime -> "${title}_${anime.id}" }) { idx, anime ->
                AnimePosterCard(
                    anime = anime,
                    onClick = { onAnimeClick(anime) },
                    rankNumber = if (showRank) idx + 1 else null,
                    badgeText = badgeProvider?.invoke(anime)
                )
            }
        }
    }
}
