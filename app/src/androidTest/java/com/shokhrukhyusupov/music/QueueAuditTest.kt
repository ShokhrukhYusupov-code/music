package com.shokhrukhyusupov.music

import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.platform.app.InstrumentationRegistry
import com.shokhrukhyusupov.music.playback.PlaybackQueue
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Test

class QueueAuditTest {
    @Test fun twoConsecutiveRemovals() = runBlocking {
        val items = List(500) {
            MediaItem.Builder().setMediaId("$it").setUri("content://qa.invalid/$it").build()
        }
        withContext(Dispatchers.Main) {
            val player = ExoPlayer.Builder(InstrumentationRegistry.getInstrumentation().targetContext).build()
            val queue = PlaybackQueue()
            queue.attach(player)
            try {
                player.setMediaItems(items, 0, 0)
                val keys = withTimeout(10000) { queue.state.first { it.upcoming.size == 499 }.upcoming }
                queue.remove(keys[0].key)
                queue.remove(keys[1].key)
                withTimeout(10000) { queue.state.first { it.upcoming.size == 497 } }
                assertEquals(498, player.mediaItemCount)
                assertEquals("3", player.getMediaItemAt(1).mediaId)
                val rest = queue.state.value.upcoming
                queue.move(rest.last().key, rest.first().key)
                queue.remove(rest.first().key)
                withTimeout(10000) { queue.state.first { it.upcoming.size == 496 } }
                assertEquals("499", player.getMediaItemAt(1).mediaId)
                assertEquals("4", player.getMediaItemAt(2).mediaId)
                queue.remove(rest[1].key)
                queue.clear()
                withTimeout(10000) { queue.state.first { it.upcoming.isEmpty() } }
                assertEquals("0", player.currentMediaItem?.mediaId)
                assertEquals(1, player.mediaItemCount)
            } finally {
                queue.attach(null)
                player.release()
            }
        }
    }
}
