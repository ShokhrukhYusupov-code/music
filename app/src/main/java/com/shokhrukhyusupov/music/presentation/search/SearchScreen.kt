package com.shokhrukhyusupov.music.presentation.search

import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.shokhrukhyusupov.music.presentation.device.DeviceBrowser
import com.shokhrukhyusupov.music.presentation.library.LibraryTab

@Composable
fun SearchScreen() {
    DeviceBrowser(LibraryTab.TRACKS, Modifier.statusBarsPadding())
}
