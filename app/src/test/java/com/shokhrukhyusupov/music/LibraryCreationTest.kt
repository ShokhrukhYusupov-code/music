package com.shokhrukhyusupov.music

import com.shokhrukhyusupov.music.presentation.library.LibraryUiState
import com.shokhrukhyusupov.music.presentation.library.beginCreation
import org.junit.Assert.*
import org.junit.Test
import com.shokhrukhyusupov.music.presentation.library.playlistItems
import com.shokhrukhyusupov.music.presentation.playlist.addtracks.accessError
import com.shokhrukhyusupov.music.data.datasource.local.DeviceCatalog
import com.shokhrukhyusupov.music.domain.model.Track

class LibraryCreationTest {
    @Test fun duplicateSubmitIsBlockedUntilFailureOrDismissal() {
        val closed = LibraryUiState.Success(emptyList(), emptyList(), emptyList())
        assertNull(closed.beginCreation())
        val busy = requireNotNull(closed.copy(isCreateDialogVisible = true).beginCreation())
        assertNull(busy.beginCreation())
        val retry = busy.copy(creating = false, createFailed = true).beginCreation()
        assertFalse(requireNotNull(retry).createFailed)
    }

    @Test fun playUsesPlaylistOrderAndSkipsMissingAudio() {
        val track = Track("a", "Title", "artist", "album", 1000L, null, audioUrl = "content://music/a")
        val result = playlistItems(listOf("b", "missing", "empty", "a"),
            listOf(track, track.copy(id = "b"), track.copy(id = "empty", audioUrl = "")), "?")
        assertEquals(listOf("b", "a"), result.map { it.track.id })
    }

    @Test fun failedScanAndPermissionAreDifferentFromEmptyLibrary() {
        assertEquals(R.string.scan_failed, DeviceCatalog(failed = true).accessError())
        assertEquals(R.string.scan_access, DeviceCatalog().accessError())
        assertNull(DeviceCatalog(allowed = true).accessError())
    }
}
