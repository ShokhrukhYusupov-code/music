package com.shokhrukhyusupov.music.playback

import androidx.media3.common.C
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

// The service owns the player. Only its timeline knows the actual order in shuffle mode.
@Singleton
class PlaybackQueue @Inject constructor() : Player.Listener {
    private var player: ExoPlayer? = null
    private val mutableState = MutableStateFlow(QueueState())
    val state = mutableState.asStateFlow()
    private val keys = mutableMapOf<Any, Long>()
    private var nextKey = 0L

    fun attach(value: ExoPlayer?) {
        player?.removeListener(this)
        player = value
        value?.addListener(this)
        keys.clear()
        refresh()
    }

    override fun onEvents(player: Player, events: Player.Events) {
        if (events.containsAny(Player.EVENT_TIMELINE_CHANGED, Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED, Player.EVENT_POSITION_DISCONTINUITY)) {
            refresh()
        } else if (events.contains(Player.EVENT_IS_PLAYING_CHANGED)) {
            mutableState.value = mutableState.value.copy(playing = player.isPlaying)
        }
    }

    private fun refresh() {
        val p = player
        if (p == null || p.currentTimeline.isEmpty) {
            keys.clear()
            mutableState.value = QueueState()
            return
        }
        val timeline = p.currentTimeline
        val window = Timeline.Window()
        val active = hashSetOf<Any>()
        fun entry(index: Int): QueueEntry {
            timeline.getWindow(index, window)
            active.add(window.uid)
            val key = keys.getOrPut(window.uid) { nextKey++ }
            val meta = window.mediaItem.mediaMetadata
            return QueueEntry(key, index, meta.title?.toString().orEmpty(),
                meta.artist?.toString().orEmpty(), meta.artworkUri?.toString())
        }
        val current = entry(p.currentMediaItemIndex)
        val upcoming = buildList {
            var index = current.index
            while (true) {
                index = timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, p.shuffleModeEnabled)
                if (index == C.INDEX_UNSET) break
                add(entry(index))
            }
        }
        keys.keys.retainAll(active)
        mutableState.value = QueueState(current, upcoming, p.isPlaying)
    }

    private fun upcoming(key: Long) = state.value.upcoming.find { it.key == key }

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
        val indices = state.value.upcoming.map { it.index }.sortedDescending()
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
            val timeline = p.currentTimeline
            val order = mutableListOf<Int>()
            var index = timeline.getFirstWindowIndex(true)
            while (index != C.INDEX_UNSET) {
                order.add(index)
                index = timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, true)
            }
            val destination = order.indexOf(to)
            order.remove(from)
            order.add(destination, from)
            p.setShuffleOrder(ShuffleOrder.DefaultShuffleOrder(order.toIntArray(), System.nanoTime()))
            refresh()
        }
    }
}
