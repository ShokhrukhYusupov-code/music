package com.shokhrukhyusupov.music.presentation.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.shokhrukhyusupov.music.core.navigation.MusicNavHost
import com.shokhrukhyusupov.music.presentation.library.FolderSettingsScreen
import kotlinx.serialization.Serializable
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.ui.res.stringResource
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.presentation.root.LocalGuest
import com.shokhrukhyusupov.music.presentation.search.SearchRoute
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Serializable private data object HomeList
@Serializable private data class HomeFilterEditor(val id: String? = null)

@Composable
fun HomeRoute(
    onOpenDrawer: () -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val guest = LocalGuest.current
    if (guest) {
        val catalog by viewModel.catalog.collectAsStateWithLifecycle()
        if (!catalog.allowed || catalog.failed || (!catalog.loading && catalog.tracks.isEmpty())) {
            SearchRoute()
            return
        }
    }
    LifecycleResumeEffect(viewModel) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    val title = if (guest) stringResource(R.string.device_guest) else "Шохрух Юсупов"
    val nav = rememberNavController()
    var filters by rememberSaveable { mutableStateOf(emptyList<String>()) }
    MusicNavHost(nav, HomeList, modifier) {
        composable<HomeList> {
            HomeScreen(
                title = title,
                avatarInitials = title.take(1),
                onSearchClick = onSearch,
                tracks = uiState.tracks,
                onTrackClick = viewModel::onTrackClick,
                filters = filters,
                onFiltersChange = { filters = it },
                folders = uiState.folders,
                savedOrder = uiState.order,
                onReorder = viewModel::reorderTabs,
                onEdit = { nav.navigate(HomeFilterEditor(it?.id)) { launchSingleTop = true } },
                onDelete = { folder ->
                    viewModel.changeFolder(folder, true)
                    filters = filters - folder.id
                },
                onOpenDrawer = onOpenDrawer,
                currentTrackId = uiState.currentTrackId,
                isPlaying = uiState.isPlaying,
                errorMessage = uiState.errorMessage,
                onDismissError = viewModel::onDismissError,
            )
        }
        composable<HomeFilterEditor> { entry ->
            val id = entry.toRoute<HomeFilterEditor>().id
            if (uiState.filtersReady) {
                FolderSettingsScreen(
                    initial = uiState.folders.find { it.id == id },
                    folders = uiState.folders,
                    tracks = uiState.tracks,
                    onDismiss = { nav.popBackStack() },
                    onCommit = { folder ->
                        viewModel.changeFolder(folder, false)
                        if (folder.id !in filters) filters = filters + folder.id
                        nav.popBackStack()
                    },
                )
            } else {
                com.shokhrukhyusupov.music.presentation.library.LibraryLoading()
            }
        }
    }
}
