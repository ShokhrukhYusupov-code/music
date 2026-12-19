package com.shokhrukhyusupov.music.presentation.library

import com.shokhrukhyusupov.music.domain.model.Playlist

enum class LibraryTab(val label: String) {
    PLAYLISTS("Playlists"),
    ALBUMS("Albums"),
    DOWNLOADED("Downloaded"),
}

internal fun List<Playlist>.filterFor(tab: LibraryTab): List<Playlist> = when (tab) {
    LibraryTab.PLAYLISTS -> this
    LibraryTab.ALBUMS -> filter { it.description?.contains("album", ignoreCase = true) == true }
    LibraryTab.DOWNLOADED -> filter { !it.coverUri.isNullOrBlank() }
}