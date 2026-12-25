package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class LibraryStatus(val wireValue: String, val label: String) {
    WATCHING("WATCHING", "Watching"),
    COMPLETED("COMPLETED", "Completed"),
    PLAN_TO_WATCH("PLAN_TO_WATCH", "Plan to Watch"),
    ON_HOLD("ON_HOLD", "On Hold"),
    DROPPED("DROPPED", "Dropped");

    companion object {
        fun fromWire(raw: String?): LibraryStatus =
            entries.firstOrNull { it.wireValue == raw } ?: PLAN_TO_WATCH
    }
}

enum class AnimeReleaseStatus(val wireValue: String) {
    ONGOING("Ongoing"),
    AIRING("Airing"),
    COMPLETED("Completed"),
    UPCOMING("Upcoming");

    companion object {
        fun fromWire(raw: String?): AnimeReleaseStatus =
            entries.firstOrNull { it.wireValue.equals(raw, ignoreCase = true) } ?: ONGOING
    }
}

@Keep
@IgnoreExtraProperties
data class AnimeSeries(
    @DocumentId val id: String = "",
    val titleEn: String = "",
    val titleJp: String = "",
    val synopsis: String = "",
    val genres: List<String> = emptyList(),
    val characters: List<String> = emptyList(),
    val releaseYear: Long = 2026L,
    val totalEpisodes: Long = 12L,
    val seasonsCount: Long = 1L,
    val rating: Double = 0.0,
    val studio: String = "",
    val status: String = "Airing",
    val posterKey: String = "hero_overdrive",
    val bannerKey: String = "hero_overdrive",
    val posterUrl: String? = null,
    val bannerUrl: String? = null,
    val featured: Boolean = false,
    val trendingRank: Long = 0L,
    val popularityScore: Long = 0L,
    val watchCount: Long = 0L,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Episode(
    @DocumentId val id: String = "",
    val animeId: String = "",
    val seasonNumber: Long = 1L,
    val episodeNumber: Long = 1L,
    val title: String = "",
    val synopsis: String = "",
    val durationSeconds: Long = 596L,
    val introStartSec: Long = 5L,
    val introEndSec: Long = 25L,
    val thumbnailKey: String = "hero_overdrive",
    val thumbnailUrl: String? = null,
    val videoUrlHd: String = "",
    val videoUrlFhd: String? = null,
    val videoUrlSd: String? = null,
    val subtitleEn: String? = null,
    val subtitleJp: String? = null,
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AnimeCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val accentHex: String = "#FF6A00",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Viewer",
    val email: String? = null,
    val bio: String? = null,
    val avatarUrl: String? = null,
    val role: String = "USER",
    val preferredQuality: String = "1080p",
    val preferredSubtitle: String = "English",
    val preferredSpeed: Double = 1.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LibraryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val animeId: String = "",
    val animeTitle: String = "",
    val posterKey: String = "hero_overdrive",
    val posterUrl: String? = null,
    val genres: List<String> = emptyList(),
    val totalEpisodes: Long = 12L,
    val status: String = LibraryStatus.PLAN_TO_WATCH.wireValue,
    val favorite: Boolean = false,
    val episodesWatched: Long = 0L,
    val userRating: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val animeId: String = "",
    val animeTitle: String = "",
    val episodeId: String = "",
    val episodeNumber: Long = 1L,
    val episodeTitle: String = "",
    val seasonNumber: Long = 1L,
    val posterKey: String = "hero_overdrive",
    val thumbnailKey: String = "hero_overdrive",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SearchHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val query: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
