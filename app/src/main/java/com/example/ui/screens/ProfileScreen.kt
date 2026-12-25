package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.LibraryEntry
import com.example.data.UserProfile
import com.example.data.WatchHistoryEntry
import com.example.ui.components.ContinueWatchingCard
import com.example.ui.components.GenreTagPill
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopOrangeBright
import com.example.ui.theme.LoopPurple
import com.example.ui.theme.LoopRose
import com.example.ui.theme.LoopSurface
import com.example.ui.theme.LoopSurfaceRaised
import com.example.ui.theme.LoopTextMuted
import com.example.ui.theme.LoopTextSecondary
import com.example.ui.theme.LoopVoid

@Composable
fun ProfileScreen(
    userEmail: String?,
    fallbackName: String?,
    fallbackPhotoUrl: String?,
    profile: UserProfile?,
    library: List<LibraryEntry>,
    history: List<WatchHistoryEntry>,
    isAdmin: Boolean,
    onSaveProfile: (String, String, String?, String, String, Double) -> Unit,
    onOpenAdmin: () -> Unit,
    onResumeHistory: (WatchHistoryEntry) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var pickedAvatarUri by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedAvatarUri = uri.toString()
            onSaveProfile(
                profile?.displayName ?: fallbackName ?: "Anime Fan",
                profile?.bio ?: "Exploring worlds on ANIMELOOP.",
                uri.toString(),
                profile?.preferredQuality ?: "1080p",
                profile?.preferredSubtitle ?: "English",
                profile?.preferredSpeed ?: 1.0
            )
        }
    }

    val displayName = profile?.displayName ?: fallbackName ?: "Anime Fan"
    val bio = profile?.bio ?: "Exploring worlds on ANIMELOOP."
    val avatar = pickedAvatarUri ?: profile?.avatarUrl ?: fallbackPhotoUrl
    val favCount = library.count { it.favorite }
    val completedCount = library.count { it.status == "COMPLETED" }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(LoopVoid),
        contentPadding = PaddingValues(bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(LoopPurple.copy(alpha = 0.25f), LoopVoid)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.size(96.dp)) {
                    if (!avatar.isNullOrBlank()) {
                        AsyncImage(
                            model = avatar,
                            contentDescription = "Profile picture",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .border(2.dp, LoopOrange, CircleShape)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(LoopSurfaceRaised)
                                .border(2.dp, LoopOrange, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = "Avatar", tint = LoopOrangeBright, modifier = Modifier.size(48.dp))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(LoopOrange)
                            .clickable {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = "Pick profile photo", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
                Text(displayName, style = MaterialTheme.typography.headlineSmall, color = Color.White, fontWeight = FontWeight.Bold)
                if (!userEmail.isNullOrBlank()) {
                    Text(userEmail, style = MaterialTheme.typography.bodySmall, color = LoopTextMuted)
                }
                Text(bio, style = MaterialTheme.typography.bodyMedium, color = LoopTextSecondary)
                Surface(
                    color = if (isAdmin) LoopOrange.copy(alpha = 0.22f) else LoopPurple.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(100.dp)
                ) {
                    Text(
                        text = if (isAdmin) "ADMIN ACCESS" else "MEMBER",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isAdmin) LoopOrangeBright else Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Stats Row
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProfileStatCard("Saved", "${library.size}", Modifier.weight(1f))
                ProfileStatCard("Completed", "$completedCount", Modifier.weight(1f))
                ProfileStatCard("Favourites", "$favCount", Modifier.weight(1f))
            }
        }

        // Actions
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isAdmin) {
                    Button(
                        onClick = onOpenAdmin,
                        colors = ButtonDefaults.buttonColors(containerColor = LoopOrange, contentColor = Color.White),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("open_admin_dashboard_button")
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Admin Dashboard", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(
                        onClick = onOpenAdmin,
                        shape = RoundedCornerShape(14.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, LoopPurple.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = LoopPurple),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("open_admin_portal_button")
                    ) {
                        Icon(Icons.Rounded.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Private Admin Portal")
                    }
                }
                OutlinedButton(
                    onClick = { showEditDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("edit_profile_button")
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Edit Profile & Playback Defaults")
                }
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LoopRose),
                    border = androidx.compose.foundation.BorderStroke(1.dp, LoopRose.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }
        }

        // Watch History
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = LoopPurple, modifier = Modifier.size(20.dp))
                    Text("Watch History", style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
                if (history.isEmpty()) {
                    Surface(
                        color = LoopSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text(
                            text = "Episodes you watch will appear here automatically for quick resume.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LoopTextMuted,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(history, key = { "ph_${it.episodeId}" }) { h ->
                            val progress = if (h.durationMs > 0L) h.positionMs.toFloat() / h.durationMs.toFloat() else 0.1f
                            ContinueWatchingCard(
                                animeTitle = h.animeTitle,
                                episodeLabel = "S${h.seasonNumber} E${h.episodeNumber} • ${h.episodeTitle}",
                                thumbnailKey = h.thumbnailKey,
                                progress = progress,
                                onClick = { onResumeHistory(h) }
                            )
                        }
                    }
                }
            }
        }

        // Auth Info Card
        item {
            Surface(
                color = LoopSurface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Playback Preferences", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Text(
                        text = "Quality: ${profile?.preferredQuality ?: "1080p"}  •  Subtitles: ${profile?.preferredSubtitle ?: "English"}  •  Speed: ${profile?.preferredSpeed ?: 1.0}x",
                        style = MaterialTheme.typography.bodySmall,
                        color = LoopTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(displayName) }
        var bioInput by remember { mutableStateOf(bio) }
        var quality by remember { mutableStateOf(profile?.preferredQuality ?: "1080p") }
        var subtitle by remember { mutableStateOf(profile?.preferredSubtitle ?: "English") }
        var speed by remember { mutableDoubleStateOf(profile?.preferredSpeed ?: 1.0) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = LoopSurfaceRaised,
            title = { Text("Edit Profile", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        colors = darkFieldColors()
                    )
                    OutlinedTextField(
                        value = bioInput,
                        onValueChange = { bioInput = it },
                        label = { Text("Bio") },
                        maxLines = 2,
                        colors = darkFieldColors()
                    )
                    Text("Default Quality", style = MaterialTheme.typography.labelSmall, color = LoopTextMuted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("Auto", "1080p", "720p", "480p")) { q ->
                            GenreTagPill(q, selected = quality == q, onClick = { quality = q })
                        }
                    }
                    Text("Default Subtitles", style = MaterialTheme.typography.labelSmall, color = LoopTextMuted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("English", "Japanese", "Off")) { s ->
                            GenreTagPill(s, selected = subtitle == s, accent = LoopPurple, onClick = { subtitle = s })
                        }
                    }
                    Text("Default Speed", style = MaterialTheme.typography.labelSmall, color = LoopTextMuted)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(0.75, 1.0, 1.25, 1.5)) { sp ->
                            GenreTagPill("${sp}x", selected = speed == sp, onClick = { speed = sp })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProfile(name, bioInput, pickedAvatarUri, quality, subtitle, speed)
                        showEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LoopOrange)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel", color = LoopTextSecondary) }
            }
        )
    }
}

@Composable
private fun ProfileStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = LoopSurface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = LoopOrangeBright, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = LoopTextMuted)
        }
    }
}

@Composable
fun darkFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = LoopOrange,
    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
    focusedTextColor = Color.White,
    unfocusedTextColor = Color.White,
    focusedLabelColor = LoopOrangeBright,
    unfocusedLabelColor = LoopTextMuted,
    cursorColor = LoopOrange
)
