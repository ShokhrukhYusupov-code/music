package com.shokhrukhyusupov.music.data.datasource.local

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
    val tracks: List<Track> = emptyList(),
    val folders: List<String> = emptyList(),
    val options: ScanOptions = ScanOptions(),
)

@Singleton
class DeviceMusic @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: DataStore<Preferences>,
    private val storage: SecureStorage,
    private val local: LocalTrackDataSource,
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

    private fun historyKey(user: String) = stringPreferencesKey("listening_$user")
    val history = preferences.data.combine(storage.guestFlow) { prefs, _ ->
        val raw = prefs[historyKey(storage.getUserId().orEmpty())] ?: "{}"
        Json.decodeFromString<Map<String, Listening>>(raw)
    }.flowOn(Dispatchers.Default)

    val favorites = history.combine(catalog) { entries, library ->
        Playlist(
            id = FAVORITES_ID,
            userId = storage.getUserId().orEmpty(),
            title = context.getString(com.shokhrukhyusupov.music.R.string.device_favorites),
            trackIds = library.tracks.mapNotNull { track ->
                track.id.takeIf { entries[it]?.favorite == true }
            },
        )
    }.distinctUntilChanged().flowOn(Dispatchers.Default)

    private suspend fun editListening(ids: Set<String>, transform: (Listening) -> Listening) {
        val key = historyKey(storage.getUserId() ?: return)
        preferences.edit { prefs ->
            val map = Json.decodeFromString<Map<String, Listening>>(prefs[key] ?: "{}").toMutableMap()
            for (id in ids) map[id] = transform(map[id] ?: Listening())
            prefs[key] = Json.encodeToString(map)
        }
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
            } catch (_: java.io.IOException) {
                state.update { it.copy(failed = true) }
            }
        }
    }

    fun refresh(force: Boolean = true, options: ScanOptions? = null) {
        scope.launch { scan(force, options) }
    }

    suspend fun scan(force: Boolean = false, options: ScanOptions? = null): DeviceCatalog =
        withContext(Dispatchers.IO) {
            lock.withLock {
                try {
                    if (options != null) preferences.edit { it[optionsKey] = Json.encodeToString(options) }
                    val config = options ?: Json.decodeFromString<ScanOptions>(preferences.data.first()[optionsKey] ?: "{}")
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
                        val result = query(config)
                        val previous = state.value.tracks.associateBy { it.id }
                        val changes = result.tracks.filter { previous[it.id] != it }
                        if (changes.isNotEmpty()) local.saveTracks(changes).getOrThrow()
                        state.value = result
                    }
                } catch (e: CancellationException) {
                    state.update { it.copy(loading = false, failed = true) }
                    throw e
                } catch (_: SecurityException) {
                    state.value = DeviceCatalog(options = state.value.options)
                } catch (_: Exception) {
                    state.update { it.copy(loading = false, failed = true) }
                }
                state.value
            }
        }

    @Suppress("DEPRECATION")
    private fun query(config: ScanOptions): DeviceCatalog {
        val modern = Build.VERSION.SDK_INT >= 29
        val columns = mutableListOf(Audio._ID, Audio.TITLE, Audio.DISPLAY_NAME, Audio.ARTIST,
            Audio.ARTIST_ID, Audio.ALBUM, Audio.ALBUM_ID, Audio.DURATION, Audio.SIZE, Audio.DATE_ADDED,
            if (modern) Audio.RELATIVE_PATH else Audio.DATA)
        if (modern) columns += Audio.VOLUME_NAME
        if (Build.VERSION.SDK_INT >= 31) columns += Audio.IS_RECORDING
        val ownerIndex = columns.size
        if (modern) columns += Audio.OWNER_PACKAGE_NAME
        val where = "${Audio.IS_MUSIC} != 0 AND ${Audio.IS_RINGTONE} = 0 AND " +
            "${Audio.IS_NOTIFICATION} = 0 AND ${Audio.IS_ALARM} = 0"
        val songs = mutableListOf<Track>()
        val folders = sortedSetOf<String>()
        checkNotNull(resolver.query(audio, columns.toTypedArray(), where, null, "${Audio.TITLE} COLLATE NOCASE")).use { c ->
            while (c.moveToNext()) {
                val name = c.getString(2).orEmpty()
                val path = c.getString(10).orEmpty()
                val folder = if (modern) path.trimEnd('/') else path.substringBeforeLast('/', "")
                val duration = c.getLong(7)
                val volume = if (modern) c.getString(11) ?: "external" else "external"
                val dir = if (modern && volume != "external_primary") "$volume/$folder" else folder.ifBlank { "/" }
                folders += dir
                if (!config.accepts(dir, name, duration, c.getLong(8), Build.VERSION.SDK_INT >= 31 && c.getInt(12) != 0)) continue
                val id = c.getLong(0)
                val album = c.getLong(6)
                val prefix = "device:$volume:"
                songs += Track(
                    id = prefix + id,
                    title = c.getString(1)?.takeIf { it.isNotBlank() } ?: name,
                    artistId = prefix + c.getLong(4),
                    albumId = prefix + album,
                    duration = duration,
                    coverUrl = if (album > 0) "content://media/$volume/audio/albumart/$album" else null,
                    audioUrl = ContentUris.withAppendedId(Audio.getContentUri(volume), id).toString(),
                    source = if (modern && c.getString(ownerIndex) == context.packageName &&
                        dir.substringBefore('/').equals("Download", true)) TrackSource.DOWNLOADED else TrackSource.DEVICE,
                    artistName = c.getString(3)?.takeUnless { it == MediaStore.UNKNOWN_STRING },
                    albumName = c.getString(5)?.takeUnless { it == MediaStore.UNKNOWN_STRING },
                    folder = dir,
                    added = c.getLong(9),
                )
            }
        }
        return DeviceCatalog(allowed = true, tracks = songs, folders = folders.toList(), options = config)
    }
}
