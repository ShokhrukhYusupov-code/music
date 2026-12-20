package com.shokhrukhyusupov.music.presentation.main

import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.shokhrukhyusupov.music.core.navigation.AppRoute
import com.shokhrukhyusupov.music.core.navigation.findCurrentTab
import com.shokhrukhyusupov.music.core.navigation.isDrawerDestination
import com.shokhrukhyusupov.music.core.navigation.navigateFromDrawer
import com.shokhrukhyusupov.music.core.navigation.navigateToTab
import com.shokhrukhyusupov.music.core.ui.component.BottomNavItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/**
 * Состояние оболочки с вкладками и drawer.
 * Геттеры не @Composable: подписка на back stack оформлена один раз в [rememberMainShellState].
 */
@Stable
class MainShellState(
    val navController: NavHostController,
    val drawerState: DrawerState,
    private val scope: CoroutineScope,
    private val backStackEntry: State<NavBackStackEntry?>,
    private val lastSelectedTab: State<AppRoute.Main>,
) {
    val currentDestination: NavDestination?
        get() = backStackEntry.value?.destination

    /** Текущая вкладка; на не-табовых экранах (детали плейлиста, настройки) — последняя выбранная. */
    val selectedTab: AppRoute.Main
        get() = currentDestination.findCurrentTab() ?: lastSelectedTab.value

    val isDrawerGesturesEnabled: Boolean
        get() = !currentDestination.isDrawerDestination() || drawerState.isOpen

    fun openDrawer() {
        scope.launch { drawerState.open() }
    }

    fun closeDrawer() {
        scope.launch { drawerState.close() }
    }

    fun onTabClick(route: AppRoute.Main) {
        navController.navigateToTab(route, navController.currentDestination)
    }

    fun onDrawerRouteClick(route: AppRoute.Main) {
        closeDrawer()
        navController.navigateFromDrawer(route, navController.currentDestination)
    }
}

/** Сохраняет вкладку как индекс в [BottomNavItem.items]: нет второго списка строк, который можно рассинхронизировать. */
private val MainTabSaver = Saver<AppRoute.Main, Int>(
    save = { route -> BottomNavItem.items.indexOfFirst { it.route == route } },
    restore = { index -> BottomNavItem.items.getOrNull(index)?.route ?: AppRoute.Main.Home },
)

@Composable
fun rememberMainShellState(
    navController: NavHostController = rememberNavController(),
    drawerState: DrawerState = rememberDrawerState(initialValue = DrawerValue.Closed),
    scope: CoroutineScope = rememberCoroutineScope(),
): MainShellState {
    val backStackEntry = navController.currentBackStackEntryAsState()
    val lastSelectedTab: MutableState<AppRoute.Main> =
        rememberSaveable(stateSaver = MainTabSaver) { mutableStateOf(AppRoute.Main.Home) }

    // Запоминаем последнюю вкладку вне композиции: без записи в State во время рекомпозиции
    LaunchedEffect(backStackEntry) {
        snapshotFlow { backStackEntry.value?.destination.findCurrentTab() }
            .filterNotNull()
            .collect { lastSelectedTab.value = it }
    }

    return remember(navController, drawerState, scope) {
        MainShellState(
            navController = navController,
            drawerState = drawerState,
            scope = scope,
            backStackEntry = backStackEntry,
            lastSelectedTab = lastSelectedTab,
        )
    }
}