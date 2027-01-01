package com.shokhrukhyusupov.music.data.datasource.local

import android.database.Cursor
import androidx.core.database.sqlite.transaction
import com.shokhrukhyusupov.music.data.db.MusicDatabaseHelper
import com.shokhrukhyusupov.music.domain.model.Listening
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class ListeningStore @Inject constructor(private val helper: MusicDatabaseHelper) {
    private fun Cursor.entry() = Listening(getInt(0), getLong(1), getInt(2) != 0)

    fun history(owner: String) = helper.historyRevision.map {
        withContext(Dispatchers.IO) {
            helper.readableDatabase.rawQuery(
                "SELECT plays, last_play, favorite, track_id FROM listening WHERE user_id = ?",
                arrayOf(owner),
            ).use { cursor ->
                buildMap { while (cursor.moveToNext()) put(cursor.getString(3), cursor.entry()) }
            }
        }
    }

    suspend fun importLegacy(owner: String, entries: Map<String, Listening>) = withContext(Dispatchers.IO) {
        helper.writableDatabase.transaction {
            for ((id, entry) in entries) {
                currentCoroutineContext().ensureActive()
                execSQL(
                    "INSERT OR IGNORE INTO listening (user_id,track_id,plays,last_play,favorite) VALUES (?,?,?,?,?)",
                    arrayOf<Any>(owner, id, entry.plays, entry.last, if (entry.favorite) 1 else 0),
                )
            }
        }
        helper.historyChanged()
    }

    suspend fun edit(owner: String, ids: Set<String>, transform: (Listening) -> Listening) =
        withContext(Dispatchers.IO) {
            helper.writableDatabase.transaction {
                for (id in ids) {
                    currentCoroutineContext().ensureActive()
                    val old = rawQuery(
                        "SELECT plays, last_play, favorite FROM listening WHERE user_id = ? AND track_id = ?",
                        arrayOf(owner, id),
                    ).use { if (it.moveToFirst()) it.entry() else Listening() }
                    val entry = transform(old)
                    execSQL(
                        "INSERT OR REPLACE INTO listening (user_id,track_id,plays,last_play,favorite) VALUES (?,?,?,?,?)",
                        arrayOf<Any>(owner, id, entry.plays, entry.last, if (entry.favorite) 1 else 0),
                    )
                }
            }
            helper.historyChanged()
        }
}
