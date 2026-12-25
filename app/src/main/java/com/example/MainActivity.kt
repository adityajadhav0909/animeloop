package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOut
import com.example.data.AnimeSeries
import com.example.data.AnimeloopRepository
import com.example.data.Episode
import com.example.data.LibraryStatus
import com.example.data.SampleCatalog
import com.example.ui.AnimeloopViewModel
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.screens.AnimeDetailsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.VideoPlayerScreen
import com.example.ui.theme.AnimeloopTheme
import com.example.ui.theme.LoopOrange
import com.example.ui.theme.LoopOrangeContainer
import com.example.ui.theme.LoopSurface
import com.example.ui.theme.LoopSurfaceRaised
import com.example.ui.theme.LoopTextMuted
import com.example.ui.theme.LoopVoid
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        setContent {
            AnimeloopTheme {
                AnimeloopRoot()
            }
        }
    }
}

private enum class MainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    EXPLORE("explore", "Explore", Icons.Rounded.Explore, Icons.Outlined.Explore),
    SEARCH("search", "Search", Icons.Rounded.Search, Icons.Outlined.Search),
    LIBRARY("library", "My List", Icons.Rounded.Bookmarks, Icons.Outlined.Bookmarks),
    PROFILE("profile", "Profile", Icons.Rounded.Person, Icons.Outlined.Person)
}

@Composable
private fun AnimeloopRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AnimeloopAuthenticatedApp(user = user)
        }
    }
}

@Composable
private fun AnimeloopAuthenticatedApp(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: AnimeloopViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AnimeloopViewModel(
                    repository = AnimeloopRepository(db),
                    currentUserId = user.uid
                )
            }
        }
    )

    val catalog by vm.animeCatalog.collectAsStateWithLifecycle()
    val adminCloudAnime by vm.adminCloudAnime.collectAsStateWithLifecycle()
    val adminEpisodes by vm.adminEpisodes.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val library by vm.libraryEntries.collectAsStateWithLifecycle()
    val watchHistory by vm.watchHistory.collectAsStateWithLifecycle()
    val searchHistory by vm.searchHistory.collectAsStateWithLifecycle()
    val searchResults by vm.searchResults.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedGenreFilter by vm.selectedGenreFilter.collectAsStateWithLifecycle()
    val selectedYearFilter by vm.selectedYearFilter.collectAsStateWithLifecycle()
    val searchSort by vm.searchSort.collectAsStateWithLifecycle()
    val userProfile by vm.userProfile.collectAsStateWithLifecycle()
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val isVerifyingAdmin by vm.isVerifyingAdmin.collectAsStateWithLifecycle()
    val adminVerificationError by vm.adminVerificationError.collectAsStateWithLifecycle()
    val uploadProgress by vm.uploadProgress.collectAsStateWithLifecycle()
    val uploadError by vm.uploadError.collectAsStateWithLifecycle()
    val selectedEpisodes by vm.selectedAnimeEpisodes.collectAsStateWithLifecycle()
    val adminUsers by vm.adminUsers.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val cloudSyncError by vm.cloudSyncError.collectAsStateWithLifecycle()
    val isCatalogLoading by vm.isCatalogLoading.collectAsStateWithLifecycle()
    val isLibraryLoading by vm.isLibraryLoading.collectAsStateWithLifecycle()
    val isSearchHistoryLoading by vm.isSearchHistoryLoading.collectAsStateWithLifecycle()
    val isEpisodesLoading by vm.isEpisodesLoading.collectAsStateWithLifecycle()
    val mutatingAnimeIds by vm.mutatingAnimeIds.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var exploreGenre by remember { mutableStateOf<String?>(null) }
    var detailsAnime by remember { mutableStateOf<AnimeSeries?>(null) }
    var playingState by remember { mutableStateOf<Pair<AnimeSeries, Episode>?>(null) }
    var resumePositionMs by remember { mutableLongStateOf(0L) }
    var showAdmin by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    fun episodesForAnime(anime: AnimeSeries): List<Episode> {
        val matchingRemote = selectedEpisodes.takeIf { it.isNotEmpty() && it.first().animeId == anime.id }
        return matchingRemote ?: SampleCatalog.episodesFor(anime)
    }

    fun openDetails(anime: AnimeSeries) {
        vm.loadEpisodesFor(anime)
        detailsAnime = anime
    }

    fun openPlayer(anime: AnimeSeries, episode: Episode, startPosMs: Long = 0L) {
        vm.loadEpisodesFor(anime)
        resumePositionMs = startPosMs
        playingState = anime to episode
    }

    fun openWatchNow(anime: AnimeSeries) {
        val eps = episodesForAnime(anime)
        val first = eps.firstOrNull() ?: return
        val prevPos = watchHistory.firstOrNull { it.episodeId == first.id && !it.completed }?.positionMs ?: 0L
        openPlayer(anime, first, prevPos)
    }

    // Secondary full-screen routes (take precedence over tabs)
    val activePlay = playingState
    val activeDetails = detailsAnime?.let { current ->
        catalog.firstOrNull { it.id == current.id } ?: current
    }

    Scaffold(
        containerColor = LoopVoid,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = LoopSurfaceRaised,
                    contentColor = Color.White,
                    actionColor = LoopOrange
                )
            }
        }
    ) { _ ->
        when {
            activePlay != null -> {
                val (anime, ep) = activePlay
                val epList = episodesForAnime(anime)
                VideoPlayerScreen(
                    anime = anime,
                    episodes = epList,
                    initialEpisode = ep,
                    initialPositionMs = resumePositionMs,
                    defaultQuality = userProfile?.preferredQuality ?: "1080p",
                    defaultSubtitle = userProfile?.preferredSubtitle ?: "English",
                    defaultSpeed = (userProfile?.preferredSpeed ?: 1.0).toFloat(),
                    onProgressSave = { playingEp, posMs, durMs ->
                        vm.updateEpisodeProgress(anime, playingEp, posMs, durMs)
                    },
                    onBack = { playingState = null }
                )
            }

            showAdmin && isAdmin -> {
                AdminDashboardScreen(
                    cloudAnime = adminCloudAnime,
                    categories = categories,
                    adminUsers = adminUsers,
                    adminEpisodes = adminEpisodes,
                    isBusy = isBusy,
                    uploadProgress = uploadProgress,
                    uploadError = uploadError,
                    onBack = { showAdmin = false },
                    onLoadUsers = { vm.loadAdminUsers() },
                    onLoadEpisodes = { aid -> vm.loadAdminEpisodes(aid) },
                    onSeedCatalog = { vm.seedCatalogToCloud() },
                    onSaveAnime = { a, done -> vm.saveAnime(a, done) },
                    onTogglePublishAnime = { aid, pub -> vm.setAnimePublished(aid, pub) },
                    onDeleteAnime = { id -> vm.deleteAnime(id) },
                    onSaveEpisode = { aid, ep, done -> vm.saveEpisode(aid, ep, done) },
                    onTogglePublishEpisode = { aid, eid, pub -> vm.setEpisodePublished(aid, eid, pub) },
                    onDeleteEpisode = { aid, eid -> vm.deleteEpisode(aid, eid) },
                    onSaveCategory = { cat, done -> vm.saveCategory(cat, done) },
                    onUploadPoster = { aid, uri, done -> vm.uploadPosterImage(context, aid, uri, done) },
                    onUploadVideo = { aid, s, e, uri, done -> vm.uploadEpisodeVideo(context, aid, s, e, uri, done) },
                    onClearUploadError = vm::clearUploadError
                )
            }

            showAdmin && !isAdmin -> {
                AdminLoginScreen(
                    currentEmail = user.email,
                    currentUid = user.uid,
                    isVerifying = isVerifyingAdmin,
                    errorMessage = adminVerificationError,
                    onVerifyAccess = { vm.verifyAdminAccess() },
                    onClearError = vm::clearAdminVerificationError,
                    onBack = {
                        vm.clearAdminVerificationError()
                        showAdmin = false
                    },
                    onAccountSwitched = {
                        vm.verifyAdminAccess()
                    }
                )
            }

            activeDetails != null -> {
                val libEntry = library.firstOrNull { it.animeId == activeDetails.id }
                val epList = episodesForAnime(activeDetails)
                AnimeDetailsScreen(
                    anime = activeDetails,
                    episodes = epList,
                    libraryEntry = libEntry,
                    watchHistory = watchHistory,
                    onBack = { detailsAnime = null },
                    onWatchEpisode = { ep ->
                        val prevPos = watchHistory.firstOrNull { it.episodeId == ep.id && !it.completed }?.positionMs ?: 0L
                        openPlayer(activeDetails, ep, prevPos)
                    },
                    onSetLibraryStatus = { status -> vm.setLibraryStatus(activeDetails, status) },
                    onRemoveFromLibrary = { vm.removeFromLibrary(activeDetails.id) },
                    onToggleFavorite = { vm.toggleFavorite(activeDetails) },
                    onGenreClick = { genre ->
                        detailsAnime = null
                        exploreGenre = genre
                        currentTab = MainTab.EXPLORE
                    },
                    isEpisodesLoading = isEpisodesLoading,
                    isUpdatingWatchlist = activeDetails.id in mutatingAnimeIds,
                    errorMessage = cloudSyncError,
                    onRetryEpisodes = { vm.retryCloudSync() },
                    onDismissError = vm::clearCloudError
                )
            }

            else -> {
                BackHandler(enabled = currentTab != MainTab.HOME) {
                    currentTab = MainTab.HOME
                }
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useRail = maxWidth >= 600.dp
                    Row(modifier = Modifier.fillMaxSize()) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = LoopSurface,
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .border(1.dp, Color.White.copy(alpha = 0.06f))
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = LoopOrange,
                                            selectedTextColor = LoopOrange,
                                            indicatorColor = LoopOrangeContainer,
                                            unselectedIconColor = LoopTextMuted,
                                            unselectedTextColor = LoopTextMuted
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.route}")
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (currentTab) {
                                MainTab.HOME -> HomeScreen(
                                    catalog = catalog,
                                    categories = categories,
                                    library = library,
                                    history = watchHistory,
                                    onAnimeClick = ::openDetails,
                                    onWatchNow = ::openWatchNow,
                                    onToggleWatchlist = { anime ->
                                        if (library.any { it.animeId == anime.id }) {
                                            vm.removeFromLibrary(anime.id)
                                        } else {
                                            vm.setLibraryStatus(anime, LibraryStatus.PLAN_TO_WATCH)
                                        }
                                    },
                                    onResumeHistory = { entry ->
                                        val anime = vm.findAnimeById(entry.animeId) ?: SampleCatalog.animeList.first()
                                        val ep = SampleCatalog.episodesFor(anime).firstOrNull { it.episodeNumber == entry.episodeNumber }
                                            ?: SampleCatalog.episodesFor(anime).first()
                                        openPlayer(anime, ep, if (entry.completed) 0L else entry.positionMs)
                                    },
                                    onGenreClick = { genre ->
                                        exploreGenre = genre
                                        currentTab = MainTab.EXPLORE
                                    },
                                    onOpenSearch = { currentTab = MainTab.SEARCH },
                                    onOpenExplore = {
                                        exploreGenre = null
                                        currentTab = MainTab.EXPLORE
                                    },
                                    isLoading = isCatalogLoading,
                                    mutatingAnimeIds = mutatingAnimeIds,
                                    errorMessage = cloudSyncError,
                                    onRetry = vm::retryCloudSync,
                                    onDismissError = vm::clearCloudError
                                )

                                MainTab.EXPLORE -> ExploreScreen(
                                    catalog = catalog,
                                    categories = categories,
                                    selectedGenre = exploreGenre,
                                    onGenreSelect = { exploreGenre = it },
                                    onAnimeClick = ::openDetails,
                                    isLoading = isCatalogLoading,
                                    errorMessage = cloudSyncError,
                                    onRetry = vm::retryCloudSync,
                                    onDismissError = vm::clearCloudError
                                )

                                MainTab.SEARCH -> SearchScreen(
                                    query = searchQuery,
                                    selectedGenre = selectedGenreFilter,
                                    selectedYear = selectedYearFilter,
                                    sortOption = searchSort,
                                    results = searchResults,
                                    allAnime = catalog,
                                    categories = categories,
                                    history = searchHistory,
                                    onQueryChange = vm::setSearchQuery,
                                    onCommitSearch = vm::commitSearchHistory,
                                    onDeleteHistory = vm::deleteSearchHistory,
                                    onGenreChange = vm::setGenreFilter,
                                    onYearChange = vm::setYearFilter,
                                    onSortChange = vm::setSearchSort,
                                    onResetFilters = vm::resetSearchFilters,
                                    onAnimeClick = ::openDetails,
                                    isLoading = isCatalogLoading || isSearchHistoryLoading,
                                    errorMessage = cloudSyncError,
                                    onRetry = vm::retryCloudSync,
                                    onDismissError = vm::clearCloudError
                                )

                                MainTab.LIBRARY -> LibraryScreen(
                                    library = library,
                                    catalog = catalog,
                                    onAnimeClick = ::openDetails,
                                    onChangeStatus = vm::setLibraryStatus,
                                    onToggleFavorite = vm::toggleFavorite,
                                    onRemove = vm::removeFromLibrary,
                                    isLoading = isLibraryLoading,
                                    errorMessage = cloudSyncError,
                                    onRetry = vm::retryCloudSync,
                                    onDismissError = vm::clearCloudError,
                                    onBrowseAnime = {
                                        exploreGenre = null
                                        currentTab = MainTab.EXPLORE
                                    }
                                )

                                MainTab.PROFILE -> ProfileScreen(
                                    userEmail = user.email,
                                    fallbackName = user.displayName,
                                    fallbackPhotoUrl = user.photoUrl?.toString(),
                                    profile = userProfile,
                                    library = library,
                                    history = watchHistory,
                                    isAdmin = isAdmin,
                                    onSaveProfile = vm::updateProfile,
                                    onOpenAdmin = { showAdmin = true },
                                    onResumeHistory = { entry ->
                                        val anime = vm.findAnimeById(entry.animeId) ?: SampleCatalog.animeList.first()
                                        val ep = SampleCatalog.episodesFor(anime).firstOrNull { it.episodeNumber == entry.episodeNumber }
                                            ?: SampleCatalog.episodesFor(anime).first()
                                        openPlayer(anime, ep, if (entry.completed) 0L else entry.positionMs)
                                    },
                                    onSignOut = {
                                        signOut(credentialManager = credentialManager, scope = scope)
                                    }
                                )
                            }

                            if (!useRail) {
                                NavigationBar(
                                    containerColor = LoopSurface.copy(alpha = 0.96f),
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .border(
                                            width = 1.dp,
                                            color = Color.White.copy(alpha = 0.08f),
                                            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
                                        )
                                        .windowInsetsPadding(WindowInsets.navigationBars)
                                ) {
                                    MainTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            },
                                            label = {
                                                Text(
                                                    text = tab.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1
                                                )
                                            },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = LoopOrange,
                                                selectedTextColor = LoopOrange,
                                                indicatorColor = LoopOrangeContainer,
                                                unselectedIconColor = LoopTextMuted,
                                                unselectedTextColor = LoopTextMuted
                                            ),
                                            modifier = Modifier.testTag("nav_${tab.route}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
