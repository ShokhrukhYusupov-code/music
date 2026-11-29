package com.shokhrukhyusupov.music.presentation.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost

import com.shokhrukhyusupov.music.core.navigation.AppRoute
import com.shokhrukhyusupov.music.core.navigation.mainGraph
import com.shokhrukhyusupov.music.core.ui.components.AppBottomBar
import com.shokhrukhyusupov.music.core.ui.components.AppDrawer

@Composable
fun MainShell(
    navController: NavHostController,
    drawerState: DrawerState,
    currentDestination: NavDestination?,
    selectedTab: AppRoute.Main,
    isDrawerGesturesEnabled: Boolean,
    onOpenDrawer: () -> Unit,
    onCloseDrawer: () -> Unit,
    onTabClick: (AppRoute.Main) -> Unit,
    onDrawerRouteClick: (AppRoute.Main) -> Unit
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
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            bottomBar = {
                AppBottomBar(
                    modifier = Modifier.navigationBarsPadding(),
                    selectedRoute = selectedTab,
                    onItemClick = { item -> onTabClick(item.route) }
                )
            }
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = AppRoute.Main.Home,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                mainGraph(
                    onOpenDrawer = onOpenDrawer
                )
            }
        }
    }
}