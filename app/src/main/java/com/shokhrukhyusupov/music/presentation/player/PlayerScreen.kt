package com.shokhrukhyusupov.music.presentation.player

import com.shokhrukhyusupov.music.presentation.track.rememberTrackMenu
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.core.ui.component.AppScaffold
import com.shokhrukhyusupov.music.core.ui.component.player.PlayerArtwork
import com.shokhrukhyusupov.music.core.ui.component.player.PlayerControls
import com.shokhrukhyusupov.music.core.ui.component.player.PlayerSeekBar
import com.shokhrukhyusupov.music.core.ui.component.player.PlayerTrackInfo
import com.shokhrukhyusupov.music.core.ui.component.player.PlayerUiState
import com.shokhrukhyusupov.music.core.ui.theme.dimensions

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    state: PlayerUiState,
    snackbarHostState: SnackbarHostState,
    onBackClick: () -> Unit,
    onQueue: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier,
    progress: () -> Long = { state.progressMs },
) {
    val openMenu = rememberTrackMenu()
    val track = state.currentTrack
    val dimensions = MaterialTheme.dimensions

    AppScaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.player_now_playing)) },
                actions = {
                    IconButton(onClick = onQueue) {
                        Icon(Icons.AutoMirrored.Rounded.QueueMusic, stringResource(R.string.queue_title))
                    }
                    if (track != null) IconButton(onClick = { openMenu(track) }) {
                        Icon(Icons.Rounded.MoreVert, stringResource(R.string.track_actions))
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.cd_navigate_back),
                        )
                    }
                },
            )
        },
    ) { paddingValues ->
        if (track == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.player_nothing_playing),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@AppScaffold
        }

        BoxWithConstraints(
            Modifier.fillMaxSize().padding(paddingValues),
            contentAlignment = Alignment.TopCenter,
        ) {
            val artwork = (maxHeight * 0.46f).coerceIn(96.dp, 440.dp)
            Column(
                modifier = Modifier.widthIn(max = 540.dp)
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .padding(horizontal = if (maxWidth < 360.dp) 12.dp else dimensions.spacingLarge),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PlayerArtwork(
                    modifier = Modifier.widthIn(max = artwork),
                    title = track.track.title,
                    coverUrl = track.track.coverUrl,
                )
                PlayerTrackInfo(
                    title = track.track.title,
                    artist = track.artistName,
                )
                LiveSeekBar(
                    progress = progress,
                    durationMs = state.durationMs,
                    onSeekTo = onSeekTo,
                )
                PlayerControls(
                    isPlaying = state.isPlaying,
                    shuffleEnabled = state.shuffleEnabled,
                    repeatMode = state.repeatMode,
                    onTogglePlayPause = onTogglePlayPause,
                    onPreviousClick = onPreviousClick,
                    onNextClick = onNextClick,
                    onToggleShuffle = onToggleShuffle,
                    onCycleRepeat = onCycleRepeat,
                )
            }
        }
    }
}

@Composable
private fun LiveSeekBar(progress: () -> Long, durationMs: Long, onSeekTo: (Long) -> Unit) {
    PlayerSeekBar(progressMs = progress(), durationMs = durationMs, onSeekTo = onSeekTo)
}
