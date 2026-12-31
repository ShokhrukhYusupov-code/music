package com.shokhrukhyusupov.music.presentation.home

import com.shokhrukhyusupov.music.presentation.track.rememberTrackMenu
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.core.ui.component.AppScaffold
import com.shokhrukhyusupov.music.core.ui.component.track.TrackRow
import com.shokhrukhyusupov.music.domain.model.Track
import com.shokhrukhyusupov.music.playback.PlaybackErrorBanner
import com.shokhrukhyusupov.music.presentation.model.TrackUiModel
import kotlin.math.roundToInt

enum class HomeTab(@androidx.annotation.StringRes val label: Int) {
    ALL(R.string.tab_all),
    MUSIC(R.string.tab_music),
    PODCASTS(R.string.tab_podcasts),
    AUDIOBOOKS(R.string.tab_audiobooks),
}

@Composable
fun HomeScreen(
    tracks: List<TrackUiModel>,
    onTrackClick: (Track) -> Unit,
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit = {},
    onSearchClick: () -> Unit = {},
    avatarUrl: String? = null,
    avatarInitials: String = "Ш",
    title: String = "Шохрух Юсупов",
    currentTrackId: String? = null,
    isPlaying: Boolean = false,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {},
) {
    val openMenu = rememberTrackMenu()
    val listState = rememberLazyListState()
    val density = LocalDensity.current

    var selectedTab by remember {
        mutableStateOf(HomeTab.ALL)
    }

    val filteredTracks = remember(tracks, selectedTab) {
        when (selectedTab) {
            HomeTab.ALL -> tracks
            HomeTab.MUSIC -> tracks
            HomeTab.PODCASTS -> tracks.filter {
                it.artistName.contains("podcast", ignoreCase = true)
            }

            HomeTab.AUDIOBOOKS -> tracks.filter {
                it.artistName.contains("audiobook", ignoreCase = true)
            }
        }
    }

    val statusBarTop = WindowInsets.statusBars
        .asPaddingValues()
        .calculateTopPadding()

    var barHeightPx by remember {
        mutableFloatStateOf(
            with(density) {
                (statusBarTop + 96.dp).toPx()
            }
        )
    }

    var barOffsetPx by remember {
        mutableFloatStateOf(0f)
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {

            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                barOffsetPx = (
                        barOffsetPx + available.y
                        ).coerceIn(-barHeightPx, 0f)

                return Offset.Zero
            }
        }
    }

    val atTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0
        }
    }

    LaunchedEffect(atTop) {
        if (atTop) {
            barOffsetPx = 0f
        }
    }

    val surface = MaterialTheme.colorScheme.background

    val barHeightDp = with(density) {
        barHeightPx.toDp()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection)
    ) {

        AppScaffold { innerPadding ->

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
                            onTrackClick(item.track)
                        },
                        isPlaying = isPlaying &&
                                item.track.id == currentTrackId,
                    )
                }
            }
        }

        // Верхняя панель с непрозрачным фоном
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged {
                    barHeightPx = it.height.toFloat()
                }
                .offset {
                    IntOffset(
                        x = 0,
                        y = barOffsetPx.roundToInt()
                    )
                }
                .background(surface)
        ) {

            HomeTopBar(
                onOpenDrawer = onOpenDrawer,
                onSearchClick = onSearchClick,
                avatarUrl = avatarUrl,
                title = title,
                avatarInitials = avatarInitials,
            )

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {

                // Кнопка добавления
                item(key = "add_button") {
                    Surface(
                        modifier = Modifier.size(32.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        IconButton(
                            onClick = {
                                // TODO: обработчик добавления
                            },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Add",
                                tint = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                // Фильтры
                items(
                    items = HomeTab.entries,
                    key = { it.name },
                ) { tab ->

                    val selected = tab == selectedTab

                    FilterChip(
                        selected = selected,
                        onClick = {
                            selectedTab = tab
                            barOffsetPx = 0f
                        },
                        modifier = Modifier.height(32.dp),
                        label = {
                            Text(
                                text = stringResource(tab.label),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            )
                        },
                        shape = CircleShape,
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            labelColor = MaterialTheme.colorScheme.onSurface,
                            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        border = null,
                    )
                }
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
