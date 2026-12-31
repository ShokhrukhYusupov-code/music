package com.shokhrukhyusupov.music.playback

import android.content.Intent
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
                if (!recorded && player.isPlaying) {
                    player.currentMediaItem?.let { deviceMusic.updateListening(it.mediaId) }
                    recorded = true
                }
            }
        })
        queue.attach(exoPlayer)
        player = exoPlayer
        mediaSession = MediaSession.Builder(this, exoPlayer).build()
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