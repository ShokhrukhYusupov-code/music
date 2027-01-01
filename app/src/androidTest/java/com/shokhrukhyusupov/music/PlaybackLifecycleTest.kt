package com.shokhrukhyusupov.music

import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.test.platform.app.InstrumentationRegistry
import com.shokhrukhyusupov.music.core.di.SettingsDataStoreModule
import com.shokhrukhyusupov.music.data.datasource.local.DeviceMusic
import com.shokhrukhyusupov.music.data.datasource.local.SqliteTrackDataSource
import com.shokhrukhyusupov.music.data.db.MusicDatabaseHelper
import com.shokhrukhyusupov.music.data.storage.SecureStorageImpl
import com.shokhrukhyusupov.music.playback.PlaybackController
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test

class PlaybackLifecycleTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun appControllerCanEditQueueWithoutPlayback() = runBlocking {
        val component = android.content.ComponentName(context,
            com.shokhrukhyusupov.music.playback.MusicPlaybackService::class.java)
        val token = androidx.media3.session.SessionToken(context, component)
        val future = withContext(Dispatchers.Main) {
            androidx.media3.session.MediaController.Builder(context, token).buildAsync()
        }
        val controller = future.get(10, java.util.concurrent.TimeUnit.SECONDS)
        withContext(Dispatchers.Main) {
            try {
                assertTrue(controller.isCommandAvailable(androidx.media3.common.Player.COMMAND_CHANGE_MEDIA_ITEMS))
                val items = listOf("one","two","two").map {
                    androidx.media3.common.MediaItem.Builder().setMediaId(it)
                        .setUri("content://qa.invalid/$it").build()
                }
                controller.setMediaItems(items)
                controller.moveMediaItem(2, 0)
                assertEquals("two", controller.getMediaItemAt(0).mediaId)
                controller.removeMediaItem(1)
                assertEquals(2, controller.mediaItemCount)
                controller.clearMediaItems()
                assertEquals(0, controller.mediaItemCount)
            } finally {
                controller.release()
            }
        }
    }

    @Test fun missingAudioIsNeverEnqueued() {
        val player = PlaybackController(context, com.shokhrukhyusupov.music.playback.PlaybackQueue())
        val track = com.shokhrukhyusupov.music.domain.model.Track("unknown", "Test", "a", "b", 0, null)
        val row = com.shokhrukhyusupov.music.presentation.model.TrackUiModel(track, "Unknown")
        player.enqueue(row)
        assertNotNull(player.state.value.errorMessage)
        player.playPlaylist(listOf(row))
        assertFalse(player.state.value.isConnected || player.state.value.isPlaying)
    }

    @Test fun releaseDuringConnectAndReconnect() = runBlocking {
        val player = PlaybackController(context, com.shokhrukhyusupov.music.playback.PlaybackQueue())
        try {
            withContext(Dispatchers.Main) {
                player.connect()
                player.connect()
                player.release()
                player.connect()
            }
            withTimeout(10000) { player.state.first { it.isConnected } }
        } finally {
            withContext(Dispatchers.Main) { player.release() }
        }
        assertFalse(player.state.value.isConnected)
    }

    @Test fun deniedPermissionDoesNotStartScanOrReportStorageFailure() = runBlocking {
        val denied = object : ContextWrapper(context) {
            override fun checkSelfPermission(permission: String) = PackageManager.PERMISSION_DENIED
        }
        MusicDatabaseHelper(context, null).use { db ->
            val music = DeviceMusic(denied, SettingsDataStoreModule.provideSettingsDataStore(denied),
                SecureStorageImpl(denied), SqliteTrackDataSource(db),
                com.shokhrukhyusupov.music.data.datasource.local.ListeningStore(db))
            val result = music.scan(true)
            assertFalse(result.allowed || result.failed || result.loading)
            assertTrue(result.tracks.isEmpty())
        }
    }
}
