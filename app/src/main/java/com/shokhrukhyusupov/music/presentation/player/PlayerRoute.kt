package com.shokhrukhyusupov.music.presentation.player

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.shokhrukhyusupov.music.core.ui.component.player.PlayerUiState

@Composable
fun PlayerRoute(
    state: PlayerUiState,
    onBackClick: () -> Unit,
    onQueue: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    PlayerScreen(
        state = state,
        onQueue = onQueue,
        snackbarHostState = snackbarHostState,
        onBackClick = onBackClick,
        onTogglePlayPause = onTogglePlayPause,
        onPreviousClick = onPreviousClick,
        onNextClick = onNextClick,
        onSeekTo = onSeekTo,
        onToggleShuffle = onToggleShuffle,
        onCycleRepeat = onCycleRepeat,
        modifier = modifier,
    )
}
