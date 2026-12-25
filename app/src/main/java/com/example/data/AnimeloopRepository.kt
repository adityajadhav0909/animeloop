package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class AnimeloopRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) { "User must be signed in with Google before accessing Firestore." }
        return uid
    }

    @Volatile
    private var serverAdminVerifiedUid: String? = null

    fun isCurrentUserBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified &&
            user.email?.equals(SampleCatalog.ADMIN_EMAIL, ignoreCase = true) == true
    }

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return isCurrentUserBootstrappedAdmin() || serverAdminVerifiedUid == user.uid
    }

    /**
     * Performs a real server-side admin verification:
     * 1. Refreshes the Firebase Auth ID token from the server to confirm email_verified/email.
     * 2. Reads `users/{uid}` directly from Firestore servers (`Source.SERVER`) and checks `role == "ADMIN"`.
     * Normal users are blocked by Firestore Security Rules from setting or editing their own `role`.
     */
    suspend fun verifyServerAdminAccess(): Result<Boolean> {
        val user = auth.currentUser ?: return Result.failure(
            IllegalStateException("Please sign in with Google first.")
        )
        val uid = user.uid
        return try {
            // Refresh ID token claims from Firebase Auth servers
            val tokenResult = user.getIdToken(true).await()
            val claims = tokenResult.claims
            val emailVerified = (claims["email_verified"] as? Boolean) == true
            val email = claims["email"] as? String
            if (emailVerified && email?.equals(SampleCatalog.ADMIN_EMAIL, ignoreCase = true) == true) {
                serverAdminVerifiedUid = uid
                return Result.success(true)
            }

            // Otherwise verify `users/{uid}.role == "ADMIN"` directly against Firestore servers
            val userSnap = db.collection("users").document(uid).get(Source.SERVER).await()
            val isServerAdmin = userSnap.exists() && userSnap.getString("role") == "ADMIN"
            serverAdminVerifiedUid = if (isServerAdmin) uid else null
            Result.success(isServerAdmin)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid")
            Result.failure(e)
        }
    }

    private fun validateOptionalHttps(url: String?, label: String): String? {
        val trimmed = url?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        require(trimmed.startsWith("https://")) {
            "$label must be a secure https:// URL (local device URIs must be uploaded to Firebase Storage first)."
        }
        return trimmed.take(1000)
    }

    private fun sanitizeId(raw: String, fallbackPrefix: String): String {
        val cleaned = raw.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(80)
        return if (cleaned.isNotBlank()) cleaned else "${fallbackPrefix}_${System.currentTimeMillis()}"
    }

    // --- Real-time Streams ---

    fun observePublishedAnime(): Flow<List<AnimeSeries>> = flow {
        val uid = requireUserId()
        val path = "anime"
        emitAll(
            db.collection(path)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AnimeSeries::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logIfActiveUser(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllAnimeForAdmin(): Flow<List<AnimeSeries>> = flow {
        val uid = requireUserId()
        val path = "anime"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AnimeSeries::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfActiveUser(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeEpisodes(animeId: String): Flow<List<Episode>> = flow {
        val uid = requireUserId()
        val path = "anime/$animeId/episodes"
        emitAll(
            db.collection("anime").document(animeId).collection("episodes")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Episode::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }))
                }
                .catch { error ->
                    logIfActiveUser(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllEpisodesForAdmin(animeId: String): Flow<List<Episode>> = flow {
        val uid = requireUserId()
        val path = "anime/$animeId/episodes"
        emitAll(
            db.collection("anime").document(animeId).collection("episodes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Episode::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy({ it.seasonNumber }, { it.episodeNumber }))
                }
                .catch { error ->
                    logIfActiveUser(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeCategories(): Flow<List<AnimeCategory>> = flow {
        val uid = requireUserId()
        val path = "categories"
        emitAll(
            db.collection(path)
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AnimeCategory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.sortOrder }
                }
                .catch { error ->
                    logIfActiveUser(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user profile read." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    logIfActiveUser(error, uid, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeLibrary(userId: String): Flow<List<LibraryEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user library read." }
        val path = "users/$userId/library"
        emitAll(
            db.collection("users").document(userId).collection("library")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LibraryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfActiveUser(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeWatchHistory(userId: String): Flow<List<WatchHistoryEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user history read." }
        val path = "users/$userId/history"
        emitAll(
            db.collection("users").document(userId).collection("history")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WatchHistoryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logIfActiveUser(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeSearchHistory(userId: String): Flow<List<SearchHistoryEntry>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user search history read." }
        val path = "users/$userId/search_history"
        emitAll(
            db.collection("users").document(userId).collection("search_history")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SearchHistoryEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }.take(10)
                }
                .catch { error ->
                    logIfActiveUser(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logIfActiveUser(error, uid, OperationType.LIST, path)
                    throw error
                }
        )
    }

    // --- User Profile Mutations ---

    suspend fun ensureUserProfile(): Result<Unit> {
        var path = "users"
        return try {
            val user = auth.currentUser ?: error("User must be signed in.")
            val uid = user.uid
            val ref = db.collection("users").document(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val role = if (user.isEmailVerified &&
                    user.email?.equals(SampleCatalog.ADMIN_EMAIL, ignoreCase = true) == true
                ) "ADMIN" else "USER"
                val display = (user.displayName?.trim().takeUnless { it.isNullOrBlank() } ?: "Anime Fan").take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to display,
                    "email" to user.email?.take(200),
                    "bio" to "Exploring worlds on ANIMELOOP.",
                    "avatarUrl" to user.photoUrl?.toString()?.take(1000),
                    "role" to role,
                    "preferredQuality" to "1080p",
                    "preferredSubtitle" to "English",
                    "preferredSpeed" to 1.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        userId: String,
        displayName: String,
        bio: String,
        avatarUrl: String?,
        preferredQuality: String,
        preferredSubtitle: String,
        preferredSpeed: Double
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user update." }
            val safeName = displayName.trim().take(80)
            require(safeName.isNotEmpty()) { "Display name cannot be empty." }
            val updates = mutableMapOf<String, Any>(
                "displayName" to safeName,
                "bio" to bio.trim().take(300),
                "preferredQuality" to preferredQuality,
                "preferredSubtitle" to preferredSubtitle,
                "preferredSpeed" to preferredSpeed.coerceIn(0.5, 2.5),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!avatarUrl.isNullOrBlank()) {
                updates["avatarUrl"] = avatarUrl.take(1000)
            }
            db.collection("users").document(userId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Library Mutations ---

    suspend fun upsertLibraryEntry(
        userId: String,
        anime: AnimeSeries,
        status: LibraryStatus,
        favorite: Boolean,
        episodesWatched: Long = 0L,
        userRating: Double = 0.0
    ): Result<Unit> {
        val path = "users/$userId/library/${anime.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user write." }
            require(anime.id.isNotBlank()) { "Anime ID cannot be blank." }
            val ref = db.collection("users").document(userId).collection("library").document(anime.id)
            val snap = ref.get().await()
            val clampedWatched = episodesWatched.coerceIn(0L, 5000L)
            val clampedRating = userRating.coerceIn(0.0, 10.0)
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "animeTitle" to anime.titleEn.take(140),
                    "posterKey" to anime.posterKey.take(64),
                    "genres" to anime.genres.take(8),
                    "totalEpisodes" to anime.totalEpisodes.coerceIn(0L, 5000L),
                    "status" to status.wireValue,
                    "favorite" to favorite,
                    "episodesWatched" to clampedWatched,
                    "userRating" to clampedRating,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                anime.posterUrl?.takeIf { it.isNotBlank() }?.let { updates["posterUrl"] = it.take(1000) }
                ref.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "animeId" to anime.id,
                    "animeTitle" to anime.titleEn.take(140),
                    "posterKey" to anime.posterKey.take(64),
                    "posterUrl" to anime.posterUrl?.takeIf { it.isNotBlank() }?.take(1000),
                    "genres" to anime.genres.take(8),
                    "totalEpisodes" to anime.totalEpisodes.coerceIn(0L, 5000L),
                    "status" to status.wireValue,
                    "favorite" to favorite,
                    "episodesWatched" to clampedWatched,
                    "userRating" to clampedRating,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeLibraryEntry(userId: String, animeId: String): Result<Unit> {
        val path = "users/$userId/library/$animeId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user delete." }
            db.collection("users").document(userId).collection("library").document(animeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Watch History Mutations ---

    suspend fun saveWatchProgress(
        userId: String,
        anime: AnimeSeries,
        episode: Episode,
        positionMs: Long,
        durationMs: Long
    ): Result<Unit> {
        val safeEpId = sanitizeId(episode.id, "ep")
        val path = "users/$userId/history/$safeEpId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user history write." }
            val ref = db.collection("users").document(userId).collection("history").document(safeEpId)
            val snap = ref.get().await()
            val clampedDuration = durationMs.coerceIn(0L, 86_400_000L)
            val clampedPos = positionMs.coerceIn(0L, 86_400_000L)
            val isDone = clampedDuration > 0L && clampedPos >= (clampedDuration * 0.9).toLong()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "animeTitle" to anime.titleEn.take(140),
                        "episodeNumber" to episode.episodeNumber.coerceIn(1L, 5000L),
                        "episodeTitle" to episode.title.take(160),
                        "seasonNumber" to episode.seasonNumber.coerceIn(1L, 100L),
                        "posterKey" to anime.posterKey.take(64),
                        "thumbnailKey" to episode.thumbnailKey.take(64),
                        "positionMs" to clampedPos,
                        "durationMs" to clampedDuration,
                        "completed" to isDone,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "animeId" to anime.id.take(128),
                        "animeTitle" to anime.titleEn.take(140),
                        "episodeId" to safeEpId,
                        "episodeNumber" to episode.episodeNumber.coerceIn(1L, 5000L),
                        "episodeTitle" to episode.title.take(160),
                        "seasonNumber" to episode.seasonNumber.coerceIn(1L, 100L),
                        "posterKey" to anime.posterKey.take(64),
                        "thumbnailKey" to episode.thumbnailKey.take(64),
                        "positionMs" to clampedPos,
                        "durationMs" to clampedDuration,
                        "completed" to isDone,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Search History ---

    suspend fun saveSearchQuery(userId: String, query: String): Result<Unit> {
        val trimmed = query.trim().take(100)
        if (trimmed.isEmpty()) return Result.success(Unit)
        val entryId = sanitizeId("q_$trimmed", "q")
        val path = "users/$userId/search_history/$entryId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user search history write." }
            val ref = db.collection("users").document(userId).collection("search_history").document(entryId)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(mapOf("query" to trimmed, "updatedAt" to FieldValue.serverTimestamp())).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "query" to trimmed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSearchHistoryItem(userId: String, entryId: String): Result<Unit> {
        val path = "users/$userId/search_history/$entryId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user delete." }
            db.collection("users").document(userId).collection("search_history").document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Admin Catalog Management ---

    suspend fun seedSampleCatalogToCloud(): Result<Int> {
        var currentPath = "anime"
        return try {
            requireUserId()
            var count = 0
            SampleCatalog.categories.forEach { cat ->
                currentPath = "categories/${cat.id}"
                val ref = db.collection("categories").document(cat.id)
                val payload = mapOf(
                    "name" to cat.name.take(60),
                    "description" to cat.description.take(300),
                    "accentHex" to cat.accentHex.take(7),
                    "sortOrder" to cat.sortOrder,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!ref.get().await().exists()) {
                    ref.set(payload).await()
                }
            }
            SampleCatalog.animeList.forEach { anime ->
                currentPath = "anime/${anime.id}"
                saveAnimeInternal(anime)
                SampleCatalog.episodesFor(anime).forEach { ep ->
                    currentPath = "anime/${anime.id}/episodes/${ep.id}"
                    saveEpisodeInternal(anime.id, ep)
                }
                count++
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun saveAnime(anime: AnimeSeries): Result<String> {
        return try {
            requireUserId()
            val id = saveAnimeInternal(anime)
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "anime/${anime.id}")
            Result.failure(e)
        }
    }

    private suspend fun saveAnimeInternal(anime: AnimeSeries): String {
        val docId = if (anime.id.isNotBlank()) sanitizeId(anime.id, "anime")
        else sanitizeId(anime.titleEn, "anime")
        val ref = db.collection("anime").document(docId)
        val exists = ref.get().await().exists()
        val safeTitleEn = anime.titleEn.trim().take(140)
        val safeTitleJp = anime.titleJp.trim().ifEmpty { safeTitleEn }.take(140)
        require(safeTitleEn.isNotEmpty()) { "English title is required." }
        val safePosterUrl = validateOptionalHttps(anime.posterUrl, "Poster URL")
        val safeBannerUrl = validateOptionalHttps(anime.bannerUrl, "Banner URL")

        if (exists) {
            val updates = mutableMapOf<String, Any>(
                "titleEn" to safeTitleEn,
                "titleJp" to safeTitleJp,
                "synopsis" to anime.synopsis.trim().ifEmpty { "Original anime series." }.take(2000),
                "genres" to anime.genres.take(8).ifEmpty { listOf("Action") },
                "characters" to anime.characters.take(12),
                "releaseYear" to anime.releaseYear.coerceIn(1950L, 2035L),
                "totalEpisodes" to anime.totalEpisodes.coerceIn(0L, 5000L),
                "seasonsCount" to anime.seasonsCount.coerceIn(1L, 100L),
                "rating" to anime.rating.coerceIn(0.0, 10.0),
                "studio" to anime.studio.trim().ifEmpty { "ANIMELOOP Studios" }.take(120),
                "status" to AnimeReleaseStatus.fromWire(anime.status).wireValue,
                "posterKey" to anime.posterKey.ifEmpty { "hero_overdrive" }.take(64),
                "bannerKey" to anime.bannerKey.ifEmpty { "hero_overdrive" }.take(64),
                "featured" to anime.featured,
                "trendingRank" to anime.trendingRank.coerceIn(0L, 1000L),
                "popularityScore" to anime.popularityScore.coerceIn(0L, 10_000_000L),
                "watchCount" to anime.watchCount.coerceIn(0L, 1_000_000_000L),
                "published" to anime.published,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            safePosterUrl?.let { updates["posterUrl"] = it }
            safeBannerUrl?.let { updates["bannerUrl"] = it }
            ref.update(updates).await()
        } else {
            val payload = mapOf(
                "titleEn" to safeTitleEn,
                "titleJp" to safeTitleJp,
                "synopsis" to anime.synopsis.trim().ifEmpty { "Original anime series." }.take(2000),
                "genres" to anime.genres.take(8).ifEmpty { listOf("Action") },
                "characters" to anime.characters.take(12),
                "releaseYear" to anime.releaseYear.coerceIn(1950L, 2035L),
                "totalEpisodes" to anime.totalEpisodes.coerceIn(0L, 5000L),
                "seasonsCount" to anime.seasonsCount.coerceIn(1L, 100L),
                "rating" to anime.rating.coerceIn(0.0, 10.0),
                "studio" to anime.studio.trim().ifEmpty { "ANIMELOOP Studios" }.take(120),
                "status" to AnimeReleaseStatus.fromWire(anime.status).wireValue,
                "posterKey" to anime.posterKey.ifEmpty { "hero_overdrive" }.take(64),
                "bannerKey" to anime.bannerKey.ifEmpty { "hero_overdrive" }.take(64),
                "posterUrl" to safePosterUrl,
                "bannerUrl" to safeBannerUrl,
                "featured" to anime.featured,
                "trendingRank" to anime.trendingRank.coerceIn(0L, 1000L),
                "popularityScore" to anime.popularityScore.coerceIn(0L, 10_000_000L),
                "watchCount" to anime.watchCount.coerceIn(0L, 1_000_000_000L),
                "published" to anime.published,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
        }
        return docId
    }

    suspend fun setAnimePublished(animeId: String, published: Boolean): Result<Unit> {
        val path = "anime/$animeId"
        return try {
            requireUserId()
            db.collection("anime").document(animeId).update(
                mapOf(
                    "published" to published,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnime(animeId: String): Result<Unit> {
        val path = "anime/$animeId"
        return try {
            requireUserId()
            db.collection("anime").document(animeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveEpisode(animeId: String, episode: Episode): Result<Unit> {
        val path = "anime/$animeId/episodes/${episode.id}"
        return try {
            requireUserId()
            saveEpisodeInternal(animeId, episode)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun setEpisodePublished(animeId: String, episodeId: String, published: Boolean): Result<Unit> {
        val path = "anime/$animeId/episodes/$episodeId"
        return try {
            requireUserId()
            db.collection("anime").document(animeId)
                .collection("episodes").document(episodeId)
                .update(
                    mapOf(
                        "published" to published,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEpisode(animeId: String, episodeId: String): Result<Unit> {
        val path = "anime/$animeId/episodes/$episodeId"
        return try {
            requireUserId()
            db.collection("anime").document(animeId)
                .collection("episodes").document(episodeId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun saveEpisodeInternal(animeId: String, episode: Episode) {
        val epId = if (episode.id.isNotBlank()) sanitizeId(episode.id, "ep")
        else "${sanitizeId(animeId, "a")}_s${episode.seasonNumber}_e${episode.episodeNumber}"
        val ref = db.collection("anime").document(animeId).collection("episodes").document(epId)
        val exists = ref.get().await().exists()
        val safeUrl = episode.videoUrlHd.trim()
        require(safeUrl.startsWith("https://") && safeUrl.length >= 12) {
            "Authorized HTTPS stream URL is required."
        }
        val safeFhd = validateOptionalHttps(episode.videoUrlFhd, "1080p URL")
        val safeSd = validateOptionalHttps(episode.videoUrlSd, "480p URL")
        val safeThumbUrl = validateOptionalHttps(episode.thumbnailUrl, "Thumbnail URL")
        val safeSubEn = validateOptionalHttps(episode.subtitleEn, "English subtitle URL")
        val safeSubJp = validateOptionalHttps(episode.subtitleJp, "Japanese subtitle URL")

        if (exists) {
            val updates = mutableMapOf<String, Any>(
                "seasonNumber" to episode.seasonNumber.coerceIn(1L, 100L),
                "episodeNumber" to episode.episodeNumber.coerceIn(1L, 5000L),
                "title" to episode.title.trim().ifEmpty { "Episode ${episode.episodeNumber}" }.take(160),
                "synopsis" to episode.synopsis.trim().take(1500),
                "durationSeconds" to episode.durationSeconds.coerceIn(1L, 86_400L),
                "introStartSec" to episode.introStartSec.coerceIn(0L, 3600L),
                "introEndSec" to episode.introEndSec.coerceIn(0L, 3600L),
                "thumbnailKey" to episode.thumbnailKey.ifEmpty { "hero_overdrive" }.take(64),
                "videoUrlHd" to safeUrl.take(1000),
                "published" to episode.published,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            safeThumbUrl?.let { updates["thumbnailUrl"] = it }
            safeFhd?.let { updates["videoUrlFhd"] = it }
            safeSd?.let { updates["videoUrlSd"] = it }
            safeSubEn?.let { updates["subtitleEn"] = it }
            safeSubJp?.let { updates["subtitleJp"] = it }
            ref.update(updates).await()
        } else {
            val payload = mapOf(
                "animeId" to animeId,
                "seasonNumber" to episode.seasonNumber.coerceIn(1L, 100L),
                "episodeNumber" to episode.episodeNumber.coerceIn(1L, 5000L),
                "title" to episode.title.trim().ifEmpty { "Episode ${episode.episodeNumber}" }.take(160),
                "synopsis" to episode.synopsis.trim().take(1500),
                "durationSeconds" to episode.durationSeconds.coerceIn(1L, 86_400L),
                "introStartSec" to episode.introStartSec.coerceIn(0L, 3600L),
                "introEndSec" to episode.introEndSec.coerceIn(0L, 3600L),
                "thumbnailKey" to episode.thumbnailKey.ifEmpty { "hero_overdrive" }.take(64),
                "thumbnailUrl" to safeThumbUrl,
                "videoUrlHd" to safeUrl.take(1000),
                "videoUrlFhd" to safeFhd,
                "videoUrlSd" to safeSd,
                "subtitleEn" to safeSubEn,
                "subtitleJp" to safeSubJp,
                "published" to episode.published,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            ref.set(payload).await()
        }
    }

    suspend fun saveCategory(category: AnimeCategory): Result<Unit> {
        val docId = if (category.id.isNotBlank()) sanitizeId(category.id, "cat")
        else sanitizeId("cat_${category.name}", "cat")
        val path = "categories/$docId"
        return try {
            requireUserId()
            val ref = db.collection("categories").document(docId)
            val exists = ref.get().await().exists()
            val safeHex = if (Regex("^#[0-9A-Fa-f]{6}$").matches(category.accentHex)) category.accentHex else "#FF6A00"
            if (exists) {
                ref.update(
                    mapOf(
                        "name" to category.name.trim().take(60),
                        "description" to category.description.trim().take(300),
                        "accentHex" to safeHex,
                        "sortOrder" to category.sortOrder.coerceIn(0L, 1000L),
                        "active" to category.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "name" to category.name.trim().take(60),
                        "description" to category.description.trim().take(300),
                        "accentHex" to safeHex,
                        "sortOrder" to category.sortOrder.coerceIn(0L, 1000L),
                        "active" to category.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserRoleForAdmin(targetUserId: String, newRole: String): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            val safeRole = if (newRole == "ADMIN") "ADMIN" else "USER"
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "role" to safeRole,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun logIfActiveUser(error: Throwable, uid: String, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, op, path)
        }
    }
}
