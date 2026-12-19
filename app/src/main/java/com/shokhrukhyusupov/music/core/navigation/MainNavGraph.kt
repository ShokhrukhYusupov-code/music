package com.shokhrukhyusupov.music.core.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.shokhrukhyusupov.music.presentation.home.HomeRoute
import com.shokhrukhyusupov.music.presentation.library.LibraryRoute
import com.shokhrukhyusupov.music.presentation.playlist.PlaylistDetailRoute
import com.shokhrukhyusupov.music.presentation.premium.PremiumRoute
import com.shokhrukhyusupov.music.presentation.search.SearchRoute
import com.shokhrukhyusupov.music.presentation.settings.SettingsRoute

fun NavGraphBuilder.mainGraph(
    onOpenDrawer: () -> Unit,
    onPlaylistClick: (String) -> Unit,
    onBackFromPlaylist: () -> Unit,
    onAddTracksClick: (String) -> Unit,
) {
    composable<AppRoute.Main.Home> {
        HomeRoute(
            onOpenDrawer = onOpenDrawer,
        )
    }

    composable<AppRoute.Main.Search> {
        SearchRoute()
    }

    composable<AppRoute.Main.Library> {
        LibraryRoute(
            onPlaylistClick = onPlaylistClick,
            onOpenDrawer = onOpenDrawer,
        )
    }

    composable<AppRoute.Main.Premium> {
        PremiumRoute()
    }

    composable<AppRoute.Main.Settings> {
        SettingsRoute()
    }

    composable<AppRoute.Main.PlaylistDetailRoute> {
        PlaylistDetailRoute(
            onBackClick = onBackFromPlaylist,
            onAddTracksClick = onAddTracksClick,
        )
    }
}
