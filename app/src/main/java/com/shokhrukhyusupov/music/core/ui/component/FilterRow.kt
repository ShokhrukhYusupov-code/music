package com.shokhrukhyusupov.music.core.ui.component

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.core.navigation.contentFadeIn
import com.shokhrukhyusupov.music.core.navigation.contentFadeOut
import com.shokhrukhyusupov.music.core.navigation.transitionBackdrop

@Composable
internal fun FilterReorderBar(onDone: () -> Unit) {
    BackHandler(onBack = onDone)
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().height(56.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.tab_drag), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        TextButton(onClick = { onDone() }) { Text(stringResource(R.string.dialog_done)) }
    }
}

@Composable
internal fun FilterRow(
    ids: List<String>,
    filters: List<String>,
    onFiltersChange: (List<String>) -> Unit,
    label: @Composable (String) -> String,
    onAdd: () -> Unit,
    @StringRes addLabel: Int,
    reordering: Boolean,
    startReorder: () -> Unit,
    onReorder: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    resetId: String? = null,
    extraActions: @Composable (String, () -> Unit) -> Unit = { _, _ -> },
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            val filtered = filters.isNotEmpty()
            val angle by animateFloatAsState(
                if (filtered) 45f else 0f, tween(220), label = "Filter button",
            )
            IconButton(enabled = !reordering, onClick = {
                if (filtered) onFiltersChange(emptyList()) else onAdd()
            }) {
                Icon(
                    Icons.Rounded.Add,
                    stringResource(if (filtered) R.string.clear_filter else addLabel),
                    Modifier.rotate(angle),
                )
            }
        }
        ReorderableTabs(ids, filters, reordering, onReorder) { id ->
            val earlier = stringResource(R.string.move_earlier)
            val later = stringResource(R.string.move_later)
            val selected = id in filters || (id == resetId && filters.isEmpty())
            var menu by remember { mutableStateOf(false) }
            val colors = MaterialTheme.colorScheme
            Box(contentAlignment = Alignment.Center) {
                Surface(
                    shape = CircleShape,
                    color = if (selected) colors.secondaryContainer else colors.surfaceContainerHigh,
                    contentColor = if (selected) colors.onSecondaryContainer else colors.onSurface,
                    modifier = Modifier.heightIn(min = 48.dp).clip(CircleShape).semantics {
                        this.selected = selected
                        val position = ids.indexOf(id)
                        customActions = buildList {
                            if (position > 0) add(CustomAccessibilityAction(earlier) {
                                onReorder(ids.moveTab(position, position - 1))
                                true
                            })
                            if (position in 0 until ids.lastIndex) add(CustomAccessibilityAction(later) {
                                onReorder(ids.moveTab(position, position + 1))
                                true
                            })
                        }
                    }
                        .combinedClickable(
                            enabled = !reordering,
                            onLongClick = { menu = true },
                            onClick = {
                                onFiltersChange(when {
                                    id == resetId -> emptyList()
                                    selected -> filters - id
                                    else -> filters + id
                                })
                            },
                        ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (reordering) Icon(Icons.Outlined.SwapHoriz, null, Modifier.size(16.dp))
                        Text(
                            text = label(id),
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
                DropdownMenu(
                    expanded = menu,
                    onDismissRequest = { menu = false },
                    shape = RoundedCornerShape(18.dp),
                    containerColor = colors.surfaceContainerHigh,
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.tab_reorder)) },
                        leadingIcon = { Icon(Icons.Outlined.SwapHoriz, null) },
                        onClick = { menu = false; startReorder() },
                    )
                    extraActions(id) { menu = false }
                }
            }
        }
    }
}

@Composable
internal fun FilteredContent(
    filters: List<String>,
    listState: LazyListState,
    header: ScrollingHeader,
    content: @Composable (List<String>) -> Unit,
) {
    val opacity = remember { Animatable(1f) }
    var displayed by remember { mutableStateOf(filters) }
    LaunchedEffect(filters) {
        if (displayed != filters) {
            opacity.animateTo(0f, contentFadeOut)
            displayed = filters
            listState.requestScrollToItem(0)
            header.expand()
        }
        if (opacity.value != 1f) opacity.animateTo(1f, contentFadeIn)
    }
    Box(Modifier.fillMaxSize().background(transitionBackdrop())) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = opacity.value }
            .background(MaterialTheme.colorScheme.background)) {
            content(displayed)
        }
    }
}
