package com.shokhrukhyusupov.music.presentation.player

import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.runtime.Composable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.Modifier
import com.shokhrukhyusupov.music.core.ui.component.player.PlayerUiState

@Composable
fun PlayerRoute(
    state: StateFlow<PlayerUiState>,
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

    val live = state.collectAsStateWithLifecycle()
    val controls = rememberControls(live)
    PlayerScreen(
        state = controls.value,
        progress = { live.value.progressMs },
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

@Composable
internal fun rememberControls(live: State<PlayerUiState>): State<PlayerUiState> =
    remember(live) {
        derivedStateOf(structuralEqualityPolicy()) { live.value.copy(progressMs = 0L) }
    }
