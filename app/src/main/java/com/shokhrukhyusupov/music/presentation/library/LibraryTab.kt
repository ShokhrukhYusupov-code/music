package com.shokhrukhyusupov.music.presentation.library

import com.shokhrukhyusupov.music.R

enum class LibraryTab(@androidx.annotation.StringRes val label: Int) {
    TRACKS(R.string.device_tracks),
    PLAYLISTS(R.string.tab_playlists),
    ARTISTS(R.string.device_artists),
    FOLDERS(R.string.device_folders),
    FAVORITES(R.string.device_favorites),
    MIXES(R.string.device_mixes),
    ALBUMS(R.string.tab_albums),
    DOWNLOADED(R.string.tab_downloaded),
}
