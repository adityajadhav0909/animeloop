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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.components.AnimePosterCard
import com.example.ui.components.CloudErrorBanner
import com.example.ui.components.GenreTagPill
import com.example.ui.components.InlineLoadingBar
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopPurple
import com.example.ui.theme.LoopSurface
import com.example.ui.theme.LoopTextMuted
import com.example.ui.theme.LoopTextSecondary
import com.example.ui.theme.LoopVoid

@Composable
fun ExploreScreen(
    catalog: List<AnimeSeries>,
    categories: List<AnimeCategory>,
    selectedGenre: String?,
    onGenreSelect: (String?) -> Unit,
    onAnimeClick: (AnimeSeries) -> Unit,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    onDismissError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val filtered = remember(catalog, selectedGenre) {
        if (selectedGenre == null) catalog
        else catalog.filter { anime -> anime.genres.any { it.equals(selectedGenre, ignoreCase = true) } }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(LoopVoid),
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Explore, contentDescription = null, tint = LoopOrange, modifier = Modifier.size(28.dp))
                    Text("Explore", style = MaterialTheme.typography.headlineLarge, color = Color.White)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Browse all ${categories.size} curated anime genres and release shelves",
                    style = MaterialTheme.typography.bodySmall,
                    color = LoopTextSecondary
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

        // Category Cards Grid (2 columns via chunked rows to stay inside single LazyColumn)
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                categories.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { cat ->
                            val accent = parseHexColor(cat.accentHex)
                            val count = catalog.count { a -> a.genres.any { it.equals(cat.name, true) } }
                            val isSelected = selectedGenre.equals(cat.name, ignoreCase = true)
                            CategoryTile(
                                name = cat.name,
                                description = cat.description,
                                count = count,
                                accent = accent,
                                selected = isSelected,
                                onClick = {
                                    onGenreSelect(if (isSelected) null else cat.name)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("explore_category_${cat.id}")
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Quick Filter Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.FilterList, contentDescription = null, tint = LoopPurple, modifier = Modifier.size(18.dp))
                        Text(
                            text = selectedGenre?.let { "$it (${filtered.size})" } ?: "All Anime (${filtered.size})",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }
                    if (selectedGenre != null) {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelLarge,
                            color = LoopOrange,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onGenreSelect(null) }
                                .padding(horizontal = 10.dp, vertical = 14.dp)
                                .testTag("explore_clear_filter")
                        )
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        GenreTagPill(
                            label = "All",
                            selected = selectedGenre == null,
                            onClick = { onGenreSelect(null) }
                        )
                    }
                    items(categories, key = { "filter_${it.id}" }) { cat ->
                        GenreTagPill(
                            label = cat.name,
                            selected = selectedGenre.equals(cat.name, true),
                            accent = parseHexColor(cat.accentHex),
                            onClick = { onGenreSelect(cat.name) }
                        )
                    }
                }
            }
        }

        // Filtered Anime Grid (2-column chunks)
        if (filtered.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = LoopTextMuted, modifier = Modifier.size(40.dp))
                    Text("No titles in this genre yet", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("Try selecting another category.", style = MaterialTheme.typography.bodySmall, color = LoopTextMuted)
                    if (selectedGenre != null) {
                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = { onGenreSelect(null) },
                            colors = ButtonDefaults.buttonColors(containerColor = LoopOrange, contentColor = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("explore_show_all_button")
                        ) {
                            Text("Show All Genres", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        } else {
            item {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    filtered.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { anime ->
                                AnimePosterCard(
                                    anime = anime,
                                    onClick = { onAnimeClick(anime) },
                                    badgeText = if (anime.status == "Upcoming") "UPCOMING" else null,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(
    name: String,
    description: String,
    count: Int,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = LoopSurface,
        modifier = modifier
            .height(92.dp)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else Color.White.copy(alpha = 0.07f),
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            accent.copy(alpha = if (selected) 0.34f else 0.16f),
                            LoopSurface
                        )
                    )
                )
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent.copy(alpha = 0.28f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                }
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = LoopTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
