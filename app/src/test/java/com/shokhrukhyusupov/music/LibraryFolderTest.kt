package com.shokhrukhyusupov.music

import com.shokhrukhyusupov.music.domain.model.LibraryFolder
import com.shokhrukhyusupov.music.domain.model.withFolder
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class LibraryFolderTest {
    private val original = LibraryFolder("a", "В дороге", setOf("1", "2"))

    @Test
    fun opensPreviouslySavedLibraryFolders() {
        val old = """{"id":"a","name":"В дороге","playlistIds":["1","2"]}"""
        assertEquals(original, Json.decodeFromString<LibraryFolder>(old))
    }

    @Test
    fun editKeepsPositionAndOtherTabsWithSharedPlaylists() {
        val other = LibraryFolder("b", "Утро", setOf("1"))
        val edited = original.copy(name = " Поездки ", itemIds = setOf("2"))
        val tabs = listOf(original).withFolder(other).withFolder(edited)
        assertEquals(listOf(other, edited.copy(name = "Поездки")), tabs)
        assertEquals(tabs, Json.decodeFromString<List<LibraryFolder>>(Json.encodeToString(tabs)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateNames() {
        listOf(original).withFolder(original.copy(id = "b", name = " в ДОРОГЕ "))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsBlankNames() {
        emptyList<LibraryFolder>().withFolder(original.copy(name = "   "))
    }
}
