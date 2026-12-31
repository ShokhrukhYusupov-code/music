package com.shokhrukhyusupov.music.presentation.library

import com.shokhrukhyusupov.music.R

@androidx.annotation.Keep
@kotlinx.serialization.Serializable
enum class LibraryTab(@androidx.annotation.StringRes val label: Int) {
    PLAYLISTS(R.string.tab_playlists),
    ARTISTS(R.string.device_artists),
    FOLDERS(R.string.device_folders),
    MIXES(R.string.device_mixes),
    ALBUMS(R.string.tab_albums),
    DOWNLOADED(R.string.tab_downloaded),
}
