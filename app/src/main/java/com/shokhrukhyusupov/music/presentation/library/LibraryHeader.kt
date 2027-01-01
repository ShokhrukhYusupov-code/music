package com.shokhrukhyusupov.music.presentation.library

import com.shokhrukhyusupov.music.core.ui.component.FilterRow
import com.shokhrukhyusupov.music.core.ui.component.FilterReorderBar
import com.shokhrukhyusupov.music.core.ui.component.orderedTabs
import androidx.compose.material.icons.outlined.Edit
import com.shokhrukhyusupov.music.domain.model.LibraryFolder
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.shokhrukhyusupov.music.R

@Composable
internal fun LibraryHeader(
    modifier: Modifier = Modifier,
    order: List<String>,
    onReorder: (List<String>) -> Unit,
    hiddenTabs: Set<String>,
    folders: List<LibraryFolder>,
    filters: List<String>,
    onFiltersChange: (List<String>) -> Unit,
    onEditFolder: (LibraryFolder?) -> Unit,
    onDeleteFolder: (LibraryFolder) -> Unit,
    avatarUrl: String? = null,
    avatarInitials: String = stringResource(R.string.device_guest).take(1),
    title: String = stringResource(R.string.device_guest),
    onOpenDrawer: () -> Unit = {},
    onShowCreateDialog: () -> Unit,
) {
    var reordering by remember { mutableStateOf(false) }
    Column(modifier = modifier) {
        if (reordering) FilterReorderBar { reordering = false }
        else LibraryTopBar(
            onOpenDrawer = onOpenDrawer,
            onCreatePlaylist = onShowCreateDialog,
            avatarUrl = avatarUrl,
            title = title,
            avatarInitials = avatarInitials,
        )
        Tabs(
            reordering = reordering,
            startReorder = { reordering = true },
            onDeleteFolder = onDeleteFolder,
            order = order,
            onReorder = onReorder,
            hiddenTabs = hiddenTabs,
            folders = folders,
            filters = filters,
            onFiltersChange = onFiltersChange,
            onEditFolder = onEditFolder,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(.5.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        )
    }
}

@Composable
private fun LibraryTopBar(
    onOpenDrawer: () -> Unit,
    onCreatePlaylist: () -> Unit,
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
            onClick = onCreatePlaylist,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.create_playlist),
            )
        }
    }
}

@Composable
private fun Tabs(
    reordering: Boolean,
    startReorder: () -> Unit,
    order: List<String>,
    onReorder: (List<String>) -> Unit,
    hiddenTabs: Set<String>,
    folders: List<LibraryFolder>,
    filters: List<String>,
    onFiltersChange: (List<String>) -> Unit,
    onEditFolder: (LibraryFolder?) -> Unit,
    onDeleteFolder: (LibraryFolder) -> Unit,
    modifier: Modifier = Modifier,
) {
    val byId = folders.associateBy { it.id }
    val tabs = LibraryTab.entries.filterNot { it.name in hiddenTabs }.associateBy { it.name }
    val ids = orderedTabs(byId.keys.toList() + tabs.keys, order)

    FilterRow(
        ids = ids,
        filters = filters,
        onFiltersChange = onFiltersChange,
        label = { id -> byId[id]?.name ?: stringResource(tabs.getValue(id).label) },
        onAdd = { onEditFolder(null) },
        addLabel = R.string.folder_new,
        modifier = modifier,
        reordering = reordering,
        startReorder = startReorder,
        onReorder = onReorder,
    ) { id, dismiss ->
        val folder = byId[id]
        FilterFolderActions(folder, dismiss, onEditFolder, onDeleteFolder)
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


@Composable
internal fun FilterFolderActions(
    folder: LibraryFolder?,
    dismiss: () -> Unit,
    onEditFolder: (LibraryFolder) -> Unit,
    onDeleteFolder: (LibraryFolder) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    if (folder != null) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.folder_edit)) },
            leadingIcon = { Icon(Icons.Outlined.Edit, null) },
            onClick = { dismiss(); onEditFolder(folder) },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.folder_delete), color = colors.error) },
            leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = colors.error) },
            onClick = { dismiss(); onDeleteFolder(folder) },
        )
    }
}
