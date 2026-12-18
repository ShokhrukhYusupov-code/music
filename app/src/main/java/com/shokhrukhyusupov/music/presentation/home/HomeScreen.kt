package com.shokhrukhyusupov.music.presentation.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.core.ui.component.AppScaffold
import com.shokhrukhyusupov.music.core.ui.component.track.TrackRow
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.playback.PlaybackErrorBanner
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    tracks: List<TrackUiModel>,
    onTrackClick: (Track) -> Unit,
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit = {},
    currentTrackId: String? = null,
    isPlaying: Boolean = false,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {},
) {
    AppScaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.main_screen_title)) },
                navigationIcon = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(
                            imageVector = Icons.Rounded.Menu,
                            contentDescription = stringResource(R.string.app_drawer_content_description),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (errorMessage != null) {
                PlaybackErrorBanner(message = errorMessage, onDismiss = onDismissError)
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
            ) {
                items(
                    items = tracks,
                    key = { it.track.id },
                ) { item ->
                    TrackRow(
                        title = item.track.title,
                        subtitle = item.artistName,
                        coverUrl = item.track.coverUrl,
                        onClick = {
                            onTrackClick(item.track)
                        },
                        isPlaying = isPlaying && item.track.id == currentTrackId,
                    )
                }
            }
        }
    }
}