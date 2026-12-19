package com.shokhrukhyusupov.music.presentation.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shokhrukhyusupov.music.core.ui.component.AppScaffold
import com.shokhrukhyusupov.music.core.ui.component.PlaylistActionsBottomSheet
import com.shokhrukhyusupov.music.presentation.library.component.CreatePlaylistDialog
import kotlin.math.roundToInt

private val HeaderEstimate = 96.dp // top bar + чипы, до первого измерения
private val ListSpacing = 8.dp
private val FabClearance = 88.dp

/** Все действия экрана в одном месте — UI не знает про ViewModel. */
@Immutable
class LibraryActions(
    val onPlaylistClick: (String) -> Unit,
    val onRetry: () -> Unit,
//    val onSync: () -> Unit,
    val onLoadMore: () -> Unit,
    val onDeletePlaylist: (String) -> Unit,
    val onShowCreateDialog: (Boolean) -> Unit,
    val onCreatePlaylist: (title: String, description: String?, coverUri: String?) -> Unit,
)

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onPlaylistClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onPlaylistClick) {
        LibraryActions(
            onPlaylistClick = onPlaylistClick,
            onRetry = viewModel::loadPlaylists,
//            onSync = viewModel::syncPlaylists,
            onLoadMore = viewModel::loadMorePlaylists,
            onDeletePlaylist = viewModel::deletePlaylist,
            onShowCreateDialog = viewModel::showCreateDialog,
            onCreatePlaylist = viewModel::createPlaylist,
        )
    }

    LibraryScreenContent(uiState = uiState, actions = actions, modifier = modifier, onOpenDrawer = onOpenDrawer)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryScreenContent(
    uiState: LibraryUiState,
    actions: LibraryActions,
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit = {}
) {
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val headerState = scrollBehavior.state

    var selectedTab by rememberSaveable { mutableStateOf(LibraryTab.PLAYLISTS) }
    var selectedPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }

    // Высота шапки: сначала оценка, затем реальное измерение.
    val density = LocalDensity.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    var headerHeightPx by remember {
        mutableIntStateOf(with(density) { (statusBarTop + HeaderEstimate).roundToPx() })
    }

    // Список вообще можно прокрутить? Если нет — шапка не должна двигаться.
    val canScroll by remember {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }
    val atTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0
        }
    }

    // Шапка возвращается на место вверху списка или когда сворачивать нечего.
    LaunchedEffect(atTop, canScroll) {
        if (atTop || !canScroll) headerState.heightOffset = 0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            // Подключаем scroll-behavior только если список скроллится:
            // иначе жест по короткому списку всё равно дёргал бы шапку.
            .then(
                if (canScroll) Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
                else Modifier
            )
    ) {
        AppScaffold { scaffoldPadding ->
            when (uiState) {
                is LibraryUiState.Loading -> LibraryLoading()

                is LibraryUiState.Error -> LibraryError(
                    message = uiState.message,
                    onRetry = actions.onRetry,
                )

                is LibraryUiState.Success -> LibraryPlaylists(
                    state = uiState,
                    tab = selectedTab,
                    listState = listState,
                    contentPadding = PaddingValues(
                        top = with(density) { headerHeightPx.toDp() } + ListSpacing,
                        start = 16.dp,
                        end = 16.dp,
                        bottom = scaffoldPadding.calculateBottomPadding() + FabClearance,
                    ),
                    onPlaylistClick = actions.onPlaylistClick,
                    onMoreClick = { selectedPlaylistId = it },
                    onLoadMore = actions.onLoadMore,
                )
            }
        }

        LibraryHeader(
            selectedTab = selectedTab,
            onTabSelected = {
                selectedTab = it
                headerState.heightOffset = 0f
            },
            onShowCreateDialog = { actions.onShowCreateDialog(true) },
            onOpenDrawer = onOpenDrawer,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .onSizeChanged {
                    headerHeightPx = it.height
                    headerState.heightOffsetLimit = -it.height.toFloat()
                }
                .offset { IntOffset(0, headerState.heightOffset.roundToInt()) },
        )

        if (uiState is LibraryUiState.Success) {
            LibraryOverlays(
                state = uiState,
                selectedPlaylistId = selectedPlaylistId,
                onDismissSheet = { selectedPlaylistId = null },
                actions = actions,
            )
        }
    }
}

@Composable
private fun LibraryOverlays(
    state: LibraryUiState.Success,
    selectedPlaylistId: String?,
    onDismissSheet: () -> Unit,
    actions: LibraryActions,
) {
    val selectedPlaylist = remember(state.playlists, selectedPlaylistId) {
        state.playlists.firstOrNull { it.id == selectedPlaylistId }
    }

    selectedPlaylist?.let { playlist ->
        PlaylistActionsBottomSheet(
            title = playlist.title,
            coverUri = playlist.coverUri,
            onDismiss = onDismissSheet,
            onPlayClick = { actions.onPlaylistClick(playlist.id) },
            onEditClick = { /* TODO: открыть диалог редактирования */ },
            onDeleteClick = { actions.onDeletePlaylist(playlist.id) },
        )
    }

    if (state.isCreateDialogVisible) {
        CreatePlaylistDialog(
            onDismiss = { actions.onShowCreateDialog(false) },
            onCreate = actions.onCreatePlaylist,
        )
    }
}
