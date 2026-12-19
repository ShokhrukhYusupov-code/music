package com.shokhrukhyusupov.music.presentation.main

import androidx.compose.runtime.Composable
import com.shokhrukhyusupov.music.core.ui.component.player.PlayerUiState

@Composable
fun MainRoute(
    onOpenAddTracks: (String) -> Unit,
    playerState: PlayerUiState = PlayerUiState(),
    onOpenFullPlayer: () -> Unit = {},
    onTogglePlayPause: () -> Unit = {},
    onNextTrackClick: () -> Unit = {},
) {
    val shellState = rememberMainShellState()

    MainShell(
        navController = shellState.navController,
        drawerState = shellState.drawerState,
        currentDestination = shellState.currentDestination,
        selectedTab = shellState.selectedTab,
        isDrawerGesturesEnabled = shellState.isDrawerGesturesEnabled,
        playerState = playerState,
        onOpenDrawer = shellState::openDrawer,
        onCloseDrawer = shellState::closeDrawer,
        onTabClick = shellState::onTabClick,
        onDrawerRouteClick = shellState::onDrawerRouteClick,
        onAddTracksClick = onOpenAddTracks,
        onOpenFullPlayer = onOpenFullPlayer,
        onTogglePlayPause = onTogglePlayPause,
        onNextTrackClick = onNextTrackClick,
    )
}
