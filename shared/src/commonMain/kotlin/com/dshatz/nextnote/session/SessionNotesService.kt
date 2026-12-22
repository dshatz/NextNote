package com.dshatz.nextnote.session

import com.dshatz.nextcloud.notes.Note
import com.dshatz.nextcloud.notes.NoteChanges
import com.dshatz.nextcloud.notes.NoteDraft
import com.dshatz.nextcloud.notes.NotesService
import com.dshatz.nextcloud.notes.TrashedNote
import org.koin.core.annotation.Single

@Single
internal class SessionNotesService(private val session: SessionManager) : NotesService {
    override suspend fun list(category: String?): List<Note> = session.notes.list(category)
    override suspend fun changesSince(token: Long?): NoteChanges = session.notes.changesSince(token)
    override suspend fun get(id: Long): Note = session.notes.get(id)
    override suspend fun create(draft: NoteDraft): Note = session.notes.create(draft)
    override suspend fun update(note: Note, draft: NoteDraft): Note = session.notes.update(note, draft)
    override suspend fun delete(id: Long) = session.notes.delete(id)
    override suspend fun trashed(): List<TrashedNote> = session.notes.trashed()
}
