package com.shokhrukhyusupov.music.presentation.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.shokhrukhyusupov.music.core.navigation.AppRoute
import com.shokhrukhyusupov.music.core.navigation.mainGraph
import com.shokhrukhyusupov.music.core.ui.component.AppBottomBar
import com.shokhrukhyusupov.music.core.ui.component.AppDrawer
import com.shokhrukhyusupov.music.core.ui.component.AppScaffold
import com.shokhrukhyusupov.music.core.ui.component.player.MiniPlayerBar
import com.shokhrukhyusupov.music.core.ui.component.player.PlayerUiState

@Composable
fun MainShell(
    navController: NavHostController,
    drawerState: DrawerState,
    currentDestination: NavDestination?,
    selectedTab: AppRoute.Main,
    isDrawerGesturesEnabled: Boolean,
    playerState: PlayerUiState = PlayerUiState(),
    onOpenDrawer: () -> Unit,
    onCloseDrawer: () -> Unit,
    onTabClick: (AppRoute.Main) -> Unit,
    onDrawerRouteClick: (AppRoute.Main) -> Unit,
    onAddTracksClick: (String) -> Unit,
    onOpenFullPlayer: () -> Unit = {},
    onTogglePlayPause: () -> Unit = {},
    onNextTrackClick: () -> Unit = {},
) {
    BackHandler(enabled = drawerState.isOpen) {
        onCloseDrawer()
    }

    AppDrawer(
        drawerState = drawerState,
        currentDestination = currentDestination,
        gesturesEnabled = isDrawerGesturesEnabled,
        onOpenRoute = onDrawerRouteClick
    ) {
        AppScaffold(
            bottomBar = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    MiniPlayerBar(
                        state = playerState,
                        onOpenFullPlayer = onOpenFullPlayer,
                        onTogglePlayPause = onTogglePlayPause,
                        onNextClick = onNextTrackClick,
                    )
                    AppBottomBar(
                        selectedRoute = selectedTab,
                        onItemClick = { item ->
                            onTabClick(item.route)
                        }
                    )
                }
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = AppRoute.Main.Home,
                modifier = Modifier.padding(innerPadding)
            ) {
                mainGraph(
                    onOpenDrawer = onOpenDrawer,
                    onPlaylistClick = { playlistId ->
                        navController.navigate(AppRoute.Main.PlaylistDetailRoute(playlistId))
                    },
                    onBackFromPlaylist = {
                        navController.popBackStack()
                    },
                    onAddTracksClick = onAddTracksClick,
                )
            }
        }
    }
}
