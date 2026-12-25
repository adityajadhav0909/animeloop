package com.example.ui.screens

import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.auth.findActivity
import com.example.data.AnimeSeries
import com.example.data.Episode
import com.example.ui.components.AnimeArtwork
import com.example.ui.components.formatDuration
import com.example.ui.components.formatMillis
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopOrangeBright
import com.example.ui.theme.LoopPurple
import com.example.ui.theme.LoopRose
import com.example.ui.theme.LoopSurface
import com.example.ui.theme.LoopSurfaceRaised
import com.example.ui.theme.LoopTextMuted
import com.example.ui.theme.LoopTextSecondary
import com.example.ui.theme.LoopVoid
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun VideoPlayerScreen(
    anime: AnimeSeries,
    episodes: List<Episode>,
    initialEpisode: Episode,
    initialPositionMs: Long,
    defaultQuality: String,
    defaultSubtitle: String,
    defaultSpeed: Float,
    onProgressSave: (Episode, Long, Long) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = remember(context) { context.findActivity() }

    var currentEpisode by remember { mutableStateOf(initialEpisode) }
    var isFullscreen by remember { mutableStateOf(false) }
    var showControls by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var currentPositionMs by remember { mutableLongStateOf(initialPositionMs) }
    var durationMs by remember { mutableLongStateOf((initialEpisode.durationSeconds * 1000L).coerceAtLeast(1000L)) }
    var volume by remember { mutableFloatStateOf(1f) }
    var isMuted by remember { mutableStateOf(false) }
    var selectedSpeed by remember { mutableFloatStateOf(defaultSpeed.coerceIn(0.5f, 2.0f)) }
    var selectedSubtitle by remember { mutableStateOf(defaultSubtitle) }
    var selectedQuality by remember { mutableStateOf(defaultQuality) }

    var showSpeedMenu by remember { mutableStateOf(false) }
    var showSubtitleMenu by remember { mutableStateOf(false) }
    var showQualityMenu by remember { mutableStateOf(false) }

    fun resolveStreamUrl(ep: Episode, quality: String): String = when (quality) {
        "1080p" -> ep.videoUrlFhd?.takeIf { it.isNotBlank() } ?: ep.videoUrlHd
        "480p" -> ep.videoUrlSd?.takeIf { it.isNotBlank() } ?: ep.videoUrlHd
        else -> ep.videoUrlHd
    }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
            repeatMode = Player.REPEAT_MODE_OFF
        }
    }

    fun exitFullscreenAndBack() {
        if (isFullscreen) {
            isFullscreen = false
        } else {
            onProgressSave(currentEpisode, exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(durationMs))
            onBack()
        }
    }

    BackHandler { exitFullscreenAndBack() }

    // Apply orientation & immersive bars only when entering or actually exiting fullscreen
    var wasFullscreen by remember { mutableStateOf(false) }
    LaunchedEffect(isFullscreen) {
        val win = activity?.window
        if (isFullscreen) {
            wasFullscreen = true
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            if (win != null) {
                WindowCompat.getInsetsController(win, view).apply {
                    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    hide(WindowInsetsCompat.Type.systemBars())
                }
            }
        } else if (wasFullscreen) {
            wasFullscreen = false
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            if (win != null) {
                WindowCompat.getInsetsController(win, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Load media when episode or quality changes
    LaunchedEffect(currentEpisode.id, selectedQuality) {
        playerError = null
        isBuffering = true
        val resumeAt = if (currentEpisode.id == initialEpisode.id && currentPositionMs > 0L) {
            currentPositionMs
        } else if (currentEpisode.id != initialEpisode.id) {
            0L
        } else {
            initialPositionMs
        }
        val url = resolveStreamUrl(currentEpisode, selectedQuality)
        val mediaItem = MediaItem.fromUri(Uri.parse(url))
        exoPlayer.setMediaItem(mediaItem, resumeAt)
        exoPlayer.playbackParameters = PlaybackParameters(selectedSpeed)
        exoPlayer.volume = if (isMuted) 0f else volume
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    // Speed & Volume sync
    LaunchedEffect(selectedSpeed) {
        exoPlayer.playbackParameters = PlaybackParameters(selectedSpeed)
    }
    LaunchedEffect(volume, isMuted) {
        exoPlayer.volume = if (isMuted) 0f else volume
    }

    // Player listener & disposal
    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    durationMs = exoPlayer.duration.coerceAtLeast(1000L)
                    playerError = null
                }
                if (playbackState == Player.STATE_ENDED) {
                    onProgressSave(currentEpisode, durationMs, durationMs)
                    val idx = episodes.indexOfFirst { it.id == currentEpisode.id }
                    if (idx in 0 until episodes.lastIndex) {
                        currentEpisode = episodes[idx + 1]
                        currentPositionMs = 0L
                    }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playerError = "Stream unavailable (${error.errorCodeName}). Check connection or retry."
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            onProgressSave(currentEpisode, exoPlayer.currentPosition, exoPlayer.duration.coerceAtLeast(durationMs))
            exoPlayer.removeListener(listener)
            exoPlayer.release()
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            activity?.window?.let {
                WindowCompat.getInsetsController(it, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Periodic progress ticker & Firestore Continue Watching sync
    LaunchedEffect(currentEpisode.id, isPlaying) {
        var tick = 0
        while (true) {
            delay(500L)
            if (exoPlayer.duration > 0L) durationMs = exoPlayer.duration
            currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
            tick++
            if (isPlaying && tick % 12 == 0 && currentPositionMs > 1000L) {
                onProgressSave(currentEpisode, currentPositionMs, durationMs)
            }
        }
    }

    // Auto-hide controls while playing
    LaunchedEffect(showControls, isPlaying) {
        if (showControls && isPlaying) {
            delay(4200L)
            showControls = false
        }
    }

    val currentIdx = episodes.indexOfFirst { it.id == currentEpisode.id }
    val nextEpisode = if (currentIdx in 0 until episodes.lastIndex) episodes[currentIdx + 1] else null
    val secPos = currentPositionMs / 1000L
    val showSkipIntro = secPos in currentEpisode.introStartSec..currentEpisode.introEndSec && currentEpisode.introEndSec > currentEpisode.introStartSec

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(LoopVoid)
    ) {
        // Video Surface Container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isFullscreen) Modifier.weight(1f)
                    else Modifier
                        .statusBarsPadding()
                        .aspectRatio(16f / 9f)
                )
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { showControls = !showControls }
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Subtitle overlay
            if (selectedSubtitle != "Off" && playerError == null) {
                val subText = if (selectedSubtitle == "Japanese") {
                    currentEpisode.subtitleJp ?: "公式ライセンス・デモストリーム"
                } else {
                    currentEpisode.subtitleEn ?: "Licensed Open-Movie Preview • ${currentEpisode.title}"
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = if (showControls) 96.dp else 18.dp, start = 16.dp, end = 16.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = subText,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Skip Intro Pill
            androidx.compose.animation.AnimatedVisibility(
                visible = showSkipIntro && playerError == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = if (showControls) 96.dp else 20.dp)
            ) {
                Button(
                    onClick = { exoPlayer.seekTo((currentEpisode.introEndSec + 1L) * 1000L) },
                    colors = ButtonDefaults.buttonColors(containerColor = LoopOrange, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("skip_intro_button")
                ) {
                    Text("Skip Intro", style = MaterialTheme.typography.labelLarge)
                }
            }

            // Buffering Spinner
            if (isBuffering && playerError == null) {
                CircularProgressIndicator(
                    color = LoopOrange,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(44.dp)
                )
            }

            // Error Overlay
            if (playerError != null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.85f))
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(playerError ?: "Playback error", style = MaterialTheme.typography.bodyMedium, color = LoopRose, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            playerError = null
                            isBuffering = true
                            exoPlayer.prepare()
                            exoPlayer.playWhenReady = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LoopOrange)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Retry")
                    }
                }
            }

            // Custom Controls Overlay
            androidx.compose.animation.AnimatedVisibility(
                visible = showControls && playerError == null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.72f),
                                0.35f to Color.Black.copy(alpha = 0.25f),
                                0.7f to Color.Black.copy(alpha = 0.35f),
                                1f to Color.Black.copy(alpha = 0.86f)
                            )
                        )
                ) {
                    // Top bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            IconButton(onClick = { exitFullscreenAndBack() }, modifier = Modifier.testTag("player_back_button")) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = Color.White)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(anime.titleEn, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("S${currentEpisode.seasonNumber} E${currentEpisode.episodeNumber} • ${currentEpisode.title}", style = MaterialTheme.typography.labelSmall, color = LoopOrangeBright, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }

                        // Quality, Subtitle, Speed menus
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box {
                                IconButton(onClick = { showQualityMenu = true }) {
                                    Icon(Icons.Rounded.HighQuality, contentDescription = "Quality", tint = Color.White)
                                }
                                DropdownMenu(expanded = showQualityMenu, onDismissRequest = { showQualityMenu = false }, modifier = Modifier.background(LoopSurfaceRaised)) {
                                    listOf("Auto", "1080p", "720p", "480p").forEach { q ->
                                        DropdownMenuItem(
                                            text = { Text(if (q == selectedQuality) "✓ $q" else q, color = Color.White) },
                                            onClick = {
                                                selectedQuality = q
                                                showQualityMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                            Box {
                                IconButton(onClick = { showSubtitleMenu = true }) {
                                    Icon(
                                        Icons.Rounded.ClosedCaption,
                                        contentDescription = "Subtitles",
                                        tint = if (selectedSubtitle != "Off") LoopOrangeBright else Color.White
                                    )
                                }
                                DropdownMenu(expanded = showSubtitleMenu, onDismissRequest = { showSubtitleMenu = false }, modifier = Modifier.background(LoopSurfaceRaised)) {
                                    listOf("English", "Japanese", "Off").forEach { s ->
                                        DropdownMenuItem(
                                            text = { Text(if (s == selectedSubtitle) "✓ $s" else s, color = Color.White) },
                                            onClick = {
                                                selectedSubtitle = s
                                                showSubtitleMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                            Box {
                                IconButton(onClick = { showSpeedMenu = true }) {
                                    Icon(Icons.Rounded.Speed, contentDescription = "Playback speed", tint = Color.White)
                                }
                                DropdownMenu(expanded = showSpeedMenu, onDismissRequest = { showSpeedMenu = false }, modifier = Modifier.background(LoopSurfaceRaised)) {
                                    listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { sp ->
                                        DropdownMenuItem(
                                            text = { Text(if (sp == selectedSpeed) "✓ ${sp}x" else "${sp}x", color = Color.White) },
                                            onClick = {
                                                selectedSpeed = sp
                                                showSpeedMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Center Transport
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { exoPlayer.seekTo((exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)) }) {
                            Icon(Icons.Rounded.FastRewind, contentDescription = "Rewind 10s", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(LoopOrange)
                                .clickable {
                                    if (isPlaying) exoPlayer.pause() else exoPlayer.play()
                                }
                                .testTag("player_play_pause_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        IconButton(onClick = { exoPlayer.seekTo((exoPlayer.currentPosition + 10_000L).coerceAtMost(durationMs)) }) {
                            Icon(Icons.Rounded.FastForward, contentDescription = "Forward 10s", tint = Color.White, modifier = Modifier.size(34.dp))
                        }
                    }

                    // Bottom Scrubber & Utility Bar
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Slider(
                            value = currentPositionMs.toFloat().coerceIn(0f, durationMs.toFloat()),
                            onValueChange = { currentPositionMs = it.toLong() },
                            onValueChangeFinished = { exoPlayer.seekTo(currentPositionMs) },
                            valueRange = 0f..durationMs.toFloat().coerceAtLeast(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = LoopOrange,
                                activeTrackColor = LoopOrange,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier.height(28.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${formatMillis(currentPositionMs)} / ${formatMillis(durationMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                                IconButton(onClick = { isMuted = !isMuted }) {
                                    Icon(
                                        imageVector = if (isMuted || volume == 0f) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                        contentDescription = "Toggle mute",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Slider(
                                    value = if (isMuted) 0f else volume,
                                    onValueChange = {
                                        volume = it
                                        isMuted = it <= 0.01f
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = LoopOrangeBright,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier.width(72.dp)
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (nextEpisode != null) {
                                    IconButton(
                                        onClick = {
                                            onProgressSave(currentEpisode, exoPlayer.currentPosition, durationMs)
                                            currentEpisode = nextEpisode
                                            currentPositionMs = 0L
                                        },
                                        modifier = Modifier.testTag("player_next_episode_button")
                                    ) {
                                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next episode", tint = LoopOrangeBright)
                                    }
                                }
                                IconButton(
                                    onClick = { isFullscreen = !isFullscreen },
                                    modifier = Modifier.testTag("player_fullscreen_button")
                                ) {
                                    Icon(
                                        imageVector = if (isFullscreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                        contentDescription = "Fullscreen",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Below-player Episode Selector & Info (Portrait)
        if (!isFullscreen) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(color = LoopPurple.copy(alpha = 0.25f), shape = RoundedCornerShape(6.dp)) {
                                Text(selectedQuality, style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                            Surface(color = LoopOrange.copy(alpha = 0.22f), shape = RoundedCornerShape(6.dp)) {
                                Text("${selectedSpeed}x", style = MaterialTheme.typography.labelSmall, color = LoopOrangeBright, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                            Surface(color = LoopSurfaceRaised, shape = RoundedCornerShape(6.dp)) {
                                Text("Sub: $selectedSubtitle", style = MaterialTheme.typography.labelSmall, color = LoopTextSecondary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                        Text("EP ${currentEpisode.episodeNumber}: ${currentEpisode.title}", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text(currentEpisode.synopsis, style = MaterialTheme.typography.bodyMedium, color = LoopTextSecondary)
                        Text(
                            text = "Authorized open-licensed demo stream (Blender Foundation). Progress syncs automatically to your Continue Watching list.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LoopTextMuted
                        )
                    }
                }
                item {
                    Text("Up Next • Episodes", style = MaterialTheme.typography.titleMedium, color = Color.White, modifier = Modifier.padding(top = 6.dp))
                }
                items(episodes, key = { "pl_${it.id}" }) { ep ->
                    val active = ep.id == currentEpisode.id
                    Surface(
                        onClick = {
                            if (!active) {
                                onProgressSave(currentEpisode, exoPlayer.currentPosition, durationMs)
                                currentEpisode = ep
                                currentPositionMs = 0L
                            }
                        },
                        color = if (active) LoopOrange.copy(alpha = 0.16f) else LoopSurface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = if (active) LoopOrange else Color.White.copy(alpha = 0.06f),
                                shape = RoundedCornerShape(14.dp)
                            )
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimeArtwork(
                                drawableKey = ep.thumbnailKey,
                                remoteUrl = ep.thumbnailUrl,
                                contentDescription = ep.title,
                                modifier = Modifier
                                    .width(104.dp)
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (active) "NOW PLAYING • EP ${ep.episodeNumber}" else "EP ${ep.episodeNumber} • ${formatDuration(ep.durationSeconds)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) LoopOrangeBright else LoopTextMuted,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(ep.title, style = MaterialTheme.typography.titleSmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
