package com.zaaam.Ztube.ui

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.zaaam.Ztube.data.LibraryRepository
import com.zaaam.Ztube.data.NowPlaying
import com.zaaam.Ztube.service.PlaybackService
import com.zaaam.Ztube.ui.components.MiniPlayer
import com.zaaam.Ztube.ui.home.HomeScreen
import com.zaaam.Ztube.ui.home.HomeViewModel
import com.zaaam.Ztube.ui.library.LibraryScreen
import com.zaaam.Ztube.ui.library.LibraryViewModel
import com.zaaam.Ztube.ui.library.PlaylistDetailScreen
import com.zaaam.Ztube.ui.library.PlaylistDetailViewModel
import com.zaaam.Ztube.ui.player.PlayerScreen
import com.zaaam.Ztube.ui.player.PlayerViewModel
import com.zaaam.Ztube.ui.profile.ProfileScreen
import com.zaaam.Ztube.ui.profile.ProfileViewModel
import com.zaaam.Ztube.ui.search.SearchScreen
import com.zaaam.Ztube.ui.search.SearchViewModel
import com.zaaam.Ztube.ui.shorts.ShortsScreen
import com.zaaam.Ztube.ui.subscription.SubscriptionScreen
import com.zaaam.Ztube.ui.theme.Bg0
import com.zaaam.Ztube.ui.theme.TextFaint
import com.zaaam.Ztube.ui.theme.Violet
import com.zaaam.Ztube.ui.theme.VioletSoft
import com.zaaam.Ztube.ui.theme.ZtubeTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/** true saat app sedang dalam mode Picture-in-Picture (buat sembunyikan chrome). */
val LocalIsInPip = compositionLocalOf { false }

@OptIn(UnstableApi::class)
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var player: ExoPlayer
    @Inject lateinit var nowPlaying: NowPlaying
    @Inject lateinit var library: LibraryRepository

    private var isInPip by mutableStateOf(false)
    private var playerActive = false   // true saat layar Player tampil

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startService(Intent(this, PlaybackService::class.java))
        enableEdgeToEdge()
        setContent {
            CompositionLocalProvider(LocalIsInPip provides isInPip) {
                ZtubeTheme {
                    ZtubeApp(
                        nowPlaying = nowPlaying,
                        player = player,
                        onEnterPip = { enterPip() },
                        onPlayerActiveChange = { playerActive = it },
                        onCreatePlaylist = { name -> lifecycleScope.launch { library.createPlaylist(name) } }
                    )
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        if (playerActive && player.isPlaying) enterPip()
        super.onUserLeaveHint()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPip = isInPictureInPictureMode
    }

    private fun enterPip() {
        enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build())
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabRoutes = listOf("home", "shorts", "subscription", "library")

@Composable
private fun ZtubeApp(
    nowPlaying: NowPlaying,
    player: Player,
    onEnterPip: () -> Unit,
    onPlayerActiveChange: (Boolean) -> Unit,
    onCreatePlaylist: (String) -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val inPip = LocalIsInPip.current
    val showBottomBar = currentRoute in tabRoutes && !inPip
    val nowVideo by nowPlaying.current.collectAsState()
    val onPlayerScreen = currentRoute == "player/{videoId}"

    var showCreate by remember { mutableStateOf(false) }
    if (showCreate) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Buat playlist") },
            text = { OutlinedTextField(name, { name = it }, singleLine = true, label = { Text("Nama playlist") }) },
            confirmButton = { TextButton(onClick = { if (name.isNotBlank()) onCreatePlaylist(name.trim()); showCreate = false }, enabled = name.isNotBlank()) { Text("Buat") } },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Batal") } }
        )
    }

    fun goTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        bottomBar = {
            Column {
                val v = nowVideo
                if (v != null && !onPlayerScreen && !inPip) {
                    MiniPlayer(
                        video = v,
                        player = player,
                        onExpand = { navController.navigate("player/${v.id}") },
                        onClose = { player.stop(); player.clearMediaItems(); nowPlaying.clear() }
                    )
                }
                if (showBottomBar) {
                    NavigationBar(containerColor = Bg0) {
                        navItem("home", "Beranda", Icons.Default.Home, currentRoute) { goTab("home") }
                        navItem("shorts", "Shorts", Icons.Default.Bolt, currentRoute) { goTab("shorts") }
                        navItem("__create", "Buat", Icons.Default.Add, currentRoute) { showCreate = true }
                        navItem("subscription", "Langganan", Icons.Default.Subscriptions, currentRoute) { goTab("subscription") }
                        navItem("library", "Koleksi", Icons.Default.VideoLibrary, currentRoute) { goTab("library") }
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.fillMaxSize().padding(padding),
            enterTransition = { fadeIn(tween(220)) },
            exitTransition = { fadeOut(tween(160)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(160)) }
        ) {
            composable("home") {
                val vm: HomeViewModel = hiltViewModel()
                HomeScreen(
                    viewModel = vm,
                    onSearchClick = { navController.navigate("search") },
                    onVideoClick = { navController.navigate("player/$it") },
                    onProfileClick = { navController.navigate("profile") }
                )
            }
            composable("shorts") {
                val vm: com.zaaam.Ztube.ui.shorts.ShortsViewModel = hiltViewModel()
                com.zaaam.Ztube.ui.shorts.ShortsScreen(vm, onVideoClick = { navController.navigate("player/$it") })
            }
            composable("subscription") {
                val vm: com.zaaam.Ztube.ui.subscription.SubscriptionViewModel = hiltViewModel()
                com.zaaam.Ztube.ui.subscription.SubscriptionScreen(
                    viewModel = vm,
                    onVideoClick = { navController.navigate("player/$it") },
                    onChannelClick = { navController.navigate("channel/" + android.util.Base64.encodeToString(it.toByteArray(), android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP)) }
                )
            }
            composable(
                route = "channel/{channelB64}",
                arguments = listOf(navArgument("channelB64") { type = NavType.StringType })
            ) {
                val vm: com.zaaam.Ztube.ui.channel.ChannelViewModel = hiltViewModel()
                com.zaaam.Ztube.ui.channel.ChannelScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onVideoClick = { navController.navigate("player/$it") }
                )
            }
            composable("search") {
                val vm: SearchViewModel = hiltViewModel()
                SearchScreen(viewModel = vm, onVideoClick = { navController.navigate("player/$it") })
            }
            composable("profile") {
                val vm: ProfileViewModel = hiltViewModel()
                ProfileScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }
            composable("library") {
                val vm: LibraryViewModel = hiltViewModel()
                LibraryScreen(
                    viewModel = vm,
                    onVideoClick = { navController.navigate("player/$it") },
                    onPlaylistClick = { navController.navigate("playlist/$it") }
                )
            }
            composable(
                route = "playlist/{playlistId}",
                arguments = listOf(navArgument("playlistId") { type = NavType.StringType })
            ) {
                val vm: PlaylistDetailViewModel = hiltViewModel()
                PlaylistDetailScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onVideoClick = { navController.navigate("player/$it") }
                )
            }
            composable(
                route = "player/{videoId}",
                arguments = listOf(navArgument("videoId") { type = NavType.StringType })
            ) {
                val vm: PlayerViewModel = hiltViewModel()
                PlayerScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onEnterPip = onEnterPip,
                    onPlayerActiveChange = onPlayerActiveChange,
                    onVideoClick = { navController.navigate("player/$it") },
                    onChannelClick = { navController.navigate("channel/" + android.util.Base64.encodeToString(it.toByteArray(), android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP)) }
                )
            }
        }
    }
}

@Composable
private fun RowScope.navItem(route: String, label: String, icon: ImageVector, currentRoute: String?, onClick: () -> Unit) {
    NavigationBarItem(
        selected = currentRoute == route,
        onClick = onClick,
        icon = { Icon(icon, label) },
        label = { Text(label) },
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = Violet,
            selectedTextColor = Violet,
            indicatorColor = VioletSoft,
            unselectedIconColor = TextFaint,
            unselectedTextColor = TextFaint
        )
    )
}
