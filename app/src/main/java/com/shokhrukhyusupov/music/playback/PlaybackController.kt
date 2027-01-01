package com.shokhrukhyusupov.music.playback

import android.content.ComponentName
import android.content.Context
import com.shokhrukhyusupov.music.R
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.shokhrukhyusupov.music.core.ui.component.player.PlayerUiState
import com.shokhrukhyusupov.music.core.ui.component.player.RepeatModeUi
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds
import androidx.core.net.toUri

private const val PROGRESS_TICK_MS = 500L

@Singleton
class PlaybackController @Inject constructor(
    @ApplicationContext private val context: Context,
    private val timelineQueue: PlaybackQueue,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val _playerUiState = MutableStateFlow(PlayerUiState())
    val playerUiState: StateFlow<PlayerUiState> = _playerUiState.asStateFlow()

    private var controller: MediaController? = null
    private val connection = ConnectionQueue<MediaController>()
    private var progressJob: Job? = null

    val queue: QueueControls = object : QueueControls {
        override val state = timelineQueue.state
        override fun play(key: Long) = runOrQueue { timelineQueue.play(key) }
        override fun remove(key: Long) = runOrQueue { timelineQueue.remove(key) }
        override fun clear() = runOrQueue { timelineQueue.clear() }
        override fun move(key: Long, target: Long) = runOrQueue { timelineQueue.move(key, target) }
    }

    private val playerListener = object : Player.Listener {
        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            val player = controller ?: return
            _state.update { it.copy(currentTrackId = player.currentMediaItem?.mediaId) }
            syncPlayerUiState()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            val activeController = controller
            val duration = activeController?.duration?.coerceAtLeast(0L) ?: _state.value.durationMs
            val position =
                activeController?.currentPosition?.coerceAtLeast(0L) ?: _state.value.progressMs

            _state.update {
                it.copy(
                    isPlaying = isPlaying,
                    progressMs = position,
                    durationMs = duration,
                    errorMessage = if (isPlaying) null else it.errorMessage,
                )
            }
            syncPlayerUiState()

            if (isPlaying) {
                startProgressTicker()
            } else {
                stopProgressTicker()
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val activeController = controller
            val trackId = mediaItem?.mediaId
            val duration = activeController?.duration?.coerceAtLeast(0L) ?: 0L

            _state.update {
                it.copy(
                    currentTrackId = trackId,
                    progressMs = activeController?.currentPosition?.coerceAtLeast(0L) ?: 0L,
                    durationMs = duration,
                    errorMessage = null,
                )
            }
            syncPlayerUiState()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val activeController = controller ?: return
            val isBuffering = playbackState == Player.STATE_BUFFERING
            val duration = activeController.duration.coerceAtLeast(0L)
            val position = activeController.currentPosition.coerceAtLeast(0L)

            _state.update {
                it.copy(
                    currentTrackId = activeController.currentMediaItem?.mediaId,
                    isPlaying = activeController.isPlaying,
                    isBuffering = isBuffering,
                    progressMs = position,
                    durationMs = duration,
                )
            }
            syncPlayerUiState()
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(shuffleEnabled = shuffleModeEnabled) }
            syncPlayerUiState()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = repeatMode) }
            syncPlayerUiState()
        }

        override fun onPlayerError(error: PlaybackException) {
            stopProgressTicker()
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = error.toUserMessage(),
                )
            }
            syncPlayerUiState()
        }
    }

    fun connect() {
        if (controller != null) return

        val ticket = connection.begin() ?: return
        val sessionToken = SessionToken(
            context,
            ComponentName(context, MusicPlaybackService::class.java),
        )
        val controllerFuture = MediaController.Builder(context, sessionToken)
            .setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    if (this@PlaybackController.controller === controller) release()
                }
            }).buildAsync()

        controllerFuture.addListener(
            {
                if (!connection.owns(ticket)) {
                    MediaController.releaseFuture(controllerFuture)
                    return@addListener
                }
                runCatching { controllerFuture.get() }
                    .onSuccess { mediaController ->
                        controller = mediaController
                        mediaController.addListener(playerListener)
                        _state.update {
                            it.copy(
                                isConnected = true,
                                currentTrackId = mediaController.currentMediaItem?.mediaId,
                                isPlaying = mediaController.isPlaying,
                                isBuffering = mediaController.playbackState == Player.STATE_BUFFERING,
                                progressMs = mediaController.currentPosition.coerceAtLeast(0L),
                                durationMs = mediaController.duration.coerceAtLeast(0L),
                                shuffleEnabled = mediaController.shuffleModeEnabled,
                                repeatMode = mediaController.repeatMode,
                                errorMessage = mediaController.playerError?.toUserMessage(),
                            )
                        }
                        syncPlayerUiState()
                        if (mediaController.isPlaying) {
                            startProgressTicker()
                        }
                        connection.complete(ticket, mediaController)
                    }
                    .onFailure { throwable ->
                        connection.reset()
                        _state.update {
                            it.copy(
                                isConnected = false,
                                errorMessage = context.getString(R.string.connection_failed),
                            )
                        }
                        syncPlayerUiState()
                    }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    private fun unavailable() {
        _state.update { it.copy(errorMessage = context.getString(com.shokhrukhyusupov.music.R.string.playlist_unavailable)) }
    }

    fun onTrackUiClicked(trackUi: TrackUiModel, playlist: List<TrackUiModel>) {
        if (trackUi.track.audioUrl.isNullOrBlank()) return unavailable()
        val index = playlist.indexOfFirst { it.track.id == trackUi.track.id }
        if (index >= 0) submitPlaylist(playlist, index, toggleCurrent = true)
    }

    fun enqueue(item: TrackUiModel) {
        if (item.track.audioUrl.isNullOrBlank()) return unavailable()
        runOrQueue { timelineQueue.append(item.toMediaItem()) }
    }

    fun playPlaylist(playlist: List<TrackUiModel>, startIndex: Int = 0) {
        if (playlist.isEmpty()) return
        val requested = startIndex.coerceIn(0, playlist.lastIndex)
        if (playlist[requested].track.audioUrl.isNullOrBlank()) return unavailable()
        submitPlaylist(playlist, requested, toggleCurrent = false)
    }

    private fun submitPlaylist(playlist: List<TrackUiModel>, requested: Int, toggleCurrent: Boolean) {
        val target = playlist[requested]
        val snapshot = playlist.toList()
        schedule {
            val (ids, items, start) = withContext(Dispatchers.Default) {
                val rows = snapshot.filterNot { it.track.audioUrl.isNullOrBlank() }
                val position = (0 until requested).count { !snapshot[it].track.audioUrl.isNullOrBlank() }
                Triple(rows.map { it.track.id }, rows.map { it.toMediaItem() }, position)
            }
            return@schedule { player ->
                if (toggleCurrent && player.currentMediaItem?.mediaId == target.track.id &&
                    timelineQueue.matches(ids) &&
                    player.playerError == null && _state.value.errorMessage == null) {
                    toggle(player)
                } else {
                    timelineQueue.replace(items, start, autoplay = true)
                    _state.update { it.copy(currentTrackId = target.track.id, progressMs = 0L, errorMessage = null) }
                    syncPlayerUiState()
                }
            }
        }
    }

    fun togglePlayPause() = runOrQueue(::toggle)

    private fun toggle(player: MediaController) {
        if (player.playWhenReady && player.playbackState != Player.STATE_ENDED) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) player.seekToDefaultPosition()
            if (player.playbackState == Player.STATE_IDLE || player.playerError != null) player.prepare()
            player.play()
        }
    }

    fun playPrevious() {
        runOrQueue { mediaController ->
            if (mediaController.hasPreviousMediaItem()) {
                mediaController.seekToPreviousMediaItem()
            } else {
                mediaController.seekTo(0L)
            }
        }
    }

    fun playNext() {
        runOrQueue { mediaController ->
            if (mediaController.hasNextMediaItem()) {
                mediaController.seekToNextMediaItem()
            }
        }
    }

    fun seekTo(positionMs: Long) {
        val safePosition = positionMs.coerceAtLeast(0L)
        runOrQueue { mediaController ->
            mediaController.seekTo(safePosition)
            _state.update { it.copy(progressMs = safePosition) }
            syncPlayerUiState()
        }
    }

    fun toggleShuffle() {
        runOrQueue { mediaController ->
            val next = !mediaController.shuffleModeEnabled
            mediaController.shuffleModeEnabled = next
            _state.update { it.copy(shuffleEnabled = next) }
            syncPlayerUiState()
        }
    }

    fun cycleRepeatMode() {
        runOrQueue { mediaController ->
            val nextMode = when (mediaController.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
            mediaController.repeatMode = nextMode
            _state.update { it.copy(repeatMode = nextMode) }
            syncPlayerUiState()
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun release() {
        epoch++
        stopProgressTicker()
        connection.reset()
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
        _state.update {
            it.copy(
                isConnected = false,
                isPlaying = false,
                isBuffering = false,
            )
        }
        syncPlayerUiState()
    }

    private fun startProgressTicker() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive) {
                val activeController = controller ?: break
                if (!activeController.isPlaying) break

                val position = activeController.currentPosition.coerceAtLeast(0L)
                val duration = activeController.duration.coerceAtLeast(0L)
                _state.update {
                    it.copy(
                        progressMs = position,
                        durationMs = duration,
                    )
                }
                syncPlayerUiState()
                delay(PROGRESS_TICK_MS.milliseconds)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun syncPlayerUiState() {
        val current = _state.value
        val repeatUi = when (current.repeatMode) {
            Player.REPEAT_MODE_ONE -> RepeatModeUi.ONE
            Player.REPEAT_MODE_ALL -> RepeatModeUi.ALL
            else -> RepeatModeUi.OFF
        }
        _playerUiState.value = PlayerUiState(
            currentTrack = current.currentTrackId?.let { id ->
                timelineQueue.currentTrack(id)
            },
            isPlaying = current.isPlaying,
            progressMs = current.progressMs,
            durationMs = current.durationMs,
            isBuffering = current.isBuffering,
            shuffleEnabled = current.shuffleEnabled,
            repeatMode = repeatUi,
        )
    }

    private val commands = Mutex()
    private var epoch = 0L

    private fun runOrQueue(action: (MediaController) -> Unit) = schedule { action }

    // Serialize preparation and dispatch so an enqueue cannot overtake a large playlist.
    private fun schedule(prepare: suspend () -> (MediaController) -> Unit) {
        val expected = epoch
        scope.launch {
            commands.withLock {
                if (expected != epoch) return@withLock
                val action = prepare()
                if (expected != epoch) return@withLock
                val active = controller
                if (active != null) action(active) else {
                    connection.enqueue(action)
                    connect()
                }
            }
        }
    }

    private fun PlaybackException.toUserMessage(): String = when (errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            -> context.getString(R.string.playlist_unavailable)

        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
        PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
            -> context.getString(R.string.playlist_unavailable)

        PlaybackException.ERROR_CODE_DECODING_FAILED,
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            -> context.getString(R.string.format_failed)

        else -> context.getString(R.string.playback_failed, errorCode)
    }
}

internal fun TrackUiModel.toMediaItem(): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(track.title)
        .setArtist(artistName)
        .apply {
            val cover = track.coverUrl
            if (!cover.isNullOrBlank()) {
                setArtworkUri(cover.toUri())
            }
        }
        .build()

    return MediaItem.Builder()
        .setTag(this)
        .setMediaId(track.id)
        .setMediaMetadata(metadata)
        .apply {
            val url = track.audioUrl
            if (!url.isNullOrBlank()) {
                setUri(url)
            }
        }
        .build()
}
