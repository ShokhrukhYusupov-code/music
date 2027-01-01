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

internal class DevicePlaylistIndex(
    val tracks: List<Track>,
    private val unknown: String,
    private val downloads: String,
) {
    private val fixed = LibraryTab.entries
        .filter { it != LibraryTab.PLAYLISTS && it != LibraryTab.MIXES }
        .associateWith { type ->
            groupTracks(type, tracks, emptyMap(), unknown, 0L).map { (id, songs) ->
                DevicePlaylist(type, id, if (type == LibraryTab.DOWNLOADED) downloads else id,
                    songs.size, songs.firstOrNull()?.coverUrl)
            }
        }

    private val latest = tracks.maxByOrNull { it.added }

    // Only details need a sorted list. For a row we need the count and first cover.
    fun project(
        history: Map<String, Listening>,
        mixNames: List<String>,
        includeMixes: Boolean,
    ): Pair<List<DevicePlaylist>, Int> {
        val mixes = if (includeMixes && tracks.isNotEmpty()) summaries(history, mixNames) else emptyList()
        return LibraryTab.entries.flatMap { if (it == LibraryTab.MIXES) mixes else fixed[it].orEmpty() } to
            tracks.count { history[it.id]?.favorite == true }
    }

    private fun summaries(history: Map<String, Listening>, names: List<String>): List<DevicePlaylist> {
        val cutoff = System.currentTimeMillis() - 30L * 86400000
        var played = 0
        var never = 0
        var forgotten = 0
        var recent: Track? = null
        var frequent: Track? = null
        var firstForgotten: Track? = null
        var firstNever: Track? = null
        var last = Long.MIN_VALUE
        var plays = 0
        for (track in tracks) {
            val entry = history[track.id]
            if (entry != null && entry.plays > 0) {
                played++
                if (recent == null || entry.last > last) {
                    recent = track
                    last = entry.last
                }
                if (entry.plays > plays) {
                    frequent = track
                    plays = entry.plays
                }
            } else if ((entry?.plays ?: 0) == 0) {
                never++
                if (firstNever == null) firstNever = track
            }
            if ((entry?.last ?: 0L) in 1L..cutoff) {
                forgotten++
                if (firstForgotten == null) firstForgotten = track
            }
        }
        fun row(mix: Mix, count: Int, first: Track?) = DevicePlaylist(
            LibraryTab.MIXES, mix.name, names[mix.ordinal - 1], count, first?.coverUrl,
        )
        return listOf(
            row(Mix.ADDED, minOf(50, tracks.size), latest),
            row(Mix.RECENT, minOf(50, played), recent),
            row(Mix.FREQUENT, minOf(50, played), frequent),
            row(Mix.FORGOTTEN, forgotten, firstForgotten),
            row(Mix.NEVER, never, firstNever),
        )
    }

}

internal fun List<DevicePlaylist>.visibleGroups(filters: List<String>, hidden: Set<String>) =
    filter { it.type.name !in hidden && (filters.isEmpty() || it.type.name in filters) }

internal fun devicePlaylists(
    tracks: List<Track>,
    history: Map<String, Listening>,
    filters: List<String>,
    hidden: Set<String>,
    unknown: String,
    mixNames: List<String>,
    downloads: String,
): List<DevicePlaylist> = DevicePlaylistIndex(tracks, unknown, downloads)
    .project(history, mixNames, LibraryTab.MIXES.name !in hidden &&
        (filters.isEmpty() || LibraryTab.MIXES.name in filters)).first.visibleGroups(filters, hidden)

internal fun groupTracks(
    type: LibraryTab,
    tracks: List<Track>,
    history: Map<String, Listening>,
    unknown: String,
    now: Long,
    onlyId: String? = null,
): Map<String, List<Track>> = when (type) {
    LibraryTab.PLAYLISTS -> mapOf("builtin:local" to tracks)
    LibraryTab.DOWNLOADED -> {
        val downloads = tracks.filter { it.source == TrackSource.DOWNLOADED }
        if (downloads.isEmpty()) emptyMap() else mapOf(type.name to downloads)
    }
    LibraryTab.MIXES -> Mix.entries.asSequence()
        .filter { it != Mix.ALL && (onlyId == null || it.name == onlyId) }
        .associate { it.name to tracks.mix(it, history, now) }
    LibraryTab.ARTISTS, LibraryTab.FOLDERS -> if (onlyId != null) {
        mapOf(onlyId to tracks.filter { it.groupId(type, unknown) == onlyId })
    } else {
        tracks.groupBy { it.groupId(type, unknown) }.entries.sortedBy { it.key.lowercase() }
            .associate { it.key to it.value }
    }
}
