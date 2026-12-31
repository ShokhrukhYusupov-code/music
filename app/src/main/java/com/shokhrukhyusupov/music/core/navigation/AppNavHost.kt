package com.shokhrukhyusupov.music.core.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
    fun playbackQueue(): com.shokhrukhyusupov.music.playback.PlaybackQueue
}

@Composable
fun AppNavHost(startDestination: AppRoute) {
    val rootNavController = rememberNavController()
    val context = LocalContext.current

    val playback = remember(context) {
        EntryPointAccessors.fromApplication(
            context.applicationContext,
            PlaybackEntryPoint::class.java,
        )
    }
    val playbackController = playback.playbackController()

    LaunchedEffect(playbackController) {
        playbackController.connect()
    }

    val playerState by playbackController.playerUiState.collectAsStateWithLifecycle()

    MusicNavHost(
        navController = rootNavController,
        startDestination = startDestination
    ) {
        composable<AppRoute.Login> {
            LoginRoute()
        }

        composable<AppRoute.Main.Shell> {
            MainRoute(
                onDeviceSettings = { rootNavController.navigate(AppRoute.DeviceSettings) { launchSingleTop = true } },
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

        composable<AppRoute.DeviceSettings> {
            com.shokhrukhyusupov.music.presentation.device.DeviceSettings(
                model = androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel(),
                back = { rootNavController.popBackStack() },
            )
        }

        composable<AppRoute.Queue> {
            com.shokhrukhyusupov.music.presentation.player.QueueScreen(
                queue = playback.playbackQueue(),
                onBack = { rootNavController.popBackStack() },
                onToggle = playbackController::togglePlayPause,
            )
        }

        composable<AppRoute.Player> {
            PlayerRoute(
                onQueue = { rootNavController.navigate(AppRoute.Queue) { launchSingleTop = true } },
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
