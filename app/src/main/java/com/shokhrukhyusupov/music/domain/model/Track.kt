package com.shokhrukhyusupov.music.domain.model

enum class AudioKind { MUSIC, PODCAST, AUDIOBOOK }

enum class TrackSource { DEVICE, REMOTE, DOWNLOADED }

data class Track(
    val id: String,
    val title: String,
    val artistId: String,
    val albumId: String,
    val duration: Long,
    val coverUrl: String?,
    val audioUrl: String? = null,
    val source: TrackSource = TrackSource.REMOTE,
    val artistName: String? = null,
    val albumName: String? = null,
    val folder: String = "",
    val added: Long = 0,
    val generation: Long = 0,
    val kind: AudioKind = AudioKind.MUSIC,
)
