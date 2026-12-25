package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnimeCategory
import com.example.data.AnimeSeries
import com.example.data.SearchHistoryEntry
import com.example.ui.SearchSortOption
import com.example.ui.components.AnimeArtwork
import com.example.ui.components.CloudErrorBanner
import com.example.ui.components.GenreTagPill
import com.example.ui.components.InlineLoadingBar
import com.example.ui.theme.LoopGold
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopPurple
import com.example.ui.theme.LoopSurface
import com.example.ui.theme.LoopSurfaceRaised
import com.example.ui.theme.LoopTextMuted
import com.example.ui.theme.LoopTextSecondary
import com.example.ui.theme.LoopVoid
import java.util.Locale

@Composable
fun SearchScreen(
    query: String,
    selectedGenre: String?,
    selectedYear: Long?,
    sortOption: SearchSortOption,
    results: List<AnimeSeries>,
    allAnime: List<AnimeSeries>,
    categories: List<AnimeCategory>,
    history: List<SearchHistoryEntry>,
    onQueryChange: (String) -> Unit,
    onCommitSearch: (String) -> Unit,
    onDeleteHistory: (String) -> Unit,
    onGenreChange: (String?) -> Unit,
    onYearChange: (Long?) -> Unit,
    onSortChange: (SearchSortOption) -> Unit,
    onResetFilters: () -> Unit,
    onAnimeClick: (AnimeSeries) -> Unit,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    onDismissError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val hasActiveFilters = query.isNotBlank() ||
        selectedGenre != null ||
        selectedYear != null ||
        sortOption != SearchSortOption.POPULARITY
    val focusManager = LocalFocusManager.current
    val years = remember(allAnime) {
        allAnime.map { it.releaseYear }.distinct().sortedDescending()
    }
    val suggestions = remember(query, allAnime) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else buildList {
            allAnime.forEach { a ->
                if (a.titleEn.lowercase().contains(q)) add(a.titleEn)
                a.characters.filter { it.lowercase().contains(q) }.forEach { add(it) }
                a.genres.filter { it.lowercase().contains(q) }.forEach { add(it) }
            }
        }.distinct().take(5)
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
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Search", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = {
                        Text(
                            "Search titles, genres, characters, or year...",
                            color = LoopTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = LoopOrange) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = LoopTextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        onCommitSearch(query)
                        focusManager.clearFocus()
                    }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = LoopSurfaceRaised,
                        unfocusedContainerColor = LoopSurface,
                        focusedBorderColor = LoopOrange,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.08f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = LoopOrange
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input")
                )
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

        // Live Typing Suggestions
        if (suggestions.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(LoopSurface)
                        .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
                ) {
                    suggestions.forEach { text ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onQueryChange(text)
                                    onCommitSearch(text)
                                    focusManager.clearFocus()
                                }
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = LoopTextMuted, modifier = Modifier.size(16.dp))
                                Text(text, style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Rounded.NorthWest, contentDescription = null, tint = LoopTextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        // Sort Chips
        item {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SearchSortOption.entries) { option ->
                    GenreTagPill(
                        label = option.label,
                        selected = sortOption == option,
                        accent = LoopOrange,
                        onClick = { onSortChange(option) }
                    )
                }
            }
        }

        // Genre & Year Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        GenreTagPill(
                            label = "Any Genre",
                            selected = selectedGenre == null,
                            accent = LoopPurple,
                            onClick = { onGenreChange(null) }
                        )
                    }
                    items(categories, key = { "sg_${it.id}" }) { cat ->
                        GenreTagPill(
                            label = cat.name,
                            selected = selectedGenre.equals(cat.name, true),
                            accent = LoopPurple,
                            onClick = { onGenreChange(if (selectedGenre.equals(cat.name, true)) null else cat.name) }
                        )
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        GenreTagPill(
                            label = "All Years",
                            selected = selectedYear == null,
                            accent = Color(0xFF38BDF8),
                            onClick = { onYearChange(null) }
                        )
                    }
                    items(years) { yr ->
                        GenreTagPill(
                            label = yr.toString(),
                            selected = selectedYear == yr,
                            accent = Color(0xFF38BDF8),
                            onClick = { onYearChange(if (selectedYear == yr) null else yr) }
                        )
                    }
                }
            }
        }

        // Recent Search History (from Firestore)
        if (query.isBlank() && history.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Recent Searches", style = MaterialTheme.typography.titleMedium, color = LoopTextSecondary)
                    history.forEach { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(LoopSurface)
                                .clickable { onQueryChange(entry.query) }
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = LoopTextMuted, modifier = Modifier.size(18.dp))
                                Text(entry.query, style = MaterialTheme.typography.bodyMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onDeleteHistory(entry.id) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Delete search", tint = LoopTextMuted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Results Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${results.size} result${if (results.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = LoopTextMuted
                )
                if (hasActiveFilters) {
                    Text(
                        text = "Reset Filters",
                        style = MaterialTheme.typography.labelLarge,
                        color = LoopOrange,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onResetFilters)
                            .padding(horizontal = 10.dp, vertical = 14.dp)
                            .testTag("search_reset_filters_button")
                    )
                }
            }
        }

        if (results.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = LoopTextMuted, modifier = Modifier.size(44.dp))
                    Text("No matching anime", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("Try another title, character name, genre, or year.", style = MaterialTheme.typography.bodySmall, color = LoopTextMuted)
                    if (hasActiveFilters) {
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = onResetFilters,
                            colors = ButtonDefaults.buttonColors(containerColor = LoopOrange, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("search_empty_reset_button")
                        ) {
                            Text("Reset Filters", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        } else {
            items(results, key = { "sr_${it.id}" }) { anime ->
                SearchResultRow(
                    anime = anime,
                    onClick = {
                        if (query.isNotBlank()) onCommitSearch(query)
                        onAnimeClick(anime)
                    },
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .testTag("search_result_${anime.id}")
                )
            }
        }
    }
}

@Composable
private fun SearchResultRow(
    anime: AnimeSeries,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = LoopSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimeArtwork(
                drawableKey = anime.posterKey,
                remoteUrl = anime.posterUrl,
                contentDescription = anime.titleEn,
                modifier = Modifier
                    .width(72.dp)
                    .height(98.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = anime.titleEn,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = anime.titleJp,
                    style = MaterialTheme.typography.bodySmall,
                    color = LoopTextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = LoopGold, modifier = Modifier.size(14.dp))
                        Text(String.format(Locale.US, "%.1f", anime.rating), style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                    Text("${anime.releaseYear}", style = MaterialTheme.typography.labelSmall, color = LoopTextSecondary)
                    Text("${anime.totalEpisodes} EP", style = MaterialTheme.typography.labelSmall, color = LoopOrange)
                }
                Text(
                    text = anime.genres.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = LoopPurple,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (anime.characters.isNotEmpty()) {
                    Text(
                        text = "Cast: ${anime.characters.take(2).joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = LoopTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
