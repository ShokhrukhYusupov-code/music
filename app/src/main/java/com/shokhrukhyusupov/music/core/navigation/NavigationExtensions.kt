package com.shokhrukhyusupov.music.core.navigation

import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import com.shokhrukhyusupov.music.core.ui.components.BottomNavItem

private val drawerRoutes = listOf(
    AppRoute.Main.Settings::class
)

fun NavDestination?.isDrawerDestination(): Boolean {
    return this != null && drawerRoutes.any { routeClass -> hasRoute(routeClass) }
}

fun NavDestination?.findCurrentTab(): AppRoute.Main? {
    return BottomNavItem.items.firstOrNull { item ->
        this?.hasRoute(item.route::class) == true
    }?.route
}

fun NavHostController.navigateToTab(
    route: AppRoute.Main,
    currentDestination: NavDestination?
) {
    val fromDrawer = currentDestination.isDrawerDestination()

    if (!fromDrawer && currentDestination?.hasRoute(route::class) == true) {
        return
    }

    if (fromDrawer) {
        popBackStack()
        if (currentBackStackEntry?.destination?.hasRoute(route::class) == true) {
            return
        }
    }

    navigate(route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

fun NavHostController.navigateFromDrawer(
    route: AppRoute.Main,
    currentDestination: NavDestination?
) {
    if (currentDestination?.hasRoute(route::class) == true) return

    if (currentDestination.isDrawerDestination()) {
        popBackStack()
    }

    navigate(route) {
        launchSingleTop = true
    }
}