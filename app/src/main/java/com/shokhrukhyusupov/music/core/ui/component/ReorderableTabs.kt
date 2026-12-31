package com.shokhrukhyusupov.music.core.ui.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

// New folders appear first. Ignore deleted folders and retain the order of surviving tabs.
internal fun orderedTabs(ids: List<String>, saved: List<String>): List<String> {
    val remaining = ids.toMutableSet()
    val existing = saved.filter { remaining.remove(it) }
    return remaining.toList() + existing
}

// Selection only changes presentation. Dragging always edits the saved order.
internal fun pinnedTabs(ids: List<String>, filters: List<String>): List<String> {
    val remaining = ids.toMutableSet()
    return filters.filter { remaining.remove(it) } + remaining
}

private const val FILTER_MOVE_MS = 320

internal fun List<String>.moveTab(from: Int, to: Int): List<String> = toMutableList().apply {
    add(to, removeAt(from))
}

internal data class TabDrag(val index: Int, val start: Float, val centers: List<Float>) {
    fun target(offset: Float): Int {
        val center = centers[index] + offset
        return centers.indices.count { it != index && centers[it] < center }
    }
}

@Composable
internal fun ReorderableTabs(
    ids: List<String>,
    filters: List<String>,
    reordering: Boolean,
    onReorder: (List<String>) -> Unit,
    content: @Composable (String) -> Unit,
) {
    val scroll = rememberScrollState()
    val widths = remember { mutableStateMapOf<String, Int>() }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val gap = with(density) { 8.dp.roundToPx() }
    val edge = with(density) { 40.dp.toPx() }
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    val commit by rememberUpdatedState(onReorder)
    var drag by remember(ids, reordering) { mutableStateOf<TabDrag?>(null) }
    var finger by remember { mutableFloatStateOf(0f) }

    // Keep the original slots in place until release so pointer input survives every swap.
    fun offset(d: TabDrag) = finger + scroll.value - d.start

    val visualOrder = remember(ids, filters) { pinnedTabs(ids, filters) }
    fun positions(order: List<String>): Map<String, Int> {
        var start = 0
        return order.associateWith { id ->
            val left = start
            start += (widths[id] ?: 0) + gap
            left
        }
    }
    val original = positions(ids)
    val target = positions(visualOrder)
    val measured = ids.all { it in widths }

    LaunchedEffect(filters, measured, reordering) {
        if (!measured || reordering) return@LaunchedEffect
        withFrameNanos { }
        val end = visualOrder.takeWhile { it in filters }.sumOf { widths.getValue(it) + gap }
        scroll.animateScrollTo((end - scroll.viewportSize).coerceAtLeast(0), tween(FILTER_MOVE_MS))
    }

    LaunchedEffect(drag) {
        if (drag == null) return@LaunchedEffect
        var previous = withFrameNanos { it }
        while (drag != null) {
            val now = withFrameNanos { it }
            val speed = when {
                finger < edge -> (finger - edge) / edge
                finger > scroll.viewportSize - edge -> (finger - scroll.viewportSize + edge) / edge
                else -> 0f
            }
            if (speed != 0f) {
                val seconds = ((now - previous) / 1e9f).coerceAtMost(.05f)
                scroll.scrollBy(speed.coerceIn(-1f, 1f) * edge * 10 * seconds)
            }
            previous = now
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(scroll)
            .padding(end = 16.dp)
            .pointerInput(ids, gap, direction, reordering) {
                if (!reordering) return@pointerInput
                detectDragGestures(
                    onDragStart = { point ->
                        val x = if (direction == 1) point.x else size.width - point.x
                        var left = 0
                        var index = -1
                        val centers = ids.mapIndexed { i, id ->
                            val width = widths.getValue(id)
                            if (x >= left && x < left + width) index = i
                            val center = left + width / 2f
                            left += width + gap
                            center
                        }
                        if (index >= 0) {
                            finger = x - scroll.value
                            drag = TabDrag(index, x, centers)
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                    onDrag = { change, delta ->
                        change.consume()
                        finger += direction * delta.x
                    },
                    onDragCancel = { drag = null },
                    onDragEnd = {
                        drag?.let {
                            val target = it.target(offset(it))
                            if (target != it.index) commit(ids.moveTab(it.index, target))
                        }
                        drag = null
                    },
                )
            },
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val current = drag
        val delta = current?.let { offset(it) } ?: 0f
        val from = current?.index ?: -1
        val to = current?.target(delta) ?: -1
        val distance = if (current == null) 0f else (widths.getValue(ids[from]) + gap).toFloat()
        ids.forEachIndexed { index, id ->
            key(id) {
                val moving = index == from
                val shift = when {
                    index > from && index <= to -> -distance
                    index < from && index >= to -> distance
                    else -> 0f
                }
                val animated by animateFloatAsState(shift, tween(125), label = "tab shift")
                val displacement = target.getValue(id) - original.getValue(id)
                val pinOffset by animateFloatAsState(
                    if (reordering || !measured) 0f else displacement.toFloat(),
                    tween(FILTER_MOVE_MS), label = "Filter position",
                )
                Box(
                    Modifier.onSizeChanged { widths[id] = it.width }
                        .zIndex(if (moving) 2f else if (!reordering && id in filters) 1f else 0f)
                        .graphicsLayer {
                            translationX = direction * when {
                                moving -> delta
                                !reordering && measured -> pinOffset
                                current == null -> 0f
                                else -> animated
                            }
                            scaleX = if (moving) 1.06f else 1f
                            scaleY = scaleX
                            alpha = if (moving) .9f else 1f
                        },
                ) { content(id) }
            }
        }
    }
}
