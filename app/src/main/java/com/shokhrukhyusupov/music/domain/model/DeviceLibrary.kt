package com.shokhrukhyusupov.music.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class ScanOptions(
    val automatic: Boolean = true,
    val minSeconds: Int = 0,
    val minKb: Int = 0,
    val excludeVoice: Boolean = true,
    val hidden: Boolean = false,
    val hiddenTabs: Set<String> = emptySet(),
    val excluded: Set<String> = emptySet(),
) {
    fun accepts(folder: String, filename: String, duration: Long, size: Long, voice: Boolean): Boolean {
        if (folder in excluded || duration < minSeconds * 1000L || size < minKb * 1024L) return false
        if (!hidden && (filename.startsWith(".") || folder.split('/').any { it.startsWith(".") })) return false
        return !excludeVoice || !(voice || folder.contains("voice notes", true) ||
            folder.contains("voice messages", true) || filename.startsWith("PTT-", true))
    }
}

@Serializable
data class Listening(val plays: Int = 0, val last: Long = 0, val favorite: Boolean = false)

enum class Mix { ALL, ADDED, RECENT, FREQUENT, FORGOTTEN, NEVER }

fun List<Track>.mix(type: Mix, history: Map<String, Listening>, now: Long): List<Track> = when (type) {
    Mix.ALL -> this
    Mix.ADDED -> sortedByDescending { it.added }.take(50)
    Mix.RECENT -> filter { (history[it.id]?.plays ?: 0) > 0 }.sortedByDescending { history[it.id]?.last }.take(50)
    Mix.FREQUENT -> filter { (history[it.id]?.plays ?: 0) > 0 }.sortedByDescending { history[it.id]?.plays }.take(50)
    Mix.FORGOTTEN -> filter { (history[it.id]?.last ?: 0) in 1L..(now - 30L * 86400000) }
    Mix.NEVER -> filter { (history[it.id]?.plays ?: 0) == 0 }
}
