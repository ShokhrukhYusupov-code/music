package com.shokhrukhyusupov.music

import android.content.res.Configuration
import androidx.test.platform.app.InstrumentationRegistry
import com.shokhrukhyusupov.music.playback.PlaybackQueue
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import org.junit.Assert.*
import org.junit.Test
import java.util.Locale
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class InterfaceTest {
    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()

    @Test fun localeArgumentsAndPlayerLabels() {
        val labels = mutableSetOf<String>()
        for (tag in listOf("en", "uz", "ru")) {
            val context = instrumentation.targetContext
            val config = Configuration(context.resources.configuration).apply {
                setLocale(Locale.forLanguageTag(tag))
                fontScale = 1.6f
            }
            val translated = context.createConfigurationContext(config)
            val message = translated.getString(R.string.playlist_missing, 12, 34)
            assertTrue(message.contains("12") && message.contains("34"))
            labels.add(translated.getString(R.string.playlist_delete))
        }
        assertEquals(3, labels.size)
    }

    @Test fun repeatedQueueEditsKeepCurrentItem() = runBlocking {
        withContext(Dispatchers.Main) {
            val player = ExoPlayer.Builder(instrumentation.targetContext).build()
            val queue = PlaybackQueue()
            queue.attach(player)
            try {
                fun item(id: String) = MediaItem.Builder().setMediaId(id).setUri("content://qa.invalid/$id").build()
                player.setMediaItems(listOf(item("one"),item("two"),item("two"),item("four")), 0, 111)
                val original = withTimeout(3000) { queue.state.first { it.upcoming.size == 3 }.upcoming }
                assertEquals(3, original.map { it.key }.distinct().size)
                queue.move(original.last().key, original.first().key)
                assertEquals("four", player.getMediaItemAt(1).mediaId)
                yield()
                repeat(100) {
                    player.addMediaItem(item("extra"))
                    assertEquals("append $it", 4, queue.state.value.upcoming.size)
                    val extra = queue.state.value.upcoming.last()
                    queue.remove(extra.key)
                    assertEquals("remove $it", 3, queue.state.value.upcoming.size)
                }
                assertEquals(4, player.mediaItemCount)
                assertEquals(4, queue.retainedKeys)
                queue.attach(null)
                assertEquals(0, queue.retainedKeys)
                queue.attach(player)
                assertEquals(3, queue.state.value.upcoming.size)
                player.shuffleModeEnabled = true
                player.seekTo(player.currentTimeline.getFirstWindowIndex(true), 111)
                yield()
                val before = queue.state.value.upcoming
                queue.move(before.last().key, before.first().key)
                assertEquals(before.last().key, queue.state.value.upcoming.first().key)
                queue.clear()
                assertEquals(1, player.mediaItemCount)
                assertEquals(111L, player.currentPosition)
            } finally {
                queue.attach(null)
                player.release()
            }
        }
    }

    @Test fun largeQueueDiscardsObsoleteIndex() = runBlocking {
        val items = List(1000) {
            MediaItem.Builder().setMediaId("$it").setUri("content://qa.invalid/$it").build()
        }
        withContext(Dispatchers.Main) {
            val player = ExoPlayer.Builder(instrumentation.targetContext).build()
            val queue = PlaybackQueue()
            queue.attach(player)
            try {
                player.setMediaItems(items, 0, 0)
                player.setMediaItems(items.take(800), 10, 321)
                val upcoming = withTimeout(10000) { queue.state.first { it.upcoming.size == 789 }.upcoming }
                queue.move(upcoming.last().key, upcoming.first().key)
                withTimeout(10000) { queue.state.first { it.upcoming.firstOrNull()?.key == upcoming.last().key } }
                assertEquals(800, queue.retainedKeys)
                assertEquals("799", player.getMediaItemAt(11).mediaId)
                assertEquals(321L, player.currentPosition)
            } finally {
                queue.attach(null)
                player.release()
            }
        }
    }
}
