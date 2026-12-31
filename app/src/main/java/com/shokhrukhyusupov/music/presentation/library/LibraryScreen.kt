package com.shokhrukhyusupov.music.presentation.library

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.padding
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.shokhrukhyusupov.music.presentation.device.DeviceBrowser
import com.shokhrukhyusupov.music.presentation.device.DeviceMusicViewModel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.rememberCoroutineScope
import com.shokhrukhyusupov.music.core.navigation.MusicNavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.domain.model.LibraryFolder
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

@Serializable private data object LibraryList
@Serializable private data class FolderSettings(val id: String? = null)

private val HeaderEstimate = 96.dp // top bar + чипы, до первого измерения
private val ListSpacing = 8.dp
private val FabClearance = 88.dp

/** Все действия экрана в одном месте — UI не знает про ViewModel. */
@Immutable
class LibraryActions(
    val onPlaylistClick: (String) -> Unit,
    val onRetry: () -> Unit,
    val reorderTabs: (List<String>) -> Unit,
    val changeFolder: suspend (LibraryFolder, Boolean) -> Unit,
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
            reorderTabs = viewModel::reorderTabs,
            changeFolder = viewModel::changeFolder,
            onDeletePlaylist = viewModel::deletePlaylist,
            onShowCreateDialog = viewModel::showCreateDialog,
            onCreatePlaylist = viewModel::createPlaylist,
        )
    }

    val nav = rememberNavController()
    var folderId by rememberSaveable { mutableStateOf<String?>(null) }
    MusicNavHost(navController = nav, startDestination = LibraryList, modifier = modifier) {
        composable<LibraryList> {
            LibraryScreenContent(
                uiState = uiState,
                actions = actions,
                folderId = folderId,
                selectFolder = { folderId = it },
                editFolder = { nav.navigate(FolderSettings(it?.id)) { launchSingleTop = true } },
                onOpenDrawer = onOpenDrawer,
            )
        }
        composable<FolderSettings> { entry ->
            val id = entry.toRoute<FolderSettings>().id
            when (val state = uiState) {
                LibraryUiState.Loading -> LibraryLoading()
                is LibraryUiState.Error -> LibraryError(state.message, actions.onRetry)
                is LibraryUiState.Success -> FolderSettingsScreen(
                    initial = state.folders.find { it.id == id },
                    folders = state.folders,
                    playlists = state.playlists,
                    onDismiss = { nav.popBackStack() },
                    onCommit = { folder ->
                        actions.changeFolder(folder, false)
                        folderId = folder.id
                        nav.popBackStack()
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LibraryScreenContent(
    uiState: LibraryUiState,
    actions: LibraryActions,
    folderId: String?,
    selectFolder: (String?) -> Unit,
    editFolder: (LibraryFolder?) -> Unit,
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit = {}
) {
    val device: DeviceMusicViewModel = hiltViewModel()
    val catalog by device.music.catalog.collectAsStateWithLifecycle()
    LaunchedEffect(device) { device.music.refresh(false) }
    val listState = rememberLazyListState()
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()
    val headerState = scrollBehavior.state

    var selectedTab by rememberSaveable { mutableStateOf(LibraryTab.TRACKS) }
    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val library = uiState as? LibraryUiState.Success
    val folders = library?.folders.orEmpty()
    val guest = com.shokhrukhyusupov.music.presentation.root.LocalGuest.current
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(library?.orderError) {
        if (library?.orderError == true) {
            android.widget.Toast.makeText(context, R.string.folder_error, android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(catalog.options.hiddenTabs) {
        if (selectedTab.name in catalog.options.hiddenTabs) selectedTab = LibraryTab.PLAYLISTS
    }
    val activeFolder = folders.find { it.id == folderId }
    LaunchedEffect(folderId, selectedTab) {
        headerState.heightOffset = 0f
        listState.scrollToItem(0)
    }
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
                if (canScroll && (activeFolder != null || selectedTab == LibraryTab.PLAYLISTS)) Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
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

                is LibraryUiState.Success -> if (activeFolder == null && selectedTab != LibraryTab.PLAYLISTS) {
                    DeviceBrowser(
                        tab = selectedTab,
                        modifier = Modifier.padding(top = with(density) { headerHeightPx.toDp() }),
                        model = device,
                    )
                } else LibraryPlaylists(
                    playlists = remember(uiState.playlists, activeFolder, selectedTab) {
                        if (activeFolder == null) uiState.playlists
                        else uiState.playlists.filter { it.id in activeFolder.playlistIds }
                    },
                    emptyText = stringResource(
                        if (activeFolder != null) R.string.folder_empty else R.string.library_empty,
                    ),
                    emptyAction = stringResource(
                        when {
                            uiState.playlists.isEmpty() -> R.string.create_playlist
                            activeFolder != null -> R.string.folder_add_playlists
                            else -> R.string.show_playlists
                        },
                    ),
                    onEmptyAction = {
                        when {
                            uiState.playlists.isEmpty() -> actions.onShowCreateDialog(true)
                            activeFolder != null -> editFolder(activeFolder)
                            else -> selectedTab = LibraryTab.PLAYLISTS
                        }
                    },
                    listState = listState,
                    contentPadding = PaddingValues(
                        top = with(density) { headerHeightPx.toDp() } + ListSpacing,
                        start = 16.dp,
                        end = 16.dp,
                        bottom = scaffoldPadding.calculateBottomPadding() + FabClearance,
                    ),
                    onPlaylistClick = actions.onPlaylistClick,
                    onMoreClick = { selectedPlaylistId = it },
                )
            }
        }

        LibraryHeader(
            hiddenTabs = catalog.options.hiddenTabs,
            title = if (guest) stringResource(R.string.device_guest) else "Шохрух Юсупов",
            avatarInitials = if (guest) stringResource(R.string.device_guest).take(1) else "Ш",
            order = library?.order.orEmpty(),
            onReorder = actions.reorderTabs,
            folders = folders,
            activeFolder = activeFolder,
            onFolderClick = { selectFolder(it.id) },
            onEditFolder = editFolder,
            onDeleteFolder = { deleteId = it.id },
            selectedTab = selectedTab,
            onTabSelected = {
                selectFolder(null)
                selectedTab = it
                headerState.heightOffset = 0f
            },
            onShowCreateDialog = {
                selectFolder(null)
                selectedTab = LibraryTab.PLAYLISTS
                actions.onShowCreateDialog(true)
            },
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
            folders.find { it.id == deleteId }?.let { folder ->
                var busy by remember { mutableStateOf(false) }
                var failed by remember { mutableStateOf(false) }
                AlertDialog(
                    onDismissRequest = { if (!busy) deleteId = null },
                    title = { Text(stringResource(R.string.folder_delete)) },
                    text = {
                        Text(if (failed) stringResource(R.string.folder_error)
                            else stringResource(R.string.folder_confirm, folder.name))
                    },
                    dismissButton = {
                        TextButton(enabled = !busy, onClick = { deleteId = null }) {
                            Text(stringResource(android.R.string.cancel))
                        }
                    },
                    confirmButton = {
                        TextButton(enabled = !busy, onClick = {
                            busy = true
                            scope.launch {
                                try {
                                    actions.changeFolder(folder, true)
                                    if (folder.id == folderId) {
                                        selectFolder(null)
                                        selectedTab = LibraryTab.PLAYLISTS
                                    }
                                    deleteId = null
                                } catch (_: java.io.IOException) {
                                    failed = true
                                    busy = false
                                }
                            }
                        }) {
                            Text(stringResource(R.string.folder_delete), color = MaterialTheme.colorScheme.error)
                        }
                    },
                )
            }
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
