package com.shokhrukhyusupov.music.presentation.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost

import com.shokhrukhyusupov.music.core.navigation.AppRoute
import com.shokhrukhyusupov.music.core.navigation.mainGraph
import com.shokhrukhyusupov.music.core.ui.component.AppBottomBar
import com.shokhrukhyusupov.music.core.ui.component.AppDrawer

@OptIn(ExperimentalMaterial3Api::class)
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
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = AppRoute.Main.Home,
                modifier = Modifier.fillMaxSize()
            ) {
                mainGraph(
                    onOpenDrawer = onOpenDrawer,
                )
            }

            AppBottomBar(
                modifier = Modifier.align(Alignment.BottomCenter),
                selectedRoute = selectedTab,
                onItemClick = { item -> onTabClick(item.route) }
            )
        }
    }
}