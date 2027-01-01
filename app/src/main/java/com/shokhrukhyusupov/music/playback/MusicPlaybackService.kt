package com.shokhrukhyusupov.music.playback

import android.content.Intent
import androidx.media3.common.Player
import androidx.media3.exoplayer.source.ShuffleOrder
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import kotlinx.coroutines.*
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

@dagger.hilt.android.AndroidEntryPoint
class MusicPlaybackService : MediaSessionService() {
    @javax.inject.Inject lateinit var deviceMusic: com.shokhrukhyusupov.music.data.datasource.local.DeviceMusic

    @javax.inject.Inject lateinit var queue: PlaybackQueue

    @javax.inject.Inject lateinit var bookmarks: QueueResumeStore
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var queueChanged = false
    private var player: ExoPlayer? = null
    private var mediaSession: MediaSession? = null

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()

        val exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .setUsage(C.USAGE_MEDIA)
                    .build(),
                /* handleAudioFocus = */ true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()

        exoPlayer.addListener(object : androidx.media3.common.Player.Listener {
            private var recorded = false
            override fun onMediaItemTransition(item: androidx.media3.common.MediaItem?, reason: Int) {
                recorded = false
            }

            override fun onEvents(player: androidx.media3.common.Player, events: androidx.media3.common.Player.Events) {
                if (events.containsAny(Player.EVENT_TIMELINE_CHANGED, Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED)) {
                    queueChanged = true
                }
                if (events.containsAny(Player.EVENT_TIMELINE_CHANGED, Player.EVENT_IS_PLAYING_CHANGED,
                        Player.EVENT_POSITION_DISCONTINUITY, Player.EVENT_REPEAT_MODE_CHANGED,
                        Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED)) checkpoint()
                if (!recorded && player.isPlaying) {
                    player.currentMediaItem?.let { deviceMusic.updateListening(it.mediaId) }
                    recorded = true
                }
            }
        })
        queue.attach(exoPlayer, indexed = { checkpoint() }) { id ->
            deviceMusic.catalog.value.tracks.firstOrNull { it.id == id }?.let {
                TrackUiModel(it, it.artistName.orEmpty())
            }
        }
        player = exoPlayer
        mediaSession = MediaSession.Builder(this, exoPlayer)
            .setCallback(PlaybackAccess)
            .build()
        serviceScope.launch { resumeIfIdle(exoPlayer) }
        serviceScope.launch {
            while (isActive) {
                delay(15000)
                if (exoPlayer.isPlaying) checkpoint()
            }
        }
    }

    private fun checkpoint() {
        if (queueChanged) queue.bookmark()?.let(bookmarks::save)
    }

    @OptIn(UnstableApi::class)
    private suspend fun resumeIfIdle(target: ExoPlayer) {
        val saved = bookmarks.load() ?: return
        if (queueChanged) return
        val catalog = deviceMusic.scan()
        if (!catalog.allowed || catalog.failed) return
        val (resume, items) = withContext(Dispatchers.Default) {
            val resolved = saved.resolve(catalog.tracks) ?: return@withContext null
            resolved to resolved.tracks.map { TrackUiModel(it, it.artistName.orEmpty()).toMediaItem() }
        } ?: return
        // Never replace a queue the user started while MediaStore was loading.
        if (queueChanged || target.mediaItemCount != 0 || target.playWhenReady) return
        queue.replace(items, resume.index, resume.position, autoplay = false)
        target.repeatMode = saved.repeatMode.coerceIn(Player.REPEAT_MODE_OFF, Player.REPEAT_MODE_ALL)
        if (resume.shuffle.isNotEmpty()) {
            target.setShuffleOrder(ShuffleOrder.DefaultShuffleOrder(resume.shuffle.toIntArray(), System.nanoTime()))
            target.shuffleModeEnabled = true
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val currentPlayer = player
        if (currentPlayer == null || !currentPlayer.playWhenReady || currentPlayer.mediaItemCount == 0) {
            stopSelf()
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        checkpoint()
        queue.attach(null)
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        player = null
        super.onDestroy()
    }
}
