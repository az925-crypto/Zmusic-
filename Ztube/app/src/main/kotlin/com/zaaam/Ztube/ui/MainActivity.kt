package com.zaaam.Ztube.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.zaaam.Ztube.ui.home.HomeScreen
import com.zaaam.Ztube.ui.home.HomeViewModel
import com.zaaam.Ztube.ui.library.LibraryScreen
import com.zaaam.Ztube.ui.library.LibraryViewModel
import com.zaaam.Ztube.ui.library.PlaylistDetailScreen
import com.zaaam.Ztube.ui.library.PlaylistDetailViewModel
import com.zaaam.Ztube.ui.player.PlayerScreen
import com.zaaam.Ztube.ui.player.PlayerViewModel
import com.zaaam.Ztube.ui.search.SearchScreen
import com.zaaam.Ztube.ui.search.SearchViewModel
import com.zaaam.Ztube.ui.theme.ZtubeTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZtubeTheme { ZtubeApp() }
        }
    }
}

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("home", "Home", Icons.Default.Home),
    Tab("search", "Cari", Icons.Default.Search),
    Tab("library", "Pustaka", Icons.Default.VideoLibrary)
)

@Composable
private fun ZtubeApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in tabs.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, tab.label) },
                            label = { Text(tab.label) }
                        )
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
                    onSearchClick = {
                        navController.navigate("search") {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onVideoClick = { navController.navigate("player/$it") }
                )
            }
            composable("search") {
                val vm: SearchViewModel = hiltViewModel()
                SearchScreen(viewModel = vm, onVideoClick = { navController.navigate("player/$it") })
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
                PlayerScreen(viewModel = vm, onBack = { navController.popBackStack() })
            }
        }
    }
}
