package com.shokhrukhyusupov.music.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class LibraryFolder(
    val id: String,
    val name: String,
    @kotlinx.serialization.SerialName("playlistIds") val itemIds: Set<String>,
)

fun List<LibraryFolder>.withFolder(folder: LibraryFolder): List<LibraryFolder> {
    val name = folder.name.trim()
    require(name.length in 1..32 && none { it.id != folder.id && it.name.equals(name, true) })
    val saved = folder.copy(name = name)
    return if (any { it.id == folder.id }) map { if (it.id == folder.id) saved else it }
    else listOf(saved) + this
}
