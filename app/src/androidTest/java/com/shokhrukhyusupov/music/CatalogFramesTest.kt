package com.shokhrukhyusupov.music

import android.os.Handler
import android.os.Looper
import android.os.Trace
import android.util.Log
import android.view.FrameMetrics
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.shokhrukhyusupov.music.domain.model.*
import com.shokhrukhyusupov.music.presentation.device.searchDeviceTracks
import com.shokhrukhyusupov.music.presentation.library.DevicePlaylistIndex
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test

class CatalogFramesTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun favoritesAndSearch() {
        val frames = mutableListOf<Long>()
        val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
            val ns = metrics.getMetric(FrameMetrics.TOTAL_DURATION)
            if (ns > 0) frames.add(ns)
        }
        var results by mutableStateOf(emptyList<Track>())
        var favorites by mutableIntStateOf(0)
        compose.setContent {
            LazyColumn {
                item { Text("Favorites $favorites") }
                items(results, key = { it.id }) { Text(it.title) }
            }
        }
        val window = compose.activity.window
        compose.runOnIdle { window.addOnFrameMetricsAvailableListener(listener, Handler(Looper.getMainLooper())) }
        try {
            val names = Mix.entries.drop(1).map { it.name }
            for (size in listOf(100, 1000, 10000)) {
                val tracks = List(size) {
                    Track("id$it", "Title $it", "a", "b", 1000, null,
                        source = TrackSource.DEVICE, artistName = "Artist ${it % 12}", folder = "f${it % 8}")
                }
                val index = DevicePlaylistIndex(tracks, "Unknown", "Downloads")
                for (reuse in listOf(false, true)) {
                    compose.runOnIdle { frames.clear() }
                    val start = System.nanoTime()
                    repeat(24) { step ->
                        val history = if (step % 2 == 0) emptyMap() else mapOf("id1" to Listening(1, 1, true))
                        val (count, rows) = runBlocking(Dispatchers.Default) {
                            Trace.beginSection("Catalog-$size-reuse-$reuse")
                            try {
                                val source = if (reuse) index else DevicePlaylistIndex(tracks, "Unknown", "Downloads")
                                source.project(history, names, true).second to searchDeviceTracks(tracks, "${step % 3}", 1)
                            } finally {
                                Trace.endSection()
                            }
                        }
                        compose.runOnIdle { favorites = count; results = rows }
                        compose.waitForIdle()
                    }
                    val sample = compose.runOnIdle { frames.sorted() }
                    val p95 = sample.getOrNull((sample.size * 95 + 99) / 100 - 1)?.div(1e6)
                    val ms = (System.nanoTime() - start) / 1000000
                    Log.i("MusicQaTiming", "size=$size reuse=$reuse frames=${sample.size} p95=$p95 ms total=$ms")
                }
            }
        } finally {
            compose.runOnIdle { window.removeOnFrameMetricsAvailableListener(listener) }
        }
    }
}
