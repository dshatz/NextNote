package com.dshatz.nextnote.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOne
import com.dshatz.nextnote.db.NextNoteDatabase
import com.dshatz.nextnote.db.Note
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.koin.core.annotation.Single
import kotlin.time.Clock

@Single
internal class LocalNotesRepository(
    private val database: NextNoteDatabase,
    private val clock: Clock,
) : NotesRepository {
    private val queries get() = database.noteQueries

    override fun observeAll(): Flow<List<LocalNote>> =
        queries.selectVisible().asFlow().mapToList(DatabaseDispatcher).map { rows -> rows.map(Note::toLocalNote) }

    override fun observePendingRevision(): Flow<Long> =
        queries.pendingRevision().asFlow().mapToOne(DatabaseDispatcher)

    override suspend fun get(localId: String): LocalNote? = database {
        queries.selectByLocalId(localId).executeAsOneOrNull()?.takeUnless { it.deleted }?.toLocalNote()
    }

    override suspend fun save(localId: String, title: String, content: String, favorite: Boolean, category: String) {
        durable { saveNow(localId, title, content, favorite, category) }
    }

    private fun saveNow(localId: String, title: String, content: String, favorite: Boolean, category: String) {
        database.transaction {
            val existing = queries.selectByLocalId(localId).executeAsOneOrNull()
            val now = clock.now().epochSeconds
            when {
                existing == null ->
                    queries.insertLocal(localId, title, content, category, favorite, now, DirtyFields.ALL)
                existing.deleted -> Unit
                else -> {
                    val mask = (if (existing.title != title) DirtyFields.TITLE else 0L) or
                        (if (existing.content != content) DirtyFields.CONTENT else 0L) or
                        (if (existing.favorite != favorite) DirtyFields.FAVORITE else 0L)
                    if (mask != 0L) queries.updateLocal(title, content, favorite, now, mask, localId)
                }
            }
        }
    }

    override suspend fun setFavorite(localId: String, favorite: Boolean) {
        durable { setFavoriteNow(localId, favorite) }
    }

    private fun setFavoriteNow(localId: String, favorite: Boolean) {
        database.transaction {
            val existing = queries.selectByLocalId(localId).executeAsOneOrNull()
            if (existing != null && !existing.deleted && existing.favorite != favorite) {
                queries.updateLocal(
                    existing.title, existing.content, favorite, clock.now().epochSeconds, DirtyFields.FAVORITE, localId,
                )
            }
        }
    }

    override suspend fun delete(localId: String) {
        durable { queries.markDeleted(localId) }
    }
}

internal fun Note.toLocalNote(): LocalNote = LocalNote(
    localId = local_id,
    title = title,
    content = content,
    category = category,
    favorite = favorite,
    readOnly = read_only,
    pending = remote_id == null || dirty_fields != 0L,
)
