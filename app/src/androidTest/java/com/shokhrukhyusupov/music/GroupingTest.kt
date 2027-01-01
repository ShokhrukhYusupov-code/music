package com.shokhrukhyusupov.music

import com.shokhrukhyusupov.music.domain.model.*
import com.shokhrukhyusupov.music.presentation.library.*
import org.junit.Assert.assertEquals
import org.junit.Test

class GroupingTest {
    @Test fun groupsAndDetailsAgreeAtDifferentCatalogSizes() {
        for (size in listOf(100, 1000, 10000)) {
            val tracks = List(size) {
                Track("track$it", "Title", "a", "b", 1000, null,
                    source = if (it % 2 == 0) TrackSource.DEVICE else TrackSource.DOWNLOADED,
                    artistName = "Artist ${it % 12}", folder = "folder${it % 8}", added = it.toLong())
            }
            val history = tracks.associate { it.id to Listening(1, 1, true) }
            val start = android.os.SystemClock.elapsedRealtime()
            val playlists = devicePlaylists(tracks, history, emptyList(), emptySet(), "Unknown",
                Mix.entries.drop(1).map { it.name }, "Downloads")
            val elapsed = android.os.SystemClock.elapsedRealtime() - start
            android.util.Log.i("MusicQaTiming", "Grouped $size tracks in $elapsed ms")
            for (group in playlists) {
                val tracksInGroup = groupTracks(group.type, tracks, history, "Unknown", System.currentTimeMillis(), group.id)
                assertEquals(group.count, tracksInGroup.getValue(group.id).size)
            }
        }
    }
}
