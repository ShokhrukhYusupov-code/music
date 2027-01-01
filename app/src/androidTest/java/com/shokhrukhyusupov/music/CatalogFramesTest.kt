package com.shokhrukhyusupov.music

import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.FrameMetrics
import android.view.Window
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.shokhrukhyusupov.music.core.ui.theme.AppTheme
import com.shokhrukhyusupov.music.data.datasource.local.DeviceCatalog
import com.shokhrukhyusupov.music.domain.model.*
import com.shokhrukhyusupov.music.presentation.device.rememberDeviceRows
import com.shokhrukhyusupov.music.presentation.library.LibraryPlaylists
import kotlinx.coroutines.flow.MutableStateFlow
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
        var catalog by mutableStateOf(DeviceCatalog())
        var history by mutableStateOf(emptyMap<String, Listening>())
        var query by mutableStateOf<String?>(null)
        val avatars = MutableStateFlow(emptyMap<String, String>())
        compose.setContent {
            AppTheme {
                val term = query
                if (term == null) {
                    LibraryPlaylists(emptyList(), emptyList(), catalog, avatars, history,
                        emptyList(), { _, _ -> }, {}, rememberLazyListState(), PaddingValues(), {}, {})
                } else {
                    val rows by rememberDeviceRows(catalog.tracks, term, 1)
                    LazyColumn { items(rows, key = { it.id }) { Text(it.title) } }
                }
            }
        }
        val window = compose.activity.window
        val resources = compose.activity.resources
        val prefix = resources.getString(R.string.playlist_label)
        fun label(count: Int) = "$prefix • " +
            resources.getQuantityString(R.plurals.playlist_tracks_count, count, count)
        fun waitFor(text: String) {
            compose.waitUntil(10000) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }
            compose.waitForIdle()
        }
        compose.runOnIdle { window.addOnFrameMetricsAvailableListener(listener, Handler(Looper.getMainLooper())) }
        try {
            for (size in listOf(100, 1000, 10000)) {
                val tracks = List(size) {
                    Track("id$it", "Title $it", "a", "b", 1000, null,
                        source = TrackSource.DEVICE, artistName = "Artist ${it % 12}", folder = "f${it % 8}")
                }
                compose.runOnIdle {
                    query = null
                    history = emptyMap()
                    catalog = DeviceCatalog(allowed = true, tracks = tracks)
                }
                waitFor(label(size))
                for (search in listOf(false, true)) {
                    compose.runOnIdle { frames.clear() }
                    val times = List(20) { step ->
                        val count = (step % 2) + 1
                        val title = "Title $count"
                        val start = System.nanoTime()
                        compose.runOnIdle {
                            if (search) query = title
                            else history = tracks.take(count).associate { it.id to Listening(favorite = true) }
                        }
                        waitFor(if (search) title else label(count))
                        System.nanoTime() - start
                    }
                    val sample = compose.runOnIdle { frames.sorted() }
                    val frame = sample.getOrNull((sample.size * 95 + 99) / 100 - 1)?.div(1e6)
                    Log.i("MusicQaTiming", "size=$size search=$search frameP95Ms=$frame " +
                        "inputToIdleP95Ms=${times.sorted()[18] / 1e6}")
                }
            }
        } finally {
            compose.runOnIdle { window.removeOnFrameMetricsAvailableListener(listener) }
        }
    }
}
