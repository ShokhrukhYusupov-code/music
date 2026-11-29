package com.shokhrukhyusupov.music.presentation.main

import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.navigation.NavDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shokhrukhyusupov.music.core.navigation.AppRoute
import com.shokhrukhyusupov.music.core.navigation.findCurrentTab
import com.shokhrukhyusupov.music.core.navigation.isDrawerDestination
import com.shokhrukhyusupov.music.core.navigation.navigateFromDrawer
import com.shokhrukhyusupov.music.core.navigation.navigateToTab
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Stable
class MainShellState(
    val navController: NavHostController,
    val drawerState: DrawerState,
    private val scope: CoroutineScope,
    private val lastSelectedTabState: MutableState<AppRoute.Main>
) {
    val currentDestination: NavDestination?
        @Composable get() = navController.currentBackStackEntryAsState().value?.destination

    val selectedTab: AppRoute.Main
        @Composable get() {
            val matchedTab = currentDestination.findCurrentTab()
            if (matchedTab != null && lastSelectedTabState.value != matchedTab) {
                lastSelectedTabState.value = matchedTab
            }
            return matchedTab ?: lastSelectedTabState.value
        }

    val isDrawerDestination: Boolean
        @Composable get() = currentDestination.isDrawerDestination()

    val isDrawerGesturesEnabled: Boolean
        @Composable get() = !isDrawerDestination || drawerState.isOpen

    fun openDrawer() {
        scope.launch { drawerState.open() }
    }

    fun closeDrawer() {
        scope.launch { drawerState.close() }
    }

    fun onTabClick(route: AppRoute.Main) {
        lastSelectedTabState.value = route
        navController.navigateToTab(route, navController.currentDestination)
    }

    fun onDrawerRouteClick(route: AppRoute.Main) {
        closeDrawer()
        navController.navigateFromDrawer(route, navController.currentDestination)
    }
}

private val MainTabSaver: Saver<AppRoute.Main, String> = Saver(
    save = { route ->
        when (route) {
            AppRoute.Main.Home -> "home"
            AppRoute.Main.Search -> "search"
            AppRoute.Main.Library -> "library"
            AppRoute.Main.Premium -> "premium"
            else -> "home"
        }
    },
    restore = { key ->
        when (key) {
            "search" -> AppRoute.Main.Search
            "library" -> AppRoute.Main.Library
            "premium" -> AppRoute.Main.Premium
            else -> AppRoute.Main.Home
        }
    }
)

@Composable
fun rememberMainShellState(
    navController: NavHostController = rememberNavController(),
    drawerState: DrawerState = rememberDrawerState(initialValue = DrawerValue.Closed),
    scope: CoroutineScope = rememberCoroutineScope()
): MainShellState {
    val lastSelectedTabState: MutableState<AppRoute.Main> = rememberSaveable(stateSaver = MainTabSaver) {
        mutableStateOf(AppRoute.Main.Home)
    }

    return remember(navController, drawerState, scope, lastSelectedTabState) {
        MainShellState(
            navController = navController,
            drawerState = drawerState,
            scope = scope,
            lastSelectedTabState = lastSelectedTabState
        )
    }
}