package com.zaaam.Zmusic.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoodBad
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.zaaam.Zmusic.data.UpdateCheckState
import com.zaaam.Zmusic.data.UpdateChecker
import com.zaaam.Zmusic.model.Song
import com.zaaam.Zmusic.ui.about.AboutScreen
import com.zaaam.Zmusic.ui.about.DevScreen
import com.zaaam.Zmusic.ui.artist.ArtistScreen
import com.zaaam.Zmusic.ui.artist.ArtistViewModel
import com.zaaam.Zmusic.ui.glass.GlassMiniPlayerBar
import com.zaaam.Zmusic.ui.glass.GlassPanel
import com.zaaam.Zmusic.ui.glass.GlassTabBar
import com.zaaam.Zmusic.ui.glass.glassSpringClickable
import com.zaaam.Zmusic.ui.glass.rememberExtractedAccent
import androidx.compose.ui.graphics.Brush
import javax.inject.Inject
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.haze
import com.zaaam.Zmusic.ui.equalizer.EqualizerScreen
import com.zaaam.Zmusic.ui.equalizer.EqualizerViewModel
import com.zaaam.Zmusic.ui.home.HomeNavActions
import com.zaaam.Zmusic.ui.home.HomeScreen
import com.zaaam.Zmusic.ui.home.HomeViewModel
import com.zaaam.Zmusic.ui.library.LibraryScreen
import com.zaaam.Zmusic.ui.library.LibraryViewModel
import com.zaaam.Zmusic.ui.library.PlaylistDetailScreen
import com.zaaam.Zmusic.ui.library.PlaylistDetailViewModel
import com.zaaam.Zmusic.ui.mood.MoodScreen
import com.zaaam.Zmusic.ui.mood.MoodViewModel
import com.zaaam.Zmusic.ui.player.PlayerScreen
import com.zaaam.Zmusic.ui.player.PlayerViewModel
import com.zaaam.Zmusic.ui.search.SearchScreen
import com.zaaam.Zmusic.ui.search.SearchViewModel
import com.zaaam.Zmusic.ui.settings.SettingsScreen
import com.zaaam.Zmusic.ui.settings.SettingsViewModel
import com.zaaam.Zmusic.ui.smartplaylist.SmartPlaylistScreen
import com.zaaam.Zmusic.ui.smartplaylist.SmartPlaylistViewModel
import com.zaaam.Zmusic.ui.stats.StatsScreen
import com.zaaam.Zmusic.ui.stats.StatsViewModel
import com.zaaam.Zmusic.ui.trending.TrendingScreen
import com.zaaam.Zmusic.ui.trending.TrendingViewModel
import com.zaaam.Zmusic.ui.recent.RecentlyPlayedScreen
import com.zaaam.Zmusic.ui.recent.RecentlyPlayedViewModel
import com.zaaam.Zmusic.ui.explore.ExploreScreen
import com.zaaam.Zmusic.ui.explore.ExploreViewModel
import com.zaaam.Zmusic.ui.wrapped.WrappedScreen
import com.zaaam.Zmusic.ui.wrapped.WrappedViewModel
import com.zaaam.Zmusic.ui.theme.FloatingNavBg
import com.zaaam.Zmusic.ui.theme.FloatingNavBorder
import com.zaaam.Zmusic.ui.theme.NavActiveGlow
import com.zaaam.Zmusic.ui.theme.ZmusicTheme
import dagger.hilt.android.AndroidEntryPoint

sealed class Screen(val route: String, val label: String) {
    object Home          : Screen("home", "Home")
    object Search        : Screen("search", "Cari")
    object Library       : Screen("library", "Koleksi")
    object Stats         : Screen("stats", "Statistik")
    object Mood          : Screen("mood", "Mood")
    object Player        : Screen("player", "Player")
    object PlaylistDetail: Screen("playlist/{playlistId}", "Playlist")
    object About         : Screen("about", "Tentang")
    object Dev           : Screen("dev", "Pengembang")
    object Settings      : Screen("settings", "Pengaturan")
    object Trending      : Screen("trending", "Trending")
    object RecentlyPlayed: Screen("recently_played", "Riwayat")
    object Explore       : Screen("explore", "Jelajahi")
    // ── NEW v2.0.0 ──
    object Equalizer     : Screen("equalizer", "Equalizer")
    object Artist        : Screen("artist/{artistName}", "Artis")
    object SmartPlaylist : Screen("smart_playlist", "Smart Playlist")
    object Wrapped       : Screen("wrapped", "Wrapped")
}

// Nav items with selected/unselected icon pairs
data class NavItem(
    val screen: Screen,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val label: String,
    val showLabel: Boolean = false // only Koleksi shows label
)

val bottomNavItems = listOf(
    NavItem(Screen.Home,    Icons.Default.Home,       Icons.Outlined.Home,       "Home"),
    NavItem(Screen.Search,  Icons.Default.Search,     Icons.Outlined.Search,     "Cari"),
    NavItem(Screen.Library, Icons.Default.Favorite,   Icons.Outlined.FavoriteBorder, "Koleksi", showLabel = true),
    NavItem(Screen.Stats,   Icons.Default.ShowChart,  Icons.Default.ShowChart,   "Statistik"),
    NavItem(Screen.Mood,    Icons.Default.Person,     Icons.Outlined.Person,     "Mood")
)

private val SmoothSlideEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

private fun tabIndexOf(route: String?): Int = when (route) {
    Screen.Home.route    -> 0
    Screen.Search.route  -> 1
    Screen.Library.route -> 2
    Screen.Stats.route   -> 3
    Screen.Mood.route    -> 4
    else                 -> -1
}

private val hideBottomBarRoutes = setOf(
    Screen.Player.route,
    Screen.About.route,
    Screen.Dev.route,
    Screen.Settings.route,
    Screen.Equalizer.route,
    "artist/{artistName}",
    Screen.SmartPlaylist.route,
    Screen.Wrapped.route
)

// Routes that show bottom bar but are sub-pages (for back navigation)
private val subPageRoutes = setOf(
    Screen.Trending.route,
    Screen.RecentlyPlayed.route,
    Screen.Explore.route
)

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject lateinit var updateChecker: UpdateChecker

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* hasil izin notifikasi ditangani sistem */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            ZmusicTheme {
                ZmusicApp(updateChecker = updateChecker)
            }
        }
    }
}

@Composable
fun ZmusicApp(updateChecker: UpdateChecker) {
    val navController    = rememberNavController()
    val playerViewModel  : PlayerViewModel  = hiltViewModel()
    val libraryViewModel : LibraryViewModel = hiltViewModel()
    val context          = LocalContext.current
    // Liquid Glass: satu HazeState di level Scaffold — sumber blur untuk nav + miniplayer
    val hazeState = remember { HazeState() }

    // Auto cek update dari GitHub Releases sekali per sesi (non-blocking)
    val updateState by updateChecker.state.collectAsState()
    var updateDismissed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        updateChecker.checkForUpdate(force = false)
    }

    val currentQueue by playerViewModel.queueManager.queue.collectAsState()
    val currentIndex by playerViewModel.queueManager.currentIndex.collectAsState()
    val song         =  currentQueue.getOrNull(currentIndex)
    val isPlaying    by playerViewModel.isPlaying.collectAsState()
    val progress     by playerViewModel.progress.collectAsState()

    var songToAddToPlaylist by remember { mutableStateOf<Song?>(null) }
    val playlists           by libraryViewModel.playlists.collectAsState()

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination =  navBackStackEntry?.destination
    val hideBottomBar      =  currentDestination?.route in hideBottomBarRoutes
    // Accent dinamis tab aktif — dari lagu yang diputar (fallback #FF375F)
    val tabAccent = rememberExtractedAccent(song?.thumbnailUrl)
    val navigateToPlayer: () -> Unit = {
        navController.navigate(Screen.Player.route) {
            launchSingleTop = true
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController    = navController,
            startDestination = Screen.Home.route,
            modifier         = Modifier
                .fillMaxSize()
                .haze(hazeState),
            // Transisi geser (directional slide) mulus — tab geser kiri/kanan sesuai urutan,
            // sub-halaman push/pop horizontal, dan Player slide vertikal dari bawah.
            enterTransition = {
                val fromRoute = initialState.destination.route
                val toRoute   = targetState.destination.route
                val fromTab   = tabIndexOf(fromRoute)
                val toTab     = tabIndexOf(toRoute)

                when {
                    toRoute == Screen.Player.route -> {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Up,
                            animationSpec = tween(340, easing = SmoothSlideEasing)
                        ) + fadeIn(tween(180))
                    }
                    fromTab >= 0 && toTab >= 0 && fromTab != toTab -> {
                        val dir = if (toTab > fromTab) {
                            AnimatedContentTransitionScope.SlideDirection.Left
                        } else {
                            AnimatedContentTransitionScope.SlideDirection.Right
                        }
                        slideIntoContainer(
                            towards = dir,
                            animationSpec = tween(300, easing = SmoothSlideEasing)
                        ) + fadeIn(tween(200))
                    }
                    else -> {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Left,
                            animationSpec = tween(320, easing = SmoothSlideEasing)
                        ) + fadeIn(tween(180))
                    }
                }
            },
            exitTransition = {
                val fromRoute = initialState.destination.route
                val toRoute   = targetState.destination.route
                val fromTab   = tabIndexOf(fromRoute)
                val toTab     = tabIndexOf(toRoute)

                when {
                    toRoute == Screen.Player.route -> {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Up,
                            animationSpec = tween(340, easing = SmoothSlideEasing),
                            targetOffset = { it / 12 }
                        ) + fadeOut(tween(300))
                    }
                    fromTab >= 0 && toTab >= 0 && fromTab != toTab -> {
                        val dir = if (toTab > fromTab) {
                            AnimatedContentTransitionScope.SlideDirection.Left
                        } else {
                            AnimatedContentTransitionScope.SlideDirection.Right
                        }
                        slideOutOfContainer(
                            towards = dir,
                            animationSpec = tween(300, easing = SmoothSlideEasing)
                        ) + fadeOut(tween(220))
                    }
                    else -> {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Left,
                            animationSpec = tween(320, easing = SmoothSlideEasing),
                            targetOffset = { it / 3 }
                        ) + fadeOut(tween(240))
                    }
                }
            },
            popEnterTransition = {
                val fromRoute = initialState.destination.route
                val toRoute   = targetState.destination.route
                val fromTab   = tabIndexOf(fromRoute)
                val toTab     = tabIndexOf(toRoute)

                when {
                    fromRoute == Screen.Player.route -> {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Down,
                            animationSpec = tween(300, easing = SmoothSlideEasing),
                            initialOffset = { it / 12 }
                        ) + fadeIn(tween(200))
                    }
                    fromTab >= 0 && toTab >= 0 && fromTab != toTab -> {
                        val dir = if (toTab > fromTab) {
                            AnimatedContentTransitionScope.SlideDirection.Left
                        } else {
                            AnimatedContentTransitionScope.SlideDirection.Right
                        }
                        slideIntoContainer(
                            towards = dir,
                            animationSpec = tween(300, easing = SmoothSlideEasing)
                        ) + fadeIn(tween(200))
                    }
                    else -> {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Right,
                            animationSpec = tween(300, easing = SmoothSlideEasing),
                            initialOffset = { it / 3 }
                        ) + fadeIn(tween(200))
                    }
                }
            },
            popExitTransition = {
                val fromRoute = initialState.destination.route
                val toRoute   = targetState.destination.route
                val fromTab   = tabIndexOf(fromRoute)
                val toTab     = tabIndexOf(toRoute)

                when {
                    fromRoute == Screen.Player.route -> {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Down,
                            animationSpec = tween(300, easing = SmoothSlideEasing)
                        ) + fadeOut(tween(240))
                    }
                    fromTab >= 0 && toTab >= 0 && fromTab != toTab -> {
                        val dir = if (toTab > fromTab) {
                            AnimatedContentTransitionScope.SlideDirection.Left
                        } else {
                            AnimatedContentTransitionScope.SlideDirection.Right
                        }
                        slideOutOfContainer(
                            towards = dir,
                            animationSpec = tween(300, easing = SmoothSlideEasing)
                        ) + fadeOut(tween(220))
                    }
                    else -> {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Right,
                            animationSpec = tween(300, easing = SmoothSlideEasing)
                        ) + fadeOut(tween(220))
                    }
                }
            }
        ) {
            composable(Screen.Home.route) {
                val homeViewModel: HomeViewModel = hiltViewModel()
                HomeScreen(
                    viewModel       = homeViewModel,
                    onSongClick     = { clickedSong, queue ->
                        playerViewModel.playSong(clickedSong, queue, autoShuffle = true)
                        navController.navigate(Screen.Player.route) { launchSingleTop = true }
                    },
                    onSongLongClick = { clickedSong -> songToAddToPlaylist = clickedSong },
                    navActions      = HomeNavActions(
                        onAboutClick    = { navController.navigate(Screen.About.route) },
                        onDevPageClick  = { navController.navigate(Screen.Dev.route) },
                        onSettingsClick = { navController.navigate(Screen.Settings.route) },
                        // Quick Access navigation callbacks
                        onSearchClick   = {
                            navController.navigate(Screen.Search.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true; restoreState = true
                            }
                        },
                        onLibraryClick  = {
                            navController.navigate(Screen.Library.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true; restoreState = true
                            }
                        },
                        onMoodClick     = {
                            navController.navigate(Screen.Mood.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true; restoreState = true
                            }
                        },
                        onStatsClick    = {
                            navController.navigate(Screen.Stats.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true; restoreState = true
                            }
                        },
                        // View > dedicated page callbacks
                        onViewTrending  = { navController.navigate(Screen.Trending.route) },
                        onViewRecent    = { navController.navigate(Screen.RecentlyPlayed.route) },
                        onViewExplore   = { navController.navigate(Screen.Explore.route) }
                    )
                )
            }

            composable(Screen.Search.route) {
                val searchViewModel: SearchViewModel = hiltViewModel()
                SearchScreen(
                    viewModel       = searchViewModel,
                    onSongClick     = { clickedSong, queue ->
                        playerViewModel.playSong(clickedSong, queue, autoShuffle = true)
                        navController.navigate(Screen.Player.route) { launchSingleTop = true }
                    },
                    onSongLongClick = { clickedSong -> songToAddToPlaylist = clickedSong }
                )
            }

            composable(Screen.Mood.route) {
                val moodViewModel: MoodViewModel = hiltViewModel()
                MoodScreen(
                    viewModel       = moodViewModel,
                    onSongClick     = { clickedSong, queue, moodName ->
                        playerViewModel.playSong(clickedSong, queue, moodHint = moodName, autoShuffle = true)
                        navController.navigate(Screen.Player.route) { launchSingleTop = true }
                    },
                    onSongLongClick = { clickedSong -> songToAddToPlaylist = clickedSong }
                )
            }

            composable(Screen.Library.route) {
                LibraryScreen(
                    viewModel                  = libraryViewModel,
                    onPlaylistClick            = { playlistId ->
                        navController.navigate("playlist/$playlistId")
                    },
                    onSongClick                = { clickedSong, queue ->
                        playerViewModel.playSong(clickedSong, queue)
                        navController.navigate(Screen.Player.route) { launchSingleTop = true }
                    },
                    onSongLongClick            = { clickedSong -> songToAddToPlaylist = clickedSong },
                    onNavigateToSmartPlaylist  = { navController.navigate(Screen.SmartPlaylist.route) }
                )
            }

            composable(
                route     = "playlist/{playlistId}",
                arguments = listOf(navArgument("playlistId") { type = NavType.LongType })
            ) {
                val detailViewModel: PlaylistDetailViewModel = hiltViewModel()
                PlaylistDetailScreen(
                    viewModel      = detailViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onSongClick    = { clickedSong, songs ->
                        playerViewModel.playPlaylistShuffled(songs, clickedSong)
                        navController.navigate(Screen.Player.route) { launchSingleTop = true }
                    },
                    onPlayAll      = { songs ->
                        if (songs.isNotEmpty()) {
                            playerViewModel.playSong(songs.first(), songs)
                            navController.navigate(Screen.Player.route) { launchSingleTop = true }
                        }
                    },
                    onShuffleAll   = { songs ->
                        if (songs.isNotEmpty()) {
                            playerViewModel.playPlaylistShuffled(songs)
                            navController.navigate(Screen.Player.route) { launchSingleTop = true }
                        }
                    }
                )
            }

            composable(Screen.Stats.route) {
                val statsViewModel: StatsViewModel = hiltViewModel()
                StatsScreen(
                    viewModel = statsViewModel,
                    onOpenWrapped = { navController.navigate(Screen.Wrapped.route) { launchSingleTop = true } }
                )
            }

            composable(Screen.Wrapped.route) {
                val wrappedViewModel: WrappedViewModel = hiltViewModel()
                WrappedScreen(
                    viewModel      = wrappedViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Player.route) {
                PlayerScreen(
                    viewModel             = playerViewModel,
                    onNavigateBack        = { navController.popBackStack() },
                    onNavigateToEqualizer = { navController.navigate(Screen.Equalizer.route) { launchSingleTop = true } },
                    onNavigateToArtist    = { artistName ->
                        if (artistName.isNotBlank()) {
                            navController.navigate("artist/${Uri.encode(artistName)}")
                        }
                    }
                )
            }

            // ── NEW v2.0.0 Routes ──────────────────────────────────────
            composable(Screen.Equalizer.route) {
                val equalizerViewModel: EqualizerViewModel = hiltViewModel()
                EqualizerScreen(
                    viewModel      = equalizerViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            composable(
                route     = "artist/{artistName}",
                arguments = listOf(navArgument("artistName") { type = NavType.StringType })
            ) { backStackEntry ->
                val artistViewModel: ArtistViewModel = hiltViewModel()
                // Navigation Compose sudah otomatis decode URI argument — jangan double-decode
                val artistName = backStackEntry.arguments?.getString("artistName").orEmpty()
                LaunchedEffect(artistName) {
                    if (artistName.isNotBlank()) artistViewModel.loadArtist(artistName)
                }
                ArtistScreen(
                    viewModel       = artistViewModel,
                    onSongClick     = { clickedSong, queue ->
                        playerViewModel.playSong(clickedSong, queue)
                        navController.navigate(Screen.Player.route) { launchSingleTop = true }
                    },
                    onSongLongClick = { clickedSong -> songToAddToPlaylist = clickedSong },
                    onNavigateBack  = { navController.popBackStack() }
                )
            }

            composable(Screen.SmartPlaylist.route) {
                val spViewModel: SmartPlaylistViewModel = hiltViewModel()
                SmartPlaylistScreen(
                    viewModel       = spViewModel,
                    onSongClick     = { clickedSong, queue ->
                        playerViewModel.playSong(clickedSong, queue)
                        navController.navigate(Screen.Player.route) { launchSingleTop = true }
                    },
                    onSongLongClick = { clickedSong -> songToAddToPlaylist = clickedSong },
                    onNavigateBack  = { navController.popBackStack() }
                )
            }

            // ── NEW: Dedicated View pages ──────────────────────────────
            composable(Screen.Trending.route) {
                val trendingViewModel: TrendingViewModel = hiltViewModel()
                TrendingScreen(
                    viewModel       = trendingViewModel,
                    onSongClick     = { clickedSong, queue ->
                        playerViewModel.playSong(clickedSong, queue, autoShuffle = true)
                        navController.navigate(Screen.Player.route) { launchSingleTop = true }
                    },
                    onSongLongClick = { clickedSong -> songToAddToPlaylist = clickedSong },
                    onBack          = { navController.popBackStack() }
                )
            }

            composable(Screen.RecentlyPlayed.route) {
                val recentViewModel: RecentlyPlayedViewModel = hiltViewModel()
                RecentlyPlayedScreen(
                    viewModel       = recentViewModel,
                    onSongClick     = { clickedSong: Song, queue: List<Song> ->
                        playerViewModel.playSong(clickedSong, queue, autoShuffle = true)
                        navController.navigate(Screen.Player.route) { launchSingleTop = true }
                    },
                    onSongLongClick = { clickedSong: Song -> songToAddToPlaylist = clickedSong },
                    onBack          = { navController.popBackStack() }
                )
            }

            composable(Screen.Explore.route) {
                val exploreViewModel: ExploreViewModel = hiltViewModel()
                ExploreScreen(
                    viewModel       = exploreViewModel,
                    onSongClick     = { clickedSong, queue ->
                        playerViewModel.playSong(clickedSong, queue, autoShuffle = true)
                        navController.navigate(Screen.Player.route) { launchSingleTop = true }
                    },
                    onSongLongClick = { clickedSong -> songToAddToPlaylist = clickedSong },
                    onBack          = { navController.popBackStack() }
                )
            }

            composable(Screen.About.route) {
                AboutScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onDevPageClick = { navController.navigate(Screen.Dev.route) }
                )
            }

            composable(Screen.Dev.route) {
                DevScreen(onNavigateBack = { navController.popBackStack() })
            }

            composable(Screen.Settings.route) {
                val settingsViewModel: SettingsViewModel = hiltViewModel()
                SettingsScreen(
                    viewModel      = settingsViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }

        // Floating Liquid Glass overlay — slide mulus keluar/masuk saat buka Player/subpage
        AnimatedVisibility(
            visible = !hideBottomBar,
            enter = slideInVertically(
                animationSpec = tween(280, easing = SmoothSlideEasing),
                initialOffsetY = { it }
            ) + fadeIn(tween(200)),
            exit = slideOutVertically(
                animationSpec = tween(240, easing = SmoothSlideEasing),
                targetOffsetY = { it }
            ) + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier.navigationBarsPadding()
            ) {
                AnimatedVisibility(
                    visible = song != null,
                    enter = slideInVertically(
                        animationSpec = tween(260, easing = SmoothSlideEasing),
                        initialOffsetY = { it / 2 }
                    ) + fadeIn(tween(200)),
                    exit = slideOutVertically(
                        animationSpec = tween(200, easing = SmoothSlideEasing),
                        targetOffsetY = { it / 2 }
                    ) + fadeOut(tween(150))
                ) {
                    song?.let { activeSong ->
                        GlassMiniPlayerBar(
                            currentSong       = activeSong,
                            isPlaying         = isPlaying,
                            progress          = progress,
                            onPlayPauseClick  = { playerViewModel.togglePlayPause() },
                            onNextClick       = { playerViewModel.skipNext() },
                            onPreviousClick   = { playerViewModel.skipPrevious() },
                            onBarClick        = navigateToPlayer,
                            hazeState         = hazeState
                        )
                    }
                }

                GlassTabBar(
                    currentRoute = currentDestination?.route,
                    hazeState = hazeState,
                    accent = tabAccent,
                    onItemClick = { route ->
                        if (currentDestination?.route == route) return@GlassTabBar
                        val screen = bottomNavItems.firstOrNull { it.screen.route == route }?.screen
                            ?: Screen.Home
                        navController.navigate(screen.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState    = true
                        }
                    }
                )
            }
        }

        // ── Auto Update Liquid Glass Sheet (GitHub Releases) ───────────────
        val availableUpdate = (updateState as? UpdateCheckState.UpdateAvailable)?.info
        val showUpdateSheet = availableUpdate != null && !updateDismissed
        AnimatedVisibility(
            visible = showUpdateSheet,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { updateDismissed = true }
            )
        }
        AnimatedVisibility(
            visible = showUpdateSheet,
            enter = slideInVertically(
                animationSpec = tween(320, easing = SmoothSlideEasing),
                initialOffsetY = { it }
            ) + fadeIn(tween(200)),
            exit = slideOutVertically(
                animationSpec = tween(250, easing = SmoothSlideEasing),
                targetOffsetY = { it }
            ) + fadeOut(tween(160)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            availableUpdate?.let { info ->
                GlassPanel(
                    hazeState = hazeState,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    containerColor = Color(0xFF14111D).copy(alpha = 0.90f),
                    borderColor = Color.White.copy(alpha = 0.16f),
                    borderWidth = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { /* consume */ }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(40.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.24f))
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFF8E59F8), Color(0xFFFF4D8D))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.SystemUpdate,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Pembaruan Zmusic ${info.tagName}",
                                    color = Color(0xFFF5F5F7),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Versi terbaru tersedia di GitHub Releases",
                                    color = Color(0xFFA0A0A8),
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Text(
                            text = info.releaseNotes.take(280),
                            color = Color(0xFFD6D2E4),
                            fontSize = 13.sp,
                            maxLines = 5,
                            lineHeight = 19.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .glassSpringClickable { updateDismissed = true }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                    .padding(vertical = 13.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Nanti",
                                    color = Color(0xFFF5F5F7),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1.35f)
                                    .glassSpringClickable {
                                        updateDismissed = true
                                        try {
                                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(info.downloadUrl))
                                            context.startActivity(intent)
                                        } catch (_: Exception) { }
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(0xFFB64BFF), Color(0xFFFF4D8D))
                                        )
                                    )
                                    .padding(vertical = 13.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Unduh Update",
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }

    // Dialog: Tambah lagu ke playlist
    songToAddToPlaylist?.let { songToAdd ->
        if (playlists.isEmpty()) {
            AlertDialog(
                onDismissRequest = { songToAddToPlaylist = null },
                title   = { Text("Belum Ada Playlist") },
                text    = { Text("Buat playlist dulu di tab Perpustakaan.") },
                confirmButton = {
                    TextButton(onClick = {
                        songToAddToPlaylist = null
                        navController.navigate(Screen.Library.route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState    = true
                        }
                    }) { Text("Buat Playlist") }
                },
                dismissButton = {
                    TextButton(onClick = { songToAddToPlaylist = null }) { Text("Batal") }
                }
            )
        } else {
            AlertDialog(
                onDismissRequest = { songToAddToPlaylist = null },
                title = { Text("Tambah ke Playlist") },
                text  = {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        playlists.forEach { playlist ->
                            TextButton(
                                onClick = {
                                    libraryViewModel.addSongToPlaylist(playlist.id, songToAdd)
                                    songToAddToPlaylist = null
                                    Toast.makeText(
                                        context,
                                        "\"${songToAdd.title}\" ditambahkan ke ${playlist.name}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            ) {
                                Text(
                                    text  = playlist.name,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { songToAddToPlaylist = null }) { Text("Batal") }
                }
            )
        }
    }
}
// Nav lama dihapus — diganti ui.glass.GlassTabBar (tahap 3).
