package com.shokhrukhyusupov.music.playback

/** Main-thread only. A late connection must not take ownership after release. */
internal class ConnectionQueue<T> {
    private val pending = ArrayDeque<(T) -> Unit>()
    private var active: Any? = null

    fun enqueue(action: (T) -> Unit) { pending.addLast(action) }

    fun begin(): Any? {
        if (active != null) return null
        return Any().also { active = it }
    }

    fun owns(ticket: Any) = active === ticket

    fun complete(ticket: Any, target: T) {
        if (!owns(ticket)) return
        active = null
        while (pending.isNotEmpty()) pending.removeFirst()(target)
    }

    fun reset() {
        active = null
        pending.clear()
    }
}
