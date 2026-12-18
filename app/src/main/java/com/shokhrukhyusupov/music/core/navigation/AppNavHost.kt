package com.shokhrukhyusupov.music.core.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.shokhrukhyusupov.music.presentation.auth.login.LoginRoute
import com.shokhrukhyusupov.music.presentation.main.MainRoute
import com.shokhrukhyusupov.music.presentation.playlist.addtracks.AddTracksToPlaylistRoute

@Composable
fun AppNavHost(startDestination: AppRoute) {
    val rootNavController = rememberNavController()

    NavHost(
        navController = rootNavController,
        startDestination = startDestination
    ) {
        composable<AppRoute.Login> {
            LoginRoute()
        }

        composable<AppRoute.Main.Shell> {
            MainRoute(
                onOpenAddTracks = { playlistId ->
                    rootNavController.navigate(
                        AppRoute.AddTracksToPlaylist(playlistId = playlistId)
                    ) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable<AppRoute.AddTracksToPlaylist> {
            AddTracksToPlaylistRoute(
                onBackClick = { rootNavController.popBackStack() },
                onTracksAdded = { rootNavController.popBackStack() },
            )
        }
    }
}
