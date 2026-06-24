package com.zaaam.Ztube.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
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
            ZtubeTheme {
                ZtubeApp()
            }
        }
    }
}

@Composable
private fun ZtubeApp() {
    val navController = rememberNavController()

    Scaffold { padding ->
        NavHost(
            navController = navController,
            startDestination = "search",
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            composable("search") {
                val vm: SearchViewModel = hiltViewModel()
                SearchScreen(
                    viewModel = vm,
                    onVideoClick = { videoId -> navController.navigate("player/$videoId") }
                )
            }
            composable(
                route = "player/{videoId}",
                arguments = listOf(navArgument("videoId") { type = NavType.StringType })
            ) {
                val vm: PlayerViewModel = hiltViewModel()
                PlayerScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
