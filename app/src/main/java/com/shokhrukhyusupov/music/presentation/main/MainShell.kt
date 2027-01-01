package com.shokhrukhyusupov.music.presentation.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerState
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination
import androidx.navigation.NavHostController
import com.shokhrukhyusupov.music.core.navigation.MusicNavHost
import com.shokhrukhyusupov.music.core.navigation.AppRoute
import com.shokhrukhyusupov.music.core.navigation.mainGraph
import com.shokhrukhyusupov.music.core.ui.component.AppBottomBar
import com.shokhrukhyusupov.music.core.ui.component.AppDrawer
import com.shokhrukhyusupov.music.core.ui.component.AppScaffold
import com.shokhrukhyusupov.music.core.ui.component.player.MiniPlayerBar
import com.shokhrukhyusupov.music.core.ui.component.player.PlayerUiState

/** Действия навигации оболочки. */
@Immutable
class MainShellActions(
    val onDeviceSettings: () -> Unit,
    val onOpenDrawer: () -> Unit,
    val onCloseDrawer: () -> Unit,
    val onTabClick: (AppRoute.Main) -> Unit,
    val onDrawerRouteClick: (AppRoute.Main) -> Unit,
    val onAddTracksClick: (String) -> Unit,
)

/** Действия мини-плеера. */
@Immutable
class MiniPlayerActions(
    val onOpenFullPlayer: () -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onNextTrackClick: () -> Unit,
)

@Composable
fun MainShell(
    navController: NavHostController,
    drawerState: DrawerState,
    currentDestination: NavDestination?,
    selectedTab: AppRoute.Main,
    isDrawerGesturesEnabled: Boolean,
    playerState: StateFlow<PlayerUiState>,
    actions: MainShellActions,
    playerActions: MiniPlayerActions,
) {
    BackHandler(enabled = drawerState.isOpen, onBack = actions.onCloseDrawer)

    AppDrawer(
        drawerState = drawerState,
        currentDestination = currentDestination,
        gesturesEnabled = isDrawerGesturesEnabled,
        onOpenRoute = actions.onDrawerRouteClick,
    ) {
        AppScaffold(
            bottomBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    MiniPlayerBar(
                        state = playerState.collectAsStateWithLifecycle().value,
                        onOpenFullPlayer = playerActions.onOpenFullPlayer,
                        onTogglePlayPause = playerActions.onTogglePlayPause,
                        onNextClick = playerActions.onNextTrackClick,
                    )
                    AppBottomBar(
                        selectedRoute = selectedTab,
                        onItemClick = { item -> actions.onTabClick(item.route) },
                    )
                }
            }
        ) { innerPadding ->
            MusicNavHost(
                navController = navController,
                startDestination = AppRoute.Main.Home,
                modifier = Modifier.padding(innerPadding),
            ) {
                mainGraph(
                    onDeviceSettings = actions.onDeviceSettings,
                    onSearch = { actions.onTabClick(AppRoute.Main.Search) },
                    onOpenDrawer = actions.onOpenDrawer,
                    onPlaylistClick = { playlistId ->
                        navController.navigate(AppRoute.Main.PlaylistDetailRoute(playlistId))
                    },
                    onBackFromPlaylist = { navController.popBackStack() },
                    onAddTracksClick = actions.onAddTracksClick,
                )
            }
        }
    }
}