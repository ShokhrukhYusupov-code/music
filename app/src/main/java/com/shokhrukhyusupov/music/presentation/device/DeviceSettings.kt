package com.shokhrukhyusupov.music.presentation.device

import kotlinx.coroutines.launch
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shokhrukhyusupov.music.R
import com.shokhrukhyusupov.music.core.ui.theme.dimensions
import com.shokhrukhyusupov.music.domain.model.ScanOptions
import com.shokhrukhyusupov.music.presentation.library.LibraryTab
import com.shokhrukhyusupov.music.presentation.settings.SettingsDivider
import com.shokhrukhyusupov.music.presentation.settings.SettingsSection
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private enum class Picker { DURATION, SIZE, FOLDERS, TABS }

private val optionsSaver = Saver<ScanOptions, String>(
    save = { Json.encodeToString(it) },
    restore = { com.shokhrukhyusupov.music.data.repository.CatalogJson.options(it) },
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceSettings(model: DeviceMusicViewModel, modifier: Modifier = Modifier, back: () -> Unit) {
    val historyFailed by model.historyFailed.collectAsStateWithLifecycle()
    val state by model.catalog.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { model.refresh(false) }
    var draft by rememberSaveable(state.options, stateSaver = optionsSaver) { mutableStateOf(state.options) }
    var picker by rememberSaveable { mutableStateOf<Picker?>(null) }
    val saveScope = rememberCoroutineScope()
    var preview by remember { mutableStateOf<Set<String>?>(null) }
    var checking by remember { mutableStateOf(false) }
    val messages = remember { SnackbarHostState() }
    val resources = androidx.compose.ui.platform.LocalResources.current
    fun cleanup(ids: Set<String>? = null) {
        if (checking) return
        checking = true
        saveScope.launch {
            try {
                if (ids == null) {
                    val missing = model.previewCleanup()
                    if (missing.isEmpty()) messages.showSnackbar(resources.getString(R.string.cleanup_none))
                    else preview = missing
                } else {
                    val count = model.confirmCleanup(ids)
                    messages.showSnackbar(resources.getString(R.string.cleanup_done, count))
                }
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                messages.showSnackbar(resources.getString(R.string.scan_failed))
            } finally {
                checking = false
            }
        }
    }
    var saving by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val dims = MaterialTheme.dimensions
    val tabs = LibraryTab.entries.filter { it != LibraryTab.PLAYLISTS }.associate { it.name to stringResource(it.label) }
    val folders = remember(state.folders) { state.folders.associateWith { it } }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(messages) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.device_music), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = back) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_navigate_back))
                    }
                },
                actions = {
                    TextButton(
                        enabled = !saving && (draft != state.options || state.failed || state.saveFailed),
                        onClick = {
                            saving = true
                            saveScope.launch {
                                try {
                                    if (model.save(draft)) back()
                                } finally {
                                    saving = false
                                }
                            }
                        },
                    ) { Text(stringResource(R.string.folder_save)) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(dims.screenPadding),
            verticalArrangement = Arrangement.spacedBy(dims.spacingMedium),
        ) {
            if (historyFailed) item {
                Text(stringResource(R.string.history_error), color = colors.error)
            }
            item {
                Surface(shape = MaterialTheme.shapes.large, color = colors.secondaryContainer) {
                    Row(
                        Modifier.fillMaxWidth().padding(dims.paddingMedium),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.LibraryMusic, null, Modifier.size(30.dp))
                        Text(
                            when {
                                state.saveFailed -> stringResource(R.string.scan_save_failed)
                                state.failed -> stringResource(R.string.scan_failed)
                                state.loading -> stringResource(R.string.scan_running)
                                !state.allowed -> stringResource(R.string.scan_access)
                                else -> stringResource(R.string.scan_status, state.tracks.size)
                            },
                            Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
                        )
                        if (state.loading) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        else if (state.allowed) FilledTonalButton(
                            onClick = { model.refresh() },
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = colors.surface),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            Icon(Icons.Outlined.Refresh, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.scan_now), color = colors.onSurface)
                        }
                    }
                }
            }
            item {
                SectionLabel(R.string.scan_source)
                SettingsSection {
                    Option(Icons.Outlined.Sync, R.string.scan_auto, stringResource(R.string.scan_auto_note),
                        checked = draft.automatic) { draft = draft.copy(automatic = !draft.automatic) }
                    SettingsDivider()
                    Option(Icons.Outlined.Folder, R.string.scan_folders,
                        countLabel(folders, draft.excluded), enabled = folders.isNotEmpty()) { picker = Picker.FOLDERS }
                }
            }
            item {
                SectionLabel(R.string.scan_filters)
                SettingsSection {
                    Option(Icons.Outlined.Timer, R.string.scan_duration, threshold(draft.minSeconds, R.string.scan_seconds)) {
                        picker = Picker.DURATION
                    }
                    SettingsDivider()
                    Option(Icons.Outlined.Storage, R.string.scan_size, threshold(draft.minKb, R.string.scan_kb)) {
                        picker = Picker.SIZE
                    }
                    SettingsDivider()
                    Option(Icons.Outlined.MicOff, R.string.scan_voice, checked = draft.excludeVoice) {
                        draft = draft.copy(excludeVoice = !draft.excludeVoice)
                    }
                    SettingsDivider()
                    Option(Icons.Outlined.VisibilityOff, R.string.scan_hidden, stringResource(R.string.scan_hidden_note),
                        checked = draft.hidden) { draft = draft.copy(hidden = !draft.hidden) }
                }
            }
            item {
                if (android.os.Build.VERSION.SDK_INT >= 30 && state.allowed) {
                    OutlinedButton(
                        enabled = !state.loading && !state.failed && !checking && !saving,
                        onClick = { cleanup() }, modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.cleanup_title)) }
                }
                SectionLabel(R.string.library)
                SettingsSection {
                    Option(Icons.Outlined.ViewCarousel, R.string.visible_tabs, countLabel(tabs, draft.hiddenTabs)) {
                        picker = Picker.TABS
                    }
                }
            }
        }
    }
    preview?.let { ids ->
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text(stringResource(R.string.cleanup_title)) },
            text = { Text(stringResource(R.string.cleanup_confirm, ids.size)) },
            confirmButton = {
                TextButton(onClick = { preview = null; cleanup(ids) }) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { preview = null }) { Text(stringResource(android.R.string.cancel)) }
            },
        )
    }
    picker?.let { choice ->
        val close = { picker = null }
        when (choice) {
            Picker.DURATION, Picker.SIZE -> {
                val duration = choice == Picker.DURATION
                val values = if (duration) listOf(0, 10, 30, 60) else listOf(0, 100, 500, 1024)
                AlertDialog(
                    onDismissRequest = close,
                    title = { Text(stringResource(if (duration) R.string.scan_duration else R.string.scan_size)) },
                    text = {
                        Column {
                            values.forEach { n ->
                                Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable {
                                    draft = if (duration) draft.copy(minSeconds = n) else draft.copy(minKb = n)
                                    close()
                                }, verticalAlignment = Alignment.CenterVertically) {
                                    RadioButton(n == (if (duration) draft.minSeconds else draft.minKb), null)
                                    Spacer(Modifier.width(12.dp))
                                    Text(threshold(n, if (duration) R.string.scan_seconds else R.string.scan_kb))
                                }
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = close) { Text(stringResource(android.R.string.cancel)) } },
                )
            }
            Picker.FOLDERS, Picker.TABS -> {
                val isTabs = choice == Picker.TABS
                val choices = if (isTabs) tabs else folders
                val excluded = if (isTabs) draft.hiddenTabs else draft.excluded
                AlertDialog(
                    onDismissRequest = close,
                    title = { Text(stringResource(if (isTabs) R.string.visible_tabs else R.string.scan_folders)) },
                    text = {
                        LazyColumn(Modifier.heightIn(max = 380.dp)) {
                            items(choices.keys.toList(), key = { it }) { id ->
                                val included = id !in excluded
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 52.dp)
                                        .toggleable(included, role = Role.Checkbox) { checked ->
                                            val next = if (checked) excluded - id else excluded + id
                                            draft = if (isTabs) draft.copy(hiddenTabs = next) else draft.copy(excluded = next)
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(included, null)
                                    Spacer(Modifier.width(12.dp))
                                    Text(choices.getValue(id))
                                }
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = close) { Text(stringResource(R.string.dialog_done)) } },
                )
            }
        }
    }
}

@Composable
private fun countLabel(choices: Map<String, String>, excluded: Set<String>) =
    stringResource(R.string.scan_count, choices.keys.count { it !in excluded }, choices.size)

@Composable
private fun threshold(n: Int, unit: Int) =
    if (n == 0) stringResource(R.string.scan_unlimited) else stringResource(unit, n)

@Composable
private fun SectionLabel(id: Int) {
    Text(stringResource(id), Modifier.padding(start = 4.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun Option(
    icon: ImageVector,
    title: Int,
    detail: String? = null,
    checked: Boolean? = null,
    enabled: Boolean = true,
    action: () -> Unit,
) {
    val tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) .72f else .38f)
    ListItem(
        modifier = if (checked != null) Modifier.toggleable(checked, enabled, Role.Switch) { action() }
            else Modifier.clickable(enabled = enabled, onClick = action),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = { Icon(icon, null, tint = tint) },
        headlineContent = { Text(stringResource(title)) },
        supportingContent = detail?.let { { Text(it, color = tint) } },
        trailingContent = {
            if (checked != null) Switch(checked, null)
            else Icon(Icons.Outlined.ChevronRight, null, tint = tint)
        },
    )
}
