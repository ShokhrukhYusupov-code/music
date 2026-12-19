package com.shokhrukhyusupov.music.core.ui.component

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.core.navigation.AppRoute

sealed class BottomNavItem(
    val route: AppRoute.Main,
    val icon: ImageVector,
    @param:StringRes val titleRes: Int
) {
    data object Home : BottomNavItem(
        route = AppRoute.Main.Home,
        icon = Icons.Default.Home,
        titleRes = R.string.home
    )

    data object Search : BottomNavItem(
        route = AppRoute.Main.Search,
        icon = Icons.Default.Search,
        titleRes = R.string.search
    )

    data object Library : BottomNavItem(
        route = AppRoute.Main.Library,
        icon = Icons.Default.LibraryMusic,
        titleRes = R.string.library
    )

    data object Premium : BottomNavItem(
        route = AppRoute.Main.Premium,
        icon = Icons.Default.Diamond,
        titleRes = R.string.premium
    )

    companion object {
        val items = listOf(
            Home,
            Search,
            Library,
            Premium
        )
    }
}

@Composable
fun AppBottomBar(
    selectedRoute: AppRoute.Main?,
    onItemClick: (BottomNavItem) -> Unit,
    modifier: Modifier = Modifier,
    items: List<BottomNavItem> = BottomNavItem.items
) {
    NavigationBar(
        modifier = modifier,
        windowInsets = WindowInsets.navigationBars,
    ) {
        items.forEach { item ->
            val selected = selectedRoute == item.route

            NavigationBarItem(
                selected = selected,
                onClick = { onItemClick(item) },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = stringResource(item.titleRes)
                    )
                },
                label = {
                    Text(stringResource(item.titleRes))
                }
            )
        }
    }
}
