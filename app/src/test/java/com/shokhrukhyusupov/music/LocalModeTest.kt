package com.shokhrukhyusupov.music

import com.shokhrukhyusupov.music.data.repository.CatalogJson
import com.shokhrukhyusupov.music.data.repository.AuthRepositoryImpl
import com.shokhrukhyusupov.music.domain.model.ScanOptions
import com.shokhrukhyusupov.music.playback.ConnectionQueue
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class LocalModeTest {
    @Test fun demoCredentialsCannotStartSession() = runBlocking {
        val auth = AuthRepositoryImpl()
        assertTrue(auth.login("test", "test").isFailure)
        assertTrue(auth.register("test", "test").isFailure)
    }

    @Test fun damagedRowsDoNotHideValidRows() {
        val history = CatalogJson.history("""{"a":{"favorite":true},"b":{"plays":"bad"}}""")
        assertEquals(setOf("a"), history.keys)
        assertTrue(history.getValue("a").favorite)
        assertEquals(listOf("x"), CatalogJson.order("""["x",null,{},"x"]"""))
        assertEquals(1, CatalogJson.folders("""[{},{"id":"a","name":"A","playlistIds":[]}]""").size)
        assertEquals(ScanOptions(), CatalogJson.options("{"))
    }

    @Test fun connectingOnceDrainsAllCommandsInOrder() {
        val queue = ConnectionQueue<MutableList<Int>>()
        val ticket = checkNotNull(queue.begin())
        val result = mutableListOf<Int>()
        repeat(10) { i ->
            queue.enqueue { it.add(i) }
            assertNull(queue.begin())
        }
        queue.complete(ticket, result)
        assertEquals((0..9).toList(), result)
    }

    @Test fun lateConnectionCannotConsumeNewCommands() {
        val queue = ConnectionQueue<Int>()
        val old = checkNotNull(queue.begin())
        queue.enqueue { fail() }
        queue.reset()
        val current = checkNotNull(queue.begin())
        var received = 0
        queue.enqueue { received = it }
        queue.complete(old, 1)
        assertEquals(0, received)
        queue.complete(current, 2)
        assertEquals(2, received)
    }
}
