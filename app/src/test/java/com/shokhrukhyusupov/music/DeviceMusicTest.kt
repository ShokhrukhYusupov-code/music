package com.shokhrukhyusupov.music

import com.shokhrukhyusupov.music.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class DeviceMusicTest {
    private val options = ScanOptions(minSeconds = 10, minKb = 100, excluded = setOf("Private"))
    private fun ScanOptions.show(folder: String = "Music", name: String = "song.mp3", time: Long = 10000,
        bytes: Long = 102400, voice: Boolean = false) = accepts(folder, name, time, bytes, voice)

    @Test fun sizeDurationAndFolderSelection() {
        assertTrue(options.show())
        assertFalse(options.show(time = 9999))
        assertFalse(options.show(bytes = 102399))
        assertFalse(options.show(folder = "Private"))
    }

    @Test fun voiceAndHiddenFilesAreOptional() {
        assertFalse(options.show(voice = true))
        assertFalse(options.show(name = "PTT-1.opus"))
        assertFalse(options.show("Music/.hidden"))
        assertTrue(options.copy(hidden = true, excludeVoice = false).show("Music/.hidden", voice = true))
    }

    @Test fun mixesUseListeningHistoryAndIgnoreMissingSongs() {
        val tracks = (1..3).map { Track("$it", "Song", "artist", "album", 1000, null, added = it.toLong()) }
        val now = 60L * 86400000
        val history = mapOf("1" to Listening(5, 1), "2" to Listening(1, now),
            "3" to Listening(favorite = true), "deleted" to Listening(100, now))
        fun ids(mix: Mix) = tracks.mix(mix, history, now).map { it.id }
        assertEquals(listOf("1"), ids(Mix.FORGOTTEN))
        assertEquals(listOf("2", "1"), ids(Mix.RECENT))
        assertEquals(listOf("1", "2"), ids(Mix.FREQUENT))
        assertEquals(listOf("3"), ids(Mix.NEVER))
        assertEquals(listOf("3", "2", "1"), ids(Mix.ADDED))
    }
}
