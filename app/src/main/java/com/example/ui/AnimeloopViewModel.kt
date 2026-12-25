package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AnimeCategory
import com.example.data.AnimeSeries
import com.example.data.AnimeloopRepository
import com.example.data.Episode
import com.example.data.LibraryEntry
import com.example.data.LibraryStatus
import com.example.data.SampleCatalog
import com.example.data.SearchHistoryEntry
import com.example.data.StorageRepository
import com.example.data.UserProfile
import com.example.data.WatchHistoryEntry
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class SearchSortOption(val label: String) {
    POPULARITY("Popularity"),
    RATING("Top Rated"),
    NEWEST("Newest"),
    TITLE("A–Z")
}

@OptIn(ExperimentalCoroutinesApi::class)
class AnimeloopViewModel(
    private val repository: AnimeloopRepository,
    val currentUserId: String,
    private val storageRepository: StorageRepository = StorageRepository()
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _cloudSyncError = MutableStateFlow<String?>(null)
    val cloudSyncError: StateFlow<String?> = _cloudSyncError.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // Explicit per-stream loading flags
    private val _isCatalogLoading = MutableStateFlow(true)
    val isCatalogLoading: StateFlow<Boolean> = _isCatalogLoading.asStateFlow()

    private val _isLibraryLoading = MutableStateFlow(true)
    val isLibraryLoading: StateFlow<Boolean> = _isLibraryLoading.asStateFlow()

    private val _isHistoryLoading = MutableStateFlow(true)
    val isHistoryLoading: StateFlow<Boolean> = _isHistoryLoading.asStateFlow()

    private val _isSearchHistoryLoading = MutableStateFlow(true)
    val isSearchHistoryLoading: StateFlow<Boolean> = _isSearchHistoryLoading.asStateFlow()

    private val _isEpisodesLoading = MutableStateFlow(false)
    val isEpisodesLoading: StateFlow<Boolean> = _isEpisodesLoading.asStateFlow()

    private val _mutatingAnimeIds = MutableStateFlow<Set<String>>(emptySet())
    val mutatingAnimeIds: StateFlow<Set<String>> = _mutatingAnimeIds.asStateFlow()

    val isMutatingLibrary: StateFlow<Boolean> = _mutatingAnimeIds
        .map { it.isNotEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), false)

    // Incrementing trigger cleanly restarts Firestore listeners on retry
    private val syncTrigger = MutableStateFlow(0)

    private var episodesJob: Job? = null
    private var adminEpisodesJob: Job? = null
    private var adminUsersJob: Job? = null
    private var currentDetailsAnime: AnimeSeries? = null

    // Server-verified Admin State (never trusts client-writable profile.role)
    private val _isAdmin = MutableStateFlow(repository.isCurrentUserAdmin())
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isVerifyingAdmin = MutableStateFlow(false)
    val isVerifyingAdmin: StateFlow<Boolean> = _isVerifyingAdmin.asStateFlow()

    private val _adminVerificationError = MutableStateFlow<String?>(null)
    val adminVerificationError: StateFlow<String?> = _adminVerificationError.asStateFlow()

    // Real Firebase Storage Upload State
    private val _uploadProgress = MutableStateFlow<Float?>(null)
    val uploadProgress: StateFlow<Float?> = _uploadProgress.asStateFlow()

    private val _uploadError = MutableStateFlow<String?>(null)
    val uploadError: StateFlow<String?> = _uploadError.asStateFlow()

    private val _adminEpisodes = MutableStateFlow<List<Episode>>(emptyList())
    val adminEpisodes: StateFlow<List<Episode>> = _adminEpisodes.asStateFlow()

    // Search State
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedGenreFilter = MutableStateFlow<String?>(null)
    val selectedGenreFilter: StateFlow<String?> = _selectedGenreFilter.asStateFlow()

    private val _selectedYearFilter = MutableStateFlow<Long?>(null)
    val selectedYearFilter: StateFlow<Long?> = _selectedYearFilter.asStateFlow()

    private val _searchSort = MutableStateFlow(SearchSortOption.POPULARITY)
    val searchSort: StateFlow<SearchSortOption> = _searchSort.asStateFlow()

    // Two-tier error-unwrapping streams with clean retry support
    val cloudAnime: StateFlow<List<AnimeSeries>> = syncTrigger
        .flatMapLatest {
            _isCatalogLoading.value = true
            repository.observePublishedAnime()
                .onEach { _isCatalogLoading.value = false }
                .catch { error ->
                    _isCatalogLoading.value = false
                    unwrapOrThrow(error, "anime")
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val animeCatalog: StateFlow<List<AnimeSeries>> = cloudAnime
        .map { remote ->
            val merged = linkedMapOf<String, AnimeSeries>()
            SampleCatalog.animeList.forEach { merged[it.id] = it }
            remote.forEach { merged[it.id] = it }
            merged.values.toList()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), SampleCatalog.animeList)

    val categories: StateFlow<List<AnimeCategory>> = syncTrigger
        .flatMapLatest {
            repository.observeCategories()
                .map { remote ->
                    if (remote.isNotEmpty()) remote else SampleCatalog.categories
                }
                .catch { error ->
                    unwrapOrThrow(error, "categories")
                    emit(SampleCatalog.categories)
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), SampleCatalog.categories)

    val userProfile: StateFlow<UserProfile?> = syncTrigger
        .flatMapLatest {
            repository.observeUserProfile(currentUserId)
                .catch { error ->
                    unwrapOrThrow(error, "userProfile")
                    emit(null)
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

    val adminCloudAnime: StateFlow<List<AnimeSeries>> = combine(isAdmin, syncTrigger) { admin, _ -> admin }
        .flatMapLatest { admin ->
            if (!admin) {
                kotlinx.coroutines.flow.flowOf(emptyList())
            } else {
                repository.observeAllAnimeForAdmin()
                    .catch { error ->
                        unwrapOrThrow(error, "adminAnime")
                        emit(emptyList())
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val libraryEntries: StateFlow<List<LibraryEntry>> = syncTrigger
        .flatMapLatest {
            _isLibraryLoading.value = true
            repository.observeLibrary(currentUserId)
                .onEach { _isLibraryLoading.value = false }
                .catch { error ->
                    _isLibraryLoading.value = false
                    unwrapOrThrow(error, "library")
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val watchHistory: StateFlow<List<WatchHistoryEntry>> = syncTrigger
        .flatMapLatest {
            _isHistoryLoading.value = true
            repository.observeWatchHistory(currentUserId)
                .onEach { _isHistoryLoading.value = false }
                .catch { error ->
                    _isHistoryLoading.value = false
                    unwrapOrThrow(error, "history")
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val searchHistory: StateFlow<List<SearchHistoryEntry>> = syncTrigger
        .flatMapLatest {
            _isSearchHistoryLoading.value = true
            repository.observeSearchHistory(currentUserId)
                .onEach { _isSearchHistoryLoading.value = false }
                .catch { error ->
                    _isSearchHistoryLoading.value = false
                    unwrapOrThrow(error, "search_history")
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val searchResults: StateFlow<List<AnimeSeries>> = combine(
        animeCatalog,
        _searchQuery,
        _selectedGenreFilter,
        _selectedYearFilter,
        _searchSort
    ) { list, query, genre, year, sort ->
        val q = query.trim().lowercase()
        list.filter { anime ->
            val matchesQuery = q.isEmpty() ||
                anime.titleEn.lowercase().contains(q) ||
                anime.titleJp.lowercase().contains(q) ||
                anime.studio.lowercase().contains(q) ||
                anime.genres.any { it.lowercase().contains(q) } ||
                anime.characters.any { it.lowercase().contains(q) } ||
                anime.releaseYear.toString().contains(q)
            val matchesGenre = genre == null || anime.genres.any { it.equals(genre, ignoreCase = true) }
            val matchesYear = year == null || anime.releaseYear == year
            matchesQuery && matchesGenre && matchesYear
        }.let { filtered ->
            when (sort) {
                SearchSortOption.POPULARITY -> filtered.sortedByDescending { it.popularityScore }
                SearchSortOption.RATING -> filtered.sortedByDescending { it.rating }
                SearchSortOption.NEWEST -> filtered.sortedByDescending { it.releaseYear }
                SearchSortOption.TITLE -> filtered.sortedBy { it.titleEn.lowercase() }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), SampleCatalog.animeList)

    private val _selectedAnimeEpisodes = MutableStateFlow<List<Episode>>(emptyList())
    val selectedAnimeEpisodes: StateFlow<List<Episode>> = _selectedAnimeEpisodes.asStateFlow()

    private val _adminUsers = MutableStateFlow<List<UserProfile>>(emptyList())
    val adminUsers: StateFlow<List<UserProfile>> = _adminUsers.asStateFlow()

    init {
        ensureProfile()
        // Silently check server-side users/{uid}.role == "ADMIN" status after first frame settles
        viewModelScope.launch {
            delay(400L)
            repository.verifyServerAdminAccess().onSuccess { verified ->
                _isAdmin.value = verified
            }
        }
    }

    private fun ensureProfile() {
        viewModelScope.launch {
            repository.ensureUserProfile().onFailure { e ->
                _cloudSyncError.value = friendlyErrorMessage(e, "account profile")
            }
        }
    }

    fun verifyAdminAccess(onVerified: () -> Unit = {}) {
        _adminVerificationError.value = null
        _isVerifyingAdmin.value = true
        viewModelScope.launch {
            try {
                repository.verifyServerAdminAccess()
                    .onSuccess { verified ->
                        _isAdmin.value = verified
                        if (verified) {
                            onVerified()
                        } else {
                            _adminVerificationError.value =
                                "Access denied. This Google account does not have role \"ADMIN\" in users/$currentUserId."
                        }
                    }
                    .onFailure { err ->
                        _isAdmin.value = false
                        _adminVerificationError.value = friendlyErrorMessage(err, "admin verification")
                    }
            } finally {
                _isVerifyingAdmin.value = false
            }
        }
    }

    fun clearAdminVerificationError() {
        _adminVerificationError.value = null
    }

    fun clearUploadError() {
        _uploadError.value = null
    }

    fun retryCloudSync() {
        _cloudSyncError.value = null
        ensureProfile()
        syncTrigger.update { it + 1 }
        currentDetailsAnime?.let { loadEpisodesFor(it) }
    }

    fun clearCloudError() {
        _cloudSyncError.value = null
    }

    fun loadEpisodesFor(anime: AnimeSeries) {
        currentDetailsAnime = anime
        episodesJob?.cancel()
        val sampleFallback = SampleCatalog.episodesFor(anime)
        _selectedAnimeEpisodes.value = sampleFallback
        _isEpisodesLoading.value = true
        episodesJob = viewModelScope.launch {
            repository.observeEpisodes(anime.id)
                .catch { error ->
                    _isEpisodesLoading.value = false
                    unwrapOrThrow(error, "episodes")
                    emit(emptyList())
                }
                .collect { remote ->
                    _isEpisodesLoading.value = false
                    _selectedAnimeEpisodes.value = if (remote.isNotEmpty()) remote else sampleFallback
                }
        }
    }

    fun loadAdminEpisodes(animeId: String) {
        adminEpisodesJob?.cancel()
        _adminEpisodes.value = emptyList()
        adminEpisodesJob = viewModelScope.launch {
            repository.observeAllEpisodesForAdmin(animeId)
                .catch { error ->
                    unwrapOrThrow(error, "adminEpisodes")
                    emit(emptyList())
                }
                .collect { _adminEpisodes.value = it }
        }
    }

    fun loadAdminUsers() {
        adminUsersJob?.cancel()
        adminUsersJob = viewModelScope.launch {
            repository.observeAllUsersForAdmin()
                .catch { error ->
                    unwrapOrThrow(error, "adminUsers")
                    emit(emptyList())
                }
                .collect { _adminUsers.value = it }
        }
    }

    fun setSearchQuery(q: String) {
        _searchQuery.value = q
    }

    fun setGenreFilter(genre: String?) {
        _selectedGenreFilter.value = genre
    }

    fun setYearFilter(year: Long?) {
        _selectedYearFilter.value = year
    }

    fun setSearchSort(sort: SearchSortOption) {
        _searchSort.value = sort
    }

    fun resetSearchFilters() {
        _searchQuery.value = ""
        _selectedGenreFilter.value = null
        _selectedYearFilter.value = null
        _searchSort.value = SearchSortOption.POPULARITY
    }

    fun commitSearchHistory(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            repository.saveSearchQuery(currentUserId, query)
                .onFailure { error ->
                    _cloudSyncError.value = friendlyErrorMessage(error, "search history")
                }
        }
    }

    fun deleteSearchHistory(entryId: String) {
        viewModelScope.launch {
            repository.deleteSearchHistoryItem(currentUserId, entryId)
                .onFailure { error ->
                    _toastMessage.value = "Could not delete search item."
                    _cloudSyncError.value = friendlyErrorMessage(error, "search history")
                }
        }
    }

    fun setLibraryStatus(anime: AnimeSeries, status: LibraryStatus) {
        val existing = libraryEntries.value.firstOrNull { it.animeId == anime.id }
        _mutatingAnimeIds.update { it + anime.id }
        viewModelScope.launch {
            try {
                repository.upsertLibraryEntry(
                    userId = currentUserId,
                    anime = anime,
                    status = status,
                    favorite = existing?.favorite ?: false,
                    episodesWatched = existing?.episodesWatched ?: 0L,
                    userRating = existing?.userRating ?: 0.0
                ).onSuccess {
                    _toastMessage.value = "Saved to ${status.label}"
                }.onFailure { error ->
                    val msg = friendlyErrorMessage(error, "watchlist")
                    _cloudSyncError.value = msg
                    _toastMessage.value = msg
                }
            } finally {
                _mutatingAnimeIds.update { it - anime.id }
            }
        }
    }

    fun toggleFavorite(anime: AnimeSeries) {
        val existing = libraryEntries.value.firstOrNull { it.animeId == anime.id }
        val newFav = !(existing?.favorite ?: false)
        _mutatingAnimeIds.update { it + anime.id }
        viewModelScope.launch {
            try {
                repository.upsertLibraryEntry(
                    userId = currentUserId,
                    anime = anime,
                    status = LibraryStatus.fromWire(existing?.status),
                    favorite = newFav,
                    episodesWatched = existing?.episodesWatched ?: 0L,
                    userRating = existing?.userRating ?: 0.0
                ).onSuccess {
                    _toastMessage.value = if (newFav) "Added to Favourites" else "Removed from Favourites"
                }.onFailure { error ->
                    val msg = friendlyErrorMessage(error, "favourites")
                    _cloudSyncError.value = msg
                    _toastMessage.value = msg
                }
            } finally {
                _mutatingAnimeIds.update { it - anime.id }
            }
        }
    }

    fun removeFromLibrary(animeId: String) {
        _mutatingAnimeIds.update { it + animeId }
        viewModelScope.launch {
            try {
                repository.removeLibraryEntry(currentUserId, animeId)
                    .onSuccess { _toastMessage.value = "Removed from Watchlist" }
                    .onFailure { error ->
                        val msg = friendlyErrorMessage(error, "watchlist")
                        _cloudSyncError.value = msg
                        _toastMessage.value = msg
                    }
            } finally {
                _mutatingAnimeIds.update { it - animeId }
            }
        }
    }

    fun updateEpisodeProgress(anime: AnimeSeries, episode: Episode, posMs: Long, durationMs: Long) {
        viewModelScope.launch {
            repository.saveWatchProgress(currentUserId, anime, episode, posMs, durationMs)
            val existing = libraryEntries.value.firstOrNull { it.animeId == anime.id }
            val completed = durationMs > 0L && posMs >= (durationMs * 0.9).toLong()
            if (completed && (existing == null || existing.episodesWatched < episode.episodeNumber)) {
                repository.upsertLibraryEntry(
                    userId = currentUserId,
                    anime = anime,
                    status = if (episode.episodeNumber >= anime.totalEpisodes) LibraryStatus.COMPLETED else LibraryStatus.WATCHING,
                    favorite = existing?.favorite ?: false,
                    episodesWatched = episode.episodeNumber,
                    userRating = existing?.userRating ?: 0.0
                )
            } else if (existing == null && posMs > 3000L) {
                repository.upsertLibraryEntry(
                    userId = currentUserId,
                    anime = anime,
                    status = LibraryStatus.WATCHING,
                    favorite = false,
                    episodesWatched = 0L,
                    userRating = 0.0
                )
            }
        }
    }

    fun updateProfile(
        displayName: String,
        bio: String,
        avatarUrl: String?,
        quality: String,
        subtitle: String,
        speed: Double
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.updateUserProfile(currentUserId, displayName, bio, avatarUrl, quality, subtitle, speed)
                    .onSuccess { _toastMessage.value = "Profile saved" }
                    .onFailure { _toastMessage.value = friendlyErrorMessage(it, "profile") }
            } finally {
                _isBusy.value = false
            }
        }
    }

    // --- Admin Actions ---

    fun seedCatalogToCloud() {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.seedSampleCatalogToCloud()
                    .onSuccess { count -> _toastMessage.value = "Synced $count anime titles & categories to Firestore" }
                    .onFailure { _toastMessage.value = friendlyErrorMessage(it, "catalog sync") }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveAnime(anime: AnimeSeries, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.saveAnime(anime)
                    .onSuccess {
                        _toastMessage.value = "Saved \"${anime.titleEn}\""
                        onSaved()
                    }
                    .onFailure { _toastMessage.value = friendlyErrorMessage(it, "anime") }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun setAnimePublished(animeId: String, published: Boolean) {
        viewModelScope.launch {
            repository.setAnimePublished(animeId, published)
                .onSuccess {
                    _toastMessage.value = if (published) "Published to Home Screen" else "Moved to Draft (hidden from users)"
                }
                .onFailure { _toastMessage.value = friendlyErrorMessage(it, "publish status") }
        }
    }

    fun deleteAnime(animeId: String) {
        viewModelScope.launch {
            repository.deleteAnime(animeId)
                .onSuccess { _toastMessage.value = "Anime removed" }
                .onFailure { _toastMessage.value = friendlyErrorMessage(it, "anime") }
        }
    }

    fun saveEpisode(animeId: String, episode: Episode, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.saveEpisode(animeId, episode)
                    .onSuccess {
                        _toastMessage.value = "Saved S${episode.seasonNumber} E${episode.episodeNumber}"
                        onSaved()
                    }
                    .onFailure { _toastMessage.value = it.message ?: friendlyErrorMessage(it, "episode") }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun setEpisodePublished(animeId: String, episodeId: String, published: Boolean) {
        viewModelScope.launch {
            repository.setEpisodePublished(animeId, episodeId, published)
                .onSuccess {
                    _toastMessage.value = if (published) "Episode published" else "Episode unpublished"
                }
                .onFailure { _toastMessage.value = friendlyErrorMessage(it, "episode status") }
        }
    }

    fun deleteEpisode(animeId: String, episodeId: String) {
        viewModelScope.launch {
            repository.deleteEpisode(animeId, episodeId)
                .onSuccess { _toastMessage.value = "Episode deleted" }
                .onFailure { _toastMessage.value = friendlyErrorMessage(it, "episode") }
        }
    }

    fun uploadPosterImage(context: Context, animeId: String, uri: Uri, onUploaded: (String) -> Unit) {
        _uploadError.value = null
        _uploadProgress.value = 0f
        viewModelScope.launch {
            try {
                storageRepository.uploadPosterImage(
                    context = context,
                    animeId = animeId.ifBlank { "new_${System.currentTimeMillis()}" },
                    uri = uri,
                    onProgress = { pct -> _uploadProgress.value = pct }
                ).onSuccess { url ->
                    _toastMessage.value = "Poster uploaded to Firebase Storage"
                    onUploaded(url)
                }.onFailure { err ->
                    _uploadError.value = err.message ?: "Poster upload failed."
                }
            } finally {
                _uploadProgress.value = null
            }
        }
    }

    fun uploadEpisodeVideo(
        context: Context,
        animeId: String,
        seasonNumber: Long,
        episodeNumber: Long,
        uri: Uri,
        onUploaded: (String) -> Unit
    ) {
        _uploadError.value = null
        _uploadProgress.value = 0f
        viewModelScope.launch {
            try {
                storageRepository.uploadEpisodeVideo(
                    context = context,
                    animeId = animeId,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    uri = uri,
                    onProgress = { pct -> _uploadProgress.value = pct }
                ).onSuccess { url ->
                    _toastMessage.value = "Video uploaded to Firebase Storage"
                    onUploaded(url)
                }.onFailure { err ->
                    _uploadError.value = err.message ?: "Video upload failed."
                }
            } finally {
                _uploadProgress.value = null
            }
        }
    }

    fun saveCategory(category: AnimeCategory, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                repository.saveCategory(category)
                    .onSuccess {
                        _toastMessage.value = "Saved category \"${category.name}\""
                        onSaved()
                    }
                    .onFailure { _toastMessage.value = friendlyErrorMessage(it, "category") }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun toggleUserRole(target: UserProfile) {
        _toastMessage.value = "For security, admin roles are managed in Firebase Console (users/${target.userId.ifEmpty { target.id }} → role = \"ADMIN\")."
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun findAnimeById(animeId: String): AnimeSeries? =
        animeCatalog.value.firstOrNull { it.id == animeId }

    private fun unwrapOrThrow(error: Throwable, tag: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Stream error [$tag]", root)
        _cloudSyncError.value = friendlyErrorMessage(root, tag)
    }

    private fun friendlyErrorMessage(error: Throwable, context: String): String {
        val fsCode = (error as? FirebaseFirestoreException)?.code
            ?: generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()?.code
        return when (fsCode) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Access denied while syncing $context. Please sign in again."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Unable to reach cloud sync for $context. Check your connection and retry."
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Sync timed out for $context. Please tap Retry."
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Your session expired. Sign in again to sync $context."
            else -> "Could not sync $context. Please check your connection and try again."
        }
    }

    companion object {
        private const val TAG = "AnimeloopVM"
        private const val STOP_TIMEOUT = 5000L
    }
}
