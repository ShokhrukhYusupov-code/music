package com.shokhrukhyusupov.music

import android.graphics.Bitmap
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.platform.testTag
import com.shokhrukhyusupov.music.core.ui.component.track.TrackRow
import java.io.File
import androidx.compose.foundation.layout.size
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import com.shokhrukhyusupov.music.presentation.player.rememberControls
import org.junit.Assert.assertEquals
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.shokhrukhyusupov.music.core.ui.component.player.PlayerUiState
import com.shokhrukhyusupov.music.core.ui.theme.AppTheme
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import com.shokhrukhyusupov.music.presentation.player.PlayerScreen
import org.junit.Rule
import org.junit.Test

class PlayerLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun controlsReachableAtSmallHeightWithLargeFont() = checkPlayer(320, 300)
    @Test fun landscapePlayer() = checkPlayer(640, 320)
    @Test fun tabletPlayer() = checkPlayer(800, 960)

    private fun checkPlayer(width: Int, height: Int) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val row = TrackUiModel(Track("x", "Long track title", "a", "b", 12345, null), "Artist")
        compose.setContent {
            BoxWithConstraints {
                val scale = minOf(constraints.maxWidth.toFloat() / width, constraints.maxHeight.toFloat() / height)
                CompositionLocalProvider(LocalDensity provides Density(scale, 1.5f)) {
                    AppTheme {
                        Box(Modifier.size(width.dp, height.dp)) {
                            PlayerScreen(
                                state = PlayerUiState(currentTrack = row, durationMs = 12345),
                                snackbarHostState = remember { SnackbarHostState() },
                                onBackClick = {}, onQueue = {}, onTogglePlayPause = {}, onPreviousClick = {},
                                onNextClick = {}, onSeekTo = {}, onToggleShuffle = {}, onCycleRepeat = {},
                            )
                        }
                    }
                }
            }
        }
        compose.onNodeWithText(row.track.title).performScrollTo().assertIsDisplayed()
        for (id in listOf(R.string.player_play, R.string.player_shuffle, R.string.player_repeat)) {
            compose.onNodeWithContentDescription(context.getString(id)).performScrollTo().assertIsDisplayed()
        }
    }

    @Test fun progressAloneDoesNotRecomposeControls() {
        val live = mutableStateOf(PlayerUiState(isPlaying = true))
        var compositions = 0
        var playing = false
        compose.setContent {
            val controls = rememberControls(live).value
            SideEffect {
                compositions++
                playing = controls.isPlaying
            }
        }
        val initial = compose.runOnIdle { compositions }
        repeat(120) { tick ->
            compose.runOnIdle { live.value = live.value.copy(progressMs = (tick + 1) * 500L) }
        }
        compose.runOnIdle {
            assertEquals(initial, compositions)
            live.value = live.value.copy(isPlaying = false)
        }
        compose.runOnIdle { assertEquals(false, playing) }
    }

    @Test fun trackRowsWithFreshLocalCovers() {
        val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val dir = File(cache, "qa-covers-${System.nanoTime()}")
        check(dir.mkdir())
        val image = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val live = mutableStateOf(PlayerUiState(isPlaying = true))
        val rows = IntArray(80)
        try {
            val covers = List(rows.size) { i ->
                image.eraseColor(android.graphics.Color.rgb(i, 50, 120))
                val file = File(dir, "$i.png")
                file.outputStream().use { check(image.compress(Bitmap.CompressFormat.PNG, 100, it)) }
                android.net.Uri.fromFile(file).toString()
            }
            compose.setContent {
                AppTheme {
                    val controls = rememberControls(live)
                    LazyColumn(Modifier.testTag("tracks")) {
                        items(rows.size) { i ->
                            TrackRow("Track $i", "Artist", covers[i],
                                isPlaying = controls.value.isPlaying && i == 0, onClick = {})
                            SideEffect { rows[i]++ }
                        }
                    }
                }
            }
            val baseline = compose.runOnIdle { rows.sum() }
            check(baseline > 0)
            repeat(120) { i ->
                compose.runOnIdle { live.value = live.value.copy(progressMs = (i + 1) * 500L) }
            }
            compose.runOnIdle { assertEquals(baseline, rows.sum()) }
            val list = compose.onNodeWithTag("tracks")
            repeat(2) { pass ->
                val start = android.os.SystemClock.elapsedRealtime()
                for (i in 0..75 step 5) list.performScrollToIndex(i)
                compose.onNodeWithText("Track 75").assertIsDisplayed()
                val elapsed = android.os.SystemClock.elapsedRealtime() - start
                android.util.Log.i("MusicQaTiming", "TrackRow pass=$pass elapsedMs=$elapsed")
            }
        } finally {
            image.recycle()
            dir.deleteRecursively()
        }
    }
}
