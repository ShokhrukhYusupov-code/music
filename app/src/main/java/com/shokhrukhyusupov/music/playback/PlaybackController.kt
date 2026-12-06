package com.shokhrukhyusupov.music.playback

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.shokhrukhyusupov.music.domain.model.Track
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlaybackController @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val _state = MutableStateFlow(PlaybackUiState())
    val state: StateFlow<PlaybackUiState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var pendingAction: ((MediaController) -> Unit)? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update {
                it.copy(
                    isPlaying = isPlaying,
                    errorMessage = if (isPlaying) null else it.errorMessage,
                )
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            _state.update {
                it.copy(
                    currentTrackId = mediaItem?.mediaId,
                    errorMessage = null,
                )
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val activeController = controller ?: return
            _state.update {
                it.copy(
                    currentTrackId = activeController.currentMediaItem?.mediaId,
                    isPlaying = activeController.isPlaying,
                )
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    errorMessage = error.toUserMessage(),
                )
            }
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
                                errorMessage = mediaController.playerError?.toUserMessage(),
                            )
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
                    }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun onTrackClicked(track: Track, playlist: List<Track>) {
        val index = playlist.indexOfFirst { it.id == track.id }.takeIf { it >= 0 } ?: return
        val currentState = _state.value

        _state.update { it.copy(errorMessage = null) }

        if (currentState.currentTrackId == track.id) {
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
            return
        }

        val mediaItems = playlist.map { it.toMediaItem() }
        runOrQueue { mediaController ->
            mediaController.setMediaItems(mediaItems, index, 0L)
            mediaController.prepare()
            mediaController.play()
            _state.update {
                it.copy(
                    currentTrackId = track.id,
                    isPlaying = true,
                    errorMessage = null,
                )
            }
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun release() {
        pendingAction = null
        controller?.removeListener(playerListener)
        controller?.release()
        controller = null
        _state.update {
            it.copy(
                isConnected = false,
                isPlaying = false,
            )
        }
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

    private fun Track.toMediaItem(): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .build()

        return MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(metadata)
            .apply {
                if (!audioUrl.isNullOrBlank()) {
                    setUri(audioUrl)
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