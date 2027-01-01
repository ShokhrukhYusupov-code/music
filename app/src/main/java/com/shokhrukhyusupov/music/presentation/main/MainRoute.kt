package com.shokhrukhyusupov.music.presentation.main

import kotlinx.coroutines.flow.StateFlow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.shokhrukhyusupov.music.core.ui.component.player.PlayerUiState

/**
 * Связывает [MainShell] с состоянием навигации.
 * Значений по умолчанию нет намеренно: забытый колбэк плеера должен быть ошибкой компиляции,
 * а не кнопкой, которая молча ничего не делает.
 */
@Composable
fun MainRoute(
    onDeviceSettings: () -> Unit,
    onOpenAddTracks: (String) -> Unit,
    playerState: StateFlow<PlayerUiState>,
    onOpenFullPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrackClick: () -> Unit,
) {
    val shellState = rememberMainShellState()

    val actions = remember(shellState, onOpenAddTracks, onDeviceSettings) {
        MainShellActions(
            onDeviceSettings = onDeviceSettings,
            onOpenDrawer = shellState::openDrawer,
            onCloseDrawer = shellState::closeDrawer,
            onTabClick = shellState::onTabClick,
            onDrawerRouteClick = shellState::onDrawerRouteClick,
            onAddTracksClick = onOpenAddTracks,
        )
    }
    val playerActions = remember(onOpenFullPlayer, onTogglePlayPause, onNextTrackClick) {
        MiniPlayerActions(
            onOpenFullPlayer = onOpenFullPlayer,
            onTogglePlayPause = onTogglePlayPause,
            onNextTrackClick = onNextTrackClick,
        )
    }

    MainShell(
        navController = shellState.navController,
        drawerState = shellState.drawerState,
        currentDestination = shellState.currentDestination,
        selectedTab = shellState.selectedTab,
        isDrawerGesturesEnabled = shellState.isDrawerGesturesEnabled,
        playerState = playerState,
        actions = actions,
        playerActions = playerActions,
    )
}