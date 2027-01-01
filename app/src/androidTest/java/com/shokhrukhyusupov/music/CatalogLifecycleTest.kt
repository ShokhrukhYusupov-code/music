package com.shokhrukhyusupov.music

import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.test.platform.app.InstrumentationRegistry
import com.shokhrukhyusupov.music.data.datasource.local.*
import com.shokhrukhyusupov.music.data.db.MusicDatabaseHelper
import com.shokhrukhyusupov.music.data.storage.SecureStorageImpl
import com.shokhrukhyusupov.music.domain.model.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File

class CatalogLifecycleTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val track = Track("device:external_primary:42", "Test", "a", "b", 2000, null,
        source = TrackSource.DEVICE, artistName = "Artist", albumName = "Album",
        folder = "Music", added = 21, generation = 3)

    @Test fun temporaryAbsencePreservesLinksAndCleanupIsScoped() = runBlocking {
        MusicDatabaseHelper(context, null).use { helper ->
            val tracks = SqliteTrackDataSource(helper)
            val playlists = SqlitePlaylistDataSource(helper)
            tracks.saveTracks(listOf(track)).getOrThrow()
            assertEquals(track, tracks.getTrackById(track.id).getOrThrow())
            for (owner in listOf("one", "two")) {
                playlists.createPlaylist(owner, owner, owner, null, null).getOrThrow()
                playlists.addTracksToPlaylist(owner, setOf(track.id), owner).getOrThrow()
            }
            val known = tracks.identities()
            assertEquals(track.id, deviceTrackId(track.id, 3, known))
            assertNotEquals(track.id, deviceTrackId(track.id, 4, known))
            tracks.forgetMissing(setOf(track.id), "one")
            assertTrue(playlists.getPlaylistById("one","one").getOrThrow().trackIds.isEmpty())
            assertEquals(listOf(track.id), playlists.getPlaylistById("two","two").getOrThrow().trackIds)
            assertTrue(tracks.getTrackById(track.id).isSuccess)
            tracks.forgetMissing(setOf(track.id), "two")
            assertTrue(tracks.getTrackById(track.id).isFailure)
        }
    }

    @Test fun playlistQueriesAndInvalidations() = runBlocking {
        MusicDatabaseHelper(context, null).use { db ->
            val tracks = SqliteTrackDataSource(db)
            val playlists = SqlitePlaylistDataSource(db)
            val second = track.copy(id = "device:external_primary:43", kind = AudioKind.PODCAST)
            tracks.saveTracks(listOf(track, second)).getOrThrow()
            playlists.createPlaylist("empty","user","Empty",null,null).getOrThrow()
            playlists.createPlaylist("full","user","Full",null,null).getOrThrow()
            val flow = playlists.observePlaylist("full", "user")
            val ids = linkedSetOf(second.id, track.id)
            val observers = List(2) {
                async(start = CoroutineStart.UNDISPATCHED) {
                    withTimeout(5000) { flow.first { it.getOrThrow().trackIds == ids.toList() } }
                }
            }
            playlists.addTracksToPlaylist("full", ids, "user").getOrThrow()
            observers.awaitAll()
            assertEquals(ids.toList(), playlists.getPlaylistsForUserPaginated("user", 1, 0)
                .getOrThrow().single().trackIds)
            assertEquals("empty", playlists.getPlaylistsForUserPaginated("user", 1, 1)
                .getOrThrow().single().id)
            playlists.removeTrackFromPlaylist("full", track.id, "user").getOrThrow()
            assertEquals(listOf(second.id), flow.first().getOrThrow().trackIds)
            assertEquals(second, tracks.getTrackById(second.id).getOrThrow())
        }
    }

    @Test fun listeningImportAndIncrementalUpdates() = runBlocking {
        MusicDatabaseHelper(context, null).use { db ->
            val listening = ListeningStore(db)
            val entries = (0 until 10000).associate { "device:$it" to Listening(plays = it) }
            listening.importLegacy("first", entries)
            listening.edit("second", setOf("device:0")) { it.copy(favorite = true) }
            val start = android.os.SystemClock.elapsedRealtime()
            repeat(100) {
                listening.edit("first", setOf("device:0")) { it.copy(plays = it.plays + 1) }
            }
            val elapsed = android.os.SystemClock.elapsedRealtime() - start
            android.util.Log.i("MusicQaTiming", "100 SQLite history updates on 10000 entries: $elapsed ms")
            listening.importLegacy("first", entries)
            val result = listening.history("first").first()
            assertEquals(10000, result.size)
            assertEquals(100, result.getValue("device:0").plays)
            assertEquals(9999, result.getValue("device:9999").plays)
            assertEquals(Listening(favorite = true), listening.history("second").first().getValue("device:0"))
        }
    }

    @Test fun revokeDuringReadThenCancelAndRecover() = runBlocking {
        val app = object : ContextWrapper(context) {
            @Volatile var allowed = true
            override fun checkSelfPermission(permission: String) =
                if (allowed) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED
        }
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val file = File(context.cacheDir, "scan-${System.nanoTime()}.preferences_pb")
        val prefs = PreferenceDataStoreFactory.create(scope = scope) { file }
        val options = ScanOptions(automatic = false)
        try {
            MusicDatabaseHelper(context, null).use { db ->
                val source = SqliteTrackDataSource(db)
                val device = DeviceMusic(app, prefs, SecureStorageImpl(app), source, ListeningStore(db))
                val visible = DeviceCatalog(allowed = true, tracks = listOf(track), options = options)
                val revoked = device.scanWith(true, options) {
                    app.allowed = false
                    visible
                }
                assertFalse(revoked.allowed || revoked.failed)
                assertTrue(revoked.tracks.isEmpty())
                assertTrue(source.identities().isEmpty())
                app.allowed = true
                val started = CompletableDeferred<Unit>()
                val scan = launch {
                    device.scanWith(true, options) {
                        started.complete(Unit)
                        awaitCancellation()
                    }
                }
                withTimeout(5000) { started.await() }
                scan.cancelAndJoin()
                assertFalse(device.catalog.value.failed || device.catalog.value.loading)
                assertEquals(visible, device.scanWith(true, options) { visible })
                val filtered = visible.copy(tracks = emptyList(), excludedIds = setOf(track.id))
                assertEquals(filtered, device.scanWith(true, options) { filtered })
                assertTrue(source.getTrackById(track.id).isSuccess)
                assertEquals(visible, device.scanWith(true, options) { visible })
            }
        } finally {
            scope.coroutineContext.job.cancelAndJoin()
            file.delete()
        }
    }
}
