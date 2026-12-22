package com.dshatz.nextnote.data

import com.dshatz.nextcloud.http.NextcloudException
import com.dshatz.nextcloud.notes.Note
import com.dshatz.nextcloud.notes.NoteChanges
import com.dshatz.nextcloud.notes.NoteDraft
import com.dshatz.nextcloud.notes.NoteConflictException
import com.dshatz.nextcloud.notes.NotesService
import com.dshatz.nextcloud.notes.TrashedNote
import com.dshatz.nextnote.db.NextNoteDatabase
import com.dshatz.nextnote.di.jvmDatabaseDriver
import kotlin.time.Clock
import kotlin.time.Instant

internal class FakeClock(var seconds: Long = 1_000) : Clock {
    override fun now(): Instant = Instant.fromEpochSeconds(seconds)
}

internal fun inMemoryDatabase() = NextNoteDatabase(jvmDatabaseDriver(null))

/** A Nextcloud Notes server stand-in with real etag semantics. */
internal class FakeServer : NotesService {
    val notes = LinkedHashMap<Long, Note>()
    val updates = mutableListOf<Pair<Long, NoteDraft>>()
    val created = mutableListOf<NoteDraft>()
    val deleted = mutableListOf<Long>()
    val tokensSeen = mutableListOf<Long?>()
    var offline = false
    var rejectCreates: NextcloudException? = null
    var beforeUpdate: (suspend () -> Unit)? = null
    private var nextId = 1L
    private var version = 0

    fun add(title: String = "Server note", content: String = "body", favorite: Boolean = false, category: String = ""): Note =
        store(Note(nextId++, "", title, content, category, favorite, false, false, Instant.fromEpochSeconds(1)))

    fun editExternally(id: Long, content: String? = null, favorite: Boolean? = null) {
        val note = notes.getValue(id)
        store(note.copy(content = content ?: note.content, favorite = favorite ?: note.favorite))
    }

    fun removeExternally(id: Long) {
        notes.remove(id)
    }

    private fun store(note: Note): Note = note.copy(etag = "etag-${++version}").also { notes[it.id] = it }

    private fun requireOnline() {
        if (offline) throw RuntimeException("offline")
    }

    override suspend fun list(category: String?): List<Note> = notes.values.toList()

    override suspend fun changesSince(token: Long?): NoteChanges {
        requireOnline()
        tokensSeen += token
        return NoteChanges(notes.values.toList(), notes.keys.toSet(), token = 100L + tokensSeen.size)
    }

    override suspend fun get(id: Long): Note {
        requireOnline()
        return notes[id] ?: throw NextcloudException.NotFound()
    }

    override suspend fun create(draft: NoteDraft): Note {
        requireOnline()
        rejectCreates?.let { throw it }
        created += draft
        return store(
            Note(
                nextId++, "", draft.title.orEmpty(), draft.content.orEmpty(), draft.category.orEmpty(), draft.favorite ?: false,
                false, false, Instant.fromEpochSeconds(2_000),
            ),
        )
    }

    override suspend fun update(note: Note, draft: NoteDraft): Note {
        requireOnline()
        beforeUpdate?.invoke()
        updates += note.id to draft
        val current = notes[note.id] ?: throw NextcloudException.NotFound()
        if (current.etag != note.etag) throw NoteConflictException(current)
        return store(
            current.copy(
                title = draft.title ?: current.title,
                content = draft.content ?: current.content,
                favorite = draft.favorite ?: current.favorite,
                modified = Instant.fromEpochSeconds(3_000),
            ),
        )
    }

    override suspend fun delete(id: Long) {
        requireOnline()
        deleted += id
        notes.remove(id) ?: throw NextcloudException.NotFound()
    }

    override suspend fun trashed(): List<TrashedNote> = emptyList()
}
