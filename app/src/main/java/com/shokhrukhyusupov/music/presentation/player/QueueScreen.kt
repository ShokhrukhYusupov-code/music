package com.shokhrukhyusupov.music.presentation.player

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.core.ui.component.track.TrackRow
import com.shokhrukhyusupov.music.playback.QueueControls
import com.shokhrukhyusupov.music.playback.QueueEntry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueScreen(queue: QueueControls, onBack: () -> Unit, onToggle: () -> Unit) {
    val state by queue.state.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme
    var confirming by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.queue_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_navigate_back))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            state.current?.let { item ->
                Text(stringResource(R.string.player_now_playing), Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.titleMedium)
                Surface(Modifier.padding(horizontal = 12.dp), shape = MaterialTheme.shapes.large,
                    color = colors.secondaryContainer) {
                    TrackRow(
                        title = item.title, subtitle = item.artist, coverUrl = item.cover,
                        onClick = onToggle,
                        trailing = {
                            FilledIconButton(onClick = onToggle) {
                                Icon(if (state.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    stringResource(if (state.playing) R.string.player_pause else R.string.player_play))
                            }
                        },
                    )
                }
            }
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 16.dp).heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.queue_next, state.upcoming.size), Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium)
                if (state.upcoming.isNotEmpty()) {
                    TextButton(onClick = { confirming = true }) { Text(stringResource(R.string.queue_clear)) }
                }
            }
            if (state.upcoming.isEmpty()) {
                Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    Icon(Icons.Rounded.LibraryMusic, null, Modifier.size(48.dp), tint = colors.primary)
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(R.string.queue_empty), style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onBack) { Text(stringResource(R.string.cd_navigate_back)) }
                }
            } else {
                UpcomingList(state.upcoming, queue)
            }
        }
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.queue_confirm)) },
            text = { Text(stringResource(R.string.queue_preserve)) },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text(stringResource(android.R.string.cancel)) }
            },
            confirmButton = {
                TextButton(onClick = { confirming = false; queue.clear() }) {
                    Text(stringResource(R.string.queue_clear), color = colors.error)
                }
            },
        )
    }
}

private data class Drag(val index: Int, val height: Int, val grab: Float)

@Composable
private fun UpcomingList(entries: List<QueueEntry>, queue: QueueControls) {
    val list = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
    val edge = with(LocalDensity.current) { 52.dp.toPx() }
    var drag by remember(entries) { mutableStateOf<Drag?>(null) }
    var finger by remember { mutableFloatStateOf(0f) }
    var destination by remember { mutableIntStateOf(0) }

    // The gesture belongs to the list so it survives recycling the original row during scrolling.
    fun updateTarget(d: Drag) {
        val center = finger - d.grab + d.height / 2f
        val visible = list.layoutInfo.visibleItemsInfo
        destination = visible.minByOrNull { kotlin.math.abs(it.offset + it.size / 2f - center) }?.index
            ?.coerceIn(entries.indices) ?: d.index
    }

    LaunchedEffect(drag) {
        val d = drag ?: return@LaunchedEffect
        var last = withFrameNanos { it }
        while (drag != null) {
            val now = withFrameNanos { it }
            val bottom = list.layoutInfo.viewportEndOffset - edge
            val speed = when {
                finger < edge -> finger - edge
                finger > bottom -> finger - bottom
                else -> 0f
            }
            if (speed != 0f) {
                list.scrollBy(speed.coerceIn(-edge, edge) * 12 * ((now - last) / 1e9f).coerceAtMost(.05f))
                updateTarget(d)
            }
            last = now
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize().pointerInput(entries, layoutDirection) {
                awaitEachGesture {
                    val down = awaitFirstDown(pass = PointerEventPass.Initial)
                    val end = if (layoutDirection == LayoutDirection.Ltr) size.width - down.position.x else down.position.x
                    if (end > 60.dp.toPx()) return@awaitEachGesture
                    val row = list.layoutInfo.visibleItemsInfo.firstOrNull {
                        down.position.y in it.offset.toFloat()..(it.offset + it.size).toFloat()
                    } ?: return@awaitEachGesture
                    // Take the handle before LazyColumn starts its own vertical scroll.
                    down.consume()
                    val d = Drag(row.index, row.size, down.position.y - row.offset)
                    try {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.find { it.id == down.id } ?: break
                            if (change.isConsumed || event.changes.size > 1) break
                            change.consume()
                            if (!change.pressed) {
                                if (drag != null && destination != d.index) {
                                    queue.move(entries[d.index].key, entries[destination].key)
                                }
                                break
                            }
                            finger = change.position.y
                            if (drag == null) {
                                if (kotlin.math.abs(finger - down.position.y) < viewConfiguration.touchSlop) continue
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                destination = d.index
                                drag = d
                            }
                            updateTarget(d)
                        }
                    } finally {
                        drag = null
                    }
                }
            },
        ) {
            // Anchor the viewport to positions so moving the first row cannot scroll the list.
            itemsIndexed(entries) { i, item ->
                val moving = drag
                val offset = when {
                    moving == null -> 0f
                    i > moving.index && i <= destination -> -moving.height.toFloat()
                    i < moving.index && i >= destination -> moving.height.toFloat()
                    else -> 0f
                }
                val shift by animateFloatAsState(offset, tween(120), label = "Queue position")
                val up = stringResource(R.string.queue_up)
                val down = stringResource(R.string.queue_down)
                QueueRow(item, queue, Modifier.graphicsLayer {
                    alpha = if (moving?.index == i) 0f else 1f
                    translationY = if (moving == null) 0f else shift
                }.semantics {
                    customActions = buildList {
                        if (i > 0) add(CustomAccessibilityAction(up) { queue.move(item.key, entries[i - 1].key); true })
                        if (i < entries.lastIndex) add(CustomAccessibilityAction(down) { queue.move(item.key, entries[i + 1].key); true })
                    }
                })
            }
        }
        drag?.let { d ->
            Box(Modifier.graphicsLayer {
                translationY = (finger - d.grab).coerceIn(0f, (list.layoutInfo.viewportEndOffset - d.height).coerceAtLeast(0).toFloat())
            }.background(MaterialTheme.colorScheme.secondaryContainer).clearAndSetSemantics {}) {
                QueueRow(entries[d.index], queue)
            }
        }
    }
}

@Composable
private fun QueueRow(item: QueueEntry, queue: QueueControls, modifier: Modifier = Modifier) {
    TrackRow(
        title = item.title, subtitle = item.artist, coverUrl = item.cover, modifier = modifier,
        onClick = { queue.play(item.key) },
        leading = {
            IconButton(onClick = { queue.remove(item.key) }) {
                Icon(Icons.Rounded.RemoveCircleOutline, stringResource(R.string.queue_remove))
            }
        },
        trailing = {
            Icon(Icons.Rounded.DragHandle, stringResource(R.string.queue_drag), Modifier.size(32.dp))
        },
    )
}
