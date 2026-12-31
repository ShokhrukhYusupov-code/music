package com.shokhrukhyusupov.music

import com.shokhrukhyusupov.music.core.ui.component.TabDrag
import com.shokhrukhyusupov.music.core.ui.component.moveTab
import com.shokhrukhyusupov.music.core.ui.component.orderedTabs
import com.shokhrukhyusupov.music.core.ui.component.pinnedTabs
import org.junit.Assert.assertEquals
import org.junit.Test

class TabOrderTest {
    private val ids = listOf("folder", "PLAYLISTS", "ARTISTS", "DOWNLOADED")

    @Test
    fun moveInBothDirectionsPreservesTheOthers() {
        val moved = ids.moveTab(0, 3)
        assertEquals(listOf("PLAYLISTS", "ARTISTS", "DOWNLOADED", "folder"), moved)
        assertEquals(ids, moved.moveTab(3, 0))
    }

    @Test
    fun mergeKeepsSavedOrderWhenFoldersChange() {
        val saved = listOf("ARTISTS", "ALBUMS", "PLAYLISTS", "ARTISTS", "DOWNLOADED")
        assertEquals(listOf("folder", "ARTISTS", "PLAYLISTS", "DOWNLOADED"), orderedTabs(ids, saved))
        assertEquals(ids, orderedTabs(ids, emptyList()))
    }

    @Test
    fun crossingNeighborCenterChangesDestination() {
        val drag = TabDrag(1, 150f, listOf(50f, 180f, 380f, 520f))
        assertEquals(1, drag.target(0f))
        assertEquals(0, drag.target(-135f))
        assertEquals(1, drag.target(195f))
        assertEquals(2, drag.target(205f))
        assertEquals(3, drag.target(500f))
    }

    @Test
    fun filtersMoveInSelectionOrderAndReturnToSavedSlots() {
        val saved = ids.moveTab(0, 2)
        assertEquals(listOf("DOWNLOADED", "ARTISTS", "PLAYLISTS", "folder"),
            pinnedTabs(saved, listOf("DOWNLOADED", "ARTISTS")))
        assertEquals(listOf("ARTISTS", "PLAYLISTS", "folder", "DOWNLOADED"),
            pinnedTabs(saved, listOf("ARTISTS")))
        assertEquals(saved, pinnedTabs(saved, emptyList()))
        assertEquals(saved, pinnedTabs(saved, listOf("ALBUMS", "PLAYLISTS", "PLAYLISTS")))
    }
}
