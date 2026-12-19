package com.shokhrukhyusupov.music.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.shokhrukhyusupov.music.playback.PlaybackController
import com.shokhrukhyusupov.music.presentation.auth.login.LoginRoute
import com.shokhrukhyusupov.music.presentation.main.MainRoute
import com.shokhrukhyusupov.music.presentation.player.PlayerRoute
import com.shokhrukhyusupov.music.presentation.playlist.addtracks.AddTracksToPlaylistRoute
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface PlaybackEntryPoint {
    fun playbackController(): PlaybackController
}

@Composable
fun AppNavHost(startDestination: AppRoute) {
    val rootNavController = rememberNavController()
    val context = LocalContext.current

    val playbackController = remember(context) {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            PlaybackEntryPoint::class.java,
        ).playbackController()
    }

    LaunchedEffect(playbackController) {
        playbackController.connect()
    }

    val playerState by playbackController.playerUiState.collectAsStateWithLifecycle()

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
                },
                playerState = playerState,
                onOpenFullPlayer = {
                    rootNavController.navigate(AppRoute.Player) {
                        launchSingleTop = true
                    }
                },
                onTogglePlayPause = playbackController::togglePlayPause,
                onNextTrackClick = playbackController::playNext,
            )
        }

        composable<AppRoute.AddTracksToPlaylist> {
            AddTracksToPlaylistRoute(
                onBackClick = { rootNavController.popBackStack() },
                onTracksAdded = { rootNavController.popBackStack() },
            )
        }

        composable<AppRoute.Player> {
            PlayerRoute(
                state = playerState,
                onBackClick = { rootNavController.popBackStack() },
                onTogglePlayPause = playbackController::togglePlayPause,
                onPreviousClick = playbackController::playPrevious,
                onNextClick = playbackController::playNext,
                onSeekTo = playbackController::seekTo,
                onToggleShuffle = playbackController::toggleShuffle,
                onCycleRepeat = playbackController::cycleRepeatMode,
            )
        }
    }
}
