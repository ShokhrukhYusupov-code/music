package com.shokhrukhyusupov.music.playback

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.StateFlow
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.ShuffleOrder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class QueueEntry(
    val key: Long,
    val index: Int,
    val title: String,
    val artist: String,
    val cover: String?,
)

data class QueueState(
    val current: QueueEntry? = null,
    val upcoming: List<QueueEntry> = emptyList(),
    val playing: Boolean = false,
)

interface QueueControls {
    val state: StateFlow<QueueState>
    fun play(key: Long)
    fun remove(key: Long)
    fun move(key: Long, target: Long)
    fun clear()
}

// The service owns the player. Only its timeline knows the actual order in shuffle mode.
@Singleton
class PlaybackQueue @Inject constructor() : Player.Listener {
    private var player: ExoPlayer? = null
    private val mutableState = MutableStateFlow(QueueState())
    val state = mutableState.asStateFlow()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var indexing: Job? = null
    // Media3 can replace an equivalent Timeline without emitting a change event.
    private var generation = 0L
    private var nextKey = 0L
    private var resolve: ((String) -> TrackUiModel?)? = null
    private var onIndexed: (() -> Unit)? = null

    private class Index(
        val generation: Long,
        val shuffled: Boolean,
        val keys: Map<Any, Long>,
        val positions: Map<Long, Int>,
        val entries: List<QueueEntry>,
        val ids: List<String>,
        val order: List<Int>,
        val offsets: IntArray,
        val lastKey: Long,
    )

    private var index: Index? = null
    internal val retainedKeys get() = index?.keys?.size ?: 0

    internal fun currentTrack(id: String): TrackUiModel? {
        val item = player?.currentMediaItem
        if (item?.mediaId != id) return null
        return item.localConfiguration?.tag as? TrackUiModel ?: resolve?.invoke(id)
    }

    internal fun bookmark(): QueueBookmark? {
        val p = player ?: return null
        if (p.mediaItemCount == 0) return QueueBookmark(emptyList(), 0, 0)
        val snapshot = validIndex(p) ?: return null
        return QueueBookmark(snapshot.ids, p.currentMediaItemIndex, p.currentPosition,
            p.repeatMode, snapshot.order)
    }

    internal fun append(item: MediaItem) {
        val p = player ?: return
        val empty = p.mediaItemCount == 0
        p.addMediaItem(item)
        if (empty) p.prepare()
    }

    internal fun matches(ids: List<String>): Boolean {
        val p = player ?: return false
        return validIndex(p)?.ids == ids
    }

    internal fun replace(items: List<MediaItem>, start: Int, position: Long = 0L, autoplay: Boolean) {
        val p = player ?: return
        p.setMediaItems(items, start, position)
        if (autoplay) {
            p.prepare()
            p.play()
        }
    }

    fun attach(
        value: ExoPlayer?,
        indexed: (() -> Unit)? = null,
        lookup: ((String) -> TrackUiModel?)? = null,
    ) {
        indexing?.cancel()
        index = null
        resolve = lookup
        onIndexed = indexed
        player?.removeListener(this)
        player = value
        value?.addListener(this)
        refresh()
    }

    override fun onTimelineChanged(timeline: Timeline, reason: Int) = refresh()

    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = refresh()

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = updateCurrent()

    override fun onIsPlayingChanged(isPlaying: Boolean) = updateCurrent()

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) = updateCurrent()

    private fun updateCurrent() {
        val active = player ?: return
        validIndex(active)?.let { publish(active, it) }
    }

    private fun validIndex(p: Player) = index?.takeIf {
        it.generation == generation && it.shuffled == p.shuffleModeEnabled
    }

    private fun publish(p: Player, snapshot: Index) {
        val offset = snapshot.offsets.getOrNull(p.currentMediaItemIndex) ?: return
        val current = snapshot.entries[offset]
        val old = mutableState.value
        if (old.current === current) {
            if (old.playing != p.isPlaying) mutableState.value = old.copy(playing = p.isPlaying)
            return
        }
        mutableState.value = QueueState(current,
            snapshot.entries.subList(offset + 1, snapshot.entries.size), p.isPlaying)
    }

    // Timeline is immutable. Only the main looper reads the player or publishes an index.
    private fun refresh() {
        val revision = ++generation
        indexing?.cancel()
        val p = player
        if (p == null || p.currentTimeline.isEmpty) {
            index = null
            mutableState.value = QueueState()
            return
        }
        val timeline = p.currentTimeline
        val shuffle = p.shuffleModeEnabled
        val oldKeys = index?.keys.orEmpty()
        val seed = nextKey
        indexing = scope.launch {
            val built = if (timeline.windowCount < 128) build(timeline, shuffle, oldKeys, seed, revision)
                else withContext(Dispatchers.Default) { build(timeline, shuffle, oldKeys, seed, revision) }
            if (player !== p || revision != generation || p.shuffleModeEnabled != shuffle) return@launch
            index = built
            nextKey = built.lastKey
            publish(p, built)
            onIndexed?.invoke()
        }
    }

    private suspend fun build(timeline: Timeline, shuffle: Boolean, previous: Map<Any, Long>, seed: Long, revision: Long): Index {
        val n = timeline.windowCount
        val window = Timeline.Window()
        val keys = HashMap<Any, Long>(n)
        val positions = HashMap<Long, Int>(n)
        val ids = MutableList(n) { "" }
        val offsets = IntArray(n)
        val entries = ArrayList<QueueEntry>(n)
        val order = ArrayList<Int>()
        var next = seed
        var i = timeline.getFirstWindowIndex(shuffle)
        while (i != C.INDEX_UNSET) {
            currentCoroutineContext().ensureActive()
            timeline.getWindow(i, window)
            val key = previous[window.uid] ?: next++
            keys[window.uid] = key
            positions[key] = entries.size
            offsets[i] = entries.size
            ids[i] = window.mediaItem.mediaId
            if (shuffle) order.add(i)
            val meta = window.mediaItem.mediaMetadata
            entries.add(QueueEntry(key, i, meta.title?.toString().orEmpty(),
                meta.artist?.toString().orEmpty(), meta.artworkUri?.toString()))
            i = timeline.getNextWindowIndex(i, Player.REPEAT_MODE_OFF, shuffle)
        }
        return Index(revision, shuffle, keys, positions, entries, ids, order, offsets, next)
    }

    private fun upcoming(key: Long): QueueEntry? {
        val p = player ?: return null
        val snapshot = validIndex(p) ?: return null
        val target = snapshot.positions[key] ?: return null
        return snapshot.entries[target].takeIf { target > snapshot.offsets[p.currentMediaItemIndex] }
    }

    fun play(key: Long) {
        val index = upcoming(key)?.index ?: return
        player?.apply {
            seekToDefaultPosition(index)
            if (playbackState == Player.STATE_IDLE) prepare()
            play()
        }
    }

    fun remove(key: Long) {
        val index = upcoming(key)?.index ?: return
        player?.removeMediaItem(index)
    }

    fun clear() {
        val p = player ?: return
        if (!p.shuffleModeEnabled) {
            val from = p.currentMediaItemIndex + 1
            if (from < p.mediaItemCount) p.removeMediaItems(from, p.mediaItemCount)
            return
        }
        val snapshot = validIndex(p) ?: return
        val indices = snapshot.order.drop(snapshot.offsets[p.currentMediaItemIndex] + 1).sortedDescending()
        if (indices.isEmpty()) return
        // Delete contiguous spans from the end. Earlier indices stay valid.
        var end = indices.first()
        var start = end
        for (i in indices.drop(1)) {
            if (i != start - 1) {
                p.removeMediaItems(start, end + 1)
                end = i
            }
            start = i
        }
        p.removeMediaItems(start, end + 1)
    }

    @androidx.annotation.OptIn(UnstableApi::class)
    fun move(key: Long, target: Long) {
        val p = player ?: return
        val from = upcoming(key)?.index ?: return
        val to = upcoming(target)?.index ?: return
        if (from == to) return
        if (!p.shuffleModeEnabled) {
            p.moveMediaItem(from, to)
        } else {
            val order = validIndex(p)?.order?.toMutableList() ?: return
            val destination = order.indexOf(to)
            order.remove(from)
            order.add(destination, from)
            p.setShuffleOrder(ShuffleOrder.DefaultShuffleOrder(order.toIntArray(), System.nanoTime()))
            refresh()
        }
    }
}
