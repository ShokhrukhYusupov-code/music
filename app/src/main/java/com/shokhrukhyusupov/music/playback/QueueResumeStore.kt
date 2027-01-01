package com.shokhrukhyusupov.music.playback

import android.content.Context
import android.util.AtomicFile
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.domain.repository.SecureStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
internal data class QueueBookmark(
    val ids: List<String>,
    val index: Int,
    val position: Long,
    val repeatMode: Int = 0,
    val shuffleOrder: List<Int> = emptyList(),
) {
    fun resolve(tracks: List<Track>): ResumedQueue? {
        if (index !in ids.indices) return null
        val catalog = tracks.associateBy { it.id }
        val available = ids.indices.filter { !catalog[ids[it]]?.audioUrl.isNullOrBlank() }
        if (available.isEmpty()) return null
        val current = available.firstOrNull { it >= index } ?: available.last()
        val indices = available.withIndex().associate { it.value to it.index }
        val order = shuffleOrder.mapNotNull(indices::get)
            .takeIf { it.size == available.size && it.toSet().size == it.size }.orEmpty()
        return ResumedQueue(
            available.map { catalog.getValue(ids[it]) }, indices.getValue(current),
            if (current == index) position.coerceAtLeast(0) else 0, order,
        )
    }
}

internal data class ResumedQueue(
    val tracks: List<Track>, val index: Int, val position: Long, val shuffle: List<Int>,
)

/** Device MediaStore identifiers must never be restored on another device. */
@Singleton
class QueueResumeStore @Inject constructor(
    @ApplicationContext private val context: Context,
    private val storage: SecureStorage,
) {
    private val lock = Mutex()
    private val updates = Channel<QueueBookmark>(Channel.CONFLATED)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        scope.launch {
            for (bookmark in updates) {
                try {
                    lock.withLock {
                        val target = file()
                        if (bookmark.ids.isEmpty()) {
                            target.delete()
                        } else {
                            val bytes = Json.encodeToString(bookmark).toByteArray()
                            val output = target.startWrite()
                            try {
                                output.write(bytes)
                                target.finishWrite(output)
                            } catch (e: IOException) {
                                target.failWrite(output)
                                throw e
                            }
                        }
                    }
                } catch (_: IOException) {
                    // Persistence is optional. The next checkpoint retries the latest state.
                }
            }
        }
    }

    private suspend fun file() = AtomicFile(File(context.noBackupFilesDir, "queue-${storage.getUserId()}.json"))

    internal fun save(bookmark: QueueBookmark) {
        updates.trySend(bookmark)
    }

    internal suspend fun load(): QueueBookmark? = withContext(Dispatchers.IO) {
        lock.withLock {
            try {
                Json.decodeFromString<QueueBookmark>(file().readFully().decodeToString())
            } catch (_: IOException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
        }
    }
}
