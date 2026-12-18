package com.shokhrukhyusupov.music.presentation.main

import androidx.compose.runtime.Composable

@Composable
fun MainRoute(
    onOpenAddTracks: (String) -> Unit,
) {
    val shellState = rememberMainShellState()

    MainShell(
        navController = shellState.navController,
        drawerState = shellState.drawerState,
        currentDestination = shellState.currentDestination,
        selectedTab = shellState.selectedTab,
        isDrawerGesturesEnabled = shellState.isDrawerGesturesEnabled,
        onOpenDrawer = shellState::openDrawer,
        onCloseDrawer = shellState::closeDrawer,
        onTabClick = shellState::onTabClick,
        onDrawerRouteClick = shellState::onDrawerRouteClick,
        onAddTracksClick = onOpenAddTracks,
    )
}
