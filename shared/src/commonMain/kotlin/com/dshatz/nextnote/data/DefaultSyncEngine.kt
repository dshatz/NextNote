package com.dshatz.nextnote.data

import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextcloud.notes.NoteConflictException
import com.dshatz.nextcloud.notes.Note
import com.dshatz.nextcloud.notes.NoteDraft
import com.dshatz.nextcloud.notes.NotesService
import com.dshatz.nextnote.db.NextNoteDatabase
import org.koin.core.annotation.Single
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import com.dshatz.nextnote.db.Note as NoteRow

@Single
internal class DefaultSyncEngine(
    private val database: NextNoteDatabase,
    private val notes: NotesService,
) : SyncEngine {
    private val queries get() = database.noteQueries

    override suspend fun sync() {
        push()
        pull()
    }

    private suspend fun push() {
        for (row in database { queries.selectPending().executeAsList() }) {
            try {
                pushOne(row)
            } catch (_: NextcloudException.BadRequest) {
                database { queries.setSyncError("Rejected by the server", row.local_id) }
            }
        }
    }

    private suspend fun pushOne(row: NoteRow) {
        val remoteId = row.remote_id
        when {
            row.deleted -> {
                if (remoteId != null) {
                    try {
                        notes.delete(remoteId)
                    } catch (_: NextcloudException.NotFound) {
                    }
                }
                database { queries.deleteByLocalId(row.local_id) }
            }
            remoteId == null -> create(row)
            else -> update(row, remoteId)
        }
    }

    private suspend fun create(row: NoteRow) {
        val created = notes.create(NoteDraft(title = row.title, content = row.content, category = row.category.ifEmpty { null }, favorite = row.favorite))
        database { markPushed(row, created) }
    }

    private suspend fun update(row: NoteRow, remoteId: Long) {
        val draft = NoteDraft(
            title = row.title.takeIf { row.dirty_fields and DirtyFields.TITLE != 0L },
            content = row.content.takeIf { row.dirty_fields and DirtyFields.CONTENT != 0L },
            favorite = row.favorite.takeIf { row.dirty_fields and DirtyFields.FAVORITE != 0L },
        )
        try {
            val updated = try {
                notes.update(row.toRemoteNote(remoteId), draft)
            } catch (conflict: NoteConflictException) {
                notes.update(conflict.serverNote, draft)
            }
            database { markPushed(row, updated) }
        } catch (_: NextcloudException.NotFound) {
            database { queries.resetToCreate(DirtyFields.ALL, row.local_id) }
            create(row)
        } catch (_: NextcloudException.Forbidden) {
            val server = notes.get(remoteId)
            database { adopt(server, overwriteDirty = true) }
        }
    }

    private fun markPushed(row: NoteRow, server: Note) {
        queries.applyPushed(
            remoteId = server.id,
            etag = server.etag,
            rev = row.rev,
            title = server.title,
            modified = server.modified.epochSeconds,
            localId = row.local_id,
        )
    }

    private suspend fun pull() {
        val token = database { database.syncMetaQueries.selectValue(PRUNE_BEFORE_KEY).executeAsOneOrNull()?.toLongOrNull() }
        val changes = notes.changesSince(token)
        database {
            database.transaction {
                changes.changed.forEach { adopt(it, overwriteDirty = false) }
                queries.deleteCleanNotIn(changes.serverIds)
                changes.token?.let { database.syncMetaQueries.upsert(PRUNE_BEFORE_KEY, it.toString()) }
            }
        }
    }

    @OptIn(ExperimentalUuidApi::class)
    private fun adopt(server: Note, overwriteDirty: Boolean) {
        val existing = queries.selectByRemoteId(server.id).executeAsOneOrNull()
        when {
            existing == null -> queries.insertRemote(
                Uuid.random().toString(), server.id, server.etag, server.title, server.content,
                server.category, server.favorite, server.readOnly, server.modified.epochSeconds,
            )
            existing.deleted -> Unit
            existing.dirty_fields == 0L || overwriteDirty -> queries.overwriteFromRemote(
                server.etag, server.title, server.content, server.category, server.favorite, server.readOnly,
                server.modified.epochSeconds, server.id,
            )
        }
    }

    private fun NoteRow.toRemoteNote(remoteId: Long) = Note(
        id = remoteId,
        etag = etag.orEmpty(),
        title = title,
        content = content,
        category = category,
        favorite = favorite,
        readOnly = read_only,
        unreadable = false,
        modified = Instant.fromEpochSeconds(modified),
    )

    private companion object {
        const val PRUNE_BEFORE_KEY = "pruneBefore"
    }
}
