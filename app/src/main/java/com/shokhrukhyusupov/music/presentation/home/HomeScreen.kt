package com.shokhrukhyusupov.music.presentation.home

import com.shokhrukhyusupov.music.presentation.track.rememberTrackMenu
import com.shokhrukhyusupov.music.core.ui.component.rememberScrollingHeader
import androidx.compose.foundation.background
import androidx.compose.runtime.saveable.rememberSaveable
import com.shokhrukhyusupov.music.core.ui.component.orderedTabs
import com.shokhrukhyusupov.music.domain.model.LibraryFolder
import com.shokhrukhyusupov.music.presentation.library.FilterFolderActions
import com.shokhrukhyusupov.music.presentation.library.DeleteFilterDialog
import com.shokhrukhyusupov.music.core.ui.component.FilterRow
import com.shokhrukhyusupov.music.core.ui.component.FilteredContent
import com.shokhrukhyusupov.music.core.ui.component.FilterReorderBar
import com.shokhrukhyusupov.music.core.ui.component.EmptyState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.core.ui.component.AppScaffold
import com.shokhrukhyusupov.music.core.ui.component.track.TrackRow
import com.shokhrukhyusupov.music.playback.PlaybackErrorBanner
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel

enum class HomeTab(@androidx.annotation.StringRes val label: Int) {
    ALL(R.string.tab_all),
    MUSIC(R.string.tab_music),
    PODCASTS(R.string.tab_podcasts),
    AUDIOBOOKS(R.string.tab_audiobooks),
}

@Composable
fun HomeScreen(
    tracks: List<TrackUiModel>,
    filters: List<String>,
    onFiltersChange: (List<String>) -> Unit,
    folders: List<LibraryFolder>,
    savedOrder: List<String>,
    onReorder: (List<String>) -> Unit,
    onEdit: (LibraryFolder?) -> Unit,
    onDelete: suspend (LibraryFolder) -> Unit,
    onTrackClick: (TrackUiModel, List<TrackUiModel>) -> Unit,
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    avatarUrl: String? = null,
    avatarInitials: String = stringResource(R.string.device_guest).take(1),
    title: String = stringResource(R.string.device_guest),
    currentTrackId: String? = null,
    isPlaying: Boolean = false,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {},
) {
    val openMenu = rememberTrackMenu()
    val listState = rememberLazyListState()
    val density = LocalDensity.current

    val byId = folders.associateBy { it.id }
    val order = orderedTabs(byId.keys.toList() + HomeTab.entries.map { it.name }, savedOrder)
    var reordering by remember { mutableStateOf(false) }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    byId[deleteId]?.let { folder ->
        DeleteFilterDialog(stringResource(R.string.home_filter_confirm, folder.name), { deleteId = null }) {
            onDelete(folder)
        }
    }

    val header = rememberScrollingHeader(listState)
    val surface = MaterialTheme.colorScheme.background

    val barHeightDp = with(density) {
        header.heightPx.toDp()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(header)
    ) {

        AppScaffold { innerPadding ->

            FilteredContent(filters, listState, header) { displayed ->
                val filteredTracks = remember(tracks, displayed, folders) { tracks.filterHome(displayed, folders) }
                if (filteredTracks.isEmpty() && displayed.isNotEmpty() && errorMessage == null) {
                    val custom = byId[displayed.singleOrNull()]
                    EmptyState(
                        stringResource(R.string.no_results),
                        stringResource(if (custom == null) R.string.clear_filter else R.string.folder_edit),
                        { if (custom == null) onFiltersChange(emptyList()) else onEdit(custom) },
                        Modifier.fillMaxSize().padding(top = barHeightDp),
                    )
                    return@FilteredContent
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = barHeightDp,
                        bottom = innerPadding.calculateBottomPadding()
                    )
                ) {

                    if (errorMessage != null) {
                        item(key = "playback_error") {
                            PlaybackErrorBanner(
                                message = errorMessage,
                                onDismiss = onDismissError,
                            )
                        }
                    }

                    items(
                        items = filteredTracks,
                        key = { it.track.id },
                    ) { item ->

                        TrackRow(
                            title = item.track.title,
                            onMoreClick = { openMenu(item) },
                            subtitle = item.artistName,
                            coverUrl = item.track.coverUrl,
                            onClick = {
                                onTrackClick(item, filteredTracks)
                            },
                            isPlaying = isPlaying &&
                                    item.track.id == currentTrackId,
                        )
                    }
                }
            }
        }

        // Верхняя панель с непрозрачным фоном
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .then(header.modifier)
                .background(surface)
        ) {

            if (reordering) FilterReorderBar { reordering = false }
            else HomeTopBar(
                onOpenDrawer = onOpenDrawer,
                onSearchClick = onSearchClick,
                avatarUrl = avatarUrl,
                title = title,
                avatarInitials = avatarInitials,
            )

            FilterRow(
                ids = order,
                filters = filters,
                onFiltersChange = onFiltersChange,
                label = { byId[it]?.name ?: stringResource(HomeTab.valueOf(it).label) },
                resetId = HomeTab.ALL.name,
                onAdd = { onEdit(null) },
                addLabel = R.string.folder_new,
                reordering = reordering,
                startReorder = { reordering = true },
                onReorder = onReorder,
                modifier = Modifier.padding(bottom = 8.dp),
            ) { id, dismiss ->
                FilterFolderActions(byId[id], dismiss, onEdit) { deleteId = it.id }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(.5.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            )

        }
    }
}

@Composable
private fun HomeTopBar(
    onOpenDrawer: () -> Unit,
    onSearchClick: () -> Unit,
    avatarUrl: String?,
    title: String = stringResource(R.string.main_screen_title),
    avatarInitials: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(56.dp)
            .padding(start = 16.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(percent = 50))
                .clickable(onClick = onOpenDrawer)
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircleAvatar(
                imageUrl = avatarUrl,
                initials = avatarInitials,
                onClick = onOpenDrawer,
                contentDescription = stringResource(
                    R.string.app_drawer_content_description
                ),
            )

            Spacer(modifier = Modifier.width(12.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.width(8.dp))
        }

        IconButton(
            onClick = onSearchClick,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.search),
            )
        }
    }
}


@Composable
private fun CircleAvatar(
    imageUrl: String?,
    initials: String,
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = Color(0xFFE66A2C),
    ) {
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                )
            }
        }
    }
}

internal fun List<TrackUiModel>.filterHome(
    filters: List<String>,
    folders: List<LibraryFolder> = emptyList(),
): List<TrackUiModel> {
    if (filters.isEmpty()) return this
    val selected = folders.filter { it.id in filters }
    return filter { item ->
        val category = when (item.track.kind) {
            com.shokhrukhyusupov.music.domain.model.AudioKind.PODCAST -> HomeTab.PODCASTS
            com.shokhrukhyusupov.music.domain.model.AudioKind.AUDIOBOOK -> HomeTab.AUDIOBOOKS
            com.shokhrukhyusupov.music.domain.model.AudioKind.MUSIC -> HomeTab.MUSIC
        }
        category.name in filters || selected.any { item.track.id in it.itemIds }
    }
}
