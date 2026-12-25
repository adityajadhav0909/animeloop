package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PublicOff
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnimeCategory
import com.example.data.AnimeSeries
import com.example.data.Episode
import com.example.data.UserProfile
import com.example.ui.components.AnimeArtwork
import com.example.ui.components.GenreTagPill
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LoopEmerald
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopOrangeBright
import com.example.ui.theme.LoopPurple
import com.example.ui.theme.LoopRose
import com.example.ui.theme.LoopSurface
import com.example.ui.theme.LoopSurfaceRaised
import com.example.ui.theme.LoopTextMuted
import com.example.ui.theme.LoopTextSecondary
import com.example.ui.theme.LoopVoid

private enum class AdminTab(val label: String) {
    ANALYTICS("Analytics"),
    ANIME("Catalog"),
    CATEGORIES("Categories"),
    USERS("Admins & Users")
}

private enum class AdminCatalogFilter(val label: String) {
    ALL("All"),
    PUBLISHED("Published"),
    DRAFT("Draft"),
    ONGOING("Ongoing"),
    COMPLETED("Completed")
}

@Composable
fun AdminDashboardScreen(
    cloudAnime: List<AnimeSeries>,
    categories: List<AnimeCategory>,
    adminUsers: List<UserProfile>,
    adminEpisodes: List<Episode>,
    isBusy: Boolean,
    uploadProgress: Float?,
    uploadError: String?,
    onBack: () -> Unit,
    onLoadUsers: () -> Unit,
    onLoadEpisodes: (String) -> Unit,
    onSeedCatalog: () -> Unit,
    onSaveAnime: (AnimeSeries, () -> Unit) -> Unit,
    onTogglePublishAnime: (String, Boolean) -> Unit,
    onDeleteAnime: (String) -> Unit,
    onSaveEpisode: (String, Episode, () -> Unit) -> Unit,
    onTogglePublishEpisode: (String, String, Boolean) -> Unit,
    onDeleteEpisode: (String, String) -> Unit,
    onSaveCategory: (AnimeCategory, () -> Unit) -> Unit,
    onUploadPoster: (String, Uri, (String) -> Unit) -> Unit,
    onUploadVideo: (String, Long, Long, Uri, (String) -> Unit) -> Unit,
    onClearUploadError: () -> Unit
) {
    BackHandler { onBack() }
    var tab by remember { mutableStateOf(AdminTab.ANIME) }
    var adminSearch by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(AdminCatalogFilter.ALL) }
    var editingAnime by remember { mutableStateOf<AnimeSeries?>(null) }
    var showAnimeEditor by remember { mutableStateOf(false) }
    var pendingDeleteAnime by remember { mutableStateOf<AnimeSeries?>(null) }
    var episodeTargetAnime by remember { mutableStateOf<AnimeSeries?>(null) }
    var showCategoryEditor by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { onLoadUsers() }

    val filteredAnime = remember(cloudAnime, adminSearch, statusFilter) {
        val q = adminSearch.trim().lowercase()
        cloudAnime.filter { a ->
            val matchesQuery = q.isEmpty() ||
                a.titleEn.lowercase().contains(q) ||
                a.titleJp.lowercase().contains(q) ||
                a.studio.lowercase().contains(q) ||
                a.genres.any { it.lowercase().contains(q) } ||
                a.releaseYear.toString().contains(q)
            val matchesFilter = when (statusFilter) {
                AdminCatalogFilter.ALL -> true
                AdminCatalogFilter.PUBLISHED -> a.published
                AdminCatalogFilter.DRAFT -> !a.published
                AdminCatalogFilter.ONGOING -> a.status.equals("Ongoing", true) || a.status.equals("Airing", true)
                AdminCatalogFilter.COMPLETED -> a.status.equals("Completed", true)
            }
            matchesQuery && matchesFilter
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LoopVoid)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Admin Dashboard", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Surface(
                            color = LoopEmerald.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "VERIFIED",
                                style = MaterialTheme.typography.labelSmall,
                                color = LoopEmerald,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text("Private server-verified catalog & storage panel", style = MaterialTheme.typography.bodySmall, color = LoopTextMuted)
                }
            }
        }

        // Tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AdminTab.entries) { t ->
                GenreTagPill(
                    label = t.label,
                    selected = tab == t,
                    accent = LoopOrange,
                    onClick = { tab = t },
                    modifier = Modifier.testTag("admin_tab_${t.name.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (tab) {
                AdminTab.ANALYTICS -> {
                    item {
                        val publishedCount = cloudAnime.count { it.published }
                        val draftCount = cloudAnime.size - publishedCount
                        val totalStreams = cloudAnime.sumOf { it.watchCount }
                        val avgRating = if (cloudAnime.isNotEmpty()) cloudAnime.map { it.rating }.average() else 0.0
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                MetricBox("Published", "$publishedCount", LoopEmerald, Modifier.weight(1f))
                                MetricBox("Drafts", "$draftCount", LoopOrangeBright, Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                MetricBox("Users", "${adminUsers.size}", LoopPurple, Modifier.weight(1f))
                                MetricBox("Categories", "${categories.size}", Color(0xFF38BDF8), Modifier.weight(1f))
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                MetricBox("Avg Rating", String.format("%.1f", avgRating), Color(0xFFFFC145), Modifier.weight(1f))
                                MetricBox("Total Views", "$totalStreams", LoopOrange, Modifier.weight(1f))
                            }
                            Button(
                                onClick = onSeedCatalog,
                                enabled = !isBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("admin_seed_catalog_button")
                            ) {
                                Icon(Icons.Rounded.CloudUpload, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (isBusy) "Syncing..." else "Sync Sample Catalog to Firestore")
                            }
                            Text(
                                text = "Populates /anime, /episodes, and /categories in Firestore so you can edit descriptions, posters, publish status, and authorized streams across all users.",
                                style = MaterialTheme.typography.bodySmall,
                                color = LoopTextMuted
                            )
                        }
                    }
                }

                AdminTab.ANIME -> {
                    item {
                        Button(
                            onClick = {
                                onClearUploadError()
                                editingAnime = null
                                showAnimeEditor = true
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("admin_add_anime_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add New Anime", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Search bar
                    item {
                        OutlinedTextField(
                            value = adminSearch,
                            onValueChange = { adminSearch = it },
                            placeholder = { Text("Search catalog by title, genre, studio, or year...", color = LoopTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = LoopOrange) },
                            trailingIcon = {
                                if (adminSearch.isNotEmpty()) {
                                    IconButton(onClick = { adminSearch = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = LoopTextSecondary)
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = darkFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_search_input")
                        )
                    }

                    // Filter chips
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(AdminCatalogFilter.entries) { filter ->
                                GenreTagPill(
                                    label = filter.label,
                                    selected = statusFilter == filter,
                                    accent = when (filter) {
                                        AdminCatalogFilter.PUBLISHED -> LoopEmerald
                                        AdminCatalogFilter.DRAFT -> LoopOrangeBright
                                        else -> LoopPurple
                                    },
                                    onClick = { statusFilter = filter },
                                    modifier = Modifier.testTag("admin_filter_${filter.name.lowercase()}")
                                )
                            }
                        }
                    }

                    if (filteredAnime.isEmpty()) {
                        item {
                            Surface(
                                color = LoopSurface,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (cloudAnime.isEmpty()) {
                                        "No cloud anime yet. Tap 'Add New Anime' above or sync sample titles from Analytics."
                                    } else {
                                        "No titles match your search or status filter."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LoopTextMuted,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    } else {
                        items(filteredAnime, key = { "adm_${it.id}" }) { anime ->
                            AdminAnimeCard(
                                anime = anime,
                                onTogglePublish = { onTogglePublishAnime(anime.id, !anime.published) },
                                onManageEpisodes = {
                                    onClearUploadError()
                                    onLoadEpisodes(anime.id)
                                    episodeTargetAnime = anime
                                },
                                onEdit = {
                                    onClearUploadError()
                                    editingAnime = anime
                                    showAnimeEditor = true
                                },
                                onDelete = { pendingDeleteAnime = anime }
                            )
                        }
                    }
                }

                AdminTab.CATEGORIES -> {
                    item {
                        Button(
                            onClick = { showCategoryEditor = true },
                            colors = ButtonDefaults.buttonColors(containerColor = LoopPurple),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add Category")
                        }
                    }
                    items(categories, key = { "ac_${it.id}" }) { cat ->
                        Surface(
                            color = LoopSurface,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.name, style = MaterialTheme.typography.titleMedium, color = parseHexColor(cat.accentHex))
                                    Text(cat.description, style = MaterialTheme.typography.bodySmall, color = LoopTextSecondary)
                                }
                                Text("#${cat.sortOrder}", style = MaterialTheme.typography.labelSmall, color = LoopTextMuted)
                            }
                        }
                    }
                }

                AdminTab.USERS -> {
                    item {
                        Surface(
                            color = LoopSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, LoopPurple.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = LoopPurple, modifier = Modifier.size(20.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("Server-Enforced Admin Permissions", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    Text(
                                        text = "Normal users cannot change their own role or delete their user document. To add or revoke an administrator, update the role field (\"ADMIN\" or \"USER\") on users/{uid} directly in the Firebase Console.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = LoopTextSecondary
                                    )
                                }
                            }
                        }
                    }
                    if (adminUsers.isEmpty()) {
                        item {
                            Text("No registered users loaded yet.", style = MaterialTheme.typography.bodySmall, color = LoopTextMuted)
                        }
                    }
                    items(adminUsers, key = { "au_${it.userId.ifEmpty { it.id }}" }) { u ->
                        val uid = u.userId.ifEmpty { u.id }
                        Surface(
                            color = LoopSurface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(u.displayName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    Surface(
                                        color = if (u.role == "ADMIN") LoopOrange.copy(alpha = 0.2f) else LoopPurple.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(100.dp)
                                    ) {
                                        Text(
                                            text = if (u.role == "ADMIN") "ADMIN" else "USER",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (u.role == "ADMIN") LoopOrangeBright else LoopTextSecondary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(u.email ?: "No email", style = MaterialTheme.typography.bodySmall, color = LoopTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("UID: $uid", style = MaterialTheme.typography.labelSmall, color = LoopTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAnimeEditor) {
        AnimeEditorDialog(
            initial = editingAnime,
            categories = categories,
            uploadProgress = uploadProgress,
            uploadError = uploadError,
            onClearUploadError = onClearUploadError,
            onUploadPoster = onUploadPoster,
            onDismiss = { showAnimeEditor = false },
            onSave = { updated ->
                onSaveAnime(updated) { showAnimeEditor = false }
            }
        )
    }

    episodeTargetAnime?.let { target ->
        SeasonEpisodeManagerDialog(
            anime = target,
            episodes = adminEpisodes,
            uploadProgress = uploadProgress,
            uploadError = uploadError,
            onClearUploadError = onClearUploadError,
            onUploadVideo = { s, e, uri, done -> onUploadVideo(target.id, s, e, uri, done) },
            onSaveEpisode = { ep, done -> onSaveEpisode(target.id, ep, done) },
            onTogglePublish = { ep -> onTogglePublishEpisode(target.id, ep.id, !ep.published) },
            onDeleteEpisode = { ep -> onDeleteEpisode(target.id, ep.id) },
            onDismiss = { episodeTargetAnime = null }
        )
    }

    pendingDeleteAnime?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteAnime = null },
            containerColor = LoopSurfaceRaised,
            title = { Text("Delete Anime?", color = Color.White) },
            text = {
                Text(
                    text = "Are you sure you want to permanently remove \"${target.titleEn}\" from Firestore?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = LoopTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteAnime(target.id)
                        pendingDeleteAnime = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LoopRose)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteAnime = null }) {
                    Text("Cancel", color = LoopTextSecondary)
                }
            }
        )
    }

    if (showCategoryEditor) {
        CategoryEditorDialog(
            nextOrder = (categories.maxOfOrNull { it.sortOrder } ?: 0L) + 1L,
            onDismiss = { showCategoryEditor = false },
            onSave = { cat ->
                onSaveCategory(cat) { showCategoryEditor = false }
            }
        )
    }
}

@Composable
private fun AdminAnimeCard(
    anime: AnimeSeries,
    onTogglePublish: () -> Unit,
    onManageEpisodes: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = LoopSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (anime.published) LoopEmerald.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.06f),
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("admin_anime_card_${anime.id}")
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimeArtwork(
                    drawableKey = anime.posterKey,
                    remoteUrl = anime.posterUrl,
                    contentDescription = anime.titleEn,
                    modifier = Modifier
                        .width(56.dp)
                        .height(76.dp)
                        .clip(RoundedCornerShape(8.dp))
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = if (anime.published) LoopEmerald.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (anime.published) "PUBLISHED" else "DRAFT",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (anime.published) LoopEmerald else LoopTextMuted,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Surface(
                            color = LoopPurple.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = anime.status.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = anime.titleEn,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${anime.releaseYear} • S${anime.seasonsCount} • ${anime.totalEpisodes} EP • ${anime.genres.take(2).joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LoopTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onTogglePublish,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_publish_toggle_${anime.id}")
                ) {
                    Icon(
                        imageVector = if (anime.published) Icons.Rounded.PublicOff else Icons.Rounded.Public,
                        contentDescription = null,
                        tint = if (anime.published) LoopOrangeBright else LoopEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (anime.published) "Unpublish" else "Publish",
                        color = if (anime.published) LoopOrangeBright else LoopEmerald,
                        maxLines = 1
                    )
                }
                IconButton(
                    onClick = onManageEpisodes,
                    modifier = Modifier.testTag("admin_episodes_${anime.id}")
                ) {
                    Icon(Icons.Rounded.VideoLibrary, contentDescription = "Manage seasons & episodes", tint = LoopPurple)
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("admin_edit_${anime.id}")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit anime", tint = LoopOrangeBright)
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("admin_delete_${anime.id}")
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete anime", tint = LoopRose)
                }
            }
        }
    }
}

@Composable
private fun MetricBox(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        color = LoopSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = LoopTextMuted)
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, color = accent, fontWeight = FontWeight.Bold)
        }
    }
}
