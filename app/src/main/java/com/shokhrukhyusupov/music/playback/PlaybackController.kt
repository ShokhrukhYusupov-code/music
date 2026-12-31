package com.shokhrukhyusupov.music.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.shokhrukhyusupov.music.core.ui.component.player.PlayerUiState
import com.shokhrukhyusupov.music.core.ui.component.player.RepeatModeUi
import com.shokhrukhyusupov.music.domain.model.Track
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
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds
import androidx.core.net.toUri

private const val PROGRESS_TICK_MS = 500L

@Singleton
class PlaybackController @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private val _playerUiState = MutableStateFlow(PlayerUiState())
    val playerUiState: StateFlow<PlayerUiState> = _playerUiState.asStateFlow()

    private var controller: MediaController? = null
    private var pendingAction: ((MediaController) -> Unit)? = null
    private var progressJob: Job? = null

    private var queueIds = emptyList<String>()
    private val tracksById = mutableMapOf<String, TrackUiModel>()

    private val playerListener = object : Player.Listener {
        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            val player = controller ?: return
            queueIds = List(player.mediaItemCount) { player.getMediaItemAt(it).mediaId }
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
                    progressMs = 0L,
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

        val sessionToken = SessionToken(
            context,
            ComponentName(context, MusicPlaybackService::class.java),
        )
        val controllerFuture = MediaController.Builder(context, sessionToken).buildAsync()

        controllerFuture.addListener(
            {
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
                        pendingAction?.invoke(mediaController)
                        pendingAction = null
                    }
                    .onFailure { throwable ->
                        _state.update {
                            it.copy(
                                isConnected = false,
                                errorMessage = throwable.localizedMessage
                                    ?: "Не удалось подключиться к плееру",
                            )
                        }
                        syncPlayerUiState()
                    }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun onTrackClicked(track: Track, playlist: List<Track>, artistName: String = "") {
        val uiPlaylist = playlist.map { item ->
            tracksById[item.id] ?: TrackUiModel(
                track = item,
                artistName = if (item.id == track.id) artistName else "",
            )
        }
        onTrackUiClicked(
            trackUi = TrackUiModel(track = track, artistName = artistName),
            playlist = uiPlaylist,
        )
    }

    fun onTrackUiClicked(trackUi: TrackUiModel, playlist: List<TrackUiModel>) {
        val index = playlist.indexOfFirst { it.track.id == trackUi.track.id }
            .takeIf { it >= 0 } ?: return
        val currentState = _state.value

        val sameQueue = queueIds.size == playlist.size && playlist.indices.all { queueIds[it] == playlist[it].track.id }
        cachePlaylist(playlist)
        _state.update { it.copy(errorMessage = null) }

        if (sameQueue && currentState.currentTrackId == trackUi.track.id && currentState.errorMessage == null) {
            togglePlayPause()
            return
        }

        val mediaItems = playlist.map { it.toMediaItem() }
        runOrQueue { mediaController ->
            mediaController.setMediaItems(mediaItems, index, 0L)
            mediaController.prepare()
            mediaController.play()
            _state.update {
                it.copy(
                    currentTrackId = trackUi.track.id,
                    isPlaying = true,
                    progressMs = 0L,
                    errorMessage = null,
                )
            }
            syncPlayerUiState()
            startProgressTicker()
        }
    }

    fun enqueue(item: TrackUiModel) {
        runOrQueue { player ->
            tracksById[item.track.id] = item
            queueIds = queueIds + item.track.id
            val empty = player.mediaItemCount == 0
            player.addMediaItem(item.toMediaItem())
            if (empty) player.prepare()
        }
    }

    fun playPlaylist(playlist: List<TrackUiModel>, startIndex: Int = 0) {
        if (playlist.isEmpty()) return
        val safeIndex = startIndex.coerceIn(0, playlist.lastIndex)
        val target = playlist[safeIndex]

        cachePlaylist(playlist)
        val mediaItems = playlist.map { it.toMediaItem() }

        runOrQueue { mediaController ->
            mediaController.setMediaItems(mediaItems, safeIndex, 0L)
            mediaController.prepare()
            mediaController.play()
            _state.update {
                it.copy(
                    currentTrackId = target.track.id,
                    isPlaying = true,
                    progressMs = 0L,
                    errorMessage = null,
                )
            }
            syncPlayerUiState()
            startProgressTicker()
        }
    }

    fun togglePlayPause() {
        runOrQueue { mediaController ->
            if (mediaController.isPlaying) {
                mediaController.pause()
            } else {
                if (mediaController.playbackState == Player.STATE_IDLE ||
                    mediaController.playerError != null
                ) {
                    mediaController.prepare()
                }
                mediaController.play()
            }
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
        stopProgressTicker()
        pendingAction = null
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

    private fun cachePlaylist(playlist: List<TrackUiModel>) {
        queueIds = playlist.map { it.track.id }
        tracksById.clear()
        playlist.forEach { item ->
            tracksById[item.track.id] = item
        }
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
            currentTrack = current.currentTrackId?.let { tracksById[it] },
            isPlaying = current.isPlaying,
            progressMs = current.progressMs,
            durationMs = current.durationMs,
            isBuffering = current.isBuffering,
            shuffleEnabled = current.shuffleEnabled,
            repeatMode = repeatUi,
        )
    }

    private fun runOrQueue(action: (MediaController) -> Unit) {
        val activeController = controller
        if (activeController != null) {
            action(activeController)
        } else {
            pendingAction = action
            connect()
        }
    }

    private fun TrackUiModel.toMediaItem(): MediaItem {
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

    private fun PlaybackException.toUserMessage(): String = when (errorCode) {
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
        PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
            -> "Ошибка сети при загрузке трека"

        PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS,
        PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND,
        PlaybackException.ERROR_CODE_IO_UNSPECIFIED,
            -> "Аудиофайл недоступен или повреждён"

        PlaybackException.ERROR_CODE_DECODING_FAILED,
        PlaybackException.ERROR_CODE_DECODER_INIT_FAILED,
            -> "Не удалось декодировать аудиоформат"

        else -> localizedMessage ?: "Ошибка воспроизведения (код $errorCode)"
    }
}
