package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PublicOff
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnimeCategory
import com.example.data.AnimeSeries
import com.example.data.Episode
import com.example.ui.components.AnimeArtwork
import com.example.ui.components.GenreTagPill
import com.example.ui.theme.LoopEmerald
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopOrangeBright
import com.example.ui.theme.LoopPurple
import com.example.ui.theme.LoopRose
import com.example.ui.theme.LoopSurface
import com.example.ui.theme.LoopSurfaceHighest
import com.example.ui.theme.LoopSurfaceRaised
import com.example.ui.theme.LoopTextMuted
import com.example.ui.theme.LoopTextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnimeEditorDialog(
    initial: AnimeSeries?,
    categories: List<AnimeCategory>,
    uploadProgress: Float?,
    uploadError: String?,
    onClearUploadError: () -> Unit,
    onUploadPoster: (animeId: String, uri: Uri, onUploaded: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (AnimeSeries) -> Unit
) {
    val context = LocalContext.current
    var titleEn by remember { mutableStateOf(initial?.titleEn ?: "") }
    var titleJp by remember { mutableStateOf(initial?.titleJp ?: "") }
    var synopsis by remember { mutableStateOf(initial?.synopsis ?: "") }
    var studio by remember { mutableStateOf(initial?.studio ?: "ANIMELOOP Studios") }
    var selectedGenres by remember {
        mutableStateOf(initial?.genres?.toSet() ?: setOf("Action"))
    }
    var customGenreInput by remember { mutableStateOf("") }
    var yearInput by remember { mutableStateOf((initial?.releaseYear ?: 2026L).toString()) }
    var epInput by remember { mutableStateOf((initial?.totalEpisodes ?: 12L).toString()) }
    var seasonsInput by remember { mutableStateOf((initial?.seasonsCount ?: 1L).toString()) }
    var status by remember {
        mutableStateOf(
            when {
                initial?.status.equals("Completed", true) -> "Completed"
                initial?.status.equals("Upcoming", true) -> "Upcoming"
                else -> "Ongoing"
            }
        )
    }
    var posterUrl by remember { mutableStateOf(initial?.posterUrl ?: "") }
    var bannerUrl by remember { mutableStateOf(initial?.bannerUrl ?: "") }
    var published by remember { mutableStateOf(initial?.published ?: false) }

    val draftId = remember(initial) {
        initial?.id?.ifBlank { null } ?: "anime_${System.currentTimeMillis()}"
    }
    val posterValid = posterUrl.isBlank() || posterUrl.trim().startsWith("https://")
    val bannerValid = bannerUrl.isBlank() || bannerUrl.trim().startsWith("https://")
    val isUploading = uploadProgress != null

    val posterPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onClearUploadError()
            onUploadPoster(draftId, uri) { uploadedUrl ->
                posterUrl = uploadedUrl
            }
        }
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onClearUploadError()
            onUploadPoster("${draftId}_banner", uri) { uploadedUrl ->
                bannerUrl = uploadedUrl
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isUploading) onDismiss() },
        containerColor = LoopSurfaceRaised,
        title = {
            Text(
                text = if (initial == null) "Add New Anime" else "Edit Anime",
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(420.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = titleEn,
                        onValueChange = { titleEn = it },
                        label = { Text("Anime Title (English) *") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_anime_title_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = titleJp,
                        onValueChange = { titleJp = it },
                        label = { Text("Japanese Title (optional)") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = synopsis,
                        onValueChange = { synopsis = it },
                        label = { Text("Description / Storyline *") },
                        minLines = 2,
                        maxLines = 4,
                        colors = darkFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_anime_desc_input")
                    )
                }
                item {
                    OutlinedTextField(
                        value = studio,
                        onValueChange = { studio = it },
                        label = { Text("Studio") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Poster & Banner Real Firebase Storage Upload
                item {
                    Surface(
                        color = LoopSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AnimeArtwork(
                                    drawableKey = initial?.posterKey ?: "hero_overdrive",
                                    remoteUrl = posterUrl.takeIf { it.startsWith("https://") },
                                    contentDescription = "Poster preview",
                                    modifier = Modifier
                                        .width(50.dp)
                                        .height(68.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "Poster & Banner (Firebase Storage)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                posterPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            enabled = !isUploading,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("admin_upload_poster_button")
                                        ) {
                                            Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Poster", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                bannerPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            enabled = !isUploading,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Banner", maxLines = 1)
                                        }
                                    }
                                }
                            }
                            if (uploadProgress != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    LinearProgressIndicator(
                                        progress = { uploadProgress },
                                        color = LoopOrange,
                                        trackColor = LoopSurfaceHighest,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = "Uploading to Firebase Storage: ${(uploadProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LoopOrangeBright
                                    )
                                }
                            }
                            if (!uploadError.isNullOrBlank()) {
                                UploadErrorInline(message = uploadError)
                            }
                            OutlinedTextField(
                                value = posterUrl,
                                onValueChange = { posterUrl = it },
                                label = { Text("Poster HTTPS URL") },
                                isError = !posterValid,
                                supportingText = if (!posterValid) {
                                    { Text("Must start with https://", color = LoopRose) }
                                } else null,
                                singleLine = true,
                                colors = darkFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = bannerUrl,
                                onValueChange = { bannerUrl = it },
                                label = { Text("Banner HTTPS URL (optional)") },
                                isError = !bannerValid,
                                supportingText = if (!bannerValid) {
                                    { Text("Must start with https://", color = LoopRose) }
                                } else null,
                                singleLine = true,
                                colors = darkFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Release Year, Seasons, Episodes
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = yearInput,
                            onValueChange = { yearInput = it.filter(Char::isDigit).take(4) },
                            label = { Text("Year") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = seasonsInput,
                            onValueChange = { seasonsInput = it.filter(Char::isDigit).take(2) },
                            label = { Text("Seasons") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = epInput,
                            onValueChange = { epInput = it.filter(Char::isDigit).take(4) },
                            label = { Text("Episodes") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Release Status: Ongoing or Completed (plus Upcoming)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Release Status", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Ongoing", "Completed", "Upcoming").forEach { option ->
                                GenreTagPill(
                                    label = option,
                                    selected = status.equals(option, ignoreCase = true),
                                    accent = if (option == "Completed") LoopEmerald else LoopOrange,
                                    onClick = { status = option },
                                    modifier = Modifier.testTag("admin_status_${option.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Genres multi-select
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Genres", style = MaterialTheme.typography.labelMedium, color = Color.White)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val allNames = (categories.map { it.name } + selectedGenres).distinct()
                            allNames.forEach { genre ->
                                val picked = selectedGenres.any { it.equals(genre, ignoreCase = true) }
                                GenreTagPill(
                                    label = genre,
                                    selected = picked,
                                    accent = LoopPurple,
                                    onClick = {
                                        selectedGenres = if (picked) {
                                            selectedGenres.filterNot { it.equals(genre, ignoreCase = true) }.toSet()
                                        } else {
                                            (selectedGenres + genre).take(8).toSet()
                                        }
                                    }
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = customGenreInput,
                                onValueChange = { customGenreInput = it },
                                label = { Text("Add custom genre") },
                                singleLine = true,
                                colors = darkFieldColors(),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    val g = customGenreInput.trim()
                                    if (g.isNotEmpty()) {
                                        selectedGenres = (selectedGenres + g).take(8).toSet()
                                        customGenreInput = ""
                                    }
                                }
                            ) { Text("Add", color = LoopOrangeBright) }
                        }
                    }
                }

                // Publish immediately toggle
                item {
                    Surface(
                        color = LoopSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Publish to Home Screen", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(
                                    text = if (published) "Visible to all users right away" else "Saved privately as Draft",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LoopTextMuted
                                )
                            }
                            Switch(
                                checked = published,
                                onCheckedChange = { published = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = LoopEmerald
                                ),
                                modifier = Modifier.testTag("admin_publish_switch")
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    // Use non-empty genres fallback
                    val finalGenres = selectedGenres.toList().ifEmpty { listOf("Action") }
                    val safeYear = (yearInput.toLongOrNull() ?: 2026L).coerceIn(1950L, 2035L)
                    onSave(
                        (initial ?: AnimeSeries(id = draftId)).copy(
                            titleEn = titleEn.trim(),
                            titleJp = titleJp.trim().ifEmpty { titleEn.trim() },
                            synopsis = synopsis.trim().ifEmpty { "Original series on ANIMELOOP." },
                            studio = studio.trim().ifEmpty { "ANIMELOOP Studios" },
                            genres = finalGenres,
                            releaseYear = safeYear,
                            seasonsCount = (seasonsInput.toLongOrNull() ?: 1L).coerceIn(1L, 100L),
                            totalEpisodes = (epInput.toLongOrNull() ?: 12L).coerceIn(0L, 5000L),
                            status = status,
                            posterUrl = posterUrl.trim().takeIf { it.isNotEmpty() },
                            bannerUrl = bannerUrl.trim().takeIf { it.isNotEmpty() },
                            published = published,
                            rating = initial?.rating ?: 8.5,
                            popularityScore = initial?.popularityScore ?: 5000L
                        )
                    )
                    // Keep context referenced cleanly for linting clarity
                    context.hashCode()
                },
                enabled = titleEn.isNotBlank() && posterValid && bannerValid && !isUploading,
                colors = ButtonDefaults.buttonColors(containerColor = LoopOrange),
                modifier = Modifier.testTag("admin_save_anime_button")
            ) {
                Text(if (published) "Save & Publish" else "Save Draft")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isUploading
            ) { Text("Cancel", color = LoopTextSecondary) }
        }
    )
}

@Composable
fun SeasonEpisodeManagerDialog(
    anime: AnimeSeries,
    episodes: List<Episode>,
    uploadProgress: Float?,
    uploadError: String?,
    onClearUploadError: () -> Unit,
    onUploadVideo: (season: Long, episode: Long, uri: Uri, onUploaded: (String) -> Unit) -> Unit,
    onSaveEpisode: (Episode, () -> Unit) -> Unit,
    onTogglePublish: (Episode) -> Unit,
    onDeleteEpisode: (Episode) -> Unit,
    onDismiss: () -> Unit
) {
    var editingEpisode by remember { mutableStateOf<Episode?>(null) }
    var showEpisodeForm by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LoopSurfaceRaised,
        title = {
            Column {
                Text("Seasons & Episodes", color = Color.White, fontWeight = FontWeight.Bold)
                Text(anime.titleEn, style = MaterialTheme.typography.bodySmall, color = LoopOrangeBright, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(380.dp)
            ) {
                Button(
                    onClick = {
                        onClearUploadError()
                        editingEpisode = null
                        showEpisodeForm = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LoopPurple),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_add_episode_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Add New Episode")
                }

                if (episodes.isEmpty()) {
                    Surface(
                        color = LoopSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No cloud episodes added yet. Tap Add New Episode to enter an authorized HTTPS URL or upload a video file.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LoopTextMuted,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(episodes, key = { it.id }) { ep ->
                            Surface(
                                color = LoopSurface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(12.dp))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "S${ep.seasonNumber} E${ep.episodeNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = LoopOrangeBright,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Surface(
                                                color = if (ep.published) LoopEmerald.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.1f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = if (ep.published) "LIVE" else "DRAFT",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (ep.published) LoopEmerald else LoopTextMuted,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = ep.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onTogglePublish(ep) }) {
                                        Icon(
                                            imageVector = if (ep.published) Icons.Rounded.PublicOff else Icons.Rounded.Public,
                                            contentDescription = if (ep.published) "Unpublish episode" else "Publish episode",
                                            tint = if (ep.published) LoopEmerald else LoopTextSecondary
                                        )
                                    }
                                    IconButton(onClick = {
                                        onClearUploadError()
                                        editingEpisode = ep
                                        showEpisodeForm = true
                                    }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit episode", tint = LoopOrangeBright)
                                    }
                                    IconButton(onClick = { onDeleteEpisode(ep) }) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete episode", tint = LoopRose)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done", color = LoopOrangeBright) }
        }
    )

    if (showEpisodeForm) {
        val nextEpNum = (episodes.maxOfOrNull { it.episodeNumber } ?: 0L) + 1L
        EpisodeEditorDialog(
            anime = anime,
            initial = editingEpisode,
            defaultEpisodeNumber = nextEpNum,
            uploadProgress = uploadProgress,
            uploadError = uploadError,
            onClearUploadError = onClearUploadError,
            onUploadVideo = onUploadVideo,
            onDismiss = { showEpisodeForm = false },
            onSave = { ep ->
                onSaveEpisode(ep) { showEpisodeForm = false }
            }
        )
    }
}

@Composable
private fun EpisodeEditorDialog(
    anime: AnimeSeries,
    initial: Episode?,
    defaultEpisodeNumber: Long,
    uploadProgress: Float?,
    uploadError: String?,
    onClearUploadError: () -> Unit,
    onUploadVideo: (season: Long, episode: Long, uri: Uri, onUploaded: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (Episode) -> Unit
) {
    var season by remember { mutableStateOf((initial?.seasonNumber ?: 1L).toString()) }
    var number by remember { mutableStateOf((initial?.episodeNumber ?: defaultEpisodeNumber).toString()) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var synopsis by remember { mutableStateOf(initial?.synopsis ?: "") }
    var durationSec by remember { mutableStateOf((initial?.durationSeconds ?: 596L).toString()) }
    var streamUrl by remember {
        mutableStateOf(
            initial?.videoUrlHd ?: ""
        )
    }
    var published by remember { mutableStateOf(initial?.published ?: true) }
    val isUploading = uploadProgress != null
    val urlValid = streamUrl.trim().startsWith("https://")

    // Zero-permission SAF document picker for authorized video files
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            onClearUploadError()
            val s = (season.toLongOrNull() ?: 1L).coerceAtLeast(1L)
            val e = (number.toLongOrNull() ?: 1L).coerceAtLeast(1L)
            onUploadVideo(s, e, uri) { uploadedUrl ->
                streamUrl = uploadedUrl
            }
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isUploading) onDismiss() },
        containerColor = LoopSurfaceRaised,
        title = {
            Text(
                text = if (initial == null) "Add Episode" else "Edit S${initial.seasonNumber} E${initial.episodeNumber}",
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        text = {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.height(380.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = season,
                            onValueChange = { season = it.filter(Char::isDigit).take(3) },
                            label = { Text("Season") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = number,
                            onValueChange = { number = it.filter(Char::isDigit).take(4) },
                            label = { Text("Episode #") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = durationSec,
                            onValueChange = { durationSec = it.filter(Char::isDigit).take(5) },
                            label = { Text("Sec") },
                            singleLine = true,
                            colors = darkFieldColors(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Episode Title") },
                        singleLine = true,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = synopsis,
                        onValueChange = { synopsis = it },
                        label = { Text("Synopsis (optional)") },
                        maxLines = 2,
                        colors = darkFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    Surface(
                        color = LoopSurface,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Authorized Video Source", style = MaterialTheme.typography.labelMedium, color = Color.White)
                            OutlinedButton(
                                onClick = { videoPicker.launch(arrayOf("video/*")) },
                                enabled = !isUploading,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_upload_video_button")
                            ) {
                                Icon(Icons.Rounded.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Upload Video File (Firebase Storage)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (uploadProgress != null) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    LinearProgressIndicator(
                                        progress = { uploadProgress },
                                        color = LoopPurple,
                                        trackColor = LoopSurfaceHighest,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        text = "Uploading video: ${(uploadProgress * 100).toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LoopOrangeBright
                                    )
                                }
                            }
                            if (!uploadError.isNullOrBlank()) {
                                UploadErrorInline(message = uploadError)
                            }
                            OutlinedTextField(
                                value = streamUrl,
                                onValueChange = { streamUrl = it },
                                label = { Text("Authorized HTTPS Video URL *") },
                                isError = streamUrl.isNotBlank() && !urlValid,
                                supportingText = if (streamUrl.isNotBlank() && !urlValid) {
                                    { Text("Must start with https://", color = LoopRose) }
                                } else null,
                                maxLines = 2,
                                colors = darkFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Publish Episode", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                        Switch(
                            checked = published,
                            onCheckedChange = { published = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = LoopEmerald
                            )
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val s = (season.toLongOrNull() ?: 1L).coerceAtLeast(1L)
                    val e = (number.toLongOrNull() ?: 1L).coerceAtLeast(1L)
                    onSave(
                        (initial ?: Episode()).copy(
                            animeId = anime.id,
                            seasonNumber = s,
                            episodeNumber = e,
                            title = title.trim().ifEmpty { "Episode $e" },
                            synopsis = synopsis.trim(),
                            durationSeconds = (durationSec.toLongOrNull() ?: 596L).coerceIn(1L, 86_400L),
                            thumbnailKey = anime.bannerKey,
                            videoUrlHd = streamUrl.trim(),
                            videoUrlFhd = streamUrl.trim(),
                            published = published
                        )
                    )
                },
                enabled = urlValid && !isUploading,
                colors = ButtonDefaults.buttonColors(containerColor = LoopPurple),
                modifier = Modifier.testTag("admin_save_episode_button")
            ) { Text("Save Episode") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isUploading) {
                Text("Cancel", color = LoopTextSecondary)
            }
        }
    )
}

@Composable
fun CategoryEditorDialog(
    nextOrder: Long,
    onDismiss: () -> Unit,
    onSave: (AnimeCategory) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var hex by remember { mutableStateOf("#FF6A00") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LoopSurfaceRaised,
        title = { Text("Add Category", color = Color.White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Category Name") }, singleLine = true, colors = darkFieldColors())
                OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, maxLines = 2, colors = darkFieldColors())
                OutlinedTextField(hex, { hex = it }, label = { Text("Accent Hex (#RRGGBB)") }, singleLine = true, colors = darkFieldColors())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        AnimeCategory(
                            name = name.trim(),
                            description = desc.trim(),
                            accentHex = hex.trim(),
                            sortOrder = nextOrder,
                            active = true
                        )
                    )
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = LoopPurple)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = LoopTextSecondary) } }
    )
}

@Composable
private fun UploadErrorInline(message: String) {
    Surface(
        color = LoopRose.copy(alpha = 0.14f),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, LoopRose.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = LoopRose, modifier = Modifier.size(16.dp))
            Text(text = message, style = MaterialTheme.typography.bodySmall, color = Color.White)
        }
    }
}
