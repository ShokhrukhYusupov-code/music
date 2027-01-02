package com.shokhrukhyusupov.music.presentation.library

import com.shokhrukhyusupov.music.core.ui.component.rememberScrollingHeader
import androidx.compose.foundation.background
import com.shokhrukhyusupov.music.core.ui.component.FilteredContent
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
import com.shokhrukhyusupov.music.presentation.device.DeviceGroupDetail
import com.shokhrukhyusupov.music.domain.model.LibraryFolder
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.core.ui.component.AppScaffold
import com.shokhrukhyusupov.music.core.ui.component.PlaylistActionsBottomSheet
import com.shokhrukhyusupov.music.presentation.library.component.CreatePlaylistDialog

@Serializable private data object LibraryList
@Serializable private data class DeviceGroup(val tab: LibraryTab, val id: String)
@Serializable private data class FolderSettings(val id: String? = null)

private val ListSpacing = 8.dp

/** Все действия экрана в одном месте — UI не знает про ViewModel. */
@Immutable
class LibraryActions(
    val onPlaylistClick: (String) -> Unit,
    val playbackErrors: kotlinx.coroutines.flow.Flow<Int>,
    val onPlayPlaylist: (String) -> Unit,
    val onRetry: () -> Unit,
    val reorderTabs: (List<String>) -> Unit,
    val changeFolder: suspend (LibraryFolder, Boolean) -> Unit,
    val onDeletePlaylist: (String) -> Unit,
    val onShowCreateDialog: (Boolean) -> Unit,
    val onCoverSelected: (android.net.Uri) -> Unit,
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
            playbackErrors = viewModel.playbackErrors,
            onPlayPlaylist = viewModel::playPlaylist,
            onRetry = viewModel::loadPlaylists,
            reorderTabs = viewModel::reorderTabs,
            changeFolder = viewModel::changeFolder,
            onDeletePlaylist = viewModel::deletePlaylist,
            onShowCreateDialog = viewModel::showCreateDialog,
            onCoverSelected = viewModel::selectCover,
            onCreatePlaylist = viewModel::createPlaylist,
        )
    }

    val nav = rememberNavController()
    var filters by rememberSaveable { mutableStateOf(emptyList<String>()) }
    MusicNavHost(navController = nav, startDestination = LibraryList, modifier = modifier) {
        composable<LibraryList> {
            LibraryScreenContent(
                uiState = uiState,
                actions = actions,
                filters = filters,
                onFiltersChange = { filters = it },
                openGroup = { tab, id -> nav.navigate(DeviceGroup(tab, id)) { launchSingleTop = true } },
                editFolder = { nav.navigate(FolderSettings(it?.id)) { launchSingleTop = true } },
                onOpenDrawer = onOpenDrawer,
            )
        }
        composable<DeviceGroup> { entry ->
            val group = entry.toRoute<DeviceGroup>()
            DeviceGroupDetail(group.tab, group.id, onBack = { nav.popBackStack() })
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
                        if (folder.id !in filters) filters = filters + folder.id
                        nav.popBackStack()
                    },
                )
            }
        }
    }
}

@Composable
private fun LibraryScreenContent(
    uiState: LibraryUiState,
    actions: LibraryActions,
    filters: List<String>,
    onFiltersChange: (List<String>) -> Unit,
    editFolder: (LibraryFolder?) -> Unit,
    openGroup: (LibraryTab, String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenDrawer: () -> Unit = {}
) {
    val device: DeviceMusicViewModel = hiltViewModel()
    val history by device.history.collectAsStateWithLifecycle()
    val catalog by device.catalog.collectAsStateWithLifecycle()
    LaunchedEffect(device) { device.refresh(false) }
    val listState = rememberLazyListState()
    val header = rememberScrollingHeader(listState)

    var deleteId by rememberSaveable { mutableStateOf<String?>(null) }
    val library = uiState as? LibraryUiState.Success
    val folders = library?.folders.orEmpty()
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(actions) {
        actions.playbackErrors.collect { error ->
            android.widget.Toast.makeText(context, error, android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(library?.orderError) {
        if (library?.orderError == true) {
            android.widget.Toast.makeText(context, R.string.folder_error, android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    LaunchedEffect(catalog.options.hiddenTabs, folders, library != null) {
        if (library != null) {
            val valid = filters.filter { id ->
                folders.any { it.id == id } ||
                    (id !in catalog.options.hiddenTabs && LibraryTab.entries.any { it.name == id })
            }
            if (valid != filters) onFiltersChange(valid)
        }
    }
    var selectedPlaylistId by rememberSaveable { mutableStateOf<String?>(null) }

    val headerHeight = with(LocalDensity.current) { header.heightPx.toDp() }
    Box(modifier = modifier.fillMaxSize().nestedScroll(header)) {
        AppScaffold { scaffoldPadding ->
            when (uiState) {
                is LibraryUiState.Loading -> LibraryLoading()

                is LibraryUiState.Error -> LibraryError(
                    message = uiState.message,
                    onRetry = actions.onRetry,
                )

                is LibraryUiState.Success -> FilteredContent(filters, listState, header) { displayed ->
                    val activeFolders = folders.filter { it.id in displayed }
                    val singleFolder = activeFolders.singleOrNull()?.takeIf { displayed.size == 1 }
                    if (activeFolders.isEmpty() && displayed.isNotEmpty() &&
                        LibraryTab.PLAYLISTS.name !in displayed && (!catalog.allowed || catalog.failed)
                    ) {
                        DeviceBrowser(Modifier.padding(top = headerHeight), device)
                    } else LibraryPlaylists(
                        filters = displayed,
                        activeFolders = activeFolders,
                        artistAvatars = device.artistAvatars,
                        catalog = catalog,
                        history = history,
                        playlists = uiState.playlists,
                        openGroup = openGroup,
                        onEmptyAction = {
                            when {
                                singleFolder == null -> onFiltersChange(emptyList())
                                uiState.playlists.isEmpty() -> actions.onShowCreateDialog(true)
                                else -> editFolder(singleFolder)
                            }
                        },
                        listState = listState,
                        contentPadding = PaddingValues(
                            top = headerHeight + ListSpacing,
                            start = 16.dp,
                            end = 16.dp,
                            bottom = scaffoldPadding.calculateBottomPadding(),
                        ),
                        onPlaylistClick = actions.onPlaylistClick,
                        onMoreClick = { selectedPlaylistId = it },
                    )
                }
            }
        }

        LibraryHeader(
            hiddenTabs = catalog.options.hiddenTabs,
            title = stringResource(R.string.device_guest),
            avatarInitials = stringResource(R.string.device_guest).take(1),
            order = library?.order.orEmpty(),
            onReorder = actions.reorderTabs,
            folders = folders,
            filters = filters,
            onFiltersChange = onFiltersChange,
            onEditFolder = editFolder,
            onDeleteFolder = { deleteId = it.id },
            onShowCreateDialog = {
                onFiltersChange(listOf(LibraryTab.PLAYLISTS.name))
                actions.onShowCreateDialog(true)
            },
            onOpenDrawer = onOpenDrawer,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .then(header.modifier)
                .background(MaterialTheme.colorScheme.background),
        )

        if (uiState is LibraryUiState.Success) {
            folders.find { it.id == deleteId }?.let { folder ->
                DeleteFilterDialog(stringResource(R.string.folder_confirm, folder.name), { deleteId = null }) {
                    actions.changeFolder(folder, true)
                    onFiltersChange(filters - folder.id)
                }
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
            onPlayClick = { actions.onPlayPlaylist(playlist.id) },
            onDeleteClick = { actions.onDeletePlaylist(playlist.id) },
        )
    }

    if (state.isCreateDialogVisible) {
        CreatePlaylistDialog(
            onDismiss = { actions.onShowCreateDialog(false) },
            onCoverSelected = actions.onCoverSelected,
            saving = state.creating,
            failed = state.createFailed,
            onCreate = actions.onCreatePlaylist,
        )
    }
}


@Composable
internal fun DeleteFilterDialog(message: String, onDismiss: () -> Unit, onDelete: suspend () -> Unit) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(stringResource(R.string.folder_delete)) },
        text = {
            Text(if (failed) stringResource(R.string.folder_error)
                else message)
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = { onDismiss() }) {
                Text(stringResource(android.R.string.cancel))
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = {
                busy = true
                scope.launch {
                    try {
                        onDelete()
                        onDismiss()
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
