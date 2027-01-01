package com.shokhrukhyusupov.music

import com.shokhrukhyusupov.music.domain.model.Mix
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.domain.model.TrackSource
import com.shokhrukhyusupov.music.presentation.library.LibraryTab
import com.shokhrukhyusupov.music.presentation.library.devicePlaylists
import org.junit.Assert.*
import org.junit.Test
import com.shokhrukhyusupov.music.domain.model.Listening
import com.shokhrukhyusupov.music.domain.model.mix

class DevicePlaylistsTest {
    private val song = Track("1", "Song", "a", "album", 1000, null,
        source = TrackSource.DEVICE, artistName = "Artist", folder = "Music")
    private val tracks = listOf(song, song.copy(id = "2", folder = "Download", source = TrackSource.DOWNLOADED))

    private fun groups(filter: LibraryTab? = null, hidden: Set<String> = emptySet()) =
        devicePlaylists(tracks, emptyMap(), listOfNotNull(filter?.name), hidden, "Unknown",
            Mix.entries.drop(1).map { it.name }, "Downloads")

    @Test fun categoryShowsOnlyMatchingPlaylists() {
        assertEquals(2, groups(LibraryTab.ARTISTS).single().count)
        assertEquals(1, groups(LibraryTab.DOWNLOADED).single().count)
        assertEquals(2, groups(LibraryTab.FOLDERS).size)
        assertTrue(groups(LibraryTab.PLAYLISTS).isEmpty())
    }

    @Test fun hiddenGroupsDoNotLeakIntoUnfilteredLibrary() {
        val visible = groups(hidden = setOf("FOLDERS", "ARTISTS"))
        assertTrue(visible.none { it.type == LibraryTab.ARTISTS || it.type == LibraryTab.FOLDERS })
        assertTrue(visible.any { it.type == LibraryTab.DOWNLOADED })
        assertEquals(groups(LibraryTab.MIXES), visible.filter { it.type == LibraryTab.MIXES })
    }

    @Test fun multipleFiltersCombineOnlyRequestedCategories() {
        val selected = listOf(LibraryTab.ARTISTS.name, LibraryTab.DOWNLOADED.name)
        val result = devicePlaylists(tracks, emptyMap(), selected, emptySet(), "Unknown", emptyList(), "Downloads")
        assertEquals(groups(LibraryTab.ARTISTS) + groups(LibraryTab.DOWNLOADED), result)
    }

    @Test fun summaryMatchesSortedDetailsWithTiesAndMoreThanFiftySongs() {
        val songs = List(160) { song.copy(id = "$it", coverUrl = "cover$it", added = (it % 9).toLong()) }
        val history = songs.take(130).mapIndexed { i, track ->
            track.id to Listening(i % 10, (i % 7).toLong(), i % 2 == 0)
        }.toMap()
        val groups = devicePlaylists(songs, history, listOf("MIXES"), emptySet(), "?",
            Mix.entries.drop(1).map { it.name }, "Downloads")
        assertEquals(Mix.entries.size - 1, groups.size)
        for (group in groups) {
            val details = songs.mix(Mix.valueOf(group.id), history, System.currentTimeMillis())
            assertEquals(details.size, group.count)
            assertEquals(details.firstOrNull()?.coverUrl, group.cover)
        }
    }
}
