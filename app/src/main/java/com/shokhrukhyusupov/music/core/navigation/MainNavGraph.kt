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
    onDeviceSettings: () -> Unit,
    onOpenDrawer: () -> Unit,
    onSearch: () -> Unit,
    onPlaylistClick: (String) -> Unit,
    onBackFromPlaylist: () -> Unit,
    onAddTracksClick: (String) -> Unit,
) {
    composable<AppRoute.Main.Home> {
        if (com.shokhrukhyusupov.music.presentation.root.LocalGuest.current) SearchRoute()
        else HomeRoute(
            onSearch = onSearch,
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
        SettingsRoute(onDevice = onDeviceSettings)
    }

    composable<AppRoute.Main.PlaylistDetailRoute> {
        PlaylistDetailRoute(
            onBackClick = onBackFromPlaylist,
            onAddTracksClick = onAddTracksClick,
        )
    }
}
