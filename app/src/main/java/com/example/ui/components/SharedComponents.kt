package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.AnimeSeries
import com.example.data.SampleCatalog
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LoopGold
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopOrangeBright
import com.example.ui.theme.LoopPurple
import com.example.ui.theme.LoopRose
import com.example.ui.theme.LoopSurface
import com.example.ui.theme.LoopSurfaceHighest
import com.example.ui.theme.LoopSurfaceRaised
import com.example.ui.theme.LoopTextMuted
import com.example.ui.theme.LoopTextSecondary
import com.example.ui.theme.LoopVoid
import java.util.Locale

@Composable
fun AnimeloopBrandMark(
    modifier: Modifier = Modifier,
    markSize: Dp = 28.dp,
    showWordmark: Boolean = true
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(modifier = Modifier.size(markSize)) {
            val w = size.width
            val h = size.height
            val stroke = Stroke(width = w * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val loopPath = Path().apply {
                moveTo(w * 0.50f, h * 0.50f)
                cubicTo(w * 0.34f, h * 0.22f, w * 0.08f, h * 0.26f, w * 0.10f, h * 0.50f)
                cubicTo(w * 0.12f, h * 0.74f, w * 0.34f, h * 0.78f, w * 0.50f, h * 0.50f)
                cubicTo(w * 0.66f, h * 0.22f, w * 0.90f, h * 0.34f, w * 0.90f, h * 0.50f)
                cubicTo(w * 0.90f, h * 0.66f, w * 0.66f, h * 0.78f, w * 0.50f, h * 0.50f)
            }
            drawPath(
                path = loopPath,
                brush = Brush.linearGradient(
                    colors = listOf(LoopOrange, LoopOrangeBright, LoopPurple),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                ),
                style = stroke
            )
            // Tiny play triangle inside right loop
            val tri = Path().apply {
                moveTo(w * 0.68f, h * 0.41f)
                lineTo(w * 0.80f, h * 0.50f)
                lineTo(w * 0.68f, h * 0.59f)
                close()
            }
            drawPath(path = tri, color = LoopOrangeBright)
        }
        if (showWordmark) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = Color.White, fontWeight = FontWeight.Bold)) {
                        append("ANIME")
                    }
                    withStyle(SpanStyle(color = LoopOrange, fontWeight = FontWeight.Bold)) {
                        append("LOOP")
                    }
                },
                fontFamily = DisplayFontFamily,
                fontSize = 18.sp,
                letterSpacing = 1.2.sp,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AnimeArtwork(
    drawableKey: String,
    remoteUrl: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val fallbackRes = SampleCatalog.drawableForKey(drawableKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(fallbackRes) else null
    val data: Any = if (!remoteUrl.isNullOrBlank()) remoteUrl else fallbackRes
    val imageRequest = remember(context, data, fallbackRes) {
        ImageRequest.Builder(context)
            .data(data)
            .error(fallbackRes)
            .fallback(fallbackRes)
            .crossfade(false)
            .build()
    }
    AsyncImage(
        model = imageRequest,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Brush.verticalGradient(listOf(LoopOrange, LoopPurple)))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = LoopTextMuted,
                    modifier = Modifier.padding(start = 12.dp, top = 2.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (actionLabel != null && onActionClick != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = LoopOrange,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onActionClick)
                    .padding(horizontal = 10.dp, vertical = 14.dp)
            )
        }
    }
}

@Composable
fun AnimePosterCard(
    anime: AnimeSeries,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp = 148.dp,
    badgeText: String? = null,
    rankNumber: Int? = null
) {
    val scale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "cardScale"
    )
    Column(
        modifier = modifier
            .width(cardWidth)
            .scale(scale)
            .clip(RoundedCornerShape(16.dp))
            .background(LoopSurface)
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("anime_card_${anime.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
        ) {
            AnimeArtwork(
                drawableKey = anime.posterKey,
                remoteUrl = anime.posterUrl,
                contentDescription = anime.titleEn,
                modifier = Modifier.fillMaxSize()
            )
            // Atmospheric gradient overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Transparent,
                                LoopVoid.copy(alpha = 0.85f)
                            )
                        )
                    )
            )
            // Rating chip top right
            Surface(
                color = LoopVoid.copy(alpha = 0.78f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = "Rating",
                        tint = LoopGold,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = String.format(Locale.US, "%.1f", anime.rating),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }
            // Optional rank or status pill top left
            if (rankNumber != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(LoopOrange, LoopPurple))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#$rankNumber",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (!badgeText.isNullOrBlank()) {
                Surface(
                    color = if (badgeText.equals("Upcoming", true)) LoopPurple else LoopOrange,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = badgeText.uppercase(Locale.ROOT),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            // Bottom overlay metadata
            Text(
                text = "${anime.releaseYear} • ${anime.totalEpisodes} EP",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.88f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
                maxLines = 1
            )
        }
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = anime.titleEn,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = anime.genres.take(2).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = LoopTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ContinueWatchingCard(
    animeTitle: String,
    episodeLabel: String,
    thumbnailKey: String,
    progress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(240.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(LoopSurfaceRaised)
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
        ) {
            AnimeArtwork(
                drawableKey = thumbnailKey,
                remoteUrl = null,
                contentDescription = animeTitle,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LoopVoid.copy(alpha = 0.32f))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(LoopOrange.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Resume playback",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp)
                )
            }
            // Progress bar along bottom edge
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(Color.White.copy(alpha = 0.2f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                        .height(4.dp)
                        .background(LoopOrange)
                )
            }
        }
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = animeTitle,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = episodeLabel,
                style = MaterialTheme.typography.labelSmall,
                color = LoopOrangeBright,
                maxLines = 1
            )
        }
    }
}

@Composable
fun GenreTagPill(
    label: String,
    selected: Boolean,
    accent: Color = LoopOrange,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent else LoopSurfaceHighest,
        shape = RoundedCornerShape(100.dp),
        modifier = modifier
            .border(
                width = 1.dp,
                color = if (selected) accent else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(100.dp)
            )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color.White else LoopTextSecondary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            maxLines = 1
        )
    }
}

@Composable
fun InlineLoadingBar(modifier: Modifier = Modifier) {
    LinearProgressIndicator(
        color = LoopOrange,
        trackColor = LoopSurfaceHighest,
        modifier = modifier
            .fillMaxWidth()
            .height(2.dp)
            .testTag("inline_loading_bar")
    )
}

@Composable
fun LoadingStateCard(
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = LoopSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
            .testTag("loading_state_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(
                color = LoopOrange,
                trackColor = LoopSurfaceHighest,
                strokeWidth = 3.dp,
                modifier = Modifier.size(34.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = LoopTextSecondary
            )
        }
    }
}

@Composable
fun CloudErrorBanner(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = LoopSurfaceRaised,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, LoopRose.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
            .testTag("cloud_error_banner")
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudOff,
                contentDescription = "Sync error",
                tint = LoopRose,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = onRetry,
                modifier = Modifier.testTag("cloud_error_retry_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = LoopOrange,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("Retry", color = LoopOrange, style = MaterialTheme.typography.labelLarge)
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cloud_error_dismiss_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Dismiss error",
                    tint = LoopTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

fun formatDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val mins = safe / 60
    val secs = safe % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

fun formatMillis(ms: Long): String = formatDuration(ms / 1000L)

fun parseHexColor(hex: String, fallback: Color = LoopOrange): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    fallback
}
