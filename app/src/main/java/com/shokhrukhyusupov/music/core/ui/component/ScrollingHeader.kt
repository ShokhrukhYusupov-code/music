package com.shokhrukhyusupov.music.core.ui.component

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

internal class ScrollingHeader(private val list: LazyListState, initialHeight: Int) : NestedScrollConnection {
    var heightPx by mutableIntStateOf(initialHeight)
        private set
    private var offsetPx by mutableFloatStateOf(0f)

    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (list.canScrollForward || list.canScrollBackward) {
            offsetPx = (offsetPx + available.y).coerceIn(-heightPx.toFloat(), 0f)
        }
        // The list and header follow the same gesture without consuming each other's delta.
        return Offset.Zero
    }

    fun expand() { offsetPx = 0f }

    val modifier = Modifier.onSizeChanged { heightPx = it.height }
        .offset { IntOffset(0, offsetPx.roundToInt().coerceAtLeast(-heightPx)) }
}

@Composable
internal fun rememberScrollingHeader(list: LazyListState): ScrollingHeader {
    val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val estimate = with(LocalDensity.current) { (inset + 96.dp).roundToPx() }
    val header = remember(list) { ScrollingHeader(list, estimate) }
    val atTop by remember(list) { derivedStateOf { !list.canScrollBackward } }
    LaunchedEffect(header, atTop) {
        if (atTop) header.expand()
    }
    return header
}
