package com.shokhrukhyusupov.music.presentation.search

import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.shokhrukhyusupov.music.presentation.device.DeviceBrowser

@Composable
fun SearchScreen() {
    DeviceBrowser(Modifier.statusBarsPadding())
}
