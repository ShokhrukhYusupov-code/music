package com.shokhrukhyusupov.music

import com.shokhrukhyusupov.music.domain.model.LibraryFolder
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.presentation.home.HomeTab
import com.shokhrukhyusupov.music.presentation.home.filterHome
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeFiltersTest {
    private val items = listOf("Artist", "Podcast host", "AudioBook reader").map {
        TrackUiModel(Track(it, it, it, "album", 1000, null), it)
    }

    @Test fun combiningCategoriesKeepsPlaybackOrder() {
        val filters = listOf(HomeTab.AUDIOBOOKS.name, HomeTab.MUSIC.name)
        assertEquals(listOf(items.first(), items.last()), items.filterHome(filters))
    }

    @Test fun clearingCategoriesRestoresEverything() {
        assertEquals(listOf(items[1]), items.filterHome(listOf(HomeTab.PODCASTS.name)))
        assertEquals(items, items.filterHome(emptyList()))
    }

    @Test fun customFiltersCombineWithCategoriesWithoutDuplicatingTracks() {
        val first = LibraryFolder("a", "Morning", setOf(items[1].track.id, "missing"))
        val second = LibraryFolder("b", "Evening", setOf(items[1].track.id, items[2].track.id))
        val folders = listOf(first, second)
        assertEquals(listOf(items[1]), items.filterHome(listOf("a"), folders))
        assertEquals(items.drop(1), items.filterHome(listOf("a", "b"), folders))
        assertEquals(items, items.filterHome(listOf("a", "b", HomeTab.MUSIC.name), folders))
    }
}
