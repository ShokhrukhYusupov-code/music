package com.shokhrukhyusupov.music.core.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute {

    @Serializable
    data object Login : AppRoute

    @Serializable
    data object Player : AppRoute

    @Serializable
    data object Queue : AppRoute

    @Serializable
    data object DeviceSettings : AppRoute

    @Serializable
    data class AddTracksToPlaylist(val playlistId: String) : AppRoute

    @Serializable
    sealed interface Main : AppRoute {

        @Serializable
        data object Shell : Main

        @Serializable
        data object Home : Main

        @Serializable
        data object Search : Main

        @Serializable
        data object Library : Main

        @Serializable
        data object Premium : Main

        @Serializable
        data object Settings : Main

        @Serializable
        data class PlaylistDetailRoute(val playlistId: String) : Main
    }
}
