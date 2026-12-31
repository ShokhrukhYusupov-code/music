package com.shokhrukhyusupov.music.presentation.library

import com.shokhrukhyusupov.music.domain.model.Listening
import com.shokhrukhyusupov.music.domain.model.Mix
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.domain.model.TrackSource
import com.shokhrukhyusupov.music.domain.model.mix
import com.shokhrukhyusupov.music.presentation.device.groupId

internal data class DevicePlaylist(
    val type: LibraryTab,
    val id: String,
    val title: String,
    val count: Int,
    val cover: String?,
)

internal fun devicePlaylists(
    tracks: List<Track>,
    history: Map<String, Listening>,
    filters: List<String>,
    hidden: Set<String>,
    unknown: String,
    mixNames: List<String>,
    downloads: String,
): List<DevicePlaylist> = buildList {
    if (tracks.isEmpty()) return@buildList
    for (type in LibraryTab.entries) {
        if (type.name in hidden || (filters.isNotEmpty() && type.name !in filters)) continue
        fun row(id: String, title: String, songs: List<Track>) =
            DevicePlaylist(type, id, title, songs.size, songs.firstOrNull()?.coverUrl)
        when (type) {
            LibraryTab.PLAYLISTS -> Unit
            LibraryTab.DOWNLOADED -> {
                val songs = tracks.filter { it.source == TrackSource.DOWNLOADED }
                if (songs.isNotEmpty()) add(row(type.name, downloads, songs))
            }
            LibraryTab.MIXES -> {
                val now = System.currentTimeMillis()
                Mix.entries.drop(1).forEachIndexed { index, mix ->
                    add(row(mix.name, mixNames[index], tracks.mix(mix, history, now)))
                }
            }
            else -> addAll(tracks.groupBy { it.groupId(type, unknown) }.map { (id, songs) ->
                val title = if (type == LibraryTab.ALBUMS) songs.first().albumName ?: unknown else id
                row(id, title, songs)
            }.sortedBy { it.title.lowercase() })
        }
    }
}
