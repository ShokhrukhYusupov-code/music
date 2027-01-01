package com.shokhrukhyusupov.music

import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.playback.QueueBookmark
import org.junit.Assert.*
import org.junit.Test

class QueueBookmarkTest {
    private val tracks = listOf("a", "b").map { Track(it, it, "artist", "album", 9000, null, "content://qa/$it") }
    private val bookmark = QueueBookmark(listOf("a", "x", "a", "b"), 2, 4321, shuffleOrder = listOf(3, 2, 1, 0))

    @Test fun duplicatesKeepTheirPositionAfterMissingFilesAreRemoved() {
        val result = checkNotNull(bookmark.resolve(tracks))
        assertEquals(listOf("a", "a", "b"), result.tracks.map { it.id })
        assertEquals(1, result.index)
        assertEquals(4321L, result.position)
        assertEquals(listOf(2, 1, 0), result.shuffle)
    }

    @Test fun missingCurrentTrackResetsPosition() {
        val result = checkNotNull(bookmark.copy(index = 1).resolve(tracks))
        assertEquals(0L, result.position)
        assertEquals(1, result.index)
        assertNull(bookmark.resolve(emptyList()))
        assertNull(bookmark.copy(index = 20).resolve(tracks))
    }
}
