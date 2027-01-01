package com.shokhrukhyusupov.music.data.datasource.local

import com.shokhrukhyusupov.music.data.repository.CatalogJson
import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Build
import android.provider.MediaStore
import android.provider.MediaStore.Audio.Media as Audio
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import com.shokhrukhyusupov.music.domain.model.*
import com.shokhrukhyusupov.music.domain.repository.SecureStorage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

data class DeviceCatalog(
    val allowed: Boolean = false,
    val loading: Boolean = false,
    val failed: Boolean = false,
    val saveFailed: Boolean = false,
    val tracks: List<Track> = emptyList(),
    val excludedIds: Set<String> = emptySet(),
    val folders: List<String> = emptyList(),
    val options: ScanOptions = ScanOptions(),
)

@Singleton
class DeviceMusic @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: DataStore<Preferences>,
    private val storage: SecureStorage,
    private val local: LocalTrackDataSource,
    private val listening: ListeningStore,
) {
    val permission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val resolver = context.contentResolver
    private val audio = Audio.EXTERNAL_CONTENT_URI
    private val optionsKey = stringPreferencesKey("device_scan")
    private val lock = Mutex()
    private val state = MutableStateFlow(DeviceCatalog())
    val catalog = state.asStateFlow()
    private var observing = false
    private var pending: Job? = null
    private val observer = object : ContentObserver(null) {
        override fun onChange(selfChange: Boolean) {
            synchronized(this) {
                pending?.cancel()
                pending = scope.launch { delay(700); scan(true) }
            }
        }
    }

    private val migrationLock = Mutex()
    private var migratedOwner: String? = null
    private val historyFailure = MutableStateFlow(false)
    val historyFailed = historyFailure.asStateFlow()

    private suspend fun historyOwner(): String = migrationLock.withLock {
        val owner = storage.getUserId()
        if (migratedOwner != owner) {
            val key = stringPreferencesKey("listening_$owner")
            val raw = preferences.data.first()[key]
            if (raw != null) {
                val entries = CatalogJson.history(raw)
                listening.importLegacy(owner, entries)
                // INSERT OR IGNORE makes retry safe if storage failed after the SQL commit.
                preferences.edit { prefs ->
                    if (prefs[key] == raw) {
                        val size = runCatching {
                            (Json.parseToJsonElement(raw) as? kotlinx.serialization.json.JsonObject)?.size
                        }.getOrNull()
                        if (size != entries.size) prefs[stringPreferencesKey("damaged_listening_$owner")] = raw
                        prefs.remove(key)
                    }
                }
            }
            migratedOwner = owner
        }
        owner
    }

    val history = flow {
        emitAll(listening.history(historyOwner()))
    }.retryWhen { error, attempts ->
        if (error !is java.io.IOException && error !is android.database.SQLException) return@retryWhen false
        if (attempts == 0L) emit(emptyMap())
        historyFailure.value = true
        delay(3000)
        true
    }.onEach { historyFailure.value = false }
        .flowOn(Dispatchers.IO)
        .shareIn(scope, SharingStarted.WhileSubscribed(5000), replay = 1)

    val favorites = history.combine(catalog) { entries, library ->
        Playlist(
            id = FAVORITES_ID,
            userId = storage.getUserId(),
            title = context.getString(com.shokhrukhyusupov.music.R.string.device_favorites),
            trackIds = library.tracks.mapNotNull { track ->
                track.id.takeIf { entries[it]?.favorite == true }
            },
        )
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    private suspend fun editListening(ids: Set<String>, transform: (Listening) -> Listening) {
        listening.edit(historyOwner(), ids, transform)
        historyFailure.value = false
    }

    suspend fun setFavorites(ids: Set<String>, value: Boolean): Result<Unit> = try {
        require(ids.all { it.startsWith("device:") })
        editListening(ids) { it.copy(favorite = value) }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun updateListening(id: String, favorite: Boolean = false) {
        if (!id.startsWith("device:")) return
        scope.launch {
            try {
                editListening(setOf(id)) { old ->
                    if (favorite) old.copy(favorite = !old.favorite)
                    else old.copy(plays = old.plays + 1, last = System.currentTimeMillis())
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                historyFailure.value = true
            }
        }
    }

    fun refresh(force: Boolean = true, options: ScanOptions? = null) {
        scope.launch { scan(force, options) }
    }

    suspend fun scan(force: Boolean = false, options: ScanOptions? = null): DeviceCatalog =
        scanWith(force, options, ::query)

    internal suspend fun scanWith(
        force: Boolean,
        options: ScanOptions?,
        read: suspend (ScanOptions) -> DeviceCatalog,
    ): DeviceCatalog = withContext(Dispatchers.IO) {
        lock.withLock {
            try {
                if (options != null) {
                    try {
                        preferences.edit { it[optionsKey] = Json.encodeToString(options) }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        state.update { it.copy(saveFailed = true) }
                        return@withLock state.value
                    }
                    state.update { it.copy(options = options, saveFailed = false) }
                }
                val config = options ?: CatalogJson.options(preferences.data.first()[optionsKey])
                val allowed = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
                if (observing && (!config.automatic || !allowed)) {
                    resolver.unregisterContentObserver(observer)
                    observing = false
                }
                if (!allowed) {
                    state.value = DeviceCatalog(options = config)
                } else if (force || !state.value.allowed || state.value.failed) {
                    if (config.automatic && !observing) {
                        resolver.registerContentObserver(audio, true, observer)
                        observing = true
                    }
                    state.update { it.copy(allowed = true, loading = true, failed = false, options = config) }
                    val result = read(config)
                    if (context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
                        throw SecurityException()
                    }
                    currentCoroutineContext().ensureActive()
                    val previous = state.value.tracks.associateBy { it.id }
                    val changes = result.tracks.filter { previous[it.id] != it }
                    if (changes.isNotEmpty()) local.saveTracks(changes).getOrThrow()
                    state.value = result
                }
            } catch (e: CancellationException) {
                state.update { it.copy(loading = false) }
                throw e
            } catch (_: SecurityException) {
                state.value = DeviceCatalog(options = state.value.options)
            } catch (_: Exception) {
                state.update { it.copy(loading = false, failed = true) }
            }
            state.value
        }
    }

    // Never infer deletion from a filtered catalog. Only probe primary storage,
    // with a second independent check when the user confirms the preview.
    suspend fun missing(): Set<String> = withContext(Dispatchers.IO) {
        lock.withLock { checkMissing() }
    }

    private suspend fun checkMissing(): Set<String> {
        if (Build.VERSION.SDK_INT < 30) return emptySet()
        val primary = MediaStore.VOLUME_EXTERNAL_PRIMARY
        fun available() = context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED &&
            primary in MediaStore.getExternalVolumeNames(context) &&
            android.os.Environment.getExternalStorageState() == android.os.Environment.MEDIA_MOUNTED
        if (!available()) return emptySet()
        val version = MediaStore.getVersion(context, primary)
        val known = local.identities()
        val candidates = known.keys.filter { it.startsWith("device:external_primary:") }.toMutableSet()
        if (candidates.isEmpty()) return emptySet()
        val args = android.os.Bundle().apply {
            putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_INCLUDE)
            putInt(MediaStore.QUERY_ARG_MATCH_PENDING, MediaStore.MATCH_INCLUDE)
        }
        val uri = Audio.getContentUri(primary)
        checkNotNull(resolver.query(uri, arrayOf(Audio._ID, Audio.GENERATION_ADDED), args, null)).use { cursor ->
            while (cursor.moveToNext()) {
                currentCoroutineContext().ensureActive()
                val base = "device:external_primary:" + cursor.getLong(0)
                candidates.remove(deviceTrackId(base, cursor.getLong(1), known))
            }
        }
        // A provider rebuild or index lag is not evidence of deletion.
        if (!available() || version != MediaStore.getVersion(context, primary)) return emptySet()
        candidates.removeAll(state.value.excludedIds)
        candidates.removeAll(state.value.tracks.map { it.id }.toSet())
        return candidates
    }

    suspend fun forget(preview: Set<String>): Int = withContext(Dispatchers.IO) {
        lock.withLock {
            val confirmed = preview.intersect(checkMissing())
            if (confirmed.isEmpty()) return@withLock 0
            val owner = historyOwner()
            if (context.checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) return@withLock 0
            local.forgetMissing(confirmed, owner)
            confirmed.size
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun query(config: ScanOptions): DeviceCatalog {
        val known = local.identities()
        val modern = Build.VERSION.SDK_INT >= 29
        val columns = mutableListOf(Audio._ID, Audio.TITLE, Audio.DISPLAY_NAME, Audio.ARTIST,
            Audio.ARTIST_ID, Audio.ALBUM, Audio.ALBUM_ID, Audio.DURATION, Audio.SIZE, Audio.DATE_ADDED,
            if (modern) Audio.RELATIVE_PATH else Audio.DATA)
        if (modern) columns += Audio.VOLUME_NAME
        if (Build.VERSION.SDK_INT >= 31) columns += Audio.IS_RECORDING
        val generationIndex = columns.size
        if (Build.VERSION.SDK_INT >= 30) columns += Audio.GENERATION_ADDED
        val podcastIndex = columns.size
        columns += Audio.IS_PODCAST
        val bookIndex = columns.size
        if (modern) columns += Audio.IS_AUDIOBOOK
        val categories = buildList {
            add("${Audio.IS_MUSIC} != 0")
            add("${Audio.IS_PODCAST} != 0")
            if (modern) add("${Audio.IS_AUDIOBOOK} != 0")
        }.joinToString(" OR ")
        val where = "($categories) AND ${Audio.IS_RINGTONE} = 0 AND " +
            "${Audio.IS_NOTIFICATION} = 0 AND ${Audio.IS_ALARM} = 0"
        val songs = mutableListOf<Track>()
        val folders = sortedSetOf<String>()
        val excludedIds = mutableSetOf<String>()
        checkNotNull(resolver.query(audio, columns.toTypedArray(), where, null, "${Audio.TITLE} COLLATE NOCASE")).use { c ->
            while (c.moveToNext()) {
                currentCoroutineContext().ensureActive()
                val name = c.getString(2).orEmpty()
                val path = c.getString(10).orEmpty()
                val folder = if (modern) path.trimEnd('/') else path.substringBeforeLast('/', "")
                val duration = c.getLong(7)
                val volume = if (modern) c.getString(11) ?: "external" else "external"
                val dir = if (modern && volume != "external_primary") "$volume/$folder" else folder.ifBlank { "/" }
                folders += dir
                val id = c.getLong(0)
                val album = c.getLong(6)
                val prefix = "device:$volume:"
                val generation = if (Build.VERSION.SDK_INT >= 30) c.getLong(generationIndex) else 0L
                val trackId = deviceTrackId(prefix + id, generation, known)
                if (!config.accepts(dir, name, duration, c.getLong(8), Build.VERSION.SDK_INT >= 31 && c.getInt(12) != 0)) {
                    excludedIds += trackId
                    continue
                }
                songs += Track(
                    id = trackId,
                    generation = generation,
                    kind = when {
                        modern && c.getInt(bookIndex) != 0 -> AudioKind.AUDIOBOOK
                        c.getInt(podcastIndex) != 0 -> AudioKind.PODCAST
                        else -> AudioKind.MUSIC
                    },
                    title = c.getString(1)?.takeIf { it.isNotBlank() } ?: name,
                    artistId = prefix + c.getLong(4),
                    albumId = prefix + album,
                    duration = duration,
                    coverUrl = if (album > 0) "content://media/$volume/audio/albumart/$album" else null,
                    audioUrl = ContentUris.withAppendedId(Audio.getContentUri(volume), id).toString(),
                    source = if (folder.trim('/').split('/').any { it.equals("Download", true) }) TrackSource.DOWNLOADED else TrackSource.DEVICE,
                    artistName = c.getString(3)?.takeUnless { it == MediaStore.UNKNOWN_STRING },
                    albumName = c.getString(5)?.takeUnless { it == MediaStore.UNKNOWN_STRING },
                    folder = dir,
                    added = c.getLong(9),
                )
            }
        }
        return DeviceCatalog(allowed = true, tracks = songs, excludedIds = excludedIds, folders = folders.toList(), options = config)
    }
}

// Keep the id stable after the original cache row has been explicitly cleaned.
internal fun deviceTrackId(base: String, generation: Long, known: Map<String, Long>): String {
    val previous = known[base] ?: 0L
    val versioned = "$base@$generation"
    return if (generation > 0 && (versioned in known || previous > 0 && previous != generation))
        versioned else base
}
